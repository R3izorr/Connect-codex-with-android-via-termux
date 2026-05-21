package com.example.crc.app

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crc.core.model.TerminalControlKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TerminalHardwareKeysTest {
    @Test
    fun latchedHardwareCMapsToCtrlC() {
        assertEquals(TerminalControlKey.CtrlC, latchedHardwareControlKey(Key.C))
    }

    @Test
    fun latchedHardwareBMapsToCtrlB() {
        assertEquals(TerminalControlKey.CtrlB, latchedHardwareControlKey(Key.B))
    }

    @Test
    fun unrelatedHardwareKeyDoesNotMap() {
        assertNull(latchedHardwareControlKey(Key.DirectionUp))
    }

    @Test
    fun previewControlMappingKeepsArrowKeys() {
        assertEquals(TerminalControlKey.ArrowUp, previewTerminalControlKey(Key.DirectionUp))
        assertEquals(TerminalControlKey.Tab, previewTerminalControlKey(Key.Tab))
        assertEquals(TerminalControlKey.Escape, previewTerminalControlKey(Key.Escape))
    }

    @Test
    fun previewControlMappingDoesNotDoubleHandleEnterOrBackspace() {
        assertNull(previewTerminalControlKey(Key.Enter))
        assertNull(previewTerminalControlKey(Key.Backspace))
    }

    @Test
    fun keyBarExposesRequiredTerminalKeys() {
        assertEquals(
            listOf("ESC", "TAB", "CTRL", "UP", "LEFT", "RIGHT", "DOWN"),
            terminalKeyBarLabels(),
        )
    }

    @Test
    fun keyBarSkipsNavigationPaddingWhileImeIsVisible() {
        assertEquals(0.dp, terminalKeyBarBottomSystemPadding(imeBottomPx = 240, navigationBottom = 24.dp))
        assertEquals(24.dp, terminalKeyBarBottomSystemPadding(imeBottomPx = 0, navigationBottom = 24.dp))
    }

    @Test
    fun keyBarKeepsFixedContentHeightOutsideInsetPadding() {
        assertEquals(38.dp, TerminalKeyRowHeight)
        assertEquals(36.dp, TerminalKeyButtonHeight)
    }

    @Test
    fun keyBarUsesCompactButtonChromeForSevenControls() {
        assertEquals(2.dp, TerminalKeyHorizontalPadding)
        assertEquals(12.sp, TerminalKeyFontSize)
    }
}
