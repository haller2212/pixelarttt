package com.example.pixelarttt.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.pixelarttt.R
import com.example.pixelarttt.editor.CanvasViewport
import kotlin.math.roundToInt

/** Минимальный размер пикселя на экране, при котором включается сетка. */
private const val MIN_CELL_SIZE_PX = 12f

/**
 * Холст пиксель-арта с масштабированием.
 *
 * Один палец рисует, два пальца — pinch-масштаб и панорама. Пока идёт
 * двухпальцевый жест, рисование не начинается: точка, поставленная первым
 * касанием, откладывается до отпускания (тап) или начала движения (штрих).
 * Это не даёт оставить случайный пиксель при попытке приблизить холст.
 *
 * Холст рисуется без сглаживания ([FilterQuality.None]) и с сеткой.
 */
@Composable
fun DrawingCanvas(
    image: ImageBitmap,
    canvasWidth: Int,
    canvasHeight: Int,
    onStrokeStart: (x: Int, y: Int) -> Unit,
    onStrokeMove: (x: Int, y: Int) -> Unit,
    onStrokeEnd: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "",
) {
    // MutableState, а не val: жест читает и пишет актуальный вьюпорт,
    // не перезапуская pointerInput на каждом изменении масштаба.
    val viewportState = remember { mutableStateOf(CanvasViewport()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { newSize ->
                viewportState.value = viewportState.value.clamped(
                    viewWidth = newSize.width.toFloat(),
                    viewHeight = newSize.height.toFloat(),
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { this.contentDescription = contentDescription }
                .testTag("drawing_canvas")
                .pointerInput(canvasWidth, canvasHeight) {
                    awaitEachGesture {
                        handleCanvasGesture(
                            viewWidth = size.width.toFloat(),
                            viewHeight = size.height.toFloat(),
                            canvasWidth = canvasWidth,
                            canvasHeight = canvasHeight,
                            viewportState = viewportState,
                            onStrokeStart = onStrokeStart,
                            onStrokeMove = onStrokeMove,
                            onStrokeEnd = onStrokeEnd,
                        )
                    }
                }
        ) {
            val viewport = viewportState.value
            drawRect(Color.White)

            withTransform({
                translate(viewport.offset.x, viewport.offset.y)
                scale(viewport.scale, viewport.scale, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = image,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(image.width, image.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.None,
                )
            }

            val cellWidth = size.width / canvasWidth * viewport.scale
            val cellHeight = size.height / canvasHeight * viewport.scale
            if (cellWidth >= MIN_CELL_SIZE_PX && cellHeight >= MIN_CELL_SIZE_PX) {
                val gridColor = Color.Black.copy(alpha = 0.12f)
                for (column in 1 until canvasWidth) {
                    val x = viewport.offset.x + column * cellWidth
                    if (x in 0f..size.width) {
                        drawLine(
                            color = gridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f,
                        )
                    }
                }
                for (row in 1 until canvasHeight) {
                    val y = viewport.offset.y + row * cellHeight
                    if (y in 0f..size.height) {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                    }
                }
            }
        }

        if (viewportState.value.isZoomed) {
            ZoomBadge(
                percent = viewportState.value.zoomPercent,
                onReset = { viewportState.value = CanvasViewport() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
            )
        }
    }
}

@Composable
private fun ZoomBadge(
    percent: Int,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.zoom_badge_description, percent)
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onReset)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .testTag("zoom_badge"),
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Text(
            text = stringResource(R.string.zoom_percent, percent),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
    }
}

/**
 * Конечный автомат жеста:
 * - один палец — рисуем;
 * - второй палец — завершаем штрих и переходим в pinch/pan;
 * - после двухпальцевого жеста не рисуем, пока все пальцы не подняты;
 * - одиночный тап ставит точку только при отпускании.
 */
private suspend fun AwaitPointerEventScope.handleCanvasGesture(
    viewWidth: Float,
    viewHeight: Float,
    canvasWidth: Int,
    canvasHeight: Int,
    viewportState: MutableState<CanvasViewport>,
    onStrokeStart: (x: Int, y: Int) -> Unit,
    onStrokeMove: (x: Int, y: Int) -> Unit,
    onStrokeEnd: () -> Unit,
) {
    val firstDown = awaitFirstDown(requireUnconsumed = false)
    firstDown.consume()

    val startPixel = viewportState.value.screenToPixel(
        screen = firstDown.position,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        columns = canvasWidth,
        rows = canvasHeight,
    )
    var lastPixel = startPixel
    var strokeStarted = false
    var zooming = false
    var lastCentroid: Offset? = null
    var lastDistance = 0f
    var lastPointerCount = 0

    try {
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }

            if (pressed.isEmpty()) {
                if (!zooming && !strokeStarted) {
                    // Одиночный тап: точка появляется на отпускании.
                    onStrokeStart(startPixel.x, startPixel.y)
                    strokeStarted = true
                }
                break
            }

            if (pressed.size >= 2) {
                if (!zooming) {
                    if (strokeStarted) {
                        onStrokeEnd()
                        strokeStarted = false
                    }
                    zooming = true
                }
                event.changes.forEach { it.consume() }

                if (lastPointerCount != pressed.size) {
                    // Не переносим скачок центроида при добавлении/снятии пальца.
                    lastCentroid = null
                    lastDistance = 0f
                    lastPointerCount = pressed.size
                }

                val first = pressed[0].position
                val second = pressed[1].position
                val centroid = (first + second) / 2f
                val distance = (second - first).getDistance()
                val previousCentroid = lastCentroid

                if (previousCentroid != null && lastDistance > 0f && distance > 0f) {
                    val factor = distance / lastDistance
                    var updated = viewportState.value.zoomAt(
                        focus = centroid,
                        factor = factor,
                        viewWidth = viewWidth,
                        viewHeight = viewHeight,
                    )
                    updated = updated.panBy(
                        delta = centroid - previousCentroid,
                        viewWidth = viewWidth,
                        viewHeight = viewHeight,
                    )
                    viewportState.value = updated
                }

                lastCentroid = centroid
                lastDistance = distance
            } else {
                if (zooming) {
                    // Ждём, пока поднимутся все пальцы: оставшимся пальцем
                    // не начинаем новый штрих.
                    event.changes.forEach { it.consume() }
                    lastCentroid = null
                    lastDistance = 0f
                    lastPointerCount = 0
                } else {
                    val change = pressed.first()
                    val pixel = viewportState.value.screenToPixel(
                        screen = change.position,
                        viewWidth = viewWidth,
                        viewHeight = viewHeight,
                        columns = canvasWidth,
                        rows = canvasHeight,
                    )
                    if (!strokeStarted && pixel != startPixel) {
                        onStrokeStart(startPixel.x, startPixel.y)
                        strokeStarted = true
                        lastPixel = startPixel
                    }
                    if (strokeStarted && pixel != lastPixel) {
                        onStrokeMove(pixel.x, pixel.y)
                        lastPixel = pixel
                    }
                    change.consume()
                }
            }
        }
    } finally {
        if (strokeStarted) {
            onStrokeEnd()
        }
    }
}
