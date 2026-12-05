package com.example.meteomate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.fillMaxWidth
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.height
import com.example.meteomate.ui.screen.observations.WeatherObservationsScreen
import com.example.meteomate.data.WeatherObservationProgress
import com.example.meteomate.data.WeatherObservationKind
import com.example.meteomate.ui.component.WeatherCompanionHero
import com.example.meteomate.data.TemperatureUnit
import com.example.meteomate.ui.component.HourlyForecastRow
import com.example.meteomate.ui.screen.PrecipitationNowcastItem
import com.example.meteomate.ui.theme.MeteoMateTheme
import org.junit.Rule
import org.junit.Test

class WeatherDesignRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dryNowcastShowsCompactSummaryInsteadOfEmptyTimeline() {
        compose.setContent {
            MeteoMateTheme {
                HourlyForecastRow(
                    forecast = emptyList(),
                    precipitationNowcast = listOf(
                        PrecipitationNowcastItem("12:00", precipitation = 0.0),
                        PrecipitationNowcastItem("12:15", precipitation = 0.0)
                    )
                )
            }
        }
        compose.onNodeWithText("Без осадков в ближайшие 2 часа").assertIsDisplayed()
        compose.onNodeWithText("12:00").assertDoesNotExist()
    }

    @Test fun heroLeavesRoomForForecastOnPhone() {
        compose.setContent {
            MeteoMateTheme {
                Box(Modifier.width(360.dp)) {
                    WeatherCompanionHero(
                        temperature = 11.0, feelsLike = 9.0, weatherCode = 804,
                        weatherDescription = "Пасмурно", locationName = "Москва",
                        humidity = 60, windSpeed = 2.0, precipitationProbability = 0.0,
                        isDay = true, temperatureUnit = TemperatureUnit.CELSIUS,
                        isFavorite = false, onToggleFavorite = {},
                        modifier = Modifier.testTag("hero")
                    )
                }
            }
        }
        val heroHeight = compose.onNodeWithTag("hero").fetchSemanticsNode().boundsInRoot.height
        assertTrue("Hero height is ${with(compose.density) { heroHeight.toDp() }}; maximum is 340 dp", heroHeight <= with(compose.density) { 340.dp.toPx() })
        compose.onNodeWithText("11°C").assertIsDisplayed()
        compose.onNodeWithText("Совет на день").assertIsDisplayed()
    }

    @Test fun observationChoicesAreVisibleWithoutHorizontalScrolling() {
        compose.setContent {
            MeteoMateTheme {
                Box(Modifier.width(360.dp).height(740.dp)) {
                    WeatherObservationsScreen(
                        progress = WeatherObservationProgress(), locationName = "Москва",
                        weatherDescription = "Пасмурно", feedback = null, onSubmit = {}
                    )
                }
            }
        }
        WeatherObservationKind.entries.forEach { kind ->
            compose.onNodeWithText("${kind.emoji} ${kind.label}").assertIsDisplayed()
        }
    }

    @Test fun narrowHeroKeepsFahrenheitTemperatureOnOneLineWithLargeText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                MeteoMateTheme {
                    Box(Modifier.width(320.dp)) {
                        WeatherCompanionHero(
                            temperature = 39.0, feelsLike = 38.0, weatherCode = 800,
                            weatherDescription = "Ясно", locationName = "Москва",
                            humidity = 50, windSpeed = 2.0, precipitationProbability = 0.0,
                            isDay = true, temperatureUnit = TemperatureUnit.FAHRENHEIT,
                            isFavorite = false, onToggleFavorite = {}
                        )
                    }
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("102°F").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(1, layouts.single().lineCount)
    }

    @Test fun adviceIsDismissedWhenWeatherChanges() {
        val code = mutableStateOf(804)
        compose.setContent {
            MeteoMateTheme {
                WeatherCompanionHero(
                    temperature = 11.0, feelsLike = 9.0, weatherCode = code.value,
                    weatherDescription = "Погода", locationName = "Москва",
                    humidity = 60, windSpeed = 2.0, precipitationProbability = 0.0,
                    isDay = true, temperatureUnit = TemperatureUnit.CELSIUS,
                    isFavorite = false, onToggleFavorite = {}
                )
            }
        }
        compose.onNodeWithText("Нужен зонт?").performClick()
        compose.onNodeWithText("Скорее всего, зонт можно оставить дома.").assertIsDisplayed()
        compose.runOnIdle { code.value = 200 }
        compose.onNodeWithText("Скорее всего, зонт можно оставить дома.").assertDoesNotExist()
    }

    @Test fun wetNowcastKeepsTimeline() {
        compose.setContent {
            MeteoMateTheme {
                Box(Modifier.width(360.dp)) {
                    HourlyForecastRow(
                        forecast = emptyList(),
                        precipitationNowcast = listOf(
                            PrecipitationNowcastItem("12:00", precipitation = 0.0),
                            PrecipitationNowcastItem("12:15", precipitation = 0.8)
                        )
                    )
                }
            }
        }
        compose.onNodeWithText("12:00").assertIsDisplayed()
        compose.onNodeWithText("12:15").assertIsDisplayed()
    }
}
