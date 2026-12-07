# • finlandia • Minigames Mod (`v4.0.0`)

A universal **Server + Client Fabric 26.3** minigame hub overhaul featuring a **Grand Floating-Islands Sky Hub** (auto-spawn on join, central beacon plaza, **12 connected themed floating islands** with arched sky-bridges, **walk-in shimmering portals**, interactive **Island Villager NPCs**, and a **Survival Overworld Portal Island**), a **Right-Side HUD Panel**, a **54-slot Nether Star Game Selector**, **Void Bed Wars**, and **10 authentic, full community-created Minecraft minigame maps** ported & pre-verified on **Minecraft 26.3** inside their own isolated custom dimensions!

## Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak.
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul (`3.0.2` → **`4.0.0`**).

## What's New in `v4.0.0` (Grand Floating-Islands Hub + 7 New Authentic Minigames!)
- **Grand Floating-Islands Sky Hub (Auto-Spawn on Join)**:
  - Every player automatically spawns onto the lush central **• finlandia • Sky Hub** island (`finlandia:void_arena`) featuring a glowing beacon plaza, trees, lanterns, waterfalls, and **12 arched sky-bridges** leading to themed floating islands.
  - Enter any of the **11 Minigames** or the **Survival Overworld** via **walk-in glowing portal arches**, right-clicking **Island Villager NPCs**, or the **54-slot `★ Game Selector` Nether Star** (`/menu`).
  - Seamless state preservation between the Sky Hub, Survival Overworld (`/survival`), and all 11 minigames.
- **7 Authentic Community Maps Imported & Ported to MC 26.3**:
  1. **Pillars of Fortune** (`finlandia:pillars_of_fortune` — *JK's Pillars of Fortune v1.4.1*, native MC 26.3): Procedural bedrock pillars over the void with timed random items, presets, and custom events.
  2. **Lucky Block Pillars** (`finlandia:lucky_pillars` — *Lucky Block Challenge: Lucky Pillars* by kesselot + native Fabric 26.3 **`finlandia:lucky_block`**): 9 towers of 20 golden **`?`** Lucky Blocks over the void with 36 chaotic classic outcomes (OP gear, knockback sticks, gem fountains, primed TNT, lightning, wishing wells, Lucky Bob, creepers, wolves & more!).
  3. **Ultimate Spleef** (`finlandia:spleef` — *Ultimate Spleef v1.5.1* by _TheSwagUnicorn_, native MC 26.3 Realms-accepted): 16 stages, 10 unique kits, multi-layer arenas, and 34 custom achievements.
  4. **Elytra Race** (`finlandia:elytra_race` — *►Elytra Racing!◄ v1.5* by kingzonas, ported `1.16.5 → 26.3`): 3-lap aerial ring course with firework boost rings, item rings (Snowballs, Bombs, Sky Mines), custom particle trails, hats & lap timer.
  5. **Mob Hide & Seek** (`finlandia:mob_hide_and_seek` — *Hide And Seek Ultimate [26.1.2]* by Mynoteet & Xerneas02): Shape-shift into real Minecraft mobs, blocks, or ghosts across multiple maps with 5 Seeker abilities, 10 integrated datapacks, and 598 custom map artworks (`+2000` offset).
  6. **Prop Hunt** (`finlandia:prop_hunt` — *Prop Hunt v2* by TheDanStudio, ported `1.21.4 → 26.3`): Garry's Mod-style Blue vs Orange Prop Hunt across 6 handcrafted maps, weapon shop & custom block disguise models.
  7. **Murder Mystery** (`finlandia:murder_mystery` — *Backstabbed! v1.3.4* by Bagel Buddies, ported `1.21.4 → 26.3`): Classic Murderer, Gunner & 10-scrap Innocents across themed maps with 281 structures, 157 custom map artworks (`+4000` offset), crates & cosmetics.
- **Beaconators Removed**: Removed the older public Beaconators build since the true Realms edition is not publicly released.
- **Merged Client Resource Pack**: All custom models, textures, item definitions (`carrot_on_a_stick` chained dispatch), and custom sounds from Hide And Seek, Prop Hunt, Backstabbed!, and Ultimate Spleef are cleanly bundled into the mod JAR with zero conflicts.

## All 11 Included Minigames
1. **Void Bed Wars** (`finlandia:void_arena` — Small / Medium / Large maps, 2/3 Ready-Up, proximity-visible **`Nothing Block`** border, Adventure Ghost Mode, dual Villager Shops)
2. **Makers Wars II** (`finlandia:makers_wars` — *Official MineMakers Team `v2.4.0`*, native MC 26.3)
3. **Dungeon of the Arbalist** (`finlandia:arbalist` — *Official Command Realm `v1.1.4`*, ported `1.20.1 → 26.3`)
4. **Island Fall** (`finlandia:island_fall` — *Official Minermen Team Realms Map*, ported `1.16.4 → 26.3`)
5. **Pillars of Fortune** (`finlandia:pillars_of_fortune` — *JK's Pillars of Fortune `v1.4.1`*, native MC 26.3)
6. **Lucky Block Pillars** (`finlandia:lucky_pillars` — *kesselot Lucky Pillars + native `finlandia:lucky_block`*)
7. **Ultimate Spleef** (`finlandia:spleef` — *Official Ultimate Spleef `v1.5.1`*, native MC 26.3)
8. **Elytra Race** (`finlandia:elytra_race` — *Official ►Elytra Racing!◄ `v1.5`*, ported `1.16.5 → 26.3`)
9. **Mob Hide & Seek** (`finlandia:mob_hide_and_seek` — *Official Hide And Seek Ultimate*, ported `26.1.2 → 26.3`)
10. **Prop Hunt** (`finlandia:prop_hunt` — *Official Prop Hunt v2*, ported `1.21.4 → 26.3`)
11. **Murder Mystery** (`finlandia:murder_mystery` — *Official Backstabbed! `v1.3.4`*, ported `1.21.4 → 26.3`)

## Installation (Server + Client)
1. Install **Fabric Loader `0.20.1+`** + **Fabric API `0.169.0+26.3`** for **Minecraft 26.3** (Java 25).
2. Drop `finlandia-minigames-4.0.0-mc26.3-fabric.jar` into `mods/` on both server and client.
3. **Important**: Create a **fresh world** for `v4.0.0` so Minecraft registers all 11 custom minigame dimensions cleanly!

## Commands
- `/hub` or `/lobby` — Warp to the Grand Floating-Islands Sky Hub from anywhere
- `/survival` — Warp to (or return to) the regular Survival Overworld with full inventory snapshot preservation
- `/menu` or right-click **`★ Game Selector`** — Open the 54-slot 11-game selector GUI
- `/play <game>` — Warp directly into any game (`bedwars`, `makerswars`, `arbalist`, `islandfall`, `pillars`, `luckypillars`, `spleef`, `elytrarace`, `mobhide`, `prophunt`, `murdermystery`)
- `/ready` or `/bw ready` — Toggle Ready-Up in Bed Wars lobby (2/3 rounded up to start)
- `/bw size <small|medium|large>` — Pick Small, Medium, or Large Bed Wars arena
- `/leave` or `/exit` — Cleanly exit your current game/map and restore your state
- `/finlandia` — Show server status & version (`4.0.0`)
