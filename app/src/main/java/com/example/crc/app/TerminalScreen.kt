package com.example.crc.app

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crc.core.model.TerminalControlKey
import com.example.crc.core.terminal.TerminalGeometry
import com.example.crc.core.terminal.TerminalGeometryCalculator
import com.example.crc.core.terminal.TerminalText
import com.example.crc.core.terminal.sequence
import com.example.crc.ui.theme.CrcMonoFontFamily
import com.example.crc.ui.theme.CrcTerminalBackground
import com.example.crc.ui.theme.CrcTerminalChrome
import com.example.crc.ui.theme.CrcTerminalText
import kotlinx.coroutines.delay

private const val KeyboardSentinel = "\uE000"
private const val KeyboardEnterDebounceMillis = 300L
private const val GeometryDebounceMillis = 120L
private val TerminalKeyBarLabels = listOf("ESC", "TAB", "CTRL", "UP", "LEFT", "RIGHT", "DOWN")
internal val TerminalKeyRowHeight = 38.dp

internal data class TerminalKeyboardEdit(
    val normalizedValue: String,
    val sequences: List<String>,
    val resetBuffer: Boolean,
)

internal fun terminalKeyboardFieldValue(text: String): TextFieldValue = TextFieldValue(
    text = KeyboardSentinel + text,
    selection = TextRange((KeyboardSentinel + text).length),
)

internal fun computeTerminalKeyboardEdit(previousRaw: String, nextRaw: String): TerminalKeyboardEdit {
    val previous = normalizeTerminalKeyboardValue(previousRaw)
    val next = normalizeTerminalKeyboardValue(nextRaw)
    val (removedCount, addedText) = when {
        next.startsWith(previous) -> 0 to next.removePrefix(previous)
        previous.isNotEmpty() && next.endsWith(previous) && next.length > previous.length ->
            0 to next.removeSuffix(previous)
        else -> {
            val commonPrefix = previous.commonPrefixWith(next)
            (previous.length - commonPrefix.length) to next.removePrefix(commonPrefix)
        }
    }
    val resetBuffer = next.isEmpty() || addedText.contains('\n') || addedText.contains('\r')
    val sequences = buildList {
        repeat(removedCount) {
            add(TerminalControlKey.Backspace.sequence())
        }
        terminalInputSequences(addedText).forEach { sequence ->
            add(sequence)
        }
    }
    return TerminalKeyboardEdit(
        normalizedValue = if (resetBuffer) "" else next,
        sequences = sequences,
        resetBuffer = resetBuffer,
    )
}

private fun normalizeTerminalKeyboardValue(value: String): String = value.replace(KeyboardSentinel, "")

private fun terminalInputSequences(text: String): List<String> = buildList {
    val chunk = StringBuilder()
    var newlinePending = false
    text.forEach { char ->
        if (char == '\n' || char == '\r') {
            if (chunk.isNotEmpty()) {
                add(chunk.toString())
                chunk.clear()
            }
            if (!newlinePending) {
                add(TerminalControlKey.Enter.sequence())
                newlinePending = true
            }
        } else {
            newlinePending = false
            chunk.append(char)
        }
    }
    if (chunk.isNotEmpty()) add(chunk.toString())
}

internal fun shouldSendKeyboardSequence(
    sequence: String,
    nowMillis: Long,
    lastEnterSentAtMillis: Long,
): Boolean {
    return sequence != TerminalControlKey.Enter.sequence() ||
        lastEnterSentAtMillis == 0L ||
        nowMillis - lastEnterSentAtMillis >= KeyboardEnterDebounceMillis
}

internal fun previewTerminalControlKey(key: Key): TerminalControlKey? = when (key) {
    Key.DirectionUp -> TerminalControlKey.ArrowUp
    Key.DirectionDown -> TerminalControlKey.ArrowDown
    Key.DirectionLeft -> TerminalControlKey.ArrowLeft
    Key.DirectionRight -> TerminalControlKey.ArrowRight
    Key.Tab -> TerminalControlKey.Tab
    Key.Escape -> TerminalControlKey.Escape
    else -> null
}

internal fun terminalKeyBarLabels(): List<String> = TerminalKeyBarLabels

internal fun terminalKeyBarBottomSystemPadding(imeBottomPx: Int, navigationBottom: Dp): Dp {
    return if (imeBottomPx > 0) 0.dp else navigationBottom
}

