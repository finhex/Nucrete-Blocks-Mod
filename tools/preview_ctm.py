#!/usr/bin/env python3
"""
preview_ctm.py — sanity-check a Chisel compact CTM by rendering a simulated wall.

It assembles tiles exactly the way Chisel would in-world, so a correct sheet shows
a single continuous border around a solid block of the texture and seamless
interiors. This is the quickest way to confirm a `<name>-ctm.png` is a standard
2x2 compact CTM before/after conversion.

Examples:
    cd tools
    python3 preview_ctm.py ../nucrete/darkpanel.png ../nucrete/darkpanel-ctm.png
    python3 preview_ctm.py base.png ctm.png --out wall.png --size 6 --scale 8 --shape plus

Requires: Pillow  (pip install pillow)
"""
from __future__ import annotations
import argparse
from PIL import Image

from chisel_ctm import _assemble  # reuse the exact Chisel assembly


def render(base_path: str, ctm_path: str, grid: list[list[int]]) -> Image.Image:
    base = Image.open(base_path).convert("RGBA")
    ctm = Image.open(ctm_path).convert("RGBA")
    h, w = len(grid), len(grid[0])
    out = Image.new("RGBA", (w * 16, h * 16), (40, 40, 60, 255))

    def has(r: int, c: int) -> bool:
        return 0 <= r < h and 0 <= c < w and bool(grid[r][c])

    for r in range(h):
        for c in range(w):
            if not grid[r][c]:
                continue
            conn = {
                "top": has(r - 1, c), "bottom": has(r + 1, c),
                "left": has(r, c - 1), "right": has(r, c + 1),
                "topLeft": has(r - 1, c - 1), "topRight": has(r - 1, c + 1),
                "bottomLeft": has(r + 1, c - 1), "bottomRight": has(r + 1, c + 1),
            }
            out.paste(_assemble(base, ctm, conn), (c * 16, r * 16))
    return out


def main() -> None:
    ap = argparse.ArgumentParser(description="Render a CTM wall preview.")
    ap.add_argument("base", help="16x16 base texture")
    ap.add_argument("ctm", help="32x32 compact CTM sheet")
    ap.add_argument("--out", default="ctm_preview.png")
    ap.add_argument("--size", type=int, default=6, help="grid size (default 6)")
    ap.add_argument("--scale", type=int, default=8, help="upscale factor (default 8)")
    ap.add_argument("--shape", choices=["solid", "plus"], default="solid")
    args = ap.parse_args()

    n = args.size
    if args.shape == "solid":
        grid = [[1] * n for _ in range(n)]
    else:
        grid = [[1 if (n // 3 <= r < 2 * n // 3 or n // 3 <= c < 2 * n // 3) else 0
                 for c in range(n)] for r in range(n)]

    img = render(args.base, args.ctm, grid)
    img = img.resize((img.width * args.scale, img.height * args.scale), Image.NEAREST)
    img.save(args.out)
    print(f"wrote {args.out} ({img.width}x{img.height})")


if __name__ == "__main__":
    main()
