package aoc2026.day5

import common.*

private val example = loadFiles("aoc2026/day5", "example.txt").single()
private val puzzle = loadFiles("aoc2026/day5", "input.txt").single()

internal fun main() {
    Day5.assertCorrect()
    benchmark { part1(puzzle) } // 37.5µs
    benchmark { part2(puzzle) } // 1,3ms
}

internal object Day5 : Challenge {
    override fun assertCorrect() {
        check(4268, "P1 Example") { part1(example) }
        check(23141, "P1 Puzzle") { part1(puzzle) }

        check(35_332_647, "P2 Example") { part2(example) }
        check(40_354_128, "P2 Puzzle") { part2(puzzle) }
    }
}


private fun part1(input: String): Int {
    val buttons = parseInput(input)
    val results = mutableSetOf(0)
    fun pushButtons(buttonsPushed: Int = 1, display: Int = 0) {
        if (buttonsPushed > 3) return
        buttons.forEach { button ->
            val newDisplay = pushButton(button, display)
            results.add(newDisplay)
            pushButtons(buttonsPushed + 1, newDisplay)
        }
    }
    pushButtons()
    return results.sum()
}

private fun part2(input: String): Int {
    val buttons = parseInput(input)
    val results = IntArray(10_000) { -1 }
    fun pushButtons(display: Int = 0) {
        buttons.forEach { button ->
            val newDisplay = pushButton(button, display)
            if (newDisplay <= 9999 && results[newDisplay] == -1) {
                results[newDisplay] = newDisplay
                pushButtons(newDisplay)
            }
        }
    }
    pushButtons()
    return results.sumOf { if (it == -1) 0 else it }
}

private fun pushButton(button: Button, display: Int): Int = when (button) {
    Button.Bksp -> display / 10
    Button.Oct -> display.toString(8).toInt()
    is Button.Num -> display * button.p10Mul + button.number
    is Button.Mul -> display * button.number
    is Button.Div -> display / button.number
    is Button.Swap -> display.toString().replace(button.find, button.replace).toInt()
}

private sealed interface Button {
    data class Num(val number: Int, val p10Mul: Int) : Button
    data class Mul(val number: Int) : Button
    data class Div(val number: Int) : Button
    data class Swap(val find: Char, val replace: Char) : Button
    object Oct : Button
    object Bksp : Button
}

private fun parseInput(input: String): List<Button> {
    return input.subSequence(1, input.lastIndex).split("] [").map {
        when {
            it == "oct" -> Button.Oct
            it == "bksp" -> Button.Bksp
            it.length == 1 -> Button.Num(it.toInt(), Math.powExact(10, it.length))
            it[0] == '*' -> Button.Mul(it.toIntFromIndex(1))
            it[0] == '/' -> Button.Div(it.toIntFromIndex(1))
            else -> Button.Swap(it[0], it[3])
        }
    }
}
