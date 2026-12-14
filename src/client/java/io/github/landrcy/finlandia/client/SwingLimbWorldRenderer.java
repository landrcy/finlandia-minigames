package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.landrcy.finlandia.swing.SwingEngine;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * World-space elastic skinned limb renderer hooked into {@code LevelRenderEvents.COLLECT_SUBMITS}.
 * Draws:
 * <ul>
 *   <li><b>Left &amp; Right Stretched Skinned Arms + 3D Fist Tips</b> shooting out from each player's actual
 *       shoulder all the way to the skyscraper block they're swinging from (visible in 1st-person, F5, and multiplayer!)</li>
 *   <li><b>Stretch Punch / Grab Elastic Arm</b> snapping out 22–24 blocks with the player's actual skin texture</li>
 *   <li><b>Stretched Giraffe Neck Column</b> seamlessly connecting shoulders to the elevated head!</li>
 * </ul>
 */
public final class SwingLimbWorldRenderer {

    private static final int FULL_BRIGHT = 0xF000F0;

    private SwingLimbWorldRenderer() {}

    public static void collect(LevelRenderContext context) {
        if (!SwingClientState.isSwingEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 camPos = context.levelState().cameraRenderState.pos;

        for (SwingClientState.ClientMorph morph : SwingClientState.getAllMorphs()) {
            Entity ent = level.getEntity(morph.entityId);
            if (!(ent instanceof AbstractClientPlayer player) || !player.isAlive()) {
                continue;
            }
            float leftExt = morph.getLeftExtend(pt);
            float rightExt = morph.getRightExtend(pt);
            float punchExt = morph.getPunchExtend(pt);
            float neck = morph.getNeckStretch(pt);
            int bodyForm = morph.bodyForm;
            float fp = morph.getFormProgress(pt);
            boolean hasFormGeom = (bodyForm == 1 || bodyForm == 2 || bodyForm == 8) && fp > 0.05f;
            if (leftExt < 0.02f && rightExt < 0.02f && punchExt < 0.02f && neck < 0.02f && !hasFormGeom) {
                continue;
            }

            Identifier skinTex = player.getSkin().body().texturePath();
            Vec3 playerPos = player.getPosition(pt);
            float legScale = morph.getLegScale(pt);
            float tiny = morph.getTinyMode(pt);
            float giantFists = morph.getGiantFists(pt);
            float scale = Mth.lerp(tiny, 1.0f, 0.35f);
            double legLift = (legScale - 1.0) * 0.75 * scale;
            double shoulderY = playerPos.y + (1.38 * scale) + legLift;

            // Compute left/right shoulder world positions aligned with player body yaw
            float yawRad = (float) Math.toRadians(player.getViewYRot(pt));
            Vec3 rightVec = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
            double shoulderOffset = (0.34 + morph.getBalloonTorso(pt) * 0.25) * scale;
            Vec3 leftShoulder = new Vec3(playerPos.x, shoulderY, playerPos.z).subtract(rightVec.scale(shoulderOffset));
            Vec3 rightShoulder = new Vec3(playerPos.x, shoulderY, playerPos.z).add(rightVec.scale(shoulderOffset));

            // If local player in 1st-person, bias shoulders slightly forward/down so the arms visibly shoot from screen edges!
            boolean localFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());
            Vec3 look = player.getViewVector(pt).normalize();
            if (localFirstPerson) {
                Vec3 camBase = camPos;
                leftShoulder = camBase.subtract(rightVec.scale(0.32)).add(look.scale(0.28)).add(0, -0.22, 0);
                rightShoulder = camBase.add(rightVec.scale(0.32)).add(look.scale(0.28)).add(0, -0.22, 0);
            }

            final Vec3 fLeftShoulder = leftShoulder;
            final Vec3 fRightShoulder = rightShoulder;
            final Vec3 fLook = look;
            final double baseRadius = (0.115 + giantFists * 0.06) * scale;
            final double fistRadius = (0.17 + giantFists * 0.24) * scale;

            context.submitNodeCollector().submitCustomGeometry(
                    context.poseStack(),
                    RenderTypes.entityTranslucent(skinTex),
                    (pose, consumer) -> {
                        if (leftExt > 0.02f) {
                            Vec3 tip = fLeftShoulder.lerp(morph.leftAnchor, leftExt);
                            // Left Arm skin sleeve UVs on standard 64x64 player skin: u=36..40/64, v=52..64/64
                            renderElasticLimb(pose, consumer, camPos, fLeftShoulder, tip, baseRadius, fistRadius,
                                    36f / 64f, 40f / 64f, 52f / 64f, 64f / 64f, morph.leftAnchored ? 0.35 : 0.05);
                        }
                        if (rightExt > 0.02f) {
                            Vec3 tip = fRightShoulder.lerp(morph.rightAnchor, rightExt);
                            // Right Arm skin sleeve UVs: u=44..48/64, v=20..32/64
                            renderElasticLimb(pose, consumer, camPos, fRightShoulder, tip, baseRadius, fistRadius,
                                    44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, morph.rightAnchored ? 0.35 : 0.05);
                        }
                        if (punchExt > 0.02f) {
                            Vec3 start = morph.punchRightArm ? fRightShoulder : fLeftShoulder;
                            Vec3 tip = start.lerp(morph.punchTarget, punchExt);
                            renderElasticLimb(pose, consumer, camPos, start, tip, baseRadius * 1.15, fistRadius * 1.45,
                                    44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, 0.0);
                        }
                        // Stretched Giraffe Neck column (3rd person & multiplayer!)
                        if (neck > 0.03f && !localFirstPerson) {
                            Vec3 neckBase = new Vec3(playerPos.x, playerPos.y + (1.42 * scale) + legLift, playerPos.z);
                            double neckHeight = SwingEngine.computeExtraEyeHeight(1.0f, neck, tiny);
                            Vec3 neckTop = neckBase.add(0.0, neckHeight, 0.0);
                            // Skin face/neck tone UV patch (u=10..14/64, v=13..16/64)
                            renderElasticLimb(pose, consumer, camPos, neckBase, neckTop, 0.135 * scale, 0.0,
                                    10f / 64f, 14f / 64f, 13f / 64f, 16f / 64f, 0.0);
                        }
                        // TANK FORM: 3D Rotating Skin-Armored Cannon Barrel aiming where the player looks!
                        if (bodyForm == 1 && fp > 0.05f) {
                            Vec3 turretOrigin = localFirstPerson
                                    ? camPos.add(fLook.scale(0.45)).add(0, -0.34, 0)
                                    : new Vec3(playerPos.x, playerPos.y + 0.92 * scale, playerPos.z);
                            Vec3 muzzle = turretOrigin.add(fLook.scale(2.15 * fp * scale));
                            renderElasticLimb(pose, consumer, camPos, turretOrigin, muzzle, 0.21 * scale, 0.27 * scale,
                                    20f / 64f, 28f / 64f, 20f / 64f, 32f / 64f, 0.0);
                        }
                        // FINGER GUN: Extended 3D Skinned Finger-Gun Barrel pointing cleanly from right hand!
                        if (bodyForm == 2 && fp > 0.05f) {
                            Vec3 origin = fRightShoulder;
                            Vec3 fingerTip = origin.add(fLook.scale(1.25 * fp * scale));
                            renderElasticLimb(pose, consumer, camPos, origin, fingerTip, 0.085 * scale, 0.055 * scale,
                                    44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, 0.0);
                        }
                        // DRILL TORPEDO: Spinning 3D Conical Skin-Drill out front!
                        if (bodyForm == 8 && fp > 0.05f) {
                            Vec3 drillBase = localFirstPerson
                                    ? camPos.add(fLook.scale(0.55)).add(0, -0.25, 0)
                                    : new Vec3(playerPos.x, playerPos.y + 0.85 * scale, playerPos.z).add(fLook.scale(0.5 * scale));
                            Vec3 drillTip = drillBase.add(fLook.scale(1.65 * fp * scale));
                            renderElasticLimb(pose, consumer, camPos, drillBase, drillTip, 0.28 * scale, 0.04 * scale,
                                    44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, 0.0);
                        }
                    }
            );
        }
    }

