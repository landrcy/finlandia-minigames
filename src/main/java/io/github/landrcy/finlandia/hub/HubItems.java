package io.github.landrcy.finlandia.hub;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Factory and tag recognizer for Finlandia Hub & Waiting Lobby hotbar items
 * (the Game Selector Nether Star, the Lobby Start Star, Kit/Team selector, and Return-to-Hub bed).
 */
public final class HubItems {

    public static final String TAG_KEY = "finlandia_item";
    public static final String ID_GAME_MENU = "game_menu";
    public static final String ID_START_GAME = "start_game";
    public static final String ID_MAP_SIZE = "map_size";
    public static final String ID_GAME_MODE = "bw_mode";
    public static final String ID_GAME_CONFIG = "game_config";
    public static final String ID_RETURN_HUB = "return_hub";
    public static final String ID_HUB_ELYTRA = "hub_elytra";
    public static final String ID_HUB_ROCKET = "hub_rocket";

    private HubItems() {}

    public static ItemStack createHubElytra() {
        ItemStack elytra = tagged(
                Items.ELYTRA,
                ID_HUB_ELYTRA,
                Component.literal("✦ Sky Hub Elytra").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(
                        Component.literal("Soar above the Giant Sakura Tree & glide to any realm!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)),
                        Component.literal("Hub-only • Automatically removed when joining a game.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        elytra.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        return elytra;
    }

    public static ItemStack createHubFireworks() {
        ItemStack rockets = tagged(
                Items.FIREWORK_ROCKET,
                ID_HUB_ROCKET,
                Component.literal("✦ Sky Boost Rocket").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)),
                List.of(
                        Component.literal("Right-click while gliding to boost through the sky!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Refills automatically on the Sky Hub.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        rockets.setCount(3);
        rockets.set(DataComponents.FIREWORKS, new net.minecraft.world.item.component.Fireworks(2, List.of()));
        return rockets;
    }

    public static void equipHubElytraAndRockets(ServerPlayer player) {
        if (!ID_HUB_ELYTRA.equals(getItemId(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)))) {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, createHubElytra());
        }
        ItemStack slot0 = player.getInventory().getItem(0);
        if (!ID_HUB_ROCKET.equals(getItemId(slot0)) || slot0.getCount() < 3) {
            player.getInventory().setItem(0, createHubFireworks());
        }
        player.containerMenu.broadcastChanges();
    }

    public static void stripHubElytraAndRockets(ServerPlayer player) {
        if (player == null) return;
        if (ID_HUB_ELYTRA.equals(getItemId(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)))) {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            String id = getItemId(player.getInventory().getItem(i));
            if (ID_HUB_ELYTRA.equals(id) || ID_HUB_ROCKET.equals(id)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    public static ItemStack createGameMenuStar() {
        return tagged(
                Items.NETHER_STAR,
                ID_GAME_MENU,
                Component.literal("★ Game Selector").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("11 Authentic Minigames + Survival Overworld!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Bed Wars, SkyWars, TNT Fall, ROUNDS, Pillars, Makers Wars II,").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Arbalist, FFA, The Pit, Advancement Hunters & Manhunt!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
    }

    public static ItemStack createTntFallMapItem(io.github.landrcy.finlandia.tntfall.TntFallMapSize size) {
        io.github.landrcy.finlandia.tntfall.TntFallMapSize effective = size != null
                ? size
                : io.github.landrcy.finlandia.tntfall.TntFallMapSize.DEFAULT;
        return tagged(
                Items.MAP,
                ID_GAME_CONFIG,
                Component.literal("Map: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true))
                        .append(Component.literal(effective.getMapName() + " (" + effective.getScaleLabel() + ")")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("Choose TNT Fall Gravity Map (3 Maps):").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Desert Dunes (4P) • Volcanic Ash (8P) • Rainbow Powder (12P)")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                )
        );
    }

    public static ItemStack createStartMatchStar(String gameName) {
        return tagged(
                Items.NETHER_STAR,
                ID_START_GAME,
                Component.literal("★ Start " + gameName).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("Right-click this star to launch the match!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                )
        );
    }

    public static ItemStack createReadyStar(boolean isReady) {
        ItemStack star = tagged(
                Items.NETHER_STAR,
                ID_START_GAME,
                isReady
                        ? Component.literal("✔ READY! ★").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true))
                                .append(Component.literal(" (Click to Unready)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                        : Component.literal("★ Ready Up").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true))
                                .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal(isReady
                                ? "You are READY! Waiting for 2/3 of players (rounded up)."
                                : "Right-click (or /ready) to ready up!").withStyle(s -> s.withItalic(false).withColor(isReady ? ChatFormatting.GREEN : ChatFormatting.YELLOW)),
                        Component.literal("Match starts once 2/3 of players (rounded up) are ready.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        if (isReady) {
            star.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return star;
    }

    public static ItemStack createMapSizeItem(io.github.landrcy.finlandia.bedwars.BedWarsMapSize size) {
        return tagged(
                Items.MAP,
                ID_MAP_SIZE,
                Component.literal("Map: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true))
                        .append(Component.literal(size.getMapName() + " (" + size.getDisplayName() + ")")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("Choose Bed Wars Map (7 Maps):").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("1v1: Ruins • Lighthouse • Temple • Sakura")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("4-Team: Dreamgrove • Eastwood • Aquarium")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                )
        );
    }

    public static ItemStack createSkyWarsMapItem(io.github.landrcy.finlandia.skywars.SkyWarsMapSize size) {
        io.github.landrcy.finlandia.skywars.SkyWarsMapSize effective = size != null
                ? size
                : io.github.landrcy.finlandia.skywars.SkyWarsMapSize.DEFAULT;
        return tagged(
                Items.MAP,
                ID_GAME_CONFIG,
                Component.literal("Map: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true))
                        .append(Component.literal(effective.getMapName() + " (" + effective.getDisplayName() + ")")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("Choose SkyWars Map (8 Maps • Mini 4P → Mega 16P):")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Clockwork • Cherry • Aqueduct • Frostspire • Citadel • Magma • Jade • Aetherium")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                )
        );
    }

    public static ItemStack createGameModeItem(io.github.landrcy.finlandia.bedwars.BedWarsGameMode mode) {
        io.github.landrcy.finlandia.bedwars.BedWarsGameMode m = mode != null
                ? mode
                : io.github.landrcy.finlandia.bedwars.BedWarsGameMode.DEFAULT;
        return tagged(
                Items.COMPARATOR,
                ID_GAME_MODE,
                Component.literal("Mode: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true))
                        .append(Component.literal(m.getDisplayName())
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(
                        Component.literal("Pick Bed Wars Gamemode:")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("2-Team: 1v1 • 2v2 • 3v3 • 4v4")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)),
                        Component.literal("4-Team: 1v1v1v1 • 2v2v2v2 • 3v3v3v3 • 4v4v4v4")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
                )
        );
    }

    public static ItemStack createTeamChooserItem(io.github.landrcy.finlandia.bedwars.BedWarsMapSize size) {
        String subtitle = size != null && size.isDuel1v1()
                ? "Right-click to toggle Red / Blue (2-Team)"
                : "Right-click to cycle Red / Blue / Green / Yellow";
        return createConfigItem(Items.WOOL.red(), "Choose Team", subtitle);
    }

    public static ItemStack createConfigItem(Item icon, String title, String subtitle) {
        return tagged(
                icon,
                ID_GAME_CONFIG,
                Component.literal(title).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(Component.literal(subtitle).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
    }

    public static ItemStack createReturnHubBed() {
        return tagged(
                Items.BED.red(),
                ID_RETURN_HUB,
                Component.literal("Return to Hub").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(Component.literal("Exit this game and warp back to • finlandia • Hub")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
    }

    public static void giveHubHotbar(ServerPlayer player) {
        player.getInventory().setItem(4, createGameMenuStar());
        player.containerMenu.broadcastChanges();
    }

    public static void giveWaitingLobbyHotbar(ServerPlayer player, String gameName, ItemStack optionalConfigItem) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, createStartMatchStar(gameName));
        if (optionalConfigItem != null && !optionalConfigItem.isEmpty()) {
            player.getInventory().setItem(2, optionalConfigItem);
        }
        player.getInventory().setItem(4, createGameMenuStar());
        player.getInventory().setItem(8, createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    public static void giveBedWarsLobbyHotbar(
            ServerPlayer player,
            boolean isReady,
            io.github.landrcy.finlandia.bedwars.BedWarsMapSize mapSize,
            io.github.landrcy.finlandia.bedwars.BedWarsGameMode gameMode
    ) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, createReadyStar(isReady));
        player.getInventory().setItem(1, createMapSizeItem(mapSize));
        player.getInventory().setItem(2, createTeamChooserItem(mapSize));
        player.getInventory().setItem(3, createGameModeItem(gameMode));
        player.getInventory().setItem(4, createGameMenuStar());
        player.getInventory().setItem(8, createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    public static void replaceHubItem(ServerPlayer player, String itemId, int fallbackSlot, ItemStack replacement) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (itemId.equals(getItemId(player.getInventory().getItem(i)))) {
                player.getInventory().setItem(i, replacement);
                player.containerMenu.broadcastChanges();
                return;
            }
        }
        player.getInventory().setItem(fallbackSlot, replacement);
        player.containerMenu.broadcastChanges();
    }

    public static String getItemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return "";
        }
        return data.copyTag().getStringOr(TAG_KEY, "");
    }

    public static ItemStack tagged(Item item, String id, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(item, 1);
        stack.set(DataComponents.CUSTOM_NAME, name);
        if (!lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_KEY, id);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }
}
