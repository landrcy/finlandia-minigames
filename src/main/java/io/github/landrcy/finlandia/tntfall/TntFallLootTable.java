package io.github.landrcy.finlandia.tntfall;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Explosive-focused loot generator for <b>TNT Fall</b> chests ({@code STARTER}, {@code MID}, and {@code REFILL}).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>Every chest ALWAYS contains Decaying Bridge Leaves (strictly the ONLY bridging block!).</li>
 *   <li>Heavy focus on Auto-Lit TNT &amp; ALL 8 Custom TNT items (Throwable, Cluster, Launch, TNT Bow,
 *       Mega Nuke, Black-Hole, Landmine, Airstrike Beacon).</li>
 *   <li>Mid &amp; Refill chests carry high-chaos super-explosives, Wind Charges, Knockback tools,
 *       Ender Pearls, Blast-Protection light armor, and Golden Apples.</li>
 * </ul>
 */
public final class TntFallLootTable {

    public enum ChestTier {
        STARTER,
        MID,
        REFILL
    }

    private static final Item[] LEAF_TYPES = {
            Items.OAK_LEAVES,
            Items.CHERRY_LEAVES,
            Items.BIRCH_LEAVES,
            Items.AZALEA_LEAVES
    };

    private TntFallLootTable() {}

    public static void fillChest(
            ChestBlockEntity chest,
            ChestTier tier,
            RandomSource rng,
            HolderLookup.Provider registries
    ) {
        chest.clearContent();
        List<ItemStack> items = generateLoot(tier, rng, registries);
        scatterIntoContainer(chest, items, rng);
        chest.setChanged();
    }

    public static List<ItemStack> generateLoot(
            ChestTier tier,
            RandomSource rng,
            HolderLookup.Provider registries
    ) {
        return switch (tier) {
            case STARTER -> generateStarter(rng, registries);
            case MID -> generateMid(rng, registries);
            case REFILL -> generateRefill(rng, registries);
        };
    }

    private static List<ItemStack> generateStarter(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();

        // 1. Guaranteed Decaying Bridge Leaves (ONLY bridging block!)
        out.add(TntFallItems.createLeafBridge(pick(rng, LEAF_TYPES), 24 + rng.nextInt(25)));

        // 2. Guaranteed Auto-Lit TNT
        out.add(TntFallItems.createAutoTnt(3 + rng.nextInt(4)));

        // 3. 1–2 Starter Custom Explosives (Throwable / Launch / Cluster / Landmine)
        out.add(switch (rng.nextInt(4)) {
            case 0 -> TntFallItems.createThrowableTnt(2 + rng.nextInt(3));
            case 1 -> TntFallItems.createLaunchTnt(2 + rng.nextInt(2));
            case 2 -> TntFallItems.createClusterTnt(1 + rng.nextInt(2));
            default -> TntFallItems.createLandmine(2 + rng.nextInt(2));
        });
        if (rng.nextInt(100) < 55) {
            out.add(switch (rng.nextInt(3)) {
                case 0 -> TntFallItems.createThrowableTnt(2);
                case 1 -> TntFallItems.createLaunchTnt(2);
                default -> TntFallItems.createLandmine(1 + rng.nextInt(2));
            });
        }

        // 4. TNT Bow + Arrows OR Knockback Stick / Stone Sword
        int weaponRoll = rng.nextInt(100);
        if (weaponRoll < 40) {
            out.add(TntFallItems.createTntBow());
            out.add(new ItemStack(Items.ARROW, 5 + rng.nextInt(5)));
        } else if (weaponRoll < 75) {
            ItemStack kbStick = new ItemStack(Items.STICK);
            kbStick.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Blast-Knock Stick").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
            enchant(kbStick, registries, Enchantments.KNOCKBACK, 2);
            out.add(kbStick);
        } else {
            ItemStack sword = new ItemStack(Items.STONE_SWORD);
            enchant(sword, registries, Enchantments.KNOCKBACK, 1);
            out.add(sword);
        }

        // 5. Wind Charges (super fun with falling sand & leaf bridges!)
        if (rng.nextInt(100) < 65) {
            out.add(new ItemStack(Items.WIND_CHARGE, 4 + rng.nextInt(5)));
        }

        // 6. Light Blast-Protection Armor (Leather / Chain / Iron)
        if (rng.nextInt(100) < 75) {
            Item armor = pick(rng,
                    Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS,
                    Items.IRON_BOOTS, Items.IRON_HELMET);
            ItemStack piece = new ItemStack(armor);
            enchant(piece, registries, Enchantments.BLAST_PROTECTION, 1 + rng.nextInt(2));
            if (armor == Items.CHAINMAIL_BOOTS || armor == Items.IRON_BOOTS) {
                enchant(piece, registries, Enchantments.FEATHER_FALLING, 2);
            }
            out.add(piece);
        }

        // 7. Utility (Golden Apple / Ender Pearl / Slow Falling Potion)
        int utilRoll = rng.nextInt(100);
        if (utilRoll < 40) {
            out.add(new ItemStack(Items.GOLDEN_APPLE, 1 + rng.nextInt(2)));
        } else if (utilRoll < 75) {
            out.add(new ItemStack(Items.ENDER_PEARL, 1));
        } else {
            out.add(makePotion(MobEffects.SLOW_FALLING, 20 * 20, 0, 0xE2E8F0, "Slow Falling (20s)"));
        }

        return out;
    }

