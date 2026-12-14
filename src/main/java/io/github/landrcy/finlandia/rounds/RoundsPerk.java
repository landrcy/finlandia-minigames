package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.network.RoundsCardOfferPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Roguelike Upgrade Cards for <b>ROUNDS</b>.
 * <p>
 * <b>No levels or rarities:</b> every active (non-vaulted) upgrade has the exact same
 * uniform probability of appearing in a draft!
 * <p>
 * All 26 legacy upgrades are currently <b>vaulted</b> while the new balanced pool is curated.
 */
public enum RoundsPerk {

    // === ACTIVE UPGRADES (Equal Chance — No Levels, No Rarities!) ===
    PERKS_PACK(
            "perks_pack", "Perks!", false, Items.GOLDEN_APPLE,
            "Clutch healing & wind mobility",
            List.of("+1 Golden Apple every point", "+8 Wind Charges every point"),
            List.of()
    ),
    OLD_FAITHFUL(
            "old_faithful", "Old Faithful", false, Items.CROSSBOW,
            "Crossbow ↔ Iron Axe infinite cycle",
            List.of("Start with a 1-Dur Pre-loaded Crossbow", "Breaks → 1-Dur Iron Axe → breaks → Pre-loaded Crossbow!"),
            List.of()
    ),
    SHARPENED_SWORDS(
            "sharpened_swords", "Sharpened Swords", false, Items.IRON_SWORD,
            "Keener edge in every duel",
            List.of("Gives your Sword Sharpness +1"),
            List.of()
    ),
    BEDWARS(
            "bedwars", "Bedwars", false, Items.WOOL.red(),
            "Bridge, blast & outplay",
            List.of("+32 Wool every point", "+1 Throwable Fireball every point"),
            List.of("No Helmet or Chestplate (Iron Boots & Leggings only)")
    ),
    DASH(
            "dash", "Dash", false, Items.NETHERITE_SPEAR,
            "Explosive forward lunge",
            List.of("3-Use Lunge III Netherite Spear", "Uses ZERO hunger • +1 dur on kill in FFA"),
            List.of()
    ),
    RANDOMIZER(
            "randomizer", "Randomizer", false, Items.BREWING_STAND,
            "Chaotic 5s buff & debuff wheel",
            List.of("Random Good effect (Lv I–II) every 5s", "Rotates every 5 seconds"),
            List.of("Random Bad effect (Lv I–II) every 5s")
    ),
    PHOENIX(
            "phoenix", "Phoenix", false, Items.BLAZE_POWDER,
            "Rise from the ashes in flame",
            List.of("Death triggers particle convergence explosion", "Revives you back into the fight"),
            List.of("Revived with 50% less Max HP", "Countered by Water, Void, Storm & Soul Breaker")
    ),
    HARD_TO_KILL_DWARF(
            "hard_to_kill_dwarf", "Hard to Kill Dwarf", false, Items.IRON_BOOTS,
            "Tiny elusive hitbox",
            List.of("20% smaller body & hitbox"),
            List.of("-25% Max HP", "-25% Damage dealt")
    ),
    SHARP_SHOOTER(
            "sharp_shooter", "Sharp Shooter", false, Items.BOW,
            "Classic ranged duel opener",
            List.of("Spawn with an unbreakable Bow", "+2 Arrows every point"),
            List.of()
    ),
    PROTECTOR(
            "protector", "Protector", false, Items.SHIELD,
            "Clutch three-hit guard",
            List.of("Start with a 3-durability Shield", "Blocks 3 hits before breaking"),
            List.of()
    ),
    THE_MACE(
            "the_mace", "THE MACE", false, Items.MACE,
            "Sky-high smash & launch",
            List.of("2-durability Wind Burst I Mace & +1 Wind Charge", "+1 Reach & +1 Overall Damage while midair"),
            List.of()
    ),
    SPIDER(
            "spider", "Spider", false, Items.COBWEB,
            "Scale walls & weave traps",
            List.of("Climb walls & move freely in webs", "+8 Cobwebs every point"),
            List.of("-25% Max HP", "Enemy gets a Water Bucket")
    ),
    BIRDY(
            "birdy", "Birdy", true, Items.ELYTRA,
            "Rule the skies, fear the floor",
            List.of("Start wearing an Elytra + 5 Fireworks", "+1 Reach & +1 Overall Damage while midair"),
            List.of("Poisoned while standing on the ground", "-25% Max HP")
    ),
    LEVEL_UP(
            "level_up", "Level Up", false, Items.EXPERIENCE_BOTTLE,
            "All-around stat power-up",
            List.of("+4 Hearts (+8 Max HP)", "+1 Extra Damage always & +10% Speed"),
            List.of("+10% bigger hitbox")
    ),
    DEMOLITIONIST(
            "demolitionist", "Demolitionist", false, Items.TNT,
            "Blast through everything",
            List.of("+2 Instant-Ignite TNT (breaks ALL blocks!)", "Blast Protection IV Boots"),
            List.of()
    ),
    CACTUS(
            "cactus", "Cactus", false, Items.CACTUS,
            "Spiky melee punishment",
            List.of("Reflects 30% of melee damage taken"),
            List.of("-20% Max HP", "-10% Move Speed")
    ),
    WITCHS_BREW(
            "witchs_brew", "Witch's Brew", false, Items.SPLASH_POTION,
            "Alchemist's clutch trio",
            List.of("Splash Healing II + Splash Harming I", "Splash Slowness II (4s)"),
            List.of()
    ),
    RAGE_BERSERKER(
            "rage_berserker", "Berserker", false, Items.REDSTONE,
            "Stronger as you bleed",
            List.of("Lower HP = up to +40% Damage", "Lower HP = up to +25% Move Speed"),
            List.of()
    ),
    DOUBLE_JUMP(
            "double_jump", "Double Jump", false, Items.FEATHER,
            "Mid-air burst boost",
            List.of("Tap Jump in mid-air for Double Jump (5s cd)", "+1 Reach & +1 Overall Damage while midair"),
            List.of("-15% Max HP")
    ),
    GHOST(
            "ghost", "Ghost", false, Items.PHANTOM_MEMBRANE,
            "Vanish without a trace",
            List.of("1-Use Phantom Membrane: 4s Invis (hides armor!) + Speed II"),
            List.of("Breaks immediately if you attack")
    ),
    BLINK(
            "blink", "Blink", false, Items.ENDER_PEARL,
            "Painless instant teleports",
            List.of("+2 Ender Pearls with ZERO teleport damage"),
            List.of("-20% Max HP")
    ),
    SWAPPER(
            "swapper", "Swapper", false, Items.ENDER_EYE,
            "Turn the tables instantly",
            List.of("1-Use Swapper Orb: swaps positions on hit!"),
            List.of()
    ),
    THORS_HAMMER(
            "thors_hammer", "Thor's Hammer", false, Items.LIGHTNING_ROD.weathering().unaffected(),
            "Call down the storm",
            List.of("Every 4th melee hit strikes Lightning (+2 ❤ dmg & KB)"),
            List.of()
    ),
    GIANT_SWORD(
            "giant_sword", "Giant Sword", false, Items.IRON_SWORD,
            "Colossal heavy cleaver",
            List.of("Sword looks & swings 2× bigger", "Deals 2× melee damage"),
            List.of("3× longer attack wind-up")
    ),
    BOUNCY(
            "bouncy", "Bouncy", false, Items.SLIME_BALL,
            "Chaotic ricochets everywhere",
            List.of("+16 Pink Bouncy Balls & YOU bounce on landing!", "+1 Reach & +1 Overall Damage while midair"),
            List.of()
    ),
    ICY(
            "icy", "Icy", false, Items.PACKED_ICE,
            "The whole arena turns to ice",
            List.of("Every block is as slippery as ice for YOU", "+12 Ice Blocks every point"),
            List.of()
    ),
    LAST_BREATH(
            "last_breath", "Last Breath", false, Items.TOTEM_OF_UNDYING,
            "Cheat death by a heartbeat",
            List.of("Lethal hit? Survive at ½ ❤ (1 HP) instead", "Recharges every 15 seconds"),
            List.of("Pierced by Void, Storm & Soul Breaker")
    ),
    VAMPIRE_KILLER(
            "vampire_kill", "Vampire", false, Items.GHAST_TEAR,
            "Feast on every kill",
            List.of("Each kill/elimination heals you 2 ❤ (4 HP)", "+3s of Speed II after every kill", "Only offered in 3+ player matches"),
            List.of()
    ),
    SHRINK_RAY(
            "shrink_ray", "Shrink Ray", false, Items.END_ROD,
            "Small, sneaky... and very bouncy",
            List.of("You shrink to HALF size (smaller hitbox too)"),
            List.of("You take 3× knockback", "-50% Max HP")
    ),
    LAVA_WALKER(
            "lava_walker", "Lava Walker", false, Items.LAVA_BUCKET,
            "Walk through fire",
            List.of("Immune to fire & lava damage", "Leaves a short-lived fire trail behind you"),
            List.of()
    ),
    RAGE_QUIT(
            "rage_quit", "Rage Quit", false, Items.GUNPOWDER,
            "If you go down, everyone goes boom",
            List.of("On death/elimination: EXPLODE (TNT power)", "Damages & launches nearby players, breaks no blocks", "Only offered in 3+ player matches"),
            List.of()
    ),
    SNIPER_SHOT(
            "sniper_shot", "Sniper", false, Items.SPYGLASS,
            "One shot. One kill. Don't miss.",
            List.of("Sniper Rifle: only fires at FULL charge", "Full-charge hit kills instantly (+1 arrow on kill in FFA!)"),
            List.of("A full-charge MISS kills YOU instantly")
    ),
    VAMPIRE_BITE(
            "vampire_bite", "Vampire Bite", false, Items.SPIDER_EYE,
            "Every bite drains a little life",
            List.of("Every hit on a player heals you ½ ❤ (1 HP)", "Works for melee and arrows"),
            List.of("-50% Max HP")
    ),
    RANDOMIZE(
            "randomize", "Randomize", false, Items.ENDER_EYE,
            "Roll the dice on a brand new card",
            List.of("Instantly grants a RANDOM card", "Never gives Randomize"),
            List.of()
    ),
    DUPLICATE(
            "duplicate", "Duplicate", false, Items.ECHO_SHARD,
            "Double up on something you already own",
            List.of("Instantly gives a 2nd copy of one of your cards", "Only offered once you own a card"),
            List.of()
    ),
    PYROMANCER(
            "pyromancer", "Pyromancer", false, Items.BLAZE_POWDER,
            "Burn everything — just stay dry",
            List.of("Melee hits ignite enemies for 3s", "+2 Fireballs every point"),
            List.of("You BURN in water!", "You take 2× fire & lava damage", "-1 ❤ Max HP")
    ),
    GUST_KNOCKER(
            "gust_knocker", "Gust Knocker", false, Items.BREEZE_ROD,
            "Send them flying into the void",
            List.of("3-durability Knockback II Stick", "-15% Knockback Taken"),
            List.of()
    ),
    DECOY_CLONE(
            "decoy_clone", "Decoy Clone", false, Items.ARMOR_STAND,
            "Hit the fake, get blown away",
            List.of("+1 Mirror Orb (spawns a 4s sprinting clone)", "1.5s Invis on cast • EXPLODES if enemy hits it!"),
            List.of()
    ),
    GRAVITY_WELL(
            "gravity_well", "Gravity Well", false, Items.DRAGON_BREATH,
            "Pull them straight off the edge",
            List.of("+2 Vortex Charges every point", "Creates a 3s Black Hole sucking enemies inward"),
            List.of()
    ),
    ANT(
            "ant", "Ant", false, Items.MELON_SEEDS,
            "Microscopic pest. Don't get squished!",
            List.of("3× smaller body & hitbox (0.33× scale)", "100% Immune to Fall Damage!"),
            List.of("Capped at 1 ❤ Max HP!")
    ),
    GROW_RAY(
            "grow_ray", "Grow Ray", false, Items.PUFFERFISH,
            "Turn your enemy into a giant target",
            List.of("Every hit makes your enemy grow +10% bigger", "Works for melee & projectiles (stacks!)"),
            List.of()
    ),
    SOUL_BREAKER(
            "soul_breaker", "Soul Breaker", false, Items.WITHER_SKELETON_SKULL,
            "Shatter revives & finish the weak",
            List.of("Killing blows SHATTER Last Breath & EXTINGUISH Phoenix!", "+20% Execute Damage vs enemies under 40% HP"),
            List.of()
    ),
    GIANT(
            "giant", "Giant", false, Items.IRON_BLOCK,
            "Colossal titan with crushing slow swings",
            List.of("2× Bigger size & +2 Block Reach", "2× Damage & 2× Max HP"),
            List.of("5× Attack Cooldown (very slow swings!)")
    ),
    JUGGERNAUT_CHARGE(
            "juggernaut_charge", "Juggernaut Charge", false, Items.GOAT_HORN,
            "Unstoppable freight train slam",
            List.of("Sprint 2s to charge a Ram: slam deals 3 ❤ + massive KB!", "Stacks add +3 ❤ slam damage & extra launch!"),
            List.of("Stopping sprint or sharp turns cancel the charge")
    ),
    PORTAL_GUN(
            "portal_gun", "Portal Gun", false, Items.ECHO_SHARD,
            "Now you're fighting with portals",
            List.of("Right-click shoots Blue & Orange linked portals (36m)", "Players, enemies & projectiles warp with momentum!"),
            List.of("Shift+Right-click clears your portals")
    ),
    MAGNETIZER(
            "magnetizer", "Magnetizer", false, Items.LODESTONE,
            "Control the battlefield's magnetic field",
            List.of("Right-click: YANK enemies & projectiles toward you (8s cd)", "Shift+Right-click: REPEL enemies & projectiles away!"),
            List.of()
    ),
    MIMIC(
            "mimic", "Mimic", false, Items.ZOMBIE_HEAD,
            "Killers keep what they take (Multiplayer FFA)",
            List.of("Killing a player STEALS 1 of their perks!", "Immediately activates stolen stats & gear mid-fight!"),
            List.of("Multiplayer FFA only (3+ players)")
    ),
    RICOCHET(
            "ricochet", "Ricochet", false, Items.SPECTRAL_ARROW,
            "Bank trick-shot arrows off arena walls",
            List.of("Arrows bounce off walls up to 3× (+25% dmg per bounce!)", "Grants Bow + 3 Arrows (or +3 Arrows if you have one)"),
            List.of()
    ),
    GRAPPLE_HOOK(
            "grapple_hook", "Grapple Hook", false, Items.FISHING_ROD,
            "Yank enemies in or zip across the arena",
            List.of("5-use Grappling Hook (recharges +1 on kill in FFA!)", "Hit enemy: YANK them in • Hit block: ZIP to it!"),
            List.of()
    ),
    PARRY_MASTER(
            "parry_master", "Parry Master", false, Items.SHIELD,
            "Perfect timing turns blows right back",
            List.of("Right-click Sword: 0.3s Parry Stance (4s cd)", "Negates 100% dmg, STUNS attacker 1s & reflects 50% dmg!"),
            List.of()
    ),
    KAIOKEN(
            "kaioken", "Kaioken", true, Items.BLAZE_POWDER,
            "Push your power level way past the limit!",
            List.of("Right-click Aura to TOGGLE ON/OFF: 2× All Damage!", "Speed III & +1 Block Reach while burning golden-red!"),
            List.of("Drains 0.5 ❤ per second while toggled ON (stops at ½ ❤)")
    ),
    WEB_SHOOTER(
            "web_shooter", "Web-Shooters", true, Items.STRING,
            "Friendly neighborhood web-slinging chaos",
            List.of("6 Web Shots (recharges +2 on FFA kill!)", "Hit Enemy: 2.5s Web Prison + Disarm • Hit Wall: Swing!"),
            List.of()
    ),
    THE_FORCE(
            "the_force", "The Force", true, Items.END_ROD,
            "Lift your enemies and hurl them into the void",
            List.of("Right-click Force Focus (7s cd): Telekinetically GRAB an enemy!", "Suspends them in front of your aim for 1.5s, then HURLS them!"),
            List.of()
    ),
    TIME_STOP(
            "time_stop", "Time Stop", true, Items.RECOVERY_COMPASS,
            "ZA WARUDO! Freeze the entire arena for 2 seconds!",
            List.of("Right-click Watch (12s cd): Freezes ALL enemies & projectiles!", "All hits you land are STORED and detonate when time resumes!"),
            List.of()
    ),
    BLUE_SHELL(
            "blue_shell", "Blue Shell", true, Items.NAUTILUS_SHELL,
            "Nobody is safe in 1st place!",
            List.of("Launches a homing Spiny Blue Shell at the leading enemy!", "Curves around corners for 4 ❤ + massive sky-high blast!"),
            List.of()
    ),
    BLOODLUST(
            "bloodlust", "Bloodlust", false, Items.NETHER_WART,
            "Stay aggressive, stay alive",
            List.of("Every 3rd hit heals you 1.5 ❤ (3 HP)", "Also grants 2s of Speed I (stacks!)"),
            List.of()
    ),
    SMOKE_BOMB(
            "smoke_bomb", "Smoke Bomb", false, Items.FIREWORK_STAR,
            "Vanish into a blinding fog",
            List.of("+2 Smoke Bombs every point", "4s smoke cloud blinds enemies & gives YOU Speed II!"),
            List.of()
    ),
    SPRING_BOOTS(
            "spring_boots", "Spring Boots", false, Items.RABBIT_FOOT,
            "Bounce sky-high on command",
            List.of("Permanent Jump Boost II & +50% Safe Fall", "Right-click Spring Charm: Super-Leap skyward (4s cd)!"),
            List.of()
    ),
    FIRECRACKER(
            "firecracker", "Firecracker", false, Items.FIREWORK_ROCKET,
            "Explosive party rockets on tap",
            List.of("3-Use Rocket Crossbow shooting explosive splash fireworks!", "Deals 3.5 ❤ AoE blast + knockback (+1 use on FFA kill!)"),
            List.of()
    ),
    HEAVY_HITTER(
            "heavy_hitter", "Heavy Hitter", false, Items.ANVIL,
            "Every swing hits like a truck",
            List.of("+1.5 Flat Bonus Damage always", "+45% Extra Knockback dealt on every melee hit!"),
            List.of("-10% Move Speed")
    ),
    FLASHBANG(
            "flashbang", "Flashbang", false, Items.GLOWSTONE_DUST,
            "Blind them and light them up",
            List.of("+2 Flashbangs every point", "Blinds, slows & glows enemies within 6 blocks for 2.5s!"),
            List.of()
    ),
    SECOND_WIND(
            "second_wind", "Second Wind", false, Items.GLISTERING_MELON_SLICE,
            "Refuse to go down without a fight",
            List.of("Drop below 4 ❤ once per point: auto-heal +4 ❤!", "Bursts 3s of Speed II & Resistance I!"),
            List.of()
    ),
    LEAD_BOOTS(
            "lead_boots", "Lead Boots", false, Items.NETHERITE_BOOTS,
            "Drag flyers straight out of the sky",
            List.of("Every hit weighs enemies down (+75% Gravity & Slowness I for 3s!)", "Works on melee & projectiles — hard-counters flyers!"),
            List.of()
    ),
    HOT_POTATO(
            "hot_potato", "Hot Potato", false, Items.BAKED_POTATO,
            "Tag! Don't be holding it when it blows!",
            List.of("Melee hit tags an enemy with a 6s ticking Hot Potato!", "They must hit someone to pass it back or BOOM (5 ❤)!"),
            List.of()
    ),
    DISARM(
            "disarm", "Disarm", false, Items.SHEARS,
            "Butterfingers! Knock their weapon loose",
            List.of("Every 5th melee hit scrambles enemy's held hotbar slot!", "Also deals +1.5 ❤ (3 HP) bonus strike damage!"),
            List.of()
    ),
    BEEHIVE(
            "beehive", "Beehive", false, Items.BEE_NEST,
            "Release the angry swarm!",
            List.of("+2 Beehive Bombs every point", "Each bomb spawns 3 angry Bees chasing the nearest enemy!"),
            List.of()
    ),
    LANDMINE(
            "landmine", "Landmine", false, Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
            "Watch your step...",
            List.of("+3 Hidden Landmines every point", "Enemies stepping close trigger a 3.5 ❤ launch blast!"),
            List.of()
    ),
    VENOM_BLADE(
            "venom_blade", "Venom Blade", false, Items.FERMENTED_SPIDER_EYE,
            "Tainted steel shuts down healing",
            List.of("Melee hits apply light Poison I (2s)", "Cuts ALL enemy healing by 50% for 4 seconds!"),
            List.of()
    ),
    FORTRESS_WALL(
            "fortress_wall", "Fortress Wall", false, Items.COBBLESTONE_WALL,
            "Instant cover on command",
            List.of("+2 Wall Capsules every point", "Right-click erupts a 5×3 Cobblestone & Glass Barricade!"),
            List.of()
    ),
    CRUMBLE(
            "crumble", "Crumble", false, Items.CRACKED_STONE_BRICKS,
            "Leave nothing but void behind you",
            List.of("Blocks you sprint over crack & vanish 1.5s later!", "Crumbled blocks respawn after 6s (TNT-Run style!)"),
            List.of()
    ),
    COMBO_CHAIN(
            "combo_chain", "Combo Chain", false, Items.BLAZE_ROD,
            "Keep landing hits to ramp up damage!",
            List.of("Each consecutive hit adds +15% Damage (up to +75% at 5×!)", "Extra stacks increase max combo cap (+15% per stack)"),
            List.of("Combo resets to 0 if an enemy hits you!")
    ),

