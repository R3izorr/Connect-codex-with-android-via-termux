package com.example.crc.core.ssh

import java.nio.charset.StandardCharsets

internal class SshOutputDecoder {
    private var pending = ByteArray(0)

    fun decode(buffer: ByteArray, count: Int): String {
        if (count <= 0 && pending.isEmpty()) return ""
        val bytes = ByteArray(pending.size + count)
        pending.copyInto(bytes)
        buffer.copyInto(bytes, destinationOffset = pending.size, endIndex = count)

        val completeLength = completeUtf8PrefixLength(bytes)
        pending = bytes.copyOfRange(completeLength, bytes.size)
        if (completeLength == 0) return ""
        return String(bytes, 0, completeLength, StandardCharsets.UTF_8)
    }

    private fun completeUtf8PrefixLength(bytes: ByteArray): Int {
        if (bytes.isEmpty()) return 0

        var leadIndex = bytes.lastIndex
        while (leadIndex >= 0 && isContinuation(bytes[leadIndex])) {
            leadIndex--
        }
        if (leadIndex < 0) return bytes.size

        val expectedLength = expectedUtf8Length(bytes[leadIndex])
        val availableLength = bytes.size - leadIndex
        return if (availableLength < expectedLength) leadIndex else bytes.size
    }

    private fun expectedUtf8Length(byte: Byte): Int {
        val value = byte.toInt() and 0xFF
        return when {
            value and 0x80 == 0 -> 1
            value and 0xE0 == 0xC0 -> 2
            value and 0xF0 == 0xE0 -> 3
            value and 0xF8 == 0xF0 -> 4
            else -> 1
        }
    }

    private fun isContinuation(byte: Byte): Boolean {
        val value = byte.toInt() and 0xFF
        return value and 0xC0 == 0x80
    }
}
