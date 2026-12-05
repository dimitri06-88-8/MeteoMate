package com.example.meteomate.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.meteomate.ui.theme.NeoHighlight
import com.example.meteomate.ui.theme.NeoShadow
import com.example.meteomate.ui.theme.LocalNeoDark

/** A reusable two-light soft surface shared by every main-app card. */
@Composable
fun NeoSurface(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    pressed: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = LocalNeoDark.current
    val shadow = if (dark) Color(0xFF0C111A) else NeoShadow
    val highlight = if (dark) Color(0xFF414B60) else NeoHighlight
    val shape = RoundedCornerShape(radius)
    val surface = MaterialTheme.colorScheme.surface
    // RenderEffect blur is available only on Android 12+. Older devices use a
    // rounded elevation shadow rather than displaying unblurred offset layers.
    val surfaceModifier = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !pressed) {
        modifier.shadow(3.dp, shape, clip = false)
    } else modifier
    Box(surfaceModifier, propagateMinConstraints = true) {
        if (!pressed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Box(
                Modifier.matchParentSize().offset(3.dp, 3.dp)
                    .blur(8.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .background(shadow.copy(alpha = if (dark) .85f else .55f), shape)
            )
            Box(
                Modifier.matchParentSize().offset((-3).dp, (-3).dp)
                    .blur(8.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .background(highlight.copy(alpha = if (dark) .48f else .75f), shape)
            )
        }
        Box(
            Modifier.fillMaxWidth().clip(shape)
                .background(if (pressed) MaterialTheme.colorScheme.secondaryContainer else surface)
                .border(
                    if (pressed) 1.5.dp else .8.dp,
                    if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = .55f)
                    else highlight.copy(alpha = if (dark) .55f else .65f),
                    shape
                )
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                content()
            }
        }
    }
}

/** No Android/Material blue click flash; pressed state is physical and persistent. */
@Composable
fun NeoClickSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressed: Boolean = false,
    radius: Dp = 16.dp,
    role: Role = Role.Button,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    NeoSurface(
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClick = onClick
        ),
        radius = radius,
        pressed = pressed || isPressed,
        content = content
    )
}
