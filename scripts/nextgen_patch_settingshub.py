#!/usr/bin/env python3
"""Settings hub: drop hand/dock mode, add Appearance switcher, fix truncated buttons."""
import pathlib

p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/ui/settings/ArkSettingsHub.kt")
s = p.read_text()

def sub(old, new):
    global s
    assert old in s, f"missing anchor: {old[:90]!r}"
    s = s.replace(old, new, 1)

# imports
sub("import com.ruakstudio.arkeditor.engine.ArkHandedness\n",
    "import com.ruakstudio.arkeditor.engine.AppearanceMode\n")
sub("import com.ruakstudio.arkeditor.ui.glass.GlassSurface\n",
    "import com.ruakstudio.arkeditor.ui.glass.GlassSurface\nimport com.ruakstudio.arkeditor.ui.glass.LiquidSegmented\n")

# signature
sub("    onOpenPro: () -> Unit,\n    contentPadding: PaddingValues = PaddingValues(0.dp),\n",
    "    onOpenPro: () -> Unit,\n    onSelectAppearanceMode: (AppearanceMode) -> Unit = {},\n    contentPadding: PaddingValues = PaddingValues(0.dp),\n")

# category rows: Appearance in, hand mode out.
sub(
    '            item { CategoryRow("Themes and live engine", "Palettes, engines, glass, motion", Icons.Rounded.Palette, onOpenThemeLab) }\n'
    '            item { CategoryRow("Layout and dock", "Hand, density, labels, track height", Icons.Rounded.Dashboard) { openCategory = "layout" } }\n',
    '            item { CategoryRow("Appearance", "Light, dark or system liquid glass", Icons.Rounded.Palette) { openCategory = "appearance" } }\n'
    '            item { CategoryRow("Themes and live engine", "Palettes, engines, glass, motion", Icons.Rounded.Palette, onOpenThemeLab) }\n'
    '            item { CategoryRow("Layout & display", "Density, dock labels, track height", Icons.Rounded.Dashboard) { openCategory = "layout" } }\n',
)

# Appearance section + hand-mode-free layout section.
old_layout = '''        // Layout
        if (show("layout", "layout handedness dock labels density compact track height")) {
            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Layout & Dock", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArkHandedness.entries.forEach { h ->
                                GlassChip(
                                    label = if (h == ArkHandedness.RIGHT) "Right-handed" else "Left-handed",
                                    selected = settings.handedness == h,
                                    onClick = { scope.launch { settingsRepository.updateHandedness(h) } },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
'''
new_layout = '''        // Appearance: Light / Dark / System.
        if (show("appearance", "appearance light dark system mode theme")) {
            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Appearance", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        LiquidSegmented(
                            options = listOf(AppearanceMode.LIGHT, AppearanceMode.DARK, AppearanceMode.SYSTEM),
                            selected = settings.appearanceMode,
                            label = { mode ->
                                when (mode) {
                                    AppearanceMode.LIGHT -> "Light"
                                    AppearanceMode.DARK -> "Dark"
                                    AppearanceMode.SYSTEM -> "System"
                                    AppearanceMode.HIGH_CONTRAST_DARK -> "Contrast"
                                }
                            },
                            onSelect = onSelectAppearanceMode,
                        )
                        Text(
                            "Light is pearlescent glass with dark ink; Dark is obsidian glass with luminous edges; System follows the phone.",
                            fontFamily = ArkFonts.Body,
                            fontSize = 11.sp,
                            color = theme.spec.subtext,
                        )
                    }
                }
            }
        }

        // Layout (hand / dock mode removed: one ergonomic layout ships for everyone).
        if (show("layout", "layout dock labels density compact track height")) {
            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Layout & display", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
'''
sub(old_layout, new_layout)

# General: stack the two buttons so neither label truncates.
old_buttons = '''                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassButton("Replay Tutorial", onReplayTutorial, Modifier.weight(1f), icon = Icons.Rounded.Settings, primary = false)
                            GlassButton("Reset Settings", { showResetConfirm = true }, Modifier.weight(1f), icon = Icons.Rounded.RestartAlt, primary = false)
                        }
'''
new_buttons = '''                        // Full-width stacked buttons: side-by-side weights truncated both labels.
                        GlassButton("Replay tutorial", onReplayTutorial, Modifier.fillMaxWidth(), icon = Icons.Rounded.Settings, primary = false)
                        GlassButton("Reset settings", { showResetConfirm = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.RestartAlt, primary = false)
'''
sub(old_buttons, new_buttons)

p.write_text(s)
print("ArkSettingsHub.kt patched OK")