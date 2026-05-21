package com.example.crc.core.terminal

import com.example.crc.core.model.TerminalControlKey

fun TerminalControlKey.sequence(): String = when (this) {
    TerminalControlKey.CtrlC -> "\u0003"
    TerminalControlKey.CtrlD -> "\u0004"
    TerminalControlKey.CtrlB -> "\u0002"
    TerminalControlKey.Escape -> "\u001B"
    TerminalControlKey.Tab -> "\t"
    TerminalControlKey.Backspace -> "\u007F"
    TerminalControlKey.Enter -> "\r"
    TerminalControlKey.ArrowUp -> "\u001B[A"
    TerminalControlKey.ArrowDown -> "\u001B[B"
    TerminalControlKey.ArrowLeft -> "\u001B[D"
    TerminalControlKey.ArrowRight -> "\u001B[C"
}
