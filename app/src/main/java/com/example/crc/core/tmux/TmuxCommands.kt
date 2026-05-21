package com.example.crc.core.tmux

import com.example.crc.core.model.TmuxSession

object TmuxCommands {
    fun listSessions(): String = "tmux ls\n"

    fun attach(sessionName: String, projectPath: String): String =
        "tmux attach -c ${quote(projectPath)} -t ${quote(sessionName)}\n"

    fun forceAttach(sessionName: String, projectPath: String): String =
        "tmux attach -d -c ${quote(projectPath)} -t ${quote(sessionName)}\n"

    fun createCodexSession(sessionName: String, projectPath: String): String =
        "tmux new-session -A -s ${quote(sessionName)} -c ${quote(projectPath)} ${quote("codex")}\n"

    fun codexInProject(projectPath: String): String = "cd ${quote(projectPath)} && codex\n"

    fun detachHint(sessionName: String): String =
        "Detach from tmux with Ctrl-b then d. Reattach with: tmux attach -t ${quote(sessionName)}\n"

    fun parseLs(output: String): List<TmuxSession> = output.lineSequence()
        .filter { it.contains(":") }
        .map { line ->
            val name = line.substringBefore(":").trim()
            val windows = Regex(":\\s*(\\d+)\\s+windows?").find(line)?.groupValues?.get(1)?.toIntOrNull()
            TmuxSession(
                name = name,
                windowCount = windows,
                createdAtText = line.substringAfter("created ", "").substringBefore("]").ifBlank { null },
                attached = line.contains("(attached)"),
                rawLine = line,
            )
        }
        .toList()

    private fun quote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"
}
