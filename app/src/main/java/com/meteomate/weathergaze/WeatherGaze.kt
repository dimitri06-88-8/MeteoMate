package com.meteomate.weathergaze

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

@Stable
class WeatherGazeState internal constructor() {
    internal var touch by mutableStateOf<Offset?>(null)
    internal var camera by mutableStateOf<Offset?>(null)
}

@Composable
fun rememberWeatherGaze() = remember { WeatherGazeState() }

@Composable
fun WeatherGazeSurface(state: WeatherGazeState, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var layout by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(modifier.onGloballyPositioned { layout = it }.pointerInput(state) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val finger = event.changes.firstOrNull { it.pressed }
                    state.touch = finger?.let { change -> layout?.takeIf { it.isAttached }?.localToRoot(change.position) }
                }
            }
        } finally { state.touch = null }
    }) { content() }
}

@Composable
fun WeatherGazeCharacter(state: WeatherGazeState, weatherCode: Int, isDay: Boolean, modifier: Modifier) {
    var center by remember { mutableStateOf(Offset.Zero) }
    var reach by remember { mutableFloatStateOf(1f) }
    val delta = state.touch?.minus(center)
    val direction = delta?.let { it / maxOf(reach, it.getDistance()) } ?: state.camera ?: Offset.Zero
    val x = animateFloatAsState(direction.x, tween(120), label = "Gaze X")
    val y = animateFloatAsState(direction.y, tween(120), label = "Gaze Y")
    WeatherCharacterIcon(weatherCode, isDay, modifier.onGloballyPositioned {
        center = it.localToRoot(Offset(it.size.width / 2f, it.size.height / 2f))
        reach = maxOf(1f, it.size.width * .55f)
    }) { Offset(x.value, y.value) }
}

@Composable
fun WeatherGazeCameraButton(state: WeatherGazeState) {
    WeatherGazeCamera { state.camera = it }
}
