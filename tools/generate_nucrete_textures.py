#!/usr/bin/env python3
"""
generate_nucrete_textures.py — (re)build all of Nucrete's block textures from the
original Chisel-2 source art.

For each of the 16 variants it produces the PNGs the mod ships in
`src/main/resources/assets/nucrete/textures/block/`:

  * plain blocks     -> <name>.png                       (the 16x16 base, copied)
  * connecting (ctm) -> <name>.png  +  <name>_full.png   (base + Fusion `full` sheet)
  * continuous (v9)  -> <name>.png  +  <name>_continuous.png (base + 3x3 running-bond sheet)

The block models, .mcmeta, recipes, loot, lang and tags are produced by data
generation instead — run `./gradlew runData` for those. (Use --with-mcmeta if you
want this script to also drop the Fusion .mcmeta next to the textures, e.g. for a
standalone resource pack.)

Examples:
    cd tools
    python3 generate_nucrete_textures.py                 # ../nucrete  ->  ../src/main/resources/...
    python3 generate_nucrete_textures.py --src /path/to/chisel/nucrete --out /tmp/out
    python3 generate_nucrete_textures.py --with-mcmeta

Requires: Pillow  (pip install pillow)
"""
from __future__ import annotations
import argparse
import json
import os
import shutil
import sys

from chisel_ctm import convert

# (registry name, source base file [no .png])  grouped by render type
PLAIN = ["darkbreezeblock", "darksmooth", "darkstamped", "darkstrip",
         "lightbreezeblocks", "lightsmooth", "lightstamped", "lightstrip"]

# name -> source ctm file (compact 32x32, no .png). Base file == name.
CTM = {
    "darkpanel": "darkpanel-ctm",
    "darkpanel2": "darkpanel2-ctm",
    "darkstripes": "darkstripes-ctm",
    "lightpanel": "lightpanel-ctm",
    "lightpanel2": "lightpanel2-ctm",
    "lightstripe": "lightstripe-ctm",
}

# name -> source 3x3 continuous file (48x48, no .png). Base file == name.
# These are running-bond brick sheets: the 3x3 unit tiles continuously across blocks
# (Fusion `continuous`), so the brick rows line up — NOT random per-block variation.
CONTINUOUS = {
    "darktiles": "darktiles-v9",
    "lighttiles": "lighttiles-v9",
}

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_SRC = os.path.normpath(os.path.join(HERE, "..", "nucrete"))
DEFAULT_OUT = os.path.normpath(
    os.path.join(HERE, "..", "src", "main", "resources", "assets", "nucrete", "textures", "block"))


def _src(src_dir: str, name: str) -> str:
    p = os.path.join(src_dir, name + ".png")
    if not os.path.isfile(p):
        sys.exit(f"ERROR: missing source texture: {p}")
    return p


def _write_json(path: str, obj: dict) -> None:
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main() -> None:
    ap = argparse.ArgumentParser(description="Build Nucrete Fusion textures from Chisel-2 art.")
    ap.add_argument("--src", default=DEFAULT_SRC, help=f"Chisel source textures dir (default: {DEFAULT_SRC})")
    ap.add_argument("--out", default=DEFAULT_OUT, help=f"output textures/block dir (default: {DEFAULT_OUT})")
    ap.add_argument("--with-mcmeta", action="store_true",
                    help="also write Fusion .png.mcmeta files (for a standalone resource pack)")
    args = ap.parse_args()

    os.makedirs(args.out, exist_ok=True)
    print(f"src: {args.src}\nout: {args.out}\n")

    # plain
    for name in PLAIN:
        shutil.copy(_src(args.src, name), os.path.join(args.out, name + ".png"))
        print(f"  plain   {name}.png")

    # connecting (compact CTM -> Fusion full)
    for name, ctm_file in CTM.items():
        shutil.copy(_src(args.src, name), os.path.join(args.out, name + ".png"))
        conf, n = convert(_src(args.src, name), _src(args.src, ctm_file),
                          os.path.join(args.out, name + "_full.png"))
        status = "OK" if conf == 0 else f"!! {conf} CONFLICTS"
        print(f"  ctm     {name}.png + {name}_full.png  (tiles={n}, {status})")
        if args.with_mcmeta:
            _write_json(os.path.join(args.out, name + "_full.png.mcmeta"),
                        {"fusion": {"type": "connecting", "layout": "full"}})

    # continuous (v9 3x3 running-bond sheet)
    for name, v9_file in CONTINUOUS.items():
        shutil.copy(_src(args.src, name), os.path.join(args.out, name + ".png"))
        shutil.copy(_src(args.src, v9_file), os.path.join(args.out, name + "_continuous.png"))
        print(f"  contin. {name}.png + {name}_continuous.png")
        if args.with_mcmeta:
            _write_json(os.path.join(args.out, name + "_continuous.png.mcmeta"),
                        {"fusion": {"type": "continuous", "rows": 3, "columns": 3}})

    total = len(PLAIN) + len(CTM) + len(CONTINUOUS)
    print(f"\nDone: {total} variants "
          f"({len(PLAIN)} plain, {len(CTM)} connecting, {len(CONTINUOUS)} continuous).")
    if not args.with_mcmeta:
        print("Note: run `./gradlew runData` to (re)generate models, .mcmeta, recipes, loot, lang and tags.")


if __name__ == "__main__":
    main()
