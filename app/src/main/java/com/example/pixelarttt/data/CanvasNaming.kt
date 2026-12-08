package com.example.pixelarttt.data

/** Правила именования холстов, не зависящие от Android. */
object CanvasNaming {

    const val MAX_LENGTH: Int = 60

    /**
     * Обрезает пробелы и ограничивает длину имени.
     * Возвращает `null`, если после обрезки имя пустое.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_LENGTH)
    }
}
