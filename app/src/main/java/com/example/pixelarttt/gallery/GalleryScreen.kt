package com.example.pixelarttt.gallery

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.pixelarttt.R
import com.example.pixelarttt.app.GalleryUiState
import com.example.pixelarttt.data.CanvasNaming
import com.example.pixelarttt.data.CanvasSummary
import com.example.pixelarttt.editor.CANVAS_SIZE
import com.example.pixelarttt.ui.theme.PixelartttTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Главный экран: список сохранённых холстов.
 *
 * Пустая галерея предлагает создать первый холст. У каждой карточки есть
 * превью, название, время изменения и меню «переименовать/удалить».
 */
@Composable
fun GalleryScreen(
    state: GalleryUiState,
    onCreateCanvas: (String) -> Unit,
    onOpenCanvas: (String) -> Unit,
    onRenameCanvas: (String, String) -> Unit,
    onDeleteCanvas: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CanvasSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<CanvasSummary?>(null) }
    val nextCanvasNumber = state.canvases.size + 1

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { GalleryTopBar(canvasCount = state.canvases.size) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = { Text(stringResource(R.string.create_canvas)) },
                modifier = Modifier.testTag("create_canvas_fab"),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.hasError) {
                GalleryErrorBanner(onRetry = onRetry)
            }
            when {
                state.isLoading -> LoadingGallery()
                state.canvases.isEmpty() -> EmptyGallery(
                    onCreate = { showCreateDialog = true },
                )
                else -> CanvasGrid(
                    canvases = state.canvases,
                    onOpen = onOpenCanvas,
                    onRename = { renameTarget = it },
                    onDelete = { deleteTarget = it },
                )
            }
        }
    }

    if (showCreateDialog) {
        CanvasNameDialog(
            title = stringResource(R.string.create_canvas_title),
            initialName = stringResource(R.string.default_canvas_name, nextCanvasNumber),
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                showCreateDialog = false
                onCreateCanvas(name)
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renameTarget?.let { target ->
        CanvasNameDialog(
            title = stringResource(R.string.rename_canvas_title),
            initialName = target.name,
            confirmLabel = stringResource(R.string.save),
            onConfirm = { name ->
                renameTarget = null
                onRenameCanvas(target.id, name)
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_canvas_title)) },
            text = {
                Text(stringResource(R.string.delete_canvas_message, target.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDeleteCanvas(target.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_canvas"),
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun GalleryTopBar(canvasCount: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.editor_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.canvas_count,
                        canvasCount,
                        canvasCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GalleryErrorBanner(onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.gallery_action_error),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun LoadingGallery() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyGallery(onCreate: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyCanvasPreview()
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.gallery_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.gallery_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.testTag("empty_create_canvas"),
            ) {
                Text(stringResource(R.string.create_canvas))
            }
        }
    }
}

@Composable
private fun EmptyCanvasPreview() {
    Box(
        modifier = Modifier
            .size(104.dp)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp),
            )
            .background(Color.White, RoundedCornerShape(8.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val gridColor = Color.Black.copy(alpha = 0.08f)
            val stepX = size.width / 4f
            val stepY = size.height / 4f
            for (index in 1 until 4) {
                drawLine(
                    color = gridColor,
                    start = Offset(stepX * index, 0f),
                    end = Offset(stepX * index, size.height),
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, stepY * index),
                    end = Offset(size.width, stepY * index),
                )
            }
        }
    }
}

@Composable
private fun CanvasGrid(
    canvases: List<CanvasSummary>,
    onOpen: (String) -> Unit,
    onRename: (CanvasSummary) -> Unit,
    onDelete: (CanvasSummary) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("canvas_grid"),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 12.dp,
            end = 16.dp,
            bottom = 96.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(canvases, key = { it.id }) { summary ->
            CanvasCard(
                summary = summary,
                onOpen = { onOpen(summary.id) },
                onRename = { onRename(summary) },
                onDelete = { onDelete(summary) },
            )
        }
    }
}

@Composable
private fun CanvasCard(
    summary: CanvasSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val actionDescription = stringResource(R.string.canvas_actions)
    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("canvas_card_${summary.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                val preview = rememberCanvasPreview(summary)
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = stringResource(
                            R.string.canvas_thumbnail_description,
                            summary.name,
                        ),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.canvas_size_label, CANVAS_SIZE, CANVAS_SIZE),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = relativeUpdatedAt(summary.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .testTag("canvas_menu_${summary.id}")
                            .semantics {
                                contentDescription = actionDescription
                            },
                    ) {
                        Text(
                            text = "⋮",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rename_canvas)) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            },
                            modifier = Modifier.testTag("rename_canvas_action"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_canvas)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                            modifier = Modifier.testTag("delete_canvas_action"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberCanvasPreview(summary: CanvasSummary): ImageBitmap? =
    remember(summary.imageFile, summary.updatedAt) {
        runCatching {
            BitmapFactory.decodeFile(summary.imageFile.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }

@Composable
private fun relativeUpdatedAt(updatedAt: Long): String {
    val elapsed = (System.currentTimeMillis() - updatedAt).coerceAtLeast(0L)
    return when {
        elapsed < 60_000L -> stringResource(R.string.time_just_now)
        elapsed < 3_600_000L -> {
            val minutes = (elapsed / 60_000L).toInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.minutes_ago, minutes, minutes)
        }
        elapsed < 86_400_000L -> {
            val hours = (elapsed / 3_600_000L).toInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.hours_ago, hours, hours)
        }
        elapsed < 172_800_000L -> stringResource(R.string.time_yesterday)
        elapsed < 604_800_000L -> {
            val days = (elapsed / 86_400_000L).toInt()
            pluralStringResource(R.plurals.days_ago, days, days)
        }
        else -> SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(Date(updatedAt))
    }
}

@Composable
private fun CanvasNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val normalizedName = CanvasNaming.normalize(name)
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(CanvasNaming.MAX_LENGTH) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("canvas_name_input"),
                label = { Text(stringResource(R.string.canvas_name_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { normalizedName?.let(onConfirm) },
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { normalizedName?.let(onConfirm) },
                enabled = normalizedName != null,
                modifier = Modifier.testTag("canvas_name_confirm"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun EmptyGalleryPreview() {
    PixelartttTheme(dynamicColor = false) {
        GalleryScreen(
            state = GalleryUiState(isLoading = false, canvases = emptyList()),
            onCreateCanvas = {},
            onOpenCanvas = {},
            onRenameCanvas = { _, _ -> },
            onDeleteCanvas = {},
            onRetry = {},
        )
    }
}
