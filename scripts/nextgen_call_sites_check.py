#!/usr/bin/env python3
"""Verify named arguments at call sites against the declared parameter names of
the Next-Gen composables / helpers we ship. Catches the classic "renamed a
parameter but forgot the call site" compile break without a Kotlin compiler.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor")

def split_top_level(text):
    """Split on top-level commas, ignoring (), [], {} and generic <...> groups.

    `->` must not be mistaken for a generic close, so `<`/`>` only count when
    they follow an identifier-ish character.
    """
    parts = []
    depth = 0
    gdepth = 0
    cur = ""
    prev = ""
    for ch in text:
        if ch in "([{":
            depth += 1
        elif ch in ")]}":
            depth -= 1
        elif ch == "<":
            if prev.isalnum() or prev in "?>]":
                gdepth += 1
        elif ch == ">":
            if gdepth > 0 and (prev.isalnum() or prev in "?>]"):
                gdepth -= 1
        if ch == "," and depth == 0 and gdepth == 0:
            parts.append(cur)
            cur = ""
        else:
            cur += ch
        if not ch.isspace():
            prev = ch
    if cur.strip():
        parts.append(cur)
    return parts


# file -> list of (function name, [param names])
decls = {}
for f in ROOT.rglob("*.kt"):
    text = f.read_text(errors="ignore")
    # find "fun Name(" ... matching close paren, capture the parameter block
    for m in re.finditer(r'\bfun\s+(?:<[^>]*>\s*)?(?:[\w.<>?]+\.)?(\w+)\s*\(', text):
        name = m.group(1)
        i = m.end()
        depth = 1
        start = i
        while i < len(text) and depth > 0:
            c = text[i]
            if c == "(":
                depth += 1
            elif c == ")":
                depth -= 1
            i += 1
        params = text[start:i - 1]
        names = split_top_level(params)
        clean = []
        for p in names:
            p = p.strip()
            if not p:
                continue
            p = re.sub(r'^@\w+(?:\([^)]*\))?\s*', "", p)  # annotations
            pm = re.match(r'(?:vararg\s+)?(\w+)\s*:', p)
            if pm:
                clean.append(pm.group(1))
        decls.setdefault(name, []).append((str(f), clean))

# Only check the files we authored / rewrote.
TARGETS = [
    "ui/glass/LiquidGlassNextGen.kt",
    "ui/glass/LiveCanvasEngine.kt",
    "ui/glass/LiveEngine.kt",
    "ui/brand/ArkBrand.kt",
    "ui/splash/ArkSplashScreen.kt",
    "ui/home/ArkHomeScreen.kt",
    "ui/themelab/ThemeLabScreen.kt",
    "ui/developer/DeveloperScreen.kt",
    "ui/prompthub/PromptHubScreen.kt",
    "ui/templates/TemplatesScreen.kt",
    "ui/templates/TemplatePresets.kt",
    "ui/pro/ProComingSoonSheet.kt",
    "ui/pro/ProScreen.kt",
    "ui/editor/EffectsGridPanel.kt",
    "ui/editor/PreviewEffectLayer.kt",
    "ui/editor/ToolPanel.kt",
    "ui/editor/PreviewPanel.kt",
    "ui/editor/EditorScreen.kt",
    "ui/editor/AutoSaveIndicator.kt",
    "ui/editor/EditorOverlayHost.kt",
    "ui/settings/ArkSettingsHub.kt",
    "ui/about/AboutScreen.kt",
    "MainActivity.kt",
]


problems = []
checked = 0
for rel in TARGETS:
    f = ROOT / rel
    if not f.exists():
        problems.append(f"[missing] {rel}")
        continue
    text = f.read_text(errors="ignore")
    for m in re.finditer(r'\b([A-Z]\w+)\s*\(', text):
        name = m.group(1)
        if name not in decls:
            continue
        # collect the argument list
        i = m.end()
        depth = 1
        start = i
        while i < len(text) and depth > 0:
            c = text[i]
            if c == "(":
                depth += 1
            elif c == ")":
                depth -= 1
            i += 1
        args = text[start:i - 1]
        # top-level named args
        parts = split_top_level(args)
        named = []
        for p in parts:
            p = p.strip()
            nm = re.match(r'(\w+)\s*=(?!=)', p)
            if nm:
                named.append(nm.group(1))
        if not named:
            continue
        # any overload accepting all these names?
        ok = False
        for _, params in decls[name]:
            if all(n in params for n in named):
                ok = True
                break
        if not ok:
            checked += 1
            problems.append(
                f"[args] {rel}: {name}(...) uses {sorted(set(named))} "
                f"but declarations are {[p for _, p in decls[name]][:3]}"
            )

print(f"checked call sites in {len(TARGETS)} files; {checked} suspicious call(s)")
if problems:
    print()
    for p in problems:
        print("  " + p)
    sys.exit(1)
print("OK - every named argument matches a declared parameter")