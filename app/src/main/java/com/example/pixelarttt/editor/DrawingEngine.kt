package com.example.pixelarttt.editor

/**
 * Приёмник пикселей. Отделяет чистую логику рисования от Android Bitmap:
 * в приложении это [android.graphics.Bitmap.setPixel], в тестах — обычная Map.
 */
fun interface PixelSink {
    fun setPixel(x: Int, y: Int, color: Int)
}

/**
 * Логика одного штриха: точка на касании и отрезки между событиями движения.
 *
 * Движок не знает, каким цветом рисуют: цвет передаётся на каждый вызов.
 * Поэтому ластик — это просто белый цвет кисти, а не отдельная ветка логики.
 */
internal class DrawingEngine(
    private val width: Int,
    private val height: Int,
    private val sink: PixelSink,
) {
    private var lastX: Int = NO_POINT
    private var lastY: Int = NO_POINT

    init {
        require(width > 0 && height > 0) { "Размер холста должен быть больше нуля" }
    }

    /** Начинает штрих и сразу ставит точку — одиночный тап тоже рисует. */
    fun beginStroke(x: Int, y: Int, color: Int) {
        val pixelX = x.coerceIn(0, width - 1)
        val pixelY = y.coerceIn(0, height - 1)
        lastX = pixelX
        lastY = pixelY
        sink.setPixel(pixelX, pixelY, color)
    }

    /**
     * Продолжает штрих: соединяет предыдущую точку с текущей отрезком.
     * Если штрих не начат (например, после очистки холста), ставит точку.
     */
    fun continueStroke(x: Int, y: Int, color: Int) {
        if (lastX == NO_POINT || lastY == NO_POINT) {
            beginStroke(x, y, color)
            return
        }

        val pixelX = x.coerceIn(0, width - 1)
        val pixelY = y.coerceIn(0, height - 1)
        if (pixelX == lastX && pixelY == lastY) return

        LineRasterizer.forEachPixel(lastX, lastY, pixelX, pixelY) { lineX, lineY ->
            sink.setPixel(lineX, lineY, color)
        }
        lastX = pixelX
        lastY = pixelY
    }

    /** Завершает штрих: следующий [continueStroke] начнёт новый. */
    fun endStroke() {
        lastX = NO_POINT
        lastY = NO_POINT
    }

    private companion object {
        const val NO_POINT = -1
    }
}
