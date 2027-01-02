package com.ruakstudio.arkeditor.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.ArkHapticStrength
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ArkRuntimeTheme
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * AGSL subtle liquid-glass edge refraction shader (API 33+).
 * Applied only to static/chrome surfaces, never to playing video or scrolling timeline frames.
 */
private const val LIQUID_GLASS_REFRACTION_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float strength;
    half4 main(float2 coord) {
        float2 uv = coord / max(resolution, float2(1.0));
        float2 edge = min(uv, 1.0 - uv);
        float border = smoothstep(0.18, 0.0, min(edge.x, edge.y));
        float2 dir = (uv - 0.5) * 2.0;
        float2 offset = dir * border * strength * 4.5;
        half4 base = content.eval(coord + offset);
        float sheen = border * 0.08 * (1.0 - uv.y);
        return half4(min(base.rgb + sheen, half3(1.0)), base.a);
    }
"""

/** Evaluates thermal status, low-RAM flag, and battery saver so glass gracefully degrades. */
fun Context.shouldEnableGlassEffects(): Boolean {
    val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    if (am?.isLowRamDevice == true) return false
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (pm?.isPowerSaveMode == true) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
        if (pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE) return false
    }
    return true
}

fun Context.isBatterySaverActive(): Boolean {
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
    return pm?.isPowerSaveMode == true
}

/**
 * Slowly drifting aurora backdrop for the active theme. Automatically pauses
 * when ambient motion is disabled (playback, export, battery saver, or reduce motion).
 */
@Composable
fun ArkAuroraBackground(
    modifier: Modifier = Modifier,
    theme: ArkRuntimeTheme = LocalArkTheme.current,
) {
    if (theme.liveEngine != com.ruakstudio.arkeditor.engine.ArkLiveEngine.OFF) {
        LiveEngineBackground(theme = theme, modifier = modifier)
        return
    }
    val phase = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "ark_aurora")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ark_aurora_phase",
        )
        animated
    } else {
        0.7f
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(theme.spec.backgroundDeep),
    ) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(theme.spec.background, theme.spec.backgroundDeep),
            ),
        )
        val orbs = listOf(
            Triple(theme.spec.auroraA, Offset(w * (0.20f + 0.08f * cos(phase)), h * (0.16f + 0.05f * sin(phase))), w * 0.72f),
            Triple(theme.spec.auroraB, Offset(w * (0.86f - 0.08f * sin(phase)), h * (0.34f + 0.06f * cos(phase))), w * 0.65f),
            Triple(theme.spec.auroraC, Offset(w * (0.18f + 0.07f * sin(phase * 0.8f)), h * (0.78f - 0.04f * cos(phase))), w * 0.70f),
            Triple(theme.spec.auroraD, Offset(w * (0.82f - 0.07f * cos(phase * 0.9f)), h * (0.84f + 0.04f * sin(phase))), w * 0.62f),
        )
        orbs.forEach { (color, center, radius) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.42f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                center = center,
                radius = radius,
            )
        }
        if (theme.spec.filmStripAccent) {
            val slotH = 18f
            val gap = 26f
            var y = 24f
            while (y < h) {
                drawRoundRect(
                    color = theme.accent.copy(alpha = 0.05f),
                    topLeft = Offset(10f, y),
                    size = androidx.compose.ui.geometry.Size(12f, slotH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = theme.accent.copy(alpha = 0.05f),
                    topLeft = Offset(w - 22f, y),
                    size = androidx.compose.ui.geometry.Size(12f, slotH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
                )
                y += slotH + gap
            }
        }
    }
}

/**
 * Shared touch-interaction modifier: instant press scale, glass light ripple
 * from the exact touch point, optional UI sound, and strength-aware haptics.
 */
fun Modifier.arkPressable(
    enabled: Boolean = true,
    label: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val theme = LocalArkTheme.current
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    var rippleCenter by remember { mutableStateOf(Offset.Zero) }
    var rippleActive by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && theme.motionEnabled) 0.96f else 1f,
        animationSpec = if (theme.motionEnabled) theme.arkSpring() else tween(0),
        label = "ark_press_scale",
    )
    val rippleAlpha by animateFloatAsState(
        targetValue = if (rippleActive && theme.motionEnabled) 0.24f else 0f,
        animationSpec = tween(durationMillis = theme.scaledDuration(140)),
        label = "ark_ripple_alpha",
    )

    this
        .semantics {
            this.role = role
            if (!label.isNullOrBlank()) contentDescription = label
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled, theme.hapticStrength, theme.uiSoundsEnabled) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = { offset ->
                    rippleCenter = offset
                    pressed = true
                    rippleActive = true
                    val released = tryAwaitRelease()
                    pressed = false
                    rippleActive = false
                    if (released) {
                        when (theme.hapticStrength) {
                            ArkHapticStrength.OFF -> Unit
                            ArkHapticStrength.LIGHT -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            ArkHapticStrength.MEDIUM -> view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            ArkHapticStrength.STRONG -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        if (theme.uiSoundsEnabled) {
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                        }
                        onClick()
                    }
                },
            )
        }
        .background(Color.Transparent)
        .let { base ->
            if (rippleAlpha > 0.01f) {
                base.then(
                    Modifier.graphicsLayer {
                        clip = true
                    },
                )
            } else base
        }
}

/**
 * Core translucent liquid-glass container.
 * - API 33+: optional subtle AGSL edge refraction when `applyRefraction = true`
 * - API 31+: `RenderEffect` blur when `applyBackdropBlur = true` (off by default on scrolling lists!)
 * - API < 31 / reduceTransparency / thermal / low-RAM: crisp tinted translucent fallback.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    tint: Color? = null,
    borderAccent: Color? = null,
    elevation: Dp = 6.dp,
    applyBackdropBlur: Boolean = false,
    applyRefraction: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalArkTheme.current
    val resolvedShape = shape ?: RoundedCornerShape(theme.cardCorner)
    val glassActive = theme.allowGlassEffects && !theme.reduceTransparency
    val alphaBase = if (glassActive) (0.34f + 0.36f * theme.glassIntensity) else 0.94f
    val baseColor = tint ?: theme.spec.glassBase
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val effectModifier = if (glassActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (applyBackdropBlur || applyRefraction)) {
        Modifier.graphicsLayer {
            val radius = (6f + 16f * theme.blurStrength).coerceAtLeast(1f)
            renderEffect = when {
                applyRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && sizePx.width > 0 && sizePx.height > 0 -> {
                    runCatching {
                        val shader = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL).apply {
                            setFloatUniform("resolution", sizePx.width.toFloat(), sizePx.height.toFloat())
                            setFloatUniform("strength", (theme.glassIntensity * 0.65f).coerceIn(0f, 1f))
                        }
                        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
                    }.getOrNull()
                }
                applyBackdropBlur -> {
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP).asComposeRenderEffect()
                }
                else -> null
            }
        }
    } else {
        Modifier
    }

    val topBorder = borderAccent?.copy(alpha = 0.72f) ?: theme.spec.glassBorderTop
    val bottomBorder = borderAccent?.copy(alpha = 0.25f) ?: theme.spec.glassBorderBottom

    Box(
        modifier = modifier
            .onSizeChanged { sizePx = it }
            .shadow(elevation = if (theme.spec.isLight) 0.dp else if (glassActive) elevation else 2.dp, shape = resolvedShape, clip = false)
            .clip(resolvedShape)
            .then(effectModifier)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = (alphaBase + 0.10f).coerceAtMost(0.97f)),
                        baseColor.copy(alpha = alphaBase.coerceAtMost(0.95f)),
                        baseColor.copy(alpha = (alphaBase - 0.04f).coerceAtLeast(0.18f)),
                    ),
                ),
            )
            // 3D glossy top-reflection sheen so cards & buttons feel physically raised
            .background(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (theme.spec.isLight) 0.32f else 0.15f),
                    0.38f to Color.White.copy(alpha = if (theme.spec.isLight) 0.06f else 0.02f),
                    0.40f to Color.Transparent,
                    0.85f to Color.Transparent,
                    1.0f to (borderAccent ?: theme.accent).copy(alpha = if (theme.spec.isLight) 0.06f else 0.10f),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(colors = listOf(topBorder, Color.White.copy(alpha = 0.08f), bottomBorder)),
                shape = resolvedShape,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
) {
    val theme = LocalArkTheme.current
    val shape = RoundedCornerShape(theme.buttonCorner)
    val bg = when {
        !enabled -> theme.spec.panelRaised.copy(alpha = 0.5f)
        primary -> theme.accent
        else -> theme.spec.glassBase
    }
    val fg = when {
        !enabled -> theme.spec.subtext.copy(alpha = 0.55f)
        primary -> theme.spec.onPrimary
        else -> theme.spec.text
    }
    GlassSurface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .arkPressable(enabled = enabled, label = text, onClick = onClick),
        shape = shape,
        tint = bg,
        borderAccent = if (primary && enabled) Color.White.copy(alpha = 0.55f) else null,
        elevation = if (primary) 8.dp else 4.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                fontFamily = ArkFonts.Display,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
) {
    val theme = LocalArkTheme.current
    val tint = if (selected) theme.accent.copy(alpha = 0.30f) else theme.spec.glassBase
    val fg = when {
        !enabled -> theme.spec.subtext.copy(alpha = 0.45f)
        selected -> theme.accent
        else -> theme.spec.text
    }
    GlassSurface(
        modifier = modifier
            .size(size)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .arkPressable(enabled = enabled, label = contentDescription, onClick = onClick),
        shape = CircleShape,
        tint = tint,
        borderAccent = if (selected) theme.accent else null,
        elevation = 4.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier
                .size(21.dp)
                .align(Alignment.Center),
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val theme = LocalArkTheme.current
    val bg by animateColorAsState(
        targetValue = if (selected) theme.accent.copy(alpha = 0.28f) else theme.spec.glassBase.copy(alpha = 0.55f),
        animationSpec = theme.arkTween(140),
        label = "ark_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) theme.accent else theme.spec.subtextStrong,
        animationSpec = theme.arkTween(140),
        label = "ark_chip_fg",
    )
    GlassSurface(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .arkPressable(label = label, onClick = onClick),
        shape = RoundedCornerShape(theme.buttonCorner),
        tint = bg,
        borderAccent = if (selected) theme.accent else null,
        elevation = if (selected) 5.dp else 1.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                fontFamily = ArkFonts.Body,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GlassSheet(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalArkTheme.current
    val shape = RoundedCornerShape(topStart = theme.sheetCorner, topEnd = theme.sheetCorner)
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        tint = theme.spec.glassBase,
        elevation = 16.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

data class GlassTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun GlassTabBar(
    items: List<GlassTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
) {
    val theme = LocalArkTheme.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape((theme.cardCorner + 6.dp).coerceAtMost(28.dp)),
        tint = theme.spec.glassBase,
        elevation = 14.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val bg by animateColorAsState(
                    targetValue = if (selected) theme.accent.copy(alpha = 0.24f) else Color.Transparent,
                    animationSpec = theme.arkTween(160),
                    label = "tab_bg_${item.id}",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) theme.accent else theme.spec.subtext,
                    animationSpec = theme.arkTween(160),
                    label = "tab_fg_${item.id}",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected && theme.motionEnabled) 1.12f else 1f,
                    animationSpec = if (theme.motionEnabled) theme.arkSpring() else tween(0),
                    label = "tab_scale_${item.id}",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(theme.buttonCorner))
                        .background(bg)
                        .arkPressable(label = item.label, role = Role.Tab) { onSelect(item.id) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fg,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        if (showLabels) {
                            Text(
                                text = item.label,
                                fontFamily = ArkFonts.Body,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 10.sp,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueLabel: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val theme = LocalArkTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontFamily = ArkFonts.Body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = theme.spec.text,
            )
            if (valueLabel != null) {
                Text(
                    text = valueLabel,
                    fontFamily = ArkFonts.Body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = theme.accent,
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = theme.accent,
                activeTrackColor = theme.accent,
                inactiveTrackColor = theme.spec.cardStrokeStrong.copy(alpha = 0.45f),
            ),
        )
    }
}
