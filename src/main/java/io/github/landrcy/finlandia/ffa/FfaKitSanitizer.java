package io.github.landrcy.finlandia.ffa;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.hub.HubItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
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
     * Captures the player's current sanitized 36 main slots + 4 armor slots + offhand as a Custom Kit.
     */
    public static KitSnapshot snapshotKit(ServerPlayer player) {
        sanitizePlayer(player, false);
        Inventory inv = player.getInventory();
        List<ItemStack> main = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getItem(i);
            main.add(isBannedItem(st) ? ItemStack.EMPTY : st.copy());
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
     * or runs {@code /ffa starter}.
     */
    public static KitSnapshot createDefaultKit() {
        List<ItemStack> main = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) {
            main.add(ItemStack.EMPTY);
        }
        main.set(0, new ItemStack(Items.DIAMOND_SWORD));
        main.set(1, new ItemStack(Items.BOW));
        main.set(2, new ItemStack(Items.DIAMOND_PICKAXE));
        main.set(3, new ItemStack(Items.GOLDEN_APPLE, 6));
        main.set(4, new ItemStack(Items.ENDER_PEARL, 4));
        main.set(5, new ItemStack(Items.WIND_CHARGE, 16));
        main.set(6, new ItemStack(Items.COOKED_BEEF, 32));
        main.set(7, new ItemStack(Items.COBBLESTONE, 64));
        main.set(8, new ItemStack(Items.WATER_BUCKET));
        main.set(9, new ItemStack(Items.ARROW, 48));

        return new KitSnapshot(
                main,
                new ItemStack(Items.DIAMOND_HELMET),
                new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS),
                new ItemStack(Items.DIAMOND_BOOTS),
                new ItemStack(Items.SHIELD)
        );
    }

    /**
     * Applies a saved {@link KitSnapshot} cleanly to {@code player} (re-sanitizing every slot).
     */
    public static void applyKit(ServerPlayer player, KitSnapshot kit) {
        KitSnapshot effective = (kit == null || kit.isEmpty()) ? createDefaultKit() : kit;
        Inventory inv = player.getInventory();
        inv.clearContent();
        for (int i = 0; i < Math.min(36, effective.mainSlots().size()); i++) {
            inv.setItem(i, cleanCopy(effective.mainSlots().get(i)));
        }
        player.setItemSlot(EquipmentSlot.HEAD, cleanCopy(effective.head()));
        player.setItemSlot(EquipmentSlot.CHEST, cleanCopy(effective.chest()));
        player.setItemSlot(EquipmentSlot.LEGS, cleanCopy(effective.legs()));
        player.setItemSlot(EquipmentSlot.FEET, cleanCopy(effective.feet()));
        player.setItemSlot(EquipmentSlot.OFFHAND, cleanCopy(effective.offhand()));
        inv.setSelectedSlot(0);
        player.containerMenu.sendAllDataToRemote();
    }

    private static ItemStack cleanCopy(ItemStack stack) {
        return (stack == null || stack.isEmpty() || isBannedItem(stack)) ? ItemStack.EMPTY : stack.copy();
    }
}