    // === SUPER RARE CURSED UPGRADES (12 High-Risk / High-Reward — ~12% roll chance per slot + Animated Card VFX!) ===
    PEARLBOUND(
            "pearlbound", "Pearlbound", false, true, Items.ENDER_PEARL,
            "Rooted to the earth. Blink to survive.",
            List.of("Infinite Instant 0-Damage Ender Pearls (No Cooldown!)", "+20% Melee Damage for 2s after blinking"),
            List.of("You CANNOT walk, sprint, or jump at all!")
    ),
    WEEPING_ANGEL(
            "weeping_angel", "Weeping Angel", false, true, Items.CHISELED_STONE_BRICKS,
            "Don't blink. Strike from the shadows.",
            List.of("Always Invisible (armor still shows!) • Speed IV & +50% Dmg unseen", "Pulses 2s Darkness on enemies every 5s (move freely!)", "+4 ❤ Max HP (still attacks when seen!)"),
            List.of("FROZEN in place while an enemy can see you!")
    ),
    GLASS_TITAN(
            "glass_titan", "Glass Titan", false, true, Items.HEAVY_CORE,
            "A towering colossus made of crystal",
            List.of("2× Size, +2.5 Reach & 2.5× Melee Damage", "100% Immune to Knockback"),
            List.of("Locked to ONLY 2 ❤ (4 HP) Max Health!")
    ),
    TIME_BOMB(
            "time_bomb", "Time Bomb", false, true, Items.CLOCK,
            "Win fast or detonate in glory",
            List.of("+75% All Damage, Speed III & Jump Boost II", "Kills reset your bomb timer to 15s!"),
            List.of("20s countdown — hits 0 and YOU EXPLODE & DIE!")
    ),
    BLIND_FURY(
            "blind_fury", "Blind Fury", false, true, Items.SCULK_SENSOR,
            "Hunt by heartbeat alone",
            List.of("2× All Damage, Speed II & +6 ❤ Max HP", "Sonar Sense: enemies glow within 8 blocks"),
            List.of("Permanent Darkness & Blindness all fight!")
    ),
    SKYBOUND(
            "skybound", "Skybound", false, true, Items.FEATHER,
            "The floor is molten lava",
            List.of("Unbreakable Elytra + Infinite Wind Charges", "+40% Dmg, +1 Reach & +1 Overall Dmg while midair"),
            List.of("On ground >1.5s burns you for 2 ❤/sec true dmg!")
    ),
    BERSERKERS_DEBT(
            "berserkers_debt", "Berserker's Debt", false, true, Items.NETHERITE_SWORD,
            "Godlike gear paid in your own blood",
            List.of("Sharpness V Netherite Sword every point", "Full Protection II Diamond Armor"),
            List.of("Every swing costs 15% of your Max HP (even misses!) & NO healing!")
    ),
    JUGGERNAUT_TURRET(
            "juggernaut_turret", "Juggernaut Turret", false, true, Items.DISPENSER,
            "Unstoppable rapid-fire walking bunker",
            List.of("3× Max HP (30 ❤) & 100% KB Immunity", "Rapid-Fire Machine Bow (3× speed, infinite arrows)"),
            List.of("Permanent Slowness IV & CANNOT jump!")
    ),
    GRAVITY_FLIP(
            "gravity_flip", "Gravity Flip", false, true, Items.SHULKER_SHELL,
            "Featherweight sky sniper",
            List.of("0.25× Gravity, Triple Jump & 0 Fall Dmg", "+60% Ranged Dmg, +1 Reach & +1 Overall Dmg midair"),
            List.of("All incoming knockback launches you 4× farther!")
    ),
    ONE_PUNCH_MAN(
            "one_punch_man", "One-Punch Man", false, true, Items.GOLD_BLOCK,
            "One punch to end it all. Don't miss.",
            List.of("Bare fist deals 100 True Dmg (1-SHOT KILL!)", "Kills RECHARGE your One Punch for FFA chains!"),
            List.of("NO weapons, -40% HP & miss = SKY LAUNCH!")
    ),
    MIRROR_MATCH(
            "mirror_match", "Mirror Match", false, true, Items.TINTED_GLASS,
            "Every blow they strike hurts them too",
            List.of("Reflects 50% of ALL damage you take back at the attacker!", "Works on BOTH melee & projectiles!"),
            List.of("You deal 40% LESS outgoing damage!")
    ),
    DOMAIN_EXPANSION(
            "domain_expansion", "Domain Expansion", true, true, Items.END_CRYSTAL,
            "Infinite Void! Trap foes inside your cursed dome.",
            List.of("10-block Void Dome FREEZES enemies inside for 4.5s!", "You gain Speed II & +35% Damage inside your Domain!"),
            List.of("-25% Max HP & 6s Cursed Burnout (Weak/Slow/+30% dmg taken) after!")
    ),

