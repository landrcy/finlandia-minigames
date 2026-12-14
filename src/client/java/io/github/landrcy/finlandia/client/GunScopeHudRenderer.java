package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Renders crisp, clean FPS optics &amp; iron-sight overlays when aiming down sights (Right-Click Hold):
 * <ul>
 *   <li><b>Barrett M82A1 .50 BMG</b>: Smooth 1px circular Mil-Dot Sniper Scope with bezel housing &amp; crimson center dot</li>
 *   <li><b>Electromagnetic Railgun</b>: Smooth circular Cyan Holographic Gauss Optic with open-center reticle</li>
 *   <li><b>Unscoped Firearms (SA-35, Desert Eagle, M16A2)</b>: Clean 3D iron sights paired with a razor-sharp
 *       2×2 glowing fiber-optic front-sight pip (replacing the clunky vanilla '+' crosshair while ADS)</li>
 *   <li><b>Tactical Compound Bow</b>: Live draw-charge power gauge beneath the crosshair</li>
 * </ul>
 */
public final class GunScopeHudRenderer {

    public static final float SCOPE_ACTIVATE_ADS = 0.48f;
    public static final float IRON_SIGHT_PIP_ADS = 0.72f;

    private GunScopeHudRenderer() {}

    /**
     * Returns true when the vanilla Minecraft '+' crosshair should be suppressed so our clean
     * full-screen sniper/railgun scope or fiber-optic iron-sight pip sits completely unobstructed.
     */
    public static boolean shouldHideVanillaCrosshair(Minecraft mc, float partialTick) {
        if (mc == null || mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof FinlandiaGunItem gun)) {
            return false;
        }
        if (gun.isDrawCharged() || GunClientState.isReloading(mc.player.getId())) {
            return false;
        }
        float ads = GunClientState.getAdsBlend(mc.player.getId(), partialTick);
        if (gun.hasScopeOverlay()) {
            return ads >= SCOPE_ACTIVATE_ADS;
        }
        return ads >= IRON_SIGHT_PIP_ADS;
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof FinlandiaGunItem gun)) {
            return;
        }
        if (GunClientState.isReloading(mc.player.getId())) {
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

        // 2. Unscoped Firearms (SA-35, Desert Eagle, M16A2): Subtle illuminated fiber-optic front-sight pip!
        if (!gun.hasScopeOverlay()) {
            if (ads < IRON_SIGHT_PIP_ADS) {
                return;
            }
            float pipAlpha = Mth.clamp((ads - IRON_SIGHT_PIP_ADS) / (1.0f - IRON_SIGHT_PIP_ADS), 0.0f, 1.0f);
            int a = Math.round(pipAlpha * 235.0f);
            int darkA = Math.round(pipAlpha * 170.0f);
            int rgb = (gun.getHoldStyle() == FinlandiaGunItem.HoldStyle.HEAVY_PISTOL) ? 0xFFC830 : 0x3CFF80;
            int pipColor = (a << 24) | rgb;
            int outlineColor = (darkA << 24) | 0x080A0C;
            // Crisp 2x2 glowing tritium center dot with subtle 1px contrast frame right on the 3D front sight tip!
            graphics.fill(cx - 1, cy - 2, cx + 1, cy - 1, outlineColor);
            graphics.fill(cx - 1, cy + 1, cx + 1, cy + 2, outlineColor);
            graphics.fill(cx - 2, cy - 1, cx - 1, cy + 1, outlineColor);
            graphics.fill(cx + 1, cy - 1, cx + 2, cy + 1, outlineColor);
            graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, pipColor);
            return;
        }

        // 3. Full-Screen Clean Scoped Optics (Barrett .50 BMG & Electromagnetic Railgun)
        float railCharge = gun.isChargeFire() ? GunClientState.getLocalRailCharge(pt) : 0.0f;
        if (ads < SCOPE_ACTIVATE_ADS) {
            // Show compact live Railgun Charge Meter beneath crosshair when charging from hipfire!
            if (gun.isChargeFire() && railCharge > 0.01f) {
                renderRailgunChargeBar(graphics, mc, cx, cy + 16, railCharge, 1.0f);
            }
            return;
        }

        float fade = Mth.clamp((ads - SCOPE_ACTIVATE_ADS) / 0.24f, 0.0f, 1.0f);
        boolean isRail = gun.getHoldStyle() == FinlandiaGunItem.HoldStyle.RAILGUN;
        int scopeR = Math.max(70, (int) (Math.min(w, h) * (isRail ? 0.39f : 0.43f)));
        int bezelOuterR = scopeR + 4;

        int hoodAlpha = Math.round(fade * (isRail ? 242.0f : 252.0f));
        int frameColor = (hoodAlpha << 24) | (isRail ? 0x030B12 : 0x040507);
        int bezelColor = (Math.round(fade * (isRail ? 175.0f : 235.0f)) << 24) | (isRail ? 0x22D6F2 : 0x1A1E24);
        int innerShadow = (Math.round(fade * 70.0f) << 24) | 0x000000;

        int topEdge = Math.max(0, cy - bezelOuterR);
        int botEdge = Math.min(h, cy + bezelOuterR);
        int leftEdge = Math.max(0, cx - bezelOuterR);
        int rightEdge = Math.min(w, cx + bezelOuterR);

        // Outer solid scope hood rectangles
        graphics.fill(0, 0, w, topEdge, frameColor);
        graphics.fill(0, botEdge, w, h, frameColor);
        graphics.fill(0, topEdge, leftEdge, botEdge, frameColor);
        graphics.fill(rightEdge, topEdge, w, botEdge, frameColor);

        // Smooth 1-pixel circular aperture mask + sleek metallic/cyan scope housing bezel
        double rInnerSq = (double) scopeR * scopeR;
        double rOuterSq = (double) bezelOuterR * bezelOuterR;
        double rShadowSq = (double) (scopeR - 2) * (scopeR - 2);
        for (int dy = -bezelOuterR; dy < bezelOuterR; dy++) {
            int y = cy + dy;
            if (y < topEdge || y >= botEdge) {
                continue;
            }
            double dy2 = (double) dy * dy;
            int outerChord = dy2 < rOuterSq ? (int) Math.round(Math.sqrt(rOuterSq - dy2)) : 0;
            int innerChord = dy2 < rInnerSq ? (int) Math.round(Math.sqrt(rInnerSq - dy2)) : 0;
            int shadowChord = dy2 < rShadowSq ? (int) Math.round(Math.sqrt(rShadowSq - dy2)) : 0;

            // Black hood corners outside outer bezel
            if (cx - outerChord > leftEdge) {
                graphics.fill(leftEdge, y, cx - outerChord, y + 1, frameColor);
            }
            if (cx + outerChord < rightEdge) {
                graphics.fill(cx + outerChord, y, rightEdge, y + 1, frameColor);
            }

            // Circular bezel housing ring between innerChord and outerChord
            if (outerChord > innerChord) {
                graphics.fill(cx - outerChord, y, cx - innerChord, y + 1, bezelColor);
                graphics.fill(cx + innerChord, y, cx + outerChord, y + 1, bezelColor);
            }

            // Subtle inner lens edge vignette ring (2px)
            if (innerChord > shadowChord) {
                graphics.fill(cx - innerChord, y, cx - shadowChord, y + 1, innerShadow);
                graphics.fill(cx + shadowChord, y, cx + innerChord, y + 1, innerShadow);
            }
        }

        if (isRail) {
            // Clean Futuristic Cyan Holographic Gauss Optic
            int cyan = (Math.round(fade * 215.0f) << 24) | (railCharge >= 0.95f ? 0xD880FF : 0x30EEFF);
            int cyanSoft = (Math.round(fade * 105.0f) << 24) | 0x30EEFF;
            int bright = (Math.round(fade * 255.0f) << 24) | 0xA8FFFF;

            // Clean segmented crosshairs with unobstructed center gap
            graphics.fill(cx - 28, cy, cx - 6, cy + 1, cyan);
            graphics.fill(cx + 6, cy, cx + 28, cy + 1, cyan);
            graphics.fill(cx, cy - 28, cx + 1, cy - 6, cyan);
            graphics.fill(cx, cy + 6, cx + 1, cy + 28, cyan);

            // Faint outer alignment ticks
            graphics.fill(cx - scopeR + 10, cy, cx - 42, cy + 1, cyanSoft);
            graphics.fill(cx + 42, cy, cx + scopeR - 10, cy + 1, cyanSoft);

            // Precision 2x2 glowing center dot
            graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, bright);

            // Sleek tactical holo brackets
            int b = Math.min(58, scopeR - 20);
            graphics.fill(cx - b, cy - 14, cx - b + 1, cy + 15, cyan);
            graphics.fill(cx + b - 1, cy - 14, cx + b, cy + 15, cyan);
            graphics.fill(cx - b, cy - 14, cx - b + 9, cy - 13, cyan);
            graphics.fill(cx - b, cy + 14, cx - b + 9, cy + 15, cyan);
            graphics.fill(cx + b - 9, cy - 14, cx + b, cy - 13, cyan);
            graphics.fill(cx + b - 9, cy + 14, cx + b, cy + 15, cyan);

            if (railCharge > 0.01f) {
                renderRailgunChargeBar(graphics, mc, cx, cy + scopeR - 36, railCharge, fade);
            }

            if (fade > 0.6f) {
                int labelColor = (Math.round(fade * 190.0f) << 24) | 0x60F0FF;
                String tag = "2.1x  GAUSS";
                int tw = mc.font.width(tag);
                graphics.text(mc.font, tag, cx - tw / 2, cy + scopeR - 18, labelColor, false);
            }
        } else {
            // Ultra-Clean Barrett .50 BMG Mil-Dot Duplex Sniper Scope
            int wire = (Math.round(fade * 225.0f) << 24) | 0x080A0C;
            int thick = (Math.round(fade * 245.0f) << 24) | 0x040507;
            int dot = (Math.round(fade * 255.0f) << 24) | 0xFF2828;

            // Razor-thin 1px full-lens hairlines
            graphics.fill(cx - scopeR + 2, cy, cx + scopeR - 2, cy + 1, wire);
            graphics.fill(cx, cy - scopeR + 2, cx + 1, cy + scopeR - 2, wire);

            // Classic duplex outer thick stadia posts (left, right, bottom — upper kept open & thin!)
            int postStart = Math.max(36, (int) (scopeR * 0.54f));
            graphics.fill(cx - scopeR + 2, cy - 1, cx - postStart, cy + 2, thick);
            graphics.fill(cx + postStart, cy - 1, cx + scopeR - 2, cy + 2, thick);
            graphics.fill(cx - 1, cy + postStart, cx + 2, cy + scopeR - 2, thick);

            // Precision Mil-Dot rangefinder hash ticks along all 4 axes
            int step = Math.max(10, postStart / 4);
            for (int m = 1; m <= 3; m++) {
                int off = m * step;
                graphics.fill(cx - off, cy - 2, cx - off + 1, cy + 3, wire);
                graphics.fill(cx + off, cy - 2, cx + off + 1, cy + 3, wire);
                graphics.fill(cx - 2, cy + off, cx + 3, cy + off + 1, wire);
                graphics.fill(cx - 2, cy - off, cx + 3, cy - off + 1, wire);
            }

            // Crisp 2x2 illuminated crimson center dot
            graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, dot);

            if (fade > 0.6f) {
                int labelColor = (Math.round(fade * 165.0f) << 24) | 0x9AA4B2;
                String tag = "3.2x  .50 BMG";
                int tw = mc.font.width(tag);
                graphics.text(mc.font, tag, cx - tw / 2, cy + scopeR - 18, labelColor, false);
            }
        }
    }

    private static void renderRailgunChargeBar(GuiGraphicsExtractor graphics, Minecraft mc, int cx, int by, float charge, float alpha) {
        int barW = 76;
        int barH = 5;
        int bx = cx - barW / 2;
        int bgA = Math.round(alpha * 210.0f);
        int fgA = Math.round(alpha * 255.0f);
        boolean overcharged = charge >= 0.96f;
        int fillRgb = overcharged ? 0xD878FF : (charge >= 0.55f ? 0x7CF8FF : 0x28D4FF);

        graphics.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, (bgA << 24) | 0x050C14);
        int fillW = Math.max(2, Math.round(barW * charge));
        graphics.fill(bx, by, bx + fillW, by + barH, (fgA << 24) | fillRgb);

        String lbl = overcharged ? "⚡ OVERCHARGED 100%" : ("⚡ " + Math.round(charge * 100.0f) + "%");
        int tw = mc.font.width(lbl);
        graphics.text(mc.font, lbl, cx - tw / 2, by + barH + 3, (fgA << 24) | fillRgb, true);
    }
}
