package io.github.landrcy.finlandia.tntfall;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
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
 * 27-slot Lobby Map Selector GUI for <b>TNT Fall</b> (Desert Dunes 4P / Volcanic Ash 8P / Rainbow Powder 12P).
 */
public final class TntFallMapSizeMenu extends ChestMenu {

    private static final int[] MAP_SLOTS = {11, 13, 15};

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final TntFallGame game;
    private final Map<Integer, TntFallMapSize> slotToMap = new HashMap<>();

    private TntFallMapSizeMenu(int syncId, Inventory inv, SimpleContainer container, ServerPlayer viewer, TntFallGame game) {
        super(MenuType.GENERIC_9x3, syncId, inv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, TntFallGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new TntFallMapSizeMenu(syncId, inv, new SimpleContainer(27), player, game),
                Component.literal("TNT Fall • Choose Gravity Map (3 Maps)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        slotToMap.clear();
        ItemStack pane = new ItemStack(Items.STAINED_GLASS_PANE.black());
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, pane.copy());
        }

        TntFallMapSize[] sizes = TntFallMapSize.values();
        TntFallMapSize current = game.getMapSize();
        for (int i = 0; i < sizes.length && i < MAP_SLOTS.length; i++) {
            TntFallMapSize sz = sizes[i];
            int slot = MAP_SLOTS[i];
            slotToMap.put(slot, sz);
            boolean selected = sz == current;

            ItemStack icon = new ItemStack(sz.getIcon());
            icon.set(DataComponents.CUSTOM_NAME,
                    Component.literal((selected ? "✔ " : "") + sz.getMapName() + " (" + sz.getScaleLabel() + ")")
                            .withStyle(s -> s.withItalic(false).withColor(sz.getColor()).withBold(true)));
            if (selected) {
                icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(sz.getDescription()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.literal("• Max Players: " + sz.getMaxPlayers()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            lore.add(Component.literal("• Starter Decks: " + sz.getStarterDecks() + " | Mid Decks: " + sz.getMidDecks())
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
            lore.add(Component.empty());
            lore.add(Component.literal(selected ? "Currently Selected" : "Click to switch & rebuild arena!")
                    .withStyle(s -> s.withItalic(false).withColor(selected ? ChatFormatting.GREEN : ChatFormatting.GOLD).withBold(true)));
            icon.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(slot, icon);
        }
        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) return;
        if (slotId < 27) {
            TntFallMapSize chosen = slotToMap.get(slotId);
            if (chosen != null) {
                MinecraftServer server = viewer.level().getServer();
                viewer.closeContainer();
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.85f, 1.3f);
                FinlandiaMod.scheduleNextTick(server, () -> {
                    if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                        game.selectMapSize(chosen, viewer, server);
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
