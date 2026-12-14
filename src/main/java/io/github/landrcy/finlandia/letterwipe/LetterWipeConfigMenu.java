package io.github.landrcy.finlandia.letterwipe;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * 27-slot Lobby Settings GUI for <b>Letter Wipe</b>: customize Wipe Interval (30s–120s),
 * Shared vs Per-Player Letter mode, PvP, and Keep Inventory before launching into a fresh random-seed world!
 */
public final class LetterWipeConfigMenu extends ChestMenu {

    private static final int SLOT_INTERVAL = 10;
    private static final int SLOT_SHARED = 12;
    private static final int SLOT_PVP = 14;
    private static final int SLOT_KEEP_INV = 16;
    private static final int SLOT_START = 22;

    private final SimpleContainer container;
    private final LetterWipeGame game;

    private LetterWipeConfigMenu(int syncId, Inventory playerInv, SimpleContainer container, LetterWipeGame game) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, LetterWipeGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new LetterWipeConfigMenu(syncId, inv, new SimpleContainer(27), game),
                Component.literal("⚙ Letter Wipe Settings").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack bg = new ItemStack(Items.STAINED_GLASS_PANE.black());
        bg.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, bg.copy());
        }

        // Wipe Interval
        ItemStack interval = new ItemStack(Items.CLOCK);
        interval.set(DataComponents.CUSTOM_NAME, Component.literal("⏱ Wipe Interval: " + game.getIntervalSeconds() + "s")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        interval.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("How often a random Letter Wipe triggers.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Click to cycle: 30s / 45s / 60s / 90s / 120s").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        container.setItem(SLOT_INTERVAL, interval);

        // Shared vs Per-Player Letters
        boolean shared = game.isSharedLetter();
        ItemStack sharedItem = new ItemStack(shared ? Items.BELL : Items.NAME_TAG);
        sharedItem.set(DataComponents.CUSTOM_NAME, Component.literal("🔤 Letter Mode: " + (shared ? "Shared (Synced)" : "Per-Player"))
                .withStyle(s -> s.withItalic(false).withColor(shared ? ChatFormatting.GOLD : ChatFormatting.AQUA).withBold(true)));
        sharedItem.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(shared
                        ? "Everyone gets the same letter at the same time!"
                        : "Each player rolls their own independent letter!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Click to toggle").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        container.setItem(SLOT_SHARED, sharedItem);

        // PvP Toggle
        boolean pvp = game.isPvpEnabled();
        ItemStack pvpItem = new ItemStack(pvp ? Items.IRON_SWORD : Items.SHIELD);
        pvpItem.set(DataComponents.CUSTOM_NAME, Component.literal("⚔ PvP: " + (pvp ? "ON" : "OFF"))
                .withStyle(s -> s.withItalic(false).withColor(pvp ? ChatFormatting.RED : ChatFormatting.GREEN).withBold(true)));
        pvpItem.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Allow players to damage each other in Letter Wipe.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Click to toggle").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        container.setItem(SLOT_PVP, pvpItem);

        // Keep Inventory Toggle
        boolean keepInv = game.isKeepInventory();
        ItemStack invItem = new ItemStack(keepInv ? Items.TOTEM_OF_UNDYING : Items.CHEST);
        invItem.set(DataComponents.CUSTOM_NAME, Component.literal("🎒 Keep Inventory: " + (keepInv ? "ON" : "OFF"))
                .withStyle(s -> s.withItalic(false).withColor(keepInv ? ChatFormatting.GREEN : ChatFormatting.RED).withBold(true)));
        invItem.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Keep your gear when you die during a wipe.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Click to toggle").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        container.setItem(SLOT_KEEP_INV, invItem);

        // Start Now Button
        ItemStack start = new ItemStack(Items.NETHER_STAR);
        start.set(DataComponents.CUSTOM_NAME, Component.literal("▶ Start New Random-Seed World!")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        start.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Generates a brand-new random seed Overworld + Nether + End!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("All world progress is deleted automatically when everyone leaves!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        container.setItem(SLOT_START, start);

        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId < 0 || slotId >= 27 || !(player instanceof ServerPlayer sp)) {
            return;
        }
        var server = sp.level().getServer();
        switch (slotId) {
            case SLOT_INTERVAL -> {
                game.cycleIntervalSeconds(sp, server);
                SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.2f);
                populate();
            }
            case SLOT_SHARED -> {
                game.toggleSharedLetter(sp, server);
                SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.2f);
                populate();
            }
            case SLOT_PVP -> {
                game.togglePvp(sp, server);
                SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.2f);
                populate();
            }
            case SLOT_KEEP_INV -> {
                game.toggleKeepInventory(sp, server);
                SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.2f);
                populate();
            }
            case SLOT_START -> {
                sp.closeContainer();
                game.startMatch(server);
            }
            default -> {
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