    // === VAULTED UPGRADES (29 vaulted upgrades total: 23 legacy + 6 removed pop-culture perks) ===
    ARMOR_FORGE(
            "armor_forge", "Armor Forge", true, Items.DIAMOND_CHESTPLATE,
            "Reinforce your defenses",
            List.of("Upgrades 2 armor pieces' rarity", "+1 Protection on upgraded armor"),
            List.of()
    ),
    BLADE_SMITH(
            "blade_smith", "Blade Smith", true, Items.DIAMOND_SWORD,
            "Sharper steel for duels",
            List.of("Upgrades Sword rarity (Iron→Dia→Neth)", "+1 Sharpness on your Sword"),
            List.of()
    ),
    FLETCHER_KIT(
            "fletcher_kit", "Fletcher's Kit", true, Items.BOW,
            "Heavier bowstring & fuller quiver",
            List.of("+1 Power on your Bow", "+4 Arrows every point"),
            List.of()
    ),
    AEGIS_SHIELD(
            "aegis_shield", "Aegis Shield", true, Items.SHIELD,
            "Block incoming strikes & arrows",
            List.of("Equips an unbreakable Shield", "Repeat stacks: +2 Armor Toughness"),
            List.of("Opponent receives a Wooden Axe")
    ),
    EXECUTIONER_AXE(
            "executioner_axe", "Executioner's Axe", true, Items.IRON_AXE,
            "Shatter enemy shields",
            List.of("Grants an unbreakable Axe", "Repeat stacks upgrade Axe rarity"),
            List.of()
    ),
    QUICK_ARROWS(
            "quick_arrows", "Quick Quiver", true, Items.ARROW,
            "Fast, relentless volleys",
            List.of("+6 Arrows every point", "+{15}% Arrow Speed"),
            List.of()
    ),
    GOLDEN_SNACK(
            "golden_snack", "Golden Snack", true, Items.GOLDEN_APPLE,
            "Mid-duel clutch healing",
            List.of("+1 Golden Apple every point"),
            List.of()
    ),
    WIND_BURST(
            "wind_burst", "Wind Burst", true, Items.WIND_CHARGE,
            "Launch yourself or juggle foes",
            List.of("+4 Wind Charges every point"),
            List.of()
    ),
    FLAME_QUIVER(
            "flame_quiver", "Flame Quiver", true, Items.BLAZE_POWDER,
            "Ignite foes from afar",
            List.of("Adds Flame to your Bow", "+2 Arrows every point"),
            List.of()
    ),
    KNOCKBACK_BLADE(
            "knockback_blade", "Knockback Blade", true, Items.STICK,
            "Control spacing on every swing",
            List.of("+1 Knockback on your Sword", "+{15}% Knockback Resistance"),
            List.of()
    ),
    TANK(
            "tank", "TANK", true, Items.NETHERITE_CHESTPLATE,
            "Unstoppable walking fortress",
            List.of("+{50}% Max HP (multiplicative!)", "2 stacks = +125% HP!"),
            List.of("Permanent Slowness +1 per stack")
    ),
    LONG_ARMS(
            "long_arms", "Long Arms", true, Items.SPYGLASS,
            "Strike from far out of reach",
            List.of("+{35}% Attack Reach"),
            List.of("-{20}% Attack Damage")
    ),
    BERSERKER(
            "berserker", "Berserker", true, Items.REDSTONE,
            "Relentless flurry of blows",
            List.of("+{30}% Attack Speed", "+{20}% Move Speed"),
            List.of("-{15}% Max HP")
    ),
    ACROBAT(
            "acrobat", "Acrobat", true, Items.FEATHER,
            "Dance around every swing",
            List.of("+{30}% Move Speed", "Permanent Jump Boost +2"),
            List.of("-{10}% Attack Damage")
    ),
    FROSTBITE(
            "frostbite", "Frostbite", false, Items.BLUE_ICE,
            "Freeze foes solid and shatter them",
            List.of("Hits apply Slowness II + Freeze overlay (2.5s)", "+25% Bonus Damage against slowed/frozen enemies"),
            List.of("You take +25% extra Fire damage!")
    ),
    THORNS_BARRIER(
            "thorns_barrier", "Thorns Barrier", true, Items.CACTUS,
            "Punish every melee hit taken",
            List.of("Reflects {25}% melee damage taken", "+{15}% Max HP"),
            List.of("-{10}% Move Speed")
    ),
    LOW_GRAVITY(
            "low_gravity", "Moon Boots", true, Items.PHANTOM_MEMBRANE,
            "Soar through aerial duels",
            List.of("-{40}% Gravity & +{20}% Jump", "+40% Safe Fall Distance"),
            List.of("-{10}% Knockback Resistance")
    ),
    GLASS_CANNON(
            "glass_cannon", "Glass Cannon", true, Items.NETHERITE_SWORD,
            "Shred opponents in seconds",
            List.of("+{55}% Attack Damage"),
            List.of("-{30}% Max HP")
    ),
    JUGGERNAUT(
            "juggernaut", "Juggernaut", true, Items.ANVIL,
            "Immovable heavy bruiser",
            List.of("+{35}% Max HP", "+{40}% Knockback Resistance"),
            List.of("-{20}% Attack Speed")
    ),
    VAMPIRE(
            "vampire", "Vampire", true, Items.FERMENTED_SPIDER_EYE,
            "Drain life on every swing",
            List.of("Heal {25}% of melee damage dealt"),
            List.of("-{15}% Max HP")
    ),
    SNIPER(
            "sniper", "Sniper", true, Items.SPECTRAL_ARROW,
            "Deadly precision bow shots",
            List.of("+{60}% Bow Damage", "+{40}% Arrow Speed", "+3 Arrows"),
            List.of("-{25}% Melee Damage")
    ),
    SHADOW_STEP(
            "shadow_step", "Shadow Step", true, Items.ENDER_PEARL,
            "Teleport behind your rival",
            List.of("+1 Ender Pearl every point", "+{20}% Move Speed"),
            List.of("-{15}% Max HP")
    ),
    TITAN(
            "titan", "TITAN", false, true, Items.NETHERITE_CHESTPLATE,
            "1 vs. EVERYONE! Become the Colossal Raid Boss!",
            List.of(
                    "Colossal body, Huge Titan Greatsword & Huge Titan Greatbow",
                    "Massive HP, Netherite Armor & Buffs scaling with opponent count!",
                    "Seismic Stomp shockwave • ONLY spawns in 3+ Player FFA (Ultra Rare)"
            ),
            List.of("1 vs. EVERYONE — ALL other players ally against you!")
    ),
    TINY_DEMON(
            "tiny_demon", "Tiny Demon", true, Items.NETHER_STAR,
            "Impossible to catch or hit",
            List.of("-{28}% Body Size (tiny hitbox!)", "+{35}% Move Speed & +{25}% Atk Speed"),
            List.of("-{25}% Max HP")
    ),
    CRITICAL_STRIKE(
            "critical_strike", "Critical Strike", true, Items.AMETHYST_SHARD,
            "Explosive lucky crits",
            List.of("{25}% chance for 1.65× Crit Damage", "Stacks crit chance & multiplier!"),
            List.of("-{15}% Max HP")
    );

