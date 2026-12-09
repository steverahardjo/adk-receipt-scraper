#!/usr/bin/env python3
"""Generate Compose ImageVectors from the brand SVGs in `design/brand/`.

Compose Multiplatform cannot render arbitrary SVG at runtime, so brand artwork is compiled into
ImageVectors. The SVGs stay the source of truth — edit them and re-run this script.

Supported SVG subset: `<rect>` and `<path>`, solid `fill`/`stroke`, and `transform="rotate(a cx cy)"`
on individual shapes. Filters, gradients, text and nested transforms would need extra handling.

Outputs:
    shared/src/designsystem/SakuLogoMark.kt      the mark + backdrop watermark, per theme
    shared/src/designsystem/SakuBrandIcons.kt    sign-in providers and the Saku AI mark

Usage:
    python3 tools/generate-brand-assets.py
"""
from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOGO_OUT = ROOT / "shared/src/designsystem/SakuLogoMark.kt"
BRAND_OUT = ROOT / "shared/src/designsystem/SakuBrandIcons.kt"

# Kotlin property name -> (svg file, doc comment)
LOGO_SOURCES: dict[str, tuple[Path, str]] = {
    "MarkDark": ("design/brand/saku-logo.svg", "brand mark on obsidian"),
    "MarkLight": ("design/brand/saku-logo-light.svg", "brand mark on porcelain"),
    "WatermarkDark": ("design/brand/saku-logo-watermark.svg", "oversized welcome backdrop, dark"),
    "WatermarkLight": ("design/brand/saku-logo-watermark-light.svg", "oversized welcome backdrop, light"),
}

BRAND_SOURCES: dict[str, tuple[Path, str]] = {
    "GitHub": ("design/brand/provider-github.svg", "GitHub sign-in mark"),
    "Google": ("design/brand/provider-google.svg", "Google sign-in mark (brand colours)"),
    "Gemini": (
        "design/brand/provider-gemini.svg",
        "Gemini mark for Saku AI — monochrome, so `Icon(tint = ...)` can colour it",
    ),
}

SVG_NS = "{http://www.w3.org/2000/svg}"
ROTATE_RE = re.compile(r"rotate\(\s*(-?[\d.]+)(?:[\s,]+(-?[\d.]+)[\s,]+(-?[\d.]+))?\s*\)")


def num(value: str | None, default: float = 0.0) -> float:
    if value is None:
        return default
    return float(re.sub(r"(px|dp)$", "", value.strip()))


def fnum(value: float) -> str:
    return f"{value:g}"


def color_literal(value: str) -> str:
    """SVG fill -> Compose Color. `currentColor` becomes black so `Icon(tint = ...)` recolours it."""
    text = value.strip()
    if text in ("currentColor", "none", ""):
        return "Color.Black"
    hex_digits = text.lstrip("#")
    if len(hex_digits) == 3:
        hex_digits = "".join(ch * 2 for ch in hex_digits)
    if len(hex_digits) == 6:
        return f"Color(0xFF{hex_digits.upper()})"
    if len(hex_digits) == 8:  # #RRGGBBAA
        rr, gg, bb, aa = hex_digits[0:2], hex_digits[2:4], hex_digits[4:6], hex_digits[6:8]
        return f"Color(0x{aa.upper()}{rr.upper()}{gg.upper()}{bb.upper()})"
    raise ValueError(f"unsupported colour: {value}")


def rounded_rect_path(x: float, y: float, w: float, h: float, rx: float, ry: float) -> str:
    parts = [
        f"M {fnum(x + rx)} {fnum(y)}",
        f"H {fnum(x + w - rx)}",
        f"A {fnum(rx)} {fnum(ry)} 0 0 1 {fnum(x + w)} {fnum(y + ry)}",
        f"V {fnum(y + h - ry)}",
        f"A {fnum(rx)} {fnum(ry)} 0 0 1 {fnum(x + w - rx)} {fnum(y + h)}",
        f"H {fnum(x + rx)}",
        f"A {fnum(rx)} {fnum(ry)} 0 0 1 {fnum(x)} {fnum(y + h - ry)}",
        f"V {fnum(y + ry)}",
        f"A {fnum(rx)} {fnum(ry)} 0 0 1 {fnum(x + rx)} {fnum(y)}",
        "Z",
    ]
    return " ".join(parts)


def parse_shapes(svg_path: Path) -> tuple[float, float, list[dict[str, object]]]:
    """Returns (viewportWidth, viewportHeight, shapes) with the viewBox origin normalised away."""
    root = ET.parse(svg_path).getroot()
    view_box = root.get("viewBox") or "0 0 24 24"
    min_x, min_y, width, height = (num(v) for v in view_box.replace(",", " ").split())

    shapes: list[dict[str, object]] = []
    for element in root.iter():
        tag = element.tag.replace(SVG_NS, "")
        if tag not in ("rect", "path"):
            continue

        transform = element.get("transform") or ""
        match = ROTATE_RE.search(transform)
        rotation = num(match.group(1)) if match else 0.0
        pivot = (num(match.group(2)), num(match.group(3))) if match and match.group(2) else (0.0, 0.0)

        fill = element.get("fill")
        if fill is None:
            # No fill attribute: rects default to black, paths inherit the parent's colour.
            fill = "#000000"

        if tag == "rect":
            x = num(element.get("x")) - min_x
            y = num(element.get("y")) - min_y
            w, h = num(element.get("width")), num(element.get("height"))
            rx = num(element.get("rx"), 0.0)
            ry = num(element.get("ry"), rx)
            path = rounded_rect_path(x, y, w, h, rx, ry)
        else:
            path = element.get("d") or ""
            # Paths are authored in the same coordinate space as the viewBox; shift by the origin.
            if min_x or min_y:
                raise ValueError("path shifting is not implemented; keep the viewBox origin at 0 0")

        stroke = element.get("stroke")
        stroke_width = num(element.get("stroke-width"), 0.0)
        shapes.append(
            dict(
                path=path,
                fill=fill,
                stroke=stroke,
                strokeWidth=stroke_width,
                rotation=rotation,
                pivotX=pivot[0] - min_x,
                pivotY=pivot[1] - min_y,
            )
        )
    return width, height, shapes


