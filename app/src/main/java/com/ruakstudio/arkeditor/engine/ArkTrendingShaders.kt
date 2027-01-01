package com.ruakstudio.arkeditor.engine

import androidx.media3.common.util.UnstableApi
import com.ruakstudio.arkeditor.model.EffectType

/**
 * 55 trending GLES 3.0 fragment shaders for ARK Editor (Phase 6), plus
 * Whites/Blacks/Fade adjust helpers and on-device Retouch smoothing.
 * Every shader uses Media3's [ShaderEffect] pipeline so preview and export
 * produce identical GPU output.
 */
@UnstableApi
internal object ArkTrendingShaders {

    /** Effects that can trigger photosensitive flashes and require a warning banner. */
    val flashSafetyEffects: Set<EffectType> = setOf(
        EffectType.STROBE_FLASH,
        EffectType.VHS_REWIND,
        EffectType.SIGNAL_LOSS,
    )

    private const val HEADER = """#version 300 es
precision mediump float;
uniform sampler2D uTexSampler;
uniform vec2 uResolution;
uniform float uTime;
uniform float uIntensity;
in vec2 vTexCoord;
out vec4 outColor;

float arkHash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}
float arkNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = arkHash(i);
    float b = arkHash(i + vec2(1.0, 0.0));
    float c = arkHash(i + vec2(0.0, 1.0));
    float d = arkHash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}
float arkLuma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}
vec2 arkClamp(vec2 uv) {
    return clamp(uv, vec2(0.001), vec2(0.999));
}
"""

    fun build(type: EffectType, intensity: Float, ledger: RenderDegradationLedger?): ShaderEffect? {
        val body = shaderBodyFor(type) ?: return null
        val clamped = if (intensity.isFinite()) intensity.coerceIn(0f, 1f) else 0.5f
        return ShaderEffect(
            fragmentShader = HEADER + body,
            uniforms = mapOf("uIntensity" to clamped),
            degradationLedger = ledger,
            effectName = type.displayName,
        )
    }

