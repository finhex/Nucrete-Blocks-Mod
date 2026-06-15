MULTI-SIDE block (different faces: top / side / bottom) — e.g. a machine or pillar
==================================================================================
Provide up to three 16x16 PNGs per block, named with the face suffix:
  <name>_top.png
  <name>_side.png      (used for all 4 sides)
  <name>_bottom.png
  example: machine_top.png, machine_side.png, machine_bottom.png

Run ../../convert.py ->
  output/multi_side/<name>/   the textures + <name>.model.json
The example model uses vanilla parent block/cube_bottom_top. For a rotating pillar
look use parent block/cube_column instead (textures: end, side).
(These are plain faces — no connecting. Mixing connecting + multi-side is advanced.)
