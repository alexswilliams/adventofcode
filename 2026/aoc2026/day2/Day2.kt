package aoc2026.day2

import common.*

private val puzzle = loadFiles("aoc2026/day2", "input.txt").single()

internal fun main() {
    Day2.assertCorrect()
    benchmark { part1(puzzle) } // 45.8µs
    benchmark { part2(puzzle) } // 16.2µs
}

internal object Day2 : Challenge {
    override fun assertCorrect() {
        check(16, "P1 Example 'obbvb'") { part1("obbvb") }
        check(11, "P1 Example 'roygbv'") { part1("roygbv") }
        check(30, "P1 Example 'vbgyor'") { part1("vbgyor") }
        check(35, "P1 Example 'vvvvvv'") { part1("vvvvvv") }
        check(3604, "P1 Puzzle") { part1(puzzle) }

        check(32, "P2 Example 'rybryb'") { part2("rybryb") }
        check(33, "P2 Example 'vrvbvg'") { part2("vrvbvg") }
        check(55, "P2 Example 'groovyyoyo'") { part2("groovyyoyo") }
        check(103, "P2 Example 'roygbvroygbvroygbv'") { part2("roygbvroygbvroygbv") }
        check(5965, "P2 Puzzle") { part2(puzzle) }
    }
}


private val TRAVEL_DISTANCES = mapOf('r' to 0, 'o' to 1, 'y' to 2, 'g' to 3, 'b' to 4, 'v' to 5)

private fun part1(input: String): Int =
    ("r$input").mapTo(ArrayList(input.length + 1)) { TRAVEL_DISTANCES[it]!! }
        .zipWithNext { current, next -> next - current + (if (next <= current) 6 else 0) }
        .sum()


// This is the order repeated twice, reversed.  You can always start at the current colour and take a run
// of 5 more colours.  This pre-sorts the colours to try subsequently into priority order.
// The offset after the current colour is the "penalty" from a perfect stride distance of 6 (e.g. r->b has
// penalty 2, so would only add (6-2)=4).
private const val REVERSED_COLOUR_ORDER = "vbgyorvbgyor"

private fun part2(input: String): Int {
    val frequencies = input.frequency2()
    val coloursInInput = frequencies.map { it.first }

    fun sumDistance(
        thisColour: Char,
        coloursUsed: MutableList<Char> = ArrayList(),
        total: Int = 0
    ): Int {
        if (coloursUsed.size == coloursInInput.size) return total

        val startIndex = REVERSED_COLOUR_ORDER.indexOf(thisColour)
        val nextColourIndex = REVERSED_COLOUR_ORDER.indexOfFirst(startIndex) { it in coloursInInput && it !in coloursUsed } - startIndex
        val nextColour = REVERSED_COLOUR_ORDER[startIndex + nextColourIndex]
        val nextColourFrequency = frequencies.first { it.first == nextColour }.second
        coloursUsed.add(nextColour)

        return sumDistance(
            thisColour = nextColour,
            coloursUsed = coloursUsed,
            // The total steps taken for this colour is (steps needed to transition INTO the colour) + (6 * the number of repetitions of that colour)
            // where "repetitions" is (frequency-1).
            total = total + (6 - nextColourIndex) + (nextColourFrequency - 1) * 6
        )
    }

    return sumDistance('r')
}
