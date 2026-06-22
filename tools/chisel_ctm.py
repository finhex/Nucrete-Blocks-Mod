#!/usr/bin/env python3
"""
chisel_ctm.py — convert a Chisel-2 "compact" connected-texture sheet into a
Fusion `full` layout sheet.

Chisel 2 (1.7.10) ships connected textures as a 2x2 grid of 16x16 tiles
(`<name>-ctm.png`, 32x32). A block face is assembled from four 8x8 *quarters*
chosen by the connection state of its neighbours, falling back to the plain
16x16 base texture (`<name>.png`) when nothing connects.

Fusion (NeoForge) instead wants a pre-rendered `full` layout: a 128x96 sheet of
47 tiles (8 columns x 6 rows of 16x16). This script re-implements:

  * Chisel's exact quarter-selection algorithm
    (decompiled from team.chisel.ctmlib.CTM / TextureSubmap), and
  * Fusion's exact tile ordering
    (FullLayoutHandler#getTilePos).

Both engines ignore a diagonal neighbour unless its two edge neighbours are
present, so the two layouts map 1:1 with zero conflicts — the conversion is
lossless.

Usage (single pair):
    python3 chisel_ctm.py <base16.png> <ctm32.png> <out_full.png>

Requires: Pillow  (pip install pillow)
"""
from __future__ import annotations
import sys
from PIL import Image

# --------------------------------------------------------------------------- #
# Chisel compact-CTM ground truth (team.chisel.ctmlib.CTM)
# --------------------------------------------------------------------------- #
# Per output corner 0..3 (0=bottom-left, 1=bottom-right, 2=top-right, 3=top-left)
_SUBMAP_OFFSETS = [4, 5, 1, 0]
# corner -> (edge1, edge2, diagonal)
_SUBMAP_MAP = {
    0: ("bottom", "left", "bottomLeft"),
    1: ("bottom", "right", "bottomRight"),
    2: ("top", "right", "topRight"),
    3: ("top", "left", "topLeft"),
}
# disconnected corner -> base-texture quarter index (16..19)
_DEFAULT = [18, 19, 17, 16]


def _fill_submaps(conn: dict) -> list[int]:
    """Return the 4 quarter indices [BL, BR, TR, TL] for a connection state."""
    ret = list(_DEFAULT)
    for idx in range(4):
        e1, e2, d = _SUBMAP_MAP[idx]
        if conn[e1] or conn[e2]:
            if conn[e1] and conn[e2] and conn[d]:
                ret[idx] = _SUBMAP_OFFSETS[idx]
            else:
                ret[idx] = _SUBMAP_OFFSETS[idx] + (2 if conn[e1] else 0) + (8 if conn[e2] else 0)
    return ret


def _quarter(base: Image.Image, ctm: Image.Image, idx: int) -> Image.Image:
    """8x8 quarter: idx<16 from the 4x4 ctm sheet, idx>=16 from the 2x2 base."""
    if idx >= 16:
        i = idx - 16
        col, row = i % 2, i // 2
        return base.crop((col * 8, row * 8, col * 8 + 8, row * 8 + 8))
    col, row = idx % 4, idx // 4
    return ctm.crop((col * 8, row * 8, col * 8 + 8, row * 8 + 8))


def _assemble(base: Image.Image, ctm: Image.Image, conn: dict) -> Image.Image:
    bl, br, tr, tl = _fill_submaps(conn)
    tile = Image.new("RGBA", (16, 16))
    tile.paste(_quarter(base, ctm, tl), (0, 0))   # top-left
    tile.paste(_quarter(base, ctm, tr), (8, 0))   # top-right
    tile.paste(_quarter(base, ctm, bl), (0, 8))   # bottom-left
    tile.paste(_quarter(base, ctm, br), (8, 8))   # bottom-right
    return tile