def emit_image_vector(
    name: str,
    svg_path: Path,
    doc: str,
    indent: str = "    ",
    object_name: str = "SakuLogoMark",
) -> list[str]:
    width, height, shapes = parse_shapes(svg_path)
    lines = [
        f"{indent}/** {doc} — `{svg_path.as_posix()}` */",
        f"{indent}val {name}: ImageVector by lazy {{",
        f"{indent}    ImageVector.Builder(",
        f'{indent}        name = "{object_name}.{name}",',
        f"{indent}        defaultWidth = 48.dp,",
        f"{indent}        defaultHeight = 48.dp,",
        f"{indent}        viewportWidth = {fnum(width)}f,",
        f"{indent}        viewportHeight = {fnum(height)}f,",
        f"{indent}    ).let {{ builder ->",
    ]
    for shape in shapes:
        rotation = float(shape["rotation"])
        if rotation:
            lines.append(
                f"{indent}        builder.addGroup("
                f"rotate = {fnum(rotation)}f, "
                f"pivotX = {fnum(float(shape['pivotX']))}f, "
                f"pivotY = {fnum(float(shape['pivotY']))}f)"
            )
        lines += [
            f"{indent}        builder.addPath(",
            f'{indent}            pathData = addPathNodes("{shape["path"]}"),',
            f"{indent}            fill = SolidColor({color_literal(str(shape['fill']))}),",
        ]
        if shape["stroke"]:
            lines += [
                f"{indent}            stroke = SolidColor({color_literal(str(shape['stroke']))}),",
                f"{indent}            strokeLineWidth = {fnum(float(shape['strokeWidth']))}f,",
            ]
        lines.append(f"{indent}        )")
        if rotation:
            lines.append(f"{indent}        builder.clearGroup()")
    lines += [
        f"{indent}        builder.build()",
        f"{indent}    }}",
        f"{indent}}}",
        "",
    ]
    return lines


def write_logo_mark() -> None:
    lines = [
        "// Generated by tools/generate-brand-assets.py — do not edit by hand.",
        "// Source of truth: design/brand/saku-logo*.svg",
        "package sjrah.saku.designsystem",
        "",
        "import androidx.compose.ui.graphics.Color",
        "import androidx.compose.ui.graphics.SolidColor",
        "import androidx.compose.ui.graphics.vector.ImageVector",
        "import androidx.compose.ui.graphics.vector.addPathNodes",
        "import androidx.compose.ui.unit.dp",
        "",
        "/** The Saku brand mark and its oversized welcome backdrop. */",
        "object SakuLogoMark {",
    ]
    for name, (path, doc) in LOGO_SOURCES.items():
        lines += emit_image_vector(name, ROOT / path, doc)
    lines += [
        "    /** Picks the variant that stays legible on the current surface. */",
        "    fun forDarkSurface(dark: Boolean): ImageVector = if (dark) MarkDark else MarkLight",
        "",
        "    /** Oversized, cropped mark used behind the welcome page content. */",
        "    fun watermarkForDarkSurface(dark: Boolean): ImageVector =",
        "        if (dark) WatermarkDark else WatermarkLight",
        "}",
        "",
    ]
    LOGO_OUT.write_text("\n".join(lines))
    print(f"wrote {LOGO_OUT.relative_to(ROOT)}")


def write_brand_icons() -> None:
    lines = [
        "// Generated by tools/generate-brand-assets.py — do not edit by hand.",
        "// Source of truth: design/brand/provider-*.svg",
        "package sjrah.saku.designsystem",
        "",
        "import androidx.compose.ui.graphics.Color",
        "import androidx.compose.ui.graphics.SolidColor",
        "import androidx.compose.ui.graphics.vector.ImageVector",
        "import androidx.compose.ui.graphics.vector.addPathNodes",
        "import androidx.compose.ui.unit.dp",
        "",
        "/**",
        " * Provider and AI marks. Multi-colour marks keep their brand fills (do not tint them);",
        " * monochrome marks are drawn through `Icon(tint = ...)`.",
        " */",
        "object SakuBrandIcons {",
    ]
    for name, (path, doc) in BRAND_SOURCES.items():
        lines += emit_image_vector(name, ROOT / path, doc, object_name="SakuBrandIcons")
    lines += ["}", ""]
    BRAND_OUT.write_text("\n".join(lines))
    print(f"wrote {BRAND_OUT.relative_to(ROOT)}")


def main() -> int:
    write_logo_mark()
    write_brand_icons()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
