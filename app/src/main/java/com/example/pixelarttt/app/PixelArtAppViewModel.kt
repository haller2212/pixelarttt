package com.example.pixelarttt.app

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.example.pixelarttt.data.CanvasNaming
import com.example.pixelarttt.data.CanvasRepository
import com.example.pixelarttt.data.CanvasSummary
import com.example.pixelarttt.editor.CANVAS_SIZE
import com.example.pixelarttt.editor.DrawingEngine
import com.example.pixelarttt.editor.EditorUiState
import kotlinx.coroutines.launch

/** Какой экран сейчас показан. */
sealed interface AppScreen {
    data object Gallery : AppScreen
    data class Editor(val canvasId: String) : AppScreen
}

/** Состояние галереи. */
data class GalleryUiState(
    val isLoading: Boolean = true,
    val canvases: List<CanvasSummary> = emptyList(),
    val hasError: Boolean = false,
)

/**
 * Состояние всего приложения: галерея, текущий холст и навигация между ними.
 *
 * Галерея и рисунки хранятся в [CanvasRepository]; ViewModel отвечает за
 * переходы, создание/переименование/удаление и автосохранение при выходе.
 */
class PixelArtAppViewModel(
    private val repository: CanvasRepository,
) : ViewModel() {

    var screen by mutableStateOf<AppScreen>(AppScreen.Gallery)
        private set

    var galleryState by mutableStateOf(GalleryUiState())
        private set

    var editorState by mutableStateOf<EditorUiState?>(null)
        private set

    /** Пиксели текущего холста; null, когда редактор закрыт. */
    var editorBitmap by mutableStateOf<Bitmap?>(null)
        private set

    private var drawingEngine: DrawingEngine? = null
    private var isOpening = false
    private var isExiting = false

    init {
        loadGallery()
    }

    /** Перечитывает список холстов с диска. */
    fun loadGallery() {
        if (galleryState.canvases.isEmpty()) {
            galleryState = galleryState.copy(isLoading = true, hasError = false)
        }
        viewModelScope.launch {
            runCatching { repository.listCanvases() }
                .onSuccess { canvases ->
                    galleryState = GalleryUiState(
                        isLoading = false,
                        canvases = canvases,
                        hasError = false,
                    )
                }
                .onFailure {
                    galleryState = galleryState.copy(isLoading = false, hasError = true)
                }
        }
    }

    /** Открывает существующий холст в редакторе. */
    fun openCanvas(canvasId: String) {
        if (screen is AppScreen.Editor || isOpening) return
        isOpening = true
        viewModelScope.launch {
            runCatching {
                val summary = repository.getCanvas(canvasId)
                    ?: error("Холст не найден: $canvasId")
                val bitmap = repository.loadBitmap(canvasId) ?: createBlankBitmap()
                summary to bitmap
            }.onSuccess { (summary, bitmap) ->
                enterEditor(summary, bitmap)
            }.onFailure {
                galleryState = galleryState.copy(hasError = true)
            }
            isOpening = false
        }
    }

    /**
     * Создаёт новый холст и сразу открывает его.
     * Имя обрезается и проверяется через [CanvasNaming.normalize].
     */
    fun createCanvas(rawName: String) {
        val name = CanvasNaming.normalize(rawName) ?: return
        viewModelScope.launch {
            runCatching { repository.createCanvas(name) }
                .onSuccess { summary ->
                    galleryState = galleryState.copy(
                        canvases = listOf(summary) + galleryState.canvases.filterNot {
                            it.id == summary.id
                        },
                        hasError = false,
                    )
                    enterEditor(summary, createBlankBitmap())
                }
                .onFailure {
                    galleryState = galleryState.copy(hasError = true)
                }
        }
    }

    /** Переименовывает холст из галереи; имя сразу обновляется в списке. */
    fun renameCanvas(canvasId: String, rawName: String) {
        val name = CanvasNaming.normalize(rawName) ?: return
        viewModelScope.launch {
            runCatching { repository.renameCanvas(canvasId, name) }
                .onSuccess {
                    galleryState = galleryState.copy(
                        canvases = galleryState.canvases.map { summary ->
                            if (summary.id == canvasId) summary.copy(name = name) else summary
                        },
                        hasError = false,
                    )
                    editorState?.let { current ->
                        if (current.canvasId == canvasId) {
                            editorState = current.copy(canvasName = name)
                        }
                    }
                }
                .onFailure {
                    galleryState = galleryState.copy(hasError = true)
                }
        }
    }

    /** Удаляет холст и его файлы. */
    fun deleteCanvas(canvasId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteCanvas(canvasId) }
                .onSuccess {
                    galleryState = galleryState.copy(
                        canvases = galleryState.canvases.filterNot { it.id == canvasId },
                        hasError = false,
                    )
                }
                .onFailure {
                    galleryState = galleryState.copy(hasError = true)
                }
        }
    }

    /**
     * Сохраняет текущий холст и возвращает в галерею.
     * Повторный вызов во время сохранения игнорируется.
     */
    fun exitToGallery() {
        val state = editorState
        val bitmap = editorBitmap
        if (state == null || bitmap == null) {
            screen = AppScreen.Gallery
            return
        }
        if (isExiting) return
        isExiting = true
        val snapshot = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        editorState = state.withSaving(true)

        viewModelScope.launch {
            val result = runCatching { repository.saveBitmap(state.canvasId, snapshot) }
            if (result.isFailure) {
                galleryState = galleryState.copy(hasError = true)
            }
            editorState = null
            editorBitmap = null
            drawingEngine = null
            screen = AppScreen.Gallery
            isExiting = false
            loadGallery()
        }
    }

    /**
     * Автосохранение при уходе приложения в фон.
     * Не меняет экран и не трогает состояние редактора.
     */
    fun saveForBackground() {
        val state = editorState ?: return
        val bitmap = editorBitmap ?: return
        if (state.isSaving || isExiting) return
        val snapshot = runCatching {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull() ?: return
        viewModelScope.launch {
            runCatching { repository.saveBitmap(state.canvasId, snapshot) }
        }
    }

    // --- Рисование ---

    fun selectColor(color: Int) {
        editorState = editorState?.selectColor(color)
    }

    fun toggleEraser() {
        editorState = editorState?.toggleEraser()
    }

    fun clearCanvas() {
        val bitmap = editorBitmap ?: return
        if (editorState?.isSaving == true) return
        bitmap.eraseColor(Color.WHITE)
        drawingEngine?.endStroke()
        bumpCanvasRevision()
    }

    fun beginStroke(x: Int, y: Int) {
        val state = editorState ?: return
        if (state.isSaving) return
        drawingEngine?.beginStroke(x, y, state.paintColor)
        bumpCanvasRevision()
    }

    fun continueStroke(x: Int, y: Int) {
        val state = editorState ?: return
        if (state.isSaving) return
        drawingEngine?.continueStroke(x, y, state.paintColor)
        bumpCanvasRevision()
    }

    fun endStroke() {
        drawingEngine?.endStroke()
    }

    private fun bumpCanvasRevision() {
        editorState = editorState?.bumpCanvasRevision()
    }

    private fun enterEditor(summary: CanvasSummary, bitmap: Bitmap) {
        isExiting = false
        drawingEngine = DrawingEngine(
            width = bitmap.width,
            height = bitmap.height,
            sink = { x, y, color -> bitmap.setPixel(x, y, color) },
        )
        editorBitmap = bitmap
        editorState = EditorUiState(
            canvasId = summary.id,
            canvasName = summary.name,
        )
        screen = AppScreen.Editor(summary.id)
    }

    private fun createBlankBitmap(): Bitmap = Bitmap.createBitmap(
        CANVAS_SIZE,
        CANVAS_SIZE,
        Bitmap.Config.ARGB_8888,
    ).apply {
        eraseColor(Color.WHITE)
    }

    companion object {
        fun factory(repository: CanvasRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { PixelArtAppViewModel(repository) }
        }
    }
}
