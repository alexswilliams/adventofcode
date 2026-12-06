package aoc2026.day6

import common.*
import common.Matrix3x3.Companion.Identity3x3
import common.Matrix3x3.Companion.ReflectX
import common.Matrix3x3.Companion.Rot90Acw
import common.Matrix3x3.Companion.translate

private val example = loadFilesToLines("aoc2026/day6", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day6", "input.txt").single()

internal fun main() {
    Day6.assertCorrect()
    benchmark { part1(puzzle) } // 297.3µs
    benchmark { part2(puzzle) } // 524.0µs
}

internal object Day6 : Challenge {
    override fun assertCorrect() {
        check(6, "P1 Example") { part1(example) }
        check(1330, "P1 Puzzle") { part1(puzzle) }

        check("12,22", "P2 Example") { part2(example, Vector2(11, 20), Vector2(10, 22), Vector2(12, 20), 7) }
        check("35,54", "P2 Puzzle") { part2(puzzle) }
    }
}


// The middle of the top row is easy to find, as it has a known width.
// The rest of the column can be found by expanding the edges from each light, and working out which edge points downwards.
// You don't initially know which one points down, but because you start at the top row (and so the Left and Right lights
// are already known), you can use one of those to keep your orientation - "there must be a light to my left that has a common
// edge with the light that was to my left on the row above."
// I had to get out some pen and paper for this - first puzzle this year :).
// This also gives you a way of walking down a single column at a time, which given you already need to do this once, is useful for part 2.

private fun part1(input: List<String>): Int {
    val edgesFrom = parseInput(input)
    val topRow = findSide(edgesFrom.entries.first { (_, v) -> v.size == 2 }.key, edgesFrom)

    var thisLight = topRow[topRow.size / 2]
    var leftLight = topRow[topRow.size / 2 - 1]
    var previous: Int? = null
    repeat(topRow.size / 2) {
        val nextLight = edgesFrom[thisLight]!!.first {
            it != previous && it != leftLight &&
                    hasLightsInCommonExcluding(edgesFrom[leftLight]!!, edgesFrom[it]!!, excludedLight = thisLight)
        }
        leftLight = edgesFrom[leftLight]!!.first { it != thisLight && nextLight in edgesFrom[it]!! }
        previous = thisLight
        thisLight = nextLight
    }
    return thisLight
}


private fun part2(
    input: List<String>,
    expectedOne: Vector2 = Vector2(47, 30),
    expectedTwo: Vector2 = Vector2(29, 59),
    expectedThree: Vector2 = Vector2(56, 35),
    expectedTarget: Int = 2026
): String {
    val edgesFrom = parseInput(input)
    val topRow = findSide(edgesFrom.entries.first { (_, v) -> v.size == 2 }.key, edgesFrom)
    val leftSide = findSide(topRow[0], edgesFrom, avoidingLight = topRow[1])
    val state = State()

    leftSide.forEachIndexed { index, i -> state.update(i, index, 0, expectedTarget) }

    columnScan@ for (column in 1..topRow.lastIndex) {
        var thisLight = topRow[column]
        var leftLight = topRow[column - 1]
        var previous: Int? = null
        state.update(thisLight, 0, column, expectedTarget)
        (1..leftSide.lastIndex).forEach { row ->
            val nextLight = edgesFrom[thisLight]!!.first {
                it != previous && it != leftLight &&
                        hasLightsInCommonExcluding(edgesFrom[leftLight]!!, edgesFrom[it]!!, excludedLight = thisLight)
            }
            state.update(nextLight, row, column, expectedTarget)
            if (!state.hasMissingStates()) break@columnScan
            leftLight = edgesFrom[leftLight]!!.first { it != thisLight && nextLight in edgesFrom[it]!! }
            previous = thisLight
            thisLight = nextLight
        }
    }

    // Rather than moving the grid around, you can transform the coordinates from the discovered space into the one defined in the problem.
    // There are 8 orientations for the grid (as-is, reflected, rotated 90/180/270, reflected+rotated 90/180/270) - each of these is easily expressed with
    // a sequence of known-in-advance matrix multiplications, followed by a translation specific to the situation after the base pipeline runs.
    val transformation = ALL_BASE_TRANSFORMS.firstNotNullOf { baseTransformation ->
        val fullTransform = translate(expectedOne - (baseTransformation * state.one!!)) * baseTransformation
        if (fullTransform * state.two!! == expectedTwo && fullTransform * state.three!! == expectedThree) fullTransform else null
    }
    return (transformation * state.target!!).toString()
}


private data class State(var one: Vector2? = null, var two: Vector2? = null, var three: Vector2? = null, var target: Vector2? = null) {
    fun hasMissingStates(): Boolean = (one == null || two == null || three == null || target == null)
    fun update(thisLight: Int, row: Int, column: Int, expectedTarget: Int) {
        when (thisLight) {
            1 -> one = Vector2(row, column)
            2 -> two = Vector2(row, column)
            3 -> three = Vector2(row, column)
            expectedTarget -> target = Vector2(row, column)
        }
    }
}

private fun hasLightsInCommonExcluding(lightsA: List<Int>, lightsB: List<Int>, excludedLight: Int): Boolean =
    lightsA.any { it != excludedLight && it in lightsB }


private val ALL_BASE_TRANSFORMS: List<Matrix3x3> = listOf(
    Identity3x3,
    ReflectX * Identity3x3,
    Rot90Acw * Identity3x3,
    Rot90Acw * Rot90Acw * Identity3x3,
    Rot90Acw * Rot90Acw * Rot90Acw * Identity3x3,
    Rot90Acw * ReflectX * Identity3x3,
    Rot90Acw * Rot90Acw * ReflectX * Identity3x3,
    Rot90Acw * Rot90Acw * Rot90Acw * ReflectX * Identity3x3,
)


private fun findSide(
    chosenCorner: Int,
    edgesFrom: Map<Int, List<Int>>,
    avoidingLight: Int? = null,
): List<Int> = buildList {
    add(chosenCorner)
    var thisLight = chosenCorner
    var previousLight: Int? = 0
    do {
        val edgeLight = edgesFrom[thisLight]!!.first { candidate -> candidate != previousLight && candidate != avoidingLight && edgesFrom[candidate]!!.size <= 3 }
        add(edgeLight)
        previousLight = thisLight
        thisLight = edgeLight
    } while (edgesFrom[thisLight]!!.size > 2)
}


private fun parseInput(input: List<String>): Map<Int, List<Int>> =
    buildMap<Int, MutableList<Int>> {
        input.forEach { line ->
            val source = line.toIntFromIndex(0)
            val sourceList = computeIfAbsent(source) { _ -> ArrayList(4) }
            line.splitForEachRange(",", line.indexOf('-') + 1) { line, start, _ ->
                val targetAsInt: Int = line.toIntFromIndex(start)
                val targetList = computeIfAbsent(targetAsInt) { _ -> ArrayList(4) }
                // Confirmed while building: each edge only appears once in the input list, so no de-duplication needed
                targetList.add(source)
                sourceList.add(targetAsInt)
            }
        }
    }
