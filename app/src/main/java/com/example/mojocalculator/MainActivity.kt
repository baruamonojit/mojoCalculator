package com.example.mojocalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mojocalculator.ui.theme.MojoCalculatorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MojoCalculatorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CalculatorScreen()
                }
            }
        }
    }
}

private enum class ButtonStyle {
    Number,
    Operator,
    Clear,
    Equals
}

private data class CalcKey(
    val label: String,
    val style: ButtonStyle,
    val contentDesc: String = label,
    val isBackspace: Boolean = false
)

@Composable
fun CalculatorScreen(
    modifier: Modifier = Modifier,
    initialExpression: String = ""
) {
    var expression by rememberSaveable { mutableStateOf(initialExpression) }
    var isError by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }

    val previewResult = remember(expression, isError, justEvaluated) {
        if (isError || justEvaluated || expression.isEmpty()) {
            ""
        } else {
            when (val res = CalculatorEngine.evaluate(expression, forPreview = true)) {
                is EvaluationResult.Success -> res.formatted
                else -> ""
            }
        }
    }

    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    LaunchedEffect(expression) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    fun clearAll() {
        expression = ""
        isError = false
        errorMessage = ""
        justEvaluated = false
    }

    fun onKeyPress(key: CalcKey) {
        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)

        when (key.label) {
            "AC" -> clearAll()

            "⌫" -> {
                if (isError) {
                    clearAll()
                } else if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                    justEvaluated = false
                }
            }

            "=" -> {
                if (expression.isEmpty() || isError) return
                when (val res = CalculatorEngine.evaluate(expression, forPreview = false)) {
                    is EvaluationResult.Success -> {
                        expression = res.formatted
                        justEvaluated = true
                        isError = false
                        errorMessage = ""
                    }
                    is EvaluationResult.Error -> {
                        isError = true
                        errorMessage = res.message
                        justEvaluated = false
                    }
                    EvaluationResult.Empty -> Unit
                }
            }

            "+", "−", "×", "÷" -> {
                if (isError) {
                    isError = false
                    errorMessage = ""
                }
                val opChar = key.label[0]
                expression = CalculatorEngine.canAppendOperator(expression, opChar)
                justEvaluated = false
            }

            "( )" -> {
                if (isError || justEvaluated) {
                    expression = ""
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                }
                expression = CalculatorEngine.appendParenthesis(expression)
            }

            "%" -> {
                if (isError) return
                expression = CalculatorEngine.appendPercent(expression)
                justEvaluated = false
            }

            "." -> {
                if (isError || justEvaluated) {
                    expression = "0."
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                } else {
                    expression = CalculatorEngine.appendDecimal(expression)
                }
            }

            else -> {
                // Digit 0-9
                if (isError || justEvaluated) {
                    expression = key.label
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                } else {
                    expression += key.label
                }
            }
        }
    }

    val keypadRows = remember {
        listOf(
            listOf(
                CalcKey("AC", ButtonStyle.Clear, "All clear"),
                CalcKey("( )", ButtonStyle.Operator, "Parentheses"),
                CalcKey("%", ButtonStyle.Operator, "Percent"),
                CalcKey("÷", ButtonStyle.Operator, "Divide")
            ),
            listOf(
                CalcKey("7", ButtonStyle.Number),
                CalcKey("8", ButtonStyle.Number),
                CalcKey("9", ButtonStyle.Number),
                CalcKey("×", ButtonStyle.Operator, "Multiply")
            ),
            listOf(
                CalcKey("4", ButtonStyle.Number),
                CalcKey("5", ButtonStyle.Number),
                CalcKey("6", ButtonStyle.Number),
                CalcKey("−", ButtonStyle.Operator, "Subtract")
            ),
            listOf(
                CalcKey("1", ButtonStyle.Number),
                CalcKey("2", ButtonStyle.Number),
                CalcKey("3", ButtonStyle.Number),
                CalcKey("+", ButtonStyle.Operator, "Add")
            ),
            listOf(
                CalcKey("0", ButtonStyle.Number),
                CalcKey(".", ButtonStyle.Number, "Decimal point"),
                CalcKey("⌫", ButtonStyle.Number, "Backspace", isBackspace = true),
                CalcKey("=", ButtonStyle.Equals, "Equals")
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Upper rounded display panel (default Android Calculator style)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                val expressionFontSize = when {
                    expression.length > 18 -> 34.sp
                    expression.length > 12 -> 44.sp
                    expression.length > 8 -> 54.sp
                    else -> 64.sp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = expression.ifEmpty { "0" },
                        fontSize = expressionFontSize,
                        lineHeight = (expressionFontSize.value + 8).sp,
                        fontWeight = FontWeight.Normal,
                        color = if (expression.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isError) errorMessage else previewResult,
                    fontSize = if (isError) 24.sp else 32.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subtle bottom pill handle matching default Android Calculator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                )
            }
        }

        // Keypad grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.64f)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            keypadRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        CalculatorButton(
                            key = key,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { onKeyPress(key) },
                            onLongClick = if (key.isBackspace) {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    clearAll()
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorButton(
    key: CalcKey,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Signature Material 3 calculator button morph: circular at rest, rounded-square when pressed
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 22.dp else 64.dp,
        animationSpec = tween(durationMillis = 120),
        label = "buttonCornerMorph"
    )

    val containerColor = when (key.style) {
        ButtonStyle.Number -> MaterialTheme.colorScheme.surfaceContainer
        ButtonStyle.Operator -> MaterialTheme.colorScheme.secondaryContainer
        ButtonStyle.Clear -> MaterialTheme.colorScheme.tertiaryContainer
        ButtonStyle.Equals -> MaterialTheme.colorScheme.primaryContainer
    }

    val contentColor = when (key.style) {
        ButtonStyle.Number -> MaterialTheme.colorScheme.onSurface
        ButtonStyle.Operator -> MaterialTheme.colorScheme.onSecondaryContainer
        ButtonStyle.Clear -> MaterialTheme.colorScheme.onTertiaryContainer
        ButtonStyle.Equals -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val fontSize = when {
        key.label == "AC" -> 28.sp
        key.label == "( )" -> 26.sp
        key.style == ButtonStyle.Operator || key.style == ButtonStyle.Equals -> 36.sp
        else -> 32.sp
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .semantics { contentDescription = key.contentDesc }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (key.isBackspace) {
            BackspaceIcon(
                color = contentColor,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Text(
                text = key.label,
                color = contentColor,
                fontSize = fontSize,
                fontWeight = if (key.style == ButtonStyle.Number) {
                    FontWeight.Normal
                } else {
                    FontWeight.Medium
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BackspaceIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.08f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val outline = Path().apply {
            moveTo(w * 0.32f, h * 0.22f)
            lineTo(w * 0.90f, h * 0.22f)
            lineTo(w * 0.90f, h * 0.78f)
            lineTo(w * 0.32f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(path = outline, color = color, style = stroke)

        // Inner X mark
        drawLine(
            color = color,
            start = Offset(w * 0.48f, h * 0.39f),
            end = Offset(w * 0.70f, h * 0.61f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.70f, h * 0.39f),
            end = Offset(w * 0.48f, h * 0.61f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Preview(name = "Calculator Light", showSystemUi = true)
@Composable
private fun CalculatorLightPreview() {
    MojoCalculatorTheme(darkTheme = false, dynamicColor = false) {
        CalculatorScreen(initialExpression = "128×45")
    }
}

@Preview(name = "Calculator Dark", showSystemUi = true)
@Composable
private fun CalculatorDarkPreview() {
    MojoCalculatorTheme(darkTheme = true, dynamicColor = false) {
        CalculatorScreen(initialExpression = "128×45")
    }
}
