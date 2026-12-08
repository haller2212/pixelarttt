package com.example.pixelarttt.editor

/**
 * Состояние редактора, которое отрисовывает UI.
 *
 * @property canvasId идентификатор открытого холста.
 * @property canvasName имя холста (меняется в галерее).
 * @property palette доступные цвета кисти (ARGB).
 * @property selectedColor выбранный цвет кисти (ARGB).
 * @property isEraser включён ли режим ластика.
 * @property canvasRevision счётчик изменений холста. Сам холст — мутабельный
 * [android.graphics.Bitmap], поэтому UI использует ревизию, чтобы понять,
 * что пиксели изменились и холст нужно перерисовать.
 * @property isSaving идёт сохранение перед выходом в галерею.
 */
data class EditorUiState(
    val canvasId: String = "",
    val canvasName: String = "",
    val palette: List<Int> = PixelPalette.colors,
    val selectedColor: Int = PixelPalette.defaultColor,
    val isEraser: Boolean = false,
    val canvasRevision: Int = 0,
    val isSaving: Boolean = false,
) {
    /**
     * Цвет, которым реально рисует кисть в текущем режиме.
     * В режиме ластика это цвет фона холста.
     */
    val paintColor: Int
        get() = if (isEraser) PixelPalette.ERASER_COLOR else selectedColor

    /** Выбирает цвет кисти и выключает ластик. */
    fun selectColor(color: Int): EditorUiState =
        copy(selectedColor = color, isEraser = false)

    /** Переключает режим ластика, сохраняя выбранный цвет. */
    fun toggleEraser(): EditorUiState =
        copy(isEraser = !isEraser)

    /** Сообщает UI, что пиксели холста изменились. */
    fun bumpCanvasRevision(): EditorUiState =
        copy(canvasRevision = canvasRevision + 1)

    /** Блокирует выход, пока идёт сохранение. */
    fun withSaving(saving: Boolean): EditorUiState =
        copy(isSaving = saving)
}
