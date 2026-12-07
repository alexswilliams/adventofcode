package aoc2026.day7

import common.*

private val example = loadFilesToLines("aoc2026/day7", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day7", "input.txt").single()

internal fun main() {
    Day7.assertCorrect()
    benchmark { part1(puzzle) } // 113.2µs
    benchmark { part2(puzzle) } // µs
}

internal object Day7 : Challenge {
    override fun assertCorrect() {
        check("10185,13797", "P1 Example") { part1(example) }
        check("13456,19556", "P1 Puzzle") { part1(puzzle) }

        check("", "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: List<String>): String {
    val instructions = buildMap {
        input.forEach { line ->
            val (name, location) = line.split(" is ", limit = 2)
            put(name, location)
        }
    }

    fun resolveLocation(location: String): Location {
        val instruction = instructions[location]!!
        if (instruction.startsWith('a')) {
            val commaIndex = instruction.indexOf(',', startIndex = 4)
            return instruction.toIntFromIndex(commaIndex + 1) by instruction.toIntFromIndex(3)
        }
        if (instruction.startsWith('b')) {
            val (_, a, _, b) = instruction.split(' ', limit = 4)
            val locA = resolveLocation(a)
            val locB = resolveLocation(b)
            val row = (locA.row() + locB.row()) / 2
            val col = (locA.col() + locB.col()) / 2
            return row by col
        }
        val commaIndex = instruction.indexOf(',', startIndex = 2)
        val offsetCol = instruction.toIntFromIndex(0)
        val offsetRow = instruction.toIntFromIndex(commaIndex + 1)
        val lastSpaceIndex = instruction.lastIndexOf(' ')
        val target = instruction.substring(lastSpaceIndex + 1)
        val locTarget = resolveLocation(target)
        return (locTarget.row() + offsetRow) by (locTarget.col() + offsetCol)
    }
    return resolveLocation("SHOVEL")
        .let { "${it.col()},${it.row()}" }
}

private fun part2(input: List<String>): String {
    return ""
}


