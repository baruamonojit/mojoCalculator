package com.example.mojocalculator

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

sealed interface EvaluationResult {
    data class Success(val formatted: String, val rawValue: Double) : EvaluationResult
    data class Error(val message: String) : EvaluationResult
    data object Empty : EvaluationResult
}

/**
 * Lightweight arithmetic evaluator for basic calculator expressions.
 * Supports +, −, ×, ÷, parentheses with implicit multiplication, decimals, and %.
 */
object CalculatorEngine {

    private const val MAX_DECIMAL_PLACES = 10

    fun isOperator(ch: Char): Boolean = ch == '+' || ch == '−' || ch == '-' || ch == '×' || ch == '÷'

    fun canAppendOperator(expression: String, op: Char): String {
        if (expression.isEmpty()) {
            return if (op == '−') "−" else ""
        }

        val last = expression.last()
        return when {
            last == '(' -> {
                if (op == '−') expression + op else expression
            }
            last == '−' && expression.length == 1 -> {
                if (op == '−') expression else ""
            }
            last == '−' && expression.length >= 2 && isOperator(expression[expression.length - 2]) -> {
                // Replace the operator pair with the new operator (e.g., 5×− -> 5+)
                if (op == '−') expression else expression.dropLast(2) + op
            }
            last == '−' && expression.length >= 2 && expression[expression.length - 2] == '(' -> {
                if (op == '−') expression else expression
            }
            op == '−' && (last == '×' || last == '÷') -> {
                // Allow negative right-hand operand like 5×−3 or 8÷−2
                expression + op
            }
            isOperator(last) -> expression.dropLast(1) + op
            last == '.' -> expression.dropLast(1) + op
            else -> expression + op
        }
    }

    fun appendDecimal(expression: String): String {
        if (expression.isEmpty()) return "0."
        val last = expression.last()
        if (isOperator(last) || last == '(') return expression + "0."
        if (last == ')' || last == '%') return expression + "×0."

        // Check if current number segment already contains a decimal point
        var i = expression.length - 1
        while (i >= 0 && (expression[i].isDigit() || expression[i] == '.')) {
            if (expression[i] == '.') return expression
            i--
        }
        return "$expression."
    }

    fun appendParenthesis(expression: String): String {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()

        val shouldClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || last == ')' || last == '%' || last == '.')

