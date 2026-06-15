# Texture examples — connecting, single, and multi-side

Example input textures for each kind of block, organised by folder. Look at them, then
replace with your own and run the converter.

```
example/
  input/
    connecting/    panel.png + panel-ctm.png       a CONNECTING block — the border art (with borders)
    continuous/    bricks.png                      a CONTINUOUS pattern across blocks (running-bond bricks)
    multi_side/    machine_top/side/bottom.png     a block with different faces
  convert.py       run this -> fills output/
  output/          generated results (+ wall previews)
```

Run everything:
```bash
cd tools/example
python3 convert.py
```

> A normal all-sides-same block needs **no tool** — drop its 16×16 texture straight into the
> mod and use model parent `block/cube_all`. This folder is only for textures that need processing.

## What each case needs
| Folder | You provide | You get |
| ------ | ----------- | ------- |
| `connecting/` | **base + `-ctm` sheet** (border drawn), **or** just a plain tile (border auto-added) | `<name>_full.png` + `.mcmeta` (the Fusion connecting texture) + a preview |
| `continuous/` | one **grid sheet** (e.g. 48×48 = 3×3), no border | `<name>.png` + `.mcmeta` (`type: continuous`) + a preview |
| `multi_side/` | `_top` / `_side` / `_bottom` tiles | the faces + an example model JSON |

The `connecting/panel*` files are the important reference: open `panel-ctm.png` to see
what the **border / edge / corner art** looks like (32×32 = a 2×2 grid of 16×16 tiles).
If you'd rather not draw that, just drop a single plain tile in `connecting/` and the
script adds the border for you.

## Put results in the mod
Copy the generated `*_full.png` (+ `.mcmeta`) and base `.png` into
`src/main/resources/assets/nucrete/textures/block/`, register the block, then
`./gradlew runData`. Full workflow + the conversion details are in `../README.md`.
