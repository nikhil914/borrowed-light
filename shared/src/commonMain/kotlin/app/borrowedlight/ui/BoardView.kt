package app.borrowedlight.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import app.borrowedlight.engine.Board
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.engine.TileKind
import app.borrowedlight.game.HintView
import app.borrowedlight.game.TapEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What the board should show, separate from the session so the workshop can reuse it. */
class BoardLook(
    val lit: Long,
    val marks: Long = 0L,
    val hint: HintView? = null,
    val showSplit: Boolean = false,
    /** Tile under the mouse or keyboard cursor; its reach is previewed. */
    val focus: Int = -1,
    val keyboardCursor: Int = -1,
    val reducedMotion: Boolean = false,
    val solved: Boolean = false,
    /** Tiles that pulse gently to say "tap here", for the first street. */
    val guide: Long = 0L,
    /** A refused tap: the tile shakes once per new [rejectSeq]. */
    val rejectTile: Int = -1,
    val rejectSeq: Int = 0,
)

private class Mote(val event: TapEvent, val progress: Animatable<Float, *>)

/**
 * The street. Lit lanterns are filled discs with rays; dark ones are hollow rings, so state
 * never relies on colour alone. Taps send motes of light out to the neighbours.
 */
@Composable
fun BoardView(
    board: Board,
    look: BoardLook,
    lastEvent: TapEvent?,
    onTap: ((Int) -> Unit)?,
    onHover: (Int, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    describe: (Int) -> String = { "" },
) {
    val street = LocalBoardStreet.current
    val motes = remember(board) { mutableStateListOf<Mote>() }
    LaunchedEffect(lastEvent?.seq) {
        val e = lastEvent ?: return@LaunchedEffect
        if (look.reducedMotion) return@LaunchedEffect
        val m = Mote(e, Animatable(0f))
        motes.add(m)
        m.progress.animateTo(1f, tween(durationMillis = Motion.SHORT, easing = Motion.standard))
        motes.remove(m)
    }
    // The win: a wave of warm light rolls out from the last tap and settles to dark.
    val celebration = remember(board) { Animatable(0f) }
    val origin = lastEvent?.tile ?: 0
    LaunchedEffect(look.solved) {
        if (!look.solved) { celebration.snapTo(0f); return@LaunchedEffect }
        if (look.reducedMotion || lastEvent == null) return@LaunchedEffect
        celebration.snapTo(0f)
        celebration.animateTo(1f, tween(durationMillis = Motion.CELEBRATE, delayMillis = Motion.SHORT, easing = LinearEasing))
    }
    // Read only while drawing, so the pulse redraws the ring without recomposing the board.
    val pulse: State<Float> = if (look.guide != 0L && !look.reducedMotion) {
        rememberInfiniteTransition(label = "guide").animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(1100, easing = Motion.standard), RepeatMode.Reverse),
            label = "guidePulse",
        )
    } else remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val tile: Dp = min(min(maxWidth / board.cols, maxHeight / board.rows), 96.dp)
        Box(Modifier.size(tile * board.cols, tile * board.rows)) {
            board.tiles.forEachIndexed { i, t ->
                key(i) {
                    TileView(
                        board = board,
                        index = i,
                        look = look,
                        pulse = pulse,
                        pressSeq = if (lastEvent != null && lastEvent.tile == i && !lastEvent.undo) lastEvent.seq else 0,
                        size = tile,
                        modifier = Modifier.offset(tile * t.col, tile * t.row),
                        onTap = onTap,
                        onHover = onHover,
                        description = describe(i),
                    )
                }
            }
            // Motes travel from the tapped lantern to each neighbour; the tapped one ripples.
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.width / board.cols
                for (m in motes) {
                    val p = m.progress.value
                    val from = board.tiles[m.event.tile]
                    val fx = (from.col + 0.5f) * cell
                    val fy = (from.row + 0.5f) * cell
                    if (!m.event.undo) {
                        drawCircle(
                            street.preview.copy(alpha = 0.7f * (1f - p)), radius = cell * (0.26f + 0.22f * p),
                            center = Offset(fx, fy), style = Stroke(width = cell * 0.035f),
                        )
                    }
                    for (j in board.tiles.indices) {
                        if ((m.event.toggled shr j) and 1L == 0L) continue
                        val to = board.tiles[j]
                        val x = fx + ((to.col + 0.5f) * cell - fx) * p
                        val y = fy + ((to.row + 0.5f) * cell - fy) * p
                        val r = cell * 0.09f
                        drawCircle(
                            Brush.radialGradient(listOf(street.preview, street.lampGlow.copy(alpha = 0f)), Offset(x, y), r * 2.4f),
                            radius = r * 2.4f, center = Offset(x, y), alpha = 1f - p * 0.4f,
                        )
                        drawCircle(street.preview, radius = r * 0.6f, center = Offset(x, y))
                    }
                }
                val cp = celebration.value
                if (cp > 0f && cp < 1f) {
                    val o = board.tiles[origin.coerceIn(0, board.tiles.lastIndex)]
                    val maxD = maxOf(board.rows, board.cols).toFloat()
                    for (t in board.tiles) {
                        val d = (abs(t.row - o.row) + abs(t.col - o.col)) / maxD
                        val local = ((cp - 0.45f * d) / 0.55f).coerceIn(0f, 1f)
                        if (local <= 0f || local >= 1f) continue
                        val c = Offset((t.col + 0.5f) * cell, (t.row + 0.5f) * cell)
                        val fade = sin(local * PI.toFloat())
                        drawCircle(
                            Brush.radialGradient(listOf(street.lampGlow.copy(alpha = 0.45f * fade), Color.Transparent), c, cell * 0.6f),
                            radius = cell * 0.6f, center = c,
                        )
                        drawCircle(
                            street.lampLit.copy(alpha = 0.8f * fade), radius = cell * (0.18f + 0.3f * local),
                            center = c, style = Stroke(width = cell * 0.03f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileView(
    board: Board,
    index: Int,
    look: BoardLook,
    pulse: State<Float>,
    pressSeq: Int,
    size: Dp,
    modifier: Modifier,
    onTap: ((Int) -> Unit)?,
    onHover: (Int, Boolean) -> Unit,
    description: String,
) {
    val street = LocalBoardStreet.current
    val t = board.tiles[index]
    val lit = (look.lit shr index) and 1L == 1L
    // Neighbours change as the travelling light arrives.
    val glow by animateFloatAsState(
        targetValue = if (lit) 1f else 0f,
        animationSpec = if (look.reducedMotion) tween(0) else tween(Motion.MEDIUM, delayMillis = Motion.SHORT, easing = Motion.standard),
    )
    // The tapped lantern dips at once, so the finger always gets an answer.
    val press = remember { Animatable(1f) }
    LaunchedEffect(pressSeq) {
        if (pressSeq == 0 || look.reducedMotion) return@LaunchedEffect
        press.snapTo(0.9f)
        press.animateTo(1f, tween(Motion.SHORT, easing = Motion.enter))
    }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(look.rejectSeq) {
        if (look.rejectSeq == 0 || look.rejectTile != index) return@LaunchedEffect
        if (look.reducedMotion) return@LaunchedEffect
        shake.snapTo(0f)
        shake.animateTo(1f, tween(Motion.LONG, easing = LinearEasing))
        shake.snapTo(0f)
    }
    val marked = (look.marks shr index) and 1L == 1L
    val bit = 1L shl index
    val guided = (look.guide and bit) != 0L
    val dimmed = look.hint?.let { it.dimmed and bit != 0L } ?: false
    val ringed = look.hint?.let { it.ringed and bit != 0L } ?: false
    val inPreview = look.focus >= 0 && (board.effects[look.focus] and bit) != 0L
    val isFocus = look.focus == index
    val isCursor = look.keyboardCursor == index

    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    LaunchedEffect(hovered) { onHover(index, hovered) }

    var m = modifier.size(size)
    if (onTap != null) {
        m = m.hoverable(source)
            .clickable(interactionSource = source, indication = null, onClickLabel = "Tap lantern") { onTap(index) }
    }
    m = if (onTap == null) m.clearAndSetSemantics { } else m.semantics {
        role = Role.Button
        contentDescription = description
        stateDescription = buildString {
            append(if (lit) "lit" else "dark")
            if (marked) append(", tapped")
            if (ringed) append(", hinted")
            if (guided) append(", try tapping here")
        }
    }

    val rejected = look.rejectTile == index && look.rejectSeq != 0
    Box(m.graphicsLayer {
        val sc = press.value
        scaleX = sc; scaleY = sc
        translationX = if (shake.value > 0f) sin(shake.value * PI.toFloat() * 6f) * (1f - shake.value) * this.size.width * 0.08f else 0f
    }.drawBehind {
        drawTile(
            kind = t.kind,
            shade = t.shade,
            glow = glow,
            marked = marked,
            dimmed = dimmed,
            ringed = ringed,
            preview = inPreview,
            focus = isFocus || isCursor,
            cursor = isCursor,
            showSplit = look.showSplit || look.hint?.focusShade != null,
            colors = street,
            guide = if (guided) pulse.value else -1f,
            rejected = rejected && shake.value > 0f,
        )
    })
}

private fun DrawScope.drawTile(
    kind: TileKind,
    shade: Int,
    glow: Float,
    marked: Boolean,
    dimmed: Boolean,
    ringed: Boolean,
    preview: Boolean,
    focus: Boolean,
    cursor: Boolean,
    showSplit: Boolean,
    colors: StreetColors,
    guide: Float = -1f,
    rejected: Boolean = false,
) {
    val s = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val inset = s * 0.04f
    val cobble = when {
        showSplit && shade == 0 -> colors.cobblePaleSplit
        showSplit -> colors.cobbleDarkSplit
        shade == 0 -> colors.cobblePale
        else -> colors.cobbleDark
    }
    drawRoundRect(cobble, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(s * Radius.TILE_FRACTION))
    if (showSplit && shade == 1) {
        // Hatching marks the dark shade, so the split never relies on colour alone.
        val step = s * 0.16f
        var x = -s
        while (x < s) {
            drawLine(
                colors.textDim.copy(alpha = 0.22f), Offset(x + inset, size.height - inset), Offset(x + s, inset),
                strokeWidth = s * 0.018f,
            )
            x += step
        }
    }

    val r = s * 0.24f
    // Glow halo
    if (glow > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(colors.lampGlow.copy(alpha = 0.55f * glow), Color.Transparent), c, r * 2.1f),
            radius = r * 2.1f, center = c,
        )
    }
    // Dark lantern: hollow ring. Lit lantern: filled disc with rays.
    drawCircle(colors.lampOff.copy(alpha = 1f - glow), radius = r, center = c, style = Stroke(width = s * 0.045f))
    if (glow > 0f) {
        drawCircle(colors.lampLit.copy(alpha = glow), radius = r, center = c)
        for (k in 0 until 8) {
            val a = (k * PI / 4).toFloat()
            val d = Offset(cos(a), sin(a))
            drawLine(
                colors.lampLit.copy(alpha = glow), c + d * (r * 1.25f), c + d * (r * 1.55f),
                strokeWidth = s * 0.03f, cap = StrokeCap.Round,
            )
        }
    }
    when (kind) {
        TileKind.BRIDGE -> {
            // Eight small arrows: this lantern reaches diagonally too.
            for (k in 0 until 8) {
                val a = (k * PI / 4 + PI / 8).toFloat()
                val d = Offset(cos(a), sin(a))
                drawCircle(colors.mark, radius = s * 0.025f, center = c + d * (s * 0.42f))
            }
            drawCircle(colors.mark, radius = r * 0.45f, center = c, style = Stroke(width = s * 0.03f))
        }
        TileKind.SELF -> {
            // A loop around the lantern: it reaches itself.
            drawArc(
                colors.mark, startAngle = -60f, sweepAngle = 300f, useCenter = false,
                topLeft = c - Offset(r * 1.75f, r * 1.75f), size = Size(r * 3.5f, r * 3.5f),
                style = Stroke(width = s * 0.035f, cap = StrokeCap.Round),
            )
        }
        TileKind.NORMAL -> Unit
    }
    if (marked) {
        // Chalk mark: a diamond in the corner plus an inner outline.
        val d = s * 0.09f
        val p = Offset(s * 0.17f, s * 0.17f)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(p.x, p.y - d); lineTo(p.x + d, p.y); lineTo(p.x, p.y + d); lineTo(p.x - d, p.y); close()
        }
        drawPath(path, colors.mark)
        drawRoundRect(colors.mark.copy(alpha = 0.7f), Offset(inset * 2.5f, inset * 2.5f),
            Size(size.width - 5 * inset, size.height - 5 * inset), CornerRadius(s * 0.12f), style = Stroke(width = s * 0.02f))
    }
    if (preview) {
        drawRoundRect(colors.preview.copy(alpha = 0.85f), Offset(inset * 1.5f, inset * 1.5f),
            Size(size.width - 3 * inset, size.height - 3 * inset), CornerRadius(s * 0.13f),
            style = Stroke(width = s * 0.03f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.08f, s * 0.06f))))
    }
    if (ringed) {
        drawCircle(colors.hint, radius = r * 1.75f, center = c,
            style = Stroke(width = s * 0.05f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.1f, s * 0.06f))))
    }
    if (focus) {
        drawRoundRect(if (cursor) colors.text else colors.preview, Offset(inset, inset),
            Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(s * Radius.TILE_FRACTION), style = Stroke(width = s * 0.04f))
    }
    if (guide >= 0f) {
        // "Tap here": a soft ring that breathes in and out.
        drawCircle(
            colors.hint.copy(alpha = 0.55f + 0.45f * guide), radius = r * (1.55f + 0.25f * guide), center = c,
            style = Stroke(width = s * 0.05f),
        )
    }
    if (rejected) {
        drawRoundRect(colors.danger, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
            CornerRadius(s * Radius.TILE_FRACTION), style = Stroke(width = s * 0.04f))
    }
    if (dimmed) {
        drawRoundRect(colors.night.copy(alpha = 0.62f), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(s * Radius.TILE_FRACTION))
    }
}

/** A non-interactive board, for the title screen and the workshop preview. */
@Composable
fun StaticBoard(puzzle: Puzzle, modifier: Modifier = Modifier) {
    BoardView(
        board = puzzle.board,
        look = BoardLook(lit = puzzle.start, reducedMotion = true),
        lastEvent = null,
        onTap = null,
        modifier = modifier.aspectRatio(puzzle.board.cols.toFloat() / puzzle.board.rows),
    )
}
