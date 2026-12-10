package aoc2026.day10

import common.*
import kotlinx.coroutines.*
import kotlin.math.*

private val example = loadFiles("aoc2026/day10", "example.txt").single().split("\n\n").map { it.linesAsCharArrays() }
private val puzzle = loadFiles("aoc2026/day10", "input.txt").single().split("\n\n").map { it.linesAsCharArrays() }

internal fun main() {
    Day10.assertCorrect()
    benchmark { part1(puzzle) } // 157.5µs
    benchmark(100) { part2(puzzle) } // 125.4ms
}

internal object Day10 : Challenge {
    override fun assertCorrect() {
        check(48_384, "P1 Example") { part1(example) }
        check(40_356_020_224, "P1 Puzzle") { part1(puzzle) }

        check(21 * 16 * 34, "P2 Example") { part2(example) }
        check(775_617_024, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<Grid>): Long {
    return input.map { grid ->
        // pruning dead ends would make this quicker, but would also modify the grid which breaks part 2 (it's mutable and shared between parts), and i cba to fix that :)
        val allRobots = grid.allLocationOf('@')
        val allShelters = grid.allLocationOf('S')

        allRobots.sumOf { robotStart ->
            aStar(robotStart, grid, allShelters).toLong()
        }
    }.product()
}

private fun part2(input: List<Grid>): Long {
    return runBlocking(Dispatchers.Default) {
        input.map { grid ->
            // can't fill dead ends, as they can be used to anchor robots while other robots move
            val allRobots = grid.allLocationOf('@')
            val allShelters = grid.allLocationOf('S')
            async { aStarWithMaxDistanceHeuristic(allRobots, allShelters, grid).toLong() }
        }.awaitAll().product()
    }
}


private val DIRECTIONS = listOf<(Location1616) -> Location1616>(Location1616::minusRow, Location1616::plusRow, Location1616::minusCol, Location1616::plusCol)

private fun aStarWithMaxDistanceHeuristic(allRobots: List<Location1616>, allShelters: List<Location1616>, grid: Grid): Int {
    val distancesToShelter = recordDistancesFromShelter(grid, allShelters)

    val work = TreeQueue<Pair<List<Location1616>, Int>> { locs -> locs.first.maxOf { distancesToShelter.at(it) } }.apply { offer(allRobots to 0, weight = 0) }
    val visitedStates = HashMap<List<Location1616>, Int>().apply { put(allRobots, 0) }
    do {
        val (robotLocations, distanceSoFar) = work.poll() ?: throw Error("All routes explored with no solution")
        if (robotLocations == allShelters)
            return distanceSoFar

        for (transform in DIRECTIONS) {
            val newLocations = buildList { robotLocations.forEach { oldLoc -> add(transform(oldLoc).let { if (grid.at(it) == '#') oldLoc else it }) } }
            if ((visitedStates[newLocations] ?: Int.MAX_VALUE) > distanceSoFar + 1) {
                visitedStates[newLocations] = distanceSoFar + 1; work.offer(newLocations to distanceSoFar + 1, distanceSoFar + 1)
            }
        }
    } while (true)
}

private fun recordDistancesFromShelter(grid: Grid, allShelters: List<Location1616>): Array<IntArray> {
    val neighbours = IntArray(4)
    val distanceWork = TreeQueue<Location1616>().apply { allShelters.forEach { offer(it, 0) } }
    val distancesToShelter = Array(grid.height) { IntArray(grid.width) { Int.MAX_VALUE } }.apply { allShelters.forEach { set(it, 0) } }
    while (true) {
        val (distance, loc) = distanceWork.pollEntry() ?: break
        for (n in neighboursOf(loc, grid, '#', neighbours)) {
            if (n != -1 && distancesToShelter.at(n) == Int.MAX_VALUE) {
                distancesToShelter.set(n, distance + 1)
                distanceWork.offer(n, distance + 1)
            }
        }
    }
    return distancesToShelter
}

private fun aStar(robotStart: Location1616, grid: Grid, allShelters: List<Location1616>): Int {
    val heap = TreeQueue<Location1616>() { manhattan(it, robotStart) }
    val shortestPath = Array(grid.height) { IntArray(grid.width) { Int.MAX_VALUE - grid.height - grid.width * 4 } }
    allShelters.forEach {
        shortestPath.set(it, 0)
        heap.offer(it, weight = 0)
    }

    val neighbours = IntArray(4)
    while (true) {
        val u = heap.poll() ?: throw Error("All routes explored with no solution")
        val distanceToU = shortestPath.at(u)
        if (u == robotStart) return distanceToU

        for (n in neighboursOf(u, grid, '#', neighbours)) {
            if (n == -1) continue
            val originalDistance = shortestPath.at(n)
            if (distanceToU + 1 < originalDistance) {
                heap.offerOrReposition(n, originalDistance, distanceToU + 1)
                shortestPath.set(n, distanceToU + 1)
            }
        }
    }
}

private fun manhattan(t1: Location1616, t2: Location1616) =
    (t1.row() - t2.row()).absoluteValue +
            (t1.col() - t2.col()).absoluteValue
