package com.example.pixelarttt.editor

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineRasterizerTest {

    private fun rasterize(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
    ): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        LineRasterizer.forEachPixel(startX, startY, endX, endY) { x, y ->
            result += x to y
        }
        return result
    }

    @Test
    fun `single point is drawn once`() {
        assertEquals(listOf(3 to 4), rasterize(3, 4, 3, 4))
    }

    @Test
    fun `horizontal line covers every pixel`() {
        assertEquals((0..5).map { it to 2 }, rasterize(0, 2, 5, 2))
    }

    @Test
    fun `vertical line covers every pixel`() {
        assertEquals((3..8).map { 1 to it }, rasterize(1, 3, 1, 8))
    }

    @Test
    fun `diagonal line is continuous`() {
        assertEquals((0..4).map { it to it }, rasterize(0, 0, 4, 4))
    }

    @Test
    fun `anti diagonal line is continuous`() {
        assertEquals((0..4).map { it to 4 - it }, rasterize(0, 4, 4, 0))
    }

    @Test
    fun `steep line has no gaps`() {
        val line = rasterize(2, 1, 5, 10)

        assertEquals(2 to 1, line.first())
        assertEquals(5 to 10, line.last())
        assertEquals(10, line.size)
        line.zipWithNext().forEach { (first, second) ->
            assertTrue(
                "Разрыв между $first и $second",
                abs(first.first - second.first) <= 1 &&
                    abs(first.second - second.second) <= 1,
            )
            assertTrue(first != second)
        }
    }

    @Test
    fun `random lines are connected and stay inside bounding box`() {
        val random = Random(20261205)
        repeat(200) {
            val startX = random.nextInt(-40, 40)
            val startY = random.nextInt(-40, 40)
            val endX = random.nextInt(-40, 40)
            val endY = random.nextInt(-40, 40)

            val line = rasterize(startX, startY, endX, endY)

            assertEquals(startX to startY, line.first())
            assertEquals(endX to endY, line.last())
            assertEquals(
                "Брезенхэм должен пройти max(dx, dy) + 1 точек",
                max(abs(endX - startX), abs(endY - startY)) + 1,
                line.size,
            )
            assertEquals("Линия не должна проходить через пиксель дважды", line.size, line.toSet().size)
            line.forEach { (x, y) ->
                assertTrue(
                    "Пиксель ($x, $y) вне ограничивающего прямоугольника",
                    x in minOf(startX, endX)..maxOf(startX, endX) &&
                        y in minOf(startY, endY)..maxOf(startY, endY),
                )
            }
            line.zipWithNext().forEach { (first, second) ->
                assertTrue(
                    "Разрыв между $first и $second",
                    abs(first.first - second.first) <= 1 &&
                        abs(first.second - second.second) <= 1,
                )
            }
        }
    }
}
