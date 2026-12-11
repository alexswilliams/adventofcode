package aoc2026.day11

import common.*

private val example = loadFilesToLines("aoc2026/day11", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day11", "input.txt").single()

internal fun main() {
    Day11.assertCorrect()
    benchmark { part1(puzzle) } // 175.9µs
    benchmark(500) { part2(puzzle) } // 9.8ms
}

internal object Day11 : Challenge {
    override fun assertCorrect() {
        check(3545, "P1 Example") { part1(example) }
        check(5680816, "P1 Puzzle") { part1(puzzle) }

        check(40, "P2 Example") { part2(example) }
        check(170_447_164_030_312, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): Long {
    val instructions = parseInput(input)
    var acc = 2026L
    for (i in instructions) {
        acc = when (i) {
            is Instruction.Add -> acc + i.number
            is Instruction.AddIfGreaterThan -> if (acc > i.condition) acc + i.number else acc
            is Instruction.AddIfLessThan -> if (acc < i.condition) acc + i.number else acc
            is Instruction.Subtract -> i.number - acc
            is Instruction.SubtractIfGreaterThan -> if (acc > i.condition) i.number - acc else acc
            is Instruction.SubtractIfLessThan -> if (acc < i.condition) i.number - acc else acc
        }
    }
    return acc
}


private fun part2(input: List<String>): Long {
    val instructions = parseInput(input)
    var ranges = listOf(LongRange(2026, 2026))
    for (i in instructions.reversed()) {
        ranges = when (i) {
            is Instruction.Add -> ranges.map { longRange -> LongRange(longRange.first - i.number, longRange.last - i.number) }
            is Instruction.Subtract -> ranges.reversed().map { longRange -> LongRange(i.number - longRange.last, i.number - longRange.first) }

            is Instruction.SubtractIfLessThan -> mergeSort(
                ranges.coerceAtLeast(i.condition),
                ranges.coerceAtLeast(i.number - i.condition + 1).map { LongRange(i.number - it.last, i.number - it.first) }.asReversed()
            )

            is Instruction.SubtractIfGreaterThan -> mergeSort(
                ranges.coerceAtMost(i.condition),
                ranges.coerceAtMost(i.number - i.condition - 1).map { LongRange(i.number - it.last, i.number - it.first) }.asReversed()
            )

            is Instruction.AddIfLessThan -> mergeSort(
                ranges.coerceAtLeast(i.condition),
                ranges.coerceAtMost(i.number + i.condition - 1).map { LongRange(it.first - i.number, it.last - i.number) })

            is Instruction.AddIfGreaterThan -> mergeSort(
                ranges.coerceAtMost(i.condition),
                ranges.coerceAtLeast(i.number + i.condition + 1).map { LongRange(it.first - i.number, it.last - i.number) })
        }

        if (i !is Instruction.Add && i !is Instruction.Subtract)
            ranges = ranges.mergeAdjacentSortedLongRanges()
    }
    return ranges.sumOf { it.size }
}


private fun mergeSort(x: List<LongRange>, y: List<LongRange>): List<LongRange> {
    if (x.isEmpty()) return y
    if (y.isEmpty()) return x
    val z = ArrayList<LongRange>(x.size + y.size)
    val xIter = x.listIterator()
    val yIter = y.listIterator()
    var lastX = xIter.next()
    var lastY = yIter.next()
    while (true) {
        if (lastX.first <= lastY.first) {
            z.add(lastX)
            if (!xIter.hasNext()) {
                z.addAll(y.subList(yIter.previousIndex(), y.size))
                return z
            }
            lastX = xIter.next()
        } else {
            z.add(lastY)
            if (!yIter.hasNext()) {
                z.addAll(x.subList(xIter.previousIndex(), x.size))
                return z
            }
            lastY = yIter.next()
        }
    }
}


private sealed interface Instruction {
    data class Add(val number: Long) : Instruction
    data class Subtract(val number: Long) : Instruction
    data class AddIfGreaterThan(val number: Long, val condition: Long) : Instruction
    data class AddIfLessThan(val number: Long, val condition: Long) : Instruction
    data class SubtractIfGreaterThan(val number: Long, val condition: Long) : Instruction
    data class SubtractIfLessThan(val number: Long, val condition: Long) : Instruction
}

private fun parseInput(input: List<String>): List<Instruction> {
    return input.map { line ->
        when {
            line.matches(Regex("acc = acc \\+ -?\\d+")) -> Instruction.Add(line.toLongFromIndex(12))
            line.matches(Regex("acc = -?\\d+ - acc")) -> Instruction.Subtract(line.toLongFromIndex(6))
            line.matches(Regex("acc = acc \\+ -?\\d+ if acc > -?\\d+")) -> Instruction.AddIfGreaterThan(line.toLongFromIndex(12), line.toLongFromIndex(line.lastIndexOf(' ') + 1))
            line.matches(Regex("acc = acc \\+ -?\\d+ if acc < -?\\d+")) -> Instruction.AddIfLessThan(line.toLongFromIndex(12), line.toLongFromIndex(line.lastIndexOf(' ') + 1))
            line.matches(Regex("acc = -?\\d+ - acc if acc > -?\\d+")) -> Instruction.SubtractIfGreaterThan(line.toLongFromIndex(6), line.toLongFromIndex(line.lastIndexOf(' ') + 1))
            line.matches(Regex("acc = -?\\d+ - acc if acc < -?\\d+")) -> Instruction.SubtractIfLessThan(line.toLongFromIndex(6), line.toLongFromIndex(line.lastIndexOf(' ') + 1))
            else -> throw IllegalStateException("Could not parse $line")
        }
    }
}
