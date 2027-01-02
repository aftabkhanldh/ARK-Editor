#!/usr/bin/env python3
"""Heuristic missing-import detector for the Next-Gen files.

For every identifier used in a target file, decide whether it is
  * declared in the same file,
  * imported explicitly (or via alias),
  * covered by a wildcard import,
  * a local (val/var/fun/parameter/type-parameter),
  * or a name that some other file in the repo imports from the same package
    (i.e. a real library symbol).
Anything else is reported so a human can confirm it is a genuine missing import.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor")
ALL_KT = list(ROOT.rglob("*.kt"))

MODS = (r'(?:(?:public|internal|private|protected|open|abstract|sealed|data|enum|value|inline|'
        r'suspend|tailrec|operator|infix|annotation|const|lateinit|override|expect|actual|external|'
        r'companion|constructor|init|fun|interface|class|object)\s+)*')
DECL_RE = (r'^\s*(?:@\w+(?:\([^)]*\))?\s+)*' + MODS +
           r'(?:class|interface|object|fun|val|var|typealias)\s+(?:<[^>]*>\s*)?(\w+)')

# name -> packages that declare it (repo) and packages that import it (library index)
repo_decls = {}
lib_index = {}
file_imports = {}
for f in ALL_KT:
    text = f.read_text(errors="ignore")
    explicit = {}
    wildcards = set()
    for m in re.finditer(r'^import\s+([\w.]+)(?:\s+as\s+(\w+))?', text, re.M):
        path, alias = m.group(1), m.group(2)
        if path.endswith(".*"):
            wildcards.add(path[:-2])
            continue
        pkg, _, name = path.rpartition(".")
        explicit[alias or name] = path
        lib_index.setdefault(name, set()).add(pkg)
    file_imports[f] = (explicit, wildcards)
    for m in re.finditer(DECL_RE, text, re.M):
        pkg_m = re.search(r'^\s*package\s+([\w.]+)', text, re.M)
        pkg = pkg_m.group(1) if pkg_m else ""
        repo_decls.setdefault(m.group(1), set()).add(pkg)

# strip comments and strings for tokenising
def strip_code(text):
    """Blank out comments and string literals (Kotlin ${} templates aware)."""
    out = []
    i, n = 0, len(text)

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
            out.append(" ")
            continue
        if c == "'":
            j = i + 1
            if j < n and text[j] == "\\":
                j += 2
            else:
                j += 1
            if j < n and text[j] == "'":
                i = j + 1
                out.append(" ")
                continue
            i += 1
            continue
        out.append(c)
        i += 1
    return "".join(out)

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
    "ui/editor/EffectsGridPanel.kt",
    "ui/editor/PreviewEffectLayer.kt",
    "ui/editor/AutoSaveIndicator.kt",
    "ui/editor/EditorOverlayHost.kt",
    "ui/settings/ArkSettingsHub.kt",
    "ui/about/AboutScreen.kt",
]

KNOWN_STDLIB = {
    "String", "Int", "Long", "Float", "Double", "Boolean", "Unit", "Any", "Nothing", "List", "Set",
    "Map", "Pair", "Triple", "Array", "StringBuilder", "Sequence", "Iterable", "Collection", "MutableList",
    "MutableSet", "MutableMap", "Result", "Throwable", "Exception", "RuntimeException", "IllegalArgumentException",
    "IllegalStateException", "IndexOutOfBoundsException", "NumberFormatException", "ClassCastException",
    "T", "E", "K", "V", "R", "A", "B", "C",
}

report = []
for rel in TARGETS:
    f = ROOT / rel
    if not f.exists():
        report.append(f"[missing file] {rel}")
        continue
    text = f.read_text(errors="ignore")
    code = strip_code(text)
    explicit, wildcards = file_imports[f]

    declared_here = set(m.group(1) for m in re.finditer(DECL_RE, text, re.M))
    locals_ = set(re.findall(r'\b(?:val|var)\s+(\w+)', code))
    locals_ |= set(re.findall(r'\bfun\s+(?:<[^>]*>\s*)?(?:[\w.<>?]+\.)?(\w+)\s*\(', code))
    # parameters: crude — any "name:" inside a parameter list of a fun in this file
    for m in re.finditer(r'\bfun\s+\w+\s*\((.*?)\)\s*(?::|\{|$)', code, re.S):
        for pm in re.finditer(r'(\w+)\s*:', m.group(1)):
            locals_.add(pm.group(1))
    # lambda parameters / destructuring
    locals_ |= set(re.findall(r'\{\s*(\w+)\s*->', code))
    locals_ |= set(re.findall(r'\((\w+)\s*->', code))
    type_params = set()
    for m in re.finditer(r'<([A-Z][^<>]*)>', code):
        for part in m.group(1).split(","):
            pm = re.match(r'\s*(?:in |out )?(\w+)', part)
            if pm:
                type_params.add(pm.group(1))

    tokens = set(re.findall(r'\b([A-Za-z_]\w*)\b', code))
    unknown = []
    for tok in sorted(tokens):
        if tok in declared_here or tok in locals_ or tok in type_params or tok in KNOWN_STDLIB:
            continue
        if tok in explicit:
            continue
        if tok in ("if", "else", "when", "for", "while", "return", "val", "var", "fun", "class", "object",
                   "interface", "import", "package", "true", "false", "null", "this", "super", "is", "in",
                   "as", "by", "it", "get", "set", "init", "constructor", "companion", "enum", "sealed",
                   "data", "internal", "private", "public", "protected", "override", "open", "abstract",
                   "const", "lateinit", "suspend", "inline", "operator", "infix", "tailrec", "vararg",
                   "typealias", "where", "try", "catch", "finally", "throw", "break", "continue", "do"):
            continue
        covered = False
        for pkg in wildcards:
            if tok in repo_decls and pkg in repo_decls[tok]:
                covered = True
                break
            if tok in lib_index and pkg in lib_index[tok]:
                covered = True
                break
        if covered:
            continue
        # library symbol imported somewhere in the repo under the same simple name
        if tok in lib_index:
            continue
        if tok in repo_decls:
            continue
        unknown.append(tok)
    if unknown:
        report.append(f"[{rel}] possibly unimported: {', '.join(unknown)}")

print(f"scanned {len(TARGETS)} files")
if report:
    print()
    for line in report:
        print("  " + line)
    sys.exit(1)
print("OK - every identifier resolves to an import, a local, or a known library symbol")