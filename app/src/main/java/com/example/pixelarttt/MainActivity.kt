package com.example.pixelarttt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import com.example.pixelarttt.app.AppScreen
import com.example.pixelarttt.app.PixelArtAppViewModel
import com.example.pixelarttt.data.FileCanvasRepository
import com.example.pixelarttt.gallery.GalleryScreen
import com.example.pixelarttt.ui.PixelArtScreen
import com.example.pixelarttt.ui.theme.PixelartttTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: PixelArtAppViewModel by viewModels {
        PixelArtAppViewModel.factory(
            FileCanvasRepository(File(filesDir, CANVASES_DIR))
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelartttTheme {
                PixelArtApp(viewModel)
            }
        }
    }

    override fun onStop() {
        // Сохраняем текущий холст, если приложение уходит в фон.
        viewModel.saveForBackground()
        super.onStop()
    }

    private companion object {
        const val CANVASES_DIR = "canvases"
    }
}

/** Корневой экран: галерея или редактор выбранного холста. */
@Composable
private fun PixelArtApp(viewModel: PixelArtAppViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AppContent(viewModel)
    }
}

@Composable
private fun AppContent(viewModel: PixelArtAppViewModel) {
    when (viewModel.screen) {
        AppScreen.Gallery -> GalleryScreen(
            state = viewModel.galleryState,
            onCreateCanvas = viewModel::createCanvas,
            onOpenCanvas = viewModel::openCanvas,
            onRenameCanvas = viewModel::renameCanvas,
            onDeleteCanvas = viewModel::deleteCanvas,
            onRetry = viewModel::loadGallery,
        )

        is AppScreen.Editor -> {
            val state = viewModel.editorState
            val bitmap = viewModel.editorBitmap
            if (state != null && bitmap != null) {
                BackHandler { viewModel.exitToGallery() }
                val image = remember(bitmap, state.canvasRevision) {
                    bitmap.asImageBitmap()
                }
                PixelArtScreen(
                    state = state,
                    image = image,
                    onColorSelected = viewModel::selectColor,
                    onEraserToggle = viewModel::toggleEraser,
                    onClearCanvas = viewModel::clearCanvas,
                    onExit = viewModel::exitToGallery,
                    onStrokeStart = viewModel::beginStroke,
                    onStrokeMove = viewModel::continueStroke,
                    onStrokeEnd = viewModel::endStroke,
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
