package com.example.pixelarttt.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasViewportTest {

    private val viewSize = 320f
    private val cells = 32

    private fun map(viewport: CanvasViewport, x: Float, y: Float): IntOffset =
        viewport.screenToPixel(
            screen = Offset(x, y),
            viewWidth = viewSize,
            viewHeight = viewSize,
            columns = cells,
            rows = cells,
        )

    @Test
    fun `fit viewport maps corners to corner pixels`() {
        val viewport = CanvasViewport()

        assertEquals(IntOffset(0, 0), map(viewport, 0f, 0f))
        assertEquals(IntOffset(31, 31), map(viewport, 319f, 319f))
        assertEquals(IntOffset(16, 16), map(viewport, 160f, 160f))
        assertEquals(1f, viewport.scale, 0.0001f)
        assertEquals(Offset.Zero, viewport.offset)
    }

    @Test
    fun `zoom at center keeps focused pixel under focus`() {
        val focus = Offset(165f, 165f)
        val viewport = CanvasViewport().zoomAt(
            focus = focus,
            factor = 2f,
            viewWidth = viewSize,
            viewHeight = viewSize,
        )

        assertEquals(2f, viewport.scale, 0.0001f)
        assertEquals(-165f, viewport.offset.x, 0.01f)
        assertEquals(-165f, viewport.offset.y, 0.01f)
        assertEquals(IntOffset(16, 16), map(viewport, focus.x, focus.y))
    }

    @Test
    fun `zoom at corner keeps corner fixed`() {
        val viewport = CanvasViewport().zoomAt(
            focus = Offset.Zero,
            factor = 3f,
            viewWidth = viewSize,
            viewHeight = viewSize,
        )

        assertEquals(3f, viewport.scale, 0.0001f)
        assertEquals(Offset.Zero, viewport.offset)
        assertEquals(IntOffset(0, 0), map(viewport, 0f, 0f))
    }

    @Test
    fun `pan is clamped to canvas edges`() {
        val zoomed = CanvasViewport(scale = 2f, offset = Offset(-160f, -160f))

        val toTopLeft = zoomed.panBy(Offset(1000f, 1000f), viewSize, viewSize)
        assertEquals(Offset.Zero, toTopLeft.offset)

        val toBottomRight = zoomed.panBy(Offset(-1000f, -1000f), viewSize, viewSize)
        assertEquals(-320f, toBottomRight.offset.x, 0.01f)
        assertEquals(-320f, toBottomRight.offset.y, 0.01f)
    }

    @Test
    fun `pan does nothing at fit scale`() {
        val viewport = CanvasViewport().panBy(
            delta = Offset(100f, 100f),
            viewWidth = viewSize,
            viewHeight = viewSize,
        )

        assertEquals(1f, viewport.scale, 0.0001f)
        assertEquals(Offset.Zero, viewport.offset)
    }

    @Test
    fun `scale is clamped to min and max`() {
        val maxZoom = CanvasViewport().zoomAt(
            focus = Offset(160f, 160f),
            factor = 100f,
            viewWidth = viewSize,
            viewHeight = viewSize,
        )
        assertEquals(CanvasViewport.MAX_SCALE, maxZoom.scale, 0.0001f)

        val backToFit = maxZoom.zoomAt(
            focus = Offset(160f, 160f),
            factor = 0.001f,
            viewWidth = viewSize,
            viewHeight = viewSize,
        )
        assertEquals(1f, backToFit.scale, 0.0001f)
        assertEquals(Offset.Zero, backToFit.offset)
    }

    @Test
    fun `screen coordinates outside canvas map to nearest pixel`() {
        val viewport = CanvasViewport()

        assertEquals(IntOffset(0, 0), map(viewport, -100f, -100f))
        assertEquals(IntOffset(31, 31), map(viewport, 1000f, 1000f))
    }

    @Test
    fun `mapping respects zoom and pan`() {
        // 2x, сдвинуто на 100 px влево/вверх. Ячейка — 20 px.
        val viewport = CanvasViewport(scale = 2f, offset = Offset(-100f, -100f))

        assertEquals(IntOffset(5, 5), map(viewport, 0f, 0f))
        assertEquals(IntOffset(10, 10), map(viewport, 100f, 100f))
        assertEquals(IntOffset(20, 20), map(viewport, 319f, 319f))
    }

    @Test
    fun `zoomed flag and percent reflect scale`() {
        assertFalse(CanvasViewport().isZoomed)
        val zoomed = CanvasViewport(scale = 2.4f)

        assertTrue(zoomed.isZoomed)
        assertEquals(240, zoomed.zoomPercent)
    }
}
