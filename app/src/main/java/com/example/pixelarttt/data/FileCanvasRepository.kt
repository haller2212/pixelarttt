package com.example.pixelarttt.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.pixelarttt.editor.CANVAS_SIZE
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.Properties
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Файловое хранилище холстов.
 *
 * Каждый холст — папка с `image.png` и `canvas.properties`. PNG одновременно
 * является и сохранённым рисунком, и превью для галереи. Запись идёт через
 * временный файл, а операции сериализуются [Mutex], чтобы автосохранение и
 * выход не могли писать один холст одновременно.
 */
class FileCanvasRepository(
    private val rootDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CanvasRepository {

    private val mutex = Mutex()

    override suspend fun listCanvases(): List<CanvasSummary> = withContext(ioDispatcher) {
        mutex.withLock { listCanvasesLocked() }
    }

    override suspend fun getCanvas(id: String): CanvasSummary? = withContext(ioDispatcher) {
        mutex.withLock { readSummaryLocked(canvasDir(id)) }
    }

    override suspend fun createCanvas(name: String): CanvasSummary = withContext(ioDispatcher) {
        mutex.withLock {
            val id = UUID.randomUUID().toString()
            val dir = canvasDir(id)
            if (!dir.mkdirs()) {
                throw IOException("Не удалось создать папку холста: $dir")
            }
            try {
                val bitmap = Bitmap.createBitmap(
                    CANVAS_SIZE,
                    CANVAS_SIZE,
                    Bitmap.Config.ARGB_8888,
                ).apply {
                    eraseColor(Color.WHITE)
                }
                val now = System.currentTimeMillis()
                writeImageLocked(dir, bitmap)
                writeMetaLocked(dir, CanvasMeta(id = id, name = name, updatedAt = now))
                CanvasSummary(
                    id = id,
                    name = name,
                    updatedAt = now,
                    imageFile = File(dir, IMAGE_FILE),
                )
            } catch (error: Exception) {
                dir.deleteRecursively()
                throw error
            }
        }
    }

    override suspend fun loadBitmap(id: String): Bitmap? = withContext(ioDispatcher) {
        mutex.withLock {
            val file = File(canvasDir(id), IMAGE_FILE)
            if (!file.isFile) return@withLock null
            val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return@withLock null
            decoded.copy(Bitmap.Config.ARGB_8888, true) ?: decoded
        }
    }

    override suspend fun saveBitmap(id: String, bitmap: Bitmap) = withContext(ioDispatcher) {
        mutex.withLock {
            val dir = canvasDir(id)
            if (!dir.isDirectory) {
                throw IOException("Холст не найден: $id")
            }
            writeImageLocked(dir, bitmap)
            val now = System.currentTimeMillis()
            val meta = readMetaLocked(dir)
                ?: CanvasMeta(id = id, name = DEFAULT_NAME, updatedAt = now)
            writeMetaLocked(dir, meta.copy(updatedAt = now))
        }
    }

    override suspend fun renameCanvas(id: String, name: String) = withContext(ioDispatcher) {
        mutex.withLock {
            val dir = canvasDir(id)
            if (!dir.isDirectory) {
                throw IOException("Холст не найден: $id")
            }
            val now = System.currentTimeMillis()
            val meta = readMetaLocked(dir)
                ?: CanvasMeta(id = id, name = name, updatedAt = now)
            writeMetaLocked(dir, meta.copy(name = name))
        }
    }

    override suspend fun deleteCanvas(id: String) = withContext(ioDispatcher) {
        mutex.withLock {
            val dir = canvasDir(id)
            if (dir.exists() && !dir.deleteRecursively()) {
                throw IOException("Не удалось удалить холст: $id")
            }
        }
    }

    private fun listCanvasesLocked(): List<CanvasSummary> {
        if (!rootDir.isDirectory) return emptyList()
        return rootDir.listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isDirectory }
            .mapNotNull { readSummaryLocked(it) }
            .sortedByDescending { it.updatedAt }
            .toList()
    }

    private fun readSummaryLocked(dir: File): CanvasSummary? {
        if (!dir.isDirectory) return null
        val image = File(dir, IMAGE_FILE)
        if (!image.isFile) return null
        val meta = readMetaLocked(dir)
        return CanvasSummary(
            id = dir.name,
            name = meta?.name ?: DEFAULT_NAME,
            updatedAt = meta?.updatedAt ?: image.lastModified(),
            imageFile = image,
        )
    }

    private fun readMetaLocked(dir: File): CanvasMeta? {
        val file = File(dir, META_FILE)
        if (!file.isFile) return null
        return runCatching {
            val properties = Properties()
            InputStreamReader(file.inputStream(), StandardCharsets.UTF_8).use { reader ->
                properties.load(reader)
            }
            CanvasMeta(
                id = properties.getProperty(KEY_ID) ?: dir.name,
                name = properties.getProperty(KEY_NAME)?.takeIf { it.isNotBlank() } ?: DEFAULT_NAME,
                updatedAt = properties.getProperty(KEY_UPDATED_AT)?.toLongOrNull()
                    ?: file.lastModified(),
            )
        }.getOrNull()
    }

    private fun writeMetaLocked(dir: File, meta: CanvasMeta) {
        val properties = Properties().apply {
            setProperty(KEY_ID, meta.id)
            setProperty(KEY_NAME, meta.name)
            setProperty(KEY_UPDATED_AT, meta.updatedAt.toString())
        }
        val temp = File(dir, "$META_FILE.tmp")
        OutputStreamWriter(temp.outputStream(), StandardCharsets.UTF_8).use {
            properties.store(it, null)
        }
        replaceFile(temp, File(dir, META_FILE))
    }

    private fun writeImageLocked(dir: File, bitmap: Bitmap) {
        val temp = File(dir, "$IMAGE_FILE.tmp")
        val written = temp.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        if (!written) {
            temp.delete()
            throw IOException("Не удалось закодировать PNG холста")
        }
        replaceFile(temp, File(dir, IMAGE_FILE))
    }

    private fun replaceFile(temp: File, target: File) {
        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IOException("Не удалось заменить файл: ${target.name}")
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    private fun canvasDir(id: String): File = File(rootDir, id)

    private data class CanvasMeta(
        val id: String,
        val name: String,
        val updatedAt: Long,
    )

    private companion object {
        const val IMAGE_FILE = "image.png"
        const val META_FILE = "canvas.properties"
        const val DEFAULT_NAME = "Холст"
        const val KEY_ID = "id"
        const val KEY_NAME = "name"
        const val KEY_UPDATED_AT = "updatedAt"
    }
}