        return if (shouldClose) {
            "$expression)"
        } else {
            "$expression("
        }
    }

    fun appendPercent(expression: String): String {
        if (expression.isEmpty()) return expression
        val last = expression.last()
        if (last.isDigit() || last == ')' || last == '.') {
            return "$expression%"
        }
        return expression
    }

    /**
     * Evaluates an expression. When [forPreview] is true, trailing operators and
     * unclosed parentheses are gracefully trimmed/closed so the user gets live feedback.
     */
    fun evaluate(rawExpression: String, forPreview: Boolean = false): EvaluationResult {
        var expr = rawExpression
            .replace(",", "")
            .replace('−', '-')
            .replace('×', '*')
            .replace('÷', '/')
            .trim()

        if (expr.isEmpty()) return EvaluationResult.Empty

        if (forPreview) {
            // Trim trailing incomplete operators for live preview
            while (expr.isNotEmpty() && (isAsciiOperator(expr.last()) || expr.last() == '.')) {
                expr = expr.dropLast(1)
            }
            if (expr.isEmpty()) return EvaluationResult.Empty

            // Auto-close unmatched opening parentheses for live preview
            val open = expr.count { it == '(' }
            val close = expr.count { it == ')' }
            if (open > close) {
                expr += ")".repeat(open - close)
            }

            // Don't show a preview if it's just a plain number with no operation
            val hasOperation = expr.any { it == '+' || it == '*' || it == '/' || it == '%' || it == '(' } ||
                (expr.drop(1).any { it == '-' })
            if (!hasOperation) return EvaluationResult.Empty
        } else {
            val open = expr.count { it == '(' }
            val close = expr.count { it == ')' }
            if (open > close) {
                expr += ")".repeat(open - close)
            }
        }

        return try {
            val parser = Parser(expr)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) {
                EvaluationResult.Error("Can't divide by 0")
            } else {
                EvaluationResult.Success(formatNumber(value), value)
            }
        } catch (_: ArithmeticException) {
            EvaluationResult.Error("Can't divide by 0")
        } catch (_: Exception) {
            if (forPreview) EvaluationResult.Empty else EvaluationResult.Error("Format error")
        }
    }

    private fun isAsciiOperator(ch: Char): Boolean = ch == '+' || ch == '-' || ch == '*' || ch == '/'

    fun formatNumber(value: Double): String {
        if (value == 0.0) return "0"

        val absVal = abs(value)
        // Use scientific notation only for very large or very small numbers
        if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-9)) {
            val sciFormat = DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return sciFormat.format(value).replace('-', '−')
        }

        val bd = BigDecimal.valueOf(value)
            .setScale(MAX_DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()

        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.##########", symbols)
        val formatted = df.format(bd)
        return if (formatted == "-0") "0" else formatted.replace('-', '−')
    }

    /**
     * Recursive descent parser:
     * expression = term (('+' | '-') term)*
     * term       = unary (('*' | '/') unary)*
     * unary      = ('+' | '-') unary | postfix
     * postfix    = primary ('%')*
     * primary    = number | '(' expression ')'
     * Supports implicit multiplication before '(' (e.g. 2(3+4), (2)(3)).
     */
    private class Parser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpression()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected character: ${input[pos]}")
            }
            return result
        }

        private fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < input.length) {
                val op = input[pos]
                if (op == '+' || op == '-') {
                    pos++
                    val right = parseTermWithOptionalPercent(base = left)
                    left = if (op == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTermWithOptionalPercent(base: Double): Double {
            val savedPos = pos
            val rawRight = parseTerm()
            // Check if the term ended with '%' and was a simple single-number percentage (e.g., 200+10% -> 200+20)
            if (pos > savedPos && input[pos - 1] == '%') {
                val segment = input.substring(savedPos, pos - 1)
                if (segment.isNotEmpty() && segment.all { it.isDigit() || it == '.' }) {
                    val pct = segment.toDoubleOrNull()
                    if (pct != null) {
                        return base * (pct / 100.0)
                    }
                }
            }
            return rawRight
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (pos < input.length) {
                val ch = input[pos]
                when {
                    ch == '*' -> {
                        pos++
                        left *= parseUnary()
                    }
                    ch == '/' -> {
                        pos++
                        val right = parseUnary()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    ch == '(' -> {
                        // Implicit multiplication: e.g. 2(3) or (2)(3)
                        left *= parseUnary()
                    }
                    else -> return left
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        return parseUnary()
                    }
                    '-' -> {
                        pos++
                        return -parseUnary()
                    }
                }
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (pos < input.length) {
                when (input[pos]) {
                    '%' -> {
                        pos++
                        value /= 100.0
                    }
                    '(' -> {
                        // Implicit multiplication after number/closing paren
                        value *= parsePrimary()
                    }
                    else -> return value
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos >= input.length) {
                throw IllegalArgumentException("Unexpected end of expression")
            }

            if (input[pos] == '(') {
                pos++ // '('
                val value = parseExpression()
                if (pos < input.length && input[pos] == ')') {
                    pos++ // ')'
                } else {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                return value
            }

            val start = pos
            var hasDot = false
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                if (input[pos] == '.') {
                    if (hasDot) throw IllegalArgumentException("Multiple decimal points")
                    hasDot = true
                }
                pos++
            }

            if (start == pos) {
                throw IllegalArgumentException("Expected number at position $pos")
            }
            return input.substring(start, pos).toDouble()
        }
    }
}
