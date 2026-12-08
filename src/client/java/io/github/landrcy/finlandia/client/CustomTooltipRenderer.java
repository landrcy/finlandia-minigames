package io.github.landrcy.finlandia.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;

/**
 * Renders custom animated Minecraft tooltips with:
 * <ul>
 *     <li>Deep themed dark gradients, glowing borders &amp; pulsing corner gems</li>
 *     <li><b>Animated 3D-shaded floating Minecraft cubes</b> &amp; <b>geometric glowing octagons</b>
 *         cleanly scissored behind the tooltip text</li>
 *     <li><b>Real vanilla Minecraft particles</b> ({@code flame}, {@code soul_fire_flame}, {@code lava},
 *         ender-tinted {@code generic}, {@code sculk_soul}, {@code small_gust}, {@code effect},
 *         {@code bubble}, {@code goldheart}, {@code glitter}, {@code critical_hit}, {@code cherry}, etc.)
 *         animating organically around the tooltip perimeter based on the hovered item!</li>
 * </ul>
 */
public final class CustomTooltipRenderer {

    public enum ThemeKind {
        RAINBOW,
        FROZEN_FIRE,
        FIRE,
        ENDER,
        SONIC_SCULK,
        WIND,
        WATER_ICE,
        DIAMOND,
        EMERALD,
        POTION,
        GOLD_HOLY,
        NATURE_CHERRY,
        NATURE_LEAF,
        COMBAT,
        DEFAULT
    }

    private record TooltipPalette(
            ThemeKind kind,
            int bgTop,
            int bgBottom,
            int borderTop,
            int borderBottom,
            int cornerGlow,
            int cubeRgb,
            int octagonRgb,
            int particlePrimaryRgb,
            int particleSecondaryRgb,
            boolean heartsAccent
    ) {}

    // --- Vanilla MC 26.3 particle textures ---
    private static final Identifier P_FLAME = Identifier.withDefaultNamespace("textures/particle/flame.png");
    private static final Identifier P_SOUL_FLAME = Identifier.withDefaultNamespace("textures/particle/soul_fire_flame.png");
    private static final Identifier P_LAVA = Identifier.withDefaultNamespace("textures/particle/lava.png");
    private static final Identifier P_GLOW = Identifier.withDefaultNamespace("textures/particle/glow.png");
    private static final Identifier P_GLINT = Identifier.withDefaultNamespace("textures/particle/glint.png");
    private static final Identifier P_BUBBLE = Identifier.withDefaultNamespace("textures/particle/bubble.png");
    private static final Identifier P_HEART = Identifier.withDefaultNamespace("textures/particle/heart.png");
    private static final Identifier P_CRIT = Identifier.withDefaultNamespace("textures/particle/critical_hit.png");
    private static final Identifier P_ENCH_HIT = Identifier.withDefaultNamespace("textures/particle/enchanted_hit.png");

    private static final Identifier[] P_GENERIC = particleFrames("generic_", 8);
    private static final Identifier[] P_GLITTER = particleFrames("glitter_", 8);
    private static final Identifier[] P_SPARK = particleFrames("spark_", 8);
    private static final Identifier[] P_EFFECT = particleFrames("effect_", 8);
    private static final Identifier[] P_SPELL = particleFrames("spell_", 8);
    private static final Identifier[] P_SMALL_GUST = particleFrames("small_gust_", 7);
    private static final Identifier[] P_SCULK_SOUL = particleFrames("sculk_soul_", 11);
    private static final Identifier[] P_SCULK_CHARGE = particleFrames("sculk_charge_", 7);
    private static final Identifier[] P_GOLDHEART = particleFrames("goldheart_", 3);
    private static final Identifier[] P_SPLASH = particleFrames("splash_", 4);
    private static final Identifier[] P_CHERRY = particleFrames("cherry_", 12);
    private static final Identifier[] P_LEAF = particleFrames("leaf_", 12);

    private static Identifier[] particleFrames(String prefix, int count) {
        Identifier[] arr = new Identifier[count];
        for (int i = 0; i < count; i++) {
            arr[i] = Identifier.withDefaultNamespace("textures/particle/" + prefix + i + ".png");
        }
        return arr;
    }

    // --- Per-frame tooltip context captured cleanly between setTooltipForNextFrame and tooltip() ---
    private static ItemStack armedStack = ItemStack.EMPTY;
    private static boolean stackArmed = false;
    private static ItemStack activeDeferredStack = ItemStack.EMPTY;

    private static boolean hasActiveBox = false;
    private static int boxLeft;
    private static int boxTop;
    private static int boxRight;
    private static int boxBottom;
    private static TooltipPalette activePalette;

    private CustomTooltipRenderer() {}

    public static void armPendingStack(ItemStack stack) {
        armedStack = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack;
        stackArmed = !armedStack.isEmpty();
    }

    public static void latchDeferredStack() {
        if (stackArmed) {
            activeDeferredStack = armedStack;
            stackArmed = false;
            armedStack = ItemStack.EMPTY;
        } else {
            activeDeferredStack = ItemStack.EMPTY;
        }
    }

