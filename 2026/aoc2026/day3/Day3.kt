package aoc2026.day3

import common.*
import kotlin.math.*

private val examples = loadFilesToGrids(
    "aoc2026/day3",
    "example1.txt", "example2.txt", "example3.txt", "example4.txt", "example5.txt",
    "example6.txt", "example7.txt", "example8.txt", "example9.txt", "example10.txt",
    "example11.txt", "example12.txt", "example13.txt", "example14.txt", "example15.txt",
    "example16.txt", "example17.txt", "example18.txt"
)
private val puzzle = loadFilesToGrids("aoc2026/day3", "input.txt").single()

internal fun main() {
    Day3.assertCorrect()
    benchmark { part1(puzzle) } // 128.1µs
    benchmark { part2(puzzle) } // 5.7ms
}

internal object Day3 : Challenge {
    override fun assertCorrect() {
        check(1, "P1 Example 1") { part1(examples[0]) }
        check(1, "P1 Example 2") { part1(examples[1]) }
        check(1, "P1 Example 3") { part1(examples[2]) }
        check(1, "P1 Example 4") { part1(examples[3]) }
        check(2, "P1 Example 5") { part1(examples[4]) }
        check(2, "P1 Example 6") { part1(examples[5]) }
        check(2, "P1 Example 7") { part1(examples[6]) }
        check(2, "P1 Example 8") { part1(examples[7]) }
        check(5, "P1 Example 9") { part1(examples[8]) }
        check(30, "P1 Example 10") { part1(examples[9]) }
        check(387, "P1 Puzzle") { part1(puzzle) }

        check(1, "P2 Example 1") { part2(examples[10]) }
        check(1, "P2 Example 2") { part2(examples[11]) }
        check(1, "P2 Example 3") { part2(examples[12]) }
        check(1, "P2 Example 4") { part2(examples[13]) }
        check(6, "P2 Example 5") { part2(examples[14]) }
        check(6, "P2 Example 6") { part2(examples[15]) }
        check(5, "P2 Example 7") { part2(examples[16]) }
        check(196, "P2 Example 8") { part2(examples[17]) }
        check(1916, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: Grid): Int {
    val allTrees = input.allLocationOf('#')
    val treesByRow = allTrees.groupBy { it.row() }
    return allTrees.sumOf { topLeft ->
        val topRow = topLeft.row()
        val leftCol = topLeft.col()
        treesByRow[topRow]!!.count { topRight -> // assumption - faster to iterate trees than to iterate every column
            if (topRight.col() > leftCol && topRight.col() - leftCol <= input.height - topRow - 1) {
                val rightCol = topRight.col()
                val bottomRow = topRow + (rightCol - leftCol)
                input.at(bottomRow by16 leftCol) == '#' && input.at(bottomRow by16 rightCol) == '#'
            } else false
        }
    }
}

private fun part2(input: Grid): Int {
    val allTrees = input.allLocationOf('#')
    return allTrees.sumOf { startCorner ->
        val emptyColsToLeft = startCorner.col()
        val emptyColsToRight = input.width - startCorner.col() - 1
        val emptyColsBelow = input.height - startCorner.row() - 1
        val maxSideH = min(emptyColsToRight, emptyColsBelow)
        allTrees.asSequence()
            .filter {
                val maxSideV = min(emptyColsBelow - (it.col() - startCorner.col()), emptyColsToLeft)
                it.col() in (startCorner.col() + 1)..(startCorner.col() + maxSideH) &&
                        it.row() in (startCorner.row())..(startCorner.row() + maxSideV)
            }.count { corner2 ->
                val sideH = corner2.col() - startCorner.col()
                val sideV = corner2.row() - startCorner.row()
                val corner3 = startCorner.plusCol(sideH - sideV).plusRow(sideV + sideH)
                val corner4 = startCorner.minusCol(sideV).plusRow(sideH)
                input.at(corner3) == '#' && input.at(corner4) == '#'
            }
    }
}
