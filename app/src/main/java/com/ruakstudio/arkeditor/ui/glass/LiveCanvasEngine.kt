package com.ruakstudio.arkeditor.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.ArkLiveQuality
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ArkRuntimeTheme
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

/**
 * Hosts the Live Canvas Engine behind a whole screen.
 *
 * Every main screen (Home / Projects, Templates, Prompts, Themes, Settings,
 * Developer) renders through this host, so the canvas is never missing on a tab
 * and never painted over the editor's preview or timeline.
 *
 * `showBorder` adds the animated refractive glass frame; it is skipped when the
 * user turns "Animated glass borders" off, when ambient motion is paused, or on
 * low-RAM devices where glass effects are disabled.
 */
@Composable
fun LiveCanvasHost(
    modifier: Modifier = Modifier,
    theme: ArkRuntimeTheme = LocalArkTheme.current,
    showBorder: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        LiveEngineBackground(theme = theme)
        content()
        if (showBorder && theme.animatedBorders && theme.allowGlassEffects) {
            AnimatedGlassBorder(
                modifier = Modifier.padding(8.dp),
                accent = theme.accent,
            )
        }
    }
}

/**
 * Editor-only ambient edge accents.
 *
 * Inside the video workspace the Live Canvas Engine must never touch the preview
 * or the timeline, so the editor chrome gets a much quieter treatment: two thin
 * luminous rails hugging the outer edges, drawn behind the workspace content.
 */
@Composable
fun EditorAmbientEdges(
    modifier: Modifier = Modifier,
    theme: ArkRuntimeTheme = LocalArkTheme.current,
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
    ) {
        val w = size.width
        val h = size.height
        val railW = 3f.dp.toPx()
        val glow = if (theme.spec.isLight) 0.35f else 0.55f
        val vertical = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                theme.accent.copy(alpha = glow * 0.7f),
                theme.spec.secondary.copy(alpha = glow * 0.8f),
                Color.Transparent,
            ),
        )
        drawRoundRect(vertical, Offset(0f, h * 0.06f), Size(railW, h * 0.88f), CornerRadius(railW, railW))
        drawRoundRect(vertical, Offset(w - railW, h * 0.06f), Size(railW, h * 0.88f), CornerRadius(railW, railW))
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, theme.accent.copy(alpha = glow * 0.5f), Color.Transparent),
            ),
            topLeft = Offset(w * 0.08f, 0f),
            size = Size(w * 0.84f, 2f.dp.toPx()),
            cornerRadius = CornerRadius(railW, railW),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, theme.spec.secondary.copy(alpha = glow * 0.5f), Color.Transparent),
            ),
            topLeft = Offset(w * 0.08f, h - 2f.dp.toPx()),
            size = Size(w * 0.84f, 2f.dp.toPx()),
            cornerRadius = CornerRadius(railW, railW),
        )
    }
}

/**
 * Engine controls shared by Theme Lab and Settings: frame cap and the
 * animated-border / press-burst switch.
 */
@Composable
fun LiveCanvasControls(
    liveQuality: ArkLiveQuality,
    onLiveQualityChange: (ArkLiveQuality) -> Unit,
    animatedBorders: Boolean,
    onAnimatedBordersChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Frame cap",
            fontFamily = ArkFonts.Body,
            fontSize = 13.sp,
            color = theme.spec.text,
        )
        LiquidSegmented(
            options = ArkLiveQuality.entries.toList(),
            selected = liveQuality,
            label = { quality ->
                when (quality) {
                    ArkLiveQuality.LOW_20 -> "Low · 20 FPS"
                    ArkLiveQuality.BALANCED_30 -> "Balanced · 30 FPS"
                }
            },
            onSelect = onLiveQualityChange,
        )
        LiquidToggleRow(
            title = "Animated glass borders",
            subtitle = "Refractive edge shimmer and press-burst feedback",
            checked = animatedBorders,
            onCheckedChange = onAnimatedBordersChange,
        )
        Text(
            text = "The canvas pauses automatically off-screen, in battery saver and when reduced motion is on.",
            fontFamily = ArkFonts.Body,
            fontSize = 11.sp,
            color = theme.spec.subtext,
        )
    }
}