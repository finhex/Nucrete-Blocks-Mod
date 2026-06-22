#!/usr/bin/env python3
"""
make_border_ctm.py — build a Chisel compact CTM from a SINGLE seamless texture.

Use this when you have one 16x16 tile and want a "bordered" connected look: the
texture appears seamless where blocks touch, and a border is drawn only on edges
exposed to air. From one input it writes the two files the pipeline needs:

    <name>.png       the isolated look (your tile + a full border)  -> item & disconnected
    <name>-ctm.png   the 32x32 compact CTM (interior + edge/corner pieces)

Then convert to the Fusion sheet:
    python3 chisel_ctm.py <name>.png <name>-ctm.png <name>_full.png

NOTE: this only synthesises *border* style connections (great for panels, plating,
metal, concrete...). For connecting art that isn't a simple border (e.g. diagonal
caution-tape, organic patterns) you must draw the 32x32 -ctm by hand — see the
quarter map in tools/README.md.

Usage:
    python3 make_border_ctm.py interior.png --name myblock --out outdir
    python3 make_border_ctm.py interior.png --name myblock --out outdir --width 1 --color "#101010"
    python3 make_border_ctm.py interior.png --name myblock --out outdir --full     # also write *_full.png

Requires: Pillow  (pip install pillow)
"""
from __future__ import annotations
import argparse
import os
from PIL import Image

# ctm index -> (col, row, corner, bordered_edges, inner_nub)
# Layout of the 32x32 sheet (4x4 grid of 8x8 quarters), matching team.chisel.ctmlib.CTM.
_QUARTERS = {
    0:  (0, 0, "TL", (), False), 1:  (1, 0, "TR", (), False),
    4:  (0, 1, "BL", (), False), 5:  (1, 1, "BR", (), False),
    2:  (2, 0, "TL", ("left",), False),  6:  (2, 1, "BL", ("left",), False),
    3:  (3, 0, "TR", ("right",), False), 7:  (3, 1, "BR", ("right",), False),
    8:  (0, 2, "TL", ("top",), False),   9:  (1, 2, "TR", ("top",), False),
    12: (0, 3, "BL", ("bottom",), False), 13: (1, 3, "BR", ("bottom",), False),
    10: (2, 2, "TL", (), True), 11: (3, 2, "TR", (), True),
    14: (2, 3, "BL", (), True), 15: (3, 3, "BR", (), True),
}
# where each corner's quarter is sampled from the 16x16 interior
_CORNER_SRC = {"TL": (0, 0), "TR": (8, 0), "BL": (0, 8), "BR": (8, 8)}
# the two outer edges that meet at each corner
_CORNER_OUTER = {"TL": ("top", "left"), "TR": ("top", "right"),
                 "BL": ("bottom", "left"), "BR": ("bottom", "right")}


# When True, the border colour fades into the interior across its width (smooth transition)
# instead of being a flat strip. t=1 at the outermost pixel, t->0 just inside the interior.
GRADIENT = False
# If set (RGBA), the dark border's gradient blends from THIS body colour instead of from whatever
# pixel is underneath. Without it, a border drawn over the white line blends dark->white = grey;
# with it the border is always a clean dark-yellow, and the white line stops cleanly at the border.
BORDER_BASE = None
# When True, skip the inner-corner "nub" accents (the little marks at concave corners).
# Connected blocks then read as fully seamless instead of showing a dark cross/dots.
NO_NUB = False
# If set (RGBA tuple), paint a crisp line of this colour on the edges that TOUCH a neighbour
# (the opposite of the air-facing border). Adjacent blocks then share a "seam", forming a
# grid of these lines through a wall. SEAM_W is the per-block width (the seam is 2x as wide).
SEAM_COLOR = None
SEAM_W = 2
# If set (RGBA), the centred motif (CORE_BAND) extends a bridge toward every neighbour-facing
# edge so adjacent blocks' motifs MERGE (connecting core / line that joins on all sides). The
# centred motif itself must be baked into the interior; this only adds the bridges.
CORE_COLOR = None
CORE_BAND = frozenset(range(5, 11))   # interior rows/cols the motif spans (6x6 square default)
# width of the inner-corner nub (concave-corner accent); kept crisp & small
NUB_W = 2


def _core_bridge_rect(corner, edge):
    """quarter-local (xs, ys) filling from the outer `edge` in to the centred CORE_BAND motif."""
    band = sorted(CORE_BAND)
    cols = [i for i in band if i < 8] if corner in ("TL", "BL") else [i - 8 for i in band if i >= 8]
    rows = [i for i in band if i < 8] if corner in ("TL", "TR") else [i - 8 for i in band if i >= 8]
    if edge == "top":
        return cols, range(0, rows[0])
    if edge == "bottom":
        return cols, range(rows[-1] + 1, 8)
    if edge == "left":
        return range(0, cols[0]), rows
    return range(cols[-1] + 1, 8), rows                      # right


def _blend(orig, color, t):
    return tuple(int(orig[i] * (1 - t) + color[i] * t) for i in range(4))


def _depth_t(d, w):
    """Blend amount for a border pixel d steps in from the edge (0 = outermost)."""
    if not GRADIENT or w <= 1:
        return 1.0
    return (w - 1 - d) / (w - 1)


