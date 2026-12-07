package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the custom Finlandia right-side HUD panel:
 * <ul>
 *     <li>Header: {@code • finlandia •}</li>
 *     <li>Online count in green: {@code players online: <count>}</li>
 *     <li>Mod version: {@code version: 2.0.0}</li>
 *     <li>Live game scoreboard section for BedWars and all Realms minigames</li>
 * </ul>
 */
public final class FinlandiaHudRenderer {

    private static final int RIGHT_MARGIN = 8;
    private static final int PANEL_Y = 8;
    private static final int PAD_X = 8;
    private static final int PAD_Y = 6;
    private static final int LINE_HEIGHT = 11;

    private static final int BG_COLOR = 0xBC0D1117;
    private static final int BORDER_COLOR = 0x5594A3B8;
    private static final int ACCENT_LOBBY = 0xFF38BDF8;
    private static final int ACCENT_GAME = 0xFFFFAA00;
    private static final int DIVIDER_COLOR = 0x44FFFFFF;
    private static final int GREEN_COLOR = 0xFF55FF55;

    private FinlandiaHudRenderer() {}

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        int fallbackOnline = mc.getConnection() != null
                ? Math.max(1, mc.getConnection().getOnlinePlayers().size())
                : 1;
        ServerHudSyncPayload data = ClientHudState.getOrFallback(fallbackOnline);
        Font font = mc.font;

        boolean inGame = data.activeGame() != null && !data.activeGame().isBlank();

        // Core header & server info lines
        Component header = Component.literal("• ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(data.serverName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" •").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        Component onlineLine = Component.literal("players online: " + data.playersOnline())
                .withStyle(ChatFormatting.GREEN);

        Component versionLine = Component.literal("version: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(data.modVersion()).withStyle(ChatFormatting.AQUA));

        List<Component> detailLines = new ArrayList<>();
        if (inGame) {
            Component gameTitle = Component.literal(data.activeGame()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            if (!data.phaseText().isBlank()) {
                gameTitle = gameTitle.copy()
                        .append(Component.literal("  ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(data.phaseText()).withStyle(ChatFormatting.YELLOW));
            }
            detailLines.add(gameTitle);

            if (!data.nextEventText().isBlank()) {
                detailLines.add(Component.literal(data.nextEventText()).withStyle(ChatFormatting.WHITE));
            }

            if (!data.teams().isEmpty()) {
                for (ServerHudSyncPayload.TeamStatus team : data.teams()) {
                    Component badge = Component.literal("[" + team.letter() + "] ")
                            .withStyle(style -> style.withColor(team.argbColor() & 0xFFFFFF).withBold(true));
                    Component name = Component.literal(team.name() + " ").withStyle(ChatFormatting.WHITE);
                    Component status;
                    if (team.bedAlive()) {
                        status = Component.literal("✔").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                    } else if (!team.eliminated() && team.alivePlayers() > 0) {
                        status = Component.literal(String.valueOf(team.alivePlayers())).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
                    } else {
                        status = Component.literal("✗").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                    }
                    Component row = badge.copy().append(name).append(status);
                    if (team.isPlayerTeam()) {
                        row = row.copy().append(Component.literal(" YOU").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
                    }
                    detailLines.add(row);
                }

                detailLines.add(Component.literal("Kills: ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(String.valueOf(data.kills())).withStyle(ChatFormatting.GREEN))
                        .append(Component.literal("  Finals: ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(data.finalKills())).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal("  Beds: ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(data.bedsBroken())).withStyle(ChatFormatting.GOLD)));
            }

            if (data.respawnSeconds() > 0) {
                detailLines.add(Component.literal("Respawning in " + data.respawnSeconds() + "s...")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }

        if (data.extraLines() != null) {
            for (String raw : data.extraLines()) {
                if (raw != null && !raw.isEmpty()) {
                    detailLines.add(Component.literal(raw));
                }
            }
        }

        // Responsive dimensions anchored cleanly on the RIGHT side of the screen
        int maxTextWidth = Math.max(font.width(header), Math.max(font.width(onlineLine), font.width(versionLine)));
        for (Component line : detailLines) {
            maxTextWidth = Math.max(maxTextWidth, font.width(line));
        }
        int panelWidth = Math.max(126, maxTextWidth + PAD_X * 2 + 4);

        int topSectionHeight = LINE_HEIGHT * 3 + 3;
        int detailHeight = detailLines.isEmpty() ? 0 : (6 + detailLines.size() * LINE_HEIGHT);
        int panelHeight = PAD_Y * 2 + topSectionHeight + detailHeight;

        int x2 = graphics.guiWidth() - RIGHT_MARGIN;
        int x1 = Math.max(4, x2 - panelWidth);
        int y1 = PANEL_Y;
        int y2 = y1 + panelHeight;

        // Translucent dark card + subtle border + vibrant RIGHT accent stripe
        graphics.fill(x1, y1, x2, y2, BG_COLOR);
        graphics.fill(x1, y1, x2, y1 + 1, BORDER_COLOR);
        graphics.fill(x1, y2 - 1, x2, y2, BORDER_COLOR);
        graphics.fill(x1, y1, x1 + 1, y2, BORDER_COLOR);
        graphics.fill(x2 - 2, y1, x2, y2, inGame ? ACCENT_GAME : ACCENT_LOBBY);

        int textX = x1 + PAD_X;
        int cursorY = y1 + PAD_Y;

        // Centered title: • finlandia •
        int headerX = x1 + (panelWidth - 2 - font.width(header)) / 2;
        graphics.text(font, header, headerX, cursorY, 0xFFFFFFFF, true);
        cursorY += LINE_HEIGHT + 2;

        // Players online in green
        graphics.text(font, onlineLine, textX, cursorY, GREEN_COLOR, true);
        cursorY += LINE_HEIGHT;

        // Server mod version
        graphics.text(font, versionLine, textX, cursorY, 0xFFFFFFFF, true);
        cursorY += LINE_HEIGHT + 1;

        if (!detailLines.isEmpty()) {
            graphics.fill(x1 + 6, cursorY + 1, x2 - 6, cursorY + 2, DIVIDER_COLOR);
            cursorY += 6;
            for (Component line : detailLines) {
                graphics.text(font, line, textX, cursorY, 0xFFFFFFFF, true);
                cursorY += LINE_HEIGHT;
            }
        }
    }
}
