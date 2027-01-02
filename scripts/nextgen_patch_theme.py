#!/usr/bin/env python3
"""NextGen theme patch: new Live Canvas engine specs, runtime quality/border flags, light variants."""
import pathlib, re

p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/ui/theme/ArkTheme.kt")
s = p.read_text()

def sub(old, new, count=1):
    global s
    assert old in s, f"missing anchor: {old[:80]!r}"
    s = s.replace(old, new, count)

# --- 1. ArkRuntimeTheme: quality + animated border flags -------------------
sub(
    "    val pauseAmbientMotion: Boolean,\n    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,\n) {",
    "    val pauseAmbientMotion: Boolean,\n"
    "    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,\n"
    "    /** Frame budget for the Live Canvas Engine; 2 GB RAM devices default to LOW_20. */\n"
    "    val liveQuality: ArkLiveQuality = ArkLiveQuality.BALANCED_30,\n"
    "    /** Animated refractive glass borders + press-burst feedback on chrome surfaces. */\n"
    "    val animatedBorders: Boolean = true,\n"
    ") {\n"
    "    /** Milliseconds between Live Canvas Engine frames, honouring the quality cap. */\n"
    "    val liveFrameIntervalMs: Long\n"
    "        get() = when (liveQuality) {\n"
    "            ArkLiveQuality.LOW_20 -> 50L\n"
    "            ArkLiveQuality.BALANCED_30 -> 33L\n"
    "        }\n"
    "\n"
    "    /** True when the canvas may animate at all (off-screen, battery saver, reduced motion). */\n"
    "    val liveCanvasAnimating: Boolean\n"
    "        get() = ambientMotionEnabled && liveEngine != ArkLiveEngine.OFF\n",
)

# --- 2. Replace the three legacy engine specs ------------------------------
start = s.index("    val EditBay = ArkThemeSpec(")
end = s.index("    val AuroraGlass = ArkThemeSpec(")
new_specs = '''    /** Liquid Prism Flow — iridescent glass light ribbons, refractive bokeh, floating dust. */
    val PrismFlow = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Liquid Prism Flow",
        tagline = "Iridescent glass ribbons and refractive bokeh",
        background = Color(0xFF0B0A24),
        backgroundDeep = Color(0xFF05041A),
        auroraA = Color(0xFF8B6BFF),
        auroraB = Color(0xFF3FE0FF),
        auroraC = Color(0xFFFF5FD2),
        auroraD = Color(0xFF7CFFCB),
        glassBase = Color(0xFF17143A),
        glassBorderTop = Color(0x99FFFFFF),
        glassBorderBottom = Color(0x338B6BFF),
        panel = Color(0xFF100E2C),
        panelRaised = Color(0xFF191640),
        panelHighest = Color(0xFF241F58),
        cardStroke = Color(0x338B6BFF),
        cardStrokeStrong = Color(0x993FE0FF),
        text = Color(0xFFF7F4FF),
        subtext = Color(0xFFA79FD8),
        subtextStrong = Color(0xFFD9D2FA),
        primary = Color(0xFF8B6BFF),
        secondary = Color(0xFF3FE0FF),
        tertiary = Color(0xFFFF5FD2),
        success = Color(0xFF7CFFCB),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF5F8F),
        onPrimary = Color(0xFF0B0620),
        baseCornerDp = 22.dp,
        sheetCornerDp = 30.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 220,
        springDamping = 0.78f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.5f,
        isLight = false,
    )

    /** Cyber Grid Scan — perspective neon grid, sweeping scan beam, pulsing data nodes. */
    val CyberGrid = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Cyber Grid Scan",
        tagline = "Perspective neon grid with a sweeping scan beam",
        background = Color(0xFF04100F),
        backgroundDeep = Color(0xFF010807),
        auroraA = Color(0xFF00E5FF),
        auroraB = Color(0xFFB6FF3D),
        auroraC = Color(0xFF00FFA6),
        auroraD = Color(0xFF2D6BFF),
        glassBase = Color(0xFF0A1A1C),
        glassBorderTop = Color(0x7700E5FF),
        glassBorderBottom = Color(0x2200FFA6),
        panel = Color(0xFF061416),
        panelRaised = Color(0xFF0C2226),
        panelHighest = Color(0xFF123034),
        cardStroke = Color(0x3300E5FF),
        cardStrokeStrong = Color(0x9900E5FF),
        text = Color(0xFFF2FFFD),
        subtext = Color(0xFF8FB6B2),
        subtextStrong = Color(0xFFCDEDE8),
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFFB6FF3D),
        tertiary = Color(0xFF00FFA6),
        success = Color(0xFF00FFA6),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF4D6D),
        onPrimary = Color(0xFF02100F),
        baseCornerDp = 10.dp,
        sheetCornerDp = 16.dp,
        iconStyle = ArkIconStyle.NEON,
        motionDurationMs = 150,
        springDamping = 0.7f,
        springStiffness = Spring.StiffnessMedium,
        filmStripAccent = true,
        outlineGlowAlpha = 0.6f,
        isLight = false,
    )

    /** Cinema Aurora Wave — sweeping cinema spectrum waves with audio-pulse shimmer. */
    val CinemaAurora = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Cinema Aurora Wave",
        tagline = "Sweeping cinema spectrum with audio-pulse shimmer",
        background = Color(0xFF050A1C),
        backgroundDeep = Color(0xFF02040F),
        auroraA = Color(0xFF35F5A5),
        auroraB = Color(0xFFFF4FD8),
        auroraC = Color(0xFF4FC3FF),
        auroraD = Color(0xFF9B6BFF),
        glassBase = Color(0xFF0D1630),
        glassBorderTop = Color(0x7735F5A5),
        glassBorderBottom = Color(0x334FC3FF),
        panel = Color(0xFF08101F),
        panelRaised = Color(0xFF0E1A31),
        panelHighest = Color(0xFF152442),
        cardStroke = Color(0x3335F5A5),
        cardStrokeStrong = Color(0x994FC3FF),
        text = Color(0xFFF4F8FF),
        subtext = Color(0xFF93A6CC),
        subtextStrong = Color(0xFFC9D8F5),
        primary = Color(0xFF35F5A5),
        secondary = Color(0xFF4FC3FF),
        tertiary = Color(0xFFFF4FD8),
        success = Color(0xFF35F5A5),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF4F7A),
        onPrimary = Color(0xFF02120B),
        baseCornerDp = 20.dp,
        sheetCornerDp = 28.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 200,
        springDamping = 0.76f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.45f,
        isLight = false,
    )

'''
s = s[:start] + new_specs + s[end:]