    /** Uniform sleek card accent color for standard equal-odds upgrades. */
    public static final int UNIFORM_CARD_ARGB = 0xFF38BDF8;
    public static final ChatFormatting UNIFORM_CHAT_COLOR = ChatFormatting.AQUA;

    /** Molten gold-crimson accent color & ~12% per-slot drop rate for SUPER RARE cursed upgrades! */
    public static final int SUPER_RARE_CARD_ARGB = 0xFFFFB703;
    public static final double SUPER_RARE_SLOT_CHANCE = 0.12;
    /** Ultra-rare per-slot roll chance (~2.5%) for the 1-vs-EVERYONE TITAN boss card in 3+ player FFA! */
    public static final double TITAN_ULTRA_RARE_SLOT_CHANCE = 0.025;

    /**
     * Dynamic boss scaling for {@link #TITAN} based on how many allied Hunters they are up against!
     */
    public record TitanScaling(
            int opponents,
            double maxHealth,
            double scale,
            double flatReachBonus,
            double meleeDamageMult,
            double bowDamageMult,
            double knockbackResistance,
            int protectionLevel,
            int swordSharpness,
            int bowPower,
            int strengthAmplifier,
            int resistanceAmplifier,
            double stompDamage
    ) {}

    public static TitanScaling computeTitanScaling(int opponentCount) {
        int opp = Math.max(2, opponentCount);
        double maxHp = Math.min(360.0, 48.0 + 26.0 * opp);            // 2 opp = 100 HP (50❤), 3 opp = 126 HP (63❤), 5 opp = 178 HP (89❤)
        double scale = Math.min(3.2, 2.15 + 0.15 * opp);              // 2 opp = 2.45x, 3 opp = 2.60x, 5 opp = 2.90x
        double reachBonus = Math.min(5.5, 2.2 + 0.30 * opp);          // +2.8b vs 2, +3.1b vs 3, +3.7b vs 5
        double meleeMult = Math.min(3.2, 1.35 + 0.18 * opp);          // 1.71x vs 2, 1.89x vs 3, 2.25x vs 5
        double bowMult = Math.min(3.0, 1.30 + 0.15 * opp);            // 1.60x vs 2, 1.75x vs 3, 2.05x vs 5
        double kbRes = Math.min(0.95, 0.55 + 0.06 * opp);             // 67%..95% KB resist
        int protLvl = Math.min(4, 1 + (opp / 2));                     // Prot II vs 2-3, Prot III vs 4-5, Prot IV vs 6+
        int sharpLvl = Math.min(5, 1 + (opp / 2));                    // Sharp II vs 2-3, Sharp III vs 4-5
        int bowPwr = Math.min(5, 2 + (opp / 2));                      // Power III vs 2-3, Power IV vs 4-5
        int strAmp = opp >= 4 ? 1 : 0;                                // Strength I (II at 4+ opp)
        int resAmp = opp >= 4 ? 0 : -1;                               // Resistance I at 4+ opp
        double stompDmg = Math.min(16.0, 6.0 + 1.5 * opp);            // 9..16 dmg seismic landing shockwave!
        return new TitanScaling(opp, maxHp, scale, reachBonus, meleeMult, bowMult, kbRes,
                protLvl, sharpLvl, bowPwr, strAmp, resAmp, stompDmg);
    }

