package io.github.landrcy.finlandia.advancementhunt;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Set;

/**
 * 27-slot interactive lobby settings menu for <b>Advancement Hunters</b>:
 * configure Points to Win, Dimension Pool, Difficulty Tier, Category Tab, PvP, and Keep Inventory,
 * with a live preview of how many MC 26.3 advancements match the current filter!
 */
public final class AdvancementConfigMenu extends ChestMenu {

    private static final int SLOT_POINTS = 10;
    private static final int SLOT_DIMENSIONS = 11;
    private static final int SLOT_DIFFICULTY = 12;
    private static final int SLOT_CATEGORY = 13;
    private static final int SLOT_PVP = 14;
    private static final int SLOT_KEEP_INV = 15;
    private static final int SLOT_POOL_INFO = 16;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final AdvancementHuntersGame game;

    private AdvancementConfigMenu(int syncId, Inventory playerInv, SimpleContainer container,
                                  ServerPlayer viewer, AdvancementHuntersGame game) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, AdvancementHuntersGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new AdvancementConfigMenu(syncId, inv, new SimpleContainer(27), player, game),
                Component.literal("★ Advancement Hunters Settings").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack pane = new ItemStack(Items.STAINED_GLASS_PANE.lime());
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            if (i < 9 || i >= 18 || i == 9 || i == 17) {
                container.setItem(i, pane.copy());
            }
        }

        MinecraftServer server = viewer.level().getServer();
        int poolCount = server != null
                ? AdvancementPool.buildFilteredPool(server, game.getDimensionFilter(), game.getDifficultyFilter(), game.getCategoryFilter(), Set.of()).size()
                : 0;

        container.setItem(SLOT_POINTS, makeButton(
                Items.GOLD_INGOT,
                "Points to Win: " + game.getPointsToWin(),
                ChatFormatting.GOLD,
                List.of(
                        "First player to reach " + game.getPointsToWin() + " points wins!",
                        "Options: 1 / 3 / 5 / 7 / 10",
                        "Click to cycle."
                )
        ));

        Item dimIcon = switch (game.getDimensionFilter()) {
            case OVERWORLD_ONLY -> Items.GRASS_BLOCK;
            case OVERWORLD_AND_NETHER -> Items.NETHERRACK;
            case ALL_DIMENSIONS -> Items.END_STONE;
        };
        container.setItem(SLOT_DIMENSIONS, makeButton(
                dimIcon,
                "Dimensions: " + game.getDimensionFilter().getDisplayName(),
                ChatFormatting.AQUA,
                List.of(
                        game.getDimensionFilter().getDescription(),
                        "Click to cycle dimension pool."
                )
        ));

        Item diffIcon = switch (game.getDifficultyFilter()) {
            case EASY -> Items.WOODEN_PICKAXE;
            case NORMAL -> Items.IRON_PICKAXE;
            case HARD -> Items.DIAMOND_PICKAXE;
            case CHALLENGE -> Items.NETHERITE_SWORD;
            case ALL -> Items.NETHER_STAR;
        };
        container.setItem(SLOT_DIFFICULTY, makeButton(
                diffIcon,
                "Difficulty: " + game.getDifficultyFilter().getDisplayName(),
                ChatFormatting.YELLOW,
                List.of(
                        game.getDifficultyFilter().getDescription(),
                        "Click to cycle difficulty tier."
                )
        ));

        Item catIcon = switch (game.getCategoryFilter()) {
            case ALL_TABS -> Items.BOOK;
            case STORY -> Items.CRAFTING_TABLE;
            case ADVENTURE -> Items.MAP;
            case HUSBANDRY -> Items.WHEAT;
            case NETHER -> Items.BLAZE_POWDER;
            case END -> Items.ENDER_EYE;
        };
        container.setItem(SLOT_CATEGORY, makeButton(
                catIcon,
                "Category: " + game.getCategoryFilter().getDisplayName(),
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "Filter advancements by Minecraft tab.",
                        "Click to cycle category."
                )
        ));

        container.setItem(SLOT_PVP, makeButton(
                game.isPvpEnabled() ? Items.DIAMOND_SWORD : Items.SHIELD,
                "PvP: " + (game.isPvpEnabled() ? "ON" : "OFF"),
                game.isPvpEnabled() ? ChatFormatting.RED : ChatFormatting.GREEN,
                List.of(
                        game.isPvpEnabled() ? "Players CAN fight & sabotage rivals!" : "Peaceful race — no player-vs-player damage.",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_KEEP_INV, makeButton(
                game.isKeepInventory() ? Items.CHEST : Items.SKELETON_SKULL,
                "Keep Inventory: " + (game.isKeepInventory() ? "ON" : "OFF"),
                game.isKeepInventory() ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(
                        game.isKeepInventory() ? "Keep items on death for fast hunting." : "Classic survival — items drop on death!",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_POOL_INFO, makeButton(
                Items.ENCHANTED_BOOK,
                "Active Pool: " + poolCount + " Advancements",
                poolCount > 0 ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(
                        "Live MC 26.3 advancements matching your filters!",
                        "Fresh random seed generated every match.",
                        "Use /ah skip during a match to vote-skip!"
                )
        ));

        broadcastChanges();
    }

    private static ItemStack makeButton(Item item, String title, ChatFormatting color, List<String> lines) {
        ItemStack stack = new ItemStack(item, 1);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(lines.stream()
                .map(line -> (Component) Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                .toList()));
        return stack;
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0 || slotId >= 27) {
            return;
        }
        MinecraftServer server = viewer.level().getServer();
        boolean changed = switch (slotId) {
            case SLOT_POINTS -> { game.cyclePointsToWin(viewer, server); yield true; }
            case SLOT_DIMENSIONS -> { game.cycleDimensionFilter(viewer, server); yield true; }
            case SLOT_DIFFICULTY -> { game.cycleDifficultyFilter(viewer, server); yield true; }
            case SLOT_CATEGORY -> { game.cycleCategoryFilter(viewer, server); yield true; }
            case SLOT_PVP -> { game.togglePvp(viewer, server); yield true; }
            case SLOT_KEEP_INV -> { game.toggleKeepInventory(viewer, server); yield true; }
            default -> false;
        };
        if (changed) {
            SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
            populate();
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
