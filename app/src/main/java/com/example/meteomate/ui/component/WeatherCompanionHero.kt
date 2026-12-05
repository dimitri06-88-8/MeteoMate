package com.example.meteomate.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.meteomate.ui.theme.LocalNeoDark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meteomate.R
import com.example.meteomate.data.TemperatureUnit
import com.example.meteomate.util.TemperatureFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WeatherCompanionHero(
    temperature: Double,
    feelsLike: Double,
    weatherCode: Int,
    weatherDescription: String,
    locationName: String,
    humidity: Int,
    windSpeed: Double,
    precipitationProbability: Double,
    isDay: Boolean,
    temperatureUnit: TemperatureUnit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHint by remember(
        locationName, weatherCode, temperature, feelsLike, humidity, windSpeed, precipitationProbability
    ) { mutableStateOf<String?>(null) }
    val ink = MaterialTheme.colorScheme.onSurface
    val dark = LocalNeoDark.current
    val shadow = if (dark) Color(0xFF0C111A) else Color(0xFFB7B9C9)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        val compactCharacter = maxWidth < 340.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        Column(
            modifier = Modifier.fillMaxWidth()
                .shadow(5.dp, RoundedCornerShape(28.dp),
                    ambientColor = shadow, spotColor = shadow)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(companionGradient(weatherCode, dark)))
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    locationName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                if (compactCharacter) WeatherCharacterIcon(weatherCode, isDay, Modifier.size(36.dp))
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        if (isFavorite) stringResource(R.string.remove_favorite) else stringResource(R.string.add_to_favorites),
                        tint = if (isFavorite) (if (dark) Color(0xFFFFA9CB) else Color(0xFF9C456B)) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        TemperatureFormatter.format(temperature, temperatureUnit),
                        color = ink, fontSize = 54.sp, lineHeight = 60.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-2).sp
                    )
                    Text(
                        "Ощущается как ${TemperatureFormatter.format(feelsLike, temperatureUnit)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!compactCharacter) WeatherCharacterIcon(weatherCode, isDay, Modifier.size(88.dp))
            }
            Text(
                weatherDescription.replaceFirstChar { it.uppercase() },
                color = ink, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                precipitationSummary(weatherCode, precipitationProbability),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HintChip("Когда гулять?", selectedHint == walkingAdvice(weatherCode, precipitationProbability, windSpeed)) {
                    selectedHint = walkingAdvice(weatherCode, precipitationProbability, windSpeed)
                }
                HintChip("Нужен зонт?", selectedHint == umbrellaAdvice(weatherCode, precipitationProbability)) {
                    selectedHint = umbrellaAdvice(weatherCode, precipitationProbability)
                }
                HintChip("Совет на день", selectedHint == comfortAdvice(feelsLike, humidity, windSpeed)) {
                    selectedHint = comfortAdvice(feelsLike, humidity, windSpeed)
                }
            }
            selectedHint?.let { hint ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = .92f))
                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(hint, color = ink, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = { selectedHint = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть совет", tint = ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun HintChip(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .83f),
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    )
}

@Composable
fun WeatherCharacterIcon(weatherCode: Int, isDay: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when {
            weatherCode == 800 && isDay -> drawSunCharacter()
            weatherCode == 800 -> drawMoonCharacter()
            weatherCode in 200..232 -> drawCloudCharacter(CloudDecoration.THUNDER)
            weatherCode in 300..531 -> drawCloudCharacter(CloudDecoration.RAIN)
            weatherCode in 600..622 -> drawCloudCharacter(CloudDecoration.SNOW)
            weatherCode in 700..799 -> drawFogCharacter()
            else -> drawCloudCharacter(CloudDecoration.NONE)
        }
    }
}

private enum class CloudDecoration { NONE, RAIN, SNOW, THUNDER }

