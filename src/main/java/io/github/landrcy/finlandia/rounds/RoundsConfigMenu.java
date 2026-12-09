package io.github.landrcy.finlandia.rounds;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * 45-slot interactive pre-game customization menu for <b>ROUNDS</b>:
 * customize game length (Rounds to Win), Points per Round, Perks per Draft,
 * Cards Offered, Perk Strength %, Draft Mode, Opening Perk toggle, and Draft Timer!
 */
public final class RoundsConfigMenu extends ChestMenu {

    private static final int SLOT_ROUNDS_TO_WIN = 10;
    private static final int SLOT_POINTS_PER_ROUND = 12;
    private static final int SLOT_PERKS_PER_DRAFT = 14;
    private static final int SLOT_CARDS_OFFERED = 16;

    private static final int SLOT_PERK_STRENGTH = 19;
    private static final int SLOT_DRAFT_MODE = 21;
    private static final int SLOT_OPENING_PERK = 23;
    private static final int SLOT_DRAFT_SECONDS = 25;

    private static final int SLOT_RESET = 30;
    private static final int SLOT_SUMMARY = 31;
    private static final int SLOT_START = 32;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final RoundsGame game;

    private RoundsConfigMenu(int syncId, Inventory playerInv, SimpleContainer container,
                             ServerPlayer viewer, RoundsGame game) {
        super(MenuType.GENERIC_9x5, syncId, playerInv, container, 5);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, RoundsGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new RoundsConfigMenu(syncId, inv, new SimpleContainer(45), player, game),
                Component.literal("⚔ ROUNDS • Match Settings").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        RoundsSettings s = game.getSettings();

        ItemStack border = new ItemStack(Items.STAINED_GLASS_PANE.black());
        border.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(st -> st.withItalic(false)));
        for (int i = 0; i < 45; i++) {
            if (i < 9 || i >= 36 || i % 9 == 0 || i % 9 == 8) {
                container.setItem(i, border.copy());
            }
        }

