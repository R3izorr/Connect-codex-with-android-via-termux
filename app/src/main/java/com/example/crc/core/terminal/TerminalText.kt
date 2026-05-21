package com.example.crc.core.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object TerminalText {
    private val osc = Regex("\u001B\\][^\u0007]*(?:\u0007|\u001B\\\\)")
    private val csi = Regex("\u001B\\[(?![0-9;]*m)[0-?]*[ -/]*[@-~]")
    private val sgr = Regex("\u001B\\[([0-9;]*)m")
    private val control = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

    fun sanitizeForDisplay(value: String): String = value
        .replace(osc, "")
        .replace(csi, "")
        .replace(sgr, "")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace(control, "")

    fun toAnnotatedString(value: String): AnnotatedString {
        val cleaned = value
            .replace(osc, "")
            .replace(csi, "")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        return AnnotatedString.Builder().apply {
            var cursor = 0
            var style = SpanStyle(color = Color.White)
            sgr.findAll(cleaned).forEach { match ->
                append(cleanDisplayText(cleaned.substring(cursor, match.range.first)), style)
                style = updateStyle(style, match.groupValues[1])
                cursor = match.range.last + 1
            }
            append(cleanDisplayText(cleaned.substring(cursor)), style)
        }.toAnnotatedString()
    }

    fun ctrlSequence(char: Char): String? {
        val lower = char.lowercaseChar()
        return if (lower in 'a'..'z') {
            ((lower.code - 'a'.code) + 1).toChar().toString()
        } else {
            null
        }
    }

    private fun AnnotatedString.Builder.append(text: String, style: SpanStyle) {
        if (text.isNotEmpty()) {
            withStyle(style) {
                append(text)
            }
        }
    }

    private fun cleanDisplayText(value: String): String = value.replace(control, "")

    private fun updateStyle(current: SpanStyle, rawCodes: String): SpanStyle {
        val codes = rawCodes.ifBlank { "0" }.split(';').mapNotNull { it.toIntOrNull() }
        var style = current
        var index = 0
        while (index < codes.size) {
            val code = codes[index]
            style = when (code) {
                0 -> SpanStyle(color = Color.White)
                1 -> style.copy(fontWeight = FontWeight.Bold)
                2, 22 -> style.copy(fontWeight = FontWeight.Normal)
                7 -> style.copy(color = Color.Black, background = Color.White)
                27 -> style.copy(color = Color.White, background = Color.Transparent)
                30 -> style.copy(color = ansiColor(0))
                31 -> style.copy(color = ansiColor(1))
                32 -> style.copy(color = ansiColor(2))
                33 -> style.copy(color = ansiColor(3))
                34 -> style.copy(color = ansiColor(4))
                35 -> style.copy(color = ansiColor(5))
                36 -> style.copy(color = ansiColor(6))
                37 -> style.copy(color = ansiColor(7))
                39 -> style.copy(color = Color.White)
                40 -> style.copy(background = ansiColor(0))
                41 -> style.copy(background = ansiColor(1))
                42 -> style.copy(background = ansiColor(2))
                43 -> style.copy(background = ansiColor(3))
                44 -> style.copy(background = ansiColor(4))
                45 -> style.copy(background = ansiColor(5))
                46 -> style.copy(background = ansiColor(6))
                47 -> style.copy(background = ansiColor(7))
                49 -> style.copy(background = Color.Transparent)
                90 -> style.copy(color = ansiColor(8))
                91 -> style.copy(color = ansiColor(9))
                92 -> style.copy(color = ansiColor(10))
                93 -> style.copy(color = ansiColor(11))
                94 -> style.copy(color = ansiColor(12))
                95 -> style.copy(color = ansiColor(13))
                96 -> style.copy(color = ansiColor(14))
                97 -> style.copy(color = ansiColor(15))
                100 -> style.copy(background = ansiColor(8))
                101 -> style.copy(background = ansiColor(9))
                102 -> style.copy(background = ansiColor(10))
                103 -> style.copy(background = ansiColor(11))
                104 -> style.copy(background = ansiColor(12))
                105 -> style.copy(background = ansiColor(13))
                106 -> style.copy(background = ansiColor(14))
                107 -> style.copy(background = ansiColor(15))
                38, 48 -> {
                    val color = extendedColor(codes, index)
                    if (color != null && code == 38) {
                        style.copy(color = color)
                    } else if (color != null) {
                        style.copy(background = color)
                    } else {
                        style
                    }.also {
                        index += if (codes.getOrNull(index + 1) == 5) 2 else if (codes.getOrNull(index + 1) == 2) 4 else 0
                    }
                }
                else -> style
            }
            index++
        }
        return style
    }

    private fun extendedColor(codes: List<Int>, index: Int): Color? {
        return when (codes.getOrNull(index + 1)) {
            5 -> codes.getOrNull(index + 2)?.let(::ansiColor)
            2 -> {
                val r = codes.getOrNull(index + 2) ?: return null
                val g = codes.getOrNull(index + 3) ?: return null
                val b = codes.getOrNull(index + 4) ?: return null
                Color(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
            }
            else -> null
        }
    }

    private fun ansiColor(code: Int): Color {
        val base = listOf(
            Color(0xFF000000),
            Color(0xFFFF5555),
            Color(0xFF50FA7B),
            Color(0xFFF1FA8C),
            Color(0xFF8BE9FD),
            Color(0xFFFF79C6),
            Color(0xFF8BE9FD),
            Color(0xFFEFEFEF),
            Color(0xFF8A8F98),
            Color(0xFFFF6E6E),
            Color(0xFF69FF94),
            Color(0xFFFFFF99),
            Color(0xFFA4D7FF),
            Color(0xFFFF92DF),
            Color(0xFFA4FFFF),
            Color.White,
        )
        if (code in base.indices) return base[code]
        if (code in 16..231) {
            val cube = code - 16
            val r = cube / 36
            val g = (cube / 6) % 6
            val b = cube % 6
            return Color(colorStep(r), colorStep(g), colorStep(b))
        }
        if (code in 232..255) {
            val level = 8 + (code - 232) * 10
            return Color(level, level, level)
        }
        return Color.White
    }

    private fun colorStep(value: Int): Int = if (value == 0) 0 else 55 + value * 40
}
