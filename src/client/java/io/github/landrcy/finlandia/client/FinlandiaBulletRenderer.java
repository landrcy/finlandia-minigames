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
 * 3D physical projectile renderer for {@link FinlandiaBulletEntity}!
 * Renders glowing brass/copper FMJ slugs, chunky .429/.50 BMG rounds, cyan electromagnetic railgun bolts,
 * and dark-carbon broadhead arrows with red fletching oriented along the bullet's exact velocity vector!
 */
public final class FinlandiaBulletRenderer extends EntityRenderer<FinlandiaBulletEntity, FinlandiaBulletRenderer.BulletRenderState> {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Identifier WHITE_TEX = FinlandiaMod.id("textures/block/nothing_block.png");

    public static final class BulletRenderState extends EntityRenderState {
        public FinlandiaBulletEntity.BulletStyle style = FinlandiaBulletEntity.BulletStyle.BULLET_9MM;
        public float yRot = 0.0f;
        public float xRot = 0.0f;
        public boolean stuck = false;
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
        float r = style.radius;
        float len = state.stuck ? style.length * 0.72f : style.length;
        int cr = (style.coreRgb >> 16) & 0xFF;
        int cg = (style.coreRgb >> 8) & 0xFF;
        int cb = style.coreRgb & 0xFF;
        int tr = (style.trailRgb >> 16) & 0xFF;
        int tg = (style.trailRgb >> 8) & 0xFF;
        int tb = style.trailRgb & 0xFF;
        boolean stuck = state.stuck;

        submitCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.entityTranslucent(WHITE_TEX),
                (pose, consumer) -> {
                    // 1. Solid metallic / glowing bullet slug body (box along Z: [-len*0.35 .. +len*0.45])
                    float zFront = len * 0.45f;
                    float zBack = -len * 0.35f;
                    emitBox(pose, consumer, -r, -r, zBack, r, r, zFront, cr, cg, cb, 255);

                    // 2. Luminous tracer tail behind slug while in flight (or red fletching vanes for carbon arrow!)
                    if (!stuck) {
                        float tailBack = -len * 1.35f;
                        float rt = r * 0.65f;
                        emitBox(pose, consumer, -rt, -rt, tailBack, rt, rt, zBack, tr, tg, tb, 185);
                    } else if (style == FinlandiaBulletEntity.BulletStyle.CARBON_ARROW) {
                        // Crisp red fletching vanes visible on stuck carbon arrows!
                        float fr = r * 1.9f;
                        emitBox(pose, consumer, -fr, -r * 0.35f, zBack - 0.16f, fr, r * 0.35f, zBack, tr, tg, tb, 235);
                        emitBox(pose, consumer, -r * 0.35f, -fr, zBack - 0.16f, r * 0.35f, fr, zBack, tr, tg, tb, 235);
                    }
                }
        );

        poseStack.popPose();
        super.submit(state, poseStack, submitCollector, cameraState);
    }

    private static void emitBox(
            PoseStack.Pose pose, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            int r, int g, int b, int a
    ) {
        // Front (+Z)
        emitQuad(pose, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a);
        // Back (-Z)
        emitQuad(pose, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a);
        // Top (+Y)
        emitQuad(pose, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a);
        // Bottom (-Y)
        emitQuad(pose, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a);
        // Right (+X)
        emitQuad(pose, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a);
        // Left (-X)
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