        container.setItem(SLOT_ROUNDS_TO_WIN, makeButton(
                Items.GOLD_BLOCK,
                "Rounds to Win: " + s.getRoundsToWin(),
                ChatFormatting.GOLD,
                List.of(
                        "First player to win " + s.getRoundsToWin() + " rounds wins the match!",
                        "Options: 3 / 5 / 7 / 10 rounds",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_POINTS_PER_ROUND, makeButton(
                Items.TARGET,
                "Points per Round: " + s.getPointsPerRound(),
                ChatFormatting.YELLOW,
                List.of(
                        "Win " + s.getPointsPerRound() + " duel points to claim each round.",
                        "Options: 1 / 2 / 3 points",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_PERKS_PER_DRAFT, makeButton(
                Items.ENCHANTED_BOOK,
                "Perks per Draft: " + s.getPerksPerDraft(),
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "How many Perk Cards each drafter picks per draft.",
                        "Options: 1 / 2 / 3 perks",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_CARDS_OFFERED, makeButton(
                Items.PAPER,
                "Cards Offered: " + s.getCardsOffered(),
                ChatFormatting.AQUA,
                List.of(
                        "Number of distinct Perk Cards shown on screen.",
                        "Options: 2 / 3 / 4 / 5 cards",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_PERK_STRENGTH, makeButton(
                Items.BLAZE_POWDER,
                "Perk Strength: " + s.getPerkStrengthPercent() + "%",
                ChatFormatting.RED,
                List.of(
                        "Scales all percentage stat buffs & trade-offs!",
                        "100% = Classic • 150%-200% = Chaos Mode!",
                        "Options: 50% / 75% / 100% / 125% / 150% / 200%",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_DRAFT_MODE, makeButton(
                Items.COMPARATOR,
                "Draft Mode: " + s.getDraftMode().getDisplayName(),
                ChatFormatting.GREEN,
                List.of(
                        s.getDraftMode() == RoundsSettings.DraftMode.BOTH_PLAYERS
                                ? "Both duelists pick a Perk Card after every round!"
                                : "Classic ROUNDS comeback: only the round loser drafts!",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_OPENING_PERK, makeButton(
                s.isOpeningPerk() ? Items.NETHER_STAR : Items.DYE.gray(),
                "Opening Perk: " + (s.isOpeningPerk() ? "ON" : "OFF"),
                s.isOpeningPerk() ? ChatFormatting.GREEN : ChatFormatting.GRAY,
                List.of(
                        s.isOpeningPerk()
                                ? "Both players draft a starting Perk before Round 1!"
                                : "Round 1 begins with vanilla base kits only.",
                        "Click to toggle."
                )
        ));

        container.setItem(SLOT_DRAFT_SECONDS, makeButton(
                Items.CLOCK,
                "Draft Timer: " + s.getDraftTimerLabel(),
                ChatFormatting.AQUA,
                List.of(
                        s.getDraftSeconds() <= 0
                                ? "Unlimited: always waits until you pick your Perk Card!"
                                : "Seconds allowed to choose a Perk Card before auto-pick.",
                        "Options: Unlimited / 15s / 20s / 30s / 45s",
                        "Click to cycle."
                )
        ));

        container.setItem(SLOT_RESET, makeButton(
                Items.BARRIER,
                "Reset Defaults",
                ChatFormatting.RED,
                List.of(
                        "Restore default ROUNDS rules:",
                        "First to 5 • 2 pts/round • 100% strength • Opening Perk ON"
                )
        ));

        container.setItem(SLOT_SUMMARY, makeButton(
                Items.BOOK,
                "Base Starting Kit",
                ChatFormatting.WHITE,
                List.of(
                        "• Full Iron Armor (unbreakable)",
                        "• Iron Sword (Sharpness I)",
                        "• Bow + 3 Arrows (refilled every point)",
                        "• 26 Roguelike Perk Cards • Multiplicative Stacking!"
                )
        ));

        container.setItem(SLOT_START, makeButton(
                Items.EMERALD_BLOCK,
                "▶ Start ROUNDS Match!",
                ChatFormatting.GREEN,
                List.of(
                        "Launch the match right now with these settings!",
                        "Maps: 6 Custom Arenas (New Random Map Every Round!)"
                )
        ));

        broadcastChanges();
    }

    private static ItemStack makeButton(Item item, String title, ChatFormatting color, List<String> lines) {
        ItemStack stack = new ItemStack(item, 1);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(lines.stream()
                .map(line -> (Component) Component.literal(line)
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                .toList()));
        return stack;
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0 || slotId >= 45) {
            return;
        }
        MinecraftServer server = viewer.level().getServer();
        if (game.isActive()) {
            viewer.sendSystemMessage(Component.literal("✖ Finish the active match before editing settings!")
                    .withStyle(ChatFormatting.RED));
            viewer.closeContainer();
            return;
        }
        RoundsSettings s = game.getSettings();
        if (slotId == SLOT_START) {
            viewer.closeContainer();
            SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.9f, 1.35f);
            FinlandiaMod.scheduleNextTick(server, () -> {
                if (!viewer.hasDisconnected() && !viewer.isRemoved()) {
                    game.startFromLobby(viewer, server);
                }
            });
            return;
        }

        boolean changed = switch (slotId) {
            case SLOT_ROUNDS_TO_WIN -> { s.cycleRoundsToWin(); yield true; }
            case SLOT_POINTS_PER_ROUND -> { s.cyclePointsPerRound(); yield true; }
            case SLOT_PERKS_PER_DRAFT -> { s.cyclePerksPerDraft(); yield true; }
            case SLOT_CARDS_OFFERED -> { s.cycleCardsOffered(); yield true; }
            case SLOT_PERK_STRENGTH -> { s.cyclePerkStrength(); yield true; }
            case SLOT_DRAFT_MODE -> { s.cycleDraftMode(); yield true; }
            case SLOT_OPENING_PERK -> { s.toggleOpeningPerk(); yield true; }
            case SLOT_DRAFT_SECONDS -> { s.cycleDraftSeconds(); yield true; }
            case SLOT_RESET -> { s.resetDefaults(); yield true; }
            default -> false;
        };
        if (changed) {
            SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
            game.broadcastSettingsChanged(viewer, server);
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
