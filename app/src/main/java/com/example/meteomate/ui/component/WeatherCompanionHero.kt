package com.example.meteomate.ui.component

import com.meteomate.weathergaze.WeatherGazeState
import com.meteomate.weathergaze.WeatherGazeCharacter
import com.meteomate.weathergaze.WeatherGazeCameraButton
import com.meteomate.weathergaze.rememberWeatherGaze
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.meteomate.R
import com.example.meteomate.data.TemperatureUnit
import com.example.meteomate.util.TemperatureFormatter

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
    modifier: Modifier = Modifier,
    gaze: WeatherGazeState = rememberWeatherGaze()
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
                if (compactCharacter) WeatherGazeCharacter(gaze, weatherCode, isDay, Modifier.size(48.dp))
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
                if (!compactCharacter) WeatherGazeCharacter(gaze, weatherCode, isDay, Modifier.size(108.dp))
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
            WeatherGazeCameraButton(gaze)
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
    com.meteomate.weathergaze.WeatherCharacterIcon(weatherCode, isDay, modifier)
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
