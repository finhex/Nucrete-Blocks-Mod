# Nucrete Blocks — NeoForge 1.21.1

A faithful port of **Chisel 2**'s `nucrete` set ("Structural Concrete") to **NeoForge 1.21.1**,
with connected & continuous textures powered by the **Fusion (Connected Textures)** mod.

Source reference: `chisel-2.16.15-GTNH` (Minecraft 1.7.10). In the original, `nucrete` was a *single*
block with 16 metadata variants. Modern Minecraft has no block metadata, so each variant is its own
block here (16 blocks: 8 dark + 8 light).

---

## Block characteristics (ported from Chisel 2)

The original definition (`team.chisel.Features$65`):

| Chisel 2 (1.7.10)                | NeoForge 1.21.1 equivalent                    |
| -------------------------------- | --------------------------------------------- |
| `Material.rock`                  | opaque full cube, **needs a pickaxe**         |
| `setHardness(5.0F)`              | `.strength(5.0F, …)` — destroy speed 5.0      |
| `setResistance(10.0F)`           | blast resistance **6.0** (see note)           |
| `soundTypeStone`                 | `SoundType.STONE`                             |
| `ChiselTabs.tabStoneChiselBlocks`| custom **Nucrete Blocks** creative tab        |

> **Blast-resistance note:** In 1.7.10, `setResistance(r)` stores `r × 3` and
> `getExplosionResistance()` returns `that / 5`, i.e. an effective value of `r × 0.6`.
> So Chisel's `setResistance(10)` produces a real blast resistance of **6.0** — identical to
> vanilla stone. The behaviourally-faithful modern value is therefore `6.0F`, not `10.0F`.

All 16 blocks: require a pickaxe to drop (`requiresCorrectToolForDrops` + `minecraft:mineable/pickaxe`,
any tier), drop themselves, stone sounds, hardness 5.0, blast resistance 6.0.

---

## The 16 variants — what connects and what doesn't

Connection type is determined by which texture files Chisel shipped:
`-ctm` = a 2×2 compact connected-texture sheet; `-v9` = a 3×3 continuous (running-bond) sheet; neither = plain.

| # (meta) | Block id            | Display name                | Texture(s)                    | Connection (Fusion)        |
| :------: | ------------------- | --------------------------- | ----------------------------- | -------------------------- |
| 0        | `darkbreezeblock`   | Dark Concrete Breezeblocks  | `darkbreezeblock`             | **None** (plain)           |
| 1        | `darkpanel`         | Dark Concrete Panel         | `darkpanel` + `-ctm`          | **Connecting** · `full`    |
| 2        | `darkpanel2`        | Dark Concrete Panel II      | `darkpanel2` + `-ctm`         | **Connecting** · `full`    |
| 3        | `darksmooth`        | Dark Smooth Concrete        | `darksmooth`                  | **None** (plain)           |
| 4        | `darkstamped`       | Dark Stamped Concrete       | `darkstamped`                 | **None** (plain)           |
| 5        | `darkstrip`         | Dark Concrete Strip         | `darkstrip`                   | **None** (plain)           |
| 6        | `darkstripes`       | Dark Concrete Caution Tape  | `darkstripes` + `-ctm`        | **Connecting** · `full`    |
| 7        | `darktiles`         | Dark Concrete Tiles         | `darktiles` + `-v9`           | **Continuous** · 3×3           |
| 8        | `lightbreezeblocks` | Light Concrete Breezeblocks | `lightbreezeblocks`           | **None** (plain)           |
| 9        | `lightpanel`        | Light Concrete Panel        | `lightpanel` + `-ctm`         | **Connecting** · `full`    |
| 10       | `lightpanel2`       | Light Concrete Panel II     | `lightpanel2` + `-ctm`        | **Connecting** · `full`    |
| 11       | `lightsmooth`       | Light Smooth Concrete       | `lightsmooth`                 | **None** (plain)           |
| 12       | `lightstamped`      | Light Stamped Concrete      | `lightstamped`                | **None** (plain)           |
| 13       | `lightstrip`        | Light Concrete Strip        | `lightstrip`                  | **None** (plain)           |
| 14       | `lightstripe`       | Light Concrete Caution Tape | `lightstripe` + `-ctm`        | **Connecting** · `full`    |
| 15       | `lighttiles`        | Light Concrete Tiles        | `lighttiles` + `-v9`          | **Continuous** · 3×3           |

