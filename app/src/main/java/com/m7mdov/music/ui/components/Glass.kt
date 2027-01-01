package com.m7mdov.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.m7mdov.music.ui.theme.AppColors
import com.m7mdov.music.ui.theme.LocalColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/*
 * The ONLY file that touches the Haze library.
 * Glass is used for floating chrome only (tab bar, mini player, search bubble).
 * Lists, cards and artwork are always opaque.
 */

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** Marks the content that floating glass samples from. */
fun Modifier.glassSource(state: HazeState): Modifier = this.haze(state)

@Composable
fun GlassSurface(
    shape: Shape,
    live: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalColors.current
    val haze = LocalHazeState.current
    val base = modifier
        .shadow(16.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.28f))
        .clip(shape)
    val material = if (live && haze != null) {
        base.hazeChild(
            state = haze,
            style = HazeStyle(
                backgroundColor = colors.background,
                tints = listOf(HazeTint(colors.glassTint)),
                blurRadius = 30.dp,
                noiseFactor = 0f,
            ),
        )
    } else {
        base.background(colors.glassSolid)
    }
    Box(material.glassRim(shape, colors), content = content)
}

/** Specular rim: brightest at the top-start, faint on the sides, brighter again at the bottom-end. */
fun Modifier.glassRim(shape: Shape, colors: AppColors): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val w = 1.dp.toPx()
    val light = Brush.linearGradient(
        colors = listOf(colors.rimLight, colors.rimLight.copy(alpha = 0.08f), colors.rimLight.copy(alpha = 0.45f)),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    onDrawWithContent {
        drawContent()
        drawPath(path, colors.rimDark, style = Stroke(width = w * 2f))
        drawPath(path, light, style = Stroke(width = w))
    }
}
