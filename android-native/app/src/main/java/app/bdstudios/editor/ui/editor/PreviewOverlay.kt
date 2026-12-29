// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.ui.editor

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import app.bdstudios.editor.api.Clip
import app.bdstudios.editor.api.ClipBounds
import app.bdstudios.editor.api.ClipKind
import app.bdstudios.editor.api.ProjectView
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** A picture's placement as concat-doc keeps it: scale, offsets as fractions of the frame, clockwise degrees. */
data class Placement(val scale: Double, val offsetX: Double, val offsetY: Double, val rotation: Double) {
    companion object {
        fun of(clip: Clip) = Placement(clip.scale, clip.offsetX, clip.offsetY, clip.rotation)
    }
}

/**
 * A clip's box on the frame, in pixels of it: centre, size, and turn.
 * [anchor] is the clip's own position, which a gesture moves and turns it
 * about; it is the box's centre but for a title aligned to an edge, whose
 * block the painter lays beside its position.
 */
private class Box(val centre: Offset, val width: Float, val height: Float, val degrees: Float, val anchor: Offset = centre) {
    fun contains(point: Offset, slack: Float = 0f): Boolean {
        val local = unrotate(point)
        return abs(local.x) <= width / 2 + slack && abs(local.y) <= height / 2 + slack
    }

    /** [point] in the box's own frame, its centre the origin. */
    fun unrotate(point: Offset): Offset {
        val d = point - centre
        val r = -degrees * PI.toFloat() / 180f
        return Offset(d.x * cos(r) - d.y * sin(r), d.x * sin(r) + d.y * cos(r))
    }

    fun corner(sx: Float, sy: Float): Offset {
        val r = degrees * PI.toFloat() / 180f
        val x = sx * width / 2
        val y = sy * height / 2
        return centre + Offset(x * cos(r) - y * sin(r), x * sin(r) + y * cos(r))
    }

    val corners get() = listOf(corner(-1f, -1f), corner(1f, -1f), corner(1f, 1f), corner(-1f, 1f))
}

/**
 * Where [clip] is drawn on a [frame]-sized picture at [placement]: a title's
 * or shape's block as the engine painted it ([bounds], from `clips.bounds`),
 * a reading of its style until that comes, and a picture fitted to the
 * frame (by its own aspect when the probe found one).
 */
private fun boxOf(view: ProjectView, clip: Clip, placement: Placement, frame: Size, bounds: Map<String, ClipBounds>): Box {
    val centre = Offset(
        frame.width / 2f + (placement.offsetX * frame.width).toFloat(),
        frame.height / 2f + (placement.offsetY * frame.height).toFloat(),
    )
    val scale = placement.scale.toFloat()
    val turn = placement.rotation.toFloat()
    val painted = bounds[clip.id]?.takeIf { clip.kind == ClipKind.Text || clip.kind == ClipKind.Shape }
    if (painted != null) {
        // The block's offset is canvas pixels: it scales and turns with the clip.
        val px = (painted.offsetX * frame.width).toFloat() * scale
        val py = (painted.offsetY * frame.height).toFloat() * scale
        val r = turn * PI.toFloat() / 180f
        val shift = Offset(px * cos(r) - py * sin(r), px * sin(r) + py * cos(r))
        return Box(
            centre + shift,
            (painted.width * frame.width).toFloat() * scale,
            (painted.height * frame.height).toFloat() * scale,
            turn,
            anchor = centre,
        )
    }
    if (clip.kind == ClipKind.Text) {
        val style = clip.text
        val font = ((style?.optDouble("fontSize", 0.09) ?: 0.09).toFloat() * frame.height * scale).coerceAtLeast(6f)
        val lines = (style?.optString("content") ?: clip.name).lines().ifEmpty { listOf("") }
        val longest = lines.maxOf { it.length }.coerceAtLeast(1)
        val pad = font * 0.3f
        return Box(centre, longest * font * 0.5f + pad * 2, lines.size * font * 1.2f + pad * 2, turn)
    }
    if (clip.kind == ClipKind.Shape) {
        // Until it is painted: a figure's default size, a third of the frame's height.
        val side = 0.35f * frame.height * scale
        return Box(centre, side, side, turn)
    }
    val media = view.mediaOf(clip)
    val aspect = if (media != null && media.width > 0 && media.height > 0) media.width.toFloat() / media.height else frame.width / frame.height
    val fitted = if (aspect > frame.width / frame.height) Size(frame.width, frame.width / aspect) else Size(frame.height * aspect, frame.height)
    return Box(centre, fitted.width * scale, fitted.height * scale, turn)
}

