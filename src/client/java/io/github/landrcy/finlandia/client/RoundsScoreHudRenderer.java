package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.RoundsScoreHudPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Renders the iconic <b>ROUNDS Left-Side Circle Scoreboard HUD</b> for 1P, 2P, or Unlimited-Player FFA:
 * <ul>
 *   <li>Active Round number &amp; current arena name</li>
 *   <li>Every fighter's name with signature color, filled/hollow <b>Round Circles</b> (First to N),
 *       and golden <b>Point Circles</b> for the active round</li>
 *   <li>Compact public list of each fighter's picked perks (auto-compacts cleanly for 4+ players!)</li>
 * </ul>
 */
public final class RoundsScoreHudRenderer {

    private static final int[] PLAYER_FILL_COLORS = {
            0xFF38BDF8, // Cyan (P1)
            0xFFFB7185, // Rose (P2)
            0xFF4ADE80, // Emerald (P3)
            0xFFFACC15, // Gold (P4)
            0xFFC084FC, // Purple (P5)
            0xFFFB923C, // Orange (P6)
            0xFF2DD4BF, // Teal (P7)
            0xFFF472B6  // Pink (P8)
    };

    private static final int[] PLAYER_HOLLOW_COLORS = {
            0xFF0E3A54,
            0xFF4C1423,
            0xFF123D22,
            0xFF473A0B,
            0xFF3A1A54,
            0xFF4A250C,
            0xFF0E3B35,
            0xFF4A1632
    };

    private static volatile RoundsScoreHudPayload current = RoundsScoreHudPayload.hidePacket();

    private RoundsScoreHudRenderer() {}

    public static void update(RoundsScoreHudPayload payload) {
        current = payload != null ? payload : RoundsScoreHudPayload.hidePacket();
    }

