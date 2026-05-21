package com.example.crc.core

import com.example.crc.core.terminal.TerminalText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TerminalTextTest {
    @Test
    fun stripsAnsiSequencesForReadableOutput() {
        val output = TerminalText.sanitizeForDisplay(
            "\u001B[01;32mubuntu@host\u001B[00m:~$ tmux ls\u001B[K\r\n\u001B[?2004h",
        )

        assertEquals("ubuntu@host:~$ tmux ls\n", output)
        assertFalse(output.contains("[01;32m"))
        assertFalse(output.contains("[?2004h"))
    }

    @Test
    fun annotatedOutputDoesNotExposeSgrCodes() {
        val output = TerminalText.toAnnotatedString(
            "\u001B[01;32mubuntu@host\u001B[00m:~$",
        )

        assertEquals("ubuntu@host:~$", output.text)
        assertFalse(output.text.contains("[01;32m"))
    }

    @Test
    fun annotatedOutputDoesNotExposeExtendedColorCodes() {
        val output = TerminalText.toAnnotatedString(
            "\u001B[38;5;42;48;5;235mhighlight\u001B[0m",
        )

        assertEquals("highlight", output.text)
        assertFalse(output.text.contains("[38;5"))
    }
}
