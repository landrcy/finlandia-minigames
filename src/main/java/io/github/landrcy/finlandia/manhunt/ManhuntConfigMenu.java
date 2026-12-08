package io.github.landrcy.finlandia.manhunt;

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

/**
 * 27-slot interactive lobby configuration menu for <b>Manhunt</b>:
 * choose your Role (Auto / Runner / Hunter), customize Runner Head Start Time (0s–180s),
 * toggle Auto-Track vs Click-to-Ping Compass, and toggle Hunter Friendly Fire.
 */
public final class ManhuntConfigMenu extends ChestMenu {

    private static final int SLOT_ROLE = 10;
    private static final int SLOT_HEADSTART = 12;
    private static final int SLOT_COMPASS_MODE = 14;
    private static final int SLOT_FRIENDLY_FIRE = 15;
    private static final int SLOT_INFO = 16;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final ManhuntGame game;

    private ManhuntConfigMenu(int syncId, Inventory playerInv, SimpleContainer container,
                              ServerPlayer viewer, ManhuntGame game) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, ManhuntGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new ManhuntConfigMenu(syncId, inv, new SimpleContainer(27), player, game),
                Component.literal("⚔ Manhunt Settings").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack pane = new ItemStack(Items.STAINED_GLASS_PANE.red());
        pane.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            if (i < 9 || i >= 18 || i == 9 || i == 17) {
                container.setItem(i, pane.copy());
            }
        }

        ManhuntRole pref = game.getPreferredRole(viewer.getUUID());
        Item roleIcon = switch (pref) {
            case RUNNER -> Items.ENDER_EYE;
            case HUNTER -> Items.COMPASS;
            case AUTO -> Items.NETHER_STAR;
        };
        ChatFormatting roleColor = switch (pref) {
            case RUNNER -> ChatFormatting.GREEN;
            case HUNTER -> ChatFormatting.RED;
            case AUTO -> ChatFormatting.AQUA;
        };
        container.setItem(SLOT_ROLE, makeButton(
                roleIcon,
                "Your Role: " + pref.getDisplayName(),
                roleColor,
                List.of(
                        "Runner: Beat the Ender Dragon to win (1 life)!",
                        "Hunter: Track & kill all Runners (infinite lives)!",
                        "Click to cycle Auto / Runner / Hunter."
                )
        ));

        container.setItem(SLOT_HEADSTART, makeButton(
                Items.CLOCK,
                "Runner Head Start: " + game.getHeadStartSeconds() + "s",
                ChatFormatting.GOLD,
                List.of(
                        "Hunters wait in the sky cage for " + game.getHeadStartSeconds() + "s",
                        "while Runners get a head start in the fresh world!",
                        "Presets: 0s / 15s / 30s / 45s / 60s / 90s / 120s / 180s",
                        "Or use /mh headstart <seconds> for any custom time!"
                )
        ));

        container.setItem(SLOT_COMPASS_MODE, makeButton(
                Items.RECOVERY_COMPASS,
                "Compass: " + (game.isAutoUpdateCompass() ? "Live Auto-Track" : "Classic Click-to-Ping"),
                ChatFormatting.AQUA,
                List.of(
                        game.isAutoUpdateCompass()
                                ? "Needle updates automatically every second + right-click!"
                                : "Classic Dream style: right-click compass to refresh!",
                        "Works in Overworld, Nether & End (tracks last portal!).",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_FRIENDLY_FIRE, makeButton(
                game.isHunterFriendlyFire() ? Items.IRON_SWORD : Items.SHIELD,
                "Hunter Friendly Fire: " + (game.isHunterFriendlyFire() ? "ON" : "OFF"),
                game.isHunterFriendlyFire() ? ChatFormatting.RED : ChatFormatting.GREEN,
                List.of(
                        game.isHunterFriendlyFire()
                                ? "Hunters can damage each other!"
                                : "Hunters cannot accidentally hit fellow Hunters.",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_INFO, makeButton(
                Items.DRAGON_HEAD,
                "Fresh Random Seed Every Match!",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "Isolated Overworld + Nether + End trio per match!",
                        "Runners Win: Slay the Ender Dragon!",
                        "Hunters Win: Eliminate all Runners!",
                        "Solo mode lets 1 player speedrun-practice!"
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
            case SLOT_ROLE -> { game.cyclePreferredRole(viewer, server); yield true; }
            case SLOT_HEADSTART -> { game.cycleHeadStartSeconds(viewer, server); yield true; }
            case SLOT_COMPASS_MODE -> { game.toggleAutoUpdateCompass(viewer, server); yield true; }
            case SLOT_FRIENDLY_FIRE -> { game.toggleHunterFriendlyFire(viewer, server); yield true; }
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