def _border_pixel(orig, color, factor, t=1.0):
    if color is not None:
        if t >= 1.0:
            return color
        if color[3] == 0:  # transparent border: HARD cut so the emissive glow layer stops cleanly
            return color    # at the border (no tan/grey fade) and matches the non-glow version
        base = BORDER_BASE if BORDER_BASE is not None else orig   # blend from the body, not from
        return _blend(base, color, t)                            # the white seam (dark->white = tan)
    f = 1 - (1 - factor) * t
    return (int(orig[0] * f), int(orig[1] * f), int(orig[2] * f), orig[3])


def _paint_edge(q, edge, w, color, factor):
    px = q.load()
    for i in range(8):
        for d in range(w):
            x, y = {"top": (i, d), "bottom": (i, 7 - d),
                    "left": (d, i), "right": (7 - d, i)}[edge]
            px[x, y] = _border_pixel(px[x, y], color, factor, _depth_t(d, w))


def _paint_nub(q, corner, w, color, factor):
    px = q.load()
    ox = 0 if corner in ("TL", "BL") else 8 - w
    oy = 0 if corner in ("TL", "TR") else 8 - w
    for dx in range(w):
        for dy in range(w):
            # distance from the inner corner (toward the tile centre) drives the fade
            d = min(dx, dy) if corner == "TL" else \
                min(w - 1 - dx, dy) if corner == "TR" else \
                min(dx, w - 1 - dy) if corner == "BL" else \
                min(w - 1 - dx, w - 1 - dy)
            px[ox + dx, oy + dy] = _border_pixel(px[ox + dx, oy + dy], color, factor, _depth_t(d, w))


def _paint_seam(q, edge, w, color):
    px = q.load()
    for i in range(8):
        for d in range(w):
            x, y = {"top": (i, d), "bottom": (i, 7 - d),
                    "left": (d, i), "right": (7 - d, i)}[edge]
            px[x, y] = color


def _quarter(interior, corner, edges, inner, w, color, factor):
    sx, sy = _CORNER_SRC[corner]
    q = interior.crop((sx, sy, sx + 8, sy + 8)).copy()
    connected = set(_CORNER_OUTER[corner]) - set(edges)   # neighbour-facing outer edges
    if SEAM_COLOR is not None:
        for e in connected:
            _paint_seam(q, e, SEAM_W, SEAM_COLOR)
    if CORE_COLOR is not None:
        px = q.load()
        for e in connected:
            xs, ys = _core_bridge_rect(corner, e)
            for x in xs:
                for y in ys:
                    px[x, y] = CORE_COLOR
    for e in edges:                                        # air-edge border LAST: it caps the seam
        _paint_edge(q, e, w, color, factor)               # (with BORDER_BASE -> clean dark-yellow)
    if inner and not NO_NUB:
        _paint_nub(q, corner, w, color, factor)
    return q


def build(interior_path, out_dir, name, width, color, factor):
    interior = Image.open(interior_path).convert("RGBA")
    if interior.size != (16, 16):
        raise SystemExit(f"{interior_path}: expected a 16x16 texture, got {interior.size}")
    os.makedirs(out_dir, exist_ok=True)

    # 32x32 compact CTM
    ctm = Image.new("RGBA", (32, 32))
    for col, row, corner, edges, inner in _QUARTERS.values():
        q = _quarter(interior, corner, edges, inner, width, color, factor)
        ctm.paste(q, (col * 8, row * 8))
    ctm_path = os.path.join(out_dir, f"{name}-ctm.png")
    ctm.save(ctm_path)

    # isolated/base look = interior with a full border (each quarter borders both its outer edges)
    base = Image.new("RGBA", (16, 16))
    for corner, (ox, oy) in {"TL": (0, 0), "TR": (8, 0), "BL": (0, 8), "BR": (8, 8)}.items():
        q = _quarter(interior, corner, _CORNER_OUTER[corner], False, width, color, factor)
        base.paste(q, (ox, oy))
    base_path = os.path.join(out_dir, f"{name}.png")
    base.save(base_path)
    return base_path, ctm_path


def main():
    ap = argparse.ArgumentParser(description="Make a Chisel compact CTM from one seamless tile.")
    ap.add_argument("interior", help="16x16 seamless interior texture")
    ap.add_argument("--name", required=True, help="output base name")
    ap.add_argument("--out", default=".", help="output directory")
    ap.add_argument("--width", type=int, default=1, help="border width in px (default 1)")
    ap.add_argument("--color", default=None, help='border color hex e.g. "#101010" (default: darken tile)')
    ap.add_argument("--factor", type=float, default=0.5, help="darken factor when --color unset (default 0.5)")
    ap.add_argument("--full", action="store_true", help="also write <name>_full.png (Fusion full sheet)")
    args = ap.parse_args()

    color = None
    if args.color:
        h = args.color.lstrip("#")
        color = (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)

    base_path, ctm_path = build(args.interior, args.out, args.name, args.width, color, args.factor)
    print(f"wrote {base_path}")
    print(f"wrote {ctm_path}")
    if args.full:
        from chisel_ctm import convert
        full_path = os.path.join(args.out, f"{args.name}_full.png")
        conf, n = convert(base_path, ctm_path, full_path)
        print(f"wrote {full_path}  (tiles={n}, conflicts={conf})")


if __name__ == "__main__":
    main()
