package com.example.pixelarttt.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pixelarttt.R
import com.example.pixelarttt.editor.CANVAS_SIZE
import com.example.pixelarttt.editor.EditorUiState
import com.example.pixelarttt.ui.theme.PixelartttTheme

/**
 * Экран пиксель-арт редактора: верхняя панель с режимом ластика, холст
 * и нижняя палитра.
 */
@Composable
fun PixelArtScreen(
    state: EditorUiState,
    image: ImageBitmap,
    onColorSelected: (Int) -> Unit,
    onEraserToggle: () -> Unit,
    onClearCanvas: () -> Unit,
    onExit: () -> Unit,
    onStrokeStart: (x: Int, y: Int) -> Unit,
    onStrokeMove: (x: Int, y: Int) -> Unit,
    onStrokeEnd: () -> Unit,
    modifier: Modifier = Modifier,
    canvasWidth: Int = CANVAS_SIZE,
    canvasHeight: Int = CANVAS_SIZE,
) {
    var showClearConfirmation by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            EditorTopBar(
                canvasName = state.canvasName,
                selectedColor = state.selectedColor,
                isEraser = state.isEraser,
                isSaving = state.isSaving,
                onEraserToggle = onEraserToggle,
                onClearClick = { showClearConfirmation = true },
                onExit = onExit,
            )
        },
        bottomBar = {
            PaletteBar(
                palette = state.palette,
                selectedColor = state.selectedColor,
                isEraser = state.isEraser,
                onColorSelected = onColorSelected,
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val canvasSide = minOf(maxWidth, maxHeight)
            Box(
                modifier = Modifier
                    .size(canvasSide)
                    .shadow(6.dp, RoundedCornerShape(2.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
                    .padding(2.dp)
            ) {
                DrawingCanvas(
                    image = image,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight,
                    onStrokeStart = onStrokeStart,
                    onStrokeMove = onStrokeMove,
                    onStrokeEnd = onStrokeEnd,
                    contentDescription = stringResource(R.string.drawing_canvas_description),
                )
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(stringResource(R.string.clear_canvas_dialog_title)) },
            text = { Text(stringResource(R.string.clear_canvas_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        onClearCanvas()
                    },
                    modifier = Modifier.testTag("clear_canvas_confirm"),
                ) {
                    Text(stringResource(R.string.clear_canvas))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun EditorTopBar(
    canvasName: String,
    selectedColor: Int,
    isEraser: Boolean,
    isSaving: Boolean,
    onEraserToggle: () -> Unit,
    onClearClick: () -> Unit,
    onExit: () -> Unit,
) {
    val backToGalleryDescription = stringResource(R.string.back_to_gallery)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onExit,
                enabled = !isSaving,
                modifier = Modifier
                    .testTag("back_to_gallery")
                    .semantics {
                        contentDescription = backToGalleryDescription
                    },
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "←",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = canvasName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isEraser) Color.White else Color(selectedColor))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isSaving -> stringResource(R.string.saving)
                            isEraser -> stringResource(R.string.eraser)
                            else -> colorHex(selectedColor)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilterChip(
                selected = isEraser,
                onClick = onEraserToggle,
                enabled = !isSaving,
                label = { Text(stringResource(R.string.eraser)) },
                modifier = Modifier.testTag("eraser_toggle"),
            )
            Spacer(Modifier.width(4.dp))
            TextButton(
                onClick = onClearClick,
                enabled = !isSaving,
                modifier = Modifier.testTag("clear_canvas_button"),
            ) {
                Text(stringResource(R.string.clear_canvas))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun PixelArtScreenPreview() {
    val previewImage = remember { createPreviewImage() }
    PixelartttTheme(dynamicColor = false) {
        PixelArtScreen(
            state = EditorUiState(canvasName = "Холст 1"),
            image = previewImage,
            onColorSelected = {},
            onEraserToggle = {},
            onClearCanvas = {},
            onExit = {},
            onStrokeStart = { _, _ -> },
            onStrokeMove = { _, _ -> },
            onStrokeEnd = {},
        )
    }
}

/** Небольшой рисунок-сердечко для превью в Android Studio. */
private fun createPreviewImage(): ImageBitmap {
    val bitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(android.graphics.Color.WHITE)
    val heartColor = 0xFFE43B44.toInt()
    val rows = listOf(
        "  xx   xx  ",
        " xxxx xxxx ",
        "xxxxxxxxxxx",
        "xxxxxxxxxxx",
        " xxxxxxxxx ",
        "  xxxxxxx  ",
        "   xxxxx   ",
        "    xxx    ",
        "     x     ",
    )
    rows.forEachIndexed { rowIndex, row ->
        row.forEachIndexed { columnIndex, symbol ->
            if (symbol == 'x') {
                val left = 5 + columnIndex * 2
                val top = 7 + rowIndex * 2
                for (dy in 0..1) {
                    for (dx in 0..1) {
                        bitmap.setPixel(left + dx, top + dy, heartColor)
                    }
                }
            }
        }
    }
    return bitmap.asImageBitmap()
}
