# Nucrete texture tools

Scripts that convert **Chisel-2** connected-texture art into the **Fusion** texture
formats this mod uses. Run them yourself whenever you change/add textures.

Only dependency: **Pillow** — `pip install pillow` (or `python3 -m pip install pillow`).

| Script | What it does |
| ------ | ------------ |
| `chisel_ctm.py` | Core converter: one Chisel *compact* CTM (16×16 base + 32×32 `-ctm`) → one Fusion `full` sheet (128×96). Lossless; prints a conflict count that should be 0. |
| `generate_nucrete_textures.py` | Batch: reads the whole Chisel `nucrete/` set and writes every block texture into the mod's `textures/block/` folder. |
| `preview_ctm.py` | Renders a simulated in-world wall so you can eyeball that a CTM sheet is correct. |
| `example/` | **Runnable input→output demo** — see `example/README.md`. Drop your own textures into `example/input/` and run `python3 example/convert_example.py`. |

## Typical workflow

```bash
cd tools

# 1. (optional) verify a source sheet is a real 2x2 compact CTM
python3 preview_ctm.py ../nucrete/darkpanel.png ../nucrete/darkpanel-ctm.png --shape solid
#    -> ctm_preview.png : should show one clean border around a seamless block

# 2. rebuild all mod textures from the Chisel art in ../nucrete
python3 generate_nucrete_textures.py

# 3. regenerate the JSON side (models, .mcmeta, recipes, loot, lang, tags)
cd ..
./gradlew runData
```

## Converting a single texture

```bash
python3 chisel_ctm.py <base16.png> <ctm32.png> <out_full.png>
```

## How the conversion works (short version)

Chisel's `-ctm.png` is a 2×2 grid of 16×16 tiles; a face is built from four 8×8
*quarters* chosen by neighbour state (falling back to the plain base texture).
Fusion's `full` layout is a pre-rendered 8×6 sheet of 47 tiles. `chisel_ctm.py`
re-implements Chisel's quarter-selection (`team.chisel.ctmlib.CTM`) and Fusion's
tile ordering (`FullLayoutHandler#getTilePos`) and assembles every Fusion tile
from the Chisel quarters. Because both engines only consider a diagonal when its
two edges connect, the mapping is 1:1 (zero conflicts).

`-v9.png` (48×48 = 3×3) sheets are running-bond brick patterns whose 3×3 unit tiles
continuously across blocks. They map directly to Fusion's `continuous` type
(rows 3, columns 3) — no conversion needed, just copied to `<name>_continuous.png`.
(Fusion also has a `random` type for per-block variation; these sheets are continuous,
not random — using `random` scrambles the brick courses.)

## Adding a new block

1. Drop the Chisel art into `../nucrete/` (`<name>.png`, plus `<name>-ctm.png`
   for connecting or `<name>-v9.png` for continuous).
2. Add the name to the matching list in `generate_nucrete_textures.py`
   (`PLAIN`, `CTM`, or `CONTINUOUS`).
3. Register the block in `src/main/java/com/nucrete/NucreteBlocks.java` (and add it
   to the `CTM`/`CONTINUOUS` sets + `DISPLAY_NAMES` there).
4. `python3 generate_nucrete_textures.py && cd .. && ./gradlew runData`
