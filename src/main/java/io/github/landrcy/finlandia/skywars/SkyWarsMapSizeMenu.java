package io.github.landrcy.finlandia.skywars;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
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
 * 27-slot SkyWars waiting-lobby GUI allowing players to choose between Small (<b>Cherry Shrine</b>),
 * Medium (<b>Frostspire</b>), and Large (<b>Magma Forge</b>) floating archipelagos!
 */
public final class SkyWarsMapSizeMenu extends ChestMenu {

    private static final int SLOT_SMALL = 11;
    private static final int SLOT_MEDIUM = 13;
    private static final int SLOT_LARGE = 15;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final SkyWarsGame game;
    private final MinecraftServer server;
    private final FinlandiaArcadeManager arcade;

    private SkyWarsMapSizeMenu(
            int syncId,
            Inventory playerInv,
            SimpleContainer container,
            ServerPlayer viewer,
            SkyWarsGame game,
            MinecraftServer server,
            FinlandiaArcadeManager arcade
    ) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        this.server = server;
        this.arcade = arcade;
        populate();
    }

    public static void open(ServerPlayer player, SkyWarsGame game, MinecraftServer server, FinlandiaArcadeManager arcade) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new SkyWarsMapSizeMenu(syncId, inv, new SimpleContainer(27), player, game, server, arcade),
                Component.literal("• SkyWars Map Selector (3 Maps) •").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, filler.copy());
        }

        SkyWarsMapSize current = game.getMapSize();
        placeOption(SLOT_SMALL, SkyWarsMapSize.SMALL, Items.CHERRY_SAPLING, ChatFormatting.LIGHT_PURPLE, current == SkyWarsMapSize.SMALL);
        placeOption(SLOT_MEDIUM, SkyWarsMapSize.MEDIUM, Items.BLUE_ICE, ChatFormatting.AQUA, current == SkyWarsMapSize.MEDIUM);
        placeOption(SLOT_LARGE, SkyWarsMapSize.LARGE, Items.MAGMA_BLOCK, ChatFormatting.GOLD, current == SkyWarsMapSize.LARGE);

        broadcastChanges();
    }

    private void placeOption(int slot, SkyWarsMapSize size, Item iconItem, ChatFormatting color, boolean selected) {
        ItemStack icon = new ItemStack(iconItem, 1);
        icon.set(DataComponents.CUSTOM_NAME, Component.literal("★ " + size.getMapName() + " (" + size.getDisplayName() + ")")
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        if (selected) {
            icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        List<Component> lore = new ArrayList<>();
        for (String line : BedWarsShopCatalog.wrapDescription(size.getDescription(), 34)) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());
        lore.add(Component.literal("• Scale: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(size.getRushTag() + " (d=" + size.getStarterDist() + "b)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
        lore.add(Component.literal("• Chests: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal("24 Starter (3/island) + 8 Mid = 32")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN))));
        lore.add(Component.empty());
        if (selected) {
            lore.add(Component.literal("✔ Currently Selected")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else {
            lore.add(Component.literal("Click to load " + size.getMapName() + " (" + size.getDisplayName() + ")!")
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
            SkyWarsMapSize chosen = switch (slotId) {
                case SLOT_SMALL -> SkyWarsMapSize.SMALL;
                case SLOT_MEDIUM -> SkyWarsMapSize.MEDIUM;
                case SLOT_LARGE -> SkyWarsMapSize.LARGE;
                default -> null;
            };
            if (chosen != null) {
                viewer.closeContainer();
                if (game.changeMapSize(viewer, chosen, server)) {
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
