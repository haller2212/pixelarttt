package com.example.pixelarttt.data

import java.io.File

/**
 * Краткая информация о холсте для галереи.
 *
 * @property imageFile PNG-файл холста; он же используется как превью.
 */
data class CanvasSummary(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val imageFile: File,
)