    /**
     * Replaces vanilla tooltip background with our themed dark gradient, moving 3D-shaded cubes,
     * drifting &amp; pulsing octagons, and glowing border frame — then advances stratum so all
     * tooltip text renders cleanly on top.
     */
    public static void renderBackground(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            Identifier style
    ) {
        TooltipPalette palette = resolvePalette(activeDeferredStack);
        activePalette = palette;

        int left = x - 3;
        int top = y - 3;
        int right = x + width + 3;
        int bottom = y + height + 3;
        boxLeft = left;
        boxTop = top;
        boxRight = right;
        boxBottom = bottom;
        hasActiveBox = true;

        double timeSec = System.nanoTime() * 1.0e-9;

        // 1. Crisp 1px outer obsidian silhouette with authentic 1px notched Minecraft corners
        int outerRim = 0xF0080610;
        graphics.fill(left - 1, top - 2, right + 1, bottom + 2, outerRim);
        graphics.fill(left - 2, top - 1, right + 2, bottom + 1, outerRim);

        // 2. Deep rich vertical gradient backdrop (high contrast for razor-sharp tooltip text!)
        graphics.fillGradient(left, top, right, bottom, palette.bgTop(), palette.bgBottom());

        // 3. Clipped animated geometric background: Octagons (far layer) + 3D Cubes (near layer)
        graphics.enableScissor(left, top, right, bottom);
        drawAnimatedOctagons(graphics, left, top, right - left, bottom - top, palette, timeSec);
        drawAnimatedCubes(graphics, left, top, right - left, bottom - top, palette, timeSec);
        // Subtle 1px inner glow highlight at top & bottom of interior
        graphics.fill(left, top, right, top + 1, withAlpha(palette.borderTop(), 0x38));
        graphics.fill(left, bottom - 1, right, bottom, withAlpha(palette.borderBottom(), 0x28));
        graphics.disableScissor();

        // 4. Glowing themed border frame + subtly pulsing 2x2 corner gems
        int borderTopCol = palette.kind() == ThemeKind.RAINBOW
                ? (0xFF000000 | hsvToRgb((float) modPos(timeSec * 0.22, 1.0), 0.78f, 1.0f))
                : palette.borderTop();
        int borderBotCol = palette.kind() == ThemeKind.RAINBOW
                ? (0xFF000000 | hsvToRgb((float) modPos(timeSec * 0.22 + 0.45, 1.0), 0.78f, 1.0f))
                : palette.borderBottom();
        int cornerGlowRgb = palette.kind() == ThemeKind.RAINBOW
                ? hsvToRgb((float) modPos(timeSec * 0.35 + 0.2, 1.0), 0.55f, 1.0f)
                : palette.cornerGlow();
        graphics.fill(left - 1, top - 1, right + 1, top, borderTopCol);
        graphics.fill(left - 1, bottom, right + 1, bottom + 1, borderBotCol);
        graphics.fillGradient(left - 1, top, left, bottom, borderTopCol, borderBotCol);
        graphics.fillGradient(right, top, right + 1, bottom, borderTopCol, borderBotCol);

        float pulse = 0.65f + 0.35f * (float) Math.sin(timeSec * 3.4);
        int gemColor = withAlpha(cornerGlowRgb, Math.round(pulse * 245.0f));
        graphics.fill(left - 1, top - 1, left + 1, top + 1, gemColor);
        graphics.fill(right - 1, top - 1, right + 1, top + 1, gemColor);
        graphics.fill(left - 1, bottom - 1, left + 1, bottom + 1, gemColor);
        graphics.fill(right - 1, bottom - 1, right + 1, bottom + 1, gemColor);

        // Advance stratum so vanilla tooltip text & images always draw cleanly ON TOP of cubes/octagons!
        graphics.nextStratum();
    }

    /**
     * Called at TAIL of {@code GuiGraphicsExtractor.tooltip}: renders themed animated vanilla
     * Minecraft particles around the tooltip perimeter &amp; clears per-tooltip state.
     */
    public static void renderParticlesAndFinish(GuiGraphicsExtractor graphics) {
        if (!hasActiveBox || activePalette == null) {
            activeDeferredStack = ItemStack.EMPTY;
            return;
        }
        try {
            graphics.nextStratum();
            double timeSec = System.nanoTime() * 1.0e-9;
            drawThemedParticles(graphics, boxLeft, boxTop, boxRight, boxBottom, activePalette, timeSec);
        } finally {
            hasActiveBox = false;
            activePalette = null;
            activeDeferredStack = ItemStack.EMPTY;
        }
    }

    // --- Animated Background Geometry: Octagons & 3D-Shaded Minecraft Cubes ---

