package aoc2026.day4

import common.*

private val examples = loadFilesToLines("aoc2026/day4", "example1.txt", "example2.txt")
private val puzzle = loadFilesToLines("aoc2026/day4", "input.txt").single()

internal fun main() {
    Day4.assertCorrect()
    benchmark { part1(puzzle) } // 732.3µs
    benchmark { part2(puzzle) } // 822.5µs
}

internal object Day4 : Challenge {
    override fun assertCorrect() {
        check(16, "P1 Example") { part1(examples[0]) }
        check(8101, "P1 Puzzle") { part1(puzzle) }

        check(16, "P2 Example") { part2(examples[1]) }
        check(1628, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): Int =
    input.sumOf { line ->
        val lettersByIndex = line.withIndex().filterNot { it.value == '?' }.associateBy({ it.index }) { it.value }
        (1..line.length).first { stride -> // You don't have to find the actual repeating string, just its length...
            lettersByIndex.entries.all { (index, targetChar) ->
                // For each non-? letter, when you iterate the rest of the string at multiples of the pattern length,
                // ensure that, you only encounter that same letter, or ?.
                IntProgression.fromClosedRange(index, line.length + 1, stride)
                    .all { testIndex ->
                        val testChar = lettersByIndex[testIndex]
                        testChar == null || testChar == targetChar
                    }
            }
        }
    }

private fun part2(input: List<String>): Int =
    part1(listOf(input.joinToString("")))
