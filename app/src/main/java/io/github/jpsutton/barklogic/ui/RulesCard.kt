package io.github.jpsutton.barklogic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jpsutton.barklogic.R

/** The three rules as small tiles with a diagram each, shown above the board. */
@Composable
fun RulesCard(modifier: Modifier = Modifier) {
    val dog = ImageBitmap.imageResource(R.drawable.dog)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(stringResource(R.string.rules_tile_regions), Modifier.weight(1f)) { regionsDiagram(dog) }
        Tile(stringResource(R.string.rules_tile_lines), Modifier.weight(1f)) { linesDiagram(dog) }
        Tile(stringResource(R.string.rules_tile_touch), Modifier.weight(1f)) { touchDiagram(dog) }
    }
}

@Composable
private fun Tile(text: String, modifier: Modifier, diagram: DrawScope.() -> Unit) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.size(36.dp)) { diagram() }
        Text(text, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

private const val GRID = 3

/** One cell of the 3x3 diagram, with a small gap around it. */
private fun DrawScope.cell(row: Int, col: Int, color: Color) {
    val size = this.size.width / GRID
    val gap = size * 0.06f
    drawRoundRect(
        color,
        Offset(col * size + gap, row * size + gap),
        Size(size - 2 * gap, size - 2 * gap),
        CornerRadius(size * 0.18f),
    )
}

private fun DrawScope.at(row: Int, col: Int) = Offset(col * size.width / GRID, row * size.width / GRID)

private val PlainCell = Color.White.copy(alpha = 0.7f)

/** Two colored regions, one dog in each. */
private fun DrawScope.regionsDiagram(dog: ImageBitmap) {
    val a = RegionColors.PALETTE[6]
    val b = RegionColors.PALETTE[1]
    for (r in 0 until GRID) for (c in 0 until GRID) cell(r, c, if (c == 0) a else b)
    drawDog(dog, at(0, 0), size.width / GRID)
    drawDog(dog, at(2, 2), size.width / GRID)
}

/** A row and a column picked out, one dog in each. */
private fun DrawScope.linesDiagram(dog: ImageBitmap) {
    val band = RegionColors.PALETTE[3]
    for (r in 0 until GRID) for (c in 0 until GRID) cell(r, c, if (r == 0 || c == 2) band else PlainCell)
    drawDog(dog, at(0, 0), size.width / GRID)
    drawDog(dog, at(2, 2), size.width / GRID)
}

/** A dog in the middle with crossed-out cells all around it. */
private fun DrawScope.touchDiagram(dog: ImageBitmap) {
    for (r in 0 until GRID) for (c in 0 until GRID) cell(r, c, PlainCell)
    val unit = size.width / GRID
    for (r in 0 until GRID) for (c in 0 until GRID) {
        if (r != 1 || c != 1) drawMark(at(r, c), unit)
    }
    drawDog(dog, at(1, 1), unit)
}