private enum class Grip { None, Body, Corner }

/**
 * Editing on the preview: tap a title, picture or overlay to select it;
 * one finger drags it, two pinch and turn it, a corner handle scales and
 * turns it about its centre. It snaps to the frame's centre lines (and to
 * square turns) with guides and a tick; the safe area shows while it moves.
 * The change is drawn here as it happens and written once, as the gesture
 * ends, through [onCommit]. A double tap on a title edits its words.
 */
@Composable
fun PreviewOverlay(
    view: ProjectView,
    position: Double,
    selected: String?,
    mainTrackId: String?,
    bounds: Map<String, ClipBounds>,
    onSelect: (String?) -> Unit,
    onCommit: (clipId: String, placement: Placement) -> Unit,
    onEditText: (clipId: String) -> Unit,
    modifier: Modifier = Modifier,
    /** Clips the menu places: watermarks. Selected, changed in their panel, never dragged here. */
    lockedIds: Set<String> = emptySet(),
    /** The crop menu: a frame over the picture, dragged by its sides and corners. */
    cropMode: Boolean = false,
    /** The chosen ratio, width over height, kept while cropping; null for free. */
    cropRatio: Float? = null,
    onCrop: (left: Double, top: Double, right: Double, bottom: Double) -> Unit = { _, _, _, _ -> },
) {
    val haptics = LocalHapticFeedback.current
    var live by remember { mutableStateOf<Pair<String, Placement>?>(null) }
    var guides by remember { mutableStateOf(Pair(false, false)) }
    var moving by remember { mutableStateOf(false) }
    val currentView by rememberUpdatedState(view)
    val currentBounds by rememberUpdatedState(bounds)
    val currentPosition by rememberUpdatedState(position)
    val currentSelected by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    val commit by rememberUpdatedState(onCommit)
    val editText by rememberUpdatedState(onEditText)
    val rotateGlyph = rememberVectorPainter(ConcatIcons.Rotate)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        appear.snapTo(0f)
        if (selected != null) appear.animateTo(1f, Motion.tweenShort())
    }
    // The document caught up with what was drawn: let the live copy go.
    val committed = view.clip(live?.first)?.let { Placement.of(it) }
    LaunchedEffect(committed) { if (!moving) live = null }

    fun visible(clips: List<Clip>, at: Double) = clips.filter { it.placeable && at >= it.start && at < it.end }

    /** What a tap at [point] lands on: titles and overlays first, the main track's picture last. */
    fun hitTest(point: Offset, frame: Size): Clip? {
        val v = currentView
        val order = v.tracks.map { it.id }
        return visible(v.clips, currentPosition)
            .sortedWith(
                compareByDescending<Clip> { it.trackId != mainTrackId }
                    .thenByDescending { it.kind == ClipKind.Text }
                    .thenByDescending { order.indexOf(it.trackId) },
            )
            .firstOrNull { boxOf(v, it, Placement.of(it), frame, currentBounds).contains(point, 8f) }
    }

    var lastTap by remember { mutableStateOf(Pair("", 0L)) }
    // The crop frame as it is dragged, in preview pixels; null until the first touch.
    var cropRect by remember(cropMode, selected) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var cropping by remember { mutableStateOf(false) }
    val currentCrop by rememberUpdatedState(onCrop)

    Canvas(
        modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val frame = Size(size.width.toFloat(), size.height.toFloat())
                val v = currentView
                val chosen = v.clip(currentSelected)?.takeIf { it.placeable && currentPosition >= it.start && currentPosition < it.end }
                val handleReach = 24.dp.toPx()
                var grip = Grip.None
                var target: Clip? = null
                // A title or overlay under the finger wins over the main
                // picture behind it, even while that picture is selected.
                val hit = hitTest(down.position, frame)
                if (cropMode && chosen != null) {
                    // Cropping: a frame over the picture; its sides and corners resize it, its
                    // inside moves it. On lift, the picture is cropped to it.
                    down.consume()
                    val reach = 28.dp.toPx()
                    var rect = cropRect ?: Rect(0f, 0f, frame.width, frame.height)
                    val nearL = abs(down.position.x - rect.left) < reach
                    val nearR = abs(down.position.x - rect.right) < reach
                    val nearT = abs(down.position.y - rect.top) < reach
                    val nearB = abs(down.position.y - rect.bottom) < reach
                    val insideY = down.position.y > rect.top - reach && down.position.y < rect.bottom + reach
                    val insideX = down.position.x > rect.left - reach && down.position.x < rect.right + reach
                    var left = nearL && insideY
                    var right = nearR && insideY
                    var top = nearT && insideX
                    var bottom = nearB && insideX
                    var move = false
                    if (!(left || right || top || bottom)) {
                        if (rect.contains(down.position)) move = true
                    }
                    val ratio = cropRatio
                    val minSide = 0.08f
                    var start = rect
                    cropping = true
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val d = change.position - down.position
                        var l = start.left; var t = start.top; var r = start.right; var b = start.bottom
                        if (move) {
                            l += d.x; r += d.x; t += d.y; b += d.y
                            if (l < 0f) { r -= l; l = 0f }
                            if (t < 0f) { b -= t; t = 0f }
                            if (r > frame.width) { l -= r - frame.width; r = frame.width }
                            if (b > frame.height) { t -= b - frame.height; b = frame.height }
                        } else {
                            if (left) l = (l + d.x).coerceIn(0f, r - minSide * frame.width)
                            if (right) r = (r + d.x).coerceIn(l + minSide * frame.width, frame.width)
                            if (top) t = (t + d.y).coerceIn(0f, b - minSide * frame.height)
                            if (bottom) b = (b + d.y).coerceIn(t + minSide * frame.height, frame.height)
                            if (ratio != null) {
                                // Keep the ratio: the far side follows, about the frame's middle.
                                val w = r - l
                                val h = w / ratio
                                val midY = (t + b) / 2
                                t = (midY - h / 2).coerceAtLeast(0f)
                                b = (midY + h / 2).coerceAtMost(frame.height)
                                if (b - t < h - 1f) {
                                    // Ran into the frame: size from the height instead.
                                    val hh = b - t
                                    val ww = hh * ratio
                                    val midX = (l + r) / 2
                                    l = (midX - ww / 2).coerceAtLeast(0f)
                                    r = (l + ww).coerceAtMost(frame.width)
                                }
                            }
                        }
                        rect = Rect(l, t, r, b)
                        cropRect = rect
                    }
                    cropping = false
                    val clipCrop = chosen.crop
                    fun num(key: String) = clipCrop.number(key, 0.0)
                    val visW = (1.0 - num("left") - num("right")).coerceAtLeast(1e-3)
                    val visH = (1.0 - num("top") - num("bottom")).coerceAtLeast(1e-3)
                    currentCrop(
                        num("left") + rect.left / frame.width * visW,
                        num("top") + rect.top / frame.height * visH,
                        num("right") + (frame.width - rect.right) / frame.width * visW,
                        num("bottom") + (frame.height - rect.bottom) / frame.height * visH,
                    )
                    return@awaitEachGesture
                }
                val over = hit?.takeIf { it.id != chosen?.id && it.trackId != mainTrackId }
                if (chosen != null && chosen.id !in lockedIds) {
                    val box = boxOf(v, chosen, live?.takeIf { it.first == chosen.id }?.second ?: Placement.of(chosen), frame, currentBounds)
                    when {
                        box.corners.any { (it - down.position).getDistance() < handleReach } -> grip = Grip.Corner
                        over == null && box.contains(down.position, 6f) -> grip = Grip.Body
                    }
                    if (grip != Grip.None) target = chosen
                }
                if (target == null) {
                    target = hit?.takeIf { it.id !in lockedIds }
                    if (target != null) grip = Grip.Body
                }
                val clip = target
                if (clip == null) {
                    // Nothing here: a tap clears the selection.
                    var tapped = true
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) tapped = false
                        if (!change.pressed) break
                    }
                    if (tapped) select(null)
                    return@awaitEachGesture
                }
                down.consume()
                if (clip.id != currentSelected) select(clip.id)

                val start = live?.takeIf { it.first == clip.id }?.second ?: Placement.of(clip)
                var now = start
                val startBox = boxOf(v, clip, start, frame, currentBounds)
                val grabbed = down.position - startBox.anchor
                var travelled = 0f
                var twoFingers = false
                val snapPx = 8.dp.toPx()
                var snapped = Pair(false, false)
                moving = true
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break
                    if (pressed.size > 1) twoFingers = true
                    var scale = now.scale
                    var rotation = now.rotation
                    var centre: Offset
                    if (grip == Grip.Corner && !twoFingers) {
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val from = down.position - startBox.anchor
                        val to = change.position - startBox.anchor
                        scale = (start.scale * to.getDistance() / max(1f, from.getDistance())).coerceIn(0.05, 8.0)
                        rotation = start.rotation + (atan2(to.y, to.x) - atan2(from.y, from.x)) * 180.0 / PI
                        centre = startBox.anchor
                        travelled = max(travelled, (change.position - down.position).getDistance())
                    } else if (pressed.size > 1) {
                        scale = (now.scale * event.calculateZoom()).coerceIn(0.05, 8.0)
                        rotation = now.rotation + event.calculateRotation()
                        val pan = event.calculatePan()
                        centre = boxOf(v, clip, now, frame, currentBounds).anchor + pan
                        travelled += pan.getDistance() + 20f
                    } else {
                        val change = event.changes.firstOrNull { it.id == down.id } ?: pressed.first()
                        centre = change.position - grabbed
                        travelled = max(travelled, (change.position - down.position).getDistance())
                    }
                    // Snap the centre to the frame's middle lines, and square turns.
                    val snapX = abs(centre.x - frame.width / 2) < snapPx
                    val snapY = abs(centre.y - frame.height / 2) < snapPx
                    if (snapX) centre = Offset(frame.width / 2, centre.y)
                    if (snapY) centre = Offset(centre.x, frame.height / 2)
                    val square = (rotation / 90.0).roundToInt() * 90.0
                    if (abs(rotation - square) < 4.0 && (grip == Grip.Corner || twoFingers)) rotation = square
                    if ((snapX && !snapped.first) || (snapY && !snapped.second)) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    snapped = Pair(snapX, snapY)
                    now = Placement(
                        scale,
                        ((centre.x - frame.width / 2) / frame.width).toDouble(),
                        ((centre.y - frame.height / 2) / frame.height).toDouble(),
                        rotation,
                    )
                    if (travelled > viewConfiguration.touchSlop) {
                        live = clip.id to now
                        guides = snapped
                    }
                    event.changes.forEach { it.consume() }
                }
                moving = false
                guides = Pair(false, false)
                if (travelled > viewConfiguration.touchSlop) {
                    live = clip.id to now
                    commit(clip.id, now)
                } else {
                    // A tap; two on one title edit its words.
                    val time = down.uptimeMillis
                    if (clip.kind == ClipKind.Text && lastTap.first == clip.id && time - lastTap.second < viewConfiguration.doubleTapTimeoutMillis + 100) {
                        editText(clip.id)
                        lastTap = Pair("", 0L)
                    } else {
                        lastTap = Pair(clip.id, time)
                    }
                }
            }
        },
    ) {
        val frame = size
        val stroke = 1.5.dp.toPx()
        if (moving) {
            // The safe area, and the centre guides when snapped.
            val insetX = frame.width * 0.06f
            val insetY = frame.height * 0.08f
            drawRect(
                Color.White.copy(alpha = 0.35f),
                Offset(insetX, insetY),
                Size(frame.width - insetX * 2, frame.height - insetY * 2),
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
            )
            if (guides.first) drawLine(ConcatColors.accent, Offset(frame.width / 2, 0f), Offset(frame.width / 2, frame.height), 1.5.dp.toPx())
            if (guides.second) drawLine(ConcatColors.accent, Offset(0f, frame.height / 2), Offset(frame.width, frame.height / 2), 1.5.dp.toPx())
        }
        if (cropMode) {
            val rect = cropRect ?: Rect(0f, 0f, frame.width, frame.height)
            val shade = Color.Black.copy(alpha = 0.55f)
            drawRect(shade, Offset(0f, 0f), Size(frame.width, rect.top))
            drawRect(shade, Offset(0f, rect.bottom), Size(frame.width, frame.height - rect.bottom))
            drawRect(shade, Offset(0f, rect.top), Size(rect.left, rect.height))
            drawRect(shade, Offset(rect.right, rect.top), Size(frame.width - rect.right, rect.height))
            // Thirds, a guide for framing.
            val thin = Color.White.copy(alpha = 0.35f)
            for (i in 1..2) {
                val gx = rect.left + rect.width * i / 3
                val gy = rect.top + rect.height * i / 3
                drawLine(thin, Offset(gx, rect.top), Offset(gx, rect.bottom), 1.dp.toPx())
                drawLine(thin, Offset(rect.left, gy), Offset(rect.right, gy), 1.dp.toPx())
            }
            drawRect(Color.White, rect.topLeft, rect.size, style = Stroke(2.dp.toPx()))
            val bar = 18.dp.toPx()
            for ((cx, cy) in listOf(rect.topLeft, Offset(rect.right, rect.top), rect.bottomRight, Offset(rect.left, rect.bottom))) {
                drawRect(ConcatColors.accent, Offset(cx - bar / 2, cy - bar / 2), Size(bar, bar))
            }
            return@Canvas
        }
        val clip = view.clip(selected)?.takeIf { it.placeable && position >= it.start && position < it.end } ?: return@Canvas
        val placement = live?.takeIf { it.first == clip.id }?.second ?: Placement.of(clip)
        val box = boxOf(view, clip, placement, frame, bounds)
        val alpha = appear.value
        val outline = Path().apply {
            val c = box.corners
            moveTo(c[0].x, c[0].y)
            for (i in 1..3) lineTo(c[i].x, c[i].y)
            close()
        }
        drawPath(outline, Color.Black.copy(alpha = 0.35f * alpha), style = Stroke(stroke + 2.dp.toPx()))
        drawPath(outline, Color.White.copy(alpha = alpha), style = Stroke(stroke))
        val corners = box.corners
        for ((i, corner) in corners.withIndex()) {
            if (i == 2) continue
            drawCircle(Color.Black.copy(alpha = 0.3f * alpha), 7.dp.toPx(), corner)
            drawCircle(Color.White.copy(alpha = alpha), 6.dp.toPx(), corner)
        }
        if (clip.id in lockedIds) {
            // A watermark: its place is a menu's, so only its outline shows.
            return@Canvas
        }
        // The bottom-right handle scales and turns: lime, with the turn mark.
        val handle = corners[2]
        val r = 12.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.3f * alpha), r + 1.dp.toPx(), handle)
        drawCircle(ConcatColors.accent.copy(alpha = alpha), r, handle)
        val g = 14.dp.toPx()
        translate(handle.x - g / 2, handle.y - g / 2) {
            rotate(box.degrees, Offset(g / 2, g / 2)) {
                with(rotateGlyph) { draw(Size(g, g), alpha = alpha, colorFilter = ColorFilter.tint(ConcatColors.onAccent)) }
            }
        }
    }
}
