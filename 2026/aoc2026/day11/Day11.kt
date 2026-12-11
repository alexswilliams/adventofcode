package aoc2026.day11

import common.*

private val example = loadFilesToLines("aoc2026/day11", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day11", "input.txt").single()

internal fun main() {
    Day11.assertCorrect()
    benchmark { part1(puzzle) } // 197.3µs
    benchmark { part2(puzzle) } // 36s !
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
    instructions.reversed().forEachIndexed { index, i ->
        println(i)
        ranges = when (i) {
            is Instruction.Add -> ranges.map { longRange -> longRange.shiftedUpBy(-i.number) }
            is Instruction.Subtract -> ranges.map { longRange -> LongRange(i.number - longRange.last, i.number - longRange.first) }

            is Instruction.SubtractIfLessThan -> {
                val locationsAboveOrEqualToCutoff = ranges.filter { it.last >= i.condition }.map { it.coerceAtLeast(i.condition) }
                val locationsAboveShiftLessCutoff = ranges.filter { it.last >= i.number - i.condition + 1 }.map { it.coerceAtLeast(i.number - i.condition + 1) }
                val transformed = locationsAboveShiftLessCutoff.map { LongRange(i.number - it.last, i.number - it.first) }
                locationsAboveOrEqualToCutoff + transformed
            }

            is Instruction.SubtractIfGreaterThan -> {
                val locationsBelowOrEqualToCutoff = ranges.filter { it.first <= i.condition }.map { it.coerceAtMost(i.condition) }
                val locationsBelowShiftLessCutoff = ranges.filter { it.first <= i.number - i.condition - 1 }.map { it.coerceAtMost(i.number - i.condition - 1) }
                val transformed = locationsBelowShiftLessCutoff.map { LongRange(i.number - it.last, i.number - it.first) }
                locationsBelowOrEqualToCutoff + transformed
            }

            is Instruction.AddIfLessThan -> {
                val locationsAboveOrEqualToCutoff = ranges.filter { it.last >= i.condition }.map { it.coerceAtLeast(i.condition) }
                val locationsBelowShiftPlusCutoff = ranges.filter { it.first <= i.number + i.condition - 1 }.map { it.coerceAtMost(i.number + i.condition - 1) }
                val transformed = locationsBelowShiftPlusCutoff.map { LongRange(it.first - i.number, it.last - i.number) }
                locationsAboveOrEqualToCutoff + transformed
            }

            is Instruction.AddIfGreaterThan -> {
                val locationsBelowOrEqualToCutoff = ranges.filter { it.first <= i.condition }.map { it.coerceAtMost(i.condition) }
                val locationsAboveShiftPlusCutoff = ranges.filter { it.last >= i.number + i.condition + 1 }.map { it.coerceAtLeast(i.number + i.condition + 1) }
                val transformed = locationsAboveShiftPlusCutoff.map { LongRange(it.first - i.number, it.last - i.number) }
                locationsBelowOrEqualToCutoff + transformed
            }
        }
        ranges = ranges.mergeAdjacentLongRanges()
    }

    return ranges.sumOf { it.size }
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
