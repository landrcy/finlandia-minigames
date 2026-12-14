# • finlandia • Minigames Mod (`v5.12.2`)

A true **single-JAR drop-in Server + Client Fabric 26.3** minigame hub — **Fabric API is bundled inside the mod JAR** (no separate Fabric API download required!) AND includes **built-in Dual-Relay Online Singleplayer World Hosting** (e4mc + pure-TCP fallback, host your singleplayer world to friends with 1 click!). Features **16 Active Minigames**, including **Letter Wipe (MC 26.3)**, **Swing & Swarm**, **All-Games Testing Grounds**, **Gun Game**, **Unlimited-Player ROUNDS FFA**, **Kit Evolution FFA**, **Makers Wars II**, **The Pit**, **12 Bed Wars Maps**, **13 SkyWars Maps**, **Pillars of Fortune**, **TNT Fall**, and the **Organic Alpine Sakura Sky Hub**!

## Versioning Policy (`X.Y.Z`)
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul or core rewrite (`4.0.0` → `5.0.0`).
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding or unvaulting a brand-new minigame (`5.7.0` ROUNDS, `5.8.0` Kit Evolution FFA, `5.9.0` Gun Game, `5.10.0` Swing + Testing Grounds, `5.11.0` Class Trees, **`5.12.0` Letter Wipe**).
- **Patch (`+0.0.1`)**: Any update, new perks, new maps, balance tweak, or bug fix.
- **Full Version Archive & Patch Notes (`v1.0.0` – `v5.12.2`, all 128 versions downloadable!)**: See **[CHANGELOG.md](CHANGELOG.md)** or browse all **[GitHub Releases](https://github.com/landrcy/finlandia-minigames/releases)**!

## What's New in `v5.12.2` — Tighter `0.3s` Parry Window & Permanent Letter Wipe Blocks!
- **`0.3s` (`6`-tick) Parry Window**:
  - Tightened **ROUNDS `Parry Master`** base parry stance from `0.5s` → **`0.3s`** (`6` ticks, scaling `+0.1s` per extra stack) in [`RoundsGame.java`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java) & [`RoundsPerk.java`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java).
  - Tightened **Katana Samurai Parry** (Gun Game / Testing Grounds) from `0.6s` → **`0.3s`** (`6` ticks) in [`FinlandiaMeleeWeaponItem.java`](src/main/java/io/github/landrcy/finlandia/gungame/FinlandiaMeleeWeaponItem.java).
- **Letter Wipe — Wiped Blocks Disappear Forever**:
  - Updated [`LetterWipeCycle.java`](src/main/java/io/github/landrcy/finlandia/letterwipe/LetterWipeCycle.java) so non-matching blocks deleted by a Letter Wipe sweep stay gone **permanently** (removed the restore-up pass!).

## What's New in `v5.12.1` — Letter Wipe Full Survival Mode Fix
- **Fixed Block Breaking & Full Survival Mode in Letter Wipe**:
  - Added `onBeforeBlockBreak`, `onUseBlock`, and `onAttackEntity` overrides in [`LetterWipeGame.java`](src/main/java/io/github/landrcy/finlandia/letterwipe/LetterWipeGame.java) so players in active Letter Wipe worlds can freely break blocks, place blocks, craft, smelt, and play full vanilla Survival (previously `FinlandiaGame`'s default `onBeforeBlockBreak` returned `false`, cancelling all block breaking!).
  - Explicitly enforced `GameType.SURVIVAL` after teleporting into the fresh world and on respawn, and wired `/ready` in `FinlandiaArcadeManager.toggleReady` for Letter Wipe!

## What's New in `v5.12.0` — Brand-New Minigame: **LETTER WIPE (Ported to MC 26.3!)**
- **Faithful MC 26.3 Port of `letterwipe-1.0.1`**:
  - Every interval (default **60s**, customizable in the Waiting Lobby: `30s / 45s / 60s / 90s / 120s`), a random letter **`A–Z`** is announced via Title + Chat + Pling sound!
  - **2 seconds later**, a 3×3-chunk vertical sweep wipes every block layer-by-layer (5 layers/tick) from build limit down to bedrock, pauses 3 seconds at the bottom, then sweeps back up restoring every block & BlockEntity (chests, furnaces, signs, etc.) without dropping loot — **ONLY blocks whose English name starts with that letter survive!**
- **Brand-New Random-Seed World Every Run + Automatic Full Progress Deletion**:
  - Every time a match starts, spins up a pristine, isolated **random-seed Overworld + Nether + End trio** (`finlandia:letterwipe_overworld`, `letterwipe_nether`, `letterwipe_end`) with native portal routing, fresh Ender Dragon fight, natural day/night, and snapshotted Survival advancements!
  - **Auto-Deletes All Progress When Empty**: The moment everyone leaves Letter Wipe, all active sweeps cancel, Survival states/advancements restore cleanly, and `DynamicRandomWorldManager.disposeWorldTrio` closes & **permanently deletes the isolated world folders from disk** so the next game starts 100% fresh!
- **Sky Parkour Waiting Lobby, Config GUI & Commands**:
  - Customize **Wipe Interval**, **Shared (Synced) vs Per-Player Letters**, **PvP**, and **Keep Inventory** in the lobby GUI, plus use `/letterwipe now [a-z]`, `/letterwipe toggle|on|off`, `/letterwipe status`, or `/lw`!

## What's New in `v5.11.3` — Vaulted Class Trees
- **Class Trees Vaulted**: Removed **Class Trees** from active Game Selector rotation and `/play` aliases (codebase & assets preserved in the repo for easy future unvaulting), restoring the clean **15-game** active selector layout!

## What's New in `v5.11.2` — 100% Universal Kill Tracking Fix Across All 35 Class Trees Kits!
- **Fixed Missing Kills on Magic, Fire/Burn, Necromancer Wraiths, Launch/Fall & Void Knock-Offs**:
  - Attached the real player attacker (`indirectMagic(player, player)`) to **Apprentice (Arcane Bolt)**, **Cryomancer (Glacial Spike)**, and **Arcanist (Chain Lightning)** spells (previously used unattributed `magic()`/`freeze()` so spell kills granted 0 kills!).
  - Added universal damage-credit tracking (`onLivingDamage` + `resolveKiller`) for **BOTH players AND Arena Challengers**, covering **Soul Wraith minion kills**, **Pyromancer/Elementalist fire-burn ticks**, **Lumberjack/Titanfist/Heavyweight/Colossus/Monk fall-damage kills**, **Snare Traps**, **Arrows/Crossbows**, and **Void knock-offs** (including 1v1 Duel wins!), plus instant sidebar HUD sync on every kill!

## What's New in `v5.11.1` — True 3D Knuckle-Fitted Dual Brawler Gauntlets & One-Click `Unlock All Kits` Button!
- **True 3D Knuckle-Fitted Brawler Gauntlets (Both Hands!)**:
  - Replaced all 7 flat 2D Brawler fist items (`ct_brawler_wraps`, `ct_heavy_gauntlets`, `ct_titan_fists`, `ct_grappler_wraps`, `ct_boxer_gloves`, `ct_monk_wraps`, `ct_champ_gloves`) with **true multi-element 3D knuckle-encasing gauntlets** (hand sleeve, wrist cuff, front raised knuckle bar, punch cap, and thumb guard) precisely aligned directly onto the player's actual 3D knuckles (`translation: [0.0, -2.0, 1.5]`) with a clean boxing-guard FPS pose!
  - Every Brawler kit now automatically equips a **matching 3D knuckle gauntlet on BOTH your right hand AND your left offhand** (both in the FFA Arena & Duel Pit AND in Sky Hall preview — plus on the Sky Hall Brawler Master NPC and Cyan Challenger bot!).
- **One-Click `✦ Unlock All Kits` Button in Class Evolution Tree**:
  - Added a glowing Emerald **`✦ Unlock All Kits`** button right on the top bar (**Slot 5**) of [`ClassTreeMenu`](src/main/java/io/github/landrcy/finlandia/classtrees/ClassTreeMenu.java): 1 click instantly unlocks all **35/35 kits across all 5 Class Trees** and saves permanently (`config/finlandia_class_trees.json`), while still letting you Shift-Click Prestige/Reset anytime!

## What's New in `v5.11.0` — Brand-New Minigame: **CLASS TREES** (5 Classes × 3-Tier Branching Evolution Trees = 35 Kits!)
- **5 Color-Themed Classes & 35 Branching Kits** (Tier 1 Starter `0 kills` → 2 Tier 2 Branches `3 kills` → 4 Tier 3 Final Evolutions `10 kills`):
  1. **Sword (Crimson Red Wing)**: `Swordsman` → `Greatsword` (`Colossus`, `Crusader`) | `Duelist` (`Assassin`, `Blademaster`)
  2. **Archer (Emerald Green Wing)**: `Archer` → `Marksman` (`Sniper`, `Arbalist`) | `Ranger` (`Scout`, `Trapper`)
  3. **Axe (Amber Gold Wing)**: `Axeman` → `Executioner` (`Berserker`, `Juggernaut`) | `Viking` (`Raider`, `Lumberjack`)
  4. **Magic (Arcane Purple Wing)**: `Apprentice` → `Elementalist` (`Pyromancer`, `Cryomancer`) | `Arcanist` (`Stormcaller`, `Necromancer`)
  5. **Brawler (Electric Cyan Wing)**: `Brawler` → `Heavyweight` (`Titanfist`, `Grappler`) | `Boxer` (`Monk`, `Champion`)
- **30 Authentic Vanilla-Style Custom Weapon Models (`16×16` Mojang Pixel-Density)**: Thicker Greatswords, broad Colossus Claymore, slim Rapier, compact Dagger, double-headed Battleaxe, jagged Cleaver, curved Viking Axe, 5 animated 4-stage Bows (Longbow, Sniper Bow, Shortbow, Wind-Bow, Hunter Bow), 6 elemental Wands/Staffs, and 7 vanilla knuckle-wraps & boxing gloves!
- **Floating 5-Wing Pentagonal Sky Hall + Drop-In Multi-Zone FFA Arena + 1v1 Duel Pad**:
  - Walk to any colored wing (each with a glowing 3D branching tree wall mural + Class Master NPC) or right-click your **Class Evolution Tree** Nether Star to open the interactive 54-slot visual branching skill-tree GUI, then jump straight down the central glass drop-shaft into the multi-zone FFA battleground below!
  - Step onto the South Gold **1v1 Duel Pad** for instant 1v1 duels (+2 bonus class kills to the winner!).
  - **Permanent Saved Progression + Prestige Stars** (`config/finlandia_class_trees.json`) + **4 solo-friendly Arena Challengers** so you can grind kills and unlock all 35 kits solo OR in multiplayer!

## What's New in `v5.10.22` — Always-Anchored Swing Arms, Synced Swarm Bow & Zero-Lag Gun ADS!
- **Swing Arms & All 1st-Person Body Forms Never Detach or Cut Off**:
  - Anchored 1st-person Elastic Swing Arms, Stretch Punch, Tank Cannon Barrel, Finger Gun Forearm, and Drill Torpedo Mounting Shaft cleanly **behind the lower camera near-plane (`-look * 0.25..0.35`)** so they ALWAYS extend seamlessly off the screen edge with **ZERO floating cut-off stumps** at any angle or FOV!
  - Embedded 3rd-person (`F5` / multiplayer) stretched arms deeply into the torso shoulder socket (`socketEmbed = 0.12`) so arms NEVER detach during fast swings or turns.
- **Swarm Bow 100% Synced Up to Your Own Bow**:
  - Added [`SwingSwarmBowSyncMixin`](src/main/java/io/github/landrcy/finlandia/mixin/SwingSwarmBowSyncMixin.java) + live Bow draw mirroring in [`SwingSwarmManager`](src/main/java/io/github/landrcy/finlandia/swing/SwingSwarmManager.java): whenever you hold & draw your Bow, your selected Swarm clones visibly raise & aim their tiny bows at your crosshair — and the **exact tick you release**, every clone fires a synchronized mini-arrow at the exact same charge power & crit state!
- **Zero-Lag, Silky-Smooth Gun ADS (ALL Firearms & Scopes!)**:
  - Replaced `GunScopeHudRenderer`'s 3,500-draw-call per-pixel scanline loop with **pre-rendered 512×512 anti-aliased PNG scope textures** (`scope_sniper.png` & `scope_railgun.png`) drawn in **1 single GPU `blit` call** (**99.8% fewer draw calls**, eliminating scope FPS drops completely!).
  - Upgraded `GunClientState.getAdsBlend` for the local player to **frame-rate-independent nanosecond interpolation (~80ms snappy FPS transition, 0ms input latency)** — eliminating 20Hz ADS stutter & sluggishness across every single firearm!

## What's New in `v5.10.21` — Swarm Friendly-Fire Immunity, Zero 1st-Person Obstruction & Realistic Multi-Segment Body Forms Overhaul!
- **Swarm Clones Can No Longer Hit Each Other (or You!) with Bow OR Sword**:
  - Added [`SwingSwarmProjectileMixin`](src/main/java/io/github/landrcy/finlandia/mixin/SwingSwarmProjectileMixin.java) so Swarm arrows AND the owner's own Bow arrows pass cleanly right through sibling clones and the owner without ever colliding, bouncing, or dealing damage!
  - Protected own Swarm clones in `AttackEntityCallback`, `ServerLivingEntityEvents.ALLOW_DAMAGE`, and `SwingEngine` raycasts so Sword swings, sweeping edge, Bow shots, and ability blasts can NEVER hurt your own clones or let clones hurt each other!
- **Zero First-Person Obstruction**:
  - Moved Tank Cannon Barrel, Finger Gun, Drill Torpedo, and Elastic Swing Arms cleanly to **non-obstructive lower-right / outer-corner FPS positions** with **closed 6-face end-caps** (no more giant hollow tube blocking the center of your screen!).
  - Wings anchor cleanly behind your shoulders, Helicopter spins overhead above eye level, Boat sits cleanly below eye level like a real Minecraft boat, and Rolling Ball hides its opaque shell around the 1st-person camera!
- **Realistic Multi-Segment Visual Overhaul for All 8 Body Forms**:
  - **Authentic Minecraft Oak Boat**: Exact vanilla Minecraft Oak Boat hull (`oak_planks`, `spruce_planks` bench & oar shafts, `dark_oak_planks` rim trim & flat paddle blades) + animated rowing oars & authentic seated captain pose!
  - **Articulated 3-Joint Feathered Wings (Completely Distinct from Helicopter!)**: Shoulder Humerus → bending Elbow Ulna → whipping Wrist Manus with phase-lagged bird-wing wave motion, 4 upper covert plumes, **6 scalloped secondary flight feathers**, and **7 long splayed eagle primary flight feathers** per wing (5.4b wingspan; folds gracefully behind your back when standing on ground!).
  - **Realistic Multi-Segment Helicopter (Completely Distinct from Wings!)**: Dorsal turbine pack, vertical steel mast, octagonal swashplate hub, **4 long tapered gunmetal main rotor blades with bright yellow warning tips**, **2.1b tapered tail boom**, angled vertical fin, horizontal stabilizers, **spinning 4-blade anti-torque tail rotor**, **twin tubular landing skids with 4 struts**, and seated pilot crouch!
  - **Upgraded Tank, Finger Gun, Rolling Ball, Spring Coil & Drill Torpedo**: Multi-segment Armored Tank (caterpillar treads, 8 iron road wheels, sloped hull, rotating turret, 4-stage cannon + bore evacuator + muzzle brake), sculpted 5-segment skinned Finger Gun (forearm, palm, index barrel, cocked upright thumb hammer, 3 curled grip fingers), 3-band spinning Rolling Ball, 5-turn compressing 3D steel Spring Coil, and 4-stage Spiral Auger Drill with twin raised helical flutes!

## What's New in `v5.10.20` — Swing Body Transformations & Full-Body Swarm!
- **Swarm — Miniature Avatar Clones with Individual Control & Item Mimicry (`Slot 3` + `R` key + `Slots 6–8`)**:
  - Summon up to **10 tiny skinned clones (`0.30×` scale)** of YOUR exact avatar that walk and hop around your legs!
  - **Individual Clone Control**: Press **`R`** anytime (or use `Shift+RMB` Swarm Command Menu) to switch between **`ALL` clones** and any **single clone (`#1`..`#10`)** highlighted with a glowing cyan selection ring — march, hold, attack, shoot, or build independently!
  - **Live Held-Item Mimicry**: Clones automatically mirror what you hold — **Swords** (tiny swords that charge & slash!), **Bows** (synchronized mini-arrow volleys!), and **Blocks** (clones scurry over and build scaled-down mini pillars!).
- **Full-Body Dissolve into Swarm & Reassemble (`Slot 4`)**:
  - Click once to **dissolve piece-by-piece**: your **Head** splits off first into leaping mini-clones → **Arms** → **Torso** → **Legs**, shrinking you into a tiny Lead Clone inside your 10-clone hive!
  - Click again to **Reassemble**: all mini-clones leap back into you in reverse order (**Legs → Torso → Arms → Head**) snapping you back into full-size Steve!
  - **3 Bonus Swarm Hive Specials (`Shift+Click` Slot 4)**: **Swarm Dogpile**, **Living Swarm Tower** (human ladder boost!), and **360° Decoy Scatter**!
- **8 New Full-Body Transformations (`Slot 2` Body Transformations Menu + `Shift+RMB` quick-cycle)**:
  1. **Tank Form** — Body shifts into armored hull, chunky treads & rotating 3D cannon barrel (`LMB`: Explosive Tank Cannon Shell, `Shift+LMB`: Smoke Shell)!
  2. **Finger Gun** — Extended 3D finger-gun arm (`LMB`: Rapid-Fire Elastic Bullets, `Shift+LMB`: Big-Bang Sonic Finger Blast)!
  3. **Boat Form *(+ Auto-Boat on Water!)* ** — Splash into water (including the new **Speedboat Lagoon** in the Swing Plaza!) and automatically flatten into a living speedboat with paddling oar-arms!
  4. **Rolling Ball** — Tuck into a spinning rubber sphere that rolls fast, bounces off walls & bowls through enemies (`LMB`: Turbo Spin-Dash, `Space`: Super-Bounce)!
  5. **Wing Arms** — Giant flat flapping skin-wings (`Space`: Flap & FLY, `LMB`: Wing Gust)!
  6. **Helicopter Arms** *(Bonus!)* — Overhead spinning rotor arms (`Space`: Hover/Ascend, `Shift`: Descend, `LMB`: Downwash Push)!
  7. **Spring Coil** *(Bonus!)* — Pogo coil legs (`Hold Shift`: Charge tension → Release to rocket 22+ blocks skyward, `LMB`: Shockwave Slam)!
  8. **Drill Torpedo** *(Bonus!)* — Horizontal spinning 3D drill cone (`LMB`: Rocket Drill Dash through air or water)!

## What's New in `v5.10.19`
- **1 Free Reroll Per Match in ROUNDS Card Draft** — Click **`🎲 REROLL ALL CARDS (1 LEFT) [R]`** (or press **`R`** / `/rounds reroll`) once per match to reroll all offered upgrade cards into a fresh set!
- **Removed `Birdy`** — Vaulted from ROUNDS 1v1, FFA, Randomize, and Testing Grounds.
- **6 New Simple Arcade ROUNDS Perks** *(78 active perks in FFA / 74 in 1v1 — all live-testable in Testing Grounds!)*:
  1. **Beehive** — `+2` Beehive Bombs per point; each spawns **3 angry Bees** that relentlessly chase the nearest enemy (never stinging their thrower!).
  2. **Landmine** — `+3` Hidden Landmines per point; enemies stepping close trigger a **3.5 ❤** launch blast!
  3. **Venom Blade** — Melee hits apply light **Poison I (2s)** and **cut ALL enemy healing by 50% for 4s**!
  4. **Fortress Wall** — `+2` Wall Capsules per point; right-click instantly erupts a **5×3 Cobblestone & Glass Barricade** in front of you!
  5. **Crumble** — Arena blocks you sprint over crack and **vanish 1.5s later** (respawning after 6s — TNT-Run style!).
  6. **Combo Chain** — Every consecutive hit without taking damage adds **`+15%` damage** (up to `+75%` at 5×; resets if hit!).

## What's New in `v5.10.18`
- **Ant Fall Damage Immunity (ROUNDS)** — The **Ant** perk (`3×` smaller, `1 ❤` Max HP) is now **100% immune to fall damage** (just like a real ant — raises safe fall distance and cancels all fall damage!).

## What's New in `v5.10.17`
- **Removed Pop-Culture ROUNDS Perks** — Vaulted all 6 pop-culture crossover upgrades (**Kaioken**, **Web-Shooters**, **The Force**, **Time Stop**, **Blue Shell**, and Super Rare **Domain Expansion**) so they no longer appear in ROUNDS 1v1, ROUNDS FFA, Randomize, or the Testing Grounds Perks Tester (`73` active perks in FFA / `69` active perks in 1v1; **Weeping Angel** and **One-Punch Man** remain active).

## What's New in `v5.10.16`
- **3 Exclusive TITAN-Only Raid Boss Arenas (27 ROUNDS Arenas Total!)** — ONLY unlock once a player picks the Ultra-Rare **`TITAN`** perk (with the Titan always spawning on the dedicated North Boss Throne and all Allied Hunters lined up on the South Staging Gallery!):
  1. **The Sunken Colosseum** *(Circular Enclosed Dome)* — Underground 4-stairwell catacomb labyrinth, glowing glass crypt floor grate, 360° upper spectator ring, toppled marble columns, wrecked chariot & Imperial Titan Gate!
  2. **Blackheart Cavern** *(Organic Enclosed Volcanic Cave)* — Sealed glowing magma chasm crossed by a 7-wide Boss Bridge, high Y=15 iron suspension sky-bridge, Dwarven forge ledges, amethyst crystal spires & subterranean mine-shaft tunnels!
  3. **Aetheria Citadel** *(5-Island Floating Sky-Archipelago)* — Titan Gothic Sky-Cathedral Island (North), Observatory Island + Under-Island Crypt Tunnel (Center), Twin Bell-Spire Isles with Azalea Sky-Trees (East/West), and 5-Hunter Sky-Dock with docked air-skiff (South)!
- **10 New Simple Arcade Upgrades in ROUNDS** *(all equal-odds & live-testable in Testing Grounds — 79 active perks total!)*:
  1. **Bloodlust** — Every 3rd hit heals `1.5 ❤` & grants `2s` of Speed I!
  2. **Smoke Bomb** — `+2` Smoke Bombs deploying a `4s` blinding fog that gives YOU Speed II!
  3. **Spring Boots** — Permanent Jump Boost II, `+50%` Safe Fall & a right-click **Spring Charm** Super-Leap (`4s` cd, 0 fall dmg)!
  4. **Firecracker** — 3-use **Firecracker Crossbow** firing explosive splash firework rockets (`3.5 ❤` AoE blast + knockback)!
  5. **Heavy Hitter** — `+1.5` Flat Bonus Damage & `+45%` Extra Knockback dealt on every melee swing (`-10%` Move Speed)!
  6. **Flashbang** — `+2` Flashbangs that blind, slow & glow enemies within 6 blocks for `2.5s`!
  7. **Second Wind** — Drop below `4 ❤` once per point → auto-heal `+4 ❤` + `3s` Speed II & Resistance I!
  8. **Lead Boots** — Every hit weighs enemies down (`+75%` Gravity & Slowness I for `3s` — drags flyers right out of the sky!)
  9. **Hot Potato** — Melee hit tags an enemy with a `6s` ticking bomb! They must hit someone to pass it back or **BOOM (`5 ❤`)**!
  10. **Disarm** — Every 5th melee hit scrambles your enemy's held hotbar slot + deals `+1.5 ❤` bonus damage!

## What's New in `v5.10.15`
- **Bigger, Clearly Visible Compound Bow**: Scaled up all 4 Compound Bow models across 1st-person (`0.36 → 0.62`), 3rd-person (`0.64`), and GUI (`0.50`), and removed the giant horizontal forearm overlay that blocked the view — with smooth draw-pullback animation!
- **Samurai Katana Overhaul (Sheathed at Side, Draw/Unsheathe, Iaido Quick-Slash & Parry)**:
  - Split Katana into clean `katana_sheathed` (carried at your hip/side with zero floating side-by-side scabbard!) and `katana` (clean bare blade + hilt).
  - Press **`R`** or **`Shift + Right-Click`** to smoothly **unsheathe** (keep drawn) or **re-sheathe** your blade!
  - **Left-Click while Sheathed** performs a blazing **Iaido Quick-Slash** (flash-draw dash + crescent slash for 10.5 dmg, snapping right back into the sheath!).
  - **Right-Click** raises a **0.6s Samurai Parry Stance** (auto-draws if sheathed) that negates 100% incoming damage, stuns melee attackers, reflects 50% damage, and refunds half cooldown!
- **All ROUNDS Perks in Testing Grounds**: Added a glowing **`✦ ROUNDS Perks Tester`** button in Slot 54 of the Testing Grounds Armory — browse, stack, remove, and live-test all **69 active ROUNDS perks** (including Super Rares & TITAN Boss!) right in the range.
- **Ultra-Rare FFA-Only Super-OP Perk: `TITAN` (1 vs. EVERYONE Raid Boss!)**:
  - Only rolls in **3+ player FFA** matches at an ultra-rare drop rate (max 1 Titan per match).
  - Transforms the match into **1 vs. EVERYONE** (all other players become **Allied Hunters** with friendly fire OFF!).
  - Dynamic Boss scaling based on opponent count: colossal size, huge reach, massive Boss HP + live **RED Titan Boss Bar**, Protection Netherite Titan Armor, **Huge Titan Greatsword**, **Huge Titan Greatbow** (Power/Punch II/Flame/Infinity), Strength/Resistance buffs, and **Seismic Stomp** landing shockwaves!
  - Ready-made **Titan-only map pool hook** (`RoundsMap.getTitanMaps()`) so custom Titan maps automatically unlock ONLY once a Titan spawns.

## What's New in `v5.10.14`
- **Fixed Game Selector Menu Title Overflow**: Trimmed `(15 Games)` from the chest menu header (`• finlandia • Game Selector`) so the title fits cleanly inside the GUI border.

## What's New in `v5.10.13` — Railgun Charge-Up Laser & Big Floating Glass Sky Parkour Lobbies!
- **Electromagnetic Railgun Charge-Up (More Damage + Bigger Laser!)**:
  - **Hold Left-Click** (works seamlessly from hipfire AND while aiming through the Cyan Holographic Scope!) to charge the Gauss coils (`0% → 100%` over `1.1s`) with rising pitch hum, first-person coil vibration, and a live **Charge Meter** (`⚡ 0%..100%` → pulsing **`⚡ OVERCHARGED 100%`**); **Release Left-Click** to unleash!
  - **Scaled Damage & EMP**: Scales from quick snap-shot (`10` body / `17` headshot) up to **`24` body / `41` headshot (instant 1-tap!)** at 100% Overcharge, plus wider EMP Chain-Lightning (`3.8 → 6.6` blocks), higher chain damage (`4 → 8.5`), and up to `8` pierces!
  - **Massively Scaled 3D Laser & VFX**: Beam thickness scales **`1.0× → 3.1×`**, streak length scales **`4.2 → 9.8` blocks**, gains a blazing white-hot inner plasma core + additive cyan-violet overcharge aura, denser expanding `finlandia:railgun_plasma` shockwave rings, and a thunderous layered Sonic Boom blast!
- **Big Floating Glass Sky Parkour Pre-Game Lobbies (`SkyParkourLobbyBuilder`)** across **ALL 9 Ready-Up Minigames** (*Bed Wars, SkyWars, Pillars of Fortune, TNT Fall, ROUNDS, Gun Game, Kit Evolution FFA, Manhunt, and Advancement Hunters*):
  - **33×33 Floating Glass Sky Platform** (`±16` blocks) with per-game colored accent glass ring, Smooth Quartz border, Sea Lantern lights, central Spawn Medallion, and Emerald Start Pad.
  - **48-Block Tall Invisible Barrier Border (`Blocks.BARRIER`)** around the entire `±16` perimeter + sky ceiling so nobody can fall out while keeping the sky view wide open!
  - **44-Jump Progressive Skyward Parkour Course** climbing **40 blocks up into the sky** across 4 color-coded tiers:
    1. **Easy (`dy = 1..10`)**: Wide `2×2` Lime/Emerald pads → Checkpoint 1
    2. **Medium (`dy = 11..20`)**: `1×1` Cyan/Light-Blue blocks & diagonals → Checkpoint 2
    3. **Hard (`dy = 21..30`)**: Orange/Gold + narrow Lightning Rod posts + **Blue Ice 4-Block Sprint Runway** → Checkpoint 3
    4. **Extreme (`dy = 31..40`)**: Magenta/Amethyst + **1-Block Amethyst Neo Wall-Wrap** + narrow End Rod posts + **4-Block Flat Sky Sprint Jump** → **`5×5` Golden, Diamond & Beacon Sky Summit Crown**!

## What's New in `v5.10.12` — Custom Animated Gun Particles & Glowing Yellow VFX Bullets!
- **Glowing Video-Game Yellow VFX Bullets (`FinlandiaBulletRenderer`)**:
  - Upgraded all ballistic firearms (**SA-35**, **Desert Eagle**, **M16A2**, **Barrett .50 BMG**) to fire pointed **incandescent white-hot → vivid video-game yellow 3D slugs** with **long tapered 4-plane golden-yellow tracer streaks** (`1.65`–`3.45` blocks) AND **additive emissive yellow glow halos (`RenderTypes.eyes`)** readable from every viewing angle!
  - Also upgraded the **Electromagnetic Railgun** to a blazing cyan-white plasma lance with additive cyan glow!
- **6 Custom Animated Gun Particles (`FinlandiaParticles` + `GunCustomParticles` — 35 custom 16×16 pixel-art frames)**:
  - **`finlandia:muzzle_flash`** (6-frame starburst tactical flash — full-bright white-gold → fiery orange with random roll on every shot)
  - **`finlandia:bullet_tracer`** (5-frame glowing yellow diamond tracer wake trailing behind every yellow bullet)
  - **`finlandia:impact_spark`** (6-frame hot fiery yellow-orange ricochet sparks spraying outward along block normals & bouncing off floors/walls with real gravity!)
  - **`finlandia:shell_casing`** (6-frame tumbling 3D-shaded shiny brass spent shell casings ejected with real velocity out of the breech & bouncing on the ground!)
  - **`finlandia:railgun_plasma`** (6-frame expanding electric cyan-white plasma shockwave ring on muzzle, trail & EMP impacts)
  - **`finlandia:gun_smoke`** (6-frame soft translucent wispy cordite gunsmoke rising gently after muzzle blasts & impacts)

## What's New in `v5.10.11` — Clean Scopes & True 3D Iron-Sight ADS!
- **Fixed Unscoped Gun ADS Blocking Crosshair (M16A2, Desert Eagle, SA-35)**:
  - Re-calculated exact camera-space iron-sight transforms for all firearms and added **hip-fire cant counter-yaw (`+2°` / `+3°`)** + safe eye-relief Z offsets so zero parts of any receiver, carry handle, slide, or stock ever block the center aiming point or clip into the camera!
  - Carved **true open 3D iron sights** directly into the models: **M16A2** now has a real open carry-handle rear sight channel + iconic A-frame protective wings & thin center post; **Desert Eagle** now has an open U-notch combat rear sight & sleek front blade; **SA-35** has crisp daylight around its front sight post inside the rear notch.
  - Added a subtle **2×2 glowing tritium/fiber-optic front-sight pip** (green on SA-35 & M16A2, amber on Desert Eagle) that cleanly replaces the bulky vanilla `+` crosshair when aiming down iron sights!
- **Clean Full-Screen Scopes (Barrett M82A1 & Electromagnetic Railgun)**:
  - Upgraded both scopes to **smooth 1-pixel circular apertures** with sleek bezel rings, crisp fade-in at `ads >= 0.48`, suppressed vanilla `+` crosshair via `GunCrosshairMixin`, and sharper duplex Mil-Dot (Barrett `3.2× .50 BMG`) & Cyan Holographic (`2.1× GAUSS`) reticles!

## What's New in `v5.10.10` — 6 Pop-Culture ROUNDS Perks!
- **`Kaioken`** *(Dragon Ball)*: Toggle your fiery golden-red Aura **ON/OFF** anytime for **2× All Damage**, **Speed III**, and **+1 Block Reach**, while draining **0.5 ❤/s** (stops at ½ ❤ so it never kills you itself!).
- **`Web-Shooters`** *(Spider-Man)*: **6 Web Shots** (+2 on FFA kill) — hit an enemy to trap them in a **2.5s auto-clearing Web Prison + Hotbar Disarm**, or shoot a wall/ceiling to **Pendulum Web-Swing** across the arena!
- **`The Force`** *(Star Wars)*: Telekinetically **GRAB** an enemy (7s cd), lift & hold them right in front of your crosshair for **1.5s** while choking them, then **HURL** them violently wherever you're aiming!
- **`Time Stop`** *(JoJo — Za Warudo)*: Freeze **ALL enemies & airborne projectiles** for **2.0s** (12s cd) — every hit you land during Time Stop is **STORED** and detonates simultaneously when Time Resumes!
- **`Blue Shell`** *(Mario Kart)*: Launch a **homing winged Spiny Blue Shell** (+1 on FFA kill) that curves around obstacles to hunt the **1st-place leader** and blast them sky-high for **4 ❤**!
- **`Domain Expansion`** *(Jujutsu Kaisen — `✦ SUPER RARE ✦`)*: Expand a **10-block Infinite Void Dome** for **4.5s** that **FREEZES & BLINDS** every enemy inside while giving you **Speed II & +35% Damage**, balanced by **-25% Max HP** and **6s Cursed Burnout** (`Weakness II`, `Slowness II`, `+30%` damage taken) after the Domain collapses!

## What's New in `v5.10.9`
- **4 More Unique ROUNDS Perks** (joining **Juggernaut Charge** & **Portal Gun** from `v5.10.8`):
  - **Frostbite**: Hits apply **Slowness II + Powder Snow Freeze overlay** for 2.5s and deal **+25% bonus shatter damage** against slowed/frozen enemies, balanced by taking **+25% extra Fire damage**.
  - **Ricochet**: Your arrows **bounce off arena walls up to 3×** (`+1` bounce per extra stack) and gain **+25% damage per bounce**! Also grants an unbreakable Bow + 3 Arrows (or +3 Arrows if you already own a Bow).
  - **Grapple Hook**: Starts with a **5-use Grappling Hook** (recharges `+1` use on kill in 3+ player FFA!) — hook an enemy to **YANK** them straight into you (`1 ❤` snap), or hook any block to **ZIP** straight toward it with safe fall landing!
  - **Parry Master**: Right-click your Sword for a **0.5s Golden Parry Stance** (4s cooldown) — blocking an attack **negates 100% damage**, **STUNS the attacker for 1s**, and **reflects 50% damage** right back!

## What's New in `v5.10.8`
- **5 New ROUNDS Perks**:
  - **Juggernaut Charge**: Sprint for 2s in a line to charge a fiery Ram — colliding with an enemy slams them for **3 ❤** (+3 ❤ per stack) + huge directional knockback! Stopping sprint or turning sharply cancels the charge.
  - **Portal Gun**: Right-click to shoot linked **Blue & Orange Portals** onto arena surfaces (36m range, Shift+Right-click to clear). Players, knocked enemies, and projectiles warp seamlessly out the exit portal with preserved momentum!
  - **Magnetizer**: Right-click to **YANK** all nearby enemies & projectiles toward you (8s cooldown, recharges on kill in FFA); **Shift+Right-click** reverses polarity to **REPEL** enemies and deflect incoming projectiles!
  - **Mimic (Multiplayer FFA Only, 3+ Players)**: Killing a player **STEALS 1 of their perks** (1 per Mimic stack), immediately applying its stats & gear mid-fight and transferring the perk badge!
  - **Mirror Match (✦ SUPER RARE ✦)**: Reflects **50%** of ALL damage you take (both melee & projectiles!) directly back at your attacker, balanced by **40% less outgoing damage**.

## What's New in `v5.10.7`
- **ROUNDS — Grow Ray Buffed to `+10%` Per Hit**: Every melee or projectile hit now grows the target by **+10% base scale** per stack (up from +5%).
- **Zero-Collision Spectators Across ALL Minigames**: Converted all legacy Adventure/Invisibility "Ghost Mode" spectators (**Bed Wars**, **SkyWars**, **Pillars of Fortune**, **Manhunt**, and **Kit Evolution FFA**) to true zero-collision **`GameType.SPECTATOR`** (no player, block, projectile, item, or placement collision), reinforced **TNT Fall** & **ROUNDS** spectators, and filtered spectators out of every custom AOE blast/deflect check (ROUNDS TNT/Fireball/Phoenix, Gun Game bullet deflect, Pit Fireball, Testing Grounds Sonic Boom).

## What's New in `v5.10.6`
- **FIXED Online Singleplayer World Hosting ([`OnlineHostChatCaptureMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/OnlineHostChatCaptureMixin.java), [`BoreTcpTunnel`](src/client/java/io/github/landrcy/finlandia/client/BoreTcpTunnel.java), [`FinlandiaOnlineHost`](src/client/java/io/github/landrcy/finlandia/client/FinlandiaOnlineHost.java))**:
  - **Root Cause Fixed**: `e4mc` delivers its `*.na.e4mc.link` join address via `ChatComponent.addClientSystemMessage`, which bypassed Fabric's `ClientReceiveMessageEvents.GAME` and left the Host panel stuck on *"Waiting for public address..."*. Added `OnlineHostChatCaptureMixin` to capture the live address instantaneously!
  - **Clean Re-publish + Automatic Pure-TCP Fallback (`bore.pub:7835`)**: Automatically falls back to a zero-dependency pure-Java TCP relay (or click **`TCP Relay`** right in the Host panel!) if UDP/QUIC is blocked by a router/firewall, and cleanly unpublishes before republishing if LAN was already open!
- **ROUNDS — New Perk: `Giant`**:
  - **`2×` Bigger size**, **`+2` Block Reach**, **`2×` All Damage**, **`2×` Max HP**, with **`5×` Attack Cooldown** (slow, devastating titan swings synced cleanly on the weapon swing bar!).
- **ROUNDS — Live Arena Spectating on Death + Fighter Health HUD + Enclosed Glass Lobby Parkour**:
  - Dying in ROUNDS (or joining mid-fight) now puts you directly into **free-flying `SPECTATOR` mode** inside the arena with a **live Fighter Health Action Bar** (`👁 Alice ❤9.5/10 • Bob ❤4.0/10`) so you can watch up close without ever interfering!
  - Enclosed the overhead Glass Lobby completely (7-block glass walls + skylight roof so nobody can jump out of the top!) and added a **10-jump spiraling Lobby Parkour Course** with a golden Finish celebration!

## What's New in `v5.10.5`
- **Gun Game / Testing Grounds — Fixed ADS Popping Bug & Full 4-Stage Compound Bow Animation**:
  - Added [`GunHandStabilityMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunHandStabilityMixin.java) + `startUseItem` intercept in [`GunInputMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunInputMixin.java) so holding Right-Click ADS or firing ammo-updating guns **never drops or pops the gun back up**.
  - Rebuilt **Tactical Compound Bow** ([`CompoundBowItem`](src/main/java/io/github/landrcy/finlandia/gungame/CompoundBowItem.java)) with **4 animated 3D pullback models** (idle with NO floating arrow → nocked → half-draw V-string → full-draw V-string), fixed upright 1st-person pose + string-pulling support hand, and native **Hold Right-Click to Draw → Release to Fire** (plus Left-Click quick-shot).
- **ROUNDS — Multiplayer FFA Overhaul (8 Spawns + Kill-Chain Perk Recharges)**:
  - Expanded **all 6 FFA arenas** (`Space Station`, `Matrix Construct`, `Cyberpunk Rooftops`, `Atlantis Sanctum`, `Steampunk Airship`, `Glacial Canyon`) from 4 → **8 distinct spawn points**!
  - **One-Punch Man** now **recharges +1 One Punch on every kill** so you can chain kills in multi-player FFA! In 3+ player FFA, kills also recharge **Sniper** (+1 arrow), **THE MACE** (+1 dur / Wind Charge), **Dash Spear** (+1 dur), **Swapper**, **Decoy Clone**, and **Gravity Well**!
- **ROUNDS — Phoenix & Last Breath Counters + 15s Last Breath Cooldown + 3-Durability Spear**:
  - **Last Breath** cooldown increased from 6s → **15 seconds** (stacking: `15s → 12s → 9s → 6s`).
  - **New Perk — Soul Breaker**: Killing blows **shatter Last Breath** AND **extinguish Phoenix rebirth**, plus **+20% execute damage** vs enemies below 40% HP!
  - **Universal Counters**: **Void knockouts** & **Storm Circle** kills now pierce both **Last Breath** and **Phoenix**, and killing a **Phoenix** player in **Water** extinguishes their flames!
  - **Dash Spear** now has **3 durability** (up from 1).
- **ROUNDS — Fixed Water Traps Across All Maps**:
  - Raised the sunken water pools on **Sakura Torii**, **Amethyst Cavern**, and **Atlantis Sanctum** to be 100% **flush walk-out** with surrounding floors (verified by automated flood-fill JUnit audit across all 24 maps!).

## What's New in `v5.10.4`
- **All-in-One Bundled Fabric API (`0.169.0+26.3`)**:
  - Fabric API is now packaged directly inside the `finlandia-minigames` JAR via Fabric Jar-in-Jar! Players only need Fabric Loader + this single `.jar` in `mods/` (and if you already have Fabric API installed, Fabric Loader cleanly deduplicates it with zero conflicts).
- **Built-in Essential-Style Online Singleplayer Multiplayer ([`FinlandiaOnlineHost`](src/client/java/io/github/landrcy/finlandia/client/FinlandiaOnlineHost.java), [`FinlandiaHostWorldScreen`](src/client/java/io/github/landrcy/finlandia/client/FinlandiaHostWorldScreen.java) + bundled `e4mc 6.2.3`)**:
  - Click **`✦ Host Online`** in the Singleplayer Pause Menu (or run **`/host`**) to open your singleplayer world to friends anywhere on the internet — **no port forwarding, VPN, or dedicated server needed!**
  - Includes a sleek dark-glass Host Panel with **1-click Copy Join Address** (`*.e4mc.link`), **Show/Hide IP** streamer privacy toggle, **Game Mode / Cheats / Friends-Only Whitelist** toggles, **`+ Whitelist` Friend Invite** box, live **Online Players** list with **OP / DeOP / Kick** buttons, and **■ Stop Hosting** without leaving your world!
- **ROUNDS — Fixed Perk Pick / Remove Crash (`EncoderException` / `DecoderException`)**:
  - Fixed a packet overflow & byte-desync crash triggered when picking or removing perks in ROUNDS (especially in 3+ player matches or long games where opponent perk strings exceeded 64 chars or list lengths exceeded decode caps). Hardened `RoundsCardOfferPayload`, `RoundsScoreHudPayload`, `ServerHudSyncPayload`, `RoundsGame.handleCardPick`, and `RoundsCardScreen` with matching list/string caps and regression tests.

## What's New in `v5.10.3`
- **ROUNDS — 1-Minute Shrinking Storm Circle Barrier ([`RoundsStormRenderer`](src/client/java/io/github/landrcy/finlandia/client/RoundsStormRenderer.java), [`RoundsStormSyncPayload`](src/main/java/io/github/landrcy/finlandia/network/RoundsStormSyncPayload.java))**:
  - **0:50 Warning**: 10-second top HUD countdown + thunder warning (`⚡ STORM CIRCLE closing in 10 seconds!`).
  - **1:00 Activation**: A glowing 64-sided translucent purple **3D Storm Circle Cylinder** spawns around the arena edge and smoothly shrinks over 45 seconds down to a 3.0-block center brawl ring, then crushes down to 0.5 blocks over the final 15 seconds!
  - Stepping outside the safe circle triggers a purple edge vignette and deals `1.0 ❤/s` true storm damage (escalating to `1.5 ❤/s` once radius ≤ 6m), resetting cleanly on every new point!
- **ROUNDS — High-Midair Check for Airborne Perks (`> 1.45` blocks above ground)**:
  - Airborne perks (**Birdy**, **Skybound**, **Gravity Flip**, **Double Jump**, **Bouncy**, and **THE MACE**) now only receive their **`+1.0` Reach** & **`+1.0` Overall Damage** when genuinely **high midair** (`> 1.45` blocks of clear air beneath your feet, above a normal `1.25`-block jump peak) so players can't cheese it with regular jumping!

## What's New in `v5.10.2`
- **ROUNDS — Weeping Angel Armor Visibility**:
  - **Weeping Angel** now stays invisible while **still showing its worn armor** (Helmet, Chestplate/Elytra, Leggings & Boots) to both enemies and yourself in `F5`, while keeping Bed Wars Invisibility potions and ROUNDS Ghost armor-hiding 100% intact!

## What's New in `v5.10.1`
- **ROUNDS — Airborne Midair Buff (`+1 Reach` & `+1 Overall Damage` while midair)**:
  - Every airborne/aerial upgrade (**Birdy**, **Skybound**, **Gravity Flip**, **Double Jump**, **Bouncy**, and **THE MACE**) now dynamically grants **`+1.0` Reach** (`ENTITY_INTERACTION_RANGE`) and **`+1.0` Overall Damage** (both melee & ranged) whenever you are midair!
- **ROUNDS — Berserker's Debt Rebalance (`15% Max HP` per swing)**:
  - **Berserker's Debt** no longer deducts a flat `1.5 ❤` (`3.0 HP`) per swing — it now scales dynamically to **`15%` of your Max HP** on every swing (so stacking high HP increases the blood cost, while low-HP builds aren't instantly deleted!).

## What's New in `v5.10.0`
- **NEW 14th Minigame — Swing (`/swing` or Game Selector Slot 38)**:
  - **Dual-Arm Spider-Man Swinging (Slot 1 — Elastic Swing Hands)**: Hold **Left-Click** to shoot & stick your **actual skinned Left Arm** onto any building/beam up to 56 blocks away; hold **Right-Click** to shoot & stick your **actual skinned Right Arm**! Real tension-pendulum physics with **Space** = release & forward/upward launch and **Shift** = reel-in / dual-arm slingshot zip! Visible in 1st-person, `F5`, and multiplayer via [`SwingLimbWorldRenderer`](src/client/java/io/github/landrcy/finlandia/client/SwingLimbWorldRenderer.java)!
  - **Smooth Continuous Stilt Legs (Hold `V` to grow / `C` to shrink — works anytime!)**: Fluidly stretches your actual skinned legs from `0.35×` stubby up to `6.5×` tall stilts while keeping feet planted on the ground, smoothly raising your camera eye height ([`SwingCameraMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/SwingCameraMixin.java)), boosting `STEP_HEIGHT` up to `2.65` blocks so you stride straight over walls/hurdles, and adding springy jumps!
  - **6 Stackable Body-Part Morphs (all visible on your real player skin via [`SwingPlayerModelMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/SwingPlayerModelMixin.java) and stay active while swinging!)**:
    1. **Tall Stilt Legs** (`V` / `C`)
    2. **Stretch Punch & Grab** (Slot 2: LMB = 22b rubber knockback punch; RMB = 24b elastic yoink grab!)
    3. **Giant Fists** (Slot 3: swollen heavy fists; LMB = wide-arc smash, RMB = ground-pound shockwave bounce or skyscraper wall-climb, Shift+Click = toggle!)
    4. **Balloon Torso** (Slot 4: giant inflated rubber torso with low-gravity float + automatic rubber-ball bouncing off walls & floors!)
    5. **Giraffe Neck & Big Head** (Slot 5: Hold RMB = smoothly extend skinned neck `+3.5` blocks up with elevated ceiling-safe camera to peek over roofs; LMB = Giant Headbutt lunge!)
    6. **Tiny Shrink Mode** (Slot 6: toggle `0.35×` Mini-Steve via `Attributes.SCALE` to zip through 1-block vents!)
    7. **Reset Body** (Slot 7: smoothly snap all morphs & stilts back to normal Steve)
  - **Swing City Testing Plaza (`finlandia:swing`)**: Built with 6 tall skyscrapers (26–42 blocks), overhead steel swing beams, 2–5b stilt hurdles, 1-block Tiny-Mode crawl vents, Balloon Bounce alley, Giraffe Peek wall, zero fall damage, and player-shaped punching dummies!
- **NEW 15th Slot — Game-Wide Testing Grounds (`/test` or Game Selector Slot 42)**:
  - **5-Zone All-in-One Sandbox Complex (`finlandia:testing_grounds`)**:
    - **North Wing — 100m Gun Game Shooting Range**: Force-loaded 10m / 25m / 45m / 70m / 95m player-shaped armored & unarmored Mannequin dummies, EMP cluster targets, and shatterable glass pane walls!
    - **East Wing — Swing & Elastic Parkour Towers**: Full Swing mechanics enabled with 4 skyscrapers, swing beams, stilt hurdles, 1-block crawl vents, and bounce walls!
    - **West Wing — Bed Wars & Explosives Blast Pit**: Editable test walls of Wool, Wood, End Stone, Electric Fence, Bramble Bricks, Aegis Blocks, mock bed bunker, and a void gap for Bridge Eggs & Void Totems!
    - **South Wing — ROUNDS / The Pit / Melee Combat Ring**: Open sparring ring with pillars and respawning armored/unarmored dummies!
  - **54-Slot `★ All-Games Armory` GUI (Slot 8 Nether Star)**: One-click grab of ALL 10 Gun Game weapons, full 7-slot Swing Elastic Kit, Bed Wars custom blocks & specials, TNT Fall explosives, Mace + Wind Charges, Netherite Armor, wing teleports, dummy spawner, and instant **Reset Arena / Glass / Dummies**!

## What's New in `v5.9.5`
- **Fixed Pistol Size + Visible Skinned 1st-Person Player Hands Holding Every Gun ([`GunFirstPersonRendererMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunFirstPersonRendererMixin.java))**:
  - Scaled down oversized pistols (`sa35_pistol`: `0.56` → **`0.38`**, `desert_eagle_429`: `0.60` → **`0.43`**) and tightened rifle scales so firearms sit naturally in frame instead of filling half the screen!
  - Now renders **both of your actual skinned 1st-person player hands & sleeves** gripping every weapon (trigger hand wrapped on the grip + support hand cupped beneath pistol grips or forward cradling rifle/railgun handguards, with live animated mag-drop / mag-seat / slide-rack support-hand motion during reload!).
- **Realistic Bullet VFX & Material-Authentic Impacts ([`FinlandiaGunItem`](src/main/java/io/github/landrcy/finlandia/gungame/FinlandiaGunItem.java))**:
  - Replaced puffy Minecraft smoke clouds with **razor-thin supersonic bullet tracers** (hot brass-gold core near muzzle fading into tight pale supersonic wake; blazing electric cyan beam for Railgun).
  - Added **gleaming brass shell casings** ejecting out the right side of the breech on every firearm shot!
  - Added **material-matched block debris impacts** (`BlockParticleOption`) — shooting cabins sprays wood splinters, boulders spray stone chips, tents spray wool shreds, plus crisp ricochet sparks and directional hit mist!
- **6 New HD `256×256` Weapons + 8 More Custom `.ogg` Sounds (`10`-Weapon Full Arsenal Ladder! `16` Custom `.ogg` Sounds Total!)**:
  - **Electromagnetic Railgun** (`finlandia:railgun`): 4-cell hypervelocity plasma cannon (`14` body / `22` 1-tap HS, crouch scope zoom, electric beam + coil whine audio).
  - **Tactical Compound Bow** (`finlandia:compound_bow`): 12-arrow flat-trajectory carbon cam bow (`9` body / `15` HS + taut bowstring twang audio).
  - **Honjo Katana** (`finlandia:katana`): Blazing-fast melee + Right-Click **Iaijutsu Dash-Slash** (`katana_slash.ogg`).
  - **Energy Plasma Sword** (`finlandia:plasma_sword`): Sci-fi plasma blade + Right-Click **7-block Cyan Plasma Arc Wave** (`plasma_sword_slash.ogg`).
  - **Obsidian Greatsword** (`finlandia:greatsword`): Heavy cleave broadsword + Right-Click **Obsidian Cleave Lunge** (`greatsword_cleave.ogg`).
  - **Gravity Hammer** (`finlandia:gravity_hammer`): **Final Tier 10 Weapon** — colossal kinetic maul + Right-Click **Gravity Shockwave Slam** launching enemies skyward (`gravity_hammer_slam.ogg`)!
  - **Expanded Gun Game Modes** (`/gungame mode <full|firearms|melee|pistol|deagle|m16|barrett|railgun>`): Default **Full Arsenal (10 Weapons, 1 kill/tier = 10 kills)**, **Firearms Ladder (5 Guns)**, **Melee Brawl (4 Blades)**, or single-gun FFA!

## What's New in `v5.9.1`
- **Gun Game — 3 New Custom 3D Firearms + Full 4-Weapon Gun Game Progression Ladder ([`DesertEagleItem`](src/main/java/io/github/landrcy/finlandia/gungame/DesertEagleItem.java), [`M16A2RifleItem`](src/main/java/io/github/landrcy/finlandia/gungame/M16A2RifleItem.java), [`BarrettM82A1Item`](src/main/java/io/github/landrcy/finlandia/gungame/BarrettM82A1Item.java), [`GunGame`](src/main/java/io/github/landrcy/finlandia/gungame/GunGame.java))**:
  - **Desert Eagle .429 DE (`finlandia:desert_eagle_429`)**: 7-round heavy magnum hand cannon (`10.0` body / `16.0` headshot, 72-block range), huge magnum fireball muzzle flash, big upward muzzle-flip recoil.
  - **M16A2 5.56mm Rifle (`finlandia:m16a2_rifle`)**: 30-round military rifle (`5.0` body / `8.5` headshot, 84-block range, blazing 3-tick rapid cadence), authentic shouldered two-handed rifle hold with support hand extended onto the ribbed A2 handguard.
  - **Barrett M82A1 .50 BMG (`finlandia:barrett_m82a1`)**: 5-round anti-materiel sniper cannon (`15.0` body / `22.0` **1-tap headshot**, 120-block range), dual-baffle arrowhead muzzle-brake side smoke blasts, dense vapor tracer trail, heavy linear recoil kick, and **Hold Sneak for ~2.4× Tactical Scope Zoom** ([`GunSniperZoomMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunSniperZoomMixin.java))!
  - **True 4-Weapon Gun Game Ladder** (`SA-35 9mm` → `Desert Eagle .429` → `M16A2 Rifle` → `Barrett .50 BMG`, default `2` kills per weapon = `8` kills to win, configurable `1/2/3/5`), plus selectable single-gun FFA modes in the lobby or via `/gungame mode <ladder|pistol|deagle|m16|barrett>`.
- **8 Bespoke Custom `.ogg` Firearm Sound Effects ([`FinlandiaSounds`](src/main/java/io/github/landrcy/finlandia/gungame/FinlandiaSounds.java), [`sounds.json`](src/main/resources/assets/finlandia/sounds.json))**:
  - Every weapon now has its own signature synthesized gunshot detonation AND mechanical reload audio: snappy 9mm crack (`sa35_fire`/`reload`), booming heavy `.429` magnum hand-cannon bark with canyon slapback (`deagle_fire`/`reload`), sharp supersonic `5.56mm` whip-crack + AR buffer spring thump & bolt-catch slap (`m16a2_fire`/`reload`), and earth-shattering `.50 BMG` cannon thunderclap with rolling valley thunder echoes (`barrett_fire`/`reload`)!

## What's New in `v5.9.0`
- **NEW MINIGAME: Gun Game — Pistol FFA on Timberbasin Hollow (`13th` Active Minigame!) ([`GunGame`](src/main/java/io/github/landrcy/finlandia/gungame/GunGame.java), [`GunGameArenaBuilder`](src/main/java/io/github/landrcy/finlandia/gungame/GunGameArenaBuilder.java))**:
  - Dedicated isolated void dimension (`finlandia:gun_game`) featuring a 1:1 procedural build of **Timberbasin Hollow** — a 75×75 circular mountain valley (`R = 37`, 100% vanilla blocks, 0 water leaks, 0 launch pads, persistent foliage) with a central mossy-stone arch bridge, climbable timber Ranger Watchtower (`Y=24`), North walk-through Ranger Log Cabin + Sniper Balcony, West hollow fallen giant redwood + Hunter's Blind, East Mossy Stone Ruin Outpost, South Woodland Tent Camp + campfire ring, 4-way under-brook mine cavern tunnels with 3-block headroom, and **8 equidistant natural-cover FFA spawns (`S1–S8`)**.
  - Accessible via **Game Selector Menu (Slot 24 — 3D SA-35 Pistol icon)**, `/gungame` (`/gg`), and `/play gungame` (`gun`, `pistol`, `sa35`), with **>50% Auto-Ready**, configurable target score (`10 / 15 / 20 / 30` kills, default `15`), smart farthest-from-enemies instant respawn, 2s spawn protection (drops early when firing), headshot callouts, killstreak announcements, and kill momentum rewards (`+2 ❤` heal + `+5` rounds mag top-up).
  - Built on an extensible firearm base class ([`FinlandiaGunItem`](src/main/java/io/github/landrcy/finlandia/gungame/FinlandiaGunItem.java)) ready for additional Gun Game weapons!
- **SA-35 Hi-Power 9mm Pistol Integration & Troubleshooting ([`Sa35PistolItem`](src/main/java/io/github/landrcy/finlandia/gungame/Sa35PistolItem.java), [`FinlandiaItems`](src/main/java/io/github/landrcy/finlandia/gungame/FinlandiaItems.java))**:
  - Integrated custom 3D model (`finlandia:sa35_pistol`, 36 elements, 128×128 satin texture): 15-round mag, 64-block hitscan, 4-tick semi-auto cadence, `6.0` body damage (`3 ❤`), `10.0` headshot damage (`5 ❤`), `26`-tick tactical reload (`Sneak + Right-Click` or empty-mag click), layered gunshot/hitmarker audio, muzzle flash, smoke tracers, and live ammo bar.
  - **Troubleshot & Fixed**:
    1. **MC 26.3 Rapid-Fire I-Frame Fix**: Reset `LivingEntity.damageCooldownTime = 0` before `hurtServer(...)` so rapid 4-tick semi-auto pistol shots never get swallowed by vanilla's 10-tick damage cooldown!
    2. **Removed Vanilla Sword-Swing**: Returns `InteractionResult.CONSUME` + clamped pitch climb + zero-cooldown guard instead of playing vanilla's awkward downward item swing on every shot.
    3. **Interactive Cover Fix**: Shooting near Timberbasin Hollow barrels fires cleanly instead of opening barrel GUIs; Gun Game weapons cannot be accidentally dropped (`Q`).
    4. **Cross-Game Scale Dimension Fix**: Added `player.refreshDimensions()` to `PlayerStateStore.resetPlayerAttributes(...)` so leaving ROUNDS after size perks (`Ant`, `Dwarf`, `Grow Ray`) immediately restores full `1.62m` eye height and hitbox!
- **Realistic 1st-Person & 3rd-Person Tactical Pistol Animations ([`GunFirstPersonRendererMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunFirstPersonRendererMixin.java), [`GunPlayerPoseMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GunPlayerPoseMixin.java), [`GunClientState`](src/client/java/io/github/landrcy/finlandia/client/GunClientState.java))**:
  - **3rd-Person (F5 & Multiplayer)**: Two-handed Weaver/Isosceles tactical pistol grip aligned straight along head pitch & yaw, refined palm/grip model alignment (`thirdperson_righthand`/`lefthand`), crouch brace, smooth sprint low-ready carry, visible recoil kick, and 3-phase magazine-swap reload arm choreography synced to all nearby players.
  - **1st-Person**: Organic breathing sway, tactical crouch sight tightening, smooth sprint low-ready tilt, snappy FPS recoil kickback & muzzle climb, and 3-phase cant/mag-swap/slide-rack reload animation.

## What's New in `v5.8.20`
- **ROUNDS — Shrink Ray Nerf + 2 New Size-Bending Upgrades (`51` Active Upgrades!) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - **Shrink Ray**: Now also gives **`-50% Max HP`** alongside `50%` smaller body/hitbox and `3×` knockback taken.
  - **Ant** *(New Equal-Odds Upgrade)*: Makes you **`3×` smaller** (`0.33×` scale & hitbox), but caps your Max HP at **`1 ❤` (`2.0` HP)**!
  - **Grow Ray** *(New Equal-Odds Upgrade)*: Every hit you land on an enemy (melee or projectile) makes them grow **`+5%` bigger** (`+5% × stacks` when stacked!) for the rest of the point, live-syncing their inflated model & hitbox to all players!

## What's New in `v5.8.19`
- **ROUNDS — Weeping Angel Rework & Vampire 1v1 Removal ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java))**:
  - **Weeping Angel**:
    - Now pulses **Darkness** onto all enemy players for **2 seconds** every **5 seconds** (with Warden heartbeat + Lights Out cue).
    - While an enemy has **Darkness**, they cannot freeze the Angel — the Angel can move freely at Speed IV!
    - If an enemy has **Blindness** and cannot see the Angel (beyond Blindness fog range `> 5` blocks, or looking away/obstructed), the Angel can also move freely!
    - **Always Invisible** permanently throughout the round (armor masked via `InvisiblePlayerArmorMixin` while retaining full defense).
  - **Vampire (Kill Heal)**: Removed from **1v1s** — now FFA-only (`3+ players`) alongside **Rage Quit**.

## What's New in `v5.8.18`
- **ROUNDS — Authentic Player-Model Decoy Clone ([`MannequinAccessor`](src/main/java/io/github/landrcy/finlandia/mixin/MannequinAccessor.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Upgraded **Decoy Clone** from an Armor Stand to Minecraft 26.3's real player-model **`Mannequin`** (`Avatar`) entity!
  - Renders your **exact Minecraft skin** (arms, legs, torso, head, outer skin layers, cape, left/right handedness), your **exact armor & held mainhand/offhand items**, your **exact body scale** (Dwarf, Level Up, Glass Titan!), and your **exact username nameplate** (with the `"NPC"` subtitle hidden!).
  - Sprints forward with authentic player leg/arm running animation, jumps over 1-block steps, swings its sword at nearby enemies, and **still violently explodes** if an enemy hits, shoots, or damages it!

## What's New in `v5.8.17`
- **ROUNDS — Always-Available "Remove Upgrade" Card ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsCardScreen`](src/client/java/io/github/landrcy/finlandia/client/RoundsCardScreen.java), [`RoundsCardOfferPayload`](src/main/java/io/github/landrcy/finlandia/network/RoundsCardOfferPayload.java))**:
  - Every perk draft screen now ALWAYS includes a crimson **Remove Upgrade** card alongside your rolled upgrade choices (never replacing any normal rolled card slot!).
  - Clicking **Remove Upgrade** opens a dedicated grid showing all upgrades you currently own (with stack counts) plus a **Back to Draft** (`ESC`) card to cancel without spending your pick.
  - Choosing an owned upgrade removes `1` stack (and cleanly removes the upgrade if it was `1×`), broadcasts the removal publicly, and updates all builds live.
  - Added multi-row responsive grid layout to `RoundsCardScreen` (supporting 6+ cards cleanly), `1–9` number keybinds, and raised `/rounds pick` & payload card limits to `64`.

## What's New in `v5.8.16`
- **ROUNDS — Old Faithful Infinite Weapon Cycle ([`RoundsOldFaithfulBreakMixin`](src/main/java/io/github/landrcy/finlandia/mixin/RoundsOldFaithfulBreakMixin.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java))**:
  - **Old Faithful** now starts you with a **1-durability Pre-loaded Crossbow**.
  - The instant you shoot and break it, it automatically transforms in the exact same hand/slot into a **1-durability Iron Axe**.
  - The instant you break that Iron Axe (melee hit, shield break, or block break), it transforms right back into a fresh **1-durability Pre-loaded Crossbow** — looping infinitely!
  - **Stacking**: Picking multiple copies of **Old Faithful** upgrades the Crossbow with **Piercing** (`I–IV`) and the Iron Axe with **Sharpness** (`I–IV`).

## What's New in `v5.8.15`
- **ROUNDS — Instant Zero-Cooldown Pearlbound ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`FinlandiaMod`](src/main/java/io/github/landrcy/finlandia/FinlandiaMod.java), [`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java))**:
  - Removed the `0.75s` throw cooldown on **Pearlbound** (`PEARLBOUND_COOLDOWN_TICKS = 0`) and stripped Minecraft's vanilla `1.0s` `USE_COOLDOWN` component from the **Pearlbound Pearl** item.
  - Intercepted client-side right-clicks on the **Pearlbound Pearl** so vanilla `EnderpearlItem` never consumes it or flashes a client-side cooldown — your pearl stays in your hand instantaneously on every single click.
  - Upgraded the inventory safeguard to check every tick (0-delay restoration if ever moved/dropped) and updated the item lore & perk card text.

## What's New in `v5.8.14`
- **ROUNDS — Full Universal Perk Stacking Overhaul ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Every upgrade now scales its enchantments, cooldowns, durations, blast power, or charges when picked multiple times (or via **Duplicate**!):
    - **Gust Knocker**: `1×` = **Knockback II** (3 dur), `2×` = **Knockback III** (6 dur), `3×` = **Knockback IV** (9 dur), up to **Knockback VI** (+ `-15%` KB taken per stack)!
    - **THE MACE**: `1×` = **Wind Burst I** (2 dur), `2×` = **Wind Burst II** (4 dur), `3×` = **Wind Burst III** (6 dur), `4×+` adds **Density**!
    - **Sharp Shooter**: `2×` = **Power I** Bow (+4 arrows), `3×` = **Power II** Bow (+6 arrows), up to **Power VI**!
    - **Old Faithful**: `2×+` upgrades pre-loaded Crossbows with **Quick Charge** (`I–III`) & **Piercing** (`I–IV`)!
    - **Dash**: `1×` = **Lunge III**, `2×` = **Lunge IV**, `3×+` = **Lunge V**!
    - **Sharpened Swords & Berserker's Debt**: Sharpness cap raised from `V` → **`VIII`**!
    - **Last Breath**: Cooldown drops **`6s → 4s → 2s`** and revive HP rises **`½ ❤ → 1 ❤ → 1½ ❤`**!
    - **Double Jump**: Cooldown drops **`5s → 3s → 1.5s`** + higher mid-air launch!
    - **Decoy Clone**: Longer caster invisibility (`+0.75s`/stack) + bigger blast damage (`+3.0`/stack), radius & knockback!
    - **Gravity Well**: Longer Black Hole (`+1s`/stack), wider radius (`+1.5b`/stack), and `+25%` stronger pull per stack!
    - **Pyromancer**: `+3s` melee burn duration per stack (`3s → 6s → 9s`), `+2` fireballs/stack, and scaled fire vulnerability (`2× → 3×`)!
    - **Ghost**: Longer invis (`+1.5s`/stack) + higher Speed (`II → III → IV`)!
    - **Icy, Bouncy, Vampire, Rage Quit & Super Rares**: `12×` Ice/stack, higher Bouncy jump, `+2 ❤` & higher Speed on Vampire kills, bigger Rage Quit blast, extra **One-Punch Man** punches (`1`/stack!), faster **Pearlbound** / **Machine Bow** cooldowns, and stacked unseen/airborne damage bonuses!

## What's New in `v5.8.13`
- **ROUNDS — Last Breath Buff ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java))**:
  - Reduced **Last Breath** recharge cooldown from **15 seconds** to **6 seconds** (`120` ticks), updated the XP recharge bar & actionbar message, and updated the card description accordingly.

## What's New in `v5.8.12`
- **ROUNDS — 4 New Active Equal-Odds Upgrades (49 Total Active Upgrades: 39 Regular + 10 Super Rare) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  1. **Pyromancer** (`pyromancer`): Melee hits ignite enemies for **3 seconds** + **+2 Fireballs** every point — **Cursed Tradeoffs**: you **burn in water**, take **2× fire & lava damage**, and have **-1 ❤ Max HP**!
  2. **Gust Knocker** (`gust_knocker`): Start with a **3-durability Knockback II Stick** (breaks after 3 hits) + **-15% knockback taken**.
  3. **Decoy Clone** (`decoy_clone`): Start with a **1-use Mirror Orb** — right-click to turn **invisible for 1.5s** and launch a **sprinting animated decoy clone** wearing your armor & sword for 4s; **if an opponent attacks or shoots your decoy, it EXPLODES** dealing AoE blast damage & knockback!
  4. **Gravity Well** (`gravity_well`): Start with **2 Vortex Charges** — throw one (hits a block/enemy or blooms mid-air over the void!) to spawn a **3-second swirling Black Hole** that **sucks enemy players inward** within 7.5 blocks!

## What's New in `v5.8.11`
- **ROUNDS — Pack 3: 6 New Open-Void Knockback 1v1 Arenas (0 Walls • 0 Bounce Pads) ([`RoundsMap`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsMap.java), [`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java), [`RoundsTest`](src/test/java/io/github/landrcy/finlandia/rounds/RoundsTest.java))**:
  - **24 Total Custom ROUNDS Arenas** (**18** Compact 1v1 Duel Maps + **6** Larger 3+P FFA Maps) — all 6 new Pack 3 maps are automatically in the 1v1 randomizer rotation (zero back-to-back repeats) and verified 100% smooth on final-level stairs with zero obstructions:
    1. **Clockwork Sky-Gears** (`clockwork_gears`): 3 interlocking floating copper/gold/oxidized cogwheels over open void, Watchmaker Clock-Dial spindle vantage (`Y=24`), and hanging Under-Gear Axle Catwalk (`Y=14`).
    2. **Frozen Leviathan Ribcage** (`leviathan_ribs`): Colossal floating sea-dragon skeleton spine with 5 pairs of soaring curved bone ribs, raised Horned Skull & Forked Tail-Fluke high ground (`Y=22`), and Sternum Belly Bridge (`Y=15`).
    3. **Honeybee Sky-Comb** (`honey_skycomb`): 5 floating hexagonal honeycomb islands with dripping honey stalactites, narrow oak/honey bridges, twin giant sculpted sunflowers with perched vanilla honeybees, and hanging Wax Underpass (`Y=15`).
    4. **Skyline Steel Girders** (`sky_girders`): High-altitude skyscraper construction site with 3 exposed steel I-beam girders, central Yellow Tower Crane deck (`Y=24`) & overhead jib boom, red-brick pallet cover, and Under-Beam Maintenance Catwalk (`Y=15`).
    5. **Celestial Lotus Pads** (`lotus_pads`): 5 floating jade lily-pads around a blooming 6-petal pink-and-gold lotus, curved bamboo-mosaic bridges, elevated lily-pad vantages (`Y=21`), and Root-Stem Underpass (`Y=15`).
    6. **Sky-Windmill Crag** (`sky_windmill`): Open-edged terraced harvest crag with twin timber grain-loading docks, classic Dutch Windmill with railing-free `Y=24` balcony & 4 giant white-wool sails, and Cellar Millstone Underpass (`Y=14`).

