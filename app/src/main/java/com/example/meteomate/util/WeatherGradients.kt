package com.example.meteomate.util

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.meteomate.ui.theme.ClearDayBottom
import com.example.meteomate.ui.theme.ClearDayTop
import com.example.meteomate.ui.theme.ClearNightBottom
import com.example.meteomate.ui.theme.ClearNightTop
import com.example.meteomate.ui.theme.CloudyBottom
import com.example.meteomate.ui.theme.CloudyTop
import com.example.meteomate.ui.theme.RainBottom
import com.example.meteomate.ui.theme.RainTop
import com.example.meteomate.ui.theme.SnowBottom
import com.example.meteomate.ui.theme.SnowTop
import com.example.meteomate.ui.theme.ThunderBottom
import com.example.meteomate.ui.theme.ThunderTop
import java.util.Calendar

object WeatherGradients {
    fun forWeatherCode(code: Int): Pair<Color, Color> = when {
        code in 200..299 -> ThunderTop to ThunderBottom
        code in 300..599 -> RainTop to RainBottom
        code in 600..699 -> SnowTop to SnowBottom
        code in 700..799 -> CloudyTop to CloudyBottom
        code == 800 -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour in 6..20) ClearDayTop to ClearDayBottom
            else ClearNightTop to ClearNightBottom
        }
        code in 801..804 -> CloudyTop to CloudyBottom
        else -> ClearDayTop to ClearDayBottom
    }

    fun backgroundBrush(code: Int, dark: Boolean = false): Brush = Brush.verticalGradient(
        colors = let {
            val (top, bottom) = if (dark) when (code) {
                in 200..299 -> Color(0xFF302D44) to Color(0xFF1B202D)
                in 300..599 -> Color(0xFF243746) to Color(0xFF1A2532)
                in 600..699 -> Color(0xFF334052) to Color(0xFF212B3B)
                800 -> Color(0xFF36333D) to Color(0xFF202633)
                else -> Color(0xFF2A3841) to Color(0xFF202832)
            } else forWeatherCode(code)
            listOf(top, top.copy(alpha = 0.85f), bottom.copy(alpha = 0.9f), bottom)
        }
    )
}