    private static void drawAnimatedOctagons(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            int w,
            int h,
            TooltipPalette palette,
            double timeSec
    ) {
        int count = Math.max(4, Math.min(8, (w * h) / 1400 + 3));
        int spanW = w + 48;
        int spanH = h + 48;
        int rgb = palette.octagonRgb();
        int secondaryRgb = palette.particleSecondaryRgb();
        boolean rainbow = palette.kind() == ThemeKind.RAINBOW;

        for (int i = 0; i < count; i++) {
            double h1 = hash01(i * 19 + 7);
            double h2 = hash01(i * 37 + 13);
            double h3 = hash01(i * 53 + 29);

            double vx = (i % 2 == 0 ? 1.0 : -1.0) * (7.0 + h1 * 8.0);
            double vy = -(4.5 + h2 * 6.0);
            double px = modPos(h1 * spanW + timeSec * vx, spanW) - 24.0;
            double py = modPos(h2 * spanH + timeSec * vy, spanH) - 24.0;

            double breath = Math.sin(timeSec * (1.5 + h3 * 1.1) + i * 1.7);
            int radius = Math.max(7, (int) Math.round(9.0 + h3 * 8.0 + breath * 1.3));
            int useRgb = rainbow
                    ? hsvToRgb((float) modPos(timeSec * 0.18 + i * 0.16, 1.0), 0.78f, 1.0f)
                    : ((i % 3 == 2) ? secondaryRgb : rgb);

            int fillAlpha = (int) Math.round(22 + (breath * 0.5 + 0.5) * 14);
            int ringAlpha = (int) Math.round(62 + (breath * 0.5 + 0.5) * 38);

            int cx = left + (int) Math.round(px);
            int cy = top + (int) Math.round(py);
            drawOctagon(graphics, cx, cy, radius, withAlpha(useRgb, fillAlpha), withAlpha(useRgb, ringAlpha));

            // Concentric inner mini-octagon ring on larger octagons for crisp geometric depth!
            if (radius >= 12) {
                int innerR = Math.max(4, (radius * 55) / 100);
                drawOctagon(graphics, cx, cy, innerR, 0, withAlpha(useRgb, ringAlpha - 18));
            }
        }
    }

    private static void drawOctagon(
            GuiGraphicsExtractor graphics,
            int cx,
            int cy,
            int r,
            int fillArgb,
            int ringArgb
    ) {
        if (r < 2) return;
        int chamfer = Math.max(1, (int) Math.round(r * 0.42));
        int flatHalf = r - chamfer;
        for (int dy = -r; dy <= r; dy++) {
            int ady = Math.abs(dy);
            int inset = Math.max(0, ady - flatHalf);
            int halfW = r - inset;
            int y = cy + dy;
            int x0 = cx - halfW;
            int x1 = cx + halfW + 1;
            if (ady == r) {
                if (ringArgb != 0) {
                    graphics.fill(x0, y, x1, y + 1, ringArgb);
                }
            } else {
                if (fillArgb != 0 && x1 - x0 > 2) {
                    graphics.fill(x0 + 1, y, x1 - 1, y + 1, fillArgb);
                }
                if (ringArgb != 0) {
                    graphics.fill(x0, y, x0 + 1, y + 1, ringArgb);
                    graphics.fill(x1 - 1, y, x1, y + 1, ringArgb);
                }
            }
        }
    }

    private static void drawAnimatedCubes(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            int w,
            int h,
            TooltipPalette palette,
            double timeSec
    ) {
        int count = Math.max(6, Math.min(12, (w * h) / 950 + 4));
        int spanW = w + 32;
        int spanH = h + 32;
        int baseRgb = palette.cubeRgb();
        int altRgb = palette.particlePrimaryRgb();
        boolean rainbow = palette.kind() == ThemeKind.RAINBOW;

        for (int i = 0; i < count; i++) {
            double h1 = hash01(i * 41 + 101);
            double h2 = hash01(i * 67 + 211);
            double h3 = hash01(i * 89 + 307);

            boolean foreground = (i & 1) == 0;
            double speedScale = foreground ? 1.35 : 0.75;
            double vx = ((i % 3 == 0) ? -1.0 : 1.0) * (10.0 + h1 * 12.0) * speedScale;
            double vy = -(6.0 + h2 * 10.0) * speedScale;

            double px = modPos(h1 * spanW + timeSec * vx, spanW) - 16.0;
            double py = modPos(h2 * spanH + timeSec * vy, spanH) - 16.0;
            py += Math.sin(timeSec * (2.2 + h3 * 1.4) + i * 2.1) * 2.2;

            int size = foreground
                    ? (7 + (int) Math.floor(h3 * 5.0)) // 7..11px crisp near cubes
                    : (5 + (int) Math.floor(h3 * 3.0)); // 5..7px distant cubes

            int useRgb = rainbow
                    ? hsvToRgb((float) modPos(timeSec * 0.25 + i * 0.13, 1.0), 0.80f, 1.0f)
                    : ((i % 4 == 3) ? altRgb : baseRgb);
            float shimmer = 0.78f + 0.22f * (float) Math.sin(timeSec * 2.8 + i * 1.3);
            int alphaBase = foreground ? Math.round(62 * shimmer) : Math.round(38 * shimmer);

            int cx = left + (int) Math.round(px);
            int cy = top + (int) Math.round(py);
            drawBeveledCube(graphics, cx, cy, size, useRgb, alphaBase);
        }
    }