@Composable
internal fun TerminalScreen(
    output: String,
    connected: Boolean,
    onInput: (String) -> Unit,
    onControl: (TerminalControlKey) -> Unit,
    onGeometryChange: (TerminalGeometry) -> Unit,
) {
    val terminalScroll = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val terminalTextStyle = TextStyle(
        color = CrcTerminalText,
        fontFamily = CrcMonoFontFamily,
        fontSize = 11.sp,
        lineHeight = 13.sp,
    )
    var ctrlArmed by remember { mutableStateOf(false) }
    var followOutput by remember { mutableStateOf(true) }
    var keyboardSink by remember { mutableStateOf(terminalKeyboardFieldValue("")) }
    var lastEnterSentAtMillis by remember { mutableStateOf(0L) }
    var terminalSize by remember { mutableStateOf(IntSize.Zero) }
    val cell = textMeasurer.measure("M", style = terminalTextStyle).size
    val geometry = TerminalGeometryCalculator.calculate(
        availableWidthPx = terminalSize.width,
        availableHeightPx = terminalSize.height,
        cellWidthPx = cell.width,
        lineHeightPx = cell.height,
    )
    val bottomSystemPadding = with(density) {
        val imeBottom = WindowInsets.ime.getBottom(this)
        terminalKeyBarBottomSystemPadding(
            imeBottomPx = imeBottom,
            navigationBottom = WindowInsets.navigationBars.getBottom(this).toDp(),
        )
    }

    fun sendTextFromKeyboard(text: String) {
        if (text.isEmpty()) return
        if (ctrlArmed) {
            TerminalText.ctrlSequence(text.first())?.let(onInput)
            text.drop(1).takeIf { it.isNotEmpty() }?.let(onInput)
            ctrlArmed = false
        } else {
            onInput(text)
        }
    }

    LaunchedEffect(connected) {
        if (connected) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(terminalScroll.value) {
        followOutput = terminalScroll.maxValue - terminalScroll.value < 72
    }

    LaunchedEffect(output, terminalScroll.maxValue) {
        if (followOutput) {
            terminalScroll.scrollTo(terminalScroll.maxValue)
        }
    }

    LaunchedEffect(geometry) {
        delay(GeometryDebounceMillis)
        onGeometryChange(geometry)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CrcTerminalBackground),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable {
                    focusRequester.requestFocus()
                    keyboard?.show()
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Text(
                TerminalText.toAnnotatedString(output.ifBlank { "Tap here to open keyboard.\nSSH terminal output will appear here." }),
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { terminalSize = it }
                    .verticalScroll(terminalScroll),
                style = terminalTextStyle,
            )
            BasicTextField(
                value = keyboardSink,
                onValueChange = { next ->
                    val edit = computeTerminalKeyboardEdit(keyboardSink.text, next.text)
                    edit.sequences.forEach { sequence ->
                        val now = SystemClock.elapsedRealtime()
                        if (shouldSendKeyboardSequence(sequence, now, lastEnterSentAtMillis)) {
                            if (sequence == TerminalControlKey.Backspace.sequence()) {
                                onInput(sequence)
                            } else {
                                sendTextFromKeyboard(sequence)
                            }
                            if (sequence == TerminalControlKey.Enter.sequence()) {
                                lastEnterSentAtMillis = now
                            } else if (sequence.isNotEmpty()) {
                                lastEnterSentAtMillis = 0L
                            }
                        }
                    }
                    keyboardSink = if (edit.resetBuffer) {
                        terminalKeyboardFieldValue("")
                    } else {
                        terminalKeyboardFieldValue(edit.normalizedValue)
                    }
                },
                enabled = connected,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (!connected || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        if (ctrlArmed) {
                            latchedHardwareControlKey(event.key)?.let { controlKey ->
                                onControl(controlKey)
                                ctrlArmed = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        previewTerminalControlKey(event.key)?.let { controlKey ->
                            onControl(controlKey)
                            true
                        } ?: false
                    },
                textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.None,
                ),
                decorationBox = {},
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(CrcTerminalBackground)
                .imePadding()
                .padding(bottom = bottomSystemPadding),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(TerminalKeyRowHeight)
                    .padding(vertical = 2.dp),
            ) {
                CrcTermuxKey("ESC", enabled = connected) { onControl(TerminalControlKey.Escape) }
                CrcTermuxKey("TAB", enabled = connected) { onControl(TerminalControlKey.Tab) }
                CrcTermuxKey("CTRL", enabled = connected, active = ctrlArmed) { ctrlArmed = !ctrlArmed }
                CrcTermuxKey("UP", enabled = connected) { onControl(TerminalControlKey.ArrowUp) }
                CrcTermuxKey("LEFT", enabled = connected) { onControl(TerminalControlKey.ArrowLeft) }
                CrcTermuxKey("RIGHT", enabled = connected) { onControl(TerminalControlKey.ArrowRight) }
                CrcTermuxKey("DOWN", enabled = connected) { onControl(TerminalControlKey.ArrowDown) }
            }
        }
    }
}
