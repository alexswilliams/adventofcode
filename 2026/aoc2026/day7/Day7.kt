package aoc2026.day7

import common.*

private val example = loadFilesToLines("aoc2026/day7", "example.txt").single()
private val puzzle = loadFilesToLines("aoc2026/day7", "input.txt").single()

internal fun main() {
    Day7.assertCorrect()
    benchmark { part1(puzzle) } // 56.6µs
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
    val instructions = input
        .associateByTo(HashMap(input.size * 2)) { it.subSequence(0, it.indexOf(' ')) }

    fun resolveLocation(location: CharSequence): Location {
        val inStart = location.length + 4
        val instruction = instructions[location]!!
        return when {
            instruction[inStart] == 'a' -> {
                val commaIndex = instruction.indexOf(',', startIndex = inStart + 4)
                instruction.toIntFromIndex(commaIndex + 1) by instruction.toIntFromIndex(inStart + 3)
            }

            instruction[inStart] == 'b' -> {
                val aEnd = instruction.indexOf(' ', startIndex = inStart + 8)
                val locA = resolveLocation(instruction.subSequence(inStart + 8, aEnd))
                val locB = resolveLocation(instruction.subSequence(aEnd + 5, instruction.length))
                ((locA.row() + locB.row()) / 2) by ((locA.col() + locB.col()) / 2)
            }

            else -> {
                val offsetCol = instruction.toIntFromIndex(inStart + 0)
                val offsetRow = instruction.toIntFromIndex(instruction.indexOf(',', startIndex = inStart + 2) + 1)
                val locTarget = resolveLocation(instruction.substring(instruction.lastIndexOf(' ') + 1))
                (locTarget.row() + offsetRow) by (locTarget.col() + offsetCol)
            }
        }
    }
    return resolveLocation("SHOVEL")
        .let { "${it.col()},${it.row()}" }
}

private fun part2(input: List<String>): String {
    return ""
}


