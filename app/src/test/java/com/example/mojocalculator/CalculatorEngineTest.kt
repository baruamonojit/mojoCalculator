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
}
