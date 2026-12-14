package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.gungame.FinlandiaBulletEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Video-game VFX 3D projectile renderer for {@link FinlandiaBulletEntity}!
 * <ul>
 *   <li><b>Ballistic Firearms (SA-35, Desert Eagle, M16A2, Barrett .50)</b>: Pointed glowing white-hot &amp;
 *       vivid video-game yellow bullet slug + long tapered 4-plane golden-yellow tracer streak + additive
 *       emissive yellow energy bloom ({@link RenderTypes#eyes}) readable from every viewing angle!</li>
 *   <li><b>Electromagnetic Railgun</b>: Blinding cyan-white hypervelocity plasma lance + additive cyan halo!</li>
 *   <li><b>Tactical Compound Bow</b>: Sleek dark-carbon broadhead bolt with crisp crimson fletching vanes!</li>
 * </ul>
 */
public final class FinlandiaBulletRenderer extends EntityRenderer<FinlandiaBulletEntity, FinlandiaBulletRenderer.BulletRenderState> {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Identifier WHITE_TEX = FinlandiaMod.id("textures/block/nothing_block.png");

    public static final class BulletRenderState extends EntityRenderState {
        public FinlandiaBulletEntity.BulletStyle style = FinlandiaBulletEntity.BulletStyle.BULLET_9MM;
        public float yRot = 0.0f;
        public float xRot = 0.0f;
        public boolean stuck = false;
        public float charge = 0.0f;
    }

    public FinlandiaBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    @Override
    public BulletRenderState createRenderState() {
        return new BulletRenderState();
    }

    @Override
    public void extractRenderState(FinlandiaBulletEntity entity, BulletRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.style = entity.getBulletStyle();
        state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        state.stuck = entity.isStuckInBlock();
        state.charge = entity.getChargeLevel();
    }

    @Override
    public void submit(
            BulletRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            CameraRenderState cameraState
    ) {
        poseStack.pushPose();
        // Align +Z axis along bullet's exact flight vector (yaw around Y, pitch around X)
        poseStack.rotateDegrees(Axis.YP, state.yRot);
        poseStack.rotateDegrees(Axis.XP, -state.xRot);

        FinlandiaBulletEntity.BulletStyle style = state.style;
        boolean stuck = state.stuck;

        if (style == FinlandiaBulletEntity.BulletStyle.CARBON_ARROW) {
            submitCarbonArrow(poseStack, submitCollector, style, stuck);
        } else {
            submitVideoGameVfxBullet(poseStack, submitCollector, style, state.charge);
        }

        poseStack.popPose();
        super.submit(state, poseStack, submitCollector, cameraState);
    }

    private static void submitVideoGameVfxBullet(
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            FinlandiaBulletEntity.BulletStyle style,
            float chargeLevel
    ) {
        boolean isRail = (style == FinlandiaBulletEntity.BulletStyle.RAILGUN_SLUG);
        float c = isRail ? Mth.clamp(chargeLevel, 0.0f, 1.0f) : 0.0f;
        float r = isRail ? style.radius * (1.0f + c * 2.1f) : style.radius;
        float slugLen = isRail ? style.length * (1.0f + c * 0.65f) : style.length;
        // Long video-game tracer streak length behind the pointed slug (massive beam on charged Railgun!)
        float streakLen = switch (style) {
            case BULLET_9MM -> 1.65f;
            case MAGNUM_429 -> 2.15f;
            case RIFLE_556 -> 2.35f;
            case SNIPER_50BMG -> 3.45f;
            case RAILGUN_SLUG -> 4.20f + c * 5.60f;
            case CARBON_ARROW -> 0.80f;
        };

        // Vivid video-game yellow palette (or blazing white-cyan-violet overcharge beam for Railgun!)
        int tipR = isRail ? 245 : 255;
        int tipG = 255;
        int tipB = isRail ? 255 : 215;

        int coreR = (style.coreRgb >> 16) & 0xFF;
        int coreG = (style.coreRgb >> 8) & 0xFF;
        int coreB = style.coreRgb & 0xFF;

        int trailR = isRail ? Mth.lerpInt(c, 0, 155) : ((style.trailRgb >> 16) & 0xFF);
        int trailG = isRail ? Mth.lerpInt(c, 168, 95) : ((style.trailRgb >> 8) & 0xFF);
        int trailB = (style.trailRgb & 0xFF);

        // Layer 1: Emissive pointed 3D bullet slug + razor-sharp inner tracer/laser ribbon
        submitCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.entityTranslucentEmissive(WHITE_TEX),
                (pose, vc) -> {
                    float zTip = slugLen * 0.62f;
                    float zShoulder = slugLen * 0.20f;
                    float zBase = -slugLen * 0.30f;

                    // Aerodynamic pointed bullet nose cone (4 tapered faces meeting at white-hot tip!)
                    emitPointedNose(pose, vc, r * 0.92f, zShoulder, zTip, coreR, coreG, coreB, tipR, tipG, tipB, 255);
                    // Vivid glowing yellow bullet slug jacket (or incandescent white-cyan rail core)
                    emitBox(pose, vc, -r * 0.92f, -r * 0.92f, zBase, r * 0.92f, r * 0.92f, zShoulder, coreR, coreG, coreB, 255);

                    // Crossed 4-plane tapered video-game tracer/laser streak (visible from EVERY angle!)
                    float zTail = zBase - streakLen;
                    emitCrossedStreak(pose, vc, r * (isRail ? 1.05f : 0.88f), r * (isRail ? 0.14f : 0.05f),
                            zBase + 0.04f, zTail,
                            tipR, tipG, tipB, 240,
                            trailR, trailG, trailB, isRail ? 35 : 20);

                    // Charged Railgun inner blinding white-hot laser core!
                    if (isRail && c > 0.15f) {
                        float innerR = r * 0.48f;
                        emitCrossedStreak(pose, vc, innerR, innerR * 0.18f,
                                zTip * 0.85f, zBase - streakLen * 0.85f,
                                255, 255, 255, 255,
                                180, 252, 255, 45);
                    }
                }
        );

        // Layer 2: Additive luminous video-game energy glow halo (RenderTypes.eyes!)
        submitCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.eyes(WHITE_TEX),
                (pose, vc) -> {
                    float glowR = r * (isRail ? (2.15f + c * 0.95f) : 2.05f);
                    float zTip = slugLen * 0.72f;
                    float zBase = -slugLen * 0.35f;
                    float zGlowTail = zBase - streakLen * (isRail ? 0.96f : 0.88f);

                    // Soft additive aura wrapping the glowing bullet head
                    emitBox(pose, vc, -glowR * 0.72f, -glowR * 0.72f, zBase, glowR * 0.72f, glowR * 0.72f, zTip,
                            coreR, coreG, coreB, isRail ? 140 : 115);

                    // Wide additive tracer/laser bloom fins tapering smoothly to zero
                    emitCrossedStreak(pose, vc, glowR, r * (isRail ? 0.24f : 0.10f), zTip * 0.65f, zGlowTail,
                            coreR, coreG, coreB, isRail ? 165 : 145,
                            trailR, trailG, trailB, 0);
                }
        );
    }

    private static void submitCarbonArrow(
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            FinlandiaBulletEntity.BulletStyle style,
            boolean stuck
    ) {
        float r = style.radius;
        float len = stuck ? style.length * 0.72f : style.length;
        int cr = (style.coreRgb >> 16) & 0xFF;
        int cg = (style.coreRgb >> 8) & 0xFF;
        int cb = style.coreRgb & 0xFF;
        int tr = (style.trailRgb >> 16) & 0xFF;
        int tg = (style.trailRgb >> 8) & 0xFF;
        int tb = style.trailRgb & 0xFF;

        submitCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.entityTranslucent(WHITE_TEX),
                (pose, vc) -> {
                    float zFront = len * 0.48f;
                    float zBack = -len * 0.40f;
                    // Sleek carbon shaft + silver broadhead tip
                    emitBox(pose, vc, -r * 0.65f, -r * 0.65f, zBack, r * 0.65f, r * 0.65f, zFront * 0.72f, cr, cg, cb, 255);
                    emitPointedNose(pose, vc, r * 1.15f, zFront * 0.72f, zFront + 0.14f, 195, 208, 220, 240, 248, 255, 255);
                    // Crisp crimson fletching vanes
                    float fr = r * 2.0f;
                    emitBox(pose, vc, -fr, -r * 0.28f, zBack - 0.14f, fr, r * 0.28f, zBack + 0.04f, tr, tg, tb, 235);
                    emitBox(pose, vc, -r * 0.28f, -fr, zBack - 0.14f, r * 0.28f, fr, zBack + 0.04f, tr, tg, tb, 235);
                }
        );
    }

    /** Emits a 4-sided aerodynamic pointed nose tapering from square base {@code [-r..r]} at {@code z0} to tip {@code (0,0,z1)}. */
    private static void emitPointedNose(
            PoseStack.Pose pose, VertexConsumer vc,
            float r, float z0, float z1,
            int br, int bg, int bb,
            int tr, int tg, int tb, int a
    ) {
        // Top slope
        emitGradQuad(pose, vc, -r, r, z0, r, r, z0, 0, 0, z1, 0, 0, z1, 0, 1, 0, br, bg, bb, a, tr, tg, tb, a);
        // Bottom slope
        emitGradQuad(pose, vc, r, -r, z0, -r, -r, z0, 0, 0, z1, 0, 0, z1, 0, -1, 0, br, bg, bb, a, tr, tg, tb, a);
        // Right slope
        emitGradQuad(pose, vc, r, r, z0, r, -r, z0, 0, 0, z1, 0, 0, z1, 1, 0, 0, br, bg, bb, a, tr, tg, tb, a);
        // Left slope
        emitGradQuad(pose, vc, -r, -r, z0, -r, r, z0, 0, 0, z1, 0, 0, z1, -1, 0, 0, br, bg, bb, a, tr, tg, tb, a);
    }

    /**
     * Emits 4 double-sided tapered tracer ribbons (horizontal, vertical, and both 45° diagonals)
     * from {@code zFront} back to {@code zBack} so the glowing yellow bullet streak reads crisply from every angle!
     */
    private static void emitCrossedStreak(
            PoseStack.Pose pose, VertexConsumer vc,
            float frontHalfW, float backHalfW,
            float zFront, float zBack,
            int fr, int fg, int fb, int fa,
            int br, int bg, int bb, int ba
    ) {
        float diag = 0.70710678f;
        float[][] axes = {
                {1.0f, 0.0f},
                {0.0f, 1.0f},
                {diag, diag},
                {diag, -diag}
        };
        for (float[] ax : axes) {
            float fx = ax[0] * frontHalfW;
            float fy = ax[1] * frontHalfW;
            float bx = ax[0] * backHalfW;
            float by = ax[1] * backHalfW;
            // Front-facing side
            emitGradQuad(pose, vc,
                    -fx, -fy, zFront, fx, fy, zFront,
                    bx, by, zBack, -bx, -by, zBack,
                    0, 1, 0, fr, fg, fb, fa, br, bg, bb, ba);
            // Reverse side (visible from opposite camera angle without culling!)
            emitGradQuad(pose, vc,
                    fx, fy, zFront, -fx, -fy, zFront,
                    -bx, -by, zBack, bx, by, zBack,
                    0, -1, 0, fr, fg, fb, fa, br, bg, bb, ba);
        }
    }

    private static void emitGradQuad(
            PoseStack.Pose pose, VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int r0, int g0, int b0, int a0,
            int r1, int g1, int b1, int a1
    ) {
        vc.addVertex(pose, x0, y0, z0).setColor(r0, g0, b0, a0).setUv(0.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(r0, g0, b0, a0).setUv(1.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(r1, g1, b1, a1).setUv(1.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(r1, g1, b1, a1).setUv(0.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    private static void emitBox(
            PoseStack.Pose pose, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            int r, int g, int b, int a
    ) {
        emitQuad(pose, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a);
        emitQuad(pose, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a);
        emitQuad(pose, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a);
        emitQuad(pose, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a);
        emitQuad(pose, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a);
        emitQuad(pose, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b, a);
    }

    private static void emitQuad(
            PoseStack.Pose pose, VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        vc.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setUv(0.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setUv(1.0f, 0.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setUv(1.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(r, g, b, a).setUv(0.0f, 1.0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }
}