    /**
     * Draws a crisp 3D-shaded floating Minecraft cube with bright top bevel, midtone front face,
     * dark right/bottom shadow bevel, and subtle specular glint.
     */
    private static void drawBeveledCube(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int size,
            int rgb,
            int alpha
    ) {
        if (size < 4) return;
        int topH = Math.max(2, size / 3);
        int sideW = Math.max(2, size / 3);

        int topCol = withAlpha(brighten(rgb, 1.35f), Math.min(255, (int) (alpha * 1.30f)));
        int frontCol = withAlpha(rgb, alpha);
        int shadowCol = withAlpha(darken(rgb, 0.52f), Math.min(255, (int) (alpha * 1.25f)));
        int edgeCol = withAlpha(brighten(rgb, 1.55f), Math.min(255, (int) (alpha * 1.55f)));

        // Subtle 1px dark drop shadow offset behind cube for 3D floating separation
        graphics.fill(x + 1, y + 1, x + size + 1, y + size + 1, withAlpha(0x000000, alpha / 2));

        // Main front/left face
        graphics.fill(x, y + topH, x + size - sideW, y + size, frontCol);
        // Bright angled top face (shifted 1px right at top row for isometric 3D feel!)
        graphics.fill(x + 1, y, x + size, y + 1, topCol);
        graphics.fill(x, y + 1, x + size, y + topH, topCol);
        // Shaded right side face
        graphics.fill(x + size - sideW, y + topH, x + size, y + size - 1, shadowCol);
        // Shaded bottom bevel strip
        graphics.fill(x + 1, y + size - 1, x + size - 1, y + size, shadowCol);
        // Crisp 1px top-left inner highlight edge
        graphics.fill(x + 1, y + 1, x + size - 1, y + 2, edgeCol);
        graphics.fill(x, y + topH, x + 1, y + size - 1, withAlpha(brighten(rgb, 1.2f), alpha));
    }

    // --- Real Animated Vanilla Minecraft Particles Around Tooltip Perimeter ---

