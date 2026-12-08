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
 * 45-slot ({@code GENERIC_9x5}) SkyWars waiting-lobby GUI presenting all <b>13 SkyWars maps</b>
 * across Classic/Expanded scales (Mini 4P → Mega 16P) + 5 Crazy 12P Arena Maps!
 */
public final class SkyWarsMapSizeMenu extends ChestMenu {

    private static final int SLOT_CLOCKWORK = 10;
    private static final int SLOT_CHERRY = 12;
    private static final int SLOT_AQUEDUCT = 14;
    private static final int SLOT_FROSTSPIRE = 16;

    private static final int SLOT_CITADEL = 19;
    private static final int SLOT_MAGMA = 21;
    private static final int SLOT_JADE = 23;
    private static final int SLOT_AETHERIUM = 25;

    private static final int SLOT_EARTH = 29;
    private static final int SLOT_HEAVEN_HELL = 30;
    private static final int SLOT_SOLAR = 31;
    private static final int SLOT_VERITY = 32;
    private static final int SLOT_ISHOWSPEED = 33;

    private static final int CONTAINER_SIZE = 45;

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
        super(MenuType.GENERIC_9x5, syncId, playerInv, container, 5);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        this.server = server;
        this.arcade = arcade;
        populate();
    }

    public static void open(ServerPlayer player, SkyWarsGame game, MinecraftServer server, FinlandiaArcadeManager arcade) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new SkyWarsMapSizeMenu(syncId, inv, new SimpleContainer(CONTAINER_SIZE), player, game, server, arcade),
                Component.literal("• SkyWars Map Selector (13 Maps) •").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            container.setItem(i, filler.copy());
        }

        SkyWarsMapSize current = game.getMapSize();
        // Row 1 (Mini 4P → Medium 8P)
        placeOption(SLOT_CLOCKWORK, SkyWarsMapSize.MINI_CLOCKWORK, Items.CLOCK, ChatFormatting.GOLD, current == SkyWarsMapSize.MINI_CLOCKWORK);
        placeOption(SLOT_CHERRY, SkyWarsMapSize.SMALL, Items.CHERRY_SAPLING, ChatFormatting.LIGHT_PURPLE, current == SkyWarsMapSize.SMALL);
        placeOption(SLOT_AQUEDUCT, SkyWarsMapSize.SMALL_AQUEDUCT, Items.PRISMARINE_BRICKS, ChatFormatting.AQUA, current == SkyWarsMapSize.SMALL_AQUEDUCT);
        placeOption(SLOT_FROSTSPIRE, SkyWarsMapSize.MEDIUM, Items.BLUE_ICE, ChatFormatting.AQUA, current == SkyWarsMapSize.MEDIUM);

        // Row 2 (Medium 8P → Mega 16P)
        placeOption(SLOT_CITADEL, SkyWarsMapSize.MEDIUM_CITADEL, Items.DEEPSLATE_BRICKS, ChatFormatting.DARK_PURPLE, current == SkyWarsMapSize.MEDIUM_CITADEL);
        placeOption(SLOT_MAGMA, SkyWarsMapSize.LARGE, Items.MAGMA_BLOCK, ChatFormatting.GOLD, current == SkyWarsMapSize.LARGE);
        placeOption(SLOT_JADE, SkyWarsMapSize.LARGE_JADE, Items.EMERALD, ChatFormatting.GREEN, current == SkyWarsMapSize.LARGE_JADE);
        placeOption(SLOT_AETHERIUM, SkyWarsMapSize.MEGA_AETHERIUM, Items.AMETHYST_CLUSTER, ChatFormatting.LIGHT_PURPLE, current == SkyWarsMapSize.MEGA_AETHERIUM);

        // Row 3 (5× Crazy 12P Arena Maps)
        placeOption(SLOT_EARTH, SkyWarsMapSize.SHATTERED_EARTH, Items.MAGMA_BLOCK, ChatFormatting.AQUA, current == SkyWarsMapSize.SHATTERED_EARTH);
        placeOption(SLOT_HEAVEN_HELL, SkyWarsMapSize.HEAVEN_HELL, Items.GOLD_BLOCK, ChatFormatting.YELLOW, current == SkyWarsMapSize.HEAVEN_HELL);
        placeOption(SLOT_SOLAR, SkyWarsMapSize.SOLAR_SYSTEM, Items.SHROOMLIGHT, ChatFormatting.GOLD, current == SkyWarsMapSize.SOLAR_SYSTEM);
        placeOption(SLOT_VERITY, SkyWarsMapSize.VERITY, Items.CONCRETE.yellow(), ChatFormatting.YELLOW, current == SkyWarsMapSize.VERITY);
        placeOption(SLOT_ISHOWSPEED, SkyWarsMapSize.ISHOWSPEED, Items.WOOL.red(), ChatFormatting.RED, current == SkyWarsMapSize.ISHOWSPEED);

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
        for (String line : BedWarsShopCatalog.wrapDescription(size.getDescription(), 36)) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());
        lore.add(Component.literal("• Players: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal("Solo or up to " + size.getMaxPlayers() + " Players")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))));
        lore.add(Component.literal("• Style: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                .append(Component.literal(size.getRushTag())
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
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
        if (slotId < CONTAINER_SIZE) {
            SkyWarsMapSize chosen = switch (slotId) {
                case SLOT_CLOCKWORK -> SkyWarsMapSize.MINI_CLOCKWORK;
                case SLOT_CHERRY -> SkyWarsMapSize.SMALL;
                case SLOT_AQUEDUCT -> SkyWarsMapSize.SMALL_AQUEDUCT;
                case SLOT_FROSTSPIRE -> SkyWarsMapSize.MEDIUM;
                case SLOT_CITADEL -> SkyWarsMapSize.MEDIUM_CITADEL;
                case SLOT_MAGMA -> SkyWarsMapSize.LARGE;
                case SLOT_JADE -> SkyWarsMapSize.LARGE_JADE;
                case SLOT_AETHERIUM -> SkyWarsMapSize.MEGA_AETHERIUM;
                case SLOT_EARTH -> SkyWarsMapSize.SHATTERED_EARTH;
                case SLOT_HEAVEN_HELL -> SkyWarsMapSize.HEAVEN_HELL;
                case SLOT_SOLAR -> SkyWarsMapSize.SOLAR_SYSTEM;
                case SLOT_VERITY -> SkyWarsMapSize.VERITY;
                case SLOT_ISHOWSPEED -> SkyWarsMapSize.ISHOWSPEED;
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
