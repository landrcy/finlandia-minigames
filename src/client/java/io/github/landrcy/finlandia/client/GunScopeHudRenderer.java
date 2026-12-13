package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Renders tactile FPS optics &amp; weapon HUD overlays when aiming down sights (Right-Click Hold):
 * <ul>
 *   <li><b>Barrett M82A1 .50 BMG</b>: Crisp full-screen Mil-Dot Sniper Scope with dark outer vignette</li>
 *   <li><b>Electromagnetic Railgun</b>: Futuristic Cyan Holographic Rail-Optic reticle + charge chevrons</li>
 *   <li><b>Tactical Compound Bow</b>: Live draw-charge power gauge beneath the crosshair</li>
 * </ul>
 */
public final class GunScopeHudRenderer {

    private GunScopeHudRenderer() {}

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof FinlandiaGunItem gun)) {
            return;
        }

        float pt = deltaTracker.getGameTimeDeltaPartialTick(true);
        float ads = GunClientState.getAdsBlend(mc.player.getId(), pt);
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int cx = w / 2;
        int cy = h / 2;

        // 1. Compound Bow Draw-Charge Power Bar
        if (gun.isDrawCharged() && ads > 0.15f) {
            float charge = GunClientState.getDrawCharge(mc.player.getId(), pt);
            int barW = 54;
            int barH = 4;
            int bx = cx - barW / 2;
            int by = cy + 16;
            graphics.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, 0xCC0D1117);
            int fillW = Math.round(barW * charge);
            int col = charge >= 0.95f ? 0xFF38FF7A : (charge >= 0.55f ? 0xFFFFD040 : 0xFF94A3B8);
            if (fillW > 0) {
                graphics.fill(bx, by, bx + fillW, by + barH, col);
            }
            return;
        }

        // 2. Full-Screen Scoped Optics (Barrett .50 BMG & Electromagnetic Railgun)
        if (!gun.hasScopeOverlay() || ads < 0.68f) {
            return;
        }

        boolean isRail = gun.getHoldStyle() == FinlandiaGunItem.HoldStyle.RAILGUN;
        int scopeR = Math.max(64, (int) (Math.min(w, h) * (isRail ? 0.36f : 0.41f)));

        // Dark outer scope vignette framing the circular optic lens
        int frameColor = isRail ? 0xDD031018 : 0xEE050608;
        int topEdge = Math.max(0, cy - scopeR);
        int botEdge = Math.min(h, cy + scopeR);
        int leftEdge = Math.max(0, cx - scopeR);
        int rightEdge = Math.min(w, cx + scopeR);

        graphics.fill(0, 0, w, topEdge, frameColor);
        graphics.fill(0, botEdge, w, h, frameColor);
        graphics.fill(0, topEdge, leftEdge, botEdge, frameColor);
        graphics.fill(rightEdge, topEdge, w, botEdge, frameColor);

        // Stepped circular aperture mask corners inside the bounding square
        for (int dy = -scopeR; dy < scopeR; dy += 2) {
            double inside = Math.max(0.0, (double) scopeR * scopeR - (double) dy * dy);
            int chord = (int) Math.sqrt(inside);
            int y0 = cy + dy;
            int y1 = Math.min(botEdge, y0 + 2);
            if (cx - chord > leftEdge) {
                graphics.fill(leftEdge, y0, cx - chord, y1, frameColor);
            }
            if (cx + chord < rightEdge) {
                graphics.fill(cx + chord, y0, rightEdge, y1, frameColor);
            }
        }

        if (isRail) {
            // Cyan Holographic Railgun Optic!
            int cyan = 0xCC30EEFF;
            int bright = 0xFF98FFFF;
            // Subtle cyan lens wash
            graphics.fill(cx - 22, cy, cx - 5, cy + 1, cyan);
            graphics.fill(cx + 6, cy, cx + 23, cy + 1, cyan);
            graphics.fill(cx, cy - 22, cx + 1, cy - 5, cyan);
            graphics.fill(cx, cy + 6, cx + 1, cy + 23, cyan);
            // Precision center dot
            graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, bright);
            // Outer tactical holo brackets
            int b = Math.min(54, scopeR - 18);
            graphics.fill(cx - b, cy - 12, cx - b + 2, cy + 12, cyan);
            graphics.fill(cx + b - 2, cy - 12, cx + b, cy + 12, cyan);
            graphics.fill(cx - b, cy - 12, cx - b + 10, cy - 10, cyan);
            graphics.fill(cx - b, cy + 10, cx - b + 10, cy + 12, cyan);
            graphics.fill(cx + b - 10, cy - 12, cx + b, cy - 10, cyan);
            graphics.fill(cx + b - 10, cy + 10, cx + b, cy + 12, cyan);
        } else {
            // Classic Barrett .50 BMG Black Mil-Dot Sniper Crosshair + Crimson Center Dot!
            int wire = 0xDD0A0A0C;
            int thick = 0xEE050507;
            // Thin hairlines across lens
            graphics.fill(leftEdge, cy, rightEdge, cy + 1, wire);
            graphics.fill(cx, topEdge, cx + 1, botEdge, wire);
            // Thick outer stadia posts
            int postStart = scopeR / 2;
            graphics.fill(leftEdge, cy - 1, cx - postStart, cy + 2, thick);
            graphics.fill(cx + postStart, cy - 1, rightEdge, cy + 2, thick);
            graphics.fill(cx - 1, cy + postStart, cx + 2, botEdge, thick);
            // Mil-dot rangefinder ticks along all 4 axes
            for (int m = 1; m <= 4; m++) {
                int off = m * 12;
                graphics.fill(cx - off, cy - 2, cx - off + 1, cy + 3, wire);
                graphics.fill(cx + off, cy - 2, cx + off + 1, cy + 3, wire);
                graphics.fill(cx - 2, cy + off, cx + 3, cy + off + 1, wire);
                graphics.fill(cx - 2, cy - off, cx + 3, cy - off + 1, wire);
            }
            // Crisp illuminated crimson center dot
            graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFF3838);
        }
    }
}
