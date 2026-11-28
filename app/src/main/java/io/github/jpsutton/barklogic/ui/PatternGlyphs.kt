package io.github.jpsutton.barklogic.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pattern Mode: one simple shape per region color, so regions can be told apart without color.
 * There are as many glyphs as palette colors, and a region's glyph follows its palette index.
 */
object PatternGlyphs {
    const val COUNT = 12

    fun draw(scope: DrawScope, index: Int, center: Offset, r: Float, color: Color) = with(scope) {
        val line = Stroke(width = (r * 0.28f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun polygon(points: List<Offset>, filled: Boolean = true) {
            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (p in points.drop(1)) lineTo(p.x, p.y)
                close()
            }
            if (filled) drawPath(path, color) else drawPath(path, color, style = line)
        }
        fun at(dx: Float, dy: Float) = Offset(center.x + dx * r, center.y + dy * r)
        when (index % COUNT) {
            0 -> drawCircle(color, r, center)
            1 -> drawCircle(color, r * 0.85f, center, style = line)
            2 -> drawRect(color, at(-0.85f, -0.85f), Size(1.7f * r, 1.7f * r))
            3 -> polygon(listOf(at(0f, -1f), at(0.95f, 0.8f), at(-0.95f, 0.8f)))
            4 -> polygon(listOf(at(0f, -1f), at(0.9f, 0f), at(0f, 1f), at(-0.9f, 0f)))
            5 -> {
                drawLine(color, at(-0.9f, 0f), at(0.9f, 0f), line.width, StrokeCap.Round)
                drawLine(color, at(0f, -0.9f), at(0f, 0.9f), line.width, StrokeCap.Round)
            }
            6 -> {
                drawCircle(color, r * 0.32f, at(-0.55f, 0f))
                drawCircle(color, r * 0.32f, at(0.55f, 0f))
            }
            7 -> polygon(
                List(10) { i ->
                    val angle = -PI / 2 + i * PI / 5
                    val radius = if (i % 2 == 0) 1f else 0.45f
                    at((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
                },
            )
            8 -> polygon(List(6) { i -> at(cos(i * PI / 3).toFloat(), sin(i * PI / 3).toFloat()) })
            9 -> polygon(listOf(at(0f, 1f), at(0.95f, -0.8f), at(-0.95f, -0.8f)))
            10 -> polygon(listOf(at(-0.9f, -0.5f), at(0f, 0.5f), at(0.9f, -0.5f)), filled = false)
            else -> polygon(listOf(at(-1f, 0.3f), at(-0.5f, -0.3f), at(0f, 0.3f), at(0.5f, -0.3f), at(1f, 0.3f)), filled = false)
        }
    }
}
