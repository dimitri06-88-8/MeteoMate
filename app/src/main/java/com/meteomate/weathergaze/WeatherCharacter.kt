package com.meteomate.weathergaze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Vector weather mascots. All coordinates use a 160 x 160 logical viewport. */
@Composable
fun WeatherCharacterIcon(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    gaze: (() -> Offset)? = null
) {
    val animation = rememberInfiniteTransition(label = "Weather mascot")
    val phase = animation.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "Weather mascot phase"
    )
    Canvas(modifier) {
        val unit = size.minDimension / 160f
        if (unit <= 0f) return@Canvas
        val direction = gaze?.invoke()?.let { v ->
            if (v.x.isFinite() && v.y.isFinite()) v / maxOf(1f, v.getDistance()) else Offset.Zero
        } ?: Offset.Zero
        val t = phase.value
        val bob = sin(t * 2.0 * PI).toFloat() * 1.7f
        withTransform({
            translate((size.width - 160f * unit) / 2f, (size.height - 160f * unit) / 2f)
            scale(unit, unit, pivot = Offset.Zero)
            translate(0f, bob)
        }) {
            when {
                weatherCode == 800 && isDay -> sun(direction)
                weatherCode == 800 -> moon(direction, t)
                weatherCode in 200..232 -> cloud(CloudKind.THUNDER, direction, t)
                weatherCode in 300..531 -> cloud(CloudKind.RAIN, direction, t)
                weatherCode in 600..622 -> cloud(CloudKind.SNOW, direction, t)
                weatherCode in 700..799 -> fog(direction)
                else -> cloud(CloudKind.CLEAR, direction, t)
            }
        }
    }
}

private data class Palette(val light: Color, val mid: Color, val dark: Color, val glow: Color)
private enum class CloudKind { CLEAR, RAIN, SNOW, THUNDER }
private val sunPalette = Palette(Color(0xFFFFF1AD), Color(0xFFFFD967), Color(0xFFBD8F2B), Color(0xFFFFC64D))
private val moonPalette = Palette(Color(0xFFFFF8D0), Color(0xFFF9E5A0), Color(0xFF8C8495), Color(0xFFFFE6A0))
private val rainPalette = Palette(Color(0xFFD8F6FF), Color(0xFF9EDCF3), Color(0xFF4A91B0), Color(0xFF62C9FA))
private val clearPalette = Palette(Color(0xFFF0FFF9), Color(0xFFBDE4E5), Color(0xFF72969D), Color(0xFFB3E8DE))
private val snowPalette = Palette(Color(0xFFFAFFFF), Color(0xFFDDEDF8), Color(0xFF7D9DBB), Color(0xFFCAE8FF))
private val thunderPalette = Palette(Color(0xFFF2E5FF), Color(0xFFC1A7ED), Color(0xFF8064AD), Color(0xFFB595FF))
private val fogPalette = Palette(Color(0xFFF8FFFF), Color(0xFFD4E3ED), Color(0xFF8293A4), Color(0xFFCDDDEB))

private fun DrawScope.halo(center: Offset, radius: Float, color: Color, strength: Float = .36f) {
    drawCircle(
        Brush.radialGradient(0f to color.copy(alpha = strength),
            .48f to color.copy(alpha = strength * .7f),
            .78f to color.copy(alpha = strength * .22f),
            1f to color.copy(alpha = 0f), center = center, radius = radius),
        radius, center
    )
}

private fun bodyBrush(p: Palette, start: Offset, end: Offset): Brush =
    Brush.linearGradient(0f to p.light, .48f to p.mid, 1f to p.dark, start = start, end = end)

private fun DrawScope.sun(gaze: Offset) {
    val c = Offset(80f, 80f)
    halo(c, 78f, sunPalette.glow, .40f)
    repeat(10) { i ->
        val a = (i * 2.0 * PI / 10.0) - PI / 2.0 + .09
        val v = Offset(cos(a).toFloat(), sin(a).toFloat())
        val from = c + v * 52f
        val to = c + v * 64f
        drawLine(sunPalette.glow.copy(alpha = .14f), from, to, 10f, StrokeCap.Round)
        drawLine(Brush.linearGradient(listOf(Color(0xFFFFF0A3), Color(0xFFFFD36A)), from, to),
            from, to, 5.6f, StrokeCap.Round)
    }
    drawCircle(bodyBrush(sunPalette, Offset(48f, 37f), Offset(116f, 125f)), 45f, c)
    face(Offset(80f, 84f), gaze)
}

private fun DrawScope.moon(gaze: Offset, t: Float) {
    halo(Offset(76f, 80f), 76f, moonPalette.glow, .32f)
    // Transparent crescent.
    val crescent = Path().apply {
        moveTo(108f, 36f)
        cubicTo(85f, 22f, 50f, 30f, 35f, 54f)
        cubicTo(17f, 80f, 27f, 110f, 49f, 124f)
        cubicTo(71f, 139f, 101f, 133f, 121f, 113f)
        cubicTo(98f, 111f, 86f, 102f, 86f, 83f)
        cubicTo(86f, 67f, 97f, 49f, 108f, 36f)
        close()
    }
    drawPath(crescent, bodyBrush(moonPalette, Offset(41f, 35f), Offset(107f, 134f)))
    val twinkle = .82f + .18f * sin(t * 2.0 * PI).toFloat()
    star(Offset(121f, 48f), 3.4f, twinkle)
    star(Offset(133f, 75f), 1.7f, (1f - (twinkle - .82f)).coerceIn(0f, 1f))
    face(Offset(59f, 94f), gaze)
}

private fun DrawScope.star(at: Offset, r: Float, alpha: Float) {
    halo(at, r * 3f, moonPalette.glow, .22f * alpha)
    drawCircle(Color(0xFFFFF6C8).copy(alpha = alpha), r, at)
}

