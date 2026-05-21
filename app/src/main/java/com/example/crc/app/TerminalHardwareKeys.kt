package com.example.crc.app

import androidx.compose.ui.input.key.Key
import com.example.crc.core.model.TerminalControlKey

internal fun latchedHardwareControlKey(key: Key): TerminalControlKey? = when (key) {
    Key.C -> TerminalControlKey.CtrlC
    Key.B -> TerminalControlKey.CtrlB
    else -> null
}
