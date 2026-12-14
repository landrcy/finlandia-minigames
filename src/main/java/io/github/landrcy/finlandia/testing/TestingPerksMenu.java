package io.github.landrcy.finlandia.testing;

import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.rounds.RoundsPerk;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import java.util.Locale;
import java.util.Map;

/**
 * Paginated 54-slot <b>ROUNDS Perks Tester</b> GUI inside {@link TestingGroundsGame}.
 * Lets players browse, stack, remove, and live-test EVERY active ROUNDS perk (including all
 * Super Rares and the Ultra-Rare 1-vs-ALL {@link RoundsPerk#TITAN} boss perk!) right in the range.
 */
public final class TestingPerksMenu extends ChestMenu {

    private static final int PERKS_PER_PAGE = 45;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final TestingGroundsGame game;
    private final List<RoundsPerk> allPerks;
    private int page;

    private TestingPerksMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, TestingGroundsGame game, int page) {
        super(MenuType.GENERIC_9x6, syncId, playerInv, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        this.allPerks = RoundsPerk.getActivePerks(true);
        int maxPage = Math.max(0, (allPerks.size() - 1) / PERKS_PER_PAGE);
        this.page = Math.max(0, Math.min(maxPage, page));
        populate();
    }

    public static void open(ServerPlayer player, TestingGroundsGame game, int page) {
        List<RoundsPerk> list = RoundsPerk.getActivePerks(true);
        int totalPages = Math.max(1, (list.size() + PERKS_PER_PAGE - 1) / PERKS_PER_PAGE);
        int clamped = Math.max(0, Math.min(totalPages - 1, page));
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new TestingPerksMenu(syncId, inv, new SimpleContainer(54), player, game, clamped),
                Component.literal("✦ ROUNDS Perks Tester (" + (clamped + 1) + "/" + totalPages + ")")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        Map<RoundsPerk, Integer> equipped = game.getActiveTestPerks(viewer.getUUID());
        int start = page * PERKS_PER_PAGE;
        int end = Math.min(allPerks.size(), start + PERKS_PER_PAGE);

        for (int i = start; i < end; i++) {
            int slot = i - start;
            RoundsPerk perk = allPerks.get(i);
            int stacks = equipped.getOrDefault(perk, 0);
            container.setItem(slot, buildPerkIcon(perk, stacks));
        }

        int totalPages = Math.max(1, (allPerks.size() + PERKS_PER_PAGE - 1) / PERKS_PER_PAGE);

        // Slot 45: Prev Page
        if (page > 0) {
            container.setItem(45, makeButton(Items.ARROW, "◀ Previous Page (" + page + "/" + totalPages + ")", ChatFormatting.YELLOW,
                    List.of("View earlier ROUNDS perks")));
        }

        // Slot 47: Quick TITAN Toggle
        boolean titanOn = equipped.getOrDefault(RoundsPerk.TITAN, 0) > 0;
        ItemStack titanBtn = makeButton(Items.NETHERITE_CHESTPLATE,
                titanOn ? "☠ TITAN Boss: ACTIVE (Click to Remove)" : "☠ Quick Test: Become TITAN Boss!",
                titanOn ? ChatFormatting.RED : ChatFormatting.GOLD,
                List.of(
                        "Ultra-Rare 1-vs-ALL Raid Boss perk!",
                        "Colossal size, Huge Greatsword, Huge Greatbow & Boss HP!"
                ));
        if (titanOn) {
            titanBtn.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        container.setItem(47, titanBtn);

        // Slot 48: Clear All Perks
        container.setItem(48, makeButton(Items.BARRIER, "✕ Clear All Active Perks", ChatFormatting.RED,
                List.of("Removes all test perks & resets your size, HP & stats!")));

        // Slot 49: Back to Armory
        container.setItem(49, makeButton(Items.NETHER_STAR, "← Back to All-Games Armory", ChatFormatting.GOLD,
                List.of("Return to weapons, Swing kit & zone teleports")));

        // Slot 50: Active Build Summary
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(equipped, 100);
        List<String> summaryLore = new ArrayList<>();
        if (equipped.isEmpty()) {
            summaryLore.add("No ROUNDS perks active yet!");
            summaryLore.add("Left-click any perk above to equip & test it.");
        } else {
            double maxHp = stats.titanBoss()
                    ? Math.max(stats.effectiveMaxHealth(), RoundsPerk.computeTitanScaling(3).maxHealth())
                    : stats.effectiveMaxHealth();
            double scale = stats.titanBoss()
                    ? Math.max(stats.effectiveScale(), RoundsPerk.computeTitanScaling(3).scale())
                    : stats.effectiveScale();
            double reach = stats.titanBoss()
                    ? Math.max(stats.effectiveReach(), 3.0 + RoundsPerk.computeTitanScaling(3).flatReachBonus())
                    : stats.effectiveReach();
            summaryLore.add(String.format(Locale.US, "Max HP: %.0f ❤  |  Size: %.0f%%  |  Reach: %.1fb",
                    maxHp / 2.0, scale * 100.0, reach));
            summaryLore.add(String.format(Locale.US, "Melee: %.2fx  |  Bow: %.2fx  |  Speed: %.0f%%",
                    stats.meleeDamageMultiplier(), stats.bowDamageMultiplier(), stats.moveSpeedMultiplier() * 100.0));
            StringBuilder activeList = new StringBuilder();
            for (var e : equipped.entrySet()) {
                if (e.getValue() <= 0) continue;
                if (!activeList.isEmpty()) activeList.append(", ");
                activeList.append(e.getKey().getDisplayName());
                if (e.getValue() > 1) activeList.append(" x").append(e.getValue());
            }
            summaryLore.add("Equipped: " + activeList);
        }
        ItemStack summary = makeButton(Items.BOOK, "★ Active Perks (" + equipped.size() + ")", ChatFormatting.AQUA, summaryLore);
        if (!equipped.isEmpty()) {
            summary.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        container.setItem(50, summary);

        // Slot 53: Next Page
        if (page + 1 < totalPages) {
            container.setItem(53, makeButton(Items.ARROW, "Next Page (" + (page + 2) + "/" + totalPages + ") ▶", ChatFormatting.YELLOW,
                    List.of("View more ROUNDS perks (Super Rares & TITAN!)")));
        }

        broadcastChanges();
    }

    private static ItemStack buildPerkIcon(RoundsPerk perk, int stacks) {
        ItemStack stack = new ItemStack(perk.getIcon(), Math.max(1, Math.min(64, stacks > 0 ? stacks : 1)));
        ChatFormatting nameColor = perk.isUltraRare()
                ? ChatFormatting.DARK_RED
                : (perk.isSuperRare() ? ChatFormatting.GOLD : (stacks > 0 ? ChatFormatting.GREEN : ChatFormatting.AQUA));
        String badge = perk.isUltraRare() ? "☠ " : (perk.isSuperRare() ? "✦ " : "");
        String suffix = stacks > 0 ? " [ACTIVE x" + stacks + "]" : "";
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(badge + perk.getDisplayName() + suffix)
                .withStyle(s -> s.withItalic(false).withColor(nameColor).withBold(true)));
        if (stacks > 0 || perk.isUltraRare()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        var entry = perk.toCardEntry(100);
        List<Component> lore = new ArrayList<>();
        if (perk.isUltraRare()) {
            lore.add(Component.literal("☠ ULTRA RARE • 3+ PLAYER FFA ONLY ☠")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        } else if (perk.isSuperRare()) {
            lore.add(Component.literal("✦ SUPER RARE ✦")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        } else if (perk.isFfaOnly()) {
            lore.add(Component.literal("★ 3+ Player FFA Perk")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
        }
        lore.add(Component.literal(perk.getTagline())
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        for (String b : entry.buffs()) {
            lore.add(Component.literal("+ " + b)
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)));
        }
        for (String t : entry.tradeoffs()) {
            lore.add(Component.literal("- " + t)
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
        }
        lore.add(Component.literal("Left-Click: Equip (+1)  •  Right-Click: Remove (-1)")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    private static ItemStack makeButton(Item icon, String name, ChatFormatting color, List<String> loreLines) {
        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(loreLines.stream()
                .map(l -> (Component) Component.literal(l).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                .toList()));
        return stack;
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        if (slotIndex < 0 || slotIndex >= 54) {
            return;
        }
        int totalPages = Math.max(1, (allPerks.size() + PERKS_PER_PAGE - 1) / PERKS_PER_PAGE);

        if (slotIndex < PERKS_PER_PAGE) {
            int idx = page * PERKS_PER_PAGE + slotIndex;
            if (idx >= 0 && idx < allPerks.size()) {
                RoundsPerk perk = allPerks.get(idx);
                if (buttonNum == 1) {
                    game.removeTestPerk(sp, perk);
                } else {
                    game.addTestPerk(sp, perk);
                }
                populate();
            }
            return;
        }

        switch (slotIndex) {
            case 45 -> {
                if (page > 0) {
                    SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.1f);
                    open(sp, game, page - 1);
                }
            }
            case 47 -> {
                game.toggleTitanTest(sp);
                populate();
            }
            case 48 -> {
                game.clearTestPerks(sp, false);
                populate();
            }
            case 49 -> {
                SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                TestingGroundsMenu.open(sp, game);
            }
            case 53 -> {
                if (page + 1 < totalPages) {
                    SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.2f);
                    open(sp, game, page + 1);
                }
            }
            default -> {}
        }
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