    public static void reset() {
        current = RoundsScoreHudPayload.hidePacket();
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        RoundsScoreHudPayload data = current;
        if (data == null || !data.active() || data.players().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        Font font = mc.font;
        List<RoundsScoreHudPayload.PlayerScoreEntry> players = data.players();
        int count = players.size();
        boolean compact = count >= 4;

        int x = 10;
        int y = 10;
        int circles = Math.max(1, Math.min(10, data.roundsToWin()));
        int circleDiam = compact ? 9 : 12;
        int circleGap = compact ? 4 : 5;
        int circlesRowW = circles * circleDiam + (circles - 1) * circleGap;

        int panelW = Math.max(166, circlesRowW + 46);
        int rowHeight = compact ? 36 : 46;
        int rowGap = compact ? 4 : 6;
        int headerH = 22;
        int panelH = headerH + count * rowHeight + Math.max(0, count - 1) * rowGap + 8;

        // Sleek dark translucent card (borderless clean style with left gold accent bar)
        graphics.fillGradient(x, y, x + panelW, y + panelH, 0xCC070B14, 0xDC0F172A);
        graphics.fill(x, y, x + 3, y + panelH, 0xFFFBBF24);

        // Header: ROUND N • Map Name
        String hdr = "ROUND " + data.roundNumber() + "  •  " + data.mapName();
        if (font.width(hdr) > panelW - 14) {
            hdr = font.plainSubstrByWidth(hdr, panelW - 22) + "…";
        }
        graphics.text(font, Component.literal(hdr), x + 9, y + 7, 0xFFFBBF24);
        graphics.fill(x + 8, y + headerH - 2, x + panelW - 8, y + headerH - 1, 0x33FFFFFF);

        int curY = y + headerH + 4;
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                graphics.fill(x + 8, curY - (rowGap / 2) - 1, x + panelW - 8, curY - (rowGap / 2), 0x22FFFFFF);
            }
            RoundsScoreHudPayload.PlayerScoreEntry p = players.get(i);
            int fillCol = PLAYER_FILL_COLORS[i % PLAYER_FILL_COLORS.length];
            int hollowCol = PLAYER_HOLLOW_COLORS[i % PLAYER_HOLLOW_COLORS.length];
            String displayName = (p.eliminated() ? "☠ " : "") + p.name() + (p.isViewer() ? " (YOU)" : "");
            int nameColor = p.eliminated() ? 0xFF94A3B8 : fillCol;

            drawPlayerRow(
                    graphics, font, x + 9, curY, panelW - 18,
                    displayName, nameColor,
                    p.rounds(), circles, circleDiam, circleGap,
                    p.points(), data.pointsPerRound(),
                    fillCol, hollowCol,
                    p.perks(), compact
            );
            curY += rowHeight + rowGap;
        }
    }

    private static void drawPlayerRow(
            GuiGraphicsExtractor graphics,
            Font font,
            int x,
            int y,
            int innerW,
            String name,
            int nameColor,
            int roundsWon,
            int roundsToWin,
            int diam,
            int gap,
            int pointsWon,
            int pointsPerRound,
            int fillColor,
            int hollowBg,
            List<String> perks,
            boolean compact
    ) {
        String scoreTxt = roundsWon + "/" + roundsToWin;
        int maxNameW = innerW - font.width(scoreTxt) - 6;
        String shownName = font.width(name) > maxNameW ? font.plainSubstrByWidth(name, Math.max(16, maxNameW - 6)) + "…" : name;
        graphics.text(font, Component.literal(shownName), x, y, nameColor);
        graphics.text(font, Component.literal(scoreTxt), x + innerW - font.width(scoreTxt), y, 0xFFE2E8F0);

        // ROUNDS Circles row
        int cy = y + (compact ? 11 : 12);
        for (int i = 0; i < roundsToWin; i++) {
            int cx = x + i * (diam + gap);
            boolean filled = i < roundsWon;
            drawCircle(graphics, cx, cy, diam, filled ? fillColor : hollowBg, fillColor, filled);
        }

        // Current-round Point Dots on the right side of the circles
        int ptDiam = compact ? 5 : 6;
        int ptGap = 3;
        int ptsTotalW = pointsPerRound * ptDiam + Math.max(0, pointsPerRound - 1) * ptGap;
        int ptsX = x + innerW - ptsTotalW;
        int ptsY = cy + Math.max(1, (diam - ptDiam) / 2);
        int circlesEnd = x + roundsToWin * (diam + gap);
        if (ptsX < circlesEnd + 4) {
            ptsX = circlesEnd + 4;
        }
        for (int p = 0; p < pointsPerRound; p++) {
            int px = ptsX + p * (ptDiam + ptGap);
            boolean won = p < pointsWon;
            drawCircle(graphics, px, ptsY, ptDiam, won ? 0xFFFBBF24 : 0xFF1E293B, 0xFFFBBF24, won);
        }

        // Compact public perks line
        String perkStr = perks.isEmpty() ? "No perks yet" : String.join(" • ", perks);
        if (font.width(perkStr) > innerW) {
            perkStr = font.plainSubstrByWidth(perkStr, innerW - 8) + "…";
        }
        graphics.text(font, Component.literal(perkStr), x, y + (compact ? 23 : 29), perks.isEmpty() ? 0xFF64748B : 0xFFCBD5E1);
    }

    private static void drawCircle(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int diam,
            int innerColor,
            int ringColor,
            boolean filled
    ) {
        double r = diam / 2.0;
        double cx = r;
        double cy = r;
        for (int dy = 0; dy < diam; dy++) {
            for (int dx = 0; dx < diam; dx++) {
                double dist = Math.hypot(dx + 0.5 - cx, dy + 0.5 - cy);
                if (dist <= r) {
                    boolean isRim = dist >= r - 1.35;
                    int col = filled
                            ? (isRim ? 0xFFFFFFFF : innerColor)
                            : (isRim ? ringColor : innerColor);
                    graphics.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, col);
                }
            }
        }
    }
}
