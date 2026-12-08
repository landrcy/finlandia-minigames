package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.landrcy.finlandia.network.AdminPanelActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Secret tabbed Admin Control Console opened by authorized OP / Singleplayer Host players
 * via the {@code P} key (or hidden {@code /fadmin} command). Automatically focuses the tab
 * for whichever Finlandia minigame the player is currently in, while allowing 1-click access
 * to ALL 7 games + Global/Hub/Player controls.
 */
public final class AdminPanelScreen extends Screen {

    private static final int PANEL_W = 392;
    private static final int PANEL_H = 224;

    private static final int BG_BACKDROP = 0x90070A12;
    private static final int CARD_BG = 0xEC0D121D;
    private static final int HEADER_BG = 0xF5141C2D;
    private static final int BORDER_GOLD = 0xAAFFAA00;
    private static final int BORDER_SUBTLE = 0x66475569;
    private static final int ACCENT_CYAN = 0xFF38BDF8;

    private record TabDef(String id, String label, int accentColor, List<ActionDef> actions) {}
    private record ActionDef(String actionId, String label, boolean closeAfterClick) {}

    private static final List<TabDef> TABS = List.of(
            new TabDef("global", "Global / Hub", 0xFF38BDF8, List.of(
                    new ActionDef("heal_full", "♥ Full Heal & Feed", false),
                    new ActionDef("toggle_flight", "✈ Toggle Flight", false),
                    new ActionDef("cycle_gamemode", "⚙ Cycle Gamemode", false),
                    new ActionDef("clear_effects", "✦ Clear Effects", false),
                    new ActionDef("tp_hub", "⌂ Warp to Sky Hub", true),
                    new ActionDef("tp_survival", "🌲 Warp to Survival", true),
                    new ActionDef("rebuild_hub", "🏗 Rebuild Sky Hub", false),
                    new ActionDef("stop_all", "⛔ Stop All Games", false),
                    new ActionDef("set_day", "☀ Day + Clear Sky", false),
                    new ActionDef("give_star", "★ Give Menu Star", false)
            )),
            new TabDef("bedwars", "Bed Wars", 0xFFEF4444, List.of(
                    new ActionDef("join", "🛏 Join Bed Wars", true),
                    new ActionDef("force_start", "▶ Force Start Match", true),
                    new ActionDef("force_stop", "⏹ Force Stop & Reset", false),
                    new ActionDef("give_resources", "💎 +64 Iron/Gold +16 Dia/Em", false),
                    new ActionDef("max_upgrades", "⬆ Max All Team Upgrades", false),
                    new ActionDef("destroy_beds", "💥 Destroy All Beds", false),
                    new ActionDef("advance_tier", "⚡ Max Gen Tiers (III)", false),
                    new ActionDef("map_cycle", "🗺 Cycle Bed Wars Map", false),
                    new ActionDef("mode_cycle", "👥 Cycle Team Mode", false),
                    new ActionDef("give_sonic", "🔊 Sonic Boom + KB Stick", false)
            )),
            new TabDef("skywars", "SkyWars", 0xFF22D3EE, List.of(
                    new ActionDef("join", "☁ Join SkyWars", true),
                    new ActionDef("force_start", "▶ Force Start Match", true),
                    new ActionDef("force_stop", "⏹ Reset to Lobby", false),
                    new ActionDef("refill_chests", "📦 Refill All Chests", false),
                    new ActionDef("map_cycle", "🗺 Cycle All 8 Maps", false),
                    new ActionDef("map_medium", "❄ Map: Frostspire (8P)", false),
                    new ActionDef("map_mega", "✨ Map: Aetherium (16P)", false),
                    new ActionDef("give_mid_gear", "⚔ Mid Diamond Kit", false),
                    new ActionDef("give_pearls", "🟣 +16 Pearls & Stone", false),
                    new ActionDef("give_wind", "💨 +32 Wind Charges & Bow", false)
            )),
            new TabDef("pillars", "Pillars", 0xFFC084FC, List.of(
                    new ActionDef("join", "🏛 Join Pillars", true),
                    new ActionDef("force_start", "▶ Force Start Match", true),
                    new ActionDef("force_stop", "⏹ Reset to Lobby", false),
                    new ActionDef("drop_item", "🎁 Drop Random Item", false),
                    new ActionDef("drop_5_items", "✨ Drop 5 Random Items", false),
                    new ActionDef("give_chaos", "🔥 Fireballs + Bridge Eggs", false),
                    new ActionDef("give_kb", "💨 KB II Stick + Pearls", false),
                    new ActionDef("give_totem", "🛡 2 Totems + 4 Gapples", false),
                    new ActionDef("toggle_ready", "✔ Toggle Ready", false),
                    new ActionDef("tp_top", "⬆ Warp Above Arena", true)
            )),
            new TabDef("ffa", "FFA", 0xFFF59E0B, List.of(
                    new ActionDef("join", "⚔ Join FFA", true),
                    new ActionDef("rotate_now", "🌍 Rotate 16×16 Chunks", false),
                    new ActionDef("drop_now", "🪂 Sky-Drop Into Arena", true),
                    new ActionDef("to_lobby", "🧰 Return to Kit Lobby", true),
                    new ActionDef("give_op_kit", "👑 Equip Max OP Kit", false),
                    new ActionDef("give_totems", "🛡 +3 Totems & Wind", false),
                    new ActionDef("grant_kill", "💀 Trigger Kill Refresh", false),
                    new ActionDef("reset_timer", "⏱ Reset 10:00 Timer", false),
                    new ActionDef("clear_void_blocks", "🧹 Clear Void Blocks", false),
                    new ActionDef("heal_full", "♥ Full Heal + Resist", false)
            )),
            new TabDef("pit", "The Pit", 0xFFEAB308, List.of(
                    new ActionDef("join", "🏟 Join The Pit", true),
                    new ActionDef("add_gold_500", "🪙 +500 Gold", false),
                    new ActionDef("add_gold_5000", "💰 +5,000 Gold", false),
                    new ActionDef("add_xp_250", "⭐ +250 XP (+2.5 Lv)", false),
                    new ActionDef("boost_streak", "🔥 +5 Streak (Bounty)", false),
                    new ActionDef("unlock_perks", "✨ Unlock All 6 Perks", false),
                    new ActionDef("give_diamond_kit", "💎 Diamond Kit + GHeads", false),
                    new ActionDef("give_gheads", "👑 +4 Golden Heads", false),
                    new ActionDef("tp_skydome", "☁ Warp to Sky-Dome", true),
                    new ActionDef("open_shop", "🛒 Open Pit Shop", true)
            )),
            new TabDef("arbalist", "Arbalist", 0xFFFB7185, List.of(
                    new ActionDef("join", "🏹 Join Arbalist", true),
                    new ActionDef("end_run", "⏹ End / Reset Run", false),
                    new ActionDef("add_treasure", "💰 +500 Treasure", false),
                    new ActionDef("clear_mobs", "💀 Clear Dungeon Mobs", false),
                    new ActionDef("heal_full", "♥ Full Heal + Regen", false),
                    new ActionDef("give_arrows", "🏹 Crossbow + 64 Arrows", false),
                    new ActionDef("give_totem", "🛡 2 Totems + 8 Gapples", false),
                    new ActionDef("tp_lobby", "🏰 Warp to Castle Hub", true),
                    new ActionDef("difficulty_normal", "⚔ Set Normal Diff", false),
                    new ActionDef("give_speed", "⚡ Speed II + Night Vis", false)
            )),
            new TabDef("makerswars", "Makers Wars", 0xFFFB923C, List.of(
                    new ActionDef("join", "🌋 Join Makers Wars", true),
                    new ActionDef("reload_map", "🔄 Reload Map (mw:load)", false),
                    new ActionDef("tp_lobby", "🏛 Warp to MW Lobby", true),
                    new ActionDef("clear_mobs", "💀 Clear Hostile Mobs", false),
                    new ActionDef("heal_full", "♥ Full Heal + Absorb", false),
                    new ActionDef("give_op_gear", "⚔ Diamond PvP Kit", false),
                    new ActionDef("give_blocks", "🧱 +64 Wool & Gapples", false),
                    new ActionDef("give_pearls", "🟣 +16 Ender Pearls", false),
                    new ActionDef("toggle_flight", "✈ Toggle Flight", false),
                    new ActionDef("tp_hub", "⌂ Return to Sky Hub", true)
            )),
            new TabDef("advancementhunters", "Adv. Hunt", 0xFF4ADE80, List.of(
                    new ActionDef("join", "★ Join Adv. Hunters", true),
                    new ActionDef("force_start", "▶ Force Start Hunt", true),
                    new ActionDef("force_stop", "⏹ Reset to Lobby", false),
                    new ActionDef("reroll_target", "🎲 Reroll Target Now", false),
                    new ActionDef("complete_target", "✔ Score Current Target", false),
                    new ActionDef("toggle_pvp", "⚔ Toggle PvP", false),
                    new ActionDef("cycle_dim", "🌍 Cycle Dimension Pool", false),
                    new ActionDef("cycle_diff", "⭐ Cycle Difficulty", false),
                    new ActionDef("give_tools", "⛏ Starter Iron Kit + Food", false),
                    new ActionDef("tp_spawn", "⌂ Warp to World Spawn", true)
            )),
            new TabDef("manhunt", "Manhunt", 0xFFDC2626, List.of(
                    new ActionDef("join", "🧭 Join Manhunt", true),
                    new ActionDef("force_start", "▶ Force Start Manhunt", true),
                    new ActionDef("force_stop", "⏹ Reset to Lobby", false),
                    new ActionDef("skip_headstart", "⏭ Release Hunters Now", false),
                    new ActionDef("cycle_role", "🎭 Cycle Role Pref", false),
                    new ActionDef("give_compass", "🧭 Give Tracking Compass", false),
                    new ActionDef("give_speedrun", "⚔ Speedrun Iron Kit", false),
                    new ActionDef("give_end_eyes", "👁 +12 Eyes & Blaze Rods", false),
                    new ActionDef("tp_end", "🐉 Warp to Manhunt End", true),
                    new ActionDef("cycle_headstart", "⏱ Cycle Head Start Time", false)
            )),
            new TabDef("tntfall", "TNT Fall", 0xFFFF5722, List.of(
                    new ActionDef("join", "☄ Join TNT Fall", true),
                    new ActionDef("force_start", "▶ Force Start Match", true),
                    new ActionDef("force_stop", "⏹ Reset to Lobby", false),
                    new ActionDef("cycle_map", "🗺 Cycle 3 Gravity Maps", false),
                    new ActionDef("refill_chests", "📦 Refill All Chests", false),
                    new ActionDef("trigger_collapse", "💥 Trigger Collapse Wave", false),
                    new ActionDef("give_all_tnts", "☢ Give All 8 Custom TNTs", false),
                    new ActionDef("give_leaves", "🍃 +64 Decaying Leaves", false),
                    new ActionDef("toggle_tnt_rain", "🌧 Toggle TNT Rain Chaos", false),
                    new ActionDef("give_tnt_bow", "⚔ TNT Sword, Mace & Bow", false)
            ))
    );

