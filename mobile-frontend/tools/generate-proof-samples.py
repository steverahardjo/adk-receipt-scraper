#!/usr/bin/env python3
"""Generate the sample proofs the expense detail sheet shows.

A proof is attachment evidence for a row: a photographed receipt, or a PDF invoice.
Until the app can read files the user picked, the detail sheet renders two bundled
samples, and this script is where those samples come from — the same arrangement as
`generate-saku-icons.py` for the icon set.

Both images are drawn with the app's own Space Mono, so a receipt printed by this
script looks like a receipt the app would have scanned rather than a stock photo.

Usage:
    python3 tools/generate-proof-samples.py
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "shared/composeResources/drawable"
FONTS = ROOT / "shared/composeResources/font"

BACKDROP = (17, 18, 24)
PAPER = (246, 243, 234)
INK = (34, 35, 42)
MUTED = (110, 108, 102)
RULE = (198, 194, 182)
PAGE = (253, 253, 251)
ACCENT = (68, 80, 183)


def font(name: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONTS / name), size)


def mono(size: int) -> ImageFont.FreeTypeFont:
    return font("space_mono_regular.ttf", size)


def mono_bold(size: int) -> ImageFont.FreeTypeFont:
    return font("space_mono_bold.ttf", size)


def dashed(draw: ImageDraw.ImageDraw, y: int, left: int, right: int) -> None:
    step = 14
    for x in range(left, right, step * 2):
        draw.line([(x, y), (min(x + step, right), y)], fill=RULE, width=2)


def spread(draw: ImageDraw.ImageDraw, y: int, left: int, right: int, a: str, b: str, f, ink=INK) -> None:
    """A label on the left and its figure flushed right, the way a receipt reads."""
    draw.text((left, y), a, font=f, fill=ink)
    width = draw.textlength(b, font=f)
    draw.text((right - width, y), b, font=f, fill=ink)


def barcode(draw: ImageDraw.ImageDraw, top: int, left: int, right: int) -> None:
    # A fixed pattern rather than a random one: regenerating the assets must produce the same bytes.
    widths = [3, 1, 2, 1, 3, 2, 1, 1, 2, 3, 1, 2, 2, 1, 3, 1, 2, 1, 3, 3, 1, 2]
    x = left
    for index, width in enumerate(widths * 6):
        if x > right - 3:
            break
        if index % 2 == 0:
            draw.rectangle([(x, top), (x + width, top + 60)], fill=INK)
        x += width + 3


def receipt() -> Image.Image:
    canvas = Image.new("RGB", (900, 1340), BACKDROP)
    paper = Image.new("RGBA", (760, 1180), PAPER + (255,))

    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rectangle([(78, 96), (822, 1282)], fill=(0, 0, 0, 150))
    canvas.paste(Image.alpha_composite(canvas.convert("RGBA"), shadow.filter(ImageFilter.GaussianBlur(24))))

    draw = ImageDraw.Draw(paper)
    left, right = 56, 704

    def centred(y: int, text: str, f, ink=INK) -> None:
        width = draw.textlength(text, font=f)
        draw.text(((760 - width) / 2, y), text, font=f, fill=ink)

    centred(70, "BLUE BOTTLE COFFEE", mono_bold(38))
    centred(126, "Jl. Senopati No. 12, Jakarta", mono(22))
    centred(160, "NPWP 01.234.567.8-901.000", mono(22), MUTED)

    dashed(draw, 215, left, right)
    spread(draw, 240, left, right, "1x Cappuccino", "4.50", mono(26))
    spread(draw, 284, left, right, "1x Butter Croissant", "2.25", mono(26))
    dashed(draw, 340, left, right)
    spread(draw, 366, left, right, "SUBTOTAL", "6.75", mono(26))
    spread(draw, 408, left, right, "TAX (0%)", "0.00", mono(26))
    spread(draw, 452, left, right, "TOTAL", "6.75", mono_bold(34))
    dashed(draw, 522, left, right)
    spread(draw, 548, left, right, "VISA CREDIT", "\u2022\u2022\u2022\u2022 4821", mono(24))
    spread(draw, 592, left, right, "07/12/2026", "08:15", mono(24))
    centred(668, "THANK YOU", mono(24), MUTED)
    centred(706, "saku.id/receipt/t30", mono(20), MUTED)
    barcode(draw, 770, 140, 620)
    centred(860, "T30-1207-0815", mono(22), MUTED)

    rotated = paper.rotate(-1.2, resample=Image.BICUBIC, expand=True, fillcolor=BACKDROP + (255,))
    x = (canvas.width - rotated.width) // 2
    y = (canvas.height - rotated.height) // 2
    canvas.paste(rotated, (x, y), rotated)
    return canvas


def invoice() -> Image.Image:
    canvas = Image.new("RGB", (900, 1273), BACKDROP)
    page = Image.new("RGBA", (780, 1180), PAGE + (255,))

    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rectangle([(68, 44), (852, 1232)], fill=(0, 0, 0, 150))
    canvas.paste(Image.alpha_composite(canvas.convert("RGBA"), shadow.filter(ImageFilter.GaussianBlur(22))))

    draw = ImageDraw.Draw(page)
    left, right = 60, 720

    draw.text((left, 60), "INVOICE", font=mono_bold(36), fill=ACCENT)
    number = "INV-2026-1204"
    draw.text((right - draw.textlength(number, font=mono(22)), 70), number, font=mono(22), fill=MUTED)

    draw.text((left, 132), "Whole Foods Market", font=mono_bold(28), fill=INK)
    draw.text((left, 176), "2520 Broadway, Oakland CA", font=mono(20), fill=MUTED)

    draw.text((left, 250), "BILLED TO", font=mono(18), fill=MUTED)
    draw.text((left, 278), "Sara Rahmawati", font=mono(22), fill=INK)
    draw.text((left, 308), "VISA \u2022\u2022\u2022\u2022 4821", font=mono(22), fill=INK)
    draw.text((right - draw.textlength("04 Dec 2026", font=mono(20)), 250), "ISSUED", font=mono(18), fill=MUTED)
    draw.text(
        (right - draw.textlength("04 Dec 2026", font=mono(22)), 278),
        "04 Dec 2026",
        font=mono(22),
        fill=INK,
    )

    draw.line([(left, 372), (right, 372)], fill=RULE, width=2)
    draw.text((left, 392), "DESCRIPTION", font=mono(18), fill=MUTED)
    amount_header = "AMOUNT"
    draw.text(
        (right - draw.textlength(amount_header, font=mono(18)), 392),
        amount_header,
        font=mono(18),
        fill=MUTED,
    )
    draw.line([(left, 424), (right, 424)], fill=RULE, width=2)

    rows = [
        ("Groceries \u00b7 18 items", "72.40"),
        ("Household \u00b7 4 items", "9.30"),
        ("Bag fee", "0.50"),
    ]
    y = 446
    for label, amount in rows:
        spread(draw, y, left, right, label, amount, mono(24))
        y += 48

    draw.line([(left, y + 14), (right, y + 14)], fill=RULE, width=2)
    spread(draw, y + 44, left, right, "TOTAL", "84.20", mono_bold(30))
    spread(draw, y + 96, left, right, "PAID", "VISA CREDIT", mono(22))

    draw.text((left, 1010), "Questions? billing@saku.id", font=mono(18), fill=MUTED)
    footer = "Page 1 of 1"
    draw.text(
        (right - draw.textlength(footer, font=mono(18)), 1010),
        footer,
        font=mono(18),
        fill=MUTED,
    )

    canvas.paste(page, ((canvas.width - page.width) // 2, (canvas.height - page.height) // 2), page)
    return canvas


def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, image in (("saku_proof_receipt.png", receipt()), ("saku_proof_invoice.png", invoice())):
        path = OUT / name
        image.save(path, format="PNG", optimize=True)
        print(f"wrote {path.relative_to(ROOT)} ({path.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
