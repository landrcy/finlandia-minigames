# • finlandia • Minigames Mod (`v5.0.1`)

A universal **Server + Client Fabric 26.3** minigame hub overhaul featuring a **Monumental 8-Island Grand Floating-Islands Sky Hub** (central radius-26 plaza + 8 huge radius-17 themed game islands with signature landmarks, wide arched bridges, walk-in shimmering portals, Villager NPCs & Survival Overworld), **Authentic Hypixel 4-Team Bed Wars Maps** (**Dreamgrove**, **Eastwood**, and **Aquarium**), a **Deeply Polished & Live-Verified Dungeon of the Arbalist**, and **6 full community-created Minecraft minigame maps** ported & pre-verified on **Minecraft 26.3** with zero achievement toast clutter!

## Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak (`5.0.0` → **`5.0.1`**).
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul (`4.0.0` → `5.0.0`).

## What's New in `v5.0.1`
- **Underground Flush Hub Beacon**: Moved the central emerald pyramid (`y-3`) and beacon (`y-2`) completely underground with a sleek flush light-blue glass tile (`y`) ringed by sea lanterns — zero protruding glass block sticking up out of the plaza floor!
- **Full-Sky Leaf & Animal Cleanup**: Added fast chunk-section sky-dome clearing (`Y+1..Y+160`, `r <= 111`) and continuous stray animal/mob sweeping on the Hub so floating tree leaves, dirt blocks, and stray sky animals (sheep/mobs on legacy saves) are completely eliminated, made Hub trees persistent (`PERSISTENT=true`), and kept Spleef snowmen as static statues.

## What's New in `v5.0.0`
- **Deep *Dungeon of the Arbalist* Overhaul & Bug-Fix**:
  - **Zero Lingering Potion Clouds**: Fixed MC 26.3's `AreaEffectCloud` `DEFAULT_RADIUS = 3.0f` & `WaitTime = 20` regression across all 300+ Arbalist marker summons, 24 passenger door/boss clouds, 29 region command blocks, and 27 structure command blocks (`Radius:0.0f, WaitTime:-2147483648`).
  - **100% Working Lobby Interactables**: Fixed MC 26.3 `SignBlockEntity.allow_op_features: 1b` & `is_waxed: 1b` on all clickable Map/Size/Difficulty signs (both baked & dynamically re-placed), fixed the ready-up `knowledge_book` (`minecraft:recipes=["minecraft:stick"]` so `Stats.ITEM_USED` fires on click!), fixed the `pregame:not_enough_players` namespace typo, and fixed `game:hit` / `game:punch_kill` projectile damage tags for MC 26.3.
  - **Fixed Stuck-In-Generation Bug**: Preserved `(0, 0)` chunk force-loading across every `forceload remove all` (`game:start`, `cutscene/over`, `game:end`) + `RealMapGame` tick safeguard so the RNG chest at `(0, 1, 0)` always loads and generates full 5×5 / 7×7 procedural dungeon rooms, hallways, shops & spawnpoints cleanly.
- **Real Hypixel 4-Team Bed Wars Maps (No More Scaled Stone Boxes!)**:
  - **Small — Dreamgrove**: Authentic Hypixel fast-rush enchanted tree & terrace map (`145×145`, 4 bases, 4 Diamond gens, 4 Emerald gens).
  - **Medium — Eastwood**: Authentic Hypixel timber-canyon classic (`149×149`, 4 bases with Team Chests & Ender Chests, 4 Diamond gens, 4 Emerald gens).
  - **Large — Aquarium**: Authentic Hypixel grand glass fish-tank arena (`187×187`, coral arches & bridges, 4 bases, 4 Diamond gens, 4 Emerald gens).
  - Select maps directly via the lobby Map Selector GUI or `/bw size <small|medium|large|dreamgrove|eastwood|aquarium>`.
- **Much Bigger Grand Floating-Islands Sky Hub (8 Mega Islands)**:
  - Central Hub Plaza expanded to **radius 26** (`53×53`) with an emerald-beacon fountain, tall custom trees, flower gardens, lantern gazebos & void waterfalls.
  - **8 Huge Satellite Islands** (**radius 17**, `35×35` — **4.5× larger area** than v4.0.0!) connected by wide 5-block arched bridges, each with custom world-themed landmark architecture, a 7×6 walk-in shimmering portal arch, Villager NPC & hologram.
- **Streamlined 7-Game Roster & Clean Achievements**:
  - Removed Lucky Block Pillars, Murder Mystery, Mob Hide & Seek, and Prop Hunt (slimming the mod JAR dramatically!).
  - Stripped cosmetic achievement popups/tabs across all remaining maps while preserving invisible gameplay-trigger advancements (`mw:*`, `jkpof:*`, `game:hit`, etc.).

## All 7 Included Minigames
1. **Bed Wars** (`finlandia:void_arena` — Real Hypixel Maps: **Dreamgrove**, **Eastwood**, **Aquarium**, 2/3 Ready-Up, **`Nothing Block`** skylight border, Adventure Ghost Mode, dual Villager Shops)
2. **Makers Wars II** (`finlandia:makers_wars` — *Official MineMakers Team `v2.4.0`*, native MC 26.3)
3. **Dungeon of the Arbalist** (`finlandia:arbalist` — *Official Command Realm `v1.1.4`*, deeply polished for MC 26.3)
4. **Island Fall** (`finlandia:island_fall` — *Official Minermen Team Realms Map*, ported `1.16.4 → 26.3`)
5. **Pillars of Fortune** (`finlandia:pillars_of_fortune` — *JK's Pillars of Fortune `v1.4.1`*, native MC 26.3)
6. **Ultimate Spleef** (`finlandia:spleef` — *Official Ultimate Spleef `v1.5.1`*, native MC 26.3 Realms)
7. **Elytra Race** (`finlandia:elytra_race` — *Official ►Elytra Racing!◄ `v1.5`*, ported `1.16.5 → 26.3`)

## Installation (Server + Client)
1. Install **Fabric Loader `0.20.1+`** + **Fabric API `0.169.0+26.3`** for **Minecraft 26.3** (Java 25).
2. Drop `finlandia-minigames-5.0.1-mc26.3-fabric.jar` into `mods/` on both server and client.
3. **Recommended**: Create a **fresh world** for `v5.0.1` (existing worlds also auto-upgrade the Sky Hub to the underground beacon + clear sky + 8 mega islands, and refresh polished Arbalist map files cleanly!).

## Commands
- `/hub` or `/lobby` — Warp to the Grand Floating-Islands Sky Hub from anywhere
- `/survival` — Warp to (or return to) the regular Survival Overworld with full inventory snapshot preservation
- `/menu` or right-click **`★ Game Selector`** — Open the 54-slot 7-game selector GUI
- `/play <game>` — Warp directly into any game (`bedwars`, `makerswars`, `arbalist`, `islandfall`, `pillars`, `spleef`, `elytrarace`)
- `/ready` or `/bw ready` — Toggle Ready-Up in Bed Wars lobby (2/3 rounded up to start)
- `/bw size <small|medium|large|dreamgrove|eastwood|aquarium>` — Switch between the 3 real Hypixel Bed Wars maps
- `/leave` or `/exit` — Cleanly exit your current game/map and restore your state
- `/finlandia` — Show server status & version (`5.0.1`)
