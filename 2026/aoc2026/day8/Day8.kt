package aoc2026.day8

import common.*
import kotlin.math.*

private val example = loadFilesToLines("aoc2026/day8", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day8", "input.txt").single()

internal fun main() {
    Day8.assertCorrect()
    benchmark { part1(puzzle) } // 3.8µs
    benchmark { part2(puzzle) } // 2.3µs
}

internal object Day8 : Challenge {
    override fun assertCorrect() {
        check("dceacbed", "P1 Example") { part1(example) }
        check("nqjbhnscjqmhnqjb", "P1 Puzzle") { part1(puzzle) }

        check("edebcaac", "P2 Example") { part2(example) }
        check("scjjqnhmqsjbhmqs", "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): String {
    return deriveString(
        start = input[1].substringAfterLast(' ').toLong(),
        len = input[2].substringAfterLast(' ').toInt(),
        seed = input[0].substringAfter(' ')
    )
}

private fun part2(input: List<String>): String {
    return deriveString(
        start = input[1].substringAfterLast(' ').toLong() + 100_000_000_000_000L,
        len = input[2].substringAfterLast(' ').toInt(),
        seed = input[0].substringAfter(' ')
    )
}

private fun deriveString(start: Long, len: Int, seed: String): String {
    return buildString {
        ((start - 1)..(start + len - 2)).forEach { targetIndex ->
            var index = targetIndex
            do {
                val indexAfterSeed = index - seed.length
                val rowThatIndexIsOn = row(indexAfterSeed)
                val indexAtStartOfRow = rowThatIndexIsOn * (rowThatIndexIsOn - 1) / 2
                val distanceIntoRow = indexAfterSeed - indexAtStartOfRow
                val nextRowEnd = 2 * (rowThatIndexIsOn - 1)
                index = nextRowEnd - distanceIntoRow
            } while (index >= seed.length)
            append(seed[index.toInt()])
        }
    }
}

private fun row(target: Long) =
    ((-1.0 + sqrt((1 + 8 * target).toDouble())) / 2.0).toLong() + 1
