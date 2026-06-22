#!/usr/bin/env python3
"""
make_caution_line.py — generate the "caution line" connecting block textures.

Two variants, both CONNECTING (Fusion full layout) so the yellow body is seamless
between adjacent blocks and gets a dark-yellow border only on the outer edges, with
a white horizontal line ("tape") across the centre that stays continuous across blocks:

  example_yellowtape        -> plain (no glow)         : white line baked into one sheet
  example_yellowtape_glow   -> white line emits light  : yellow base sheet + a static
                               white line overlay (the overlay is the part that glows)

Pipeline reused from the tools here:
  16x16 interior --(make_border_ctm.build)--> 32x32 compact CTM --(chisel_ctm.convert)--> 128x96 Fusion full

Usage:  python3 make_caution_line.py
(writes straight into src/main/resources/assets/nucrete/textures/block)
"""
import os
import shutil
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import make_border_ctm                      # noqa: E402
import chisel_ctm                           # noqa: E402
from make_border_ctm import build          # noqa: E402
from chisel_ctm import convert             # noqa: E402

# fade the dark-yellow border smoothly into the body instead of a flat 1px line.
make_border_ctm.GRADIENT = True
make_border_ctm.NO_NUB = True
# concave-corner borders match the edge border (dark-yellow gradient, blended from the body)
chisel_ctm.CORNER_BASE = (222, 180, 32, 255)
chisel_ctm.CORNER_W = 4
# always blend the border from the yellow body, so it stays a clean dark-yellow even where it
# crosses the white line (otherwise dark->white = grey at the line ends).
make_border_ctm.BORDER_BASE = (222, 180, 32, 255)

TEX = os.path.normpath(os.path.join(
    HERE, "..", "src", "main", "resources", "assets", "nucrete", "textures", "block"))
TMP = "/tmp/yt_out"

YEL = (222, 180, 32, 255)     # caution yellow
DARK = (112, 80, 8, 255)      # dark-yellow border (darker so it clearly reads, even at night)
WHITE = (245, 245, 240, 255)  # the tape line / seam / core
CLEAR = (0, 0, 0, 0)
ROWS = range(6, 10)           # 4px line centred on the 16px tile
SQ = range(5, 11)             # 6x6 centred square (the "core")
BORDER_W = 4                  # gradient width: dark-yellow at the rim fading inward


def solid(color):
    return Image.new("RGBA", (16, 16), color)


def with_line(img):
    px = img.load()
    for y in ROWS:
        for x in range(16):
            px[x, y] = WHITE
    return img


def with_vline(img):
    px = img.load()
    for x in ROWS:                  # same band, but vertical
        for y in range(16):
            px[x, y] = WHITE
    return img


def with_square(img):
    px = img.load()
    for y in SQ:
        for x in SQ:
            px[x, y] = WHITE
    return img


def with_cross(img):
    """horizontal + vertical centre line (icon only – shows what the grid block does)."""
    px = img.load()
    for y in ROWS:
        for x in range(16):
            px[x, y] = WHITE
    for x in ROWS:
        for y in range(16):
            px[x, y] = WHITE
    return img


def icon(pattern16, name):
    """Inventory/hand icon = a single tile (pattern + a dark gradient border on ALL edges)."""
    img = pattern16.copy()
    px = img.load()
    for d in range(BORDER_W):
        t = (BORDER_W - 1 - d) / (BORDER_W - 1) if BORDER_W > 1 else 1.0
        for i in range(16):
            for (x, y) in ((i, d), (i, 15 - d), (d, i), (15 - d, i)):
                o = px[x, y]
                px[x, y] = tuple(int(o[k] * (1 - t) + DARK[k] * t) for k in range(4))
    img.save(os.path.join(TEX, name + ".png"))


def full_sheet(interior, name, border=DARK, seam=None, core=None, band=None,
               corners=False, border_base=None, copy_iso=True):
    """interior(16x16) -> writes <name>_full.png (+ optional <name>.png) into TEX; returns conflicts."""
    make_border_ctm.SEAM_COLOR = seam            # white on neighbour-facing edges, or None
    make_border_ctm.CORE_COLOR = core            # bridge the centred motif to neighbours, or None
    make_border_ctm.BORDER_BASE = border_base    # blend border from body (grid: avoids tan seams)
    if band is not None:
        make_border_ctm.CORE_BAND = frozenset(band)
    chisel_ctm.CORNER_COLOR = DARK if corners else None   # concave-corner dark borders
    interior_path = os.path.join(TMP, f"int_{name}.png")
    interior.save(interior_path)
    base_path, ctm_path = build(interior_path, TMP, name, BORDER_W, border, 0.5)
    full_path = os.path.join(TMP, f"{name}_full.png")
    conf, n = convert(base_path, ctm_path, full_path)
    if copy_iso:
        shutil.copy(base_path, os.path.join(TEX, f"{name}.png"))     # isolated = item/particle
    shutil.copy(full_path, os.path.join(TEX, f"{name}_full.png"))
    make_border_ctm.SEAM_COLOR = None
    make_border_ctm.CORE_COLOR = None
    chisel_ctm.CORNER_COLOR = None
    return conf, n


def make_glow(nonglow, glow):
    """Glow twin = the EXACT non-glow sheet as the base + only its white pixels as the emissive
    layer, so a glow block is pixel-identical to its non-glow twin and only the white glows."""
    src = os.path.join(TEX, nonglow + "_full.png")
    shutil.copy(src, os.path.join(TEX, glow + "_full.png"))               # base = non-glow sheet
    shutil.copy(os.path.join(TEX, nonglow + ".png"),
                os.path.join(TEX, glow + ".png"))                          # icon/particle = same
    s = Image.open(src).convert("RGBA")
    sp = s.load()
    out = Image.new("RGBA", s.size, CLEAR)
    op = out.load()
    for y in range(s.height):
        for x in range(s.width):
            r, g, b, a = sp[x, y]
            if a > 200 and r > 225 and g > 222 and b > 210:               # the white seam/line/core
                op[x, y] = (r, g, b, 255)
    out.save(os.path.join(TEX, glow + "_glowline_full.png"))


def main():
    os.makedirs(TMP, exist_ok=True)
    SQUARE = range(5, 11)

    # corners=True -> a fully-surrounded block draws its 4 concave corners as dark-yellow borders.
    full_sheet(with_line(solid(YEL)), "example_yellowtape", corners=True)              # horizontal
    full_sheet(with_vline(solid(YEL)), "example_yellowtape_vertical", corners=True)    # vertical
    # grid borders use the SAME settings as the line (which is correct): no border_base
    full_sheet(solid(YEL), "example_yellowtape_grid", seam=WHITE, corners=True)
    full_sheet(with_square(solid(YEL)), "example_yellowtape_core", core=WHITE, band=SQUARE, corners=True)

    # the grid's isolated tile has no seam, so give it a representative cross icon
    icon(with_cross(solid(YEL)), "example_yellowtape_grid")

    # glow twins (identical look, white emits)
    for ng in ("example_yellowtape", "example_yellowtape_vertical",
               "example_yellowtape_grid", "example_yellowtape_core"):
        make_glow(ng, ng + "_glow")

    print("done: line, vertical, grid, core + glow twins (glow == non-glow, white emits)")


if __name__ == "__main__":
    main()
