package aoc2026.day7

import aoc2026.day7.Instruction.Companion.parseLine
import common.*

private val example = loadFilesToLines("aoc2026/day7", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day7", "input.txt").single()

internal fun main() {
    Day7.assertCorrect()
    benchmark { part1(puzzle) } // 56.6µs
    benchmark { part2(puzzle) } // 2.2ms
}

internal object Day7 : Challenge {
    override fun assertCorrect() {
        check("10185,13797", "P1 Example") { part1(example) }
        check("13456,19556", "P1 Puzzle") { part1(puzzle) }

        check("19067,13181", "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): String {
    val instructions = input
        .associateByTo(HashMap(input.size * 2)) { it.subSequence(0, it.indexOf(' ')) }

    // The graph of references between points for part 1 forms a perfect tree, with no repetition - so just DFS the tree.
    // There's a load of calculating character offsets rather than parsing with .split(), to prevent string allocations
    fun resolveLocation(location: CharSequence): Location {
        val inStart = location.length + 4
        val instruction = instructions[location]!!
        return when {
            instruction[inStart] == 'a' -> {
                val commaIndex = instruction.indexOf(',', startIndex = inStart + 4)
                instruction.toIntFromIndex(commaIndex + 1) by instruction.toIntFromIndex(inStart + 3)
            }

            instruction[inStart] == 'b' -> {
                val aEnd = instruction.indexOf(' ', startIndex = inStart + 8)
                val locA = resolveLocation(instruction.subSequence(inStart + 8, aEnd))
                val locB = resolveLocation(instruction.subSequence(aEnd + 5, instruction.length))
                ((locA.row() + locB.row()) / 2) by ((locA.col() + locB.col()) / 2)
            }

            else -> {
                val offsetCol = instruction.toIntFromIndex(inStart + 0)
                val offsetRow = instruction.toIntFromIndex(instruction.indexOf(',', startIndex = inStart + 2) + 1)
                val locTarget = resolveLocation(instruction.substring(instruction.lastIndexOf(' ') + 1))
                (locTarget.row() + offsetRow) by (locTarget.col() + offsetCol)
            }
        }
    }
    return resolveLocation("SHOVEL")
        .let { "${it.col()},${it.row()}" }
}


private fun part2(input: List<String>): String {
    // Good grief, this puzzle.
    // The broad idea is to start by reading all the known points into fixedPoints, all the relative
    // rules into relativeRules, and use:
    // - the puzzle's rules (detecting offsets with one fixed point to derive the other; detecting
    //   midpoints with two fixed points to derive the third) and noting these down as new fixed points.
    // - graph transformations (detecting pairs of midpoints that share two of the same points to
    //   equate the third; detecting pairs of midpoints separated by pairs of offsets to derive a
    //   "shifted equivalence") and bypassing these constructs with a new synthetic offset rule.
    // The expectation is that after enough rounds of applying these modifications, the location of
    // the X rule will become known organically.
    val fixedPoints = HashMap<CharSequence, Instruction.Fixed>(input.size * 2)
    val relativeRules = ArrayList<Instruction>(input.size) // this can't be a map as some rules have duplicate locations

    input.forEach { line ->
        when (val instruction = parseLine(line)) {
            is Instruction.Fixed -> fixedPoints[instruction.location] = instruction
            is Instruction.Offset -> relativeRules.add(instruction)
            is Instruction.Midpoint -> relativeRules.add(instruction)
        }
    }
    // Set up some useful references - the graph transformations will need to know about which
    // locations have offset or midpoint rules referencing them.
    // Assumption: These transformations never meaningfully overlap, and so they can be generated
    // ahead of the main loop, even though the offsets are added to.
    val offsetExtents = HashMap<CharSequence, MutableList<Instruction.Offset>>()
    relativeRules.forEach { rule ->
        if (rule is Instruction.Offset) {
            offsetExtents.computeIfAbsent(rule.location) { ArrayList() }.add(rule)
            offsetExtents.computeIfAbsent(rule.target) { ArrayList() }.add(rule)
        }
    }
    val midpointExtents = buildMap {
        relativeRules.forEach { rule ->
            if (rule is Instruction.Midpoint) {
                computeIfAbsent(rule.pointA) { ArrayList() }.add(rule)
                computeIfAbsent(rule.pointB) { ArrayList() }.add(rule)
            }
        }
    }
    val midpointExtentsIntersectingOffsetExtents = buildMap {
        relativeRules.forEach { rule ->
            if (rule is Instruction.Midpoint && rule.pointA in offsetExtents && rule.pointB in offsetExtents) {
                computeIfAbsent(rule.pointA) { ArrayList() }.add(rule)
                computeIfAbsent(rule.pointB) { ArrayList() }.add(rule)
            }
        }
    }

    var changed: Boolean
    fun addSyntheticOffset(a: CharSequence, b: CharSequence, offset: () -> Instruction.Offset) {
        val hasOffset = offsetExtents[a]?.any { it.target == b || it.location == b } ?: false
        if (!hasOffset) {
            val equivalence = offset()
            relativeRules.add(equivalence).also { changed = true }
            offsetExtents.computeIfAbsent(a) { ArrayList() }.add(equivalence)
            offsetExtents.computeIfAbsent(b) { ArrayList() }.add(equivalence)
        }
    }

    do {
        changed = false
        relativeRules.iterator().forEachRemaining { rule ->
            when (rule) {
                is Instruction.Fixed -> throw IllegalStateException()
                is Instruction.Offset -> {
                    val l = fixedPoints[rule.location]
                    val t = fixedPoints[rule.target]
                    if (l == null && t != null) fixedPoints[rule.location] = Instruction.Fixed(rule.location, t.col + rule.colOffset, t.row + rule.rowOffset).also { changed = true }
                    if (l != null && t == null) fixedPoints[rule.target] = Instruction.Fixed(rule.target, l.col - rule.colOffset, l.row - rule.rowOffset).also { changed = true }
                }

                is Instruction.Midpoint -> {
                    val l = fixedPoints[rule.location]
                    val a = fixedPoints[rule.pointA]
                    val b = fixedPoints[rule.pointB]
                    if (l == null && a != null && b != null) fixedPoints[rule.location] = Instruction.Fixed(rule.location, (a.col + b.col) / 2, (a.row + b.row) / 2).also { changed = true }
                    if (l != null && a == null && b != null) fixedPoints[rule.pointA] = Instruction.Fixed(rule.pointA, 2 * l.col - b.col, 2 * l.row - b.row).also { changed = true }
                    if (l != null && a != null && b == null) fixedPoints[rule.pointB] = Instruction.Fixed(rule.pointB, 2 * l.col - a.col, 2 * l.row - a.row).also { changed = true }
                }
            }
        }

        // Add a 0-weight offset for identical Midpoints where one has a fixed location and the other's location is currently unknown
        midpointExtents.iterator().forEachRemaining { (_, midpointsTouchingA) ->
            midpointsTouchingA.forEach { mid1 ->
                midpointsTouchingA
                    .firstOrNull { mid2 -> mid1 !== mid2 && ((mid1.pointA == mid2.pointA && mid1.pointB == mid2.pointB) || (mid1.pointA == mid2.pointB && mid1.pointB == mid2.pointA)) }
                    ?.also { mid2 -> addSyntheticOffset(mid1.location, mid2.location) { Instruction.Offset(mid1.location, 0, 0, mid2.location) } }
            }
        }

        // Add a 0-weight offset for the trailing legs of identical Midpoints where the location and one end are the same, and one of the different ends is already fixed
        midpointExtents.iterator().forEachRemaining { (_, nodes) ->
            nodes.forEach { mid1 ->
                nodes
                    .firstOrNull { mid2 ->
                        mid2 !== mid1 && mid2.location == mid1.location &&
                                ((mid1.pointA == mid2.pointA && mid1.pointB != mid2.pointB) || (mid1.pointB == mid2.pointB && mid1.pointA != mid2.pointA) ||
                                        (mid1.pointA == mid2.pointB && mid1.pointB != mid2.pointA) || (mid1.pointB == mid2.pointA && mid1.pointA != mid2.pointB))
                    }
                    ?.also { mid2 ->
                        val oppositeExtent1 = if (mid1.pointA == mid2.pointA || mid1.pointA == mid2.pointB) mid1.pointB else mid1.pointA
                        val oppositeExtent2 = if (mid2.pointA == mid1.pointA || mid2.pointA == mid1.pointB) mid2.pointB else mid2.pointA
                        addSyntheticOffset(oppositeExtent1, oppositeExtent2) { Instruction.Offset(oppositeExtent1, 0, 0, oppositeExtent2) }
                    }
            }
        }

        // Add an offset bypassing any combinations of pairs-of-midpoints with pairs-of-offsets that would form a parallelogram.
        midpointExtentsIntersectingOffsetExtents.iterator().forEachRemaining { (_, nodes) ->
            nodes.forEach { mid1 ->
                val offsetsFromMid1A = offsetExtents[mid1.pointA]!!
                val offsetsFromMid1B = offsetExtents[mid1.pointB]!!
                offsetsFromMid1A.forEach { offsetFromMid1A ->
                    val mid2A = if (mid1.pointA == offsetFromMid1A.location) offsetFromMid1A.target else offsetFromMid1A.location
                    // offsetFromMid1A could be any offset, it's not guaranteed to be joining two midpoint targets
                    midpointExtentsIntersectingOffsetExtents[mid2A]
                        ?.find { mid2 ->
                            val mid2B = if (mid2A == mid2.pointA) mid2.pointB else mid2.pointA
                            offsetsFromMid1B.any { it.location == mid2B || it.target == mid2B }
                        }
                        ?.also { mid2 ->
                            addSyntheticOffset(mid1.location, mid2.location) {
                                val direction = if (offsetFromMid1A.location == mid1.pointA) 1 else -1
                                Instruction.Offset(mid1.location, offsetFromMid1A.colOffset * direction, offsetFromMid1A.rowOffset * direction, mid2.location)
                            }
                        }
                }
            }
        }
    } while (changed && "X" !in fixedPoints)

    val x = fixedPoints["X"]!!
    return "${x.col},${x.row}"
}


private sealed interface Instruction {
    val location: CharSequence

    data class Fixed(override val location: CharSequence, val col: Int, val row: Int) : Instruction
    data class Offset(override val location: CharSequence, val colOffset: Int, val rowOffset: Int, val target: CharSequence) : Instruction
    data class Midpoint(override val location: CharSequence, val pointA: CharSequence, val pointB: CharSequence) : Instruction

    companion object {
        fun parseLine(line: CharSequence): Instruction {
            val inStart = line.indexOf(' ') + 4
            val location = line.subSequence(0, inStart - 4)
            return when {
                line[inStart] == 'a' -> {
                    val commaIndex = line.indexOf(',', startIndex = inStart + 4)
                    Fixed(location, line.toIntFromIndex(inStart + 3), line.toIntFromIndex(commaIndex + 1))
                }

                line[inStart] == 'b' -> {
                    val aEnd = line.indexOf(' ', startIndex = inStart + 8)
                    val locA = line.subSequence(inStart + 8, aEnd)
                    val locB = line.subSequence(aEnd + 5, line.length)
                    Midpoint(location, locA, locB)
                }

                else -> {
                    val offsetCol = line.toIntFromIndex(inStart + 0)
                    val offsetRow = line.toIntFromIndex(line.indexOf(',', startIndex = inStart + 2) + 1)
                    val locTarget = line.substring(line.lastIndexOf(' ') + 1)
                    Offset(location, offsetCol, offsetRow, locTarget)
                }
            }
        }
    }
}