private fun DrawScope.cloud(kind: CloudKind, gaze: Offset, t: Float) {
    val p = when (kind) {
        CloudKind.CLEAR -> clearPalette
        CloudKind.RAIN -> rainPalette
        CloudKind.SNOW -> snowPalette
        CloudKind.THUNDER -> thunderPalette
    }
    val silhouette = Path().apply {
        moveTo(42f, 106f)
        cubicTo(26f, 106f, 17f, 96f, 17f, 83f)
        cubicTo(17f, 75f, 20f, 69f, 24f, 64f)
        cubicTo(19f, 49f, 33f, 34f, 53f, 35f)
        cubicTo(63f, 18f, 85f, 13f, 102f, 23f)
        cubicTo(115f, 30f, 121f, 42f, 122f, 50f)
        cubicTo(136f, 55f, 143f, 67f, 140f, 81f)
        cubicTo(142f, 95f, 133f, 106f, 118f, 106f)
        close()
    }
    val shift = if (kind == CloudKind.CLEAR) 13f else 0f
    halo(Offset(80f, 69f + shift), 77f, p.glow, .39f)
    withTransform({ translate(0f, shift) }) {
        drawPath(silhouette, bodyBrush(p, Offset(32f, 22f), Offset(133f, 116f)))
        face(Offset(80f, 76f), gaze)
    }
    when (kind) {
        CloudKind.RAIN -> rain(t)
        CloudKind.SNOW -> snow(t)
        CloudKind.THUNDER -> lightning(t)
        CloudKind.CLEAR -> Unit
    }
}

private fun DrawScope.rain(t: Float) {
    val columns = floatArrayOf(49f, 66f, 91f, 116f)
    columns.forEachIndexed { i, x ->
        val progress = (t * 3f + i * .29f) % 1f
        val y = 116f + progress * 35f
        val a = minOf(1f, progress * 9f, (1f - progress) * 7f)
        val from = Offset(x - progress * 12f, y)
        val to = from + Offset(-4.2f, 8.5f)
        drawLine(Color(0xFF83DFFF).copy(alpha = .22f * a), from, to, 6f, StrokeCap.Round)
        drawLine(Color(0xFFC9F4FF).copy(alpha = a), from, to, 3f, StrokeCap.Round)
    }
}

private fun DrawScope.snow(t: Float) {
    val columns = floatArrayOf(43f, 63f, 86f, 115f)
    columns.forEachIndexed { i, x ->
        val progress = (t * 2f + i * .29f) % 1f
        val drift = sin((progress * 2.0 + i * .4) * PI).toFloat() * 4f
        val a = minOf(1f, progress * 8f, (1f - progress) * 6f)
        val at = Offset(x + drift, 113f + progress * 41f)
        halo(at, 7f, Color(0xFFDAF4FF), a * .20f)
        drawCircle(Color(0xFFF2FCFF).copy(alpha = a), 2.8f, at)
    }
}

private fun DrawScope.lightning(t: Float) {
    val p = Path().apply {
        moveTo(84f, 101f); lineTo(99f, 101f); lineTo(86f, 121f)
        lineTo(102f, 121f); lineTo(76f, 151f); lineTo(82f, 132f)
        lineTo(65f, 132f); close()
    }
    val pulse = .13f + .07f * sin(t * 2.0 * PI).toFloat()
    halo(Offset(84f, 124f), 30f, Color(0xFFFFD45B), pulse)
    drawPath(p, Brush.linearGradient(listOf(Color(0xFFFFED8C), Color(0xFFFFC62F)),
        Offset(77f, 101f), Offset(92f, 151f)))
}

private fun DrawScope.fog(gaze: Offset) {
    halo(Offset(80f, 80f), 76f, fogPalette.glow, .36f)
    val rows = listOf(Offset(16f, 47f) to 128f, Offset(24f, 74f) to 120f, Offset(35f, 101f) to 109f)
    rows.forEachIndexed { i, (top, width) ->
        val alpha = 1f - .12f * i
        drawRoundRect(bodyBrush(fogPalette, top, top + Offset(width, 31f)),
            topLeft = top, size = Size(width, 21f), cornerRadius = CornerRadius(10.5f), alpha = alpha)
    }
    face(Offset(86f, 80f), gaze)
}

private fun DrawScope.face(center: Offset, gaze: Offset) {
    val ink = Color(0xFF17283D)
    for (dx in listOf(-12.2f, 12.2f)) {
        val eye = center + Offset(dx, 0f)
        val r = 10.1f
        drawCircle(ink.copy(alpha = .20f), r + .9f, eye + Offset(0f, 1.8f))
        drawCircle(Brush.radialGradient(0f to Color.White, .64f to Color(0xFFF9FCFF),
            1f to Color(0xFFC5D4E1), center = eye - Offset(2.4f, 3.5f), radius = 15f), r, eye)
        val pupil = eye + gaze * 3.45f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF31475E), Color(0xFF101D32)),
            center = pupil - Offset(1f, 1.5f), radius = 7f), 5.6f, pupil)
        drawCircle(Color.White, 1.65f, pupil - Offset(1.7f, 2.1f))
        drawCircle(Color.White.copy(alpha = .55f), .65f, pupil + Offset(2.1f, 1.7f))
    }
    val smile = Path().apply {
        moveTo(center.x - 6.1f, center.y + 14f)
        cubicTo(center.x - 4.7f, center.y + 22f,
            center.x + 4.7f, center.y + 22f, center.x + 6.1f, center.y + 14f)
    }
    drawPath(smile, ink, style = Stroke(width = 2.65f, cap = StrokeCap.Round))
}
