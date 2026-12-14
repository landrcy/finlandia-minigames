package io.github.landrcy.finlandia.classtrees;

import io.github.landrcy.finlandia.FinlandiaMod;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 54-slot (6×9) <b>Interactive Visual Branching Evolution Tree GUI</b> for <b>Class Trees</b>:
 * <ul>
 *   <li><b>Row 0</b>: All 5 colored Class Tabs ({@code Sword, Archer, Axe, Magic, Brawler}), live Class Kill &amp; Prestige counter, Quick Drop button &amp; Prestige/Reset button!</li>
 *   <li><b>Row 1</b>: Tier-1 Starter Kit (center slot 13)</li>
 *   <li><b>Row 2</b>: Colored glass branching connectors splitting left &amp; right</li>
 *   <li><b>Row 3</b>: Tier-2 Branch A (slot 29) &amp; Tier-2 Branch B (slot 33) — unlocked at 3 Class Kills</li>
 *   <li><b>Row 4</b>: Colored glass branching connectors splitting into all 4 final evolutions</li>
 *   <li><b>Row 5</b>: All 4 Tier-3 Final Evolutions (slots 46, 48, 50, 52) — unlocked at 10 Class Kills, displaying each kit's custom vanilla-style weapon model!</li>
 * </ul>
 */
public final class ClassTreeMenu extends ChestMenu {

    private static final int SLOT_UNLOCK_ALL = 5;
    private static final int SLOT_STATS = 6;
    private static final int SLOT_DROP_NOW = 7;
    private static final int SLOT_PRESTIGE = 8;

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final ClassTreesGame game;
    private ClassBranch activeBranch;
    private final Map<Integer, ClassKit> kitSlots = new HashMap<>();

