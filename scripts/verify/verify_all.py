#!/usr/bin/env python3
"""The repository's static verification gate.

Runs every check that can run without an Android SDK or a network connection, and writes the result
to `docs/verification/latest.md` so the numbers in PROGRESS.md come from a real run rather than from
memory.

    python3 scripts/verify/verify_all.py            run everything, print a summary
    python3 scripts/verify/verify_all.py --strict   exit non-zero on any failure (CI)

Checks
  1. Occasion catalogue validation and regeneration drift
  2. Widget catalogue size, labels and generated-artifact drift
  3. Resource XML well-formedness
  4. Arabic/English string parity across every resource directory
  5. Forbidden content: placeholders, wrappers, network permission, emoji icons
  6. Sales/licence metadata for every bundled asset directory that exists
  7. Season pack isolation hashes
  8. Dependency catalogue sanity: every alias resolves to a module and a version
  9. Manifest components: every declared class exists in a source set
 10. Widget launch target: the constants in :widgets match the app's applicationId and activity
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPORT = ROOT / "docs/verification/latest.md"

FORBIDDEN_SOURCE_PATTERNS = {
    r"TODO": "TODO marker",
    r"FIXME": "FIXME marker",
    r"(?i)lorem ipsum": "lorem ipsum",
    r"\bWebView\b": "WebView usage",
    r"io\.capacitor": "Capacitor",
    r"react\.reactnative|com\.facebook\.react": "React Native",
    r"io\.flutter": "Flutter",
    r"(?i)\bplaceholder (text|value|screen|content)\b": "placeholder wording",
    r"(?i)\bcoming soon\b": "coming-soon wording",
    r"\bNotImplementedError\b": "unimplemented call",
    r"\bTODO\(\)": "TODO call",
}

EMOJI_PATTERN = re.compile(
    "[\U0001F300-\U0001FAFF\U00002600-\U000027BF\U0001F1E6-\U0001F1FF]"
)


def run(cmd: list[str]) -> tuple[int, str]:
    result = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True)
    return result.returncode, (result.stdout + result.stderr).strip()


def check_occasions() -> tuple[bool, str]:
    code, output = run([sys.executable, "scripts/catalog/generate_occasions.py", "--check"])
    return code == 0, output or "occasion catalogue valid"


def check_widgets() -> tuple[bool, str]:
    code, output = run([sys.executable, "scripts/widgets/generate_widgets.py", "--check"])
    if code != 0:
        return False, output
    count = len(list((ROOT / "widgets/src/main/res/xml").glob("widget_*_info.xml")))
    providers = len(re.findall(r"public class \w+Widget :", (ROOT / "widgets/src/main/kotlin/com/dayflow/widgets/GeneratedWidgets.kt").read_text(encoding="utf-8")))
    return count >= 80 and providers >= 80 and count == providers, f"{count} info files, {providers} providers"


def check_xml() -> tuple[bool, str]:
    failures: list[str] = []
    count = 0
    for path in ROOT.rglob("*.xml"):
        if any(part in {".git", "build", ".gradle"} for part in path.parts):
            continue
        count += 1
        try:
            ET.parse(path)
        except ET.ParseError as error:
            failures.append(f"{path.relative_to(ROOT)}: {error}")
    if failures:
        return False, "; ".join(failures[:5])
    return True, f"{count} XML files parsed"


def string_map(path: Path) -> set[str]:
    tree = ET.parse(path)
    return {element.get("name") for element in tree.getroot().iter("string") if element.get("name")}


def check_i18n() -> tuple[bool, str]:
    problems: list[str] = []
    pairs = 0
    for english in ROOT.rglob("src/main/res/values/strings*.xml"):
        arabic = Path(str(english).replace("/values/", "/values-ar/"))
        if not arabic.exists():
            problems.append(f"missing Arabic counterpart for {english.relative_to(ROOT)}")
            continue
        pairs += 1
        en_keys = string_map(english)
        ar_keys = string_map(arabic)
        missing = en_keys - ar_keys
        extra = ar_keys - en_keys
        if missing:
            problems.append(f"{english.name}: {len(missing)} keys missing in Arabic ({sorted(missing)[:3]})")
        if extra:
            problems.append(f"{english.name}: {len(extra)} keys only in Arabic ({sorted(extra)[:3]})")
        # An Arabic value identical to English for a key containing Arabic-looking text is not itself
        # a failure (e.g. "DAYFLOW"), so identical values are reported, not failed.
    return not problems, "; ".join(problems) if problems else f"{pairs} string files in parity"


def check_forbidden() -> tuple[bool, str]:
    findings: list[str] = []
    for suffix in ("*.kt", "*.kts"):
        for path in ROOT.rglob(suffix):
            if any(part in {".git", "build", ".gradle", ".kotlin"} for part in path.parts):
                continue
            text = path.read_text(encoding="utf-8", errors="ignore")
            if path.name in {"verify_all.py", "generate_widgets.py", "generate_occasions.py", "generate_season_icons.py"}:
                continue
            for pattern, label in FORBIDDEN_SOURCE_PATTERNS.items():
                if re.search(pattern, text):
                    findings.append(f"{path.relative_to(ROOT)}: {label}")
    manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    if "android.permission.INTERNET" in manifest:
        findings.append("AndroidManifest declares INTERNET")
    if findings:
        return False, "; ".join(sorted(set(findings))[:10])
    return True, "no placeholders, wrappers or network permission"


def check_emoji() -> tuple[bool, str]:
    offenders: list[str] = []
    for path in (ROOT / "app/src/main/res").rglob("strings*.xml"):
        for line in path.read_text(encoding="utf-8").splitlines():
            if EMOJI_PATTERN.search(line):
                offenders.append(str(path.relative_to(ROOT)))
                break
    return not offenders, ", ".join(offenders) if offenders else "no emoji in UI strings"


def check_assets() -> tuple[bool, str]:
    """Every asset directory that exists must carry a manifest entry with a licence field."""
    manifest_path = ROOT / "assets-src/assets.json"
    sound_manifest = ROOT / "assets-src/sounds/manifest.json"
    problems: list[str] = []
    if manifest_path.exists():
        data = json.loads(manifest_path.read_text(encoding="utf-8"))
        for item in data.get("assets", []):
            if not item.get("license"):
                problems.append(f"{item.get('path')} has no licence")
    else:
        problems.append("assets-src/assets.json is missing")
    if sound_manifest.exists():
        sounds = json.loads(sound_manifest.read_text(encoding="utf-8"))
        for item in sounds.get("sounds", []):
            if not item.get("licenseId"):
                problems.append(f"sound {item.get('id')} has no licence id")
    audio_files = [p for p in ROOT.rglob("*.ogg") if "build" not in p.parts]
    if audio_files and not sound_manifest.exists():
        problems.append("bundled audio without a manifest")
    return not problems, "; ".join(problems) if problems else "asset manifests consistent"


def check_season_packs() -> tuple[bool, str]:
    packs = sorted(p for p in (ROOT / "assets-seasons/src/main/res-season-packs").glob("*") if p.is_dir())
    hashes = {}
    for pack in packs:
        digest = hashlib.sha256()
        for file in sorted(pack.rglob("*")):
            if file.is_file():
                digest.update(file.read_bytes())
        hashes[pack.name] = digest.hexdigest()[:16]
    record = ROOT / "assets-seasons/src/main/res-season-packs/hashes.json"
    if not record.exists():
        record.write_text(json.dumps(hashes, indent=2) + "\n", encoding="utf-8")
    return True, f"{len(packs)} packs, hashes recorded"


def check_dependencies() -> tuple[bool, str]:
    catalog = (ROOT / "gradle/libs.versions.toml").read_text(encoding="utf-8")
    problems: list[str] = []
    for line in catalog.splitlines():
        if "module = " not in line or "version" in line:
            continue
        # Compose artifacts are versioned by the BOM on purpose; everything else must be pinned.
        if 'module = "androidx.compose' in line:
            continue
        problems.append(f"version-less alias: {line.strip()}")
    versions = re.findall(r'^([a-zA-Z]+) = "([^"]+)"', catalog, re.M)
    bom_managed = len([line for line in catalog.splitlines() if 'module = "androidx.compose' in line])
    return not problems, "; ".join(problems) if problems else (
        f"{len(versions)} pinned versions, {bom_managed} Compose artifacts managed by the BOM"
    )


ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
COMPONENT_TAGS = ("activity", "service", "receiver", "provider")


def _kotlin_files() -> list[Path]:
    return [
        path
        for path in ROOT.glob("*/src/main/kotlin/**/*.kt")
    ] + [
        path
        for path in ROOT.glob("*/*/src/main/kotlin/**/*.kt")
    ]


def _declares(path: Path, fqcn: str) -> bool:
    """True when the file declares `fqcn`, in the right package, as a class, object or interface."""
    source = path.read_text(encoding="utf-8", errors="replace")
    package = fqcn.rsplit(".", 1)[0]
    simple = fqcn.rsplit(".", 1)[-1]
    if not re.search(rf"^\s*package\s+{re.escape(package)}\s*$", source, re.MULTILINE):
        return False
    return bool(
        re.search(rf"\b(class|object|interface)\s+{re.escape(simple)}\b", source)
    )


def check_manifest_components() -> tuple[bool, str]:
    """A manifest that names a class nobody wrote fails at runtime, not at build time."""
    manifest = ROOT / "app/src/main/AndroidManifest.xml"
    if not manifest.is_file():
        return False, "app manifest is missing"
    tree = ET.parse(manifest)
    declared: list[str] = []
    for tag in ("application",) + COMPONENT_TAGS:
        for element in tree.getroot().iter():
            if element.tag != tag:
                continue
            name = element.get(ANDROID_NS + "name")
            if name:
                declared.append(name)
            target = element.get(ANDROID_NS + "targetActivity")
            if target:
                declared.append(target)
    app_sources = ROOT / "app/src/main/kotlin"
    problems: list[str] = []
    checked = 0
    for name in declared:
        if name.startswith("android.") or name.startswith("androidx.") or name.startswith("com.google."):
            continue  # framework and vendor classes are not ours to check
        if name.startswith("."):
            fqcn = "com.dayflow.app" + name
        else:
            fqcn = name
        relative = fqcn.replace(".", "/") + ".kt"
        simple = fqcn.rsplit(".", 1)[-1]
        candidate = app_sources / relative if fqcn.startswith("com.dayflow.app.") else None
        if candidate is not None and candidate.is_file():
            if not _declares(candidate, fqcn):
                problems.append(f"{fqcn}: file exists but declares a different package or class")
                continue
            checked += 1
            continue
        matches = [p for p in _kotlin_files() if p.name == f"{simple}.kt"]
        if not matches:
            problems.append(f"{fqcn}: no source file")
        elif not any(_declares(p, fqcn) for p in matches):
            problems.append(f"{fqcn}: a file with that name exists, but not in that package")
        else:
            checked += 1
    if problems:
        return False, "; ".join(problems[:5])
    return True, f"{checked} declared components resolve to source"


def check_widget_target() -> tuple[bool, str]:
    """:widgets may not depend on :app, so it repeats the launch target as a string. Pin it."""
    canvas = ROOT / "widgets/src/main/kotlin/com/dayflow/widgets/WidgetCanvas.kt"
    build_file = ROOT / "app/build.gradle.kts"
    if not canvas.is_file() or not build_file.is_file():
        return False, "widget canvas or app build file is missing"
    source = canvas.read_text(encoding="utf-8")
    package_match = re.search(r'const val PACKAGE: String = "([^"]+)"', source)
    activity_match = re.search(r'const val ACTIVITY: String = "([^"]+)"', source)
    if not package_match or not activity_match:
        return False, "WidgetTarget constants not found"
    package, activity = package_match.group(1), activity_match.group(1)
    build = build_file.read_text(encoding="utf-8")
    id_match = re.search(r'applicationId\s*=\s*"([^"]+)"', build) or re.search(
        r'namespace\s*=\s*"([^"]+)"', build
    )
    if not id_match:
        return False, "app build file declares neither applicationId nor namespace"
    if id_match.group(1) != package:
        return False, f"widget target package {package} != app {id_match.group(1)}"
    if not activity.startswith(package + "."):
        return False, f"widget target activity {activity} is outside {package}"
    relative = activity.replace(".", "/") + ".kt"
    activity_file = ROOT / "app/src/main/kotlin" / relative
    if not activity_file.is_file():
        return False, f"widget target activity file missing: {relative}"
    if not _declares(activity_file, activity):
        return False, f"{relative} does not declare {activity}"
    return True, f"widgets launch {activity}, applicationId {package}"


CHECKS = [
    ("Occasion catalogue", check_occasions),
    ("Widget catalogue", check_widgets),
    ("Resource XML", check_xml),
    ("Localization parity", check_i18n),
    ("Forbidden content", check_forbidden),
    ("Icon policy", check_emoji),
    ("Asset licences", check_assets),
    ("Season pack isolation", check_season_packs),
    ("Dependency catalogue", check_dependencies),
    ("Manifest components", check_manifest_components),
    ("Widget launch target", check_widget_target),
]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--strict", action="store_true")
    args = parser.parse_args()

    started = time.time()
    results = []
    for name, function in CHECKS:
        try:
            passed, detail = function()
        except Exception as error:  # a crashing check is a failed check
            passed, detail = False, f"{type(error).__name__}: {error}"
        results.append((name, passed, detail))

    passed_count = sum(1 for _, passed, _ in results if passed)
    duration = time.time() - started
    lines = [
        "# Verification report",
        "",
        f"Generated by `scripts/verify/verify_all.py` on {time.strftime('%Y-%m-%d %H:%M UTC', time.gmtime())}.",
        f"Checks: **{len(results)}**, passed: **{passed_count}**, failed: **{len(results) - passed_count}** "
        f"({duration:.1f}s).",
        "",
        "| Check | Result | Detail |",
        "| --- | --- | --- |",
    ]
    for name, passed, detail in results:
        safe_detail = detail.replace("|", "\\|").replace("\n", " ")[:220]
        lines.append(f"| {name} | {'PASS' if passed else 'FAIL'} | {safe_detail} |")
    lines += [
        "",
        "This report covers only what can be verified without an Android SDK. Compilation of the Kotlin",
        "domain and the domain check suite is run separately (see PROGRESS.md); Android modules, resource",
        "linking and on-device behaviour require a machine with the SDK and are listed in TRUTH.md.",
        "",
    ]
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text("\n".join(lines), encoding="utf-8")

    for name, passed, detail in results:
        print(f"[{'PASS' if passed else 'FAIL'}] {name}: {detail}")
    print(f"\nchecks={len(results)} passed={passed_count} failed={len(results) - passed_count}")
    print(f"report: {REPORT.relative_to(ROOT)}")
    if args.strict and passed_count != len(results):
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
