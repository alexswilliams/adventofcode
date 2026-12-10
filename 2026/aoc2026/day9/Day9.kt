package aoc2026.day9

import common.*
import kotlin.time.*

private val examples = loadFilesToGrids("aoc2026/day9", "example1.txt", "example2.txt", "example3.txt")
private val puzzle = loadFilesToGrids("aoc2026/day9", "input.txt").single()

internal fun main() {
    Day9.assertCorrect()
    benchmark { part1(puzzle) } // 381.3µs
    benchmark { part2Attempt3(puzzle) } // 3.3ms
}

internal object Day9 : Challenge {
    override fun assertCorrect() {
        check(290_521, "P1 Example 1") { part1(examples[0]) }
        check(50_104, "P1 Example 2") { part1(examples[1]) }
        check(1_853_455, "P1 Example 3") { part1(examples[2]) }
        check(7_972_978_718, "P1 Puzzle") { part1(puzzle) }

        check(662_985, "P2 Example 1") { part2Attempt3(examples[0]) }
        check(2_663_193, "P2 Example 2") { part2Attempt3(examples[2]) }
        check(8_699_919_838, "P2 Puzzle") { part2Attempt3(puzzle) }
    }
}


private fun part1(input: Grid): Long {
    val brokenTraces = input.allLocationOf('.').toMutableSet()
    val tracesFixed = HashSet<Location1616>()
    do {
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

private fun part2Attempt3(puzzle: Grid): Long {
    part1(puzzle)
    // Surround the input in a ##### border, so I don't have to think about out-of-bounds problems
    val grid = Grid(puzzle.height + 2) { row ->
        CharArray(puzzle.width + 2) { col ->
            if (row == 0 || col == 0 || row == puzzle.height + 1 || col == puzzle.width + 1) '#' else puzzle.at(row - 1 by16 col - 1)
        }
    }

    val brokenTraces = grid.allLocationOf('.').toMutableSet()
    val tracesFixed = HashSet<Location1616>()
    do {
        tracesFixed.clear()
        brokenTraces.forEach { location ->
            val exactConnection = grid.deriveNewConnection(location)
            if (exactConnection != null) {
                grid.set(location, exactConnection)
                tracesFixed.add(location)
            } else {

                fun traceToOtherEnd(loc: Location1616, prev: Location1616): Location1616 {
                    var t = loc
                    var p = prev
                    do {
                        val n = nextLocation(grid, t, p)
                        p = t
                        t = n
                    } while (grid.at(t) != '.')
                    return t
                }

                val n = grid.at(location.minusRow())
                val e = grid.at(location.plusCol())
                val s = grid.at(location.plusRow())
                val w = grid.at(location.minusCol())

                val isConnectedN = n in "|F7"
                val isConnectedE = e in "-J7"
                val isConnectedS = s in "|JL"
                val isConnectedW = w in "-LF"

                val otherEndOfN = if (isConnectedN) traceToOtherEnd(location.minusRow(), location) else null
                val otherEndOfE = if (isConnectedE) traceToOtherEnd(location.plusCol(), location) else null
                val otherEndOfS = if (isConnectedS) traceToOtherEnd(location.plusRow(), location) else null
                val otherEndOfW = if (isConnectedW) traceToOtherEnd(location.minusCol(), location) else null

                val blocked = listOfNotNull(otherEndOfN, otherEndOfE, otherEndOfS, otherEndOfW)

                val isBlockedN = n !in ".|F7" || location.minusRow() in blocked
                val isBlockedE = e !in ".-J7" || location.plusCol() in blocked
                val isBlockedS = s !in ".|JL" || location.plusRow() in blocked
                val isBlockedW = w !in ".-LF" || location.minusCol() in blocked

                val code = (if (isBlockedN) 8 else 0) + (if (isBlockedE) 4 else 0) + (if (isBlockedS) 2 else 0) + (if (isBlockedW) 1 else 0)
                BLOCKER_RULES[code].also {
                    if (it.code > 0) {
                        grid.set(location, it)
                        tracesFixed.add(location)
                    }
                }
            }
        }
        brokenTraces.removeAll(tracesFixed)
    } while (tracesFixed.isNotEmpty())

    return costToPrintBoard(grid.subGrid(1, 1, grid.width - 2, grid.height - 2))
}


private fun part2Attempt2(puzzle: Grid): Long {
    part1(puzzle)
    val numberOfHashes = puzzle.countLocationsOf('#')
    val expectedPathLength = puzzle.height * puzzle.width - numberOfHashes
    // Surround the input in a ##### border, so I don't have to think about out-of-bounds problems
    val grid = Grid(puzzle.height + 2) { row ->
        CharArray(puzzle.width + 2) { col ->
            if (row == 0 || col == 0 || row == puzzle.height + 1 || col == puzzle.width + 1) '#' else puzzle.at(row - 1 by16 col - 1)
        }
    }

    // Find a chain of three traces - one can be `start`, one can be `previous` (to give direction), and one can be `tail` - e.g. S-P-T
    val arbitraryStart = grid.firstLocationWhereOrNull { row, col, char ->
        val start = row by16 col
        if (char in ".#") return@firstLocationWhereOrNull false
        val next = nextLocation(grid, start, start.plusRow())
        val prev = nextLocation(grid, start, nextLocation(grid, start, start.plusRow()))
        grid.at(next) !in ".#" && grid.at(prev) !in ".#"
    } ?: throw IllegalStateException()
    val start = nextLocation(grid, arbitraryStart, arbitraryStart.plusRow())
    val initialTail = nextLocation(grid, arbitraryStart, nextLocation(grid, arbitraryStart, arbitraryStart.plusRow()))

    fun walkSnakeTail(initialSnakeTail: Location1616, previousSnakeTail: Location1616): Location1616 {
        var snakeEnd = initialSnakeTail
        var snakePrevEnd = previousSnakeTail
        do {
            val nextSnakeEnd = nextLocation(grid, snakeEnd, snakePrevEnd)
            snakePrevEnd = snakeEnd
            snakeEnd = nextSnakeEnd
        } while (grid.at(snakeEnd) != '.') // no need to check for loops, the puzzle is unsolved at this point.
        return snakePrevEnd
    }

    val snakeTail = walkSnakeTail(initialTail, arbitraryStart)
    println("Snake Tail is at ${snakeTail.render()}")
    var longestChainSoFar = 0

    fun searchForPath(now: Location1616, prev: Location1616, pathLength: Int): Boolean {
//        printGrid(grid)

        if (now == start && pathLength == expectedPathLength) return true
        if (pathLength > expectedPathLength) throw IllegalStateException("Path length too long")
        if (now == start && pathLength > 1) return false // path was a loop, but too short

        if (pathLength > longestChainSoFar) {
            longestChainSoFar = pathLength
            println("${Clock.System.now()} New longest chain: $longestChainSoFar")
        }

        val originalTrace = grid.at(now)

        if (originalTrace != '.') {

            var xHere = now
            var xPrev = prev
            var skipped = 0
            do {
                val nextLoc = nextLocation(grid, xHere, xPrev)
                skipped++
                xPrev = xHere
                xHere = nextLoc
            } while (xHere != now && xHere != start && grid.at(xHere) != '.')

            return if (xHere == now) false//.also { println("Tried to skip, found a loop") }
            else searchForPath(xHere, xPrev, pathLength + skipped)//.also { println("Skipped to ${xHere.render()}") }

        } else {

            val n = grid.at(now.minusRow())
            val e = grid.at(now.plusCol())
            val s = grid.at(now.plusRow())
            val w = grid.at(now.minusCol())
            val isConnectedN = n in "|F7"
            val isConnectedE = e in "-J7"
            val isConnectedS = s in "|JL"
            val isConnectedW = w in "-LF"
            val isBlockedN = n !in ".|F7"
            val isBlockedE = e !in ".-J7"
            val isBlockedS = s !in ".|JL"
            val isBlockedW = w !in ".-LF"

            for (guess in "|-JFL7") {
                val isValid = when (guess) {
                    '|' -> !isBlockedN && !isBlockedS && !isConnectedE && !isConnectedW
                    '-' -> !isBlockedE && !isBlockedW && !isConnectedN && !isConnectedS
                    'L' -> !isBlockedN && !isBlockedE && !isConnectedS && !isConnectedW
                    'F' -> !isBlockedE && !isBlockedS && !isConnectedW && !isConnectedN
                    '7' -> !isBlockedS && !isBlockedW && !isConnectedN && !isConnectedE
                    'J' -> !isBlockedW && !isBlockedN && !isConnectedE && !isConnectedS
                    else -> throw IllegalStateException()
                }
                if (!isValid) continue

                grid.set(now, guess)
//                println("Guessing $guess for ${now.render()}")

                if (!areCliquesValid(grid, now, snakeTail)) {
                    grid.set(now, '.')
                    continue
                }

                val nextLoc = nextLocation(grid, now, prev)
                val success = searchForPath(nextLoc, now, pathLength + 1)

                if (success) return true
                else {
                    grid.set(now, '.')
                }
            }

            return false//.also { println("No routes worked for $possibleTraces") }
        }
    }

    val success = searchForPath(start, arbitraryStart, 0)
    if (!success) throw IllegalStateException()
    printGrid(grid)
    return costToPrintBoard(grid.subGrid(1, 1, grid.width - 2, grid.height - 2))
}

private val cliqueNeighboursArray = IntArray(4)
private val cliqueConnectors = LongArray(80)
private var latestPointer = 0
private fun addConnector(connector: Location1616, prev: Location1616) {
    cliqueConnectors[latestPointer++] = connector.toLong() or (prev.toLong() shl 32)
}

private fun clearConnectors() {
    latestPointer = 0
}

private fun markConnectorAsSeen(index: Int) {
    cliqueConnectors[index] = cliqueConnectors[index] or 0x1000_0000_0000_0000L
}

private fun areCliquesValid(grid: Grid, now: Location1616, snakeTail: Location1616): Boolean {
//    printGrid(grid)

    var result = true
    val neighbours = neighboursOf(now, grid, cliqueNeighboursArray)
    for (startPoint: Location1616 in neighbours) {
        if (startPoint == -1 || grid.at(startPoint) != '.') continue
        clearConnectors()

        fun countFromFlood(loc: Location1616): Int {
            grid.set(loc, '@') // creating sets is very slow - there's a big grid already allocated!

            val connectsN = grid.at(loc.minusRow()) in "|F7"
            val connectsE = grid.at(loc.plusCol()) in "-J7"
            val connectsS = grid.at(loc.plusRow()) in "|JL"
            val connectsW = grid.at(loc.minusCol()) in "-LF"

            if (connectsN) addConnector(loc.minusRow(), loc)
            if (connectsE) addConnector(loc.plusCol(), loc)
            if (connectsS) addConnector(loc.plusRow(), loc)
            if (connectsW) addConnector(loc.minusCol(), loc)

            var count = (if (connectsN) 1 else 0) + (if (connectsE) 1 else 0) + (if (connectsS) 1 else 0) + (if (connectsW) 1 else 0)

            if (grid.at(loc.minusRow()) == '.') count += countFromFlood(loc.minusRow())
            if (grid.at(loc.plusCol()) == '.') count += countFromFlood(loc.plusCol())
            if (grid.at(loc.plusRow()) == '.') count += countFromFlood(loc.plusRow())
            if (grid.at(loc.minusCol()) == '.') count += countFromFlood(loc.minusCol())

            return count
        }

        val connectedness = countFromFlood(startPoint)
//        println("Found clique with connectedness $connectedness")
        if (connectedness % 2 != 0) {
//            println("REJECTED Clique with connectedness $connectedness")
            result = false
            break
        }

        var terminatesOutsideSpace = false
        for (index in 0..latestPointer) {
            val connector = (cliqueConnectors[index] and 0xffff_ffff).toInt()
            val prevSpace = (cliqueConnectors[index] ushr 32 and 0x0fff_ffff).toInt()
            val matched = (cliqueConnectors[index] ushr 60) == 1L

            if (connector == snakeTail) {
                terminatesOutsideSpace = true // if it contains the end point, it's part of the only clique that's allowed to be "isolated"
                break
            }
            if (matched) continue
            var thisLoc = connector
            var prevLoc = prevSpace
            do {
                val nextLoc = nextLocation(grid, thisLoc, prevLoc)
                prevLoc = thisLoc
                thisLoc = nextLoc
            } while (grid.at(thisLoc) !in "@.")
            val matchingConnector = (0..latestPointer).find { (cliqueConnectors[it] ushr 32 and 0x0fff_ffff).toInt() == thisLoc && (cliqueConnectors[it] and 0xffff_ffff).toInt() == prevLoc }
            if (matchingConnector == null) {
                terminatesOutsideSpace = true
                break
            } else markConnectorAsSeen(matchingConnector)
        }
        if (!terminatesOutsideSpace) {
//            println("Found isolated clique with ${cliqueConnectors.size} connections")
//            printGrid(grid)
//            println()
            result = false
            break
        }
    }
    for (startPoint: Location1616 in neighbours) {
        if (startPoint == -1 || grid.at(startPoint) != '@') continue
        fun resetFlood(loc: Location1616) {
            grid.set(loc, '.')
            if (grid.at(loc.minusRow()) == '@') resetFlood(loc.minusRow())
            if (grid.at(loc.plusCol()) == '@') resetFlood(loc.plusCol())
            if (grid.at(loc.plusRow()) == '@') resetFlood(loc.plusRow())
            if (grid.at(loc.minusCol()) == '@') resetFlood(loc.minusCol())
        }
        resetFlood(startPoint)
    }
    return result
}


private fun part2(input: Grid): Long {
    part1(input)
//
//    val allEdgeConnectors = input.allLocationsWhere { row, col, char ->
//        char in listOf('|', '-', 'J', 'L', '7', 'F') && (
//                (char in "|JL" && row > 0 && input.at(row - 1 by16 col) == '.') ||
//                        (char in "-LF" && col < input.width - 1 && input.at(row by16 col + 1) == '.') ||
//                        (char in "|F7" && row < input.height - 1 && input.at(row + 1 by16 col) == '.') ||
//                        (char in "-7J" && col > 0 && input.at(row by16 col - 1) == '.')
//                )
//    }.toMutableSet()
//
//    val allSpaces = input.allLocationOf('.').toMutableSet()
//
//    val cliques = buildList {
//        while (allSpaces.isNotEmpty()) {
//            val edgeClique = mutableSetOf<Location1616>()
//            val spaceClique = mutableSetOf<Location1616>()
//            val work = ArrayDeque(listOf(allSpaces.first()))
//            do {
//                val thisSpace = work.removeFirst()
//                spaceClique.add(thisSpace)
//                if (thisSpace.minusRow() in allEdgeConnectors) edgeClique.add(thisSpace.minusRow())
//                if (thisSpace.minusCol() in allEdgeConnectors) edgeClique.add(thisSpace.minusCol())
//                if (thisSpace.plusRow() in allEdgeConnectors) edgeClique.add(thisSpace.plusRow())
//                if (thisSpace.plusCol() in allEdgeConnectors) edgeClique.add(thisSpace.plusCol())
//                if (thisSpace.row() > 0 && input.at(thisSpace.minusRow()) == '.' && thisSpace.minusRow() !in spaceClique) work.add(thisSpace.minusRow())
//                if (thisSpace.row() < input.height - 1 && input.at(thisSpace.plusRow()) == '.' && thisSpace.plusRow() !in spaceClique) work.add(thisSpace.plusRow())
//                if (thisSpace.col() > 0 && input.at(thisSpace.minusCol()) == '.' && thisSpace.minusCol() !in spaceClique) work.add(thisSpace.minusCol())
//                if (thisSpace.col() < input.width - 1 && input.at(thisSpace.plusCol()) == '.' && thisSpace.plusCol() !in spaceClique) work.add(thisSpace.plusCol())
//            } while (work.isNotEmpty())
//            add(edgeClique to spaceClique)
//            allSpaces.removeAll(spaceClique)
//        }
//    }.sortedBy { it.first.size }.toMutableList()

    val numberOfHashes = input.countLocationsOf('#')
    val expectedPathLength = input.height * input.width - numberOfHashes

    val start = input.locationOf('-')
//    val path = mutableListOf<Location1616>()
    var pathLength = 0
    var decisionDepth = 0

    fun walkForward(prevLoc: Location1616, thisLoc: Location1616): Boolean {
        if (pathLength > 1 && thisLoc == start && pathLength != expectedPathLength)
            return false // you've made a loop, but it's not complete
        if (pathLength == expectedPathLength)
            return true

//        if (thisLoc in path) {
//            printGrid(input)
//            throw IllegalStateException("Tried to add ${thisLoc.render()} to ${path.map { it.render() }}")
//        }
//        path.add(thisLoc)
        pathLength++

        if (input.at(thisLoc) == '.') {
            decisionDepth++

            val n = if (thisLoc.row() == 0) '#' else input.at(thisLoc.minusRow())
            val e = if (thisLoc.col() == input.width - 1) '#' else input.at(thisLoc.plusCol())
            val s = if (thisLoc.row() == input.height - 1) '#' else input.at(thisLoc.plusRow())
            val w = if (thisLoc.col() == 0) '#' else input.at(thisLoc.minusCol())
            val connectedDirections = (if (n in "|7F") 1 else 0) + (if (e in "-J7") 1 else 0) + (if (s in "|JL") 1 else 0) + (if (w in "-LF") 1 else 0)
            val blockedDirections = (if (n !in ".|7F") 1 else 0) + (if (e !in ".-J7") 1 else 0) + (if (s !in ".|JL") 1 else 0) + (if (w !in ".-LF") 1 else 0)
            if (connectedDirections >= 3 || blockedDirections >= 3) {
                pathLength--
                decisionDepth--
                return false
            }

            val singleMatch = input.deriveNewConnection(thisLoc)
            if (singleMatch != null) {
                input.set(thisLoc, singleMatch)

                val brokenTraces = input.allLocationOf('.').toMutableSet()
                val allTracesFixed = HashSet<Location1616>()
                val tracesFixed = HashSet<Location1616>()
                do {
                    tracesFixed.clear()
                    brokenTraces.forEach { location ->
                        input.deriveNewConnection(location)?.also { newConnection ->
                            input.set(location, newConnection)
                            tracesFixed.add(location)
                        }
                    }
                    brokenTraces.removeAll(tracesFixed)
                    allTracesFixed.addAll(tracesFixed)
                } while (tracesFixed.isNotEmpty())

                val wouldFormLoop = formsShortLoop(thisLoc, input, expectedPathLength)
                if (wouldFormLoop) {
                    allTracesFixed.forEach { input.set(it, '.') }
                    input.set(thisLoc, '.')
                    pathLength--
                    decisionDepth--
                    return false
                }
                val nextLoc = nextLocation(input, thisLoc, prevLoc)
                val success = walkForward(thisLoc, nextLoc)
                if (success) return true
                else {
                    allTracesFixed.forEach { input.set(it, '.') }
                    input.set(thisLoc, '.')
                    pathLength--
                    decisionDepth--
                    return false
                }
            } else {

                val canGoNorth = n in listOf('.', '|', '7', 'F')
                val canGoEast = e in listOf('.', '-', 'J', '7')
                val canGoSouth = s in listOf('.', '|', 'J', 'L')
                val canGoWest = w in listOf('.', '-', 'L', 'F')
                val possibleChars = when (prevLoc) {
                    thisLoc.minusRow() -> listOf(if (canGoSouth) '|' else 'X', if (canGoWest) 'J' else 'X', if (canGoEast) 'L' else 'X')
                    thisLoc.plusRow() -> listOf(if (canGoNorth) '|' else 'X', if (canGoWest) '7' else 'X', if (canGoEast) 'F' else 'X')
                    thisLoc.minusCol() -> listOf(if (canGoEast) '-' else 'X', if (canGoSouth) '7' else 'X', if (canGoNorth) 'J' else 'X')
                    thisLoc.plusCol() -> listOf(if (canGoWest) '-' else 'X', if (canGoNorth) 'L' else 'X', if (canGoSouth) 'F' else 'X')
                    else -> throw IllegalStateException()
                }.filterNot { it == 'X' }

                for (ch in possibleChars) {
                    input.set(thisLoc, ch)

                    if (decisionDepth < 20) {
                        println("  ".repeat(decisionDepth) + "Trying decision $ch from $possibleChars")
                    }

//                    println("Set location ${thisLoc.render()} to $ch")
//                    printGrid(
//                        input.subGrid(
//                            (thisLoc.row() - 3).coerceAtLeast(0),
//                            (thisLoc.col() - 3).coerceAtLeast(0),
//                            6.coerceAtMost(input.width - thisLoc.col() - 1),
//                            6.coerceAtMost(input.height - thisLoc.row() - 1)
//                        )
//                    )


                    val brokenTraces = input.allLocationOf('.').toMutableSet()
                    val allTracesFixed = HashSet<Location1616>()
                    val tracesFixed = HashSet<Location1616>()
                    do {
                        tracesFixed.clear()
                        brokenTraces.forEach { location ->
                            input.deriveNewConnection(location)?.also { newConnection ->
                                input.set(location, newConnection)
                                tracesFixed.add(location)
                            }
                        }
                        allTracesFixed.addAll(tracesFixed)
                        brokenTraces.removeAll(tracesFixed)
                    } while (tracesFixed.isNotEmpty())


//                    println("Filled in ${allTracesFixed.size} obvious matches")
//                    printGrid(
//                        input.subGrid(
//                            (thisLoc.row() - 3).coerceAtLeast(0),
//                            (thisLoc.col() - 3).coerceAtLeast(0),
//                            6.coerceAtMost(input.width - thisLoc.col() - 1),
//                            6.coerceAtMost(input.height - thisLoc.row() - 1)
//                        )
//                    )

                    val wouldFormLoop = formsShortLoop(thisLoc, input, expectedPathLength)
                    if (wouldFormLoop) {
//                        println("Would have looped")
                        allTracesFixed.forEach { input.set(it, '.') }
                        continue
                    }

                    val nextLoc = nextLocation(input, thisLoc, prevLoc)
                    val success = walkForward(thisLoc, nextLoc)
                    if (success) return true
                    allTracesFixed.forEach { input.set(it, '.') }
                }
                input.set(thisLoc, '.')
                pathLength--
                decisionDepth--
                return false
            }
        } else {

            var tempPrevLoc = prevLoc
            var tempThisLoc = thisLoc
            val subPath = ArrayList<Location1616>()
            do {
                val nextLoc = nextLocation(input, tempThisLoc, tempPrevLoc)
                if (nextLoc != start && input.at(nextLoc) != '.') subPath.add(nextLoc)
                tempPrevLoc = tempThisLoc
                tempThisLoc = nextLoc
            } while (tempThisLoc != thisLoc && tempThisLoc != start && input.at(tempThisLoc) != '.')
//            path.addAll(subPath)
            pathLength += subPath.size
            val success = walkForward(tempPrevLoc, tempThisLoc)
            if (success) return true
            else {
                pathLength -= subPath.size
                pathLength--
//                repeat(subPath.size + 1) { path.removeLast() }
                return false
            }
        }
    }

    walkForward(start.minusCol(), start)

    printGrid(input)
    return costToPrintBoard(input)
}

fun formsShortLoop(startLoc: Location1616, input: Grid, expectedPathLength: Int): Boolean {
    var prevLoc = startLoc.minusRow()
    var thisLoc = startLoc
    var walkLength = 0
    do {
        val nextLoc = nextLocation(input, thisLoc, prevLoc)
        prevLoc = thisLoc
        thisLoc = nextLoc
        walkLength++
    } while (input.at(thisLoc) != '.' && thisLoc != startLoc)
    if (walkLength == expectedPathLength) return false // this is a long loop!
    return thisLoc == startLoc
}

private fun nextLocation(input: Grid, thisLoc: Location1616, prevLoc: Location1616): Location1616 =
    when (input.at(thisLoc)) {
        '-' -> if (prevLoc == thisLoc.minusCol()) thisLoc.plusCol() else thisLoc.minusCol()
        '|' -> if (prevLoc == thisLoc.minusRow()) thisLoc.plusRow() else thisLoc.minusRow()
        'L' -> if (prevLoc == thisLoc.minusRow()) thisLoc.plusCol() else thisLoc.minusRow()
        'F' -> if (prevLoc == thisLoc.plusCol()) thisLoc.plusRow() else thisLoc.plusCol()
        '7' -> if (prevLoc == thisLoc.plusRow()) thisLoc.minusCol() else thisLoc.plusRow()
        'J' -> if (prevLoc == thisLoc.minusCol()) thisLoc.minusRow() else thisLoc.minusCol()
        else -> throw IllegalStateException("Asked for next location on character ${input.at(thisLoc)}").also { printGrid(input) }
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

private val CONNECTION_RULES = CharArray(16).apply {
    // N, E, S, W (clockwise): 1 = connection, 0 = don't care / unknown
    this[8 + 4 + 0 + 0] = 'L'
    this[0 + 4 + 2 + 0] = 'F'
    this[0 + 0 + 2 + 1] = '7'
    this[8 + 0 + 0 + 1] = 'J'
    this[8 + 0 + 2 + 0] = '|'
    this[0 + 4 + 0 + 1] = '-'
}
private val BLOCKER_RULES = CharArray(16).apply {
    // N, E, S, W (clockwise): 1 = blocker, 0 = don't care / unknown
    this[0 + 0 + 2 + 1] = 'L'
    this[0 + 4 + 0 + 1] = '|'
    this[0 + 4 + 2 + 0] = 'J'
    this[8 + 0 + 0 + 1] = 'F'
    this[8 + 0 + 2 + 0] = '-'
    this[8 + 4 + 0 + 0] = '7'
}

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

    val connections =
        (if (n in "|F7") 8 else 0) +
                (if (e in "-J7") 4 else 0) +
                (if (s in "|LJ") 2 else 0) +
                (if (w in "-LF") 1 else 0)
    CONNECTION_RULES[connections].also { if (it.code > 0) return it }
    val blockers =
        (if (n !in ".|F7") 8 else 0) +
                (if (e !in ".-J7") 4 else 0) +
                (if (s !in ".|LJ") 2 else 0) +
                (if (w !in ".-LF") 1 else 0)
    BLOCKER_RULES[blockers].also { if (it.code > 0) return it }
    return null
}

private fun printGrid(input: Grid) {
    val renderable = Grid(input.height) { row ->
        CharArray(input.width) { col ->
            when (val char = input.at(row by16 col)) {
                '-' -> '─'
                '|' -> '│'
                'L' -> '└'
                'J' -> '┘'
                '7' -> '┐'
                'F' -> '┌'
                ' ' -> '█'
                '.' -> '.'
                else -> char
            }
        }
    }
    println(renderable.render())
}
