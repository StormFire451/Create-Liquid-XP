# Create: Liquid XP (NeoForge 1.21.1, Create 6.0.10)

- **XP Drain Plate**: stand on it (a carpet on top is fine) and it drains XP into an internal 10,000 mB tank (50 XP/tick by default).
  Right-click it to see the tank level. Pipes can pull Liquid XP out of any side.
- **Liquid XP**: 1 XP point = 1 mB.
- **Bottling**: Create Spout over a glass bottle, 7 mB -> Bottle o' Enchanting.
- **Pour out**: open-ended Create pipe spawns XP orbs worth the mB that flows out.
- **Config**: `config/liquid_xp-common.toml` -> `drainPerTick`.
- **Plate recipe**: 3 lapis on top; fluid pipe, copper casing, fluid pipe on the bottom row.

## Build the jar (easiest: GitHub)
1. Create an empty repo on github.com, push this folder (or drag-and-drop all files in the web uploader).
2. Open the repo's Actions tab, wait for "Build mod" to go green, download `create-liquid-xp-jar` from the run's Artifacts.
3. Unzip it, drop the jar into your mods folder (needs Create 6.0.10 + NeoForge 21.1.266).

## Build locally instead
Install JDK 21 and Gradle 8.10+, then in this folder: `gradle build`. Jar ends up in `build/libs`.
If the Create download fails, copy your Create jar into `libs/` and rebuild.