    private static List<ItemStack> generateMid(RandomSource rng, HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();

        // 1. Big Leaf Bridge stack + Auto-Lit TNT
        out.add(TntFallItems.createLeafBridge(pick(rng, LEAF_TYPES), 48 + rng.nextInt(17)));
        out.add(TntFallItems.createAutoTnt(5 + rng.nextInt(5)));

        // 2. Guaranteed High-Tier Mid Super-Explosive (Nuke / Black-Hole / Airstrike)
        out.add(switch (rng.nextInt(3)) {
            case 0 -> TntFallItems.createNukeTnt(1);
            case 1 -> TntFallItems.createBlackHoleTnt(1 + rng.nextInt(2));
            default -> TntFallItems.createAirstrikeBeacon(1);
        });

        // 3. Guaranteed Secondary Custom TNT (Cluster / Throwable / Launch / Landmine)
        out.add(switch (rng.nextInt(4)) {
            case 0 -> TntFallItems.createClusterTnt(2 + rng.nextInt(2));
            case 1 -> TntFallItems.createThrowableTnt(4 + rng.nextInt(3));
            case 2 -> TntFallItems.createLaunchTnt(3 + rng.nextInt(2));
            default -> TntFallItems.createLandmine(3);
        });

        // 4. TNT Bow + Explosive Arrows OR KB III Stick
        if (rng.nextBoolean()) {
            out.add(TntFallItems.createTntBow());
            out.add(new ItemStack(Items.ARROW, 10 + rng.nextInt(7)));
        } else {
            ItemStack kbStick = new ItemStack(Items.BLAZE_ROD);
            kbStick.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Shockwave Rod (KB III)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
            enchant(kbStick, registries, Enchantments.KNOCKBACK, 3);
            out.add(kbStick);
        }

        // 5. Blast-Protection II–III Iron/Diamond Armor
        Item armor = pick(rng,
                Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
                Items.DIAMOND_HELMET, Items.DIAMOND_BOOTS);
        ItemStack piece = new ItemStack(armor);
        enchant(piece, registries, Enchantments.BLAST_PROTECTION, 2 + rng.nextInt(2));
        if (armor == Items.IRON_BOOTS || armor == Items.DIAMOND_BOOTS) {
            enchant(piece, registries, Enchantments.FEATHER_FALLING, 3);
        }
        out.add(piece);

        // 6. Mobility & Sustain
        out.add(new ItemStack(Items.WIND_CHARGE, 6 + rng.nextInt(5)));
        out.add(new ItemStack(Items.ENDER_PEARL, 2 + rng.nextInt(2)));
        out.add(new ItemStack(Items.GOLDEN_APPLE, 2 + rng.nextInt(2)));
        if (rng.nextBoolean()) {
            out.add(makePotion(MobEffects.SPEED, 30 * 20, 1, 0x38BDF8, "Speed II (30s)"));
        }

        return out;
    }

    private static List<ItemStack> generateRefill(RandomSource rng, HolderLookup.Provider registries) {
        // Late-game refill: guaranteed maximum explosive chaos so surviving islands end fast!
        List<ItemStack> out = generateMid(rng, registries);
        out.add(switch (rng.nextInt(4)) {
            case 0 -> TntFallItems.createNukeTnt(1);
            case 1 -> TntFallItems.createBlackHoleTnt(2);
            case 2 -> TntFallItems.createAirstrikeBeacon(1);
            default -> TntFallItems.createClusterTnt(3);
        });
        out.add(TntFallItems.createThrowableTnt(4));
        return out;
    }

    private static ItemStack makePotion(
            Holder<MobEffect> effect,
            int durationTicks,
            int amplifier,
            int color,
            String name
    ) {
        ItemStack potion = new ItemStack(Items.POTION, 1);
        potion.set(DataComponents.POTION_CONTENTS, new PotionContents(
                Optional.empty(),
                Optional.of(color),
                List.of(new MobEffectInstance(effect, durationTicks, amplifier)),
                Optional.empty()
        ));
        potion.set(DataComponents.CUSTOM_NAME, Component.literal(name)
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
        return potion;
    }

    private static void enchant(
            ItemStack stack,
            HolderLookup.Provider registries,
            ResourceKey<Enchantment> key,
            int level
    ) {
        if (registries == null || level <= 0) return;
        registries.lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .ifPresent(holder -> stack.enchant(holder, level));
    }

    private static void scatterIntoContainer(Container container, List<ItemStack> items, RandomSource rng) {
        int size = container.getContainerSize();
        List<Integer> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) slots.add(i);
        for (int i = size - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Collections.swap(slots, i, j);
        }
        int idx = 0;
        for (ItemStack item : items) {
            if (idx >= size) break;
            if (item != null && !item.isEmpty()) {
                container.setItem(slots.get(idx++), item);
            }
        }
    }

    @SafeVarargs
    private static <T> T pick(RandomSource rng, T... options) {
        return options[rng.nextInt(options.length)];
    }
}
