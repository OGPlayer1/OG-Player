package com.teja.ogplayer.ui.screens.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween

private class Seg(
    val x0: Float, val y0: Float, val x1: Float, val y1: Float,
    val w: Float, val c: Color, val front: Boolean
)

@Composable
fun KatanaSnakeBar(
    progress: Float,
    enabled: Boolean,
    playing: Boolean,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    val finish = rememberUpdatedState(onSeekFinished)
    val shown = if (dragging) dragValue else progress

    val flick by rememberInfiniteTransition(label = "tongue").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "tongue_t"
    )

    fun fraction(x: Float, w: Float): Float {
        val start = w * 0.22f
        return ((x - start) / (w - 2f - start)).coerceIn(0f, 1f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .pointerInput(enabled) {
                detectTapGestures { o ->
                    if (enabled) finish.value(fraction(o.x, size.width.toFloat()))
                }
            }
            .pointerInput(enabled) {
                detectHorizontalDragGestures(
                    onDragStart = { o ->
                        if (enabled) {
                            dragging = true
                            dragValue = fraction(o.x, size.width.toFloat())
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        if (enabled) {
                            dragValue = fraction(change.position.x, size.width.toFloat())
                            change.consume()
                        }
                    },
                    onDragEnd = {
                        if (dragging) finish.value(dragValue)
                        dragging = false
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        val w = size.width
        val cy = size.height / 2f
        val bs = w * 0.22f
        val be = w - 2.dp.toPx()
        val bl = be - bs
        val headX = bs + bl * shown

        // ───── Snake geometry ─────
        val amp = 8.5.dp.toPx()
        val wave = 24.dp.toPx()
        val step = 2.dp.toPx()
        val twoPi = 2f * PI.toFloat()

        val segs = ArrayList<Seg>()
        var x = bs
        var y = cy

        while (x < headX - 0.01f) {
            val nx = min(x + step, headX)
            val ny = cy + amp * sin((nx - bs) / wave * twoPi)
            val mid = ((x + nx) / 2f - bs) / wave * twoPi
            val dist = nx - bs
            val wd = 3.3.dp.toPx() + 5.3.dp.toPx() * min(1f, dist / 80.dp.toPx())
            val band = (dist / 6.dp.toPx()).toInt() % 2 == 0

            segs.add(
                Seg(
                    x, y, nx, ny, wd,
                    if (band) Color(0xFFD40000) else Color(0xFF8A0000),
                    cos(mid) > 0f
                )
            )
            x = nx
            y = ny
        }

        // 1) Snake back (blade backside)
        segs.filter { !it.front }.forEach {
            drawLine(
                lerp(it.c, Color.Black, 0.5f),
                Offset(it.x0, it.y0), Offset(it.x1, it.y1),
                it.w, StrokeCap.Round
            )
        }

        // 2) Handle (tsuka)
        val hLeft = 7.dp.toPx()
        val hRight = w * 0.195f
        val hh = 12.dp.toPx()

        drawRoundRect(
            Color(0xFF17181C),
            Offset(hLeft, cy - hh / 2f), Size(hRight - hLeft, hh),
            CornerRadius(4.dp.toPx())
        )

        var dx = hLeft + 4.dp.toPx()
        val dStep = 9.dp.toPx()
        while (dx + dStep < hRight) {
            val a = Offset(dx, cy)
            val top = Offset(dx + dStep / 2f, cy - 5.dp.toPx())
            val bottom = Offset(dx + dStep / 2f, cy + 5.dp.toPx())
            val next = Offset(dx + dStep, cy)
            val ito = Color(0xFF5A1414)
            drawLine(ito, a, top, 1.6.dp.toPx())
            drawLine(ito, top, next, 1.6.dp.toPx())
            drawLine(ito, a, bottom, 1.6.dp.toPx())
            drawLine(ito, bottom, next, 1.6.dp.toPx())
            dx += dStep
        }

        // (gold ornament)
        drawOval(
            Color(0xFFC9A24A),
            Offset((hLeft + hRight) / 2f - 4.dp.toPx(), cy - 3.dp.toPx()),
            Size(8.dp.toPx(), 6.dp.toPx())
        )

        // (pommel)
        drawRoundRect(
            Color(0xFFB8913C),
            Offset(0f, cy - 8.dp.toPx()), Size(8.dp.toPx(), 16.dp.toPx()),
            CornerRadius(3.dp.toPx())
        )

        // tsuba (guard)
        val tsubaX = w * 0.2f
        drawOval(
            Color(0xFF5E4A1E),
            Offset(tsubaX - 1.dp.toPx(), cy - 15.dp.toPx()),
            Size(9.dp.toPx(), 30.dp.toPx())
        )
        drawOval(
            Color(0xFFB8913C),
            Offset(tsubaX, cy - 14.dp.toPx()),
            Size(7.dp.toPx(), 28.dp.toPx())
        )
        drawOval(
            Color(0xFFE2C46E),
            Offset(tsubaX + 1.5.dp.toPx(), cy - 11.dp.toPx()),
            Size(2.dp.toPx(), 22.dp.toPx())
        )

        // habaki (blade collar)
        drawRect(
            Color(0xFFC9A24A),
            Offset(tsubaX + 7.dp.toPx(), cy - 5.dp.toPx()),
            Size(bs - tsubaX - 7.dp.toPx(), 10.dp.toPx())
        )

        // 3) Blade
        val bh = 4.dp.toPx()
        val blade = Path().apply {
            moveTo(bs, cy - bh)
            lineTo(be - 18.dp.toPx(), cy - bh)
            lineTo(be, cy + bh * 0.1f)
            lineTo(be - 7.dp.toPx(), cy + bh)
            lineTo(bs, cy + bh)
            close()
        }
        drawPath(
            blade,
            Brush.verticalGradient(
                0f to Color(0xFF9EA4B0),
                0.45f to Color(0xFFD9DDE6),
                0.5f to Color(0xFF8A909C),
                1f to Color(0xFFF4F6FA),
                startY = cy - bh, endY = cy + bh
            )
        )
        // shinogi line
        drawLine(
            Color(0x99FFFFFF), Offset(bs, cy - bh * 0.1f),
            Offset(be - 20.dp.toPx(), cy - bh * 0.1f), 0.8.dp.toPx()
        )
        // hamon (temper line)
        val hamon = Path()
        var hx = bs
        hamon.moveTo(hx, cy + bh * 0.45f)
        while (hx < be - 22.dp.toPx()) {
            hx += 3.dp.toPx()
            hamon.lineTo(hx, cy + bh * 0.45f + 1.2.dp.toPx() * sin((hx - bs) / 9.dp.toPx()))
        }
        drawPath(hamon, Color(0xAAFFFFFF), style = Stroke(0.9.dp.toPx()))
        // edge shine
        drawLine(
            Color.White, Offset(bs, cy + bh), Offset(be - 8.dp.toPx(), cy + bh), 0.8.dp.toPx()
        )

        // 4) Snake front (on-blade)
        segs.filter { it.front }.forEach {
            drawLine(it.c, Offset(it.x0, it.y0), Offset(it.x1, it.y1), it.w, StrokeCap.Round)
            drawLine(
                Color(0x55FFC0C0),
                Offset(it.x0, it.y0 - it.w * 0.22f),
                Offset(it.x1, it.y1 - it.w * 0.22f),
                it.w * 0.25f, StrokeCap.Round
            )
        }

        // 5) Head
        val last = segs.lastOrNull()
        val hx0 = headX
        val hy0 = last?.y1 ?: cy
        val angle = if (last != null) {
            atan2(last.y1 - last.y0, last.x1 - last.x0) * 180f / PI.toFloat()
        } else 0f

        rotate(angle, Offset(hx0, hy0)) {
            val d = 1.dp.toPx()

            val head = Path().apply {
                moveTo(hx0 - 5 * d, hy0 - 4.5f * d)
                cubicTo(hx0 + 1 * d, hy0 - 8.5f * d, hx0 + 10 * d, hy0 - 7 * d, hx0 + 14 * d, hy0 - 2.5f * d)
                cubicTo(hx0 + 16.5f * d, hy0 - 1 * d, hx0 + 16.5f * d, hy0 + 1 * d, hx0 + 14 * d, hy0 + 2.5f * d)
                cubicTo(hx0 + 10 * d, hy0 + 7 * d, hx0 + 1 * d, hy0 + 8.5f * d, hx0 - 5 * d, hy0 + 4.5f * d)
                close()
            }
            drawPath(
                head,
                Brush.horizontalGradient(
                    listOf(Color(0xFFB00000), Color(0xFFFF2A2A)),
                    startX = hx0 - 5 * d, endX = hx0 + 16 * d
                )
            )
            drawPath(head, Color(0xFF4A0000), style = Stroke(1.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))

            // brow ridge
            drawLine(Color(0x66000000), Offset(hx0 + 1 * d, hy0 - 4.6f * d), Offset(hx0 + 9 * d, hy0 - 3 * d), 0.8f * d)
            drawLine(Color(0x66000000), Offset(hx0 + 1 * d, hy0 + 4.6f * d), Offset(hx0 + 9 * d, hy0 + 3 * d), 0.8f * d)

            // eyes + slit pupils
            listOf(-3.6f, 3.6f).forEach { ey ->
                drawCircle(Color(0xFFFFD34D), 1.9f * d, Offset(hx0 + 5.5f * d, hy0 + ey * d))
                drawLine(
                    Color.Black,
                    Offset(hx0 + 5.5f * d, hy0 + ey * d - 1.3f * d),
                    Offset(hx0 + 5.5f * d, hy0 + ey * d + 1.3f * d),
                    0.9f * d
                )
            }
            drawCircle(Color(0xFF3A0000), 0.6f * d, Offset(hx0 + 13.5f * d, hy0 - 1 * d))
            drawCircle(Color(0xFF3A0000), 0.6f * d, Offset(hx0 + 13.5f * d, hy0 + 1 * d))

            // Tongue: in / out flick
            val ext = if (playing) kotlin.math.sin(flick * 2f * PI.toFloat()).coerceAtLeast(0f) else 0.45f
            if (ext > 0.05f) {
                val tx = hx0 + 15.5f * d
                val len = 5.5f * d * ext
                val tongue = Color(0xFFFF5A5A)
                drawLine(tongue, Offset(tx, hy0), Offset(tx + len * 0.6f, hy0), 0.9f * d)
                drawLine(tongue, Offset(tx + len * 0.6f, hy0), Offset(tx + len, hy0 - 1.8f * d * ext), 0.9f * d)
                drawLine(tongue, Offset(tx + len * 0.6f, hy0), Offset(tx + len, hy0 + 1.8f * d * ext), 0.9f * d)
            }
        }
    }
}