    /**
     * Aggregated multiplicative & additive combat stats computed from a player's picked perks
     * and the match's {@code perkStrengthPercent}.
     */
    public record ComputedStats(
            double maxHealthMultiplier,
            double meleeDamageMultiplier,
            double bowDamageMultiplier,
            double arrowSpeedMultiplier,
            double attackSpeedMultiplier,
            double moveSpeedMultiplier,
            double reachMultiplier,
            double scaleMultiplier,
            double gravityMultiplier,
            double jumpMultiplier,
            double safeFallMultiplier,
            double knockbackResistance,
            double armorToughnessBonus,
            int slownessLevels,
            int jumpBoostLevels,
            boolean fireResistance,
            double lifestealFraction,
            double thornsFraction,
            double critChance,
            double critMultiplier,
            int frostbiteStacks,
            int bonusArrows,
            int goldenApples,
            int windCharges,
            int enderPearls,
            int swordUpgradeStacks,
            int bowPowerStacks,
            boolean bowFlame,
            int swordKnockbackStacks,
            boolean swordFireAspect,
            int axeStacks,
            int shieldStacks,
            int armorForgeStacks,
            int loadedCrossbows,
            int swordSharpnessBonus,
            int woolCount,
            int fireballs,
            boolean bedwarsArmorOnly,
            int dashSpears,
            double flatMaxHealthBonus,
            double flatDamageBonus,
            int randomizerStacks,
            int phoenixRevives,
            int sharpShooterStacks,
            int protectorShieldDurability,
            int theMaceDurability,
            int spiderCobwebs,
            boolean spiderAbility,
            boolean birdyElytra,
            int birdyFireworks,
            int instantTnt,
            boolean blastProtBoots,
            int witchsBrewSets,
            int rageBerserkerStacks,
            boolean doubleJump,
            int ghostVeils,
            int zeroDmgPearls,
            int swapperOrbs,
            int thorsHammerStacks,
            int giantSwordStacks,
            int bouncyBalls,
            boolean bouncyPlayer,
            boolean icy,
            boolean lastBreath,
            double flatReachBonus,
            boolean glassTitanCap,
            boolean antCap,
            boolean noMovement,
            boolean noJump,
            boolean zeroFallDamage,
            boolean berserkersDebt,
            boolean juggernautTurret,
            boolean onePunchMan,
            boolean skybound,
            boolean blindFury,
            boolean timeBomb,
            boolean pearlbound,
            boolean weepingAngel,
            boolean gravityFlip,
            boolean pyromancer,
            int gustKnockerDurability,
            int decoyClones,
            int gravityWells,
            int juggernautChargeStacks,
            int portalGunStacks,
            int magnetizerStacks,
            int mimicStacks,
            double mirrorReflectFraction,
            int ricochetStacks,
            int grappleHookStacks,
            int parryMasterStacks,
            int kaiokenStacks,
            int webShooterStacks,
            int theForceStacks,
            int timeStopStacks,
            int blueShellStacks,
            int domainExpansionStacks,
            boolean titanBoss,
            int bloodlustStacks,
            int smokeBombs,
            int springBootsStacks,
            int firecrackerStacks,
            int heavyHitterStacks,
            int flashbangs,
            int secondWindStacks,
            int leadBootsStacks,
            int hotPotatoStacks,
            int disarmStacks,
            int beehiveBombs,
            int landmines,
            int venomBladeStacks,
            int fortressWalls,
            int crumbleStacks,
            int comboChainStacks
    ) {
        /** Health downs stack cleanly, floored at 1 full heart (2.0 HP) minimum! Ant caps at 1 heart (2.0 HP); Glass Titan caps at 2 hearts (4.0 HP). */
        public double effectiveMaxHealth() {
            if (antCap) return 2.0;
            double raw = Math.max(2.0, Math.min(400.0, 20.0 * maxHealthMultiplier + flatMaxHealthBonus));
            return glassTitanCap ? Math.min(4.0, raw) : raw;
        }

        public double effectiveReach() {
            return Math.max(1.5, Math.min(10.0, 3.0 * reachMultiplier + flatReachBonus));
        }

        public double effectiveScale() {
            return Math.max(0.12, Math.min(3.6, scaleMultiplier));
        }

        public double effectiveGravity() {
            return Math.max(0.015, Math.min(0.16, 0.08 * gravityMultiplier));
        }

        /**
         * True if the player holds ANY airborne/aerial perk (Birdy, Skybound, Gravity Flip,
         * Double Jump, Bouncy, or THE MACE) — grants +1.0 Reach and +1.0 Overall Damage while midair!
         */
        public boolean hasAirbornePerk() {
            return birdyElytra || skybound || gravityFlip || doubleJump || bouncyPlayer || theMaceDurability > 0;
        }
    }

    private final String id;
    private final String displayName;
    private final boolean vaulted;
    private final boolean superRare;
    private final Item icon;
    private final String tagline;
    private final List<String> rawBuffs;
    private final List<String> rawTradeoffs;

    RoundsPerk(
            String id,
            String displayName,
            boolean vaulted,
            Item icon,
            String tagline,
            List<String> rawBuffs,
            List<String> rawTradeoffs
    ) {
        this(id, displayName, vaulted, false, icon, tagline, rawBuffs, rawTradeoffs);
    }

