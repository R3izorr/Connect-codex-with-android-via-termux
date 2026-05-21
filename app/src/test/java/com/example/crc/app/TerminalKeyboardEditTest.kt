package com.example.crc.app

import com.example.crc.core.model.TerminalControlKey
import com.example.crc.core.terminal.sequence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalKeyboardEditTest {
    @Test
    fun appendedTextOnlySendsNewDelta() {
        val first = computeTerminalKeyboardEdit("\uE000", "\uE000lol")
        val second = computeTerminalKeyboardEdit("\uE000lol", "\uE000lol\n")

        assertEquals(listOf("lol"), first.sequences)
        assertFalse(first.resetBuffer)
        assertEquals(listOf(TerminalControlKey.Enter.sequence()), second.sequences)
        assertTrue(second.resetBuffer)
    }

    @Test
    fun newlineInsideTextIsNormalizedToTerminalEnter() {
        val edit = computeTerminalKeyboardEdit("\uE000", "\uE000/status\n")

        assertEquals(listOf("/status", TerminalControlKey.Enter.sequence()), edit.sequences)
        assertTrue(edit.resetBuffer)
    }

    @Test
    fun repeatedImeNewlinesCollapseToOneTerminalEnter() {
        val edit = computeTerminalKeyboardEdit("\uE000", "\uE000\n\n\n")

        assertEquals(listOf(TerminalControlKey.Enter.sequence()), edit.sequences)
        assertTrue(edit.resetBuffer)
    }

    @Test
    fun duplicateEnterBurstIsDebounced() {
        val enter = TerminalControlKey.Enter.sequence()

        assertTrue(shouldSendKeyboardSequence(enter, nowMillis = 1_000, lastEnterSentAtMillis = 0))
        assertFalse(shouldSendKeyboardSequence(enter, nowMillis = 1_100, lastEnterSentAtMillis = 1_000))
        assertTrue(shouldSendKeyboardSequence(enter, nowMillis = 1_400, lastEnterSentAtMillis = 1_000))
        assertTrue(shouldSendKeyboardSequence("x", nowMillis = 1_100, lastEnterSentAtMillis = 1_000))
    }

    @Test
    fun backspaceSendsSingleDelete() {
        val edit = computeTerminalKeyboardEdit("\uE000test", "\uE000tes")

        assertEquals(listOf(TerminalControlKey.Backspace.sequence()), edit.sequences)
        assertEquals("tes", edit.normalizedValue)
        assertFalse(edit.resetBuffer)
    }

    @Test
    fun replacementSendsBackspaceThenReplacementSuffix() {
        val edit = computeTerminalKeyboardEdit("\uE000abc", "\uE000ax")

        assertEquals(
            listOf(
                TerminalControlKey.Backspace.sequence(),
                TerminalControlKey.Backspace.sequence(),
                "x",
            ),
            edit.sequences,
        )
        assertEquals("ax", edit.normalizedValue)
    }

    @Test
    fun prependedImeCharacterIsRecoveredAsAppend() {
        val edit = computeTerminalKeyboardEdit("\uE000l", "\uE000sl")

        assertEquals(listOf("s"), edit.sequences)
        assertEquals("sl", edit.normalizedValue)
        assertFalse(edit.resetBuffer)
    }

    @Test
    fun keyboardFieldValuePinsSelectionAtEnd() {
        val value = terminalKeyboardFieldValue("ls")

        assertEquals("\uE000ls", value.text)
        assertEquals(value.text.length, value.selection.start)
        assertEquals(value.text.length, value.selection.end)
    }
}
