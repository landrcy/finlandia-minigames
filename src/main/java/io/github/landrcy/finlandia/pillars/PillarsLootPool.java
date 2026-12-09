package io.github.landrcy.finlandia.pillars;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.tntfall.TntFallItems;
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
import java.util.function.Function;

/**
 * Full-game weighted random item pool for custom Pillars of Fortune.
 *
 * <p>Includes EVERY obtainable item in {@link BuiltInRegistries#ITEM} (weight {@code 1} each,
 * skipping only {@link Items#AIR}, {@link Items#FIRE_CHARGE}, and internal {@link FinlandiaBlocks#NOTHING_BLOCK}),
 * PLUS <b>ALL 34 custom Finlandia items</b> (Fireballs, Bridge Eggs, Bed Wars Special &amp; Utility items,
 * and TNT Fall custom weapons &amp; explosives) — each weighted at {@value #CUSTOM_ITEM_WEIGHT}
 * (<b>3&times; more likely</b> than any single regular item)!</p>
 */
public final class PillarsLootPool {

    public static final String POF_ITEM_TAG = "finlandia_pof_item";
    public static final String ID_FIREBALL = "fireball";
    public static final String ID_BRIDGE_EGG = "bridge_egg";

    public static final int NORMAL_ITEM_WEIGHT = 1;
    public static final int CUSTOM_ITEM_WEIGHT = 3;
    public static final int FIREBALL_WEIGHT = CUSTOM_ITEM_WEIGHT;
    public static final int BRIDGE_EGG_WEIGHT = CUSTOM_ITEM_WEIGHT;

    public record CustomLootEntry(String id, int weight, Function<HolderLookup.Provider, ItemStack> factory) {}

