package aoc2026.day1

import common.*

private val example = loadFilesToLines("aoc2026/day1", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day1", "input.txt").single()

internal fun main() {
    Day1.assertCorrect()
    benchmark { part1(puzzle) } // 92.2µs
    benchmark { part2(puzzle) } // 96.8µs
}

internal object Day1 : Challenge {
    override fun assertCorrect() {
        check(186276, "P1 Example") { part1(example) }
        check(84238448, "P1 Puzzle") { part1(puzzle) }

        check(193050, "P2 Example") { part2(example) }
        check(388672872, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): Int = input
    .groupingBy { it.toInt() }
    .eachCount()
    .entries
    .sortedByDescending { it.value }
    .let { it[0].key * it[1].key * it[2].key }

private fun part2(input: List<String>): Int = input
    .groupingBy { it.toInt() }
    .eachCount()
    .entries
    .sortedBy { it.value }
    .let { it[0].key * it[1].key * it[2].key }
