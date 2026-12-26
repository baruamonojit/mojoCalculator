package com.example.mojocalculator

import android.content.ClipData
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mojocalculator.ui.theme.MojoCalculatorTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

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

data class HistoryEntry(
    val expression: String,
    val result: String
)

private val HistoryListSaver = listSaver<List<HistoryEntry>, String>(
    save = { list -> list.flatMap { listOf(it.expression, it.result) } },
    restore = { flat ->
        flat.chunked(2)
            .filter { it.size == 2 }
            .map { HistoryEntry(it[0], it[1]) }
    }
)

private fun buildHighlightedExpression(
    text: String,
    operatorColor: Color,
    secondaryAccentColor: Color
): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { index, ch ->
        when {
            CalculatorEngine.isOperator(ch) -> {
                addStyle(
                    style = SpanStyle(color = operatorColor, fontWeight = FontWeight.Medium),
                    start = index,
                    end = index + 1
                )
            }
            ch == '(' || ch == ')' || ch == '%' -> {
                addStyle(
                    style = SpanStyle(color = secondaryAccentColor),
                    start = index,
                    end = index + 1
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    modifier: Modifier = Modifier,
    initialExpression: String = "",
    initialHistory: List<HistoryEntry> = emptyList()
) {
    var fieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = initialExpression,
                selection = TextRange(initialExpression.length)
            )
        )
    }
    var isError by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable(stateSaver = HistoryListSaver) {
        mutableStateOf(initialHistory)
    }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var copiedBadgeTrigger by remember { mutableIntStateOf(0) }
    var showCopiedBadge by remember { mutableStateOf(false) }

    val expression = fieldValue.text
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
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val shakeOffset = remember { Animatable(0f) }
    val isInspection = LocalInspectionMode.current

    // Keep the blinking cursor alive on launch (without opening the system keyboard)
    LaunchedEffect(Unit) {
        if (!isInspection) {
            focusRequester.requestFocus()
        }
    }

    // Auto-hide the "Copied" pill badge after a brief moment
    LaunchedEffect(copiedBadgeTrigger) {
        if (copiedBadgeTrigger > 0) {
            showCopiedBadge = true
            delay(1400.milliseconds)
            showCopiedBadge = false
        }
    }

    fun triggerShake() {
        scope.launch {
            val offsets = listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    fun updateField(edit: EditResult) {
        fieldValue = TextFieldValue(
            text = edit.text,
            selection = TextRange(edit.cursor.coerceIn(0, edit.text.length))
        )
    }

    fun clearAll() {
        fieldValue = TextFieldValue(text = "", selection = TextRange(0))
        isError = false
        errorMessage = ""
        justEvaluated = false
    }

    fun copyToClipboard(text: String) {
        if (text.isEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Calculator result", text)))
            copiedBadgeTrigger++
        }
    }

    fun onKeyPress(key: CalcKey) {
        if (!isInspection) {
            focusRequester.requestFocus()
        }
        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)

        val selStart = fieldValue.selection.min
        val selEnd = fieldValue.selection.max

        when (key.label) {
            "AC" -> clearAll()

            "⌫" -> {
                if (isError) {
                    clearAll()
                } else if (expression.isNotEmpty()) {
                    val edit = CalculatorEngine.backspace(expression, selStart, selEnd)
                    updateField(edit)
                    justEvaluated = false
                }
            }

            "=" -> {
                if (expression.isEmpty() || isError) return
                when (val res = CalculatorEngine.evaluate(expression, forPreview = false)) {
                    is EvaluationResult.Success -> {
                        val cleanedExpr = expression
                        // Record history only if it actually performed a calculation
                        val isMeaningfulCalc = cleanedExpr != res.formatted &&
                            (history.firstOrNull()?.expression != cleanedExpr ||
                                history.firstOrNull()?.result != res.formatted)
                        if (isMeaningfulCalc) {
                            history = (listOf(HistoryEntry(cleanedExpr, res.formatted)) + history)
                                .take(50)
                        }
                        fieldValue = TextFieldValue(
                            text = res.formatted,
                            selection = TextRange(res.formatted.length)
                        )
                        justEvaluated = true
                        isError = false
                        errorMessage = ""
                    }
                    is EvaluationResult.Error -> {
                        isError = true
                        errorMessage = res.message
                        justEvaluated = false
                        haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        triggerShake()
                    }
                    EvaluationResult.Empty -> Unit
                }
            }

            "+", "−", "×", "÷" -> {
                val baseText = if (isError) {
                    isError = false
                    errorMessage = ""
                    ""
                } else {
                    expression
                }
                val start = if (baseText.isEmpty()) 0 else selStart
                val end = if (baseText.isEmpty()) 0 else selEnd
                val opChar = key.label[0]
                updateField(CalculatorEngine.insertOperator(baseText, start, end, opChar))
                justEvaluated = false
            }

            "( )" -> {
                if (isError || justEvaluated) {
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                    fieldValue = TextFieldValue(text = "(", selection = TextRange(1))
                } else {
                    updateField(CalculatorEngine.insertParenthesis(expression, selStart, selEnd))
                }
            }

            "%" -> {
                if (isError) return
                updateField(CalculatorEngine.insertPercent(expression, selStart, selEnd))
                justEvaluated = false
            }

            "." -> {
                if (isError || justEvaluated) {
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                    fieldValue = TextFieldValue(text = "0.", selection = TextRange(2))
                } else {
                    updateField(CalculatorEngine.insertDecimal(expression, selStart, selEnd))
                }
            }

            else -> {
                // Digit 0-9: if user just evaluated AND cursor is at the very end, start fresh;
                // if user explicitly moved the pointer inside the result, edit at the pointer!
                val cursorAtEnd = selStart == expression.length && selEnd == expression.length
                if (isError || (justEvaluated && cursorAtEnd)) {
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                    fieldValue = TextFieldValue(text = key.label, selection = TextRange(key.label.length))
                } else {
                    justEvaluated = false
                    updateField(CalculatorEngine.insertDigit(expression, selStart, selEnd, key.label))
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

    val operatorTint = MaterialTheme.colorScheme.primary
    val accentTint = MaterialTheme.colorScheme.secondary
    val displayBgColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val expressionTransformation = remember(operatorTint, accentTint) {
        VisualTransformation { text ->
            TransformedText(
                buildHighlightedExpression(text.text, operatorTint, accentTint),
                OffsetMapping.Identity
            )
        }
    }

    val selectionColors = TextSelectionColors(
        handleColor = MaterialTheme.colorScheme.primary,
        backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Upper rounded display panel with cursor-editable expression, live result, and history bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = displayBgColor,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top action bar: History button + Copy action + transient "Copied" badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = "Calculation history" }
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                    showHistorySheet = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            HistoryIcon(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            if (history.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showCopiedBadge,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f),
                            exit = fadeOut() + scaleOut(targetScale = 0.85f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                Text(
                                    text = "Copied",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    val copyTarget = previewResult.ifEmpty {
                        if (!isError && expression.isNotEmpty()) expression else ""
                    }
                    AnimatedVisibility(
                        visible = copyTarget.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = "Copy result" }
                                .clickable { copyToClipboard(copyTarget) },
                            contentAlignment = Alignment.Center
                        ) {
                            CopyIcon(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Middle/bottom display readout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                    horizontalAlignment = Alignment.End
                ) {
                    val expressionFontSize = when {
                        expression.length > 20 -> 30.sp
                        expression.length > 14 -> 38.sp
                        expression.length > 10 -> 48.sp
                        else -> 60.sp
                    }

                    // Cursor-enabled expression field with system keyboard suppressed
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        CompositionLocalProvider(
                            LocalTextSelectionColors provides selectionColors
                        ) {
                            InterceptPlatformTextInput(
                                interceptor = { _, _ -> awaitCancellation() }
                            ) {
                                BasicTextField(
                                    value = fieldValue,
                                    onValueChange = { incoming ->
                                        // Allow cursor moves and selection changes freely without mutating text
                                        if (incoming.text == fieldValue.text) {
                                            fieldValue = incoming
                                        }
                                    },
                                    singleLine = true,
                                    visualTransformation = expressionTransformation,
                                    textStyle = TextStyle(
                                        fontSize = expressionFontSize,
                                        lineHeight = (expressionFontSize.value + 8).sp,
                                        fontWeight = if (justEvaluated) FontWeight.Medium else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .semantics { contentDescription = "Expression input" },
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            if (expression.isEmpty()) {
                                                Text(
                                                    text = "0",
                                                    fontSize = expressionFontSize,
                                                    lineHeight = (expressionFontSize.value + 8).sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                            }
                        }

                        // Subtle left-edge fade when expression grows long
                        if (expression.length > 9) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(24.dp)
                                    .height(72.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(displayBgColor, Color.Transparent)
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Animated live preview / error row (tap preview to copy)
                    val readoutState = when {
                        isError -> ReadoutState.Error(errorMessage)
                        previewResult.isNotEmpty() -> ReadoutState.Preview(previewResult)
                        else -> ReadoutState.Empty
                    }

                    AnimatedContent(
                        targetState = readoutState,
                        transitionSpec = {
                            (fadeIn(tween(150)) + slideInVertically { it / 3 })
                                .togetherWith(fadeOut(tween(120)) + slideOutVertically { -it / 3 })
                        },
                        label = "previewTransition",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) { state ->
                        when (state) {
                            is ReadoutState.Error -> {
                                Text(
                                    text = state.message,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is ReadoutState.Preview -> {
                                Text(
                                    text = state.value,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { copyToClipboard(state.value) }
                                )
                            }
                            ReadoutState.Empty -> {
                                Spacer(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Interactive bottom pill handle to open history sheet
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                showHistorySheet = true
                            }
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }

        // Keypad grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.62f)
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

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            HistorySheetContent(
                history = history,
                operatorTint = operatorTint,
                accentTint = accentTint,
                onSelectExpression = { entry ->
                    fieldValue = TextFieldValue(
                        text = entry.expression,
                        selection = TextRange(entry.expression.length)
                    )
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                    showHistorySheet = false
                },
                onInsertResult = { entry ->
                    val baseText = if (isError) "" else expression
                    val start = if (isError) 0 else fieldValue.selection.min
                    val end = if (isError) 0 else fieldValue.selection.max
                    isError = false
                    errorMessage = ""
                    justEvaluated = false
                    updateField(CalculatorEngine.insertSnippet(baseText, start, end, entry.result))
                    showHistorySheet = false
                },
                onClearHistory = {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    history = emptyList()
                }
            )
        }
    }
}

private sealed interface ReadoutState {
    data object Empty : ReadoutState
    data class Preview(val value: String) : ReadoutState
    data class Error(val message: String) : ReadoutState
}

@Composable
private fun HistorySheetContent(
    history: List<HistoryEntry>,
    operatorTint: Color,
    accentTint: Color,
    onSelectExpression: (HistoryEntry) -> Unit,
    onInsertResult: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text(text = "Clear")
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HistoryIcon(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No history yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Completed calculations will appear here",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((history.size.coerceAtMost(6) * 86).dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history) { entry ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectExpression(entry) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onInsertResult(entry) }
                            ) {
                                Text(
                                    text = "Use",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = buildHighlightedExpression(
                                        entry.expression,
                                        operatorTint,
                                        accentTint
                                    ),
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End
                                )
                                Text(
                                    text = "= ${entry.result}",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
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

    // Signature Material 3 calculator button physics: corner morph + crisp spring scale
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 20.dp else 64.dp,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "buttonCornerMorph"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = 0.6f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "buttonPressScale"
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
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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

@Composable
private fun HistoryIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.085f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val inset = strokeWidth * 1.4f
        drawArc(
            color = color,
            startAngle = -140f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            style = stroke
        )
        // Arrow head on top-left arc end
        val arrowPath = Path().apply {
            moveTo(w * 0.14f, h * 0.16f)
            lineTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.36f)
        }
        drawPath(path = arrowPath, color = color, style = stroke)
        // Clock hands
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.5f),
            end = Offset(w * 0.5f, h * 0.30f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.5f),
            end = Offset(w * 0.65f, h * 0.60f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CopyIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.085f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val r = CornerRadius(w * 0.12f, w * 0.12f)
        // Front rectangle
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.32f, h * 0.30f),
            size = Size(w * 0.56f, h * 0.58f),
            cornerRadius = r,
            style = stroke
        )
        // Back bracket path
        val backPath = Path().apply {
            moveTo(w * 0.68f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.18f)
            quadraticTo(w * 0.68f, h * 0.10f, w * 0.58f, h * 0.10f)
            lineTo(w * 0.22f, h * 0.10f)
            quadraticTo(w * 0.12f, h * 0.10f, w * 0.12f, h * 0.20f)
            lineTo(w * 0.12f, h * 0.62f)
            quadraticTo(w * 0.12f, h * 0.72f, w * 0.22f, h * 0.72f)
            lineTo(w * 0.24f, h * 0.72f)
        }
        drawPath(path = backPath, color = color, style = stroke)
    }
}

@Preview(name = "Calculator Light", showSystemUi = true)
@Composable
private fun CalculatorLightPreview() {
    MojoCalculatorTheme(darkTheme = false, dynamicColor = false) {
        CalculatorScreen(
            initialExpression = "128×45+16",
            initialHistory = listOf(
                HistoryEntry("200+10%", "220"),
                HistoryEntry("(12+8)×4", "80")
            )
        )
    }
}

@Preview(name = "Calculator Dark", showSystemUi = true)
@Composable
private fun CalculatorDarkPreview() {
    MojoCalculatorTheme(darkTheme = true, dynamicColor = false) {
        CalculatorScreen(
            initialExpression = "128×45+16",
            initialHistory = listOf(
                HistoryEntry("200+10%", "220"),
                HistoryEntry("(12+8)×4", "80")
            )
        )
    }
}
