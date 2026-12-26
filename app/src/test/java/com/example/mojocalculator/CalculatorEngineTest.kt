package com.example.mojocalculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun basicArithmetic() {
        assertEquals("15", (CalculatorEngine.evaluate("10+5") as EvaluationResult.Success).formatted)
        assertEquals("5", (CalculatorEngine.evaluate("10−5") as EvaluationResult.Success).formatted)
        assertEquals("50", (CalculatorEngine.evaluate("10×5") as EvaluationResult.Success).formatted)
        assertEquals("2", (CalculatorEngine.evaluate("10÷5") as EvaluationResult.Success).formatted)
    }

    @Test
    fun operatorPrecedenceAndParentheses() {
        assertEquals("14", (CalculatorEngine.evaluate("2+3×4") as EvaluationResult.Success).formatted)
        assertEquals("20", (CalculatorEngine.evaluate("(2+3)×4") as EvaluationResult.Success).formatted)
        assertEquals("14", (CalculatorEngine.evaluate("2(3+4)") as EvaluationResult.Success).formatted)
    }

    @Test
    fun decimalsAndFormatting() {
        assertEquals("0.3", (CalculatorEngine.evaluate("0.1+0.2") as EvaluationResult.Success).formatted)
        assertEquals("5,760", (CalculatorEngine.evaluate("128×45") as EvaluationResult.Success).formatted)
        assertEquals("−3", (CalculatorEngine.evaluate("2−5") as EvaluationResult.Success).formatted)
    }

    @Test
    fun percentageCalculations() {
        assertEquals("0.5", (CalculatorEngine.evaluate("50%") as EvaluationResult.Success).formatted)
        assertEquals("20", (CalculatorEngine.evaluate("200×10%") as EvaluationResult.Success).formatted)
        assertEquals("220", (CalculatorEngine.evaluate("200+10%") as EvaluationResult.Success).formatted)
        assertEquals("180", (CalculatorEngine.evaluate("200−10%") as EvaluationResult.Success).formatted)
    }

    @Test
    fun divisionByZeroReturnsError() {
        val result = CalculatorEngine.evaluate("9÷0")
        assertTrue(result is EvaluationResult.Error)
        assertEquals("Can't divide by 0", (result as EvaluationResult.Error).message)
    }

    @Test
    fun livePreviewTrimsTrailingOperator() {
        val result = CalculatorEngine.evaluate("12+8+", forPreview = true)
        assertEquals("20", (result as EvaluationResult.Success).formatted)
    }

    @Test
    fun smartParenthesisAndDecimalGuards() {
        assertEquals("(", CalculatorEngine.appendParenthesis(""))
        assertEquals("(5)", CalculatorEngine.appendParenthesis("(5"))
        assertEquals("0.", CalculatorEngine.appendDecimal(""))
        assertEquals("1.23", CalculatorEngine.appendDecimal("1.23"))
        assertEquals("5×−", CalculatorEngine.canAppendOperator("5×", '−'))
        assertEquals("5+", CalculatorEngine.canAppendOperator("5×−", '+'))
    }

    @Test
    fun cursorAwareDigitAndImplicitMultiply() {
        val mid = CalculatorEngine.insertDigit("12+45", 2, 2, "3")
        assertEquals("123+45", mid.text)
        assertEquals(3, mid.cursor)

        val afterParen = CalculatorEngine.insertDigit("(2+3)+4", 5, 5, "9")
        assertEquals("(2+3)×9+4", afterParen.text)
        assertEquals(7, afterParen.cursor)

        val replaceSel = CalculatorEngine.insertDigit("12+345", 3, 6, "99")
        assertEquals("12+99", replaceSel.text)
        assertEquals(5, replaceSel.cursor)
    }

    @Test
    fun cursorAwareDecimalOperatorAndBackspace() {
        // Decimal guard checks both sides of cursor inside the same number token
        val blockedDot = CalculatorEngine.insertDecimal("12.34", 2, 2)
        assertEquals("12.34", blockedDot.text)

        val allowedDot = CalculatorEngine.insertDecimal("12+34", 2, 2)
        assertEquals("12.+34", allowedDot.text)
        assertEquals(3, allowedDot.cursor)

        // Backspace in the middle deletes only the character before the pointer
        val midBs = CalculatorEngine.backspace("128×45", 3, 3)
        assertEquals("12×45", midBs.text)
        assertEquals(2, midBs.cursor)

        // Backspace with selection deletes the selected range
        val selBs = CalculatorEngine.backspace("128×45", 1, 4)
        assertEquals("145", selBs.text)
        assertEquals(1, selBs.cursor)

        // Operator replacement at cursor
        val midOp = CalculatorEngine.insertOperator("12+45", 3, 3, '×')
        assertEquals("12×45", midOp.text)
        assertEquals(3, midOp.cursor)
    }

    @Test
    fun insertSnippetStripsCommasAndAddsImplicitMultiply() {
        val snippet = CalculatorEngine.insertSnippet("2", 1, 1, "5,760")
        assertEquals("2×5760", snippet.text)
        assertEquals(6, snippet.cursor)
    }
}