# --------------------------------------------------------------------------- #
# Fusion `full` layout ground truth (FullLayoutHandler#getTilePos)
# returns (tileX, tileY) in the 8x6 grid for a given connection state
# --------------------------------------------------------------------------- #
def _fusion_uv(c: dict) -> tuple[int, int]:
    L, T, R, B = c["left"], c["top"], c["right"], c["bottom"]
    tl, tr, bl, br = c["topLeft"], c["topRight"], c["bottomLeft"], c["bottomRight"]
    if not L and not T and not R and not B: return (0, 0)
    if L and not T and not R and not B: return (3, 0)
    if not L and T and not R and not B: return (0, 3)
    if not L and not T and R and not B: return (1, 0)
    if not L and not T and not R and B: return (0, 1)
    if L and not T and R and not B: return (2, 0)
    if not L and T and not R and B: return (0, 2)
    if L and T and not R and not B: return (3, 3) if tl else (5, 1)
    if not L and T and R and not B: return (1, 3) if tr else (4, 1)
    if not L and not T and R and B: return (1, 1) if br else (4, 0)
    if L and not T and not R and B: return (3, 1) if bl else (5, 0)
    if not L:
        if tr and br: return (1, 2)
        if tr: return (4, 2)
        if br: return (6, 2)
        return (6, 0)
    if not T:
        if bl and br: return (2, 1)
        if bl: return (7, 2)
        if br: return (5, 2)
        return (7, 0)
    if not R:
        if tl and bl: return (3, 2)
        if tl: return (7, 3)
        if bl: return (5, 3)
        return (7, 1)
    if not B:
        if tl and tr: return (2, 3)
        if tl: return (4, 3)
        if tr: return (6, 3)
        return (6, 1)
    # four edges connected -> distinguish by diagonals
    if tl and tr and bl and br: return (2, 2)
    if (not tl) and tr and bl and br: return (7, 5)
    if tl and (not tr) and bl and br: return (6, 5)
    if tl and tr and (not bl) and br: return (7, 4)
    if tl and tr and bl and (not br): return (6, 4)
    if (not tl) and tr and (not br) and bl: return (0, 4)
    if tl and (not tr) and br and (not bl): return (0, 5)
    if (not tl) and (not tr) and br and bl: return (3, 4)
    if tl and (not tr) and (not br) and bl: return (3, 5)
    if tl and tr and (not br) and (not bl): return (2, 5)
    if (not tl) and tr and br and (not bl): return (2, 4)
    if tl: return (5, 5)
    if tr: return (4, 5)
    if br: return (4, 4)
    if bl: return (5, 4)
    return (1, 4)


_KEYS = ["top", "right", "bottom", "left", "topLeft", "topRight", "bottomLeft", "bottomRight"]

# --------------------------------------------------------------------------- #
# Concave-corner borders: when both edges of a corner connect but the diagonal
# does NOT (e.g. the centre of a + of blocks), draw the dark border at that corner
# so a fully-surrounded block still shows its 4 corner borders. Placed here using
# the exact per-tile connection state, so it only lands on the right corners.
# --------------------------------------------------------------------------- #
CORNER_COLOR = None        # RGBA of the border colour, or None to disable
CORNER_BASE = None         # body colour to blend the gradient from (None = blend from pixel)
CORNER_W = 4


def _draw_corner(tile, cx, cy, sx, sy):
    px = tile.load()
    for dx in range(CORNER_W):
        for dy in range(CORNER_W):
            d = max(dx, dy)                                            # Chebyshev from the corner
            t = 1.0 if CORNER_W <= 1 else (CORNER_W - 1 - d) / (CORNER_W - 1)
            o = px[cx + sx * dx, cy + sy * dy]
            base = CORNER_BASE if CORNER_BASE is not None else o
            px[cx + sx * dx, cy + sy * dy] = tuple(
                int(base[i] * (1 - t) + CORNER_COLOR[i] * t) for i in range(4))


def _add_corners(tile, c):
    if CORNER_COLOR is None:
        return
    if c["top"] and c["left"] and not c["topLeft"]:
        _draw_corner(tile, 0, 0, 1, 1)
    if c["top"] and c["right"] and not c["topRight"]:
        _draw_corner(tile, 15, 0, -1, 1)
    if c["bottom"] and c["left"] and not c["bottomLeft"]:
        _draw_corner(tile, 0, 15, 1, -1)
    if c["bottom"] and c["right"] and not c["bottomRight"]:
        _draw_corner(tile, 15, 15, -1, -1)


def convert(base_path: str, ctm_path: str, out_path: str) -> tuple[int, int]:
    """Convert a Chisel compact CTM (16x16 base + 32x32 ctm) to a Fusion full sheet (128x96).

    Returns (conflicts, tiles_placed). conflicts should always be 0.
    """
    base = Image.open(base_path).convert("RGBA")
    ctm = Image.open(ctm_path).convert("RGBA")
    if base.size != (16, 16):
        raise ValueError(f"{base_path}: expected 16x16 base texture, got {base.size}")
    if ctm.size != (32, 32):
        raise ValueError(f"{ctm_path}: expected 32x32 compact CTM, got {ctm.size}")

    sheet = Image.new("RGBA", (128, 96), (0, 0, 0, 0))
    placed: dict[tuple[int, int], Image.Image] = {}
    conflicts = 0
    for mask in range(256):
        conn = {k: bool(mask & (1 << i)) for i, k in enumerate(_KEYS)}
        u, v = _fusion_uv(conn)
        tile = _assemble(base, ctm, conn)
        _add_corners(tile, conn)
        if (u, v) in placed:
            if placed[(u, v)].tobytes() != tile.tobytes():
                conflicts += 1
        else:
            placed[(u, v)] = tile
            sheet.paste(tile, (u * 16, v * 16))
    sheet.save(out_path)
    return conflicts, len(placed)


if __name__ == "__main__":
    if len(sys.argv) != 4:
        print(__doc__)
        sys.exit(1)
    conf, n = convert(sys.argv[1], sys.argv[2], sys.argv[3])
    print(f"wrote {sys.argv[3]}  (tiles={n}, conflicts={conf})")
    if conf:
        print("WARNING: conflicts != 0 — the source may not be a standard Chisel compact CTM.")
        sys.exit(2)
