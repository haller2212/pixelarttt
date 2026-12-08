package com.example.pixelarttt.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelPaletteTest {

    @Test
    fun `palette contains 32 colors`() {
        assertEquals(32, PixelPalette.colors.size)
    }

    @Test
    fun `all colors are unique and fully opaque`() {
        assertEquals(
            "Цвета палитры не должны повторяться",
            PixelPalette.colors.size,
            PixelPalette.colors.toSet().size,
        )
        PixelPalette.colors.forEach { color ->
            assertEquals("Цвет ${color.toString(16)} должен быть непрозрачным", 0xFF, color ushr 24 and 0xFF)
        }
    }

    @Test
    fun `palette contains black and white`() {
        assertTrue(PixelPalette.colors.contains(0xFF000000.toInt()))
        assertTrue(PixelPalette.colors.contains(0xFFFFFFFF.toInt()))
    }

    @Test
    fun `default brush color is black`() {
        assertEquals(0xFF000000.toInt(), PixelPalette.defaultColor)
    }

    @Test
    fun `eraser color is opaque white`() {
        assertEquals(0xFFFFFFFF.toInt(), PixelPalette.ERASER_COLOR)
    }
}

class EditorUiStateTest {

    @Test
    fun `selected color is used for painting`() {
        val color = PixelPalette.colors[15]
        val state = EditorUiState(selectedColor = color)

        assertEquals(color, state.paintColor)
        assertFalse(state.isEraser)
    }

    @Test
    fun `eraser paints white regardless of selected color`() {
        val state = EditorUiState(
            selectedColor = 0xFFE43B44.toInt(),
            isEraser = true,
        )

        assertEquals(PixelPalette.ERASER_COLOR, state.paintColor)
    }

    @Test
    fun `selecting a color turns the eraser off`() {
        val state = EditorUiState(isEraser = true)

        val updated = state.selectColor(0xFF0099DB.toInt())

        assertFalse(updated.isEraser)
        assertEquals(0xFF0099DB.toInt(), updated.selectedColor)
        assertEquals(0xFF0099DB.toInt(), updated.paintColor)
    }

    @Test
    fun `toggle eraser keeps selected color`() {
        val state = EditorUiState(selectedColor = 0xFF63C74D.toInt())

        val eraserOn = state.toggleEraser()

        assertTrue(eraserOn.isEraser)
        assertEquals(0xFF63C74D.toInt(), eraserOn.selectedColor)
        assertEquals(PixelPalette.ERASER_COLOR, eraserOn.paintColor)

        val eraserOff = eraserOn.toggleEraser()

        assertFalse(eraserOff.isEraser)
        assertEquals(0xFF63C74D.toInt(), eraserOff.paintColor)
    }

    @Test
    fun `canvas revision grows on every change`() {
        val state = EditorUiState()

        val once = state.bumpCanvasRevision()
        val twice = once.bumpCanvasRevision()

        assertEquals(1, once.canvasRevision)
        assertEquals(2, twice.canvasRevision)
    }
}