    RoundsPerk(
            String id,
            String displayName,
            boolean vaulted,
            boolean superRare,
            Item icon,
            String tagline,
            List<String> rawBuffs,
            List<String> rawTradeoffs
    ) {
        this.id = id;
        this.displayName = displayName;
        this.vaulted = vaulted;
        this.superRare = superRare;
        this.icon = icon;
        this.tagline = tagline;
        this.rawBuffs = rawBuffs;
        this.rawTradeoffs = rawTradeoffs;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isVaulted() {
        return vaulted;
    }

    public boolean isSuperRare() {
        return superRare;
    }

    public Item getIcon() {
        return icon;
    }

    public String getTagline() {
        return tagline;
    }

    public boolean isInstantCard() {
        return this == RANDOMIZE || this == DUPLICATE;
    }

    public boolean isFfaOnly() {
        return this == RAGE_QUIT || this == VAMPIRE_KILLER || this == MIMIC || this == TITAN;
    }

    public boolean isUltraRare() {
        return this == TITAN;
    }

    public static List<RoundsPerk> getActivePerks() {
        return getActivePerks(false);
    }

    public static List<RoundsPerk> getActivePerks(boolean includeFfaOnly) {
        List<RoundsPerk> active = new ArrayList<>();
        for (RoundsPerk p : values()) {
            if (!p.vaulted && (includeFfaOnly || !p.isFfaOnly())) {
                active.add(p);
            }
        }
        return active;
    }

    public static List<RoundsPerk> getRegularActivePerks(boolean includeFfaOnly) {
        List<RoundsPerk> list = new ArrayList<>();
        for (RoundsPerk p : values()) {
            if (!p.vaulted && !p.superRare && (includeFfaOnly || !p.isFfaOnly())) {
                list.add(p);
            }
        }
        return list;
    }

    public static List<RoundsPerk> getSuperRarePerks() {
        return getSuperRarePerks(false);
    }

    public static List<RoundsPerk> getSuperRarePerks(boolean includeFfaOnly) {
        List<RoundsPerk> list = new ArrayList<>();
        for (RoundsPerk p : values()) {
            if (!p.vaulted && p.superRare && (includeFfaOnly || !p.isFfaOnly())) {
                list.add(p);
            }
        }
        return list;
    }

    public static List<RoundsPerk> getVaultedPerks() {
        List<RoundsPerk> v = new ArrayList<>();
        for (RoundsPerk p : values()) {
            if (p.vaulted) {
                v.add(p);
            }
        }
        return v;
    }

    public RoundsCardOfferPayload.CardEntry toCardEntry(int perkStrengthPercent) {
        double s = perkStrengthPercent / 100.0;
        List<String> buffs = rawBuffs.stream().map(line -> scaleLine(line, s)).toList();
        List<String> tradeoffs = rawTradeoffs.stream().map(line -> scaleLine(line, s)).toList();
        String itemId = BuiltInRegistries.ITEM.getKey(icon).toString();
        String label = superRare ? "✦ SUPER RARE ✦" : "UPGRADE";
        int argb = superRare ? SUPER_RARE_CARD_ARGB : UNIFORM_CARD_ARGB;
        return new RoundsCardOfferPayload.CardEntry(
                id, displayName, label, argb,
                itemId, tagline, buffs, tradeoffs, superRare
        );
    }

    private static String scaleLine(String raw, double s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < raw.length()) {
            int open = raw.indexOf('{', i);
            if (open < 0) {
                out.append(raw.substring(i));
                break;
            }
            int close = raw.indexOf('}', open + 1);
            if (close < 0) {
                out.append(raw.substring(i));
                break;
            }
            out.append(raw, i, open);
            try {
                int base = Integer.parseInt(raw.substring(open + 1, close));
                int scaled = Math.max(1, (int) Math.round(base * s));
                out.append(scaled);
            } catch (NumberFormatException ignored) {
                out.append(raw, open, close + 1);
            }
            i = close + 1;
        }
        return out.toString();
    }

    /**
     * Draws {@code count} distinct active upgrades: regular upgrades are equal-odds among themselves,
     * while each card slot has a {@link #SUPER_RARE_SLOT_CHANCE} (12%) chance to roll a
     * <b>SUPER RARE</b> card — and in 3+ player FFA (when no Titan exists yet), an ultra-rare
     * {@link #TITAN_ULTRA_RARE_SLOT_CHANCE} (2.5%) chance to roll the 1-vs-ALL {@link #TITAN} boss card!
     */
    public static List<RoundsPerk> rollDistinctCards(int count, Random rng) {
        return rollDistinctCards(count, rng, false, false, false);
    }

    public static List<RoundsPerk> rollDistinctCards(int count, Random rng, boolean includeFfaOnly) {
        return rollDistinctCards(count, rng, includeFfaOnly, false, includeFfaOnly);
    }

    public static List<RoundsPerk> rollDistinctCards(int count, Random rng, boolean includeFfaOnly, boolean canDuplicate) {
        return rollDistinctCards(count, rng, includeFfaOnly, canDuplicate, includeFfaOnly);
    }

    public static List<RoundsPerk> rollDistinctCards(int count, Random rng, boolean includeFfaOnly, boolean canDuplicate, boolean allowTitan) {
        List<RoundsPerk> regularPool = getRegularActivePerks(includeFfaOnly);
        if (!canDuplicate) {
            regularPool.remove(DUPLICATE);
        }
        // Keep TITAN out of the standard 12% super-rare pool — it rolls ONLY on its ultra-rare 2.5% chance in 3+P FFA!
        List<RoundsPerk> superRarePool = new ArrayList<>(getSuperRarePerks(includeFfaOnly));
        superRarePool.remove(TITAN);
        boolean titanEligible = includeFfaOnly && allowTitan && !TITAN.vaulted;
        boolean titanOffered = false;

        List<RoundsPerk> picked = new ArrayList<>(Math.min(count, regularPool.size() + superRarePool.size() + (titanEligible ? 1 : 0)));
        for (int k = 0; k < count && (!regularPool.isEmpty() || !superRarePool.isEmpty()); k++) {
            if (titanEligible && !titanOffered && rng.nextDouble() < TITAN_ULTRA_RARE_SLOT_CHANCE) {
                picked.add(TITAN);
                titanOffered = true;
                continue;
            }
            boolean wantSuperRare = !superRarePool.isEmpty() && (regularPool.isEmpty() || rng.nextDouble() < SUPER_RARE_SLOT_CHANCE);
            List<RoundsPerk> chosenPool = wantSuperRare ? superRarePool : regularPool;
            int idx = rng.nextInt(chosenPool.size());
            picked.add(chosenPool.remove(idx));
        }
        return picked;
    }

