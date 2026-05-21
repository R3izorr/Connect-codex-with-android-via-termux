package com.example.crc.core.terminal

data class TerminalGeometry(
    val cols: Int,
    val rows: Int,
    val pixelWidth: Int,
    val pixelHeight: Int,
)

object TerminalGeometryCalculator {
    private const val DefaultCols = 80
    private const val DefaultRows = 24
    private const val MinCols = 24
    private const val MinRows = 8
    private const val MaxCols = 220
    private const val MaxRows = 120

    fun calculate(
        availableWidthPx: Int,
        availableHeightPx: Int,
        cellWidthPx: Int,
        lineHeightPx: Int,
    ): TerminalGeometry {
        if (
            availableWidthPx <= 0 ||
            availableHeightPx <= 0 ||
            cellWidthPx <= 0 ||
            lineHeightPx <= 0
        ) {
            return TerminalGeometry(
                cols = DefaultCols,
                rows = DefaultRows,
                pixelWidth = DefaultCols * 8,
                pixelHeight = DefaultRows * 16,
            )
        }

        val cols = (availableWidthPx / cellWidthPx).coerceIn(MinCols, MaxCols)
        val rows = (availableHeightPx / lineHeightPx).coerceIn(MinRows, MaxRows)
        return TerminalGeometry(
            cols = cols,
            rows = rows,
            pixelWidth = availableWidthPx,
            pixelHeight = availableHeightPx,
        )
    }
}
