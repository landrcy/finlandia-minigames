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
 * 27-slot Bed Wars Gamemode Selector GUI covering all 8 modes:
 * <ul>
 *   <li>Top row (2-Team Ruins): {@code 1v1}, {@code 2v2}, {@code 3v3}, {@code 4v4}</li>
 *   <li>Bottom row (4-Team Maps): {@code 1v1v1v1}, {@code 2v2v2v2}, {@code 3v3v3v3}, {@code 4v4v4v4}</li>
 * </ul>
 */
public final class BedWarsModeMenu extends ChestMenu {

    private static final int SLOT_1V1 = 1;
    private static final int SLOT_2V2 = 3;
    private static final int SLOT_3V3 = 5;
    private static final int SLOT_4V4 = 7;

    private static final int SLOT_1V1V1V1 = 19;
    private static final int SLOT_2V2V2V2 = 21;
    private static final int SLOT_3V3V3V3 = 23;
    private static final int SLOT_4V4V4V4 = 25;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final BedWarsSession session;
    private final MinecraftServer server;
    private final FinlandiaArcadeManager arcade;

    private BedWarsModeMenu(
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
                (syncId, inv, p) -> new BedWarsModeMenu(syncId, inv, new SimpleContainer(27), player, session, server, arcade),
                Component.literal("• Bed Wars Gamemode •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, filler.copy());
        }

        // Row 1 divider banner
        ItemStack divider = new ItemStack(Items.STAINED_GLASS_PANE.gray());
        divider.set(DataComponents.CUSTOM_NAME, Component.literal("▲ 2-Team (Ruins)  |  ▼ 4-Team Maps")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        for (int i = 9; i < 18; i++) {
            container.setItem(i, divider.copy());
        }

        BedWarsGameMode current = session.getGameMode();
        placeModeOption(SLOT_1V1, BedWarsGameMode.MODE_1V1, Items.IRON_SWORD, ChatFormatting.RED, current == BedWarsGameMode.MODE_1V1);
        placeModeOption(SLOT_2V2, BedWarsGameMode.MODE_2V2, Items.GOLDEN_SWORD, ChatFormatting.RED, current == BedWarsGameMode.MODE_2V2);
        placeModeOption(SLOT_3V3, BedWarsGameMode.MODE_3V3, Items.DIAMOND_SWORD, ChatFormatting.RED, current == BedWarsGameMode.MODE_3V3);
        placeModeOption(SLOT_4V4, BedWarsGameMode.MODE_4V4, Items.NETHERITE_SWORD, ChatFormatting.RED, current == BedWarsGameMode.MODE_4V4);

        placeModeOption(SLOT_1V1V1V1, BedWarsGameMode.MODE_1V1V1V1, Items.BED.red(), ChatFormatting.GREEN, current == BedWarsGameMode.MODE_1V1V1V1);
        placeModeOption(SLOT_2V2V2V2, BedWarsGameMode.MODE_2V2V2V2, Items.BED.blue(), ChatFormatting.AQUA, current == BedWarsGameMode.MODE_2V2V2V2);
        placeModeOption(SLOT_3V3V3V3, BedWarsGameMode.MODE_3V3V3V3, Items.BED.lime(), ChatFormatting.YELLOW, current == BedWarsGameMode.MODE_3V3V3V3);
        placeModeOption(SLOT_4V4V4V4, BedWarsGameMode.MODE_4V4V4V4, Items.BED.yellow(), ChatFormatting.GOLD, current == BedWarsGameMode.MODE_4V4V4V4);

        broadcastChanges();
    }

    private void placeModeOption(int slot, BedWarsGameMode mode, Item iconItem, ChatFormatting color, boolean selected) {
        ItemStack icon = new ItemStack(iconItem, mode.getPlayersPerTeam());
        icon.set(DataComponents.CUSTOM_NAME, Component.literal("★ " + mode.getDisplayName())
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        if (selected) {
            icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        List<Component> lore = new ArrayList<>();
        for (String line : BedWarsShopCatalog.wrapDescription(mode.getDescription(), 34)) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());
        lore.add(Component.literal("• Teams: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(mode.getTeamCount() + " teams × " + mode.getPlayersPerTeam() + " player"
                        + (mode.getPlayersPerTeam() == 1 ? "" : "s"))
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
        lore.add(Component.literal("• Max Players: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(String.valueOf(mode.getMaxPlayers()))
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE))));
        lore.add(Component.literal("• Map Pool: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(mode.isTwoTeam() ? "Ruins (2-Team)" : "Dreamgrove / Eastwood / Aquarium")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))));
        lore.add(Component.empty());
        if (selected) {
            lore.add(Component.literal("✔ Currently Selected")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else {
            lore.add(Component.literal("Click to switch to " + mode.getDisplayName() + "!")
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
            BedWarsGameMode chosen = switch (slotId) {
                case SLOT_1V1 -> BedWarsGameMode.MODE_1V1;
                case SLOT_2V2 -> BedWarsGameMode.MODE_2V2;
                case SLOT_3V3 -> BedWarsGameMode.MODE_3V3;
                case SLOT_4V4 -> BedWarsGameMode.MODE_4V4;
                case SLOT_1V1V1V1 -> BedWarsGameMode.MODE_1V1V1V1;
                case SLOT_2V2V2V2 -> BedWarsGameMode.MODE_2V2V2V2;
                case SLOT_3V3V3V3 -> BedWarsGameMode.MODE_3V3V3V3;
                case SLOT_4V4V4V4 -> BedWarsGameMode.MODE_4V4V4V4;
                default -> null;
            };
            if (chosen != null) {
                viewer.closeContainer();
                if (session.changeGameMode(viewer, chosen)) {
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
