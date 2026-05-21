package com.example.crc.core

import com.example.crc.core.terminal.TerminalGeometry
import com.example.crc.core.terminal.TerminalGeometryCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class TerminalGeometryCalculatorTest {
    @Test
    fun calculatesColumnsRowsFromMeasuredTerminalArea() {
        val geometry = TerminalGeometryCalculator.calculate(
            availableWidthPx = 720,
            availableHeightPx = 390,
            cellWidthPx = 9,
            lineHeightPx = 15,
        )

        assertEquals(TerminalGeometry(cols = 80, rows = 26, pixelWidth = 720, pixelHeight = 390), geometry)
    }

    @Test
    fun fallsBackBeforeComposeReportsSize() {
        val geometry = TerminalGeometryCalculator.calculate(
            availableWidthPx = 0,
            availableHeightPx = 0,
            cellWidthPx = 0,
            lineHeightPx = 0,
        )

        assertEquals(TerminalGeometry(cols = 80, rows = 24, pixelWidth = 640, pixelHeight = 384), geometry)
    }

    @Test
    fun clampsTinyMeasurementsToUsableMinimum() {
        val geometry = TerminalGeometryCalculator.calculate(
            availableWidthPx = 50,
            availableHeightPx = 40,
            cellWidthPx = 10,
            lineHeightPx = 10,
        )

        assertEquals(24, geometry.cols)
        assertEquals(8, geometry.rows)
    }
}