    private fun shaderBodyFor(type: EffectType): String? = when (type) {
        // --- Adjust / Retouch helpers ---
        EffectType.WHITES -> """
void main() {
    vec4 c = texture(uTexSampler, vTexCoord);
    float shift = (uIntensity - 0.5) * 0.65;
    float w = smoothstep(0.55, 1.0, arkLuma(c.rgb));
    outColor = vec4(clamp(c.rgb + shift * w, 0.0, 1.0), c.a);
}"""
        EffectType.BLACKS -> """
void main() {
    vec4 c = texture(uTexSampler, vTexCoord);
    float shift = (uIntensity - 0.5) * 0.65;
    float b = 1.0 - smoothstep(0.0, 0.45, arkLuma(c.rgb));
    outColor = vec4(clamp(c.rgb + shift * b, 0.0, 1.0), c.a);
}"""
        EffectType.FADE -> """
void main() {
    vec4 c = texture(uTexSampler, vTexCoord);
    vec3 faded = mix(c.rgb, c.rgb * 0.82 + vec3(0.10, 0.095, 0.105), uIntensity);
    outColor = vec4(clamp(faded, 0.0, 1.0), c.a);
}"""
        EffectType.RETOUCH -> """
void main() {
    vec2 px = 1.8 / max(uResolution, vec2(1.0));
    vec4 center = texture(uTexSampler, vTexCoord);
    vec3 sum = center.rgb * 2.0;
    float wSum = 2.0;
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            vec3 s = texture(uTexSampler, arkClamp(vTexCoord + vec2(float(x), float(y)) * px)).rgb;
            float diff = length(s - center.rgb);
            float w = exp(-diff * 14.0);
            sum += s * w;
            wSum += w;
        }
    }
    vec3 smoothCol = sum / wSum;
    float l = arkLuma(center.rgb);
    float brighten = 1.0 + uIntensity * 0.10 * (1.0 - l * 0.4);
    vec3 outCol = mix(center.rgb, smoothCol, uIntensity * 0.72) * brighten;
    outColor = vec4(clamp(outCol, 0.0, 1.0), center.a);
}"""

        // --- Glitch (7) ---
        EffectType.RGB_SPLIT -> """
void main() {
    vec2 off = vec2(0.018 * uIntensity, 0.004 * uIntensity * sin(uTime * 5.0));
    float r = texture(uTexSampler, arkClamp(vTexCoord + off)).r;
    float g = texture(uTexSampler, vTexCoord).g;
    float b = texture(uTexSampler, arkClamp(vTexCoord - off)).b;
    outColor = vec4(r, g, b, texture(uTexSampler, vTexCoord).a);
}"""
        EffectType.DIGITAL_TEAR -> """
void main() {
    float band = floor(vTexCoord.y * 28.0);
    float n = arkHash(vec2(band, floor(uTime * 12.0)));
    float shift = (n > 0.76) ? (n - 0.85) * 0.28 * uIntensity : 0.0;
    vec2 uv = arkClamp(vec2(vTexCoord.x + shift, vTexCoord.y));
    outColor = texture(uTexSampler, uv);
}"""
        EffectType.DATAMOSH_LOOK -> """
void main() {
    vec2 cell = floor(vTexCoord * vec2(22.0, 16.0));
    float n = arkHash(cell + floor(uTime * 6.0));
    vec2 drift = vec2(n - 0.5, arkHash(cell * 2.1) - 0.5) * 0.08 * uIntensity * step(0.65, n);
    vec3 a = texture(uTexSampler, arkClamp(vTexCoord + drift)).rgb;
    vec3 b = texture(uTexSampler, vTexCoord).rgb;
    outColor = vec4(mix(b, a, uIntensity * 0.85), 1.0);
}"""
        EffectType.SCANLINE_JITTER -> """
void main() {
    float jitter = sin(vTexCoord.y * 180.0 + uTime * 40.0) * 0.008 * uIntensity;
    vec3 col = texture(uTexSampler, arkClamp(vec2(vTexCoord.x + jitter, vTexCoord.y))).rgb;
    float line = 0.82 + 0.18 * sin(vTexCoord.y * uResolution.y * 1.4);
    outColor = vec4(col * mix(1.0, line, uIntensity), 1.0);
}"""
        EffectType.SIGNAL_LOSS -> """
void main() {
    float drop = step(0.92, arkHash(vec2(floor(uTime * 8.0), floor(vTexCoord.y * 10.0))));
    float snow = arkHash(vTexCoord * uResolution + uTime * 100.0);
    vec3 col = texture(uTexSampler, arkClamp(vTexCoord + vec2(drop * 0.06 * uIntensity, 0.0))).rgb;
    col = mix(col, vec3(snow), drop * uIntensity * 0.75);
    col = mix(col, vec3(arkLuma(col)), uIntensity * 0.35);
    outColor = vec4(col, 1.0);
}"""
        EffectType.BLOCK_SHIFT -> """
void main() {
    vec2 b = floor(vTexCoord * vec2(12.0, 8.0));
    float t = floor(uTime * 5.0);
    float pick = step(0.72, arkHash(b + t));
    vec2 off = vec2(arkHash(b * 1.7 + t) - 0.5, 0.0) * 0.14 * uIntensity * pick;
    outColor = texture(uTexSampler, arkClamp(vTexCoord + off));
}"""
        EffectType.HOLOGRAM -> """
void main() {
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    float l = arkLuma(col);
    float scan = 0.78 + 0.22 * sin(vTexCoord.y * 220.0 - uTime * 9.0);
    float flicker = 0.90 + 0.10 * sin(uTime * 27.0);
    vec3 holo = vec3(l * 0.28, l * 0.95, l * 1.25) * scan * flicker;
    float r = texture(uTexSampler, arkClamp(vTexCoord + vec2(0.005 * uIntensity, 0.0))).r;
    holo.r += r * 0.18;
    outColor = vec4(mix(col, clamp(holo, 0.0, 1.0), uIntensity), 1.0);
}"""

        // --- Retro (8) ---
        EffectType.SUPER_8 -> """
void main() {
    vec2 d = vTexCoord - 0.5;
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    col = mix(col, vec3(col.r * 1.08 + 0.04, col.g * 0.98 + 0.02, col.b * 0.80), uIntensity);
    float grain = (arkHash(vTexCoord * uResolution + fract(uTime) * 900.0) - 0.5) * 0.14 * uIntensity;
    float vig = smoothstep(0.85, 0.25, length(d));
    outColor = vec4(clamp((col + grain) * mix(1.0, vig, uIntensity * 0.65), 0.0, 1.0), 1.0);
}"""
        EffectType.CAMCORDER_90S -> """
void main() {
    vec2 px = vec2(0.003 * uIntensity, 0.0);
    vec3 col = vec3(
        texture(uTexSampler, arkClamp(vTexCoord + px)).r,
        texture(uTexSampler, vTexCoord).g,
        texture(uTexSampler, arkClamp(vTexCoord - px)).b
    );
    float scan = 0.90 + 0.10 * sin(vTexCoord.y * 320.0);
    vec3 graded = col * vec3(1.02, 1.04, 0.94) * scan + 0.02 * (arkNoise(vTexCoord * 80.0 + uTime * 8.0) - 0.5);
    outColor = vec4(mix(col, clamp(graded, 0.0, 1.0), uIntensity), 1.0);
}"""
        EffectType.CRT_SCREEN -> """
void main() {
    vec2 p = vTexCoord * 2.0 - 1.0;
    p *= 1.0 + dot(p, p) * 0.12 * uIntensity;
    vec2 uv = p * 0.5 + 0.5;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) { outColor = vec4(0.0, 0.0, 0.0, 1.0); return; }
    vec3 col = texture(uTexSampler, uv).rgb;
    float scan = 0.72 + 0.28 * sin(uv.y * uResolution.y * 1.5);
    float mask = 0.92 + 0.08 * sin(uv.x * uResolution.x * 2.0);
    outColor = vec4(col * mix(1.0, scan * mask, uIntensity), 1.0);
}"""
        EffectType.POLAROID -> """
void main() {
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    vec3 p = vec3(col.r * 1.06 + 0.05, col.g * 1.02 + 0.03, col.b * 0.92 + 0.06);
    float bX = step(0.04, vTexCoord.x) * step(vTexCoord.x, 0.96);
    float bY = step(0.14, vTexCoord.y) * step(vTexCoord.y, 0.95);
    float frame = bX * bY;
    vec3 outCol = mix(vec3(0.95, 0.93, 0.89), clamp(p, 0.0, 1.0), mix(1.0, frame, uIntensity));
    outColor = vec4(mix(col, outCol, uIntensity), 1.0);
}"""
        EffectType.OLD_FILM_SCRATCHES -> """
void main() {
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    float sx = floor(uTime * 10.0);
    float scratch = step(0.996, arkHash(vec2(floor(vTexCoord.x * 240.0), sx))) * step(0.3, arkNoise(vec2(vTexCoord.y * 6.0, sx)));
    float sepiaL = arkLuma(col);
    vec3 old = mix(col, vec3(sepiaL * 1.05, sepiaL * 0.94, sepiaL * 0.76), uIntensity * 0.55);
    outColor = vec4(clamp(old + vec3(scratch * 0.75 * uIntensity), 0.0, 1.0), 1.0);
}"""
        EffectType.DUST_AND_HAIR -> """
void main() {
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    float t = floor(uTime * 9.0);
    float speck = step(0.9975, arkHash(floor(vTexCoord * 140.0) + t));
    float hair = smoothstep(0.008, 0.001, abs(vTexCoord.y - (0.35 + 0.06 * sin(vTexCoord.x * 18.0 + t)))) * step(0.75, arkHash(vec2(t, 3.0))) * step(0.25, vTexCoord.x) * step(vTexCoord.x, 0.55);
    vec3 res = col * (1.0 - max(speck, hair) * 0.75 * uIntensity);
    outColor = vec4(res, 1.0);
}"""
        EffectType.VHS_REWIND -> """
void main() {
    float band = smoothstep(0.10, 0.0, abs(vTexCoord.y - fract(uTime * 0.9)));
    float tear = (arkHash(vec2(floor(vTexCoord.y * 40.0), floor(uTime * 20.0))) - 0.5) * 0.08 * uIntensity;
    vec2 uv = arkClamp(vec2(vTexCoord.x + tear * (0.4 + band), vTexCoord.y));
    vec3 col = vec3(
        texture(uTexSampler, arkClamp(uv + vec2(0.01 * uIntensity, 0.0))).r,
        texture(uTexSampler, uv).g,
        texture(uTexSampler, arkClamp(uv - vec2(0.01 * uIntensity, 0.0))).b
    );
    col += band * vec3(arkHash(vTexCoord * uResolution + uTime)) * 0.5 * uIntensity;
    outColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}"""
        EffectType.FLICKER_8MM -> """
void main() {
    vec3 col = texture(uTexSampler, vTexCoord).rgb;
    float f = 0.82 + 0.30 * arkHash(vec2(floor(uTime * 16.0), 1.7));
    vec3 warm = col * vec3(1.06, 0.97, 0.82) * mix(1.0, f, uIntensity);
    float vig = smoothstep(0.88, 0.25, length(vTexCoord - 0.5));
    outColor = vec4(clamp(warm * mix(1.0, vig, uIntensity * 0.5), 0.0, 1.0), 1.0);
}"""

        // --- Light (9) ---
        EffectType.BLOOM -> """
void main() {
    vec2 px = 4.0 / max(uResolution, vec2(1.0));
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec3 glow = vec3(0.0);
    for (int i = -1; i <= 1; i++) {
        for (int j = -1; j <= 1; j++) {
            vec3 s = texture(uTexSampler, arkClamp(vTexCoord + vec2(float(i), float(j)) * px * 2.5)).rgb;
            glow += max(s - 0.52, vec3(0.0));
        }
    }
    glow /= 9.0;
    outColor = vec4(clamp(c + glow * 1.45 * uIntensity, 0.0, 1.0), 1.0);
}"""
        EffectType.DREAMY_GLOW -> """
void main() {
    vec2 px = 6.0 / max(uResolution, vec2(1.0));
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec3 blur = (
        texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, 0.0))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord - vec2(px.x, 0.0))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord + vec2(0.0, px.y))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord - vec2(0.0, px.y))).rgb
    ) * 0.25;
    vec3 soft = 1.0 - (1.0 - c) * (1.0 - blur * 0.65);
    outColor = vec4(mix(c, clamp(soft, 0.0, 1.0), uIntensity * 0.8), 1.0);
}"""
        EffectType.ANAMORPHIC_FLARE -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec3 streak = vec3(0.0);
    for (int i = -4; i <= 4; i++) {
        vec3 s = texture(uTexSampler, arkClamp(vTexCoord + vec2(float(i) * 0.025, 0.0))).rgb;
        streak += max(s - 0.68, vec3(0.0)) * (1.0 - abs(float(i)) / 5.0);
    }
    vec3 tinted = streak * vec3(0.35, 0.72, 1.25) * 0.35 * uIntensity;
    outColor = vec4(clamp(c + tinted, 0.0, 1.0), 1.0);
}"""
        EffectType.PRISM -> """
void main() {
    vec2 d = (vTexCoord - 0.5) * 0.032 * uIntensity;
    vec3 r = texture(uTexSampler, arkClamp(vTexCoord + d)).rgb;
    vec3 g = texture(uTexSampler, vTexCoord).rgb;
    vec3 b = texture(uTexSampler, arkClamp(vTexCoord - d)).rgb;
    vec3 outC = vec3(r.r, g.g, b.b) + 0.14 * uIntensity * vec3(r.b, g.r, b.g);
    outColor = vec4(clamp(outC, 0.0, 1.0), 1.0);
}"""
        EffectType.RAINBOW_LEAK -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float p = vTexCoord.x * 1.4 + vTexCoord.y * 0.6 + sin(uTime * 0.6) * 0.3;
    vec3 rainbow = 0.5 + 0.5 * cos(6.28318 * (p + vec3(0.0, 0.33, 0.67)));
    float mask = smoothstep(0.95, 0.1, length(vTexCoord - vec2(0.15 + 0.1 * sin(uTime), 0.25)));
    outColor = vec4(clamp(c + rainbow * mask * 0.55 * uIntensity, 0.0, 1.0), 1.0);
}"""
        EffectType.STROBE_FLASH -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float flash = pow(max(0.0, sin(uTime * 14.0)), 6.0);
    outColor = vec4(clamp(c + vec3(flash * 0.72 * uIntensity), 0.0, 1.0), 1.0);
}"""
        EffectType.SPOTLIGHT -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec2 center = vec2(0.5 + 0.12 * sin(uTime * 0.5), 0.48);
    float spot = smoothstep(0.62, 0.16, length((vTexCoord - center) * vec2(1.0, 0.85)));
    outColor = vec4(c * mix(1.0, 0.18 + 1.02 * spot, uIntensity), 1.0);
}"""
        EffectType.NEON_EDGES -> """
void main() {
    vec2 px = 1.5 / max(uResolution, vec2(1.0));
    float gx = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, 0.0))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(px.x, 0.0))).rgb);
    float gy = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(0.0, px.y))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(0.0, px.y))).rgb);
    float e = clamp(length(vec2(gx, gy)) * 5.0, 0.0, 1.0);
    vec3 neon = mix(vec3(0.0, 0.95, 1.0), vec3(1.0, 0.18, 0.72), vTexCoord.y) * e * 1.4;
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    outColor = vec4(mix(c, clamp(c * 0.28 + neon, 0.0, 1.0), uIntensity), 1.0);
}"""
        EffectType.GOD_RAYS -> """
void main() {
    vec2 origin = vec2(0.5, 0.08);
    vec2 delta = (origin - vTexCoord) * (0.025 * uIntensity);
    vec2 uv = vTexCoord;
    vec3 acc = vec3(0.0);
    float weight = 1.0;
    for (int i = 0; i < 8; i++) {
        uv += delta;
        acc += texture(uTexSampler, arkClamp(uv)).rgb * weight;
        weight *= 0.88;
    }
    vec3 base = texture(uTexSampler, vTexCoord).rgb;
    outColor = vec4(clamp(mix(base, base + acc * 0.11 * vec3(1.1, 1.0, 0.85), uIntensity), 0.0, 1.0), 1.0);
}"""

        // --- Motion (8) ---
        EffectType.BEAT_ZOOM -> """
void main() {
    float beat = pow(max(0.0, sin(uTime * 6.28318 * 2.0)), 4.0);
    float z = 1.0 + beat * 0.18 * uIntensity;
    vec2 uv = (vTexCoord - 0.5) / z + 0.5;
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.ZOOM_PULSE -> """
void main() {
    float z = 1.0 + (0.5 + 0.5 * sin(uTime * 4.5)) * 0.20 * uIntensity;
    vec2 uv = (vTexCoord - 0.5) / z + 0.5;
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.CAMERA_SHAKE -> """
void main() {
    vec2 off = vec2(sin(uTime * 31.0), cos(uTime * 27.0)) * 0.022 * uIntensity;
    float zoom = 1.0 + 0.06 * uIntensity;
    vec2 uv = (vTexCoord - 0.5) / zoom + 0.5 + off;
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.WHIP_BLUR -> """
void main() {
    float s = 0.035 * uIntensity * (0.4 + 0.6 * abs(sin(uTime * 3.0)));
    vec3 acc = vec3(0.0);
    for (int i = -3; i <= 3; i++) acc += texture(uTexSampler, arkClamp(vTexCoord + vec2(float(i) * s / 3.0, 0.0))).rgb;
    outColor = vec4(acc / 7.0, 1.0);
}"""
        EffectType.SPIN_BLUR -> """
void main() {
    vec2 d = vTexCoord - 0.5;
    vec3 acc = vec3(0.0);
    for (int i = -3; i <= 3; i++) {
        float a = float(i) * 0.04 * uIntensity;
        mat2 rot = mat2(cos(a), -sin(a), sin(a), cos(a));
        acc += texture(uTexSampler, arkClamp(rot * d + 0.5)).rgb;
    }
    outColor = vec4(acc / 7.0, 1.0);
}"""
        EffectType.BOUNCE -> """
void main() {
    float y = abs(sin(uTime * 5.0)) * 0.08 * uIntensity;
    vec2 uv = vec2(vTexCoord.x, vTexCoord.y + y - 0.04 * uIntensity);
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.ECHO_TRAIL -> """
void main() {
    vec2 dir = vec2(0.028 * uIntensity * cos(uTime * 1.8), 0.015 * uIntensity * sin(uTime * 1.4));
    vec3 a = texture(uTexSampler, vTexCoord).rgb;
    vec3 b = texture(uTexSampler, arkClamp(vTexCoord - dir)).rgb;
    vec3 c = texture(uTexSampler, arkClamp(vTexCoord - dir * 2.0)).rgb;
    outColor = vec4(a * 0.58 + b * 0.27 + c * 0.15, 1.0);
}"""
        EffectType.AFTERIMAGE -> """
void main() {
    vec2 off = vec2(0.035 * uIntensity, 0.0);
    vec3 a = texture(uTexSampler, vTexCoord).rgb;
    vec3 b = texture(uTexSampler, arkClamp(vTexCoord - off)).rgb * vec3(1.1, 0.3, 0.9);
    vec3 c = texture(uTexSampler, arkClamp(vTexCoord + off)).rgb * vec3(0.2, 0.95, 1.1);
    outColor = vec4(clamp(a * 0.65 + (b + c) * 0.25 * uIntensity, 0.0, 1.0), 1.0);
}"""

        // --- Lens (8) ---
        EffectType.KALEIDOSCOPE -> """
void main() {
    vec2 p = vTexCoord - 0.5;
    float r = length(p);
    float a = atan(p.y, p.x) + uTime * 0.3 * uIntensity;
    float seg = 6.28318 / max(3.0, 6.0 * uIntensity + 2.0);
    a = abs(mod(a, seg) - seg * 0.5);
    vec2 uv = vec2(cos(a), sin(a)) * r + 0.5;
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.FOUR_SPLIT -> """
void main() {
    vec2 uv = mix(vTexCoord, fract(vTexCoord * 2.0), step(0.05, uIntensity));
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.NINE_SPLIT -> """
void main() {
    vec2 uv = mix(vTexCoord, fract(vTexCoord * 3.0), step(0.05, uIntensity));
    outColor = texture(uTexSampler, arkClamp(uv));
}"""
        EffectType.MIRROR_QUAD -> """
void main() {
    vec2 m = abs(vTexCoord * 2.0 - 1.0);
    outColor = texture(uTexSampler, arkClamp(mix(vTexCoord, m, uIntensity)));
}"""
        EffectType.TINY_PLANET -> """
void main() {
    vec2 p = vTexCoord * 2.0 - 1.0;
    float r = length(p);
    float a = atan(p.y, p.x) / 6.28318 + 0.5;
    vec2 uv = vec2(fract(a + uTime * 0.04), clamp(r * (0.75 + 0.35 * uIntensity), 0.01, 0.99));
    outColor = texture(uTexSampler, mix(vTexCoord, uv, uIntensity));
}"""
        EffectType.BULGE -> """
void main() {
    vec2 p = vTexCoord - 0.5;
    float r = length(p);
    float k = 1.0 - smoothstep(0.0, 0.55, r) * 0.45 * uIntensity;
    outColor = texture(uTexSampler, arkClamp(p * k + 0.5));
}"""
        EffectType.SWIRL -> """
void main() {
    vec2 p = vTexCoord - 0.5;
    float r = length(p);
    float a = smoothstep(0.55, 0.0, r) * 3.2 * uIntensity;
    mat2 rot = mat2(cos(a), -sin(a), sin(a), cos(a));
    outColor = texture(uTexSampler, arkClamp(rot * p + 0.5));
}"""
        EffectType.GLASS_RIPPLE -> """
void main() {
    vec2 p = vTexCoord - 0.5;
    float r = length(p);
    float w = sin(r * 42.0 - uTime * 6.0) * 0.018 * uIntensity;
    vec2 uv = vTexCoord + normalize(p + vec2(0.0001)) * w;
    outColor = texture(uTexSampler, arkClamp(uv));
}"""

        // --- Art (8) ---
        EffectType.COMIC -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec3 q = floor(c * 5.0 + 0.5) / 5.0;
    vec2 px = 1.5 / max(uResolution, vec2(1.0));
    float gx = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, 0.0))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(px.x, 0.0))).rgb);
    float gy = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(0.0, px.y))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(0.0, px.y))).rgb);
    float ink = 1.0 - smoothstep(0.12, 0.28, length(vec2(gx, gy)));
    outColor = vec4(mix(c, q * ink, uIntensity), 1.0);
}"""
        EffectType.SKETCH -> """
