package com.example.pixelarttt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.pixelarttt.R
import java.util.Locale

/**
 * Нижняя панель с палитрой.
 *
 * Выбранный цвет выделен белой рамкой и галочкой, поэтому его видно и на
 * светлых, и на тёмных цветах палитры.
 */
@Composable
fun PaletteBar(
    palette: List<Int>,
    selectedColor: Int,
    isEraser: Boolean,
    onColorSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.palette_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                if (isEraser) {
                    Text(
                        text = stringResource(R.string.eraser_active),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(selectedColor))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = colorHex(selectedColor),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("palette"),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(palette, key = { _, color -> color }) { _, color ->
                    val hex = colorHex(color)
                    ColorSwatch(
                        color = color,
                        selected = !isEraser && color == selectedColor,
                        description = stringResource(R.string.color_swatch_description, hex),
                        testTag = "swatch_$hex",
                        onClick = { onColorSelected(color) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Int,
    selected: Boolean,
    description: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val swatchColor = Color(color)

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(shape)
            .background(swatchColor)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                },
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = description
                role = Role.Button
            }
            .testTag(testTag)
    ) {
        if (selected) {
            Text(
                text = "✓",
                modifier = Modifier.align(Alignment.Center),
                color = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Форматирует ARGB-цвет для UI и тестов в виде #RRGGBB. */
internal fun colorHex(argb: Int): String =
    String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)