    private String selectedTabId;
    private String statusMessage = "Ready — select any tab to control any Finlandia game live.";

    public AdminPanelScreen(String initialScope) {
        super(Component.literal("Finlandia Secret Admin Panel"));
        this.selectedTabId = resolveValidTabId(initialScope);
    }

    private static String resolveValidTabId(String raw) {
        if (raw != null) {
            for (TabDef tab : TABS) {
                if (tab.id().equalsIgnoreCase(raw)) {
                    return tab.id();
                }
            }
        }
        return "global";
    }

    private TabDef currentTab() {
        for (TabDef tab : TABS) {
            if (tab.id().equals(selectedTabId)) {
                return tab;
            }
        }
        return TABS.getFirst();
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    @Override
    protected void init() {
        super.init();
        int px = panelX();
        int py = panelY();

        // Top-right close button [X]
        this.addRenderableWidget(Button.builder(
                        Component.literal("✕").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        btn -> this.onClose())
                .bounds(px + PANEL_W - 22, py + 4, 18, 16)
                .build());

        // 2 rows × 6 tab buttons (all 11 tabs cleanly visible at every GUI scale!)
        int tabW = 60;
        int tabH = 16;
        int tabGap = 4;
        int tabStartX = px + 6;
        int tabStartY = py + 28;
        for (int i = 0; i < TABS.size(); i++) {
            TabDef tab = TABS.get(i);
            int row = i / 6;
            int col = i % 6;
            int tx = tabStartX + col * (tabW + tabGap);
            int ty = tabStartY + row * (tabH + 3);
            boolean active = tab.id().equals(selectedTabId);
            Component label = Component.literal((active ? "▸" : "") + tab.label())
                    .withStyle(active ? ChatFormatting.GOLD : ChatFormatting.GRAY, active ? ChatFormatting.BOLD : ChatFormatting.RESET);
            this.addRenderableWidget(Button.builder(label, btn -> {
                        this.selectedTabId = tab.id();
                        this.statusMessage = "Switched to " + tab.label() + " controls.";
                        this.rebuildWidgets();
                    })
                    .bounds(tx, ty, tabW, tabH)
                    .build());
        }

        // Action grid: 2 columns × 5 rows = 10 actions for the active tab
        TabDef tab = currentTab();
        int btnW = 184;
        int btnH = 20;
        int colGap = 10;
        int rowGap = 4;
        int gridX = px + 7;
        int gridY = py + 72;
        for (int i = 0; i < tab.actions().size(); i++) {
            ActionDef act = tab.actions().get(i);
            int row = i / 2;
            int col = i % 2;
            int bx = gridX + col * (btnW + colGap);
            int by = gridY + row * (btnH + rowGap);
            this.addRenderableWidget(Button.builder(
                            Component.literal(act.label()).withStyle(ChatFormatting.WHITE),
                            btn -> triggerAction(tab.id(), act))
                    .bounds(bx, by, btnW, btnH)
                    .build());
        }
    }

    private void triggerAction(String scope, ActionDef action) {
        if (!ClientAdminState.isAdmin() && !ClientPlayNetworking.canSend(AdminPanelActionPayload.TYPE)) {
            this.onClose();
            return;
        }
        ClientPlayNetworking.send(new AdminPanelActionPayload(scope, action.actionId(), ""));
        this.statusMessage = "Executed: " + action.label();
        if (action.closeAfterClick()) {
            this.onClose();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Subtle dark vignette backdrop
        graphics.fill(0, 0, this.width, this.height, BG_BACKDROP);

        int px = panelX();
        int py = panelY();
        int px2 = px + PANEL_W;
        int py2 = py + PANEL_H;
        TabDef activeTab = currentTab();

        // Outer card body + header bar
        graphics.fill(px, py, px2, py2, CARD_BG);
        graphics.fill(px, py, px2, py + 24, HEADER_BG);

        // Crisp 1px border + active tab color accent bar along top edge
        graphics.fill(px, py, px2, py + 2, activeTab.accentColor());
        graphics.fill(px, py2 - 1, px2, py2, BORDER_GOLD);
        graphics.fill(px, py, px + 1, py2, BORDER_SUBTLE);
        graphics.fill(px2 - 1, py, px2, py2, BORDER_SUBTLE);
        graphics.fill(px + 6, py + 66, px2 - 6, py + 67, 0x44FFFFFF);
        graphics.fill(px + 6, py2 - 22, px2 - 6, py2 - 21, 0x44FFFFFF);

        // Header title & live game context badge
        Component headerTitle = Component.literal("✦ ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal("FINLANDIA ADMIN PANEL").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" • " + activeTab.label()).withStyle(ChatFormatting.WHITE));
        graphics.text(this.font, headerTitle, px + 8, py + 8, 0xFFFFFFFF, true);

        // Render buttons
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        // Footer status & hotkey hint
        Component status = Component.literal("» " + statusMessage).withStyle(ChatFormatting.AQUA);
        graphics.text(this.font, status, px + 8, py2 - 15, ACCENT_CYAN, true);

        Component hint = Component.literal("[P / ESC] Close").withStyle(ChatFormatting.DARK_GRAY);
        int hintX = px2 - 8 - this.font.width(hint);
        graphics.text(this.font, hint, hintX, py2 - 15, 0xFF94A3B8, false);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_P) {
            ClientAdminState.markClosedByP();
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
