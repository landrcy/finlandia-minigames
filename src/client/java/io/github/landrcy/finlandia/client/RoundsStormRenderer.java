package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.network.RoundsStormSyncPayload;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Renders the glowing translucent 3D cylindrical <b>ROUNDS Storm Circle Barrier</b>
 * (via {@code LevelRenderEvents.COLLECT_SUBMITS}) plus a sleek top-center storm warning/radius
 * indicator and subtle purple edge vignette when you step outside the safe circle!
 */
public final class RoundsStormRenderer {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int CYLINDER_SEGMENTS = 64;
    private static final Identifier STORM_TEX = FinlandiaMod.id("textures/misc/storm_wall.png");

    private static volatile RoundsStormSyncPayload latest = RoundsStormSyncPayload.inactive();
    private static double prevRadius = 0.0;
    private static double currRadius = 0.0;
    private static boolean initializedRadius = false;

    private RoundsStormRenderer() {}

    public static void update(RoundsStormSyncPayload payload) {
        latest = payload != null ? payload : RoundsStormSyncPayload.inactive();
        if (!latest.active()) {
            initializedRadius = false;
            prevRadius = 0.0;
            currRadius = 0.0;
        } else if (!initializedRadius) {
            prevRadius = latest.radius();
            currRadius = latest.radius();
            initializedRadius = true;
        }
    }

    public static void tick(Minecraft mc) {
        RoundsStormSyncPayload data = latest;
        if (data == null || !data.active()) {
            return;
        }
        prevRadius = currRadius;
        currRadius = Mth.lerp(0.35, currRadius, data.radius());
    }

    public static void reset() {
        latest = RoundsStormSyncPayload.inactive();
        initializedRadius = false;
        prevRadius = 0.0;
        currRadius = 0.0;
    }

    public static void collectWorld(LevelRenderContext context) {
        RoundsStormSyncPayload data = latest;
        if (data == null || !data.active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double radius = Math.max(0.4, Mth.lerp(pt, prevRadius, currRadius));
        double cx = data.centerX();
        double cz = data.centerZ();
        double minY = data.minY();
        double maxY = data.maxY();
        double height = Math.max(12.0, maxY - minY);

        Vec3 camPos = context.levelState().cameraRenderState.pos;
        float time = (mc.level.getGameTime() + pt) * 0.04f;
        float vScroll = (time * 0.65f) % 1.0f;
        float uRepeat = (float) Math.max(6.0, (2.0 * Math.PI * radius) / 4.5);
        float vRepeat = (float) Math.max(4.0, height / 6.0);

        // Pulse intensity faster when storm shrinks tight
        float pulse = 0.85f + 0.15f * Mth.sin(time * (radius < 8.0 ? 5.0f : 2.5f));
        int baseAlpha = (int) (145 * pulse);

        context.submitNodeCollector().submitCustomGeometry(
                context.poseStack(),
                RenderTypes.entityTranslucent(STORM_TEX),
                (pose, vc) -> {
                    float y0 = (float) (minY - camPos.y);
                    float y1 = (float) (maxY - camPos.y);
                    for (int i = 0; i < CYLINDER_SEGMENTS; i++) {
                        double a0 = (i / (double) CYLINDER_SEGMENTS) * Math.PI * 2.0;
                        double a1 = ((i + 1) / (double) CYLINDER_SEGMENTS) * Math.PI * 2.0;

                        float x0 = (float) (cx + Math.cos(a0) * radius - camPos.x);
                        float z0 = (float) (cz + Math.sin(a0) * radius - camPos.z);
                        float x1 = (float) (cx + Math.cos(a1) * radius - camPos.x);
                        float z1 = (float) (cz + Math.sin(a1) * radius - camPos.z);

                        float nx = (float) Math.cos((a0 + a1) * 0.5);
                        float nz = (float) Math.sin((a0 + a1) * 0.5);

                        float u0 = (i / (float) CYLINDER_SEGMENTS) * uRepeat + (time * 0.15f);
                        float u1 = ((i + 1) / (float) CYLINDER_SEGMENTS) * uRepeat + (time * 0.15f);
                        float v0 = vScroll;
                        float v1 = vScroll + vRepeat;

                        emitStormQuad(pose, vc, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0,
                                nx, 0f, nz, u0, u1, v0, v1, 215, 70, 255, baseAlpha);
                    }
                }
        );
    }

    public static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        RoundsStormSyncPayload data = latest;
        if (data == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int sw = graphics.guiWidth();
        int sh = graphics.guiHeight();

        if (data.active()) {
            double dist = Math.hypot(mc.player.getX() - data.centerX(), mc.player.getZ() - data.centerZ());
            boolean outside = dist > currRadius;

            // Subtle purple storm vignette around screen edges when standing OUTSIDE the safe circle!
            if (outside) {
                int edge = 28;
                graphics.fillGradient(0, 0, sw, edge, 0x998B1FF0, 0x008B1FF0);
                graphics.fillGradient(0, sh - edge, sw, sh, 0x008B1FF0, 0x998B1FF0);
                graphics.fill(0, 0, 12, sh, 0x668B1FF0);
                graphics.fill(sw - 12, 0, sw, sh, 0x668B1FF0);
            }

            String label = outside
                    ? String.format("⚡ IN THE STORM! MOVE TO CENTER (%.1fm)", currRadius)
                    : String.format("⚡ STORM CLOSING • Safe Radius: %.1fm", currRadius);
            int color = outside ? 0xFFFF55FF : 0xFFD8B4FE;
            int w = mc.font.width(label) + 14;
            int bx = (sw - w) / 2;
            int by = 8;
            graphics.fill(bx, by, bx + w, by + 16, outside ? 0xCC4A044E : 0xB01E1B4B);
            graphics.fill(bx, by, bx + w, by + 2, outside ? 0xFFF43F5E : 0xFFA855F7);
            graphics.text(mc.font, Component.literal(label), bx + 7, by + 4, color);
        } else if (data.secondsUntilStorm() > 0 && data.secondsUntilStorm() <= 10) {
            String label = "⚡ STORM CIRCLE IN " + data.secondsUntilStorm() + "s";
            int w = mc.font.width(label) + 14;
            int bx = (sw - w) / 2;
            int by = 8;
            graphics.fill(bx, by, bx + w, by + 16, 0xB01E1B4B);
            graphics.fill(bx, by, bx + w, by + 2, 0xFFFBBF24);
            graphics.text(mc.font, Component.literal(label), bx + 7, by + 4, 0xFFFDE047);
        }
    }

    private static void emitStormQuad(
            PoseStack.Pose pose, VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float u0, float u1, float v0, float v1,
            int r, int g, int b, int a
    ) {
        vc.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, Math.max(40, a - 35)).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(r, g, b, Math.max(40, a - 35)).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }
}
