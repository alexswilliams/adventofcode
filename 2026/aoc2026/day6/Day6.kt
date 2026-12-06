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
    benchmark { part1(puzzle) } // 453.7µs
    benchmark { part2(puzzle) } // 980.5µs
}

internal object Day6 : Challenge {
    override fun assertCorrect() {
        check(6, "P1 Example") { part1(example) }
        check(1330, "P1 Puzzle") { part1(puzzle) }

        check("12,22", "P2 Example") { part2(example, Vector2(11, 20), Vector2(10, 22), Vector2(12, 20), 7) }
        check("35,54", "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): Int {
    val edgesFrom = parseInput(input)
    val topSide = findSide(edgesFrom.entries.first { (_, v) -> v.size == 2 }.key, edgesFrom)

    // Walk down the middle of the grid, using a known light to the left as a way to remain orientated.
    var rowMiddle = topSide[topSide.size / 2]
    var offsetFromMiddle = topSide[topSide.size / 2 - 1]
    var previousMiddle: Int? = null
    var count = topSide.size / 2
    while (count > 0) {
        val middleCandidates = edgesFrom[rowMiddle]!!.filter { it != previousMiddle && it != offsetFromMiddle }
        val offsetCandidates = edgesFrom[offsetFromMiddle]!!.filter { it != rowMiddle }
        val newMiddle = middleCandidates.first { middleCandidate -> edgesFrom[middleCandidate]!!.intersect(offsetCandidates).isNotEmpty() }
        val newOffset = offsetCandidates.first { offsetCandidate -> edgesFrom[offsetCandidate]!!.contains(newMiddle) }
        previousMiddle = rowMiddle
        rowMiddle = newMiddle
        offsetFromMiddle = newOffset
        count--
    }
    return rowMiddle
}

private fun part2(
    input: List<String>,
    expectedOne: Vector2 = Vector2(47, 30),
    expectedTwo: Vector2 = Vector2(29, 59),
    expectedThree: Vector2 = Vector2(56, 35),
    expectedTarget: Int = 2026
): String {
    val edgesFrom = parseInput(input)
    val topSide = findSide(edgesFrom.entries.first { (_, v) -> v.size == 2 }.key, edgesFrom)
    val leftSide = findSide(topSide[0], edgesFrom, topSide[1])
    val rightSide = findSide(topSide.last(), edgesFrom, topSide[topSide.lastIndex - 1])

    var one: Vector2? = null
    var two: Vector2? = null
    var three: Vector2? = null
    var target: Vector2? = null

    leftSide.forEachIndexed { index, i ->
        when (i) {
            1 -> one = Vector2(0, index)
            2 -> two = Vector2(0, index)
            3 -> three = Vector2(0, index)
            expectedTarget -> target = Vector2(0, index)
        }
    }
    rightSide.forEachIndexed { index, i ->
        when (i) {
            1 -> one = Vector2(topSide.lastIndex, index)
            2 -> two = Vector2(topSide.lastIndex, index)
            3 -> three = Vector2(topSide.lastIndex, index)
            expectedTarget -> target = Vector2(topSide.lastIndex, index)
        }
    }
    (1..<topSide.lastIndex).forEach { column ->
        var thisLight = topSide[column]
        var lightToLeft = topSide[column - 1]
        var previousLight: Int? = null
        var row = 1
        do {
            val nextCandidates = edgesFrom[thisLight]!!.filter { it != previousLight && it != lightToLeft }
            val leftCandidates = edgesFrom[lightToLeft]!!.filter { it != thisLight }
            val nextLight = nextCandidates.first { middleCandidate -> edgesFrom[middleCandidate]!!.intersect(leftCandidates).isNotEmpty() }
            val nextLeft = leftCandidates.first { offsetCandidate -> edgesFrom[offsetCandidate]!!.contains(nextLight) }

            when (nextLight) {
                1 -> one = Vector2(row, column)
                2 -> two = Vector2(row, column)
                3 -> three = Vector2(row, column)
                expectedTarget -> target = Vector2(row, column)
            }

            previousLight = thisLight
            thisLight = nextLight
            lightToLeft = nextLeft
            row++
        } while (row < leftSide.size && edgesFrom[thisLight]!!.size != 2 && (one == null || two == null || three == null || target == null))
    }

    val baseTransformations = listOf(
        Identity3x3,
        Rot90Acw * Identity3x3,
        Rot90Acw * Rot90Acw * Identity3x3,
        Rot90Acw * Rot90Acw * Rot90Acw * Identity3x3,
        Rot90Acw * ReflectX * Identity3x3,
        Rot90Acw * Rot90Acw * ReflectX * Identity3x3,
        Rot90Acw * Rot90Acw * Rot90Acw * ReflectX * Identity3x3,
    )

    val correctBaseTransformation = baseTransformations.first { pipeline ->
        val oneAfterPipeline = pipeline * one!!
        val translation = translate(expectedOne - oneAfterPipeline)
        val fullTransform = translation * pipeline
        assert(fullTransform * one == expectedOne)
        val actualTwo = fullTransform * two!!
        val actualThree = fullTransform * three!!

        actualTwo == expectedTwo && actualThree == expectedThree
    }

    val oneAfterPipeline = correctBaseTransformation * one!!
    val translation = translate(expectedOne - oneAfterPipeline)

    val actualTarget = translation * correctBaseTransformation * target!!

    return actualTarget.toString()
}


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
            val (source, rhs) = line.split('-', limit = 2)
            val sourceAsInt = source.toInt()
            val sourceList = computeIfAbsent(sourceAsInt) { _ -> ArrayList(4) }
            rhs.split(',').forEach { target ->
                val targetAsInt = target.toInt()
                val targetList = computeIfAbsent(targetAsInt) { _ -> ArrayList(4) }
                // Confirmed while building: each edge only appears once in the input list, so no de-duplication needed
                targetList.add(sourceAsInt)
                sourceList.add(targetAsInt)
            }
        }
    }