    private static final List<CustomLootEntry> CUSTOM_ITEMS = List.of(
            // Core Pillars specials (3x each)
            new CustomLootEntry("fireball", CUSTOM_ITEM_WEIGHT, reg -> createFireballItem()),
            new CustomLootEntry("bridge_egg", CUSTOM_ITEM_WEIGHT, reg -> createBridgeEggItem()),

            // All Bed Wars Custom & Special items (3x each)
            new CustomLootEntry("lunge_spear", CUSTOM_ITEM_WEIGHT, BedWarsShopCatalog::createLungeSpear),
            new CustomLootEntry("fire_stick", CUSTOM_ITEM_WEIGHT, BedWarsShopCatalog::createFireBlazeRod),
            new CustomLootEntry("kb_stick_1", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createKnockbackStick(reg, 1)),
            new CustomLootEntry("kb_stick_2", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createKnockbackStick(reg, 2)),
            new CustomLootEntry("mace_1use", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createMace()),
            new CustomLootEntry("loyalty_trident", CUSTOM_ITEM_WEIGHT, BedWarsShopCatalog::createLoyaltyTrident),
            new CustomLootEntry("lightning_arrow", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createLightningArrows(3)),
            new CustomLootEntry("berserk_potion", CUSTOM_ITEM_WEIGHT, reg -> createBerserkPotion()),
            new CustomLootEntry("decay_grate", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createDecayGrates(4)),
            new CustomLootEntry("electric_fence", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createElectricFences(3)),
            new CustomLootEntry("bramble_brick", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createBrambleBricks(4)),
            new CustomLootEntry("aegis_block", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createAegisBlocks(12)),
            new CustomLootEntry("bouncy_ball", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createBouncyBall(8)),
            new CustomLootEntry("bouncy_bridge_egg", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createBouncyBridgeEgg(1)),
            new CustomLootEntry("sonic_boom", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createSonicBoom()),
            new CustomLootEntry("slap_fish", CUSTOM_ITEM_WEIGHT, BedWarsShopCatalog::createSlapFish),
            new CustomLootEntry("player_finder", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createPlayerFinder()),
            new CustomLootEntry("void_totem", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createVoidTotem()),
            new CustomLootEntry("frozen_fireball", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createFrozenFireball()),
            new CustomLootEntry("ride_pearl", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createRidePearl()),
            new CustomLootEntry("master_tool", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createMasterTool()),
            new CustomLootEntry("popup_tower", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createPopUpTower()),
            new CustomLootEntry("bedbug", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createBedbug()),
            new CustomLootEntry("dream_defender", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createDreamDefender()),
            new CustomLootEntry("turret", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createTurret()),
            new CustomLootEntry("sponge", CUSTOM_ITEM_WEIGHT, reg -> BedWarsShopCatalog.createSponges(4)),

            // All TNT Fall Custom Weapons & Explosives (3x each)
            new CustomLootEntry("tnt_sword", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createTntSword()),
            new CustomLootEntry("explosive_mace", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createExplosiveMace()),
            new CustomLootEntry("tnt_bow", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createTntBow()),
            new CustomLootEntry("auto_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createAutoTnt(2)),
            new CustomLootEntry("throwable_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createThrowableTnt(2)),
            new CustomLootEntry("cluster_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createClusterTnt(1)),
            new CustomLootEntry("launch_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createLaunchTnt(2)),
            new CustomLootEntry("nuke_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createNukeTnt(1)),
            new CustomLootEntry("blackhole_tnt", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createBlackHoleTnt(1)),
            new CustomLootEntry("landmine", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createLandmine(2)),
            new CustomLootEntry("airstrike", CUSTOM_ITEM_WEIGHT, reg -> TntFallItems.createAirstrikeBeacon(1))
    );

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
     * internal {@link FinlandiaBlocks#NOTHING_BLOCK}, {@link Items#FIRE_CHARGE}, and custom defense
     * blocks (which are upgraded to 3x-weighted custom loot entries).
     */
    public static List<Item> getNormalItems() {
        List<Item> list = cachedNormalItems;
        if (list == null || list.isEmpty()) {
            List<Item> built = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR
                        || item == Items.FIRE_CHARGE
                        || (FinlandiaBlocks.NOTHING_BLOCK != null && item == FinlandiaBlocks.NOTHING_BLOCK.asItem())
                        || (FinlandiaBlocks.ELECTRIC_FENCE_ITEM != null && item == FinlandiaBlocks.ELECTRIC_FENCE_ITEM)
                        || (FinlandiaBlocks.BRAMBLE_BRICK_ITEM != null && item == FinlandiaBlocks.BRAMBLE_BRICK_ITEM)
                        || (FinlandiaBlocks.AEGIS_BLOCK_ITEM != null && item == FinlandiaBlocks.AEGIS_BLOCK_ITEM)) {
                    continue;
                }
                built.add(item);
            }
            cachedNormalItems = List.copyOf(built);
            list = cachedNormalItems;
        }
        return list;
    }

    public static List<CustomLootEntry> getCustomItems() {
        return CUSTOM_ITEMS;
    }

    public static int getCustomItemCount() {
        return CUSTOM_ITEMS.size();
    }

    public static int getCustomTotalWeight() {
        int sum = 0;
        for (CustomLootEntry entry : CUSTOM_ITEMS) {
            sum += entry.weight();
        }
        return sum;
    }

    public static int getNormalItemCount() {
        return getNormalItems().size();
    }

    public static int getTotalWeight() {
        return getNormalItemCount() * NORMAL_ITEM_WEIGHT + getCustomTotalWeight();
    }

    /**
     * Rolls one random {@link ItemStack} from the full game pool where ALL custom Finlandia items
     * are each 3x more likely than any normal item.
     */
    public static ItemStack rollRandomItem(RandomSource rng, HolderLookup.Provider registries) {
        List<Item> normals = getNormalItems();
        int customWeight = getCustomTotalWeight();
        int totalWeight = normals.size() * NORMAL_ITEM_WEIGHT + customWeight;
        if (totalWeight <= 0) {
            return createFireballItem();
        }
        int pick = rng.nextInt(totalWeight);
        if (pick < customWeight) {
            for (CustomLootEntry entry : CUSTOM_ITEMS) {
                if (pick < entry.weight()) {
                    return entry.factory().apply(registries);
                }
                pick -= entry.weight();
            }
            return createFireballItem();
        }
        pick -= customWeight;

        Item chosen = normals.get(Math.min(pick, normals.size() - 1));
        return enrichItem(chosen, rng, registries);
    }

    private static ItemStack enrichItem(Item item, RandomSource rng, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(item, 1);

        // Reduce axe melee attack damage by 3 across minigames
        if (BedWarsShopCatalog.isVanillaAxe(item)) {
            BedWarsShopCatalog.applyAxeDamageReduction(stack);
        }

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

    private static ItemStack createBerserkPotion() {
        ItemStack pot = BedWarsShopCatalog.createPotionStack(BedWarsShopCatalog.SpecialKind.POTION_STRENGTH);
        pot.set(DataComponents.CUSTOM_NAME, Component.literal("Berserk Potion")
                .withStyle(s -> s.withItalic(false).withBold(true).withColor(ChatFormatting.RED)));
        pot.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("A volatile brew that surges your power — at a painful cost.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return pot;
    }

    public static ItemStack createFireballItem() {
        ItemStack fb = new ItemStack(Items.FIRE_CHARGE, 1);
        fb.set(DataComponents.CUSTOM_NAME, Component.literal("★ Fireball")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        fb.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Launch a blazing fireball to blast blocks and foes.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
                Component.literal("Weaves a wool bridge across the sky as it flies.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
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
        // Never intercept Frozen Fireball or Throwable TNT (which also use Items.FIRE_CHARGE as base item!)
        if (BedWarsShopCatalog.isFrozenFireball(stack) || !TntFallItems.getItemId(stack).isEmpty()) {
            return false;
        }
        return stack.is(Items.FIRE_CHARGE) || ID_FIREBALL.equals(getTag(stack));
    }

    public static boolean isBridgeEggItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return ID_BRIDGE_EGG.equals(getTag(stack)) || BedWarsShopCatalog.isBridgeEgg(stack);
    }

    public static boolean isCustomSpecialItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (isFireballItem(stack) || isBridgeEggItem(stack)) {
            return true;
        }
        if (!TntFallItems.getItemId(stack).isEmpty()) {
            return true;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && !data.isEmpty() && !data.copyTag().getStringOr(BedWarsShopCatalog.BW_ITEM_TAG, "").isEmpty()) {
            return true;
        }
        var model = stack.get(DataComponents.ITEM_MODEL);
        return model != null && "finlandia".equals(model.getNamespace());
    }

    private static String getTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return "";
        }
        return data.copyTag().getStringOr(POF_ITEM_TAG, "");
    }
}
