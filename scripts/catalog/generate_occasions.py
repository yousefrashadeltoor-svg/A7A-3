#!/usr/bin/env python3
"""Validates the shipped occasion catalog and generates its Kotlin data and string resources.

The catalog is authored once, in both languages, in `assets-src/catalog/occasions.json`. Everything
downstream is generated so the two locales cannot drift and the Kotlin can never disagree with the
JSON:

    core/domain/.../occasions/OccasionCatalogData.kt   the typed catalog
    app/src/main/res/values/strings_occasions.xml      English names and descriptions
    app/src/main/res/values-ar/strings_occasions.xml   Arabic names and descriptions
    docs/catalog/occasions_report.md                   verification summary

Usage:
    python3 scripts/catalog/generate_occasions.py --check   # validate only (CI)
    python3 scripts/catalog/generate_occasions.py --write   # regenerate artefacts
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape, quoteattr

ROOT = Path(__file__).resolve().parents[2]
CATALOG = ROOT / "assets-src" / "catalog" / "occasions.json"
KOTLIN_OUT = ROOT / "core" / "domain" / "src" / "main" / "kotlin" / "com" / "dayflow" / "domain" / "occasions" / "OccasionCatalogData.kt"
STRINGS_EN = ROOT / "app" / "src" / "main" / "res" / "values" / "strings_occasions.xml"
STRINGS_AR = ROOT / "app" / "src" / "main" / "res" / "values-ar" / "strings_occasions.xml"
REPORT = ROOT / "docs" / "catalog" / "occasions_report.md"

LAYERS = {
    "EGYPT_NATIONAL", "ISLAMIC", "COPTIC_CHRISTIAN", "INTERNATIONAL_AWARENESS",
    "SEASONAL_CULTURAL", "ASTRONOMY", "PERSONAL", "GOVERNORATE",
}
CATEGORIES = {
    "NATIONAL_DAY", "REVOLUTION", "MILITARY_COMMEMORATION", "PROFESSIONAL_DAY", "FAMILY_DAY",
    "RELIGIOUS_FAST", "RELIGIOUS_FEAST", "RELIGIOUS_COMMEMORATION", "AGRICULTURAL", "CULTURAL",
    "SEASON", "AWARENESS", "ASTRONOMY", "GOVERNORATE_DAY", "PERSONAL",
}
IMPORTANCE = {"MAJOR", "STANDARD", "MINOR", "OBSERVANCE"}
VERIFICATION = {"VERIFIED", "PARTIAL", "UNVERIFIED"}
RULE_TYPES = {
    "fixed_gregorian", "fixed_hijri", "fixed_coptic", "monthly_hijri_days",
    "nth_weekday", "offset_from", "easter_based", "solar_term",
}
SOLAR_MARKERS = {"MARCH_EQUINOX", "JUNE_SOLSTICE", "SEPTEMBER_EQUINOX", "DECEMBER_SOLSTICE"}
ID_PATTERN = re.compile(r"^[a-z0-9_]+$")
TIME_PATTERN = re.compile(r"^([01]\d|2[0-3]):[0-5]\d$")


def load() -> dict:
    with CATALOG.open(encoding="utf-8") as handle:
        return json.load(handle)


def validate(catalog: dict) -> list[str]:
    problems: list[str] = []
    entries = catalog.get("entries", [])
    ids = [entry.get("id") for entry in entries]
    duplicates = {value for value in ids if ids.count(value) > 1}
    if duplicates:
        problems.append(f"duplicate ids: {sorted(duplicates)}")
    known = set(ids)

    for entry in entries:
        eid = entry.get("id", "<missing>")
        prefix = f"[{eid}]"
        if not ID_PATTERN.match(eid):
            problems.append(f"{prefix} id must be snake_case")
        if entry.get("layer") not in LAYERS:
            problems.append(f"{prefix} unknown layer {entry.get('layer')}")
        if entry.get("category") not in CATEGORIES:
            problems.append(f"{prefix} unknown category {entry.get('category')}")
        if entry.get("importance") not in IMPORTANCE:
            problems.append(f"{prefix} unknown importance {entry.get('importance')}")
        if entry.get("verification") not in VERIFICATION:
            problems.append(f"{prefix} unknown verification {entry.get('verification')}")

        rule = entry.get("rule") or {}
        if rule.get("type") not in RULE_TYPES:
            problems.append(f"{prefix} unknown rule type {rule.get('type')}")
        if rule.get("type") == "offset_from" and rule.get("anchorOccasionId") not in known:
            problems.append(f"{prefix} anchor {rule.get('anchorOccasionId')} is not in the catalog")
        if rule.get("type") == "solar_term" and rule.get("marker") not in SOLAR_MARKERS:
            problems.append(f"{prefix} unknown solar marker {rule.get('marker')}")
        until = entry.get("untilRule")
        if until and until.get("type") not in RULE_TYPES:
            problems.append(f"{prefix} unknown untilRule type {until.get('type')}")

        duration = entry.get("durationDays", 1)
        if until and duration != 1:
            problems.append(f"{prefix} cannot combine untilRule with durationDays")
        if not 1 <= duration <= 60:
            problems.append(f"{prefix} durationDays out of range: {duration}")

        for field in ("name", "description"):
            value = entry.get(field) or {}
            for locale in ("en", "ar"):
                text = (value.get(locale) or "").strip()
                if not text:
                    problems.append(f"{prefix} missing {field}.{locale}")
                if "TODO" in text or "Lorem" in text:
                    problems.append(f"{prefix} {field}.{locale} contains placeholder text")

        sources = entry.get("sources") or []
        if not sources:
            problems.append(f"{prefix} has no source")
        if entry.get("verification") == "VERIFIED" and not any(source.get("url") for source in sources):
            problems.append(f"{prefix} is VERIFIED but no source carries a URL")
        if entry.get("verification") == "UNVERIFIED" and entry.get("enabledByDefault"):
            problems.append(f"{prefix} is UNVERIFIED but enabled by default")

        notification = entry.get("notification") or {}
        for key in ("dayBeforeTime", "dayOfTime"):
            if key in notification and not TIME_PATTERN.match(notification[key]):
                problems.append(f"{prefix} {key} must be HH:MM")

        if entry.get("seasonKey") and not re.match(r"^[a-z0-9_]+$", entry["seasonKey"]):
            problems.append(f"{prefix} seasonKey must be snake_case")

    return problems


def kotlin_rule(rule: dict) -> str:
    kind = rule["type"]
    if kind == "fixed_gregorian":
        return f"OccasionRule.FixedGregorian(month = {rule['month']}, day = {rule['day']})"
    if kind == "fixed_hijri":
        return f"OccasionRule.FixedHijri(month = {rule['month']}, day = {rule['day']})"
    if kind == "fixed_coptic":
        return f"OccasionRule.FixedCoptic(month = {rule['month']}, day = {rule['day']})"
    if kind == "monthly_hijri_days":
        days = ", ".join(str(day) for day in rule["days"])
        return f"OccasionRule.MonthlyHijriDays(listOf({days}))"
    if kind == "nth_weekday":
        return (
            f"OccasionRule.NthWeekday(month = {rule['month']}, "
            f"dayOfWeek = DayOfWeek.{rule['dayOfWeek']}, ordinal = {rule['ordinal']})"
        )
    if kind == "offset_from":
        return f"OccasionRule.OffsetFrom(anchorOccasionId = \"{rule['anchorOccasionId']}\", days = {rule['days']})"
    if kind == "easter_based":
        return f"OccasionRule.EasterBased(church = Church.{rule['church']}, offsetDays = {rule['offsetDays']})"
    if kind == "solar_term":
        return f"OccasionRule.SolarTerm(marker = SolarMarker.{rule['marker']})"
    raise ValueError(f"unhandled rule type {kind}")


def render_kotlin(catalog: dict) -> str:
    lines = [
        "package com.dayflow.domain.occasions",
        "",
        "import java.time.DayOfWeek",
        "",
        "/**",
        " * GENERATED FILE — do not edit by hand.",
        " *",
        " * Source: assets-src/catalog/occasions.json",
        " * Generator: scripts/catalog/generate_occasions.py",
        " *",
        " * Display names and descriptions live in the string catalogue under `occasion.<id>.name` and",
        " * `occasion.<id>.description`, generated from the same source so the locales cannot drift.",
        " */",
        "public object OccasionCatalogData {",
        "",
        f'    public const val catalogVersion: String = "{catalog["catalogVersion"]}"',
        "",
        "    public val entries: List<OccasionDefinition> = listOf(",
    ]
    for entry in catalog["entries"]:
        notification = entry.get("notification") or {}
        leads = ", ".join(str(day) for day in notification.get("extraLeadDays", []))
        sources = entry.get("sources") or []
        source_expr = ", ".join(
            "OccasionSource(label = \"{label}\"{url}{retrieved})".format(
                label=source["label"].replace('"', '\\"'),
                url=f', url = "{source["url"]}"' if source.get("url") else ", url = null",
                retrieved=(
                    f', retrievedOn = "{source["retrievedOn"]}"'
                    if source.get("retrievedOn")
                    else ", retrievedOn = null"
                ),
            )
            for source in sources
        )
        lines.extend(
            [
                "        OccasionDefinition(",
                f'            id = "{entry["id"]}",',
                f'            layer = OccasionLayer.{entry["layer"]},',
                f'            category = OccasionCategory.{entry["category"]},',
                f'            rule = {kotlin_rule(entry["rule"])},',
            ]
        )
        if entry.get("untilRule"):
            lines.append(f'            untilRule = {kotlin_rule(entry["untilRule"])},')
        lines.extend(
            [
                f'            durationDays = {entry["durationDays"]},',
                f'            importance = Importance.{entry["importance"]},',
                f'            officialHoliday = {str(entry["officialHoliday"]).lower()},',
                f'            egyptDayOff = {str(entry["egyptDayOff"]).lower()},',
                f'            civilDecreeDate = {str(entry["civilDecreeDate"]).lower()},',
                f'            artworkKey = "{entry["artworkKey"]}",',
                (
                    f'            seasonKey = "{entry["seasonKey"]}",'
                    if entry.get("seasonKey")
                    else "            seasonKey = null,"
                ),
                f'            paletteKey = "{entry["paletteKey"]}",',
                "            notificationDefaults = OccasionNotificationDefaults(",
                f'                dayBeforeTime = "{notification.get("dayBeforeTime", "20:00")}",',
                f'                dayOfTime = "{notification.get("dayOfTime", "08:00")}",',
                f"                extraLeadDays = listOf({leads}),",
                f'                notifyOnLaterDays = {str(notification.get("notifyOnLaterDays", False)).lower()},',
                f'                exemptFromQuietHours = {str(notification.get("exemptFromQuietHours", False)).lower()},',
                "            ),",
                f"            sources = listOf({source_expr}),",
                f'            verification = VerificationStatus.{entry["verification"]},',
                f'            enabledByDefault = {str(entry["enabledByDefault"]).lower()},',
                "        ),",
            ]
        )
    lines.extend(["    )", "}", ""])
    return "\n".join(lines)


def render_strings(catalog: dict, locale: str) -> str:
    header = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- GENERATED from assets-src/catalog/occasions.json by scripts/catalog/generate_occasions.py -->",
        "<resources>",
    ]
    body = []
    for entry in catalog["entries"]:
        name = escape(entry["name"][locale])
        description = escape(entry["description"][locale])
        body.append(f"    <string name=\"occasion.{entry['id']}.name\">{name}</string>")
        body.append(f"    <string name=\"occasion.{entry['id']}.description\">{description}</string>")
    return "\n".join(header + body + ["</resources>", ""])


def render_report(catalog: dict) -> str:
    entries = catalog["entries"]
    by_layer: dict[str, int] = {}
    by_verification: dict[str, int] = {}
    for entry in entries:
        by_layer[entry["layer"]] = by_layer.get(entry["layer"], 0) + 1
        by_verification[entry["verification"]] = by_verification.get(entry["verification"], 0) + 1
    lines = [
        "# Occasion catalog report",
        "",
        f"Catalog version: `{catalog['catalogVersion']}`",
        "",
        f"- Entries: **{len(entries)}**",
        f"- Enabled by default: **{sum(1 for e in entries if e['enabledByDefault'])}**",
        f"- Official holidays: **{sum(1 for e in entries if e['officialHoliday'])}**",
        f"- Civil-decree dates (recognised by decree rather than derivation): **{sum(1 for e in entries if e['civilDecreeDate'])}**",
        "",
        "## By layer",
        "",
        *[f"- {layer}: {count}" for layer, count in sorted(by_layer.items())],
        "",
        "## By verification",
        "",
        *[f"- {status}: {count}" for status, count in sorted(by_verification.items())],
        "",
        "`UNVERIFIED` entries are disabled by default and listed here so nobody mistakes them for verified data.",
        "",
        "## Unverified entries",
        "",
    ]
    unverified = [entry for entry in entries if entry["verification"] == "UNVERIFIED"]
    if not unverified:
        lines.append("None.")
    else:
        for entry in unverified:
            lines.append(f"- `{entry['id']}` — {entry['name']['en']}: {entry['description']['en']}")
    lines.append("")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="validate without writing")
    parser.add_argument("--write", action="store_true", help="validate and regenerate artefacts")
    args = parser.parse_args()

    catalog = load()
    problems = validate(catalog)
    if problems:
        print("Occasion catalog validation failed:", file=sys.stderr)
        for problem in problems:
            print(f"  - {problem}", file=sys.stderr)
        return 1
    print(f"Occasion catalog OK: {len(catalog['entries'])} entries, schema {catalog['schemaVersion']}")

    if args.write:
        KOTLIN_OUT.parent.mkdir(parents=True, exist_ok=True)
        KOTLIN_OUT.write_text(render_kotlin(catalog), encoding="utf-8")
        STRINGS_EN.parent.mkdir(parents=True, exist_ok=True)
        STRINGS_AR.parent.mkdir(parents=True, exist_ok=True)
        STRINGS_EN.write_text(render_strings(catalog, "en"), encoding="utf-8")
        STRINGS_AR.write_text(render_strings(catalog, "ar"), encoding="utf-8")
        REPORT.parent.mkdir(parents=True, exist_ok=True)
        REPORT.write_text(render_report(catalog), encoding="utf-8")
        print(f"Wrote {KOTLIN_OUT.relative_to(ROOT)}")
        print(f"Wrote {STRINGS_EN.relative_to(ROOT)}")
        print(f"Wrote {STRINGS_AR.relative_to(ROOT)}")
        print(f"Wrote {REPORT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
