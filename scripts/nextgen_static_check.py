#!/usr/bin/env python3
"""Static sanity checks for the Next-Gen upgrade (no JDK/Gradle in the sandbox).

Checks
  1. Delimiter balance per Kotlin file (robust scanner: comments, strings,
     ${} templates, char literals).
  2. Every R.string / R.drawable / R.mipmap / R.xml / R.raw / R.font / R.color /
     R.dimen / R.style / R.array / R.integer / R.bool / R.plurals reference resolves.
  3. Every `import com.ruakstudio.arkeditor...` resolves to a real declaration
     (top-level, nested, wildcard and extension functions included).
  4. A list of Next-Gen symbols that must exist.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(".")
SRC = ROOT / "app/src/main/java"
RES = ROOT / "app/src/main/res"

# ---------------------------------------------------------------- resources #
res_names = {}
for folder in RES.iterdir():
    if not folder.is_dir():
        continue
    kind = folder.name.split("-")[0]
    for f in folder.iterdir():
        if f.is_file():
            res_names.setdefault(kind, set()).add(f.stem)
for xml in RES.glob("values*/*.xml"):
    text = xml.read_text(errors="ignore")
    for tag in ("string", "color", "style", "dimen", "integer", "bool", "array", "plurals", "attr"):
        for m in re.finditer(r'<%s\s+name="([^"]+)"' % tag, text):
            res_names.setdefault(tag, set()).add(m.group(1))

# ------------------------------------------------------------- declarations #
MODS = (r'(?:(?:public|internal|private|protected|open|abstract|sealed|data|enum|value|inline|'
        r'suspend|tailrec|operator|infix|annotation|const|lateinit|override|expect|actual|external|'
        r'companion|constructor|init|fun|interface|class|object)\s+)*')
DECL_RE = (r'^\s*(?:@\w+(?:\([^)]*\))?\s+)*' + MODS +
           r'(?:class|interface|object|fun|val|var|typealias)\s+(?:<[^>]*>\s*)?(\w+)')
EXT_RE = (r'^\s*(?:@\w+\s+)*' + MODS +
          r'fun\s+(?:<[^>]*>\s*)?[\w.<>?]+\.(\w+)\s*\(')

decls = {}
file_by_path = {}
kt_files = list(SRC.rglob("*.kt")) + list(ROOT.glob("app/src/test/**/*.kt"))
for f in kt_files:
    text = f.read_text(errors="ignore")
    pkg_m = re.search(r'^\s*package\s+([\w.]+)', text, re.M)
    pkg = pkg_m.group(1) if pkg_m else ""
    names = decls.setdefault(pkg, set())
    for m in re.finditer(DECL_RE, text, re.M):
        names.add(m.group(1))
    for m in re.finditer(EXT_RE, text, re.M):
        names.add(m.group(1))
    file_by_path[f] = text

problems = []


# ------------------------------------------------------------------ balance #
def scan_delims(text):
    i, n = 0, len(text)
    depth = {"{": 0, "(": 0, "[": 0}
    pairs = {"}": "{", ")": "(", "]": "["}

    def skip_string(i):
        if text.startswith('"""', i):
            j = text.find('"""', i + 3)
            return n if j < 0 else j + 3
        i += 1
        while i < n:
            c = text[i]
            if c == "\\":
                i += 2
                continue
            if c == '"':
                return i + 1
            if c == "$" and i + 1 < n and text[i + 1] == "{":
                i = skip_template(i + 2)
                continue
            i += 1
        return n

    def skip_template(i):
        level = 1
        while i < n:
            c = text[i]
            if c == "/" and i + 1 < n and text[i + 1] == "/":
                j = text.find("\n", i)
                i = n if j < 0 else j
                continue
            if c == "/" and i + 1 < n and text[i + 1] == "*":
                j = text.find("*/", i + 2)
                i = n if j < 0 else j + 2
                continue
            if c == '"':
                i = skip_string(i)
                continue
            if c == "'":
                j = i + 1
                if j < n and text[j] == "\\":
                    j += 2
                else:
                    j += 1
                if j < n and text[j] == "'":
                    i = j + 1
                    continue
                i += 1
                continue
            if c == "{":
                level += 1
            elif c == "}":
                level -= 1
                if level == 0:
                    return i + 1
            i += 1
        return n

    while i < n:
        c = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if c == "/" and nxt == "/":
            j = text.find("\n", i)
            i = n if j < 0 else j
            continue
        if c == "/" and nxt == "*":
            j = text.find("*/", i + 2)
            i = n if j < 0 else j + 2
            continue
        if c == '"':
            i = skip_string(i)
            continue
        if c == "'":
            j = i + 1
            if j < n and text[j] == "\\":
                j += 2
            else:
                j += 1
            if j < n and text[j] == "'":
                i = j + 1
                continue
            i += 1
            continue
        if c in depth:
            depth[c] += 1
        elif c in pairs:
            depth[pairs[c]] -= 1
        i += 1
    return depth


for f, text in file_by_path.items():
    d = scan_delims(text)
    if any(v != 0 for v in d.values()):
        problems.append(f"[balance] {f}: {d}")

# ------------------------------------------------------------- R references #
r_refs = {}
for f, text in file_by_path.items():
    for m in re.finditer(
        r'\bR\.(string|drawable|mipmap|xml|raw|font|color|dimen|style|array|integer|bool|plurals|id|layout|anim|menu)\.(\w+)',
        text,
    ):
        r_refs.setdefault((m.group(1), m.group(2)), set()).add(str(f))
for (kind, name), files in sorted(r_refs.items()):
    if name not in res_names.get(kind, set()):
        problems.append(f"[res] R.{kind}.{name} missing  (used in {len(files)} file(s), e.g. {sorted(files)[0]})")

