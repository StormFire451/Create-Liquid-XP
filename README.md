# Create: Liquid XP

A Create addon that turns experience into a fluid you can pipe, store and bottle, with one simple rate everywhere: 1 mB of Liquid XP = 1 XP.

**Minecraft 1.21.1 · NeoForge 21.1.266+ · Create 6.0+ · install on both server and client**

Stand on an XP Drain Plate to turn your levels into Liquid XP, move it with Create pipes, press it into Blocks of Experience, and get it all back later. Supplementaries and Amendments are supported but optional.

![XP Drain Plate](drain-plate-preview.png)

## One density everywhere
| Form | XP |
|---|---|
| 1 mB Liquid XP | 1 |
| Nugget of Experience (Create) | 111 (right-click; sneak = whole stack) |
| Block of Experience (Create) | 1000 |
| Supplementaries jar unit of XP | 333.33 (3 units = 1000) |
| Supplementaries jar full of Liquid XP (12 units) | 4000 |
| XP cauldron level (250 mB, 4 levels) | 250 |

**Nugget sources are rescaled** so the XP economy doesn't explode: every Nugget of Experience output in Create
processing recipes (crushing etc., any addon) has its chance multiplied by 3/111 at datapack load (JEI shows it),
and a global loot modifier keeps each nugget in any loot table with probability 3/111. Each source gives the same
average XP as before, as fewer 111 XP nuggets. Toggle: `rescaleNuggetSources` in `config/liquid_xp-common.toml`.

## Making Blocks of Experience
- **Basin**: 1000 mB Liquid XP + 1 honeycomb, mixer, **low heat** (Create Low Heated's basic burner; falls back to a
  normal heated blaze burner if Create Low Heated isn't installed).
- **Cauldron**: fill a cauldron with 1000 mB Liquid XP (pipe / spout / Supplementaries faucet; 250 mB per level),
  put a lit campfire (or soul campfire, tag `liquid_xp:xp_cauldron_heat_sources`) under it, right-click with a honeycomb.

## Getting XP back out
- Item drain: nugget -> 111 mB, block -> 1000 mB, Bottle o' Enchanting -> 7 mB + bottle.
- Spout: 7 mB + glass bottle -> Bottle o' Enchanting.
- Open-ended pipe: spawns XP orbs worth the mB that flows out.
- XP Drain Plate: hollow copper box under a grate; the Liquid XP inside rises as it fills (block entity renderer). Stand on it, it drains you into a 1,500 mB (1.5 bucket) tank (`drainPerTick`, default 50). Comparator reads the tank.

## Supplementaries (optional)
- Jar on an enchanting table: right-click stores your XP a unit (333/333/334 XP) at a time, sneak + right-click takes it all back.
- A jar is still 12 units, but 12 units of Liquid XP = 4000 XP. Moonlight's soft fluid <-> mB conversion is patched for XP
  (mixin); its faucet <-> fluid-tank helpers refuse XP (they assume 250 mB per unit), use pipes on the jar instead.
- Jars connect directly to Create pipes (any plain fluid, any mB amount; what isn't a whole unit is buffered on the jar).
- Without Amendments: a faucet pours 3 units (1000 XP) from a jar into an empty cauldron at once, making a full XP cauldron.
- Faucets pour into any cauldron one layer at a time (one layer per second, a full cauldron in ~4 s) instead of all at once (mixin).

## Amendments (optional)
- With Amendments installed, Liquid XP goes into Amendments' liquid cauldron instead of our XP cauldron. It holds
  3 units of XP = 1000 XP (mixin) and shows them as 2/3/4 layers, so a full one looks full.
- Pipes/spouts into an empty cauldron make an Amendments cauldron (our handler on minecraft:cauldron, others fluids unchanged);
  pipes fill/drain it in whole units (333/333/334 mB). A faucet from a jar pours one unit per second.
- Honeycomb on a full liquid cauldron of XP with a lit campfire below -> Block of Experience.
- Supplementaries' experience soft fluid is overridden to be Liquid XP. Bottles o' Enchanting no longer go into
  jars (they're only ~7 XP, a jar unit is 333), and you can't drink XP from a jar.

## Build
`./gradlew build` -> `build/libs/`. Needs JDK 21 and a few mod jars in `libs/`; see [libs/README.txt](libs/README.txt).
`./gradlew runServer` runs a self-test (needs Create, optionally Supplementaries + Moonlight + Create Low Heated, in
`run/mods/`), logs `[liquid_xp selftest] PASS/FAIL` and stops.

## License

MIT, see [LICENSE](LICENSE). Not affiliated with Create, Supplementaries or Amendments.
