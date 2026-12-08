package com.example.pixelarttt.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Состояние «камеры» над холстом.
 *
 * [scale] — масштаб относительно вписанного холста: 1 — холст целиком
 * помещается в Canvas, 8 — увеличен в восемь раз.
 * [offset] — смещение левого верхнего угла увеличенного холста в пикселях
 * экрана. При [scale] == 1 смещение всегда нулевое.
 *
 * Класс не зависит от Android: его можно тестировать обычными JVM-тестами.
 */
data class CanvasViewport(
    val scale: Float = MIN_SCALE,
    val offset: Offset = Offset.Zero,
) {

    /**
     * Масштабирует вокруг [focus] так, чтобы точка холста под фокусом
     * осталась на месте. Масштаб ограничивается [MIN_SCALE]..[MAX_SCALE].
     */
    fun zoomAt(
        focus: Offset,
        factor: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): CanvasViewport {
        if (viewWidth <= 0f || viewHeight <= 0f || factor <= 0f) {
            return clamped(viewWidth, viewHeight)
        }
        val newScale = (scale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        if (abs(newScale - scale) < EPSILON) {
            return clamped(viewWidth, viewHeight)
        }
        val ratio = newScale / scale
        val newOffset = Offset(
            x = focus.x - (focus.x - offset.x) * ratio,
            y = focus.y - (focus.y - offset.y) * ratio,
        )
        return CanvasViewport(scale = newScale, offset = newOffset)
            .clamped(viewWidth, viewHeight)
    }

    /** Сдвигает холст; смещение ограничивается краями Canvas. */
    fun panBy(
        delta: Offset,
        viewWidth: Float,
        viewHeight: Float,
    ): CanvasViewport = CanvasViewport(
        scale = scale,
        offset = offset + delta,
    ).clamped(viewWidth, viewHeight)

    /**
     * Приводит масштаб и смещение в допустимые границы.
     * Нужен после pinch, панорамы и изменения размера Canvas.
     */
    fun clamped(viewWidth: Float, viewHeight: Float): CanvasViewport {
        val clampedScale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        if (viewWidth <= 0f || viewHeight <= 0f) {
            return CanvasViewport(scale = clampedScale, offset = Offset.Zero)
        }
        return CanvasViewport(
            scale = clampedScale,
            offset = Offset(
                x = clampOffset(offset.x, viewWidth, clampedScale),
                y = clampOffset(offset.y, viewHeight, clampedScale),
            ),
        )
    }

    /**
     * Переводит координаты касания внутри Canvas в индекс пикселя холста.
     * Координаты за пределами холста прижимаются к ближайшему пикселю.
     */
    fun screenToPixel(
        screen: Offset,
        viewWidth: Float,
        viewHeight: Float,
        columns: Int,
        rows: Int,
    ): IntOffset {
        if (viewWidth <= 0f || viewHeight <= 0f || columns <= 0 || rows <= 0) {
            return IntOffset.Zero
        }
        val cellWidth = viewWidth / columns * scale
        val cellHeight = viewHeight / rows * scale
        val column = floor((screen.x - offset.x) / cellWidth)
            .toInt()
            .coerceIn(0, columns - 1)
        val row = floor((screen.y - offset.y) / cellHeight)
            .toInt()
            .coerceIn(0, rows - 1)
        return IntOffset(column, row)
    }

    /** Увеличен ли холст относительно вписанного состояния. */
    val isZoomed: Boolean
        get() = scale > MIN_SCALE + EPSILON

    /** Масштаб в процентах для индикатора. */
    val zoomPercent: Int
        get() = (scale * 100f).roundToInt()

    companion object {
        const val MIN_SCALE: Float = 1f
        const val MAX_SCALE: Float = 8f

        private const val EPSILON: Float = 0.0001f

        private fun clampOffset(value: Float, viewSize: Float, scale: Float): Float {
            if (viewSize <= 0f) return 0f
            // При scale == 1 диапазон схлопывается в [0, 0].
            val minOffset = viewSize * (1f - scale)
            return value.coerceIn(minOffset, 0f)
        }
    }
}
