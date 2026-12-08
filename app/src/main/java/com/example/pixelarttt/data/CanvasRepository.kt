package com.example.pixelarttt.data

import android.graphics.Bitmap

/** Хранилище холстов: метаданные, PNG-изображения и операции галереи. */
interface CanvasRepository {

    /** Все холсты, отсортированные по времени последнего изменения (новые первыми). */
    suspend fun listCanvases(): List<CanvasSummary>

    /** Один холст или `null`, если его больше нет. */
    suspend fun getCanvas(id: String): CanvasSummary?

    /** Создаёт пустой холст и сразу сохраняет его на диск. */
    suspend fun createCanvas(name: String): CanvasSummary

    /** Загружает пиксели холста. Возвращает `null`, если файл повреждён или отсутствует. */
    suspend fun loadBitmap(id: String): Bitmap?

    /** Сохраняет пиксели холста и обновляет время изменения. */
    suspend fun saveBitmap(id: String, bitmap: Bitmap)

    /** Меняет имя холста. */
    suspend fun renameCanvas(id: String, name: String)

    /** Удаляет холст вместе с изображением. */
    suspend fun deleteCanvas(id: String)
}
