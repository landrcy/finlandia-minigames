package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * 27-slot waiting-lobby GUI allowing players to choose between Small, Medium, and Large Bed Wars maps.
 */
public final class BedWarsMapSizeMenu extends ChestMenu {

    private static final int SLOT_SMALL = 11;
    private static final int SLOT_MEDIUM = 13;
    private static final int SLOT_LARGE = 15;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final BedWarsSession session;
    private final MinecraftServer server;
    private final FinlandiaArcadeManager arcade;

    private BedWarsMapSizeMenu(
            int syncId,
            Inventory playerInv,
            SimpleContainer container,
            ServerPlayer viewer,
            BedWarsSession session,
            MinecraftServer server,
            FinlandiaArcadeManager arcade
    ) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.session = session;
        this.server = server;
        this.arcade = arcade;
        populate();
    }

    public static void open(ServerPlayer player, BedWarsSession session, MinecraftServer server, FinlandiaArcadeManager arcade) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new BedWarsMapSizeMenu(syncId, inv, new SimpleContainer(27), player, session, server, arcade),
                Component.literal("• Bed Wars Map Size •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();

        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, filler.copy());
        }

        BedWarsMapSize current = session.getArena().getMapSize();
        placeSizeOption(SLOT_SMALL, BedWarsMapSize.SMALL, Items.WOOL.lime(), ChatFormatting.GREEN, current == BedWarsMapSize.SMALL);
        placeSizeOption(SLOT_MEDIUM, BedWarsMapSize.MEDIUM, Items.WOOL.yellow(), ChatFormatting.YELLOW, current == BedWarsMapSize.MEDIUM);
        placeSizeOption(SLOT_LARGE, BedWarsMapSize.LARGE, Items.WOOL.red(), ChatFormatting.RED, current == BedWarsMapSize.LARGE);

        broadcastChanges();
    }

    private void placeSizeOption(int slot, BedWarsMapSize size, Item iconItem, ChatFormatting color, boolean selected) {
        ItemStack icon = new ItemStack(iconItem, 1);
        icon.set(DataComponents.CUSTOM_NAME, Component.literal(size.getDisplayName() + " Map")
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        if (selected) {
            icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        List<Component> lore = new ArrayList<>();
        lore.add(Component.literal(size.getDescription())
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        lore.add(Component.empty());
        lore.add(Component.literal("• Arena Bounds: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(size.getArenaDiameter() + "x" + size.getArenaDiameter() + " blocks")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
        lore.add(Component.literal("• Team Islands: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(size.getTeamIslandWidth() + "x" + size.getTeamIslandLength())
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE))));
        lore.add(Component.literal("• Mid Island: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(size.getMidDiameter() + "x" + size.getMidDiameter()
                                + " (" + (size.hasFourEmeraldGenerators() ? "4" : "2") + " Emerald Gens)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN))));
        lore.add(Component.literal("• Diamond Islands: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal("4x (" + size.getDiamondDiameter() + "x" + size.getDiamondDiameter() + ")")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
        lore.add(Component.literal("• Bridge to Mid: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal("~" + size.getBridgeGapToMid() + " blocks")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))));
        lore.add(Component.empty());
        if (selected) {
            lore.add(Component.literal("✔ Currently Selected")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else {
            lore.add(Component.literal("Click to rebuild map as " + size.getDisplayName() + "!")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        }

        icon.set(DataComponents.LORE, new ItemLore(lore));
        container.setItem(slot, icon);
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) {
            return;
        }
        if (slotId < 27) {
            BedWarsMapSize chosen = switch (slotId) {
                case SLOT_SMALL -> BedWarsMapSize.SMALL;
                case SLOT_MEDIUM -> BedWarsMapSize.MEDIUM;
                case SLOT_LARGE -> BedWarsMapSize.LARGE;
                default -> null;
            };
            if (chosen != null) {
                viewer.closeContainer();
                if (session.changeMapSize(viewer, chosen)) {
                    if (arcade != null) {
                        arcade.syncHudToAll(server);
                    }
                } else {
                    SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                }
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
