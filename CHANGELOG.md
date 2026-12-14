# • finlandia • Minigames — Complete Version Archive & Patch Notes

Every single release from **`v1.0.0`** through **`v5.12.2`** (`128` versions total — including the 6 original `v1.0.0`–`v3.0.2` builds archived in `landrcy/minecraft-mods`), with permanent direct `.jar` downloads pinned to their exact GitHub commit and full patch notes!

## Semantic Versioning Guide (`vX.Y.Z`)
- **`X` (Major)** — Brand-new full overhaul or Minecraft version rewrite (`v4.0.0` → `v5.0.0`).
- **`Y` (Minor)** — Adding or unvaulting a brand-new minigame (`v5.7.0` ROUNDS, `v5.8.0` Kit Evolution FFA, `v5.9.0` Gun Game, `v5.10.0` Swing + Testing Grounds, `v5.11.0` Class Trees, **`v5.12.0` Letter Wipe**).
- **`Z` (Patch)** — Any update, new perks, new maps, balance tweak, or bug fix.

## All Versions Quick-Download Table

| Version | Date | Direct JAR Download | GitHub Release | Summary |
|---|---|---|---|---|
| **v5.12.2** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/f1b482c6/releases/finlandia-minigames-5.12.2-mc26.3-fabric.jar) | [v5.12.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.2) | v5.12.2: Tighten parry window to 0.3s (ROUNDS Parry Master + Katana Samurai Parry) & make Letter Wipe delete non-matching blocks forever |
| **v5.12.1** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/d40112d0/releases/finlandia-minigames-5.12.1-mc26.3-fabric.jar) | [v5.12.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.1) | v5.12.1: Fix Letter Wipe full Survival mode — allow block breaking/placing/crafting, enforce GameType.SURVIVAL on spawn/respawn & wire /ready |
| **v5.12.0** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/6ca460b6/releases/finlandia-minigames-5.12.0-mc26.3-fabric.jar) | [v5.12.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.0) | v5.12.0: Brand-new minigame LETTER WIPE (MC 26.3 port) — fresh random-seed Overworld + Nether + End every match, 3×3 chunk vertical letter sweeps, and automatic full world & progress deletion when empty |
| **v5.11.3** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1534cdb5/releases/finlandia-minigames-5.11.3-mc26.3-fabric.jar) | [v5.11.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.3) | v5.11.3: Vault Class Trees from active rotation (restores 15-game selector; code & assets preserved in repo) |
| **v5.11.2** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5da40a9f/releases/finlandia-minigames-5.11.2-mc26.3-fabric.jar) | [v5.11.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.2) | v5.11.2: Fix universal Class Trees kill tracking across Magic spells, Soul Wraiths, fire burns, falls, traps & void knock-offs + instant HUD kill counter sync |
| **v5.11.1** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1dad0294/releases/finlandia-minigames-5.11.1-mc26.3-fabric.jar) | [v5.11.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.1) | v5.11.1: True 3D knuckle-fitted Brawler gauntlets worn on BOTH hands + one-click Unlock All Kits button in Class Trees |
| **v5.11.0** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/bb903779/releases/finlandia-minigames-5.11.0-mc26.3-fabric.jar) | [v5.11.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.0) | v5.11.0: Brand-new minigame CLASS TREES — 5 Color-Themed Classes × 3-Tier Branching Evolution Trees (35 Kits), 30 authentic vanilla-style 16×16 custom weapon models, permanent kill unlocks & Prestige Stars, 5-wing Sky Hall, drop-in FFA Arena & 1v1 Duel Pad |
| **v5.10.22** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/13a669d1/releases/finlandia-minigames-5.10.22-mc26.3-fabric.jar) | [v5.10.22](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.22) | v5.10.22: Always-anchored seamless Swing arms & 1st-person forms (zero cut-offs), Swarm Bow synced to owner Bow draw & release, and zero-lag GPU-blitted 512×512 scopes + frame-rate smooth ADS on all guns |
| **v5.10.21** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5c2b3a57/releases/finlandia-minigames-5.10.21-mc26.3-fabric.jar) | [v5.10.21](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.21) | v5.10.21: Swarm friendly-fire immunity (Bow & Sword), zero 1st-person obstruction, authentic Minecraft Oak Boat, articulated 3-joint feathered bird wings, 4-blade helicopter w/ tail boom & skids, and multi-segment Body Forms overhaul |
| **v5.10.20** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/43b12bfa/releases/finlandia-minigames-5.10.20-mc26.3-fabric.jar) | [v5.10.20](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.20) | v5.10.20: Swing Swarm Clones (individual control, Sword/Bow/Block mimicry, piece-by-piece Head→Arms→Torso→Legs full-body dissolve/reassemble, Hive specials) + 8 Full-Body Transformations & Speedboat Canal |
| **v5.10.19** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b4f67b9c/releases/finlandia-minigames-5.10.19-mc26.3-fabric.jar) | [v5.10.19](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.19) | v5.10.19: Remove Birdy, add 6 new ROUNDS perks (Beehive, Landmine, Venom Blade, Fortress Wall, Crumble, Com… |
| **v5.10.18** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/77230a49/releases/finlandia-minigames-5.10.18-mc26.3-fabric.jar) | [v5.10.18](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.18) | v5.10.18: Make Ant ROUNDS perk 100% immune to fall damage |
| **v5.10.17** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/915a972c/releases/finlandia-minigames-5.10.17-mc26.3-fabric.jar) | [v5.10.17](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.17) | v5.10.17: Remove 6 pop-culture ROUNDS perks (Kaioken, Web-Shooters, The Force, Time Stop, Blue Shell, Domai… |
| **v5.10.16** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/e57faa50/releases/finlandia-minigames-5.10.16-mc26.3-fabric.jar) | [v5.10.16](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.16) | v5.10.16: 3 Exclusive TITAN Boss Arenas (Sunken Colosseum, Blackheart Cavern, Aetheria Citadel) + 10 Simple… |
| **v5.10.15** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/aa577e1e/releases/finlandia-minigames-5.10.15-mc26.3-fabric.jar) | [v5.10.15](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.15) | v5.10.15: Bigger Compound Bow, Katana Sheath/Iaido/Parry, Testing Grounds ROUNDS Perks Tester & Ultra-Rare … |
| **v5.10.14** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/96766d6e/releases/finlandia-minigames-5.10.14-mc26.3-fabric.jar) | [v5.10.14](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.14) | v5.10.14: Fix Game Selector menu title overflow |
| **v5.10.13** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b8a6a465/releases/finlandia-minigames-5.10.13-mc26.3-fabric.jar) | [v5.10.13](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.13) | v5.10.13: Railgun charge-up laser & big floating glass sky parkour waiting lobbies |
| **v5.10.12** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7bd97d34/releases/finlandia-minigames-5.10.12-mc26.3-fabric.jar) | [v5.10.12](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.12) | v5.10.12: 6 custom animated gun particles & glowing video-game yellow VFX bullets |
| **v5.10.11** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/021f431c/releases/finlandia-minigames-5.10.11-mc26.3-fabric.jar) | [v5.10.11](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.11) | v5.10.11: Clean gun scopes & carved open 3D iron-sight ADS |
| **v5.10.10** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/01e21daa/releases/finlandia-minigames-5.10.10-mc26.3-fabric.jar) | [v5.10.10](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.10) | v5.10.10: 6 Pop-Culture ROUNDS perks (Kaioken, Web-Shooters, The Force, Time Stop, Blue Shell & Super Rare … |
| **v5.10.9** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/9c2a9eec/releases/finlandia-minigames-5.10.9-mc26.3-fabric.jar) | [v5.10.9](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.9) | v5.10.9: 4 new ROUNDS perks (Frostbite, Ricochet, Grapple Hook & Parry Master) |
| **v5.10.8** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/a1f8439c/releases/finlandia-minigames-5.10.8-mc26.3-fabric.jar) | [v5.10.8](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.8) | v5.10.8: 5 new ROUNDS perks (Juggernaut Charge, Portal Gun, Magnetizer, FFA Mimic & Super Rare Mirror Match) |
| **v5.10.7** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/56845a77/releases/finlandia-minigames-5.10.7-mc26.3-fabric.jar) | [v5.10.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.7) | v5.10.7: Grow Ray +10% per hit & zero-collision Spectator Mode across all minigames |
| **v5.10.6** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/19179ded/releases/finlandia-minigames-5.10.6-mc26.3-fabric.jar) | [v5.10.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.6) | v5.10.6: ROUNDS Giant perk, live arena Spectator + HP HUD, enclosed Lobby Parkour & fixed dual-relay Online… |
| **v5.10.5** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/077aeefe/releases/finlandia-minigames-5.10.5-mc26.3-fabric.jar) | [v5.10.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.5) | v5.10.5: Fix ADS popping & Compound Bow animation, ROUNDS 8-player spawns, FFA kill recharges, Phoenix/Last… |
| **v5.10.4** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/cd6394e9/releases/finlandia-minigames-5.10.4-mc26.3-fabric.jar) | [v5.10.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.4) | v5.10.4: Bundle Fabric API + Essential-style Online Singleplayer Hosting (e4mc) + Fix ROUNDS perk crash |
| **v5.10.3** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/55dacb94/releases/finlandia-minigames-5.10.3-mc26.3-fabric.jar) | [v5.10.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.3) | v5.10.3: ROUNDS 1-minute shrinking 3D Storm Circle + high-midair (>1.45b) airborne check |
| **v5.10.2** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/699dbe8a/releases/finlandia-minigames-5.10.2-mc26.3-fabric.jar) | [v5.10.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.2) | v5.10.2: ROUNDS Weeping Angel keeps worn armor & Elytra visible while invisible |
| **v5.10.1** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/69181018/releases/finlandia-minigames-5.10.1-mc26.3-fabric.jar) | [v5.10.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.1) | v5.10.1: ROUNDS airborne perks +1 reach & +1 dmg midair + Berserker's Debt 15% Max HP swing cost |
| **v5.10.0** | 2026-12-14 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/04431336/releases/finlandia-minigames-5.10.0-mc26.3-fabric.jar) | [v5.10.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.0) | v5.10.0: Add Swing (dual-arm elastic swinging, stilt legs, 6 body morphs) + All-Games Testing Grounds |
| **v5.9.5** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b1e055af/releases/finlandia-minigames-5.9.5-mc26.3-fabric.jar) | [v5.9.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.5) | v5.9.5: True FPS Gun Game overhaul — LMB Shoot/Full-Auto, RMB Hold ADS + Optics, R Reload, Physical 3D Bull… |
| **v5.9.4** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/02f3fcb1/releases/finlandia-minigames-5.9.4-mc26.3-fabric.jar) | [v5.9.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.4) | v5.9.4: Fix Timberbasin Hollow creek sand/gravel collapsing into underground mine tunnels + auto-drain on r… |
| **v5.9.3** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/2e888c4d/releases/finlandia-minigames-5.9.3-mc26.3-fabric.jar) | [v5.9.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.3) | v5.9.3: Fix stairs stopping early across Timberbasin Hollow and all 24 ROUNDS arenas + add StairAuditTest |
| **v5.9.2** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5f84f8bd/releases/finlandia-minigames-5.9.2-mc26.3-fabric.jar) | [v5.9.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.2) | v5.9.2: Gun Game 10-weapon HD arsenal, visible 1st-person hands, refined pistol scales & realistic bullet b… |
| **v5.9.1** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/07f09fd0/releases/finlandia-minigames-5.9.1-mc26.3-fabric.jar) | [v5.9.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.1) | v5.9.1: Add Desert Eagle .429, M16A2 Rifle, Barrett M82A1 .50 BMG + 8 custom OGG gun sounds & 4-weapon Gun … |
| **v5.9.0** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1cb72ed7/releases/finlandia-minigames-5.9.0-mc26.3-fabric.jar) | [v5.9.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.0) | v5.9.0: Add Gun Game (Timberbasin Hollow + SA-35 Hi-Power 9mm + realistic 1st/3rd-person pistol animations) |
| **v5.8.20** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7a71c649/releases/finlandia-minigames-5.8.20-mc26.3-fabric.jar) | [v5.8.20](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.20) | Release v5.8.20: Shrink Ray -50% HP + new Ant & Grow Ray ROUNDS upgrades |
| **v5.8.19** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1dcb4ade/releases/finlandia-minigames-5.8.19-mc26.3-fabric.jar) | [v5.8.19](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.19) | Release v5.8.19: Weeping Angel Darkness pulse + permanent invis, Vampire FFA-only |
| **v5.8.18** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/6e207517/releases/finlandia-minigames-5.8.18-mc26.3-fabric.jar) | [v5.8.18](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.18) | Release v5.8.18: Authentic player-model Mannequin Decoy Clone in ROUNDS |
| **v5.8.17** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/152409bb/releases/finlandia-minigames-5.8.17-mc26.3-fabric.jar) | [v5.8.17](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.17) | Release v5.8.17: Always-available Remove Upgrade card in ROUNDS |
| **v5.8.16** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/abc6ff92/releases/finlandia-minigames-5.8.16-mc26.3-fabric.jar) | [v5.8.16](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.16) | Release v5.8.16: Old Faithful 1-dur Crossbow <-> Iron Axe infinite cycle |
| **v5.8.15** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/244491a7/releases/finlandia-minigames-5.8.15-mc26.3-fabric.jar) | [v5.8.15](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.15) | Release v5.8.15: Instant zero-cooldown Pearlbound in ROUNDS |
| **v5.8.14** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/3e996c01/releases/finlandia-minigames-5.8.14-mc26.3-fabric.jar) | [v5.8.14](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.14) | v5.8.14: Full universal ROUNDS perk stacking (Gust Knocker KB II->VI, Mace Wind Burst, Bow Power, Last Brea… |
| **v5.8.13** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b96359dd/releases/finlandia-minigames-5.8.13-mc26.3-fabric.jar) | [v5.8.13](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.13) | v5.8.13: Reduce Last Breath recharge cooldown from 15s to 6s |
| **v5.8.12** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/41e8d534/releases/finlandia-minigames-5.8.12-mc26.3-fabric.jar) | [v5.8.12](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.12) | v5.8.12: Add 4 new ROUNDS upgrades (Pyromancer, Gust Knocker, Explosive Decoy Clone, Gravity Well) |
| **v5.8.11** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/d0fd0845/releases/finlandia-minigames-5.8.11-mc26.3-fabric.jar) | [v5.8.11](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.11) | v5.8.11: Add Pack 3 (6 Open-Void Knockback 1v1 ROUNDS arenas -> 24 total maps) |
| **v5.8.10** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/14a77fee/releases/finlandia-minigames-5.8.10-mc26.3-fabric.jar) | [v5.8.10](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.10) | v5.8.10: Fix zero-damage sword bug when not swapping slots between points/rounds (resync equipment attributes) |
| **v5.8.9** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/fb69f755/releases/finlandia-minigames-5.8.9-mc26.3-fabric.jar) | [v5.8.9](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.9) | v5.8.9: Fix final-level stairs & remove all pillars obstructing tunnel entrances/stairs across all 18 ROUND… |
| **v5.8.8** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/cceab7f5/releases/finlandia-minigames-5.8.8-mc26.3-fabric.jar) | [v5.8.8](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.8) | v5.8.8: Add 10 Super Rare high-risk/high-reward ROUNDS abilities (~12% roll + animated holographic card VFX) |
| **v5.8.7** | 2026-12-13 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/3ba5ca39/releases/finlandia-minigames-5.8.7-mc26.3-fabric.jar) | [v5.8.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.7) | v5.8.7: Merge 10 new ROUNDS upgrades (35 total!) + 3 mixins into v5.8.6 (18 arenas, auto-ready, stay-open m… |
| **v5.8.6** | 2026-12-12 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/9d292667/releases/finlandia-minigames-5.8.6-mc26.3-fabric.jar) | [v5.8.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.6) | Release v5.8.6: 6 new Pack 2 1v1 ROUNDS arenas (18 total arenas) |
| **v5.8.5** | 2026-12-12 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/85ce793c/releases/finlandia-minigames-5.8.5-mc26.3-fabric.jar) | [v5.8.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.5) | v5.8.5: Unlimited-player ROUNDS FFA + 6 larger FFA arenas + watertight 2P maps + >50% auto-ready + stay-ope… |
| **v5.8.4** | 2026-12-10 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1585a00f/releases/finlandia-5.8.4-rounds-ffa.jar) | [v5.8.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.4) | Add files via upload |
| **v5.8.3** | 2026-12-10 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/e125c7a0/releases/finlandia-minigames-5.8.3-mc26.3-fabric.jar) | [v5.8.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.3) | Release v5.8.3: Tune Hard to Kill Dwarf to 20% smaller (0.80x) |
| **v5.8.2** | 2026-12-10 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/e57f8203/releases/finlandia-minigames-5.8.2-mc26.3-fabric.jar) | [v5.8.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.2) | Release v5.8.2: 9 new equal-odds ROUNDS upgrades (14 total) + fixed body scale syncing |
| **v5.8.1** | 2026-12-10 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/515c4bd9/releases/finlandia-minigames-5.8.1-mc26.3-fabric.jar) | [v5.8.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.1) | Release v5.8.1: ROUNDS equal-odds 5-upgrade rebalance, saturation fix & 6-arena terrain fixes |
| **v5.8.0** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/14371229/releases/finlandia-minigames-5.8.0-mc26.3-fabric.jar) | [v5.8.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.0) | v5.8.0: Brand-New Kit Evolution FFA (Stone Baseplate + Creative Winner Kit Editor + /enchant + /durability)… |
| **v5.7.2** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/69489755/releases/finlandia-minigames-5.7.2-mc26.3-fabric.jar) | [v5.7.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.2) | v5.7.2: ROUNDS smooth 3-second ROUND_PAUSE celebration before Perk Draft |
| **v5.7.1** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/ac102f85/releases/finlandia-minigames-5.7.1-mc26.3-fabric.jar) | [v5.7.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.1) | v5.7.1: Makers Wars II Newgen/Netherite Market, 6 Custom Borderless ROUNDS Arenas & Gameplay/UI Overhaul |
| **v5.7.0** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/41f83ab7/releases/finlandia-minigames-5.7.0-mc26.3-fabric.jar) | [v5.7.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.0) | v5.7.0: Add ROUNDS roguelike 1v1 card duel minigame |
| **v5.6.23** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7a2ac0d1/releases/finlandia-minigames-5.6.23-mc26.3-fabric.jar) | [v5.6.23](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.23) | v5.6.23: The Pit Permanent Gear Upgrades (7 tracks up to Netherite) + Instant Auto-Pop Golden Heads on kill |
| **v5.6.22** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7f74f2e4/releases/finlandia-minigames-5.6.22-mc26.3-fabric.jar) | [v5.6.22](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.22) | v5.6.22: Knockback Stick I cost lowered from 80 Iron to 40 Iron |
| **v5.6.21** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/87731222/releases/finlandia-minigames-5.6.21-mc26.3-fabric.jar) | [v5.6.21](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.21) | v5.6.21: Bouncy Bridge Egg phases cleanly through any wool (BlockTags.WOOL) |
| **v5.6.20** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7f787404/releases/finlandia-minigames-5.6.20-mc26.3-fabric.jar) | [v5.6.20](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.20) | v5.6.20: Netherite Sword (2e+2d+2g+2i), Netherite Pickaxe & Axe (1e+2d+2g+2i), Team Chestplates upgrade (32… |
| **v5.6.19** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/2a7949eb/releases/finlandia-minigames-5.6.19-mc26.3-fabric.jar) | [v5.6.19](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.19) | v5.6.19: Bouncy Balls (hand + bow), Bouncy Bridge Egg, Netherite Armor, price-sorted shops & gold-converted… |
| **v5.6.18** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/c2b62ca3/releases/finlandia-minigames-5.6.18-mc26.3-fabric.jar) | [v5.6.18](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.18) | v5.6.18: Authentic 1,352-ray blast physics & Electric Fence 1-heart + knockback |
| **v5.6.17** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/c104e10c/releases/finlandia-minigames-5.6.17-mc26.3-fabric.jar) | [v5.6.17](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.17) | v5.6.17: Add Electric Fence, Bramble Brick & Aegis Block defense blocks |
| **v5.6.16** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/97757298/releases/finlandia-minigames-5.6.16-mc26.3-fabric.jar) | [v5.6.16](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.16) | v5.6.16: stronger End Stone TNT blast resistance & two-pass ray shielding in Bed Wars |
| **v5.6.15** | 2026-12-09 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/bc0ad0a1/releases/finlandia-minigames-5.6.15-mc26.3-fabric.jar) | [v5.6.15](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.15) | v5.6.15: add Team Chests & Ender Chests to all 8 procedural Bed Wars maps (12/12 maps covered!), fix openin… |
| **v5.6.14** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/feb65fe0/releases/finlandia-minigames-5.6.14-mc26.3-fabric.jar) | [v5.6.14](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.14) | v5.6.14: add Unbreakable Diamond Axe to FFA default PvP kit hotbar |
| **v5.6.13** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/4470fb8c/releases/finlandia-minigames-5.6.13-mc26.3-fabric.jar) | [v5.6.13](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.13) | v5.6.13: fix behind-bed defense clearance across all Bed Wars maps & remove all launch pads from Bed Wars maps |
| **v5.6.12** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/a7a9d4a5/releases/finlandia-minigames-5.6.12-mc26.3-fabric.jar) | [v5.6.12](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.12) | v5.6.12: remove all admin panels (screen, P-key mixin, payloads, AdminPanelService) while keeping all 10 mi… |
| **v5.6.11** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1db9737e/releases/finlandia-minigames-5.6.11-mc26.3-fabric.jar) | [v5.6.11](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.11) | v5.6.11: 10 brand-new Crazy Arena Maps (5 themes x 2 modes: Shattered Earth / Orbital Crucible w/ 18 workin… |
| **v5.6.10** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/d7aaecd5/releases/finlandia-minigames-5.6.10-mc26.3-fabric.jar) | [v5.6.10](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.10) | v5.6.10: Expand The Pit (14 Perks, 26-Item Shop, 10s /pit spawn keeping gear) + Vanilla-Authentic Master To… |
| **v5.6.9** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/373f6e1c/releases/finlandia-minigames-5.6.9-mc26.3-fabric.jar) | [v5.6.9](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.9) | v5.6.9: Revert custom tooltips, block-only Maniac Miner & Haste Pool, -3 axe damage, all 34 custom items in… |
| **v5.6.8** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/2d0d3f85/releases/finlandia-minigames-5.6.8-mc26.3-fabric.jar) | [v5.6.8](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.8) | v5.6.8: Rainbow Master Tool (5 Emeralds, Iron Pick+Axe+Shovel+Shears, permanent), Void Totem -1 heart conta… |
| **v5.6.7** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/312f8d2b/releases/finlandia-minigames-5.6.7-mc26.3-fabric.jar) | [v5.6.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.7) | v5.6.7: Custom animated cube & octagon tooltips with item-themed Minecraft particles |
| **v5.6.6** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/d836d68b/releases/finlandia-minigames-5.6.6-mc26.3-fabric.jar) | [v5.6.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.6) | v5.6.6: Crisp 4x4 pixel-art Bed Wars shop currency & ingredient cost icons |
| **v5.6.5** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/f0567162/releases/finlandia-minigames-5.6.5-mc26.3-fabric.jar) | [v5.6.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.5) | v5.6.5: TNT Fall 98% pure-floating gravity chaos (1.79% support pins, cascading landslides & deck smash-thr… |
| **v5.6.4** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/e0b3ef1a/releases/finlandia-minigames-5.6.4-mc26.3-fabric.jar) | [v5.6.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.4) | v5.6.4: 4-frame animated TNT Bow + vanilla-based TNT Sword & Explosive Mace with red/white TNT accents |
| **v5.6.3** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7b0ccb37/releases/finlandia-minigames-5.6.3-mc26.3-fabric.jar) | [v5.6.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.3) | v5.6.3: Replace 9 Sky Hub outer minigame islands with redesigned handcrafted islands |
| **v5.6.2** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/667bc466/releases/finlandia-minigames-5.6.2-mc26.3-fabric.jar) | [v5.6.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.2) | v5.6.2: Jappa-style 16x16 pixel-art overhaul for all 10 TNT Fall sprites |
| **v5.6.1** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/6cc6122d/releases/finlandia-minigames-5.6.1-mc26.3-fabric.jar) | [v5.6.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.1) | v5.6.1: Add TNT Sword & Explosive Mace to TNT Fall |
| **v5.6.0** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/d495b1cf/releases/finlandia-minigames-5.6.0-mc26.3-fabric.jar) | [v5.6.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.0) | v5.6.0: Add TNT Fall 10th minigame (multi-layered gravity islands, 8-10s decaying leaf bridges, auto-lit TN… |
| **v5.5.7** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b7565881/releases/finlandia-minigames-5.5.7-mc26.3-fabric.jar) | [v5.5.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.7) | v5.5.7: Organic Alpine Sakura Sky-Hub center island & working Elytra Sky-Launch Pad |
| **v5.5.6** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/4baf1d64/releases/finlandia-minigames-5.5.6-mc26.3-fabric.jar) | [v5.5.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.6) | v5.5.6: Skeleton Turret 5 Gold + crisp item icons next to all Bed Wars shop price numbers (including dual-c… |
| **v5.5.5** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/4f7f7b90/releases/finlandia-minigames-5.5.5-mc26.3-fabric.jar) | [v5.5.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.5) | v5.5.5: Add Ride Pearl to Bed Wars (1 Ender Pearl + 1 Diamond, ride while flying, zero pearl damage) |
| **v5.5.4** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/9a6185b3/releases/finlandia-minigames-5.5.4-mc26.3-fabric.jar) | [v5.5.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.4) | v5.5.4: Add 8 new Bed Wars items (Pop-Up Tower, Dream Defender 120s, Bedbug 15s, Magic Milk, Sponge x4, Voi… |
| **v5.5.3** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/40a37b62/releases/finlandia-minigames-5.5.3-mc26.3-fabric.jar) | [v5.5.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.3) | Release v5.5.3: Bed Wars 1-Emerald Bridge Eggs + every-tick gap-free bridge engine |
| **v5.5.2** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/2084faf6/releases/finlandia-minigames-5.5.2-mc26.3-fabric.jar) | [v5.5.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.2) | Release v5.5.2: 5 new SkyWars maps (8 total across Mini 4P -> Mega 16P) |
| **v5.5.1** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/789d5c30/releases/finlandia-minigames-5.5.1-mc26.3-fabric.jar) | [v5.5.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.1) | Release v5.5.1: Open secret P-key Admin Panel to all players (strictly via P key) |
| **v5.5.0** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1faab482/releases/finlandia-minigames-5.5.0-mc26.3-fabric.jar) | [v5.5.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.0) | Release v5.5.0: Advancement Hunters + Classic Manhunt (random-seed worlds, 10-island Hub, 10-tab Admin Panel) |
| **v5.4.1** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5cf34fd8/releases/finlandia-minigames-5.4.1-mc26.3-fabric.jar) | [v5.4.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.4.1) | Release v5.4.1: Secret P-key Admin Panel for all 7 games + Closer bug-fixed 8-island Sky Hub |
| **v5.4.0** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/8cd4803e/releases/finlandia-minigames-5.4.0-mc26.3-fabric.jar) | [v5.4.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.4.0) | Release v5.4.0: Standalone The Pit (Gladiator Ring), Open-Void FFA Overhaul, 3 New 1v1 Bed Wars Maps & 3 Ne… |
| **v5.3.2** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/1f7ff78a/releases/finlandia-minigames-5.3.2-mc26.3-fabric.jar) | [v5.3.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.2) | Release v5.3.2: Grand Realms Sky Hub + Launch Pads, 16x16 Pure-Void FFA, SkyWars 32 Stone |
| **v5.3.1** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7efb55f8/releases/finlandia-minigames-5.3.1-mc26.3-fabric.jar) | [v5.3.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.1) | Release v5.3.1: Arbalist mob hitbox/arrow registration fixes, Sonic Boom 20s cooldown & 4 Emeralds, doubled… |
| **v5.3.0** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/74ce0f5e/releases/finlandia-minigames-5.3.0-mc26.3-fabric.jar) | [v5.3.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.0) | Release v5.3.0: Brand-new 16-chunk FFA, Bed Wars void-drop block, Invisibility hides armor, 1-6s Pillars, S… |
| **v5.2.0** | 2026-12-08 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/a3255c73/releases/finlandia-minigames-5.2.0-mc26.3-fabric.jar) | [v5.2.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.2.0) | Release v5.2.0: Unvault Dungeon of the Arbalist (100% MC 26.3 bug-fixed & cross-game isolated) + 6-Island H… |
| **v5.1.11** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/ed17a7a8/releases/finlandia-minigames-5.1.11-mc26.3-fabric.jar) | [v5.1.11](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.11) | Release v5.1.11: Haste Pool (1 Diamond, stacks with Maniac Miner) & Speed Pool (3 Diamonds) |
| **v5.1.10** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/176231ec/releases/finlandia-minigames-5.1.10-mc26.3-fabric.jar) | [v5.1.10](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.10) | Release v5.1.10: 8 Bed Wars gamemodes, scaled+split generators, /party, Player Finder compass, thin shading… |
| **v5.1.9** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/b602d468/releases/finlandia-minigames-5.1.9-mc26.3-fabric.jar) | [v5.1.9](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.9) | v5.1.9: Add authentic Hypixel 1v1 Bed Wars map (Ruins) with full 2-team support |
| **v5.1.8** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/7fe5ba69/releases/finlandia-minigames-5.1.8-mc26.3-fabric.jar) | [v5.1.8](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.8) | v5.1.8: Slap Fish 7 dur KB IV, 50% faster Decay Grates (~3.7s), Berserk Potion Instant Damage II |
| **v5.1.7** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/74a24e82/releases/finlandia-minigames-5.1.7-mc26.3-fabric.jar) | [v5.1.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.7) | v5.1.7: Center Knockback Stick 3D wrapped grip sleeve symmetrically on stick centerline (25%-75%) |
| **v5.1.6** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/19c4ebac/releases/finlandia-minigames-5.1.6-mc26.3-fabric.jar) | [v5.1.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.6) | v5.1.6: Block Sonic Boom at solid walls & add Slap Fish (10 durability, Knockback V, 3 Emeralds) |
| **v5.1.5** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/c1719320/releases/finlandia-minigames-5.1.5-mc26.3-fabric.jar) | [v5.1.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.5) | v5.1.5: Wrapped multi-line shop tooltips, flush 25%-75% banded KB sticks, and Berserk Potion |
| **v5.1.4** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/45c9ff31/releases/finlandia-minigames-5.1.4-mc26.3-fabric.jar) | [v5.1.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.4) | v5.1.4: Add Sonic Boom (Warden's Heart) Bed Wars Special ability |
| **v5.1.3** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/3fe5f236/releases/finlandia-minigames-5.1.3-mc26.3-fabric.jar) | [v5.1.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.3) | v5.1.3: Fire Stick, fast Decay Grates w/ 1s pause, golden-cork Strength potion, 3 banded KB sticks, corner … |
| **v5.1.2** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/c93783f2/releases/finlandia-minigames-5.1.2-mc26.3-fabric.jar) | [v5.1.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.2) | v5.1.2: SkyWars invisible locked chest tiers, open-triggered 1:00 (+10s/restock) floating timers, quiet res… |
| **v5.1.1** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/a0752fc8/releases/finlandia-minigames-5.1.1-mc26.3-fabric.jar) | [v5.1.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.1) | v5.1.1: Fix Ready-Up instant-unready double-fire (UseBlock+UseItem debounce) across all lobbies |
| **v5.1.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/504abe19/releases/finlandia-minigames-5.1.0-mc26.3-fabric.jar) | [v5.1.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.0) | v5.1.0: Brand-New Custom SkyWars (5 Chest Rarities, 45s Restocks, Enchanted Netherite, Fireworks & Maces) +… |
| **v5.0.10** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/dc4aa5e0/releases/finlandia-minigames-5.0.10-mc26.3-fabric.jar) | [v5.0.10](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.10) | Release v5.0.10: Always Day & No Weather, Instabreak Fix, Remove Elytra/Island Fall/Spleef & Vault Arbalist |
| **v5.0.9** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/8f9c7ea0/releases/finlandia-minigames-5.0.9-mc26.3-fabric.jar) | [v5.0.9](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.9) | Release v5.0.9: Permanent Daytime, Special-only shop, Blaze Rod FA3, Strength III 10s, Base Speed/Haste & D… |
| **v5.0.8** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/a982a1f4/releases/finlandia-minigames-5.0.8-mc26.3-fabric.jar) | [v5.0.8](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.8) | Release v5.0.8: Double Lunge Spear (10 Gold) & Loyalty I Trident (6 Emeralds) prices |
| **v5.0.7** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/89828c77/releases/finlandia-minigames-5.0.7-mc26.3-fabric.jar) | [v5.0.7](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.7) | Release v5.0.7: Bed Wars Special Shop Mace, Loyalty I Trident & Lightning Arrows |
| **v5.0.6** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/cde188b3/releases/finlandia-minigames-5.0.6-mc26.3-fabric.jar) | [v5.0.6](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.6) | Release v5.0.6: Bed Wars Special Shop tab + Lunge Spear (Wooden, Lunge III, Sharp III, 3 durability, 0 hung… |
| **v5.0.5** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5494be82/releases/finlandia-minigames-5.0.5-mc26.3-fabric.jar) | [v5.0.5](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.5) | Release v5.0.5: Pillars of Fortune drops a random item every 10-15 seconds |
| **v5.0.4** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/3f54a9dd/releases/finlandia-minigames-5.0.4-mc26.3-fabric.jar) | [v5.0.4](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.4) | Release v5.0.4: Fix Dungeon of the Arbalist mobs dropping vanilla boots, rotten flesh, carrots & XP orbs |
| **v5.0.3** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/06232438/releases/finlandia-minigames-5.0.3-mc26.3-fabric.jar) | [v5.0.3](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.3) | Release v5.0.3: Custom 8-Player/Solo Pillars of Fortune (30s BossBar all-item pool, 3x Fireballs & Bridge E… |
| **v5.0.2** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/c635943f/releases/finlandia-minigames-5.0.2-mc26.3-fabric.jar) | [v5.0.2](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.2) | Release v5.0.2: Fix Loading Terrain hangs, Hub Speed II + Jump Boost II, Elytra fireworks, Arbalist treasur… |
| **v5.0.1** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5d871318/releases/finlandia-minigames-5.0.1-mc26.3-fabric.jar) | [v5.0.1](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.1) | Release • finlandia • Minigames v5.0.1 (MC 26.3 Fabric): underground flush Hub beacon & full-sky leaf/anima… |
| **v5.0.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/64ba3e05/releases/finlandia-minigames-5.0.0-mc26.3-fabric.jar) | [v5.0.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.0) | Release • finlandia • Minigames v5.0.0 (MC 26.3 Fabric) |
| **v4.0.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/finlandia-minigames/raw/5b26b2ff/releases/finlandia-minigames-4.0.0-mc26.3-fabric.jar) | [v4.0.0](https://github.com/landrcy/finlandia-minigames/releases/tag/v4.0.0) | Add finlandia-minigames-4.0.0-mc26.3-fabric.jar (93 MB) direct download |

| **v3.0.2** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/658b0d29/mods/finlandia-minigames-3.0.2-mc26.3-fabric.jar) | [Commit `658b0d29`](https://github.com/landrcy/minecraft-mods/commit/658b0d29) | Fix Bed Wars darkness, Island Fall maps, Makers Wars multi-round & respawn, Arbalist raycasts/forceload/NBT, and lobby exit star |
| **v3.0.1** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/4f328680/mods/finlandia-minigames-3.0.1-mc26.3-fabric.jar) | [Commit `4f328680`](https://github.com/landrcy/minecraft-mods/commit/4f328680) | 2/3 rounded-up Bed Wars Ready-Up + bigger Small/Medium/Large maps |
| **v3.0.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/b62a19bb/mods/finlandia-minigames-3.0.0-mc26.3-fabric.jar) | [Commit `b62a19bb`](https://github.com/landrcy/minecraft-mods/commit/b62a19bb) | 4 authentic imported MC 26.3 Realms/Community maps + Void Bed Wars |
| **v2.0.1** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/a8a8ef0a/mods/finlandia-minigames-2.0.1-mc26.3-fabric.jar) | [Commit `a8a8ef0a`](https://github.com/landrcy/minecraft-mods/commit/a8a8ef0a) | Bed Wars bug run, Ghost Mode, Nothing Block border, no crafting/advancements |
| **v2.0.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/bae549d8/mods/finlandia-minigames-2.0.0-mc26.3-fabric.jar) | [Commit `bae549d8`](https://github.com/landrcy/minecraft-mods/commit/bae549d8) | Right-side HUD, Void Dimension, Star Selector & 6 Realms Minigames |
| **v1.0.0** | 2026-12-07 | [Download `.jar`](https://github.com/landrcy/minecraft-mods/raw/685d7997/mods/finlandia-minigames-1.0.0-mc26.3-fabric.jar) | [Commit `685d7997`](https://github.com/landrcy/minecraft-mods/commit/685d7997) | Original Finlandia Minigames release — Fabric 26.3 server+client HUD + Bed Wars! |

---

## Full Patch Notes (Newest → Oldest)

### `v5.12.2` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.12.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/f1b482c6/releases/finlandia-minigames-5.12.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.2

#### What's New in `v5.12.2` — `0.3s` Parry Window & Permanent Letter Wipe Blocks
- **Tighter `0.3s` (`6`-tick) Parry Window**:
  - Updated **ROUNDS `Parry Master`** base parry window from `0.5s` → **`0.3s`** (`6` ticks, scaling `+0.1s` per extra stack) and updated card lore & overlay text.
  - Updated **Katana Samurai Parry** (Gun Game / Testing Grounds) from `0.6s` → **`0.3s`** (`6` ticks) and updated tooltip & overlay text.
- **Letter Wipe — Wiped Blocks Disappear Forever**:
  - Removed the restore-up pass in `LetterWipeCycle` so every non-matching block wiped during a Letter Wipe sweep disappears **permanently**!

---

### `v5.12.1` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.12.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/d40112d0/releases/finlandia-minigames-5.12.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.1

#### What's New in `v5.12.1` — Letter Wipe Full Survival Mode Fix
- **Fixed Block Breaking & Full Survival Mode in Letter Wipe**:
  - Added `onBeforeBlockBreak`, `onUseBlock`, and `onAttackEntity` overrides to `LetterWipeGame` so players can freely mine, break, place, craft, and play full vanilla Survival in active Letter Wipe worlds (previously inherited `FinlandiaGame`'s default `onBeforeBlockBreak` returning `false`).
  - Explicitly enforced `GameType.SURVIVAL` on world spawn and respawn, and wired `/ready` in `FinlandiaArcadeManager.toggleReady` for Letter Wipe.

---

### `v5.12.0` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.12.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/6ca460b6/releases/finlandia-minigames-5.12.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.12.0

#### What's New in `v5.12.0` — Brand-New Minigame: **LETTER WIPE (Ported to MC 26.3!)**
- **Faithful MC 26.3 Port of `letterwipe-1.0.1`**:
  - Every interval (default `60s`, customizable in the Waiting Lobby: `30s / 45s / 60s / 90s / 120s`), a random letter **`A–Z`** is announced with Title + Chat + Pling sound.
  - **2 seconds later**, a 3×3-chunk vertical sweep wipes every block layer-by-layer (`5` layers/tick) from build limit down to bedrock, pauses 3 seconds at the bottom, then sweeps back up restoring every block & BlockEntity (chests, furnaces, signs, etc.) without spilling container loot — **only blocks whose English name starts with that letter survive!**
- **Fresh Random-Seed World Every Match + Auto-Delete Progress When Empty**:
  - Spins up a brand-new isolated random-seed Overworld + Nether + End trio (`finlandia:letterwipe_overworld`, `letterwipe_nether`, `letterwipe_end`) with isolated portal routing, fresh Ender Dragon fight, natural day/night, and snapshotted Survival advancements every match.
  - Once everyone leaves Letter Wipe, all sweeps cancel, Survival states/advancements restore cleanly, and `DynamicRandomWorldManager.disposeWorldTrio` closes & permanently deletes the isolated world folders from disk.
- **Sky Parkour Waiting Lobby, Config GUI & Commands**:
  - Customize Wipe Interval, Shared (Synced) vs Per-Player Letters, PvP, and Keep Inventory in the lobby GUI, plus use `/letterwipe now [a-z]`, `/letterwipe toggle|on|off`, `/letterwipe status`, or `/lw`!

---

### `v5.11.3` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.11.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1534cdb5/releases/finlandia-minigames-5.11.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.3

#### What's New in `v5.11.3` — Vaulted Class Trees
- **Class Trees Vaulted**: Removed **Class Trees** from active Game Selector rotation and `/play` aliases, restoring the clean **15-game** active showcase layout while preserving all Class Trees code and assets cleanly in the repository for future unvaulting.

---

### `v5.11.2` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.11.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5da40a9f/releases/finlandia-minigames-5.11.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.2

#### What's New in `v5.11.2` — Universal Class Trees Kill Tracking Fix!
- **Fixed Missing Kills on Magic, Fire/Burn, Necromancer Wraiths, Launch/Fall & Void Knock-Offs**:
  - Updated **Apprentice (Arcane Bolt)**, **Cryomancer (Glacial Spike)**, and **Arcanist (Chain Lightning)** to deal `indirectMagic(player, player)` damage instead of unattributed `magic()`/`freeze()` so spell kills always credit the caster!
  - Added universal damage-credit tracking (`onLivingDamage` + `resolveKiller`) for **BOTH players AND Arena Challenger bots**, covering **Necromancer Soul Wraith kills**, **Pyromancer/Elementalist fire burn ticks**, **Lumberjack/Titanfist/Heavyweight/Colossus/Monk knockback fall-damage kills**, **Trapper Snare Traps**, **Bow/Crossbow arrows**, and **Void knock-offs** (including 1v1 Duel wins!).
  - Added instant sidebar HUD refresh on every kill so your Class Kill progress updates with zero delay!

---

### `v5.11.1` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.11.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1dad0294/releases/finlandia-minigames-5.11.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.1

#### What's New in `v5.11.1` — True 3D Knuckle-Fitted Dual Brawler Gauntlets & One-Click `Unlock All Kits`!
- **True 3D Knuckle-Fitted Brawler Gauntlets (Both Hands!)**:
  - Rebuilt all 7 Brawler fist models (`ct_brawler_wraps`, `ct_heavy_gauntlets`, `ct_titan_fists`, `ct_grappler_wraps`, `ct_boxer_gloves`, `ct_monk_wraps`, `ct_champ_gloves`) from flat 2D sprites into **true multi-element 3D knuckle-encasing gauntlets** (sleeve, wrist cuff, front raised knuckle bar, punch cap, and thumb guard) mathematically centered directly over the player's actual 3D knuckles (`translation: [0.0, -2.0, 1.5]`) with a clean boxing-guard FPS pose!
  - All Brawler kits now equip a **matching left-knuckle 3D gauntlet in your Offhand** in both Battle Arena and Sky Hall preview (and on the Sky Hall Brawler Master NPC & Cyan Challenger bot!).
- **One-Click `✦ Unlock All Kits` Button in Class Trees**:
  - Added an enchanted Emerald **`✦ Unlock All Kits`** button on the top bar (**Slot 5**) of the Class Evolution Tree GUI (`ClassTreeMenu`): 1 click unlocks all **35/35 kits across all 5 classes** permanently, while keeping Shift-Click Prestige/Reset available anytime!

---

### `v5.11.0` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.11.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/bb903779/releases/finlandia-minigames-5.11.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.11.0

#### What's New in `v5.11.0` — Brand-New Minigame: **CLASS TREES** (`16` Active Minigames!)

#### 5 Color-Themed Classes × 3-Tier Branching Evolution Trees = **35 Unique Kits!**
Unlock Tier 2 branches at **`3` Class Kills** and Tier 3 Final Evolutions at **`10` Class Kills** (all kills & unlocks save permanently to disk, plus **Prestige Stars / Reset** in the Tree GUI!):
1. **Sword *(Crimson Red Wing)***: `Swordsman` → **`Greatsword`** (`Colossus`, `Crusader`) | **`Duelist`** (`Assassin`, `Blademaster`)
2. **Archer *(Emerald Green Wing)***: `Archer` → **`Marksman`** (`Sniper`, `Arbalist`) | **`Ranger`** (`Scout`, `Trapper`)
3. **Axe *(Amber Gold Wing)***: `Axeman` → **`Executioner`** (`Berserker`, `Juggernaut`) | **`Viking`** (`Raider`, `Lumberjack`)
4. **Magic *(Arcane Purple Wing)***: `Apprentice` → **`Elementalist`** (`Pyromancer`, `Cryomancer`) | **`Arcanist`** (`Stormcaller`, `Necromancer`)
5. **Brawler *(Electric Cyan Wing)***: `Brawler` → **`Heavyweight`** (`Titanfist`, `Grappler`) | **`Boxer`** (`Monk`, `Champion`)

#### 30 Authentic Vanilla-Style Custom Weapon Models (`16×16` Mojang Pixel-Density!)
- Crafted directly from vanilla Minecraft's exact pixel density & color palette with subtle silhouette & size upgrades: thicker **Greatsword**, massive broad **Colossus Claymore**, gold-guarded **Crusader Blade**, slim **Rapier**, compact **Dagger**, curved **Scimitar**, **5 animated 4-stage Bows** (`Longbow`, `Sniper Bow`, `Shortbow`, `Wind-Bow`, `Hunter Bow`), **6 vanilla Axes** (`Double-Bit Battleaxe`, `Cleaver`, `War-Axe`, `Viking Hatchet`, `Raider Axe`, `Timber Greataxe`), **6 Elemental Wands/Staffs**, and **7 Vanilla Knuckle-Wraps & Boxing Gloves**!

#### Floating 5-Wing Sky Hall, Drop-In Multi-Zone FFA Arena & 1v1 Duel Pad
- **5-Wing Colored Sky Hall (`Y = 92`)**: Features 5 decorated class wings with glowing 3D branching tree wall murals, 5 Class Master NPCs showcasing each class's weapon, a **54-slot interactive visual branching Evolution Tree GUI**, and an open glass-rimmed central drop-shaft!
- **Multi-Zone FFA Battleground (`Y = 64`)**: Jump straight down into a Stone/Quartz Center Coliseum surrounded by 5 biome-themed class sectors, sniper perches, 5 launch pads, and **4 solo-friendly Arena Challengers** so you can grind kills and unlock all 35 kits solo OR in multiplayer!
- **1v1 Duel Pad**: Step onto the South Gold Duel Pad with another player for a fenced 1v1 duel (+2 Bonus Class Kills to the winner!).
- **Game Selector Upgrade**: Expanded the Game Selector GUI to a clean symmetric 4×4 showcase grid displaying all **16 active minigames**!

---

### `v5.10.22` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.22-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/13a669d1/releases/finlandia-minigames-5.10.22-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.22

#### What's New in `v5.10.22`

#### Always-Anchored Swing Arms & Zero Cut-Offs
- Anchored 1st-person **Elastic Swinging Arms, Stretch Punch, Tank Cannon Barrel, Finger Gun Forearm, and Drill Torpedo Mounting Shaft** cleanly **behind the lower camera near-plane (`-look * 0.25..0.35`)** so they ALWAYS enter smoothly from the edges of your screen and **NEVER float disconnected or show a cut-off stump** at any angle or FOV!
- Embedded 3rd-person (`F5` & multiplayer) stretched arms deeply into the torso shoulder socket (`socketEmbed = 0.12`) so arms stay seamlessly locked to your body during fast swings and sharp turns.

#### Swarm Bow 100% Synced to Your Own Bow
- Added `SwingSwarmBowSyncMixin` (`BowItem.releaseUsing`) + live Bow-draw mirroring in `SwingSwarmManager`:
  - While you hold & draw your Bow, every selected Swarm clone **visibly raises & aims its tiny bow at your crosshair** right alongside you!
  - The **exact tick you release**, all selected clones unleash a synchronized mini-arrow volley matching your exact draw charge velocity, crit state, and aim point (while still passing cleanly through sibling clones & you!).
  - Auto-replenishes arrows in Swing / Testing Grounds so your Bow never runs dry.

#### Zero-Lag, Silky-Smooth Gun ADS (All Firearms & Scopes!)
- **99.8% Fewer Draw Calls on Scopes**: Replaced `GunScopeHudRenderer`'s 3,500-fill per-pixel scanline loop with **pre-rendered 512×512 anti-aliased PNG scope lens textures** (`scope_sniper.png` & `scope_railgun.png`) drawn in **1 single GPU `blit` call**!
- **Zero 20Hz Stutter & 0ms Input Latency**: Upgraded `GunClientState.getAdsBlend` for the local player to **frame-rate-independent nanosecond smoothing (~80ms snappy FPS transition)** so aiming down sights on every firearm (SA-35, Desert Eagle, M16A2, Barrett .50 BMG, Railgun, Compound Bow) is buttery smooth at your full monitor refresh rate!

---

### `v5.10.21` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.21-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5c2b3a57/releases/finlandia-minigames-5.10.21-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.21

#### What's New in `v5.10.21`

#### Swarm Friendly-Fire Immunity (Bow & Sword!)
- **Zero Clone-on-Clone or Owner-on-Clone Hits**: Added `SwingSwarmProjectileMixin` (`Projectile.canHitEntity`) so arrows fired by Swarm clones AND your own Bow pass cleanly right through sibling clones and you without ever colliding, bouncing, or dealing damage!
- Blocked Sword swings, sweeping attacks, explosions, and Swing ability raycasts from targeting or hurting your own Swarm clones (via owner UUID tags checked in `AttackEntityCallback`, `ALLOW_DAMAGE`, `SwingSwarmManager`, and `SwingEngine`).

#### Zero First-Person Obstruction
- Replaced all open-ended boxes with **closed 6-face directional-shaded 3D geometry** so cameras can never look inside hollow tubes!
- **Tank Cannon Barrel, Finger Gun, Drill Torpedo & Elastic Swing Arms** moved cleanly into **lower-right / outer-corner FPS positions** leaving the center reticle completely unobstructed!
- **Minecraft Boat** sits cleanly down at waterline below eye level, **Wings** anchor behind your shoulders (sweeping cleanly at peripheral edges), **Helicopter** spins overhead above eye level, and **Rolling Ball** hides its opaque shell around the 1st-person camera!

#### Multi-Segment Realistic Visual Overhaul (All 8 Body Forms!)
- **Authentic Minecraft Oak Boat**: Exact vanilla Minecraft Oak Boat hull (`oak_planks`, `spruce_planks` bench & oar shafts, `dark_oak_planks` gunwale rail trim, oarlocks & flat paddle blades), animated elliptical rowing oars, and authentic seated vanilla boat captain pose!
- **Realistic Multi-Segment Articulated Feathered Wings *(Distinct from Helicopter!)***: True 3-joint skeletal wing anatomy per side (**Humerus → Elbow Ulna → Wrist Manus**) with phase-lagged bird-wing wave motion, 4 upper covert plumes, **6 scalloped secondary flight feathers**, and **7 long splayed eagle primary flight feathers** (~5.4b wingspan; smoothly folds back behind your shoulders when standing on ground!).
- **Realistic Multi-Segment Helicopter *(Distinct from Wings!)***: Dorsal turbine backpack, vertical steel mast, octagonal swashplate hub, **4 long tapered gunmetal main rotor blades with bright yellow warning tip stripes**, **2.1b tapered rear tail boom**, angled vertical tail fin, horizontal stabilizers, **rapidly spinning 4-blade anti-torque tail rotor**, **twin tubular steel landing skids with 4 strut legs**, and compact seated pilot crouch!
- **Multi-Segment Upgrades for Tank, Finger Gun, Rolling Ball, Spring Coil & Drill Torpedo**: Armored Tank (caterpillar treads, 8 iron road wheels, sloped hull, rotating turret, 4-stage cannon + bore evacuator + muzzle brake), sculpted 5-part skinned Finger Gun (forearm, palm, pointed index barrel, cocked upright thumb hammer, 3 curled grip fingers), 3-band spinning Rolling Ball, 5-turn compressing 3D steel Spring Coil, and 4-stage Spiral Auger Drill with twin raised helical cutting flutes!

---

### `v5.10.20` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.20-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/43b12bfa/releases/finlandia-minigames-5.10.20-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.20

#### What's New in `v5.10.20`

#### Swing — SWARM Clones, Individual Control, Live Mimicry & Piece-by-Piece Full-Body Dissolve!
- **Summon Mini-Clones (`Slot 3` Swarm Controller)**: Spawn up to **10 tiny (`0.30×`) clones wearing your exact Minecraft skin** that walk around your legs and follow your orders!
- **Individual Clone Control**: Press **`[R]`** anytime (or pick `#1`–`#10` / `ALL` in the Swarm GUI) to command either the entire pack or a single highlighted clone (`LMB` commands them to sprint to where you aim, `RMB` opens the Swarm Menu).
- **Live Held-Item Mimicry**: Clones automatically mirror what you hold in your hand!
  - **Sword (`Slot 6`)**: Every clone equips a miniature sword and leaps/slashes nearby targets on your swing!
  - **Bow (`Slot 7`)**: Every clone equips a miniature bow and fires a synchronized mini-arrow volley where you aim!
  - **Blocks (`Slot 8`)**: Every clone equips miniature blocks and builds **scaled-down mini pillars** (`0.30×` `BlockDisplay` stacks!) right where you build!
- **Full-Body Dissolve into Swarm & Reassemble (`Slot 4` Dissolve / Reassemble)**:
  - **Piece-by-Piece Dissolve**: Your **Head** splits off first into jumping mini-clones → then your **Arms** → then your **Torso** → then your **Legs**, shrinking you into a **`0.32×` Lead Mini-Clone** blended right into your own pack!
  - **Piece-by-Piece Reassemble**: Trigger again to watch every mini-clone leap back into your core in reverse order (**Legs → Torso → Arms → Head**) to rebuild full-size Steve!
- **3 Bonus Swarm Hive Specials** (in Swarm Menu):
  - **Swarm Dogpile** — All clones rocket-pounce onto the nearest enemy/dummy at once!
  - **Living Swarm Tower** — Clones stack head-to-foot into a living totem tower and catapult you sky-high!
  - **360° Decoy Scatter** — Clones sprint out in a full 360° circle around you to confuse opponents!

#### Swing — 8 Full-Body Transformations (`Slot 2` Body Morphs Menu)
Morph your actual skinned player model (`SwingPlayerModelMixin`) + live 3D world-space attachments (`SwingLimbWorldRenderer`):
1. **Tank Form** — Flattened armored treads/hull + rotating 3D skin-cannon barrel! `LMB`: Explosive Tank Cannon Shell; `Shift+LMB`: Smoke Shell.
2. **Finger Gun** — Locked aiming right arm + 3D elastic finger barrel! `LMB`: Rapid-fire Elastic Bullets; `Shift+LMB`: Big-Bang Sonic Finger Blast!
3. **Boat Form + Auto-Boat on Water** — Automatically morphs into a sleek speedboat hull with paddling oar-arms whenever you splash into water (toggleable in menu)! Blazing water glide, `LMB`: Hydro-Boost, `Space`: Wave Hop!
4. **Rolling Ball** — Curls into a fast spinning rubber sphere with wall bounces & bowling-ball ram! `LMB`: Turbo Spin-Dash; `Space`: Super-Bounce!
5. **Wing Arms** — Giant wide flat skin-wings! Tap/hold `Space` to flap & **FLY**, `LMB`: Wing Gust knockback!
6. **Helicopter Arms *(Bonus)*** — Overhead spinning rotor-blade arms for smooth hover & vertical lift!
7. **Spring Coil *(Bonus)*** — Hold `Shift` to coil up your legs and launch **22+ blocks** skyward!
8. **Drill Torpedo *(Bonus)*** — Horizontal spinning 3D drill cone + `LMB` Rocket Drill Dash!

#### Swing Test Plaza — Speedboat Water Canal
- Added a dedicated **West Lagoon Speedboat Canal** (`X=-33..-20, Z=-12..+14`) right inside the Swing Test Plaza so you can dive straight in and test Auto-Boat Form immediately!

---

### `v5.10.19` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.19-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b4f67b9c/releases/finlandia-minigames-5.10.19-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.19

#### What's New in `v5.10.19`

#### ROUNDS Card Draft — 1 Free Reroll Per Match!
- Added a **`🎲 REROLL ALL CARDS (1 LEFT) [R]`** button directly on the ROUNDS Perk Card draft screen (also works via pressing **`R`** or typing `/rounds reroll`).
- Usable **once per match** to reroll all offered cards into a brand-new non-overlapping set!

#### Removed Perk
- **Birdy** — Vaulted from ROUNDS 1v1, ROUNDS FFA, Randomize, and the Testing Grounds Perks Tester.

#### 6 New Simple Arcade ROUNDS Perks *(78 active perks in FFA / 74 in 1v1 — all live-testable in Testing Grounds!)*
1. **Beehive** — `+2` Beehive Bombs per point; each bomb spawns **3 angry Bees** that chase & sting the nearest enemy (never targeting their thrower or allies!).
2. **Landmine** — `+3` Hidden Landmines per point; enemies stepping close trigger a **3.5 ❤** launch blast!
3. **Venom Blade** — Melee hits apply nerfed light **Poison I (2s)** and **cut ALL enemy healing by 50% for 4 seconds**!
4. **Fortress Wall** — `+2` Wall Capsules per point; right-click instantly erupts a **5×3 Cobblestone & Glass Barricade** in front of you!
5. **Crumble** — Arena blocks you sprint over crack and **vanish 1.5s later**, respawning after 6s (TNT-Run style!).
6. **Combo Chain** — Every consecutive hit without taking damage back adds **`+15%` bonus damage** (up to `+75%` at 5×; resets if hit!).

#### Direct Download (Minecraft 26.3 Fabric / Java 25 — Fabric API & Online Hosting Bundled)
- [finlandia-minigames-5.10.19-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b4f67b9c/releases/finlandia-minigames-5.10.19-mc26.3-fabric.jar)
- Mirror: [minecraft-mods/mods/finlandia-minigames-5.10.19-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/ab0a5757/mods/finlandia-minigames-5.10.19-mc26.3-fabric.jar)

---

### `v5.10.18` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.18-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/77230a49/releases/finlandia-minigames-5.10.18-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.18

#### What's New in `v5.10.18`

#### ROUNDS Perk Balance
- **Ant — 100% Fall Damage Immunity**: The **Ant** perk (`3×` smaller body/hitbox, `1 ❤` Max HP) is now completely immune to fall damage (raises `SAFE_FALL_DISTANCE` to `300` blocks and hard-cancels all fall damage in ROUNDS & Testing Grounds).

#### Direct Download (Minecraft 26.3 Fabric / Java 25 — Fabric API & Online Hosting Bundled)
- [finlandia-minigames-5.10.18-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/77230a49/releases/finlandia-minigames-5.10.18-mc26.3-fabric.jar)
- Mirror: [minecraft-mods/mods/finlandia-minigames-5.10.18-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/3fad81c5/mods/finlandia-minigames-5.10.18-mc26.3-fabric.jar)

---

### `v5.10.17` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.17-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/915a972c/releases/finlandia-minigames-5.10.17-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.17

#### What's New in `v5.10.17`

#### Removed Pop-Culture ROUNDS Perks
Vaulted all 6 pop-culture crossover upgrades so they no longer appear in ROUNDS 1v1, ROUNDS FFA, Randomize, or the Testing Grounds Perks Tester:
- **Kaioken**
- **Web-Shooters**
- **The Force**
- **Time Stop**
- **Blue Shell**
- **Domain Expansion** *(Super Rare)*

Active ROUNDS deck is now **73 perks in 3+P FFA** (**69 in 1v1**), with **Weeping Angel**, **One-Punch Man**, all **10 simple arcade upgrades**, and the **Ultra-Rare TITAN Raid Boss** + **3 exclusive Titan Boss Arenas** intact.

#### Direct Download (Minecraft 26.3 Fabric / Java 25 — Fabric API & Online Hosting Bundled)
- [finlandia-minigames-5.10.17-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/915a972c/releases/finlandia-minigames-5.10.17-mc26.3-fabric.jar)
- Mirror: [minecraft-mods/mods/finlandia-minigames-5.10.17-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/11a95067/mods/finlandia-minigames-5.10.17-mc26.3-fabric.jar)

---

### `v5.10.16` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.16-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/e57faa50/releases/finlandia-minigames-5.10.16-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.16

#### Direct Download (Minecraft 26.3 • Fabric / Java 25 — Fabric API Bundled!)
- **Primary**: https://github.com/landrcy/finlandia-minigames/raw/e57faa50/releases/finlandia-minigames-5.10.16-mc26.3-fabric.jar
- **Mirror**: https://github.com/landrcy/minecraft-mods/raw/e72dae23/mods/finlandia-minigames-5.10.16-mc26.3-fabric.jar

#### Patch Notes (`v5.10.16`)
- **3 Exclusive TITAN-Only Raid Boss Arenas (27 ROUNDS Arenas Total!)** — ONLY unlock once a player drafts the Ultra-Rare **`TITAN`** perk! The Titan ALWAYS spawns on the dedicated North Boss Throne facing all Allied Hunters lined up on the South Staging Gallery:
  1. **The Sunken Colosseum** *(Circular Enclosed Dome)* — Underground 4-stairwell catacomb labyrinth, glowing glass crypt floor grate, 360° upper spectator ring, toppled marble columns, wrecked war-chariot & Imperial Titan Gate!
  2. **Blackheart Cavern** *(Organic Enclosed Volcanic Cave)* — Sealed glowing magma chasm crossed by a 7-wide Boss Bridge, high Y=15 iron suspension sky-bridge, Dwarven forge ledges, amethyst crystal spires & subterranean mine-shaft tunnels!
  3. **Aetheria Citadel** *(5-Island Floating Sky-Archipelago)* — Titan Gothic Sky-Cathedral Island (North), Observatory Island + Under-Island Crypt Tunnel (Center), Twin Bell-Spire Isles with Azalea Sky-Trees (East/West), and Hunter Sky-Dock with docked air-skiff (South)!
- **10 New Simple Arcade Upgrades in ROUNDS** *(equal-odds, stackable & live-testable in Testing Grounds — 79 active perks total!)*:
  1. **Bloodlust** — Every 3rd hit heals `1.5 ❤` & grants `2s` of Speed I!
  2. **Smoke Bomb** — `+2` Smoke Bombs deploying a `4s` blinding smoke cloud while giving YOU Speed II!
  3. **Spring Boots** — Permanent Jump Boost II, `+50%` Safe Fall & a right-click **Spring Charm** Super-Leap (`4s` cd, 0 fall dmg)!
  4. **Firecracker** — 3-use **Firecracker Crossbow** shooting explosive splash firework rockets (`3.5 ❤` AoE blast + knockback)!
  5. **Heavy Hitter** — `+1.5` Flat Bonus Damage & `+45%` Extra Knockback dealt on every melee swing (`-10%` Move Speed)!
  6. **Flashbang** — `+2` Flashbangs that blind, slow & glow enemies within 6 blocks for `2.5s`!
  7. **Second Wind** — Drop below `4 ❤` once per point → auto-heal `+4 ❤`, `3s` Speed II & Resistance I!
  8. **Lead Boots** — Every hit weighs enemies down (`+75%` Gravity & Slowness I for `3s` — drags flyers right out of the sky!)
  9. **Hot Potato** — Melee hit tags an enemy with a `6s` ticking bomb! They must hit someone to pass it back or **BOOM (`5 ❤`)**!
  10. **Disarm** — Every 5th melee hit scrambles your enemy's held hotbar slot + deals `+1.5 ❤` bonus damage!

---

### `v5.10.15` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.15-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/aa577e1e/releases/finlandia-minigames-5.10.15-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.15

#### Direct Download (Minecraft 26.3 • Fabric / Java 25 — Fabric API Bundled!)
- **Primary**: https://github.com/landrcy/finlandia-minigames/raw/aa577e1e/releases/finlandia-minigames-5.10.15-mc26.3-fabric.jar
- **Mirror**: https://github.com/landrcy/minecraft-mods/raw/378b411f/mods/finlandia-minigames-5.10.15-mc26.3-fabric.jar

#### Patch Notes (`v5.10.15`)
- **Bigger Compound Bow**: Scaled up the Compound Bow across 1st-person (`0.36 → 0.62`), 3rd-person, and GUI views and removed the huge horizontal forearm overlay blocking the screen, with clean bow draw-pullback animation.
- **Samurai Katana Overhaul (Sheath, Draw, Iaido Quick-Slash & Parry)**:
  - Katana now starts **sheathed at your hip/side** (no more floating scabbard next to the blade!).
  - Press **`R`** or **`Shift + Right-Click`** to **unsheathe** (keep bare blade out) or **re-sheathe** it.
  - **Left-Click while Sheathed** triggers an explosive **Iaido Quick-Slash** (4.8-block flash-draw dash + crescent slash for 10.5 dmg, snapping straight back into the sheath!).
  - **Right-Click** activates a **0.6s Samurai Parry Stance** (auto-draws if sheathed) that negates 100% incoming damage, stuns melee attackers, reflects 50% damage, and refunds half cooldown!
- **All ROUNDS Perks in Testing Grounds**: Added a glowing **`✦ ROUNDS Perks Tester`** button in Slot 54 of the Testing Grounds Armory — browse, stack, remove, and live-test all **69 active ROUNDS perks** (including Super Rares & TITAN!) right in the range.
- **Ultra-Rare FFA-Only Super-OP Perk: `TITAN` (1 vs. EVERYONE Raid Boss!)**:
  - Only rolls in **3+ player FFA** matches at an ultra-rare rate (max 1 Titan per match).
  - Turns the match into **1 vs. EVERYONE** — all other players become **Allied Hunters** (friendly fire OFF!).
  - Dynamically scales HP, body size, reach, Netherite armor, buffs, **Huge Titan Greatsword**, **Huge Titan Greatbow**, live **RED Titan Boss Bar**, and **Seismic Stomp** shockwaves based on how many Hunters you're fighting!
  - Includes a built-in **Titan-only map pool hook** ready for your custom Titan maps!

---

### `v5.10.14` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.14-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/96766d6e/releases/finlandia-minigames-5.10.14-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.14

#### What's New in v5.10.14
- **Fixed Game Selector Menu Title Overflow**: Removed `(15 Games)` from the chest GUI header so `• finlandia • Game Selector` fits cleanly inside the menu border.

#### Direct Download
- **[Download finlandia-minigames-5.10.14-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/96766d6e/releases/finlandia-minigames-5.10.14-mc26.3-fabric.jar)** (Minecraft 26.3 Fabric • Java 25 • Fabric API & Online World Hosting bundled!)

---

### `v5.10.13` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.13-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b8a6a465/releases/finlandia-minigames-5.10.13-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.13

#### What's New in v5.10.13

#### Electromagnetic Railgun Charge-Up (More Damage + Bigger Laser!)
- **Hold Left-Click to Charge -> Release Left-Click to Fire** (works smoothly both in hipfire AND while aiming through the Cyan Holographic Scope!).
- **Escalating Audio & Visual Charge Feedback**: Rising electromagnetic pitch hum + 100% Overcharge lock chime, first-person coil vibration, and a live **Charge Meter** (`⚡ 0%..100%` -> pulsing **`⚡ OVERCHARGED 100%`**) shown in both hipfire and inside the Railgun scope!
- **Scaled Damage & EMP**: Scales from quick-tap (`10` body / `17` headshot) up to **`24` body / `41` headshot (instant 1-tap!)** at 100% charge, plus wider EMP Chain-Lightning (`3.8 -> 6.6` blocks), higher chain damage (`4 -> 8.5`), and up to `8` pierces!
- **Massively Scaled 3D Laser Beam**: Beam thickness scales **`1.0x -> 3.1x`**, streak length scales **`4.2 -> 9.8` blocks**, adds a blazing white-hot inner plasma core + additive cyan-violet overcharge aura, denser expanding `finlandia:railgun_plasma` shockwave rings, and a layered Sonic Boom cannon blast!

#### Big Floating Glass Sky Parkour Pre-Game Lobbies (All 9 Ready-Up Games!)
Upgraded every ready-up waiting lobby (*Bed Wars, SkyWars, Pillars of Fortune, TNT Fall, ROUNDS, Gun Game, Kit Evolution FFA, Manhunt, and Advancement Hunters*) via unified `SkyParkourLobbyBuilder`:
- **Big 33×33 Floating Glass Sky Platform** (`±16` blocks) with per-game colored glass accent ring, Smooth Quartz border, Sea Lantern lights, central Spawn Medallion, and Emerald Start Pad.
- **Big 48-Block Tall Invisible Barrier Border (`Blocks.BARRIER`)** around the entire `±16` perimeter + sky roof so nobody can fall off while keeping the sky view completely open.
- **44-Jump Progressive Skyward Parkour Tower** climbing **40 blocks into the sky** across 4 color-coded tiers:
  1. **Easy (`dy = 1..10`)**: Wide `2×2` Lime/Emerald pads -> Checkpoint 1
  2. **Medium (`dy = 11..20`)**: `1×1` Cyan/Light-Blue blocks & diagonals -> Checkpoint 2
  3. **Hard (`dy = 21..30`)**: Orange/Gold + freestanding Iron Bars posts + **Blue Ice 4-Block Sprint Runway** -> Checkpoint 3
  4. **Extreme (`dy = 31..40`)**: Magenta/Amethyst + **1-Block Amethyst Neo Wall-Wrap** + narrow End Rod posts + **4-Block Flat Sky Sprint Jump** -> **`5×5` Gold, Diamond & Beacon Sky Summit Crown**!

#### Direct Download
- **[Download finlandia-minigames-5.10.13-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b8a6a465/releases/finlandia-minigames-5.10.13-mc26.3-fabric.jar)** (Minecraft 26.3 Fabric • Java 25 • Fabric API & Online World Hosting bundled!)

---

### `v5.10.12` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.12-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7bd97d34/releases/finlandia-minigames-5.10.12-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.12

#### What's New in v5.10.12

#### Glowing Video-Game Yellow VFX Bullets
- **Upgraded `FinlandiaBulletRenderer`**: Every ballistic firearm (**SA-35**, **Desert Eagle**, **M16A2**, **Barrett .50 BMG**) now shoots an aerodynamic **pointed white-hot & vivid video-game yellow 3D bullet** with:
  - Long **4-plane tapered golden-yellow tracer streak** (`1.65`–`3.45` blocks, readable from every camera angle)
  - **Additive emissive yellow glow halo (`RenderTypes.eyes`)** so bullets genuinely shine in flight like an FPS video game
- **Electromagnetic Railgun** also upgraded with a blazing cyan-white plasma lance + additive cyan halo!

#### 6 Custom Animated Gun Particles (35 Custom 16×16 Pixel-Art Frames)
- **`finlandia:muzzle_flash`** (6 frames): Full-bright white-gold starburst tactical muzzle flash with random roll angle on every shot
- **`finlandia:bullet_tracer`** (5 frames): Glowing video-game yellow diamond tracer spark trailing behind every yellow bullet
- **`finlandia:impact_spark`** (6 frames): Fiery golden-orange ricochet sparks spraying outward along block normals and bouncing off walls/floors with gravity
- **`finlandia:shell_casing`** (6 frames): 3D-shaded tumbling shiny brass spent shell casings ejected with real velocity out of the breech and bouncing on the ground
- **`finlandia:railgun_plasma`** (6 frames): Expanding electric cyan-white plasma shockwave rings for Railgun muzzle, flight trail, and EMP impacts
- **`finlandia:gun_smoke`** (6 frames): Soft translucent wispy cordite gunsmoke rising gently after shots and impacts

#### Direct Download
- **[Download finlandia-minigames-5.10.12-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7bd97d34/releases/finlandia-minigames-5.10.12-mc26.3-fabric.jar)** (Minecraft 26.3 Fabric • Java 25 • Fabric API & Online World Hosting bundled!)

---

### `v5.10.11` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.11-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/021f431c/releases/finlandia-minigames-5.10.11-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.11

#### What's New in v5.10.11

#### Clean 3D Iron Sights (M16A2, Desert Eagle, SA-35)
- **Fixed ADS blocking the crosshair**: Re-calculated exact camera-space iron-sight alignment for every firearm, added hip-fire cant counter-yaw (`+2°` / `+3°`) so barrels straighten dead-center instead of angling diagonally across the screen, and tuned eye-relief Z offsets so stocks/receivers never clip the camera even during full-auto recoil.
- **Carved true open 3D iron sights** directly into the weapon models:
  - **M16A2 5.56mm Rifle**: Split the solid carry-handle rear block into an open rear sight channel + lowered bridge + iconic A-frame protective wings & thin center front sight post.
  - **Desert Eagle .429 DE**: Carved a crisp open U-notch combat rear sight & sleek front blade.
  - **SA-35 Hi-Power 9mm**: Refined the front sight post for crisp daylight inside the rear notch.
- **Glowing fiber-optic front-sight pip**: While aiming down iron sights, the bulky vanilla `+` crosshair cleanly hides (`GunCrosshairMixin`) and is replaced by a subtle 2×2 tritium aiming pip (emerald green on SA-35 & M16A2, amber gold on Desert Eagle).

#### Clean Full-Screen Scopes (Barrett M82A1 & Electromagnetic Railgun)
- Upgraded both scopes to **smooth 1-pixel circular apertures** with clean housing bezels, faster fade-in (`ads >= 0.48`), suppressed vanilla `+` crosshair, and razor-clean duplex Mil-Dot (**Barrett `3.2x .50 BMG`**) and Cyan Holographic (**Railgun `2.1x GAUSS`**) reticles.

#### Direct Download
- **[Download finlandia-minigames-5.10.11-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/021f431c/releases/finlandia-minigames-5.10.11-mc26.3-fabric.jar)** (Minecraft 26.3 Fabric • Java 25 • Fabric API & Online World Hosting bundled!)

---

### `v5.10.10` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.10-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/01e21daa/releases/finlandia-minigames-5.10.10-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.10

#### What's New in v5.10.10 (MC 26.3 Fabric)

#### Direct Download (Single All-in-One JAR — Fabric API & Online Hosting Bundled!)
- **Direct JAR**: https://github.com/landrcy/finlandia-minigames/raw/01e21daa/releases/finlandia-minigames-5.10.10-mc26.3-fabric.jar
- **Mirror JAR**: https://github.com/landrcy/minecraft-mods/raw/f74dc87c/mods/finlandia-minigames-5.10.10-mc26.3-fabric.jar

#### Patch Notes — 6 Original Pop-Culture ROUNDS Perks!
- **`Kaioken`** *(Dragon Ball)*: Right-click your Aura to **TOGGLE ON/OFF** anytime for **2× All Damage**, **Speed III**, and **+1 Block Reach** with a crackling red-gold aura — drains **0.5 ❤/s** while active (auto-deactivates at ½ ❤ so it won't kill you itself!).
- **`Web-Shooters`** *(Spider-Man)*: **6 Web Shots** (+2 on FFA kill) — hit an enemy to trap them in a **2.5s auto-clearing Web Prison + Hotbar Disarm**, or shoot a wall/ceiling to **Pendulum Web-Swing** across the arena!
- **`The Force`** *(Star Wars)*: Right-click Force Focus (7s cd) to telekinetically **GRAB** an enemy, lift & hold them right in front of your crosshair for **1.5s** (dealing choke ticks), then **HURL** them violently wherever you're aiming!
- **`Time Stop`** *(JoJo — Za Warudo)*: Right-click Chronos Watch (12s cd) to **STOP TIME** for **2.0s**, freezing all enemies & mid-air projectiles — every hit you land is **STORED** and detonates simultaneously when Time Resumes!
- **`Blue Shell`** *(Mario Kart)*: Launch a **homing winged Spiny Blue Shell** (+1 on FFA kill) that curves around obstacles to hunt the **1st-place leader** and blast them sky-high for **4 ❤**!
- **`Domain Expansion`** *(Jujutsu Kaisen — `✦ SUPER RARE ✦`)*: Expand a **10-block Infinite Void Dome** for **4.5s** that **FREEZES & BLINDS** every enemy inside while granting you **Speed II & +35% Damage** — balanced by **-25% Max HP** and **6s Cursed Burnout** (`Weakness II`, `Slowness II`, `+30%` damage taken) after the Domain collapses!

---

### `v5.10.9` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.9-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/9c2a9eec/releases/finlandia-minigames-5.10.9-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.9

#### What's New in v5.10.9 (MC 26.3 Fabric)

#### Direct Download (Single All-in-One JAR — Fabric API & Online Hosting Bundled!)
- **Direct JAR**: https://github.com/landrcy/finlandia-minigames/raw/9c2a9eec/releases/finlandia-minigames-5.10.9-mc26.3-fabric.jar
- **Mirror JAR**: https://github.com/landrcy/minecraft-mods/raw/8a641b41/mods/finlandia-minigames-5.10.9-mc26.3-fabric.jar

#### Patch Notes — 4 More Unique ROUNDS Perks
(Joining **Juggernaut Charge** & **Portal Gun**, already added in `v5.10.8`!)
- **Frostbite**: Hits apply **Slowness II + Powder Snow Freeze overlay** for 2.5s and deal **+25% bonus shatter damage** against slowed/frozen enemies, balanced by taking **+25% extra Fire damage**.
- **Ricochet**: Arrows **bounce off arena walls up to 3×** (`+1` bounce per extra stack) and gain **+25% damage per bounce**! Also grants an unbreakable Bow + 3 Arrows (or +3 Arrows if you already own a Bow).
- **Grapple Hook**: Starts with a **5-use Grappling Hook** (recharges `+1` use on kill in 3+ player FFA!) — hook an enemy to **YANK** them straight into you (`1 ❤` snap), or hook any solid block to **ZIP** straight toward it with safe fall landing!
- **Parry Master**: Right-click your Sword for a **0.5s Golden Parry Stance** (4s cooldown) — blocking an incoming attack **negates 100% damage**, **STUNS the attacker for 1s**, and **reflects 50% damage** right back!

---

### `v5.10.8` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.8-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/a1f8439c/releases/finlandia-minigames-5.10.8-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.8

#### What's New in v5.10.8 (MC 26.3 Fabric)

#### Direct Download (Single All-in-One JAR — Fabric API & Online Hosting Bundled!)
- **Direct JAR**: https://github.com/landrcy/finlandia-minigames/raw/a1f8439c/releases/finlandia-minigames-5.10.8-mc26.3-fabric.jar
- **Mirror JAR**: https://github.com/landrcy/minecraft-mods/raw/8109fad4/mods/finlandia-minigames-5.10.8-mc26.3-fabric.jar

#### Patch Notes — 5 New ROUNDS Perks
- **Juggernaut Charge**: Sprint for 2s in a line to charge a fiery Ram — colliding with an enemy slams them for **3 ❤** (+3 ❤ per stack) + huge directional knockback! Stopping sprint or turning sharply cancels the charge.
- **Portal Gun**: Right-click to shoot linked **Blue & Orange Portals** onto arena surfaces (36m range; Shift+Right-click to clear). Players, knocked enemies, and projectiles warp cleanly out the exit portal with preserved momentum!
- **Magnetizer**: Right-click to **YANK** all nearby enemies & projectiles toward you (8s cooldown, recharges on kill in FFA); **Shift+Right-click** reverses polarity to **REPEL** enemies and deflect incoming projectiles!
- **Mimic (Multiplayer FFA Only, 3+ Players)**: Killing a player **STEALS 1 of their perks** (1 per Mimic stack), immediately applying its stats & gear mid-fight and transferring the perk badge!
- **Mirror Match (`✦ SUPER RARE ✦`)**: Reflects **50%** of ALL damage you take (both melee & projectiles!) directly back at the attacker, balanced by **40% less outgoing damage** (stacks cleanly).

---

### `v5.10.7` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/56845a77/releases/finlandia-minigames-5.10.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.7

#### What's New in v5.10.7 (MC 26.3 Fabric)

#### Direct Download (Single All-in-One JAR — Fabric API & Online Hosting Bundled!)
- **Direct JAR**: https://github.com/landrcy/finlandia-minigames/raw/56845a77/releases/finlandia-minigames-5.10.7-mc26.3-fabric.jar
- **Mirror JAR**: https://github.com/landrcy/minecraft-mods/raw/f280bd23/mods/finlandia-minigames-5.10.7-mc26.3-fabric.jar

#### Patch Notes
- **ROUNDS — Grow Ray Buffed to +10% Per Hit**: Every melee or projectile hit now increases the enemy's size by **+10% base scale** per stack (up from +5%).
- **Zero-Collision Spectators Across ALL Minigames**:
  - Upgraded **Bed Wars**, **SkyWars**, **Pillars of Fortune**, **Manhunt**, and **Kit Evolution FFA** from legacy Adventure/Invisibility Ghost Mode to true Minecraft **Spectator Mode** (`GameType.SPECTATOR`) — zero player collision, zero block collision, zero arrow/fireball/projectile blocking, and zero block-placement interference.
  - Reinforced **TNT Fall** & **ROUNDS** spectators every tick so nothing can bump them out of Spectator Mode.
  - Added explicit spectator filters to all custom AOE blasts & abilities (ROUNDS Demolitionist TNT, BedWars Fireball, Phoenix Rebirth knockback, Gun Game bullet deflection, Pit Fireball, and Testing Grounds Sonic Boom).

---

### `v5.10.6` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/19179ded/releases/finlandia-minigames-5.10.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.6

#### What's New in v5.10.6 (MC 26.3 Fabric)

#### Direct Download (Single All-in-One JAR — Fabric API & Online Hosting Bundled!)
- **Direct JAR**: https://github.com/landrcy/finlandia-minigames/raw/19179ded/releases/finlandia-minigames-5.10.6-mc26.3-fabric.jar
- **Mirror JAR**: https://github.com/landrcy/minecraft-mods/raw/1c844845/mods/finlandia-minigames-5.10.6-mc26.3-fabric.jar

#### Patch Notes
- **New ROUNDS Perk — Giant**: Makes you **2× bigger**, grants **+2 block reach**, **2× melee & bow damage**, and **2× Max HP** (40 HP), balanced by a **5× longer attack cooldown**. Stacks cleanly with Giant Sword and all other perks.
- **ROUNDS Live Arena Spectating + Fighter Health HUD**: Eliminated fighters (and mid-match joiners) now immediately enter free-flying **Spectator Mode** inside the arena airspace (clamped so you can't drift off the map) with a live color-coded Action Bar HUD showing every surviving fighter's exact hearts (`👁 Alice ❤9.5/10 • Bob ❤4.0/10`).
- **Enclosed Glass Lobby + 10-Jump Lobby Parkour**: Rebuilt the overhead ROUNDS glass viewing deck into a 100% enclosed 7-block-tall glass box with a full skylight roof (no more jumping out the top!) and a spiraling **10-Jump Lobby Parkour Course** with an Emerald Start Pad and Golden Finish Pad celebration.
- **Fixed Online Singleplayer Multiplayer Hosting (`✦ Host Online` / `/host`)**:
  - Fixed the root cause where `e4mc`'s `*.e4mc.link` address was never captured because `Mirror.addMessage` bypasses Fabric's `ClientReceiveMessageEvents.GAME` (added `OnlineHostChatCaptureMixin` directly on `ChatComponent.addClientSystemMessage`).
  - Properly handles re-hosting on an already-published integrated server and refreshes social presence.
  - Added an automatic **pure-Java TCP fallback relay** (`BoreTcpTunnel` → `bore.pub`) for networks that block QUIC/UDP, plus a manual **`TCP Relay`** switch button in the Host World screen.

---

### `v5.10.5` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/077aeefe/releases/finlandia-minigames-5.10.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.5

#### Direct Download
- **[finlandia-minigames-5.10.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/077aeefe/releases/finlandia-minigames-5.10.5-mc26.3-fabric.jar)** (Fabric API & Online Singleplayer Hosting bundled inside!)
- Mirror: [landrcy/minecraft-mods](https://github.com/landrcy/minecraft-mods/raw/e8163c88/mods/finlandia-minigames-5.10.5-mc26.3-fabric.jar)

#### What's New in v5.10.5
- **Gun Game / Testing Grounds — Fixed ADS Popping & Animated Tactical Compound Bow**:
  - Fixed the ADS equip-bounce bug where guns kept dropping and popping back up while holding Right-Click or shooting (`GunHandStabilityMixin` + `GunInputMixin.startUseItem` intercept).
  - Rebuilt the **Tactical Compound Bow** with 4 animated 3D pullback models (idle with NO floating arrow → nocked → half-draw V-string → full-draw V-string), fixed upright 1st-person pose + string-pulling support hand, and native **Hold Right-Click to Draw → Release to Fire** (plus Left-Click quick-shot).
- **ROUNDS — Multiplayer FFA Overhaul (8 Spawns + Kill-Chain Recharges)**:
  - Expanded all 6 FFA maps (`Space Station`, `Matrix Construct`, `Cyberpunk Rooftops`, `Atlantis Sanctum`, `Steampunk Airship`, `Glacial Canyon`) from 4 → **8 distinct spawn points**.
  - **One-Punch Man** now **recharges +1 One Punch on every kill** for FFA kill chains! In 3+ player FFA, kills also recharge **Sniper** (+1 arrow), **THE MACE** (+1 dur / Wind Charge), **Dash Spear** (+1 dur), **Swapper**, **Decoy Clone**, and **Gravity Well**.
- **ROUNDS — Counters to Phoenix & Last Breath + 15s Last Breath + 3-Durability Spear**:
  - **Last Breath** cooldown increased from 6s → **15 seconds** (stacking: `15s → 12s → 9s → 6s`).
  - **New Perk — Soul Breaker**: Killing blows **shatter Last Breath** AND **extinguish Phoenix rebirth**, plus **+20% execute damage** vs enemies under 40% HP.
  - **Universal Counters**: **Void knockouts** & **Storm Circle** kills pierce both **Last Breath** & **Phoenix**, and killing a **Phoenix** player in **Water** extinguishes their flames!
  - **Dash Spear** now has **3 durability** (up from 1).
- **ROUNDS — Fixed Water Traps Across All Maps**:
  - Made the water pools on **Sakura Torii**, **Amethyst Cavern**, and **Atlantis Sanctum** 100% **flush walk-out** so players (even tiny Ant or Tank!) can never get permanently stuck in water.

---

### `v5.10.4` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/cd6394e9/releases/finlandia-minigames-5.10.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.4

#### Direct Download
- **[finlandia-minigames-5.10.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/cd6394e9/releases/finlandia-minigames-5.10.4-mc26.3-fabric.jar)** (27 MB — Fabric API & Online Hosting bundled!)
- Mirror: [landrcy/minecraft-mods](https://github.com/landrcy/minecraft-mods/raw/287f6085/mods/finlandia-minigames-5.10.4-mc26.3-fabric.jar)

#### What's New in v5.10.4
- **Bundled Fabric API (`0.169.0+26.3`)**: Fabric API is now built directly into the Finlandia JAR via Jar-in-Jar! You only need Fabric Loader + this single `.jar` in `mods/` (if you already have Fabric API installed, Fabric Loader cleanly deduplicates it with zero conflicts).
- **Essential-Style Online Singleplayer World Hosting (powered by bundled `e4mc 6.2.3`)**:
  - Click **✦ Host Online** in the Singleplayer Pause Menu (or run `/host`) to share your singleplayer world over the internet — no port forwarding or server setup needed!
  - Sleek Host Panel with **1-click Copy Join Address** (`*.e4mc.link`), **Show/Hide IP** streamer privacy toggle, **Game Mode / Cheats / Friends-Only Whitelist** toggles, **+ Whitelist** friend invite input, live **Online Players** list with **OP / DeOP / Kick** buttons, and **■ Stop Hosting** without leaving your world.
- **ROUNDS Crash Fix**: Fixed the `EncoderException` / `DecoderException` crash when picking or removing perks (especially in 3+ player matches or long games with many stacked perks).

---

### `v5.10.3` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/55dacb94/releases/finlandia-minigames-5.10.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.3

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Direct JAR:** https://github.com/landrcy/finlandia-minigames/raw/55dacb94/releases/finlandia-minigames-5.10.3-mc26.3-fabric.jar
- **Mirror JAR:** https://github.com/landrcy/minecraft-mods/raw/94a6912c/mods/finlandia-minigames-5.10.3-mc26.3-fabric.jar

#### Patch Notes (v5.10.3)
- **ROUNDS — 1-Minute Shrinking Storm Circle:** At 0:50 a 10-second thunder countdown warns players, and at 1:00 a glowing 64-sided translucent purple 3D Storm Circle cylinder activates around the arena edge and shrinks smoothly down to a 3.0m center brawl ring (1:45) and 0.5m crush (2:00), dealing 1.0–1.5 hearts/sec storm damage with a purple screen edge vignette outside the circle. Resets cleanly every point!
- **ROUNDS — High-Midair Airborne Check (>1.45 blocks above ground):** Airborne perks (**Birdy**, **Skybound**, **Gravity Flip**, **Double Jump**, **Bouncy**, **THE MACE**) now only get +1 Reach and +1 overall damage when genuinely high midair (>1.45 blocks clear air beneath feet — above normal 1.25b jump height!).

---

### `v5.10.2` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/699dbe8a/releases/finlandia-minigames-5.10.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.2

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Direct JAR:** https://github.com/landrcy/finlandia-minigames/raw/699dbe8a/releases/finlandia-minigames-5.10.2-mc26.3-fabric.jar
- **Mirror JAR:** https://github.com/landrcy/minecraft-mods/raw/75bbb3f1/mods/finlandia-minigames-5.10.2-mc26.3-fabric.jar

#### Patch Notes (v5.10.2)
- **ROUNDS — Weeping Angel Armor Visibility:** Weeping Angel now keeps its worn armor (and Elytra wings) visible while its player body stays invisible — works in multiplayer and F5 while leaving Bed Wars Invisibility potions and ROUNDS Ghost armor-hiding untouched!

---

### `v5.10.1` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/69181018/releases/finlandia-minigames-5.10.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.1

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Direct JAR:** https://github.com/landrcy/finlandia-minigames/raw/69181018/releases/finlandia-minigames-5.10.1-mc26.3-fabric.jar
- **Mirror JAR:** https://github.com/landrcy/minecraft-mods/raw/c671ae9e/mods/finlandia-minigames-5.10.1-mc26.3-fabric.jar

#### Patch Notes (v5.10.1)
- **ROUNDS — Airborne Midair Buff:** All airborne upgrades (**Birdy**, **Skybound**, **Gravity Flip**, **Double Jump**, **Bouncy**, and **THE MACE**) now dynamically grant **+1.0 Reach** and **+1.0 Overall Damage** (both melee & ranged) whenever you are midair!
- **ROUNDS — Berserker's Debt Rebalance:** Swinging now costs **15% of your Max HP** instead of a fixed flat 1.5 hearts (3 HP).

---

### `v5.10.0` (2026-12-14)
- **Direct JAR**: [finlandia-minigames-5.10.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/04431336/releases/finlandia-minigames-5.10.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.10.0

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Direct JAR:** https://github.com/landrcy/finlandia-minigames/raw/04431336/releases/finlandia-minigames-5.10.0-mc26.3-fabric.jar
- **Mirror JAR:** https://github.com/landrcy/minecraft-mods/raw/2a8c9f86/mods/finlandia-minigames-5.10.0-mc26.3-fabric.jar

#### Patch Notes (v5.10.0)
- **NEW 14th Minigame — Swing (`/swing` or Game Selector Slot 38):**
  - Dual-Arm Spider-Man Swinging with your actual player-skin arms stretching up to 56 blocks (Hold LMB = Left Arm, Hold RMB = Right Arm, Space = Release Launch, Shift = Reel / Dual-Arm Slingshot — visible in 1st-person, F5, and multiplayer!).
  - Smooth Continuous Stilt Legs anytime with **Hold `V`** (grow up to 6.5x tall, lifts camera & steps over 2.6b walls!) / **Hold `C`** (shrink down to 0.35x).
  - 6 Stackable Body-Part Morphs: Tall Stilt Legs, Stretch Punch (22b knockback) & Grab (24b yoink), Giant Fists (smash, ground-pound bounce & skyscraper wall-climb), Balloon Torso (low-gravity float + auto rubber-ball wall/floor bounce), Giraffe Neck (+3.5b roof peek & Giant Headbutt), Tiny Shrink Mode (0.35x 1-block crawl), plus Reset Body.
  - Built in the new **Swing City Testing Plaza** (6 skyscrapers 26–42b tall, overhead swing gantries, 2–5b stilt hurdles, 1-block crawl vents, bounce alley, peek wall, punching dummies, zero fall damage).
- **NEW 15th Slot — All-Games Testing Grounds (`/test` or Game Selector Slot 42):**
  - 5-zone sandbox complex: **North** 100m Gun Shooting Range (10 force-loaded player-shaped Mannequin dummies, EMP cluster & shatterable glass), **East** Swing Parkour Towers (full Swing mechanics enabled!), **West** Bed Wars & Explosives Blast Pit (Wool, Wood, End Stone, Electric Fence, Bramble Bricks, Aegis Blocks + void pit), **South** ROUNDS/Pit Combat Ring, and a **54-slot ★ All-Games Armory GUI** with instant arena/glass/dummy reset.

---

### `v5.9.5` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b1e055af/releases/finlandia-minigames-5.9.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.5

#### What's New in v5.9.5

#### Direct Mod Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR:** https://github.com/landrcy/finlandia-minigames/raw/v5.9.5/releases/finlandia-minigames-5.9.5-mc26.3-fabric.jar

#### True FPS Controls
- **Left-Click = Shoot** (and **Hold Left-Click = Full-Auto** 600 RPM on the **M16A2 Rifle**!) without punching or cracking blocks.
- **Right-Click Hold = Aim Down Sights (ADS)** — smoothly aligns iron sights to dead center, tightens accuracy to pinpoint laser spread, cuts recoil by 42%, and opens:
  - **Barrett M82A1 .50 BMG:** **3.2× Mil-Dot Sniper Scope** HUD overlay.
  - **Electromagnetic Railgun:** **2.1× Cyan Holographic Rail-Optic** HUD overlay.
  - **Tactical Compound Bow:** Live **Draw-Charge Power Gauge** scaling arrow velocity & damage from 45% to 100%.
- **`R` Key = Reload** (rebindable under Controls -> Gameplay), plus auto-reload when clicking on an empty mag.

#### Actual Physical 3D Bullets (`FinlandiaBulletEntity` + `FinlandiaBulletRenderer`)
- Replaced invisible instant hitscan with **real fast-traveling 3D physical projectile entities** with swept sub-step collision (never tunnels through walls or players), caliber-accurate flight speed & gravity drop, visible glowing 3D slugs/bolts/arrows, and bullet deflection.

#### 10 Genuinely Unique Weapons
- **SA-35 Hi-Power 9mm:** Agile sidearm (+8% movement speed while held, fast reload).
- **Desert Eagle .429 DE:** Heavy magnum punch — massive knockback, Slowness stagger on hit, and shatters glass/panes.
- **M16A2 5.56mm Rifle:** True hold-LMB **Full-Auto** 600 RPM stream with 30-round STANAG mag.
- **Barrett M82A1 .50 BMG:** **Pierces up to 3 enemies**, shatters glass, 1-tap 26.0 headshot, 3.2× Mil-Dot Scope.
- **Electromagnetic Railgun:** **Zero bullet drop**, pierces all enemies, triggers **EMP Chain-Lightning** arcing to enemies within 3.8 blocks (+4.0 shock + Glowing), 2.1× Cyan Holo-Optic.
- **Tactical Compound Bow:** Silent draw-charge carbon arrows that **stick physically into walls/blocks**.
- **Honjo Katana:** +15% sprint speed passive + Right-Click **Iaijutsu Dash-Slash** (6.2b lunge).
- **Energy Plasma Sword:** Right-Click **deflects incoming physical bullets** + launches a 9-block Cyan Plasma Arc Wave.
- **Obsidian Greatsword:** Heavy sweeping claymore + Right-Click **Seismic Leap Cleave**.
- **Gravity Hammer:** Right-Click **Gravity Shockwave Slam** (launches enemies + deflects bullets + **Gravity Rocket-Jump** when aimed downward!).

#### Randomized Gun Game Order & 20 Real Studio-Recorded Mono `.ogg` SFX
- **Randomized Weapon Order Every Match:** Shuffles the active weapon ladder on every match start and broadcasts the randomized progression order.
- **20 Real Recorded Audio Effects:** Replaced all synthetic beeps with real recorded, loudness-normalized 44.1 kHz mono `.ogg` weapon fire, reload, sword slash, gravity slam, flesh hit, ricochet, stone impact, and wood impact SFX.

---

### `v5.9.4` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/02f3fcb1/releases/finlandia-minigames-5.9.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.4

#### What's New in v5.9.4

#### Direct Mod Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR:** https://github.com/landrcy/finlandia-minigames/raw/v5.9.4/releases/finlandia-minigames-5.9.4-mc26.3-fabric.jar

#### Underground Tunnel Water-Leak & Gravity-Block Seal Fix
- **Root Cause Fixed (`GunGameArenaBuilder`)**: The shallow creek bed at `Y=16` directly above Timberbasin Hollow's underground mine tunnel (`Y=12..15`) contained gravity-affected `SAND` and `GRAVEL` blocks, which fell into the hollow tunnel as soon as the server ticked and broke open the creek floor, flooding the entire mine.
- **Anti-Collapse & Water-Containment Seal Pass**:
  - `carveTunnel` now solidifies any `SAND`, `GRAVEL`, or `WATER` ceiling directly above mine shafts into solid `STONE`.
  - Added a final anti-collapse & water-seal pass at the end of `buildTimberbasinHollowBlueprint()` guaranteeing **0 unsupported falling blocks** and **0 water blocks over air or falling blocks**.
  - Updated `buildInLevel()` to clear non-blueprint blocks (including previously leaked tunnel water on existing server worlds!) before stamping the repaired map — upgrading an existing world automatically drains the flooded tunnels!
- **ROUNDS Hardening (`RoundsArenaBuilder`)**: Extended `sealFallingSand()` to also solidify unsupported `GRAVEL` alongside `SAND` and `RED_SAND`.
- **Includes All `v5.9.3` Full-Height Stair Fixes**: All surface & tunnel stairs on Timberbasin Hollow + `glacial_canyon` & `pharaoh_tomb` in ROUNDS go all the way up cleanly.
- **Regression Test (`StairAuditTest`)**: All 62 unit tests pass (`0` water leaks, `0` unsupported falling blocks, `0` stair defects across Timberbasin Hollow and all 24 ROUNDS arenas).

---

### `v5.9.3` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/2e888c4d/releases/finlandia-minigames-5.9.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.3

#### What's New in v5.9.3

#### Direct Mod Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR:** https://github.com/landrcy/finlandia-minigames/raw/v5.9.3/releases/finlandia-minigames-5.9.3-mc26.3-fabric.jar

#### Full-Height Stair Fixes Across All Maps
- **Gun Game — Timberbasin Hollow (`GunGameArenaBuilder`)**:
  - Fixed all **4 surface staircases** (Central Watchtower, North Ranger Cabin Sniper Balcony, West Hunter's Blind, East Stone Ruin Outpost) — the top step is now a real stair block flush with the upper deck instead of stopping early against a full-block wall, and top exit headroom is cleared.
  - Fixed all **4 underground mine-cavern staircases** — top steps at `Y=19` are now real mossy cobblestone stairs flush with the meadow instead of a 1-block wall lip.
  - Fixed **bottom landing 1-block lips** where ramps met lower sloped terrain (Watchtower, Ranger Cabin, Hunter's Blind) by converting elevated bottom landings into stairs so you walk smoothly from bottom to top without jumping.
- **ROUNDS — 24-Map Exhaustive Stair Audit (`RoundsArenaBuilder`)**:
  - **Glacial Canyon (`glacial_canyon`)**: Extended both canyon staircases up to the full `Y=22` snow shelf rim and shifted blocking ice crystal spikes clear of both top exits.
  - **Pharaoh's Tomb (`pharaoh_tomb`)**: Opened the sandstone balcony railing (`x = -4..4`) so all 3 lanes of all 4 balcony staircases walk straight onto the balcony with zero wall obstruction.
  - Hardened `RoundsArenaBuilder.buildStairRamp` to clear top exit headroom and prevent bottom 1-block lips automatically.
- **Other Maps Audited**: Verified SkyWars Expanded Maps, Outer Islands, Bed Wars Procedural Maps, and Crazy Arena Maps — all staircases reach their top decks cleanly.
- **Regression Protection**: Added `StairAuditTest` verifying 0 stopped-early stairs, 0 blocked top exits, and 0 bottom-lip traps across Timberbasin Hollow and all 24 ROUNDS arenas.

---

### `v5.9.2` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5f84f8bd/releases/finlandia-minigames-5.9.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.2

#### What's New in v5.9.2

#### Direct Mod Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR:** https://github.com/landrcy/finlandia-minigames/raw/v5.9.2/releases/finlandia-minigames-5.9.2-mc26.3-fabric.jar

#### Gun Game — 6 New HD 256×256 Weapons (10-Weapon Full Arsenal!)
- **Electromagnetic Railgun** — 4-cell hypervelocity beam (14.0 body / 22.0 1-tap headshot, 110b range, crouch ~1.8× scope zoom, blazing cyan plasma trail + electric sparks)
- **Tactical Compound Bow** — 12-arrow high-velocity carbon cam bow (9.0 body / 15.0 headshot, 78b range)
- **Honjo Katana** — Fast razor-sharp melee blade with Right-Click **Iaijutsu Dash-Slash**
- **Energy Plasma Sword** — Glowing energy blade with Right-Click **7-Block Cyan Plasma Arc Wave**
- **Obsidian Greatsword** — Heavy high-damage greatsword with Right-Click **Obsidian Cleave Lunge**
- **Gravity Hammer (Final Tier 10!)** — Massive finisher hammer with Right-Click **Gravity Shockwave Slam** that launches nearby enemies skyward
- **8 New Custom `.ogg` Weapon Sounds** (16 custom weapon SFX total)

#### Pistol Holding Animation & Visible 1st-Person Hands
- **Scaled-down pistols** (`SA-35` `0.56` → `0.38`, `Desert Eagle` `0.60` → `0.43`) so pistols no longer fill the screen.
- **Visible skinned 1st-person hands** gripping every weapon (trigger hand on grip + support hand cupped beneath pistol grips or forward on rifle/railgun handguards, with animated drop/insert/rack reload choreography).

#### Realistic Bullet Ballistics & Impacts
- Replaced puffy smoke clouds with **razor-thin supersonic tracer streaks** (hot brass-gold core fading into a tight supersonic wake; cyan plasma beam for Railgun).
- **Gleaming brass shell casings** eject from the breech on every shot.
- **Material-authentic block impact debris** (wood splinters, stone chips, wool shreds, dirt clods) + ricochet sparks + crimson hit mist.

#### Expanded Gun Game Modes
- Default **10-Weapon Full Arsenal** ladder (SA-35 → Deagle → M16A2 → Barrett .50 → Railgun → Compound Bow → Katana → Plasma Sword → Greatsword → Gravity Hammer).
- Also supports `/gungame mode firearms`, `melee`, `pistol`, `deagle`, `m16`, `barrett`, `railgun`.

*Verified with JUnit + live headless MC 26.3 server audit (`checked=6797, failed=0`, 0 parsing errors).*

---

### `v5.9.1` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/07f09fd0/releases/finlandia-minigames-5.9.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.1

#### What's New in v5.9.1 (Minecraft 26.3 Fabric / Java 25)

#### 3 New Custom 3D Gun Game Firearms
- **Desert Eagle .429 DE** (`finlandia:desert_eagle_429`): 7-round heavy magnum hand cannon (`10.0` body / `16.0` headshot, 72-block range), big magnum muzzle fireball, dramatic upward muzzle-flip recoil.
- **M16A2 5.56mm Rifle** (`finlandia:m16a2_rifle`): 30-round military rifle (`5.0` body / `8.5` headshot, 84-block range, blazing 3-tick rapid fire), authentic shouldered two-handed rifle hold with support hand extended onto the ribbed A2 handguard.
- **Barrett M82A1 .50 BMG** (`finlandia:barrett_m82a1`): 5-round anti-materiel sniper cannon (`15.0` body / `22.0` **1-tap headshot**, 120-block range), dual-baffle arrowhead muzzle-brake side smoke blasts, dense vapor tracer trail, heavy cannon recoil, and **Hold Sneak for ~2.4× Tactical Scope Zoom**.

#### 8 Bespoke Custom `.ogg` Gun Sounds (`assets/finlandia/sounds/gun/`)
- **SA-35 Hi-Power 9mm**: Snappy 9mm crack + brisk pistol mag-swap & slide snap.
- **Desert Eagle .429 DE**: Booming heavy magnum bark with canyon slapback + weighty steel slide rack.
- **M16A2 5.56mm Rifle**: High-velocity 5.56mm supersonic whip-crack + AR buffer-spring thump + STANAG mag & bolt-catch paddle slap.
- **Barrett M82A1 .50 BMG**: Earth-shattering .50 cal anti-materiel cannon thunderclap with rolling valley echoes + massive steel box-mag & bolt slam.

#### Full 4-Weapon Gun Game Ladder + Single-Gun Modes
- Default mode is now **Gun Game Ladder**: `SA-35 9mm` → `Desert Eagle .429` → `M16A2 Rifle` → `Barrett M82A1 .50 BMG` (default `2` kills/weapon = `8` kills to win, configurable `1/2/3/5`).
- Lobby mode cycler & `/gungame mode <ladder|pistol|deagle|m16|barrett>` for single-gun FFA matches!

#### Direct Download (Minecraft 26.3 Fabric)
- **[finlandia-minigames-5.9.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/v5.9.1/releases/finlandia-minigames-5.9.1-mc26.3-fabric.jar)**

---

### `v5.9.0` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.9.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1cb72ed7/releases/finlandia-minigames-5.9.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.9.0

#### What's New in v5.9.0 (Minecraft 26.3 Fabric / Java 25)

#### NEW 13th Minigame: Gun Game (Pistol FFA)
- **Map: Timberbasin Hollow** (`finlandia:gun_game`) — 75×75 circular mountain valley (`R = 37`, 100% vanilla blocks, 0 water leaks, 0 launch pads, persistent foliage) featuring the central mossy-stone arch bridge, climbable Ranger Watchtower, North Ranger Log Cabin + Sniper Balcony, West hollow fallen giant redwood + Hunter's Blind, East Mossy Stone Ruin Outpost, South Woodland Tent Camp, 4-way under-brook mine tunnels, and **8 equidistant FFA spawns (`S1–S8`)**.
- **Pistol FFA Gameplay** — Play via Game Selector (Slot 24 — 3D SA-35 icon), `/gungame`, `/gg`, or `/play gungame`. Includes >50% Auto-Ready, configurable target score (`10 / 15 / 20 / 30` kills, default `15`), smart farthest-from-enemies instant respawns with 2s spawn protection (drops early on fire), headshot callouts, killstreaks, and kill momentum rewards (`+2 ❤` heal + `+5` rounds mag top-up).

#### SA-35 Hi-Power 9mm Pistol + Realistic Animations & Troubleshooting Fixes
- **Realistic 3rd-Person Animations (F5 & Multiplayer)**: Two-handed tactical Weaver/Isosceles pistol grip aligned along head pitch & yaw, fixed palm/grip model alignment, crouch brace, smooth sprint low-ready carry, visible recoil kick, and 3-phase magazine-swap reload choreography synced to all nearby players.
- **Realistic 1st-Person Animations**: Subtle breathing sway, crouch sight tightening, smooth sprint low-ready tilt, snappy recoil kickback & muzzle climb, and 3-phase cant/mag-swap/slide-rack reload animation.
- **Troubleshooting Fixes Verified Live (`checked=6797, failed=0`, `0` parsing errors)**:
  - Fixed MC 26.3 `LivingEntity.damageCooldownTime` swallowing rapid 4-tick semi-auto pistol shots.
  - Replaced vanilla downward sword-swing (`SUCCESS`) with clean `CONSUME` + clamped recoil pitch + cooldown guard.
  - Fixed shooting next to interactive barrels in Timberbasin Hollow and blocked accidental weapon drops (`Q`).
  - Fixed `PlayerStateStore.resetPlayerAttributes(...)` missing `player.refreshDimensions()` so scale perks from ROUNDS (`Ant`, `Dwarf`, `Grow Ray`) never leak eye-height/hitbox into other games.

#### Direct Download (Minecraft 26.3 Fabric)
- **[finlandia-minigames-5.9.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/v5.9.0/releases/finlandia-minigames-5.9.0-mc26.3-fabric.jar)**

---

### `v5.8.20` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.20-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7a71c649/releases/finlandia-minigames-5.8.20-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.20

#### What's New in v5.8.20
- **ROUNDS — Shrink Ray Nerf + 2 New Size-Bending Upgrades (51 Active Upgrades!)**:
  - **Shrink Ray**: Now also reduces Max HP by **-50%** alongside 50% smaller body/hitbox and 3× knockback taken.
  - **Ant** *(New Equal-Odds Upgrade)*: Makes you **3× smaller** (`0.33×` body & hitbox), but caps your Max HP at **1 ❤ (2.0 HP)**!
  - **Grow Ray** *(New Equal-Odds Upgrade)*: Every hit you land on an enemy (melee or projectile) makes them grow **+5% bigger** (`+5% × stacks` when stacked!) for the rest of the point, live-syncing their inflated model & hitbox to all players!

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.20/releases/finlandia-minigames-5.8.20-mc26.3-fabric.jar

---

### `v5.8.19` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.19-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1dcb4ade/releases/finlandia-minigames-5.8.19-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.19

#### What's New in v5.8.19
- **ROUNDS — Weeping Angel Rework**:
  - Pulses **Darkness** onto every enemy player for **2 seconds** every **5 seconds** (with Warden heartbeat + Lights Out cue).
  - While an enemy has **Darkness**, they cannot freeze you — the Angel moves freely at Speed IV!
  - If an enemy has **Blindness** and can't see you (beyond Blindness 5-block fog range, or looking away/behind cover), the Angel can also move freely!
  - **Always Invisible** permanently throughout the round (armor automatically masked while retaining full defense).
- **ROUNDS — Vampire Removed from 1v1s**:
  - **Vampire** (heal + Speed II on kill) is now **FFA-only (3+ players)** alongside **Rage Quit**, so it never clogs 1v1 perk drafts.

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.19/releases/finlandia-minigames-5.8.19-mc26.3-fabric.jar

---

### `v5.8.18` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.18-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/6e207517/releases/finlandia-minigames-5.8.18-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.18

#### What's New in v5.8.18
- **ROUNDS — Authentic Player-Model Decoy Clone**:
  - Upgraded **Decoy Clone** from an Armor Stand to Minecraft 26.3's real player-model **`Mannequin`** (`Avatar`) entity!
  - Clones your **exact Minecraft skin** (arms, legs, torso, head, outer skin layers, cape, left/right handedness), **exact armor & held items**, **exact body scale** (Dwarf, Level Up, Glass Titan), and **exact username nameplate** (with the `"NPC"` subtitle hidden!).
  - Sprints forward with real player running leg/arm animation, jumps over 1-block steps, swings its sword at nearby enemies, and still **violently explodes** when an enemy hits, shoots, or damages it!

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.18/releases/finlandia-minigames-5.8.18-mc26.3-fabric.jar

---

### `v5.8.17` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.17-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/152409bb/releases/finlandia-minigames-5.8.17-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.17

#### What's New in v5.8.17
- **ROUNDS — Always-Available "Remove Upgrade" Card**:
  - Every perk draft screen now ALWAYS includes a crimson **Remove Upgrade** card alongside your rolled upgrade choices (never replacing any normal rolled card!).
  - Clicking **Remove Upgrade** opens a dedicated picker showing every upgrade you currently own (with stack counts) plus a **Back to Draft** (`ESC`) card to cancel without using your pick.
  - Picking an owned upgrade removes 1 stack from your build, broadcasts the removal publicly, and refreshes all players' live build strips.
  - Upgraded the card picker UI to support multi-row grids for 6+ cards, keys `1–9`, and `ESC` back navigation.

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.17/releases/finlandia-minigames-5.8.17-mc26.3-fabric.jar

---

### `v5.8.16` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.16-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/abc6ff92/releases/finlandia-minigames-5.8.16-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.16

#### What's New in v5.8.16
- **ROUNDS — Old Faithful Infinite Weapon Cycle**:
  - **Old Faithful** now gives you a **1-durability Pre-loaded Crossbow** at spawn.
  - Breaking it (firing your shot) immediately swaps it in the exact same hand/slot into a **1-durability Iron Axe**.
  - Breaking that Iron Axe (melee hit, shield break, or block break) immediately swaps it right back into a fresh **1-durability Pre-loaded Crossbow** — repeating forever!
  - **Stacking**: Extra copies of **Old Faithful** add **Piercing** (I–IV) to the Crossbow and **Sharpness** (I–IV) to the Iron Axe.

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.16/releases/finlandia-minigames-5.8.16-mc26.3-fabric.jar

---

### `v5.8.15` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.15-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/244491a7/releases/finlandia-minigames-5.8.15-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.15

#### What's New in v5.8.15
- **ROUNDS — Instant Zero-Cooldown Pearlbound**:
  - Removed the 0.75s throw cooldown on **Pearlbound** and stripped vanilla Minecraft's 1.0s `USE_COOLDOWN` component from the **Pearlbound Pearl**.
  - Intercepted client-side right-clicks so the pearl never disappears from your hand or flashes a client-side cooldown — throw Ender Pearls instantaneously with zero cooldown!
  - Upgraded the inventory safeguard to check every tick and updated item lore & perk card text.

#### Direct JAR Download (MC 26.3 Fabric)
https://github.com/landrcy/finlandia-minigames/raw/v5.8.15/releases/finlandia-minigames-5.8.15-mc26.3-fabric.jar

---

### `v5.8.14` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.14-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/3e996c01/releases/finlandia-minigames-5.8.14-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.14

#### What's New in v5.8.14

#### ROUNDS — Full Universal Perk Stacking Overhaul
Every upgrade now scales meaningfully when picked multiple times (or via **Duplicate**!):
- **Gust Knocker**: `1×` = **Knockback II** (3 dur), `2×` = **Knockback III** (6 dur), `3×` = **Knockback IV** (9 dur), up to **Knockback VI** (+ `-15%` KB taken per stack!)
- **THE MACE**: `1×` = **Wind Burst I** (2 dur), `2×` = **Wind Burst II** (4 dur), `3×` = **Wind Burst III** (6 dur), `4×+` adds **Density**!
- **Sharp Shooter**: `2×` = **Power I** Bow (+4 arrows), `3×` = **Power II** Bow (+6 arrows), up to **Power VI**!
- **Old Faithful**: `2×+` enchants pre-loaded Crossbows with **Quick Charge** (`I–III`) & **Piercing** (`I–IV`)!
- **Dash**: `1×` = **Lunge III**, `2×` = **Lunge IV**, `3×+` = **Lunge V**!
- **Sharpened Swords & Berserker's Debt**: Sharpness cap raised `V → VIII`!
- **Last Breath**: Cooldown drops `6s → 4s → 2s` & revive HP rises `½ ❤ → 1 ❤ → 1½ ❤`!
- **Double Jump**: Cooldown drops `5s → 3s → 1.5s` + stronger mid-air launch!
- **Decoy Clone**: Longer caster invis (`+0.75s`/stack) + stronger blast damage (`+3.0`/stack), radius & knockback!
- **Gravity Well**: Longer Black Hole (`+1s`/stack), wider radius (`+1.5b`/stack), `+25%` stronger pull/stack!
- **Pyromancer**: `+3s` melee burn per stack (`3s → 6s → 9s`), `+2` fireballs/stack, scaled fire vulnerability!
- **Ghost, Icy, Bouncy, Vampire, Rage Quit & Super Rares**: Longer/faster Ghost Veil, `12×` Ice/stack, higher Bouncy jump, bigger Vampire kill heal & Speed, bigger Rage Quit blast, **1 extra punch per stack** on One-Punch Man, faster Pearlbound & Machine Bow cooldowns, and stacked unseen/airborne damage bonuses!

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR**: https://github.com/landrcy/finlandia-minigames/raw/v5.8.14/releases/finlandia-minigames-5.8.14-mc26.3-fabric.jar

---

### `v5.8.13` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.13-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b96359dd/releases/finlandia-minigames-5.8.13-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.13

#### What's New in v5.8.13

#### ROUNDS — Last Breath Buff
- Reduced **Last Breath** recharge cooldown from **15 seconds** to **6 seconds** (`120` ticks), with updated XP recharge bar, actionbar message, and card text.

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR**: https://github.com/landrcy/finlandia-minigames/raw/v5.8.13/releases/finlandia-minigames-5.8.13-mc26.3-fabric.jar

---

### `v5.8.12` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.12-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/41e8d534/releases/finlandia-minigames-5.8.12-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.12

#### What's New in v5.8.12

#### ROUNDS — 4 New Active Equal-Odds Upgrades (49 Total Active Upgrades)
1. **Pyromancer** (`pyromancer`) — Melee hits ignite enemies for **3 seconds** + **+2 Fireballs** every point. **Cursed Tradeoffs**: you **burn in water**, take **2× fire & lava damage**, and have **-1 ❤ Max HP**!
2. **Gust Knocker** (`gust_knocker`) — Start with a **3-durability Knockback II Stick** + **-15% knockback taken**.
3. **Decoy Clone** (`decoy_clone`) — Start with a **1-use Mirror Orb**: right-click to turn **invisible for 1.5s** and launch a **sprinting animated clone** wearing your armor & sword for 4s — **if an enemy attacks or shoots it, IT EXPLODES** for AoE damage & knockback!
4. **Gravity Well** (`gravity_well`) — Start with **2 Vortex Charges**: throw to open a **3-second swirling Black Hole** (on hit OR mid-air over the void!) that **sucks enemies inward** within 7.5 blocks!

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR**: https://github.com/landrcy/finlandia-minigames/raw/v5.8.12/releases/finlandia-minigames-5.8.12-mc26.3-fabric.jar

---

### `v5.8.11` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.11-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/d0fd0845/releases/finlandia-minigames-5.8.11-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.11

#### What's New in v5.8.11

#### ROUNDS — Pack 3: 6 New Open-Void Knockback 1v1 Arenas (0 Walls • 0 Bounce Pads)
ROUNDS now has **24 total custom arenas** (**18** 1v1 duel maps + **6** larger 3+P FFA maps), all in the random-map-per-round rotation with zero back-to-back repeats and 100% verified smooth top-level stairs & unobstructed entrances:

1. **Clockwork Sky-Gears** (`clockwork_gears`) — 3 interlocking floating copper/gold cogwheels over open void, Watchmaker Clock-Dial spindle (`Y=24`), and Under-Gear Axle Catwalk (`Y=14`).
2. **Frozen Leviathan Ribcage** (`leviathan_ribs`) — Floating sea-dragon skeleton spine with 5 pairs of soaring ivory ribs, raised Horned Skull & Forked Tail-Fluke (`Y=22`), and Sternum Belly Bridge (`Y=15`).
3. **Honeybee Sky-Comb** (`honey_skycomb`) — 5 floating hexagonal honeycomb islands with dripping honey stalactites, narrow oak/honey bridges, giant sculpted sunflowers with perched vanilla honeybees, and hanging Wax Underpass (`Y=15`).
4. **Skyline Steel Girders** (`sky_girders`) — High-altitude skyscraper construction site with 3 exposed steel I-beam girders, central Yellow Tower Crane deck (`Y=24`) & jib boom, red-brick pallets, and Under-Beam Maintenance Catwalk (`Y=15`).
5. **Celestial Lotus Pads** (`lotus_pads`) — 5 floating jade lily-pads around a blooming 6-petal pink-and-gold lotus, bamboo-mosaic bridges, elevated lily-pad vantages (`Y=21`), and Root-Stem Underpass (`Y=15`).
6. **Sky-Windmill Crag** (`sky_windmill`) — Open-edged harvest crag with twin timber grain docks, classic Dutch Windmill with railing-free `Y=24` balcony & 4 giant sails, and Cellar Millstone Underpass (`Y=14`).

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- **Download JAR**: https://github.com/landrcy/finlandia-minigames/raw/v5.8.11/releases/finlandia-minigames-5.8.11-mc26.3-fabric.jar

---

### `v5.8.10` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.10-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/14a77fee/releases/finlandia-minigames-5.8.10-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.10

#### What's New in v5.8.10

#### Critical Combat Fix — No-Swap Sword Zero-Damage Bug
- Fixed a vanilla Minecraft equipment-diff bug where resetting player attributes and re-equipping an identical unbreakable sword/armor into the same hotbar slot (`slot 0`) in the same server tick caused `LivingEntity#detectEquipmentUpdates()` to think nothing changed — silently leaving the sword's `+5.0 ATTACK_DAMAGE` and armor's `ARMOR_TOUGHNESS` modifiers stripped until the player swapped off their sword and back!
- Added `LivingEntityEquipmentAccessor` + `PlayerStateStore.resyncEquipmentAttributes(player)` (and fixed `PlayerSnapshot.restoreStateOnly` order) so swords and armor always re-apply full damage & defense modifiers from tick 0 on every point/round across **ROUNDS** and **all other minigames** without ever needing to swap hotbar slots!

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- https://github.com/landrcy/finlandia-minigames/raw/v5.8.10/releases/finlandia-minigames-5.8.10-mc26.3-fabric.jar

---

### `v5.8.9` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.9-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/fb69f755/releases/finlandia-minigames-5.8.9-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.9

#### What's New in v5.8.9

#### ROUNDS — Smooth Final-Level Stairs & 100% Unobstructed Tunnel Entrances Across All 18 Arenas
- **Final-Level Stairs Fixed Everywhere**: Fixed `buildStairRamp`, `carveTunnelStair`, and `buildChessRook` so the **final top step** on every staircase across all 18 arenas (Mayan Ziggurat, Pharaoh's Tomb, Chessboard Hall, Space Station, Matrix Construct, Atlantis Sanctum, Canyon Trestle, Pirate Galleons, Glacial Canyon, Cyberpunk Rooftops, Steampunk Airship, and every underground tunnel!) is now a **real stair block** flush with the top platform — sprint smoothly straight onto the top level with zero jumping!
- **Removed Every Pillar & Obstruction Blocking Tunnel Entrances & Stairs**:
  - **Pharaoh's Sunken Tomb**: Replaced center balcony pillars (`x = 0, z = ±12`) with symmetric flanking columns at `x = ±2`, opening both North & South catacomb entrances cleanly.
  - **Obsidian Vaulted Cathedral**: Framed East & West crypt tunnel entrances at `z = ±2` instead of dropping a blackstone pillar dead-center at `z = 0`.
  - **Sunken Atlantis Sanctum**: Shifted the 8 colonnade pillars onto the outer gallery rim (`radius 18.5`) so zero pillars obstruct any of the 4 gallery staircases.
  - **Bioluminescent Spore Hollow**: Rotated perimeter amethyst/mushroom clusters by 15° so zero clusters block the 4 cardinal root-tunnel entrances.
  - **Sakura Torii Courtyard**: Shifted the 4 Sakura trees outward to `(±13, ±13)` cleanly clear of the `Z = ±9` culvert tunnel entrances.
  - **Infernal Foundry Spire**: Shifted North/South smelter tunnel stairs to `X = -9..-2` / `9..2` clear of the radial iron bridges and relocated foundry anvils symmetrically to `X = ±13`.
  - **Amethyst Crystal Cavern & Orbital Space Station**: Aligned tunnel stair top heights (`Y = 20` and `Y = 19`) flush with the surrounding terrain/spawn bays and cleared overhanging spikes.
- **Automated 18-Map Geometric Verification**: Added a unit test proving **zero missing top stairs** and **zero obstructed stair steps, tunnel entrances, or underground corridors** across all 18 arenas!

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- https://github.com/landrcy/finlandia-minigames/raw/v5.8.9/releases/finlandia-minigames-5.8.9-mc26.3-fabric.jar

---

### `v5.8.8` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.8-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/cceab7f5/releases/finlandia-minigames-5.8.8-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.8

#### What's New in v5.8.8

#### 10 Brand-New ✦ SUPER RARE ✦ High-Risk / High-Reward Cursed Abilities (**45 Active Upgrades Total!**)
- **Rare Drop Rate (~12% per card slot)**: The 35 regular upgrades stay equal-odds, while each card slot has a ~12% chance to reveal one of the **10 Super Rare cursed cards**!
- **Special Animated Holographic Card Effect**: Super Rare cards pulse with a **multi-layer molten gold-crimson halo**, **deep obsidian-crimson gradient**, **sweeping diagonal holographic shimmer beam**, **animated shifting border + glowing corner diamonds**, **10 orbiting twinkling star/ember sparks**, and an **epic fanfare sound + chat broadcast** on pick!

1. **Pearlbound** — Infinite 0-damage Ender Pearls (0.75s CD) + +20% melee dmg for 2s after blinking, **but you CANNOT walk, sprint, or jump at all!**
2. **Weeping Angel** — Speed IV, +50% melee dmg, and +4 ❤ Max HP when unseen, **but you are 100% FROZEN in place while any enemy looks at you** *(you can still attack while frozen!)*.
3. **Glass Titan** — 2× size, +2.5 reach, 2.5× melee dmg, and 100% KB immunity, **but locked to ONLY 2 ❤ (4 HP) max!**
4. **Time Bomb** — +75% all dmg, Speed III, and Jump Boost II *(kills reset timer to 15s!)*, **but a 20s countdown ticks on your XP bar — hit 0 and YOU EXPLODE & DIE!**
5. **Blind Fury** — 2× all dmg, Speed II, +6 ❤ Max HP, and 8-block enemy sonar glow, **but permanent Blindness & Darkness all fight!**
6. **Skybound** — Unbreakable Elytra + infinite regenerating Wind Charges + +40% airborne dmg, **but standing on ground >1.5s burns you for 2 ❤/sec true damage!**
7. **Berserker's Debt** — Sharpness V Netherite Sword + Full Protection II Diamond Armor, **but every swing costs 1.5 ❤ HP (even misses!) and ALL healing is blocked!**
8. **Juggernaut Turret** — 3× Max HP (30 ❤), 100% KB immunity, and Rapid-Fire Machine Bow (3× speed, infinite arrows), **but permanent Slowness IV & CANNOT jump!**
9. **Gravity Flip** — 0.25× gravity, triple jump height, 0 fall dmg, and +60% airborne ranged dmg, **but all incoming knockback launches you 4× farther!**
10. **One-Punch Man** — Bare fist deals 100 true damage (instant 1-shot kill!) with sonic boom KB, **but NO weapons/items, -40% HP, and ONLY 1 PUNCH — missing launches YOU sky-high into the clouds!**

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- https://github.com/landrcy/finlandia-minigames/raw/v5.8.8/releases/finlandia-minigames-5.8.8-mc26.3-fabric.jar

---

### `v5.8.7` (2026-12-13)
- **Direct JAR**: [finlandia-minigames-5.8.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/3ba5ca39/releases/finlandia-minigames-5.8.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.7

#### What's New in v5.8.7

Merged all **10 new ROUNDS upgrades** + **3 new Mixins** from `finlandia-5.8.6-rounds.jar` cleanly into **v5.8.6** (keeping all **18 ROUNDS arenas**, unlimited-player FFA, `>50%` auto-ready, and stay-open map selectors intact!):

#### 10 New Equal-Odds ROUNDS Upgrades (**35 Active Total** — 34 in 1v1, 35 in 3+P FFA!)
1. **Icy** — Slippery ice friction on every block (client-synced!) + 12 Ice Blocks every point (breaks cleanly with zero water).
2. **Last Breath** — Survive a lethal hit or void fall at ½ ❤ (1 HP); 15s recharge displayed live on your XP bar.
3. **Vampire** — Each kill heals 2 ❤ and grants Speed II (3s).
4. **Shrink Ray** — Shrink to 50% size & hitbox (`0.50×`), but take 3× knockback from every hit.
5. **Lava Walker** — Full fire & lava immunity + short-lived fire trail behind you (skips flammable blocks & ice).
6. **Rage Quit** *(3+ Player FFA Only)* — Detonate with a TNT-power explosion on elimination (breaks no blocks).
7. **Sniper** — Unbreakable Sniper Rifle + 3 Arrows (must draw to 100%); hit = instant true-damage kill, miss = instant self-death!
8. **Vampire Bite** — Every melee or arrow hit heals ½ ❤ per stack (10-tick per-target debounce); -50% Max HP.
9. **Randomize** *(Instant Card)* — Immediately grants a random active upgrade card!
10. **Duplicate** *(Instant Card — offered once you own ≥1 card)* — Immediately grants a 2nd stack of a random owned upgrade!

#### Bonus Improvements
- **Thor's Hammer**: Lightning bonus damage now resolves cleanly on the next tick via true damage (never swallowed by hit invulnerability frames) and scales knockback properly with Shrink Ray.

#### Direct Download (Minecraft 26.3 Fabric / Java 25)
- https://github.com/landrcy/finlandia-minigames/raw/v5.8.7/releases/finlandia-minigames-5.8.7-mc26.3-fabric.jar

---

### `v5.8.6` (2026-12-12)
- **Direct JAR**: [finlandia-minigames-5.8.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/9d292667/releases/finlandia-minigames-5.8.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.6

#### Finlandia Minigames v5.8.6 (MC 26.3 Fabric)

**Direct JAR Download:**
https://github.com/landrcy/finlandia-minigames/raw/v5.8.6/releases/finlandia-minigames-5.8.6-mc26.3-fabric.jar

#### What's New
- **ROUNDS — 6 Brand-New Pack 2 1v1 Duel Arenas (12 1v1 Maps + 6 Larger FFA Maps = 18 Custom Arenas!)**:
  Kept all 6 watertight classic 1v1 arenas AND added all 6 brand-new Pack 2 1v1 arenas to the 1v1 random rotation (zero back-to-back repeats, zero theme overlap):
  1. **Pharaoh's Sunken Tomb** (100% Enclosed Egypt Pyramid Vault — golden sarcophagus dais, lotus columns, Anubis sentinels, Hieroglyph balconies & Sub-Tomb Catacomb)
  2. **Overgrown Mayan Ziggurat** (Jungle Vertical — 3-tier stepped pyramid with 4 grand stairs to the Y=25 Sun-Altar summit, playable hollow inner temple chamber, gnarled jungle trees & sealed Jade Cenote pools)
  3. **Bioluminescent Spore Hollow** (Fantasy Giant Fungi — glowing mycelium veins, 5 sculpted playable mushroom canopies with bridges, **2 Spore Bounce Pads** & Mycelium Root Tunnel)
  4. **Red-Rock Canyon Trestle** (Wild West Mesa — banded terracotta strata cliffs, soaring wooden railroad trestle with parked ore cart, Gold Mine tunnels, Hay Bales, Barrels & vanilla Cacti with Pink Cactus Flowers)
  5. **Twin Pirate Galleons** (Pirate Ships Void Arena — Crimson-Striped vs Black-Sail Corsair broadside boarding duel across 3 wooden gangplanks, cannons, barrels & billowing wool sails)
  6. **Grandmaster's Chessboard Hall** (100% Enclosed Royal Study — giant 8×8 chessboard, climbable Ivory & Obsidian Rook battlements, crowned King & Queen statues, Pawns, Under-Board Passage & hanging golden chandelier)
- **Terrain Stability**: Added automatic gravity-sand stabilization (`sealFallingSand`) and bottom-to-top deferred Cactus/Cactus Flower placement alongside the global watertight fluid seal.

---

### `v5.8.5` (2026-12-12)
- **Direct JAR**: [finlandia-minigames-5.8.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/85ce793c/releases/finlandia-minigames-5.8.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.5

#### Finlandia Minigames v5.8.5 (MC 26.3 Fabric)

**Direct JAR Download:**
https://github.com/landrcy/finlandia-minigames/raw/v5.8.5/releases/finlandia-minigames-5.8.5-mc26.3-fabric.jar

#### What's New
- **ROUNDS — Unlimited Players (FFA Last-Man-Standing) & All Losers Draft Perks**: Removed the 2-player cap so any number of players can battle at once. Only one winner takes each point, round, and match, and in Loser-Only draft mode every non-winner drafts upgrade cards. Left-side circle scoreboard HUD now displays all N players with distinct colors and auto-compact mode for 4+ players.
- **ROUNDS — 6 New Larger Multi-Player FFA Arenas (3+ Players)**: Matches with 3+ players automatically rotate randomly (no back-to-back repeats) across **Orbital Space Station**, **The Matrix Construct**, **Neon Cyberpunk Rooftops** (4 Boost Pads), **Sunken Atlantis Sanctum**, **Steampunk Airship Dock**, and **Boreal Glacial Canyon** (2 Ice Geyser Pads). 2-player matches continue rotating across the 6 compact 1v1 maps.
- **ROUNDS — 2P Map Water/Lava Fixes + Watertight Fluid Seal**: Fixed glitching/leaking water in **Amethyst Crystal Cavern**, leaking lava in **Infernal Foundry Spire**, and culvert stair proximity in **Sakura Torii Courtyard**, plus added an automatic global fluid containment seal across all 12 arenas.
- **Auto-Ready When >50% Are Ready (All Games)**: Across Bed Wars, SkyWars, Pillars of Fortune, TNT Fall, Advancement Hunters, and Manhunt, once strictly more than 50% of players ready up (with 2+ players), everyone else is automatically readied up and the match starts.
- **Stay-Open Non-Warping Map Selectors**: Switching maps in Bed Wars, SkyWars, and TNT Fall rebuilds the arena smoothly underneath the lobby without teleporting you or closing your menu.

---

### `v5.8.4` (2026-12-10)
- **Direct JAR**: [finlandia-5.8.4-rounds-ffa.jar](https://github.com/landrcy/finlandia-minigames/raw/1585a00f/releases/finlandia-5.8.4-rounds-ffa.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.4

#### What's New in v5.8.4

#### ROUNDS — 1-Heart Min HP Floor & 11 Brand-New Equal-Odds Upgrades (25 Active Total!)
- **Stacked Health-Down Floor**: Health penalties stack cleanly down to **1 full heart (`2.0` HP)** minimum (never 0 HP).
- **11 Brand-New Upgrades (Zero Rarities, Zero Levels — Exact `1/25` Equal Odds)**:
  1. **Demolitionist**: +2 Instant-Ignite TNT (breaks **ALL blocks** in the blast sphere — auto-restored cleanly between points!) + Blast Protection IV Boots.
  2. **Cactus**: Reflects 30% of melee damage taken, **-20% Max HP**, and **-10% Move Speed**.
  3. **Witch's Brew**: 1 Splash Healing II, 1 Splash Harming I, and 1 Splash Slowness II (4s).
  4. **Berserker**: Lower HP = up to **+40% Damage** & **+25% Move Speed**.
  5. **Double Jump**: Tap Jump in mid-air for a burst Double Jump (5s cooldown), with **-15% Max HP**.
  6. **Ghost**: 1-use Phantom Membrane — 4s 100% Invisibility (armor hidden!) + Speed II; breaks immediately if you attack.
  7. **Blink**: +2 Ender Pearls with **ZERO teleport damage**, with **-20% Max HP**.
  8. **Swapper**: 1-use Swapper Orb that swaps positions with your opponent on hit.
  9. **Thor's Hammer**: Every 4th melee hit calls down a Lightning Bolt (+2 hearts bonus dmg & knockback, zero arena fire).
  10. **Giant Sword**: Your sword **looks 2× bigger** (custom 2× scaled 1st- & 3rd-person models!) & swings further, deals **2× melee damage**, and has an exact **3× longer wind-up** (`1.875s`).
  11. **Bouncy**: +16 Pink Bouncy Balls (3 wall bounces, 0.5❤ + KB) AND **YOU bounce automatically on landing** with zero fall damage!

#### Direct Download (Minecraft 26.3 Fabric)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.8.4/releases/finlandia-minigames-5.8.4-mc26.3-fabric.jar

---

### `v5.8.3` (2026-12-10)
- **Direct JAR**: [finlandia-minigames-5.8.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/e125c7a0/releases/finlandia-minigames-5.8.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.3

#### What's New in v5.8.3

#### ROUNDS Balance Tweak
- **Hard to Kill Dwarf**: Changed from 50% smaller (`0.50×`) to **20% smaller (`0.80×`)** while keeping `-25%` Max HP and `-25%` Damage.

#### Direct Download (Minecraft 26.3 Fabric)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.8.3/releases/finlandia-minigames-5.8.3-mc26.3-fabric.jar

---

### `v5.8.2` (2026-12-10)
- **Direct JAR**: [finlandia-minigames-5.8.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/e57f8203/releases/finlandia-minigames-5.8.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.2

#### What's New in v5.8.2

#### ROUNDS — 9 Brand-New Equal-Odds Upgrades (14 Active Total, Zero Rarities, Zero Levels!)
1. **Randomizer**: Every 5 seconds, gives 1 random Good effect (Lv I–II) and 1 random Bad effect (Lv I–II) for 5 seconds, rotating every 5s.
2. **Phoenix**: On death (combat or void), explode into fiery particles that spiral back together into a rebirth explosion, reviving you with **50% less Max HP**.
3. **Hard to Kill Dwarf**: **50% smaller** body & hitbox, **-25% Max HP**, and **-25% Damage**.
4. **Sharp Shooter**: Start every point with an unbreakable **Bow** and **2 Arrows**.
5. **Protector**: Start with a **3-durability Shield** (configured to take exact `1` durability damage per blocked hit so it genuinely blocks 3 full strikes).
6. **THE MACE**: **2-durability Wind Burst I Mace** + **1 Wind Charge**.
7. **Spider**: Climb solid walls like a spider, move freely through cobwebs with zero slowdown, **+8 Cobwebs**, **-25% Max HP**, and **your enemy gets a Water Bucket** (auto-drained between points).
8. **Birdy**: Start wearing an unbreakable **Elytra** + **5 Firework Rockets**, **-25% Max HP**, and **Poison while standing on the ground** (clears when airborne).
9. **Level Up**: **+4 Hearts** (+8 Max HP), **+10% bigger**, **+1 extra damage always** on every attack, and **+10% faster movement**.

#### Bug Fixes
- **Fixed Body Size (`Attributes.SCALE`) Syncing**: Immediately refreshes dimensions (`refreshDimensions()`), lowers minimum scale clamp to `0.25×`, explicitly broadcasts `ClientboundUpdateAttributesPacket` to all ROUNDS participants after teleports & at `FIGHT!`, and re-enforces scale consistency every second.
- **Fixed Unbreakable Bow Arrow Regen**: Switched Bow ownership check to `countItem(Items.BOW) > 0` so `Sharp Shooter` properly receives `+2 Arrows` every 10 seconds.

#### Direct Download (Minecraft 26.3 Fabric)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.8.2/releases/finlandia-minigames-5.8.2-mc26.3-fabric.jar

---

### `v5.8.1` (2026-12-10)
- **Direct JAR**: [finlandia-minigames-5.8.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/515c4bd9/releases/finlandia-minigames-5.8.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.1

#### What's New in v5.8.1

#### ROUNDS Upgrade Rebalance & Clean Base Kit
- **Vaulted all 26 legacy upgrades** & removed all rarity tiers and levels — every active upgrade has exact equal odds (`1/5`).
- **New Base Kit**: Full Iron Armor + plain unbreakable Iron Sword (no Sharpness at start) + **no Bow and no Arrows** at start.
- **5 Active Upgrades**:
  1. **Perks!**: +1 Golden Apple & +8 Wind Charges every point.
  2. **Old Faithful**: Start every point with a pre-loaded Crossbow (1 Arrow loaded in barrel).
  3. **Sharpened Swords**: +1 Sharpness on your Sword (stacks).
  4. **Bedwars**: +32 placeable/breakable Wool + 1 throwable explosive Fireball; removes Helmet & Chestplate (Iron Leggings & Iron Boots only).
  5. **Dash**: 1-use Lunge III Netherite Spear that uses **zero hunger**.

#### ROUNDS Bug Fixes
- **Fixed Saturation / Invincibility Bug**: Saturation now starts and stays clamped at `0.0f` every tick (preventing rapid `+2 HP/sec` saturation healing while keeping real Golden Apple Regen II + Absorption), and invulnerability flags reset cleanly every point.
- **Fixed Terrain Bugs Across All 6 Arenas**: Added post-build `Block.updateFromNeighbourShapes` connection pass (fences, walls, iron bars, glass panes, stairs), fixed arched bridge slabs/headroom, replaced falling gravel over Sakura Torii tunnels, unblocked Gothic Cathedral crypt/balcony stairs, fixed Amethyst Cavern fissure stairs/pool rim/headroom, pulled Infernal Foundry smelter tunnels inside & clear of bounce pads, and moved Void Sanctum bounce pads inward onto solid ground with clean spire landings.

#### Direct Download (Minecraft 26.3 Fabric)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.8.1/releases/finlandia-minigames-5.8.1-mc26.3-fabric.jar

---

### `v5.8.0` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.8.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/14371229/releases/finlandia-minigames-5.8.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.8.0

#### Direct Download
- **[Download finlandia-minigames-5.8.0-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.8.0/releases/finlandia-minigames-5.8.0-mc26.3-fabric.jar)**

#### What's New in v5.8.0
#### Brand-New 12th Minigame — Kit Evolution FFA (`/evolve`, `/kitevolution`, `/ke`)
- **Open 49×49 Stone Baseplate (`finlandia:kit_evolution`)**: Clean borderless stone baseplate with an overhead glass lobby & spectator deck, evenly spaced ring FFA spawns, 100% pure vanilla Minecraft PvP (vanilla crits, vanilla damage hearts, zero smoke), and full baseplate & entity restoration between every round!
- **Starting Kit**: Everyone starts with **Full Leather Armor**, a **Stone Sword**, and a **Stone Axe** (resettable anytime via `/evolve reset` or the lobby item).
- **Winner Adds ANYTHING to Everyone's Kit**: Every time someone wins an FFA round, they enter **Creative Kit-Editor mode** with the current shared kit loaded into their inventory and can add, swap, or edit **ANYTHING** (any weapon, armor, block, potion, mob egg, mace, wind charge, TNT, crystal, enchanted book, etc.)!
- **Non-OP `/enchant` & `/durability` (plus `/durablity` alias!)**:
  - `/enchant <enchantment> [level]` (or `/ench`) — enchant any held item up to level 10 without needing OP!
  - `/durability <uses>` (and `/durablity <uses>`) — set exact custom durability on any held item (e.g. `/durability 1` for a 1-hit Mace, `/durability <rem> <max>`, `/durability unbreakable`, `/durability reset`)!
  - Click **`[✔ SAVE KIT & START NEXT ROUND]`** in chat (or run `/done`) to broadcast what changed and immediately start the next FFA round where **everyone** fights with the newly evolved kit!

#### ROUNDS Fixes
- Fixed opponents occasionally getting stuck invisible on death/void falls.
- Switched perk damage scaling to in-place `RoundsDamageScaleMixin` so vanilla **crit particles & damage-indicator hearts** work natively on every hit, and removed all random smoke puffs.

---

### `v5.7.2` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.7.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/69489755/releases/finlandia-minigames-5.7.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.2

#### Direct Download
- **[Download finlandia-minigames-5.7.2-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.7.2/releases/finlandia-minigames-5.7.2-mc26.3-fabric.jar)**

#### What's New in v5.7.2
- **ROUNDS — Smooth 3-Second Round-Win Celebration Before Perk Draft**:
  - Winning a round no longer abruptly teleports you to the next map or slams open the Perk Card screen on the exact tick of the killing blow!
  - Added a dedicated **3.0-second `ROUND_PAUSE` celebration phase** after every round-winning kill/void knockout so both players watch all **28 explosive VFX shatter shards** blast outward, see the **Round Circle** light up on the left HUD, enjoy the celebratory firework burst, level-up fanfare, BossBar countdown, and `"★ <Winner> WON ROUND N! ★"` title before smoothly transitioning to the next random arena and opening the Perk Card Draft.
  - Void-knocked players are safely teleported invisibly to the overhead viewing deck during the pause so they watch the shatter burst & celebration without falling through the void.

---

### `v5.7.1` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.7.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/ac102f85/releases/finlandia-minigames-5.7.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.1

#### Direct Download
- **[Download finlandia-minigames-5.7.1-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.7.1/releases/finlandia-minigames-5.7.1-mc26.3-fabric.jar)**

#### What's New in v5.7.1
#### Makers Wars II — High-Price Newgen, Fireballs & Full Netherite Market
- Added **18 new high-tier stalls** on the upper market shelf:
  - **Mace** (`500` pts), **Wind Charges** (`8×` for `100` pts), **Throwable Explosive Fireballs** (`2×` for `150` pts — right-click to fire explosive fireballs!), **Netherite Spear** (`380`), **Riptide II Trident** (`350`), **Quick Charge II + Multishot Crossbow** (`300`), **Totem of Undying** (`400`), **Enchanted Golden Apple** (`350`), **Wind Burst I Book** (`350`), **Splash Wind Charging** (`2×` for `175`), **End Crystal** (`250`).
  - **Full Netherite Gear**: Sword (`400`), Axe (`350`), Pickaxe (`300`), Helmet (`275`), Chestplate (`450`), Leggings (`375`), Boots (`275`).

#### ROUNDS — 6 Custom Borderless 1v1 Arenas (Random Map Every Round!)
- Replaced the placeholder stone box with all **6 custom compact 1v1 arenas**, automatically picking a **new random map every round** (zero back-to-back repeats) with **outer borders removed**:
  1. **Sakura Torii Courtyard** (borderless Zen courtyard, Koi Pond, Footbridge, Grand Torii Gate, Sub-Pond Culvert, 4 Sakura Trees)
  2. **Obsidian Vaulted Cathedral** (100% enclosed Gothic interior, vaulted roof, Rose & Lancet glass, 2 Cloister Balconies, Under-Nave Crypt)
  3. **Sky-Archipelago Bridges** (5 floating islands + 6 arched bridges over void)
  4. **Amethyst Crystal Cavern** (3-layer hollow geode dome + diagonal crystal spikes + subterranean pool + Deep Fissure)
  5. **Infernal Foundry Spire** (borderless 3-tier volcanic foundry, Lava Crucible, Tier 1 & Tier 3 catwalks, 4 cranes + **4 live Slime Updraft Bounce Pads**)
  6. **Shattered Void Sanctum** (5 split End/Purpur void islands, Monolith Gate, 2 Sniper Spires + **4 live Slime Void-Jump Pads**)

#### ROUNDS — Gameplay, VFX & UI Overhaul
- **Fixed Perk Card Picking (100% Reliable + Larger Borderless Cards)**: Larger borderless Perk Cards (up to `164×228` px with `3×` icons), explicit mouse unlock, left/right click & `1–5` keys, 600ms auto-retry unlock, dual-path C2S packet + `/rounds pick` fallback, **Unlimited** default draft timer, 2-tick delayed card screen re-send, AND a glowing **✦ Open Perk Cards** hotbar book during drafting!
- **Left-Side ROUNDS Circle Scoreboard HUD**: Full match score on the left edge with glowing filled/hollow **Round Circles** + golden **Point Dots** + active map + live public perks!
- **Explosive VFX Shatter Shards on Death**: Lethal hits & void falls blast the defeated player into **28 flying ballistic 3D crystal/glass VFX shards** with flash, trails, and shatter SFX!
- **Round Loser Only Picks (Default)**: After Round 1's opening perk, only the round loser drafts comeback cards by default (`DraftMode.LOSER_ONLY`).
- **Shield Counter Wooden Axe**: Any **Aegis Shield** upgrade automatically gives the opponent an unbreakable **Wooden Axe** every point (unless they already upgraded to Executioner's Axe).
- **Clean Arrow Flow**: Arrows **vanish immediately** when they hit the ground, and every duelist gets **`+2 Arrows` every `10` seconds** during fights!

---

### `v5.7.0` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.7.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/41f83ab7/releases/finlandia-minigames-5.7.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.7.0

#### What's New in v5.7.0
- **Brand-New Minigame: ROUNDS** (11th game in the ★ Game Selector & `/rounds`)
  - **First to 5 Rounds**, **2 Points per Round** (default) with an **Opening Perk Draft** before Round 1 and a Perk Card draft after every round.
  - **Mouse-Unlocked Card Picker UI**: Custom client screen with rarity-colored Perk Cards, 2× item icons, hover lift, green `+` buffs, red `-` trade-offs, countdown bar, and click or `1–5` hotkeys (plus `/rounds pick <1..5>` fallback).
  - **Public Perk Visibility**: Both your perks and your opponent's perks are broadcast in chat, shown side-by-side on the Card Picker screen, shown live on the right-side HUD, and viewable anytime via `/rounds perks`.
  - **Base Starting Kit**: Full Iron Armor, Sharpness I Iron Sword, Bow + 3 Arrows (refilled every point).
  - **26 Roguelike Perk Cards & Multiplicative Stacking**: Includes **TANK** (+50% Max HP multiplicative + permanent Slowness I — 2 stacks = **+125% HP & Slowness II forever!**), simple gear upgrades (**Armor Forge** upgrading 2 armor pieces' rarity + Protection, **Blade Smith**, **Fletcher's Kit**, **Aegis Shield**, **Executioner's Axe**, etc.), and rare/epic/legendary stat-bending trade-off cards (**Long Arms**, **Glass Cannon**, **Berserker**, **Juggernaut**, **Vampire**, **Acrobat**, **Sniper**, **Frostbite**, **Thorns Barrier**, **Shadow Step**, **Moon Boots**, **Pyromancer**, **TITAN**, **Tiny Demon**, **Critical Strike**).
  - **Customizable Pre-Game Settings (`/rounds settings`)**: Rounds to Win, Points per Round, Perks per Draft, Cards Offered, Perk Strength (50%–200%), Draft Mode, Opening Perk toggle, and Draft Timer.
  - **Stone Courtyard Arena (`finlandia:rounds`)**: Symmetrical 1v1 stone arena with cover pillars & elevated glass Lobby/Spectator observation deck (ready for custom maps!).

#### Direct Download (Minecraft 26.3 Fabric)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.7.0/releases/finlandia-minigames-5.7.0-mc26.3-fabric.jar

---

### `v5.6.23` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.23-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7a2ac0d1/releases/finlandia-minigames-5.6.23-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.23

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.23/releases/finlandia-minigames-5.6.23-mc26.3-fabric.jar

#### What's New in v5.6.23
- **The Pit — Instant Auto-Pop Golden Head on Kill**: With the first perk (**Golden Heads**) active, kills now **instantly pop the Golden Head effect** (Regeneration II, Absorption II / III with Overheal, Speed I, golden burst & title) automatically without having to stop and eat an item mid-fight!
- **The Pit — Permanent Progressive Gear Upgrades (`⬆ Gear Upgrades` Tab & `/pit upgrades`)**:
  - Added a dedicated **⬆ Gear Upgrades** tab inside **The Pit Shop** (plus shortcut in **Pit Perks** and `/pit upgrades` / `/pit gear`) with **7 permanent Gold-purchased tracks** that equip immediately AND persist across every respawn:
    - **Sword**: Iron → Iron Sharp I → Diamond → Diamond Sharp I → Netherite → **Netherite Sharp II**
    - **Axe**: Iron → Diamond → Netherite → **Netherite Sharp II**
    - **Bow**: Power I → Power II → Power II Punch I → **Power III Punch I Flame**
    - **Helmet / Chestplate / Leggings / Boots**: Iron → Diamond → Netherite → **Netherite Protection II**

---

### `v5.6.22` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.22-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7f74f2e4/releases/finlandia-minigames-5.6.22-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.22

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.22/releases/finlandia-minigames-5.6.22-mc26.3-fabric.jar

#### What's New in v5.6.22
- **Knockback Stick I Price Drop**: Lowered **Stick (Knockback I)** cost from `80 Iron` to **`40 Iron`** (available in both `Quick Buy` and `Melee`, sorted least-to-greatest).

---

### `v5.6.21` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.21-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/87731222/releases/finlandia-minigames-5.6.21-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.21

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.21/releases/finlandia-minigames-5.6.21-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1XS97pGngNvfCVbmQklIqV72hq--qCH8Z/view

#### What's New in v5.6.21
- **Bouncy Bridge Egg Phases Through Any Wool**: **Bouncy Bridge Eggs** now phase cleanly through **all 16 wool colors** (`BlockTags.WOOL`) without slowing down or spending a bounce — flying straight through wool walls and their own bridges while still ricocheting 3 times off non-wool solid blocks!

---

### `v5.6.20` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.20-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7f787404/releases/finlandia-minigames-5.6.20-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.20

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.20/releases/finlandia-minigames-5.6.20-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1kvgM2USY2JBGkjqHaJuPcHw_5PgvTmEv/view

#### What's New in v5.6.20
- **Netherite Sword Upgrade (`Melee` Tab)**: Unlocks once you own a **Diamond Sword** for **`2 Emeralds + 2 Diamonds + 2 Gold + 2 Iron`** — upgrades your Diamond Sword in-place into an unbreakable **Netherite Sword** (receives team **Sharpened Swords** too!).
- **Netherite Pickaxe & Netherite Axe (Tier 5, `Tools` / `Quick Buy`)**: Once you buy **Diamond Pickaxe** or **Diamond Axe**, the next upgrade advances to **Netherite Pickaxe (Eff IV)** or **Netherite Axe (Eff IV)** for **`1 Emerald + 2 Diamonds + 2 Gold + 2 Iron`**! Drop-protected and downgrades cleanly to Diamond (Tier 4) on death.
- **Team Chestplates (`32 Diamonds`, Team Upgrades)**: New **Team Chestplates** upgrade in **Upgrades & Traps** (`Player Upgrades` & `All Upgrades`) that equips every teammate with an unbreakable **Chestplate matching their current armor tier** (**Chainmail**, **Iron**, **Diamond**, or **Netherite**, enchanted with team **Reinforced Armor**) — automatically staying in sync whenever they buy higher armor or respawn!

---

### `v5.6.19` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.19-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/2a7949eb/releases/finlandia-minigames-5.6.19-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.19

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.19/releases/finlandia-minigames-5.6.19-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/19TU8LVTAh9CUQqg6E1KYCm5Q7965Fk16/view

#### What's New in v5.6.19
- **Bouncy Ball (`32×` for `1 Emerald` in `★ Special`, `8×` in Pillars 3× pool)**: Pink slimeball sprite that bounces **3 times** off walls/floors/ceilings before popping! Hand-thrown deals **0.5 hearts + light arrow-like knockback**; **Bow-shot** travels faster and deals **1 full heart + arrow-like knockback** while still bouncing 3 times!
- **Bouncy Bridge Egg (`2 Bridge Eggs + 2 Bouncy Balls` in `★ Special`, `1×` in Pillars 3× pool)**: Egg-inside-bouncy-ball sprite that builds a continuous 2-wide wool bridge while ricocheting 3 times off walls/floors/ceilings!
- **Permanent Netherite Armor**: Unlocks in the **Armor** shop tab after purchasing Permanent Diamond Armor for **`6 Emeralds + 6 Diamonds + 6 Gold + 6 Iron`**!
- **Special Defense Blocks Moved to `★ Special` + New Crafting Costs**:
  - **Aegis Block**: `12×` for `4 Gold + 12 End Stone`
  - **Bramble Brick**: `4×` for `4 Wood + 8 Ladders`
  - **Electric Fence**: `3×` for `9 Gold + 16 Iron`
- **Diamonds Replaced with 3× Gold Across Item Shop**: Frozen Fireball (`6 Gold + 1 Fireball`), Ride Pearl (`3 Gold + 1 Ender Pearl`), Electric Fence (`9 Gold + 16 Iron`).
- **Special Item Rebalancing**: Void Totem (`-2` max heart containers per save for that life), Mace (`2 Emeralds`), Sonic Boom (`6 Emeralds`), Slap Fish (`6 Emeralds`).
- **All 9 Shop Tabs Organized Least to Greatest by Price**.

---

### `v5.6.18` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.18-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/c2b62ca3/releases/finlandia-minigames-5.6.18-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.18

#### What's New in v5.6.18

#### Authentic Minecraft `16x16x16` (1,352-Ray) Blast Resistance Physics
- Replaced flat sphere explosion wipes in Bed Wars and Pillars of Fortune with Minecraft Java Edition's real **1,352-ray** blast attenuation engine (`0.3`m ray step, `0.225` air decay, `(R + 0.3) * 0.3` per-block and fluid resistance absorption).
- **Fireballs (`power = 1.9`)** break Wool and outer Wood while **never phasing through** End Stone, Terracotta, Water, Blast-Proof Glass, Obsidian, Electric Fence, Bramble Brick, or Aegis Block walls.
- **TNT (`power = 3.8`)** still damages **End Stone (`9.0`)**, **Wood (`3.0`)**, **Electric Fence (`5.5`)**, **Bramble Brick (`4.5`)**, and **Aegis Block (`5.5`, cracks ward on 1st TNT and explodes on 2nd TNT)** while outer layers absorb shockwaves and shield inner defense layers behind them.
- **Water (`100`)** now properly stops TNT and Fireball blasts just like vanilla Minecraft & Hypixel Bed Wars.

#### Electric Fence Buff
- Contact shock damage increased to **1 full heart (`2.0` HP)** (still hurts anyone who touches it, including whoever placed it).
- Added a **tiny synced electric jolt knockback** away from the bars on shock.

#### Direct Download
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.18/releases/finlandia-minigames-5.6.18-mc26.3-fabric.jar

---

### `v5.6.17` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.17-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/c104e10c/releases/finlandia-minigames-5.6.17-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.17

#### What's New in v5.6.17

#### 3 New Custom Defense Blocks (Bed Wars `Blocks` Shop Tab & Pillars of Fortune 3x Custom Pool)
- **Electric Fence (`finlandia:electric_fence`, `4x` for `2 Gold`)**: Glowing cyan iron bars (`lightLevel = 11`) with crackling electric sparks that deal **half a heart (`1.0` HP)** to anyone who touches them — including whoever placed them — resist Fireballs, and take **exact 2.0 seconds** to break with **any iron tool** (Iron Pickaxe, Iron Axe, Iron Shovel, Iron Hoe, Iron Sword, or Master Tool).
- **Bramble Brick (`finlandia:bramble_brick`, `4x` for `16 Iron`)**: Thorny mossy deepslate defense stone that slows anyone brushing or standing on it (**Slowness II**) and releases a thorny spore burst applying **Mining Fatigue I** when broken.
- **Aegis Block (`finlandia:aegis_block`, `4x` for `4 Gold`)**: 2-stage arcane ward stone whose glowing shield crest absorbs its **first break attempt or TNT blast** — cracking into `shielded=false` and blocking TNT blast rays behind it — before breaking on the second strike.

#### Direct Download
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.17/releases/finlandia-minigames-5.6.17-mc26.3-fabric.jar

---

### `v5.6.16` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.16-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/97757298/releases/finlandia-minigames-5.6.16-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.16

#### Direct Download
- **[finlandia-minigames-5.6.16-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.16/releases/finlandia-minigames-5.6.16-mc26.3-fabric.jar)**

#### What's New in v5.6.16
- **Stronger End Stone TNT Blast Resistance & Ray Shielding**: Upgraded Bed Wars TNT blasts to two-pass per-block blast resistance with ray attenuation — End Stone now only cracks near direct TNT core hits (`2.15` block radius vs `3.8` for wool/wood & `3.0` for terracotta) and heavily shields inner layers behind it (`+1.75` attenuation), Blast-Proof Glass completely blocks TNT shockwaves behind it, and Fireballs still never damage End Stone.
- Verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.15` (2026-12-09)
- **Direct JAR**: [finlandia-minigames-5.6.15-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/bc0ad0a1/releases/finlandia-minigames-5.6.15-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.15

#### Direct Download
- **[finlandia-minigames-5.6.15-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.15/releases/finlandia-minigames-5.6.15-mc26.3-fabric.jar)**

#### What's New in v5.6.15
- **Team Chests & Ender Chests on ALL 12 Bed Wars Maps**: Added a real Team Chest and Ender Chest beside the Shop & Upgrade villagers on every team base across all 8 procedural Bed Wars maps (Lighthouse, Temple, Sakura, Orbital Crucible, Heaven & Hell, The Solar System, Verity, and IShowSpeed Arena), joining the 4 Hypixel maps so 100% of Bed Wars maps have both working chests & ender chests!
- **Smooth Opening & Match Isolation**: Fixed opening Team Chests & Ender Chests while holding blocks/wool/TNT, added enemy Team Chest protection while their team is alive (unlocks on elimination), cleared Team & Ender Chests cleanly between matches, and saved/restored Survival Overworld Ender Chests in `PlayerSnapshot`.
- Verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.14` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.14-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/feb65fe0/releases/finlandia-minigames-5.6.14-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.14

#### Direct Download
- **[finlandia-minigames-5.6.14-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.14/releases/finlandia-minigames-5.6.14-mc26.3-fabric.jar)**

#### What's New in v5.6.14
- **FFA Default PvP Kit — Added Unbreakable Diamond Axe**: Placed an Unbreakable Diamond Axe right on hotbar Slot 2 beside the Diamond Sword (moving Bow to Slot 3 and Diamond Pickaxe to Inventory Slot 10 alongside Arrows) for instant shield-break PvP.
- Verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.13` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.13-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/4470fb8c/releases/finlandia-minigames-5.6.13-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.13

#### Direct Download
- **[finlandia-minigames-5.6.13-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.13/releases/finlandia-minigames-5.6.13-mc26.3-fabric.jar)**

#### What's New in v5.6.13
- **Fixed Behind-the-Bed Defending Across All Bed Wars Maps**: Moved team spawns back near the Forge, flanked Item/Upgrade shop villagers near Spawn, placed beds forward with guaranteed solid floor & headroom around every side, and tightened anti-grief spawn/forge/villager protection radii so you can build full multi-layer bed defenses behind, beside, in front of, and above your bed on every single Bed Wars map (all 12 maps verified!).
- **Removed Launch Pads from All Bed Wars Maps**: Stripped all Slime Launch Pads and launch pad physics from Bed Wars (`Orbital Crucible` and every other Bed Wars map now have `0` launch pads for classic Bed Wars bridging), while keeping all 18 working Slime Launch Pads on SkyWars `Shattered Earth`.
- Verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.12` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.12-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/a7a9d4a5/releases/finlandia-minigames-5.6.12-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.12

#### Direct Download
- **[finlandia-minigames-5.6.12-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.12/releases/finlandia-minigames-5.6.12-mc26.3-fabric.jar)**

#### What's New in v5.6.12
- **Removed All Admin Panels**: Completely removed all admin panel UI screens, the `P`-key keybind mixin, client/server admin payloads, and `AdminPanelService`.
- All 10 minigames (including Bed Wars with 12 maps, SkyWars with 13 maps, and The Pit with 14 perks & 26 shop items) remain fully playable and verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.11` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.11-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1db9737e/releases/finlandia-minigames-5.6.11-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.11

#### Direct Download
- **[finlandia-minigames-5.6.11-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.11/releases/finlandia-minigames-5.6.11-mc26.3-fabric.jar)**

#### What's New in v5.6.11 — 10 Brand-New Crazy Arena Maps
5 Epic Themes × 2 Modes (**Bed Wars 4-Team** & **SkyWars 12-Player**), bringing **Bed Wars to 12 Maps** and **SkyWars to 13 Maps**:
- **Shattered Earth (SkyWars 12P)** & **Orbital Crucible (Bed Wars 4T)**: Jagged split Earth in space, Floating Molten Core, 10 drifting Planet Shards, split slanted stair rings & **18 real working guided parabolic Slime Launch Pads** with flight fall-damage protection.
- **Heaven & Hell (BW & SW)**: Level split Mid (West Celestial Marble Angel Arch + Wings + Halo vs East Infernal Horned Obsidian Demon Gate), Heaven Cloud & Hell Obsidian bases/spawns + 4 Shrines.
- **The Solar System (BW & SW)**: Radiant glowing Sun Mid with 4 looping Solar Flares + All Real Planets (Mercury, Venus, Earth+Moon, Mars, Jupiter w/ Great Red Spot & Io, Saturn w/ walkable Cassini Rings, Uranus w/ Tilted Ice Ring, Neptune w/ Great Dark Spot & Triton, plus Pluto & asteroid rocks in SkyWars).
- **Verity (BW & SW)**: Giant gaunt mustard-yellow Verity Monster gripping onto the big central Smiley Mid + surrounding Classic, Wink & Verity Smiley Face islands.
- **IShowSpeed Arena (BW & SW)**: Striped Soccer Pitch Mid with twin playable goals, Colossal 3D Portugal #7 IShowSpeed Statue hoisting a checkered soccer ball, CR7 #7 Shrine, Giant Soccer Ball, Luffy's Straw Hat, RGB Stream Desk & Mini Speed / Backflip bases.
- Upgraded **45-slot Map Selectors** in both Bed Wars (12 maps) and SkyWars (13 maps).
- Verified live on Minecraft 26.3 Fabric (`6797/6797` checks, `0` failures, `0` errors).

---

### `v5.6.10` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.10-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/d7aaecd5/releases/finlandia-minigames-5.6.10-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.10

#### Direct Download
- [`finlandia-minigames-5.6.10-mc26.3-fabric.jar`](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.10/releases/finlandia-minigames-5.6.10-mc26.3-fabric.jar)

#### What's New in v5.6.10
- **The Pit — 14 Combat Perks**: Upgraded `/pit perks` to a 45-slot GUI (with a Pit Shop shortcut) and added 8 new live perks (14 total, up to 3 active): **Bounty Hunter**, **Trickle-Down**, **Endless Quiver**, **First Strike**, **Dirty**, **Fireproof**, **Juggernaut**, and **Overheal**.
- **The Pit — 26-Item Expanded Shop**: Upgraded `/pit shop` to a 54-slot GUI (with a Perks shortcut) and added 14 new items: **Gladiator's Blade** (Sharpness I Diamond Sword), **Aegis Chestplate** (Protection I Diamond Chestplate), **Gladiator Shield**, **Marksman Bow** (Power I), **Rapid Crossbow** (Quick Charge II), **Ravine Stick** (Knockback II), **1-Use Mace**, **Ender Pearls**, **Pit Fireballs**, plus **Swiftness, Leaping, Magma, Mending Splash & Berserk Brews**.
- **The Pit — `/pit spawn` 10-Second Gear-Keeping Warp**: Running `/pit spawn` down in the Pit starts a 10-second stand-still warp with portal particles and countdown; moving or taking damage cancels it immediately, while standing still unhit returns you safely to Sky-Dome keeping all your purchased gear, armor, potions, and inventory.
- **Redesigned Vanilla-Authentic Rainbow `Master Tool` Sprite**: Redrew the 16×16 Master Tool texture directly against vanilla Minecraft Jappa pickaxe, axe, and shovel references so it matches authentic vanilla tool proportions, handle angle, dark pixel borders, and specular highlights cleanly in your hotbar.

#### Verification
- Clean Gradle 9.9.3 + Fabric Loom 1.19.7 + Java 25 build & full unit test suite passed.
- Live MC 26.3 dedicated server simulated-player audit passed (`checked=6797, failed=0`, `0` parsing errors).

---

### `v5.6.9` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.9-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/373f6e1c/releases/finlandia-minigames-5.6.9-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.9

#### What's New in `v5.6.9`

#### Vanilla Tooltips Restored
- Removed the custom animated cube/octagon/particle tooltip renderer and mixins so Minecraft renders crisp vanilla tooltips everywhere (while keeping the 4×4 Bed Wars shop cost icons).

#### Bed Wars Balance
- **Maniac Miner & Haste Pool (Block-Breaking Speed Only)**: Switched from `MobEffects.HASTE` to `Attributes.BLOCK_BREAK_SPEED` (`1.2× / 1.4× / 1.6×` block breaking speed) so mining upgrades **never** speed up weapon attack cooldowns.
- **Axes Deal 3 Less Damage**: Reduced melee `ATTACK_DAMAGE` by `3.0` on axes (Wooden Axe `7 → 4`, Stone/Iron/Diamond Axe `9 → 6`, Netherite Axe `10 → 7`) across Bed Wars, Pillars of Fortune, and Lucky Blocks.

#### All 34 Custom Items in Pillars of Fortune (3× Weight)
- Added every custom Bed Wars & TNT Fall item (Lunge Spear, Fire Stick, Knockback Sticks I & II, 1-Use Mace, Loyalty Trident, Lightning Arrows, Berserk Potion, Decay Grate, Sonic Boom, Slap Fish, Player Finder, Void Totem, Frozen Fireball, Ride Pearl, Master Tool, Pop-Up Tower, Bedbug, Dream Defender, Skeleton Turret, Sponge, TNT Sword, Explosive Mace, TNT Bow, Auto-Lit/Throwable/Cluster/Launch/Nuke/Black-Hole TNT, Landmine, Airstrike, Fireball, and Bridge Egg) into Pillars of Fortune at **3× weight** with full live support.

#### Direct Download (Fabric 26.3 — Server + Client)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.9/releases/finlandia-minigames-5.6.9-mc26.3-fabric.jar

#### Verification
- Full JUnit suite: **46/46 passed**
- Live Minecraft 26.3 server audit: **`checked=6797, failed=0`**, **`0` errors**

---

### `v5.6.8` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.8-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/2d0d3f85/releases/finlandia-minigames-5.6.8-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.8

#### What's New in `v5.6.8`

#### Rainbow Master Tool (Bed Wars — Tools & ★ Special Shops, 5 Emeralds)
- New permanent all-in-one **Iron-grade** tool combining **Pickaxe, Axe, Shovel, and Shears** into one unbreakable rainbow tool (`DataComponents.TOOL` merging native MC 26.3 Iron Pickaxe, Iron Axe, Iron Shovel, and Shears mining speeds & harvest tiers).
- Custom 16×16 rainbow pixel-art sprite, rainbow gradient name, and dynamic rainbow animated tooltip theme (prismatic borders, cubes, octagons & twinkling sparkles).
- **Never downgrades or disappears on death** and stays protected from accidental drops and pickaxe upgrades.

#### Void Totem Heart Container Penalty
- Every time a **Void Totem** saves you from the Void, you lose **1 heart container (`-2.0` Max HP)** for the rest of that life (stacking across multiple saves in the same life, resetting cleanly back to full health on death/respawn).

#### Cleaner Descriptions & Big-Title / Small-Subtitle Popups
- Replaced stat-heavy item & upgrade descriptions across Bed Wars and TNT Fall with cleaner, shorter descriptions (e.g. **Void Totem**: *"Saves you from the Void once, then vanishes."*).
- Updated item activations to crisp big bold titles with short subtitles and no raw stat dumps (e.g. **`VOID TOTEM`** / *`Saved you!`*, **`MAGIC MILK`** / *`Hidden from traps!`*, **`DREAM DEFENDER`** / *`Summoned!`*, **`SKELETON TURRET`** / *`Deployed!`*, **`SONIC BOOM`** / *`Unleashed!`*, **`TRAP TRIGGERED`**, **`EXPLOSIVE MACE`**, **`BLACK-HOLE TNT`**, **`AIRSTRIKE`**, and **`MEGA NUKE`**).

#### Direct Download (Fabric 26.3 — Server + Client)
https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.8/releases/finlandia-minigames-5.6.8-mc26.3-fabric.jar

#### Verification
- Full JUnit suite: **46/46 passed**
- Live Minecraft 26.3 server audit: **`checked=6797, failed=0`**, **`0` errors**

---

### `v5.6.7` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/312f8d2b/releases/finlandia-minigames-5.6.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.7

#### What's New in `v5.6.7`

- **Custom Animated Cube & Octagon Tooltip Backgrounds**: Every item tooltip now displays smoothly moving 3D-shaded Minecraft cubes and drifting, pulsing geometric octagons scissored cleanly behind the text, paired with an item-themed dark gradient, glowing border frame, and shimmering corner gems!
- **Real Item-Themed Minecraft Particles Around Tooltips**: Automatically matches both vanilla & custom Finlandia items and animates authentic MC 26.3 particle sprites around the tooltip border:
  - **Fireball / TNT / Blaze / Explosive weapons** → rising flames, lava embers & warm sparks
  - **Frozen Fireball** → dual icy-blue soul flames, orange flames & cyan frost glitters
  - **Ender Pearl / Ride Pearl / Black-Hole TNT / Void Totem** → swirling purple/magenta ender portal particles & teal glints
  - **Sonic Boom / Sculk** → rising sculk souls & sonic charge motes
  - **Wind Charge / Elytra** → sweeping wind gusts
  - **Potions / Magic Milk** → color-matched Minecraft potion swirls
  - **Water / Trident / Ice**, **Golden Apple / Totem**, **Diamond**, **Emerald**, **Leaves / Sakura**, **Combat Weapons** → bubbles, golden hearts, gem glints, fluttering petals & crit sparks!

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.7/releases/finlandia-minigames-5.6.7-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1YzDDmQYCVJr2kA464WH0CVXjyzNxnIMb/view

---

### `v5.6.6` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/d836d68b/releases/finlandia-minigames-5.6.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.6

#### What's New in `v5.6.6`

- **Crisp 4×4 Pixel-Art Bed Wars Shop Cost Icons**: Replaced the oversized 8×8 downscaled vanilla textures on Bed Wars shop & team upgrade icons with hand-crafted **4×4 pixel-art bitmaps** for **Iron Ingot**, **Gold Ingot**, **Diamond**, **Emerald**, **Fireball**, and **Ender Pearl**, drawn inside a single unified 1px black outline beside the 3×5 cost numbers — leaving the vast majority of each shop item unobstructed and fitting even 3-digit prices (`120` Iron) pixel-perfectly inside the slot frame!

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.6/releases/finlandia-minigames-5.6.6-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1wMWmo50VWy5B6XbXW7xd00ao530N30sJ/view

---

### `v5.6.5` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/f0567162/releases/finlandia-minigames-5.6.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.5

#### What's New in `v5.6.5`

- **98.2% Pure Floating Gravity Islands (1.79% Support Pins)**: Stripped the solid Tinted Glass underlayer from every TNT Fall starter & Mid deck — islands now hang almost entirely as pure unsupported floating Sand, Red Sand, Gravel & Concrete Powder over open void air (visibly dripping sand dust underneath!), with only minimal 1×1 fragile pins directly under chests and starter spawn centers (auto-shattered instantly if their sand is ever cleared!).
- **Organic Chain-Reaction Landslides & Upper-to-Lower Deck Smash-Throughs**: Explosions, mining, melee blasts, and tremors trigger real percolating `FallingBlockEntity` avalanches (`38% → 44% → 52%` + overhang bonus) — and sand plunging from upper decks smashes straight through lower decks (`55% → 70% → 85%`)! Placing Leaf Bridges and Landmines stays 100% safe without self-wiping your island.
- **Maximum Falling Chaos**: Wider outer seismic shockwave rings, `1.5×` more flung `FallingBlockEntity` chunks (`420` cap), Black-Hole TNT physically ripping floating sand chunks into its vortex, **Early Rim Tremors** starting at `10s`, `~3×` faster Collapse Phase 1 (`35s`) & Phase 2 (`90s`) waves, and crumbling blocks behind sprinting players' heels during Collapse!

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.5/releases/finlandia-minigames-5.6.5-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/16KJK2MucDIAl7_NSxAMZXn4XnWCz5nDs/view

---

### `v5.6.4` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/e0b3ef1a/releases/finlandia-minigames-5.6.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.4

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.4/releases/finlandia-minigames-5.6.4-mc26.3-fabric.jar
- **Google Drive Backup:** https://drive.google.com/file/d/19RAQyN53owHfsdEp4diBOOYnQ3g-iJWk/view

#### What's New in `v5.6.4`
- **4-Frame Animated TNT Bow** (`assets/finlandia/items/tntfall_tnt_bow.json` + `pulling_0/1/2`):
  - Idle bow (`tntfall_tnt_bow.png`) now cleanly shows **no arrow** when not drawing.
  - Drawing smoothly animates through vanilla MC 26.3's `minecraft:using_item` + `minecraft:use_duration` pull stages (`pulling_0` → `pulling_1` → `pulling_2`) as the limbs flex, string draws back, and the red-and-white TNT arrow ignites with a blazing full-charge fuse spark!
- **Vanilla Base-Model TNT Sword & Explosive Mace**:
  - **TNT Sword**: Modeled pixel-for-pixel off vanilla `iron_sword.png` with a crisp perpendicular Red/White `"TNT"` wrap around the blade and red & white TNT crossguard/pommel accents.
  - **Explosive Mace**: Modeled pixel-for-pixel off vanilla `mace.png` (preserving the exact vanilla Heavy Core steel head & Breeze Rod shaft) with crisp Red & White TNT accents in the front panel, diagonal side vent, collar, and pommel.
- **Verified**: All unit tests + full live Minecraft 26.3 server audit (`checked=6797, failed=0`, `failedChecks=0`, `0` errors).

---

### `v5.6.3` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7b0ccb37/releases/finlandia-minigames-5.6.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.3

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.3/releases/finlandia-minigames-5.6.3-mc26.3-fabric.jar
- **Google Drive Backup:** https://drive.google.com/file/d/1kezpg-gqfBv_tcBplDC-IjrB9WaWIPrT/view

#### What's New in `v5.6.3`
- **9 Brand-New Handcrafted Outer Minigame Islands** replacing the previous outer minigame realms around the Alpine Sakura Sky Hub (`d = 88`, lossless 90° cardinal facing toward the Hub, Survival Overworld preserved at slot 10; existing `v5.5.7–v5.6.2` saves automatically wipe & rebuild the new islands cleanly!):
  1. **Dungeon of the Arbalist** (`18° NNE`) — Medieval Archery Keep, solid-roofed shooting pavilion, 3-lane Hay & Target bullseye range, flanking watchtowers & giant mounted Crossbow.
  2. **Bed Wars** (`54° ENE`) — Red vs Blue dual fortresses, broken war-bridge, Diamond & Emerald forges, giant Red Bed & crossed Diamond Swords.
  3. **SkyWars** (`90° East`) — Quartz & Deepslate-Tile Mid Loot Shrine, 4 floating satellite loot crags linked by solid arched sky-bridges, and glowing Winged Sky-Chest.
  4. **Pillars of Fortune** (`126° ESE`) — Rolling grassy hills & 7 grounded 3×3 Bedrock pillars topped with Voxel Players & random chaos drops.
  5. **Makers Wars II** (`162° SSE`) — Custom Kit Workshop & giant 3D Crafting Table, Blue Engineer Redstone TNT Cannon bunker (explosion-safe), and Orange Builder Fort with Tamer Creeper.
  6. **FFA** (`198° SSW`) — Twin Marble Elytra Drop Towers, recessed miniature 16×16 chunk battlefield diorama, and giant Wings + Diamond Sword icon.
  7. **The Pit** (`234° WSW`) — Sunlit Roman Sandstone Colosseum with sunken Gladiator Pit, 3-tier seating, banners, braziers & floating Golden Sky-Dome Ring.
  8. **Advancement Hunters** (`270° West`) — Grand Explorer Prismarine Library with Bookshelf alcoves, vaulted ribs, Lectern balconies & floating Golden Trophy + Compass.
  9. **Manhunt** (`306° WNW`) — Tri-dimensional Overworld + Nether Fortress (eternal Soul Fire) + End Obsidian Dragon Pillar framing the central Stronghold 5×5 End Portal & giant Tracking Compass.
- **Full Live MC 26.3 Audit Verified**: `portals=10/10`, `npcs=10/10`, `landmarks=9/9`, `realPortals=0`, `20/20` grounded Slime Launch Pads + solid landing spots, live round-trip pad flight (`arbalist_out` & `arbalist_ret` both `dist=0.00`), Elytra Launch Pad (`peakY=151.0`), `checked=6797, failed=0`, `failedChecks=0`, `0` errors.

---

### `v5.6.2` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/667bc466/releases/finlandia-minigames-5.6.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.2

#### Direct Download (Minecraft 26.3 Fabric)
- **GitHub Direct JAR:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.2/releases/finlandia-minigames-5.6.2-mc26.3-fabric.jar
- **Google Drive Backup:** https://drive.google.com/file/d/1ExgkfnyVkaWSyob6t1KgZ0lMt4VUF0Ad/view

#### What's New in `v5.6.2`
- **Complete Jappa-Style 16×16 Pixel-Art Overhaul for ALL 10 TNT Fall Sprites** (studied directly against vanilla Minecraft 26.3 `diamond_sword`, `mace`, `bow`, `slime_ball`, `wind_charge`, `tnt_side`, and `ender_eye` silhouettes, hue-shifted color ramps, and top-left bevel shading):
  - **TNT Sword**: Authentic 5-pixel beveled diagonal broadsword silhouette with gleaming forged steel tip, coral-crimson TNT blade, geometrically perpendicular white `"TNT"` paper wrap, armored iron/gold blast crossguard with glowing ember core, oak grip & brass pommel.
  - **Explosive Mace**: Authentic **45° tilted Heavy Core warhead** (`minecraft:item/handheld_mace` parent!) housing an embedded crimson + white TNT core, molten flank blast vent, blazing apex fuse spark, and sleek forged steel shaft with gold collar.
  - **All 8 Custom Explosive Items Redrawn**: 3D cylindrical 3-stick **Throwable TNT**, 5-stick brass-strapped **Cluster TNT**, emerald slime-pad + wind-charge **Launch TNT**, vanilla curved-stave **TNT Bow** (`minecraft:item/bow` parent!) with nocked dynamite arrow, Fat-Man steel warhead **Mega Nuke TNT**, Gargantua accretion-disk **Black-Hole TNT**, 3D beveled steel **TNT Landmine**, and tilted red signal flare + crimson smoke plume **Airstrike Beacon**.
- **Verified**: Clean Gradle build + all unit tests + full live Minecraft 26.3 server audit (`checked=6797, failed=0`, `failedChecks=0`, `0` datapack/parsing errors).

---

### `v5.6.1` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/6cc6122d/releases/finlandia-minigames-5.6.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.1

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.1/releases/finlandia-minigames-5.6.1-mc26.3-fabric.jar

#### What's New in v5.6.1
- **TNT Sword** (Unbreakable Iron Sword with custom handheld TNT blade sprite — Starter, Mid & Refill chests):
  - Melee hits trigger a snappy explosion right on the enemy (`1.5s` cooldown) that shatters island supports beneath their feet with **zero self-damage & zero self-knockback**.
- **Explosive Mace** (Unbreakable Mace with custom handheld TNT warhead mace sprite — Mid, Refill & rare Starter chests):
  - Melee smashes trigger a **height-scaled seismic explosion** (`2.8` → `6.0` blast radius, `4.0` → `7.8` avalanche shatter radius on high drops!), resetting your fall distance with a rebound bounce and **zero self-damage**.
  - **Right-Click Ground Slam**: Right-clicking a block while falling (`>= 2.5m`) unleashes a seismic crater right where you land (`3.0s` cooldown).
- **Updated TNT Fall `P` Admin Panel Tab**: 1-click access to TNT Sword, Explosive Mace & TNT Bow (+ also included in "Give All Custom TNTs").

#### Verification
- 44/44 JUnit tests passed
- Live headless MC 26.3 Fabric server audit: `checked=6797, failed=0`, `failedChecks=0`, `0` errors (`melee(tntSword=true,explosiveMace=true)=true`).

---

### `v5.6.0` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.6.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/d495b1cf/releases/finlandia-minigames-5.6.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.6.0

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.6.0/releases/finlandia-minigames-5.6.0-mc26.3-fabric.jar

#### Brand-New 10th Minigame — TNT Fall (`finlandia:tnt_fall`)
Join via the **★ Game Selector Star** (center slot) or `/play tntfall` (aliases: `tnt`, `tnt_fall`, `tf`, `boom`)! The Alpine Sakura Sky Hub stays at 10 outer islands cleanly for your builder bot.

- **3 Multi-Layered Gravity-Block Maps**:
  - **Desert Dunes (Small · 4P)** — 2-deck Sand/Red Sand starter dunes + 3-deck Pyramid Mid Crater
  - **Volcanic Ash (Classic · 8P)** — 2-deck Gravel/Ash starter cliffs + 3-deck Magma Mid Caldera
  - **Rainbow Powder (Mega · 12P)** — 3-deck Concrete Powder starter islands + 3-deck Prismatic Mid Crater
  - Every deck rests on hidden fragile `TINTED_GLASS` supports so explosions shatter underside supports AND fling real falling gravity debris outward in massive cascading avalanches!
- **Decaying Leaf-Only Bridges (8–10s)**:
  - Leaves are strictly the ONLY placeable bridging blocks; every placed leaf decays in `8–10` seconds with progressive block-crack warnings & leaf particles.
  - Players spawn with `64× Decaying Bridge Leaves`, `2× Auto-Lit TNT`, Unbreakable Wood Pickaxe & Leather Chestplate.
- **Auto-Lit TNT (`2.0s` snappy fuse) + ALL 8 Custom Explosive Items (custom pixel-art sprites!)**:
  1. **Throwable TNT** — right-click to chuck live TNT across islands (early impact detonation)
  2. **Cluster TNT** — splits into 5 bouncing mini-TNTs on detonation
  3. **Launch / Bouncy TNT** — 1.2s fuse, max `0.75♥` self-damage & massive jump boost for TNT-jumping across the void
  4. **TNT Bow** — fires flaming Explosive Arrows that detonate on impact
  5. **Mega Nuke TNT** — 3.0s alarm siren, `7.5`-block blast & `9.5`-block avalanche shatter
  6. **Black-Hole TNT** — pulls nearby players (`11b`) & falling blocks inward before flinging everyone sky-high
  7. **TNT Landmine** — arms in `1.0s`, detonates instantly (`0` fuse) when an enemy steps near
  8. **TNT Rain Airstrike Beacon** — throws a red targeting flare & rains 10 lit TNTs from the sky
- **Explosive PvP Pacing**: `50%` reduced self-TNT damage, **`60s` Chest Refill**, and **Escalating Island Collapse Timer** (Phase 1 at `35s`, Hyper-Collapse at `90s`).
- **11th Tab in the `P` Secret Admin Panel**: Dedicated **TNT Fall** live controls (Join, Force Start, Reset, Cycle 3 Maps, Refill Chests, Trigger Collapse Wave, Give All 8 Custom TNTs, Give Leaves, Toggle TNT Rain Chaos, Give TNT Bow).

#### Verification
- 44/44 JUnit tests passed
- Live headless MC 26.3 Fabric server audit: `checked=6797, failed=0`, `failedChecks=0`, `0` errors across all 10 minigames + Alpine Sakura Hub + Survival + 11-tab Admin Panel.

---

### `v5.5.7` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b7565881/releases/finlandia-minigames-5.5.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.7

#### Direct Download
- **Fabric 26.3 JAR (Server + Client)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.7/releases/finlandia-minigames-5.5.7-mc26.3-fabric.jar

#### What's New in v5.5.7
- **New Organic Alpine Sakura Sky-Hub Center Island**:
  - Replaced the center hub island with a `78×78` (`r=37`) rolling Alpine Sakura Mountain Island featuring craggy stalactite cliffs with Amethyst veins, **Spawn Compass Plaza** at `(0, cy, +4)` with a live Emerald Beacon underneath, **West Guild Gazebo**, **East Champions Victory Podiums** (`1st` Gold / `2nd` Iron / `3rd` Copper), **Mossy Enchanting Shrine**, 4 Amethyst Spires, fallen `PINK_PETALS` carpets, warm path lantern posts, and winding cobblestone footpaths.
  - **Colossal Balanced Twisting Pure-Pink Sakura World-Tree** on the Northern Ridge with helical fluted 6-sided bark trunk, 7 gnarled buttress roots, 3 asymmetric leader trunks, 16 sweeping boughs, 32 drooping secondary forks, hanging glowing End-Rod blossom tendrils, and golden chain lanterns.
  - **Preserves ALL 10 Existing Outer Realm Islands & 20 Grounded Slime Launch Pads**: Outer realms positioned smoothly around a half-step decagon (`d=88`) keeping North (Sakura Tree) and South (Elytra Launch Pad) 100% unobstructed, with automatic upgrade & clean wipe of older hubs.
- **Working South Overlook Vertical Elytra Sky-Launch Pad**:
  - Stepping onto the open-sky `5×5` South Overlook Slime Launch Pad at `(0, eyPad, +21)` automatically equips an unbreakable Hub-only **Sky Hub Elytra** + infinite-refill **Sky Boost Rockets** (`flight=2`), smoothly rockets you `+50` blocks straight above the Sakura canopy, opens Elytra glide at the apex, and automatically strips Hub Elytra & Rockets whenever entering any minigame or Survival Overworld.

#### Verification
- 40/40 JUnit tests passed
- Live headless MC 26.3 Fabric server audit: `checked=6797, failed=0`, `failedChecks=0`, `0` errors (including live verification of the Alpine Sakura center island, 20 grounded Slime Launch Pads, and South Overlook Vertical Elytra Sky-Launch Pad).

---

### `v5.5.6` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/4baf1d64/releases/finlandia-minigames-5.5.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.6

#### Direct Download (Fabric MC 26.3)
- **[finlandia-minigames-5.5.6-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.6/releases/finlandia-minigames-5.5.6-mc26.3-fabric.jar)**

#### What's New in v5.5.6
- **Bed Wars Shop Prices Now Show Item Icons + Numbers**:
  - Every Bed Wars shop and upgrade slot now draws a crisp 1px black-outlined miniature **currency icon** (Iron Ingot, Gold Ingot, Diamond, or Emerald) right next to its price number.
  - Dual-cost items draw **both rows** with their actual item icons + numbers (e.g., **Frozen Fireball** shows `[Diamond icon] 2` + `[Fireball icon] 1`; **Ride Pearl** shows `[Diamond icon] 1` + `[Ender Pearl icon] 1`).
  - Cleaned up singular/plural cost tooltip labels (`1 Diamond`, `1 Emerald`).
- **Skeleton Turret Cost Update**: Reduced from `12 Gold` to **`5 Gold`**.

#### Verification
- Full JUnit suite + live headless MC 26.3 Fabric server audit: **`checked=6797, failed=0`**, **`failedChecks=0`**, **`0` errors**.

---

### `v5.5.5` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/4f7f7b90/releases/finlandia-minigames-5.5.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.5

#### Direct Download (Fabric MC 26.3)
- **[finlandia-minigames-5.5.5-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.5/releases/finlandia-minigames-5.5.5-mc26.3-fabric.jar)**

#### What's New in v5.5.5
- **Bed Wars *Ride Pearl* (`1 Ender Pearl + 1 Diamond`, `★ Special`)**:
  - Custom winged-saddle cyan pearl pixel-art sprite (`finlandia:ride_pearl`).
  - Throw to immediately ride your flying Ender Pearl through the air with trailing portal & end-rod particles (press Shift anytime to dismount early, or ride all the way to impact).
  - Cleanly dismounts and lands safely outside walls/ceilings with **ZERO Ender Pearl damage** and zero Endermite spawns!
  - Dual-cost shop recipe (`1 Ender Pearl + 1 Diamond`) that never lets you spend an already-upgraded Ride Pearl as the regular Ender Pearl ingredient.

#### Verification
- Full JUnit suite + live headless MC 26.3 Fabric server audit: **`checked=6797, failed=0`**, **`failedChecks=0`**, **`0` errors**.

---

### `v5.5.4` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/9a6185b3/releases/finlandia-minigames-5.5.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.4

#### Direct Download (Fabric MC 26.3)
- **[finlandia-minigames-5.5.4-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.4/releases/finlandia-minigames-5.5.4-mc26.3-fabric.jar)**

#### What's New in v5.5.4 — 8 New Bed Wars Shop Items

#### Classic Utility Items (`Utility` Tab)
- **Compact Pop-Up Tower (`24 Iron`)**: Progressively erects a team-colored wool sniper tower with an open doorway, interior climbing ladder, 5x5 deck, and crenellated battlements (respects all arena protections; every block marked player-placed).
- **Dream Defender (`120 Iron`)**: Team-loyal Iron Golem that hunts enemies only (ignores teammates) and auto-dies after **120 seconds**.
- **Bedbug (`40 Iron`)**: Throwable snowball that spawns a team-loyal Silverfish (never burrows into stone) that hunts enemies only and auto-dies after **15 seconds**.
- **Magic Milk (`4 Gold`)**: Drink for **30 seconds** of enemy-trap immunity without clearing Speed/Jump/Invis potions or leaving an empty bucket.
- **Sponge x4 (`3 Gold`)**: Place to instantly dry nearby enemy water (including waterlogged blocks) with a steam burst and vanish cleanly.

#### Custom `★ Special` Items (`★ Special` Tab)
- **Void Totem (`2 Emeralds`)**: Custom sprite (`finlandia:void_totem`). Keep anywhere in your inventory or offhand — when knocked into the void, consumes 1 Void Totem, teleports you straight back to your base spawn with **Blindness for 1 second**, and sets your HP to **3 Hearts**. Never wasted on normal melee deaths.
- **Frozen Fireball (`1 Fireball + 2 Diamonds`)**: Custom icy fireball sprite (`finlandia:frozen_fireball`). Flies straight like a Fireball, turns blast blocks into fragile **insta-mine Ice** instead of destroying them (never touches beds, obsidian, glass, bedrock, or Nothing Blocks), **cracks with vanilla block-breaking animation when walked on** and shatters cleanly with zero water, and inflicts **Slowness II for 3 seconds**.
- **Skeleton Turret (`12 Gold`)**: Deploys a **stationary Skeleton** wearing an unbreakable **Iron Helmet** & Bow, pinned to the exact block placed, attacks enemies only, shoots **2x slower** (every 4.0s), and auto-dies after **40 seconds**.

#### Verification
- Full JUnit suite + live headless MC 26.3 Fabric server audit: **`checked=6797, failed=0`**, **`failedChecks=0`**, **`0` errors**.

---

### `v5.5.3` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/40a37b62/releases/finlandia-minigames-5.5.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.3

#### Direct Download (Minecraft 26.3 Fabric — Server + Client Universal)
- **GitHub Direct JAR:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.3/releases/finlandia-minigames-5.5.3-mc26.3-fabric.jar
- **Google Drive Mirror:** https://drive.google.com/file/d/1E7hcRW_0HpuG5EW3RLPhFj2eUUKXjaGc/view

#### What's New in `v5.5.3`
- **Bed Wars *Bridge Eggs* (`1 Emerald`, Utility & Quick Buy)**:
  - Added **Bridge Egg** to Bed Wars for **`1 Emerald`** (in both **Utility** and **Quick Buy**).
  - Builds a continuous **2-wide team-colored wool bridge** mid-air behind the egg, marks every placed block as player-placed (breakable by shears/hand, blastable by Fireballs/TNT, auto-cleared on arena reset), respects all arena bounds & spawn/generator/villager protections, and never hatches random chickens.
- **Every-Tick, Zero-Gap Bridge Egg Engine (`BridgeEggTracker`, Bed Wars + Pillars of Fortune)**:
  - Replaced the old single-sample, tick-skipping loop with `BridgeEggTracker` hooked directly into `ThrownEgg.tick()` from **tick 1 through impact** with `0.30`-block sub-step interpolation across each tick's flight segment (`startPos -> endPos`).
  - Eliminates all mid-bridge holes on fast/diagonal throws, plays placement sound & cloud particles on **every single tick**, protects the thrower's hitbox from suffocation, and automatically defers blocks by 1 tick on steep downward throws so the egg never collides with its own wool.

#### Verification
- Clean Gradle 9.9.3 / Java 25 / Fabric Loom 1.19.7 build + full JUnit test suite passed (`0` failures).
- Live headless Minecraft 26.3 Fabric server verification audit passed (`checked=6797, failed=0`, `failedChecks=0`, `0` errors), confirming `18/18` ticks placed (`54` wool blocks, `0` gaps, 100% player-placed) in Bed Wars and `16/16` ticks placed (`45` blocks, `0` gaps) in Pillars of Fortune.

---

### `v5.5.2` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/2084faf6/releases/finlandia-minigames-5.5.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.2

#### Direct Download (Minecraft 26.3 Fabric — Server + Client Universal)
- **GitHub Direct JAR:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.2/releases/finlandia-minigames-5.5.2-mc26.3-fabric.jar
- **Google Drive Mirror:** https://drive.google.com/file/d/1Mp7AV5F9psc2K1YGGV5mDyttSmQ6BtTr/view

#### What's New in `v5.5.2`
- **5 Brand-New Custom SkyWars Maps (8 Total Maps Across 5 Scales: Mini 4P → Mega 16P!)**:
  - **Mini · 4P — *Clockwork Observatory*** (`clockwork`, `d = 41`, `20` chests: 12 starter + 8 mid): `34×34` Brass & Copper Astrolabe Mid, sunken Enchanting Pit, elevated cross-catwalks & open overhead Armillary Rings.
  - **Small · 8P — *Sunken Aqueduct*** (`aqueduct`, `d = 52`, `36` chests: 24 starter + 12 mid): `46×46` flooded Roman Cistern Plaza, 8-pillar Triumphal Rotunda, 4 elevated aqueduct viaducts & 4 Semi-Mid ruins.
  - **Medium · 8P — *Shattered Citadel*** (`citadel`, `d = 64`, `36` chests: 24 starter + 12 mid): `58×58` 3-Level Fractured Fortress with Underground Vault Crypt, Ruined Cathedral Keep, Belfry Overlook, 4 outer bastions (low drawbridges + high sky-arches) & 4 diagonal outposts.
  - **Large · 12P — *Jade Pagoda Gorge*** (`jade`, `d = 76`, `50` chests: 36 starter + 14 mid): `68×68` Twin Gorge split by a turquoise Koi River & void waterfalls, Underground Jade Cavern, twin crimson bridges, 3-tier Jade Pagoda & 4 Lantern Shrines.
  - **Mega · 16P — *Aetherium Colossus*** (`mega`, `d = 94`, `76` chests: 48 starter + 28 mid): `84×84` colossal 16-player multi-deck Sky-Shipyard with Octagonal Sky-Dock Ring, 4 Sky-Ramps to Sanctuary Crown, 4 Obelisk Pylons with Amethyst Energy Beams, chain-suspended Reactor Undercroft, Hovering Crystal Spire & 8 Ring Sanctums.
- **All 3 Original Maps Kept + Dynamic 8-Map Scaling**:
  - *Cherry Shrine* (`Small 8P`), *Frostspire* (`Medium 8P`, default), and *Magma Forge* (`Large 8P`) all remain playable alongside the 5 new maps.
  - Upgraded **36-slot 8-Map Selector GUI** (lobby slot `2`), `/sw map <clockwork|small|aqueduct|medium|citadel|large|jade|mega>` tab-completion, `P`-key Admin Panel **Cycle All 8 Maps** + quick-pick controls, per-map `4P / 8P / 12P / 16P` player caps & maximally spaced spawn orders, and clean dynamic chunk-wipe resets between Mega 16P and smaller scales.
  - Preserves all SkyWars gameplay rules (Full Leather Armor + Stone Sword/Pickaxe/Shovel + 32 Stone starter kit, zero axes, zero leather armor in chests, 1:00 +10s per-chest restock holograms).

#### Verification
- Clean Gradle 9.9.3 / Java 25 / Fabric Loom 1.19.7 build + full JUnit test suite passed (`0` failures).
- Live headless Minecraft 26.3 Fabric server verification audit passed (`checked=6797, failed=0`, `failedChecks=0`, `0` datapack/parsing errors), live-building and verifying all 8 SkyWars maps + Mega-to-Frostspire outer-island cleanup.

---

### `v5.5.1` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/789d5c30/releases/finlandia-minigames-5.5.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.1

#### What's New in v5.5.1

- **Secret `P`-Key Admin Panel Now Open to ALL Players (Strictly via `P` Key)**:
  - Every player (OP and non-OP alike) on a Finlandia server or world can now open the 10-tab Admin Panel (Global/Hub + all 9 minigames) by pressing **`P`** in-game.
  - Removed the `/fadmin` command shortcut so players must press **`P`** to open it.
  - Added clean `P`-key toggle-close debounce so pressing `P` again closes the panel smoothly without bouncing back open; stays 100% vanilla on non-Finlandia servers.
- **Verified Live**: Full JUnit suite + live headless MC 26.3 server audit passed (`isNonOp=true, pKeyOnlyNoCmd=true, allPlayerAllowed=true`, all 10 tabs & all 9 games, `checked=6797, failed=0, failedChecks=0, 0 errors`).

#### Direct Download (Universal Server + Client JAR — Minecraft 26.3 Fabric)
- **GitHub Direct Download**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.1/releases/finlandia-minigames-5.5.1-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1iKcvlWIXKxuJ0y0qAE4cgR3LXKXE5N-g/view

---

### `v5.5.0` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.5.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1faab482/releases/finlandia-minigames-5.5.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.5.0

#### What's New in v5.5.0

- **Brand-New Minigame #8 — Advancement Hunters** (100% Native Random-Seed World Race!):
  - Spawns players into a fresh, isolated **Random-Seed** Overworld + Nether + End trio every match with guaranteed dry-land spawns and isolated portals (never touches Survival!).
  - Rolls a random vanilla MC 26.3 advancement (`121` obtainable targets); first player to earn it scores `+1` point and rolls the next target — first to `pointsToWin` wins!
  - Fully customizable via `/ah config` GUI or `/ah` commands: **Dimensions** (Overworld Only / Overworld + Nether / All), **Difficulty** (Easy / Normal / Hard / Challenges Only / Everything), **Category Tab** (All / Story / Adventure / Husbandry / Nether / End), **Points to Win** (`1/3/5/7/10`), **PvP**, **Keep Inventory**, **Custom Seed**, and **Skip Vote** (`/ah skip`).
  - Safely snapshots and restores every player's original Survival advancements cleanly on exit!
- **Brand-New Minigame #9 — Classic Manhunt** (100% Native Speedrunner vs. Hunters!):
  - Fresh isolated **Random-Seed** Overworld + Nether + End trio every match with isolated portals and a native **Ender Dragon fight**.
  - **Customizable Runner Head Start** (`0s–300s`, default `30s`, `/mh headstart <sec>`): Hunters watch from a removable glass sky cage above spawn during the countdown while Runners sprint away.
  - **Cross-Dimension Tracking Compass**: Tracks the Runner across **Overworld, Nether, AND The End** using native MC 26.3 `LodestoneTracker`, automatically locks onto the Runner's last Nether/End portal when they switch dimensions, Sneak+Right-click switches target Runner, never drops on death, and always returns on Hunter respawn!
  - **Classic Win Conditions**: Runners win by slaying the Ender Dragon; Hunters win by eliminating all Runners (dead Runners become flying invisible Ghosts; Hunters respawn infinitely).
- **10-Island Grand Realms Sky Hub (`20` Launch Pads) + `/menu` (`9` Games) + 10-Tab Secret Admin Panel (`P` Key)**:
  - Auto-upgrades older hubs to the 10-island decagonal layout (`d = 72`, `20` grounded Slime Launch Pads, `5` Gothic Spires & waterfalls) with bespoke Advancement Hunters & Manhunt realms, `/menu` slots `27` & `35`, and two new 10-action tabs in the secret `P`-key Admin Panel.
- **Verified Zero Bugs & Zero Cross-Game Conflicts**: Full 25-test JUnit suite + live headless MC 26.3 server audit across ALL 9 games, 2 consecutive random-seed matches, portal isolation, Survival restoration, 10-island Hub, and all 10 Admin Panel tabs (`checked=6797, failed=0, failedChecks=0, 0 errors`).

#### Direct Download (Universal Server + Client JAR — Minecraft 26.3 Fabric)
- **GitHub Direct Download**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.5.0/releases/finlandia-minigames-5.5.0-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1VNm73GYKcB5i1OS-At2fiVcxTcbTQmKv/view

---

### `v5.4.1` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.4.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5cf34fd8/releases/finlandia-minigames-5.4.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.4.1

#### Direct Download
- **[finlandia-minigames-5.4.1-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.4.1/releases/finlandia-minigames-5.4.1-mc26.3-fabric.jar)**

#### What's New in v5.4.1
- **Secret Admin Panel (`P` Key) for EVERY Game**: OP players (level 2+) and singleplayer world hosts can press `P` (or run hidden `/fadmin`) to open a sleek tabbed Admin Control Console auto-focused on their current game — covering **Global/Hub + ALL 7 minigames** (*Bed Wars*, *SkyWars*, *Pillars of Fortune*, *FFA*, *The Pit*, *Dungeon of the Arbalist*, and *Makers Wars II*) with 10 live server-validated controls per tab. Completely invisible and vanilla-safe for non-OP players.
- **Grand Realms Sky Hub Bug Fixes & Closer 8-Island Layout**: Brought all 8 satellite realms in closer (`SATELLITE_DIST = 92 -> 68`, void gap `45 -> 25` blocks, snappier `1.3s` Slime Launch Pad arcs), fixed all imported Hub visual/structural bugs (0 exposed dirt on level plateaus, 4/4 intact Gothic Spires off walkways, 4 real cliff waterfalls, unclipped rear island buildings, properly oriented Survival Windmill sails + hydrated wheat, basalt-sealed Makers Wars volcano, non-falling Pit sandstone rim, clean `160`-block legacy wipe).

*Live MC 26.3 Headless Server Audit: 6,797 command blocks checked, 0 failed, 0 errors, all 7 games + Hub + Secret Admin Panel verified.*

---

### `v5.4.0` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.4.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/8cd4803e/releases/finlandia-minigames-5.4.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.4.0

#### Direct Download
- **GitHub Direct JAR (Universal Server + Client, MC 26.3 Fabric)**: https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.4.0/releases/finlandia-minigames-5.4.0-mc26.3-fabric.jar
- **Google Drive Mirror**: https://drive.google.com/file/d/1_DTivNayam63FbpCg71mL1E2NHUgE69Y/view

#### What's New in v5.4.0
- **Brand-New Standalone Minigame #7 — The Pit (`finlandia:the_pit`, Map: Gladiator Ring)**: Floating Roman Colosseum mesa with 60×60 Sandy Pit, 4 Molten Lava Ravines & bridges, PvP-safe Y+35 Floating Sky-Dome Sanctuary, Slow-Falling Drop Oculus, Gold & XP Levels, Kill-Streak Bounties, instant-use Golden Heads, Upgrade Shop (`/pit shop`), 6 Perks (`/pit perks`, up to 3 active), own **8th Sky Hub Island** (**16 Slime Launch Pads** total!), and `/menu` slot 33.
- **FFA Overhaul**: Pure open void immediately outside the 16×16 chunks (**NO walls**), **50-block open-void buffer** → `⚠ Please return to the arena!` + continuous **2-second Wither** beyond 50 blocks, **all armor/weapons/tools Unbreakable**, **infinite stacks** on Wind Charges/Ender Pearls/consumables/blocks/ammo, and **kill-only Totem of Undying refresh**.
- **3 New 1v1 Bed Wars Maps (7 Total Maps)**: **Lighthouse**, **Temple**, and **Sakura** added to the upgraded 36-slot Map Selector GUI & `/bw map`.
- **3 New SkyWars Size Maps**: **Cherry Shrine** (Small, 24b), **Frostspire** (Medium, 35b default), and **Magma Forge** (Large, 46b) — 32 chests each, selectable via lobby Map Selector or `/sw size`.

---

### `v5.3.2` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.3.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/1f7ff78a/releases/finlandia-minigames-5.3.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.2

#### Direct Download (Server + Client — Minecraft 26.3 Fabric)
- **[finlandia-minigames-5.3.2-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.3.2/releases/finlandia-minigames-5.3.2-mc26.3-fabric.jar)**

#### What's New in v5.3.2
- **Brand-New Monumental Grand Realms Sky Hub (`HubBuilder` & `FinlandiaArcadeManager`)**:
  - **14 Working Grounded Slime Launch Pads (7 Outbound Hub → Realm + 7 Return Realm → Hub)**: Step onto any `5×5` glowing Sea Lantern & Slime Block launch pad to launch along a silky-smooth server-guided parabolic sky arc (`1.7s` flight, zero fall damage, glowing realm-colored particle ribbon, clean arrival apron) directly to any satellite realm or back to the Central Sky Hub!
  - **Organic Multi-Lobe Floating Islands + 7 Bespoke Realms + 8 Colossal 3D Voxel Sky Icons**: Central Celestial Gothic Citadel Hub (4 buttressed oxidized-copper spires, 7 organic Cherry & Oak trees, flush Emerald Beacon medallion, cascading waterfalls, **3D Royal Crown**) surrounded by **Dungeon of the Arbalist** (Blackstone Boss Citadel, Gatehouse, Ribbed Dome, Dungeon Cubes & **3D Crossbow**), **Bed Wars** (Red & Blue Castle Keeps, Giant Beds, Haste/Speed Pools & **3D Bed**), **SkyWars** (5-Island Vertical Cluster with 4 Orbiting Starter Islets & **3D Crossed Diamond Sword & Golden Spear**), **Pillars of Fortune** (Void Rift, 8 Staggered 14–26b Bedrock/Amethyst Monoliths, Aerial Bridges & **3D Golden Lucky Block**), **Makers Wars II** (2-Tiered Roman Colosseum, Erupting Volcano & **3D Molten War Hammer**), **FFA** (Twin Quartz/Gold Elytra Spires, Enchanting Forge, Floating Chunk Diorama & **3D Elytra Wings + Sword**), and **Survival Overworld** (20b Snow Peak, Medieval Windmill with 4 Wool Sails, Golden Wheat, Farmhouse & **3D Grass Block + Diamond Pickaxe**)!
  - **Cooler Multi-Layered Ornate Gothic Portals**: Sculpted `9×9` 3D Gothic arches with glowing thresholds, outer buttress pillars, upside-down stair corbels, hanging lanterns, Gold finials, stained-glass pane energy fins, and dual-layer swirling vortex particles — while keeping walk-in portals, Villager NPCs, Speed II + Jump Boost II, `★ Game Selector`, and automatic save upgrades working 100%!
- **FFA Expanded to `16×16` Chunks (`256` Chunks = `256×256` Blocks) Floating in Pure Void**:
  - Copies `16×16` (`256`) genuine Overworld noise chunks from `finlandia:ffa_source` directly into pure-void `finlandia:ffa` (with automatic `finlandia:void_arena` fallback on older saves!) so **everything right outside the invisible `NothingBlock` walls is 100% pure open void (`AIR`)**, with background chunk pre-warming for zero lag spike on rotation!
- **SkyWars Starter Kit — `+32` Stone Blocks**:
  - Every SkyWars player now starts with **`32` Stone blocks** (hotbar slot `3`) alongside Full Leather Armor and Stone Sword/Pickaxe/Shovel (still zero axes & zero leather armor in chests!).

#### Verified on Live Headless Minecraft 26.3 Fabric Server
- `FINLANDIA v5.3.2 REAL-MAP 26.3 VERIFICATION END: checked=6797, failed=0`
- `SimulatedPlayerAudit`: `failedChecks=0` (`0` datapack/parsing/light errors; live Hub Slime Launch Pad flight `peakY=124.0`, `distToDest=0.00`, `noGravity=false`, `hp=20.0`; SkyWars `32` Stone starter kit; FFA `256`-chunk pure-void cutout + `NothingBlock` walls + 100% pure void outside + live `16×16` rotation).

---

### `v5.3.1` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.3.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7efb55f8/releases/finlandia-minigames-5.3.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.1

#### Direct Download (Universal Server + Client JAR — MC 26.3 Fabric)
- **[Download finlandia-minigames-5.3.1-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.3.1/releases/finlandia-minigames-5.3.1-mc26.3-fabric.jar)**

#### What's New in `v5.3.1`

#### Fixed *Dungeon of the Arbalist* Mob Hitboxes & Crossbow Arrow Hit Registration
Fixed **3 Minecraft 1.20.1 → 26.3 engine regressions** strictly isolated to `finlandia:arbalist` (zero effect on Overworld, Bed Wars, SkyWars, Pillars, FFA, or Makers Wars II):
1. **Restored Classic `0.3F` Close-Range Mob Hitbox Margin (`ArbalistProjectileMarginMixin`)**: MC 1.21.6–26.3 shrank `ProjectileUtil.computeMargin(Entity)` from a constant `0.3F` down to `0.0F` across the first ~9.5 blocks of crossbow travel (nearly every dungeon room!). Restoring `0.3F` inside `finlandia:arbalist` ensures shots aimed at mob arms, shoulders, head edges, cave spiders, guardians, bats, slimes, and bosses connect cleanly at every range.
2. **Eliminated Rapid-Crossbow & Multishot i-Frame Arrow Bouncing (`ArbalistArrowHitMixin`)**: 32 of Arbalist's 64 crossbows (including the starter `default` crossbow at `delay: 9` ticks and fast elemental crossbows at `delay: 4..8` ticks) plus Multishot volleys previously struck enemies during vanilla's 10-tick `damageCooldownTime` i-frames, causing arrows to bounce right off mob hitboxes with zero damage. Clearing `damageCooldownTime` on `enemy`-tagged mobs inside `finlandia:arbalist` makes every rapid shot register cleanly.
3. **Restored Full Unscaled Tipped-Arrow `custom_effects` Durations (`ArbalistArrowPotionDurationMixin`)**: MC 1.20.5–26.3's `Arrow.getPotionDurationScale()` (`0.125F`) divided Arbalist's `custom_effects` by 8, crushing `duration: 2` damage-trigger `Luck` / `Dolphin's Grace` / elemental effects down to 1 tick (silently dropping hits whenever the mob ticked after the arrow) and cutting Frost/Glacier/Blizzard/Fog debuffs by 8×. Restoring `1.0F` strictly inside `finlandia:arbalist` guarantees reliable hit registration and full debuff durations.

#### Bed Wars Balance Updates
- **Sonic Boom (Warden's Heart) — `20`-Second Cooldown & Double Cost (`4 Emeralds`)**:
  - Price doubled from `2 Emeralds` → **`4 Emeralds`** in `★ Special`.
  - Added a strict **20-second (`400`-tick) per-player cooldown** after firing, complete with a sweeping vanilla item-cooldown overlay on any remaining Warden's Hearts in your hotbar and `⏱ Sonic Boom on cooldown (X.Xs)!` feedback without wasting the item if clicked early.
- **Both Knockback Sticks — Costs Doubled**:
  - **Knockback Stick I** (Purple band): `40 Iron` → **`80 Iron`** (spends smoothly across multiple stacks).
  - **Knockback Stick II** (Yellow band): `10 Gold` → **`20 Gold`**.

#### Verification
- **Unit Tests**: 100% passing (Java 25, Gradle 9.9.3, Fabric Loom 1.19.7).
- **Live Headless MC 26.3 Server Audit**: `checked=6797, failed=0`, `failedChecks=0`, `0` datapack/parsing errors — verified `mobHitboxFix(arbM=0.30,owM=0.00,luckDur=2)=true`, `sonicBoom(4em,...,cd20s=true)=true`, and `kbSticks12(80i/20g,noKB3)=true` live!

---

### `v5.3.0` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.3.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/74ce0f5e/releases/finlandia-minigames-5.3.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.3.0

#### Direct Download
- **[Download `finlandia-minigames-5.3.0-mc26.3-fabric.jar`](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.3.0/releases/finlandia-minigames-5.3.0-mc26.3-fabric.jar)** (Universal Server + Client Fabric 26.3, Java 25)

#### What's New in `v5.3.0`
- **Brand-New Minigame — *FFA* (`finlandia:ffa`, 6th Active Minigame + 7-Island Heptagonal Sky Hub!)**:
  - **16 Randomly Generated World Chunks (`4×4` = `64×64` blocks)** from a genuine Overworld noise generator, automatically rotating to 16 fresh random chunks every **10 minutes** (`600s` = `12,000` ticks) with a live top BossBar countdown and sleek invisible `NothingBlock` walls.
  - **Creative Mode Kit-Builder Sky Lobby (NO Command / OP Items!)**: Design custom kits freely in Creative Mode while `FfaKitSanitizer` blocks ALL command blocks, structure/jigsaw/test blocks, barriers, lights, debug sticks, bedrock, spawners, vaults, spawn eggs, `BLOCK_ENTITY_DATA`/`ENTITY_DATA` NBT exploits, and nested Shulker Box / Bundle contraband.
  - **Custom `/enchant` Command (`/enchant <enchantment> [level]`, `/ench`, `/ffa enchant`)**: Non-OP and OP players can enchant their held item directly inside the FFA Kit-Builder Lobby (leaving vanilla OP `/enchant <targets> <enchantment> [level]` untouched everywhere else).
  - **Elytra Sky-Drop Spawn**: Drop into the arena high in the sky gliding down with an unbreakable Elytra — **100% invincible while in the sky** — and instantly equip your saved Custom Kit the moment you land!
- **Bed Wars Void-Fall Drop Prevention**: Blocks BOTH hotbar `Q` drops AND inventory throws while falling into the void in Bed Wars (returning inventory throws back into your inventory).
- **Invisibility Hides Worn Armor Too (Server + Client!)**: Invisible players have all 4 worn armor slots + Elytra hidden while preserving armor defense & inventory, restoring when invisibility ends, and keeping non-player mobs (like Arbalist custom enemy models) untouched.
- **Faster *Pillars of Fortune* Item Drops (`1–6` Seconds)**: Sped up random item drops from `10–15s` → **`1–6s`** (`20–120` ticks).
- ***SkyWars* Starter Kit & Loot Overhaul**:
  - **Full Leather Armor + Stone Tools Starter Kit** (`STONE_SWORD`, `STONE_PICKAXE`, `STONE_SHOVEL` — no axe).
  - **Never Leather Armor in Chests** (Common chests roll Golden/Chainmail armor upgrades instead).
  - **No Axes Anywhere in SkyWars** (removed from all 5 chest tiers and starter kit).

#### Verification
- **27/27 JUnit tests passed** (incl. new `FfaTest`, `InvisibleArmorHelperTest`, `SkyWarsTest` 2,000-chest zero-leather/zero-axe check, `ArcadeRegistrationTest`).
- **Live Headless MC 26.3 Fabric Server Audit**: `checked=6797, failed=0`, `failedChecks=0`, `0` datapack/parsing errors across all 6 active minigames, 7-island Hub, and Survival Overworld.

---

### `v5.2.0` (2026-12-08)
- **Direct JAR**: [finlandia-minigames-5.2.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/a3255c73/releases/finlandia-minigames-5.2.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.2.0

#### Direct Download (Server + Client — Minecraft 26.3 Fabric)
- **[finlandia-minigames-5.2.0-mc26.3-fabric.jar (23 MB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.2.0/releases/finlandia-minigames-5.2.0-mc26.3-fabric.jar)**

#### What's New in `v5.2.0`
#### Unvaulted *Dungeon of the Arbalist* (`finlandia:arbalist`) — 100% MC 26.3 Bug-Fixed & Cross-Game Isolated!
- **Restored to the Active Roster (5 Active Minigames, 0 Vaulted)**:
  - Playable from the auto-upgrading **6-Island Hexagonal Grand Sky Hub** (new Arbalist mossy watchtower & archery target gallery island), `/menu` slot `31`, or `/play arbalist` (`/play arb`, `/play dungeon`).
- **Isolated Per-Dimension GameRules (`ArbalistDimensionRulesMixin`)**:
  - Enforces all 20 authentic Command Realm `level.dat` rules strictly inside `finlandia:arbalist` (`naturalRegeneration=false`, `keepInventory=true`, `doImmediateRespawn=true`, `mobGriefing=false`, `doMobLoot=false`, `doTileDrops=false`, `doMobSpawning=false`, `fireSpread=0`, `randomTickSpeed=0`, etc.) with **zero effect** on Survival Overworld, Bed Wars, SkyWars, Pillars of Fortune, Makers Wars II, or the Sky Hub.
- **Undead Sunburn Immunity (`ArbalistNoSunBurnMixin`)**:
  - Outdoor Castle & Kingdom undead enemies never burn in sunlight during Finlandia's permanent Always Day.
- **15 Deep MC 26.3 Datapack & Gameplay Fixes**:
  1. **Crossbow Shooter-ID Tagging (`shoot_crossbow.mcfunction`)**: Migrated legacy `CustomPotionEffects` (`{Id:30}`) → MC 26.3 `item.components."minecraft:potion_contents".custom_effects` (`minecraft:dolphins_grace`), restoring shooter attribution, player damage-boost scaling (`check_id_damage`), and Rabbit's Foot boosts across all 64 crossbows!
  2. **Full-Component Shop Purchases, Item Returns & Leaderboard Heads**: Fixed all 13 `components.'minecraft:custom_data'` partial-copy bugs (`purchase.mcfunction`, `drop_back_inventory_item`, `give_back_offhanded_item`, `check_throw_item_count`, and all 3 leaderboard menus + 2nd/3rd-place slot selectors) so purchased potions, armor, weapons, and leaderboard heads retain their full `custom_name`, `lore`, `potion_contents`, `profile`, `enchantments`, `attribute_modifiers`, and `dyed_color`.
  3. **Slot-0 Treasure Overwrite Race Fix (`game:mechanics/main.mcfunction`)**: Moved treasure conversion ahead of `hotbar.0` crossbow/flint/leather replacement so nuggets picked up into an empty slot `0` right after firing a shot always convert into `treasure` score and are never lost.
  4. **269 MC 26.3 SNBT Text Component Fixes**: Converted every JSON-stringified `CustomName` and `minecraft:lore` value across tutorial holograms, upgrade animations, revive bars, boss timers, minimap markers, and leaderboards to native MC 26.3 SNBT text components.
  5. **Adventure Mode Compass (`adventure/compass/start.mcfunction`)**: Migrated legacy `LodestonePos.{X,Y,Z}` → `minecraft:lodestone_tracker.target.pos[0..2]`.
  6. **Witch Lingering Potions (`enemy/witch/throw_potion.mcfunction`)**: Updated `summon minecraft:splash_potion` → `summon minecraft:lingering_potion` for MC 1.21.5+/26.3's entity split.
  7. **Leaper Slowness Detection (`enemy/leaper/main.mcfunction`)**: Migrated legacy `ActiveEffects[{Id:2}]` → `active_effects[{id:"minecraft:slowness"}]`.
  8. **Primed TNT Safety Killer (`general/_dim/main.mcfunction`)**: Fixed legacy `nbt={Fuse:1s}` → MC 26.3 lowercase `nbt={fuse:1s}` so primed TNT never detonates inside the dungeon.
  9. **Leaderboard Sign Score Storage**: Migrated all 9 `new_{top,middle,bottom}_score.mcfunction` files from legacy `Text1` → `front_text.messages[0]`.
  10. **Zero Cross-Game Leaks**: Removed global `below_name` scoreboard hijacking, global `time set 18000`, and `saturation 255` god-mode regen; added automatic `game:end` cleanup when the last player exits mid-run; preserved 3×3 lobby spawn + `(0,0)` RNG chest force-loading; fixed boss `playsound` namespaces (`minecraft:entity.generic.explode`); and verified zero attribute leakage (`attack_speed`, `knockback_resistance`, `block_break_speed`) into Makers Wars II, Bed Wars, SkyWars, Pillars of Fortune, Hub, or Survival.

#### Verification (Live Headless MC 26.3 Server + Full JUnit Suite)
- **All `6,797` Arbalist command blocks parsed cleanly via MC 26.3 Brigadier (`failed=0`)**
- **`0` datapack / function / loot table / advancement / SNBT parsing errors**
- **`57/57` custom Arbalist map artworks (`map_0..map_56`) loaded cleanly**
- **Live 5×5 procedural dungeon generation**: `25/25` rooms, `16` outer spawns, `40` doorways, `748` zombie spawnpoints, `0` rogue potion clouds
- **Live simulated player audit (`failedChecks=0`)** across **6-Island Sky Hub → Dungeon of the Arbalist (all mechanics + exact `18/18` treasure conversion + auto `game:end`) → Makers Wars II (0 attribute/state leak) → Pillars of Fortune → SkyWars → Bed Wars → Survival Overworld → Return to Hub**

---

### `v5.1.11` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.11-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/ed17a7a8/releases/finlandia-minigames-5.1.11-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.11

#### Direct Download
- **[Download `finlandia-minigames-5.1.11-mc26.3-fabric.jar` (1.1 MB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.1.11/releases/finlandia-minigames-5.1.11-mc26.3-fabric.jar)**

#### What's New in `v5.1.11`
- **`Haste Pool` (`1 Diamond`) — Now Stacks With Maniac Miner!**:
  - Renamed **Base Haste I** → **`Haste Pool`** and lowered its cost from `5 Diamonds` → **`1 Diamond`**.
  - Stacks additively (`+1` Haste level while inside your team base) with **Maniac Miner**: grants **Haste I** alone, **Haste II** with Maniac Miner I, and **Haste III** with Maniac Miner II!
- **`Speed Pool` (`3 Diamonds`)**:
  - Renamed **Base Speed I** → **`Speed Pool`** and lowered its cost from `6 Diamonds` → **`3 Diamonds`** (preserves Speed II potions without overwriting them).

#### Requirements
- **Minecraft `26.3`** (Java `25`)
- **Fabric Loader `0.20.1+`** & **Fabric API `0.169.0+26.3`**

---

### `v5.1.10` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.10-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/176231ec/releases/finlandia-minigames-5.1.10-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.10

#### Direct Download
- **[Download `finlandia-minigames-5.1.10-mc26.3-fabric.jar` (1.1 MB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.1.10/releases/finlandia-minigames-5.1.10-mc26.3-fabric.jar)**

#### What's New in `v5.1.10`
- **Thinner, Simpler Knockback Stick Bands Matching Vanilla `stick.png` Shading**:
  - Redesigned `kb_stick_1.png` (Purple) & `kb_stick_2.png` (Yellow) strictly over vanilla `stick.png`'s exact silhouette (`0` added/removed pixels) using the stick's natural luminance shading.
- **Removed Knockback III Stick & Doubled Remaining KB Stick Prices**:
  - Removed Knockback Stick III from both Melee and `★ Special` shops (and deleted its assets).
  - Doubled remaining costs: **Knockback Stick I** = **`40 Iron`**, **Knockback Stick II** = **`10 Gold`**.
- **8 Bed Wars Gamemodes (`1v1`, `2v2`, `3v3`, `4v4`, `1v1v1v1`, `2v2v2v2`, `3v3v3v3`, `4v4v4v4`)**:
  - Select any mode via the lobby **Game Mode Selector** GUI (slot `3`) or `/bw mode <mode>`, with automatic Ruins (2-team) ↔ Dreamgrove/Eastwood/Aquarium (4-team) map sync and HUD display.
- **Player-Count-Scaled Generators + Automatic Even Splitting**:
  - Team Forges scale faster with team player count (`1.0 + 0.5 × (teamPlayers - 1)`); Diamond & Emerald generators scale faster with total match players (`1.0 + 0.15 × max(0, totalPlayers - 2)`).
  - Whenever 2+ alive players stand in ANY Forge, Diamond, or Emerald generator, both new drops and ground piles split evenly round-robin across everyone inside.
- **`/party` (and `/p`, `/pc`) With Party Leader**:
  - Full party lifecycle: `invite` (clickable `[ACCEPT]`/`[DECLINE]`), `accept`, `decline`, `leave` (leader auto-promotion), `kick`, `promote`, `disband`, `list`, `warp`, `/pc <msg>` party chat, leader-join auto-pull into minigames, and same-team grouping in Bed Wars whenever `playersPerTeam ≥ 2`.
- **New `★ Special` Item — `Player Finder` (`3 Emeralds`)**:
  - Steve-skin-infused 32-frame compass (`finlandia:player_finder`) that tracks **only alive enemy players** (never yourself or teammates).
  - Right-click to swap enemy targets; the client patches the tracked enemy's **live Minecraft skin face** directly onto the compass dial beneath a live rotating red needle!
- **Fixed Infinite Saturation**:
  - Stopped locking player saturation to `20.0` every tick (which caused rapid vanilla 0.5s saturation regen nonstop). Hunger remains full (`20`, zero starvation / zero hunger cost on Lunge III Spear) while saturation starts at `0.0` so normal 4s natural regen and finite Golden Apple saturation work properly.

#### Requirements
- **Minecraft `26.3`** (Java `25`)
- **Fabric Loader `0.20.1+`** & **Fabric API `0.169.0+26.3`**

---

### `v5.1.9` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.9-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/b602d468/releases/finlandia-minigames-5.1.9-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.9

#### Direct Download (Server + Client — MC 26.3 Fabric)
- **[finlandia-minigames-5.1.9-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.9-mc26.3-fabric.jar)**

#### What's New in v5.1.9
- **New Bed Wars 1v1 Map — `Ruins` (Authentic Hypixel 2-Team Map)**:
  - Pick **`★ Ruins (1v1)`** directly from the Bed Wars Map Selector GUI (Iron Sword icon) or via `/bw map 1v1` / `/bw size ruins`.
  - Exact 180°-symmetric medieval stone-ruin arena with **2 opposing bases (Red vs Blue)** facing straight across Mid, **2 Team Forges**, **2 flanking Diamond generators**, **2 Mid Emerald generators**, authentic Team Chest + Ender Chest + dual shopkeeper alcoves, and **2× farther Nothing Block borders** (`233×233`).
  - Full 2-team session support: guaranteed **1v1 Red vs Blue** auto-split when 2 players ready up (and scales cleanly to 2v2 / 4v4), Red/Blue lobby team toggle, and clean 2-team Red/Blue live HUD scoreboard.

---

### `v5.1.8` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.8-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/7fe5ba69/releases/finlandia-minigames-5.1.8-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.8

#### Direct Download (Server + Client — MC 26.3 Fabric)
- **[finlandia-minigames-5.1.8-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.8-mc26.3-fabric.jar)**

#### What's New in v5.1.8
- **Slap Fish Rebalance**: Adjusted from 10 durability / Knockback V to **7 durability** and **Knockback IV** (still **3 Emeralds** in ★ Special, un-eatable, breaks after 7 hits).
- **50% Faster Decay Grates (~3.7s total)**: Scaled the entire copper oxidation → pause → cracking lifecycle 50% faster across all 3 phases (`13t` / `0.65s` per oxidation stage, `13t` pre-break pause, `22t` cracking stages `0..9`, vanishes at `74t` / `3.70s`).
- **Berserk Potion Instant Damage II**: Upgraded the Instant Damage trade-off from level I to **Instant Damage II** (6 hearts) alongside **5s Strength III**, **5s Regeneration**, and **5s Speed II**.

---

### `v5.1.7` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/74a24e82/releases/finlandia-minigames-5.1.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.7

#### Download
- **Direct JAR Download (Fabric 26.3 — Server + Client)**: [finlandia-minigames-5.1.7-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.7-mc26.3-fabric.jar)

#### What's New in v5.1.7
- **Fixed Knockback Stick Grip Alignment & True 3D Wrapped Sleeve**:
  - Fixed a 1px diagonal offset on Purple (KB I), Yellow (KB II), and Green (KB III) Knockback Sticks that previously left wood pixels exposed along the underside.
  - Symmetrically centered the grip on vanilla `stick.png`'s true centerline (`x + y = 16`) as a rounded cylindrical sleeve wrapping all the way around the stick from the **bottom 25% to the top 25%** with crisp perpendicular wrap seams!

---

### `v5.1.6` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/19c4ebac/releases/finlandia-minigames-5.1.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.6

#### Download
- **Direct JAR Download (Fabric 26.3 — Server + Client)**: [finlandia-minigames-5.1.6-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.6-mc26.3-fabric.jar)

#### What's New in v5.1.6
- **Sonic Boom Now Stops at Solid Walls**: Both the Warden Sonic Boom beam particles and its 7-heart armor-piercing blast now impact and stop cleanly against solid walls instead of passing through them.
- **New Bed Wars ★ Special Item — Slap Fish (3 Emeralds, 10 Durability, Knockback V)**:
  - Un-eatable fish (`Items.COD`) enchanted with **Knockback V** and equipped with `10` max durability (`1` durability consumed per melee slap, shattering cleanly on hit #10) — sends enemies flying!

---

### `v5.1.5` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/c1719320/releases/finlandia-minigames-5.1.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.5

#### Download
- **Direct JAR Download (Fabric 26.3 — Server + Client)**: [finlandia-minigames-5.1.5-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.5-mc26.3-fabric.jar)

#### What's New in v5.1.5
- **Compact Multi-Line Wrapped Shop & Upgrade Tooltips**: All Bed Wars **Item Shop** and **Upgrades & Traps** descriptions now automatically wrap into clean stacked lines (`≤ 34` characters wide) so tooltips never stretch across the screen.
- **Redesigned Flush 25%→75% Banded Knockback Sticks**: Reworked Purple (KB I), Yellow (KB II), and Green (KB III) Knockback Stick sprites so the colored grip band wraps flush directly on the vanilla stick shaft from the bottom 25% to the top 25% (clean wood tips at both ends, zero protruding blobs!).
- **Renamed Strength Potion → Berserk Potion (Golden Cork, 1 Emerald)**:
  - Grants **Strength III (5s)**, **Regeneration (5s)**, and **Speed II (5s)** — plus deals **Instant Damage** when drunk for high-risk berserk burst plays!

---

### `v5.1.4` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/45c9ff31/releases/finlandia-minigames-5.1.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.4

#### Download
- **Direct JAR Download (Fabric 26.3 — Server + Client)**: [finlandia-minigames-5.1.4-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.4-mc26.3-fabric.jar)

#### What's New in v5.1.4
- **New Bed Wars ★ Special Ability — Sonic Boom (Warden's Heart, 2 Emeralds, 1 Use)**:
  - **Custom Warden's Heart Pixel Sprite (`finlandia:sonic_boom`)**: Crafted directly from Minecraft 26.3's official Warden ribcage, `warden_heart.png`, `echo_shard.png`, and `sonic_boom` palette, displaying a crisp green `2` corner cost badge in the shop!
  - **1-Second Slowness Camera Zoom-In Charge**: Right-clicking consumes 1 Warden's Heart, plays the Warden's `WARDEN_SONIC_CHARGE` wind-up, focuses glowing cyan sculk particles along your live aim line, and zooms your camera in with high-level Slowness for 1.0 second before snapping back cleanly as the beam fires.
  - **20-Block Warden Sonic Boom**: Unleashes the real Warden's `SONIC_BOOM` particle beam and thunderous `WARDEN_SONIC_BOOM` sound 20 blocks straight out wherever you are looking (passes through blocks!).
  - **7 Hearts Armor-Piercing Damage + Massive Knockback (Hits Teammates Too!)**: Deals **7 full hearts (14.0 HP)** via `DamageTypes.SONIC_BOOM` (pierces all armor & Protection enchantments) with huge synced knockback — hits **both enemies and teammates**!

---

### `v5.1.3` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/3fe5f236/releases/finlandia-minigames-5.1.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.3

#### Download
- **Direct JAR Download (Fabric 26.3 — Server + Client)**: [finlandia-minigames-5.1.3-mc26.3-fabric.jar](https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.1.3-mc26.3-fabric.jar)

#### What's New in v5.1.3
- **Renamed Blaze Rod → Fire Stick**: The Fire Aspect III Blaze Rod in the Bed Wars ★ Special shop is now named **Fire Stick** (both in the shop and in your inventory).
- **Faster Decay Grates with 1-Second Pre-Break Pause**:
  - Oxidizes **1 stage every 1 second** (Clean 0s → Exposed 1s → Weathered 2s → Oxidized 3s).
  - Pauses for **1 second** once fully oxidized (3s..4s) before breaking starts.
  - Plays player-style breaking cracks **3× faster** (~1.65s / 33 ticks) before vanishing cleanly!
- **Custom Golden-Cork Strength III Potion Sprite**: Built directly from Minecraft 26.3's real vanilla Strength Potion (`potion.png` + `potion_overlay.png` + real Strength liquid color `0xFFC700`) with a gleaming **golden cork**!
- **3 Custom Banded Knockback Sticks (with Enchanted Glint)**:
  - **Knockback Stick I** — **20 Iron** (purple grip + enchanted glint)
  - **Knockback Stick II** — **5 Gold** (yellow band + enchanted glint)
  - **Knockback Stick III** — **4 Emeralds** (green band + enchanted glint)
- **Currency-Colored Corner Cost Numbers on ALL Shop Icons**: Every Bed Wars Item Shop & Upgrades icon renders its numeric cost in the top-left corner colored by currency (Iron = white, Gold = gold, Diamond = aqua, Emerald = green — e.g. green `6` on the Trident) with a crisp 1px black outline!
- **Borders 2× Farther Away**: Expanded Bed Wars Nothing Block borders & build bounds (Dreamgrove `±106`, Eastwood `±118`, Aquarium `±136`), SkyWars (`±86`), and Pillars of Fortune (`±78`).
- **Connected Fences, Glass Panes, Iron Bars, Gates & Walls**: Post-paste `updateShape` pass across Dreamgrove, Eastwood, Aquarium, and Hub bridges so fences & glass panes connect seamlessly.

---

### `v5.1.2` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/c93783f2/releases/finlandia-minigames-5.1.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.2

#### Direct Download
- **[Download finlandia-minigames-5.1.2-mc26.3-fabric.jar (948 KB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.1.2/releases/finlandia-minigames-5.1.2-mc26.3-fabric.jar)** — Universal Server + Client Fabric 26.3 (Java 25, Fabric Loader 0.20.1+, Fabric API 0.169.0+26.3)

#### What's New in v5.1.2
- **100% Invisible SkyWars Chest Tiers (Zero Labels Anywhere)**: Removed all rarity text from holograms, chest GUI titles (plain vanilla `Chest`), item names, chat banners, Hub portal holograms, and HUD!
- **1 Locked Tier Per Chest**: Each chest rolls its hidden loot tier once when the match starts (Starter: 80/10/5/4/1%; Mid: 0/50/25/18/7%) and keeps that exact tier across every restock.
- **Per-Chest Open-Triggered 1:00 Timer (+10s Per Restock, Unlimited)**: Opening (or breaking) a chest displays a floating countdown timer directly above THAT chest starting at `1:00`. When it hits `0`, that chest quietly restocks (and respawns if broken) with subtle cloud particles — **no big `CHESTS RESTOCKED!` screen title or chat announcement!** Each subsequent restock takes `+10s` longer (`1:00` → `1:10` → `1:20` → `1:30` …, unlimited!).
- **All 7 Minecraft 26.3 Spears Added to SkyWars Loot**: Wooden, Stone, Golden, Copper, Iron, Diamond, and enchanted **Netherite Spears** (with Sharpness, Lunge, and Fire Aspect scaling) now spawn naturally alongside swords, axes, armor, blocks, Wind Charges, Fireworks, and Maces.
- **Verified Live**: Headless MC 26.3 server audit passed with **0 failed checks** and **0 parsing errors** (`plainTitles=32/32`, `holos(before=0, afterOpen=1, afterRestock=0)`, `spears=68`, `leakedRarityNames=0`, `tierLocked=true`, `timers=(60/70/80/90) ok=true`).

---

### `v5.1.1` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/a0752fc8/releases/finlandia-minigames-5.1.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.1

#### Direct Download
- **[Download finlandia-minigames-5.1.1-mc26.3-fabric.jar (947 KB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.1.1/releases/finlandia-minigames-5.1.1-mc26.3-fabric.jar)** — Universal Server + Client Fabric 26.3 (Java 25, Fabric Loader 0.20.1+, Fabric API 0.169.0+26.3)

#### What's New in v5.1.1
- **Fixed Instant-Unready Bug When Right-Clicking `★ Ready Up`** across **SkyWars**, **Pillars of Fortune**, and **Bed Wars** lobbies:
  - Right-clicking `★ Ready Up` while aiming at any block (like the glass floor or lobby wall) previously triggered both `UseBlockCallback` and `UseItemCallback` on the exact same click — toggling Ready ON and instantly back OFF.
  - Added a 10-tick (500ms) server-side click debounce in `FinlandiaArcadeManager.onUseItem` across all hub/lobby items (`★ Ready Up`, `Choose Team`, `Map Selector`, `★ Game Selector`, `Return to Hub`) plus a 6-tick Bridge Egg debounce in `PillarsOfFortuneGame`.
- **Updated `★ Game Selector` Nether Star Tooltip Lore** to match the 4 active games (Bed Wars, Makers Wars II, Pillars of Fortune, SkyWars) + Survival Overworld.
- **Verified Live**: Headless MC 26.3 server audit passed with **0 failed checks** and **0 parsing errors**, including a new `onUseBlock` + `onUseItem` double-fire regression test (`doubleFireStayedReady=true`).

---

### `v5.1.0` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.1.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/504abe19/releases/finlandia-minigames-5.1.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.1.0

#### Direct Download
- **[Download finlandia-minigames-5.1.0-mc26.3-fabric.jar (947 KB)](https://raw.githubusercontent.com/landrcy/finlandia-minigames/v5.1.0/releases/finlandia-minigames-5.1.0-mc26.3-fabric.jar)** — Universal Server + Client Fabric 26.3 (Java 25, Fabric Loader 0.20.1+, Fabric API 0.169.0+26.3)

#### What's New in v5.1.0
#### Brand-New Custom Native Java SkyWars (`finlandia:skywars`)
- **5 Chest Rarity Tiers** (shown in both the Chest GUI title and glowing floating holograms above every chest, with sparkles on Epic & Legendary chests): **Common**, **Uncommon**, **Rare**, **Epic**, and **Legendary**.
- **Exact Rarity Probabilities**:
  - **Starter Island Chests (3 per island × 8 islands = 24 chests)**: **80%** Common, **10%** Uncommon, **5%** Rare, **4%** Epic, **1%** Legendary.
  - **Main Mid Citadel Chests (8 chests — 4 inner pedestal + 4 outer battlement)**: **0%** Common, **50%** Uncommon, **25%** Rare, **18%** Epic, **7%** Legendary.
- **Guaranteed Blocks & Escalating Loot**: Every chest (all rarities, Starter & Main) guarantees building blocks. Higher tiers unlock enchanted Diamond armor/swords, Ender Pearls, Wind Charges, Golden Apples & Potions — and **Legendary** chests guarantee **enchanted Netherite gear** plus sometimes **Fireworks** (Elytra + zero-self-damage Boost Rockets OR Multishot Crossbow + Explosive Star Rockets) and/or an enchanted **Skybreaker Mace** (Density + Wind Burst)!
- **Automatic 45-Second Chest Restock**: Live top BossBar counts down every **45 seconds**, automatically respawns broken chests, re-rolls every chest's rarity & loot, refreshes floating holograms, and announces Legendary/Epic spawns!
- **Solo & Up to 8 Players**: Ready up via `★ Ready Up` or `/ready`, 3-second drop cages with fall-damage grace, PvP loot drops, void elimination into Adventure Ghost Mode, and Last One Standing victory.

#### Auto-Upgrading 5-Island Grand Sky Hub & Updated `/menu`
- Added the dedicated **SkyWars** floating island (twin quartz/diamond towers + hovering miniature Legendary Chest sky-island showcase) to the Grand Sky Hub and updated `/menu` to 4 active games (**Bed Wars**, **Makers Wars II**, **Pillars of Fortune**, **SkyWars**) + **Vaulted Arbalist** + **Survival Overworld**. Existing worlds automatically upgrade cleanly!

#### Live MC 26.3 Verification
- Clean Gradle build & full JUnit suite passed (including 20,000-roll Monte Carlo rarity verification).
- Live headless MC 26.3 server audit passed with **0 failed checks** and **0 datapack/parsing errors** across the 5-Island Sky Hub, all 4 active games (including SkyWars 32/32 chest population, 60/60 Legendary enchanted Netherite + Mace + Fireworks checks, and 45s broken-chest restock), Vaulted Arbalist, and Survival Overworld.

---

### `v5.0.10` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.10-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/dc4aa5e0/releases/finlandia-minigames-5.0.10-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.10

#### Direct Download (Minecraft 26.3 • Fabric Server + Client — Ultra-Slim 897 KB JAR!)
- **Download Mod JAR**: https://github.com/landrcy/finlandia-minigames/raw/dc4aa5e0/releases/finlandia-minigames-5.0.10-mc26.3-fabric.jar

#### What's New in `v5.0.10`
- **Always Day & No Weather Across All Games**:
  - Locked `GameRules.ADVANCE_TIME = false` and `GameRules.ADVANCE_WEATHER = false`, pinned `WorldClocks.OVERWORLD` to sunny midday (`6000` ticks, paused & enforced every 10 ticks), cleared rain & thunder across all dimensions, and disabled Makers Wars II's `time set midnight` meteorite hazard switch.
- **Fixed Instabreak Bug Permanently (Including Existing Saves!)**:
  - Diagnosed the root cause: Ultimate Spleef's `attribute @s block_break_speed base set 999999` leaked out because `block_break_speed` was never reset on leave.
  - Added `PlayerStateStore.resetPlayerAttributes` resetting all 16 vanilla player attributes (`block_break_speed = 1.0`, `mining_efficiency = 0.0`, `attack_speed = 4.0`, `entity_interaction_range = 3.0`, etc.) on login, Hub/Survival warps, and every game join/leave — immediately curing existing saves!
- **Streamlined Roster (3 Active Minigames + Vaulted Arbalist + Auto-Upgrading 4-Island Hub)**:
  - **Removed**: **Elytra Race**, **Island Fall**, and **Ultimate Spleef** (slimming the mod JAR from 32 MB down to **897 KB** and cutting server boot to ~7.4s!).
  - **Vaulted**: **Dungeon of the Arbalist** — removed from active Hub/rotation while preserving all MC 26.3 assets safely in the Finlandia Vault (shown as `🔒 Dungeon of the Arbalist (VAULTED)` in `/menu`).
  - **Auto-Upgrading 4-Cardinal Sky Hub**: Bed Wars (North), Makers Wars II (East), Pillars of Fortune (South), and Survival Overworld (West), plus 3×3 chunk pre-warming on `/survival` so Survival warps are instant!

#### Live Headless MC 26.3 Verification
- `failedChecks=0`, `failed=0`, `0` datapack/parsing errors, `instabreakCured(bbs=1.00)=true`, `clearWeather=true`, `permDay(tick=6000)=true`, `arbalistVaulted=true`, 4-cardinal Hub & instant `/survival` chunk delivery verified.

---

### `v5.0.9` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.9-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/8f9c7ea0/releases/finlandia-minigames-5.0.9-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.9

#### Direct Download (Minecraft 26.3 • Fabric Server + Client)
- **Download Mod JAR**: https://github.com/landrcy/finlandia-minigames/raw/8f9c7ea0/releases/finlandia-minigames-5.0.9-mc26.3-fabric.jar

#### What's New in `v5.0.9`
- **Permanent Daytime (Never Night Time)**: Locked `GameRules.ADVANCE_TIME = false` and pinned the MC 26.3 `WorldClocks.OVERWORLD` clock to sunny midday (`6000` ticks, paused & continuously enforced) so it is never night anywhere on the server.
- **Clean Classic Quick Buy Tab**: Moved all custom Finlandia items off the main **Quick Buy** screen so they appear **exclusively inside the `★ Special` tab**.
- **3 New Bed Wars `★ Special` Shop Items** (8 custom items total):
  - **Blaze Rod (Fire Aspect III)** — **`8 Gold`**
  - **Strength III Potion (10s)** — **`1 Emerald`**
  - **Decay Grate** — **`8` for `2 Gold`** (copper grates renamed **Decay Grate**): oxidizes every **5 seconds** (`Clean → Exposed → Weathered → Oxidized`), then displays player-style breaking cracks (`0..9`) over **5 seconds** before shattering and vanishing!
- **2 New Bed Wars Diamond Base Upgrades**:
  - **Base Speed I** — **`6 Diamonds`** (permanent Speed I while at your team base)
  - **Base Haste I** — **`5 Diamonds`** (permanent Haste I while at your team base)

#### Live Headless MC 26.3 Verification
- `checked=8834, failed=0`, `0` datapack/parsing errors, `failedChecks=0`, `permDay(tick=6000)=true`, `specialOnly(8)=true`, `decayGrate(item=true,live=true,crackPkts=+4)=true`.

---

### `v5.0.8` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.8-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/a982a1f4/releases/finlandia-minigames-5.0.8-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.8

#### Direct Download (Minecraft 26.3 • Fabric Server + Client)
- **Download Mod JAR**: https://github.com/landrcy/finlandia-minigames/raw/a982a1f4/releases/finlandia-minigames-5.0.8-mc26.3-fabric.jar

#### What's New in `v5.0.8`
- **Bed Wars `★ Special` Shop Weapon Price Balance**:
  - **Lunge Spear (Lunge III, Sharp III, 3 Durability)**: doubled from `5 Gold` → **`10 Gold`**.
  - **Trident (Loyalty I)**: doubled from `3 Emeralds` → **`6 Emeralds`**.
  - **Mace (1 Durability)** (`1 Emerald`), **Lightning Arrow** (`3` for `1 Emerald`), and **Wind Charge** (`16` for `6 Gold`) remain unchanged.

---

### `v5.0.7` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.7-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/89828c77/releases/finlandia-minigames-5.0.7-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.7

#### Direct Download (Minecraft 26.3 • Fabric Server + Client)
- **Download Mod JAR**: https://github.com/landrcy/finlandia-minigames/raw/89828c77/releases/finlandia-minigames-5.0.7-mc26.3-fabric.jar

#### What's New in `v5.0.7`
- **3 New Bed Wars `★ Special` Shop Items** (also featured in **Quick Buy**, keeping the classic `Utility` tab pure Hypixel):
  - **Mace** — **`1 Emerald`** for a **1-Durability Mace** (`MAX_DAMAGE = 1`, breaks cleanly after 1 devastating aerial smash hit).
  - **Trident (Loyalty I)** — **`3 Emeralds`** for an unbreakable **Loyalty I Trident** that flies right back to your hand after throwing.
  - **Lightning Arrow** — **`3` Spectral Arrows for `1 Emerald`**, named **`Lightning Arrow`**; calls down a fire-safe, shop-villager-safe **Lightning Bolt** wherever it lands (block or entity hit), dealing lightning damage with full Bed Wars team protection & combat credit.
- **Bonus Arbalist Polish**: Patched the final passenger `area_effect_cloud` inside `cube_minecart_mineshaft.nbt` with `Radius:0.0f` so every random dungeon layout has 0 rogue potion clouds.

#### Live Headless MC 26.3 Verification
- `checked=8834, failed=0` across all real minigame maps, `0` datapack/parsing errors, `failedChecks=0` across the full simulated-player audit (Grand Sky Hub, all 7 minigames, Mace/Trident/live Lightning Arrow strike, Survival Overworld, and Hub return).

---

### `v5.0.6` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.6-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/cde188b3/releases/finlandia-minigames-5.0.6-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.6

#### Direct Download (32 MB, Universal Server + Client Fabric 26.3)
**Download JAR directly:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.0.6-mc26.3-fabric.jar

---

#### What's New in `v5.0.6`
- **New Bed Wars `★ Special` Shop Tab (Slot 8)**:
  - Dedicated category holding all Finlandia custom non-Hypixel items (while keeping `Utility` pure Hypixel):
    - **Wind Charge**: `16` Wind Charges for **`6 Gold`**
    - **Lunge Spear**: **`5 Gold`** for a **Wooden Spear** with **Lunge III**, **Sharpness III**, **Max Durability `3`** (exactly 3 lunges before breaking), and **zero hunger/saturation drain** (powered by `BedWarsNoHungerMixin` canceling Lunge III's food exhaustion in Bed Wars!).
  - Verified with full JUnit suite (15/15) + live headless MC 26.3 simulated-player audit (`lungeSpear(dur=3,lunge=3,sharp=3)=true, zeroHunger=true, failedChecks=0`).

---

### `v5.0.5` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.5-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5494be82/releases/finlandia-minigames-5.0.5-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.5

#### Direct Download (32 MB, Universal Server + Client Fabric 26.3)
**Download JAR directly:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.0.5-mc26.3-fabric.jar

---

#### What's New in `v5.0.5`
- **Faster *Pillars of Fortune* Random Item Drops (`10–15` Seconds)**:
  - Changed the drop cycle from a fixed 30 seconds to a randomized **10–15 seconds** per wave (`200–300` ticks), with the top BossBar smoothly scaling to each wave's exact countdown.
  - Verified with full JUnit test suite (15/15) + live headless MC 26.3 simulated-player audit (`0` failures across all 7 games + Hub + Survival).

---

### `v5.0.4` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.4-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/3f54a9dd/releases/finlandia-minigames-5.0.4-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.4

#### Direct Download (32 MB, Universal Server + Client Fabric 26.3)
**Download JAR directly:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.0.4-mc26.3-fabric.jar

---

#### What's Fixed in `v5.0.4`
- **Fixed *Dungeon of the Arbalist* Zombies & Mobs Dropping Boots, Rotten Flesh, Carrots & Stray XP**:
  - Added `ArbalistNoVanillaMobLootMixin` suppressing vanilla `LivingEntity.dropAllDeathLoot` (vanilla entity loot tables, equipped armor/boots/heads/weapons, and stray XP orbs) strictly inside `finlandia:arbalist`, while keeping Survival Overworld mob loot 100% untouched.
  - Zeroed `DeathLootTable:"minecraft:empty"` and all `drop_chances` in `game:enemy/initialize.mcfunction` and fixed the skeleton-horse miniboss `saddle` drop chance (`2.0f` → `0.0f`).
  - Verified live on MC 26.3: killing 10 booted zombies inside `finlandia:arbalist` produced `vanillaDrops=0, xpOrbsDelta=0`, while custom `game:enemy_drops/*` treasure nuggets/emeralds still dropped and converted cleanly into `treasure` score.

---

### `v5.0.3` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.3-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/06232438/releases/finlandia-minigames-5.0.3-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.3

#### Direct Download (32 MB, Universal Server + Client Fabric 26.3)
**Download JAR directly:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.0.3-mc26.3-fabric.jar

---

#### What's New in `v5.0.3`
- **Brand-New Custom *Pillars of Fortune* (Native Java in `finlandia:pillars_of_fortune`)**:
  - **8 Tall Bedrock Pillars (`Y=55..95`)**: Up to **8 players**, **1 player per pillar** arranged around a spacious radius-14 void octagon with an elevated glass Sky Viewing Lobby (`Y=145`) and 3-second color-matched start cages.
  - **Top BossBar + Random Item Every 30 Seconds**: Live `ServerBossEvent` countdown bar at the top of the screen drops a random item every **30 seconds** (+ 1 starter item immediately on GO!) from **all 1,657+ obtainable items in Minecraft 26.3** (auto-enriching potions, enchanted books & boost fireworks).
  - **3× More Likely Fireballs & Bridge Eggs**: Custom throwable **`★ Fireball`** and **`★ Bridge Egg`** (builds a 2-wide team-colored wool bridge in mid-air behind the egg!) are included in the full-game random pool at **3×** normal item weight.
  - **Last One Standing + Solo Mode**: Multiplayer eliminates fallen players into Adventure Ghost Mode until 1 winner remains; solo players can ready up (`★ Ready Up` or `/ready`) and play Solo continuously!
- **Overhauled Fireball Physics (*Pillars of Fortune* & *Bed Wars*)**:
  - **Strong Synced Knockback**: Applies knockback *after* `hurtServer` via `syncVelocity = true` + `ClientboundSetEntityMotionPacket` so vanilla hit-knockback never halves fireball knockback or fireball-jumping.
  - **Selective Soft-Block Destruction**: Breaks ONLY soft blocks (wool, wood planks/logs, dirt, sand, leaves, ladders, cobwebs, etc., blast resistance ≤ 3.0) — spares Bedrock, Obsidian, End Stone, Stone/Cobblestone, Terracotta, Blast-Proof Glass (in Bed Wars), Beds, and map terrain.
  - **Universal Blast Damage**: Deals explosion damage + knockback to **everyone** in the blast radius (self, enemies, teammates, and mobs).
- **Bed Wars Shop Addition**: Added **Wind Charge (`16` for `6 Gold`)** to both **Quick Buy** and **Utility** tabs!
- **Full Live Simulated-Player Verification**: Passed 15/15 JUnit tests + live headless MC 26.3 audit (**8,834 command blocks checked, 0 failures, 0 datapack errors, 0 packet encode errors**).

---

### `v5.0.2` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.2-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/c635943f/releases/finlandia-minigames-5.0.2-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.2

#### Direct Download (32 MB, Universal Server + Client Fabric 26.3)
**Download JAR directly:** https://raw.githubusercontent.com/landrcy/finlandia-minigames/main/releases/finlandia-minigames-5.0.2-mc26.3-fabric.jar

---

#### What's Fixed in `v5.0.2`
- **Fixed `"Stuck on Loading terrain..."` Across All Minigames & Hub Returns**:
  - Replaced synchronous `server.execute(...)` calls inside `ServerPlayConnectionEvents.JOIN`, GUI clicks, NPC interactions, and real-map joins with a true next-tick `TickTask` scheduler (`FinlandiaMod.scheduleNextTick`) so joining players are never cross-dimension-teleported mid-`PlayerList.placeNewPlayer` (eliminating `Force-added player with duplicate UUID` / `removed=DISCARDED` / `chunksSent=0` terrain hangs).
  - Eliminated double cross-dimension teleports when switching games or returning to the Hub/Survival so every transition emits exactly 1 `ClientboundRespawnPacket`.
  - Pre-force-loaded & pre-warmed 3×3 spawn chunks (`ChunkStatus.FULL`) for the Sky Hub and every minigame dimension (including Arbalist, Makers Wars II, and Island Fall's sky lobby).
- **Grand Sky Hub Movement Buffs**: Automatically grants ambient, particle-free **Speed II** + **Jump Boost II** while in the main Sky Hub, and cleanly clears them when entering any minigame or `/survival`.
- **Fixed *Dungeon of the Arbalist* Treasure Pickup & Loot Menus**:
  - Converted all 223 JSON-object `minecraft:custom_data` components across 186 loot tables into exact-typed SNBT (`"{treasure:1}"`, `"{clickable:1}"`, `"{invalid_click:1}"`, etc.) so MC 26.3 no longer deserializes integers as `ByteTag(1b)`. Dropped treasure immediately converts into `treasure` score and vanishes from inventory.
  - Fixed `convert_treasure.mcfunction` (`` typo), initialized `loot_multiplier = 100` in tutorial entry, and prevented Pillars of Fortune's global `difficulty peaceful` from wiping Arbalist mobs.
- **Fixed *Elytra Race* Fireworks**: Scoped the map's firework-cleanup command block away from active racers, ensured boost rockets carry `flight_duration:1b`, and equipped racers with an unbreakable Elytra.
- **Full Simulated-Player Live Server Verification**: Passed headless MC 26.3 verification with a live `ServerPlayer` across the Sky Hub, all 7 minigames, Survival Overworld, and Hub return (**8,834 command blocks checked, 0 failures, 0 datapack errors, 0 packet encode errors**).

---

### `v5.0.1` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.1-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5d871318/releases/finlandia-minigames-5.0.1-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.1

#### Direct 1-Click Mod Download (32 MB)

**[Download `finlandia-minigames-5.0.1-mc26.3-fabric.jar`](https://github.com/landrcy/finlandia-minigames/raw/5d871318/releases/finlandia-minigames-5.0.1-mc26.3-fabric.jar)**

Drop into your Minecraft **26.3** Fabric `mods/` folder (replacing `5.0.0`). Existing worlds automatically upgrade the Hub on load!

---

#### What's Fixed in v5.0.1
- **Underground Flush Hub Beacon**: Buried the 3×3 emerald pyramid (`y-3`) and beacon (`y-2`) completely underground below a sleek flush light-blue glass floor tile (`y`) ringed by sea lanterns — `y+1` is completely open air with zero protruding glass block!
- **Full-Sky Floating Leaves & Animals Eliminated**: Added fast O(sections) full-sky cylinder clearing (`Y+1..Y+160`, `r <= 111`, plus `Y-18..Y+160` on legacy upgrades & Overworld fallback saves) and periodic stray mob sweeping so floating tree canopies, stray dirt peaks, and sky animals (sheep/mobs) are completely wiped and kept away.
- **Hub Polish**: Made decorative Hub tree leaves persistent (`PERSISTENT=true`) so they never decay, and swapped Spleef snowman heads to uncarved pumpkins so they stay static statues instead of spawning wandering Snow Golems.

---

### `v5.0.0` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-5.0.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/64ba3e05/releases/finlandia-minigames-5.0.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v5.0.0

#### Direct 1-Click Mod Download (32 MB)

**[Download `finlandia-minigames-5.0.0-mc26.3-fabric.jar`](https://github.com/landrcy/finlandia-minigames/raw/64ba3e05/releases/finlandia-minigames-5.0.0-mc26.3-fabric.jar)**

Drop into your Minecraft **26.3** Fabric `mods/` folder (requires Fabric Loader `0.20.1+` and Fabric API `0.169.0+26.3`). Works on both singleplayer/LAN and dedicated servers!

---

#### What's New in v5.0.0

- **Deep *Dungeon of the Arbalist* Overhaul & Live 26.3 Fix**:
  - **Fixed stuck-in-generation & non-interactable mechanics**: Eliminated `gamerule command_blocks_work false` sabotage from *Pillars of Fortune*'s init script and re-asserted `COMMAND_BLOCKS_WORK=true` after all map initializers — restoring all 6,797 Arbalist command blocks (verified live: full 5×5 generation produces 25 rooms, 16 outer spawns, 40 doorways, and 728 `zombie_spawnpoint` markers!).
  - **Eliminated rogue lingering potion clouds**: Patched 300 marker `area_effect_cloud` summon commands, 24 passenger clouds, 29 region CBs, 27 structure CBs, 122 saved entity clouds, and 14 structure NBT entities with `Radius:0.0f, WaitTime:-2147483648` and cleaned legacy `custom_particle` tags (**0 rogue clouds in lobby & dungeon**).
  - **Fixed all lobby interactables**: Added `allow_op_features:1b, is_waxed:1b` to baked & dynamic option signs, fixed the ready-up `knowledge_book` (`minecraft:recipes=[minecraft:stick]`), fixed `lobby:pregame/not_enough_players` typo, fixed `#minecraft:is_projectile` advancement tags, kept RNG chest chunk `(0,0)` permanently force-loaded, and bumped `base_generation_marker` timeout from `82` → `240` ticks for Large 9×9 dungeons.
- **3 Real Authentic Hypixel 4-Team Bed Wars Maps** (replacing plain scaled-up boxes!):
  - **Dreamgrove** (*Small*, 37,103 blocks)
  - **Eastwood** (*Medium* default, 79,912 blocks)
  - **Aquarium** (*Large*, 30,482 blocks)
  - All upgraded cleanly to MC 26.3 (`5023`) with verified beds (4/4), spawns (4/4), shop/upgrade NPCs, Diamond (4) & Emerald (4) generators, and skylight-transparent `NothingBlock` boundaries.
- **Monumental 8-Island Grand Floating-Islands Sky Hub**:
  - Central Plaza expanded to `r=26` (53×53) with 8 huge themed floating game islands (`r=17`, 35×35 — **4.5× larger area**) at `d=74` connected by wide arched bridges. Auto-upgrades existing v4 hubs seamlessly.
- **Streamlined 7-Game Lineup & Clean Achievements**:
  - Removed *Lucky Block Pillars*, *Murder Mystery*, *Mob Hide & Seek*, and *Prop Hunt* — shrinking the JAR from **93 MB → 32 MB**!
  - Stripped cosmetic display toasts/tabs from all 124 minigame achievements while preserving internal gameplay trigger advancements.
- **Verified Zero-Error Live Server Boot**: `8,834 / 8,834` command blocks passed Brigadier, `0` datapack/parsing errors, `0` serialization warnings (also fixed *Elytra Race* lobby trash hopper spam).

---

### `v4.0.0` (2026-12-07)
- **Direct JAR**: [finlandia-minigames-4.0.0-mc26.3-fabric.jar](https://github.com/landrcy/finlandia-minigames/raw/5b26b2ff/releases/finlandia-minigames-4.0.0-mc26.3-fabric.jar)
- **GitHub Release**: https://github.com/landrcy/finlandia-minigames/releases/tag/v4.0.0

#### • finlandia • Minigames v4.0.0 (Minecraft 26.3 Fabric)

#### Direct 1-Click Download
- **[Download `finlandia-minigames-4.0.0-mc26.3-fabric.jar` (92.4 MB)](https://github.com/landrcy/finlandia-minigames/raw/5b26b2ff/releases/finlandia-minigames-4.0.0-mc26.3-fabric.jar)**

#### Highlights
- **Grand Floating-Islands Sky Hub (Auto-Spawn on Join)**: Central beacon plaza + **12 connected themed floating islands** (**11 Minigames + Survival Overworld portal island**) with arched sky-bridges, walk-in shimmering portals, interactive Island Villager NPCs, and the 54-slot `★ Game Selector` Nether Star (`/menu`, `/hub`, `/survival`).
- **7 Authentic Community Maps Ported & Live-Verified on MC 26.3**:
  1. **Pillars of Fortune** (*JK's Pillars of Fortune v1.4.1*, native MC 26.3)
  2. **Lucky Block Pillars** (*Lucky Block Challenge: Lucky Pillars* + native Fabric 26.3 `finlandia:lucky_block` with 36 classic outcomes)
  3. **Ultimate Spleef** (*Ultimate Spleef v1.5.1*, native MC 26.3 Realms-accepted)
  4. **Elytra Race** (*►Elytra Racing!◄ v1.5*, 3-lap ring course)
  5. **Mob Hide & Seek** (*Hide And Seek Ultimate [26.1.2]*, Mob/Block/Ghost modes + 5 Seeker abilities)
  6. **Prop Hunt** (*Prop Hunt v2*, 6 maps + custom models)
  7. **Murder Mystery** (*Backstabbed! v1.3.4*, 281 upgraded structures + remapped map artworks)
- **Existing 4 Games Included**: Void Bed Wars (Small/Medium/Large, 2/3 Ready-Up, `Nothing Block` border), Makers Wars II (`v2.4.0`), Dungeon of the Arbalist (`v1.1.4`), and Island Fall (Realms). *(Beaconators removed.)*

#### Pre-Release Live Server Verification (MC 26.3 Fabric)
- **0 datapack / advancement / predicate / function errors** (`2,227` advancements loaded).
- **9,652 / 9,652 command blocks** passed Brigadier validation across all 10 imported maps.
- **20 / 20** native `finlandia:lucky_block` center tower verified, **12 / 12** Grand Sky Hub floating island portals verified, **418** custom map artworks installed.

#### Installation (Server + Client)
1. Install **Fabric Loader `0.20.1+`** + **Fabric API `0.169.0+26.3`** for **Minecraft 26.3** (Java 25).
2. Download `finlandia-minigames-4.0.0-mc26.3-fabric.jar` using the direct link above and drop it into `mods/` on both client and server.
3. Start a **fresh world** so Minecraft registers all 11 custom minigame dimensions cleanly.

---

### `v3.0.2` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-3.0.2-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/658b0d29/mods/finlandia-minigames-3.0.2-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/658b0d29

**Summary**: Fix Bed Wars darkness, Island Fall maps, Makers Wars multi-round & respawn, Arbalist raycasts/forceload/NBT, and lobby exit star

#### • finlandia • Minigames Mod (`v3.0.2`)

A universal **Server + Client Fabric 26.3** minigame hub mod featuring a **Right-Side HUD Panel**, a **Pure Void Sky Hub + Bed Wars** (`finlandia:void_arena` with **Small / Medium / Large** maps, **2/3 Ready-Up Start**, custom proximity-visible **`Nothing Block`** border & Adventure Ghost Mode), a **Nether Star Game Selector**, and **4 authentic, full community-created Minecraft Realms / Planet Minecraft minigame maps** upgraded & ported to **Minecraft 26.3** inside their own dedicated isolated custom dimensions!

#### Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak (`3.0.1` → **`3.0.2`**).
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul.

#### What's New in `v3.0.2` (Major Bug-Fix Pass Across All 5 Games)
- **Bed Wars Pitch-Black Darkness Fixed**: [`NothingBlock`](src/main/java/io/github/landrcy/finlandia/block/NothingBlock.java) now propagates 100% of skylight (`propagatesSkylightDown = true`, `getShadeBrightness = 1.0f`, empty visual shape) so the Nothing Block roof never shadows the Bed Wars arena.
- **Island Fall (& Beaconators) Map Artworks Fixed**: Bundled & remapped all Island Fall (`+1000`) and Beaconators (`+2000`) custom `minecraft:map_id` artworks so lobby wall maps display cleanly with zero ID collision against Arbalist (`0..56`).
- **Makers Wars II Multi-Round & Respawn Fixes**:
  - Replaced bounding-box `@e[x=...,dx=...]` scoping with `distance=0..` across all 4 imported maps so `sort=nearest` sorts from exact execution coordinates (fixing duplicated/stacked `"Right click me"` statues after Round 1!) and `tp @e 0 -1000 0; kill @e` cleanly removes old entities.
  - Set per-dimension forced `RespawnConfig` + `ServerPlayerEvents.AFTER_RESPAWN` safeguard (saving/restoring personal respawn beds in `PlayerSnapshot`) so dying inside Makers Wars II or any imported map NEVER sends you back to the Overworld!
- **Dungeon of the Arbalist Fixes**:
  - Fixed `sort=nearest` across all 995 functions (unbreaking raycast doors, shop items, boss buttons, and enemy spawning!).

*(Full archived README available at commit `658b0d29`.)*

---

### `v3.0.1` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-3.0.1-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/4f328680/mods/finlandia-minigames-3.0.1-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/4f328680

**Summary**: 2/3 rounded-up Bed Wars Ready-Up + bigger Small/Medium/Large maps

#### • finlandia • Minigames Mod (`v3.0.1`)

A universal **Server + Client Fabric 26.3** minigame hub mod featuring a **Right-Side HUD Panel**, a **Pure Void Sky Hub + Bed Wars** (`finlandia:void_arena` with **Small / Medium / Large** maps, **2/3 Ready-Up Start**, custom proximity-visible **`Nothing Block`** border & Adventure Ghost Mode), a **Nether Star Game Selector**, and **4 authentic, full community-created Minecraft Realms / Planet Minecraft minigame maps** upgraded & ported to **Minecraft 26.3** inside their own dedicated isolated custom dimensions!

#### Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak (`3.0.0` → **`3.0.1`**).
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul.

#### What's New in `v3.0.1` (Bed Wars Ready-Up + Bigger Small / Medium / Large Maps)
- **2/3 Rounded-Up Ready-Up System**: Matches no longer auto-start before everyone is set. Right-click your lobby **`★ Ready Up`** star (or type `/ready` / `/bw ready`) to toggle ready (glows bright green **`✔ READY! ★`**). The countdown starts automatically once at least **⌈2/3 × players⌉** are ready (e.g. 1/1, 2/2, 2/3, 3/4, 4/5, 4/6, 6/8, 11/16) and pauses cleanly if someone unreadies or new unready players join.
- **Bigger Bed Wars Arenas & Larger Islands (Small / Medium / Large)**:
  - **Small** (`153×153`): Fast rush battles — `17×19` team islands, `27×27` Mid (2 Emerald gens), `13×13` Diamond islands (~32-block bridge gap).
  - **Medium** (`197×197`, default): Spacious classic — `21×23` team islands, `35×35` Mid (4 Emerald gens), `15×15` Diamond islands (~44-block bridge gap).
  - **Large** (`249×249`): Massive tournament arena — `25×27` team islands, `45×45` Mid (4 Emerald gens + outer PvP cover walls), `19×19` Diamond islands (~59-block bridge gap).
- **In-Lobby Map Size GUI & Commands**: Right-click the **`Map Size`** item in slot 1 of the Bed Wars waiting lobby (or run `/bw size <small|medium|large>`) to rebuild the arena live to Small, Medium, or Large, complete with its scaled hollow **`Nothing Block`** border shell.


*(Full archived README available at commit `4f328680`.)*

---

### `v3.0.0` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-3.0.0-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/b62a19bb/mods/finlandia-minigames-3.0.0-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/b62a19bb

**Summary**: 4 authentic imported MC 26.3 Realms/Community maps + Void Bed Wars

#### • finlandia • Minigames Mod (`v3.0.0`)

A universal **Server + Client Fabric 26.3** minigame hub mod featuring a **Right-Side HUD Panel**, a **Pure Void Sky Hub + Bed Wars** (`finlandia:void_arena` with custom proximity-visible **`Nothing Block`** border & Adventure Ghost Mode), a **Nether Star Game Selector**, and **4 authentic, full community-created Minecraft Realms / Planet Minecraft minigame maps** upgraded & ported to **Minecraft 26.3** inside their own dedicated isolated custom dimensions!

#### Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak.
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul (`2.0.1` → **`3.0.0`** for importing the real, full original minigame maps, pre-upgraded via Mojang's official Minecraft 26.3 upgrader & bundled into one self-contained `.jar`).

#### What's New in `v3.0.0` (Real Imported Official Minigame Maps)
Removed all placeholder Java recreations and bundled **4 REAL, FULL official minigame maps** — downloaded directly from their original creators, upgraded to **Minecraft 26.3 (`DataVersion 5023`)** via Mojang's DataFixerUpper, ported & dimension-isolated so all 4 run side-by-side cleanly with **Bed Wars** and the **Sky Hub**:

1. **Makers Wars II** (`finlandia:makers_wars` — *Official MineMakers Team `v2.4.0`*)
   - Native MC 26.3 world, 168 datapack functions, 16 custom advancements, 9 arenas (Canyon, Desert, End, Inferno, Outpost, Plains, Ruins, Village, Winter), full Market phase, 8 teams, and custom Hazards — dimension-scoped so it never interferes with Hub or Bed Wars.
2. **Dungeon of the Arbalist** (`finlandia:arbalist` — *Official Command Realm `v1.1.4`*)
   - Complete roguelite crossbow dungeon ported from `1.20.1` → `26.3`: all 231 procedural dungeon room structures, 995 datapack functions, 241 loot tables, 134 custom advancements, 57 custom map artworks, 249 scoreboard objectives, 92 teams, and 4 command storages.
3. **Island Fall** (`finlandia:island_fall` — *Official Minermen Team Realms Map*)

*(Full archived README available at commit `b62a19bb`.)*

---

### `v2.0.1` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-2.0.1-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/a8a8ef0a/mods/finlandia-minigames-2.0.1-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/a8a8ef0a

**Summary**: Bed Wars bug run, Ghost Mode, Nothing Block border, no crafting/advancements

#### • finlandia • Minigames Mod (`v2.0.1`)

A universal **Server + Client Fabric 26.3** minigame hub mod featuring a **Right-Side HUD Panel**, a **Pure Void Arena Dimension** (`finlandia:void_arena`), a **Nether Star Game Selector**, **Lobby Start Star scenes**, the custom proximity-visible **`Nothing Block`** border, and **7 complete playable minigames** (Hypixel Bed Wars + 6 classic Minecraft Realms favorites rebuilt natively for Minecraft 26.3).

#### Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak (`2.0.0` → `2.0.1` for the Bed Wars bug run, Ghost Mode, Nothing Block border, no crafting, and no advancements).
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul (`1.0.0` → `2.0.0` for the Void Dimension, Hub Star Selector, Right-Side HUD & Realms Arcade Pack).

#### What's New in `v2.0.1` (Bed Wars Bug Run & Nothing Block Border)
1. **New Custom Block — `Nothing Block` (`finlandia:nothing_block`)**:
   - **Tinted red and transparent**, **invisible beyond 5 blocks**, and smoothly **fades into view when within 5 blocks** on the client.
   - **Cannot place blocks or liquids on it** and **touching any face kills you instantly** (with Bed Wars kill credit, 5s Ghost respawn, or `FINAL KILL!`; ghosts/lobby/creative safely immune).
   - **Strict 3-Step Bed Wars Map Build Order**:
     1. Removes **all blocks inside** the Nothing Block boundary first.
     2. Places the complete 6-sided hollow **Nothing Block** border shell surrounding the arena.
     3. Builds the Bed Wars islands, Mid, Diamond generators, Beds, and Waiting Lobby inside.
2. **Bed Wars Fire Charge Bug Fix**:
   - Right-clicking any block (or air) with a Fire Charge launches a Bed Wars Fireball cleanly and **never creates fire on blocks**, with anti-double-fire cooldown, self-clip grace when sprinting, and zero teammate knockback griefing.
3. **Bed Wars Adventure Ghost Mode**:

*(Full archived README available at commit `a8a8ef0a`.)*

---

### `v2.0.0` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-2.0.0-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/bae549d8/mods/finlandia-minigames-2.0.0-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/bae549d8

**Summary**: Right-side HUD, Void Dimension, Star Selector & 6 Realms Minigames

#### • finlandia • Minigames Mod (`v2.0.0`)

A universal **Server + Client Fabric 26.3** minigame hub mod featuring a **Right-Side HUD Panel**, a **Pure Void Arena Dimension** (`finlandia:void_arena`), a **Nether Star Game Selector**, **Lobby Start Star scenes**, and **7 complete playable minigames** (Hypixel Bed Wars + 6 classic Minecraft Realms favorites rebuilt natively for Minecraft 26.3).

#### Versioning Policy (`X.Y.Z`)
- **Patch (`+0.0.1`)**: Any update, fix, or tweak.
- **Minor (`+0.1.0`, reset patch to `0`)**: Adding a new minigame.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Brand-new major overhaul (`1.0.0` → `2.0.0` for the Void Dimension, Hub Star Selector, Right-Side HUD & Realms Arcade Pack).

#### What's New in `v2.0.0`
1. **Right-Side HUD Panel**:
   - Anchored cleanly on the **right side** of the screen showing **`• finlandia •`**, green **`players online: <count>`**, **`version: 2.0.0`**, and live stats for whichever minigame you're playing!
2. **Pure Void Dimension (`finlandia:void_arena`)**:
   - Official Minecraft 26.3 empty flat void dimension — Bed Wars and all Realms arenas float over **true endless void sky** with zero normal terrain beneath!
3. **Finlandia Sky Hub + Nether Star Game Selector + Lobby Start Star**:
   - Join or run `/hub` (`/lobby`) to warp to the floating sky hub and receive your **`★ Game Selector`** Nether Star.
   - Right-click the Star to open the **54-slot Game Selector GUI** and warp straight into any minigame's waiting scene.
   - In every waiting lobby, right-click the **`★ Start <Game>`** Star to launch the match (solo or with friends!) — plus a Team/Kit Config item and Return-to-Hub bed.
4. **7 Playable Minigames (Rebuilt Natively for MC 26.3 — Zero Broken Legacy Command Blocks!)**:
   - **Bed Wars** (`bedwars`): Pure-void geometric stone islands, Base Forges + spinning Diamond/Emerald holograms, 2 custom tabbed Villager GUIs (Item Shop + Diamond Team Upgrades/Traps), spawn/villager/generator build protection, Fireballs, auto-TNT, Ender Dragon bed-break roar, and 5s respawn.

*(Full archived README available at commit `bae549d8`.)*

---

### `v1.0.0` (2026-12-07) *(Archived in `landrcy/minecraft-mods`)*
- **Direct JAR**: [finlandia-minigames-1.0.0-mc26.3-fabric.jar](https://github.com/landrcy/minecraft-mods/raw/685d7997/mods/finlandia-minigames-1.0.0-mc26.3-fabric.jar)
- **Commit**: https://github.com/landrcy/minecraft-mods/commit/685d7997

**Summary**: Original Finlandia Minigames release — Fabric 26.3 server+client HUD + Bed Wars!

#### • finlandia • Minigames Mod (`v1.0.0`)

A universal **Server + Client Fabric 26.3** minigames mod for the **Finlandia** Minecraft server.

#### Versioning Policy (`X.Y.Z` — starting at `1.0.0`)
- **Patch (`+0.0.1`)**: Bump on **any** update, tweak, or fix.
- **Minor (`+0.1.0`, reset patch to `0`)**: Bump whenever **adding a new minigame**.
- **Major (`+1.0.0`, reset minor & patch to `0`)**: Bump for a **brand-new major overhaul**.

#### Features (`v1.0.0`)
#### 1. Custom Left-Side HUD Panel (Client + Server Synced)
- Displays on the **left side** of the screen:
  - **`• finlandia •`** header with dots on both sides
  - **`players online: <count>`** in bright green (live server sync)
  - **`version: 1.0.0`** synced from the server mod version
- Automatically expands during BedWars matches to show the match clock, next generator/bed event countdown, all 4 team bed/alive indicators (`✔` / alive count / `✗` + `YOU`), personal kills/final kills/beds broken, and respawn timer.

#### 2. Bare-Bones Hypixel BedWars (`/bw`)
- **Procedural Geometric Stone Arena** (`/bw create <name>`): builds 4 symmetrical stone-variant team islands (Red, Blue, Green, Yellow), 4 diagonal Diamond islands, a central stone Mid island with 2 Emerald generators, and an overhead glass waiting lobby box.
- **Resource Generators**:
  - Team base Iron & Gold Forge pits (+ Emeralds at Forge Tier III+)
  - Floating spinning Diamond & Emerald block displays with live 3-line countdown holograms (`Tier I` / `Diamond` / `Spawns in Ns`) and timed Tier II / III match upgrades.
- **Two Custom Villager Shop GUIs per Base** (intercepts right-click so vanilla villager trading never opens):
  - **`ITEM SHOP`** (Iron / Gold / Emeralds) — 8 category tabs (`Quick Buy`, `Blocks`, `Melee`, `Armor`, `Tools`, `Ranged`, `Potions`, `Utility`), hover pricing & live affordability feedback, click-to-buy, permanent armor/shears, upgradeable tools, Fireballs, and auto-igniting TNT.
  - **`TEAM UPGRADES`** (Diamonds) — tabbed **Player Upgrades** (`Sharpened Swords`, `Reinforced Armor I-IV`, `Maniac Miner I-II`) and **Base & Traps** (`Iron Forge I-IV`, `Heal Pool`, and 4 base traps with a 3-slot queue).

*(Full archived README available at commit `685d7997`.)*

---
