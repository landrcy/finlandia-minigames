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
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.LinkedHashSet;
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
        NETHERITE_SWORD,
        KNOCKBACK_STICK,
        KNOCKBACK_STICK_2,
        ARMOR_CHAIN,
        ARMOR_IRON,
        ARMOR_DIAMOND,
        ARMOR_NETHERITE,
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
        RIDE_PEARL,
        MASTER_TOOL,
        ELECTRIC_FENCE,
        BRAMBLE_BRICK,
        AEGIS_BLOCK,
        BOUNCY_BALL,
        BOUNCY_BRIDGE_EGG
    }

    /**
     * One required ingredient or currency in a {@link ShopOffer} recipe (e.g. {@code 4 Gold},
     * {@code 12 End Stone}, {@code 2 Bridge Eggs}, {@code 2 Bouncy Balls}).
     */
    public record CostEntry(
            Item item,
            int amount,
            String label,
            ChatFormatting color,
            String badgeKey,
            String requiredCustomTag
    ) {
        public static CostEntry ofCurrency(Currency currency, int amount) {
            return new CostEntry(
                    currency.getItem(),
                    amount,
                    currency.getDisplayName(),
                    currency.getColor(),
                    currency.name().toLowerCase(java.util.Locale.ROOT),
                    null
            );
        }

        public static CostEntry ofItem(Item item, int amount, String label, ChatFormatting color) {
            return new CostEntry(item, amount, label, color, null, null);
        }

        public static CostEntry ofCustom(Item item, int amount, String label, ChatFormatting color, String badgeKey, String customTag) {
            return new CostEntry(item, amount, label, color, badgeKey, customTag);
        }

        public String resolvedBadgeKey() {
            if (badgeKey != null && !badgeKey.isEmpty()) {
                return badgeKey;
            }
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
        }

        public boolean matches(ItemStack stack) {
            if (stack == null || stack.isEmpty()) {
                return false;
            }
            if (requiredCustomTag != null) {
                if (ID_BRIDGE_EGG.equals(requiredCustomTag)) {
                    return isBridgeEgg(stack) || (stack.is(Items.EGG) && !isBouncyBridgeEgg(stack));
                }
                return requiredCustomTag.equals(getCustomTag(stack));
            }
            if (!stack.is(item)) {
                return false;
            }
            if (item == Items.FIRE_CHARGE && isFrozenFireball(stack)) {
                return false;
            }
            if (item == Items.ENDER_PEARL && isRidePearl(stack)) {
                return false;
            }
            if (item == Items.SLIME_BALL && isBouncyBall(stack)) {
                return false;
            }
            if (item == Items.EGG && isBouncyBridgeEgg(stack)) {
                return false;
            }
            return true;
        }

        public int countIn(ServerPlayer player) {
            Inventory inv = player.getInventory();
            int total = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (matches(stack)) {
                    total += stack.getCount();
                }
            }
            return total;
        }

        public void consumeFrom(ServerPlayer player) {
            Inventory inv = player.getInventory();
            int remaining = amount;
            for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inv.getItem(i);
                if (matches(stack)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
        }

        public String formatDisplay() {
            String name = label;
            if (amount == 1 && name.endsWith("s") && !name.endsWith("ss")) {
                name = name.substring(0, name.length() - 1);
            }
            return amount + " " + name;
        }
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
            String extraCostLabel,
            List<CostEntry> costs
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
            this(id, name, description, icon, amount, currency, cost, special, null, 0, "",
                    List.of(CostEntry.ofCurrency(currency, cost)));
        }

        public ShopOffer(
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
            this(id, name, description, icon, amount, currency, cost, special,
                    extraCostItem, extraCostAmount, extraCostLabel,
                    extraCostItem != null && extraCostAmount > 0
                            ? List.of(
                                    CostEntry.ofCurrency(currency, cost),
                                    CostEntry.ofItem(extraCostItem, extraCostAmount, extraCostLabel, ChatFormatting.GOLD)
                            )
                            : List.of(CostEntry.ofCurrency(currency, cost)));
        }

        public static ShopOffer crafted(
                String id,
                String name,
                String description,
                Item icon,
                int amount,
                SpecialKind special,
                List<CostEntry> costs
        ) {
            CostEntry first = costs.get(0);
            Currency primaryCur = currencyForItem(first.item());
            CostEntry second = costs.size() >= 2 ? costs.get(1) : null;
            return new ShopOffer(
                    id, name, description, icon, amount,
                    primaryCur, first.amount(), special,
                    second != null ? second.item() : null,
                    second != null ? second.amount() : 0,
                    second != null ? second.label() : "",
                    List.copyOf(costs)
            );
        }

        private static Currency currencyForItem(Item item) {
            for (Currency c : Currency.values()) {
                if (c.getItem() == item) {
                    return c;
                }
            }
            return Currency.GOLD;
        }

        public boolean hasExtraCost() {
            return costs.size() > 1;
        }

        public int countExtraIn(ServerPlayer player) {
            if (costs.size() < 2) {
                return 0;
            }
            return costs.get(1).countIn(player);
        }

        public Optional<CostEntry> firstMissingCost(ServerPlayer player) {
            for (CostEntry entry : costs) {
                if (entry.countIn(player) < entry.amount()) {
                    return Optional.of(entry);
                }
            }
            return Optional.empty();
        }

        public boolean canAfford(ServerPlayer player) {
            return firstMissingCost(player).isEmpty();
        }

        public boolean consumeCost(ServerPlayer player) {
            if (!canAfford(player)) {
                return false;
            }
            for (CostEntry entry : costs) {
                entry.consumeFrom(player);
            }
            return true;
        }
    }

    // --- Item Shop Offers (Hypixel BedWars Standard Pricing) ---

    public static final ShopOffer WOOL = new ShopOffer(
            "wool", "Wool", "Great for bridging across islands. Matches your team color.",
            Items.WOOL.white(), 16, Currency.IRON, 4, SpecialKind.TEAM_WOOL);
    public static final ShopOffer LADDER = new ShopOffer(
            "ladder", "Ladder", "Useful to save cats stuck in trees and clutch falls.",
            Items.LADDER, 8, Currency.IRON, 4, SpecialKind.NONE);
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
    public static final ShopOffer OBSIDIAN = new ShopOffer(
            "obsidian", "Obsidian", "Extreme protection for your bed.",
            Items.OBSIDIAN, 4, Currency.EMERALD, 4, SpecialKind.NONE);

    // Special Finlandia Defense Blocks (live in ★ Special tab)
    public static final ShopOffer BRAMBLE_BRICK = ShopOffer.crafted(
            "bramble_brick", "Bramble Brick", "Thorny stone that slows rushers and tires whoever breaks it.",
            Items.MOSSY_STONE_BRICKS, 4, SpecialKind.BRAMBLE_BRICK,
            List.of(
                    CostEntry.ofItem(Items.OAK_PLANKS, 4, "Wood", ChatFormatting.GOLD),
                    CostEntry.ofItem(Items.LADDER, 8, "Ladders", ChatFormatting.YELLOW)
            ));
    public static final ShopOffer AEGIS_BLOCK = ShopOffer.crafted(
            "aegis_block", "Aegis Block", "Arcane ward stone that absorbs its first break or TNT blast.",
            Items.AMETHYST_BLOCK, 12, SpecialKind.AEGIS_BLOCK,
            List.of(
                    CostEntry.ofCurrency(Currency.GOLD, 4),
                    CostEntry.ofItem(Items.END_STONE, 12, "End Stone", ChatFormatting.YELLOW)
            ));
    public static final ShopOffer ELECTRIC_FENCE = ShopOffer.crafted(
            "electric_fence", "Electric Fence", "Glowing cyan bars that shock and knock back anyone who touches them.",
            Items.IRON_BARS, 3, SpecialKind.ELECTRIC_FENCE,
            List.of(
                    CostEntry.ofCurrency(Currency.GOLD, 9),
                    CostEntry.ofCurrency(Currency.IRON, 16)
            ));

    public static final ShopOffer STONE_SWORD = new ShopOffer(
            "stone_sword", "Stone Sword", "Replaces your wooden sword.",
            Items.STONE_SWORD, 1, Currency.IRON, 10, SpecialKind.SWORD);
    public static final ShopOffer IRON_SWORD = new ShopOffer(
            "iron_sword", "Iron Sword", "Strong melee blade.",
            Items.IRON_SWORD, 1, Currency.GOLD, 7, SpecialKind.SWORD);
    public static final ShopOffer DIAMOND_SWORD = new ShopOffer(
            "diamond_sword", "Diamond Sword", "Top-tier melee damage.",
            Items.DIAMOND_SWORD, 1, Currency.EMERALD, 4, SpecialKind.SWORD);
    public static final ShopOffer NETHERITE_SWORD = ShopOffer.crafted(
            "netherite_sword", "Netherite Sword", "Upgrades your Diamond Sword into an unbreakable Netherite blade.",
            Items.NETHERITE_SWORD, 1, SpecialKind.NETHERITE_SWORD,
            List.of(
                    CostEntry.ofCurrency(Currency.EMERALD, 2),
                    CostEntry.ofCurrency(Currency.DIAMOND, 2),
                    CostEntry.ofCurrency(Currency.GOLD, 2),
                    CostEntry.ofCurrency(Currency.IRON, 2)
            ));
    public static final ShopOffer KB_STICK = new ShopOffer(
            "kb_stick", "Stick (Knockback I)", "Sends enemies flying into the void.",
            Items.STICK, 1, Currency.IRON, 80, SpecialKind.KNOCKBACK_STICK);
    public static final ShopOffer KB_STICK_2 = new ShopOffer(
            "kb_stick_2", "Stick (Knockback II)", "Packs an even heavier knockback punch.",
            Items.STICK, 1, Currency.GOLD, 20, SpecialKind.KNOCKBACK_STICK_2);

    public static final ShopOffer CHAIN_ARMOR = new ShopOffer(
            "chain_armor", "Permanent Chainmail Armor", "Stays with you on respawn.",
            Items.CHAINMAIL_BOOTS, 1, Currency.IRON, 30, SpecialKind.ARMOR_CHAIN);
    public static final ShopOffer IRON_ARMOR = new ShopOffer(
            "iron_armor", "Permanent Iron Armor", "Stays with you on respawn.",
            Items.IRON_BOOTS, 1, Currency.GOLD, 12, SpecialKind.ARMOR_IRON);
    public static final ShopOffer DIAMOND_ARMOR = new ShopOffer(
            "diamond_armor", "Permanent Diamond Armor", "Stays with you on respawn.",
            Items.DIAMOND_BOOTS, 1, Currency.EMERALD, 6, SpecialKind.ARMOR_DIAMOND);
    public static final ShopOffer NETHERITE_ARMOR = ShopOffer.crafted(
            "netherite_armor", "Permanent Netherite Armor", "The ultimate permanent armor. Stays with you on respawn.",
            Items.NETHERITE_BOOTS, 1, SpecialKind.ARMOR_NETHERITE,
            List.of(
                    CostEntry.ofCurrency(Currency.EMERALD, 6),
                    CostEntry.ofCurrency(Currency.DIAMOND, 6),
                    CostEntry.ofCurrency(Currency.GOLD, 6),
                    CostEntry.ofCurrency(Currency.IRON, 6)
            ));

    public static final ShopOffer SHEARS = new ShopOffer(
            "shears", "Permanent Shears", "Slices through wool cleanly. Never lost on death.",
            Items.SHEARS, 1, Currency.IRON, 20, SpecialKind.PERMANENT_SHEARS);
    public static final ShopOffer PICKAXE = new ShopOffer(
            "pickaxe", "Upgradeable Pickaxe", "Upgradeable mining pickaxe. Downgrades on death.",
            Items.WOODEN_PICKAXE, 1, Currency.IRON, 10, SpecialKind.UPGRADE_PICKAXE);
    public static final ShopOffer AXE = new ShopOffer(
            "axe", "Upgradeable Axe", "Upgradeable chopping axe. Downgrades on death.",
            Items.WOODEN_AXE, 1, Currency.IRON, 10, SpecialKind.UPGRADE_AXE);
    public static final ShopOffer MASTER_TOOL = new ShopOffer(
            "master_tool", "Master Tool", "A rainbow iron-grade pickaxe, axe, shovel, and shears in one. Never downgrades.",
            Items.IRON_PICKAXE, 1, Currency.EMERALD, 5, SpecialKind.MASTER_TOOL);

    public static final ShopOffer BOW = new ShopOffer(
            "bow", "Bow", "Classic ranged bow.",
            Items.BOW, 1, Currency.GOLD, 12, SpecialKind.NONE);
    public static final ShopOffer BOW_POWER = new ShopOffer(
            "bow_power", "Bow (Power I)", "Strikes harder from afar.",
            Items.BOW, 1, Currency.GOLD, 20, SpecialKind.BOW_POWER);
    public static final ShopOffer BOW_PUNCH = new ShopOffer(
            "bow_punch", "Bow (Power I, Punch I)", "Blasts targets back with every shot.",
            Items.BOW, 1, Currency.EMERALD, 6, SpecialKind.BOW_PUNCH);
    public static final ShopOffer ARROWS = new ShopOffer(
            "arrows", "Arrow", "Ammo for your bow.",
            Items.ARROW, 6, Currency.GOLD, 2, SpecialKind.NONE);

    public static final ShopOffer SPEED_POT = new ShopOffer(
            "speed_pot", "Speed Potion", "Surges your movement speed.",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_SPEED);
    public static final ShopOffer JUMP_POT = new ShopOffer(
            "jump_pot", "Jump Potion", "Leap high over defenses with ease.",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_JUMP);
    public static final ShopOffer INVIS_POT = new ShopOffer(
            "invis_pot", "Invisibility Potion", "Veils you and your armor completely from sight.",
            Items.POTION, 1, Currency.EMERALD, 2, SpecialKind.POTION_INVIS);

    public static final ShopOffer GOLDEN_APPLE = new ShopOffer(
            "golden_apple", "Golden Apple", "Quick healing for tense fights.",
            Items.GOLDEN_APPLE, 1, Currency.GOLD, 3, SpecialKind.NONE);
    public static final ShopOffer FIREBALL = new ShopOffer(
            "fireball", "Fireball", "Launch a blazing fireball to blast blocks and foes.",
            Items.FIRE_CHARGE, 1, Currency.IRON, 40, SpecialKind.FIREBALL);
    public static final ShopOffer TNT = new ShopOffer(
            "tnt", "TNT", "Ignites automatically to blow open bed defenses.",
            Items.TNT, 1, Currency.GOLD, 4, SpecialKind.NONE);
    public static final ShopOffer ENDER_PEARL = new ShopOffer(
            "ender_pearl", "Ender Pearl", "The fastest way to invade enemy islands.",
            Items.ENDER_PEARL, 1, Currency.EMERALD, 4, SpecialKind.NONE);
    public static final ShopOffer BRIDGE_EGG = new ShopOffer(
            "bridge_egg", "Bridge Egg", "Weaves a wool bridge across the sky as it flies.",
            Items.EGG, 1, Currency.EMERALD, 1, SpecialKind.BRIDGE_EGG);
    public static final ShopOffer WATER_BUCKET = new ShopOffer(
            "water_bucket", "Water Bucket", "Break falls or slow down enemies.",
            Items.WATER_BUCKET, 1, Currency.GOLD, 3, SpecialKind.NONE);
    public static final ShopOffer POPUP_TOWER = new ShopOffer(
            "popup_tower", "Compact Pop-Up Tower", "Instantly builds a wool watchtower with a ladder.",
            Items.CHEST, 1, Currency.IRON, 24, SpecialKind.POPUP_TOWER);
    public static final ShopOffer BEDBUG = new ShopOffer(
            "bedbug", "Bedbug", "Throws a sneaky silverfish to harass nearby enemies.",
            Items.SNOWBALL, 1, Currency.IRON, 40, SpecialKind.BEDBUG);
    public static final ShopOffer DREAM_DEFENDER = new ShopOffer(
            "dream_defender", "Dream Defender", "Summons a loyal Iron Golem to guard your island.",
            Items.IRON_GOLEM_SPAWN_EGG, 1, Currency.IRON, 120, SpecialKind.DREAM_DEFENDER);
    public static final ShopOffer MAGIC_MILK = new ShopOffer(
            "magic_milk", "Magic Milk", "Slips past enemy base traps unseen without clearing buffs.",
            Items.MILK_BUCKET, 1, Currency.GOLD, 4, SpecialKind.MAGIC_MILK);
    public static final ShopOffer SPONGE = new ShopOffer(
            "sponge", "Sponge", "Soaks up enemy water defenses in a puff of steam.",
            Items.SPONGE, 4, Currency.GOLD, 3, SpecialKind.SPONGE);

    // --- Finlandia Special Shop Offers (Custom Non-Hypixel Items) ---

    public static final ShopOffer WIND_CHARGE = new ShopOffer(
            "wind_charge", "Wind Charge", "Blast yourself skyward or send enemies flying.",
            Items.WIND_CHARGE, 16, Currency.GOLD, 6, SpecialKind.NONE);
    public static final ShopOffer LUNGE_SPEAR = new ShopOffer(
            "lunge_spear", "Lunge Spear", "Thrust forward through the air with a fierce lunge.",
            Items.WOODEN_SPEAR, 1, Currency.GOLD, 10, SpecialKind.LUNGE_SPEAR);
    public static final ShopOffer BLAZE_ROD = new ShopOffer(
            "blaze_rod", "Fire Stick", "Ignites anything it strikes in blazing flames.",
            Items.BLAZE_ROD, 1, Currency.GOLD, 8, SpecialKind.FIRE_BLAZE_ROD);
    public static final ShopOffer MACE = new ShopOffer(
            "mace", "Mace", "A devastating one-shot aerial smash weapon.",
            Items.MACE, 1, Currency.EMERALD, 2, SpecialKind.MACE);
    public static final ShopOffer TRIDENT = new ShopOffer(
            "trident", "Trident", "Hurl it at foes — it always returns to your hand.",
            Items.TRIDENT, 1, Currency.EMERALD, 6, SpecialKind.TRIDENT_LOYALTY);
    public static final ShopOffer LIGHTNING_ARROW = new ShopOffer(
            "lightning_arrow", "Lightning Arrow", "Calls down a bolt of lightning wherever it lands.",
            Items.SPECTRAL_ARROW, 3, Currency.EMERALD, 1, SpecialKind.LIGHTNING_ARROW);
    public static final ShopOffer STRENGTH_POT = new ShopOffer(
            "strength_pot", "Berserk Potion", "A volatile brew that surges your power — at a painful cost.",
            Items.POTION, 1, Currency.EMERALD, 1, SpecialKind.POTION_STRENGTH);
    public static final ShopOffer DECAY_GRATE = new ShopOffer(
            "decay_grate", "Decay Grate", "Temporary copper grating that rapidly rusts and crumbles away.",
            Items.COPPER_GRATE.weathering().unaffected(), 8, Currency.GOLD, 2, SpecialKind.DECAY_GRATE);
    public static final ShopOffer SONIC_BOOM = new ShopOffer(
            "sonic_boom", "Sonic Boom", "Focuses the Warden's fury into a piercing sonic shockwave.",
            Items.ECHO_SHARD, 1, Currency.EMERALD, 6, SpecialKind.SONIC_BOOM);
    public static final ShopOffer SLAP_FISH = new ShopOffer(
            "slap_fish", "Slap Fish", "A ridiculously slippery fish that sends enemies flying.",
            Items.COD, 1, Currency.EMERALD, 6, SpecialKind.SLAP_FISH);
    public static final ShopOffer PLAYER_FINDER = new ShopOffer(
            "player_finder", "Player Finder", "Locks onto enemies with their face on the compass. Right-click to swap.",
            Items.COMPASS, 1, Currency.EMERALD, 3, SpecialKind.PLAYER_FINDER);
    public static final ShopOffer VOID_TOTEM = new ShopOffer(
            "void_totem", "Void Totem", "Saves you from the Void once, then vanishes.",
            Items.TOTEM_OF_UNDYING, 1, Currency.EMERALD, 2, SpecialKind.VOID_TOTEM);
    public static final ShopOffer FROZEN_FIREBALL = new ShopOffer(
            "frozen_fireball", "Frozen Fireball", "Freezes blasted blocks into fragile cracking ice and chills foes.",
            Items.FIRE_CHARGE, 1, Currency.GOLD, 6, SpecialKind.FROZEN_FIREBALL,
            Items.FIRE_CHARGE, 1, "Fireball");
    public static final ShopOffer TURRET = new ShopOffer(
            "turret", "Skeleton Turret", "Deploys a rooftop skeleton archer to guard your base.",
            Items.SKELETON_SKULL, 1, Currency.GOLD, 5, SpecialKind.TURRET);
    public static final ShopOffer RIDE_PEARL = new ShopOffer(
            "ride_pearl", "Ride Pearl", "Ride your pearl through the sky to a safe landing.",
            Items.ENDER_PEARL, 1, Currency.GOLD, 3, SpecialKind.RIDE_PEARL,
            Items.ENDER_PEARL, 1, "Ender Pearl");
    public static final ShopOffer BOUNCY_BALL = new ShopOffer(
            "bouncy_ball", "Bouncy Ball", "Pink bouncy balls that ricochet off walls. Can also be fired from a bow!",
            Items.SLIME_BALL, 32, Currency.EMERALD, 1, SpecialKind.BOUNCY_BALL);
    public static final ShopOffer BOUNCY_BRIDGE_EGG = ShopOffer.crafted(
            "bouncy_bridge_egg", "Bouncy Bridge Egg", "A chaotic bridge egg that phases through wool and ricochets off solid blocks.",
            Items.EGG, 1, SpecialKind.BOUNCY_BRIDGE_EGG,
            List.of(
                    CostEntry.ofCustom(Items.EGG, 2, "Bridge Eggs", ChatFormatting.YELLOW, "bridge_egg", "bridge_egg"),
                    CostEntry.ofCustom(Items.SLIME_BALL, 2, "Bouncy Balls", ChatFormatting.LIGHT_PURPLE, "bouncy_ball", "bouncy_ball")
            ));

    public static List<ShopOffer> getOffersForTab(ShopTab tab) {
        return switch (tab) {
            case QUICK_BUY -> List.of(
                    WOOL, STONE_SWORD, PICKAXE, AXE, SHEARS, END_STONE, CHAIN_ARMOR,
                    FIREBALL, KB_STICK, GOLDEN_APPLE, OAK_PLANKS, TNT, IRON_SWORD,
                    IRON_ARMOR, BRIDGE_EGG
            );
            case BLOCKS -> List.of(
                    WOOL, LADDER, TERRACOTTA, BLAST_GLASS, END_STONE, OAK_PLANKS, OBSIDIAN
            );
            case MELEE -> List.of(STONE_SWORD, KB_STICK, IRON_SWORD, KB_STICK_2, DIAMOND_SWORD);
            case ARMOR -> List.of(CHAIN_ARMOR, IRON_ARMOR, DIAMOND_ARMOR);
            case TOOLS -> List.of(PICKAXE, AXE, SHEARS, MASTER_TOOL);
            case RANGED -> List.of(ARROWS, BOW, BOW_POWER, BOW_PUNCH);
            case POTIONS -> List.of(SPEED_POT, JUMP_POT, INVIS_POT);
            case UTILITY -> List.of(
                    POPUP_TOWER, FIREBALL, BEDBUG, DREAM_DEFENDER,
                    GOLDEN_APPLE, WATER_BUCKET, SPONGE, TNT, MAGIC_MILK,
                    BRIDGE_EGG, ENDER_PEARL
            );
            case SPECIAL -> List.of(
                    BRAMBLE_BRICK, DECAY_GRATE, TURRET, WIND_CHARGE, AEGIS_BLOCK,
                    BLAZE_ROD, LUNGE_SPEAR, ELECTRIC_FENCE, FROZEN_FIREBALL, KB_STICK_2,
                    BOUNCY_BALL, LIGHTNING_ARROW, STRENGTH_POT, MACE, VOID_TOTEM,
                    BOUNCY_BRIDGE_EGG, PLAYER_FINDER, RIDE_PEARL, MASTER_TOOL,
                    SONIC_BOOM, SLAP_FISH, TRIDENT
            );
        };
    }

    // --- Dynamic Tier Helpers for Pickaxe & Axe ---

    public record ToolTierSpec(
            String name,
            Item item,
            Currency currency,
            int cost,
            int efficiencyLevel,
            List<CostEntry> costs
    ) {
        public ToolTierSpec(String name, Item item, Currency currency, int cost, int efficiencyLevel) {
            this(name, item, currency, cost, efficiencyLevel, List.of(CostEntry.ofCurrency(currency, cost)));
        }

        public static ToolTierSpec crafted(String name, Item item, int efficiencyLevel, List<CostEntry> costs) {
            CostEntry first = costs.get(0);
            Currency primaryCur = ShopOffer.currencyForItem(first.item());
            return new ToolTierSpec(name, item, primaryCur, first.amount(), efficiencyLevel, List.copyOf(costs));
        }

        public Optional<CostEntry> firstMissingCost(ServerPlayer player) {
            for (CostEntry entry : costs) {
                if (entry.countIn(player) < entry.amount()) {
                    return Optional.of(entry);
                }
            }
            return Optional.empty();
        }

        public boolean canAfford(ServerPlayer player) {
            return firstMissingCost(player).isEmpty();
        }

        public boolean consumeCost(ServerPlayer player) {
            if (!canAfford(player)) {
                return false;
            }
            for (CostEntry entry : costs) {
                entry.consumeFrom(player);
            }
            return true;
        }
    }

    public static Optional<ToolTierSpec> nextPickaxeSpec(int currentTier) {
        return switch (currentTier) {
            case 0 -> Optional.of(new ToolTierSpec("Wooden Pickaxe (Eff I)", Items.WOODEN_PICKAXE, Currency.IRON, 10, 1));
            case 1 -> Optional.of(new ToolTierSpec("Iron Pickaxe (Eff II)", Items.IRON_PICKAXE, Currency.IRON, 10, 2));
            case 2 -> Optional.of(new ToolTierSpec("Golden Pickaxe (Eff III)", Items.GOLDEN_PICKAXE, Currency.GOLD, 3, 3));
            case 3 -> Optional.of(new ToolTierSpec("Diamond Pickaxe (Eff III)", Items.DIAMOND_PICKAXE, Currency.GOLD, 6, 3));
            case 4 -> Optional.of(ToolTierSpec.crafted("Netherite Pickaxe (Eff IV)", Items.NETHERITE_PICKAXE, 4, List.of(
                    CostEntry.ofCurrency(Currency.EMERALD, 1),
                    CostEntry.ofCurrency(Currency.DIAMOND, 2),
                    CostEntry.ofCurrency(Currency.GOLD, 2),
                    CostEntry.ofCurrency(Currency.IRON, 2)
            )));
            default -> Optional.empty();
        };
    }

    public static Optional<ToolTierSpec> nextAxeSpec(int currentTier) {
        return switch (currentTier) {
            case 0 -> Optional.of(new ToolTierSpec("Wooden Axe (Eff I)", Items.WOODEN_AXE, Currency.IRON, 10, 1));
            case 1 -> Optional.of(new ToolTierSpec("Stone Axe (Eff I)", Items.STONE_AXE, Currency.IRON, 10, 1));
            case 2 -> Optional.of(new ToolTierSpec("Iron Axe (Eff II)", Items.IRON_AXE, Currency.GOLD, 3, 2));
            case 3 -> Optional.of(new ToolTierSpec("Diamond Axe (Eff III)", Items.DIAMOND_AXE, Currency.GOLD, 6, 3));
            case 4 -> Optional.of(ToolTierSpec.crafted("Netherite Axe (Eff IV)", Items.NETHERITE_AXE, 4, List.of(
                    CostEntry.ofCurrency(Currency.EMERALD, 1),
                    CostEntry.ofCurrency(Currency.DIAMOND, 2),
                    CostEntry.ofCurrency(Currency.GOLD, 2),
                    CostEntry.ofCurrency(Currency.IRON, 2)
            )));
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
    public static final String ID_BOUNCY_BALL = "bouncy_ball";
    public static final String ID_BOUNCY_BRIDGE_EGG = "bouncy_bridge_egg";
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
     * ingredient icon + amount (e.g. {@code 6 Gold + 1 Fireball}, {@code 3 Gold + 1 Ender Pearl}).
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
     * Tags a GUI display icon with up to two 4×4 pixel-art ingredient badges derived directly
     * from {@link ShopOffer#costs()} (supporting currencies AND crafted item recipes!).
     */
    public static void tagShopCostBadge(ItemStack displayStack, ShopOffer offer) {
        if (offer != null) {
            tagShopCostBadge(displayStack, offer.costs());
        }
    }

    public static void tagShopCostBadge(ItemStack displayStack, List<CostEntry> costs) {
        if (displayStack == null || displayStack.isEmpty() || costs == null || costs.isEmpty()) {
            return;
        }
        CompoundTag tag = displayStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CostEntry first = costs.get(0);
        tag.putInt(SHOP_COST_TAG, first.amount());
        tag.putString(SHOP_CURRENCY_TAG, first.resolvedBadgeKey());
        if (costs.size() >= 2) {
            CostEntry second = costs.get(1);
            tag.putInt(SHOP_EXTRA_COST_TAG, second.amount());
            tag.putString(SHOP_EXTRA_ITEM_TAG, second.resolvedBadgeKey());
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
        return createKnockbackStick(player != null ? player.level().registryAccess() : null, level);
    }

    public static ItemStack createKnockbackStick(net.minecraft.core.HolderLookup.Provider registries, int level) {
        int clamped = Math.max(1, Math.min(2, level));
        ItemStack stick = createKnockbackStickPreview(clamped);
        ChatFormatting color = clamped == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD;
        String roman = clamped == 1 ? "I" : "II";
        stick.set(DataComponents.CUSTOM_NAME, Component.literal("Knockback Stick " + roman)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        tryEnchant(registries, stick, Enchantments.KNOCKBACK, clamped);
        return stick;
    }

    /**
     * Creates the custom Bed Wars Lunge Spear: Wooden Spear with Lunge III, Sharpness III,
     * and a strict max durability of 3 (3 lunges total) with zero hunger cost in Bed Wars.
     */
    public static ItemStack createLungeSpear(ServerPlayer player) {
        return createLungeSpear(player != null ? player.level().registryAccess() : null);
    }

    public static ItemStack createLungeSpear(net.minecraft.core.HolderLookup.Provider registries) {
        ItemStack spear = new ItemStack(Items.WOODEN_SPEAR, 1);
        spear.set(DataComponents.CUSTOM_NAME,
                Component.literal("Lunge Spear").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        spear.set(DataComponents.MAX_DAMAGE, 3);
        spear.set(DataComponents.DAMAGE, 0);
        tryEnchant(registries, spear, Enchantments.LUNGE, 3);
        tryEnchant(registries, spear, Enchantments.SHARPNESS, 3);
        spear.set(DataComponents.LORE,
                new ItemLore(List.of(
                        Component.literal("Thrust forward through the air with a fierce lunge.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )));
        return spear;
    }

    /**
     * Creates the custom Bed Wars Fire Stick (Blaze Rod enchanted with Fire Aspect III, named "Fire Stick").
     */
    public static ItemStack createFireBlazeRod(ServerPlayer player) {
        return createFireBlazeRod(player != null ? player.level().registryAccess() : null);
    }

    public static ItemStack createFireBlazeRod(net.minecraft.core.HolderLookup.Provider registries) {
        ItemStack rod = new ItemStack(Items.BLAZE_ROD, 1);
        rod.set(DataComponents.CUSTOM_NAME,
                Component.literal("Fire Stick").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        tryEnchant(registries, rod, Enchantments.FIRE_ASPECT, 3);
        rod.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Ignites anything it strikes in blazing flames.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("A devastating one-shot aerial smash weapon.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return mace;
    }

    /**
     * Creates the custom Bed Wars Trident: unbreakable Trident enchanted with Loyalty I.
     */
    public static ItemStack createLoyaltyTrident(ServerPlayer player) {
        return createLoyaltyTrident(player != null ? player.level().registryAccess() : null);
    }

    public static ItemStack createLoyaltyTrident(net.minecraft.core.HolderLookup.Provider registries) {
        ItemStack trident = new ItemStack(Items.TRIDENT, 1);
        trident.set(DataComponents.CUSTOM_NAME,
                Component.literal("Trident").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        trident.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        tryEnchant(registries, trident, Enchantments.LOYALTY, 1);
        trident.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Always returns to your hand.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Calls down lightning wherever it lands.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Rapidly rusts and crumbles away after placement.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Right-click to unleash a piercing Warden shockwave.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Weaves a wool bridge across the sky as it flies.")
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
        return createSlapFish(player != null ? player.level().registryAccess() : null);
    }

    public static ItemStack createSlapFish(net.minecraft.core.HolderLookup.Provider registries) {
        ItemStack fish = new ItemStack(Items.COD, 1);
        fish.remove(DataComponents.FOOD);
        fish.remove(DataComponents.CONSUMABLE);
        fish.set(DataComponents.MAX_STACK_SIZE, 1);
        fish.set(DataComponents.MAX_DAMAGE, 7);
        fish.set(DataComponents.DAMAGE, 0);
        fish.set(DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(1));
        fish.set(DataComponents.CUSTOM_NAME,
                Component.literal("Slap Fish").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        tryEnchant(registries, fish, Enchantments.KNOCKBACK, 4);
        fish.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("A slippery fish that sends enemies flying.")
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
                Component.literal("Locks onto enemies. Right-click to swap target.")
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
    public static final String ID_MASTER_TOOL = "master_tool";

    public static ItemStack createPopUpTower() {
        ItemStack stack = new ItemStack(Items.CHEST, 1);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Compact Pop-Up Tower").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Instantly builds a wool watchtower with a ladder.")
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
                Component.literal("Throws a sneaky silverfish to harass enemies.")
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
                Component.literal("Summons a loyal Iron Golem to guard your island.")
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
                Component.literal("Slips past enemy base traps unseen.")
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
                Component.literal("Soaks up enemy water in a puff of steam.")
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
                Component.literal("Saves you from the Void once, then vanishes.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Freezes blasted blocks into fragile cracking ice and chills foes.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Deploys a rooftop skeleton archer to guard your base.")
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
                Component.literal("Ride your pearl through the sky to a safe landing.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_RIDE_PEARL);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    /**
     * Creates a shop preview stack for the rainbow <b>Master Tool</b> (5 Emeralds).
     */
    public static ItemStack createMasterToolPreview() {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE, 1);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("master_tool"));
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return stack;
    }

    /**
     * Creates the permanent iron-tier rainbow <b>Master Tool</b>: native MC 26.3 {@link DataComponents#TOOL}
     * combining Iron Pickaxe, Iron Axe, Iron Shovel, and Shears speeds &amp; drops in a single unbreakable tool
     * that never downgrades or disappears on death!
     */
    public static ItemStack createMasterTool() {
        ItemStack stack = createMasterToolPreview();
        LinkedHashSet<Tool.Rule> denyRules = new LinkedHashSet<>();
        LinkedHashSet<Tool.Rule> speedRules = new LinkedHashSet<>();
        for (Item baseTool : new Item[]{Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.SHEARS}) {
            Tool vanillaTool = baseTool.components().get(DataComponents.TOOL);
            if (vanillaTool == null) continue;
            for (Tool.Rule rule : vanillaTool.rules()) {
                if (rule.correctForDrops().isPresent() && !rule.correctForDrops().get()) {
                    denyRules.add(rule);
                } else {
                    speedRules.add(rule);
                }
            }
        }
        List<Tool.Rule> mergedRules = new ArrayList<>(denyRules.size() + speedRules.size());
        mergedRules.addAll(denyRules);
        mergedRules.addAll(speedRules);
        stack.set(DataComponents.TOOL, new Tool(List.copyOf(mergedRules), 1.0f, 1, true));
        stack.set(DataComponents.CUSTOM_NAME, rainbowTitle("Master Tool"));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Iron-grade pickaxe, axe, shovel, and shears in one.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Never downgrades on death.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_MASTER_TOOL);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createElectricFences(int amount) {
        Item item = io.github.landrcy.finlandia.block.FinlandiaBlocks.ELECTRIC_FENCE_ITEM != null
                ? io.github.landrcy.finlandia.block.FinlandiaBlocks.ELECTRIC_FENCE_ITEM
                : Items.IRON_BARS;
        ItemStack stack = new ItemStack(item, Math.max(1, amount));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Electric Fence").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Glowing cyan bars that shock anyone who touches them.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return stack;
    }

    public static ItemStack createBrambleBricks(int amount) {
        Item item = io.github.landrcy.finlandia.block.FinlandiaBlocks.BRAMBLE_BRICK_ITEM != null
                ? io.github.landrcy.finlandia.block.FinlandiaBlocks.BRAMBLE_BRICK_ITEM
                : Items.MOSSY_STONE_BRICKS;
        ItemStack stack = new ItemStack(item, Math.max(1, amount));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Bramble Brick").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Thorny stone that slows rushers and tires whoever breaks it.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return stack;
    }

    public static ItemStack createAegisBlocks(int amount) {
        Item item = io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK_ITEM != null
                ? io.github.landrcy.finlandia.block.FinlandiaBlocks.AEGIS_BLOCK_ITEM
                : Items.AMETHYST_BLOCK;
        ItemStack stack = new ItemStack(item, Math.max(1, amount));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Aegis Block").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Arcane ward stone that absorbs its first break or TNT blast.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return stack;
    }

    public static ItemStack createBouncyBallPreview(int amount) {
        ItemStack stack = new ItemStack(Items.SLIME_BALL, Math.max(1, amount));
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("bouncy_ball"));
        return stack;
    }

    public static ItemStack createBouncyBall(int amount) {
        ItemStack stack = createBouncyBallPreview(amount);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Bouncy Ball").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Pink bouncy balls that ricochet 3 times off walls.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Can also be fired from a bow for extra speed & power!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_BOUNCY_BALL);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static ItemStack createBouncyBridgeEggPreview() {
        ItemStack stack = new ItemStack(Items.EGG, 1);
        stack.set(DataComponents.ITEM_MODEL, io.github.landrcy.finlandia.FinlandiaMod.id("bouncy_bridge_egg"));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static ItemStack createBouncyBridgeEgg(int amount) {
        ItemStack stack = createBouncyBridgeEggPreview();
        stack.setCount(Math.max(1, amount));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Bouncy Bridge Egg").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("A chaotic bridge egg inside a bouncy ball that ricochets as it builds.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(BW_ITEM_TAG, ID_BOUNCY_BRIDGE_EGG);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    private static Component rainbowTitle(String text) {
        int[] rainbow = {
                0xFF5555, // Red
                0xFF9E3D, // Orange
                0xFFE047, // Yellow
                0x55FF66, // Green
                0x45E8FF, // Cyan
                0x60A5FA, // Blue
                0xB46BFF, // Violet
                0xFF6BE6  // Magenta
        };
        net.minecraft.network.chat.MutableComponent root = Component.empty();
        int colorIdx = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ' ') {
                root.append(Component.literal(" ").withStyle(s -> s.withItalic(false).withBold(true)));
            } else {
                int rgb = rainbow[colorIdx % rainbow.length];
                colorIdx++;
                root.append(Component.literal(String.valueOf(ch))
                        .withStyle(s -> s.withItalic(false).withBold(true).withColor(rgb)));
            }
        }
        return root;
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

    public static boolean isBouncyBall(ItemStack stack) {
        return ID_BOUNCY_BALL.equals(getCustomTag(stack));
    }

    public static boolean isBouncyBridgeEgg(ItemStack stack) {
        return ID_BOUNCY_BRIDGE_EGG.equals(getCustomTag(stack));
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

    public static boolean isMasterTool(ItemStack stack) {
        return ID_MASTER_TOOL.equals(getCustomTag(stack));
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

    public static final double AXE_DAMAGE_REDUCTION = 3.0;

    public static boolean isVanillaAxe(Item item) {
        return item == Items.WOODEN_AXE || item == Items.STONE_AXE || item == Items.IRON_AXE
                || item == Items.GOLDEN_AXE || item == Items.DIAMOND_AXE || item == Items.NETHERITE_AXE;
    }

    /**
     * Reduces an axe's melee {@link net.minecraft.world.entity.ai.attributes.Attributes#ATTACK_DAMAGE}
     * modifier by {@value #AXE_DAMAGE_REDUCTION} (3.0 damage), keeping attack speed &amp; display intact.
     */
    public static void applyAxeDamageReduction(ItemStack axe) {
        if (axe == null || axe.isEmpty()) {
            return;
        }
        var existing = axe.getOrDefault(
                DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY
        );
        var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        for (var entry : existing.modifiers()) {
            if (entry.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) {
                var orig = entry.modifier();
                double reduced = Math.max(0.0, orig.amount() - AXE_DAMAGE_REDUCTION);
                builder.add(
                        entry.attribute(),
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(orig.id(), reduced, orig.operation()),
                        entry.slot(),
                        entry.display()
                );
            } else {
                builder.add(entry.attribute(), entry.modifier(), entry.slot(), entry.display());
            }
        }
        axe.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
    }

    public static void tryEnchant(ServerPlayer player, ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key, int level) {
        if (player == null) {
            return;
        }
        tryEnchant(player.level().registryAccess(), stack, key, level);
    }

    public static void tryEnchant(net.minecraft.core.HolderLookup.Provider registries, ItemStack stack, net.minecraft.resources.ResourceKey<Enchantment> key, int level) {
        if (registries == null || level <= 0) {
            return;
        }
        registries.lookup(Registries.ENCHANTMENT)
                .flatMap(lookup -> lookup.get(key))
                .ifPresent(h -> stack.enchant(h, level));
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
        if (offer == null || offer.costs().isEmpty()) {
            return Component.empty();
        }
        return formatCostsLine(offer.costs());
    }

    public static Component formatCostsLine(List<CostEntry> costs) {
        if (costs == null || costs.isEmpty()) {
            return Component.empty();
        }
        net.minecraft.network.chat.MutableComponent line = Component.literal("Cost: ").withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < costs.size(); i++) {
            CostEntry entry = costs.get(i);
            if (i > 0) {
                line.append(Component.literal(" + ").withStyle(ChatFormatting.GRAY));
            }
            line.append(Component.literal(entry.formatDisplay()).withStyle(entry.color()));
        }
        return line;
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
