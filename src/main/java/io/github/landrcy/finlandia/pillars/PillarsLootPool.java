package io.github.landrcy.finlandia.pillars;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-game weighted random item pool for custom Pillars of Fortune.
 *
 * <p>Includes EVERY obtainable item in {@link BuiltInRegistries#ITEM} (weight {@code 1} each,
 * skipping only {@link Items#AIR} and internal {@link FinlandiaBlocks#NOTHING_BLOCK}), with custom
 * throwable <b>Fireballs</b> (weight {@code 3}) and <b>Bridge Eggs</b> (weight {@code 3}) each
 * exactly <b>3&times; more likely</b> than any single regular item!</p>
 */
public final class PillarsLootPool {

    public static final String POF_ITEM_TAG = "finlandia_pof_item";
    public static final String ID_FIREBALL = "fireball";
    public static final String ID_BRIDGE_EGG = "bridge_egg";

    public static final int NORMAL_ITEM_WEIGHT = 1;
    public static final int FIREBALL_WEIGHT = 3;
    public static final int BRIDGE_EGG_WEIGHT = 3;

    private static final List<Holder<Potion>> FUN_POTIONS = List.of(
            Potions.HEALING,
            Potions.STRONG_HEALING,
            Potions.SWIFTNESS,
            Potions.LEAPING,
            Potions.STRENGTH,
            Potions.REGENERATION,
            Potions.FIRE_RESISTANCE,
            Potions.SLOW_FALLING,
            Potions.INVISIBILITY,
            Potions.POISON,
            Potions.HARMING,
            Potions.SLOWNESS,
            Potions.WEAKNESS,
            Potions.WIND_CHARGED,
            Potions.OOZING,
            Potions.WEAVING
    );

    private static volatile List<Item> cachedNormalItems;

    private PillarsLootPool() {}

    /**
     * Returns every vanilla/modded item from {@link BuiltInRegistries#ITEM} except {@link Items#AIR},
     * internal {@link FinlandiaBlocks#NOTHING_BLOCK}, and {@link Items#FIRE_CHARGE} (which is upgraded
     * to our 3x-weighted custom throwable Fireball entry).
     */
    public static List<Item> getNormalItems() {
        List<Item> list = cachedNormalItems;
        if (list == null || list.isEmpty()) {
            List<Item> built = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR
                        || item == Items.FIRE_CHARGE
                        || (FinlandiaBlocks.NOTHING_BLOCK != null && item == FinlandiaBlocks.NOTHING_BLOCK.asItem())) {
                    continue;
                }
                built.add(item);
            }
            cachedNormalItems = List.copyOf(built);
            list = cachedNormalItems;
        }
        return list;
    }

    public static int getNormalItemCount() {
        return getNormalItems().size();
    }

    public static int getTotalWeight() {
        return getNormalItemCount() * NORMAL_ITEM_WEIGHT + FIREBALL_WEIGHT + BRIDGE_EGG_WEIGHT;
    }

    /**
     * Rolls one random {@link ItemStack} from the full game pool where Fireballs and Bridge Eggs
     * are each 3x more likely than any normal item.
     */
    public static ItemStack rollRandomItem(RandomSource rng, HolderLookup.Provider registries) {
        List<Item> normals = getNormalItems();
        int totalWeight = normals.size() * NORMAL_ITEM_WEIGHT + FIREBALL_WEIGHT + BRIDGE_EGG_WEIGHT;
        if (totalWeight <= 0) {
            return createFireballItem();
        }
        int pick = rng.nextInt(totalWeight);
        if (pick < FIREBALL_WEIGHT) {
            return createFireballItem();
        }
        pick -= FIREBALL_WEIGHT;
        if (pick < BRIDGE_EGG_WEIGHT) {
            return createBridgeEggItem();
        }
        pick -= BRIDGE_EGG_WEIGHT;

        Item chosen = normals.get(Math.min(pick, normals.size() - 1));
        return enrichItem(chosen, rng, registries);
    }

    private static ItemStack enrichItem(Item item, RandomSource rng, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(item, 1);

        // Give rolled potions & tipped arrows a real random potion effect instead of empty/water bottles
        if (item == Items.POTION || item == Items.SPLASH_POTION
                || item == Items.LINGERING_POTION || item == Items.TIPPED_ARROW) {
            Holder<Potion> potion = FUN_POTIONS.get(rng.nextInt(FUN_POTIONS.size()));
            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        }

        // Ensure rolled fireworks actually boost an Elytra
        if (item == Items.FIREWORK_ROCKET) {
            stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
        }

        // Give rolled enchanted books a random real enchantment
        if (item == Items.ENCHANTED_BOOK && registries != null) {
            var enchLookup = registries.lookup(Registries.ENCHANTMENT);
            if (enchLookup.isPresent()) {
                List<Holder.Reference<Enchantment>> all = enchLookup.get().listElements().toList();
                if (!all.isEmpty()) {
                    Holder.Reference<Enchantment> chosen = all.get(rng.nextInt(all.size()));
                    int maxLvl = Math.max(1, chosen.value().getMaxLevel());
                    int lvl = 1 + rng.nextInt(maxLvl);
                    ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                    mut.set(chosen, lvl);
                    stack.set(DataComponents.STORED_ENCHANTMENTS, mut.toImmutable());
                }
            }
        }
        return stack;
    }

    public static ItemStack createFireballItem() {
        ItemStack fb = new ItemStack(Items.FIRE_CHARGE, 1);
        fb.set(DataComponents.CUSTOM_NAME, Component.literal("★ Fireball")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        fb.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to launch!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Deals damage & strong knockback to everyone!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Breaks soft blocks (wool/wood), spares stone & bedrock.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(POF_ITEM_TAG, ID_FIREBALL);
        CustomData.set(DataComponents.CUSTOM_DATA, fb, tag);
        return fb;
    }

    public static ItemStack createBridgeEggItem() {
        ItemStack egg = new ItemStack(Items.EGG, 1);
        egg.set(DataComponents.CUSTOM_NAME, Component.literal("★ Bridge Egg")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        egg.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        egg.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to throw!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Builds a wool bridge in mid-air behind the egg!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(POF_ITEM_TAG, ID_BRIDGE_EGG);
        CustomData.set(DataComponents.CUSTOM_DATA, egg, tag);
        return egg;
    }

    public static boolean isFireballItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.is(Items.FIRE_CHARGE) || ID_FIREBALL.equals(getTag(stack));
    }

    public static boolean isBridgeEggItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return ID_BRIDGE_EGG.equals(getTag(stack));
    }

    private static String getTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return "";
        }
        return data.copyTag().getStringOr(POF_ITEM_TAG, "");
    }
}
