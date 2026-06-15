CONNECTING block (border vanishes between two of the same block)
================================================================
Two ways to provide a block here:

  A) You DREW the connecting art (full control):
       <name>.png       16x16  the isolated look (border all round)
       <name>-ctm.png   32x32  the connecting sheet (a 2x2 grid of 16x16 tiles;
                               borders/edges/corners drawn in)
       example: panel.png + panel-ctm.png   <-- these show what the border art looks like

  B) You only have a plain tile (let the script add the border):
       <name>.png       16x16  a plain seamless tile, NO border
       (do NOT include a -ctm.png — convert.py will generate it)

Run ../../convert.py ->
   output/connecting/<name>/<name>_full.png  + .mcmeta   (put this in the mod)
   output/connecting/<name>/<name>.png                   (item / standalone look)
   output/connecting/<name>/<name>_preview.png           (wall preview to check)
