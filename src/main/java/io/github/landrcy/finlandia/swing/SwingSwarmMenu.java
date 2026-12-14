package io.github.landrcy.finlandia.swing;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Sleek 27-slot <b>Swing Swarm Command Menu</b> for spawning clones, picking individual clones
 * ({@code ALL} or {@code #1..#10}), triggering Full-Body Dissolve / Reassemble, and launching Swarm Specials!
 */
public final class SwingSwarmMenu extends ChestMenu {

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final SwingEngine engine;

    private SwingSwarmMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, SwingEngine engine) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.engine = engine;
        populate();
    }

    public static void open(ServerPlayer player, SwingEngine engine) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new SwingSwarmMenu(syncId, inv, new SimpleContainer(27), player, engine),
                Component.literal("👥 Swarm Command Center").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        SwingSwarmManager mgr = engine.getSwarmManager();
        SwingSwarmManager.PlayerSwarm ps = mgr.getOrCreateSwarm(viewer.getUUID());
        int count = ps.clones.size();

        // Row 1: Spawn, Full-Body Dissolve/Reassemble, Recall, Specials
        container.setItem(0, makeIcon(Items.PLAYER_HEAD, "+1 Summon Mini-Clone", ChatFormatting.AQUA,
                List.of("Spawns 1 tiny clone of your exact skin!", "Active: " + count + "/" + SwingSwarmManager.MAX_CLONES), false));
        container.setItem(1, makeIcon(Items.ARMOR_STAND, "+5 Summon Mini-Squad", ChatFormatting.GREEN,
                List.of("Summons 5 mini-clones around your legs!", "They mimic Swords, Bows & Blocks!"), false));
        container.setItem(2, makeIcon(Items.ECHO_SHARD,
                ps.fullBodySwarmActive ? "✨ Reassemble Full Body!" : "🧩 Full-Body Dissolve into Swarm!",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        ps.fullBodySwarmActive
                                ? "All clones leap back together (Legs→Torso→Arms→Head)!"
                                : "Head→Arms→Torso→Legs jump off into mini-clones!",
                        "Become fully tiny inside your swarm!"
                ), true));
        container.setItem(3, makeIcon(Items.COMPASS, "📍 Recall All to Legs", ChatFormatting.YELLOW,
                List.of("All clones march back to follow around your legs"), false));
        container.setItem(4, makeIcon(Items.TNT, "💥 Special: Swarm Dogpile", ChatFormatting.RED,
                List.of("Launches ALL clones flying onto your crosshair target!"), false));
        container.setItem(5, makeIcon(Items.LADDER, "🗼 Special: Living Swarm Tower", ChatFormatting.AQUA,
                List.of("Clones stack on each other's shoulders & boost you up!"), false));
        container.setItem(6, makeIcon(Items.ENDER_PEARL, "🌀 Special: 360° Decoy Scatter", ChatFormatting.LIGHT_PURPLE,
                List.of("All clones burst outward so nobody knows who's real!"), false));
        container.setItem(7, makeIcon(Items.IRON_PICKAXE, "🧹 Clear Mini-Pillars", ChatFormatting.GRAY,
                List.of("Removes blocks placed by your mini-builders (" + ps.placedMiniBlocks.size() + ")"), false));
        container.setItem(8, makeIcon(Items.BARRIER, "✕ Dismiss All Clones", ChatFormatting.RED,
                List.of("Removes all active mini-clones"), false));

        // Row 2 & 3: Individual Clone Selection (Slot 9 = ALL, Slots 10..19 = Clone #1..#10!)
        boolean allSel = ps.selectedIndex < 0;
        container.setItem(9, makeIcon(Items.NETHER_STAR,
                (allSel ? "✔ " : "") + "Select ALL Clones (" + count + ")",
                allSel ? ChatFormatting.GOLD : ChatFormatting.AQUA,
                List.of("Command every mini-clone at once!"), allSel));

        for (int i = 0; i < ps.clones.size() && i < 10; i++) {
            SwingSwarmManager.MiniClone mc = ps.clones.get(i);
            boolean sel = (ps.selectedIndex == i);
            container.setItem(10 + i, makeIcon(Items.PLAYER_HEAD,
                    (sel ? "★ " : "") + "Control Clone #" + mc.slotNumber,
                    sel ? ChatFormatting.GOLD : ChatFormatting.WHITE,
                    List.of(
                            "Order: " + mc.order.name(),
                            sel ? "✔ INDIVIDUALLY SELECTED" : "Click to control ONLY Clone #" + mc.slotNumber + "!"
                    ), sel));
        }
    }

    private static ItemStack makeIcon(Item item, String title, ChatFormatting color, List<String> loreLines, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput inputType, Player player) {
        if (slotId < 0 || slotId >= 27 || !(viewer.level() instanceof ServerLevel level)) return;
        SwingSwarmManager mgr = engine.getSwarmManager();
        switch (slotId) {
            case 0 -> mgr.spawnPack(level, viewer, 1);
            case 1 -> mgr.spawnPack(level, viewer, 5);
            case 2 -> {
                mgr.toggleFullBodySwarm(level, viewer);
                viewer.closeContainer();
                return;
            }
            case 3 -> mgr.recallAllToFollow(viewer);
            case 4 -> {
                mgr.triggerSwarmSpecial(level, viewer, 0);
                viewer.closeContainer();
                return;
            }
            case 5 -> {
                mgr.triggerSwarmSpecial(level, viewer, 1);
                viewer.closeContainer();
                return;
            }
            case 6 -> {
                mgr.triggerSwarmSpecial(level, viewer, 2);
                viewer.closeContainer();
                return;
            }
            case 7 -> mgr.clearMiniBlocks(level, mgr.getOrCreateSwarm(viewer.getUUID()));
            case 8 -> {
                mgr.dismissAll(level, viewer, true);
                engine.refreshAttributesForPlayer(viewer);
            }
            case 9 -> mgr.selectCloneIndex(viewer, -1);
            default -> {
                if (slotId >= 10 && slotId < 20) {
                    mgr.selectCloneIndex(viewer, slotId - 10);
                    viewer.closeContainer();
                    return;
                }
            }
        }
        populate();
        broadcastChanges();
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