**Summary:** 6 connecting (panel, panel II, caution-tape × dark/light) · 2 continuous (tiles × dark/light) ·
8 plain (breezeblock, smooth, stamped, strip × dark/light).

Connecting blocks connect **only to the same variant** (`is_same_block`) — exactly like Chisel, where
CTM matched same block **and** same metadata.

---

## Recipes

### Crafting (faithful to Chisel)
The original Chisel recipe yields **8 × Dark Concrete Breezeblocks** (meta 0):

```
gravel  clay   gravel        X Y X
sand    gravel sand     =    S X S      ->  8 × nucrete:darkbreezeblock
gravel  clay   gravel        X Y X
```
(`X` = gravel, `Y` = clay ball, `S` = sand)

### Stonecutter = the modern "chisel"
Chisel 2 let you cycle every variant in a carving group with the chisel tool. The modern analog is the
**stonecutter**: any nucrete block (item tag `#nucrete:nucrete`) can be cut into any of the 16 variants
(1:1). This reproduces the "convert freely between variants" workflow without a custom tool.

---

## Connected textures (Fusion)

**Fusion (Connected Textures)** is a *required client dependency* (declared in `neoforge.mods.toml`).
It is entirely resource-pack driven — there is **no compile-time dependency** and no Java glue.

Each connecting/continuous texture gets a `.mcmeta` describing its Fusion type, e.g.:

```jsonc
// darkpanel_full.png.mcmeta
{ "fusion": { "type": "connecting", "layout": "full" } }

// darktiles_continuous.png.mcmeta
{ "fusion": { "type": "continuous", "rows": 3, "columns": 3 } }
```

…and the block model uses Fusion's loader:

```jsonc
// models/block/darkpanel.json
{
  "loader": "fusion:model", "type": "connecting",
  "parent": "minecraft:block/cube_all",
  "textures": { "all": "nucrete:block/darkpanel_full", "particle": "nucrete:block/darkpanel" },
  "connections": [ { "type": "is_same_block" } ]
}
```

Item models always use the plain 16×16 texture so inventory icons look clean.

### How the CTM textures were converted
Chisel's `-ctm` sheets are the classic **compact CTM** format: a 2×2 grid of 16×16 tiles, from which a
face is assembled out of four 8×8 *quarters* chosen by neighbour state. Fusion's `full` layout instead
wants a pre-rendered **128×96 (8×6)** sheet of 47 tiles.

The conversion was done by re-implementing Chisel's exact quarter-selection algorithm (decompiled from
`team.chisel.ctmlib.CTM` / `TextureSubmap`) and Fusion's exact tile ordering (from
`FullLayoutHandler#getTilePos`), then assembling every Fusion tile from the Chisel quarters. Both engines
ignore a diagonal neighbour unless its two edge neighbours are present, so the two layouts map 1:1 with
**zero conflicts** — the conversion is lossless. Verified by simulating walls (clean perimeter borders,
seamless interiors, continuous caution-tape diagonals).

---

## Build

Requires JDK 21.

```bash
./gradlew build          # -> build/libs/nucrete-1.0.0.jar
./gradlew runClient      # launch a dev client (Fusion not auto-installed in dev)
```

Drop the built jar **and** Fusion (Connected Textures) into your `mods/` folder.

- Minecraft: 1.21.1
- NeoForge: 21.1.233 (see `gradle.properties`)
- Fusion: 1.2.11+ (client)
