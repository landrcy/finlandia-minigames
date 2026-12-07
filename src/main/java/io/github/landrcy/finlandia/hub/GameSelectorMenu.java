package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 54-slot Game Selector GUI opened by right-clicking the {@code ★ Game Selector} Nether Star
 * or running {@code /menu}. Displays all 7 v5.0.0 minigames + Survival Overworld + Sky Hub!
 */
public final class GameSelectorMenu extends ChestMenu {

    // 4 symmetric showcase slots centered on row 2 (Bed Wars, Makers Wars II, Pillars of Fortune, SkyWars)
    private static final int[] GAME_SLOTS = {10, 12, 14, 16};
    private static final int SLOT_VAULTED_ARBALIST = 31;
    private static final int SLOT_SURVIVAL = 47;
    private static final int SLOT_WARP_HUB = 49;
    private static final int SLOT_LEAVE_GAME = 51;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final FinlandiaArcadeManager arcade;
    private final Map<Integer, FinlandiaGame> slotToGame = new HashMap<>();

    private GameSelectorMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, FinlandiaArcadeManager arcade) {
        super(MenuType.GENERIC_9x6, syncId, playerInv, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.arcade = arcade;
        populate();
    }

    public static void open(ServerPlayer player, FinlandiaArcadeManager arcade) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new GameSelectorMenu(syncId, inv, new SimpleContainer(54), player, arcade),
                Component.literal("• finlandia • Game Selector (4 Games)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        slotToGame.clear();

        ItemStack border = new ItemStack(Items.STAINED_GLASS_PANE.black());
        border.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 9; i++) {
            container.setItem(i, border.copy());
            container.setItem(45 + i, border.copy());
        }

        List<FinlandiaGame> games = arcade.getGames();
        for (int i = 0; i < games.size() && i < GAME_SLOTS.length; i++) {
            FinlandiaGame game = games.get(i);
            int slot = GAME_SLOTS[i];
            slotToGame.put(slot, game);

            ItemStack icon = new ItemStack(game.menuIcon(), 1);
            icon.set(DataComponents.CUSTOM_NAME, Component.literal("★ " + game.displayName())
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(game.shortDescription())
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
            lore.add(Component.empty());
            for (String extra : game.menuLore()) {
                lore.add(Component.literal("• " + extra)
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            }
            lore.add(Component.empty());
            lore.add(Component.literal("Status: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                    .append(Component.literal(game.getStatusBadge())
                            .withStyle(s -> s.withItalic(false).withColor(game.isActive() ? ChatFormatting.RED : ChatFormatting.GREEN))));
            lore.add(Component.literal("Playing: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                    .append(Component.literal(String.valueOf(game.getParticipantCount()))
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))));
            lore.add(Component.empty());
            lore.add(Component.literal("Click to warp & play!")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));

            icon.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(slot, icon);
        }

        // Vaulted Game Showcase: Dungeon of the Arbalist
        ItemStack vaulted = new ItemStack(Items.CROSSBOW);
        vaulted.set(DataComponents.CUSTOM_NAME, Component.literal("🔒 Dungeon of the Arbalist (VAULTED)")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)));
        vaulted.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Currently resting safely in the Finlandia Vault!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("All polished MC 26.3 dungeon data is preserved")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY)),
                Component.literal("and ready to unvault in a future update.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
        )));
        container.setItem(SLOT_VAULTED_ARBALIST, vaulted);

        // Survival Overworld button
        ItemStack survBtn = new ItemStack(Items.GRASS_BLOCK);
        survBtn.set(DataComponents.CUSTOM_NAME, Component.literal("Survival Overworld")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        survBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Warp to the regular Minecraft Overworld!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Use /hub anytime to return to the Sky Hub.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
        )));
        container.setItem(SLOT_SURVIVAL, survBtn);

        // Sky Hub button
        ItemStack hubBtn = new ItemStack(Items.COMPASS);
        hubBtn.set(DataComponents.CUSTOM_NAME, Component.literal("Warp to • finlandia • Sky Hub")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        hubBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Return to the Floating-Islands Sky Hub.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(SLOT_WARP_HUB, hubBtn);

        // Leave game button
        ItemStack leaveBtn = new ItemStack(Items.BARRIER);
        leaveBtn.set(DataComponents.CUSTOM_NAME, Component.literal("Leave Current Game")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)));
        leaveBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Exit your current match & return to the Sky Hub.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(SLOT_LEAVE_GAME, leaveBtn);

        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) {
            return;
        }
        if (slotId < 54) {
            var server = viewer.level().getServer();
            if (slotId == SLOT_VAULTED_ARBALIST) {
                SoundHelper.play(viewer, SoundEvents.VILLAGER_NO, 0.9f, 1.0f);
                viewer.sendSystemMessage(Component.literal("🔒 Dungeon of the Arbalist ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal("is currently Vaulted and will return in a future update!")
                                .withStyle(ChatFormatting.GRAY)));
                return;
            }
            if (slotId == SLOT_SURVIVAL) {
                viewer.closeContainer();
                io.github.landrcy.finlandia.FinlandiaMod.scheduleNextTick(server, () -> {
                    if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                        arcade.sendToSurvival(viewer, server);
                    }
                });
                return;
            }
            if (slotId == SLOT_WARP_HUB) {
                viewer.closeContainer();
                SoundHelper.play(viewer, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.2f);
                io.github.landrcy.finlandia.FinlandiaMod.scheduleNextTick(server, () -> {
                    if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                        arcade.sendToHub(viewer, server);
                    }
                });
                return;
            }
            if (slotId == SLOT_LEAVE_GAME) {
                viewer.closeContainer();
                io.github.landrcy.finlandia.FinlandiaMod.scheduleNextTick(server, () -> {
                    if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                        arcade.sendToHub(viewer, server);
                    }
                });
                return;
            }
            FinlandiaGame chosen = slotToGame.get(slotId);
            if (chosen != null) {
                String chosenId = chosen.id();
                viewer.closeContainer();
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
                io.github.landrcy.finlandia.FinlandiaMod.scheduleNextTick(server, () -> {
                    if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                        arcade.joinGame(viewer, chosenId, server);
                    }
                });
            }
            return;
        }
        if (input == ContainerInput.QUICK_MOVE || input == ContainerInput.SWAP) {
            broadcastChanges();
            return;
        }
        super.clicked(slotId, buttonNum, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
