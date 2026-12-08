package com.example.pixelarttt.editor

import kotlin.math.abs

/**
 * Растеризация отрезка алгоритмом Брезенхэма.
 *
 * При быстром движении пальца Android присылает редкие события, поэтому между
 * соседними точками штриха нужно дорисовать все пиксели. Иначе линия получится
 * с разрывами.
 */
internal object LineRasterizer {

    /**
     * Вызывает [action] для каждого пикселя отрезка от ([startX], [startY])
     * до ([endX], [endY]) включительно. Пиксели идут без пропусков и
     * соседние точки отличаются не больше чем на 1 по каждой оси.
     */
    inline fun forEachPixel(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        action: (x: Int, y: Int) -> Unit,
    ) {
        var x = startX
        var y = startY
        val deltaX = abs(endX - startX)
        val deltaY = -abs(endY - startY)
        val stepX = if (startX < endX) 1 else -1
        val stepY = if (startY < endY) 1 else -1
        var error = deltaX + deltaY

        while (true) {
            action(x, y)
            if (x == endX && y == endY) break

            val doubledError = 2 * error
            if (doubledError >= deltaY) {
                error += deltaY
                x += stepX
            }
            if (doubledError <= deltaX) {
                error += deltaX
                y += stepY
            }
        }
    }
}
