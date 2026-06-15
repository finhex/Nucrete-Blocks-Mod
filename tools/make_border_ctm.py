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


def _border_pixel(orig, color, factor):
    if color is not None:
        return color
    return (int(orig[0] * factor), int(orig[1] * factor), int(orig[2] * factor), orig[3])


def _paint_edge(q, edge, w, color, factor):
    px = q.load()
    for i in range(8):
        for d in range(w):
            x, y = {"top": (i, d), "bottom": (i, 7 - d),
                    "left": (d, i), "right": (7 - d, i)}[edge]
            px[x, y] = _border_pixel(px[x, y], color, factor)


def _paint_nub(q, corner, w, color, factor):
    px = q.load()
    ox = 0 if corner in ("TL", "BL") else 8 - w
    oy = 0 if corner in ("TL", "TR") else 8 - w
    for dx in range(w):
        for dy in range(w):
            px[ox + dx, oy + dy] = _border_pixel(px[ox + dx, oy + dy], color, factor)


def _quarter(interior, corner, edges, inner, w, color, factor):
    sx, sy = _CORNER_SRC[corner]
    q = interior.crop((sx, sy, sx + 8, sy + 8)).copy()
    for e in edges:
        _paint_edge(q, e, w, color, factor)
    if inner:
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
