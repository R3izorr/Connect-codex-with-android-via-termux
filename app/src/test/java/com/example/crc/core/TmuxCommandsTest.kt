package com.example.crc.core

import com.example.crc.core.tmux.TmuxCommands
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TmuxCommandsTest {
    @Test
    fun createCommandQuotesProjectPath() {
        val command = TmuxCommands.createCodexSession("codex-main", "/home/me/project one")

        assertTrue(command.contains("tmux new-session -A"))
        assertTrue(command.contains("-s 'codex-main'"))
        assertTrue(command.contains("-c '/home/me/project one'"))
        assertTrue(command.contains("'codex'"))
    }

    @Test
    fun attachCommandCarriesProjectPath() {
        val command = TmuxCommands.attach("codex-main", "/home/me/project one")

        assertEquals("tmux attach -c '/home/me/project one' -t 'codex-main'\n", command)
    }

    @Test
    fun forceAttachCommandCarriesProjectPath() {
        val command = TmuxCommands.forceAttach("codex-main", "/home/me/project one")

        assertEquals("tmux attach -d -c '/home/me/project one' -t 'codex-main'\n", command)
    }

    @Test
    fun parseTmuxLs() {
        val sessions = TmuxCommands.parseLs("codex: 1 windows (created Tue May 14 10:00:00 2026) (attached)\n")

        assertEquals(1, sessions.size)
        assertEquals("codex", sessions.first().name)
        assertEquals(1, sessions.first().windowCount)
        assertTrue(sessions.first().attached)
    }
}
