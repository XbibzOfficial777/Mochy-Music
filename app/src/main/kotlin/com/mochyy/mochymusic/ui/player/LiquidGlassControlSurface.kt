package com.mochyy.mochymusic.ui.player

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.ChromeTheme
import com.mochyy.mochymusic.ui.component.GlassPillBackground
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.drawChromeOutline
import com.mochyy.mochymusic.ui.component.liquidLensEffect

private val ControlGlassTint = Color(0xFF131313).copy(alpha = 0.22f)
private val ControlGlassSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.08f),
    0.42f to Color.White.copy(alpha = 0.015f),
    1f to Color.Transparent,
)

@Composable
internal fun LiquidGlassControlSurface(
    state: GlassState?,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    tint: Color = ControlGlassTint,
) {
    if (!ChromeTheme.liquidGlass) return

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithContent {
                drawContent()
                drawChromeOutline(
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = size.minDimension / 2f,
                )
            },
    ) {
        if (state != null) {
            GlassPillBackground(
                state = state,
                blurRadius = { 22f },
                tint = tint,
                foundationColor = Color.Black.copy(alpha = 0.04f),
                shape = shape,
                tileMode = android.graphics.Shader.TileMode.CLAMP,
                bleed = true,
                modifier = Modifier.fillMaxSize().glassLens(),
            )
        } else {
            Box(Modifier.fillMaxSize().background(tint))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawRect(ControlGlassSheen)
                },
        )
    }
}

private fun Modifier.glassLens(): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        graphicsLayer {
            val shortSide = minOf(size.width, size.height)
            renderEffect = if (shortSide > 0f) {
                liquidLensEffect(
                    topLeft = Offset.Zero,
                    dropSize = Size(size.width, size.height),
                    magnify = 0.035f,
                    rim = shortSide * 0.32f,
                    refract = shortSide * 0.012f,
                    aberration = 0.35.dp.toPx(),
                )?.asComposeRenderEffect()
            } else {
                null
            }
        }
    } else {
        this
    }
