package com.example.pixelarttt.editor

/**
 * Базовая палитра MVP: 32 непрозрачных цвета в формате ARGB.
 *
 * Сначала идут чёрный, белый и нейтральные оттенки, затем тёплая, зелёная,
 * синяя и фиолетово-розовая части спектра. Такой палитры достаточно, чтобы
 * рисовать не только чёрным и подобрать цвет для пиксель-арта.
 */
object PixelPalette {

    /** Белый цвет фона, которым ластик «стирает» пиксели в MVP. */
    val ERASER_COLOR: Int = 0xFFFFFFFF.toInt()

    val colors: List<Int> = listOf(
        0xFF000000.toInt(), // чёрный
        0xFF181425.toInt(), // почти чёрный
        0xFFFFFFFF.toInt(), // белый
        0xFFC0CBDC.toInt(), // светло-серый
        0xFF8B9BB4.toInt(), // серый
        0xFF5A6988.toInt(), // сизый
        0xFF3A4466.toInt(), // тёмно-сизый
        0xFF262B44.toInt(), // графитовый
        0xFFBE4A2F.toInt(), // кирпичный
        0xFFD77643.toInt(), // оранжево-коричневый
        0xFFEAD4AA.toInt(), // песочный
        0xFFE4A672.toInt(), // бежевый
        0xFFB86F50.toInt(), // коричневый
        0xFF733E39.toInt(), // тёмно-коричневый
        0xFFA22633.toInt(), // бордовый
        0xFFE43B44.toInt(), // красный
        0xFFF77622.toInt(), // оранжевый
        0xFFFEAE34.toInt(), // янтарный
        0xFFFEE761.toInt(), // жёлтый
        0xFF63C74D.toInt(), // салатовый
        0xFF3E8948.toInt(), // зелёный
        0xFF265C42.toInt(), // тёмно-зелёный
        0xFF193C3E.toInt(), // хвойный
        0xFF124E89.toInt(), // синий
        0xFF0099DB.toInt(), // лазурный
        0xFF2CE8F5.toInt(), // голубой
        0xFF68386C.toInt(), // тёмно-фиолетовый
        0xFFB55088.toInt(), // пурпурный
        0xFFF6757A.toInt(), // розовый
        0xFFE8B796.toInt(), // персиковый
        0xFFC28569.toInt(), // телесный
        0xFFFF0044.toInt(), // малиновый
    )

    /** Цвет кисти по умолчанию — классический чёрный. */
    val defaultColor: Int = colors.first()
}
