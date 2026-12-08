package io.github.landrcy.finlandia.bedwars;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;
import java.util.Optional;

/**
 * Hypixel BedWars Item Shop catalog (Iron, Gold, Emeralds) and Diamond Upgrade definitions.
 */
public final class BedWarsShopCatalog {

    private BedWarsShopCatalog() {}

    public enum Currency {
        IRON("Iron", Items.IRON_INGOT, ChatFormatting.WHITE),
        GOLD("Gold", Items.GOLD_INGOT, ChatFormatting.GOLD),
        DIAMOND("Diamonds", Items.DIAMOND, ChatFormatting.AQUA),
        EMERALD("Emeralds", Items.EMERALD, ChatFormatting.DARK_GREEN);

        private final String displayName;
        private final Item item;
        private final ChatFormatting color;

        Currency(String displayName, Item item, ChatFormatting color) {
            this.displayName = displayName;
            this.item = item;
            this.color = color;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Item getItem() {
            return item;
        }

        public ChatFormatting getColor() {
            return color;
        }

        public int countIn(ServerPlayer player) {
            Inventory inv = player.getInventory();
            int total = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(item)) {
                    total += stack.getCount();
                }
            }
            return total;
        }

        public boolean consume(ServerPlayer player, int amount) {
            if (countIn(player) < amount) {
                return false;
            }
            Inventory inv = player.getInventory();
            int remaining = amount;
            for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(item)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            return true;
        }
    }

    public enum ShopTab {
        QUICK_BUY("Quick Buy", Items.NETHER_STAR),
        BLOCKS("Blocks", Items.TERRACOTTA),
        MELEE("Melee", Items.GOLDEN_SWORD),
        ARMOR("Armor", Items.CHAINMAIL_BOOTS),
        TOOLS("Tools", Items.STONE_PICKAXE),
        RANGED("Ranged", Items.BOW),
        POTIONS("Potions", Items.BREWING_STAND),
        UTILITY("Utility", Items.TNT),
        SPECIAL("Special", Items.WIND_CHARGE);

        private final String title;
        private final Item icon;

        ShopTab(String title, Item icon) {
            this.title = title;
            this.icon = icon;
        }

        public String getTitle() {
            return title;
        }

        public Item getIcon() {
            return icon;
        }
    }

    public enum SpecialKind {
        NONE,
        TEAM_WOOL,
        TEAM_TERRACOTTA,
        TEAM_GLASS,
        SWORD,
        KNOCKBACK_STICK,
        KNOCKBACK_STICK_2,
        ARMOR_CHAIN,
        ARMOR_IRON,
        ARMOR_DIAMOND,
        PERMANENT_SHEARS,
        UPGRADE_PICKAXE,
        UPGRADE_AXE,
        BOW_POWER,
        BOW_PUNCH,
        POTION_SPEED,
        POTION_JUMP,
        POTION_INVIS,
        POTION_STRENGTH,
        FIREBALL,
        BRIDGE_EGG,
        POPUP_TOWER,
        DREAM_DEFENDER,
        BEDBUG,
        MAGIC_MILK,
        SPONGE,
        LUNGE_SPEAR,
        FIRE_BLAZE_ROD,
        MACE,
        TRIDENT_LOYALTY,
        LIGHTNING_ARROW,
        DECAY_GRATE,
        SONIC_BOOM,
        SLAP_FISH,
        PLAYER_FINDER,
        VOID_TOTEM,
        FROZEN_FIREBALL,
        TURRET,
        RIDE_PEARL
    }

    public record ShopOffer(
            String id,
            String name,
            String description,
            Item icon,
            int amount,
            Currency currency,
            int cost,
            SpecialKind special,
            Item extraCostItem,
            int extraCostAmount,
            String extraCostLabel
    ) {
        public ShopOffer(
                String id,
                String name,
                String description,
                Item icon,
                int amount,
                Currency currency,
                int cost,
                SpecialKind special
        ) {
            this(id, name, description, icon, amount, currency, cost, special, null, 0, "");
        }

        public boolean hasExtraCost() {
            return extraCostItem != null && extraCostAmount > 0;
        }

        public int countExtraIn(ServerPlayer player) {
            if (!hasExtraCost()) {
                return 0;
            }
            Inventory inv = player.getInventory();
            int total = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (matchesExtraCostItem(stack)) {
                    total += stack.getCount();
                }
            }
            return total;
        }

        private boolean matchesExtraCostItem(ItemStack stack) {
            if (stack.isEmpty() || !stack.is(extraCostItem)) {
                return false;
            }
            // Never allow spending an already-Frozen Fireball as the regular Fireball ingredient!
            if (extraCostItem == Items.FIRE_CHARGE && isFrozenFireball(stack)) {
                return false;
            }
            // Never allow spending an already-Ride Pearl as the regular Ender Pearl ingredient!
            if (extraCostItem == Items.ENDER_PEARL && isRidePearl(stack)) {
                return false;
            }
            return true;
        }

        public boolean canAfford(ServerPlayer player) {
            if (currency.countIn(player) < cost) {
                return false;
            }
            return !hasExtraCost() || countExtraIn(player) >= extraCostAmount;
        }

        public boolean consumeCost(ServerPlayer player) {
            if (!canAfford(player)) {
                return false;
            }
            if (!currency.consume(player, cost)) {
                return false;
            }
            if (hasExtraCost()) {
                Inventory inv = player.getInventory();
                int remaining = extraCostAmount;
                for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                    ItemStack stack = inv.getItem(i);
                    if (matchesExtraCostItem(stack)) {
                        int take = Math.min(remaining, stack.getCount());
                        stack.shrink(take);
                        remaining -= take;
                    }
                }
            }
            return true;
        }
    }

    // --- Item Shop Offers (Hypixel BedWars Standard Pricing) ---

    public static final ShopOffer WOOL = new ShopOffer(
            "wool", "Wool", "Great for bridging across islands. Matches your team color.",
            Items.WOOL.white(), 16, Currency.IRON, 4, SpecialKind.TEAM_WOOL);
    public static final ShopOffer TERRACOTTA = new ShopOffer(
            "terracotta", "Hardened Clay", "Basic block to defend your bed.",
            Items.TERRACOTTA, 16, Currency.IRON, 12, SpecialKind.TEAM_TERRACOTTA);
    public static final ShopOffer BLAST_GLASS = new ShopOffer(
            "blast_glass", "Blast-Proof Glass", "Immune to TNT and Fireball explosions.",
            Items.GLASS, 4, Currency.IRON, 12, SpecialKind.TEAM_GLASS);
    public static final ShopOffer END_STONE = new ShopOffer(
            "end_stone", "End Stone", "Solid block to defend your bed.",
            Items.END_STONE, 12, Currency.IRON, 24, SpecialKind.NONE);
    public static final ShopOffer OAK_PLANKS = new ShopOffer(
            "oak_planks", "Oak Wood Planks", "Good defense against pickaxes.",
            Items.OAK_PLANKS, 16, Currency.GOLD, 4, SpecialKind.NONE);
    public static final ShopOffer LADDER = new ShopOffer(
            "ladder", "Ladder", "Useful to save cats stuck in trees and clutch falls.",
            Items.LADDER, 8, Currency.IRON, 4, SpecialKind.NONE);
    public static final ShopOffer OBSIDIAN = new ShopOffer(
            "obsidian", "Obsidian", "Extreme protection for your bed.",
            Items.OBSIDIAN, 4, Currency.EMERALD, 4, SpecialKind.NONE);

    public static final ShopOffer STONE_SWORD = new ShopOffer(
            "stone_sword", "Stone Sword", "Replaces your wooden sword.",
            Items.STONE_SWORD, 1, Currency.IRON, 10, SpecialKind.SWORD);
    public static final ShopOffer IRON_SWORD = new ShopOffer(
            "iron_sword", "Iron Sword", "Strong melee blade.",
            Items.IRON_SWORD, 1, Currency.GOLD, 7, SpecialKind.SWORD);
    public static final ShopOffer DIAMOND_SWORD = new ShopOffer(
            "diamond_sword", "Diamond Sword", "Top-tier melee damage.",
            Items.DIAMOND_SWORD, 1, Currency.EMERALD, 4, SpecialKind.SWORD);
    public static final ShopOffer KB_STICK = new ShopOffer(
            "kb_stick", "Stick (Knockback I)", "Purple-grip Knockback I stick — send enemies flying into the void!",
            Items.STICK, 1, Currency.IRON, 80, SpecialKind.KNOCKBACK_STICK);
    public static final ShopOffer KB_STICK_2 = new ShopOffer(
            "kb_stick_2", "Stick (Knockback II)", "Yellow-band Knockback II stick — heavy knockback punch!",
            Items.STICK, 1, Currency.GOLD, 20, SpecialKind.KNOCKBACK_STICK_2);

    public static final ShopOffer CHAIN_ARMOR = new ShopOffer(
            "chain_armor", "Permanent Chainmail Armor", "Chainmail leggings & boots that persist on respawn.",
            Items.CHAINMAIL_BOOTS, 1, Currency.IRON, 30, SpecialKind.ARMOR_CHAIN);
    public static final ShopOffer IRON_ARMOR = new ShopOffer(
            "iron_armor", "Permanent Iron Armor", "Iron leggings & boots that persist on respawn.",
            Items.IRON_BOOTS, 1, Currency.GOLD, 12, SpecialKind.ARMOR_IRON);
    public static final ShopOffer DIAMOND_ARMOR = new ShopOffer(
            "diamond_armor", "Permanent Diamond Armor", "Diamond leggings & boots that persist on respawn.",
            Items.DIAMOND_BOOTS, 1, Currency.EMERALD, 6, SpecialKind.ARMOR_DIAMOND);

    public static final ShopOffer SHEARS = new ShopOffer(
            "shears", "Permanent Shears", "Instantly slice through wool. Never lost on death.",
            Items.SHEARS, 1, Currency.IRON, 20, SpecialKind.PERMANENT_SHEARS);
    public static final ShopOffer PICKAXE = new ShopOffer(
            "pickaxe", "Upgradeable Pickaxe", "Upgrades Wood -> Iron -> Gold -> Diamond (downgrades 1 tier on death).",
            Items.WOODEN_PICKAXE, 1, Currency.IRON, 10, SpecialKind.UPGRADE_PICKAXE);
    public static final ShopOffer AXE = new ShopOffer(
            "axe", "Upgradeable Axe", "Upgrades Wood -> Stone -> Iron -> Diamond (downgrades 1 tier on death).",
            Items.WOODEN_AXE, 1, Currency.IRON, 10, SpecialKind.UPGRADE_AXE);

    public static final ShopOffer BOW = new ShopOffer(
            "bow", "Bow", "Classic ranged bow.",
            Items.BOW, 1, Currency.GOLD, 12, SpecialKind.NONE);
    public static final ShopOffer BOW_POWER = new ShopOffer(
            "bow_power", "Bow (Power I)", "Higher arrow damage.",
            Items.BOW, 1, Currency.GOLD, 20, SpecialKind.BOW_POWER);
    public static final ShopOffer BOW_PUNCH = new ShopOffer(
            "bow_punch", "Bow (Power I, Punch I)", "Heavy ranged knockback.",
            Items.BOW, 1, Currency.EMERALD, 6, SpecialKind.BOW_PUNCH);
    public static final ShopOffer ARROWS = new ShopOffer(
            "arrows", "Arrow", "Ammo for your bow.",
            Items.ARROW, 6, Currency.GOLD, 2, SpecialKind.NONE);

    public static final ShopOffer SPEED_POT = new ShopOffer(
            "speed_pot", "Speed II Potion (45s)", "Sprint faster across bridges and PvP.",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_SPEED);
    public static final ShopOffer JUMP_POT = new ShopOffer(
            "jump_pot", "Jump V Potion (45s)", "Leap over bed defenses with ease.",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_JUMP);
    public static final ShopOffer INVIS_POT = new ShopOffer(
            "invis_pot", "Invisibility Potion (30s)", "Sneak up unseen — hides your body AND worn armor too!",
            Items.POTION, 1, Currency.EMERALD, 2, SpecialKind.POTION_INVIS);

    public static final ShopOffer GOLDEN_APPLE = new ShopOffer(
            "golden_apple", "Golden Apple", "Well-rounded healing in PvP.",
            Items.GOLDEN_APPLE, 1, Currency.GOLD, 3, SpecialKind.NONE);
    public static final ShopOffer FIREBALL = new ShopOffer(
            "fireball", "Fireball", "Right-click to launch! Deals knockback & damage to everyone; breaks wool/wood.",
            Items.FIRE_CHARGE, 1, Currency.IRON, 40, SpecialKind.FIREBALL);
    public static final ShopOffer TNT = new ShopOffer(
            "tnt", "TNT", "Instantly ignites on placement to blast bed defenses!",
            Items.TNT, 1, Currency.GOLD, 4, SpecialKind.NONE);
    public static final ShopOffer ENDER_PEARL = new ShopOffer(
            "ender_pearl", "Ender Pearl", "The fastest way to invade enemy bases.",
            Items.ENDER_PEARL, 1, Currency.EMERALD, 4, SpecialKind.NONE);
    public static final ShopOffer BRIDGE_EGG = new ShopOffer(
            "bridge_egg", "Bridge Egg", "Throw to build a continuous 2-wide team wool bridge every tick in mid-air!",
            Items.EGG, 1, Currency.EMERALD, 1, SpecialKind.BRIDGE_EGG);
    public static final ShopOffer WATER_BUCKET = new ShopOffer(
            "water_bucket", "Water Bucket", "Break falls or slow down enemies.",
            Items.WATER_BUCKET, 1, Currency.GOLD, 3, SpecialKind.NONE);
    public static final ShopOffer POPUP_TOWER = new ShopOffer(
            "popup_tower", "Compact Pop-Up Tower", "Place to rapidly erect a team-wool sniper tower with an interior ladder!",
            Items.CHEST, 1, Currency.IRON, 24, SpecialKind.POPUP_TOWER);
    public static final ShopOffer BEDBUG = new ShopOffer(
            "bedbug", "Bedbug", "Throw to spawn a team-loyal Silverfish that hunts enemies and auto-dies after 15s!",
            Items.SNOWBALL, 1, Currency.IRON, 40, SpecialKind.BEDBUG);
    public static final ShopOffer DREAM_DEFENDER = new ShopOffer(
            "dream_defender", "Dream Defender", "Place to summon a team-loyal Iron Golem that defends your base for 120s!",
            Items.IRON_GOLEM_SPAWN_EGG, 1, Currency.IRON, 120, SpecialKind.DREAM_DEFENDER);
    public static final ShopOffer MAGIC_MILK = new ShopOffer(
            "magic_milk", "Magic Milk", "Drink to avoid triggering enemy base traps for 30s (keeps your potion buffs!).",
            Items.MILK_BUCKET, 1, Currency.GOLD, 4, SpecialKind.MAGIC_MILK);
    public static final ShopOffer SPONGE = new ShopOffer(
            "sponge", "Sponge", "Place to instantly dry enemy water defenses with a steam burst!",
            Items.SPONGE, 4, Currency.GOLD, 3, SpecialKind.SPONGE);

    // --- Finlandia Special Shop Offers (Custom Non-Hypixel Items — ONLY in ★ Special Tab!) ---

    public static final ShopOffer WIND_CHARGE = new ShopOffer(
            "wind_charge", "Wind Charge", "Blast yourself into the sky or launch enemies off bridges!",
            Items.WIND_CHARGE, 16, Currency.GOLD, 6, SpecialKind.NONE);
    public static final ShopOffer LUNGE_SPEAR = new ShopOffer(
            "lunge_spear", "Lunge Spear (Lunge III, Sharp III)", "Wooden Spear with 3 Lunges (3 max durability) and ZERO hunger cost!",
            Items.WOODEN_SPEAR, 1, Currency.GOLD, 10, SpecialKind.LUNGE_SPEAR);
    public static final ShopOffer BLAZE_ROD = new ShopOffer(
            "blaze_rod", "Fire Stick", "Scorching melee stick enchanted with Fire Aspect III!",
            Items.BLAZE_ROD, 1, Currency.GOLD, 8, SpecialKind.FIRE_BLAZE_ROD);
    public static final ShopOffer MACE = new ShopOffer(
            "mace", "Mace (1 Durability)", "Devastating 1-hit aerial smash weapon! Breaks after 1 use.",
            Items.MACE, 1, Currency.EMERALD, 1, SpecialKind.MACE);
    public static final ShopOffer TRIDENT = new ShopOffer(
            "trident", "Trident (Loyalty I)", "Throw it at enemies and watch it fly right back to your hand!",
            Items.TRIDENT, 1, Currency.EMERALD, 6, SpecialKind.TRIDENT_LOYALTY);
    public static final ShopOffer LIGHTNING_ARROW = new ShopOffer(
            "lightning_arrow", "Lightning Arrow", "Spectral Arrow that calls down a lightning strike wherever it lands!",
            Items.SPECTRAL_ARROW, 3, Currency.EMERALD, 1, SpecialKind.LIGHTNING_ARROW);
    public static final ShopOffer STRENGTH_POT = new ShopOffer(
            "strength_pot", "Berserk Potion", "5s Strength III, Regeneration & Speed II — deals Instant Damage II on drink!",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_STRENGTH);
    public static final ShopOffer DECAY_GRATE = new ShopOffer(
            "decay_grate", "Decay Grate", "Rapidly oxidizes, briefly pauses, then cracks & vanishes in ~3.7s!",
            Items.COPPER_GRATE.weathering().unaffected(), 8, Currency.GOLD, 2, SpecialKind.DECAY_GRATE);
    public static final ShopOffer SONIC_BOOM = new ShopOffer(
            "sonic_boom", "Sonic Boom", "1-use Warden's Heart (20s cooldown)! Zooms in 1s, then blasts 20 blocks (7 hearts, pierces armor, huge KB, hits teammates — stops at walls!).",
            Items.ECHO_SHARD, 1, Currency.EMERALD, 4, SpecialKind.SONIC_BOOM);
    public static final ShopOffer SLAP_FISH = new ShopOffer(
            "slap_fish", "Slap Fish", "7-durability Knockback IV fish! Sends enemies flying on every slap.",
            Items.COD, 1, Currency.EMERALD, 3, SpecialKind.SLAP_FISH);
    public static final ShopOffer PLAYER_FINDER = new ShopOffer(
            "player_finder", "Player Finder", "Tracks enemy players (never teammates or yourself) with their face on the compass! Right-click to swap target.",
            Items.COMPASS, 1, Currency.EMERALD, 3, SpecialKind.PLAYER_FINDER);
    public static final ShopOffer VOID_TOTEM = new ShopOffer(
            "void_totem", "Void Totem", "Saves you when knocked into the void! Teleports you back to your base with 1s Blindness & 3 Hearts HP.",
            Items.TOTEM_OF_UNDYING, 1, Currency.EMERALD, 2, SpecialKind.VOID_TOTEM);
    public static final ShopOffer FROZEN_FIREBALL = new ShopOffer(
            "frozen_fireball", "Frozen Fireball", "Turns blast blocks into fragile insta-mine ice that cracks when walked on! Inflicts Slowness II for 3s.",
            Items.FIRE_CHARGE, 1, Currency.DIAMOND, 2, SpecialKind.FROZEN_FIREBALL,
            Items.FIRE_CHARGE, 1, "Fireball");
    public static final ShopOffer TURRET = new ShopOffer(
            "turret", "Skeleton Turret", "Places a stationary Iron-Helmet Skeleton that shoots enemies 2x slower for 40s!",
            Items.SKELETON_SKULL, 1, Currency.GOLD, 5, SpecialKind.TURRET);
    public static final ShopOffer RIDE_PEARL = new ShopOffer(
            "ride_pearl", "Ride Pearl", "Ride your Ender Pearl through the air while it flies with ZERO Ender Pearl damage!",
            Items.ENDER_PEARL, 1, Currency.DIAMOND, 1, SpecialKind.RIDE_PEARL,
            Items.ENDER_PEARL, 1, "Ender Pearl");

    public static List<ShopOffer> getOffersForTab(ShopTab tab) {
        return switch (tab) {
            case QUICK_BUY -> List.of(
                    WOOL, OAK_PLANKS, END_STONE,
                    STONE_SWORD, IRON_SWORD, KB_STICK,
                    CHAIN_ARMOR, IRON_ARMOR,
                    SHEARS, PICKAXE, AXE,
                    GOLDEN_APPLE, FIREBALL, TNT, BRIDGE_EGG
            );
            case BLOCKS -> List.of(WOOL, TERRACOTTA, BLAST_GLASS, END_STONE, LADDER, OAK_PLANKS, OBSIDIAN);
            case MELEE -> List.of(STONE_SWORD, IRON_SWORD, DIAMOND_SWORD, KB_STICK, KB_STICK_2);
            case ARMOR -> List.of(CHAIN_ARMOR, IRON_ARMOR, DIAMOND_ARMOR);
            case TOOLS -> List.of(SHEARS, PICKAXE, AXE);
            case RANGED -> List.of(BOW, BOW_POWER, BOW_PUNCH, ARROWS);
            case POTIONS -> List.of(SPEED_POT, JUMP_POT, INVIS_POT);
            case UTILITY -> List.of(
                    GOLDEN_APPLE, FIREBALL, TNT, ENDER_PEARL, BRIDGE_EGG, WATER_BUCKET,
                    POPUP_TOWER, BEDBUG, DREAM_DEFENDER, MAGIC_MILK, SPONGE
            );
            case SPECIAL -> List.of(
                    WIND_CHARGE, LUNGE_SPEAR, BLAZE_ROD, MACE,
                    TRIDENT, LIGHTNING_ARROW, STRENGTH_POT, DECAY_GRATE,
                    KB_STICK_2, SONIC_BOOM, SLAP_FISH, PLAYER_FINDER,
                    VOID_TOTEM, FROZEN_FIREBALL, TURRET, RIDE_PEARL
            );
        };
    }

    // --- Dynamic Tier Helpers for Pickaxe & Axe ---

    public record ToolTierSpec(String name, Item item, Currency currency, int cost, int efficiencyLevel) {}

    public static Optional<ToolTierSpec> nextPickaxeSpec(int currentTier) {
        return switch (currentTier) {
            case 0 -> Optional.of(new ToolTierSpec("Wooden Pickaxe (Eff I)", Items.WOODEN_PICKAXE, Currency.IRON, 10, 1));
            case 1 -> Optional.of(new ToolTierSpec("Iron Pickaxe (Eff II)", Items.IRON_PICKAXE, Currency.IRON, 10, 2));
            case 2 -> Optional.of(new ToolTierSpec("Golden Pickaxe (Eff III)", Items.GOLDEN_PICKAXE, Currency.GOLD, 3, 3));
            case 3 -> Optional.of(new ToolTierSpec("Diamond Pickaxe (Eff III)", Items.DIAMOND_PICKAXE, Currency.GOLD, 6, 3));
            default -> Optional.empty();
        };
    }

    public static Optional<ToolTierSpec> nextAxeSpec(int currentTier) {
        return switch (currentTier) {
            case 0 -> Optional.of(new ToolTierSpec("Wooden Axe (Eff I)", Items.WOODEN_AXE, Currency.IRON, 10, 1));
            case 1 -> Optional.of(new ToolTierSpec("Stone Axe (Eff I)", Items.STONE_AXE, Currency.IRON, 10, 1));
            case 2 -> Optional.of(new ToolTierSpec("Iron Axe (Eff II)", Items.IRON_AXE, Currency.GOLD, 3, 2));
            case 3 -> Optional.of(new ToolTierSpec("Diamond Axe (Eff III)", Items.DIAMOND_AXE, Currency.GOLD, 6, 3));
            default -> Optional.empty();
        };
    }

    public static ItemStack createPotionStack(SpecialKind kind) {
        ItemStack stack = new ItemStack(Items.POTION, 1);
        PotionContents contents = switch (kind) {
            case POTION_SPEED -> new PotionContents(
                    Optional.empty(),
                    Optional.of(0x7CAFC6),
                    List.of(new MobEffectInstance(MobEffects.SPEED, 45 * 20, 1)),
                    Optional.empty()
            );
            case POTION_JUMP -> new PotionContents(
                    Optional.empty(),
                    Optional.of(0x22FF4C),
                    List.of(new MobEffectInstance(MobEffects.JUMP_BOOST, 45 * 20, 4)),
                    Optional.empty()
            );
            case POTION_INVIS -> new PotionContents(
                    Optional.empty(),
                    Optional.of(0xF6F6F6),
                    List.of(new MobEffectInstance(MobEffects.INVISIBILITY, 30 * 20, 0)),
                    Optional.empty()
            );
            case POTION_STRENGTH -> new PotionContents(
                    Optional.empty(),
                    Optional.of(0xFFC700), // Authentic vanilla Strength Potion liquid color!
                    List.of(
                            new MobEffectInstance(MobEffects.STRENGTH, 5 * 20, 2),       // Strength III (5s)
                            new MobEffectInstance(MobEffects.REGENERATION, 5 * 20, 0),   // Regeneration I (5s)
                            new MobEffectInstance(MobEffects.SPEED, 5 * 20, 1),          // Speed II (5s)
                            new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 1)       // Instant Damage II (berserk trade-off!)
                    ),
                    Optional.empty()
            );
            default -> PotionContents.EMPTY;
        };
        stack.set(DataComponents.POTION_CONTENTS, contents);
        if (kind == SpecialKind.POTION_STRENGTH) {
            // Custom golden-cork Berserk Potion sprite based directly on vanilla potion.png + potion_overlay.png!
            stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("strength_potion"));
        }
        return stack;
    }

    public static final String BW_ITEM_TAG = "finlandia_bw_item";
    public static final String ID_LIGHTNING_ARROW = "lightning_arrow";
    public static final String ID_DECAY_GRATE = "decay_grate";
    public static final String ID_SONIC_BOOM = "sonic_boom";
    public static final String ID_PLAYER_FINDER = "player_finder";
    public static final String ID_BRIDGE_EGG = "bridge_egg";
    public static final String SHOP_COST_TAG = "finlandia_shop_cost";
    public static final String SHOP_CURRENCY_TAG = "finlandia_shop_currency";
    public static final String SHOP_EXTRA_COST_TAG = "finlandia_shop_extra_cost";
    public static final String SHOP_EXTRA_ITEM_TAG = "finlandia_shop_extra_item";

    /**
     * Tags a GUI display icon with its shop cost &amp; currency so the client draws a crisp
     * black-outlined mini currency icon + cost number in the icon corner (never attached to purchased items).
     */
    public static void tagShopCostBadge(ItemStack displayStack, Currency currency, int cost) {
        tagShopCostBadge(displayStack, currency, cost, null, 0);
    }

    /**
     * Tags a GUI display icon with its primary shop cost &amp; currency plus an optional secondary
     * ingredient icon + amount (e.g. {@code 1 Fireball + 2 Diamonds}, {@code 1 Ender Pearl + 1 Diamond}).
     */
    public static void tagShopCostBadge(
            ItemStack displayStack,
            Currency currency,
            int cost,
            Item extraCostItem,
            int extraCostAmount
    ) {
        if (displayStack == null || displayStack.isEmpty() || currency == null || cost <= 0) {
            return;
        }
        CompoundTag tag = displayStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(SHOP_COST_TAG, cost);
        tag.putString(SHOP_CURRENCY_TAG, currency.name().toLowerCase(java.util.Locale.ROOT));
        if (extraCostItem != null && extraCostAmount > 0) {
            tag.putInt(SHOP_EXTRA_COST_TAG, extraCostAmount);
            tag.putString(SHOP_EXTRA_ITEM_TAG,
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(extraCostItem).toString());
        }
        CustomData.set(DataComponents.CUSTOM_DATA, displayStack, tag);
    }

    /**
     * Creates a shop preview stack for Knockback Stick I (purple grip) or II (yellow band)
     * with enchanted glint and its custom banded pixel-art model.
     */
    public static ItemStack createKnockbackStickPreview(int level) {
        int clamped = Math.max(1, Math.min(2, level));
        ItemStack stick = new ItemStack(Items.STICK, 1);
        stick.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("kb_stick_" + clamped));
        stick.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stick;
    }

    /**
     * Creates a purchased Knockback Stick (I = purple grip, II = yellow band)
     * with real Knockback I/II enchantment and custom banded pixel-art model.
     */
    public static ItemStack createKnockbackStick(ServerPlayer player, int level) {
        int clamped = Math.max(1, Math.min(2, level));
        ItemStack stick = createKnockbackStickPreview(clamped);
        ChatFormatting color = clamped == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD;
        String roman = clamped == 1 ? "I" : "II";
        stick.set(DataComponents.CUSTOM_NAME, Component.literal("Knockback Stick " + roman)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        tryEnchant(player, stick, Enchantments.KNOCKBACK, clamped);
        return stick;
    }

    /**
     * Creates the custom Bed Wars Lunge Spear: Wooden Spear with Lunge III, Sharpness III,
     * and a strict max durability of 3 (3 lunges total) with zero hunger cost in Bed Wars.
     */
    public static ItemStack createLungeSpear(ServerPlayer player) {
        ItemStack spear = new ItemStack(Items.WOODEN_SPEAR, 1);
        spear.set(DataComponents.CUSTOM_NAME,
                Component.literal("Lunge Spear").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        spear.set(DataComponents.MAX_DAMAGE, 3);
        spear.set(DataComponents.DAMAGE, 0);
        tryEnchant(player, spear, Enchantments.LUNGE, 3);
        tryEnchant(player, spear, Enchantments.SHARPNESS, 3);
        spear.set(DataComponents.LORE,
                new ItemLore(List.of(
                        Component.literal("Wooden Spear • Lunge III • Sharpness III")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Max Durability: 3 (3 Lunges)")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Uses NO hunger in Bed Wars!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN))
                )));
        return spear;
    }

    /**
     * Creates the custom Bed Wars Fire Stick (Blaze Rod enchanted with Fire Aspect III, named "Fire Stick").
     */
    public static ItemStack createFireBlazeRod(ServerPlayer player) {
        ItemStack rod = new ItemStack(Items.BLAZE_ROD, 1);
        rod.set(DataComponents.CUSTOM_NAME,
                Component.literal("Fire Stick").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        tryEnchant(player, rod, Enchantments.FIRE_ASPECT, 3);
        rod.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Fire Aspect III • Sets enemies ablaze!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return rod;
    }

    /**
     * Creates the custom Bed Wars Mace: strict max durability of 1 (breaks cleanly after 1 smash hit!).
     */
    public static ItemStack createMace() {
        ItemStack mace = new ItemStack(Items.MACE, 1);
        mace.set(DataComponents.CUSTOM_NAME,
                Component.literal("Mace").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        mace.set(DataComponents.MAX_DAMAGE, 1);
        mace.set(DataComponents.DAMAGE, 0);
        mace.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("1-Use Aerial Smash Weapon")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Max Durability: 1 (Breaks after 1 hit!)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return mace;
    }

    /**
     * Creates the custom Bed Wars Trident: unbreakable Trident enchanted with Loyalty I.
     */
    public static ItemStack createLoyaltyTrident(ServerPlayer player) {
        ItemStack trident = new ItemStack(Items.TRIDENT, 1);
        trident.set(DataComponents.CUSTOM_NAME,
                Component.literal("Trident").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        trident.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        tryEnchant(player, trident, Enchantments.LOYALTY, 1);
        trident.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Loyalty I • Returns to your hand!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        return trident;
    }

    /**
     * Creates a stack of Bed Wars Lightning Arrows (Spectral Arrows named {@code Lightning Arrow}
     * tagged so {@code BedWarsLightningArrowMixin} strikes lightning wherever they land).
     */
    public static ItemStack createLightningArrows(int amount) {
        ItemStack arrows = new ItemStack(Items.SPECTRAL_ARROW, Math.max(1, amount));
        arrows.set(DataComponents.CUSTOM_NAME,
                Component.literal("Lightning Arrow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        arrows.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        arrows.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Spectral Arrow • Strikes lightning wherever it lands!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_LIGHTNING_ARROW);
        CustomData.set(DataComponents.CUSTOM_DATA, arrows, tag);
        return arrows;
    }

    /**
     * Creates a stack of Bed Wars Decay Grates (copper grates named {@code Decay Grate} that oxidize
     * every 1s, pause 1s when fully oxidized, then crack &amp; vanish 3x faster!).
     */
    public static ItemStack createDecayGrates(int amount) {
        ItemStack grates = new ItemStack(Items.COPPER_GRATE.weathering().unaffected(), Math.max(1, amount));
        grates.set(DataComponents.CUSTOM_NAME,
                Component.literal("Decay Grate").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        grates.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Temporary grate • Rapid oxidation")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Brief pause, then cracks & vanishes (~3.7s)!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_DECAY_GRATE);
        CustomData.set(DataComponents.CUSTOM_DATA, grates, tag);
        return grates;
    }

    /**
     * Creates the shop preview icon for the Sonic Boom ability (Warden's Heart custom sprite).
     */
    public static ItemStack createSonicBoomPreview() {
        ItemStack stack = new ItemStack(Items.ECHO_SHARD, 1);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("sonic_boom"));
        return stack;
    }

    /**
     * Creates the 1-use Bed Wars Sonic Boom item (Warden's Heart custom sprite, 4 Emeralds, 20s cooldown):
     * right-click to zoom in with Slowness for 1s, then fire a 20-block Warden Sonic Boom
     * dealing 7 hearts (armor-piercing) + massive knockback (hits enemies AND teammates!).
     */
    public static ItemStack createSonicBoom() {
        ItemStack heart = createSonicBoomPreview();
        heart.set(DataComponents.CUSTOM_NAME,
                Component.literal("Sonic Boom").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        heart.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("1-Use Warden's Heart • 20 Block Range • 20s Cooldown")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Right-click: Slowness camera zoom + 1s charge")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("7 Hearts (Pierces Armor) + Massive Knockback")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Hits enemies & teammates • Stops at walls!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_SONIC_BOOM);
        CustomData.set(DataComponents.CUSTOM_DATA, heart, tag);
        return heart;
    }

    /**
     * Creates a Bed Wars {@code Bridge Egg} (1 Emerald): throws an egg that lays a continuous
     * gap-free 2-wide team-colored wool bridge on every single flight tick!
     */
    public static ItemStack createBridgeEgg() {
        ItemStack egg = new ItemStack(Items.EGG, 1);
        egg.set(DataComponents.CUSTOM_NAME,
                Component.literal("Bridge Egg").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        egg.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        egg.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to throw!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Builds a gap-free 2-wide team wool bridge every tick!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_BRIDGE_EGG);
        CustomData.set(DataComponents.CUSTOM_DATA, egg, tag);
        return egg;
    }

    /**
     * Creates the custom Bed Wars Slap Fish: a 7-durability un-eatable Cod enchanted with
     * Knockback IV and a {@link net.minecraft.world.item.component.Weapon} component so every
     * melee slap consumes 1 durability and shatters cleanly on hit #7.
     */
    public static ItemStack createSlapFish(ServerPlayer player) {
        ItemStack fish = new ItemStack(Items.COD, 1);
        fish.remove(DataComponents.FOOD);
        fish.remove(DataComponents.CONSUMABLE);
        fish.set(DataComponents.MAX_STACK_SIZE, 1);
        fish.set(DataComponents.MAX_DAMAGE, 7);
        fish.set(DataComponents.DAMAGE, 0);
        fish.set(DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(1));
        fish.set(DataComponents.CUSTOM_NAME,
                Component.literal("Slap Fish").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        tryEnchant(player, fish, Enchantments.KNOCKBACK, 4);
        fish.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Knockback IV • 7 Durability")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Sends enemies flying on slap!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Breaks after 7 hits.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return fish;
    }

    /**
     * Creates a shop preview stack for the {@code Player Finder} compass infused with Steve's face.
     */
    public static ItemStack createPlayerFinderPreview() {
        ItemStack compass = new ItemStack(Items.COMPASS, 1);
        compass.set(DataComponents.MAX_STACK_SIZE, 1);
        compass.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("player_finder"));
        return compass;
    }

    /**
     * Creates a purchased Bed Wars {@code Player Finder} compass: tracks only alive enemies
     * (never teammates or yourself), swaps target on right-click, spins its 32-frame needle via
     * {@link DataComponents#LODESTONE_TRACKER}, and patches the enemy's live skin face onto the compass!
     */
    public static ItemStack createPlayerFinder() {
        ItemStack compass = createPlayerFinderPreview();
        compass.set(DataComponents.CUSTOM_NAME,
                Component.literal("Player Finder").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        compass.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Enemy-Only Skin Compass")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal("Right-click to cycle enemy targets!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Never tracks teammates or yourself.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_PLAYER_FINDER);
        CustomData.set(DataComponents.CUSTOM_DATA, compass, tag);
        return compass;
    }

    public static final String ID_POPUP_TOWER = "popup_tower";
    public static final String ID_BEDBUG = "bedbug";
    public static final String ID_DREAM_DEFENDER = "dream_defender";
    public static final String ID_MAGIC_MILK = "magic_milk";
    public static final String ID_SPONGE = "sponge";
    public static final String ID_VOID_TOTEM = "void_totem";
    public static final String ID_FROZEN_FIREBALL = "frozen_fireball";
    public static final String ID_TURRET = "turret";
    public static final String ID_RIDE_PEARL = "ride_pearl";

    public static ItemStack createPopUpTower() {
        ItemStack stack = new ItemStack(Items.CHEST, 1);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Compact Pop-Up Tower").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click a block to erect!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Builds a team-wool sniper tower with an interior ladder.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_POPUP_TOWER);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createBedbug() {
        ItemStack stack = new ItemStack(Items.SNOWBALL, 1);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Bedbug").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to throw!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Spawns a team Silverfish that hunts enemies (15s lifetime).")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_BEDBUG);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createDreamDefender() {
        ItemStack stack = new ItemStack(Items.IRON_GOLEM_SPAWN_EGG, 1);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Dream Defender").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to summon!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Team-loyal Iron Golem that hunts enemies (120s lifetime).")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_DREAM_DEFENDER);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createMagicMilk() {
        ItemStack stack = new ItemStack(Items.MILK_BUCKET, 1);
        stack.remove(DataComponents.USE_REMAINDER);
        stack.set(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.DEFAULT_DRINK);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Magic Milk").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Drink for 30s of Trap Immunity!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Never clears your Speed, Jump, or Invis buffs.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_MAGIC_MILK);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createSponges(int amount) {
        ItemStack stack = new ItemStack(Items.SPONGE, Math.max(1, amount));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Sponge").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Place to instantly dry enemy water!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Vanishes cleanly with a steam burst.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_SPONGE);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createVoidTotemPreview() {
        ItemStack stack = new ItemStack(Items.TOTEM_OF_UNDYING, 1);
        stack.remove(DataComponents.DEATH_PROTECTION);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("void_totem"));
        return stack;
    }

    public static ItemStack createVoidTotem() {
        ItemStack stack = createVoidTotemPreview();
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Void Totem").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Keep anywhere in your inventory!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal("When knocked into the void: teleports you to base")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("with 1s Blindness & sets HP to 3 Hearts!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_VOID_TOTEM);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createFrozenFireballPreview() {
        ItemStack stack = new ItemStack(Items.FIRE_CHARGE, 1);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("frozen_fireball"));
        return stack;
    }

    public static ItemStack createFrozenFireball() {
        ItemStack stack = createFrozenFireballPreview();
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Frozen Fireball").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to launch an icy blast!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Turns blocks into fragile insta-mine ice that cracks when walked on.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Inflicts Slowness II for 3 seconds!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_FROZEN_FIREBALL);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createTurret() {
        ItemStack stack = new ItemStack(Items.SKELETON_SKULL, 1);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Skeleton Turret").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click a block to deploy!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Stationary Iron-Helmet Skeleton • Shoots enemies 2x slower")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Lasts 40 seconds.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_TURRET);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createRidePearlPreview() {
        ItemStack stack = new ItemStack(Items.ENDER_PEARL, 1);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("ride_pearl"));
        return stack;
    }

    public static ItemStack createRidePearl() {
        ItemStack stack = createRidePearlPreview();
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Ride Pearl").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to throw and ride it through the air!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Takes ZERO Ender Pearl damage on landing!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_RIDE_PEARL);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static boolean isLightningArrow(ItemStack stack) {
        return ID_LIGHTNING_ARROW.equals(getCustomTag(stack));
    }

    public static boolean isDecayGrate(ItemStack stack) {
        return ID_DECAY_GRATE.equals(getCustomTag(stack));
    }

    public static boolean isSonicBoom(ItemStack stack) {
        return ID_SONIC_BOOM.equals(getCustomTag(stack));
    }

    public static boolean isPlayerFinder(ItemStack stack) {
        return ID_PLAYER_FINDER.equals(getCustomTag(stack));
    }

    public static boolean isBridgeEgg(ItemStack stack) {
        return ID_BRIDGE_EGG.equals(getCustomTag(stack));
    }

    public static boolean isPopUpTower(ItemStack stack) {
        return ID_POPUP_TOWER.equals(getCustomTag(stack));
    }

    public static boolean isBedbug(ItemStack stack) {
        return ID_BEDBUG.equals(getCustomTag(stack));
    }

    public static boolean isDreamDefender(ItemStack stack) {
        return ID_DREAM_DEFENDER.equals(getCustomTag(stack));
    }

    public static boolean isMagicMilk(ItemStack stack) {
        return ID_MAGIC_MILK.equals(getCustomTag(stack));
    }

    public static boolean isSponge(ItemStack stack) {
        return ID_SPONGE.equals(getCustomTag(stack));
    }

    public static boolean isVoidTotem(ItemStack stack) {
        return ID_VOID_TOTEM.equals(getCustomTag(stack));
    }

    public static boolean isFrozenFireball(ItemStack stack) {
        return ID_FROZEN_FIREBALL.equals(getCustomTag(stack));
    }

    public static boolean isTurret(ItemStack stack) {
        return ID_TURRET.equals(getCustomTag(stack));
    }

    public static boolean isRidePearl(ItemStack stack) {
        return ID_RIDE_PEARL.equals(getCustomTag(stack));
    }

    private static String getCustomTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return "";
        }
        return data.copyTag().getStringOr(BW_ITEM_TAG, "");
    }

    public static void tryEnchant(ServerPlayer player, ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key, int level) {
        if (level <= 0) {
            return;
        }
        Optional<Holder.Reference<Enchantment>> holder = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(key);
        holder.ifPresent(h -> stack.enchant(h, level));
    }

    private static String formatCurrencyAmount(Currency currency, int cost) {
        String name = currency.getDisplayName();
        if (cost == 1 && name.endsWith("s")) {
            name = name.substring(0, name.length() - 1);
        }
        return cost + " " + name;
    }

    public static Component formatCostLine(Currency currency, int cost) {
        return Component.literal("Cost: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(formatCurrencyAmount(currency, cost)).withStyle(currency.getColor()));
    }

    public static Component formatDualCostLine(ShopOffer offer) {
        if (!offer.hasExtraCost()) {
            return formatCostLine(offer.currency(), offer.cost());
        }
        return Component.literal("Cost: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(offer.extraCostAmount() + " " + offer.extraCostLabel()).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" + ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(formatCurrencyAmount(offer.currency(), offer.cost())).withStyle(offer.currency().getColor()));
    }

    /**
     * Wraps a tooltip description cleanly into stacked multi-line layers so no shop or upgrade
     * tooltip ever stretches across the screen.
     */
    public static List<String> wrapDescription(String text, int maxLineLength) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        int limit = Math.max(16, maxLineLength);
        List<String> lines = new java.util.ArrayList<>();
        for (String paragraph : text.split("\n")) {
            String[] words = paragraph.trim().split("\\s+");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                if (word.isEmpty()) {
                    continue;
                }
                if (current.isEmpty()) {
                    current.append(word);
                } else if (current.length() + 1 + word.length() <= limit) {
                    current.append(' ').append(word);
                } else {
                    lines.add(current.toString());
                    current.setLength(0);
                    current.append(word);
                }
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
            }
        }
        return lines;
    }
}
