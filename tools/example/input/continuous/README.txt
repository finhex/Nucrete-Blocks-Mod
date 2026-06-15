CONTINUOUS block (one big pattern that flows across many blocks)
================================================================
Use this for running-bond bricks, large tiles, murals — anything where the pattern
should continue from block to block (this is how the nucrete "tiles" work).

Put ONE sheet per block here. It must be a grid of 16x16 cells:
  48x48 = 3x3   (3 blocks before it repeats)   <- example: bricks.png
  32x16 = 2x1, 64x64 = 4x4, etc. also fine
NO borders — it just tiles. (This is NOT random: blocks line up by position.)

Run ../../convert.py ->
  output/continuous/<name>/<name>.png + .mcmeta   (type=continuous, rows x cols auto-detected)
  output/continuous/<name>/<name>_preview.png      (wall preview)

In the mod: use a Fusion base model whose `all` texture points at this sheet.
