package com.example.pixelarttt.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pixelarttt.editor.CANVAS_SIZE
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Инструментальные тесты жестов холста.
 *
 * Pinch проверяется синтетическими мультитач-событиями Compose:
 * холст должен увеличиться, показать бейдж масштаба и не поставить
 * случайный пиксель.
 */
@RunWith(AndroidJUnit4::class)
class DrawingCanvasZoomTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strokeStarts = AtomicInteger(0)

    @Test
    fun pinch_zooms_canvas_without_drawing() {
        showCanvas()

        pinch()

        composeRule.waitForIdle()
        assertEquals(0, strokeStarts.get())
        composeRule.onNodeWithTag("zoom_badge").assertExists()
    }

    @Test
    fun tap_on_zoom_badge_resets_zoom_without_drawing() {
        showCanvas()
        pinch()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("zoom_badge").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("zoom_badge").assertDoesNotExist()
        assertEquals(0, strokeStarts.get())
    }

    @Test
    fun single_tap_still_draws_one_pixel() {
        showCanvas()

        composeRule.onNodeWithTag("drawing_canvas").performTouchInput {
            down(pointerId = 0, position = center)
            up(pointerId = 0)
        }
        composeRule.waitForIdle()

        assertEquals(1, strokeStarts.get())
    }

    private fun showCanvas() {
        strokeStarts.set(0)
        val bitmap = Bitmap.createBitmap(
            CANVAS_SIZE,
            CANVAS_SIZE,
            Bitmap.Config.ARGB_8888,
        ).apply {
            eraseColor(android.graphics.Color.WHITE)
        }

        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp)) {
                    DrawingCanvas(
                        image = bitmap.asImageBitmap(),
                        canvasWidth = CANVAS_SIZE,
                        canvasHeight = CANVAS_SIZE,
                        onStrokeStart = { _, _ -> strokeStarts.incrementAndGet() },
                        onStrokeMove = { _, _ -> },
                        onStrokeEnd = {},
                    )
                }
            }
        }
    }

    private fun pinch() {
        composeRule.onNodeWithTag("drawing_canvas").performTouchInput {
            down(0, center - Offset(100f, 0f))
            down(1, center + Offset(100f, 0f))
            moveTo(0, center - Offset(140f, 0f))
            moveTo(1, center + Offset(140f, 0f))
            up(0)
            up(1)
        }
    }
}
