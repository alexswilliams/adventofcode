package aoc2026.day7

import aoc2026.day7.Instruction.Companion.parseLine
import common.*

private val example = loadFilesToLines("aoc2026/day7", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day7", "input.txt").single()

internal fun main() {
    Day7.assertCorrect()
    benchmark { part1(puzzle) } // 56.6µs
    benchmark(100) { part2(puzzle) } // 7.2ms
}

private const val PRINT_DOT_OUTPUT = false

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
    val fixedPointRules = HashMap<CharSequence, Instruction.Fixed>()
    val nonFixedPointRules = ArrayList<Instruction>()
    input.forEach { line ->
        when (val instruction = parseLine(line)) {
            is Instruction.Fixed -> fixedPointRules[instruction.location] = instruction
            is Instruction.Offset -> nonFixedPointRules.add(instruction)
            is Instruction.Midpoint -> nonFixedPointRules.add(instruction)
        }
    }
    val offsetNodes = HashMap<CharSequence, MutableList<Instruction.Offset>>()
    nonFixedPointRules.forEach { rule ->
        if (rule is Instruction.Offset) {
            offsetNodes.computeIfAbsent(rule.location) { ArrayList() }.add(rule)
            offsetNodes.computeIfAbsent(rule.target) { ArrayList() }.add(rule)
        }
    }
    val extentNodes = HashMap<CharSequence, MutableList<Instruction.Midpoint>>()
    nonFixedPointRules.forEach { rule ->
        if (rule is Instruction.Midpoint) {
            extentNodes.computeIfAbsent(rule.pointA) { ArrayList() }.add(rule)
            extentNodes.computeIfAbsent(rule.pointB) { ArrayList() }.add(rule)
        }
    }


    var changed: Boolean
    do {
        changed = false
        val iter = nonFixedPointRules.iterator()
        iter.forEachRemaining { rule ->
            when (rule) {
                is Instruction.Fixed -> throw IllegalStateException()
                is Instruction.Offset -> {
                    val l = fixedPointRules[rule.location]
                    val t = fixedPointRules[rule.target]
                    if (l == null && t != null) {
                        fixedPointRules[rule.location] = Instruction.Fixed(rule.location, t.col + rule.colOffset, t.row + rule.rowOffset)
                        changed = true
                    } else if (l != null && t == null) {
                        fixedPointRules[rule.target] = Instruction.Fixed(rule.target, l.col - rule.colOffset, l.row - rule.rowOffset)
                        changed = true
                    }
                }

                is Instruction.Midpoint -> {
                    val l = fixedPointRules[rule.location]
                    val a = fixedPointRules[rule.pointA]
                    val b = fixedPointRules[rule.pointB]
                    if (l == null && a != null && b != null) {
                        fixedPointRules[rule.location] = Instruction.Fixed(rule.location, (a.col + b.col) / 2, (a.row + b.row) / 2)
                        changed = true
                    } else if (l != null && a == null && b != null) {
                        fixedPointRules[rule.pointA] = Instruction.Fixed(rule.pointA, 2 * l.col - b.col, 2 * l.row - b.row)
                        changed = true
                    } else if (l != null && a != null && b == null) {
                        fixedPointRules[rule.pointB] = Instruction.Fixed(rule.pointB, 2 * l.col - a.col, 2 * l.row - a.row)
                        changed = true
                    }
                }
            }
        }

        // Remove equivalences for identical Midpoints where one is fixed and the other is currently unknown
        extentNodes.values.forEach { nodes ->
            nodes.forEach { sideA ->
                nodes.firstOrNull { sideB ->
                    sideA != sideB &&
                            ((sideA.pointA == sideB.pointA && sideA.pointB == sideB.pointB) ||
                                    (sideA.pointA == sideB.pointB && sideA.pointB == sideB.pointA))
                }?.also { symmetricNode ->
                    val hasOffset = offsetNodes[sideA.location]?.any { it.target == symmetricNode.location || it.location == symmetricNode.location } ?: false
                    if (!hasOffset) {
                        val equivalence = Instruction.Offset(sideA.location, 0, 0, symmetricNode.location)
                        nonFixedPointRules.add(equivalence).also { changed = true }
                        offsetNodes.computeIfAbsent(sideA.location) { ArrayList() }.add(equivalence)
                        offsetNodes.computeIfAbsent(symmetricNode.location) { ArrayList() }.add(equivalence)
                    }
                }
            }
        }

        // Remove equivalences for identical Midpoints where the middles and one side are the same, and one of the different ends is known
        extentNodes.values.forEach { nodes ->
            nodes.forEach { sideA ->
                nodes.firstOrNull { sideB ->
                    sideB != sideA && sideB.location == sideA.location &&
                            ((sideA.pointA == sideB.pointA && sideA.pointB != sideB.pointB) ||
                                    (sideA.pointB == sideB.pointB && sideA.pointA != sideB.pointA) ||
                                    (sideA.pointA == sideB.pointB && sideA.pointB != sideB.pointA) ||
                                    (sideA.pointB == sideB.pointA && sideA.pointA != sideB.pointB))
                }?.also { sideB ->
                    val differentExtentSideA = if (sideA.pointA == sideB.pointA || sideA.pointA == sideB.pointB) sideA.pointB else sideA.pointA
                    val differentExtentSideB = if (sideB.pointA == sideA.pointA || sideB.pointA == sideA.pointB) sideB.pointB else sideB.pointA
                    val hasOffset = offsetNodes[differentExtentSideA]?.any { it.target == differentExtentSideB || it.location == differentExtentSideB } ?: false
                    if (!hasOffset) {
                        val equivalence = Instruction.Offset(differentExtentSideA, 0, 0, differentExtentSideB)
                        nonFixedPointRules.add(equivalence).also { changed = true }
                        offsetNodes.computeIfAbsent(differentExtentSideA) { ArrayList() }.add(equivalence)
                        offsetNodes.computeIfAbsent(differentExtentSideB) { ArrayList() }.add(equivalence)
                    }
                }
            }
        }

        //
        val extentNodesWithOffsets = HashMap<CharSequence, MutableList<Instruction.Midpoint>>()
        nonFixedPointRules.forEach { rule ->
            if (rule is Instruction.Midpoint && rule.pointA in offsetNodes && rule.pointB in offsetNodes) {
                extentNodesWithOffsets.computeIfAbsent(rule.pointA) { ArrayList() }.add(rule)
                extentNodesWithOffsets.computeIfAbsent(rule.pointB) { ArrayList() }.add(rule)
            }
        }
        extentNodesWithOffsets.values.forEach { nodes ->
            nodes.forEach { midpoint1 ->
                val offsetsFromPointA = offsetNodes[midpoint1.pointA]!!
                val offsetsFromPointB = offsetNodes[midpoint1.pointB]!!
                offsetsFromPointA.forEach { offsetFromA ->
                    val oppositeEndA = if (midpoint1.pointA == offsetFromA.location) offsetFromA.target else offsetFromA.location
                    // just offsets generally, not guaranteed to be joining two midpoint targets
                    extentNodesWithOffsets[oppositeEndA]
                        ?.find { candidate ->
                            val oppositeEndB = if (oppositeEndA == candidate.pointA) candidate.pointB else candidate.pointA
                            offsetsFromPointB.any { it.location == oppositeEndB || it.target == oppositeEndB }
                        }
                        ?.also { midpoint2 ->
                            val hasOffset = offsetNodes[midpoint1.location]?.any { it.target == midpoint2.location || it.location == midpoint2.location } ?: false
                            if (!hasOffset) {
                                val direction = if (offsetFromA.location == midpoint1.pointA) 1 else -1
                                val offset = Instruction.Offset(midpoint1.location, offsetFromA.colOffset * direction, offsetFromA.rowOffset * direction, midpoint2.location)
                                nonFixedPointRules.add(offset).also { changed = true }
                                offsetNodes.computeIfAbsent(midpoint1.location) { ArrayList() }.add(offset)
                                offsetNodes.computeIfAbsent(midpoint2.location) { ArrayList() }.add(offset)
                            }
                        }
                }
            }
        }
    } while (changed && "X" !in fixedPointRules)

    if (PRINT_DOT_OUTPUT) {
        println("digraph {")
        println("overlap = false; node [shape=rectangle];")
        println("\"X\" [color=red,style=filled];")
        nonFixedPointRules.forEach { nonFixed ->
            when (nonFixed) {
                is Instruction.Fixed -> throw IllegalStateException()
                is Instruction.Offset -> println("\"${nonFixed.location}\" -> \"${nonFixed.target}\" [label=\"+\"];")
                is Instruction.Midpoint -> {
                    println("\"${nonFixed.location}\" -> \"${nonFixed.pointA}\" [label=\"A\"];")
                    println("\"${nonFixed.location}\" -> \"${nonFixed.pointB}\" [label=\"B\"];")
                }
            }
        }
        fixedPointRules.keys.forEach { name -> if (name != "X") println("\"$name\" [color=yellow,style=filled];") }
        println("}")
    }

    val x = fixedPointRules["X"]!!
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