# ------------------------------------------------------------------ imports #
ark_imports = {}
for f, text in file_by_path.items():
    for m in re.finditer(r'^import\s+(com\.ruakstudio\.arkeditor[\w.]+)', text, re.M):
        ark_imports.setdefault(m.group(1), set()).add(str(f))

for imp, files in sorted(ark_imports.items()):
    if imp.endswith(".*"):
        pkg = imp[:-2]
        if pkg in decls or any(k.startswith(pkg + ".") for k in decls):
            continue
        problems.append(f"[import] wildcard {imp} unresolved (used in {sorted(files)[0]})")
        continue
    parts = imp.split(".")
    ok = parts[-1] in decls.get(".".join(parts[:-1]), set())
    if not ok:
        for cut in range(len(parts) - 1, 1, -1):
            pkg = ".".join(parts[:cut])
            rest = parts[cut:]
            if rest[0] in decls.get(pkg, set()):
                leaf = rest[-1]
                if leaf in decls.get(pkg, set()) or any(leaf in v for k, v in decls.items() if k.startswith(pkg)):
                    ok = True
                    break
    if not ok:
        problems.append(f"[import] {imp} unresolved (used in {sorted(files)[0]})")

# ------------------------------------------------------------ symbol checks #
EXPECTED = [
    ("com.ruakstudio.arkeditor.ui.glass", "liquidGlass"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidGlassCard"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidPill"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidBadge"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidSegmented"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidToggleRow"),
    ("com.ruakstudio.arkeditor.ui.glass", "DockScrim"),
    ("com.ruakstudio.arkeditor.ui.glass", "AnimatedGlassBorder"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiquidGlassMetrics"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiveCanvasHost"),
    ("com.ruakstudio.arkeditor.ui.glass", "EditorAmbientEdges"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiveCanvasControls"),
    ("com.ruakstudio.arkeditor.ui.glass", "LiveEngineBackground"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassChip"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassSlider"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassButton"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassIconButton"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassSurface"),
    ("com.ruakstudio.arkeditor.ui.glass", "GlassSheet"),
    ("com.ruakstudio.arkeditor.ui.glass", "arkPressable"),
    ("com.ruakstudio.arkeditor.ui.brand", "ArkBrandLogo"),
    ("com.ruakstudio.arkeditor.ui.splash", "ArkSplashScreen"),
    ("com.ruakstudio.arkeditor.ui.home", "ArkHomeScreen"),
    ("com.ruakstudio.arkeditor.ui.themelab", "ThemeLabScreen"),
    ("com.ruakstudio.arkeditor.ui.developer", "DeveloperScreen"),
    ("com.ruakstudio.arkeditor.ui.prompthub", "PromptHubScreen"),
    ("com.ruakstudio.arkeditor.ui.templates", "TemplatesScreen"),
    ("com.ruakstudio.arkeditor.ui.pro", "ProComingSoonSheet"),
    ("com.ruakstudio.arkeditor.ui.editor", "NextGenEffectsPanel"),
    ("com.ruakstudio.arkeditor.ui.theme", "LocalArkTheme"),
    ("com.ruakstudio.arkeditor.ui.theme", "ClearCutTheme"),
    ("com.ruakstudio.arkeditor.ui.theme", "ArkThemeCatalog"),
    ("com.ruakstudio.arkeditor.ui.theme", "ArkThemeSpec"),
    ("com.ruakstudio.arkeditor.ui.theme", "ArkRuntimeTheme"),
    ("com.ruakstudio.arkeditor.ui.theme", "ArkFonts"),
    ("com.ruakstudio.arkeditor.ui.theme", "ClearCutAccents"),
    ("com.ruakstudio.arkeditor.ui.theme", "LocalClearCutColors"),
    ("com.ruakstudio.arkeditor.engine", "ArkTemplateLibrary"),
    ("com.ruakstudio.arkeditor.engine", "ProjectAutoSave"),
    ("com.ruakstudio.arkeditor.engine.db", "ProjectDao"),
    ("com.ruakstudio.arkeditor.engine", "ArkBuiltInTemplate"),
    ("com.ruakstudio.arkeditor.engine", "ArkTemplateSlot"),
    ("com.ruakstudio.arkeditor.engine", "ArkTemplateText"),
    ("com.ruakstudio.arkeditor.model", "TransitionType"),
    ("com.ruakstudio.arkeditor.model", "EffectType"),
    ("com.ruakstudio.arkeditor.model", "EffectCategory"),
    ("com.ruakstudio.arkeditor.model", "AspectRatio"),
    ("com.ruakstudio.arkeditor.model", "Clip"),
    ("com.ruakstudio.arkeditor.model", "TrackedObject"),
    ("com.ruakstudio.arkeditor.model", "Effect"),
    ("com.ruakstudio.arkeditor.engine", "AppearanceMode"),
    ("com.ruakstudio.arkeditor.engine", "ArkLiveEngine"),
    ("com.ruakstudio.arkeditor.engine", "ArkLiveQuality"),
    ("com.ruakstudio.arkeditor.engine", "AppSettings"),
    ("com.ruakstudio.arkeditor.engine", "SettingsRepository"),
]
for pkg, name in EXPECTED:
    if name not in decls.get(pkg, set()):
        problems.append(f"[symbol] {pkg}.{name} not declared")

print(f"checked {len(file_by_path)} kotlin files, {len(r_refs)} R references, {len(ark_imports)} ark imports")
if problems:
    print(f"\n{len(problems)} problem(s):")
    for p in problems:
        print("  " + p)
    sys.exit(1)
print("OK - no static problems found")