    /**
     * Computes exact multiplicative &amp; stacking stats from all picked perk cards.
     * <p>
     * Example: {@code TANK ×1} at 100% strength = {@code 1.50×} Max HP (+50%) &amp; Slowness I;
     * {@code TANK ×2} = {@code 1.50 × 1.50 = 2.25×} Max HP (+125%) &amp; Slowness II!
     */
    public static ComputedStats computeStats(Map<RoundsPerk, Integer> picked, int perkStrengthPercent) {
        double s = Math.max(0.25, Math.min(3.0, perkStrengthPercent / 100.0));

        double maxHp = 1.0;
        double meleeDmg = 1.0;
        double bowDmg = 1.0;
        double arrowSpeed = 1.0;
        double atkSpeed = 1.0;
        double moveSpeed = 1.0;
        double reach = 1.0;
        double scale = 1.0;
        double gravity = 1.0;
        double jump = 1.0;
        double safeFall = 1.0;
        double kbRes = 0.0;
        double toughness = 0.0;

        int slowness = 0;
        int jumpBoost = 0;
        boolean fireRes = false;
        double lifesteal = 0.0;
        double thorns = 0.0;
        double critChance = 0.0;
        double critMult = 1.0;
        int frostbite = 0;

        int bonusArrows = 0;
        int gapples = 0;
        int windCharges = 0;
        int pearls = 0;
        int swordUpgrades = 0;
        int bowPower = 0;
        boolean bowFlame = false;
        int swordKb = 0;
        boolean swordFire = false;
        int axeStacks = 0;
        int shieldStacks = 0;
        int armorForge = 0;
        int loadedCrossbows = 0;
        int swordSharpnessBonus = 0;
        int woolCount = 0;
        int fireballs = 0;
        boolean bedwarsArmorOnly = false;
        int dashSpears = 0;
        double flatMaxHp = 0.0;
        double flatDamage = 0.0;
        int randomizerStacks = 0;
        int phoenixRevives = 0;
        int sharpShooterStacks = 0;
        int protectorShieldDur = 0;
        int theMaceDur = 0;
        int spiderCobwebs = 0;
        boolean spiderAbility = false;
        boolean birdyElytra = false;
        int birdyFireworks = 0;
        int instantTnt = 0;
        boolean blastProtBoots = false;
        int witchsBrewSets = 0;
        int rageBerserkerStacks = 0;
        boolean doubleJump = false;
        int ghostVeils = 0;
        int zeroDmgPearls = 0;
        int swapperOrbs = 0;
        int thorsHammerStacks = 0;
        int giantSwordStacks = 0;
        int bouncyBalls = 0;
        boolean bouncyPlayer = false;
        boolean icy = false;
        boolean lastBreath = false;
        double flatReachBonus = 0.0;
        boolean glassTitanCap = false;
        boolean antCap = false;
        boolean noMovement = false;
        boolean noJump = false;
        boolean zeroFallDamage = false;
        boolean berserkersDebt = false;
        boolean juggernautTurret = false;
        boolean onePunchMan = false;
        boolean skybound = false;
        boolean blindFury = false;
        boolean timeBomb = false;
        boolean pearlbound = false;
        boolean weepingAngel = false;
        boolean gravityFlip = false;
        boolean pyromancer = false;
        int gustKnockerDur = 0;
        int decoyClones = 0;
        int gravityWells = 0;
        int juggernautChargeStacks = 0;
        int portalGunStacks = 0;
        int magnetizerStacks = 0;
        int mimicStacks = 0;
        double mirrorReflect = 0.0;
        int ricochetStacks = 0;
        int grappleHookStacks = 0;
        int parryMasterStacks = 0;
        int kaiokenStacks = 0;
        int webShooterStacks = 0;
        int theForceStacks = 0;
        int timeStopStacks = 0;
        int blueShellStacks = 0;
        int domainExpansionStacks = 0;
        boolean titanBoss = false;
        int bloodlustStacks = 0;
        int smokeBombs = 0;
        int springBootsStacks = 0;
        int firecrackerStacks = 0;
        int heavyHitterStacks = 0;
        int flashbangs = 0;
        int secondWindStacks = 0;
        int leadBootsStacks = 0;
        int hotPotatoStacks = 0;
        int disarmStacks = 0;
        int beehiveBombs = 0;
        int landmines = 0;
        int venomBladeStacks = 0;
        int fortressWalls = 0;
        int crumbleStacks = 0;
        int comboChainStacks = 0;

        for (var entry : picked.entrySet()) {
            RoundsPerk perk = entry.getKey();
            int stacks = entry.getValue() != null ? entry.getValue() : 0;
            if (stacks <= 0) continue;

            for (int n = 0; n < stacks; n++) {
                switch (perk) {
                    case PERKS_PACK -> {
                        gapples += 1;
                        windCharges += 8;
                    }
                    case OLD_FAITHFUL -> loadedCrossbows += 1;
                    case SHARPENED_SWORDS -> swordSharpnessBonus += 1;
                    case BEDWARS -> {
                        woolCount += 32;
                        fireballs += 1;
                        bedwarsArmorOnly = true;
                    }
                    case DASH -> dashSpears += 1;
                    case RANDOMIZER -> randomizerStacks += 1;
                    case PHOENIX -> phoenixRevives += 1;
                    case HARD_TO_KILL_DWARF -> {
                        scale *= 0.80;
                        maxHp *= 0.75;
                        meleeDmg *= 0.75;
                        bowDmg *= 0.75;
                    }
                    case SHARP_SHOOTER -> sharpShooterStacks += 1;
                    case PROTECTOR -> protectorShieldDur += 3;
                    case THE_MACE -> {
                        theMaceDur += 2;
                        windCharges += 1;
                    }
                    case SPIDER -> {
                        spiderAbility = true;
                        spiderCobwebs += 8;
                        maxHp *= 0.75;
                    }
                    case BIRDY -> {
                        birdyElytra = true;
                        birdyFireworks += 5;
                        maxHp *= 0.75;
                    }
                    case LEVEL_UP -> {
                        flatMaxHp += 8.0;
                        scale *= 1.10;
                        flatDamage += 1.0;
                        moveSpeed *= 1.10;
                    }
                    case DEMOLITIONIST -> {
                        instantTnt += 2;
                        blastProtBoots = true;
                    }
                    case CACTUS -> {
                        thorns += 0.30;
                        moveSpeed *= 0.90;
                        maxHp *= 0.80;
                    }
                    case WITCHS_BREW -> witchsBrewSets += 1;
                    case RAGE_BERSERKER -> rageBerserkerStacks += 1;
                    case DOUBLE_JUMP -> {
                        doubleJump = true;
                        maxHp *= 0.85;
                    }
                    case GHOST -> ghostVeils += 1;
                    case BLINK -> {
                        zeroDmgPearls += 2;
                        maxHp *= 0.80;
                    }
                    case SWAPPER -> swapperOrbs += 1;
                    case THORS_HAMMER -> thorsHammerStacks += 1;
                    case GIANT_SWORD -> {
                        giantSwordStacks += 1;
                        meleeDmg *= 2.0;
                        reach *= 1.45;
                    }
                    case BOUNCY -> {
                        bouncyBalls += 16;
                        bouncyPlayer = true;
                    }
                    case ICY -> icy = true;
                    case LAST_BREATH -> lastBreath = true;
                    case SHRINK_RAY -> {
                        scale *= 0.50;
                        maxHp *= 0.50;
                    }
                    case LAVA_WALKER -> fireRes = true;
                    case VAMPIRE_BITE -> maxHp *= 0.50;
                    case VAMPIRE_KILLER, RAGE_QUIT, SNIPER_SHOT, RANDOMIZE, DUPLICATE, GROW_RAY, SOUL_BREAKER -> {
                        // Event-driven / kit / instant cards handled in RoundsGame
                    }
                    case GIANT -> {
                        scale *= 2.0;
                        flatReachBonus += 2.0;
                        meleeDmg *= 2.0;
                        bowDmg *= 2.0;
                        maxHp *= 2.0;
                        atkSpeed /= 5.0;
                    }
                    case JUGGERNAUT_CHARGE -> juggernautChargeStacks += 1;
                    case PORTAL_GUN -> portalGunStacks += 1;
                    case MAGNETIZER -> magnetizerStacks += 1;
                    case MIMIC -> mimicStacks += 1;
                    case RICOCHET -> ricochetStacks += 1;
                    case GRAPPLE_HOOK -> grappleHookStacks += 1;
                    case PARRY_MASTER -> parryMasterStacks += 1;
                    case KAIOKEN -> kaiokenStacks += 1;
                    case WEB_SHOOTER -> webShooterStacks += 1;
                    case THE_FORCE -> theForceStacks += 1;
                    case TIME_STOP -> timeStopStacks += 1;
                    case BLUE_SHELL -> blueShellStacks += 1;
                    case BLOODLUST -> bloodlustStacks += 1;
                    case SMOKE_BOMB -> smokeBombs += 2;
                    case SPRING_BOOTS -> {
                        springBootsStacks += 1;
                        jumpBoost += 2;
                        safeFall *= 1.5;
                    }
                    case FIRECRACKER -> firecrackerStacks += 1;
                    case HEAVY_HITTER -> {
                        heavyHitterStacks += 1;
                        flatDamage += 1.5;
                        moveSpeed *= 0.90;
                    }
                    case FLASHBANG -> flashbangs += 2;
                    case SECOND_WIND -> secondWindStacks += 1;
                    case LEAD_BOOTS -> leadBootsStacks += 1;
                    case HOT_POTATO -> hotPotatoStacks += 1;
                    case DISARM -> disarmStacks += 1;
                    case BEEHIVE -> beehiveBombs += 2;
                    case LANDMINE -> landmines += 3;
                    case VENOM_BLADE -> venomBladeStacks += 1;
                    case FORTRESS_WALL -> fortressWalls += 2;
                    case CRUMBLE -> crumbleStacks += 1;
                    case COMBO_CHAIN -> comboChainStacks += 1;
                    case PYROMANCER -> {
                        pyromancer = true;
                        fireballs += 2;
                        flatMaxHp -= 2.0; // -1 heart
                    }
                    case GUST_KNOCKER -> {
                        gustKnockerDur += 3;
                        kbRes += 0.15;
                    }
                    case DECOY_CLONE -> decoyClones += 1;
                    case GRAVITY_WELL -> gravityWells += 2;
                    case ANT -> {
                        antCap = true;
                        scale /= 3.0;
                        safeFall *= 100.0;
                        zeroFallDamage = true;
                    }
                    case PEARLBOUND -> {
                        pearlbound = true;
                        noMovement = true;
                        noJump = true;
                    }
                    case WEEPING_ANGEL -> {
                        weepingAngel = true;
                        flatMaxHp += 8.0;
                    }
                    case GLASS_TITAN -> {
                        glassTitanCap = true;
                        scale *= 2.0;
                        flatReachBonus += 2.5;
                        meleeDmg *= 2.5;
                        kbRes = 1.0;
                    }
                    case TIME_BOMB -> {
                        timeBomb = true;
                        meleeDmg *= 1.75;
                        bowDmg *= 1.75;
                        jumpBoost += 2;
                    }
                    case BLIND_FURY -> {
                        blindFury = true;
                        meleeDmg *= 2.0;
                        bowDmg *= 2.0;
                        flatMaxHp += 12.0;
                    }
                    case SKYBOUND -> {
                        skybound = true;
                        windCharges += 4;
                    }
                    case BERSERKERS_DEBT -> berserkersDebt = true;
                    case JUGGERNAUT_TURRET -> {
                        juggernautTurret = true;
                        maxHp *= 3.0;
                        kbRes = 1.0;
                        slowness += 4;
                        noJump = true;
                    }
                    case GRAVITY_FLIP -> {
                        gravityFlip = true;
                        gravity *= 0.25;
                        jump *= 1.85;
                        jumpBoost += 2;
                        safeFall *= 100.0;
                        zeroFallDamage = true;
                    }
                    case ONE_PUNCH_MAN -> {
                        onePunchMan = true;
                        maxHp *= 0.60;
                    }
                    case MIRROR_MATCH -> {
                        mirrorReflect = Math.min(0.85, 1.0 - (1.0 - mirrorReflect) * 0.50);
                        meleeDmg *= 0.60;
                        bowDmg *= 0.60;
                    }
                    case DOMAIN_EXPANSION -> {
                        domainExpansionStacks += 1;
                        maxHp *= 0.75;
                    }
                    case ARMOR_FORGE -> armorForge++;
                    case BLADE_SMITH -> swordUpgrades++;
                    case FLETCHER_KIT -> {
                        bowPower++;
                        bonusArrows += 4;
                    }
                    case AEGIS_SHIELD -> {
                        shieldStacks++;
                        if (shieldStacks >= 2) {
                            toughness += 2.0 * s;
                        }
                    }
                    case EXECUTIONER_AXE -> axeStacks++;
                    case QUICK_ARROWS -> {
                        bonusArrows += 6;
                        arrowSpeed *= (1.0 + 0.15 * s);
                    }
                    case GOLDEN_SNACK -> gapples++;
                    case WIND_BURST -> windCharges += 4;
                    case FLAME_QUIVER -> {
                        bowFlame = true;
                        bonusArrows += 2;
                    }
                    case KNOCKBACK_BLADE -> {
                        swordKb++;
                        kbRes += 0.15 * s;
                    }
                    case TANK -> {
                        maxHp *= (1.0 + 0.50 * s);
                        slowness++;
                    }
                    case LONG_ARMS -> {
                        reach *= (1.0 + 0.35 * s);
                        meleeDmg *= clampFactor(1.0 - 0.20 * s);
                    }
                    case BERSERKER -> {
                        atkSpeed *= (1.0 + 0.30 * s);
                        moveSpeed *= (1.0 + 0.20 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case ACROBAT -> {
                        moveSpeed *= (1.0 + 0.30 * s);
                        jumpBoost += 2;
                        meleeDmg *= clampFactor(1.0 - 0.10 * s);
                    }
                    case FROSTBITE -> frostbite++;
                    case THORNS_BARRIER -> {
                        thorns += 0.25 * s;
                        maxHp *= (1.0 + 0.15 * s);
                        moveSpeed *= clampFactor(1.0 - 0.10 * s);
                    }
                    case LOW_GRAVITY -> {
                        gravity *= clampFactor(1.0 - 0.40 * s);
                        jump *= (1.0 + 0.20 * s);
                        safeFall *= (1.0 + 0.40 * s);
                        kbRes -= 0.10 * s;
                    }
                    case GLASS_CANNON -> {
                        meleeDmg *= (1.0 + 0.55 * s);
                        bowDmg *= (1.0 + 0.55 * s);
                        maxHp *= clampFactor(1.0 - 0.30 * s);
                    }
                    case JUGGERNAUT -> {
                        maxHp *= (1.0 + 0.35 * s);
                        kbRes += 0.40 * s;
                        atkSpeed *= clampFactor(1.0 - 0.20 * s);
                    }
                    case VAMPIRE -> {
                        lifesteal += 0.25 * s;
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case SNIPER -> {
                        bowDmg *= (1.0 + 0.60 * s);
                        arrowSpeed *= (1.0 + 0.40 * s);
                        bonusArrows += 3;
                        meleeDmg *= clampFactor(1.0 - 0.25 * s);
                    }
                    case SHADOW_STEP -> {
                        pearls++;
                        moveSpeed *= (1.0 + 0.20 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                    case TITAN -> {
                        titanBoss = true;
                        TitanScaling base = computeTitanScaling(2);
                        scale = Math.max(scale, base.scale());
                        flatReachBonus += base.flatReachBonus();
                        maxHp = Math.max(maxHp, base.maxHealth() / 20.0);
                        meleeDmg *= base.meleeDamageMult();
                        bowDmg *= base.bowDamageMult();
                        kbRes = Math.max(kbRes, base.knockbackResistance());
                        toughness = Math.max(toughness, 4.0);
                        fireRes = true;
                        jumpBoost = Math.max(jumpBoost, 1);
                    }
                    case TINY_DEMON -> {
                        scale *= clampFactor(1.0 - 0.28 * s);
                        moveSpeed *= (1.0 + 0.35 * s);
                        atkSpeed *= (1.0 + 0.25 * s);
                        maxHp *= clampFactor(1.0 - 0.25 * s);
                    }
                    case CRITICAL_STRIKE -> {
                        critChance = Math.min(0.85, critChance + 0.25 * s);
                        critMult = (critMult <= 1.0) ? (1.0 + 0.65 * s) : (critMult + 0.35 * s);
                        maxHp *= clampFactor(1.0 - 0.15 * s);
                    }
                }
            }
        }

        return new ComputedStats(
                maxHp, meleeDmg, bowDmg, arrowSpeed, atkSpeed, moveSpeed,
                reach, scale, gravity, jump, safeFall,
                Math.max(0.0, Math.min(1.0, kbRes)),
                toughness,
                slowness, jumpBoost, fireRes,
                Math.min(1.0, lifesteal),
                Math.min(0.80, thorns),
                critChance, critMult, frostbite,
                bonusArrows, gapples, windCharges, pearls,
                swordUpgrades, bowPower, bowFlame, swordKb, swordFire,
                axeStacks, shieldStacks, armorForge,
                loadedCrossbows, swordSharpnessBonus, woolCount, fireballs,
                bedwarsArmorOnly, dashSpears,
                flatMaxHp, flatDamage, randomizerStacks, phoenixRevives,
                sharpShooterStacks, protectorShieldDur, theMaceDur,
                spiderCobwebs, spiderAbility, birdyElytra, birdyFireworks,
                instantTnt, blastProtBoots, witchsBrewSets, rageBerserkerStacks,
                doubleJump, ghostVeils, zeroDmgPearls, swapperOrbs,
                thorsHammerStacks, giantSwordStacks, bouncyBalls, bouncyPlayer,
                icy, lastBreath,
                flatReachBonus, glassTitanCap, antCap, noMovement, noJump, zeroFallDamage,
                berserkersDebt, juggernautTurret, onePunchMan, skybound,
                blindFury, timeBomb, pearlbound, weepingAngel, gravityFlip,
                pyromancer, gustKnockerDur, decoyClones, gravityWells,
                juggernautChargeStacks, portalGunStacks, magnetizerStacks, mimicStacks, mirrorReflect,
                ricochetStacks, grappleHookStacks, parryMasterStacks,
                kaiokenStacks, webShooterStacks, theForceStacks, timeStopStacks, blueShellStacks, domainExpansionStacks,
                titanBoss,
                bloodlustStacks, smokeBombs, springBootsStacks, firecrackerStacks, heavyHitterStacks,
                flashbangs, secondWindStacks, leadBootsStacks, hotPotatoStacks, disarmStacks,
                beehiveBombs, landmines, venomBladeStacks, fortressWalls, crumbleStacks, comboChainStacks
        );
    }

    private static double clampFactor(double f) {
        return Math.max(0.35, f);
    }
}
