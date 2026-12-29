package com.ariexpense.app.util

/**
 * Safe recursive-descent arithmetic parser for inline keypad calculations.
 * Supports +, -, ×, ÷, unary minus, decimals, and parentheses.
 */
object MathExpressionEvaluator {
    fun evaluate(rawExpression: String): Double? {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val parser = Parser(cleaned)
        return runCatching {
            val result = parser.parseExpression()
            if (parser.hasMore() || !result.isFinite()) null else result
        }.getOrNull()
    }

    fun containsOperator(expression: String): Boolean {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.drop(1).any { it in charArrayOf('+', '-', '*', '/', '×', '÷', '−') }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun hasMore(): Boolean = pos < input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(): Char = input[pos++]

        fun parseExpression(): Double {
            var value = parseTerm()
            while (hasMore()) {
                when (peek()) {
                    '+' -> {
                        consume()
                        value += parseTerm()
                    }
                    '-' -> {
                        consume()
                        value -= parseTerm()
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (hasMore()) {
                when (peek()) {
                    '*' -> {
                        consume()
                        value *= parseFactor()
                    }
                    '/' -> {
                        consume()
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        value /= divisor
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            val c = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            if (c == '+') {
                consume()
                return parseFactor()
            }
            if (c == '-') {
                consume()
                return -parseFactor()
            }
            if (c == '(') {
                consume()
                val inner = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Missing closing parenthesis")
                consume()
                return inner
            }
            val start = pos
            var seenDot = false
            while (hasMore()) {
                val ch = peek()!!
                if (ch.isDigit()) {
                    consume()
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    consume()
                } else {
                    break
                }
            }
            if (pos == start) throw IllegalArgumentException("Expected number at $pos")
            val numStr = input.substring(start, pos)
            if (numStr == ".") throw IllegalArgumentException("Invalid number '.'")
            return numStr.toDouble()
        }
    }
}
