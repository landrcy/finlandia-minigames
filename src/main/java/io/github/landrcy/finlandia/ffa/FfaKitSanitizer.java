package io.github.landrcy.finlandia.ffa;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.hub.HubItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Strict anti-command / anti-operator / anti-exploit item sanitizer and custom kit snapshot
 * manager for the <b>FFA</b> Creative Kit-Builder Lobby.
 *
 * <p>Blocks ALL command blocks, structure/jigsaw/test blocks, barriers, lights, debug sticks,
 * bedrock, spawners, spawn eggs, knowledge books, Finlandia utility items, nested container
 * exploits (shulker boxes / bundles holding banned items), and custom block/entity NBT payloads.</p>
 *
 * <p>Also automatically marks all FFA armor, weapons, tools, bows, shields &amp; elytras as
 * <b>Unbreakable</b>, keeps all non-totem consumables/throwables/blocks/ammo (Wind Charges,
 * Ender Pearls, Arrows, Golden Apples, Blocks, Food, Potions, Buckets, etc.) at <b>infinite full
 * stacks</b> during combat, and refreshes <b>Totems of Undying</b> exclusively when scoring a kill!</p>
 */
public final class FfaKitSanitizer {

    private static final Set<Item> BANNED_ITEMS = Set.of(
            Items.COMMAND_BLOCK,
            Items.CHAIN_COMMAND_BLOCK,
            Items.REPEATING_COMMAND_BLOCK,
            Items.COMMAND_BLOCK_MINECART,
            Items.STRUCTURE_BLOCK,
            Items.STRUCTURE_VOID,
            Items.JIGSAW,
            Items.TEST_BLOCK,
            Items.TEST_INSTANCE_BLOCK,
            Items.BARRIER,
            Items.LIGHT,
            Items.DEBUG_STICK,
            Items.KNOWLEDGE_BOOK,
            Items.BEDROCK,
            Items.REINFORCED_DEEPSLATE,
            Items.END_PORTAL_FRAME,
            Items.SPAWNER,
            Items.TRIAL_SPAWNER,
            Items.VAULT,
            Items.PETRIFIED_OAK_SLAB,
            Items.BUDDING_AMETHYST,
            Items.FROGSPAWN
    );

