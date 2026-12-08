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
 * 45-slot waiting-lobby GUI allowing players to choose among all <b>12 Bed Wars maps</b>:
 * <ul>
 *   <li>Row 1 (2-Team / 1v1 Duel): <b>Ruins</b>, <b>Lighthouse</b>, <b>Temple</b>, <b>Sakura</b></li>
 *   <li>Row 2 (Classic 4-Team): <b>Dreamgrove</b>, <b>Eastwood</b>, <b>Aquarium</b></li>
 *   <li>Row 3 (Crazy 4-Team): <b>Orbital Crucible</b>, <b>Heaven &amp; Hell</b>, <b>The Solar System</b>,
 *       <b>Verity</b>, <b>IShowSpeed Arena</b></li>
 * </ul>
 */
public final class BedWarsMapSizeMenu extends ChestMenu {

    private static final int SIZE = 45;
    private static final int SLOT_DUEL = 10;
    private static final int SLOT_LIGHTHOUSE = 12;
    private static final int SLOT_TEMPLE = 14;
    private static final int SLOT_SAKURA = 16;

    private static final int SLOT_SMALL = 20;
    private static final int SLOT_MEDIUM = 22;
    private static final int SLOT_LARGE = 24;

    private static final int SLOT_ORBITAL = 29;
    private static final int SLOT_HEAVEN_HELL = 30;
    private static final int SLOT_SOLAR = 31;
    private static final int SLOT_VERITY = 32;
    private static final int SLOT_ISHOWSPEED = 33;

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
        super(MenuType.GENERIC_9x5, syncId, playerInv, container, 5);
        this.container = container;
        this.viewer = viewer;
        this.session = session;
        this.server = server;
        this.arcade = arcade;
        populate();
    }

    public static void open(ServerPlayer player, BedWarsSession session, MinecraftServer server, FinlandiaArcadeManager arcade) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new BedWarsMapSizeMenu(syncId, inv, new SimpleContainer(SIZE), player, session, server, arcade),
                Component.literal("• Bed Wars Map Selector (12 Maps) •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();

        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < SIZE; i++) {
            container.setItem(i, filler.copy());
        }

        BedWarsMapSize current = session.getArena().getMapSize();
        // Row 1: 4× 2-Team / 1v1 Maps
        placeSizeOption(SLOT_DUEL, BedWarsMapSize.DUEL, Items.IRON_SWORD, ChatFormatting.RED, current == BedWarsMapSize.DUEL);
        placeSizeOption(SLOT_LIGHTHOUSE, BedWarsMapSize.LIGHTHOUSE, Items.SEA_LANTERN, ChatFormatting.AQUA, current == BedWarsMapSize.LIGHTHOUSE);
        placeSizeOption(SLOT_TEMPLE, BedWarsMapSize.TEMPLE, Items.CHISELED_SANDSTONE, ChatFormatting.YELLOW, current == BedWarsMapSize.TEMPLE);
        placeSizeOption(SLOT_SAKURA, BedWarsMapSize.SAKURA, Items.CHERRY_SAPLING, ChatFormatting.LIGHT_PURPLE, current == BedWarsMapSize.SAKURA);

        // Row 2: 3× Classic 4-Team Maps
        placeSizeOption(SLOT_SMALL, BedWarsMapSize.SMALL, Items.OAK_SAPLING, ChatFormatting.GREEN, current == BedWarsMapSize.SMALL);
        placeSizeOption(SLOT_MEDIUM, BedWarsMapSize.MEDIUM, Items.RED_SANDSTONE, ChatFormatting.GOLD, current == BedWarsMapSize.MEDIUM);
        placeSizeOption(SLOT_LARGE, BedWarsMapSize.LARGE, Items.PRISMARINE_BRICKS, ChatFormatting.BLUE, current == BedWarsMapSize.LARGE);

        // Row 3: 5× Crazy 4-Team Maps
        placeSizeOption(SLOT_ORBITAL, BedWarsMapSize.ORBITAL_CRUCIBLE, Items.MAGMA_BLOCK, ChatFormatting.AQUA, current == BedWarsMapSize.ORBITAL_CRUCIBLE);
        placeSizeOption(SLOT_HEAVEN_HELL, BedWarsMapSize.HEAVEN_HELL, Items.GOLD_BLOCK, ChatFormatting.YELLOW, current == BedWarsMapSize.HEAVEN_HELL);
        placeSizeOption(SLOT_SOLAR, BedWarsMapSize.SOLAR_SYSTEM, Items.SHROOMLIGHT, ChatFormatting.GOLD, current == BedWarsMapSize.SOLAR_SYSTEM);
        placeSizeOption(SLOT_VERITY, BedWarsMapSize.VERITY, Items.CONCRETE.yellow(), ChatFormatting.YELLOW, current == BedWarsMapSize.VERITY);
        placeSizeOption(SLOT_ISHOWSPEED, BedWarsMapSize.ISHOWSPEED, Items.WOOL.red(), ChatFormatting.RED, current == BedWarsMapSize.ISHOWSPEED);

        broadcastChanges();
    }

    private void placeSizeOption(int slot, BedWarsMapSize size, Item iconItem, ChatFormatting color, boolean selected) {
        ItemStack icon = new ItemStack(iconItem, 1);
        icon.set(DataComponents.CUSTOM_NAME, Component.literal("★ " + size.getMapName() + " (" + size.getDisplayName() + ")")
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        if (selected) {
            icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        List<Component> lore = new ArrayList<>();
        for (String line : BedWarsShopCatalog.wrapDescription(size.getDescription(), 34)) {
            lore.add(Component.literal(line)
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());
        boolean duel = size.isDuel1v1();
        lore.add(Component.literal("• Mode: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(duel ? "2-Team (1v1 / 2v2 / 3v3 / 4v4)" : "4-Team (1v1v1v1 .. 4v4v4v4)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))));
        lore.add(Component.literal("• Teams: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(duel ? "Red vs Blue" : "Red, Blue, Green & Yellow")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE))));
        lore.add(Component.empty());
        if (selected) {
            lore.add(Component.literal("✔ Currently Selected")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else {
            lore.add(Component.literal("Click to load " + size.getMapName() + "!")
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
        if (slotId < SIZE) {
            BedWarsMapSize chosen = switch (slotId) {
                case SLOT_DUEL -> BedWarsMapSize.DUEL;
                case SLOT_LIGHTHOUSE -> BedWarsMapSize.LIGHTHOUSE;
                case SLOT_TEMPLE -> BedWarsMapSize.TEMPLE;
                case SLOT_SAKURA -> BedWarsMapSize.SAKURA;
                case SLOT_SMALL -> BedWarsMapSize.SMALL;
                case SLOT_MEDIUM -> BedWarsMapSize.MEDIUM;
                case SLOT_LARGE -> BedWarsMapSize.LARGE;
                case SLOT_ORBITAL -> BedWarsMapSize.ORBITAL_CRUCIBLE;
                case SLOT_HEAVEN_HELL -> BedWarsMapSize.HEAVEN_HELL;
                case SLOT_SOLAR -> BedWarsMapSize.SOLAR_SYSTEM;
                case SLOT_VERITY -> BedWarsMapSize.VERITY;
                case SLOT_ISHOWSPEED -> BedWarsMapSize.ISHOWSPEED;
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