    private static void renderElasticLimb(
            PoseStack.Pose pose,
            VertexConsumer vc,
            Vec3 camPos,
            Vec3 start,
            Vec3 end,
            double radius,
            double fistRadius,
            float u0, float u1, float v0, float v1,
            double sagStrength
    ) {
        Vec3 diff = end.subtract(start);
        double totalLen = diff.length();
        if (totalLen < 0.08) return;

        int segments = Math.max(4, Math.min(14, (int) (totalLen * 0.55) + 4));
        Vec3 forward = diff.scale(1.0 / totalLen);
        Vec3 upRef = Math.abs(forward.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sideA = forward.cross(upRef).normalize();
        Vec3 sideB = forward.cross(sideA).normalize();

        double sag = Math.min(1.6, totalLen * 0.045) * sagStrength;
        Vec3 prevPt = start;

        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            double curveSag = Math.sin(t * Math.PI) * sag;
            Vec3 nextPt = start.lerp(end, t).add(0.0, -curveSag, 0.0);
            // Slightly taper elastic middle when super stretched, like real stretched rubber!
            double taper = 1.0 - 0.25 * Math.sin(t * Math.PI);
            double r = radius * taper;

            emitBoxSegment(pose, vc, camPos, prevPt, nextPt, sideA, sideB, r, u0, u1, v0, v1);
            prevPt = nextPt;
        }

        if (fistRadius > 0.01) {
            Vec3 fistStart = end.subtract(forward.scale(fistRadius * 1.4));
            emitBoxSegment(pose, vc, camPos, fistStart, end, sideA, sideB, fistRadius, u0, u1, v0 + (v1 - v0) * 0.65f, v1);
        }
    }

