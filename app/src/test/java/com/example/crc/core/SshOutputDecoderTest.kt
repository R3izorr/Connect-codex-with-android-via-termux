package com.example.crc.core

import com.example.crc.core.ssh.SshOutputDecoder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class SshOutputDecoderTest {
    @Test
    fun asciiOutputDecodesImmediately() {
        val decoder = SshOutputDecoder()
        val bytes = "plain output".toByteArray(StandardCharsets.UTF_8)

        assertEquals("plain output", decoder.decode(bytes, bytes.size))
    }

    @Test
    fun splitUtf8SequenceIsBufferedAcrossReads() {
        val decoder = SshOutputDecoder()
        val bytes = "┌─ status".toByteArray(StandardCharsets.UTF_8)

        assertEquals("", decoder.decode(bytes.copyOfRange(0, 2), 2))
        assertEquals("┌─ status", decoder.decode(bytes.copyOfRange(2, bytes.size), bytes.size - 2))
    }

    @Test
    fun splitUtf8AfterAsciiKeepsCompletePrefixVisible() {
        val decoder = SshOutputDecoder()
        val bytes = "box └".toByteArray(StandardCharsets.UTF_8)

        assertEquals("box ", decoder.decode(bytes.copyOfRange(0, 5), 5))
        assertEquals("└", decoder.decode(bytes.copyOfRange(5, bytes.size), bytes.size - 5))
    }
}