private fun DrawScope.drawSunCharacter() {
    val c = Offset(size.width * .54f, size.height * .49f)
    val radius = size.minDimension * .29f
    repeat(10) { index ->
        val angle = index * (2.0 * PI / 10.0)
        val start = radius * 1.25f
        val end = radius * 1.55f
        drawLine(
            Color(0xFFFFE38A),
            Offset(c.x + cos(angle).toFloat() * start, c.y + sin(angle).toFloat() * start),
            Offset(c.x + cos(angle).toFloat() * end, c.y + sin(angle).toFloat() * end),
            size.minDimension * .055f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(Color(0xFFFFD45A).copy(alpha = .22f), radius * 1.28f, c)
    drawCircle(Color(0xFFFFD45A), radius, c)
    drawFriendlyFace(c, radius, FaceMood.HAPPY)
}

private fun DrawScope.drawMoonCharacter() {
    val c = Offset(size.width * .50f, size.height * .48f)
    val radius = size.minDimension * .34f
    drawCircle(Color(0xFFFFE9A9).copy(alpha = .20f), radius * 1.25f, c)
    drawCircle(Color(0xFFFFE9A9), radius, c)
    drawCircle(Color(0xFF31529A), radius * .84f, Offset(c.x + radius * .46f, c.y - radius * .18f))
    val faceCenter = Offset(c.x - radius * .18f, c.y + radius * .08f)
    drawFriendlyFace(faceCenter, radius * .72f, FaceMood.SLEEPY)
    drawCircle(Color.White.copy(alpha = .9f), radius * .055f, Offset(size.width * .80f, size.height * .20f))
    drawCircle(Color.White.copy(alpha = .65f), radius * .035f, Offset(size.width * .72f, size.height * .08f))
}

private fun DrawScope.drawCloudCharacter(decoration: CloudDecoration) {
    val cloud = when (decoration) {
        CloudDecoration.THUNDER -> Color(0xFFB6AAE8)
        CloudDecoration.RAIN -> Color(0xFF8FD9F2)
        CloudDecoration.SNOW -> Color(0xFFE7F6FF)
        CloudDecoration.NONE -> Color(0xFFBFE5E8)
    }
    val c = Offset(size.width * .52f, size.height * .48f)
    drawCircle(cloud.copy(alpha = .18f), size.minDimension * .47f, c)
    drawRoundRect(cloud, Offset(size.width * .18f, size.height * .42f),
        Size(size.width * .68f, size.height * .34f), CornerRadius(size.minDimension * .17f))
    drawCircle(cloud, size.minDimension * .22f, Offset(size.width * .39f, size.height * .40f))
    drawCircle(cloud, size.minDimension * .27f, Offset(size.width * .59f, size.height * .35f))
    drawCircle(cloud, size.minDimension * .18f, Offset(size.width * .76f, size.height * .48f))
    val faceMood = when (decoration) {
        CloudDecoration.RAIN -> FaceMood.WORRIED
        CloudDecoration.SNOW -> FaceMood.SURPRISED
        CloudDecoration.THUNDER -> FaceMood.DETERMINED
        CloudDecoration.NONE -> FaceMood.CALM
    }
    drawFriendlyFace(Offset(size.width * .53f, size.height * .53f), size.minDimension * .25f, faceMood)

    when (decoration) {
        CloudDecoration.RAIN -> listOf(.32f, .52f, .72f).forEach { x ->
            drawLine(Color(0xFF62CFFF), Offset(size.width * x, size.height * .79f),
                Offset(size.width * (x - .035f), size.height * .91f), size.minDimension * .035f, cap = StrokeCap.Round)
        }
        CloudDecoration.SNOW -> listOf(.32f, .52f, .72f).forEach { x ->
            drawCircle(Color.White, size.minDimension * .04f, Offset(size.width * x, size.height * .86f))
        }
        CloudDecoration.THUNDER -> {
            val bolt = Path().apply {
                moveTo(size.width * .54f, size.height * .74f)
                lineTo(size.width * .43f, size.height * .88f)
                lineTo(size.width * .53f, size.height * .87f)
                lineTo(size.width * .47f, size.height * .99f)
                lineTo(size.width * .66f, size.height * .80f)
                lineTo(size.width * .56f, size.height * .81f)
                close()
            }
            drawPath(bolt, Color(0xFFFFD84D))
        }
        CloudDecoration.NONE -> Unit
    }
}

private fun DrawScope.drawFogCharacter() {
    val c = Offset(size.width * .5f, size.height * .45f)
    drawCircle(Color(0xFFB9CEDD).copy(alpha = .18f), size.minDimension * .45f, c)
    val fog = Color(0xFFC9DCE8)
    drawRoundRect(fog, Offset(size.width * .18f, size.height * .27f), Size(size.width * .64f, size.height * .18f), CornerRadius(40f))
    drawRoundRect(fog.copy(alpha = .92f), Offset(size.width * .10f, size.height * .49f), Size(size.width * .76f, size.height * .18f), CornerRadius(40f))
    drawRoundRect(fog.copy(alpha = .75f), Offset(size.width * .25f, size.height * .71f), Size(size.width * .62f, size.height * .15f), CornerRadius(40f))
    drawFriendlyFace(Offset(size.width * .50f, size.height * .53f), size.minDimension * .23f, FaceMood.SLEEPY)
}

private enum class FaceMood { HAPPY, CALM, WORRIED, SURPRISED, DETERMINED, SLEEPY }

private fun DrawScope.drawFriendlyFace(center: Offset, scale: Float, mood: FaceMood) {
    val ink = Color(0xFF625866)
    val stroke = 2.dp.toPx()
    val eyeY = center.y - scale * .14f
    listOf(center.x - scale * .25f, center.x + scale * .25f).forEach { eyeX ->
        if (mood == FaceMood.SLEEPY) {
            drawArc(ink, 5f, 170f, false, Offset(eyeX - scale * .09f, eyeY),
                Size(scale * .18f, scale * .09f), style = Stroke(stroke, cap = StrokeCap.Round))
        } else {
            drawLine(ink, Offset(eyeX, eyeY), Offset(eyeX, eyeY + scale * .10f), stroke, StrokeCap.Round)
        }
    }
    // Understated blush and fine linework: a weather character, not a pastry.
    drawCircle(Color(0xFFD97C9B).copy(alpha = .24f), scale * .105f, Offset(center.x - scale * .42f, center.y + scale * .18f))
    drawCircle(Color(0xFFD97C9B).copy(alpha = .24f), scale * .105f, Offset(center.x + scale * .42f, center.y + scale * .18f))
    when (mood) {
        FaceMood.SURPRISED -> drawCircle(ink, scale * .11f,
            Offset(center.x, center.y + scale * .27f), style = Stroke(stroke))
        FaceMood.CALM -> drawLine(ink, Offset(center.x - scale * .12f, center.y + scale * .24f),
            Offset(center.x + scale * .12f, center.y + scale * .24f), stroke, StrokeCap.Round)
        FaceMood.DETERMINED -> {
            drawLine(ink, Offset(center.x - scale * .17f, center.y + scale * .24f),
                Offset(center.x + scale * .17f, center.y + scale * .24f), stroke, StrokeCap.Round)
            drawLine(ink, Offset(center.x - scale * .35f, eyeY - scale * .12f),
                Offset(center.x - scale * .18f, eyeY - scale * .05f), stroke, StrokeCap.Round)
            drawLine(ink, Offset(center.x + scale * .35f, eyeY - scale * .12f),
                Offset(center.x + scale * .18f, eyeY - scale * .05f), stroke, StrokeCap.Round)
        }
        FaceMood.WORRIED -> drawArc(ink, 202f, 136f, false,
            Offset(center.x - scale * .19f, center.y + scale * .19f),
            Size(scale * .38f, scale * .20f), style = Stroke(stroke, cap = StrokeCap.Round))
        FaceMood.HAPPY, FaceMood.SLEEPY -> drawArc(ink, 18f, 144f, false,
            Offset(center.x - scale * .23f, center.y + scale * .02f),
            Size(scale * .46f, scale * .34f), style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

private fun companionGradient(code: Int, dark: Boolean): List<Color> = if (dark) when (code) {
    in 200..232 -> listOf(Color(0xFF39354D), Color(0xFF2C3043), Color(0xFF232A39))
    in 500..531 -> listOf(Color(0xFF304652), Color(0xFF293C4A), Color(0xFF222E3E))
    in 600..622 -> listOf(Color(0xFF405066), Color(0xFF354255), Color(0xFF293445))
    800 -> listOf(Color(0xFF484052), Color(0xFF393646), Color(0xFF2B3040))
    else -> listOf(Color(0xFF354849), Color(0xFF2D3C43), Color(0xFF273341))
} else when (code) {
    in 200..232 -> listOf(Color(0xFFE8E6F2), Color(0xFFDADAF0), Color(0xFFD0D4E7))
    in 500..531 -> listOf(Color(0xFFE6F1F2), Color(0xFFDDECF0), Color(0xFFD0E2E9))
    in 600..622 -> listOf(Color(0xFFF6F7FB), Color(0xFFE9EDF6), Color(0xFFDCE4F3))
    800 -> listOf(Color(0xFFF8EADC), Color(0xFFF4E2D2), Color(0xFFEBD9CB))
    else -> listOf(Color(0xFFEAF1E9), Color(0xFFE1EBE3), Color(0xFFD7E3DD))
}

private fun precipitationSummary(code: Int, probability: Double) = when {
    code in 200..232 -> "Возможна гроза — следите за предупреждениями"
    code in 500..531 || probability >= 70 -> "Осадки весьма вероятны"
    code in 600..622 -> "Ожидается снег"
    probability >= 35 -> "Осадки возможны"
    else -> "Существенных осадков не ожидается"
}

private fun walkingAdvice(code: Int, probability: Double, windSpeed: Double) = when {
    code in 200..232 -> "Прогулку лучше перенести до окончания грозы."
    probability >= 70 -> "Выберите короткий маршрут рядом с укрытиями."
    windSpeed >= 12 -> "Сильный ветер: избегайте деревьев и шатких конструкций."
    else -> "Ближайшие часы подходят для прогулки."
}

private fun umbrellaAdvice(code: Int, probability: Double) =
    if (code in 200..531 || probability >= 45) "Да, зонт сегодня лучше взять."
    else "Скорее всего, зонт можно оставить дома."

private fun comfortAdvice(feelsLike: Double, humidity: Int, windSpeed: Double) = when {
    feelsLike <= 0 -> "Тёплая куртка и перчатки будут кстати."
    feelsLike <= 12 -> "Лучше добавить лёгкую куртку или ветровку."
    feelsLike >= 27 && humidity >= 65 -> "Будет душно: выбирайте лёгкую одежду и берите воду."
    windSpeed >= 9 -> "Одежда с защитой от ветра сделает день комфортнее."
    else -> "Условия комфортные — подойдёт обычная одежда по сезону."
}