    private ClassTreeMenu(
            int syncId, Inventory playerInv, SimpleContainer container,
            ServerPlayer viewer, ClassTreesGame game, ClassBranch initialBranch
    ) {
        super(MenuType.GENERIC_9x6, syncId, playerInv, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        this.activeBranch = initialBranch != null ? initialBranch : ClassBranch.SWORD;
        populate();
    }

    public static void open(ServerPlayer player, ClassTreesGame game, ClassBranch branch) {
        ClassBranch b = branch != null ? branch : game.getStore().getOrCreate(player.getUUID()).getSelectedKit().branch;
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new ClassTreeMenu(syncId, inv, new SimpleContainer(54), player, game, b),
                Component.literal("✦ Class Trees — Evolution Tree").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        kitSlots.clear();

        ClassTreeStore.PlayerProgress prog = game.getStore().getOrCreate(viewer.getUUID());
        ClassKit equipped = prog.getSelectedKit();
        int branchKills = prog.getClassKills(activeBranch);

        // Dark sleek canvas background
        ItemStack bg = new ItemStack(Items.STAINED_GLASS_PANE.black());
        bg.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 54; i++) {
            container.setItem(i, bg.copy());
        }

        // Row 0 (Slots 0..4): 5 Colored Class Tabs!
        ClassBranch[] allBranches = ClassBranch.values();
        for (int i = 0; i < allBranches.length; i++) {
            ClassBranch b = allBranches[i];
            int k = prog.getClassKills(b);
            boolean viewing = (b == activeBranch);
            ItemStack tab = new ItemStack(b.tabIcon());
            tab.set(DataComponents.CUSTOM_NAME, Component.literal((viewing ? "▶ " : "") + b.displayName + " Class")
                    .withStyle(s -> s.withItalic(false).withColor(b.color).withBold(true)));
            if (viewing) {
                tab.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(b.tagline).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.literal("Class Kills: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                    .append(Component.literal(String.valueOf(k)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true))));
            lore.add(Component.literal("Unlocked: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                    .append(Component.literal(countUnlocked(b, k) + "/7 Kits").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN))));
            lore.add(Component.empty());
            lore.add(Component.literal(viewing ? "✓ Viewing this Class Tree" : "Click to inspect this Class Tree!")
                    .withStyle(s -> s.withItalic(false).withColor(viewing ? ChatFormatting.GREEN : ChatFormatting.AQUA)));
            tab.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(i, tab);
        }

        // Slot 5: One-Click Unlock All 35 Kits across all 5 Classes!
        boolean allUnlockedCheck = true;
        for (ClassBranch b : allBranches) {
            if (prog.getClassKills(b) < 10) {
                allUnlockedCheck = false;
                break;
            }
        }
        final boolean allUnlocked = allUnlockedCheck;
        ItemStack unlockAllBtn = new ItemStack(Items.EMERALD);
        unlockAllBtn.set(DataComponents.CUSTOM_NAME, Component.literal(allUnlocked ? "✓ All 35 Kits Unlocked!" : "✦ Unlock All Kits")
                .withStyle(s -> s.withItalic(false).withColor(allUnlocked ? ChatFormatting.GREEN : ChatFormatting.GOLD).withBold(true)));
        unlockAllBtn.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        unlockAllBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Instantly unlocks every Tier 1, Tier 2 & Tier 3 kit")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("across all 5 Class Trees (35/35 Kits)!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.empty(),
                Component.literal(allUnlocked ? "✓ Everything is already unlocked!" : "▶ Click to Unlock All 35 Kits!")
                        .withStyle(s -> s.withItalic(false).withColor(allUnlocked ? ChatFormatting.GREEN : ChatFormatting.YELLOW).withBold(true))
        )));
        container.setItem(SLOT_UNLOCK_ALL, unlockAllBtn);

        // Slot 6: Live Progress & Prestige Summary
        ItemStack stats = new ItemStack(Items.NETHER_STAR);
        stats.set(DataComponents.CUSTOM_NAME, Component.literal("★ " + activeBranch.displayName + " Progress")
                .withStyle(s -> s.withItalic(false).withColor(activeBranch.color).withBold(true)));
        stats.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Equipped Kit: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal(equipped.displayName).withStyle(s -> s.withItalic(false).withColor(equipped.branch.color).withBold(true))),
                Component.literal(activeBranch.displayName + " Kills: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(branchKills)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))),
                Component.literal("Total Kills: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(prog.totalKills)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE))),
                Component.literal("Prestige Stars: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal("★".repeat(Math.min(10, prog.prestige)) + (prog.prestige == 0 ? "0" : " (" + prog.prestige + ")"))
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))),
                Component.literal("1v1 Duel Wins: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(prog.duelWins)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)))
        )));
        container.setItem(SLOT_STATS, stats);

        // Slot 7: Drop Straight Into Battleground!
        ItemStack dropBtn = new ItemStack(Items.FEATHER);
        dropBtn.set(DataComponents.CUSTOM_NAME, Component.literal("⬇ Drop Into Arena!")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        dropBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Jump down right now with " + equipped.displayName + "!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(SLOT_DROP_NOW, dropBtn);

        // Slot 8: Prestige / Reset Tree Progress
        ItemStack prestigeBtn = new ItemStack(Items.EXPERIENCE_BOTTLE);
        prestigeBtn.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Prestige / Reset Trees")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        prestigeBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Resets all 5 Class Trees back to 0 kills.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("If any class reached 10+ kills, earn +1 ★ Prestige!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.empty(),
                Component.literal("Shift-Click to confirm Prestige / Reset!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
        )));
        container.setItem(SLOT_PRESTIGE, prestigeBtn);

        // Visual Branching Glass Connectors!
        boolean t2Unlocked = branchKills >= 3;
        boolean t3Unlocked = branchKills >= 10;
        ItemStack t2Pane = makeConnector(t2Unlocked ? activeBranch.unlockedPane() : Items.STAINED_GLASS_PANE.gray(),
                t2Unlocked ? "Tier 2 Unlocked!" : "Unlock Tier 2 at 3 " + activeBranch.displayName + " Kills",
                t2Unlocked ? activeBranch.color : ChatFormatting.DARK_GRAY);
        for (int slot : new int[]{20, 21, 22, 23, 24}) {
            container.setItem(slot, t2Pane.copy());
        }
        ItemStack t3Pane = makeConnector(t3Unlocked ? activeBranch.unlockedPane() : Items.STAINED_GLASS_PANE.gray(),
                t3Unlocked ? "Tier 3 Final Evolutions Unlocked!" : "Unlock Tier 3 at 10 " + activeBranch.displayName + " Kills",
                t3Unlocked ? activeBranch.color : ChatFormatting.DARK_GRAY);
        for (int slot : new int[]{37, 38, 39, 41, 42, 43}) {
            container.setItem(slot, t3Pane.copy());
        }

        // Populate All 7 Kits of the Active Class in their Exact Branching Tree Slots!
        for (ClassKit kit : ClassKit.kitsForBranch(activeBranch)) {
            kitSlots.put(kit.menuSlot, kit);
            boolean unlocked = kit.isUnlocked(branchKills);
            boolean selected = (kit == equipped);

            ItemStack icon;
            if (unlocked) {
                // Show the kit's ACTUAL custom vanilla-style weapon model right in the tree!
                if (kit.secondaryItem != null && kit.secondaryModel != null) {
                    icon = new ItemStack(kit.secondaryItem);
                    icon.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(kit.secondaryModel));
                } else {
                    icon = new ItemStack(kit.primaryItem);
                    if (kit.primaryModel != null) {
                        icon.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(kit.primaryModel));
                    }
                }
                if (selected) {
                    icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                }
            } else {
                icon = new ItemStack(Items.BARRIER);
            }

            String tierBadge = "[T" + kit.tier + "] ";
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(tierBadge + kit.displayName + (selected ? " ✓" : ""))
                    .withStyle(s -> s.withItalic(false)
                            .withColor(selected ? ChatFormatting.GREEN : (unlocked ? kit.branch.color : ChatFormatting.RED))
                            .withBold(true)));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(kit.description).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.literal("Stats: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(String.format("%.1f DMG | %.2f SPD | %s%.2f Reach",
                            kit.attackDamage, kit.attackSpeed, kit.reachBonus >= 0 ? "+" : "", kit.reachBonus))
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE))));
            if (kit.maxHpBonus != 0 || kit.speedAmp > 0 || kit.hasShield) {
                StringBuilder extra = new StringBuilder();
                if (kit.maxHpBonus != 0) extra.append(String.format("%+.0f❤ ", kit.maxHpBonus / 2.0));
                if (kit.speedAmp > 0) extra.append("Speed ").append(kit.speedAmp == 1 ? "I " : "II ");
                if (kit.jumpAmp > 0) extra.append("Jump ").append(kit.jumpAmp == 1 ? "I " : "II ");
                if (kit.hasShield) extra.append("Shield ");
                if (kit.diamondChest) extra.append("Dia Chest ");
                lore.add(Component.literal("Bonus: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(extra.toString().trim()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))));
            }
            lore.add(Component.literal("RMB Ability — " + kit.abilityName + ":")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
            lore.add(Component.literal("  " + kit.abilityDescription)
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
            lore.add(Component.empty());

            if (selected) {
                lore.add(Component.literal("✓ CURRENTLY EQUIPPED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
            } else if (unlocked) {
                lore.add(Component.literal("▶ Click to Equip!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
            } else {
                lore.add(Component.literal("🔒 LOCKED — Needs " + kit.requiredKills + " " + activeBranch.displayName + " Kills (" + branchKills + "/" + kit.requiredKills + ")")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)));
            }
            icon.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(kit.menuSlot, icon);
        }

        broadcastChanges();
    }

    private static ItemStack makeConnector(net.minecraft.world.item.Item pane, String label, ChatFormatting color) {
        ItemStack st = new ItemStack(pane);
        st.set(DataComponents.CUSTOM_NAME, Component.literal(label).withStyle(s -> s.withItalic(false).withColor(color)));
        return st;
    }

    private static int countUnlocked(ClassBranch b, int kills) {
        int c = 0;
        for (ClassKit k : ClassKit.kitsForBranch(b)) {
            if (k.isUnlocked(kills)) c++;
        }
        return c;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId < 0 || slotId >= 54 || !(player instanceof ServerPlayer sp)) {
            return;
        }
        // Row 0 Class Tabs
        ClassBranch[] allBranches = ClassBranch.values();
        if (slotId >= 0 && slotId < allBranches.length) {
            this.activeBranch = allBranches[slotId];
            SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.2f);
            populate();
            return;
        }

        if (slotId == SLOT_UNLOCK_ALL) {
            game.getStore().unlockAllClasses(sp.getUUID());
            SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.95f, 1.2f);
            sp.sendSystemMessage(Component.literal("✦ UNLOCKED ALL 35 KITS across all 5 Class Trees! Pick any evolution you want!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            populate();
            return;
        }

        if (slotId == SLOT_DROP_NOW) {
            sp.closeContainer();
            game.dropPlayerIntoArena(sp);
            return;
        }

        if (slotId == SLOT_PRESTIGE) {
            if (input == ContainerInput.QUICK_MOVE) {
                boolean prestiged = game.getStore().prestigeOrReset(sp.getUUID());
                SoundHelper.play(sp, prestiged ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ANVIL_USE, 0.9f, 1.15f);
                sp.sendSystemMessage(Component.literal(prestiged
                                ? "✦ PRESTIGE EARNED! All 5 Class Trees reset — climb again with a new ★ Prestige Star!"
                                : "↺ Class Trees progress reset back to Starter kits.")
                        .withStyle(prestiged ? ChatFormatting.GOLD : ChatFormatting.YELLOW, ChatFormatting.BOLD));
                populate();
            } else {
                SoundHelper.play(sp, SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                sp.sendSystemMessage(Component.literal("Shift-Click the Prestige button to confirm resetting all 5 Class Trees!")
                        .withStyle(ChatFormatting.RED));
            }
            return;
        }

        ClassKit clicked = kitSlots.get(slotId);
        if (clicked != null) {
            int kills = game.getStore().getOrCreate(sp.getUUID()).getClassKills(clicked.branch);
            if (!clicked.isUnlocked(kills)) {
                SoundHelper.play(sp, SoundEvents.VILLAGER_NO, 0.8f, 0.9f);
                sp.sendSystemMessage(Component.literal("Locked! Get " + (clicked.requiredKills - kills)
                                + " more " + clicked.branch.displayName + " kill(s) to unlock " + clicked.displayName + "!")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            game.selectKit(sp, clicked);
            SoundHelper.play(sp, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.35f);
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
