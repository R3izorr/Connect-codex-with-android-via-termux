package com.example.crc.core.terminal

class TerminalScreenBuffer(
    cols: Int = 80,
    rows: Int = 36,
    private val scrollbackLimit: Int = 300,
) {
    private var cols = cols
    private var rows = rows
    private val scrollback = ArrayDeque<String>()
    private val screen = MutableList(rows) { blankRow(cols) }
    private var row = 0
    private var col = 0
    private var savedRow = 0
    private var savedCol = 0
    private var activeStyle = ""
    private var pendingWrap = false
    private var scrollTop = 0
    private var scrollBottom = rows - 1
    private var originMode = false
    private var pendingEscape = ""

    fun reset() {
        scrollback.clear()
        screen.forEach { clearCells(it) }
        row = 0
        col = 0
        savedRow = 0
        savedCol = 0
        activeStyle = ""
        pendingWrap = false
        scrollTop = 0
        scrollBottom = rows - 1
        originMode = false
        pendingEscape = ""
    }

    fun resize(nextCols: Int, nextRows: Int) {
        if (nextCols <= 0 || nextRows <= 0) return
        if (nextCols == cols && nextRows == rows) return

        if (nextCols != cols) {
            screen.forEach { line ->
                if (nextCols > cols) {
                    repeat(nextCols - cols) { line.add(Cell()) }
                } else {
                    repeat(cols - nextCols) {
                        if (line.isNotEmpty()) line.removeAt(line.lastIndex)
                    }
                }
            }
            cols = nextCols
            col = col.coerceIn(0, cols - 1)
            savedCol = savedCol.coerceIn(0, cols - 1)
            pendingWrap = false
        }

        if (nextRows < rows) {
            val removedCount = rows - nextRows
            repeat(removedCount) {
                pushScrollback(renderLine(screen.removeAt(0)))
            }
            row = (row - removedCount).coerceIn(0, nextRows - 1)
            savedRow = (savedRow - removedCount).coerceIn(0, nextRows - 1)
            scrollTop = (scrollTop - removedCount).coerceAtLeast(0)
            scrollBottom = (scrollBottom - removedCount).coerceAtLeast(0)
        } else if (nextRows > rows) {
            repeat(nextRows - rows) {
                screen.add(blankRow(cols))
            }
        }

        rows = nextRows
        scrollTop = scrollTop.coerceIn(0, rows - 1)
        scrollBottom = scrollBottom.coerceIn(scrollTop, rows - 1)
        if (scrollBottom <= scrollTop && rows > 1) {
            scrollTop = 0
            scrollBottom = rows - 1
        }
        row = row.coerceIn(0, rows - 1)
        savedRow = savedRow.coerceIn(0, rows - 1)
    }

    fun consume(input: String, onReply: (String) -> Unit = {}): String {
        val data = pendingEscape + input
        pendingEscape = ""
        val clearStaleTuiAfterInterrupt = data.contains("^C") || data.contains('\u0003')
        var i = 0
        while (i < data.length) {
            if (i + 1 < data.length && data[i] == '^' && data[i + 1] == 'C') {
                put('^')
                put('C')
                clearLine(0)
                i += 2
                continue
            }
            when (val ch = data[i]) {
                '\u001B' -> {
                    if (!hasCompleteEscape(data, i)) {
                        pendingEscape = data.substring(i)
                        i = data.length
                    } else {
                        i = consumeEscape(data, i, onReply)
                    }
                }
                '\r' -> {
                    col = 0
                    pendingWrap = false
                    i++
                }
                '\n' -> {
                    newline()
                    i++
                }
                '\b', '\u007F' -> {
                    if (col > 0) col--
                    pendingWrap = false
                    i++
                }
                in '\u0000'..'\u001F' -> i++
                else -> {
                    put(ch)
                    i++
                }
            }
        }
        if (clearStaleTuiAfterInterrupt) clearScreen(0)
        return render()
    }

    private fun hasCompleteEscape(input: String, start: Int): Boolean {
        if (start + 1 >= input.length) return false
        return when (input[start + 1]) {
            '[' -> input.asSequence().drop(start + 2).any { it in '@'..'~' }
            ']' -> hasCompleteOsc(input, start + 2)
            '(', ')' -> start + 2 < input.length
            else -> true
        }
    }

    private fun hasCompleteOsc(input: String, start: Int): Boolean {
        var i = start
        while (i < input.length) {
            if (input[i] == '\u0007') return true
            if (input[i] == '\u001B' && i + 1 < input.length && input[i + 1] == '\\') return true
            i++
        }
        return false
    }

    fun render(): String = buildString {
        scrollback.forEach { line ->
            appendLine(line)
        }
        screen.forEachIndexed { index, chars ->
            val line = renderLine(chars)
            if (line.isNotEmpty() || index <= row) {
                appendLine(line)
            }
        }
    }.trimEnd()

    private fun consumeEscape(input: String, start: Int, onReply: (String) -> Unit): Int {
        if (start + 1 >= input.length) return start + 1
        return when (input[start + 1]) {
            '[' -> consumeCsi(input, start + 2, onReply)
            ']' -> consumeOsc(input, start + 2)
            '(', ')' -> (start + 3).coerceAtMost(input.length)
            'c' -> {
                reset()
                start + 2
            }
            'D' -> {
                newline()
                start + 2
            }
            'E' -> {
                col = 0
                newline()
                start + 2
            }
            'M' -> {
                reverseIndex()
                start + 2
            }
            '7' -> {
                saveCursor()
                start + 2
            }
            '8' -> {
                restoreCursor()
                start + 2
            }
            '=', '>' -> start + 2
            else -> start + 2
        }
    }

    private fun consumeOsc(input: String, start: Int): Int {
        var i = start
        while (i < input.length) {
            if (input[i] == '\u0007') return i + 1
            if (input[i] == '\u001B' && i + 1 < input.length && input[i + 1] == '\\') return i + 2
            i++
        }
        return input.length
    }

    private fun consumeCsi(input: String, start: Int, onReply: (String) -> Unit): Int {
        var i = start
        while (i < input.length && input[i] !in '@'..'~') i++
        if (i >= input.length) return input.length
        val rawParams = input.substring(start, i)
        val intermediate = rawParams.takeWhile { it in ' '..'/' }
        val secondaryDeviceAttributes = rawParams.startsWith(">")
        if (input[i] == 'p' && intermediate == "!") {
            softReset()
            return i + 1
        }
        val privateMode = rawParams.startsWith("?")
        val params = rawParams.removePrefix("?")
        val nums = params.split(';').map { it.toIntOrNull() ?: 0 }
        when (input[i]) {
            '@' -> insertBlankChars(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'A' -> row = (row - (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtLeast(0)
            'B' -> row = (row + (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtMost(rows - 1)
            'C' -> col = (col + (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtMost(cols - 1)
            'D' -> col = (col - (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtLeast(0)
            'E' -> {
                row = (row + (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtMost(rows - 1)
                col = 0
            }
            'F' -> {
                row = (row - (nums.firstOrNull()?.takeIf { it > 0 } ?: 1)).coerceAtLeast(0)
                col = 0
            }
            'G' -> col = ((nums.firstOrNull()?.takeIf { it > 0 } ?: 1) - 1).coerceIn(0, cols - 1)
            'H', 'f' -> {
                row = absoluteRow(nums.getOrNull(0)?.takeIf { it > 0 } ?: 1)
                col = ((nums.getOrNull(1)?.takeIf { it > 0 } ?: 1) - 1).coerceIn(0, cols - 1)
            }
            'J' -> clearScreen(nums.firstOrNull() ?: 0)
            'K' -> clearLine(nums.firstOrNull() ?: 0)
            'L' -> insertLines(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'M' -> deleteLines(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'P' -> deleteChars(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'S' -> scrollUp(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'T' -> scrollDown(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'X' -> eraseChars(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'd' -> row = absoluteRow(nums.firstOrNull()?.takeIf { it > 0 } ?: 1)
            'm' -> updateStyle(params)
            'n' -> handleDeviceStatusQuery(rawParams, nums, privateMode, onReply)
            'r' -> setScrollRegion(nums)
            's' -> saveCursor()
            'u' -> restoreCursor()
            'c' -> {
                val reply = if (secondaryDeviceAttributes) {
                    "\u001B[>0;0;0c"
                } else {
                    "\u001B[?1;2c"
                }
                onReply(reply)
            }
            'h', 'l' -> if (privateMode) {
                if (nums.any { it == 1049 || it == 47 || it == 1047 }) clearScreen(2)
                if (nums.any { it == 6 }) originMode = input[i] == 'h'
            }
        }
        if (input[i] != 'm') pendingWrap = false
        return i + 1
    }

    private fun clearScreen(mode: Int) {
        when (mode) {
            0 -> {
                clearLine(0)
                for (r in (row + 1) until rows) clearCells(screen[r])
            }
            1 -> {
                for (r in 0 until row) clearCells(screen[r])
                clearLine(1)
            }
            2 -> {
                screen.forEach { clearCells(it) }
                row = 0
                col = 0
                pendingWrap = false
            }
            3 -> scrollback.clear()
        }
    }

    private fun clearLine(mode: Int) {
        pendingWrap = false
        when (mode) {
            0 -> for (c in col until cols) screen[row][c].clear()
            1 -> for (c in 0..col) screen[row][c].clear()
            2 -> clearCells(screen[row])
        }
    }

    private fun put(ch: Char) {
        if (ch == '\t') {
            repeat(4 - (col % 4)) { put(' ') }
            return
        }
        if (pendingWrap) {
            newline()
            pendingWrap = false
        }
        screen[row][col].char = ch
        screen[row][col].style = activeStyle
        if (col == cols - 1) {
            pendingWrap = true
        } else {
            col++
        }
    }

    private fun reverseIndex() {
        pendingWrap = false
        if (row == scrollTop) {
            screen.add(scrollTop, MutableList(cols) { Cell() })
            screen.removeAt(scrollBottom + 1)
        } else {
            row = (row - 1).coerceAtLeast(0)
        }
    }

    private fun insertBlankChars(count: Int) {
        pendingWrap = false
        repeat(count.coerceAtMost(cols - col)) {
            screen[row].add(col, Cell())
            screen[row].removeAt(cols)
        }
    }

    private fun deleteChars(count: Int) {
        pendingWrap = false
        repeat(count.coerceAtMost(cols - col)) {
            screen[row].removeAt(col)
            screen[row].add(Cell())
        }
    }

    private fun eraseChars(count: Int) {
        pendingWrap = false
        val end = (col + count).coerceAtMost(cols)
        for (c in col until end) screen[row][c].clear()
    }

    private fun insertLines(count: Int) {
        pendingWrap = false
        if (row !in scrollTop..scrollBottom) return
        repeat(count.coerceAtMost(scrollBottom - row + 1)) {
            screen.add(row, MutableList(cols) { Cell() })
            screen.removeAt(scrollBottom + 1)
        }
    }

    private fun deleteLines(count: Int) {
        pendingWrap = false
        if (row !in scrollTop..scrollBottom) return
        repeat(count.coerceAtMost(scrollBottom - row + 1)) {
            screen.removeAt(row)
            screen.add(scrollBottom, MutableList(cols) { Cell() })
        }
    }

    private fun scrollUp(count: Int) {
        pendingWrap = false
        repeat(count.coerceAtMost(scrollBottom - scrollTop + 1)) {
            val line = renderLine(screen.removeAt(scrollTop))
            if (scrollTop == 0 && scrollBottom == rows - 1) pushScrollback(line)
            screen.add(scrollBottom, MutableList(cols) { Cell() })
        }
    }

    private fun scrollDown(count: Int) {
        pendingWrap = false
        repeat(count.coerceAtMost(scrollBottom - scrollTop + 1)) {
            screen.add(scrollTop, MutableList(cols) { Cell() })
            screen.removeAt(scrollBottom + 1)
        }
    }

    private fun newline() {
        col = 0
        pendingWrap = false
        if (row == scrollBottom) {
            scrollUp(1)
        } else {
            row = (row + 1).coerceAtMost(rows - 1)
        }
    }

    private fun setScrollRegion(nums: List<Int>) {
        val top = ((nums.getOrNull(0)?.takeIf { it > 0 } ?: 1) - 1).coerceIn(0, rows - 1)
        val bottom = ((nums.getOrNull(1)?.takeIf { it > 0 } ?: rows) - 1).coerceIn(0, rows - 1)
        if (top < bottom) {
            scrollTop = top
            scrollBottom = bottom
        } else {
            scrollTop = 0
            scrollBottom = rows - 1
        }
        row = if (originMode) scrollTop else 0
        col = 0
        pendingWrap = false
    }

    private fun absoluteRow(oneBasedRow: Int): Int {
        val zeroBased = oneBasedRow - 1
        return if (originMode) {
            (scrollTop + zeroBased).coerceIn(scrollTop, scrollBottom)
        } else {
            zeroBased.coerceIn(0, rows - 1)
        }
    }

    private fun pushScrollback(line: String) {
        scrollback.addLast(line)
        while (scrollback.size > scrollbackLimit) scrollback.removeFirst()
    }

    private fun saveCursor() {
        savedRow = row
        savedCol = col
    }

    private fun restoreCursor() {
        row = savedRow.coerceIn(0, rows - 1)
        col = savedCol.coerceIn(0, cols - 1)
        pendingWrap = false
    }

    private fun updateStyle(params: String) {
        val codes = params.ifBlank { "0" }.split(';').mapNotNull { it.toIntOrNull() }
        activeStyle = if (codes.isEmpty() || codes.any { it == 0 }) "" else params
    }

    private fun handleDeviceStatusQuery(
        rawParams: String,
        nums: List<Int>,
        privateMode: Boolean,
        onReply: (String) -> Unit,
    ) {
        val first = nums.firstOrNull() ?: 0
        when {
            privateMode && first == 6 -> onReply("\u001B[?${row + 1};${col + 1}R")
            !privateMode && first == 6 -> onReply("\u001B[${row + 1};${col + 1}R")
            !privateMode && first == 5 -> onReply("\u001B[0n")
            rawParams.isBlank() -> onReply("\u001B[0n")
        }
    }

    private fun softReset() {
        activeStyle = ""
        pendingWrap = false
        scrollTop = 0
        scrollBottom = rows - 1
        originMode = false
        savedRow = row.coerceIn(0, rows - 1)
        savedCol = col.coerceIn(0, cols - 1)
    }

    private fun clearCells(cells: MutableList<Cell>) {
        cells.forEach { it.clear() }
    }

    private fun blankRow(width: Int): MutableList<Cell> = MutableList(width) { Cell() }

    private fun renderLine(cells: List<Cell>): String {
        val end = cells.indexOfLast { it.char != ' ' }
        if (end < 0) return ""
        var style = ""
        return buildString {
            for (index in 0..end) {
                val cell = cells[index]
                if (cell.style != style) {
                    append("\u001B[")
                    append(cell.style.ifBlank { "0" })
                    append('m')
                    style = cell.style
                }
                append(cell.char)
            }
            if (style.isNotEmpty()) append("\u001B[0m")
        }
    }

    private data class Cell(
        var char: Char = ' ',
        var style: String = "",
    ) {
        fun clear() {
            char = ' '
            style = ""
        }
    }
}
