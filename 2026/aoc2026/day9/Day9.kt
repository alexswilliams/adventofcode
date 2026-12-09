package aoc2026.day9

import common.*

private val examples = loadFilesToGrids("aoc2026/day9", "example1.txt", "example2.txt", "example3.txt")
private val puzzle = loadFilesToGrids("aoc2026/day9", "input.txt").single()

internal fun main() {
    Day9.assertCorrect()
    benchmark { part1(puzzle) } // 457.9µs
    benchmark { part2(puzzle) } // µs
}

internal object Day9 : Challenge {
    override fun assertCorrect() {
        check(290_521, "P1 Example 1") { part1(examples[0]) }
        check(50_104, "P1 Example 2") { part1(examples[1]) }
        check(1_853_455, "P1 Example 3") { part1(examples[2]) }
        check(7_972_978_718, "P1 Puzzle") { part1(puzzle) }

        check(662985, "P2 Example 1") { part2(examples[0]) }
        check(2663193, "P2 Example 2") { part2(examples[2]) }
        check(0, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: Grid): Long {
    val brokenTraces = input.allLocationOf('.').toMutableSet()

    val tracesFixed = HashSet<Location1616>()
    do {
        // This might be more efficient as an edge-eating flood-fill, as it keeps each iteration to precisely the nodes to check
        tracesFixed.clear()
        brokenTraces.forEach { location ->
            input.deriveNewConnection(location)?.also { newConnection ->
                input.set(location, newConnection)
                tracesFixed.add(location)
            }
        }
        brokenTraces.removeAll(tracesFixed)
    } while (tracesFixed.isNotEmpty())

    return costToPrintBoard(input)
}

private fun costToPrintBoard(input: Grid): Long = input.mapCartesianNotNull { row, col, char ->
    (1 + row + col * 1000L) * when (char) {
        '|' -> 2
        '-' -> 3
        'F' -> 5
        '7' -> 7
        'L' -> 11
        'J' -> 13
        else -> 0
    }
}.sum()

private fun part2(input: Grid): Long {
    part1(input)
    println(input.render())
    return 0
}


private val CONNECTION_RULES = mapOf(
    // N, E, S, W (clockwise): 1 = connection, 0 = don't care / unknown
    listOf(1, 1, 0, 0) to 'L',
    listOf(0, 1, 1, 0) to 'F',
    listOf(0, 0, 1, 1) to '7',
    listOf(1, 0, 0, 1) to 'J',
    listOf(1, 0, 1, 0) to '|',
    listOf(0, 1, 0, 1) to '-',
)
private val BLOCKER_RULES = mapOf(
    // N, E, S, W (clockwise): 1 = blocker, 0 = don't care / unknown, ' ' indicates no solution, could also replace with '#'
    listOf(0, 0, 1, 1) to 'L',
    listOf(0, 1, 0, 1) to '|',
    listOf(0, 1, 1, 0) to 'J',
    listOf(0, 1, 1, 1) to ' ',
    listOf(1, 0, 0, 1) to 'F',
    listOf(1, 0, 1, 0) to '-',
    listOf(1, 0, 1, 1) to ' ',
    listOf(1, 1, 0, 0) to '7',
    listOf(1, 1, 0, 1) to ' ',
    listOf(1, 1, 1, 0) to ' ',
    listOf(1, 1, 1, 1) to ' ',
)

private fun Grid.deriveNewConnection(location: Location1616): Char? {
    when (location) { // corners
        0 by16 0 -> return 'F'
        0 by16 (width - 1) -> return '7'
        (height - 1) by16 0 -> return 'L'
        (height - 1) by16 (width - 1) -> return 'J'
    }
    val n = if (location.row() == 0) '#' else at(location.minusRow())
    val e = if (location.col() == width - 1) '#' else at(location.plusCol())
    val s = if (location.row() == height - 1) '#' else at(location.plusRow())
    val w = if (location.col() == 0) '#' else at(location.minusCol())

    val connections = listOf(
        if (n in listOf('F', '7', '|')) 1 else 0,
        if (e in listOf('7', 'J', '-')) 1 else 0,
        if (s in listOf('L', 'J', '|')) 1 else 0,
        if (w in listOf('L', 'F', '-')) 1 else 0
    )
    CONNECTION_RULES[connections]?.also { return it }
    val blockers = listOf(
        if (n !in listOf('F', '7', '|', '.')) 1 else 0,
        if (e !in listOf('7', 'J', '-', '.')) 1 else 0,
        if (s !in listOf('L', 'J', '|', '.')) 1 else 0,
        if (w !in listOf('L', 'F', '-', '.')) 1 else 0
    )
    BLOCKER_RULES[blockers]?.also { return it }
    return null
}

