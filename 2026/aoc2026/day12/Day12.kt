package aoc2026.day12

import common.*

private val example = loadFilesToLines("aoc2026/day12", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day12", "input.txt").single()

/*
 I CAN SEE WHAT I NEED TO DO, BUT I VALUE MY TIME IN THE REAL WORLD TOO MUCH TO DO IT
 */

internal fun main() {
    Day12.assertCorrect()
    benchmark { part1(puzzle) } // µs
    benchmark { part2(puzzle) } // µs
}

internal object Day12 : Challenge {
    override fun assertCorrect() {
        check(0, "P1 Example") { part1(example) }
        check(0, "P1 Puzzle") { part1(puzzle) }

        check(0, "P2 Example") { part2(example) }
        check(0, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): Int = 0

private fun part2(input: List<String>): Int = 0
