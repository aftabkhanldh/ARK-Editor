package com.ruakstudio.arkeditor.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

/**
 * Next-gen liquid-glass (water-drop) rendering primitives.
 *
 * Everything here is built to stay cheap on a 2 GB / 32-bit device:
 *  - the frosted body, specular rim and refractive border are drawn with
 *    `drawWithCache`, so gradient work happens once per size, not per frame;
 *  - the AGSL refraction shader is opt-in and only runs on API 33+;
 *  - the press burst is a single radial highlight, never a bitmap or a blur pass.
 */

private const val NEXTGEN_REFRACTION_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float strength;
    half4 main(float2 coord) {
        float2 uv = coord / max(resolution, float2(1.0));
        float2 edge = min(uv, 1.0 - uv);
        float border = smoothstep(0.16, 0.0, min(edge.x, edge.y));
        float2 dir = (uv - 0.5) * 2.0;
        float2 offset = dir * border * strength * 3.5;
        half4 base = content.eval(coord + offset);
        float sheen = border * 0.10 * (1.0 - uv.y);
        return half4(min(base.rgb + sheen, half3(1.0)), base.a);
    }
"""

/** Corner radii for a shape, resolved in pixels so strokes hug rounded glass. */
private fun CacheDrawScope.cornerRadiusFor(shape: Shape): CornerRadius = when (shape) {
    is RoundedCornerShape -> {
        val r = shape.topStart.toPx(size, this)
        CornerRadius(r, r)
    }
    else -> CornerRadius(size.minDimension / 2f)
}

/**
 * Water-drop glass surface modifier: multi-layer frosted translucency, a luminous
 * top-left specular rim, a thin refractive border and an optional press burst.
 *
 * Falls back to a crisp tinted glass on API < 31, low-RAM devices, battery saver
 * and "reduce transparency" — never a flat opaque box.
 */
fun Modifier.liquidGlass(
    shape: Shape? = null,
    tint: Color? = null,
    accent: Color? = null,
    intensity: Float? = null,
    specular: Boolean = true,
    pressBurst: Boolean = true,
    refraction: Boolean = false,
    /** Override the frosted body opacity; pass 0f when the caller paints its own fill. */
    bodyAlpha: Float? = null,
): Modifier = composed {
    val theme = LocalArkTheme.current
    val view = LocalView.current
    val resolvedShape = shape ?: RoundedCornerShape(theme.cardCorner)
    val glassActive = theme.allowGlassEffects && !theme.reduceTransparency
    val strength = (intensity ?: theme.glassIntensity).coerceIn(0f, 1f)
    val baseAlpha = bodyAlpha ?: if (glassActive) (0.30f + 0.38f * strength).coerceAtMost(0.92f) else 0.94f
    val body = tint ?: theme.spec.glassBase
    val glow = accent ?: theme.accent

    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var pressPoint by remember { mutableStateOf(Offset.Unspecified) }
    var pressActive by remember { mutableStateOf(false) }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(pressActive) {
        if (pressActive) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(durationMillis = 260))
        } else {
            burst.animateTo(0f, tween(durationMillis = 180))
        }
    }
    val rimAlpha by animateFloatAsState(
        targetValue = if (pressActive && theme.motionEnabled) 0.95f else 0.55f,
        animationSpec = if (theme.motionEnabled) tween(theme.scaledDuration(160)) else tween(0),
        label = "liquid_rim_alpha",
    )

    val refractionLayer = if (
        glassActive &&
        refraction &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        sizePx.width > 0 && sizePx.height > 0
    ) {
        Modifier.graphicsLayer {
            renderEffect = runCatching {
                val shader = RuntimeShader(NEXTGEN_REFRACTION_AGSL).apply {
                    setFloatUniform("resolution", sizePx.width.toFloat(), sizePx.height.toFloat())
                    setFloatUniform("strength", (strength * 0.6f).coerceIn(0f, 1f))
                }
                RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }.getOrNull()
        }
    } else {
        Modifier
    }

    this
        .onSizeChanged { sizePx = it }
        .then(refractionLayer)
        .clip(resolvedShape)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val corners = cornerRadiusFor(resolvedShape)
            val isCircle = resolvedShape === CircleShape
            onDrawBehind {
                if (w <= 0f || h <= 0f) return@onDrawBehind
                // 1. Frosted body: soft vertical light falloff, like light through water.
                if (baseAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                body.copy(alpha = (baseAlpha + 0.10f).coerceAtMost(0.96f)),
                                body.copy(alpha = baseAlpha),
                                body.copy(alpha = (baseAlpha * 0.86f).coerceAtMost(0.94f)),
                            ),
                        ),
                        cornerRadius = corners,
                    )
                }
                // 2. Inner tint bloom anchored top-left, clipped by the glass body.
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = 0.20f * strength), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.12f),
                        radius = maxOf(w, h) * 0.85f,
                    ),
                    cornerRadius = corners,
                )
                // 3. 3D convex glass top reflection band (classic water-drop specular gloss).
                if (specular) {
                    val glossAlpha = if (theme.spec.isLight) 0.34f else 0.22f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glossAlpha * rimAlpha.coerceAtLeast(0.75f)),
                                Color.White.copy(alpha = glossAlpha * 0.32f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = h * 0.44f,
                        ),
                        cornerRadius = corners,
                    )
                    // Subtle lower inner bounce light for 3D glass thickness.
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                glow.copy(alpha = if (theme.spec.isLight) 0.08f else 0.14f),
                            ),
                            startY = h * 0.65f,
                            endY = h,
                        ),
                        cornerRadius = corners,
                    )
                }
                // 4. Specular rim: bright top-left arc fading to a luminous bottom-right edge.
                if (specular) {
                    val rim = if (isCircle) {
                        Brush.sweepGradient(
                            0.0f to Color.White.copy(alpha = 0.88f * rimAlpha),
                            0.25f to Color.White.copy(alpha = 0.14f),
                            0.5f to glow.copy(alpha = 0.42f * rimAlpha),
                            0.75f to Color.White.copy(alpha = 0.12f),
                            1.0f to Color.White.copy(alpha = 0.88f * rimAlpha),
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * rimAlpha),
                                Color.White.copy(alpha = 0.16f),
                                glow.copy(alpha = 0.40f * rimAlpha),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h),
                        )
                    }
                    drawRoundRect(
                        brush = rim,
                        cornerRadius = corners,
                        style = Stroke(width = 1.5f.dp.toPx()),
                    )
                }
                // 4. Press burst: one expanding radial highlight from the touch point.
                if (pressBurst && burst.value > 0.01f && pressPoint.isSpecified) {
                    val reach = maxOf(w, h) * (0.25f + 0.55f * burst.value)
                    val fade = 1f - burst.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.30f * fade),
                                glow.copy(alpha = 0.18f * fade),
                                Color.Transparent,
                            ),
                            center = pressPoint,
                            radius = reach,
                        ),
                        radius = reach,
                        center = pressPoint,
                    )
                }
            }
        }
        .then(
            if (pressBurst) {
                Modifier.pointerInput(view, theme.hapticStrength) {
                    detectTapGestures(
                        onPress = { offset ->
                            pressPoint = offset
                            pressActive = true
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            tryAwaitRelease()
                            pressActive = false
                        },
                    )
                }
            } else {
                Modifier
            },
        )
}

/** Rounded liquid-glass card with optional tap handling. */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    tint: Color? = null,
    accent: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalArkTheme.current
    val resolvedShape = shape ?: RoundedCornerShape(theme.cardCorner)
    val base = modifier
        .fillMaxWidth()
        .liquidGlass(shape = resolvedShape, tint = tint, accent = accent)
    val clickable = if (onClick != null) base.arkPressable(label = null, onClick = onClick) else base
    Box(modifier = clickable.padding(contentPadding), content = content)
}

/** Glossy pill button — the primary liquid-glass action across the app. */
@Composable
fun LiquidPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val theme = LocalArkTheme.current
    val shape = RoundedCornerShape(theme.buttonCorner)
    val fill = when {
        !enabled -> Brush.verticalGradient(listOf(theme.spec.panelRaised, theme.spec.panel))
        primary -> Brush.horizontalGradient(listOf(theme.accent, theme.spec.secondary))
        else -> Brush.verticalGradient(listOf(theme.spec.glassBase, theme.spec.panelRaised))
    }
    val fg = when {
        !enabled -> theme.spec.subtext.copy(alpha = 0.55f)
        primary -> theme.spec.onPrimary
        else -> theme.spec.text
    }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = if (compact) 36.dp else 46.dp)
            .background(fill, shape)
            .liquidGlass(
                shape = shape,
                accent = if (primary) Color.White else theme.accent,
                pressBurst = enabled,
                bodyAlpha = 0f,
            )
            .border(1.dp, if (primary) Color.White.copy(alpha = 0.45f) else theme.spec.cardStroke, shape)
            .semantics {
                if (enabled) role = Role.Button
                contentDescription = text
            }
            .arkPressable(enabled = enabled, label = text, onClick = onClick)
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 6.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
            }
            Text(
                text = text,
                fontFamily = ArkFonts.Display,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 12.sp else 14.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Small frosted badge used for status, counts and "Applied" markers. */
@Composable
fun LiquidBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    icon: ImageVector? = null,
) {
    val theme = LocalArkTheme.current
    val tint = accent ?: theme.accent
    Row(
        modifier = modifier
            .liquidGlass(shape = RoundedCornerShape(theme.buttonCorner), accent = tint, pressBurst = false)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(
            text = text,
            fontFamily = ArkFonts.Body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Segmented control used for Appearance (Light / Dark / System) and quality pickers. */
@Composable
fun <T> LiquidSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(theme.buttonCorner), pressBurst = false)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val picked = option == selected
            val fill by animateFloatAsState(
                targetValue = if (picked) 1f else 0f,
                animationSpec = if (theme.motionEnabled) tween(theme.scaledDuration(160)) else tween(0),
                label = "liquid_segmented_${label(option)}",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape((theme.buttonCorner - 4.dp).coerceAtLeast(6.dp)))
                    .background(theme.accent.copy(alpha = 0.26f * fill))
                    .arkPressable(label = label(option)) { onSelect(option) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    fontFamily = ArkFonts.Body,
                    fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (picked) theme.accent else theme.spec.subtextStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Toggle row with a themed switch — used across Theme Lab and Settings. */
@Composable
fun LiquidToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = theme.spec.text)
            if (subtitle != null) {
                Text(subtitle, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = theme.accent,
                uncheckedThumbColor = theme.spec.panelRaised,
                uncheckedTrackColor = theme.spec.cardStrokeStrong.copy(alpha = 0.5f),
                uncheckedBorderColor = theme.spec.cardStroke,
            ),
        )
    }
}

/** Section heading with an optional trailing slot, sized for both themes. */
@Composable
fun LiquidSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val theme = LocalArkTheme.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = theme.spec.text)
        trailing()
    }
}

/**
 * Soft frosted fade painted behind the floating dock so scrolled cards never
 * collide with dock labels.
 */
@Composable
fun DockScrim(modifier: Modifier = Modifier, height: Dp = 132.dp) {
    val theme = LocalArkTheme.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        theme.spec.backgroundDeep.copy(alpha = 0f),
                        theme.spec.backgroundDeep.copy(alpha = 0.72f),
                        theme.spec.backgroundDeep.copy(alpha = 0.94f),
                    ),
                ),
            ),
    )
}

/**
 * Animated refractive border drawn around a host container. Driven by the same
 * frame-capped ticker as the Live Canvas Engine, and skipped entirely when the
 * user turns "Animated glass borders" off or ambient motion is paused.
 */
@Composable
fun AnimatedGlassBorder(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    shape: Shape = RoundedCornerShape(26.dp),
) {
    val theme = LocalArkTheme.current
    val tint = accent ?: theme.accent
    var phase by remember { mutableStateOf(0.35f) }
    val animating = theme.animatedBorders && theme.ambientMotionEnabled
    LaunchedEffect(animating, theme.liveFrameIntervalMs) {
        if (!animating) {
            phase = 0.35f
        } else {
            var last = 0L
            while (true) {
                withInfiniteAnimationFrameMillis { now ->
                    if (now - last >= theme.liveFrameIntervalMs) {
                        last = now
                        phase = (now % 6000L) / 6000f
                    }
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val corners = cornerRadiusFor(shape)
                onDrawBehind {
                    if (w <= 0f || h <= 0f) return@onDrawBehind
                    val sweep = Brush.sweepGradient(
                        0.0f to tint.copy(alpha = 0.85f),
                        0.18f to Color.White.copy(alpha = 0.35f),
                        0.42f to Color.Transparent,
                        0.62f to tint.copy(alpha = 0.55f),
                        0.85f to Color.White.copy(alpha = 0.20f),
                        1.0f to tint.copy(alpha = 0.85f),
                        center = Offset(w * (0.25f + 0.5f * phase), h * (0.2f + 0.6f * phase)),
                    )
                    drawRoundRect(
                        brush = sweep,
                        cornerRadius = corners,
                        style = Stroke(width = 1.6f.dp.toPx()),
                    )
                }
            },
    )
}

/** Shared metrics so every screen reserves the same space for the floating dock. */
object LiquidGlassMetrics {
    val DockHeight = 72.dp
    val DockBreathingRoom = 24.dp
}

/** Unused-shape guard: keeps `Size` referenced for future per-corner work. */
internal fun liquidGlassHint(size: Size): Float = size.minDimension