    public record KitSnapshot(
            List<ItemStack> mainSlots,
            ItemStack head,
            ItemStack chest,
            ItemStack legs,
            ItemStack feet,
            ItemStack offhand
    ) {
        public boolean isEmpty() {
            if (!head.isEmpty() || !chest.isEmpty() || !legs.isEmpty() || !feet.isEmpty() || !offhand.isEmpty()) {
                return false;
            }
            for (ItemStack st : mainSlots) {
                if (!st.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    private FfaKitSanitizer() {}

    /**
     * Returns true if {@code stack} is a banned command/OP/spawn-egg/unbreakable-exploit item,
     * contains any banned item inside a Shulker Box or Bundle, or carries creative-injected
     * {@code BLOCK_ENTITY_DATA} / {@code ENTITY_DATA} payloads.
     */
    public static boolean isBannedItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (BANNED_ITEMS.contains(item)) {
            return true;
        }
        if (FinlandiaBlocks.NOTHING_BLOCK != null && item == FinlandiaBlocks.NOTHING_BLOCK.asItem()) {
            return true;
        }
        if (!HubItems.getItemId(stack).isEmpty()) {
            return true;
        }

        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (id != null) {
            String path = id.getPath();
            if (path.endsWith("_spawn_egg")
                    || path.contains("command_block")
                    || path.contains("structure_")
                    || path.equals("jigsaw")
                    || path.equals("debug_stick")
                    || path.equals("barrier")
                    || path.equals("light")
                    || path.equals("test_block")
                    || path.equals("test_instance_block")) {
                return true;
            }
        }

        // Block creative Ctrl+Middle-Click NBT block/entity command payloads!
        if (stack.has(DataComponents.BLOCK_ENTITY_DATA) || stack.has(DataComponents.ENTITY_DATA)) {
            return true;
        }

        // Recursively inspect Shulker Boxes / containers
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
            for (var nested : container.nonEmptyItems()) {
                if (isBannedItem(nested.create())) {
                    return true;
                }
            }
        }

        // Recursively inspect Bundles
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            for (var nested : bundle.items()) {
                if (isBannedItem(nested.create())) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Stamps {@link DataComponents#UNBREAKABLE} on any damageable armor, weapon, tool, bow,
     * crossbow, trident, mace, spear, shield, or elytra so gear never breaks in FFA!
     */
    public static ItemStack makeUnbreakableIfDamageable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (stack.isDamageableItem()) {
            stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            stack.setDamageValue(0);
        }
        return stack;
    }

    /**
     * Returns true if {@code stack} qualifies for FFA infinite-stack auto-refill during combat
     * (all throwables, wind charges, ender pearls, arrows, golden apples, food, blocks, potions,
     * cobwebs, buckets, fireworks, end crystals, etc. — everything EXCEPT Totems of Undying and
     * unbreakable damageable weapons/tools/armor!).
     */
    public static boolean isInfiniteRefillItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isBannedItem(stack)) {
            return false;
        }
        if (stack.is(Items.TOTEM_OF_UNDYING)) {
            return false; // Totems refresh ONLY on kill!
        }
        return !stack.isDamageableItem();
    }

    /**
     * Scans a player's entire inventory, armor slots, offhand, and carried cursor item, stripping
     * any banned command/OP/exploit items immediately. Returns how many stacks were removed.
     */
    public static int sanitizePlayer(ServerPlayer player, boolean notify) {
        int removed = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (isBannedItem(st)) {
                inv.setItem(i, ItemStack.EMPTY);
                removed++;
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
        }) {
            if (isBannedItem(player.getItemBySlot(slot))) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                removed++;
            }
        }
        if (isBannedItem(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            removed++;
        }
        if (removed > 0) {
            player.containerMenu.sendAllDataToRemote();
            if (notify) {
                player.sendSystemMessage(Component.literal("✖ Command, operator, barrier & spawn-egg items are blocked in FFA!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
        return removed;
    }

    /**
     * Captures the player's current sanitized 36 main slots + 4 armor slots + offhand as a Custom Kit,
     * automatically making all armor, weapons, and tools Unbreakable!
     */
    public static KitSnapshot snapshotKit(ServerPlayer player) {
        sanitizePlayer(player, false);
        Inventory inv = player.getInventory();
        List<ItemStack> main = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) {
            main.add(cleanCopy(inv.getItem(i)));
        }
        return new KitSnapshot(
                main,
                cleanCopy(player.getItemBySlot(EquipmentSlot.HEAD)),
                cleanCopy(player.getItemBySlot(EquipmentSlot.CHEST)),
                cleanCopy(player.getItemBySlot(EquipmentSlot.LEGS)),
                cleanCopy(player.getItemBySlot(EquipmentSlot.FEET)),
                cleanCopy(player.getItemBySlot(EquipmentSlot.OFFHAND))
        );
    }

    /**
     * Balanced default PvP kit used if a player drops into FFA with a completely empty inventory
     * or runs {@code /ffa starter}. All gear is Unbreakable!
     */
    public static KitSnapshot createDefaultKit() {
        List<ItemStack> main = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) {
            main.add(ItemStack.EMPTY);
        }
        main.set(0, cleanCopy(new ItemStack(Items.DIAMOND_SWORD)));
        main.set(1, cleanCopy(new ItemStack(Items.DIAMOND_AXE)));
        main.set(2, cleanCopy(new ItemStack(Items.BOW)));
        main.set(3, new ItemStack(Items.GOLDEN_APPLE, 64));
        main.set(4, new ItemStack(Items.ENDER_PEARL, 16));
        main.set(5, new ItemStack(Items.WIND_CHARGE, 64));
        main.set(6, new ItemStack(Items.COOKED_BEEF, 64));
        main.set(7, new ItemStack(Items.COBBLESTONE, 64));
        main.set(8, new ItemStack(Items.WATER_BUCKET));
        main.set(9, new ItemStack(Items.ARROW, 64));
        main.set(10, cleanCopy(new ItemStack(Items.DIAMOND_PICKAXE)));

        return new KitSnapshot(
                main,
                cleanCopy(new ItemStack(Items.DIAMOND_HELMET)),
                cleanCopy(new ItemStack(Items.DIAMOND_CHESTPLATE)),
                cleanCopy(new ItemStack(Items.DIAMOND_LEGGINGS)),
                cleanCopy(new ItemStack(Items.DIAMOND_BOOTS)),
                cleanCopy(new ItemStack(Items.SHIELD))
        );
    }

    /**
     * Applies a saved {@link KitSnapshot} cleanly to {@code player} (re-sanitizing every slot,
     * stamping Unbreakable on all gear, and filling infinite-stack consumables when {@code forCombat} is true).
     */
    public static void applyKit(ServerPlayer player, KitSnapshot kit) {
        applyKit(player, kit, false);
    }

    public static void applyKit(ServerPlayer player, KitSnapshot kit, boolean forCombat) {
        KitSnapshot effective = (kit == null || kit.isEmpty()) ? createDefaultKit() : kit;
        Inventory inv = player.getInventory();
        inv.clearContent();
        for (int i = 0; i < Math.min(36, effective.mainSlots().size()); i++) {
            ItemStack copy = cleanCopy(effective.mainSlots().get(i));
            if (forCombat && isInfiniteRefillItem(copy)) {
                copy.setCount(copy.getMaxStackSize());
            }
            inv.setItem(i, copy);
        }
        player.setItemSlot(EquipmentSlot.HEAD, cleanCopy(effective.head()));
        player.setItemSlot(EquipmentSlot.CHEST, cleanCopy(effective.chest()));
        player.setItemSlot(EquipmentSlot.LEGS, cleanCopy(effective.legs()));
        player.setItemSlot(EquipmentSlot.FEET, cleanCopy(effective.feet()));
        ItemStack offhandCopy = cleanCopy(effective.offhand());
        if (forCombat && isInfiniteRefillItem(offhandCopy)) {
            offhandCopy.setCount(offhandCopy.getMaxStackSize());
        }
        player.setItemSlot(EquipmentSlot.OFFHAND, offhandCopy);
        inv.setSelectedSlot(0);
        player.containerMenu.sendAllDataToRemote();
    }

    /**
     * Keeps all non-totem consumables, throwables, blocks, ammo, potions &amp; buckets in {@code kit}
     * topped up to an infinite full stack while the player is fighting in FFA.
     * Never refills {@link Items#TOTEM_OF_UNDYING} (which refresh ONLY on kill via {@link #refreshTotemsOnKill}).
     *
     * @return number of slots refilled or topped up.
     */
    public static int refillInfiniteKitItems(ServerPlayer player, KitSnapshot kit) {
        if (player == null || kit == null || kit.isEmpty()) {
            return 0;
        }
        int changed = 0;
        Inventory inv = player.getInventory();

        // 1. Main 36 inventory slots
        for (int i = 0; i < Math.min(36, kit.mainSlots().size()); i++) {
            ItemStack template = kit.mainSlots().get(i);
            if (!isInfiniteRefillItem(template)) {
                continue;
            }
            int targetCount = Math.max(1, template.getMaxStackSize());
            ItemStack current = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(current, template)) {
                if (current.getCount() < targetCount) {
                    current.setCount(targetCount);
                    changed++;
                }
                continue;
            }
            if (isSpentContainerOf(current, template)) {
                ItemStack refilled = cleanCopy(template);
                refilled.setCount(targetCount);
                inv.setItem(i, refilled);
                changed++;
                continue;
            }
            // Check if the player moved this item to another slot before refilling original slot
            ItemStack moved = findMatchingStack(player, template);
            if (moved != null) {
                if (moved.getCount() < targetCount) {
                    moved.setCount(targetCount);
                    changed++;
                }
            } else if (current.isEmpty()) {
                ItemStack refilled = cleanCopy(template);
                refilled.setCount(targetCount);
                inv.setItem(i, refilled);
                changed++;
            }
        }

        // 2. Offhand slot (e.g. blocks / golden apples / fireworks in offhand — NEVER Totems!)
        ItemStack offTemplate = kit.offhand();
        if (isInfiniteRefillItem(offTemplate)) {
            int targetCount = Math.max(1, offTemplate.getMaxStackSize());
            ItemStack currentOff = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (ItemStack.isSameItemSameComponents(currentOff, offTemplate)) {
                if (currentOff.getCount() < targetCount) {
                    currentOff.setCount(targetCount);
                    changed++;
                }
            } else if (isSpentContainerOf(currentOff, offTemplate)) {
                ItemStack refilled = cleanCopy(offTemplate);
                refilled.setCount(targetCount);
                player.setItemSlot(EquipmentSlot.OFFHAND, refilled);
                changed++;
            } else {
                ItemStack moved = findMatchingStack(player, offTemplate);
                if (moved != null) {
                    if (moved.getCount() < targetCount) {
                        moved.setCount(targetCount);
                        changed++;
                    }
                } else if (currentOff.isEmpty()) {
                    ItemStack refilled = cleanCopy(offTemplate);
                    refilled.setCount(targetCount);
                    player.setItemSlot(EquipmentSlot.OFFHAND, refilled);
                    changed++;
                }
            }
        }

        if (changed > 0) {
            player.containerMenu.sendAllDataToRemote();
        }
        return changed;
    }

    /**
     * Refreshes any used {@link Items#TOTEM_OF_UNDYING} slots from the player's saved {@code kit}
     * back to their saved kit Totem count — called <b>ONLY when scoring a kill in FFA</b>!
     *
     * @return how many Totems were restored.
     */
    public static int refreshTotemsOnKill(ServerPlayer killer, KitSnapshot kit) {
        if (killer == null || kit == null || kit.isEmpty()) {
            return 0;
        }
        int savedTotems = 0;
        if (kit.offhand().is(Items.TOTEM_OF_UNDYING)) {
            savedTotems++;
        }
        for (ItemStack st : kit.mainSlots()) {
            if (st.is(Items.TOTEM_OF_UNDYING)) {
                savedTotems++;
            }
        }
        if (savedTotems == 0) {
            return 0;
        }

        Inventory inv = killer.getInventory();
        int currentTotems = killer.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.TOTEM_OF_UNDYING) ? 1 : 0;
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                currentTotems++;
            }
        }
        int missing = savedTotems - currentTotems;
        if (missing <= 0) {
            return 0;
        }

