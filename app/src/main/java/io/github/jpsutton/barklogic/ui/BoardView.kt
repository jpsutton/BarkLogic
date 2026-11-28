package io.github.jpsutton.barklogic.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jpsutton.barklogic.R
import io.github.jpsutton.barklogic.game.CellState
import kotlin.math.roundToInt
import io.github.jpsutton.barklogic.game.GameState

/** Space between cells, as a fraction of a cell, so cells of one region stay readable. */
private const val GAP_FRACTION = 0.03f
private const val CORNER_FRACTION = 0.14f

private val DogColor = Color(0xFF3B2A1E)
private val GlyphColor = Color(0x66000000)
private val MarkColor = Color(0x99000000)
private val WrongColor = Color(0xFFD9480F)

/**
 * The board: cells filled with their region color, no grid lines. Tap marks an X, double-tap places a dog,
 * dragging marks every empty cell the finger crosses. Cells in [highlight] are lightened (the groups a hint
 * is about) and [target] gets a ring.
 */
@Composable
fun BoardView(
    state: GameState,
    highlight: Set<Int>,
    target: Int?,
    patternMode: Boolean,
    onTap: (Int, Int) -> Unit,
    onDoubleTap: (Int, Int) -> Unit,
    onDrag: (List<Pair<Int, Int>>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.level
    val n = level.size
    val paletteIndex = remember(level) { RegionColors.assign(level) }
    val colors = remember(paletteIndex) { paletteIndex.map { RegionColors.PALETTE[it] } }
    val slop = with(LocalDensity.current) { 8.dp.toPx() }
    val dog = ImageBitmap.imageResource(R.drawable.dog)

    // Red flash on the cell of a wrong dog.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(state.wrongDog, state.moves) {
        if (state.wrongDog != null) {
            flash.snapTo(0.8f)
            flash.animateTo(0f, tween(durationMillis = 600))
        } else {
            flash.snapTo(0f)
        }
    }

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(n) {
                // One pointer loop for taps and drags. Compose's own double-tap detection does not look at
                // where the second tap lands, so two quick taps on different cells became a double tap.
                val timeout = viewConfiguration.doubleTapTimeoutMillis
                val resolver = TapResolver(timeout)
                coroutineScope {
                    fun run(action: TapAction?) {
                        when (action) {
                            is TapAction.Tap -> onTap(action.row, action.col)
                            is TapAction.DoubleTap -> onDoubleTap(action.row, action.col)
                            null -> Unit
                        }
                    }
                    awaitEachGesture {
                        val boardPx = size.width.toFloat()
                        val down = awaitFirstDown()
                        val first = BoardGeometry.cellAt(down.position.x, down.position.y, boardPx, n, slop)
                        val moved = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        if (moved != null) {
                            run(resolver.flush())
                            val crossed = LinkedHashSet<Pair<Int, Int>>()
                            first?.let { crossed += it }
                            BoardGeometry.cellAt(moved.position.x, moved.position.y, boardPx, n, slop)?.let { crossed += it }
                            val finished = drag(down.id) { change ->
                                BoardGeometry.cellAt(change.position.x, change.position.y, boardPx, n, slop)?.let { crossed += it }
                                change.consume()
                            }
                            if (finished) onDrag(crossed.toList())
                        } else {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (first != null && up != null && !up.pressed && !up.isConsumed) {
                                resolver.tap(first.first, first.second, up.uptimeMillis).forEach { run(it) }
                                if (resolver.pending) {
                                    val serial = resolver.serial
                                    launch {
                                        delay(timeout)
                                        run(resolver.timeout(serial))
                                    }
                                }
                            }
                        }
                    }
                }
            },
    ) {
        val cell = size.width / n
        val gap = cell * GAP_FRACTION
        val inner = Size(cell - 2 * gap, cell - 2 * gap)
        val corner = CornerRadius(cell * CORNER_FRACTION)
        for (r in 0 until n) for (c in 0 until n) {
            val i = r * n + c
            val topLeft = Offset(c * cell, r * cell)
            val rect = topLeft + Offset(gap, gap)
            drawRoundRect(colors[level.regionOf(r, c)], rect, inner, corner)
            if (i in highlight) drawRoundRect(Color.White.copy(alpha = 0.45f), rect, inner, corner)
            // Under an X or a wrong marker the shape would only add clutter; a dog covers it anyway.
            if (patternMode && state.board[r, c] == CellState.EMPTY) {
                PatternGlyphs.draw(this, paletteIndex[level.regionOf(r, c)], topLeft + Offset(cell / 2, cell / 2), cell * 0.17f, GlyphColor)
            }
            when (state.board[r, c]) {
                CellState.EMPTY -> Unit
                CellState.MARK -> drawMark(topLeft, cell)
                CellState.DOG -> drawDog(dog, topLeft, cell)
                CellState.WRONG -> drawWrong(topLeft, cell)
            }
        }
        state.wrongDog?.let { i ->
            drawRect(Color.Red.copy(alpha = flash.value), Offset((i % n) * cell, (i / n) * cell), Size(cell, cell))
        }
        target?.let { i ->
            val inset = cell * 0.08f
            drawRoundRect(
                Color.White,
                Offset((i % n) * cell + inset, (i / n) * cell + inset),
                Size(cell - 2 * inset, cell - 2 * inset),
                CornerRadius(cell * 0.2f),
                Stroke(width = cell * 0.1f),
            )
            drawRoundRect(
                DogColor,
                Offset((i % n) * cell + inset, (i / n) * cell + inset),
                Size(cell - 2 * inset, cell - 2 * inset),
                CornerRadius(cell * 0.2f),
                Stroke(width = cell * 0.04f),
            )
        }
    }
}

internal fun DrawScope.drawMark(topLeft: Offset, cell: Float) {
    val pad = cell * 0.3f
    val width = (cell * 0.08f).coerceAtLeast(2f)
    drawLine(MarkColor, topLeft + Offset(pad, pad), topLeft + Offset(cell - pad, cell - pad), width, StrokeCap.Round)
    drawLine(MarkColor, topLeft + Offset(cell - pad, pad), topLeft + Offset(pad, cell - pad), width, StrokeCap.Round)
}

/** The permanent marker of a wrong dog: a warm bold X in a ring, unlike the plain X. */
private fun DrawScope.drawWrong(topLeft: Offset, cell: Float) {
    val center = topLeft + Offset(cell / 2, cell / 2)
    drawCircle(Color.White.copy(alpha = 0.55f), radius = cell * 0.36f, center = center)
    drawCircle(WrongColor, radius = cell * 0.36f, center = center, style = Stroke(width = (cell * 0.07f).coerceAtLeast(2f)))
    val arm = cell * 0.16f
    val width = (cell * 0.1f).coerceAtLeast(2.5f)
    drawLine(WrongColor, center + Offset(-arm, -arm), center + Offset(arm, arm), width, StrokeCap.Round)
    drawLine(WrongColor, center + Offset(arm, -arm), center + Offset(-arm, arm), width, StrokeCap.Round)
}

/** The dog picture (Noto Emoji dog face, see art/README.md), fitted inside the cell and centered. */
internal fun DrawScope.drawDog(dog: ImageBitmap, topLeft: Offset, cell: Float) {
    val width = cell * 0.8f
    val height = width * dog.height / dog.width
    drawImage(
        dog,
        dstOffset = IntOffset((topLeft.x + (cell - width) / 2).roundToInt(), (topLeft.y + (cell - height) / 2).roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}
