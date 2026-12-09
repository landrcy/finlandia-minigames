package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom 54-slot Hypixel-style Team Upgrades GUI opened when right-clicking the Upgrades Villager.
 * <p>
 * Spends <b>Diamonds</b> across tabbed sections:
 * <ul>
 *     <li><b>All Upgrades</b> — quick combined view</li>
 *     <li><b>Player Upgrades (Diamonds)</b> — Sharpened Swords, Reinforced Armor I-IV, Maniac Miner I-II</li>
 *     <li><b>Base &amp; Traps (Diamonds)</b> — Iron Forge I-IV, Heal Pool, and 4 Base Traps + 3-slot Trap Queue</li>
 * </ul>
 */
public final class BedWarsUpgradeMenu extends ChestMenu {

    public enum UpgradeTab {
        ALL("All Upgrades", Items.NETHER_STAR),
        PLAYER("Player Upgrades", Items.DIAMOND_SWORD),
        BASE("Base & Traps", Items.BEACON);

        private final String title;
        private final Item icon;

        UpgradeTab(String title, Item icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    private enum ActionKind {
        SHARPNESS,
        PROTECTION,
        HASTE,
        TEAM_CHESTPLATES,
        FORGE,
        HEAL_POOL,
        BASE_SPEED,
        BASE_HASTE,
        TRAP_BLINDNESS,
        TRAP_COUNTER,
        TRAP_ALARM,
        TRAP_FATIGUE
    }

    public static final int BASE_SPEED_COST = 3;
    public static final int BASE_HASTE_COST = 1;
    public static final int TEAM_CHESTPLATES_COST = 32;
    public static final String SPEED_POOL_NAME = "Speed Pool";
    public static final String HASTE_POOL_NAME = "Haste Pool";
    public static final String TEAM_CHESTPLATES_NAME = "Team Chestplates";

    private static final int[] PROTECTION_COSTS = {2, 4, 8, 16};
    private static final int[] HASTE_COSTS = {2, 4};
    private static final int[] FORGE_COSTS = {2, 4, 6, 8};

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final BedWarsSession session;
    private final BedWarsTeamState teamState;

    private UpgradeTab activeTab = UpgradeTab.ALL;
    private final Map<Integer, ActionKind> slotActions = new HashMap<>();

    private BedWarsUpgradeMenu(
            int containerId,
            Inventory playerInventory,
            SimpleContainer container,
            ServerPlayer viewer,
            BedWarsSession session,
            BedWarsTeamState teamState
    ) {
        super(MenuType.GENERIC_9x6, containerId, playerInventory, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.session = session;
        this.teamState = teamState;
        populate();
    }

    public static void open(ServerPlayer player, BedWarsSession session, BedWarsTeamState teamState) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new BedWarsUpgradeMenu(syncId, inv, new SimpleContainer(54), player, session, teamState),
                Component.literal("Upgrades & Traps").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        slotActions.clear();

        // Row 0: Tabs
        UpgradeTab[] tabs = UpgradeTab.values();
        for (int i = 0; i < tabs.length; i++) {
            UpgradeTab tab = tabs[i];
            boolean selected = tab == activeTab;
            ItemStack icon = new ItemStack(tab.icon);
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(tab.title)
                    .withStyle(s -> s.withItalic(false)
                            .withColor(selected ? ChatFormatting.AQUA : ChatFormatting.YELLOW)
                            .withBold(selected)));
            icon.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(selected ? "Currently viewing" : "Click to switch tab!")
                            .withStyle(s -> s.withItalic(false).withColor(selected ? ChatFormatting.GREEN : ChatFormatting.GRAY))
            )));
            container.setItem(i, icon);
        }

        // Row 1: Glass divider with cyan indicator under active tab
        for (int i = 0; i < 9; i++) {
            boolean active = i == activeTab.ordinal();
            ItemStack pane = new ItemStack(active ? Items.STAINED_GLASS_PANE.lightBlue() : Items.STAINED_GLASS_PANE.gray());
            pane.set(DataComponents.CUSTOM_NAME, Component.literal(active ? "▼ " + activeTab.title : " ")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            container.setItem(9 + i, pane);
        }

        // Populate upgrades according to active tab
        if (activeTab == UpgradeTab.ALL || activeTab == UpgradeTab.PLAYER) {
            placeUpgrade(19, ActionKind.SHARPNESS, Items.IRON_SWORD, "Sharpened Swords",
                    "Makes your team's swords hit harder.",
                    teamState.getSharpnessLevel(), 1, new int[]{4});
            placeUpgrade(20, ActionKind.PROTECTION, Items.IRON_CHESTPLATE, "Reinforced Armor",
                    "Hardens your team's armor against incoming hits.",
                    teamState.getProtectionLevel(), 4, PROTECTION_COSTS);
            placeUpgrade(21, ActionKind.HASTE, Items.GOLDEN_PICKAXE, "Maniac Miner",
                    "Your team mines blocks faster everywhere.",
                    teamState.getHasteLevel(), 2, HASTE_COSTS);
            placeUpgrade(22, ActionKind.TEAM_CHESTPLATES, Items.DIAMOND_CHESTPLATE, TEAM_CHESTPLATES_NAME,
                    "Equips every teammate with a chestplate matching their armor tier.",
                    teamState.hasTeamChestplates() ? 1 : 0, 1, new int[]{TEAM_CHESTPLATES_COST});
        }

        if (activeTab == UpgradeTab.ALL || activeTab == UpgradeTab.BASE) {
            int forgeSlot = activeTab == UpgradeTab.ALL ? 23 : 19;
            int healSlot = activeTab == UpgradeTab.ALL ? 24 : 20;
            int speedSlot = activeTab == UpgradeTab.ALL ? 25 : 21;
            int hasteSlot = activeTab == UpgradeTab.ALL ? 33 : 22;
            placeUpgrade(forgeSlot, ActionKind.FORGE, Items.FURNACE, "Iron Forge",
                    "Speeds up resource spawning on your island.",
                    teamState.getForgeLevel(), 4, FORGE_COSTS);
            placeUpgrade(healSlot, ActionKind.HEAL_POOL, Items.BEACON, "Heal Pool",
                    "Gently heals teammates near your base.",
                    teamState.hasHealPool() ? 1 : 0, 1, new int[]{1});
            placeUpgrade(speedSlot, ActionKind.BASE_SPEED, Items.SUGAR, SPEED_POOL_NAME,
                    "Boosts teammates' speed around your base.",
                    teamState.hasBaseSpeed() ? 1 : 0, 1, new int[]{BASE_SPEED_COST});
            placeUpgrade(hasteSlot, ActionKind.BASE_HASTE, Items.DIAMOND_PICKAXE, HASTE_POOL_NAME,
                    "Boosts teammates' mining speed around your base.",
                    teamState.hasBaseHaste() ? 1 : 0, 1, new int[]{BASE_HASTE_COST});

            // Traps row
            placeTrapOffer(28, ActionKind.TRAP_BLINDNESS, Items.TRIPWIRE_HOOK, BedWarsTeamState.TrapType.ITS_A_TRAP);
            placeTrapOffer(29, ActionKind.TRAP_COUNTER, Items.FEATHER, BedWarsTeamState.TrapType.COUNTER_OFFENSIVE);
            placeTrapOffer(30, ActionKind.TRAP_ALARM, Items.REDSTONE_TORCH, BedWarsTeamState.TrapType.ALARM);
            placeTrapOffer(31, ActionKind.TRAP_FATIGUE, Items.IRON_PICKAXE, BedWarsTeamState.TrapType.MINER_FATIGUE);
        }

        // Bottom Row (slots 48, 49, 50): Live 3-slot Trap Queue display
        List<BedWarsTeamState.TrapType> queued = new ArrayList<>(teamState.getTraps());
        for (int i = 0; i < BedWarsTeamState.MAX_TRAPS; i++) {
            int slot = 48 + i;
            if (i < queued.size()) {
                BedWarsTeamState.TrapType trap = queued.get(i);
                ItemStack activeTrap = new ItemStack(Items.STAINED_GLASS.lime());
                activeTrap.set(DataComponents.CUSTOM_NAME, Component.literal("Trap #" + (i + 1) + ": " + trap.getDisplayName())
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)));
                activeTrap.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal(trap.getDescription()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )));
                container.setItem(slot, activeTrap);
            } else {
                ItemStack emptyTrap = new ItemStack(Items.STAINED_GLASS.lightGray());
                emptyTrap.set(DataComponents.CUSTOM_NAME, Component.literal("Trap #" + (i + 1) + ": No Trap!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
                emptyTrap.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("Purchase a trap above to arm this slot!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )));
                container.setItem(slot, emptyTrap);
            }
        }

        broadcastChanges();
    }

    private void placeUpgrade(
            int slot,
            ActionKind kind,
            Item icon,
            String name,
            String description,
            int currentTier,
            int maxTier,
            int[] tierCosts
    ) {
        slotActions.put(slot, kind);
        boolean maxed = currentTier >= maxTier;
        int nextCost = maxed ? 0 : tierCosts[currentTier];
        int diamondsHave = BedWarsShopCatalog.Currency.DIAMOND.countIn(viewer);
        boolean canAfford = !maxed && diamondsHave >= nextCost;

        ItemStack stack = new ItemStack(icon, Math.max(1, currentTier == 0 ? 1 : currentTier));
        ChatFormatting titleColor = maxed ? ChatFormatting.GREEN : (canAfford ? ChatFormatting.YELLOW : ChatFormatting.RED);
        String tierLabel = maxTier > 1 ? " " + roman(Math.min(maxTier, currentTier + (maxed ? 0 : 1))) : "";
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name + tierLabel)
                .withStyle(s -> s.withItalic(false).withColor(titleColor).withBold(maxed)));

        List<Component> lore = new ArrayList<>();
        for (String line : BedWarsShopCatalog.wrapDescription(description, 34)) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());

        for (int i = 0; i < tierCosts.length; i++) {
            boolean unlocked = i < currentTier;
            String label = tierCosts.length == 1
                    ? "Cost: " + tierCosts[i] + " Diamonds"
                    : "Tier " + (i + 1) + ": " + tierCosts[i] + " Diamonds";
            lore.add(Component.literal((unlocked ? "✔ " : "• ") + label)
                    .withStyle(s -> s.withItalic(false).withColor(unlocked ? ChatFormatting.GREEN : ChatFormatting.AQUA)));
        }

        lore.add(Component.empty());
        if (maxed) {
            lore.add(Component.literal("UNLOCKED / MAXED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else if (canAfford) {
            lore.add(Component.literal("Click to purchase!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
        } else {
            lore.add(Component.literal("You don't have enough Diamonds! (" + diamondsHave + "/" + nextCost + ")")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
        }

        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (!maxed) {
            BedWarsShopCatalog.tagShopCostBadge(stack, BedWarsShopCatalog.Currency.DIAMOND, nextCost);
        }
        container.setItem(slot, stack);
    }

    private void placeTrapOffer(int slot, ActionKind kind, Item icon, BedWarsTeamState.TrapType trap) {
        slotActions.put(slot, kind);
        int cost = teamState.getNextTrapCost();
        boolean full = cost < 0;
        int have = BedWarsShopCatalog.Currency.DIAMOND.countIn(viewer);
        boolean canAfford = !full && have >= cost;

        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(trap.getDisplayName())
                .withStyle(s -> s.withItalic(false).withColor(canAfford ? ChatFormatting.YELLOW : ChatFormatting.RED)));

        List<Component> lore = new ArrayList<>();
        for (String line : BedWarsShopCatalog.wrapDescription(trap.getDescription(), 34)) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());
        if (full) {
            lore.add(Component.literal("Trap queue is full (3/3)!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
        } else {
            lore.add(BedWarsShopCatalog.formatCostLine(BedWarsShopCatalog.Currency.DIAMOND, cost)
                    .copy().withStyle(s -> s.withItalic(false)));
            lore.add(Component.empty());
            lore.add(Component.literal(canAfford ? "Click to queue trap!" : "You don't have enough Diamonds!")
                    .withStyle(s -> s.withItalic(false).withColor(canAfford ? ChatFormatting.YELLOW : ChatFormatting.RED)));
        }

        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (!full) {
            BedWarsShopCatalog.tagShopCostBadge(stack, BedWarsShopCatalog.Currency.DIAMOND, cost);
        }
        container.setItem(slot, stack);
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) {
            return;
        }
        if (slotId < 54) {
            if (slotId < UpgradeTab.values().length) {
                activeTab = UpgradeTab.values()[slotId];
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                populate();
                return;
            }
            ActionKind action = slotActions.get(slotId);
            if (action != null) {
                executeAction(action);
                populate();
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
        return session.isActive()
                && session.isParticipant(player.getUUID())
                && !session.isGhost(player.getUUID());
    }

    private void executeAction(ActionKind action) {
        switch (action) {
            case SHARPNESS -> {
                if (teamState.getSharpnessLevel() >= 1) {
                    fail("Your team already has Sharpened Swords!");
                    return;
                }
                if (!consumeDiamonds(4)) {
                    return;
                }
                teamState.setSharpnessLevel(1);
                session.applyTeamUpgradesToOnlineMembers(teamState.getColor());
                announceUpgrade("Sharpened Swords I");
            }
            case PROTECTION -> {
                int lvl = teamState.getProtectionLevel();
                if (lvl >= PROTECTION_COSTS.length) {
                    fail("Reinforced Armor is already maxed!");
                    return;
                }
                if (!consumeDiamonds(PROTECTION_COSTS[lvl])) {
                    return;
                }
                teamState.setProtectionLevel(lvl + 1);
                session.applyTeamUpgradesToOnlineMembers(teamState.getColor());
                announceUpgrade("Reinforced Armor " + roman(lvl + 1));
            }
            case HASTE -> {
                int lvl = teamState.getHasteLevel();
                if (lvl >= HASTE_COSTS.length) {
                    fail("Maniac Miner is already maxed!");
                    return;
                }
                if (!consumeDiamonds(HASTE_COSTS[lvl])) {
                    return;
                }
                teamState.setHasteLevel(lvl + 1);
                session.applyTeamUpgradesToOnlineMembers(teamState.getColor());
                announceUpgrade("Maniac Miner " + roman(lvl + 1));
            }
            case TEAM_CHESTPLATES -> {
                if (teamState.hasTeamChestplates()) {
                    fail("Your team already has " + TEAM_CHESTPLATES_NAME + "!");
                    return;
                }
                if (!consumeDiamonds(TEAM_CHESTPLATES_COST)) {
                    return;
                }
                teamState.setTeamChestplates(true);
                session.applyTeamUpgradesToOnlineMembers(teamState.getColor());
                announceUpgrade(TEAM_CHESTPLATES_NAME);
            }
            case FORGE -> {
                int lvl = teamState.getForgeLevel();
                if (lvl >= FORGE_COSTS.length) {
                    fail("Iron Forge is already maxed!");
                    return;
                }
                if (!consumeDiamonds(FORGE_COSTS[lvl])) {
                    return;
                }
                teamState.setForgeLevel(lvl + 1);
                announceUpgrade("Iron Forge " + roman(lvl + 1));
            }
            case HEAL_POOL -> {
                if (teamState.hasHealPool()) {
                    fail("Your base already has a Heal Pool!");
                    return;
                }
                if (!consumeDiamonds(1)) {
                    return;
                }
                teamState.setHealPool(true);
                announceUpgrade("Heal Pool");
            }
            case BASE_SPEED -> {
                if (teamState.hasBaseSpeed()) {
                    fail("Your base already has a " + SPEED_POOL_NAME + "!");
                    return;
                }
                if (!consumeDiamonds(BASE_SPEED_COST)) {
                    return;
                }
                teamState.setBaseSpeed(true);
                announceUpgrade(SPEED_POOL_NAME);
            }
            case BASE_HASTE -> {
                if (teamState.hasBaseHaste()) {
                    fail("Your base already has a " + HASTE_POOL_NAME + "!");
                    return;
                }
                if (!consumeDiamonds(BASE_HASTE_COST)) {
                    return;
                }
                teamState.setBaseHaste(true);
                session.applyTeamUpgradesToOnlineMembers(teamState.getColor());
                announceUpgrade(HASTE_POOL_NAME);
            }
            case TRAP_BLINDNESS -> buyTrap(BedWarsTeamState.TrapType.ITS_A_TRAP);
            case TRAP_COUNTER -> buyTrap(BedWarsTeamState.TrapType.COUNTER_OFFENSIVE);
            case TRAP_ALARM -> buyTrap(BedWarsTeamState.TrapType.ALARM);
            case TRAP_FATIGUE -> buyTrap(BedWarsTeamState.TrapType.MINER_FATIGUE);
        }
    }

    private void buyTrap(BedWarsTeamState.TrapType trap) {
        int cost = teamState.getNextTrapCost();
        if (cost < 0) {
            fail("Trap queue is full (3/3)!");
            return;
        }
        if (!consumeDiamonds(cost)) {
            return;
        }
        teamState.queueTrap(trap);
        announceUpgrade(trap.getDisplayName());
    }

    private boolean consumeDiamonds(int cost) {
        if (!BedWarsShopCatalog.Currency.DIAMOND.consume(viewer, cost)) {
            int need = Math.max(1, cost - BedWarsShopCatalog.Currency.DIAMOND.countIn(viewer));
            fail("You don't have enough Diamonds! Need " + need + " more!");
            return false;
        }
        return true;
    }

    private void announceUpgrade(String upgradeName) {
        session.broadcastToTeam(
                teamState.getColor(),
                Component.literal(viewer.getName().getString()).withStyle(ChatFormatting.GREEN)
                        .append(Component.literal(" purchased ").withStyle(ChatFormatting.GREEN))
                        .append(Component.literal(upgradeName).withStyle(ChatFormatting.GOLD))
        );
        for (ServerPlayer mate : session.getOnlineTeamMembers(teamState.getColor())) {
            SoundHelper.play(mate, SoundEvents.NOTE_BLOCK_PLING, 0.9f, 2.0f);
        }
    }

    private void fail(String message) {
        SoundHelper.play(viewer, SoundEvents.VILLAGER_NO, 0.9f, 1.0f);
        viewer.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> String.valueOf(n);
        };
    }
}
