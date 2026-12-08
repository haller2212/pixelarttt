package com.example.pixelarttt.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CanvasNamingTest {

    @Test
    fun `trims surrounding spaces`() {
        assertEquals("Мой холст", CanvasNaming.normalize("  Мой холст  "))
    }

    @Test
    fun `blank names are rejected`() {
        assertNull(CanvasNaming.normalize(""))
        assertNull(CanvasNaming.normalize("   "))
    }

    @Test
    fun `name is limited by max length`() {
        val longName = "а".repeat(CanvasNaming.MAX_LENGTH + 20)

        val normalized = CanvasNaming.normalize(longName)

        assertEquals(CanvasNaming.MAX_LENGTH, normalized?.length)
    }

    @Test
    fun `cyrillic name is preserved`() {
        assertEquals("Пиксель-арт", CanvasNaming.normalize("Пиксель-арт"))
    }
}