void main() {
    vec2 px = 1.5 / max(uResolution, vec2(1.0));
    float gx = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, 0.0))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(px.x, 0.0))).rgb);
    float gy = arkLuma(texture(uTexSampler, arkClamp(vTexCoord + vec2(0.0, px.y))).rgb) - arkLuma(texture(uTexSampler, arkClamp(vTexCoord - vec2(0.0, px.y))).rgb);
    float e = clamp(1.0 - length(vec2(gx, gy)) * 5.5, 0.0, 1.0);
    vec3 paper = vec3(e * 0.96, e * 0.95, e * 0.92);
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    outColor = vec4(mix(c, paper, uIntensity), 1.0);
}"""
        EffectType.OIL_PAINT -> """
void main() {
    vec2 px = 2.6 / max(uResolution, vec2(1.0));
    vec3 avg = (
        texture(uTexSampler, vTexCoord).rgb * 2.0 +
        texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, px.y))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord - vec2(px.x, px.y))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord + vec2(px.x, -px.y))).rgb +
        texture(uTexSampler, arkClamp(vTexCoord + vec2(-px.x, px.y))).rgb
    ) / 6.0;
    vec3 painted = floor(avg * 7.0 + 0.5) / 7.0;
    outColor = vec4(mix(texture(uTexSampler, vTexCoord).rgb, painted, uIntensity), 1.0);
}"""
        EffectType.HALFTONE -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float l = arkLuma(c);
    vec2 cell = fract(vTexCoord * uResolution / 9.0) - 0.5;
    float dotMask = smoothstep(0.45 * (1.0 - l), 0.45 * (1.0 - l) - 0.1, length(cell));
    vec3 ht = mix(vec3(0.95, 0.94, 0.91), c * 0.25, dotMask);
    outColor = vec4(mix(c, ht, uIntensity), 1.0);
}"""
        EffectType.DUOTONE -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float l = arkLuma(c);
    vec3 duo = mix(vec3(0.11, 0.05, 0.34), vec3(0.22, 0.92, 0.98), smoothstep(0.12, 0.88, l));
    outColor = vec4(mix(c, duo, uIntensity), 1.0);
}"""
        EffectType.THERMAL -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float l = arkLuma(c);
    vec3 th = mix(vec3(0.05, 0.02, 0.45), vec3(1.0, 0.12, 0.15), smoothstep(0.0, 0.55, l));
    th = mix(th, vec3(1.0, 0.96, 0.35), smoothstep(0.55, 1.0, l));
    outColor = vec4(mix(c, th, uIntensity), 1.0);
}"""
        EffectType.NIGHT_VISION -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float l = arkLuma(c) * 1.25 + (arkHash(vTexCoord * uResolution + uTime * 60.0) - 0.5) * 0.12;
    float vig = smoothstep(0.82, 0.22, length(vTexCoord - 0.5));
    vec3 nv = vec3(l * 0.18, l * 1.1, l * 0.25) * vig;
    outColor = vec4(mix(c, clamp(nv, 0.0, 1.0), uIntensity), 1.0);
}"""
        EffectType.PIXEL_ART -> """
