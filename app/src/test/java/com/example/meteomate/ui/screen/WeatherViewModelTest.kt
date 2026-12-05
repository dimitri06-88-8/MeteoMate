package com.example.meteomate.ui.screen

import androidx.lifecycle.ViewModelStore
import com.example.meteomate.data.AppSettings
import com.example.meteomate.data.SettingsDataStore
import com.example.meteomate.data.WeatherObservationProgress
import com.example.meteomate.data.WindModel
import com.example.meteomate.data.api.OpenMeteoApi
import com.example.meteomate.data.api.SpaceWeatherApi
import com.example.meteomate.data.api.WeatherApi
import com.example.meteomate.data.local.CachedWeather
import com.example.meteomate.data.local.FavoriteCity
import com.example.meteomate.data.local.WeatherDao
import com.example.meteomate.data.model.*
import com.example.meteomate.data.repository.WeatherRepository
import com.example.meteomate.work.notification.GoldenHourScheduler
import com.google.gson.Gson
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
    private val gson = Gson()
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val appSettings = MutableStateFlow(AppSettings())
    private lateinit var settings: SettingsDataStore
    private lateinit var dao: WeatherDao
    private lateinit var openMeteo: TestOpenMeteoApi
    private lateinit var weatherApi: TestWeatherApi
    private lateinit var viewModel: WeatherViewModel

    @Before
    fun setUp() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        settings = mock(SettingsDataStore::class.java)
        dao = mock(WeatherDao::class.java)
        `when`(settings.settings).thenReturn(appSettings)
        doAnswer {
            appSettings.value = appSettings.value.copy(selectedWindModel = WindModel.ECMWF)
            Unit
        }.`when`(settings).setSelectedWindModel(WindModel.ECMWF)
        `when`(settings.weatherObservationProgress).thenReturn(flowOf(WeatherObservationProgress()))
        `when`(settings.lastCityLat).thenReturn(flowOf(null))
        `when`(settings.lastCityLon).thenReturn(flowOf(null))
        `when`(dao.getFavoriteCities()).thenReturn(listOf(
            FavoriteCity(1, "Первый город", 1.0, 2.0),
            FavoriteCity(2, "Второй город", 3.0, 4.0)
        ))
        `when`(dao.getRecentSearches()).thenReturn(emptyList())
        `when`(dao.isFavorite(anyDouble(), anyDouble())).thenReturn(false)
        openMeteo = TestOpenMeteoApi()
        weatherApi = TestWeatherApi()
        val repository = WeatherRepository(weatherApi, openMeteo, object : SpaceWeatherApi {
            override suspend fun getPlanetaryKpForecast() = emptyList<NoaaPlanetaryKpEntry>()
        })
        viewModel = WeatherViewModel(repository, settings, dao, mock(GoldenHourScheduler::class.java))
        store.put("weather", viewModel)
        runCurrent()
    }

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun dryNowcastDoesNotInheritYesterdayRain() = runTest(dispatcher) {
        val data = gson.fromJson("""{
          "hourly":{"time":["2026-11-13T12:00","2026-11-14T12:00"],"precipitation":[8,0]},
          "minutely_15":{"time":["2026-11-14T12:00","2026-11-14T12:15"],"precipitation":[0,0]}
        }""", OpenMeteoWindResponse::class.java)
        openMeteo.response = data.copy(current = OpenMeteoCurrentWind(temperature = 20.0, windSpeed = 3.0))
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        val items = success().precipitationNowcast
        assertEquals(listOf(0.0, 0.0), items.map { it.precipitation })
    }

    @Test
    fun missingMinutelyAmountUsesMatchingHourInsteadOfHistory() = runTest(dispatcher) {
        val data = gson.fromJson("""{
          "hourly":{"time":["2026-11-13T12:00","2026-11-14T13:00"],"precipitation":[8,4]},
          "minutely_15":{"time":["2026-11-14T12:45"],"precipitation":[null]}
        }""", OpenMeteoWindResponse::class.java)
        openMeteo.response = data.copy(current = OpenMeteoCurrentWind(temperature = 20.0, windSpeed = 3.0))
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        val items = success().precipitationNowcast
        assertEquals(1, items.size)
        assertEquals(1.0, items.single().precipitation, 0.0)
    }

    @Test
    fun freshBackupForecastWinsOverCachedForecast() = runTest(dispatcher) {
        openMeteo.unavailable = true
        val nextHour = LocalDateTime.now(ZoneOffset.UTC).plusHours(1)
        val cached = WeatherState(
            cityId = 1, locationName = "Город", lastUpdated = System.currentTimeMillis() - 3_600_000,
            hourlyForecast = listOf(HourlyForecastItem(
                time = nextHour.toLocalTime().withSecond(0).withNano(0).toString(),
                date = nextHour.toLocalDate().toString(), temperature = -10.0, weatherCode = 800,
                windSpeed = 1.0, windDeg = 0, windGust = null, pressure = 1000
            ))
        )
        `when`(dao.getCachedWeatherByLocation(1.0, 2.0)).thenReturn(
            CachedWeather(1, "Город", 1.0, 2.0, gson.toJson(cached))
        )
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        assertEquals(26.0, success().hourlyForecast.first().temperature, 0.0)
    }

    @Test
    fun failedModelSwitchKeepsPreviousModelAndPreference() = runTest(dispatcher) {
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        val previous = success()
        openMeteo.unavailable = true
        clearInvocations(settings)
        viewModel.selectWindModel(WindModel.ECMWF)
        runCurrent()
        assertEquals(previous.windModel, success().windModel)
        assertEquals(previous.windSpeed, success().windSpeed, 0.0)
        assertTrue(viewModel.windError.value.orEmpty().contains(WindModel.ECMWF.label))
        verify(settings, never()).setSelectedWindModel(WindModel.ECMWF)
    }

    @Test
    fun emptyModelResponseKeepsPreviousModelAndPreference() = runTest(dispatcher) {
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        openMeteo.emptyWind = true
        clearInvocations(settings)
        viewModel.selectWindModel(WindModel.ECMWF)
        runCurrent()
        assertEquals(WindModel.GFS27, success().windModel)
        assertNotNull(viewModel.windError.value)
        verify(settings, never()).setSelectedWindModel(WindModel.ECMWF)
    }

    @Test
    fun initialWeatherIsNotLabeledWithUnavailableSavedModel() = runTest(dispatcher) {
        appSettings.value = appSettings.value.copy(selectedWindModel = WindModel.ECMWF)
        openMeteo.unsupportedModels = setOf(WindModel.ECMWF.apiModelCode)
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        assertEquals(WindModel.AUTO, success().windModel)
        assertNotNull(viewModel.windError.value)
    }

    @Test
    fun successfulSelectionDuringRefreshIsNotRolledBack() = runTest(dispatcher) {
        val cached = WeatherState(cityId = 1, locationName = "Город", windModel = WindModel.GFS27)
        `when`(dao.getCachedWeatherByLocation(1.0, 2.0)).thenReturn(
            CachedWeather(1, "Город", 1.0, 2.0, gson.toJson(cached))
        )
        val gate = CompletableDeferred<Unit>()
        openMeteo.bestMatchGate = gate
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        viewModel.selectWindModel(WindModel.ECMWF)
        runCurrent()
        assertEquals(WindModel.ECMWF, success().windModel)
        openMeteo.unsupportedModels = setOf(WindModel.ECMWF.apiModelCode)
        gate.complete(Unit)
        runCurrent()
        assertEquals(WindModel.ECMWF, success().windModel)
        assertEquals(WindModel.ECMWF, appSettings.value.selectedWindModel)
    }

    @Test
    fun swipeToFavoriteDisablesDeviceLocation() = runTest(dispatcher) {
        viewModel.loadWeather(1.0, 2.0, "Первый город")
        runCurrent()
        assertTrue(viewModel.followDeviceLocation.value)
        viewModel.switchFavoriteCity(1)
        runCurrent()
        assertFalse(viewModel.followDeviceLocation.value)
        assertEquals(3.0 to 4.0, viewModel.currentLocation.value)
    }

    @Test
    fun cachedForecastRetainsItsAgeWhenCurrentWeatherRefreshes() = runTest(dispatcher) {
        openMeteo.unavailable = true
        weatherApi.forecastUnavailable = true
        val savedAt = System.currentTimeMillis() - 3_600_000
        val nextHour = LocalDateTime.now(ZoneOffset.UTC).plusHours(1)
        val cached = WeatherState(
            cityId = 1, locationName = "Город", lastUpdated = savedAt,
            hourlyForecast = listOf(HourlyForecastItem(
                time = nextHour.toLocalTime().withSecond(0).withNano(0).toString(),
                date = nextHour.toLocalDate().toString(), temperature = -10.0, weatherCode = 800,
                windSpeed = 1.0, windDeg = 0, windGust = null, pressure = 1000
            ))
        )
        `when`(dao.getCachedWeatherByLocation(1.0, 2.0)).thenReturn(
            CachedWeather(1, "Город", 1.0, 2.0, gson.toJson(cached))
        )
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        assertFalse(success().isOffline)
        assertTrue(success().isForecastCached)
        assertEquals(savedAt, success().forecastUpdatedAt)
        assertTrue(success().lastUpdated > savedAt)
    }

    @Test
    fun successfulModelSwitchCommitsModelAndPreference() = runTest(dispatcher) {
        viewModel.loadWeather(1.0, 2.0, "Город")
        runCurrent()
        viewModel.selectWindModel(WindModel.ECMWF)
        runCurrent()
        assertEquals(WindModel.ECMWF, success().windModel)
        verify(settings).setSelectedWindModel(WindModel.ECMWF)
    }

    @Test
    fun oldSearchCannotReplaceNewerResults() = runTest(dispatcher) {
        val oldResponse = CompletableDeferred<OpenMeteoGeocodingResponse>()
        openMeteo.search = { query ->
            if (query == "Мос") withContext(NonCancellable) { oldResponse.await() }
            else cities("Москва")
        }
        viewModel.searchCities("Мос")
        advanceTimeBy(500)
        runCurrent()
        viewModel.searchCities("Москва")
        advanceTimeBy(500)
        runCurrent()
        assertEquals("Москва", viewModel.searchResults.value.single().name)
        oldResponse.complete(cities("Мосальск"))
        runCurrent()
        assertEquals("Москва", viewModel.searchResults.value.single().name)
    }

    @Test
    fun clearSearchDiscardsPendingResponse() = runTest(dispatcher) {
        val response = CompletableDeferred<OpenMeteoGeocodingResponse>()
        openMeteo.search = { withContext(NonCancellable) { response.await() } }
        viewModel.searchCities("Москва")
        advanceTimeBy(500)
        runCurrent()
        viewModel.clearSearch()
        response.complete(cities("Москва"))
        runCurrent()
        assertTrue(viewModel.searchResults.value.isEmpty())
    }

    private fun success() = (viewModel.uiState.value as WeatherUiState.Success).state

    private fun cities(name: String) = OpenMeteoGeocodingResponse(listOf(
        OpenMeteoGeocodingResult(name = name, latitude = 1.0, longitude = 2.0)
    ))

    private fun weather() = WeatherResponse(
        Coordinates(2.0, 1.0), listOf(WeatherCondition(800, "Clear", "Ясно", "")),
        MainData(20.0, 20.0, 20.0, 20.0, 1000, 50, null, null), 10000,
        WindData(3.0, 180, 5.0), CloudsData(0), System.currentTimeMillis() / 1000,
        SystemData("RU", 0, 0), 0, 1, "Город", 200
    )

    private inner class TestWeatherApi : WeatherApi {
        var forecastUnavailable = false
        override suspend fun getCurrentWeather(lat: Double, lon: Double, appId: String, units: String, lang: String) = weather()
        override suspend fun getForecast(lat: Double, lon: Double, appId: String, units: String, lang: String): ForecastResponse {
            if (forecastUnavailable) throw IOException("Прогноз недоступен")
            val current = weather()
            val time = LocalDateTime.now(ZoneOffset.UTC).plusHours(1).withMinute(0).withSecond(0).withNano(0)
            return ForecastResponse("200", 0, 1, listOf(ForecastItem(
                time.toEpochSecond(ZoneOffset.UTC), current.main.copy(temp = 26.0), current.weather,
                current.clouds, current.wind, current.visibility, 0.0, time.toString().replace('T', ' ')
            )), ForecastCity(1, "Город", current.coord, "RU", 0, 0, 0))
        }
        override suspend fun searchCities(query: String, limit: Int, appId: String) = emptyList<GeocodingResponse>()
    }

    private inner class TestOpenMeteoApi : OpenMeteoApi {
        var unavailable = false
        var emptyWind = false
        var unsupportedModels = emptySet<String>()
        var bestMatchGate: CompletableDeferred<Unit>? = null
        var response: OpenMeteoWindResponse? = null
        var search: suspend (String) -> OpenMeteoGeocodingResponse = { cities(it) }
        override suspend fun searchCities(query: String, count: Int, language: String, format: String) = search(query)
        override suspend fun getWindForecast(
            lat: Double, lon: Double, current: String, hourly: String, daily: String,
            minutely15: String, forecastMinutely15: Int, forecastHours: Int, pastHours: Int,
            forecastDays: Int, model: String, timezone: String, windSpeedUnit: String
        ): OpenMeteoWindResponse {
            if (unavailable || model in unsupportedModels) throw IOException("Нет данных модели")
            if (model == "best_match") bestMatchGate?.await()
            return response ?: OpenMeteoWindResponse(utcOffsetSeconds = 0, current = OpenMeteoCurrentWind(
                temperature = 21.0, windSpeed = if (emptyWind) null else 4.0,
                windDirection = 90, windGusts = 6.0, weatherCode = 0
            ))
        }
        override suspend fun getCurrentWind(lat: Double, lon: Double, current: String, model: String, timezone: String, windSpeedUnit: String) =
            OpenMeteoWindResponse(current = OpenMeteoCurrentWind(windSpeed = 4.0))
        override suspend fun getAirQuality(lat: Double, lon: Double, current: String, timezone: String) = OpenMeteoAirQualityResponse()
    }
}
