package com.example.pixelarttt.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawingEngineTest {

    private class RecordingSink : PixelSink {
        val pixels = LinkedHashMap<Pair<Int, Int>, Int>()

        override fun setPixel(x: Int, y: Int, color: Int) {
            pixels[x to y] = color
        }
    }

    private val red = 0xFFE43B44.toInt()

    private fun engine(
        sink: RecordingSink,
        width: Int = 8,
        height: Int = 8,
    ) = DrawingEngine(width, height, sink)

    @Test
    fun `tap paints exactly one pixel with brush color`() {
        val sink = RecordingSink()
        engine(sink).beginStroke(2, 3, red)

        assertEquals(mapOf((2 to 3) to red), sink.pixels)
    }

    @Test
    fun `drag draws a continuous line`() {
        val sink = RecordingSink()
        val engine = engine(sink)

        engine.beginStroke(0, 0, red)
        engine.continueStroke(4, 0, red)
        engine.endStroke()

        assertEquals((0..4).map { it to 0 }.toSet(), sink.pixels.keys)
        assertTrue(sink.pixels.values.all { it == red })
    }

    @Test
    fun `stroke after end is not connected to previous one`() {
        val sink = RecordingSink()
        val engine = engine(sink)

        engine.beginStroke(1, 1, red)
        engine.endStroke()
        sink.pixels.clear()

        engine.continueStroke(5, 5, red)

        assertEquals(setOf(5 to 5), sink.pixels.keys)
    }

    @Test
    fun `coordinates are clamped to canvas bounds`() {
        val sink = RecordingSink()
        val engine = engine(sink, width = 4, height = 4)

        engine.beginStroke(-10, -10, red)
        engine.continueStroke(99, 0, red)
        engine.endStroke()

        assertEquals((0..3).map { it to 0 }.toSet(), sink.pixels.keys)
        assertTrue(sink.pixels.keys.all { (x, y) -> x in 0..3 && y in 0..3 })
    }

    @Test
    fun `eraser paint color erases to white`() {
        val sink = RecordingSink()
        val state = EditorUiState(isEraser = true)

        engine(sink).beginStroke(1, 2, state.paintColor)

        assertEquals(PixelPalette.ERASER_COLOR, sink.pixels[1 to 2])
        assertEquals(0xFFFFFFFF.toInt(), sink.pixels[1 to 2])
    }

    @Test
    fun `eraser stroke overwrites existing drawing`() {
        val sink = RecordingSink()
        val engine = engine(sink)
        val eraserColor = EditorUiState(isEraser = true).paintColor

        engine.beginStroke(0, 0, red)
        engine.continueStroke(5, 0, red)
        engine.endStroke()

        engine.beginStroke(0, 0, eraserColor)
        engine.continueStroke(5, 0, eraserColor)
        engine.endStroke()

        assertEquals((0..5).map { it to 0 }.toSet(), sink.pixels.keys)
        assertTrue(sink.pixels.values.all { it == PixelPalette.ERASER_COLOR })
    }

    @Test
    fun `repeated same point does not add extra pixels`() {
        val sink = RecordingSink()
        val engine = engine(sink)

        engine.beginStroke(3, 3, red)
        engine.continueStroke(3, 3, red)
        engine.continueStroke(3, 3, red)

        assertEquals(1, sink.pixels.size)
    }
}
