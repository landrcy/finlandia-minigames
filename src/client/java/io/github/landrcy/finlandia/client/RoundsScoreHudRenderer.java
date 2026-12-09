package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.RoundsScoreHudPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Renders the iconic <b>ROUNDS Left-Side Circle Scoreboard HUD</b> showing:
 * <ul>
 *   <li>Active Round number &amp; current arena name</li>
 *   <li>Both players' names with large filled/hollow <b>Round Circles</b> (First to N)</li>
 *   <li>Smaller golden <b>Point Circles</b> underneath for the current round's 2 points</li>
 *   <li>Compact public list of each player's picked perks</li>
 * </ul>
 */
public final class RoundsScoreHudRenderer {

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
        if (data == null || !data.active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        Font font = mc.font;
        int x = 10;
        int y = 10;
        int circles = Math.max(1, Math.min(10, data.roundsToWin()));
        int circleDiam = 12;
        int circleGap = 5;
        int circlesRowW = circles * circleDiam + (circles - 1) * circleGap;

        int panelW = Math.max(162, circlesRowW + 24);
        boolean hasB = data.nameB() != null && !data.nameB().isBlank();
        int rowHeight = 46;
        int headerH = 22;
        int panelH = headerH + rowHeight + (hasB ? rowHeight + 6 : 0) + 8;

        // Sleek dark translucent card (borderless clean style with left accent bar)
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
        drawPlayerRow(
                graphics, font, x + 9, curY, panelW - 18,
                data.nameA() + (data.viewerIsA() ? " (YOU)" : ""),
                data.roundsA(), circles,
                data.pointsA(), data.pointsPerRound(),
                0xFF38BDF8, 0xFF0E3A54,
                data.perksA()
        );

        if (hasB) {
            curY += rowHeight + 4;
            graphics.fill(x + 8, curY - 3, x + panelW - 8, curY - 2, 0x22FFFFFF);
            drawPlayerRow(
                    graphics, font, x + 9, curY, panelW - 18,
                    data.nameB() + (!data.viewerIsA() ? " (YOU)" : ""),
                    data.roundsB(), circles,
                    data.pointsB(), data.pointsPerRound(),
                    0xFFFB7185, 0xFF4C1423,
                    data.perksB()
            );
        }
    }

    private static void drawPlayerRow(
            GuiGraphicsExtractor graphics,
            Font font,
            int x,
            int y,
            int innerW,
            String name,
            int roundsWon,
            int roundsToWin,
            int pointsWon,
            int pointsPerRound,
            int fillColor,
            int hollowBg,
            List<String> perks
    ) {
        // Player name + numeric score on right
        String scoreTxt = roundsWon + "/" + roundsToWin;
        graphics.text(font, Component.literal(name), x, y, fillColor);
        graphics.text(font, Component.literal(scoreTxt), x + innerW - font.width(scoreTxt), y, 0xFFE2E8F0);

        // Large ROUNDS Circles row!
        int cy = y + 12;
        int diam = 12;
        int gap = 5;
        for (int i = 0; i < roundsToWin; i++) {
            int cx = x + i * (diam + gap);
            boolean filled = i < roundsWon;
            drawCircle(graphics, cx, cy, diam, filled ? fillColor : hollowBg, fillColor, filled);
        }

        // Current-round Point Dots on the right side of the circles (or below if many circles)
        int ptDiam = 6;
        int ptGap = 3;
        int ptsTotalW = pointsPerRound * ptDiam + Math.max(0, pointsPerRound - 1) * ptGap;
        int ptsX = x + innerW - ptsTotalW;
        int ptsY = cy + 3;
        int circlesEnd = x + roundsToWin * (diam + gap);
        if (ptsX < circlesEnd + 6) {
            ptsX = x;
            ptsY = cy + diam + 3;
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
        graphics.text(font, Component.literal(perkStr), x, y + 29, perks.isEmpty() ? 0xFF64748B : 0xFFCBD5E1);
    }

    /**
     * Draws a crisp anti-aliased pixel circle using horizontal scanlines (filled or hollow ring).
     */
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