void main() {
    float blocks = mix(240.0, 56.0, uIntensity);
    vec2 uv = floor(vTexCoord * blocks) / blocks;
    vec3 c = texture(uTexSampler, arkClamp(uv)).rgb;
    c = floor(c * 6.0 + 0.5) / 6.0;
    outColor = vec4(c, 1.0);
}"""

        // --- Atmosphere (7) ---
        EffectType.SNOW -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float acc = 0.0;
    for (int i = 1; i <= 3; i++) {
        float scale = 12.0 * float(i);
        vec2 p = vTexCoord * scale + vec2(sin(uTime * 0.6 + float(i)) * 0.8, -uTime * (0.8 + 0.4 * float(i)));
        vec2 g = fract(p) - 0.5;
        float h = arkHash(floor(p));
        if (h > 0.78) acc += smoothstep(0.18, 0.02, length(g)) * 0.75;
    }
    outColor = vec4(clamp(c + vec3(acc * uIntensity), 0.0, 1.0), 1.0);
}"""
        EffectType.RAIN -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec2 p = vec2(vTexCoord.x * 55.0 + vTexCoord.y * 8.0, vTexCoord.y * 10.0 - uTime * 9.0);
    float drop = step(0.96, arkHash(floor(p))) * smoothstep(0.3, 0.0, abs(fract(p.x) - 0.5));
    outColor = vec4(clamp(c + vec3(0.75, 0.85, 1.0) * drop * 0.65 * uIntensity, 0.0, 1.0), 1.0);
}"""
        EffectType.CONFETTI -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec2 p = vTexCoord * vec2(18.0, 12.0) + vec2(sin(uTime + vTexCoord.y * 4.0) * 0.5, -uTime * 1.3);
    vec2 id = floor(p);
    float h = arkHash(id);
    vec3 col = 0.5 + 0.5 * cos(6.28318 * (h + vec3(0.0, 0.33, 0.67)));
    float piece = step(0.84, h) * step(abs(fract(p.x) - 0.5), 0.16) * step(abs(fract(p.y) - 0.5), 0.09);
    outColor = vec4(mix(c, col, piece * uIntensity), 1.0);
}"""
        EffectType.HEARTS -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec2 p = vTexCoord * vec2(9.0, 8.0) + vec2(sin(uTime * 0.8) * 0.3, uTime * 0.7);
    vec2 id = floor(p);
    vec2 g = fract(p) - 0.5;
    float h = arkHash(id);
    float d = length(vec2(g.x, g.y - abs(g.x) * 0.45));
    float heart = step(0.86, h) * smoothstep(0.24, 0.16, d);
    outColor = vec4(mix(c, vec3(1.0, 0.25, 0.55), heart * 0.85 * uIntensity), 1.0);
}"""
        EffectType.SPARKLES -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec2 p = vTexCoord * 22.0;
    vec2 id = floor(p);
    vec2 g = fract(p) - 0.5;
    float h = arkHash(id);
    float twinkle = pow(max(0.0, sin(uTime * 5.0 + h * 40.0)), 6.0);
    float star = step(0.86, h) * twinkle * (smoothstep(0.10, 0.0, abs(g.x)) * smoothstep(0.32, 0.0, abs(g.y)) + smoothstep(0.10, 0.0, abs(g.y)) * smoothstep(0.32, 0.0, abs(g.x)));
    outColor = vec4(clamp(c + vec3(1.0, 0.94, 0.78) * star * uIntensity, 0.0, 1.0), 1.0);
}"""
        EffectType.BOKEH -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    vec3 b = vec3(0.0);
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        vec2 pos = vec2(fract(arkHash(vec2(fi, 1.2)) + uTime * 0.02 * (fi + 1.0)), fract(arkHash(vec2(fi, 4.7)) - uTime * 0.015));
        float d = length(vTexCoord - pos);
        float circle = smoothstep(0.14, 0.09, d) * 0.26;
        vec3 col = 0.5 + 0.5 * cos(6.28318 * (fi * 0.19 + vec3(0.0, 0.35, 0.7)));
        b += col * circle;
    }
    outColor = vec4(clamp(c + b * uIntensity, 0.0, 1.0), 1.0);
}"""
        EffectType.FOG -> """
void main() {
    vec3 c = texture(uTexSampler, vTexCoord).rgb;
    float n = arkNoise(vTexCoord * 4.5 + vec2(uTime * 0.12, 0.0));
    float mist = smoothstep(0.2, 1.0, vTexCoord.y) * (0.45 + 0.55 * n);
    outColor = vec4(mix(c, vec3(0.84, 0.88, 0.94), mist * 0.65 * uIntensity), 1.0);
}"""
        else -> null
    }
}