        int restored = 0;
        // Restore offhand Totem first if offhand in kit held a Totem and offhand is currently empty
        if (missing > 0 && kit.offhand().is(Items.TOTEM_OF_UNDYING)
                && killer.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()) {
            killer.setItemSlot(EquipmentSlot.OFFHAND, cleanCopy(kit.offhand()));
            missing--;
            restored++;
        }
        // Restore saved main-inventory Totem slots that are currently empty
        for (int i = 0; i < Math.min(36, kit.mainSlots().size()) && missing > 0; i++) {
            ItemStack st = kit.mainSlots().get(i);
            if (st.is(Items.TOTEM_OF_UNDYING) && inv.getItem(i).isEmpty()) {
                inv.setItem(i, cleanCopy(st));
                missing--;
                restored++;
            }
        }
        // Fallback: place any remaining missing Totems into first available empty slots
        for (int i = 0; i < 36 && missing > 0; i++) {
            if (inv.getItem(i).isEmpty()) {
                inv.setItem(i, new ItemStack(Items.TOTEM_OF_UNDYING));
                missing--;
                restored++;
            }
        }
        if (restored > 0) {
            killer.containerMenu.sendAllDataToRemote();
        }
        return restored;
    }

    private static ItemStack findMatchingStack(ServerPlayer player, ItemStack template) {
        ItemStack off = player.getItemBySlot(EquipmentSlot.OFFHAND);
        if (ItemStack.isSameItemSameComponents(off, template)) {
            return off;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(st, template)) {
                return st;
            }
        }
        return null;
    }

    private static boolean isSpentContainerOf(ItemStack current, ItemStack template) {
        if (current.isEmpty()) {
            return false;
        }
        if (current.is(Items.BUCKET) && (template.is(Items.WATER_BUCKET)
                || template.is(Items.LAVA_BUCKET)
                || template.is(Items.MILK_BUCKET)
                || template.is(Items.POWDER_SNOW_BUCKET))) {
            return true;
        }
        return current.is(Items.GLASS_BOTTLE) && (template.is(Items.POTION) || template.is(Items.HONEY_BOTTLE));
    }

    public static ItemStack cleanCopy(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isBannedItem(stack)) {
            return ItemStack.EMPTY;
        }
        return makeUnbreakableIfDamageable(stack.copy());
    }
}