## What's New in `v5.8.10`
- **Critical Combat Fix — Zero-Damage Bug When Not Swapping Sword Between Points/Rounds ([`PlayerStateStore`](src/main/java/io/github/landrcy/finlandia/core/PlayerStateStore.java), [`LivingEntityEquipmentAccessor`](src/main/java/io/github/landrcy/finlandia/mixin/LivingEntityEquipmentAccessor.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Fixed a subtle vanilla Minecraft equipment-diff bug where resetting player attributes and re-equipping an identical unbreakable sword/armor into the same hotbar slot (`slot 0`) in the same server tick caused `LivingEntity#detectEquipmentUpdates()` to think nothing changed — silently leaving the sword's `+5.0 ATTACK_DAMAGE` and armor's `ARMOR_TOUGHNESS` modifiers stripped until the player swapped off their sword and back!
  - `PlayerStateStore.resyncEquipmentAttributes(player)` now clears `LivingEntity#lastEquipmentItems` to `ItemStack.EMPTY` and invokes `detectEquipmentUpdates()` immediately on every kit reset & point start across **ROUNDS** and **all other minigames**, so swords and armor always deal & block full damage from tick 0 without ever needing to swap hotbar slots!

## What's New in `v5.8.9`
- **ROUNDS — Smooth Final-Level Stairs & 100% Unobstructed Tunnel Entrances Across All 18 Arenas ([`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java), [`RoundsTest`](src/test/java/io/github/landrcy/finlandia/rounds/RoundsTest.java))**:
  - **Final-Level Stairs Fixed Everywhere**: Fixed `buildStairRamp`, `carveTunnelStair`, and `buildChessRook` so the **final top step** on every staircase across all 18 arenas (Mayan Ziggurat, Pharaoh's Tomb, Chessboard Hall, Space Station, Matrix Construct, Atlantis Sanctum, Canyon Trestle, Pirate Galleons, Glacial Canyon, Cyberpunk Rooftops, Steampunk Airship, and all underground tunnels!) is now a **real stair block** flush with the top platform — no more full-block wall forcing a jump at the top!
  - **Removed Every Pillar / Obstruction Blocking Tunnel Entrances & Stairs**:
    - **Pharaoh's Sunken Tomb**: Replaced center balcony pillars (`x = 0, z = ±12`) with symmetric flanking columns at `x = ±2`, opening both North & South catacomb entrances cleanly.
    - **Obsidian Vaulted Cathedral**: Framed East & West crypt tunnel entrances at `z = ±2` instead of dropping a pillar dead-center at `z = 0`.
    - **Sunken Atlantis Sanctum**: Shifted the 8 colonnade pillars onto the outer gallery rim (`radius 18.5`) so zero pillars obstruct any of the 4 gallery staircases.
    - **Bioluminescent Spore Hollow**: Rotated perimeter amethyst/mushroom clusters by `15°` so zero clusters block the 4 cardinal root-tunnel entrances.
    - **Sakura Torii Courtyard**: Shifted the 4 Sakura trees outward to `(±13, ±13)` cleanly clear of the `Z = ±9` culvert tunnel entrances.
    - **Infernal Foundry Spire**: Shifted North/South smelter tunnel stairs to `X = -9..-2` / `9..2` clear of the radial iron bridges and relocated foundry anvils symmetrically to `X = ±13`.
    - **Amethyst Crystal Cavern & Orbital Space Station**: Aligned tunnel stair top heights (`Y = 20` and `Y = 19`) flush with the surrounding terrain/spawn bays and cleared overhanging spikes.
  - Added an **automated 18-map geometric unit test** proving **zero missing top stairs** and **zero obstructed stair steps, tunnel entrances, or underground corridors** across all 18 arenas!

## What's New in `v5.8.8`
- **ROUNDS — 10 Brand-New `✦ SUPER RARE ✦` High-Risk / High-Reward Cursed Abilities (`45` Active Upgrades Total!) + Animated Holographic Card VFX ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsCardScreen`](src/client/java/io/github/landrcy/finlandia/client/RoundsCardScreen.java))**:
  - **Rare Drop Rate (~12% per card slot)**: The 35 regular upgrades remain equal-odds, while each card slot has a ~12% chance to reveal one of the **10 Super Rare cursed cards**!
  - **Special Animated Card Effect**: Super Rare cards glow with a **pulsing multi-layer molten gold-crimson halo**, **deep obsidian-crimson gradient**, **sweeping diagonal holographic shimmer beam**, **animated shifting border + glowing corner diamonds**, **10 orbiting twinkling star/ember sparks**, and an **epic fanfare sound + chat broadcast** on pick!
  - **The 10 Super Rare Abilities**:
    1. **`Pearlbound`**: Infinite **0-damage Ender Pearls** (`0.75s` CD) + **`+20%` melee damage** for 2s after blinking — **CANNOT walk, sprint, or jump at all!**
    2. **`Weeping Angel`**: **Speed IV**, **`+50%` melee damage**, and **`+4 ❤` Max HP** when unseen — **100% frozen in place** while any enemy looks at you *(you can still attack while frozen!)*.
    3. **`Glass Titan`**: **`2×` size**, **`+2.5` reach**, **`2.5×` melee damage**, and **`100%` knockback immunity** — **locked to ONLY `2 ❤` (4 HP) max!**
    4. **`Time Bomb`**: **`+75%` all damage**, **Speed III**, and **Jump Boost II** *(kills reset timer to 15s!)* — **20s countdown on your XP bar; hits 0 and YOU EXPLODE & DIE!**
    5. **`Blind Fury`**: **`2×` all damage**, **Speed II**, **`+6 ❤` Max HP**, and **8-block enemy sonar glow** — **permanent Blindness & Darkness all fight!**
    6. **`Skybound`**: Unbreakable **Elytra** + **infinite regenerating Wind Charges** + **`+40%` airborne damage** — **standing on ground `>1.5s` burns you for `2 ❤/sec` true damage!**
    7. **`Berserker's Debt`**: **Sharpness V Netherite Sword** + **Full Protection II Diamond Armor** — **every swing costs `1.5 ❤` HP (even misses!) and ALL healing is blocked!**
    8. **`Juggernaut Turret`**: **`3×` Max HP (`30 ❤`)**, **`100%` KB immunity**, and **Rapid-Fire Machine Bow** (3× fire rate, infinite arrows) — **permanent Slowness IV & CANNOT jump!**
    9. **`Gravity Flip`**: **`0.25×` gravity**, **triple jump height**, **0 fall damage**, and **`+60%` airborne ranged damage** — **all incoming knockback launches you `4×` farther!**
    10. **`One-Punch Man`**: Bare fist deals **`100` true damage (instant 1-shot kill!)** with sonic boom KB — **NO weapons/items, `-40%` HP, and ONLY 1 PUNCH: missing launches YOU sky-high into the clouds!**

## What's New in `v5.8.7`
- **ROUNDS — 10 Merged Community Upgrades (`35` Active Equal-Odds Upgrades Total, `34` in 1v1 / `35` in 3+P FFA!) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Merged all **10 new ROUNDS perks** + **3 new Mixins** (`RoundsIcyFrictionMixin`, `RoundsShrinkKnockbackMixin`, `RoundsSniperBowMixin`) cleanly into `v5.8.6` while preserving **all 18 ROUNDS arenas (12 1v1 + 6 FFA)**, `>50%` auto-ready, and stay-open map selectors:
    1. **`Icy`**: Slippery ice movement friction on **every block** (client-synced!) + **12 Ice Blocks** every point (placed ice breaks cleanly with no water).
    2. **`Last Breath`**: Survive a lethal hit or void fall at **½ ❤ (1 HP)**; **15s** recharge displayed live on your XP bar.
    3. **`Vampire`**: Every kill heals **2 ❤** and grants **Speed II (3s)**.
    4. **`Shrink Ray`**: Shrink to **50% size & hitbox** (`0.50×`), but take **3× knockback** from every hit!
    5. **`Lava Walker`**: Full **fire & lava immunity** plus a short-lived **blazing fire trail** behind you (safely skips flammable blocks & ice).
    6. **`Rage Quit`** *(3+ Player FFA Only)*: Detonate with **TNT-power explosion** on elimination (zero arena block griefing!).
    7. **`Sniper`**: Unbreakable **Sniper Rifle** + **3 Arrows** — must draw to **100% charge**; hitting an opponent is an **instant true-damage kill**, missing **kills you instantly**!
    8. **`Vampire Bite`**: Every melee or arrow hit heals **½ ❤ per stack** (10-tick per-target debounce), with **-50% Max HP**.
    9. **`Randomize`** *(Instant Card)*: Immediately grants a **random active upgrade card**!
    10. **`Duplicate`** *(Instant Card — offered once you own ≥1 card)*: Immediately grants a **2nd stack** of a random owned upgrade!
  - **Thor's Hammer Improvement**: Lightning bonus damage now resolves cleanly on the next server tick via true damage (bypassing hit invulnerability frames) and properly scales knockback with `Shrink Ray`.

## What's New in `v5.8.6`
- **ROUNDS — 6 Brand-New Pack 2 1v1 Duel Arenas (12 Total 1v1 Maps + 6 Larger FFA Maps = 18 Custom Arenas!) ([`RoundsMap`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsMap.java), [`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java))**:
  - Kept all 6 watertight classic 1v1 maps AND added all **6 brand-new Pack 2 1v1 maps** to the 1v1 random rotation (zero back-to-back repeats, zero theme overlap!):
    1. **Pharaoh's Sunken Tomb** (`100% ENCLOSED • EGYPT`) — enclosed stepped pyramid vault, golden sarcophagus dais, Lapis/Gold lotus columns, twin Gilded Anubis sentinels, Hieroglyph balconies & Sub-Tomb Catacomb tunnel.
    2. **Overgrown Mayan Ziggurat** (`JUNGLE • VERTICAL`) — 3-tier stepped jungle pyramid with 4 grand stairs to the Y=25 Sun-Altar summit, playable hollow inner temple chamber with 4 connected archways, gnarled jungle trees & sealed Jade Cenote reflection pools.
    3. **Bioluminescent Spore Hollow** (`FANTASY • 2 SPORE PADS`) — contoured mycelium & glowing shroomlight veins, 5 sculpted giant playable mushrooms with canopy bridges, **2 Spore Bounce Pads**, and a Mycelium Root Tunnel.
    4. **Red-Rock Canyon Trestle** (`WILD WEST • MESA`) — banded terracotta mesa cliffs, soaring wooden railroad trestle with parked ore cart, timber-shored Gold Mine tunnels, Hay Bales, Barrels & vanilla Cacti with Pink Cactus Flowers.
    5. **Twin Pirate Galleons** (`PIRATE • SHIPS`, void arena) — two sculpted broadside pirate galleons (Crimson-Striped vs Black-Sail Corsair) locked together by 3 wooden boarding gangplanks, broadside cannons, powder barrels & billowing wool sails.
    6. **Grandmaster's Chessboard Hall** (`100% ENCLOSED • ROYAL`) — enclosed royal bookshelf library centered on a giant 8×8 chessboard with climbable Ivory & Obsidian Rook battlements, crowned King & Queen statues, Pawn cover, Under-Board Passage & hanging golden chandelier.
  - Added automatic gravity-sand stabilization (`sealFallingSand`) and bottom-to-top deferred Cactus/Cactus Flower placement so zero terrain blocks ever collapse or pop.

## What's New in `v5.8.5`
- **ROUNDS — Unlimited Players (Last-Man-Standing FFA) & All Losers Draft Perks ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsScoreHudRenderer`](src/client/java/io/github/landrcy/finlandia/client/RoundsScoreHudRenderer.java))**:
  - Removed the 2-player cap — **as many players as join** now fight simultaneously in ROUNDS!
  - **Only ONE Winner**: each point is Last-Man-Standing (eliminated fighters shatter into color-coded VFX shards and watch from the glass sky-deck until 1 survivor wins the point).
  - **All Losers Get Perks**: after every round, **every fighter except the round winner** drafts Upgrade Cards!
  - Upgraded the left-side **ROUNDS Circle Scoreboard HUD** to render all N fighters with unique signature colors (auto-compacting cleanly for 4+ players).
- **ROUNDS — 6 Brand-New Larger FFA Arenas (`3+` Players) & 2P Water/Lava Fixes ([`RoundsMap`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsMap.java), [`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java))**:
  - Matches with **`3+` players** automatically rotate randomly (no back-to-back repeats) through **6 new larger FFA arenas**: **Orbital Space Station**, **The Matrix Construct**, **Neon Cyberpunk Rooftops** (4 Boost Pads), **Sunken Atlantis Sanctum**, **Steampunk Airship Dock**, and **Boreal Glacial Canyon** (2 Ice Geyser Pads).
  - **2P Map Fixes**: Fixed glitching/leaking water in **Amethyst Crystal Cavern**, leaking lava in **Infernal Foundry Spire**, and culvert proximity in **Sakura Torii Courtyard**, plus added a global automatic **Fluid Containment Seal** guaranteeing **zero water/lava leaks** across all 12 arenas!
- **Auto-Ready When `>50%` Are Ready Across All Games**:
  - Across **Bed Wars**, **SkyWars**, **Pillars of Fortune**, **TNT Fall**, **Advancement Hunters**, and **Manhunt**, whenever strictly **more than 50%** of lobby players are readied up (on `/ready`, Ready Star click, or player leave), **everyone else is automatically readied up** and the match starts immediately!
- **Stay-Open Non-Warping Map Selector Menus**:
  - Clicking maps in **Bed Wars Map Selector**, **Bed Wars Mode Selector**, **SkyWars Map Selector**, and **TNT Fall Map Selector** now keeps your menu window smoothly open with live glowing selection refresh — and no longer warps players who are already standing in the waiting lobby!

## What's New in `v5.8.4`
- **ROUNDS — Stacked Health-Down Floor (`1` Full Heart Minimum) & 11 Brand-New Equal-Odds Upgrades (`25` Active Total, Zero Rarities, Zero Levels!) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - **1-Heart Minimum HP Floor**: Health-down penalties stack cleanly all the way down to **1 full heart (`2.0` HP)** minimum (never 0 HP).
  - **11 Brand-New Active Upgrades**:
    1. **`Demolitionist`**: **+2 Instant-Ignite TNT** (breaks **ALL blocks** in the blast sphere — auto-restored cleanly between points!) + **Blast Protection IV** Boots.
    2. **`Cactus`**: Reflects **30% of melee damage**, **-20% Max HP**, and **-10% Move Speed**.
    3. **`Witch's Brew`**: Spawn with **1 Splash Healing II**, **1 Splash Harming I**, and **1 Splash Slowness II (4s)**.
    4. **`Berserker`**: The lower your HP, the harder you hit & faster you move (up to **+40% Damage** & **+25% Move Speed**).
    5. **`Double Jump`**: Tap Jump in mid-air for a burst **Double Jump** (`5s` cooldown), with **-15% Max HP**.
    6. **`Ghost`**: **1-use Phantom Membrane** — turn **100% invisible (armor hidden!)** + **Speed II** for `4s`; breaks immediately if you attack!
    7. **`Blink`**: **+2 Ender Pearls** with **ZERO teleport damage**, with **-20% Max HP**.
    8. **`Swapper`**: **1-use Swapper Orb** — hit your opponent to **swap positions** instantaneously!
    9. **`Thor's Hammer`**: Every **4th melee hit** calls down a **Lightning Bolt** (`+2` hearts bonus damage & knockback, zero arena fire).
    10. **`Giant Sword`**: Your sword **looks 2× bigger** (custom 2× scaled 1st- & 3rd-person models!) & swings further, deals **2× melee damage**, and has an exact **3× longer attack wind-up** (`1.875s`)!
    11. **`Bouncy`**: **+16 Pink Bouncy Balls** (3 wall bounces, 0.5❤ + KB) AND **YOU bounce automatically on landing** with zero fall damage!

## What's New in `v5.8.3`
- **ROUNDS — `Hard to Kill Dwarf` Balance Tweak ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java))**:
  - Tuned **`Hard to Kill Dwarf`** from `50%` smaller (`0.50×`) to **`20%` smaller (`0.80×`)** while keeping `-25%` Max HP and `-25%` Damage.

## What's New in `v5.8.2`
- **ROUNDS — 9 Brand-New Equal-Odds Upgrades (14 Active Upgrades Total, Zero Rarities, Zero Levels!) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  1. **`Randomizer`**: Every **5 seconds**, grants a random **Good effect (Level I–II)** and a random **Bad effect (Level I–II)** for 5 seconds, rotating cleanly every 5s!
  2. **`Phoenix`**: On death (combat or void), you explode outward in blazing particles that **spiral back together into a fiery rebirth explosion**, reviving you into the fight with **50% less Max HP**!
  3. **`Hard to Kill Dwarf`**: Makes you **50% smaller** (`0.50×` body & hitbox) with **-25% Max HP** and **-25% Damage**.
  4. **`Sharp Shooter`**: Spawn every point with an unbreakable **Bow** and **2 Arrows**.
  5. **`Protector`**: Start with a **3-durability Shield** configured to take exact `1` durability damage per blocked hit (genuinely blocks 3 full strikes!).
  6. **`THE MACE`**: Grants a **2-durability Wind Burst I Mace** and **1 Wind Charge**.
  7. **`Spider`** ([`RoundsSpiderClimbMixin`](src/main/java/io/github/landrcy/finlandia/mixin/RoundsSpiderClimbMixin.java), [`RoundsSpiderWebMixin`](src/main/java/io/github/landrcy/finlandia/mixin/RoundsSpiderWebMixin.java)): **Climb walls like a spider**, **move through cobwebs with zero slowdown**, get **8 Cobwebs**, **-25% Max HP**, and **your enemy receives a Water Bucket** (auto-drained between points)!
  8. **`Birdy`**: Start wearing an unbreakable **Elytra** + **5 Firework Rockets**, **-25% Max HP**, and suffer **Poison while standing on the ground** (clears when airborne!).
  9. **`Level Up`**: **+4 Hearts** (`+8` Max HP), **+10% bigger**, **+1 extra damage always** on every attack, and **+10% faster movement**!
- **ROUNDS — Fixed Body Size (`Attributes.SCALE`) Syncing**:
  - Fixed size upgrades not visibly shrinking/growing players by immediately refreshing server dimensions (`refreshDimensions()`), lowering the minimum scale clamp to `0.25×`, explicitly broadcasting `ClientboundUpdateAttributesPacket` to all participants after spawn teleports & when `FIGHT!` begins, and re-enforcing scale consistency every second.

## What's New in `v5.8.1`
- **ROUNDS — Complete Upgrade Pool Rebalance (Zero Rarities, Zero Levels, Equal Odds!) ([`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - **Vaulted all 26 legacy upgrades** and removed all rarity tiers and levels — every active upgrade now has an exact equal probability (`1/5`).
  - **Clean Starting Kit**: **Full Iron Armor** + **plain unbreakable Iron Sword** (NO Sharpness at start) + **NO Bow and NO Arrows** at start!
  - **5 Brand-New Active Upgrades**:
    1. **`Perks!`**: Gives **1 Golden Apple** and **8 Wind Charges** every point.
    2. **`Old Faithful`**: Start every point with a **pre-loaded Crossbow** (1 Arrow already loaded in the barrel).
    3. **`Sharpened Swords`**: Grants **Sharpness +1** on your Sword (stacks cleanly).
    4. **`Bedwars`**: Gives **32 placeable/breakable Wool** + **1 throwable explosive Fireball** every point, and strips your Helmet & Chestplate so you wear **Iron Leggings & Iron Boots only**.
    5. **`Dash`**: Grants a **1-use Lunge III Netherite Spear** (`1` durability) that consumes **ZERO hunger** ([`BedWarsNoHungerMixin`](src/main/java/io/github/landrcy/finlandia/mixin/BedWarsNoHungerMixin.java)).
- **ROUNDS — Fixed Saturation / Invincibility Bug ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Fixed a bug where players spawned with `10.0` saturation while food stayed locked at `20`, triggering rapid vanilla saturation regen (`+2 HP/sec`) that made players feel invincible for a round. Saturation is now initialized and clamped to `0.0f` every tick (Golden Apples still grant their authentic Regeneration II + Absorption effects), and `invulnerable` / `invulnerableTime` are cleanly reset every point.
- **ROUNDS — Repaired Terrain & Map Geometry Across All 6 Custom Arenas ([`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java))**:
  - Added a post-build `Block.updateFromNeighbourShapes` pass so all **fences, walls, iron bars, glass panes, and stairs** connect properly instead of rendering as disconnected sticks.
  - Fixed **arched bridges** so underside slabs never overwrite deck tiles and headroom is always clear.
  - **Sakura Torii**: Replaced falling `GRAVEL` over sub-pond tunnels with `STONE_BRICKS` so the courtyard never collapses.
  - **Gothic Cathedral**: Fixed crypt stairs sealed shut by spawn platforms and misaligned balcony stair joins.
  - **Amethyst Cavern**: Moved fissure stairs clear of the dome wall, sealed the crystal pool rim watertight, and cleared spawn headroom.
  - **Infernal Foundry Spire**: Pulled smelter ring tunnels inside the platform so corners never poke into the void, and relocated stairs away from Slime Bounce Pads.
  - **Shattered Void Sanctum**: Pulled Slime Bounce Pads 1 block inward onto solid ground with clean landing arcs inside the Sniper Spires instead of slamming into Purpur walls.

## What's New in `v5.8.0`
- **Brand-New 12th Minigame — Kit Evolution FFA ([`KitEvolutionGame`](src/main/java/io/github/landrcy/finlandia/kitevolution/KitEvolutionGame.java), [`KitEvolutionArenaBuilder`](src/main/java/io/github/landrcy/finlandia/kitevolution/KitEvolutionArenaBuilder.java))**:
  - **Open 49×49 Stone Baseplate (`finlandia:kit_evolution`)**: Clean borderless stone baseplate with an overhead glass lobby & spectator deck, evenly spaced ring FFA spawns, 100% pure vanilla Minecraft PvP (vanilla crits, vanilla damage hearts, zero smoke), and full baseplate & entity restoration between every round!
  - **Default Starting Kit**: Everyone starts with **Full Leather Armor**, a **Stone Sword**, and a **Stone Axe** (resettable anytime via `/evolve reset` or the Lobby item).
  - **Winner Adds ANYTHING to Everyone's Kit**: Every time someone wins an FFA round, they enter **Creative Kit-Editor mode** with the current shared kit loaded into their inventory and can add, swap, or edit **ANYTHING** (any weapon, armor, block, potion, mob egg, mace, wind charge, TNT, crystal, enchanted book, etc.)!
  - **Non-OP `/enchant` & `/durability` (plus `/durablity` alias!)**:
    - `/enchant <enchantment> [level]` (or `/ench`) — enchant any held item up to level 10 without needing OP!
    - `/durability <uses>` (and `/durablity <uses>`) — set any held item to exact custom durability (e.g. `/durability 1` for a 1-hit Mace, `/durability <rem> <max>`, `/durability unbreakable`, `/durability reset`)!
    - Click **`[✔ SAVE KIT & START NEXT ROUND]`** in chat (or run `/done`) to broadcast what changed and immediately start the next FFA round where **everyone** fights with the newly evolved kit!
  - **Quick Access**: Available right inside the **Game Selector** (`★ Kit Evolution FFA`) or via `/evolve`, `/kitevolution`, or `/ke`!
- **ROUNDS Fixes (`RoundsDamageScaleMixin`, `RoundsGame`)**:
  - Fixed opponents occasionally turning invisible, switched perk damage scaling to in-place `RoundsDamageScaleMixin` so normal vanilla **crit particles & damage-indicator hearts** work natively on every hit, and stripped all random smoke particles.

## What's New in `v5.7.3`
- **ROUNDS — Authentic Vanilla Crit & Damage-Heart Particles + Zero Random Smoke ([`RoundsDamageScaleMixin`](src/main/java/io/github/landrcy/finlandia/mixin/RoundsDamageScaleMixin.java), [`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Added [`RoundsDamageScaleMixin`](src/main/java/io/github/landrcy/finlandia/mixin/RoundsDamageScaleMixin.java) to scale ROUNDS perk damage multipliers (`Long Arms`, `Glass Cannon`, `TITAN`, `Tiny Demon`, `Juggernaut`, `Critical Strike`) **in-place** on `ServerPlayer#hurtServer` so vanilla `Player.attack()` always succeeds and natively emits **normal Minecraft Crit particles (`CRIT`)**, **Sharpness stars (`ENCHANTED_HIT`)**, **Damage Indicator Hearts (`DAMAGE_INDICATOR`)**, knockback, Fire Aspect, and strong attack sounds on every single hit (plus vanilla `DAMAGE_INDICATOR` hearts on bow hits)!
  - Removed all random smoke puffs from ROUNDS combat & effects: stripped `EXPLOSION_EMITTER` and puffy dust-smoke from death VFX shards (keeping sharp 3D glass/crystal shards + `END_ROD`/`CRIT`/`FIREWORK` glints), removed `POOF` smoke from vanishing landed arrows, and hid Frostbite slowness swirl/snowflake clouds.

## What's New in `v5.7.2`
- **ROUNDS — Smooth 3-Second Round-Win Celebration Before Perk Draft ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java))**:
  - Winning a round no longer abruptly teleports you to the next map or slams open the Perk Card screen on the exact tick of the killing blow!
  - Added a dedicated **3.0-second `ROUND_PAUSE` celebration phase** after every round-winning kill/void knockout: watch all **28 explosive VFX shatter shards** blast outward, see the **Round Circle** light up on the left-side HUD, enjoy the celebratory firework burst, level-up fanfare, BossBar countdown, and `"★ <Winner> WON ROUND N! ★"` title before smoothly transitioning to the next random arena and opening the Perk Card Draft!
  - Void-knocked players are now safely teleported invisibly to the overhead viewing deck during the pause so they watch the shatter burst & celebration without falling through the void.

## What's New in `v5.7.1`
- **Makers Wars II — High-Price Newgen, Fireballs & Full Netherite Upper-Shelf Market (`data/mw/function/resource/scene/market.mcfunction`, [`RealMapGame`](src/main/java/io/github/landrcy/finlandia/realmaps/RealMapGame.java))**:
  - Added **18 new high-tier stalls** along the upper market shelf (`105` total stalls):
    - **Mace (`500` pts)**, **Wind Charges (`8×` for `100` pts)**, **Throwable Explosive Fireballs (`2×` for `150` pts — right-click to launch explosive `LargeFireball`s!)**, **Netherite Spear (`380` pts)**, **Riptide II Trident (`350` pts)**, **Quick Charge II + Multishot Crossbow (`300` pts)**, **Totem of Undying (`400` pts)**, **Enchanted Golden Apple (`350` pts)**, **Wind Burst I Book (`350` pts)**, **Splash Wind Charging (`2×` for `175` pts)**, and **End Crystal (`250` pts)**!
    - **Full Netherite Gear**: **Netherite Sword (`400`)**, **Netherite Axe (`350`)**, **Netherite Pickaxe (`300`)**, **Netherite Helmet (`275`)**, **Netherite Chestplate (`450`)**, **Netherite Leggings (`375`)**, and **Netherite Boots (`275`)**!
- **ROUNDS — 6 Custom Borderless 1v1 Arenas & Random Map Every Round ([`RoundsMap`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsMap.java), [`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java))**:
  - Replaced the placeholder stone box with all **6 custom ROUNDS arenas**, automatically selecting a **new random map every round** (zero back-to-back repeats & **all perimeter borders removed**!):
    1. **Sakura Torii Courtyard** (`Basic • Open`, borderless courtyard, Koi Pond, Footbridge, Grand Torii Gate, Sub-Pond Culvert, 4 Sakura Trees)
    2. **Obsidian Vaulted Cathedral** (`100% Enclosed`, checkered nave, ribbed vaulted roof, Rose & Lancet stained glass, 2 Cloister Balconies, chained chandeliers, Oak Pews, Under-Nave Crypt)
    3. **Sky-Archipelago Bridges** (`Islands + Bridges`, 5 floating islands + 6 arched bridges over void)
    4. **Amethyst Crystal Cavern** (`100% Enclosed Cave`, 3-layer hollow geode dome + 3D diagonal crystal spikes + subterranean pool + Deep Crystal Fissure)
    5. **Infernal Foundry Spire** (`Crazy • 3-Tier + Bounce Pads`, borderless volcanic foundry, Lava Crucible, radial bridges, Tier 1 & Tier 3 catwalks, 4 cranes + **4 live Slime Updraft Bounce Pads**)
    6. **Shattered Void Sanctum** (`Crazy • Split Void + Jump Pads`, 5 fractured End/Purpur void islands, central Monolith Gate, 2 Sniper Spires + **4 live Slime Void-Jump Pads**)
- **ROUNDS — Gameplay, VFX & UI Overhaul ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsCardScreen`](src/client/java/io/github/landrcy/finlandia/client/RoundsCardScreen.java), [`RoundsScoreHudRenderer`](src/client/java/io/github/landrcy/finlandia/client/RoundsScoreHudRenderer.java))**:
  - **Bulletproof Larger Borderless Perk Cards**: Much bigger borderless Perk Cards (up to `164×228` px with `3×` icons), explicit mouse unlock, left/right click + `1–5` keys, 600ms auto-retry unlock, dual-path C2S packet + `/rounds pick` fallback, **Unlimited** default draft timer (never auto-skips!), 2-tick screen re-send so closing menus never swallows it, AND a glowing **`✦ Open Perk Cards`** hotbar book during drafting!
  - **Left-Side ROUNDS Circle Scoreboard HUD**: Displays full match progress on the left edge of the screen with glowing filled/hollow **Round Circles** (First to N) + golden **Point Dots** + active map + live public perks!
  - **Explosive VFX Shatter Shards on Death**: Lethal hits & void knockouts blast the defeated player into **28 flying ballistic 3D crystal/glass VFX shards** with shockwave flash, firework/end-rod trails, shatter audio, and brief invisibility!
  - **Round Loser Only Picks (Default)**: After Round 1's opening perk, only the round loser picks comeback Perk Cards by default (`DraftMode.LOSER_ONLY`).
  - **Shield Counter Wooden Axe**: Any **Aegis Shield** upgrade automatically gives the opponent an unbreakable **Wooden Axe** every point (unless they already upgraded to Executioner's Axe).
  - **Clean Arrow Flow**: Arrows **vanish immediately with a poof** when they hit the ground, and every duelist automatically receives **`+2 Arrows` every `10` seconds** during active fights!

## What's New in `v5.7.0`
- **Brand-New 11th Minigame — ROUNDS ([`RoundsGame`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsGame.java), [`RoundsPerk`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsPerk.java), [`RoundsCardScreen`](src/client/java/io/github/landrcy/finlandia/client/RoundsCardScreen.java), [`RoundsConfigMenu`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsConfigMenu.java), [`RoundsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/rounds/RoundsArenaBuilder.java))**:
  - **Match Format**: Default **First to 5 Rounds**, where each round requires **2 Duel Points** to win! Includes an **Opening Perk Draft** before Round 1 and Perk Card Drafts after every round.
  - **Custom Mouse-Unlocked Card Picker UI**: Opens a sleek custom client `Screen` (not a chest GUI) that unlocks your mouse cursor and shows rarity-colored Perk Cards with 2× item icons, hover lift, green `+` buffs, red `-` trade-offs, countdown bar, and click or `1–5` key selection (plus `/rounds pick <1..5>` fallback).
  - **Public Perk Visibility**: Both your perks and your opponent's perks are announced publicly in chat on every pick, displayed side-by-side at the bottom of the Card Picker screen, shown live on the right-side HUD, and inspectable anytime via `/rounds perks`!
  - **Starting Kit**: Unbreakable **Full Iron Armor**, **Sharpness I Iron Sword**, **Bow + 3 Arrows** (refilled every point).
  - **26 Roguelike Perk Cards & Multiplicative Stacking**: Includes simple gear upgrades (**Armor Forge** upgrading 2 armor pieces' rarity + Protection, **Blade Smith**, **Fletcher's Kit**, **Aegis Shield**, **Executioner's Axe**, **Quick Quiver**, **Golden Snack**, **Wind Burst**, **Flame Quiver**, **Knockback Blade**) AND game-warping stat cards with trade-offs (**TANK**: `+50%` Max HP multiplicative + permanent Slowness I — 2 stacks = `+125%` HP & Slowness II forever!, **Long Arms**, **Glass Cannon**, **Berserker**, **Juggernaut**, **Vampire**, **Acrobat**, **Sniper**, **Frostbite**, **Thorns Barrier**, **Shadow Step**, **Moon Boots**, **Pyromancer**, **TITAN**, **Tiny Demon**, **Critical Strike**).
  - **Customizable Pre-Game Settings (`/rounds settings`)**: Customize Rounds to Win (`3/5/7/10`), Points per Round (`1/2/3`), Perks per Draft (`1/2/3`), Cards Offered (`2/3/4/5`), Perk Strength (`50%–200%`), Draft Mode (`Both Players / Round Loser Only`), Opening Perk (`ON/OFF`), and Draft Timer (`15s–45s`).
  - **Stone Courtyard Arena (`finlandia:rounds`)**: Clean symmetrical stone 1v1 arena with tactical cover pillars, invisible arena containment, and an elevated glass Lobby & Spectator deck overlooking the battlefield (ready for custom user maps!).

## What's New in `v5.6.23`
- **The Pit — Instant Auto-Pop Golden Head on Kill ([`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java), [`PitPerk`](src/main/java/io/github/landrcy/finlandia/pit/PitPerk.java))**:
  - Scoring a kill with the first perk (**Golden Heads**) active now **instantly pops the Golden Head effect automatically** (Regeneration II, Absorption II / III with Overheal, Speed I, golden burst sound & title) without dropping an item you have to eat mid-fight!
- **The Pit — Permanent Progressive Gear Upgrades ([`PitGearUpgrade`](src/main/java/io/github/landrcy/finlandia/pit/PitGearUpgrade.java), [`PitShopMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitShopMenu.java), [`PitPerksMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitPerksMenu.java), [`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java))**:
  - Added a dedicated **⬆ Gear Upgrades** tab right inside **The Pit Shop** (plus shortcut in **Pit Perks** and `/pit upgrades` / `/pit gear`) featuring **7 permanent Gold-purchased upgrade tracks** that equip immediately AND persist across every respawn:
    - **Sword** (Iron → Iron Sharp I → Diamond → Diamond Sharp I → Netherite → **Netherite Sharp II**)
    - **Axe** (Iron → Diamond → Netherite → **Netherite Sharp II**)
    - **Bow** (Power I → Power II → Power II Punch I → **Power III Punch I Flame**)
    - **Helmet / Chestplate / Leggings / Boots** (Iron → Diamond → Netherite → **Netherite Protection II**)

## What's New in `v5.6.22`
- **Knockback Stick I Price Drop ([`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java))**:
  - Lowered **Stick (Knockback I)** cost from `80 Iron` to **`40 Iron`** (stays in both `Quick Buy` and `Melee`, sorted least-to-greatest).

## What's New in `v5.6.21`
- **Bouncy Bridge Egg Phases Through Any Wool ([`BridgeEggTracker`](src/main/java/io/github/landrcy/finlandia/core/BridgeEggTracker.java))**:
  - **Bouncy Bridge Eggs** now phase cleanly through **all 16 wool colors** (`BlockTags.WOOL`) without slowing down or spending a bounce — passing straight through wool defenses and their own wool bridges while still ricocheting 3 times off non-wool solid blocks!

## What's New in `v5.6.20`
- **Netherite Sword Upgrade ([`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`BedWarsShopMenu`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopMenu.java))**:
  - Unlocks inside the **`Melee`** shop tab once you own a **Diamond Sword** for **`2 Emeralds + 2 Diamonds + 2 Gold + 2 Iron`** — upgrades your Diamond Sword in-place into an unbreakable **Netherite Sword** (receives team **Sharpened Swords** too!).
- **Netherite Pickaxe & Netherite Axe — Tier 5 Upgrades ([`BedWarsPlayerState`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsPlayerState.java), [`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java), [`ProtectedDropMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ProtectedDropMixin.java))**:
  - Once you buy **Diamond Pickaxe** or **Diamond Axe** (Tier 4), the next upgrade advances to **Netherite Pickaxe (Eff IV)** or **Netherite Axe (Eff IV)** for **`1 Emerald + 2 Diamonds + 2 Gold + 2 Iron`**! Drop-protected and downgrades cleanly to Diamond (Tier 4) on death.
- **Team Chestplates — Team Upgrade (`32 Diamonds`, [`BedWarsUpgradeMenu`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsUpgradeMenu.java), [`BedWarsTeamState`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsTeamState.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java))**:
  - Brand-new **Team Chestplates** upgrade in **Upgrades & Traps** (`Player Upgrades` & `All Upgrades`, **`32 Diamonds`**): immediately equips every teammate with an unbreakable **Chestplate matching their current armor tier** (**Chainmail**, **Iron**, **Diamond**, or **Netherite**, enchanted with team **Reinforced Armor**) — and automatically updates whenever they upgrade armor or respawn!

## What's New in `v5.6.19`
- **Bouncy Ball (`finlandia:bouncy_ball`, `32×` for `1 Emerald` in `★ Special` & `8×` in Pillars 3× Pool)**:
  - Custom glossy bubblegum-pink slimeball pixel-art sprite that **bounces 3 times** off walls, floors, and ceilings before popping on the 4th impact!
  - **Hand-thrown**: deals **half a heart (`1.0` HP)** + light **arrow-like knockback**.
  - **Bow-fired (`BouncyBallBowMixin`)**: load & shoot Bouncy Balls directly from any **Bow** — travels much **faster**, deals **1 full heart (`2.0` HP)** + arrow-like knockback, and still bounces **3 times**!
- **Bouncy Bridge Egg (`finlandia:bouncy_bridge_egg`, crafted with `2 Bridge Eggs + 2 Bouncy Balls` in `★ Special` & `1×` in Pillars 3× Pool)**:
  - Custom egg-inside-pink-bouncy-ball sprite that builds a continuous 2-wide wool bridge while **ricocheting 3 times** off walls, floors, and ceilings for chaotic aerial bridges!
- **Permanent Netherite Armor (`BedWarsPlayerState.ARMOR_NETHERITE`)**:
  - Unlocks inside the **Armor** shop tab **after purchasing Permanent Diamond Armor** for **`6 Emeralds + 6 Diamonds + 6 Gold + 6 Iron`** — grants permanent unbreakable **Netherite Leggings + Boots** (with team Protection) across respawns!
- **Special Defense Blocks Moved to `★ Special`, Diamond→3× Gold Shop Conversion & Rebalancing**:
  - Moved **Bramble Brick** (`4×` for `4 Wood + 8 Ladders`), **Aegis Block** (`12×` for `4 Gold + 12 End Stone`), and **Electric Fence** (`3×` for `9 Gold + 16 Iron`) into **`★ Special`** (expanded shop grid to 28 slots / 4 rows).
  - Replaced all Diamonds in Item Shop recipes with **3× Gold**: **Frozen Fireball** (`6 Gold + 1 Fireball`), **Ride Pearl** (`3 Gold + 1 Ender Pearl`), and **Electric Fence** (`9 Gold + 16 Iron`).
  - Rebalanced specials: **Void Totem** now costs **`2` max heart containers (`-4.0` Max HP)** per save for that life; **Mace** doubled to **`2 Emeralds`**; **Sonic Boom** (`+50%`) to **`6 Emeralds`**; **Slap Fish** to **`6 Emeralds`**.
  - **Organized ALL 9 Bed Wars Shop Tabs by price from least to greatest**!

## What's New in `v5.6.18`
- **Authentic Minecraft `16×16×16` (1,352-Ray) Explosion & Blast Resistance Physics ([`FireballRules`](src/main/java/io/github/landrcy/finlandia/core/FireballRules.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java), [`PillarsOfFortuneGame`](src/main/java/io/github/landrcy/finlandia/pillars/PillarsOfFortuneGame.java))**:
  - Replaced flat sphere block wipes with Minecraft Java Edition's real **1,352-ray** blast attenuation engine (`0.3`m step, `0.225` air decay, `(R + 0.3) × 0.3` per-block & fluid resistance absorption).
  - **Fireballs (`power = 1.9`)** now break Wool & outer Wood while **never phasing through** End Stone, Terracotta, Water, Blast-Proof Glass, Obsidian, Electric Fence, Bramble Brick, or Aegis walls!
  - **TNT (`power = 3.8`)** still damages **End Stone (`9.0`)**, **Wood (`3.0`)**, **Electric Fence (`5.5`)**, **Bramble Brick (`4.5`)**, and **Aegis Block (`5.5`, cracks ward on 1st TNT and explodes on 2nd TNT)** while outer layers absorb shockwaves and **shield inner defense layers behind them** — and **Water (`100`)** now properly stops explosions!
- **Electric Fence Buff ([`ElectricFenceBlock`](src/main/java/io/github/landrcy/finlandia/block/ElectricFenceBlock.java))**:
  - Increased contact shock damage to **1 full heart (`2.0` HP)** (still hurts everyone who touches it, including the placer) and added a **tiny synced electric jolt knockback** away from the bars.

## What's New in `v5.6.17`
- **3 New Custom Defense Blocks (Bed Wars `Blocks` Shop Tab & Pillars of Fortune 3× Custom Loot Pool)**:
  - **Electric Fence (`finlandia:electric_fence`, `4×` for `2 Gold`)**: Glowing cyan iron bars (`lightLevel = 11`) with crackling ambient sparks that zap **anyone who touches them — including whoever placed them** — for **half a heart (`1.0` HP)**, resist Fireballs, and take **exact 2.0 seconds** to break with **any iron tool** (Iron Pickaxe/Axe/Shovel/Hoe/Sword or Master Tool).
  - **Bramble Brick (`finlandia:bramble_brick`, `4×` for `16 Iron`)**: Thorny mossy deepslate defense stone that snares anyone brushing or walking on it with **Slowness II** and bursts thorny spores on break to inflict brief **Mining Fatigue I** on the breaker.
  - **Aegis Block (`finlandia:aegis_block`, `4×` for `4 Gold`)**: 2-stage arcane ward stone whose glowing shield crest absorbs its **first break attempt or TNT blast** — shattering into a cracked state (`shielded=false`) and shielding inner blocks behind it from TNT rays — before breaking on the second strike!

## What's New in `v5.6.16`
- **Stronger End Stone TNT Blast Resistance & Ray Shielding ([`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java))**:
  - Upgraded Bed Wars TNT explosions from a flat sphere wipe to two-pass **per-block blast resistance + ray-attenuated shielding**: **End Stone** now only cracks within **`2.15` blocks** of direct TNT blasts (vs `3.8` for wool/wood and `3.0` for terracotta) and heavily dampens blast rays (`+1.75` attenuation) so an End Stone shell protects inner defense layers behind it, while **Blast-Proof Glass** completely blocks TNT shockwaves behind it and **Fireballs** still never break End Stone!

## What's New in `v5.6.15`
- **Team Chests & Ender Chests on ALL 12 Bed Wars Maps ([`CrazyArenaMaps`](src/main/java/io/github/landrcy/finlandia/core/CrazyArenaMaps.java), [`BedWarsMapBuilder`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMapBuilder.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java), [`PlayerSnapshot`](src/main/java/io/github/landrcy/finlandia/core/PlayerSnapshot.java))**:
  - Added a real **Team Chest** and **Ender Chest** right beside the Item & Upgrade Shop villagers on every team base across all 8 procedural Bed Wars maps (**Lighthouse**, **Temple**, **Sakura**, **Orbital Crucible**, **Heaven & Hell**, **The Solar System**, **Verity**, and **IShowSpeed Arena**), joining the 4 Hypixel maps so **100% of Bed Wars maps (12/12)** have working chests & ender chests!
  - Fixed opening Team Chests & Ender Chests while holding blocks/wool/TNT (no longer blocked by spawn/shop protection!), added live enemy Team Chest protection (unlocks once their team is eliminated), cleared Team & Ender Chests cleanly between matches, and saved/restored Survival Overworld Ender Chests in `PlayerSnapshot`!

## What's New in `v5.6.14`
- **FFA Default PvP Kit — Added Unbreakable Diamond Axe ([`FfaKitSanitizer`](src/main/java/io/github/landrcy/finlandia/ffa/FfaKitSanitizer.java))**:
  - Added an **Unbreakable Diamond Axe** to hotbar **Slot 2** (right beside the Diamond Sword for instant shield-breaking, moving Bow to Slot 3 and Diamond Pickaxe to Inventory Slot 10 alongside Arrows).

## What's New in `v5.6.13`
- **Full Behind-the-Bed Defense Clearance Across All Bed Wars Maps ([`CrazyArenaMaps`](src/main/java/io/github/landrcy/finlandia/core/CrazyArenaMaps.java), [`BedWarsArena`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsArena.java), [`BedWarsMapBuilder`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMapBuilder.java))**:
  - Repositioned team spawns back near the Forge (`-3.6` to `-4.0`), flanked Shop/Upgrade villagers near Spawn (`-2.5, ±5.0`), and placed beds cleanly forward (`+4.0` to `+4.5`) with guaranteed solid floor & headroom around every side of the bed across all 5 Crazy Bed Wars maps (plus 1v1 maps Lighthouse, Temple & Sakura) and tightened spawn/forge/villager anti-grief radii (`3.0 / 2.8 / 2.5`) so you can build full multi-layer defenses behind, beside, in front of, and above your bed on every single Bed Wars map!
- **Removed Launch Pads from ALL Bed Wars Maps**:
  - Removed all Slime Launch Pads and launch pad mechanics from Bed Wars (`Orbital Crucible` and every other Bed Wars map now have **0 launch pads** for authentic Bed Wars bridging), while keeping all **18 working Slime Launch Pads** on SkyWars `Shattered Earth`.

## What's New in `v5.6.12`
- **Removed All Admin Panels**: Completely stripped all admin panel screens, `P`-key keybind mixin, client/server networking payloads, and `AdminPanelService` across the entire mod while keeping all 10 minigames (including Bed Wars and The Pit) untouched and playable.

## What's New in `v5.6.11`
- **10 Brand-New Crazy Arena Maps — 5 Epic Themes × 2 Modes ([`CrazyArenaMaps`](src/main/java/io/github/landrcy/finlandia/core/CrazyArenaMaps.java), [`ArenaLaunchPad`](src/main/java/io/github/landrcy/finlandia/core/ArenaLaunchPad.java), [`ArenaLaunchController`](src/main/java/io/github/landrcy/finlandia/core/ArenaLaunchController.java))**:
  - **Shattered Earth (SkyWars 12P)** & **Orbital Crucible (Bed Wars 4-Team)**: Jagged split Earth in space, Floating Molten Core (4 Emerald Gens / 4 OP Chests + Enchant + Anvil), 10 drifting Planet Shards, split slanted stair rings, and **18 real working guided parabolic Slime Launch Pads** with full flight fall-damage protection!
  - **Heaven & Hell (Bed Wars 4T & SkyWars 12P)**: Level split Mid (West Celestial Marble Angel Arch + Wings + Halo vs East Infernal Horned Obsidian Demon Gate), Heaven Cloud & Hell Obsidian bases/spawns + 4 Shrines (classic bridging, 0 launch pads).
  - **The Solar System (Bed Wars 4T & SkyWars 12P)**: Radiant glowing Sun Mid with 4 looping Solar Flare Prominences + All Real Planets (**Mercury, Venus, Earth+Moon, Mars** Diamonds/spawns; **Jupiter** w/ Great Red Spot & Io, **Saturn** w/ walkable Cassini Rings, **Uranus** w/ Tilted Vertical Ice Ring, **Neptune** w/ Great Dark Spot & Triton; plus **Pluto & moons** + 4 Asteroid Belt rocks in SkyWars!).
  - **Verity (Bed Wars 4T & SkyWars 12P)**: Giant gaunt mustard-yellow **Verity Monster** with protruding ribs, hollow black eye sockets, wide toothy grin & 4 clawed fingers grabbing onto the big central Smiley Mid + surrounding Classic, Wink & Verity Smiley Face islands!
  - **IShowSpeed Arena (Bed Wars 4T & SkyWars 12P)**: Striped green Soccer Pitch Mid with twin playable goals + **Colossal 3D IShowSpeed Statue** (Portugal #7 Ronaldo jersey, gold `7`, iced-out diamond chain, diamond studs, huge curly black afro hoisting a giant checkered soccer ball!) + CR7 #7 Shrine, Giant Soccer Ball, Luffy's One Piece Straw Hat, RGB Stream Desk & Mini Speed / Backflip bases!
- **Upgraded 45-Slot Map Selectors ([`BedWarsMapSizeMenu`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMapSizeMenu.java), [`SkyWarsMapSizeMenu`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsMapSizeMenu.java))**:
  - Bed Wars now offers **12 playable maps** (4× 1v1 + 3× Classic 4T + 5× Crazy 4T) and SkyWars offers **13 playable maps** (8× Mini→Mega + 5× Crazy 12P), all selectable from the upgraded 45-slot GUIs or `/bedwars map` / `/skywars map`!

## What's New in `v5.6.10`
- **The Pit — 14 Combat Perks ([`PitPerk`](src/main/java/io/github/landrcy/finlandia/pit/PitPerk.java), [`PitPerksMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitPerksMenu.java), [`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java))**:
  - Upgraded the Perks menu to a clean **45-slot GUI** with a quick Pit Shop shortcut and added **8 new live-working perks** (14 total, equip up to 3): **Bounty Hunter**, **Trickle-Down**, **Endless Quiver**, **First Strike**, **Dirty**, **Fireproof**, **Juggernaut**, and **Overheal**.
- **The Pit — 26-Item Expanded Shop ([`PitShopMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitShopMenu.java), [`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java))**:
  - Upgraded the Shop to a **54-slot GUI** with a quick Perks shortcut and added **14 new items**: **Gladiator's Blade** (Sharpness I Diamond Sword), **Aegis Chestplate** (Protection I Diamond Chestplate), **Gladiator Shield**, **Marksman Bow** (Power I), **Rapid Crossbow** (Quick Charge II), **Ravine Stick** (Knockback II), **1-Use Mace**, **Ender Pearls**, **Pit Fireballs** (arena-safe blasts), plus **Swiftness, Leaping, Magma, Mending Splash & Berserk Brews**!
- **The Pit — `/pit spawn` 10-Second Stand-Still Warp Keeping All Gear ([`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java))**:
  - Running `/pit spawn` down in the Pit begins a **10-second stand-still warp** with portal particles and countdown; moving or getting hit cancels it immediately, while standing still unhit teleports you safely back up to the Sky-Dome **keeping all of your purchased gear, armor, potions, and inventory**!
- **Redesigned Vanilla-Authentic Rainbow `Master Tool` Sprite (`assets/finlandia/textures/item/master_tool.png`)**:
  - Redrew the 16×16 **Master Tool** texture directly against vanilla Minecraft Jappa `iron_pickaxe`, `iron_axe`, and `iron_shovel` references — exact diagonal oak handle, clean 1px dark hue-shifted Jappa borders, crisp bevel highlights, axe blade + shovel crown + pickaxe point silhouette that blends natively into the Minecraft hotbar!

## What's New in `v5.6.9`
- **Reverted Custom Animated Tooltips**: Removed the custom animated cube/octagon/particle tooltip override so Minecraft uses crisp vanilla tooltips everywhere (while keeping the crisp **4×4 Bed Wars shop cost icons**).
- **Maniac Miner & Haste Pool — Block-Breaking Speed Only ([`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java))**:
  - Switched both **Maniac Miner** and **Haste Pool** from vanilla `MobEffects.HASTE` to `Attributes.BLOCK_BREAK_SPEED` (`1.2× / 1.4× / 1.6×` mining speed) so they **only speed up breaking blocks** and never shorten weapon attack cooldowns!
- **Axes Deal 3 Less Damage ([`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java))**:
  - Reduced axe melee `ATTACK_DAMAGE` by `3.0` (Wooden Axe `7 → 4`, Stone/Iron/Diamond Axe `9 → 6`, Netherite Axe `10 → 7`) across Bed Wars, Pillars of Fortune, and Lucky Blocks.
- **All 34 Custom Items in Pillars of Fortune at 3× Weight ([`PillarsLootPool`](src/main/java/io/github/landrcy/finlandia/pillars/PillarsLootPool.java), [`PillarsOfFortuneGame`](src/main/java/io/github/landrcy/finlandia/pillars/PillarsOfFortuneGame.java))**:
  - Added EVERY custom Bed Wars & TNT Fall item (Lunge Spear, Fire Stick, Knockback Sticks I & II, 1-Use Mace, Loyalty Trident, Lightning Arrows, Berserk Potion, Decay Grate, Sonic Boom, Slap Fish, Player Finder, Void Totem, Frozen Fireball, Ride Pearl, Master Tool, Pop-Up Tower, Bedbug, Dream Defender, Skeleton Turret, Sponge, TNT Sword, Explosive Mace, TNT Bow, Auto-Lit/Throwable/Cluster/Launch/Nuke/Black-Hole TNT, Landmine, Airstrike, Fireball, and Bridge Egg) into Pillars of Fortune at **3× weight** with full live functionality!

## What's New in `v5.6.8`
- **Rainbow `Master Tool` (Bed Wars — Both `Tools` & `★ Special` Shops, `5 Emeralds`)**:
  - Bespoke 16×16 pixel-art rainbow multi-tool fusing a pickaxe, axe, shovel, and shears into one unbreakable **Iron-level** tool (`DataComponents.TOOL` with native Iron Pickaxe / Iron Axe / Iron Shovel / Shears mining speeds & drops) with a rainbow gradient name and dynamic prismatic animated tooltip!
  - Permanent across respawns (**never downgrades or vanishes on death**, drop-protected in `ProtectedDropMixin`, and preserved across pickaxe upgrades).
- **Void Totem Heart Container Penalty (`-1 ♥` Max HP Per Save for That Life)**:
  - Each time a **Void Totem** rescues you from the Void, you lose **1 heart container (`-2.0` Max HP)** for the rest of that life (stacking on repeated saves in the same life, resetting cleanly back to full 10 hearts on death/respawn).
- **Cleaner, More Vague Item Descriptions & Big-Title / Small-Subtitle Activation Popups**:
  - Replaced stat-heavy item & upgrade descriptions across Bed Wars and TNT Fall with short, evocative descriptions (e.g., **Void Totem**: *"Saves you from the Void once, then vanishes."*).
  - Unified item activations around crisp big bold titles + short smaller subtitles without stat clutter — e.g. **`VOID TOTEM`** / *`Saved you!`*, **`MAGIC MILK`** / *`Hidden from traps!`*, **`DREAM DEFENDER`** / *`Summoned!`*, **`SKELETON TURRET`** / *`Deployed!`*, **`SONIC BOOM`** / *`Unleashed!`*, **`TRAP TRIGGERED`**, **`EXPLOSIVE MACE`**, **`BLACK-HOLE TNT`**, **`AIRSTRIKE`**, and **`MEGA NUKE`**!

## What's New in `v5.6.7`
- **Custom Animated Cube & Octagon Tooltips + Item-Themed Minecraft Particles ([`CustomTooltipRenderer`](src/client/java/io/github/landrcy/finlandia/client/CustomTooltipRenderer.java), [`TooltipRenderUtilMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/TooltipRenderUtilMixin.java), [`GuiGraphicsExtractorTooltipMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GuiGraphicsExtractorTooltipMixin.java))**:
  - **Moving 3D Cubes & Pulsing Octagons**: Every item tooltip now renders a deep themed dark gradient with smoothly drifting 3D-shaded beveled Minecraft cubes and glowing chamfered geometric octagons scissored cleanly behind the text, framed by a gradient border and pulsing corner gems!
  - **Real Minecraft Particles Around Tooltips**: Automatically matches the hovered item (both vanilla & custom Finlandia items!) and animates real vanilla MC 26.3 particle sprites around the tooltip border — **Fireball / TNT / Blaze** → rising flames & lava embers; **Frozen Fireball** → dual icy soul flames, orange flames & cyan frost glitters; **Ender Pearl / Ride Pearl / Black-Hole / Void Totem** → swirling purple/magenta ender portal particles; **Sonic Boom / Sculk** → rising sculk souls & sonic charge motes; **Wind Charge** → wind gusts; **Potions** → color-matched potion swirls; **Water / Trident** → rising bubbles; **Golden Apple / Totem** → golden hearts & sparkles; **Diamond / Emerald / Leaves / Weapons** → matching glints, petals, and combat sparks!

## What's New in `v5.6.6`
- **Crisp 4×4 Pixel-Art Bed Wars Shop Cost Icons ([`ShopCostBadgeRenderer`](src/client/java/io/github/landrcy/finlandia/client/ShopCostBadgeRenderer.java))**:
  - Replaced oversized 8×8 downscaled vanilla currency textures with bespoke hand-crafted **4×4 pixel-art bitmaps** for **Iron Ingot**, **Gold Ingot**, **Diamond**, **Emerald**, **Fireball**, and **Ender Pearl**, unified inside a single crisp 1px black silhouette outline right beside the 3×5 cost numbers — leaving the vast majority of every Bed Wars shop & upgrade icon cleanly visible and fitting even 3-digit prices (`120` Iron) pixel-perfectly inside the slot frame!

## What's New in `v5.6.5`
- **TNT Fall Maximum Falling Chaos & 97%+ Support Reduction ([`TntFallArenaBuilder`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallArenaBuilder.java), [`TntFallFallingBlockMixin`](src/main/java/io/github/landrcy/finlandia/mixin/TntFallFallingBlockMixin.java), [`TntFallGame`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallGame.java))**:
  - **97%+ Fewer Support Blocks**: Removed the solid Tinted Glass underlayer from every deck — over **97% of every starter & Mid deck** now hangs as **pure unsupported floating gravity blocks** (`UPDATE_SKIP_ON_PLACE`) directly over open void air, visibly dripping sand dust underneath! Only single 1×1 fragile pins sit beneath chests and each starter drop-cage center (auto-shattered instantly if their sand is ever cleared, with zero leftover glass platforms!).
  - **Organic Chain-Reaction Landslides & Deck Smash-Throughs**: Explosions, mining, melee blasts, and tremors trigger real percolating `FallingBlockEntity` avalanches (`38% → 44% → 52%` + overhang bonus!) that tear jagged chunks off floating islands — and falling debris plunging from upper decks **smashes straight through lower decks** (`55% → 70% → 85%`)! Placing Leaf Bridges & Landmines stays 100% safe without self-wiping your island.
  - **Boosted Explosive Shockwaves, Black-Hole Island Ripping & Relentless Collapse**: Wider outer seismic shockwave rings + `1.5×` more flung `FallingBlockEntity` chunks (`MAX_ACTIVE_FALLING_BLOCKS = 420`), Black-Hole TNT physically tears floating sand chunks into its vortex, **Early Rim Tremors** begin at `10s`, Collapse Phase 1 (`35s`) & Phase 2 (`90s`) drop floating columns **~3× faster**, and sprinting across floating sand during Collapse shakes blocks loose behind your heels!

## What's New in `v5.6.4`
- **4-Frame Animated TNT Bow (`items/tntfall_tnt_bow.json` + `pulling_0/1/2`)**:
  - Idle bow now cleanly shows **NO arrow** when not drawing (`tntfall_tnt_bow.png`), then smoothly animates through vanilla MC 26.3's `using_item` + `use_duration` draw stages (`pulling_0` → `pulling_1` → `pulling_2`) as the limbs flex, string draws back, and the red-and-white TNT arrow ignites with a blazing full-charge fuse spark!
- **Vanilla Base-Model TNT Sword & Explosive Mace (`tntfall_tnt_sword.png`, `tntfall_explosive_mace.png`)**:
  - **TNT Sword**: Modeled directly pixel-for-pixel off vanilla `iron_sword.png` with a crisp perpendicular Red/White `"TNT"` band wrapped around the steel blade and red/white TNT accents on the crossguard & pommel!
  - **Explosive Mace**: Modeled directly pixel-for-pixel off vanilla `mace.png` (preserving the exact vanilla Heavy Core steel head & Breeze Rod shaft) with crisp Red & White TNT core accents inside the front panel, diagonal side vent, collar & pommel!

## What's New in `v5.6.3`
- **9 Brand-New Handcrafted Outer Minigame Islands ([`OuterIslandsBuilder`](src/main/java/io/github/landrcy/finlandia/hub/OuterIslandsBuilder.java), [`HubBuilder`](src/main/java/io/github/landrcy/finlandia/hub/HubBuilder.java))**:
  - Replaced all 9 minigame outer islands around the Alpine Sakura Sky Hub (`d = 88`, lossless 90° cardinal orientation facing the Hub, Survival Overworld preserved at slot 10; existing `v5.5.7–v5.6.2` worlds auto-upgrade cleanly!):
    1. **Dungeon of the Arbalist** (`18° NNE`) — Medieval Archery Keep, solid-roofed shooting pavilion, 3-lane Hay & Target bullseye range, flanking watchtowers & giant mounted Crossbow!
    2. **Bed Wars** (`54° ENE`) — Red vs Blue dual fortresses, broken war-bridge, Diamond & Emerald forge pillars, giant Red Bed & crossed Diamond Swords!
    3. **SkyWars** (`90° East`) — Quartz & Deepslate-Tile Mid Loot Shrine, 4 floating satellite loot crags linked by solid arched sky-bridges, and glowing Winged Sky-Chest!
    4. **Pillars of Fortune** (`126° ESE`) — Rolling grassy hills & 7 grounded 3×3 Bedrock pillars topped with Voxel Players & random chaos drops (TNT, Cake, Jack-o'-Lanterns, Anvils, makeshift bridges)!
    5. **Makers Wars II** (`162° SSE`) — Custom Kit Workshop & giant 3D Crafting Table, Blue Engineer Redstone TNT Cannon bunker (explosion-safe!), and Orange Builder Fort with Tamer Creeper!
    6. **FFA** (`198° SSW`) — Twin Marble Elytra Drop Towers, recessed miniature 16×16 chunk battlefield diorama, and giant Wings + Diamond Sword sky icon!
    7. **The Pit** (`234° WSW`) — Sunlit Roman Sandstone Colosseum with sunken Gladiator Pit, 3-tier seating, banners, burning braziers & floating Golden Sky-Dome Ring!
    8. **Advancement Hunters** (`270° West`) — Grand Explorer Prismarine Library with curved Bookshelf alcoves, vaulted ribs, Lectern study balconies & floating Golden Trophy + Compass!
    9. **Manhunt** (`306° WNW`) — Tri-dimensional island (Overworld meadow + speedrun bench & ruined Nether portal, fiery Nether Fortress with eternal Soul Fire, End Obsidian Dragon Pillar) framing the central Stronghold 5×5 End Portal & giant Tracking Compass!
  - Every outer island includes a grounded 5×5 Return Slime Launch Pad, open 7-block flat arrival walkway, grounded 3×3 Villager NPC podium, and open walk-in 9×9 Ornate Portal Arch!

## What's New in `v5.6.2`
- **Complete Jappa-Style 16×16 Pixel-Art Sprite Overhaul for ALL 10 TNT Fall Items (`assets/finlandia/textures/item/tntfall_*.png`)**:
  - **TNT Sword**: Redrawn on vanilla's 5-pixel beveled diagonal broadsword silhouette with a gleaming forged steel tip, hue-shifted coral-crimson TNT blade, crisp perpendicular white `"TNT"` paper wrap, armored iron/gold blast guard with glowing ember core, oak grip & brass pommel!
  - **Explosive Mace**: Rebuilt on vanilla `mace.png`'s iconic **45° tilted Heavy Core warhead** (`minecraft:item/handheld_mace` parent!) housing an embedded crimson + white TNT core, molten flank blast vent, blazing apex fuse spark, and sleek forged steel shaft with gold collar!
  - **All 8 Custom Explosive Items Upgraded**: 3D cylindrical 3-stick **Throwable TNT**, 5-stick brass-strapped **Cluster TNT**, emerald slime-pad + swirling wind-charge **Launch TNT**, vanilla curved-stave **TNT Bow** (`minecraft:item/bow` parent!) with nocked dynamite arrow, Fat-Man steel warhead **Mega Nuke TNT**, Gargantua accretion-disk **Black-Hole TNT**, 3D beveled steel **TNT Landmine**, and tilted red signal flare + smoke plume **Airstrike Beacon**!

## What's New in `v5.6.1`
- **TNT Fall Explosive Melee Weapons (custom 16×16 handheld pixel-art sprites!) ([`TntFallItems`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallItems.java), [`TntFallGame`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallGame.java), [`TntFallLootTable`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallLootTable.java))**:
  - **TNT Sword** (Unbreakable Iron Sword — Starter, Mid & Refill chests): Every melee hit triggers a snappy explosion right on the enemy (`1.5s` cooldown) that shatters island supports beneath their feet with **zero self-damage & zero self-knockback**!
  - **☄ Explosive Mace** (Unbreakable Mace — Mid, Refill & rare Starter chests): Melee smashes trigger a **height-scaled seismic explosion** (from `2.8`-block up to a massive `6.0`-block blast & `7.8`-block avalanche shatter on high drops, resetting your fall distance with a rebound bounce!), PLUS **Right-Click Ground Slam** when falling (`>= 2.5m`) to trigger a seismic crater right where you dive — with **zero self-damage**!
  - Both weapons are also available in 1 click from the **TNT Fall** tab of the `P` Secret Admin Panel!

## What's New in `v5.6.0`
- **Brand-New 10th Minigame — *TNT Fall* (`finlandia:tnt_fall`, center slot in `★ Game Selector` & `/play tntfall`) ([`TntFallGame`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallGame.java), [`TntFallArenaBuilder`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallArenaBuilder.java), [`TntFallItems`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallItems.java), [`TntFallLootTable`](src/main/java/io/github/landrcy/finlandia/tntfall/TntFallLootTable.java), [`TntFallArrowMixin`](src/main/java/io/github/landrcy/finlandia/mixin/TntFallArrowMixin.java))**:
  - **3 Multi-Layered Gravity-Block Maps**: **Desert Dunes (Small · 4P)**, **Volcanic Ash (Classic · 8P)**, and **Rainbow Powder (Mega · 12P)** — every starter island has **2–3 stacked gravity decks** (`SAND`, `RED_SAND`, `GRAVEL`, `CONCRETE_POWDER`) and a colossal **3-deck Mid Crater** resting on hidden fragile `TINTED_GLASS` supports so blasts shatter supports and trigger real cascading avalanches + flung gravity debris!
  - **Decaying Leaf-Only Bridges (`8–10s`)**: Leaves are strictly the ONLY bridging block; every placed leaf decays in `8–10` seconds with progressive block-crack warnings and leaf particles! Players spawn with `64× Leaves`, `2× Auto-Lit TNT`, unbreakable Wood Pickaxe & Leather Chestplate.
  - **Auto-Lit TNT (`2.0s` snappy fuse) + ALL 8 Custom Explosive Items (with custom pixel-art sprites!)**:
    1. **Throwable TNT** — right-click to chuck live TNT straight across islands (early impact detonation!)
    2. **Cluster TNT** — splits into 5 bouncing mini-TNTs on detonation
    3. **Launch / Bouncy TNT** — 1.2s fuse, max `0.75♥` self-damage & massive jump velocity for TNT-jumping across the void
    4. **TNT Bow** — fires flaming Explosive Arrows that detonate on impact to knock players & collapse decks
    5. **☢ Mega Nuke TNT** — 3.0s warning alarm siren → massive `7.5`-block blast & `9.5`-block avalanche shatter
    6. **✦ Black-Hole TNT** — pulls nearby players (`11b`) & falling blocks inward, then implodes & flings everyone sky-high
    7. **TNT Landmine** — arms in `1.0s`, detonates instantly (`0` fuse) when an enemy steps near
    8. **☄ TNT Rain Airstrike Beacon** — throws a red targeting flare & rains 10 lit TNTs from the sky!
  - **Explosive PvP Pacing**: `50%` reduced self-TNT damage, **`60s` Chest Refill** (restocking Nukes, Black-Holes & Airstrikes), and **Escalating Island Collapse Timer** (Phase 1 at `35s`, Hyper-Collapse at `90s`).
- **11th Tab in the `P` Secret Admin Panel ([`AdminPanelService`](src/main/java/io/github/landrcy/finlandia/admin/AdminPanelService.java), [`AdminPanelScreen`](src/client/java/io/github/landrcy/finlandia/client/AdminPanelScreen.java))**: Dedicated **TNT Fall** controls (Join, Force Start, Reset, Cycle 3 Maps, Refill Chests, Trigger Collapse Wave, Give All 8 Custom TNTs, Give Leaves, Toggle TNT Rain Chaos, Give TNT Bow).

## What's New in `v5.5.7`
- **Brand-New Organic Alpine Sakura Sky-Hub Center Island ([`AlpineSakuraHubCenter`](src/main/java/io/github/landrcy/finlandia/hub/AlpineSakuraHubCenter.java), [`HubBuilder`](src/main/java/io/github/landrcy/finlandia/hub/HubBuilder.java))**:
  - Replaced the center hub island with a lush **`78×78` (`r = 37`) Organic Alpine Sakura Mountain Island** featuring multi-octave rolling hills, craggy stalactite cliff underside with Amethyst veins, Spawn Compass Plaza (`(0, cy, +4)`) with live Emerald Beacon underneath, West Guild Gazebo, East Champions Victory Podiums (`1st` Gold / `2nd` Iron / `3rd` Copper), Mossy Enchanting Shrine, 4 Amethyst Spires, fallen `PINK_PETALS` carpets, warm lantern posts, and winding cobblestone footpaths.
  - **Colossal Balanced Twisting Pure-Pink Sakura World-Tree** on the Northern Ridge with helical fluted 6-sided bark trunk, 7 gnarled buttress roots, 3 asymmetric leader trunks, 16 sweeping boughs, 32 drooping secondary forks, hanging glowing End-Rod blossom tendrils, and golden chain lanterns.
  - **Preserves ALL 10 Existing Outer Minigame/Realm Islands & 20 Grounded Slime Launch Pads**: Outer realms smoothly positioned on a half-step decagon at `d = 88` (keeping North Sakura Tree and South Overlook Elytra Launch Pad 100% unobstructed) with flush rim Slime Launch Pads and parabolic launch arcs.
- **Working South Overlook Vertical Elytra Sky-Launch Pad ([`FinlandiaArcadeManager`](src/main/java/io/github/landrcy/finlandia/hub/FinlandiaArcadeManager.java), [`HubItems`](src/main/java/io/github/landrcy/finlandia/hub/HubItems.java))**:
  - Stepping onto the open-sky `5×5` South Overlook Slime Launch Pad at `(0, eyPad, +21)` automatically equips an unbreakable Hub-only **✦ Sky Hub Elytra** + infinite-refill **✦ Sky Boost Rockets**, smoothly rockets you `+50` blocks straight above the Sakura canopy, pops open Elytra glide at the apex, and automatically strips the Hub Elytra & Rockets whenever entering any minigame or Survival Overworld!

## What's New in `v5.5.6`
- **Bed Wars Shop Price Badges Now Show Item Icons + Numbers ([`ShopCostBadgeRenderer`](src/client/java/io/github/landrcy/finlandia/client/ShopCostBadgeRenderer.java), [`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`BedWarsShopMenu`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopMenu.java))**:
  - Every Bed Wars shop & upgrade slot now renders a crisp black-outlined miniature **currency icon** (Iron Ingot, Gold Ingot, Diamond, or Emerald) right next to its price number!
  - Dual-cost items render **both rows** with their real item icons + numbers (e.g. **Frozen Fireball** shows `[Diamond icon] 2` + `[Fireball icon] 1`; **Ride Pearl** shows `[Diamond icon] 1` + `[Ender Pearl icon] 1`)!
- **Skeleton Turret Rebalance**: Lowered Skeleton Turret cost from `12 Gold` → **`5 Gold`**!

## What's New in `v5.5.5`
- **Bed Wars *Ride Pearl* (`1 Ender Pearl + 1 Diamond`, `★ Special`, custom winged-saddle cyan pearl sprite) ([`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java))**:
  - **Ride Your Ender Pearl Mid-Air**: Right-click to throw and immediately mount onto your flying Ender Pearl with trailing portal + end-rod particles; press Shift anytime to bail out early, or stay mounted until impact!
  - **Zero Ender Pearl Damage**: Cleanly dismounts and lands safely outside walls/ceilings with **ZERO Ender Pearl damage** and zero Endermite spawns!
  - **Dual-Cost Shop Entry (`1 Ender Pearl + 1 Diamond`)**: Requires 1 regular Ender Pearl + 1 Diamond (never lets you spend a Ride Pearl as the regular Ender Pearl ingredient).

## What's New in `v5.5.4`
- **8 Brand-New Bed Wars Shop Items (5 Classic Utility + 3 Custom `★ Special`) ([`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`PopUpTowerBuilder`](src/main/java/io/github/landrcy/finlandia/bedwars/PopUpTowerBuilder.java), [`BedWarsMobTracker`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMobTracker.java), [`FrozenIceTracker`](src/main/java/io/github/landrcy/finlandia/bedwars/FrozenIceTracker.java), [`BedWarsMagicMilkMixin`](src/main/java/io/github/landrcy/finlandia/mixin/BedWarsMagicMilkMixin.java))**:
  - **Compact Pop-Up Tower (`24 Iron`, Utility)**: Progressively erects a team-colored wool sniper tower with an open doorway, interior climbing ladder, `5×5` deck & crenellated battlements (respects arena protections; fully breakable & auto-reset).
  - **Dream Defender (`120 Iron`, Utility)** & **Bedbug (`40 Iron`, Utility)**: Team-loyal Iron Golem (**auto-dies at `120s`**) and throwable Silverfish snowball (**auto-dies at `15s`**, never burrows into stone) that hunt enemies only and ignore teammates.
  - **Magic Milk (`4 Gold`, Utility)**: Drink for **`30s` of Enemy Trap Immunity** without wiping Speed/Jump/Invis potions or leaving an empty bucket.
  - **Sponge ×4 (`3 Gold`, Utility)**: Instantly dries enemy water defenses within 4 blocks with a steam burst and vanishes cleanly.
  - **Void Totem (`2 Emeralds`, `★ Special`, custom purple Ender-Totem sprite)**: Keep anywhere in your inventory — when knocked into the void, consumes 1 Void Totem, teleports you straight back to your base spawn with **Blindness for `1s`**, and sets your HP to **3 Hearts (`6.0` HP)**!
  - **Frozen Fireball (`1 Fireball + 2 Diamonds`, `★ Special`, dual-cost + custom icy Fire Charge sprite)**: Flies straight like a Fireball, turns blast blocks into fragile **insta-mine Ice** instead of destroying them, **cracks with block-breaking animation when walked on** before shattering cleanly with zero water, and inflicts **Slowness II for `3s`**!
  - **Skeleton Turret (`12 Gold`, `★ Special`)**: Deploys a **stationary Iron-Helmet Skeleton** locked onto the exact block you placed it, shooting enemies only at **`2×` slower cadence (`4.0s` per shot)** and auto-dying after **`40s`**!

## What's New in `v5.5.3`
- **Bed Wars *Bridge Eggs* (`1 Emerald`, Utility & Quick Buy) + Brand-New Every-Tick Gap-Free Bridge Egg Engine ([`BridgeEggTracker`](src/main/java/io/github/landrcy/finlandia/core/BridgeEggTracker.java), [`BedWarsShopCatalog`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java), [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java), [`PillarsOfFortuneGame`](src/main/java/io/github/landrcy/finlandia/pillars/PillarsOfFortuneGame.java))**:
  - **Added Bridge Eggs to Bed Wars for `1 Emerald`**: Available in both the **Utility** tab and **Quick Buy** — throws a team-colored 2-wide wool bridge across the void (every block marked player-placed so it's breakable, Fireball/TNT-destructible, and auto-cleared on reset, while respecting spawn/generator/villager/border protections).
  - **Fixed Bridge Eggs to Place Blocks on EVERY Single Tick (Zero Gaps!)**: Replaced the old single-sample, tick-skipping loop with [`BridgeEggTracker`](src/main/java/io/github/landrcy/finlandia/core/BridgeEggTracker.java) hooked directly into `ThrownEgg.tick()` with `0.30`-block sub-step interpolation across `[startPos, endPos]` from **tick 1 through impact**, every-tick placement sound & cloud particles, thrower-hitbox suffocation guard, and automatic 1-tick deferral on steep downward throws so the egg never collides with its own wool — upgrading **both Bed Wars and Pillars of Fortune**!

## What's New in `v5.5.2`
- **5 Brand-New Custom SkyWars Maps (8 Total Maps Across 5 Scales: Mini 4P → Mega 16P!) ([`SkyWarsMapSize`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsMapSize.java), [`SkyWarsExpandedMaps`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsExpandedMaps.java), [`SkyWarsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsArenaBuilder.java), [`SkyWarsMapSizeMenu`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsMapSizeMenu.java))**:
  - **Mini · 4P — *Clockwork Observatory*** (`clockwork`, `d = 41`, `20` chests: 12 starter + 8 mid): `34×34` Brass & Copper Astrolabe Mid with inlaid compass dial, sunken Enchanting Pit, elevated cross-catwalks & open overhead Armillary Rings!
  - **Small · 8P — *Sunken Aqueduct*** (`aqueduct`, `d = 52`, `36` chests: 24 starter + 12 mid): `46×46` flooded Roman Cistern Plaza with sunken water channels, 8-pillar Triumphal Rotunda, 4 elevated aqueduct viaducts & 4 Semi-Mid bridgehead ruins!
  - **Medium · 8P — *Shattered Citadel*** (`citadel`, `d = 64`, `36` chests: 24 starter + 12 mid): `58×58` 3-Level Fractured Fortress with Underground Vault Crypt, Ruined Cathedral Keep, Belfry Overlook, 4 outer bastions (low drawbridges + high sky-arches) & 4 diagonal outposts!
  - **Large · 12P — *Jade Pagoda Gorge*** (`jade`, `d = 76`, `50` chests: 36 starter + 14 mid): `68×68` Twin Gorge split by a turquoise Koi River & void waterfalls, Underground Jade Cavern, twin crimson bridges, 3-tier open-air Jade Pagoda & 4 Lantern Shrines!
  - **Mega · 16P — *Aetherium Colossus*** (`mega`, `d = 94`, `76` chests: 48 starter + 28 mid): `84×84` colossal 16-player multi-deck Sky-Shipyard with Octagonal Sky-Dock Ring, 4 Sky-Ramps to the Sanctuary Crown, 4 Obelisk Pylons with Amethyst Energy Beams, chain-suspended Reactor Undercroft, Hovering Crystal Spire & 8 Ring Sanctums!
  - **All 3 Original Maps Kept & Dynamic Per-Map Scaling**: *Cherry Shrine* (`Small 8P`), *Frostspire* (`Medium 8P`, default), and *Magma Forge* (`Large 8P`) all stay playable alongside the 5 new maps — with an upgraded **36-slot 8-Map Selector GUI** (lobby slot `2`), `/sw map <name>` tab-completion, `P`-key Admin Panel **Cycle All 8 Maps** + quick-pick buttons, dynamic `4P / 8P / 12P / 16P` lobby caps & spawn spacing, and clean dynamic chunk-wipe resets when switching between Mega 16P and smaller scales!

## What's New in `v5.5.1`
- **Secret `P`-Key Admin Panel Now Open to ALL Players (Strictly via `P` Key!)**:
  - Updated [`AdminPanelService`](src/main/java/io/github/landrcy/finlandia/admin/AdminPanelService.java), [`AdminPanelKeybindMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/AdminPanelKeybindMixin.java), and [`AdminPanelScreen`](src/client/java/io/github/landrcy/finlandia/client/AdminPanelScreen.java) so **every player** (OP and non-OP alike) on a Finlandia server or world can open and use all 10 tabs (Global/Hub + all 9 minigames) by pressing **`P`**.
  - Removed the `/fadmin` command shortcut so the panel stays hidden and **requires pressing `P`** to open (with clean toggle-close debounce so pressing `P` again closes smoothly without bouncing back open; stays 100% vanilla on non-Finlandia servers).

## What's New in `v5.5.0`
- **Brand-New Minigame #8 — *Advancement Hunters* (100% Native Random-Seed World Race!) ([`AdvancementHuntersGame`](src/main/java/io/github/landrcy/finlandia/advancementhunt/AdvancementHuntersGame.java), [`AdvancementPool`](src/main/java/io/github/landrcy/finlandia/advancementhunt/AdvancementPool.java), [`AdvancementConfigMenu`](src/main/java/io/github/landrcy/finlandia/advancementhunt/AdvancementConfigMenu.java), [`AdvancementSnapshotStore`](src/main/java/io/github/landrcy/finlandia/advancementhunt/AdvancementSnapshotStore.java))**:
  - **Fresh Random-Seed Overworld + Nether + End Every Match**: Powered by [`DynamicRandomWorldManager`](src/main/java/io/github/landrcy/finlandia/core/DynamicRandomWorldManager.java) in isolated `finlandia:adv_overworld`, `finlandia:adv_nether`, and `finlandia:adv_end` dimensions with guaranteed dry-land spawns and isolated Nether/End portal routing (NEVER touches Survival!).
  - **Live Random Target & First-to-N Race**: Rolls a random vanilla MC 26.3 advancement (`121` obtainable targets across all 5 tabs); the first player to complete it scores `+1` point and rolls the next target immediately — first to `pointsToWin` wins!
  - **Fully Customizable Advancement Pool (`/ah config` GUI or `/ah` commands)**: Filter by **Dimension** (`Overworld Only`, `Overworld + Nether`, `All Dimensions`), **Difficulty** (`Easy`, `Normal`, `Hard`, `Challenges Only`, `Everything`), **Category Tab** (`All`, `Story`, `Adventure`, `Husbandry`, `Nether`, `End`), **Points to Win** (`1 / 3 / 5 / 7 / 10`), **PvP** (`ON/OFF`), **Keep Inventory** (`ON/OFF`), **Custom Seed**, and majority **Skip/Reroll Vote** (`/ah skip`).
  - **Safe Survival Advancement Preservation**: Snapshots every player's original Survival advancements on match start and restores them cleanly on match end/leave, with native dimension aliasing ([`ChangeDimensionTriggerMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ChangeDimensionTriggerMixin.java), [`LocationPredicateMixin`](src/main/java/io/github/landrcy/finlandia/mixin/LocationPredicateMixin.java)) so dimension-scoped vanilla advancements (`We Need to Go Deeper`, `The End?`, `Feels Like Home`, etc.) work out of the box!
- **Brand-New Minigame #9 — *Manhunt* (100% Native Classic Speedrunner vs. Hunters!) ([`ManhuntGame`](src/main/java/io/github/landrcy/finlandia/manhunt/ManhuntGame.java), [`ManhuntCompass`](src/main/java/io/github/landrcy/finlandia/manhunt/ManhuntCompass.java), [`ManhuntConfigMenu`](src/main/java/io/github/landrcy/finlandia/manhunt/ManhuntConfigMenu.java))**:
  - **Fresh Random-Seed Overworld + Nether + End With Native Ender Dragon Fight**: Recreates isolated `finlandia:manhunt_overworld`, `finlandia:manhunt_nether`, and `finlandia:manhunt_end` on a brand-new random (or custom) seed every match with isolated Nether/End portals and a genuine `EnderDragonFight`!
  - **Customizable Runner Head Start (`0s–300s`, Default `30s`, `/mh headstart <sec>`)**: Hunters wait safely inside a removable glass Sky-Cage above spawn watching the live countdown while Runners sprint out into the world; set to `0s` for instant chase!
  - **Cross-Dimension Tracking Compass (Overworld, Nether & The End!)**: Uses MC 26.3's native `LodestoneTracker` (`tracked = false`) so the needle tracks the Runner across every dimension and automatically locks onto the Runner's last Nether/End portal when they enter another dimension! **Right-click** refreshes distance/dimension; **Sneak + Right-click** cycles target Runner; never drops on death and always returns on Hunter respawn!
  - **Classic Win Conditions & Role Selection (`/mh config`, `/mh runner`, `/mh hunter`, `/mh auto`)**: **Runners win** by slaying the Ender Dragon in `finlandia:manhunt_end`; **Hunters win** by eliminating all Runners (eliminated Runners become flying invisible Ghosts; Hunters respawn infinitely).
- **10-Island Grand Realms Sky Hub (`20` Launch Pads) + `/menu` (`9` Games) + 10-Tab Secret Admin Panel (`P` Key)**:
  - Auto-upgrades older 8-island hubs into the sleek **10-island decagonal archipelago** (`d = 72`, `20` grounded Slime Launch Pads, `5` half-angle Gothic Spires & waterfalls) featuring bespoke **Advancement Hunters** (Emerald Library Trophy Pavilion + 3D Golden Trophy Sky Icon) and **Manhunt** (Obsidian Nether-End Portal Shrine + 3D Tracking Compass Sky Icon) islands, `/menu` slots `27` & `35`, `/ah` + `/mh` command suites, and two new 10-action tabs in the secret `P`-key Admin Panel!

## What's New in `v5.4.1`
- **Secret Tabbed Admin Panel (`P` Key) for EVERY Game ([`AdminPanelService`](src/main/java/io/github/landrcy/finlandia/admin/AdminPanelService.java), [`AdminPanelScreen`](src/client/java/io/github/landrcy/finlandia/client/AdminPanelScreen.java), [`AdminPanelKeybindMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/AdminPanelKeybindMixin.java))**:
  - **100% Secret & Server-Authoritative**: Strictly restricted to OP players (`COMMANDS_GAMEMASTER` level 2+) and singleplayer world hosts — completely hidden and non-functional for non-OP players (zero chat/help leaks; `P` remains vanilla Social Interactions for non-OPs). Every button action is re-verified server-side over C2S [`AdminPanelActionPayload`](src/main/java/io/github/landrcy/finlandia/network/AdminPanelActionPayload.java).
  - **Auto-Focusing 8-Tab Console (Global + All 7 Games)**: Pressing **`P`** (or hidden OP-only `/fadmin`) immediately opens the sleek dark/gold console focused on the game you're currently playing, with 10 live actions per tab across **Global/Hub** (Full Heal, Flight, Cycle Gamemode, Clear Effects, Warp Hub/Survival, Rebuild Hub, Stop All Games, Day+Clear Sky, Menu Star), **Bed Wars** (Join, Force Start/Stop, +64 Iron/Gold +16 Dia/Em, Max Team Upgrades, Destroy All Beds, Tier III Gens, Cycle Map/Mode, Sonic Boom + KB II Stick), **SkyWars** (Join, Force Start/Reset, Instant Chest Refill, Cherry Shrine/Frostspire/Magma Forge switch, Mid Diamond Kit, Pearls, Wind Charges), **Pillars of Fortune** (Join, Force Start/Reset, Drop 1x/5x Random Items Now, Fireballs + Bridge Eggs, KB II Stick, Totems, Ready, Warp Above Arena), **FFA** (Join, Rotate 16×16 Chunks Now, Sky-Drop, Kit Lobby, Max Unbreakable Netherite OP Kit, Totems/Wind, Trigger Kill Refresh, Reset 10:00 Timer, Clear Void Blocks, Heal+Resist), **The Pit** (Join, +500g/+5,000g, +250 XP, +5 Kill Streak + Bounty, Unlock All 6 Perks, Unbreakable Diamond Kit, Golden Heads, Sky-Dome Warp, Pit Shop), **Dungeon of the Arbalist** (Join, End/Reset Run, +500 Treasure, Clear Mobs, Full Heal+Regen, Crossbow + 64 Spectral Arrows, Totems, Castle Lobby, Normal Difficulty, Speed+Night Vision), and **Makers Wars II** (Join, Reload `mw:load`, Lobby Warp, Clear Mobs, Full Heal, Diamond Kit, Wool/Gapples, Pearls, Flight, Hub).
- **Grand Realms Sky Hub Bug Fixes & Closer 8-Island Layout ([`HubBuilder`](src/main/java/io/github/landrcy/finlandia/hub/HubBuilder.java), [`FinlandiaArcadeManager`](src/main/java/io/github/landrcy/finlandia/hub/FinlandiaArcadeManager.java))**:
  - **Brought All 8 Islands Closer**: Tightened `SATELLITE_DIST` from `92` → **`68`** (`MAIN_RADIUS = 24`, `SATELLITE_RADIUS = 19`, shrinking the open sky gap from `45` → `25` blocks) with snappier `1.3s` parabolic Slime Launch Pad arcs (`LAUNCH_DURATION_TICKS = 26`) and expanded `5×5` force-loaded Hub chunks + `160`-block legacy wipe radius so older `d = 92` islands upgrade with zero floating debris.
  - **Fixed Imported Hub Visual & Structural Bugs**: Eliminated exposed dirt patches with flat walkable plateaus (`hillAmp = 0.0`), rotated the 4 Central Gothic Spires onto alternating half-angles (`22.5°/112.5°/202.5°/292.5°`) so ZERO spires are chopped by diagonal walkways, added 4 real 18-block cliff waterfalls, shortened arrival aprons and positioned rear island buildings cleanly behind portals so ZERO builds get clipped, properly oriented the Survival Windmill's 4 wool sails perpendicular to Hub sightline with hydrated moisture-7 wheat & hollow farmhouse, sealed the Makers Wars Volcano crater in Basalt to eliminate lava spills, and swapped The Pit's sandy cliff rim to non-falling Smooth Sandstone!

## What's New in `v5.4.0`
- **Brand-New Standalone Minigame #7 — *The Pit* (`finlandia:the_pit`, Map: *Gladiator Ring*) ([`PitGame`](src/main/java/io/github/landrcy/finlandia/pit/PitGame.java), [`PitArenaBuilder`](src/main/java/io/github/landrcy/finlandia/pit/PitArenaBuilder.java), [`PitShopMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitShopMenu.java), [`PitPerksMenu`](src/main/java/io/github/landrcy/finlandia/pit/PitPerksMenu.java))**:
  - **Monumental Roman Colosseum & `Y+35` Floating Sky-Dome Sanctuary**: Floating desert mesa (`outerR = 42`) with a `60×60` sandy Gladiator Pit, 4 molten Lava Ravines with sandstone combat bridges, 5-tier arched amphitheater, 4 Iron-Bar portcullis gates, and a 100% PvP-safe Sky-Dome spawn ring with Enchanting Tables, Anvils, and interactive Shop / Perks / Menu NPCs.
  - **Slow-Falling Drop Oculus**: Jump straight through the glowing center Drop Oculus for automatic Slow Falling into the fighting pit (auto-clears on touchdown with fall-damage grace!).
  - **Continuous PvP Progression**: Earn Gold (`+25g`) & XP Levels on every kill, build Kill Streaks (`5/10/15/25+`) for escalating Gold Bounties (`50g/100g/250g/500g`), eat instant-use **Golden Heads** (Regen II + Absorption II + Speed I), buy Unbreakable Diamond gear, Golden Apples, temporary 60s Obsidian, Wind Charges & Fishing Rods via **`/pit shop`**, and unlock/toggle up to 3 of **6 Combat Perks** via **`/pit perks`** (`Golden Heads`, `Safety First`, `Vampire`, `Speedster`, `Strength-Chaining`, `Gladiator`).
  - **Auto-Upgrading 8-Island Grand Sky Hub + `/menu` Slot `33`**: Adds The Pit's own Gladiator Colosseum island (8 realms, **16 grounded Slime Launch Pads**, 3D Colosseum & Crossed Gold Swords Sky Icon) and `/pit` (`/play pit`, `/play thepit`, `/play gladiator`).
- ***FFA* Overhaul — Pure Open Void, 50-Block Wither Zone, Unbreakable Gear, Infinite Stacks & Kill-Only Totem Refresh ([`FfaGame`](src/main/java/io/github/landrcy/finlandia/ffa/FfaGame.java), [`FfaArenaSlice`](src/main/java/io/github/landrcy/finlandia/ffa/FfaArenaSlice.java), [`FfaKitSanitizer`](src/main/java/io/github/landrcy/finlandia/ffa/FfaKitSanitizer.java))**:
  - **Pure Open Void Immediately Outside the `16×16` Chunks (NO Walls!)**: Removed all invisible `NothingBlock` walls around FFA — walk, Wind-Charge, or bridge freely out over the open void edge!
  - **50-Block Void Buffer + `"Please return to the arena!"` 2-Second Wither Zone**: Going more than **`50` blocks** past the `16×16` chunk cutout into the void warns **`⚠ Please return to the arena!`** and continuously applies **Wither (`2s` = 40 ticks)** until you return inside!
  - **All Gear Automatically Unbreakable**: Every armor piece, sword, bow, crossbow, trident, mace, shield, elytra, and tool in FFA kits is automatically stamped `UNBREAKABLE`.
  - **Infinite Stacks on Consumables / Throwables / Blocks / Ammo + Kill-Only Totem Refresh**: Wind Charges, Ender Pearls, Arrows, Golden Apples, Food, Cobwebs, Blocks, Potions, Fireworks, and Buckets automatically refill infinitely while fighting — while **Totems of Undying** NEVER auto-refill and refresh **exclusively when you get a kill**!
- **3 Brand-New `1v1` / 2-Team Bed Wars Maps (7 Total Maps!) ([`BedWarsProceduralMaps`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsProceduralMaps.java) & [`BedWarsMapSizeMenu`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMapSizeMenu.java))**:
  - Added **Lighthouse** (striped 26b Lighthouse Mid, Prismarine Diamond Reefs, Harbor Dock bases), **Temple** (overgrown sandstone Ziggurat Pyramid Mid, Golden Sun Brazier, Obelisk Diamond Reefs, Jungle Temple bases), and **Sakura** (fast-rush Japanese Zen Garden with Ancient Cherry Tree, Sunken Koi Stream, Torii Gates & Pagoda Teahouse bases) alongside Ruins, Dreamgrove, Eastwood, and Aquarium in the upgraded 36-slot Map Selector GUI and `/bw map <name>`.
- **3 Brand-New Custom SkyWars Size Maps ([`SkyWarsMapSize`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsMapSize.java), [`SkyWarsArenaBuilder`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsArenaBuilder.java), [`SkyWarsMapSizeMenu`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsMapSizeMenu.java))**:
  - **Small — *Cherry Shrine*** (`24b` fast-rush octagon, Pagoda Mid, Koi Moat & 4 Torii Gates), **Medium — *Frostspire*** (`35b` default Glacier Citadel, 4 Blue-Ice Spires & Snow Pine crags), and **Large — *Magma Forge*** (`46b` volcanic Foundry Dome, lava falls & 4 sub-islands) — each with 24 starter chests + 8 Mid chests = 32 chests, selectable via the lobby Map Selector GUI (slot `2`) or `/sw size <small|medium|large>`!

## What's New in `v5.3.2`
- **Brand-New Monumental *Grand Realms Sky Hub* ([`HubBuilder`](src/main/java/io/github/landrcy/finlandia/hub/HubBuilder.java) & [`FinlandiaArcadeManager`](src/main/java/io/github/landrcy/finlandia/hub/FinlandiaArcadeManager.java))**:
  - **14 Working Grounded Slime Launch Pads (7 Outbound Hub → Realm + 7 Return Realm → Hub!)**: Step onto any `5×5` glowing Sea Lantern & Slime Block launch pad to launch smoothly along a server-guided parabolic sky arc (`1.7s` flight, **zero fall damage**, zero rubberbanding, glowing realm-colored particle ribbon, clean arrival apron!) straight to any satellite realm — or launch right back to the Central Sky Hub!
  - **Organic Multi-Lobe Floating Archipelago + 7 Bespoke Realms**: Central Celestial Gothic Citadel Hub (4 buttressed oxidized-copper spires, 7 organic Cherry & Ancient Oak trees, flush Emerald Beacon medallion, cascading waterfalls, colossal **3D Royal Emerald & Gold Crown**) surrounded by 7 sculpted themed islands — **Dungeon of the Arbalist** (Blackstone Boss Citadel, Spiked Gatehouse, Ribbed Dome, Dungeon Cubes & **3D Crossbow**), **Bed Wars** (Red & Blue Castle Keeps, Giant Beds, Haste/Speed Pools & **3D Bed**), **SkyWars** (5-Island Vertical Cluster with 4 Orbiting Starter Islets & **3D Crossed Diamond Sword & Golden Spear**), **Pillars of Fortune** (Void Rift, 8 Staggered 14–26b Bedrock/Amethyst Monoliths, Aerial Bridges & **3D Golden Lucky Block**), **Makers Wars II** (2-Tiered Roman Colosseum, Erupting Volcano & **3D Molten War Hammer**), **FFA** (Twin Quartz/Gold Elytra Spires, Enchanting Forge, Floating Chunk Diorama & **3D Elytra Wings + Sword**), and **Survival Overworld** (20b Snow Peak, Medieval Windmill with 4 Wool Sails, Golden Wheat, Timber Farmhouse & **3D Grass Block + Diamond Pickaxe**)!
  - **Cooler Multi-Layered Ornate Gothic Portals**: Upgraded all 7 portals to sculpted `9×9` 3D Gothic arches with glowing thresholds, outer buttress pillars, upside-down stair corbels, hanging lanterns, Gold finials, colored stained-glass pane energy fins, and dual-layer swirling vortex particles — while keeping walk-in portals, interactive Villager NPCs, Speed II + Jump Boost II, `★ Game Selector`, and auto-upgrade from older saves working 100%!
- ***FFA* Expanded to `16×16` Chunks (`256` Chunks = `256×256` Blocks) Floating in Pure Void ([`FfaGame`](src/main/java/io/github/landrcy/finlandia/ffa/FfaGame.java) & [`FfaArenaSlice`](src/main/java/io/github/landrcy/finlandia/ffa/FfaArenaSlice.java))**:
  - Expanded the FFA arena from `4×4` (`16` chunks) → **`16×16` (`256` chunks = `256×256` blocks)** copied seamlessly from genuine Overworld noise terrain (`finlandia:ffa_source`) into a **pure-void** `finlandia:ffa` dimension (with automatic `finlandia:void_arena` fallback on older saves!).
  - **100% Pure Void Right Outside the FFA Walls**: Everything immediately outside the 1-block invisible `NothingBlock` walls is pure open void (`AIR`), with zero lag spike on the 10-minute rotation thanks to background source-chunk pre-warming and fast `LevelChunkSection` + lighting copy!
- ***SkyWars* Starter Kit — `+32` Stone Blocks ([`SkyWarsGame`](src/main/java/io/github/landrcy/finlandia/skywars/SkyWarsGame.java))**:
  - Every SkyWars player now starts with **`32` Stone blocks** (hotbar slot `3`) alongside Full Leather Armor and Stone Sword/Pickaxe/Shovel (still zero axes and zero leather armor in chests!).

## What's New in `v5.3.1`
- **Fixed *Dungeon of the Arbalist* Mob Hitboxes & Crossbow Arrow Hit Registration (3 MC 26.3 Engine Fixes, Strictly Isolated to `finlandia:arbalist`)**:
  - **Restored Classic `0.3F` Close-Range Mob Hitbox Margin ([`ArbalistProjectileMarginMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistProjectileMarginMixin.java))**: MC 1.21.6–26.3 changed `ProjectileUtil.computeMargin(Entity)` from MC 1.20.1's constant `0.3F` to `clamp((tickCount - 2) / 20.0F, 0.0F, 0.3F)` (`0.0F` across the first ~9.5 blocks of crossbow travel — virtually all dungeon rooms!). Restoring `0.3F` inside `finlandia:arbalist` makes shots on mob arms, shoulders, head edges, cave spiders, guardians, bats, and bosses connect cleanly at every range!
  - **Eliminated Rapid-Crossbow & Multishot Arrow Deflection Off Mob Hitboxes ([`ArbalistArrowHitMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistArrowHitMixin.java))**: 32 of Arbalist's 64 crossbows (including the starter `default` crossbow at `delay: 9` ticks and fast elemental crossbows at `delay: 4..8` ticks) plus Multishot volleys previously struck enemies during vanilla's 10-tick `damageCooldownTime` i-frames, causing arrows to bounce right off mobs with zero damage. Clearing `damageCooldownTime` on `enemy`-tagged mobs strictly inside `finlandia:arbalist` guarantees every rapid shot registers cleanly!
  - **Restored Full Unscaled Tipped-Arrow `custom_effects` Durations ([`ArbalistArrowPotionDurationMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistArrowPotionDurationMixin.java))**: MC 1.20.5–26.3's `Arrow.getPotionDurationScale()` (`0.125F`) divided all Arbalist `custom_effects` by 8, crushing `duration: 2` damage-trigger `Luck` / `Dolphin's Grace` / elemental effects down to 1 tick (silently dropping hits whenever the mob ticked after the arrow!) and cutting Frost/Glacier/Blizzard/Fog debuffs by 8×. Restoring `1.0F` strictly inside `finlandia:arbalist` ensures 100% reliable hit registration and full elemental debuff durations!
- **Bed Wars *Sonic Boom* — `20`-Second Cooldown & Double Cost (`4 Emeralds`)**:
  - Doubled **Sonic Boom** (`Warden's Heart`) price from `2 Emeralds` → **`4 Emeralds`** in the `★ Special` shop.
  - Added a strict **20-second (`400`-tick) per-player cooldown** after firing ([`SonicBoomAbility`](src/main/java/io/github/landrcy/finlandia/bedwars/SonicBoomAbility.java) + [`BedWarsSession`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsSession.java)): shows a live sweeping vanilla item-cooldown overlay on any remaining Warden's Hearts in your hotbar, displays `⏱ Sonic Boom on cooldown (X.Xs)!` if clicked early, and **never consumes** the item while on cooldown!
- **Bed Wars Knockback Sticks — Both Costs Doubled**:
  - **Knockback Stick I** (Purple band): `40 Iron` → **`80 Iron`** (automatically spends across multiple Iron stacks cleanly!).
  - **Knockback Stick II** (Yellow band): `10 Gold` → **`20 Gold`**.

## What's New in `v5.3.0`
- **Brand-New Minigame — *FFA* (`finlandia:ffa`, 6th Active Minigame + 7-Island Heptagonal Hub!)**:
  - **16 Randomly Generated World Chunks (4×4 = 64×64 Blocks), Rotating Every 10 Minutes**: Generates genuine Overworld noise terrain slices in `finlandia:ffa`, ringed by sleek invisible `NothingBlock` walls, and automatically rotates to a brand-new random 16-chunk arena every **10 minutes** (`600s` = `12,000` ticks) with a live top BossBar countdown!
  - **Creative Mode Kit-Builder Sky Lobby (STRICTLY NO Command / OP Items!)**: Design your dream custom kit directly from the Creative Inventory in the Sky Kit-Builder Lobby (`(0, 260, 0)`), protected by [`FfaKitSanitizer`](src/main/java/io/github/landrcy/finlandia/ffa/FfaKitSanitizer.java) which strips ALL command blocks, structure/jigsaw/test blocks, barriers, light blocks, debug sticks, bedrock, spawners, vaults, spawn eggs, `BLOCK_ENTITY_DATA`/`ENTITY_DATA` NBT exploits, and nested Shulker Box / Bundle contraband!
  - **Custom `/enchant` Command (`/enchant <enchantment> [level]`, `/ench`, `/ffa enchant`)**: Powered by [`EnchantCommandMixin`](src/main/java/io/github/landrcy/finlandia/mixin/EnchantCommandMixin.java), non-OP and OP players inside the FFA Kit-Builder Lobby can enchant their held item directly (omitting `[level]` applies the max level; `0` or `/ench clear` removes enchantments) while keeping vanilla OP `/enchant <targets> <enchantment> [level]` untouched everywhere else!
  - **Elytra Sky-Drop Spawn — Invincible in the Sky → Custom Kit On Landing!**: Walk through the glowing Drop Portal (or click the Drop NPC / run `/ffa drop`) to launch high into the sky gliding down with an unbreakable Elytra — **100% invincible while airborne** — and the instant you touch down, the glider swaps seamlessly into your saved enchanted Custom Kit with brief landing fall-damage grace!
  - **Auto-Upgrading 7-Island Heptagonal Sky Hub & `/menu` Slot `32`**: Adds the dedicated **FFA** floating island with twin Quartz/Gold Elytra launch spires and an Enchanting Forge pavilion, plus `/ffa` (`/play ffa`, `/play freeforall`, `/play kitpvp`).
- **Bed Wars Void-Fall Drop Prevention**:
  - Updated [`BedWarsManager.isFallingIntoVoid`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsManager.java) and [`ProtectedDropMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ProtectedDropMixin.java) to block BOTH hotbar `Q` drops AND inventory throws whenever a Bed Wars player is airborne over open void (returning inventory throws straight back into the player's inventory so nobody can dump Emeralds/Diamonds into the void while falling!).
- **Invisibility Now Hides Worn Armor Too (Server + Client!)**:
  - Added [`InvisibleArmorHelper`](src/main/java/io/github/landrcy/finlandia/core/InvisibleArmorHelper.java), [`InvisiblePlayerArmorMixin`](src/main/java/io/github/landrcy/finlandia/mixin/InvisiblePlayerArmorMixin.java), [`ServerEntityInvisibleArmorMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ServerEntityInvisibleArmorMixin.java), [`InvisiblePlayerArmorLayerMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/InvisiblePlayerArmorLayerMixin.java), and [`InvisiblePlayerWingsLayerMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/InvisiblePlayerWingsLayerMixin.java) so whenever any player is invisible (Bed Wars Invisibility Potion, SkyWars, Pillars, FFA, Survival, Hub), their worn armor (`HEAD`, `CHEST`, `LEGS`, `FEET` + Elytra) is completely hidden from other players (and in F5 view) while keeping full armor protection & inventory slots intact — and automatically restores the instant invisibility wears off or is cleared by an Alarm Trap! Scoped strictly to players so Arbalist's custom invisible-mob armor silhouettes stay 100% visible.
- **Faster *Pillars of Fortune* Item Drops (`1–6` Seconds!)**:
  - Sped up the Pillars of Fortune random item drop cycle from `10–15` seconds → **`1–6` seconds** (`20–120` ticks) for nonstop chaotic action!
- ***SkyWars* Starter Kit & Loot Overhaul**:
  - **Full Leather Armor & Stone Tools Starter Kit**: Every player now spawns into their SkyWars cage wearing full **Leather Armor** (Helmet, Chestplate, Leggings, Boots) with a **Stone Sword**, **Stone Pickaxe**, and **Stone Shovel**!
  - **Never Leather Armor in Chests**: Removed all Leather Armor from SkyWars chests (Common chests now roll Golden or Chainmail armor upgrades instead!).
  - **No Axes in SkyWars**: Removed every axe (`WOODEN_AXE` through `NETHERITE_AXE`) from all 5 SkyWars chest tiers and starter gear — combat stays focused on Swords, all 7 MC 26.3 Spears, Bows, Wind Charges, Fireworks, and Maces!

## What's New in `v5.2.0`
- **Unvaulted *Dungeon of the Arbalist* (`finlandia:arbalist`) — 100% Bug-Fixed for MC 26.3 & Cross-Game Isolated!**:
  - **Restored to Active Roster (5 Active Minigames, 0 Vaulted)**: Playable via the 6-island hexagonal Grand Sky Hub (auto-upgrading from 5-island hubs with the Arbalist mossy watchtower & target gallery island), `/menu` slot `31`, or `/play arbalist` (`/play arb`, `/play dungeon`).
  - **Isolated Per-Dimension GameRules ([`ArbalistDimensionRulesMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistDimensionRulesMixin.java))**: Enforces all 20 authentic Command Realm `level.dat` rules strictly inside `finlandia:arbalist` (`naturalRegeneration=false`, `keepInventory=true`, `doImmediateRespawn=true`, `mobGriefing=false`, `doMobLoot=false`, `doTileDrops=false`, `doMobSpawning=false`, `fireSpread=0`, `randomTickSpeed=0`, etc.) with **zero effect** on Survival Overworld, Bed Wars, SkyWars, Pillars of Fortune, Makers Wars II, or the Sky Hub!
  - **Undead Sunburn Immunity ([`ArbalistNoSunBurnMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistNoSunBurnMixin.java))**: Keeps Castle & Kingdom outdoor undead mobs from catching fire during Finlandia's permanent Always Day.
  - **15 Deep MC 26.3 Datapack & Gameplay Fixes**:
    1. **Crossbow Shooter-ID Tagging (`shoot_crossbow.mcfunction`)**: Migrated legacy `CustomPotionEffects` (`{Id:30}`) → MC 26.3 `item.components."minecraft:potion_contents".custom_effects` (`minecraft:dolphins_grace`), restoring shooter attribution, player damage-boost scaling (`check_id_damage`), and Rabbit's Foot boosts across all 64 crossbows!
    2. **Full-Component Shop Purchases, Item Returns & Leaderboard Heads**: Fixed all 13 `components.'minecraft:custom_data'` partial-copy bugs (`purchase.mcfunction`, `drop_back_inventory_item`, `give_back_offhanded_item`, `check_throw_item_count`, and all 3 leaderboard menus + fixed 2nd/3rd place slot selectors) so purchased potions, armor, weapons, and leaderboard heads keep their full `custom_name`, `lore`, `potion_contents`, `profile`, `enchantments`, `attribute_modifiers`, and `dyed_color`!
    3. **Slot-0 Treasure Overwrite Race Fix (`game:mechanics/main.mcfunction`)**: Moved treasure conversion ahead of `hotbar.0` crossbow/flint/leather replacement so gold/iron/emeralds picked up right after firing a shot are always converted into `treasure` score and never lost!
    4. **269 MC 26.3 SNBT Text Component Fixes**: Converted every JSON-stringified `CustomName` and `minecraft:lore` tag across tutorial holograms, upgrade animations, revive bars, boss timers, minimap markers, and leaderboards to crisp native MC 26.3 SNBT text components.
    5. **Adventure Mode Compass (`adventure/compass/start.mcfunction`)**: Migrated legacy `LodestonePos.{X,Y,Z}` → MC 26.3 `minecraft:lodestone_tracker.target.pos[0..2]`.
    6. **Witch Lingering Potions (`enemy/witch/throw_potion.mcfunction`)**: Updated `summon minecraft:splash_potion` → `summon minecraft:lingering_potion` for MC 1.21.5+/26.3's potion entity split.
    7. **Leaper Slowness Check (`enemy/leaper/main.mcfunction`)**: Migrated legacy `ActiveEffects[{Id:2}]` → `active_effects[{id:"minecraft:slowness"}]`.
    8. **Primed TNT Safety Killer (`general/_dim/main.mcfunction`)**: Fixed legacy `nbt={Fuse:1s}` → MC 26.3 lowercase `nbt={fuse:1s}` so primed TNT never detonates inside the dungeon.
    9. **Leaderboard Sign Score Storage**: Migrated all 9 `new_{top,middle,bottom}_score.mcfunction` files from legacy `Text1` → `front_text.messages[0]`.
    10. **Zero Cross-Game Leaks**: Removed global `below_name` scoreboard hijacking (`change_below_name`), global `time set 18000` (`general:init`), and `saturation 255` god-mode regen (`general:_dim/main`), added automatic `game:end` cleanup when the last player leaves mid-run, preserved 3×3 lobby spawn + `(0,0)` RNG chest force-loading across resets, fixed boss `playsound` namespaces (`minecraft:entity.generic.explode`), and verified all 57 custom map artworks (`map_0..map_56`), all 6,797 region command blocks, live 5×5 dungeon generation, and zero attribute leakage (`attack_speed`, `knockback_resistance`) into Makers Wars II / Bed Wars / SkyWars / Pillars / Survival!

## What's New in `v5.1.11`
- **`Haste Pool` (`1 Diamond`) — Now Stacks With Maniac Miner!**:
  - Renamed **Base Haste I** → **`Haste Pool`** and lowered its cost from `5 Diamonds` → **`1 Diamond`**.
  - Now stacks additively (`+1` Haste level while in your base) with **Maniac Miner**: gives **Haste I** alone, **Haste II** with Maniac Miner I, and **Haste III** with Maniac Miner II!
- **`Speed Pool` (`3 Diamonds`)**:
  - Renamed **Base Speed I** → **`Speed Pool`** and lowered its cost from `6 Diamonds` → **`3 Diamonds`** (still preserves Speed II potions without overwriting them).

## What's New in `v5.1.10`
- **Thinner, Simpler Knockback Stick Bands Matching Vanilla `stick.png` Shading**:
  - Redesigned [`kb_stick_1.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_1.png) (Purple) and [`kb_stick_2.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_2.png) (Yellow) directly over vanilla `stick.png`'s exact pixels (`0` added/removed silhouette pixels) using the stick's own wood luminance shading (`s = -6..+6`).
- **Removed Knockback III Stick & Doubled Remaining KB Stick Prices**:
  - Removed Knockback Stick III from both the Melee and `★ Special` shops (and deleted its assets).
  - Doubled remaining Knockback Stick costs: **Knockback Stick I** = **`40 Iron`**, **Knockback Stick II** = **`10 Gold`**.
- **8 Bed Wars Gamemodes (`1v1`, `2v2`, `3v3`, `4v4`, `1v1v1v1`, `2v2v2v2`, `3v3v3v3`, `4v4v4v4`)**:
  - Select any mode from the new **Game Mode Selector** GUI (lobby hotbar slot `3`) or `/bw mode <mode>`.
  - Automatically syncs 2-team modes (`1v1`..`4v4`) with **Ruins** and 4-team modes (`1v1v1v1`..`4v4v4v4`) with **Dreamgrove / Eastwood / Aquarium**, enforcing team & lobby caps and showing the active mode on the HUD!
- **Player-Count-Scaled Generators + Automatic Even Splitting**:
  - Team Forges speed up automatically with team player count (`1.0 + 0.5 × (teamPlayers - 1)`), and Diamond/Emerald generators speed up with total match players (`1.0 + 0.15 × max(0, totalPlayers - 2)`).
  - Whenever 2+ alive players stand in ANY Forge, Diamond, or Emerald generator, both freshly spawned drops and accumulated ground piles split evenly round-robin across everyone inside!
- **`/party` (and `/p`, `/pc`) With Party Leader**:
  - Full party system: `/party invite <player>` (clickable `[ACCEPT]`/`[DECLINE]` buttons), `accept`, `decline`, `leave` (auto-promotes next member if leader leaves), `kick`, `promote`, `disband`, `list`, `warp`, and `/pc <msg>` party chat.
  - Joining a minigame as Party Leader automatically pulls your party along, and Bed Wars keeps party members grouped on the same team whenever `playersPerTeam ≥ 2`!
- **New `★ Special` Item — `Player Finder` (`3 Emeralds`)**:
  - Steve-skin-infused 32-frame compass (`finlandia:player_finder`) that tracks **only alive enemy players** (never yourself or teammates).
  - **Right-click** to cycle through enemy targets; the client dynamically patches the tracked enemy player's **live Minecraft skin face** right onto the compass dial under a live rotating red needle!
- **Fixed Infinite Saturation**:
  - Stopped locking player saturation to `20.0` every tick (which triggered rapid vanilla 0.5s saturation regen nonstop). Hunger remains full (`20`, zero starvation and zero hunger cost on Lunge III Spear) while saturation starts at `0.0`, restoring balanced 4s natural regen and finite Golden Apple saturation!

## What's New in `v5.1.9`
- **New Bed Wars `1v1` Map — `Ruins` (Authentic Hypixel 2-Team Map!)**:
  - Added **`Ruins (1v1)`** (`BedWarsMapSize.DUEL`, bundled as lossless MC 26.3 [`ruins.bwt`](src/main/resources/finlandia-bedwars/ruins.bwt)) directly to the Bed Wars Map Selector GUI (slot `10`, Iron Sword icon) and `/bw map 1v1` (or `/bw size ruins`).
  - Features **2 opposing stone-ruin bases (Red vs Blue)** in exact 180° rotational symmetry facing straight across a medieval ruins Mid, with **2 Team Forges**, **2 flanking Diamond generators**, **2 Mid Emerald generators**, authentic Team Chest + Ender Chest + dual shopkeeper alcoves, and generous **2× farther Nothing Block borders** (`233×233`).
  - Full 2-team session support: guaranteed **1v1 Red vs Blue** auto-split when 2 players ready up (also scales cleanly to 2v2/4v4), 2-team Red/Blue lobby team toggle, and clean 2-team Red/Blue live HUD scoreboard!

## What's New in `v5.1.8`
- **Balanced `Slap Fish`**: Updated from 10 durability / Knockback V → **`7` durability** and **Knockback IV** (still **`3 Emeralds`** in `★ Special`).
- **Decay Grates 50% Faster Overall**: Sped up the entire Decay Grate lifecycle by 50% (`0.65s` / `13` ticks per oxidation stage → `0.65s` pause → `1.10s` / `22` ticks cracking → vanishes at `74` ticks = **`3.7s`** total!).
- **Stronger `Berserk Potion` Trade-Off**: Upgraded Instant Damage I → **Instant Damage II** alongside **Strength III (5s)**, **Regeneration (5s)**, and **Speed II (5s)**.

## What's New in `v5.1.7`
- **Fixed Knockback Stick Grip Alignment & Added True 3D Wrapped Sleeve**:
  - Fixed a 1px diagonal offset on [`kb_stick_1.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_1.png) (Purple), [`kb_stick_2.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_2.png) (Yellow), and [`kb_stick_3.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_3.png) (Green) that previously left wood pixels exposed along the underside.
  - Centered the grip symmetrically on vanilla `stick.png`'s true centerline (`x + y = 16`) with a rounded 3D cylindrical sleeve wrapping all the way around the stick from the **bottom 25% to the top 25%** (`s = -6..+6`) and crisp perpendicular wrap seams!

## What's New in `v5.1.6`
- **Sonic Boom Now Stops at Solid Walls**: Added solid-block raycast clipping (`ClipContext.Block.COLLIDER`) and line-of-sight verification in [`SonicBoomAbility`](src/main/java/io/github/landrcy/finlandia/bedwars/SonicBoomAbility.java) so both the Warden Sonic Boom beam particles and its 7-heart blast impact and stop cleanly against walls instead of passing through them.
- **New Bed Wars `★ Special` Item — `Slap Fish` (`3 Emeralds`, `10` Durability, Knockback V)**:
  - Un-eatable fish (`Items.COD`) enchanted with **Knockback V** and equipped with MC 26.3's `DataComponents.WEAPON` (`1` durability loss per melee slap) + `MAX_DAMAGE = 10` — sends enemies flying and shatters cleanly on hit #10!

## What's New in `v5.1.5`
- **Compact Multi-Line Wrapped Shop & Upgrade Tooltips**: All Bed Wars **Item Shop** and **Upgrades & Traps** descriptions now automatically wrap into clean, stacked lines (`≤ 34` characters wide) via [`BedWarsShopCatalog.wrapDescription`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsShopCatalog.java) — no more single-line tooltips stretching across the screen!
- **Redesigned Flush 25%→75% Banded Knockback Stick Sprites**: Reworked [`kb_stick_1.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_1.png) (Purple), [`kb_stick_2.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_2.png) (Yellow), and [`kb_stick_3.png`](src/main/resources/assets/finlandia/textures/item/kb_stick_3.png) (Green) so the colored grip band wraps flush directly **on** the vanilla stick shaft from the **bottom 25% to the top 25%** (leaving crisp vanilla wood tips at both ends with zero protruding nubs!).
- **Renamed Strength Potion → `Berserk Potion` (Golden Cork, `1 Emerald`)**:
  - Grants **Strength III (5s)**, **Regeneration I (5s)**, and **Speed II (5s)** — plus deals **Instant Damage** when drunk for high-risk berserk burst plays!

## What's New in `v5.1.4`
- **New Bed Wars `★ Special` Ability — `Sonic Boom` (Warden's Heart, `2 Emeralds`, 1 Use)**:
  - **Custom Warden's Heart Pixel-Art Sprite (`finlandia:sonic_boom`)**: Hand-crafted from Minecraft 26.3's official Warden chest ribcage, `warden_heart.png`, `echo_shard.png`, and `sonic_boom` palette — pale Warden bone ribs cradling a blazing electric-cyan soul heart, topped with a green **`2`** corner cost badge in the shop!
  - **1-Second Slowness Camera Zoom-In Charge**: Right-clicking consumes the 1-use Warden's Heart, plays the Warden's `WARDEN_SONIC_CHARGE` wind-up, focuses glowing sculk particles along your live aim line, and applies high-level **Slowness** so your camera zooms in cleanly for **1 second** while you track your target (then snaps right back to normal FOV when it fires!).
  - **Real 20-Block Warden Sonic Boom**: Unleashes the Warden's authentic `SONIC_BOOM` particle beam and thunderous `WARDEN_SONIC_BOOM` sound out to **20 blocks** wherever you are looking (passes through walls!).
  - **7 Hearts Armor-Piercing Damage + Massive Knockback (Hits Enemies AND Teammates!)**: Uses `DamageTypes.SONIC_BOOM` to deal **7 full hearts (`14.0` HP)** piercing all armor & Protection enchantments, launches hit targets flying with huge synced knockback, and works on **both enemies and teammates**!

## What's New in `v5.1.3`
- **Renamed Blaze Rod → `Fire Stick`**: The Fire Aspect III Blaze Rod in the Bed Wars `★ Special` shop is now cleanly named **`Fire Stick`** (both in the shop and in your inventory — never says "Blaze Rod").
- **Faster Decay Grates with 1-Second Pre-Break Pause**:
  - Oxidizes **1 stage every 1 second** (`Clean 0s → Exposed 1s → Weathered 2s → Oxidized 3s`).
  - Holds steady for a **1-second pause** (`3s..4s`) once fully oxidized before breaking starts.
  - Plays vanilla player-style breaking cracks **3× faster** (`~1.65s`, `33` ticks) before shattering and vanishing cleanly!
- **Custom Pixel-Art Golden-Cork Strength III Potion (`finlandia:strength_potion`)**: Built directly from Minecraft 26.3's real vanilla Strength Potion (`potion.png` + `potion_overlay.png` + authentic Strength liquid tint `0xFFC700`) with a gleaming **golden cork**!
- **3 Custom Banded Knockback Sticks (with Enchanted Glint & Custom Pixel Sprites)**:
  - **Knockback Stick I** — **`20 Iron`** — custom **purple grip** (`finlandia:kb_stick_1`) + enchanted glint.
  - **Knockback Stick II** — **`5 Gold`** — custom **yellow band** (`finlandia:kb_stick_2`) + enchanted glint.
  - **Knockback Stick III** — **`4 Emeralds`** — custom **green band** (`finlandia:kb_stick_3`) + enchanted glint.
- **Currency-Colored Corner Cost Numbers on ALL Bed Wars Shop Icons**: Every purchasable item in both the **Item Shop** and **Upgrades & Traps** displays its numeric price in the top-left corner in its currency's color (**Iron** = white, **Gold** = gold, **Diamond** = aqua, **Emerald** = green — e.g. green `6` on the Trident) with a crisp 1px black outline, rendered via [`ShopCostBadgeRenderer`](src/client/java/io/github/landrcy/finlandia/client/ShopCostBadgeRenderer.java) + [`GuiGraphicsExtractorCostBadgeMixin`](src/client/java/io/github/landrcy/finlandia/client/mixin/GuiGraphicsExtractorCostBadgeMixin.java).
- **Borders 2× Farther Away**: Expanded Bed Wars `Nothing Block` border margins & build bounds 2× farther beyond the islands on Dreamgrove (`±106`), Eastwood (`±118`), and Aquarium (`±136`), plus SkyWars (`±86`) and Pillars of Fortune (`±78`).
- **Connected Fences, Glass Panes, Iron Bars, Gates & Walls**: Added a post-paste `updateShape` pass in [`BedWarsMapBuilder`](src/main/java/io/github/landrcy/finlandia/bedwars/BedWarsMapBuilder.java) and [`HubBuilder`](src/main/java/io/github/landrcy/finlandia/hub/HubBuilder.java) so all fences, glass panes, iron bars, fence gates, and walls connect seamlessly across Dreamgrove, Eastwood, Aquarium, and Sky Hub bridges!

## What's New in `v5.1.2`
- **SkyWars Overhaul — Invisible Locked Chest Tiers, Per-Chest Open Timers & All 7 Spears**:
  - **100% Invisible Chest Tiers (Zero Labels Anywhere)**: Removed all rarity text from floating holograms, chest GUI titles (plain vanilla `"Chest"`), item names, chat banners, Hub portal holograms, and HUD — you discover each chest's quality naturally when you open it!
  - **1 Locked Tier Per Chest**: Each chest rolls its hidden loot tier once when the match begins (Starter: 80/10/5/4/1%; Mid: 0/50/25/18/7%) and stays that exact tier on every restock all match.
  - **Per-Chest 1:00 Open-Triggered Countdown Timer (`+10s` Each Restock, Unlimited)**: Opening (or breaking) a chest starts a floating timer hologram right over THAT chest counting down from **`1:00`**. When it hits `0`, that chest quietly restocks (and respawns if broken) with a subtle puff of cloud particles — **no big "CHESTS RESTOCKED!" title or chat spam!** Every subsequent restock on that chest takes **+10 seconds** longer (`1:00` → `1:10` → `1:20` → `1:30` … with no max cap).
  - **All 7 Minecraft 26.3 Spears Added to SkyWars Loot**: Wooden, Stone, Golden, Copper, Iron, Diamond, and enchanted **Netherite Spears** (with Sharpness, Lunge, and Fire Aspect scaling) now spawn naturally alongside swords, axes, armor, blocks, Wind Charges, Fireworks, and Maces!

## What's New in `v5.1.1`
- **Fixed Instant-Unready Bug When Right-Clicking `★ Ready Up` (All Lobbies — SkyWars, Pillars of Fortune, Bed Wars)**:
  - Root cause: right-clicking `★ Ready Up` while pointing at any block (like the lobby glass floor or walls) fired `UseBlockCallback` (`ServerboundUseItemOnPacket`) and then immediately fired `UseItemCallback` (`ServerboundUseItemPacket`) on the exact same click — toggling Ready ON and then instantly back OFF!
  - Added a 10-tick (`500ms`) server-side click debounce in [`FinlandiaArcadeManager.onUseItem`](src/main/java/io/github/landrcy/finlandia/hub/FinlandiaArcadeManager.java) shared across all hub/lobby items (`★ Ready Up`, `Choose Team`, `Map Selector`, `★ Game Selector`, `Return to Hub`) plus a 6-tick Bridge Egg debounce in [`PillarsOfFortuneGame`](src/main/java/io/github/landrcy/finlandia/pillars/PillarsOfFortuneGame.java).
  - Updated the `★ Game Selector` Nether Star tooltip lore to reflect the 4 active games + Survival Overworld.

## What's New in `v5.1.0`
- **Brand-New Custom Native Java *SkyWars* (`finlandia:skywars`)**:
  - **5 Chest Rarity Levels** (displayed both in the chest GUI title AND as glowing floating holograms above every chest, with sparkles on Epic & Legendary chests): **Common**, **Uncommon**, **Rare**, **Epic**, and **Legendary**.
  - **Exact Tiered Drop Odds**:
    - **Starter Island Chests (3 per island × 8 islands = 24 chests)**: **`80%`** Common, **`10%`** Uncommon, **`5%`** Rare, **`4%`** Epic, **`1%`** Legendary.
    - **Main Mid Citadel Chests (8 chests — 4 inner pedestal + 4 outer battlement)**: **`0%`** Common, **`50%`** Uncommon, **`25%`** Rare, **`18%`** Epic, **`7%`** Legendary.
  - **Guaranteed Blocks & Escalating Loot**: **Every single chest** (all rarities, Starter & Main) always contains building blocks (`16–48` blocks). Loot scales dramatically from leather/wood/stone (Common) → iron/chain (Uncommon) → diamond/pearls/wind charges/potions (Rare & Epic) → **Legendary** chests with guaranteed **enchanted Netherite weapons & armor**, plus sometimes **Fireworks** (Elytra + safe Boost Rockets OR Multishot Crossbow + Explosive Star Rockets) and/or an enchanted **Skybreaker Mace** (Density + Wind Burst)!
  - **Automatic 45-Second Chest Restock**: Live top `ServerBossEvent` bar counts down every **45 seconds** (`900` ticks), automatically respawns any broken chests, re-rolls fresh rarities & tiered loot across all 32 chests, refreshes holograms, and announces how many Legendary & Epic chests spawned!
  - **Solo & Up to 8 Players**: Ready up via `★ Ready Up` or `/ready` (Solo supported!), 3-second color-matched drop cages with fall-damage grace, PvP loot drops, void elimination into Adventure Ghost Mode, and Last One Standing victory!
- **Auto-Upgrading 5-Island Grand Sky Hub & Updated `/menu`**:
  - Added the dedicated **SkyWars** floating island (with twin quartz/diamond watchtowers and a hovering miniature Legendary Chest sky-island showcase) alongside **Bed Wars**, **Makers Wars II**, **Pillars of Fortune**, and **Survival Overworld**, automatically upgrading existing worlds cleanly!

## What's New in `v5.0.10`
- **Always Day & No Weather Across All Games**:
  - Locked `GameRules.ADVANCE_TIME = false` and `GameRules.ADVANCE_WEATHER = false`, pinned `WorldClocks.OVERWORLD` to sunny midday (`6000` ticks, paused & enforced every 10 ticks), cleared rain & thunder across every dimension (`server.setWeatherParameters`), and disabled Makers Wars II's `time set midnight` meteorite hazard switch.
- **Fixed Instabreak Bug Permanently (Including Existing Saves!)**:
  - Diagnosed the root cause: Ultimate Spleef's `attribute @s block_break_speed base set 999999` leaked out of Spleef because `block_break_speed` was never reset on leave.
  - Added [`PlayerStateStore.resetPlayerAttributes`](src/main/java/io/github/landrcy/finlandia/core/PlayerStateStore.java) resetting all 16 vanilla player attributes (`block_break_speed = 1.0`, `mining_efficiency = 0.0`, `attack_speed = 4.0`, `entity_interaction_range = 3.0`, etc.) on login, Hub warp, Survival warp, and every game join/leave — immediately healing existing saves on join!
- **Streamlined Roster (3 Active Minigames + Vaulted Arbalist + Auto-Upgrading 4-Island Hub)**:
  - **Removed**: **Elytra Race**, **Island Fall**, and **Ultimate Spleef** (slimming the mod JAR dramatically and eliminating stray datapacks!).
  - **Vaulted**: **Dungeon of the Arbalist** — removed from active rotation & Hub islands while preserving all MC 26.3 assets safely in the Vault (`🔒 Dungeon of the Arbalist (VAULTED)` badge in `/menu`).
  - **Auto-Upgrading 4-Cardinal Sky Hub**: Rebuilt around **Bed Wars** (North), **Makers Wars II** (East), **Pillars of Fortune** (South), and **Survival Overworld** (West), with automatic cleanup of legacy diagonal islands on existing worlds!

## What's New in `v5.0.9`
- **Permanent Daytime (Never Night Time)**: Locked `GameRules.ADVANCE_TIME = false` and pinned the MC 26.3 `WorldClocks.OVERWORLD` clock to sunny midday (`6000` ticks, paused & continuously enforced) so it is never night in the Hub, Bed Wars, or any minigame (even overriding map datapack `time set midnight`/`18000` commands!).
- **Clean Classic Quick Buy Tab**: Moved all custom Finlandia items off the main **Quick Buy** screen so they appear **exclusively in the `★ Special` tab**.
- **3 New Bed Wars `★ Special` Shop Items** (8 total custom items):
  - **Blaze Rod (Fire Aspect III)** — **`8 Gold`** for a scorching melee Blaze Rod enchanted with **Fire Aspect III**.
  - **Strength III Potion (10s)** — **`1 Emerald`** for a 10-second **Strength III** burst potion.
  - **Decay Grate** — **`8` grates for `2 Gold`** (copper grates renamed **Decay Grate**): oxidizes one stage every **5 seconds** (`Clean → Exposed → Weathered → Oxidized`), then plays vanilla player-style breaking cracks (`0..9`) over **5 seconds** before shattering and vanishing cleanly!
- **2 New Bed Wars Diamond Base Upgrades**:
  - **Base Speed I** — **`6 Diamonds`** for permanent **Speed I** while at your team base (never overwrites Speed II potions).
  - **Base Haste I** — **`5 Diamonds`** for permanent **Haste I** while at your team base (stacks safely with Maniac Miner).

## What's New in `v5.0.8`
- **Bed Wars `★ Special` Shop Weapon Price Balance**:
  - **Lunge Spear (Lunge III, Sharp III, 3 Durability)**: doubled from `5 Gold` → **`10 Gold`**.
  - **Trident (Loyalty I)**: doubled from `3 Emeralds` → **`6 Emeralds`**.
  - **Mace (1 Durability)** (`1 Emerald`), **Lightning Arrow** (`3` for `1 Emerald`), and **Wind Charge** (`16` for `6 Gold`) remain unchanged.

## What's New in `v5.0.7`
- **3 New Bed Wars `★ Special` Shop Items** (also featured in **Quick Buy**):
  - **Mace** — **`1 Emerald`** for a **1-Durability Mace** (`MAX_DAMAGE = 1`, breaks cleanly after 1 devastating aerial smash hit!).
  - **Trident (Loyalty I)** — **`3 Emeralds`** for an unbreakable **Loyalty I Trident** that flies straight back to your hand after throwing!
  - **Lightning Arrow** — **`3` Spectral Arrows for `1 Emerald`**, named **`Lightning Arrow`**; calls down a fire-safe, shop-villager-safe **Lightning Bolt** wherever it lands (on block OR entity hit, powered by `BedWarsLightningArrowMixin`), dealing lightning damage with full Bed Wars team protection & combat credit!

## What's New in `v5.0.6`
- **New Bed Wars `★ Special` Shop Tab (Slot 8 — Custom Non-Hypixel Items)**:
  - Dedicated **`★ Special`** category in the Item Shop holding all Finlandia custom non-Hypixel Bed Wars items (while keeping the classic `Utility` tab pure Hypixel):
    - **Wind Charge** — `16` Wind Charges for **`6 Gold`**
    - **Lunge Spear** — **`5 Gold`** for a **Wooden Spear** with **Lunge III**, **Sharpness III**, **Max Durability: `3`** (exactly 3 lunges before breaking), and **zero hunger/saturation drain** (powered by `BedWarsNoHungerMixin` canceling Lunge III's food exhaustion in Bed Wars!).

## What's New in `v5.0.5`
- **Faster *Pillars of Fortune* Random Item Drops (`10–15` Seconds)**: Changed the Pillars of Fortune drop cycle from a fixed 30 seconds to a randomized **10–15 seconds** per wave (`200–300` ticks), with the top BossBar smoothly scaling to each wave's exact countdown!

## What's New in `v5.0.4`
- **Fixed *Dungeon of the Arbalist* Vanilla Mob Loot & Equipment Drops**:
  - Added [`ArbalistNoVanillaMobLootMixin`](src/main/java/io/github/landrcy/finlandia/mixin/ArbalistNoVanillaMobLootMixin.java) suppressing vanilla `LivingEntity.dropAllDeathLoot` (vanilla mob loot tables, equipped armor/boots/heads/weapons, and stray vanilla XP orbs) strictly inside `finlandia:arbalist` while keeping Survival Overworld mob loot 100% untouched.
  - Also zeroed `DeathLootTable:"minecraft:empty"` and all `drop_chances` in `game:enemy/initialize.mcfunction` and fixed the skeleton-horse miniboss `saddle` drop chance (`2.0f` → `0.0f`). Arbalist enemies now drop ONLY their intended custom `game:enemy_drops/*` treasure nuggets/emeralds, health potions, miniboss keys, and stat boosters — never rotten flesh, carrots, potatoes, leather/iron boots, or stone buttons!

## What's New in `v5.0.3`
- **Brand-New Custom *Pillars of Fortune* (Native Java in `finlandia:pillars_of_fortune`)**:
  - **8 Tall Indestructible Bedrock Pillars** (`Y=55..95`) arranged in a spacious radius-14 void octagon with an elevated glass Sky Viewing Lobby (`Y=145`) and 3-second color-matched drop cages — **up to 8 players, 1 player per pillar**.
  - **Top BossBar + Random Item Every 30 Seconds**: Smooth `ServerBossEvent` bar counts down every 30s (plus 1 starter random item immediately on GO!) and rolls from **EVERY obtainable item in Minecraft 26.3** (`BuiltInRegistries.ITEM`, enriching potions, enchanted books & fireworks automatically!).
  - **3× More Likely Fireballs & Bridge Eggs**: Custom throwable **`★ Fireball`** and **`★ Bridge Egg`** (lays a 2-wide team-colored wool bridge in mid-air behind the egg!) are weighted at **3×** normal item odds inside the full-game pool.
  - **Last One Standing + Solo Mode**: Multiplayer eliminates fallen players into Adventure Ghost Mode until 1 survivor wins; Solo players can ready up (`★ Ready Up` or `/ready`) and play solo continuously until they fall or leave!
- **Overhauled Fireball Physics (Both *Pillars of Fortune* & *Bed Wars*)**:
  - **Strong Synced Knockback**: Applies launch velocity *after* damage via `syncVelocity = true` + direct `ClientboundSetEntityMotionPacket` so vanilla hit-knockback never halves fireball knockback or fireball-jumping.
  - **Selective Soft-Block Destruction**: Fireballs only break soft/fragile blocks (wool, wood planks/logs, dirt, sand, leaves, ladders, cobwebs, etc., blast resistance ≤ 3.0) — never Bedrock, Obsidian, End Stone, Stone/Cobblestone, Terracotta/Hardened Clay, Blast-Proof Glass (in Bed Wars), Beds, or map terrain.
  - **Universal Blast Damage**: Fireballs deal explosion damage + knockback to **everyone** in blast range (self, enemies, teammates, and mobs).
- **Bed Wars Shop Addition**: Added **Wind Charge (`16` for `6 Gold`)** to both the **Quick Buy** and **Utility** tabs of the Item Shop!

## What's New in `v5.0.2`
- **Fixed `"Stuck on Loading terrain..."` Across All Minigames & Hub Returns**:
  - Replaced synchronous `server.execute(...)` calls inside `ServerPlayConnectionEvents.JOIN`, GUI clicks, NPC right-clicks, and real-map joins with a true next-tick `TickTask` scheduler (`FinlandiaMod.scheduleNextTick`) so joining players are never cross-dimension-teleported mid-`PlayerList.placeNewPlayer` (which previously orphaned the player's UUID in `finlandia:void_arena` and caused `Force-added player with duplicate UUID` / `removed=DISCARDED` / `chunksSent=0` freezes).
  - Eliminated double cross-dimension teleports when warping between games or returning to the Hub/Survival so every transition sends exactly one `ClientboundRespawnPacket`.
  - Pre-force-loaded and pre-warmed 3×3 spawn chunks (`ChunkStatus.FULL`) for the Sky Hub and every minigame dimension (including Arbalist, Makers Wars II, and Island Fall's true sky lobby).
- **Main Sky Hub Speed & Jump Buffs**: Automatically grants ambient, particle-free **Speed II** + **Jump Boost II** while exploring the Grand Floating-Islands Sky Hub and cleanly clears them when entering any minigame or `/survival`.
- **Fixed *Dungeon of the Arbalist* Treasure Conversion & Interactive Loot Menus**:
  - Converted all 223 JSON-object `minecraft:custom_data` components across 186 loot table files to exact-typed SNBT (`"{treasure:1}"`, `"{clickable:1}"`, `"{invalid_click:1}"`, etc.) so MC 26.3 no longer deserializes integer tags as `ByteTag(1b)`. Dropped treasure now converts immediately into `treasure` money score and vanishes cleanly from the player's inventory.
  - Fixed the `convert_treasure.mcfunction` `$total_calculate` typo, seeded `loot_multiplier = 100` in tutorial entry, and prevented Pillars of Fortune's global `difficulty peaceful` from wiping Arbalist's hostile mobs.
- **Fixed *Elytra Race* Fireworks**: Scoped the map's firework-cleanup command block away from active racers, ensured all boost rockets carry explicit `flight_duration:1b` fireworks data, and gave racers an unbreakable Elytra.
- **Full Live Simulated-Player Audit**: Verified with an end-to-end headless MC 26.3 `ServerPlayer` simulation across the Grand Sky Hub, all 7 minigames (Dungeon of the Arbalist, Makers Wars II, Island Fall, Pillars of Fortune, Ultimate Spleef, Elytra Race, Bed Wars), Survival Overworld, and Hub return.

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

## Active Minigames (6 Active — 0 Vaulted!)
1. **Bed Wars** (`finlandia:void_arena` — Real Hypixel Maps: **Ruins**, **Dreamgrove**, **Eastwood**, **Aquarium** with **8 Gamemodes** `1v1`..`4v4` & `1v1v1v1`..`4v4v4v4`, **Void-Fall Drop Prevention**, **Invisibility Hides Worn Armor**, **Player-Count-Scaled & Evenly-Split Generators**, **2× farther borders** & **connected fences/panes**, 2/3 Ready-Up, **`Nothing Block`** skylight border, Adventure Ghost Mode, dual Villager Shops with **multi-line wrapped tooltips** & **currency-colored corner cost badges** + **★ Special Shop** featuring **`Player Finder`** enemy-only skin-face compass, wall-blocked **Sonic Boom (`4 Emeralds`, `20s` cooldown)**, **Slap Fish (Knockback IV, 7 durability)**, **Wind Charges**, **Lunge Spear**, **Fire Stick (Fire Aspect III)**, shading-matched thin-band **Knockback I/II Sticks (`80 Iron` / `20 Gold`)**, **Mace (1 Durability)**, **Trident (Loyalty I)**, **Lightning Arrows**, **Golden-Cork Berserk Potion (5s Strength III + 5s Regen + 5s Speed II + Instant Damage II)** & **50% Faster Decay Grates (~3.7s)** + **`Haste Pool` (`1 Diamond`, stacks with Maniac Miner)** & **`Speed Pool` (`3 Diamonds`)** upgrades + overhauled Fireballs)
2. **Makers Wars II** (`finlandia:makers_wars` — *Official MineMakers Team `v2.4.0`*, native MC 26.3, always daytime)
3. **Pillars of Fortune** (`finlandia:pillars_of_fortune` — *Custom Native Java*, 8 Bedrock pillars, fast **`1–6s`** BossBar all-item pool, 3× Fireballs & Bridge Eggs, Solo & up to 8 players)
4. **SkyWars** (`finlandia:skywars` — *Custom Native Java*, **Full Leather Armor, Stone Tools & `32` Stone Blocks starter kit**, **never leather armor in chests**, **no axes anywhere**, 8 starter sky islands with 3 chests each + Grand Mid Citadel with 8 chests, invisible per-chest locked loot tiers, per-chest **1:00** open-triggered countdown holograms increasing by **+10s** each restock with unlimited restocks, guaranteed blocks, Swords, all 7 MC 26.3 **Spears**, Fireworks & Maces, Solo & up to 8 players)
5. **Dungeon of the Arbalist** (`finlandia:arbalist` — *Official Command Realm `v1.1.4`*, unvaulted & 100% MC 26.3 bug-fixed: 64+ upgradable elemental crossbows, restored authentic `0.3F` close-range mob hitbox margin, rapid-fire/Multishot i-frame arrow fix & full unscaled tipped-arrow `custom_effects` durations, procedural 5×5 & 7×7 roguelite dungeons, Adventure Mode Castle & Kingdom campaigns, bosses, shops, leaderboards, isolated per-dimension GameRules & undead sunburn immunity!)
6. **FFA** (`finlandia:ffa` — *Custom Native Java*, **16×16 randomly generated Overworld chunks** (`256` chunks = `256×256` blocks) floating in **100% pure void right outside the walls**, rotating automatically every **10 minutes**, **Creative Mode Kit-Builder Sky Lobby** strictly blocking ALL command/OP/barrier/spawn-egg/NBT-exploit items, non-OP **`/enchant <enchantment> [level]`** & **`/ench`**, **Elytra Sky-Drop** with **100% sky invincibility** & instant Custom Kit equip on landing!)

## Installation (Server + Client)
1. Install **Fabric Loader `0.20.1+`** + **Fabric API `0.169.0+26.3`** for **Minecraft 26.3** (Java 25).
2. Drop `finlandia-minigames-5.3.2-mc26.3-fabric.jar` into `mods/` on both server and client.
3. Works on both **fresh worlds** and **existing worlds** (automatically upgrades the Sky Hub to the monumental **Grand Realms Sky Hub** with 14 grounded Slime Launch Pads, ornate portals & 8 colossal 3D Sky Icons, hosts the pure-void `16×16` FFA cutout even on older saves, extracts Arbalist's MC 26.3 dimension & 57 map artworks cleanly, and cures any legacy instabreak `block_break_speed`!).

## Commands
- `/hub` or `/lobby` — Warp to the Grand Realms Sky Hub from anywhere
- `/survival` — Warp to (or return to) the regular Survival Overworld with full inventory snapshot preservation
- `/menu` or right-click **`★ Game Selector`** — Open the 54-slot Game Selector GUI (6 Active Games + Survival)
- `/play <game>` — Warp directly into any game (`bedwars`, `makerswars`, `pillars`, `skywars`, `arbalist` / `arb` / `dungeon`, `ffa` / `freeforall` / `kitpvp`)
- `/ffa` — Join the **FFA** Creative Kit-Builder Sky Lobby (`/ffa drop`, `/ffa lobby`, `/ffa savekit`, `/ffa starter`, `/ffa clear`, `/ffa enchant <name> [level]`)
- `/enchant <enchantment> [level]` (or `/ench <enchantment> [level]`, `/ench clear`) — Enchant your held item directly inside the FFA Kit-Builder Lobby (non-OP supported!)
- `/ready` (or `/bw ready`) — Toggle Ready-Up in Bed Wars, Pillars of Fortune, or SkyWars lobby (2/3 rounded up; Solo supported in Pillars & SkyWars!)
- `/bw mode <1v1|2v2|3v3|4v4|1v1v1v1|2v2v2v2|3v3v3v3|4v4v4v4>` — Switch Bed Wars gamemode (or click the **Game Mode** icon in lobby slot `3`!)
- `/bw size <1v1|small|medium|large|ruins|dreamgrove|eastwood|aquarium>` — Switch between the 4 real Hypixel Bed Wars maps (including **Ruins**)
- `/party` (or `/p`) — Create and manage a party with a Party Leader (`invite`, `accept`, `decline`, `leave`, `kick`, `promote`, `disband`, `list`, `warp`, `chat`) + `/pc <msg>` party chat
- `/leave` or `/exit` — Cleanly exit your current game/map and restore your state
- `/finlandia` — Show server status & version (`5.3.2`)
