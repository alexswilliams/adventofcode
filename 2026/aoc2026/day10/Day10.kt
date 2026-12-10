package aoc2026.day10

import common.*
import kotlinx.coroutines.*
import kotlin.math.*

private val example = loadFiles("aoc2026/day10", "example.txt").single().split("\n\n").map { it.linesAsCharArrays() }
private val puzzle = loadFiles("aoc2026/day10", "input.txt").single().split("\n\n").map { it.linesAsCharArrays() }

internal fun main() {
    Day10.assertCorrect()
    benchmark { part1(puzzle) } // 157.5µs
    benchmark { part2(puzzle) } // µs
}

internal object Day10 : Challenge {
    override fun assertCorrect() {
        check(48_384, "P1 Example") { part1(example) }
        check(40_356_020_224, "P1 Puzzle") { part1(puzzle) }

        check(21 * 16 * 34, "P2 Example") { part2(example) }
        check(-1, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<Grid>): Long {
    return input.map { grid ->
//        fillDeadEnds(grid)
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
            async { bfs(allRobots, allShelters, grid).toLong() }
        }.awaitAll().product()
    }
}

private fun bfs(allRobots: List<Location1616>, allShelters: List<Location1616>, grid: Grid): Int {
    val work = TreeQueue<List<Location1616>>().apply { offer(allRobots, weight = 0) }
    val visitedStates = HashSet<List<Location1616>>().apply { add(allRobots) }
    do {
        val (distanceSoFar, robotLocations) = work.pollEntry() ?: throw Error("All routes explored with no solution")

//        println("Robots at distance $distanceSoFar")
//        allRobots.forEach { grid.set(it, '.') }
//        robotLocations.forEach { grid.set(it, '@') }
//        println(grid.render())
//        robotLocations.forEach { grid.set(it, '.') }
//        allShelters.forEach { grid.set(it, 'S') }

        if (robotLocations == allShelters)
            return distanceSoFar.also { println("Found route with distance $it") }

        val up = buildList(robotLocations.size) { robotLocations.forEach { add(if (grid.at(it.minusRow()) != '#') it.minusRow() else it) } }
        val down = buildList(robotLocations.size) { robotLocations.forEach { add(if (grid.at(it.plusRow()) != '#') it.plusRow() else it) } }
        val left = buildList(robotLocations.size) { robotLocations.forEach { add(if (grid.at(it.minusCol()) != '#') it.minusCol() else it) } }
        val right = buildList(robotLocations.size) { robotLocations.forEach { add(if (grid.at(it.plusCol()) != '#') it.plusCol() else it) } }

        if (up !in visitedStates) {
            visitedStates.add(up); work.offer(up, distanceSoFar + 1)
        }
        if (down !in visitedStates) {
            visitedStates.add(down); work.offer(down, distanceSoFar + 1)
        }
        if (left !in visitedStates) {
            visitedStates.add(left); work.offer(left, distanceSoFar + 1)
        }
        if (right !in visitedStates) {
            visitedStates.add(right); work.offer(right, distanceSoFar + 1)
        }
    } while (true)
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
            val newDistance = distanceToU + 1
            if (newDistance < originalDistance) {
                heap.offerOrReposition(n, originalDistance, newDistance)
                shortestPath.set(n, newDistance)
            }
        }
    }
}

private fun manhattan(t1: Location1616, t2: Location1616) =
    (t1.row() - t2.row()).absoluteValue +
            (t1.col() - t2.col()).absoluteValue
