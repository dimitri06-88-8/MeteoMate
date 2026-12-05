package com.example.meteomate.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.meteomate.R
import com.example.meteomate.ui.screen.wind.WindContent
import com.example.meteomate.ui.screen.observations.WeatherObservationsScreen
import com.example.meteomate.ui.component.NeoClickSurface
import com.example.meteomate.ui.theme.ClearDayBottom
import com.example.meteomate.ui.theme.ClearDayTop
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPagerScreen(
    onNavigateToSettings: () -> Unit = {},
    weatherViewModel: WeatherViewModel = hiltViewModel()
) {
    val tabs = listOf(
        stringResource(R.string.tab_weather),
        stringResource(R.string.tab_wind),
        stringResource(R.string.tab_observations)
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    val uiState by weatherViewModel.uiState.collectAsState()
    val observationProgress by weatherViewModel.observationProgress.collectAsState()
    val observationFeedback by weatherViewModel.observationFeedback.collectAsState()
    val windError by weatherViewModel.windError.collectAsState()

    val isWeatherReady = uiState is WeatherUiState.Success

    Scaffold(
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        topBar = {
            TopAppBar(
                title = { Text("MeteoMate") },
                actions = {
                    NeoClickSurface(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.padding(end = 14.dp).size(48.dp),
                        radius = 14.dp
                    ) {
                        Icon(Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.align(Alignment.Center).size(21.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState is WeatherUiState.Success) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val selected = pagerState.currentPage == index
                        NeoClickSurface(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            pressed = selected,
                            modifier = Modifier.weight(1f).semantics { this.selected = selected },
                            role = Role.Tab,
                            radius = 15.dp
                        ) {
                            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = title,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) { page ->
                when (page) {
                    0 -> WeatherScreen(
                        onNavigateToWind = {
                            scope.launch { pagerState.animateScrollToPage(1) }
                        },
                        viewModel = weatherViewModel
                    )
                    1 -> {
                        if (isWeatherReady) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            ) {
                                val state = (uiState as? WeatherUiState.Success)?.state
                                val settings by weatherViewModel.settings.collectAsState()
                                WindContent(
                                    selectedModel = state?.windModel ?: settings.selectedWindModel,
                                    windSpeed = state?.windSpeed ?: 0.0,
                                    windDeg = state?.windDeg,
                                    windGust = state?.windGust,
                                    windHourlyForecast = state?.windHourlyForecast ?: emptyList(),
                                    modelComparison = state?.modelComparison ?: emptyList(),
                                    windError = windError,
                                    alert10 = settings.alert10Enabled,
                                    alert15 = settings.alert15Enabled,
                                    alert20 = settings.alert20Enabled,
                                    onModelSelected = weatherViewModel::selectWindModel,
                                    onAlert10Toggle = { weatherViewModel.toggleAlert10() },
                                    onAlert15Toggle = { weatherViewModel.toggleAlert15() },
                                    onAlert20Toggle = { weatherViewModel.toggleAlert20() },
                                    onNavigateToSettings = onNavigateToSettings
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.loading_weather),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    2 -> {
                        val state = (uiState as? WeatherUiState.Success)?.state
                        if (state != null) {
                            WeatherObservationsScreen(
                                progress = observationProgress,
                                locationName = state.locationName,
                                weatherDescription = state.weatherDescription,
                                feedback = observationFeedback,
                                onSubmit = weatherViewModel::submitWeatherObservation
                            )
                        }
                    }
                }
            }
        }
    }
}