# --- 3. forEngine mapping ---------------------------------------------------
sub(
    "    fun forEngine(engine: ArkLiveEngine): ArkThemeSpec? = when (engine) {\n"
    "        ArkLiveEngine.OFF -> null\n"
    "        ArkLiveEngine.EDIT_BAY -> EditBay\n"
    "        ArkLiveEngine.LENS -> Lens\n"
    "        ArkLiveEngine.SCOPE -> Scope\n"
    "    }\n",
    "    /**\n"
    "     * Full-environment sync: picking a Live Canvas Engine mode swaps the whole\n"
    "     * palette (backdrop, glass tints, borders, accent, motion feel), not just a\n"
    "     * wallpaper layer. `OFF` keeps the user's chosen Theme Lab preset.\n"
    "     */\n"
    "    fun forEngine(engine: ArkLiveEngine): ArkThemeSpec? = when (engine) {\n"
    "        ArkLiveEngine.OFF -> null\n"
    "        ArkLiveEngine.LIQUID_PRISM -> PrismFlow\n"
    "        ArkLiveEngine.CYBER_GRID -> CyberGrid\n"
    "        ArkLiveEngine.CINEMA_AURORA -> CinemaAurora\n"
    "    }\n",
)

# --- 4. Light variant helper (pearlescent liquid glass for any spec) -------
sub(
    "    val accentSwatches: List<Pair<String, Color>> = listOf(",
    "    /**\n"
    "     * Pearlescent light-mode twin of any spec. Accent hues are preserved (so a\n"
    "     *     * Live Engine mode still reads as itself in Light mode) while every\n"
    "     *     * structural token flips to airy frosted glass with dark ink typography.\n"
    "     */\n"
    "    fun ArkThemeSpec.lightVariant(): ArkThemeSpec {\n"
    "        if (isLight) return this\n"
    "        return copy(\n"
    "            background = Color(0xFFF3F1FC),\n"
    "            backgroundDeep = Color(0xFFE6E8F8),\n"
    "            glassBase = Color(0xFFFFFFFF),\n"
    "            glassBorderTop = Color(0xFFFFFFFF),\n"
    "            glassBorderBottom = Color(0x66FFFFFF),\n"
    "            panel = Color(0xFFF6F4FE),\n"
    "            panelRaised = Color(0xFFFFFFFF),\n"
    "            panelHighest = Color(0xFFEAE8FA),\n"
    "            cardStroke = Color(0x335B46E8),\n"
    "            cardStrokeStrong = Color(0x665B46E8),\n"
    "            text = Color(0xFF1D1940),\n"
    "            subtext = Color(0xFF5F5A82),\n"
    "            subtextStrong = Color(0xFF393459),\n"
    "            primary = primary.readableOnLight(),\n"
    "            secondary = secondary.readableOnLight(),\n"
    "            tertiary = tertiary.readableOnLight(),\n"
    "            success = Color(0xFF1B7F4B),\n"
    "            warning = Color(0xFF9A6200),\n"
    "            danger = Color(0xFFC62850),\n"
    "            onPrimary = Color(0xFFFFFFFF),\n"
    "            outlineGlowAlpha = 0.35f,\n"
    "            isLight = true,\n"
    "        )\n"
    "    }\n"
    "\n"
    "    /** Darkens a neon accent just enough to stay legible on pearlescent glass. */\n"
    "    fun Color.readableOnLight(): Color {\n"
    "        val luma = 0.2126f * red + 0.7152f * green + 0.0722f * blue\n"
    "        if (luma <= 0.45f) return this\n"
    "        val scale = 0.45f / luma\n"
    "        return Color(red * scale, green * scale, blue * scale, alpha)\n"
    "    }\n"
    "\n"
    "    val accentSwatches: List<Pair<String, Color>> = listOf(",
)

# --- 5. LocalArkTheme default gains the new flags ---------------------------
sub(
    "        pauseAmbientMotion = false,\n    )\n}",
    "        pauseAmbientMotion = false,\n"
    "        liveQuality = ArkLiveQuality.BALANCED_30,\n"
    "        animatedBorders = true,\n"
    "    )\n}",
)

# --- 6. import the quality enum --------------------------------------------
sub(
    "import com.ruakstudio.arkeditor.engine.ArkLiveEngine\n",
    "import com.ruakstudio.arkeditor.engine.ArkLiveEngine\nimport com.ruakstudio.arkeditor.engine.ArkLiveQuality\n",
)

p.write_text(s)
print("ArkTheme.kt patched OK")