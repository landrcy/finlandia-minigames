package io.github.landrcy.finlandia.manhunt;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Factory and updater for the classic <b>Manhunt Hunter's Tracking Compass</b>.
 *
 * <p>Uses MC 26.3's native {@link DataComponents#LODESTONE_TRACKER} with {@code tracked = false},
 * which keeps the compass needle pointing accurately in <b>Overworld, Nether, AND The End</b>
 * without needing any physical lodestone block in the world!</p>
 */
public final class ManhuntCompass {

    public static final String COMPASS_TAG = "finlandia_manhunt_compass";

    private ManhuntCompass() {}

    public static ItemStack createTrackingCompass() {
        ItemStack stack = new ItemStack(Items.COMPASS, 1);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("🧭 Hunter's Tracking Compass")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Points to the Runner in Overworld, Nether & End!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Right-click: Refresh target • Sneak + Right-click: Switch Runner")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Never drops on death — always returns on respawn!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(COMPASS_TAG, true);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    public static boolean isTrackingCompass(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.COMPASS)) {
            return false;
        }
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd != null && cd.copyTag().getBooleanOr(COMPASS_TAG, false);
    }

    /**
     * Points every Tracking Compass in {@code hunter}'s inventory toward {@code (dimension, targetPos)}.
     */
    public static void pointCompassTo(ServerPlayer hunter, ResourceKey<Level> dimension, BlockPos targetPos) {
        if (hunter == null || dimension == null || targetPos == null) {
            return;
        }
        LodestoneTracker tracker = new LodestoneTracker(Optional.of(GlobalPos.of(dimension, targetPos)), false);
        Inventory inv = hunter.getInventory();
        boolean found = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (isTrackingCompass(st)) {
                st.set(DataComponents.LODESTONE_TRACKER, tracker);
                found = true;
            }
        }
        ItemStack offhand = hunter.getOffhandItem();
        if (isTrackingCompass(offhand)) {
            offhand.set(DataComponents.LODESTONE_TRACKER, tracker);
            found = true;
        }
        if (found) {
            hunter.containerMenu.broadcastChanges();
        }
    }

    /**
     * Guarantees {@code hunter} has exactly one Tracking Compass (adds one if missing).
     */
    public static void ensureHunterHasCompass(ServerPlayer hunter) {
        if (hunter == null) return;
        Inventory inv = hunter.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isTrackingCompass(inv.getItem(i))) {
                return;
            }
        }
        if (isTrackingCompass(hunter.getOffhandItem())) {
            return;
        }
        ItemStack compass = createTrackingCompass();
        if (inv.getItem(8).isEmpty()) {
            inv.setItem(8, compass);
        } else if (!inv.add(compass)) {
            inv.setItem(0, compass);
        }
        hunter.containerMenu.broadcastChanges();
    }
}