    private static void emitBoxSegment(
            PoseStack.Pose pose,
            VertexConsumer vc,
            Vec3 camPos,
            Vec3 a, Vec3 b,
            Vec3 sideA, Vec3 sideB,
            double r,
            float u0, float u1, float v0, float v1
    ) {
        Vec3 a00 = a.add(sideA.scale(-r)).add(sideB.scale(-r)).subtract(camPos);
        Vec3 a10 = a.add(sideA.scale(r)).add(sideB.scale(-r)).subtract(camPos);
        Vec3 a11 = a.add(sideA.scale(r)).add(sideB.scale(r)).subtract(camPos);
        Vec3 a01 = a.add(sideA.scale(-r)).add(sideB.scale(r)).subtract(camPos);

        Vec3 b00 = b.add(sideA.scale(-r)).add(sideB.scale(-r)).subtract(camPos);
        Vec3 b10 = b.add(sideA.scale(r)).add(sideB.scale(-r)).subtract(camPos);
        Vec3 b11 = b.add(sideA.scale(r)).add(sideB.scale(r)).subtract(camPos);
        Vec3 b01 = b.add(sideA.scale(-r)).add(sideB.scale(r)).subtract(camPos);

        // 4 longitudinal faces of the skinned arm prism
        emitQuad(pose, vc, a00, a10, b10, b00, (float) -sideB.x, (float) -sideB.y, (float) -sideB.z, u0, u1, v0, v1);
        emitQuad(pose, vc, a10, a11, b11, b10, (float) sideA.x, (float) sideA.y, (float) sideA.z, u0, u1, v0, v1);
        emitQuad(pose, vc, a11, a01, b01, b11, (float) sideB.x, (float) sideB.y, (float) sideB.z, u0, u1, v0, v1);
        emitQuad(pose, vc, a01, a00, b00, b01, (float) -sideA.x, (float) -sideA.y, (float) -sideA.z, u0, u1, v0, v1);
        // End cap
        emitQuad(pose, vc, b00, b10, b11, b01, 0f, 1f, 0f, u0, u1, v0, v1);
    }

    private static void emitQuad(
            PoseStack.Pose pose, VertexConsumer vc,
            Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
            float nx, float ny, float nz,
            float u0, float u1, float v0, float v1
    ) {
        putVertex(pose, vc, p0, u0, v0, nx, ny, nz);
        putVertex(pose, vc, p1, u1, v0, nx, ny, nz);
        putVertex(pose, vc, p2, u1, v1, nx, ny, nz);
        putVertex(pose, vc, p3, u0, v1, nx, ny, nz);
    }

    private static void putVertex(PoseStack.Pose pose, VertexConsumer vc, Vec3 p, float u, float v, float nx, float ny, float nz) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
