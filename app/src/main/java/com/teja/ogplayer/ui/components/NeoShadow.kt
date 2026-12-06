package com.teja.ogplayer.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush

// All cards with the same dimensions and colors share a single shadow bitmap.
private val shadowCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

fun Modifier.neoShadow(
    dark: Color,
    light: Color,
    offset: Dp = 5.dp,
    blur: Dp = 15.dp,
    radius: Dp = 20.dp,
    circular: Boolean = false
): Modifier = drawWithCache {
    val off = offset.toPx()
    val blurPx = blur.toPx()
    val r = if (circular) minOf(size.width, size.height) / 2f else radius.toPx()
    val pad = (blurPx * 2 + off).toInt()
    val w = size.width.toInt().coerceAtLeast(1)
    val h = size.height.toInt().coerceAtLeast(1)

    val key = "$w|$h|${dark.toArgb()}|${light.toArgb()}|$off|$blurPx|$r"

    val bitmap = synchronized(shadowCache) { shadowCache.get(key) }
        ?: run {
            val created = Bitmap.createBitmap(
                w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(created)

            fun paint(c: Color) = Paint().apply {
                isAntiAlias = true
                color = c.toArgb()
                maskFilter = BlurMaskFilter(
                    blurPx.coerceAtLeast(0.1f), BlurMaskFilter.Blur.NORMAL
                )
            }

            val p = pad.toFloat()
            canvas.drawRoundRect(p + off, p + off, p + w + off, p + h + off, r, r, paint(dark))
            canvas.drawRoundRect(p - off, p - off, p + w - off, p + h - off, r, r, paint(light))

            synchronized(shadowCache) { shadowCache.put(key, created) }
            created
        }

    val image = bitmap.asImageBitmap()
    val p = pad.toFloat()

    onDrawBehind {
        drawImage(image, topLeft = Offset(-p, -p))
    }
}



// Inset (recessed) field: dark fill + inner shadow top/left + thin border.
fun Modifier.neoInset(radius: Dp = 15.dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(com.teja.ogplayer.ui.theme.OGColors.inset)
    .drawBehind {
        val topH = 5.dp.toPx()
        val leftW = 4.dp.toPx()

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x66101216), Color.Transparent),
                startY = 0f,
                endY = topH
            ),
            size = Size(size.width, topH)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0x4D101216), Color.Transparent),
                startX = 0f,
                endX = leftW
            ),
            size = Size(leftW, size.height)
        )
    }
    .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(radius))