    private static void drawThemedParticles(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            int right,
            int bottom,
            TooltipPalette palette,
            double timeSec
    ) {
        int w = Math.max(12, right - left);
        int h = Math.max(12, bottom - top);
        int particleCount = Math.max(12, Math.min(22, (w + h) / 15 + 6));

        for (int i = 0; i < particleCount; i++) {
            double h1 = hash01(i * 31 + 5);
            double h2 = hash01(i * 59 + 17);
            double h3 = hash01(i * 97 + 43);

            double period = 1.45 + h3 * 1.35;
            double life = modPos(timeSec / period + h1, 1.0); // 0.0 -> 1.0 continuous lifecycle
            // Smooth fade-in (0..0.18) and smooth fade-out (0.65..1.0)
            double fade = life < 0.18
                    ? (life / 0.18)
                    : (life > 0.65 ? (1.0 - (life - 0.65) / 0.35) : 1.0);
            int alpha = Math.max(0, Math.min(255, (int) Math.round(fade * 235.0)));
            if (alpha < 14) continue;

            // Anchor particle around the 4 outer edges / corners of the tooltip box!
            int edge = i % 4;
            double anchorX;
            double anchorY;
            double outNx = 0.0;
            double outNy = 0.0;
            if (edge == 0) { // Top rim
                anchorX = left + h2 * w;
                anchorY = top - 2.0;
                outNy = -1.0;
            } else if (edge == 1) { // Bottom rim
                anchorX = left + h2 * w;
                anchorY = bottom + 1.0;
                outNy = 1.0;
            } else if (edge == 2) { // Left rim
                anchorX = left - 2.0;
                anchorY = top + h2 * h;
                outNx = -1.0;
            } else { // Right rim
                anchorX = right + 1.0;
                anchorY = top + h2 * h;
                outNx = 1.0;
            }

            double px = anchorX;
            double py = anchorY;
            Identifier tex;
            int tintRgb = 0xFFFFFF;
            int drawSize = 6;

            switch (palette.kind()) {
                case RAINBOW -> {
                    // Prismatic twinkling rainbow glitters & sparks drifting around the Master Tool!
                    px = anchorX + outNx * (2.0 + life * 7.0) + Math.sin(life * 5.0 + i * 1.7) * 2.2;
                    py = anchorY + outNy * (2.0 + life * 7.0) - life * 3.5;
                    tintRgb = hsvToRgb((float) modPos(timeSec * 0.30 + i * 0.14, 1.0), 0.80f, 1.0f);
                    if (i % 3 == 0) {
                        tex = P_SPARK[Math.min(P_SPARK.length - 1, (int) (life * P_SPARK.length))];
                        drawSize = 6;
                    } else if (i % 3 == 1) {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        drawSize = 6;
                    } else {
                        tex = P_GLINT;
                        drawSize = 6;
                    }
                }
                case FIRE -> {
                    // Rising flames & popping lava embers along the borders!
                    double rise = life * (11.0 + h3 * 9.0);
                    double sway = Math.sin(life * 7.5 + i * 2.0) * 2.4;
                    px = anchorX + outNx * (2.0 + life * 4.0) + sway;
                    py = anchorY - rise + (edge == 1 ? 2.0 : 0.0);
                    int sub = i % 5;
                    if (sub < 3) {
                        tex = P_FLAME;
                        drawSize = life > 0.6 ? 5 : 7;
                    } else if (sub == 3) {
                        tex = P_LAVA;
                        drawSize = 6;
                    } else {
                        tex = P_SPARK[Math.min(P_SPARK.length - 1, (int) (life * P_SPARK.length))];
                        tintRgb = 0xFFAA33;
                        drawSize = 5;
                    }
                }
                case FROZEN_FIRE -> {
                    // Dual icy-blue soul flames + warm orange flames + cyan frost glitters!
                    double rise = life * (10.0 + h3 * 8.0);
                    double sway = Math.sin(life * 6.5 + i * 1.9) * 2.6;
                    px = anchorX + outNx * (2.5 + life * 4.5) + sway;
                    py = anchorY - rise + (edge == 1 ? 2.0 : 0.0);
                    int sub = i % 3;
                    if (sub == 0) {
                        tex = P_SOUL_FLAME;
                        drawSize = life > 0.65 ? 5 : 7;
                    } else if (sub == 1) {
                        tex = P_FLAME;
                        drawSize = life > 0.65 ? 5 : 6;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = 0x7DD3FC;
                        drawSize = 6;
                    }
                }
                case ENDER -> {
                    // Authentic Minecraft Ender Portal suction: start outside and swirl INWARD toward the border!
                    double inv = 1.0 - life;
                    double swirlAng = life * 4.2 + i * 1.4;
                    double radial = 2.0 + inv * (11.0 + h3 * 6.0);
                    px = anchorX + outNx * radial + Math.cos(swirlAng) * (inv * 5.0);
                    py = anchorY + outNy * radial + Math.sin(swirlAng) * (inv * 5.0);
                    if (i % 4 == 0) {
                        tex = P_GLOW;
                        tintRgb = palette.particleSecondaryRgb(); // Ender teal glint
                        drawSize = 5;
                    } else {
                        int frame = Math.min(P_GENERIC.length - 1, (int) (life * P_GENERIC.length));
                        tex = P_GENERIC[frame];
                        tintRgb = (i % 2 == 0) ? 0xC855FF : 0xE879F9; // Iconic ender purple & magenta
                        drawSize = 5 + (int) Math.round(inv * 2.5);
                    }
                }
                case SONIC_SCULK -> {
                    // Rising sculk souls & pulsing sonic charge motes!
                    double rise = life * (10.0 + h3 * 7.0);
                    double sway = Math.sin(life * 5.5 + i * 2.2) * 3.0;
                    px = anchorX + outNx * (3.0 + life * 4.0) + sway;
                    py = anchorY - rise * 0.75;
                    if (i % 3 == 0) {
                        tex = P_SCULK_CHARGE[Math.min(P_SCULK_CHARGE.length - 1, (int) (life * P_SCULK_CHARGE.length))];
                        drawSize = 7;
                    } else {
                        tex = P_SCULK_SOUL[Math.min(P_SCULK_SOUL.length - 1, (int) (life * P_SCULK_SOUL.length))];
                        drawSize = 8;
                    }
                }
                case WIND -> {
                    // Brisk horizontal breeze gusts sweeping along the frame!
                    px = anchorX + (life - 0.35) * 18.0 + outNx * 3.0;
                    py = anchorY + outNy * 2.5 + Math.sin(life * 8.0 + i) * 2.5;
                    if (i % 3 != 0) {
                        tex = P_SMALL_GUST[Math.min(P_SMALL_GUST.length - 1, (int) (life * P_SMALL_GUST.length))];
                        drawSize = 7;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = 0xE0F2FE;
                        drawSize = 5;
                    }
                }
                case WATER_ICE -> {
                    // Floating bubbles & frost-aqua sparkles!
                    double rise = life * (11.0 + h3 * 6.0);
                    px = anchorX + outNx * 3.0 + Math.sin(life * 6.0 + i * 1.7) * 2.5;
                    py = anchorY - rise;
                    int sub = i % 3;
                    if (sub == 0) {
                        tex = P_BUBBLE;
                        drawSize = 6;
                    } else if (sub == 1) {
                        tex = P_SPLASH[Math.min(P_SPLASH.length - 1, (int) (life * P_SPLASH.length))];
                        tintRgb = 0x7DD3FC;
                        drawSize = 6;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = 0xA5F3FC;
                        drawSize = 5;
                    }
                }
                case POTION -> {
                    // Authentic rising Minecraft potion swirl rings tinted to the potion's color!
                    double rise = life * (11.0 + h3 * 7.0);
                    px = anchorX + outNx * (2.0 + life * 3.0) + Math.sin(life * 5.0 + i * 1.8) * 2.5;
                    py = anchorY - rise;
                    if (i % 2 == 0) {
                        tex = P_EFFECT[Math.min(P_EFFECT.length - 1, (int) (life * P_EFFECT.length))];
                    } else {
                        tex = P_SPELL[Math.min(P_SPELL.length - 1, (int) (life * P_SPELL.length))];
                    }
                    tintRgb = palette.particlePrimaryRgb();
                    drawSize = 7;
                }
                case GOLD_HOLY -> {
                    // Radiant gold sparkles (+ real golden hearts for Golden Apple / Totem!)
                    double rise = life * (9.0 + h3 * 6.0);
                    px = anchorX + outNx * (2.5 + life * 4.0) + Math.sin(life * 5.0 + i) * 2.0;
                    py = anchorY - rise * 0.85;
                    if (palette.heartsAccent() && i % 3 == 0) {
                        tex = (i % 6 == 0) ? P_HEART : P_GOLDHEART[Math.min(P_GOLDHEART.length - 1, (int) (life * P_GOLDHEART.length))];
                        drawSize = 6;
                    } else if (i % 2 == 0) {
                        tex = P_SPARK[Math.min(P_SPARK.length - 1, (int) (life * P_SPARK.length))];
                        tintRgb = 0xFDE047;
                        drawSize = 6;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = 0xFACC15;
                        drawSize = 5;
                    }
                }
                case DIAMOND, EMERALD -> {
                    // Crisp twinkling gem sparkles drifting gently outward!
                    px = anchorX + outNx * (2.0 + life * 6.5) + Math.sin(life * 4.5 + i * 1.6) * 2.0;
                    py = anchorY + outNy * (2.0 + life * 6.5) - life * 3.0;
                    if (i % 3 == 0) {
                        tex = P_GLINT;
                        tintRgb = palette.particleSecondaryRgb();
                        drawSize = 6;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = palette.particlePrimaryRgb();
                        drawSize = 6;
                    }
                }
                case NATURE_CHERRY -> {
                    // Soft pink sakura cherry petals fluttering down!
                    px = anchorX + outNx * 3.0 + Math.sin(life * 5.0 + i * 1.7) * 5.0;
                    py = anchorY + life * (10.0 + h3 * 6.0) - 3.0;
                    tex = P_CHERRY[(i + (int) (timeSec * 4.0)) % P_CHERRY.length];
                    drawSize = 5;
                }
                case NATURE_LEAF -> {
                    // Vibrant green leaves fluttering gently down!
                    px = anchorX + outNx * 3.0 + Math.sin(life * 5.0 + i * 1.7) * 4.5;
                    py = anchorY + life * (10.0 + h3 * 6.0) - 3.0;
                    tex = P_LEAF[(i + (int) (timeSec * 4.0)) % P_LEAF.length];
                    tintRgb = 0x4ADE80;
                    drawSize = 5;
                }
                case COMBAT -> {
                    // Sharp critical-hit & enchanted-hit combat sparks!
                    px = anchorX + outNx * (2.0 + life * 7.0);
                    py = anchorY + outNy * (2.0 + life * 7.0) - life * 2.5;
                    tex = (i % 2 == 0) ? P_CRIT : P_ENCH_HIT;
                    drawSize = 6;
                }
                default -> {
                    // Sleek Finlandia violet-cyan ambient sparkles drifting gently around the border!
                    px = anchorX + outNx * (2.0 + life * 5.5) + Math.sin(life * 4.0 + i * 1.5) * 1.8;
                    py = anchorY + outNy * (2.0 + life * 5.5) - life * 3.0;
                    if (i % 3 == 0) {
                        tex = P_GLOW;
                        tintRgb = palette.particleSecondaryRgb();
                        drawSize = 5;
                    } else {
                        tex = P_GLITTER[Math.min(P_GLITTER.length - 1, (int) (life * P_GLITTER.length))];
                        tintRgb = palette.particlePrimaryRgb();
                        drawSize = 5;
                    }
                }
            }

            int drawX = (int) Math.round(px) - drawSize / 2;
            int drawY = (int) Math.round(py) - drawSize / 2;
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    tex,
                    drawX,
                    drawY,
                    0.0f,
                    0.0f,
                    drawSize,
                    drawSize,
                    1,
                    1,
                    1,
                    1,
                    withAlpha(tintRgb, alpha)
            );
        }
    }

    // --- Item Theme Resolution (Vanilla + Custom Finlandia Items) ---

    private static TooltipPalette resolvePalette(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return paletteFor(ThemeKind.DEFAULT, 0, false);
        }

        String itemPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        Identifier modelId = stack.get(DataComponents.ITEM_MODEL);
        String modelPath = modelId != null ? modelId.getPath().toLowerCase(Locale.ROOT) : "";
        String customTagStr = "";
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null && !cd.isEmpty()) {
            CompoundTag tag = cd.copyTag();
            String tf = tag.getStringOr("finlandia_tntfall_item", "");
            if (!tf.isEmpty()) {
                customTagStr = tf.toLowerCase(Locale.ROOT);
            }
        }
        String combined = itemPath + " " + modelPath + " " + customTagStr + " " + name;

        // 0. Rainbow Master Tool (all-in-one prismatic tool!)
        if (modelPath.contains("master_tool") || combined.contains("master_tool") || combined.contains("master tool")) {
            return paletteFor(ThemeKind.RAINBOW, 0, false);
        }

        // 1. Frozen Fireball (dual ice + fire!)
        if (modelPath.contains("frozen_fireball")
                || (name.contains("frozen") && (name.contains("fire") || itemPath.contains("fire_charge")))) {
            return paletteFor(ThemeKind.FROZEN_FIRE, 0, false);
        }

        // 2. Ender / Black-Hole / Void / Portal items
        if (combined.contains("ender_pearl") || combined.contains("ride_pearl") || combined.contains("ender_eye")
                || combined.contains("blackhole") || combined.contains("black-hole") || combined.contains("black hole")
                || combined.contains("void_totem") || combined.contains("void totem")
                || combined.contains("chorus") || combined.contains("end_stone") || combined.contains("obsidian")
                || combined.contains("shulker") || combined.contains("dragon")) {
            return paletteFor(ThemeKind.ENDER, 0, false);
        }

        // 3. Sonic Boom / Sculk / Warden / Echo
        if (combined.contains("sonic_boom") || combined.contains("sonic boom")
                || combined.contains("echo_shard") || combined.contains("sculk") || combined.contains("warden")) {
            return paletteFor(ThemeKind.SONIC_SCULK, 0, false);
        }

        // 4. Fire / Blaze / TNT / Explosive weapons
        if (combined.contains("fire_charge") || combined.contains("fireball") || combined.contains("blaze")
                || combined.contains("tnt") || combined.contains("nuke") || combined.contains("airstrike")
                || combined.contains("landmine") || combined.contains("explosive")
                || combined.contains("lava") || combined.contains("magma")
                || combined.contains("flint_and_steel") || combined.contains("campfire")
                || combined.contains("firework") || combined.contains("flame")) {
            return paletteFor(ThemeKind.FIRE, 0, false);
        }

        // 5. Wind / Breeze / Elytra / Flight
        if (combined.contains("wind_charge") || combined.contains("wind charge")
                || combined.contains("breeze") || combined.contains("elytra") || combined.contains("feather")) {
            return paletteFor(ThemeKind.WIND, 0, false);
        }

        // 6. Potions / Magic Milk
        PotionContents pc = stack.get(DataComponents.POTION_CONTENTS);
        if (pc != null || itemPath.contains("potion") || combined.contains("magic milk") || itemPath.equals("milk_bucket")) {
            int pColor = (pc != null) ? (pc.getColorOr(0xC084FC) & 0xFFFFFF) : 0xF472B6;
            if (modelPath.contains("strength_potion")) {
                pColor = 0xF59E0B;
            }
            return paletteFor(ThemeKind.POTION, pColor, false);
        }

        // 7. Water / Ice / Ocean / Trident / Fish / Snowball
        if (combined.contains("water") || combined.contains("trident") || combined.contains("ice")
                || combined.contains("snowball") || combined.contains("bedbug")
                || combined.contains("sponge") || combined.contains("prismarine")
                || itemPath.equals("cod") || combined.contains("slap fish")) {
            return paletteFor(ThemeKind.WATER_ICE, 0, false);
        }

        // 8. Golden Apple / Totem / Gold / Lightning / Star
        if (combined.contains("golden_apple") || combined.contains("totem")
                || combined.contains("gold") || combined.contains("lightning")
                || combined.contains("spectral_arrow") || combined.contains("nether_star")
                || combined.contains("bell") || combined.contains("ready")) {
            boolean hearts = combined.contains("apple") || combined.contains("totem");
            return paletteFor(ThemeKind.GOLD_HOLY, 0, hearts);
        }

        // 9. Diamond gear & gems
        if (combined.contains("diamond")) {
            return paletteFor(ThemeKind.DIAMOND, 0, false);
        }

        // 10. Emerald / Slime / Bridge Egg
        if (combined.contains("emerald") || combined.contains("slime") || combined.contains("bridge_egg")
                || combined.contains("bridge egg")) {
            return paletteFor(ThemeKind.EMERALD, 0, false);
        }

        // 11. Sakura / Cherry / Leaves
        if (combined.contains("cherry") || combined.contains("sakura")) {
            return paletteFor(ThemeKind.NATURE_CHERRY, 0, false);
        }
        if (itemPath.contains("leaves") || combined.contains("leaf") || itemPath.contains("sapling")) {
            return paletteFor(ThemeKind.NATURE_LEAF, 0, false);
        }

        // 12. Weapons & Tools
        if (itemPath.contains("sword") || itemPath.contains("axe") || itemPath.contains("bow")
                || itemPath.contains("mace") || itemPath.contains("spear") || itemPath.contains("arrow")
                || modelPath.contains("kb_stick") || stack.isEnchanted()) {
            return paletteFor(ThemeKind.COMBAT, 0, false);
        }

        return paletteFor(ThemeKind.DEFAULT, 0, false);
    }

    private static TooltipPalette paletteFor(ThemeKind kind, int customRgb, boolean hearts) {
        return switch (kind) {
            case RAINBOW -> new TooltipPalette(
                    kind,
                    0xEE130C26, 0xF2091622,
                    0xFFFF55AA, 0xFF38BDF8, 0xFFFFFFFF,
                    0xFF6BE6, 0x38BDF8,
                    0xFFE047, 0x55FF66, false
            );
            case FROZEN_FIRE -> new TooltipPalette(
                    kind,
                    0xEC09192B, 0xF0240C16,
                    0xFF38BDF8, 0xFFF97316, 0xFF7DD3FC,
                    0x38BDF8, 0xFB923C,
                    0x38BDF8, 0xFB923C, false
            );
            case FIRE -> new TooltipPalette(
                    kind,
                    0xEE1F0B07, 0xF2120506,
                    0xFFFF9F1C, 0xFFDC2626, 0xFFFDE047,
                    0xF97316, 0xEF4444,
                    0xFB923C, 0xFACC15, false
            );
            case ENDER -> new TooltipPalette(
                    kind,
                    0xEE140826, 0xF208161C,
                    0xFFC084FC, 0xFF2DD4BF, 0xFFE879F9,
                    0xA855F7, 0x2DD4BF,
                    0xC855FF, 0x33E8B8, false
            );
            case SONIC_SCULK -> new TooltipPalette(
                    kind,
                    0xEE04151E, 0xF2050A14,
                    0xFF22D3EE, 0xFF0D9488, 0xFF67E8F9,
                    0x06B6D4, 0x14B8A6,
                    0x22D3EE, 0x5EEAD4, false
            );
            case WIND -> new TooltipPalette(
                    kind,
                    0xEE0F1B2B, 0xF20B1320,
                    0xFFE0F2FE, 0xFF38BDF8, 0xFFFFFFFF,
                    0xBAE6FD, 0x7DD3FC,
                    0xE0F2FE, 0x7DD3FC, false
            );
            case WATER_ICE -> new TooltipPalette(
                    kind,
                    0xEE071A2B, 0xF206101F,
                    0xFF67E8F9, 0xFF0284C7, 0xFFA5F3FC,
                    0x38BDF8, 0x22D3EE,
                    0x7DD3FC, 0xA5F3FC, false
            );
            case DIAMOND -> new TooltipPalette(
                    kind,
                    0xEE071C28, 0xF2081022,
                    0xFF67E8F9, 0xFF3B82F6, 0xFFCFFAFE,
                    0x22D3EE, 0x60A5FA,
                    0x67E8F9, 0xE0F2FE, false
            );
            case EMERALD -> new TooltipPalette(
                    kind,
                    0xEE071E12, 0xF205120C,
                    0xFF4ADE80, 0xFF059669, 0xFFBBF7D0,
                    0x22C55E, 0x34D399,
                    0x4ADE80, 0xBBF7D0, false
            );
            case POTION -> {
                int rgb = (customRgb != 0) ? customRgb : 0xC084FC;
                int darkTop = 0xEE000000 | darken(rgb, 0.16f);
                int darkBot = 0xF2000000 | darken(rgb, 0.08f);
                yield new TooltipPalette(
                        kind,
                        darkTop, darkBot,
                        0xFF000000 | brighten(rgb, 1.25f),
                        0xFF000000 | darken(rgb, 0.72f),
                        0xFF000000 | brighten(rgb, 1.45f),
                        rgb, brighten(rgb, 1.15f),
                        rgb, brighten(rgb, 1.3f), false
                );
            }
            case GOLD_HOLY -> new TooltipPalette(
                    kind,
                    0xEE211606, 0xF2140D05,
                    0xFFFDE047, 0xFFD97706, 0xFFFEF08A,
                    0xFACC15, 0xF59E0B,
                    0xFDE047, 0xFDBA74, hearts
            );
            case NATURE_CHERRY -> new TooltipPalette(
                    kind,
                    0xEE220E1B, 0xF2130812,
                    0xFFF9A8D4, 0xFFEC4899, 0xFFFCE7F3,
                    0xF472B6, 0xF9A8D4,
                    0xF9A8D4, 0xFBCFE8, false
            );
            case NATURE_LEAF -> new TooltipPalette(
                    kind,
                    0xEE0B1D0F, 0xF207120A,
                    0xFF86EFAC, 0xFF16A34A, 0xFFDCFCE7,
                    0x4ADE80, 0x22C55E,
                    0x4ADE80, 0x86EFAC, false
            );
            case COMBAT -> new TooltipPalette(
                    kind,
                    0xEE151322, 0xF20C0B16,
                    0xFFCBD5E1, 0xFF818CF8, 0xFFF1F5F9,
                    0x94A3B8, 0xA78BFA,
                    0xE2E8F0, 0xC4B5FD, false
            );
            case DEFAULT -> new TooltipPalette(
                    kind,
                    0xEE110C22, 0xF20A0817,
                    0xFFA78BFA, 0xFF38BDF8, 0xFFE0E7FF,
                    0x8B5CF6, 0x38BDF8,
                    0xC4B5FD, 0x7DD3FC, false
            );
        };
    }

    // --- Color & Math Helpers ---

    private static int hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6.0f;
        int i = (int) Math.floor(hh);
        float f = hh - i;
        float p = v * (1.0f - s);
        float q = v * (1.0f - s * f);
        float t = v * (1.0f - s * (1.0f - f));
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255.0f) << 16)
                | (Math.round(g * 255.0f) << 8)
                | Math.round(b * 255.0f);
    }

    private static int withAlpha(int rgbOrArgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgbOrArgb & 0x00FFFFFF);
    }

    private static int brighten(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.min(255, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static int darken(int rgb, float factor) {
        int r = Math.max(0, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.max(0, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.max(0, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static double modPos(double v, double m) {
        double r = v % m;
        return r < 0.0 ? r + m : r;
    }

    private static double hash01(int seed) {
        int x = seed * 0x27d4eb2d;
        x = (x ^ (x >>> 15)) * 0x85ebca6b;
        x = x ^ (x >>> 13);
        return (x & 0xFFFF) / 65536.0;
    }
}
