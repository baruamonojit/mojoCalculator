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

data class EditResult(
    val text: String,
    val cursor: Int
)

/**
 * Lightweight arithmetic evaluator & cursor-aware editor for basic calculator expressions.
 * Supports +, −, ×, ÷, parentheses with implicit multiplication, decimals, and %.
 */
object CalculatorEngine {

    private const val MAX_DECIMAL_PLACES = 10

    fun isOperator(ch: Char): Boolean = ch == '+' || ch == '−' || ch == '-' || ch == '×' || ch == '÷'

    fun isDisplayAccentChar(ch: Char): Boolean =
        isOperator(ch) || ch == '(' || ch == ')' || ch == '%'

    /**
     * Inserts [digit] at the current selection/cursor range.
     * Automatically inserts implicit '×' if typing a digit right after ')' or '%'.
     */
    fun insertDigit(text: String, selectionStart: Int, selectionEnd: Int, digit: String): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)

        val prefix = if (before.lastOrNull() == ')' || before.lastOrNull() == '%') "×" else ""
        val inserted = prefix + digit
        return EditResult(before + inserted + after, start + inserted.length)
    }

    /**
     * Inserts an arbitrary snippet (such as a history result) at the cursor,
     * stripping grouping commas and avoiding accidental double operators.
     */
    fun insertSnippet(text: String, selectionStart: Int, selectionEnd: Int, snippet: String): EditResult {
        val clean = snippet.replace(",", "")
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)
        val needsMultiply = before.lastOrNull()?.let { it.isDigit() || it == ')' || it == '%' } == true &&
            clean.firstOrNull()?.let { it.isDigit() || it == '(' || it == '.' } == true
        val inserted = if (needsMultiply) "×$clean" else clean
        return EditResult(before + inserted + after, start + inserted.length)
    }

    /**
     * Legacy end-append operator helper kept for backwards compatibility.
     */
    fun canAppendOperator(expression: String, op: Char): String {
        return insertOperator(expression, expression.length, expression.length, op).text
    }

    /**
     * Cursor-aware operator insertion with smart replacement and negative operand support.
     */
    fun insertOperator(text: String, selectionStart: Int, selectionEnd: Int, op: Char): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)

        // When replacing a selected range, evaluate against the left side
        val newBefore = when {
            before.isEmpty() -> {
                if (op == '−') "−" else ""
            }
            before.last() == '(' -> {
                if (op == '−') before + op else before
            }
            before.last() == '−' && before.length == 1 -> {
                if (op == '−') before else ""
            }
            before.last() == '−' && before.length >= 2 && isOperator(before[before.length - 2]) -> {
                if (op == '−') before else before.dropLast(2) + op
            }
            before.last() == '−' && before.length >= 2 && before[before.length - 2] == '(' -> {
                before
            }
            op == '−' && (before.last() == '×' || before.last() == '÷') -> {
                before + op
            }
            isOperator(before.last()) -> before.dropLast(1) + op
            before.last() == '.' -> before.dropLast(1) + op
            else -> before + op
        }

        return EditResult(newBefore + after, newBefore.length)
    }

    fun appendDecimal(expression: String): String {
        return insertDecimal(expression, expression.length, expression.length).text
    }

    /**
     * Cursor-aware decimal insertion that inspects the number token touching the cursor.
     */
    fun insertDecimal(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)

        // Check whether the number token around the cursor already has a decimal point
        var leftIdx = before.length - 1
        while (leftIdx >= 0 && (before[leftIdx].isDigit() || before[leftIdx] == '.')) {
            if (before[leftIdx] == '.') return EditResult(text, end)
            leftIdx--
        }
        var rightIdx = 0
        while (rightIdx < after.length && (after[rightIdx].isDigit() || after[rightIdx] == '.')) {
            if (after[rightIdx] == '.') return EditResult(text, end)
            rightIdx++
        }

        val lastBefore = before.lastOrNull()
        val inserted = when {
            lastBefore == null || isOperator(lastBefore) || lastBefore == '(' -> "0."
            lastBefore == ')' || lastBefore == '%' -> "×0."
            else -> "."
        }
        return EditResult(before + inserted + after, before.length + inserted.length)
    }

    fun appendParenthesis(expression: String): String {
        return insertParenthesis(expression, expression.length, expression.length).text
    }

    /**
     * Cursor-aware smart parentheses insertion based on unclosed '(' before the cursor.
     */
    fun insertParenthesis(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)

        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val last = before.lastOrNull()

        val shouldClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || last == ')' || last == '%' || last == '.')

        val paren = if (shouldClose) ")" else "("
        return EditResult(before + paren + after, before.length + 1)
    }

    fun appendPercent(expression: String): String {
        return insertPercent(expression, expression.length, expression.length).text
    }

    fun insertPercent(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val before = text.substring(0, start)
        val after = text.substring(end)
        val last = before.lastOrNull() ?: return EditResult(text, end)
        return if (last.isDigit() || last == ')' || last == '.') {
            EditResult("$before%$after", before.length + 1)
        } else {
            EditResult(text, end)
        }
    }

    /**
     * Deletes the selected range if non-empty, or the single character immediately before the cursor.
     */
    fun backspace(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        if (text.isEmpty()) return EditResult("", 0)
        return if (start != end) {
            EditResult(text.removeRange(start, end), start)
        } else if (start > 0) {
            EditResult(text.removeRange(start - 1, start), start - 1)
        } else {
            EditResult(text, 0)
        }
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
            while (expr.isNotEmpty() && (isAsciiOperator(expr.last()) || expr.last() == '.')) {
                expr = expr.dropLast(1)
            }
            if (expr.isEmpty()) return EvaluationResult.Empty

            val open = expr.count { it == '(' }
            val close = expr.count { it == ')' }
            if (open > close) {
                expr += ")".repeat(open - close)
            }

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
                pos++
                val value = parseExpression()
                if (pos < input.length && input[pos] == ')') {
                    pos++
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
