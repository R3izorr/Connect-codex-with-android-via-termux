package com.example.crc.core

import com.example.crc.core.terminal.TerminalScreenBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalScreenBufferTest {
    @Test
    fun cursorMovementOverwritesExistingText() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        val output = buffer.consume("hello\rHELLO")

        assertEquals("HELLO", output)
    }

    @Test
    fun clearLineRemovesOldRedrawContent() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        buffer.consume("old text")
        val output = buffer.consume("\r\u001B[Knew")

        assertEquals("new", output)
        assertFalse(output.contains("old"))
    }

    @Test
    fun sgrColorSurvivesRenderingWithoutRawControlJunk() {
        val buffer = TerminalScreenBuffer(cols = 30, rows = 4)

        val output = buffer.consume("\u001B[01;32mubuntu@host\u001B[0m:~$")

        assertEquals("\u001B[01;32mubuntu@host\u001B[0m:~$", output)
        assertFalse(output.contains("[?2004h"))
    }

    @Test
    fun deleteCharsRemovesStaleRedrawText() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        buffer.consume("abcdef")
        val output = buffer.consume("\r\u001B[3P")

        assertEquals("def", output)
    }

    @Test
    fun interruptEchoClearsStaleFullscreenContentBelowPrompt() {
        val buffer = TerminalScreenBuffer(cols = 40, rows = 6)

        buffer.consume("shell prompt\ncodex box top\ncodex box bottom")
        val output = buffer.consume("\u001B[1;1H^C\r\nubuntu@host:~$ ")

        assertEquals("^C\nubuntu@host:~$", output)
        assertFalse(output.contains("codex box"))
    }

    @Test
    fun exactWidthLineDoesNotWrapUntilNextPrintableCharacter() {
        val buffer = TerminalScreenBuffer(cols = 5, rows = 3)

        val output = buffer.consume("abcde")

        assertEquals("abcde", output)
    }

    @Test
    fun exactWidthLineWrapsWhenNextPrintableCharacterArrives() {
        val buffer = TerminalScreenBuffer(cols = 5, rows = 3)

        val output = buffer.consume("abcdef")

        assertEquals("abcde\nf", output)
    }

    @Test
    fun carriageReturnCancelsPendingWrapAtLastColumn() {
        val buffer = TerminalScreenBuffer(cols = 5, rows = 3)

        val output = buffer.consume("abcde\rZ")

        assertEquals("Zbcde", output)
    }

    @Test
    fun sgrAtLastColumnDoesNotForceWrapBeforeReset() {
        val buffer = TerminalScreenBuffer(cols = 5, rows = 3)

        val output = buffer.consume("\u001B[32mabcde\u001B[0m")

        assertEquals("\u001B[32mabcde\u001B[0m", output)
    }

    @Test
    fun scrollRegionKeepsHeaderAndFooterStable() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Hbottom\u001B[5;1Hfooter")
        val output = buffer.consume("\u001B[2;4r\u001B[4;1Htwo\nthree")

        assertEquals("header\nbottom\ntwo\nthree\nfooter", output)
    }

    @Test
    fun scrollRegionDoesNotPushHeaderIntoScrollback() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        buffer.consume("top\none\nbottom\nstatus")
        val output = buffer.consume("\u001B[2;3r\u001B[3;1H\u001B[Ktwo\nthree")

        assertEquals("top\ntwo\nthree\nstatus", output)
    }

    @Test
    fun resetScrollRegionRestoresFullScreenScrollback() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 3, scrollbackLimit = 10)

        buffer.consume("top\nmid\nstatus")
        buffer.consume("\u001B[2;3r\u001B[3;1Hin-region\n")
        val output = buffer.consume("\u001B[r\u001B[3;1Hfull\nnext")

        assertEquals("top\nin-region\nfull\nnext", output)
    }

    @Test
    fun insertLineOutsideScrollRegionDoesNotCrashOrDisturbFixedLines() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Htwo\u001B[5;1Hfooter")
        val output = buffer.consume("\u001B[2;4r\u001B[5;1H\u001B[L")

        assertEquals("header\none\ntwo\n\nfooter", output)
    }

    @Test
    fun deleteLineOutsideScrollRegionDoesNotCrashOrDisturbFixedLines() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Htwo\u001B[5;1Hfooter")
        val output = buffer.consume("\u001B[2;4r\u001B[1;1H\u001B[M")

        assertEquals("header\none\ntwo\nfooter", output)
    }

    @Test
    fun newlineOutsideScrollRegionDoesNotCrashAtScreenBottom() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Htwo\u001B[5;1Hfooter")
        val output = buffer.consume("\u001B[2;4r\u001B[5;7H\n")

        assertEquals("header\none\ntwo\n\nfooter", output)
    }

    @Test
    fun reverseIndexAboveScrollRegionDoesNotCrashOrDisturbFixedLines() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Htwo\u001B[5;1Hfooter")
        val output = buffer.consume("\u001B[2;4r\u001B[1;1H\u001BM!")

        assertEquals("!eader\none\ntwo\nfooter", output)
    }

    @Test
    fun splitCsiSequenceIsBufferedAcrossConsumes() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        assertEquals("", buffer.consume("\u001B[32"))
        val output = buffer.consume("mgreen\u001B[0m")

        assertEquals("\u001B[32mgreen\u001B[0m", output)
    }

    @Test
    fun splitCursorMovementSequenceIsBufferedAcrossConsumes() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        buffer.consume("old text")
        assertEquals("old text", buffer.consume("\r\u001B"))
        assertEquals("new", buffer.consume("[Knew"))
    }

    @Test
    fun splitOscSequenceIsBufferedAndDroppedAcrossConsumes() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)

        assertEquals("", buffer.consume("\u001B]0;crc"))
        val output = buffer.consume("\u0007ready")

        assertEquals("ready", output)
    }

    @Test
    fun clearScrollbackSequencePreservesVisibleScreen() {
        val buffer = TerminalScreenBuffer(cols = 10, rows = 2, scrollbackLimit = 10)

        buffer.consume("one\ntwo\nthree")
        val output = buffer.consume("\u001B[3J")

        assertEquals("two\nthree", output)
    }

    @Test
    fun clearScrollbackThenFullScreenClearProducesFreshScreen() {
        val buffer = TerminalScreenBuffer(cols = 10, rows = 2, scrollbackLimit = 10)

        buffer.consume("one\ntwo\nthree")
        val output = buffer.consume("\u001B[3J\u001B[2Jfresh")

        assertEquals("fresh", output)
    }

    @Test
    fun decSoftResetRestoresFullScreenScrollRegion() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 3, scrollbackLimit = 10)

        buffer.consume("top\nmid\nstatus")
        buffer.consume("\u001B[2;3r\u001B[3;1Hinside\n")
        val output = buffer.consume("\u001B[!p\u001B[3;1Hfull\nnext")

        assertEquals("top\ninside\nfull\nnext", output)
    }

    @Test
    fun cursorPositionQueryRepliesWithCurrentCursor() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)
        val replies = mutableListOf<String>()

        buffer.consume("abc\nxy")
        val output = buffer.consume("\u001B[6n", replies::add)

        assertEquals("abc\nxy", output)
        assertEquals(listOf("\u001B[2;3R"), replies)
    }

    @Test
    fun deviceAttributeQueriesReplyWithoutChangingVisibleScreen() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 4)
        val replies = mutableListOf<String>()

        val output = buffer.consume("\u001B[c\u001B[>c\u001B[5n", replies::add)

        assertEquals("", output)
        assertEquals(
            listOf(
                "\u001B[?1;2c",
                "\u001B[>0;0;0c",
                "\u001B[0n",
            ),
            replies,
        )
    }

    @Test
    fun resizePreservesScrollRegionStateForLaterRedraws() {
        val buffer = TerminalScreenBuffer(cols = 20, rows = 5)

        buffer.consume("\u001B[1;1Hheader\u001B[2;1Hone\u001B[3;1Htwo\u001B[5;1Hfooter")
        buffer.consume("\u001B[2;4r")
        buffer.resize(20, 6)
        val output = buffer.consume("\u001B[4;1Hthree\nfour")

        assertEquals("header\ntwo\nthree\nfour\nfooter", output)
        assertTrue(output.contains("footer"))
    }
}
