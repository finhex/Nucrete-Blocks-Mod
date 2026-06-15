#!/usr/bin/env python3
"""
Turn the textures in input/ into ready-to-use block textures.

Three folders, three kinds of block — put YOUR textures in the matching one and run:

    python3 convert.py

  (A normal all-sides-same block needs NO tool — drop its 16x16 texture straight into
   the mod and use model parent block/cube_all. That's why there's no "single" case here.)

  input/connecting/    a CONNECTING block (border disappears between same blocks).
                       Provide EITHER:
                         - <name>.png + <name>-ctm.png   (you drew the border art), OR
                         - just <name>.png               (a plain tile; we add the border)
                       -> output/connecting/<name>/<name>_full.png (+.mcmeta), <name>.png, _preview.png

  input/multi_side/    a block with different faces (top / side / bottom), e.g. a machine.
                       <name>_top.png, <name>_side.png, <name>_bottom.png
                       -> output/multi_side/<name>/ (textures + an example model JSON)

  input/continuous/    a big pattern that flows across blocks (running-bond bricks, large
                       tiles...). One sheet that is a grid of 16x16 cells (e.g. 48x48 = 3x3).
                       -> output/continuous/<name>/<name>.png (+.mcmeta type=continuous) + preview

Requires Pillow:  pip install pillow
"""
import json
import os
import shutil
import sys

TOOLS = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, TOOLS)

from PIL import Image
import make_border_ctm
import chisel_ctm
import preview_ctm

HERE = os.path.dirname(os.path.abspath(__file__))
IN = os.path.join(HERE, "input")
OUT = os.path.join(HERE, "output")

BORDER_WIDTH = 2                 # used only when auto-adding a border
BORDER_COLOR = (32, 38, 48, 255) # set None to darken the tile instead
DARKEN = 0.5


def do_connecting():
    src = os.path.join(IN, "connecting")
    if not os.path.isdir(src):
        return
    files = set(os.listdir(src))
    bases = sorted(f[:-4] for f in files if f.endswith(".png") and not f.endswith("-ctm.png"))
    for name in bases:
        base_src = os.path.join(src, name + ".png")
        out = os.path.join(OUT, "connecting", name)
        os.makedirs(out, exist_ok=True)

        ctm_name = name + "-ctm.png"
        if ctm_name in files:                       # you drew the connecting sheet
            base = os.path.join(out, name + ".png"); shutil.copy(base_src, base)
            ctm = os.path.join(out, ctm_name); shutil.copy(os.path.join(src, ctm_name), ctm)
            how = "your -ctm art"
        else:                                       # only a plain tile -> add the border
            base, ctm = make_border_ctm.build(base_src, out, name, BORDER_WIDTH, BORDER_COLOR, DARKEN)
            how = "auto-border"

        full = os.path.join(out, name + "_full.png")
        conf, tiles = chisel_ctm.convert(base, ctm, full)
        with open(full + ".mcmeta", "w") as fp:
            json.dump({"fusion": {"type": "connecting", "layout": "full"}}, fp, indent=2); fp.write("\n")
        wall = preview_ctm.render(base, ctm, [[1] * 6 for _ in range(6)])
        wall.resize((wall.width * 8, wall.height * 8), Image.NEAREST).save(os.path.join(out, name + "_preview.png"))
        os.remove(ctm)
        flag = "OK" if conf == 0 else f"!! {conf} conflicts"
        print(f"  connecting/{name}: {how} -> {name}_full.png (+mcmeta), {name}.png, _preview.png  [{flag}]")


def do_multi_side():
    src = os.path.join(IN, "multi_side")
    if not os.path.isdir(src):
        return
    files = [x for x in os.listdir(src) if x.endswith(".png")]
    blocks = sorted({f.rsplit("_", 1)[0] for f in files if "_" in f})
    for name in blocks:
        out = os.path.join(OUT, "multi_side", name)
        os.makedirs(out, exist_ok=True)
        faces = {}
        for face in ("top", "side", "bottom"):
            fn = f"{name}_{face}.png"
            if fn in files:
                shutil.copy(os.path.join(src, fn), os.path.join(out, fn))
                faces[face] = f"nucrete:block/{name}_{face}"
        # example model: different top/bottom, shared sides (vanilla cube_bottom_top)
        model = {"parent": "minecraft:block/cube_bottom_top",
                 "textures": {"top": faces.get("top"), "bottom": faces.get("bottom"),
                              "side": faces.get("side")}}
        with open(os.path.join(out, name + ".model.json"), "w") as fp:
            json.dump(model, fp, indent=2); fp.write("\n")
        print(f"  multi_side/{name}: copied {len(faces)} faces + {name}.model.json (parent cube_bottom_top)")


def do_continuous():
    src = os.path.join(IN, "continuous")
    if not os.path.isdir(src):
        return
    for f in sorted(x for x in os.listdir(src) if x.endswith(".png")):
        name = f[:-4]
        im = Image.open(os.path.join(src, f)).convert("RGBA")
        w, h = im.size
        if w % 16 or h % 16:
            print(f"  continuous/{name}: SKIP (size {w}x{h} must be a multiple of 16)")
            continue
        cols, rows = w // 16, h // 16
        out = os.path.join(OUT, "continuous", name)
        os.makedirs(out, exist_ok=True)
        im.save(os.path.join(out, f))
        with open(os.path.join(out, f + ".mcmeta"), "w") as fp:
            json.dump({"fusion": {"type": "continuous", "rows": rows, "columns": cols}}, fp, indent=2)
            fp.write("\n")
        # preview: tile the unit 2x2 so you can see the pattern flow across blocks
        cv = Image.new("RGBA", (w * 2, h * 2))
        for r in range(2):
            for c in range(2):
                cv.paste(im, (c * w, r * h))
        cv.resize((w * 2 * 6, h * 2 * 6), Image.NEAREST).save(os.path.join(out, name + "_preview.png"))
        print(f"  continuous/{name}: {cols}x{rows} grid -> {name}.png (+mcmeta type=continuous), _preview.png")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    print("connecting:");  do_connecting()
    print("continuous:");  do_continuous()
    print("multi_side:");  do_multi_side()
    print(f"\nDone -> {OUT}/")
