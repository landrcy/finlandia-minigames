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
 * Multi-segment, multi-material 3D world-space renderer for <b>Swing</b> hooked into
 * {@code LevelRenderEvents.COLLECT_SUBMITS}.
 * <p>
 * Renders:
 * <ul>
 *   <li>Dual stretched skinned Spider-Man swinging arms &amp; stretch-punch arms (with closed end-caps &amp; wide non-obstructive 1st-person corners)</li>
 *   <li>Stretched Giraffe Neck column</li>
 *   <li><b>All 8 Multi-Segment Body Transformations</b> with authentic Minecraft materials &amp; zero 1st-person crosshair obstruction:
 *     <ol>
 *       <li><b>Armored Tank</b>: caterpillar treads, 8 road wheels, sloped chassis, rotating turret &amp; 4-stage cannon with bore evacuator &amp; muzzle brake</li>
 *       <li><b>Sculpted Finger Gun</b>: 5-segment skinned hand (forearm, palm, pointed index barrel, cocked thumb hammer, 3 curled grip fingers)</li>
 *       <li><b>Authentic Minecraft Oak Boat</b>: exact vanilla Oak Boat hull proportions (bottom, left/right gunwales, bow, stern, cross-bench) + twin animated rowing oars</li>
 *       <li><b>Faceted Rolling Ball</b>: 3 interlocking spinning rings + speed equator band</li>
 *       <li><b>Realistic Multi-Segment Feathered Wings</b>: 3-joint articulated wing skeleton (humerus → elbow ulna → wrist manus) with phase-lagged beating, 6 scalloped secondary feathers &amp; 7 splayed primary flight feathers per wing (5.4b wingspan; folds behind back on land!)</li>
 *       <li><b>Realistic Multi-Segment Helicopter</b>: dorsal turbine pack, steel rotor mast, swashplate hub, 4 tapered yellow-tipped main rotor blades, 2.1b tapered tail boom, vertical fin, stabilizers, spinning 4-blade anti-torque tail rotor &amp; twin tubular landing skids</li>
 *       <li><b>3D Helical Spring Coil</b>: 5-turn steel spiral around legs that physically compresses as you charge</li>
 *       <li><b>4-Stage Spiral Auger Drill</b>: stepped steel cone + hazard collar + twin spinning helical spiral flutes</li>
 *     </ol>
 *   </li>
 * </ul>
 */
public final class SwingLimbWorldRenderer {

    private static final int FULL_BRIGHT = 0xF000F0;

    // Verified built-in Minecraft 26.3 vanilla textures
    private static final Identifier TEX_OAK_PLANKS = Identifier.withDefaultNamespace("textures/block/oak_planks.png");
    private static final Identifier TEX_SPRUCE_PLANKS = Identifier.withDefaultNamespace("textures/block/spruce_planks.png");
    private static final Identifier TEX_DARK_OAK_PLANKS = Identifier.withDefaultNamespace("textures/block/dark_oak_planks.png");
    private static final Identifier TEX_WHITE_WOOL = Identifier.withDefaultNamespace("textures/block/white_wool.png");
    private static final Identifier TEX_IRON_BLOCK = Identifier.withDefaultNamespace("textures/block/iron_block.png");
    private static final Identifier TEX_DEEPSLATE_TILES = Identifier.withDefaultNamespace("textures/block/deepslate_tiles.png");
    private static final Identifier TEX_YELLOW_CONCRETE = Identifier.withDefaultNamespace("textures/block/yellow_concrete.png");

    private static final Vec3 WORLD_UP = new Vec3(0.0, 1.0, 0.0);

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
            float rotor = morph.getRotorPhase(pt);
            float wingSpread = morph.getWingSpread(pt);
            float springCharge = morph.getSpringCharge(pt);

            boolean hasSkinLimbs = leftExt > 0.02f || rightExt > 0.02f || punchExt > 0.02f || neck > 0.02f;
            boolean hasBodyForm = bodyForm >= 1 && bodyForm <= 8 && fp > 0.03f;
            if (!hasSkinLimbs && !hasBodyForm) {
                continue;
            }

            Identifier skinTex = player.getSkin().body().texturePath();
            Vec3 playerPos = player.getPosition(pt);
            float legScale = morph.getLegScale(pt);
            float tiny = morph.getTinyMode(pt);
            float giantFists = morph.getGiantFists(pt);
            float scale = Mth.lerp(tiny, 1.0f, 0.35f);
            double legLift = (bodyForm == 0) ? (legScale - 1.0) * 0.75 * scale : 0.0;
            double shoulderY = playerPos.y + (1.38 * scale) + legLift;

            // Head/aim basis
            float viewYawRad = (float) Math.toRadians(player.getViewYRot(pt));
            Vec3 viewFwd = new Vec3(-Math.sin(viewYawRad), 0.0, Math.cos(viewYawRad));
            Vec3 viewRight = new Vec3(-Math.cos(viewYawRad), 0.0, -Math.sin(viewYawRad));
            Vec3 look = player.getViewVector(pt).normalize();
            Vec3 camRight = look.cross(WORLD_UP);
            camRight = camRight.lengthSqr() > 1e-5 ? camRight.normalize() : viewRight;
            Vec3 camUp = camRight.cross(look).normalize();

            // Body yaw basis (keeps hulls, wings, tail booms & tank chassis naturally aligned with player body!)
            float bodyYawDeg = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
            float bodyYawRad = (float) Math.toRadians(bodyYawDeg);
            Vec3 bodyFwd = new Vec3(-Math.sin(bodyYawRad), 0.0, Math.cos(bodyYawRad));
            Vec3 bodyRight = new Vec3(-Math.cos(bodyYawRad), 0.0, -Math.sin(bodyYawRad));

            boolean localFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());

            double shoulderOffset = (0.25 + morph.getBalloonTorso(pt) * 0.22) * scale;
            double socketY = playerPos.y + (1.33 * scale) + legLift;
            Vec3 leftShoulder = new Vec3(playerPos.x, socketY, playerPos.z).subtract(bodyRight.scale(shoulderOffset));
            Vec3 rightShoulder = new Vec3(playerPos.x, socketY, playerPos.z).add(bodyRight.scale(shoulderOffset));
            if (localFirstPerson) {
                // Anchor BEHIND & BELOW the camera plane (-look * 0.35) so stretched arms ALWAYS enter smoothly
                // from the bottom-left / bottom-right screen edges and NEVER show a floating cut-off stump!
                leftShoulder = camPos.subtract(camRight.scale(0.42)).add(camUp.scale(-0.46)).subtract(look.scale(0.35));
                rightShoulder = camPos.add(camRight.scale(0.42)).add(camUp.scale(-0.46)).subtract(look.scale(0.35));
            }

            final Vec3 fLeftShoulder = leftShoulder;
            final Vec3 fRightShoulder = rightShoulder;
            final Vec3 fCamRight = camRight;
            final Vec3 fCamUp = camUp;
            final double baseRadius = (0.11 + giantFists * 0.055) * scale;
            final double fistRadius = (0.165 + giantFists * 0.22) * scale;
            final double socketEmbed = localFirstPerson ? 0.0 : (0.12 * scale);

            // --- PASS 1: Player Skin Geometry (Elastic Swing Arms, Stretch Punch, Giraffe Neck, Finger Gun, Rolling Ball) ---
            if (hasSkinLimbs || (hasBodyForm && (bodyForm == 2 || bodyForm == 4))) {
                context.submitNodeCollector().submitCustomGeometry(
                        context.poseStack(),
                        RenderTypes.entityTranslucent(skinTex),
                        (pose, vc) -> {
                            if (leftExt > 0.02f) {
                                Vec3 tip = fLeftShoulder.lerp(morph.leftAnchor, leftExt);
                                renderElasticLimb(pose, vc, camPos, fLeftShoulder, tip, baseRadius, fistRadius,
                                        36f / 64f, 40f / 64f, 52f / 64f, 64f / 64f, morph.leftAnchored ? 0.32 : 0.05, socketEmbed);
                            }
                            if (rightExt > 0.02f) {
                                Vec3 tip = fRightShoulder.lerp(morph.rightAnchor, rightExt);
                                renderElasticLimb(pose, vc, camPos, fRightShoulder, tip, baseRadius, fistRadius,
                                        44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, morph.rightAnchored ? 0.32 : 0.05, socketEmbed);
                            }
                            if (punchExt > 0.02f) {
                                Vec3 start = morph.punchRightArm ? fRightShoulder : fLeftShoulder;
                                Vec3 tip = start.lerp(morph.punchTarget, punchExt);
                                renderElasticLimb(pose, vc, camPos, start, tip, baseRadius * 1.12, fistRadius * 1.42,
                                        44f / 64f, 48f / 64f, 20f / 64f, 32f / 64f, 0.0, socketEmbed);
                            }
                            if (neck > 0.03f && !localFirstPerson) {
                                Vec3 neckBase = new Vec3(playerPos.x, playerPos.y + (1.40 * scale) + legLift, playerPos.z);
                                double neckHeight = SwingEngine.computeExtraEyeHeight(1.0f, neck, tiny);
                                Vec3 neckTop = neckBase.add(0.0, neckHeight, 0.0);
                                renderElasticLimb(pose, vc, camPos, neckBase, neckTop, 0.13 * scale, 0.0,
                                        10f / 64f, 14f / 64f, 13f / 64f, 16f / 64f, 0.0, 0.08 * scale);
                            }
                            if (hasBodyForm && bodyForm == 2) {
                                renderFingerGun(pose, vc, camPos, localFirstPerson, fRightShoulder, look, fCamRight, fCamUp, fp, scale);
                            }
                            if (hasBodyForm && bodyForm == 4 && !localFirstPerson) {
                                renderRollingBallShell(pose, vc, camPos, playerPos, bodyFwd, bodyRight, fp, scale, rotor);
                            }
                        }
                );
            }

            if (!hasBodyForm) {
                continue;
            }

            // --- PASS 2: Multi-Segment Authentic Material Geometry for Each Body Transformation ---
            switch (bodyForm) {
                case 1 -> renderTankForm(context, camPos, playerPos, localFirstPerson, bodyFwd, bodyRight, viewFwd, viewRight, look, fCamRight, fCamUp, fp, scale);
                case 3 -> renderMinecraftBoat(context, camPos, playerPos, localFirstPerson, bodyFwd, bodyRight, fp, scale, rotor);
                case 4 -> {
                    if (!localFirstPerson) {
                        renderRollingBallStripe(context, camPos, playerPos, bodyFwd, bodyRight, fp, scale, rotor);
                    }
                }
                case 5 -> renderFeatheredWings(context, camPos, playerPos, localFirstPerson, bodyFwd, bodyRight, fp, scale, wingSpread, rotor);
                case 6 -> renderHelicopterForm(context, camPos, playerPos, localFirstPerson, bodyFwd, bodyRight, fp, scale, rotor);
                case 7 -> renderSpringCoil(context, camPos, playerPos, fp, scale, springCharge);
                case 8 -> renderDrillTorpedo(context, camPos, playerPos, localFirstPerson, look, fCamRight, fCamUp, fp, scale, rotor);
                default -> {}
            }
        }
    }

    // =================================================================================================================
    // 1. MULTI-SEGMENT ARMORED TANK (Treads, 8 Road Wheels, Sloped Chassis, Rotating Turret, 4-Stage Cannon + Muzzle Brake)
    // =================================================================================================================
    private static void renderTankForm(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, boolean firstPerson,
            Vec3 bodyFwd, Vec3 bodyRight, Vec3 viewFwd, Vec3 viewRight, Vec3 look, Vec3 camRight, Vec3 camUp,
            float fp, float scale
    ) {
        double s = fp * scale;

        if (firstPerson) {
            // NON-OBSTRUCTIVE 1st-PERSON VIEW: Anchored behind bottom-right camera plane so it NEVER cuts off!
            Vec3 aimPoint = camPos.add(look.scale(18.0));
            Vec3 breech = camPos.add(camRight.scale(0.46)).add(camUp.scale(-0.44)).subtract(look.scale(0.25));
            Vec3 dir = aimPoint.subtract(breech).normalize();
            Vec3 bRight = dir.cross(WORLD_UP);
            bRight = bRight.lengthSqr() > 1e-5 ? bRight.normalize() : camRight;
            Vec3 bUp = bRight.cross(dir).normalize();

            Vec3 evacPos = breech.add(dir.scale(1.18 * fp));
            Vec3 muzzlePos = breech.add(dir.scale(1.85 * fp));

            final Vec3 fBreech = breech;
            final Vec3 fEvac = evacPos;
            final Vec3 fMuzzle = muzzlePos;
            final Vec3 fDir = dir;
            final Vec3 fBRight = bRight;
            final Vec3 fBUp = bUp;

            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_DEEPSLATE_TILES), (pose, vc) -> {
                // Main gun barrel
                emitTaperedPrism(pose, vc, camPos, fBreech, fMuzzle, fBRight, fBUp, 0.068, 0.052, 95, 118, 95, 255, 0, 1, 0, 1);
                // Bore evacuator (central fume extractor cylinder)
                emitOrientedBox(pose, vc, camPos, fEvac, fBRight, fBUp, fDir, 0.082, 0.082, 0.14, 110, 134, 108, 255, 0, 1, 0, 1);
            });
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_IRON_BLOCK), (pose, vc) -> {
                // Slotted muzzle brake tip
                emitOrientedBox(pose, vc, camPos, fMuzzle.add(fDir.scale(0.06)), fBRight, fBUp, fDir, 0.085, 0.072, 0.095, 165, 175, 170, 255, 0, 1, 0, 1);
            });
            return;
        }

        // 3RD-PERSON / MULTIPLAYER: Full Multi-Segment Armored Main Battle Tank!
        Vec3 base = playerPos;
        // Dark armor & treads pass
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_DEEPSLATE_TILES), (pose, vc) -> {
            // Left & Right Armored Caterpillar Treads
            for (int side = -1; side <= 1; side += 2) {
                Vec3 trackCenter = base.add(bodyRight.scale(side * 0.64 * s)).add(0, 0.24 * s, 0);
                // Main track belt box
                emitOrientedBox(pose, vc, camPos, trackCenter, bodyRight, WORLD_UP, bodyFwd,
                        0.19 * s, 0.22 * s, 0.96 * s, 68, 74, 72, 255, 0, 1, 0, 1);
                // Sloped front & rear sprocket bumpers
                emitOrientedBox(pose, vc, camPos, trackCenter.add(bodyFwd.scale(0.98 * s)).add(0, 0.06 * s, 0),
                        bodyRight, WORLD_UP, bodyFwd, 0.18 * s, 0.16 * s, 0.14 * s, 58, 64, 62, 255, 0, 1, 0, 1);
                emitOrientedBox(pose, vc, camPos, trackCenter.add(bodyFwd.scale(-0.98 * s)).add(0, 0.06 * s, 0),
                        bodyRight, WORLD_UP, bodyFwd, 0.18 * s, 0.16 * s, 0.14 * s, 58, 64, 62, 255, 0, 1, 0, 1);
                // Olive-drab armored side fender skirt over upper half of tracks
                emitOrientedBox(pose, vc, camPos, trackCenter.add(bodyRight.scale(side * 0.05 * s)).add(0, 0.14 * s, 0),
                        bodyRight, WORLD_UP, bodyFwd, 0.16 * s, 0.11 * s, 1.02 * s, 96, 122, 84, 255, 0, 1, 0, 1);
            }

            // Main Armored Chassis Hull
            emitOrientedBox(pose, vc, camPos, base.add(0, 0.44 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                    0.56 * s, 0.24 * s, 0.92 * s, 104, 130, 90, 255, 0, 1, 0, 1);
            // Sloped Front Glacis Armor Plate
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(0.96 * s)).add(0, 0.36 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                    0.50 * s, 0.16 * s, 0.22 * s, 92, 116, 80, 255, 0, 1, 0, 1);
            // Rear Engine Deck Louver Box
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(-0.78 * s)).add(0, 0.62 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                    0.46 * s, 0.09 * s, 0.28 * s, 78, 96, 72, 255, 0, 1, 0, 1);

            // Rotating Turret Assembly (tracks player's aim yaw!)
            Vec3 turretCenter = base.add(0, 0.88 * s, 0);
            emitOrientedBox(pose, vc, camPos, turretCenter, viewRight, WORLD_UP, viewFwd,
                    0.48 * s, 0.23 * s, 0.54 * s, 114, 142, 98, 255, 0, 1, 0, 1);
            // Turret Rear Bustle Storage Rack
            emitOrientedBox(pose, vc, camPos, turretCenter.add(viewFwd.scale(-0.56 * s)).add(0, 0.04 * s, 0),
                    viewRight, WORLD_UP, viewFwd, 0.38 * s, 0.16 * s, 0.18 * s, 88, 112, 78, 255, 0, 1, 0, 1);
            // Heavy Gun Mantlet Collar
            Vec3 mantlet = turretCenter.add(viewFwd.scale(0.56 * s)).add(0, 0.02 * s, 0);
            emitOrientedBox(pose, vc, camPos, mantlet, viewRight, WORLD_UP, viewFwd,
                    0.26 * s, 0.16 * s, 0.14 * s, 84, 104, 76, 255, 0, 1, 0, 1);

            // 4-Stage Main Cannon Barrel pitching along look direction!
            Vec3 barrelDir = new Vec3(look.x, Mth.clamp(look.y, -0.25, 0.55), look.z).normalize();
            Vec3 cRight = barrelDir.cross(WORLD_UP);
            cRight = cRight.lengthSqr() > 1e-5 ? cRight.normalize() : viewRight;
            Vec3 cUp = cRight.cross(barrelDir).normalize();
            Vec3 barrelEnd = mantlet.add(barrelDir.scale(1.85 * s));
            Vec3 evacCenter = mantlet.add(barrelDir.scale(0.88 * s));

            emitTaperedPrism(pose, vc, camPos, mantlet, barrelEnd, cRight, cUp, 0.115 * s, 0.085 * s, 96, 120, 86, 255, 0, 1, 0, 1);
            // Bore Evacuator Bulge
            emitOrientedBox(pose, vc, camPos, evacCenter, cRight, cUp, barrelDir,
                    0.135 * s, 0.135 * s, 0.22 * s, 116, 142, 102, 255, 0, 1, 0, 1);
        });

        // Metallic Iron Road Wheels, Exhaust Pipes & Muzzle Brake pass
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_IRON_BLOCK), (pose, vc) -> {
            // 4 Road Wheel Hubs on each track
            for (int side = -1; side <= 1; side += 2) {
                for (int w = 0; w < 4; w++) {
                    double zOff = (-0.66 + w * 0.44) * s;
                    Vec3 wheelPos = base.add(bodyRight.scale(side * 0.80 * s)).add(bodyFwd.scale(zOff)).add(0, 0.17 * s, 0);
                    emitOrientedBox(pose, vc, camPos, wheelPos, bodyRight, WORLD_UP, bodyFwd,
                            0.05 * s, 0.13 * s, 0.13 * s, 160, 168, 165, 255, 0, 1, 0, 1);
                }
            }
            // Twin Rear Exhaust Pipes
            for (int side = -1; side <= 1; side += 2) {
                Vec3 exPos = base.add(bodyRight.scale(side * 0.30 * s)).add(bodyFwd.scale(-1.02 * s)).add(0, 0.48 * s, 0);
                emitOrientedBox(pose, vc, camPos, exPos, bodyRight, WORLD_UP, bodyFwd,
                        0.06 * s, 0.06 * s, 0.14 * s, 130, 135, 135, 255, 0, 1, 0, 1);
            }
            // Slotted Muzzle Brake at tip of cannon barrel
            Vec3 mantlet = base.add(0, 0.90 * s, 0).add(viewFwd.scale(0.56 * s));
            Vec3 barrelDir = new Vec3(look.x, Mth.clamp(look.y, -0.25, 0.55), look.z).normalize();
            Vec3 cRight = barrelDir.cross(WORLD_UP);
            cRight = cRight.lengthSqr() > 1e-5 ? cRight.normalize() : viewRight;
            Vec3 cUp = cRight.cross(barrelDir).normalize();
            Vec3 brakePos = mantlet.add(barrelDir.scale(1.92 * s));
            emitOrientedBox(pose, vc, camPos, brakePos, cRight, cUp, barrelDir,
                    0.14 * s, 0.115 * s, 0.14 * s, 175, 185, 180, 255, 0, 1, 0, 1);
        });
    }

    // =================================================================================================================
    // 2. SCULPTED 5-SEGMENT FINGER GUN (Forearm, Palm, Pointed Index Barrel, Cocked Upright Thumb Hammer, Curled Grip!)
    // =================================================================================================================
    private static void renderFingerGun(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos, boolean firstPerson,
            Vec3 rightShoulder, Vec3 look, Vec3 camRight, Vec3 camUp, float fp, float scale
    ) {
        double s = fp * scale;
        Vec3 aimPoint = camPos.add(look.scale(16.0));
        // Clean bottom-right FPS pistol offset in 1st-person (zero crosshair obstruction!)
        Vec3 wrist = firstPerson
                ? camPos.add(camRight.scale(0.36)).add(camUp.scale(-0.28)).add(look.scale(0.58))
                : rightShoulder.add(look.scale(0.58 * s));
        Vec3 dir = firstPerson ? aimPoint.subtract(wrist).normalize() : look;
        Vec3 rVec = dir.cross(WORLD_UP);
        rVec = rVec.lengthSqr() > 1e-5 ? rVec.normalize() : camRight;
        Vec3 uVec = rVec.cross(dir).normalize();

        double hs = firstPerson ? 0.85 * fp : 1.05 * s;
        float u0 = 44f / 64f, u1 = 48f / 64f, v0 = 20f / 64f, v1 = 32f / 64f;
        float handV0 = 28f / 64f, handV1 = 32f / 64f;

        // 1. Sleek Forearm connecting wrist cleanly all the way back off-screen / into shoulder (NEVER cuts off!)
        double armHalfLen = firstPerson ? 0.56 * hs : 0.34 * hs;
        emitOrientedBox(pose, vc, camPos, wrist.subtract(dir.scale(armHalfLen)), rVec, uVec, dir,
                0.062 * hs, 0.062 * hs, armHalfLen, 255, 255, 255, 255, u0, u1, v0, v1);
        // 2. Sculpted Palm Block
        Vec3 palm = wrist.add(dir.scale(0.08 * hs));
        emitOrientedBox(pose, vc, camPos, palm, rVec, uVec, dir,
                0.052 * hs, 0.072 * hs, 0.095 * hs, 255, 255, 255, 255, u0, u1, handV0, handV1);
        // 3. Long Extended Index Finger Barrel (pointing straight at target!)
        Vec3 fingerStart = palm.add(uVec.scale(0.042 * hs)).add(dir.scale(0.08 * hs));
        Vec3 fingerTip = fingerStart.add(dir.scale(0.36 * hs));
        emitTaperedPrism(pose, vc, camPos, fingerStart, fingerTip, rVec, uVec,
                0.032 * hs, 0.024 * hs, 255, 255, 255, 255, u0, u1, handV0, handV1);
        // 4. Cocked Upright Thumb Hammer!
        Vec3 thumbCenter = palm.add(uVec.scale(0.115 * hs)).subtract(dir.scale(0.015 * hs));
        emitOrientedBox(pose, vc, camPos, thumbCenter, rVec, uVec, dir,
                0.026 * hs, 0.075 * hs, 0.028 * hs, 255, 255, 255, 255, u0, u1, handV0, handV1);
        // 5. 3 Curled Grip Fingers tucked cleanly underneath the palm (pistol grip!)
        for (int f = 0; f < 3; f++) {
            Vec3 curlPos = palm.add(uVec.scale((-0.035 - f * 0.032) * hs)).add(dir.scale((0.035 - f * 0.025) * hs));
            emitOrientedBox(pose, vc, camPos, curlPos, rVec, uVec, dir,
                    0.046 * hs, 0.022 * hs, 0.048 * hs, 235, 235, 235, 255, u0, u1, handV0, handV1);
        }
    }

    // =================================================================================================================
    // 3. AUTHENTIC MINECRAFT OAK BOAT (Exact Vanilla Hull Proportions + Interior Bench + Twin Animated Rowing Oars!)
    // =================================================================================================================
    private static void renderMinecraftBoat(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, boolean firstPerson,
            Vec3 bodyFwd, Vec3 bodyRight, float fp, float scale, float rotor
    ) {
        double s = fp * scale;
        // Authentic Minecraft Oak Boat sits cleanly on the waterline well below eye level!
        double yBase = playerPos.y + (firstPerson ? -0.10 : 0.02);
        Vec3 base = new Vec3(playerPos.x, yBase, playerPos.z);

        // Vanilla Boat Proportions (16px = 1.0 block):
        // Length = 28px (1.75b -> halfL = 0.875b), Width = 18px (1.125b -> halfW = 0.5625b), Wall Height = 6px (0.375b)
        double halfL = 0.88 * s;
        double halfW = 0.56 * s;
        double floorThick = 0.14 * s;
        double wallH = 0.38 * s;
        double wallThick = 0.11 * s;

        // Pass A: Classic Minecraft Oak Planks Hull (bottom, left/right gunwales, front bow, rear stern)
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_OAK_PLANKS), (pose, vc) -> {
            // Flat Bottom Floor Plank (28 x 16 x 3 px)
            emitOrientedBox(pose, vc, camPos, base.add(0, floorThick * 0.5, 0),
                    bodyRight, WORLD_UP, bodyFwd, halfW - 0.04 * s, floorThick * 0.5, halfL - 0.04 * s,
                    255, 255, 255, 255, 0, 1, 0, 1);

            // Left & Right Side Gunwale Walls (28 x 6 x 2 px)
            for (int side = -1; side <= 1; side += 2) {
                Vec3 wallCenter = base.add(bodyRight.scale(side * (halfW - wallThick * 0.5))).add(0, floorThick + wallH * 0.5, 0);
                emitOrientedBox(pose, vc, camPos, wallCenter, bodyRight, WORLD_UP, bodyFwd,
                        wallThick * 0.5, wallH * 0.5, halfL, 248, 248, 248, 255, 0, 1, 0, 1);
            }

            // Front Bow Wall & Rear Stern Wall (18 x 6 x 2 px)
            Vec3 frontWall = base.add(bodyFwd.scale(halfL - wallThick * 0.5)).add(0, floorThick + wallH * 0.5, 0);
            emitOrientedBox(pose, vc, camPos, frontWall, bodyRight, WORLD_UP, bodyFwd,
                    halfW, wallH * 0.5, wallThick * 0.5, 252, 252, 252, 255, 0, 1, 0, 1);

            Vec3 backWall = base.add(bodyFwd.scale(-(halfL - wallThick * 0.5))).add(0, floorThick + wallH * 0.5, 0);
            emitOrientedBox(pose, vc, camPos, backWall, bodyRight, WORLD_UP, bodyFwd,
                    halfW, wallH * 0.5, wallThick * 0.5, 240, 240, 240, 255, 0, 1, 0, 1);

            // Slight Raised Bow Prow Cap at very front
            Vec3 bowCap = base.add(bodyFwd.scale(halfL + 0.06 * s)).add(0, floorThick + wallH * 0.62, 0);
            emitOrientedBox(pose, vc, camPos, bowCap, bodyRight, WORLD_UP, bodyFwd,
                    halfW * 0.72, wallH * 0.28, 0.07 * s, 255, 255, 255, 255, 0, 1, 0, 1);
        });

        // Pass B: Spruce Interior Cross-Bench Seat & Wooden Oar Shafts
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_SPRUCE_PLANKS), (pose, vc) -> {
            // Interior Wooden Cross-Bench Seat
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(-0.08 * s)).add(0, floorThick + 0.16 * s, 0),
                    bodyRight, WORLD_UP, bodyFwd, halfW - wallThick, 0.045 * s, 0.16 * s,
                    245, 245, 245, 255, 0, 1, 0, 1);
            // Front footrest crossbar
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(0.52 * s)).add(0, floorThick + 0.08 * s, 0),
                    bodyRight, WORLD_UP, bodyFwd, halfW - wallThick, 0.04 * s, 0.10 * s,
                    235, 235, 235, 255, 0, 1, 0, 1);

            // Twin Articulated Rowing Oar Shafts (elliptical dip -> sweep -> lift -> return!)
            double sweep = Math.sin(rotor) * 0.52;
            double dip = Math.cos(rotor) * 0.24;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 oarlock = base.add(bodyRight.scale(side * halfW)).add(bodyFwd.scale(0.10 * s)).add(0, floorThick + wallH + 0.04 * s, 0);
                Vec3 oarDir = bodyRight.scale(side * 0.85)
                        .add(bodyFwd.scale(-0.22 + sweep * 0.62))
                        .add(0, -0.36 + dip * 0.35, 0)
                        .normalize();
                Vec3 handleEnd = oarlock.subtract(oarDir.scale(0.42 * s));
                Vec3 bladeNeck = oarlock.add(oarDir.scale(0.88 * s));

                Vec3 oSideA = oarDir.cross(WORLD_UP);
                oSideA = oSideA.lengthSqr() > 1e-5 ? oSideA.normalize() : bodyFwd;
                Vec3 oSideB = oSideA.cross(oarDir).normalize();
                emitTaperedPrism(pose, vc, camPos, handleEnd, bladeNeck, oSideA, oSideB,
                        0.036 * s, 0.032 * s, 240, 240, 240, 255, 0, 1, 0, 1);
            }
        });

        // Pass C: Dark Oak Top Gunwale Trim, Oarlocks & Wide Flat Paddle Blades
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_DARK_OAK_PLANKS), (pose, vc) -> {
            // Gunwale top rim rails (gives the crisp Minecraft Boat dark wooden border!)
            for (int side = -1; side <= 1; side += 2) {
                Vec3 rail = base.add(bodyRight.scale(side * (halfW - wallThick * 0.5))).add(0, floorThick + wallH + 0.025 * s, 0);
                emitOrientedBox(pose, vc, camPos, rail, bodyRight, WORLD_UP, bodyFwd,
                        wallThick * 0.62, 0.03 * s, halfL + 0.02 * s, 240, 240, 240, 255, 0, 1, 0, 1);
                // Oarlock Pin
                Vec3 oarlock = base.add(bodyRight.scale(side * halfW)).add(bodyFwd.scale(0.10 * s)).add(0, floorThick + wallH + 0.05 * s, 0);
                emitOrientedBox(pose, vc, camPos, oarlock, bodyRight, WORLD_UP, bodyFwd,
                        0.05 * s, 0.055 * s, 0.055 * s, 220, 220, 220, 255, 0, 1, 0, 1);

                // Wide Flat Paddle Blade at the water end of each oar!
                double sweep = Math.sin(rotor) * 0.52;
                double dip = Math.cos(rotor) * 0.24;
                Vec3 oarDir = bodyRight.scale(side * 0.85)
                        .add(bodyFwd.scale(-0.22 + sweep * 0.62))
                        .add(0, -0.36 + dip * 0.35, 0)
                        .normalize();
                Vec3 bladeCenter = oarlock.add(oarDir.scale(1.06 * s));
                Vec3 bladeFlat = oarDir.cross(WORLD_UP);
                bladeFlat = bladeFlat.lengthSqr() > 1e-5 ? bladeFlat.normalize() : bodyFwd;
                Vec3 bladeThickAxis = bladeFlat.cross(oarDir).normalize();
                emitOrientedBox(pose, vc, camPos, bladeCenter, bladeThickAxis, bladeFlat, oarDir,
                        0.024 * s, 0.115 * s, 0.24 * s, 230, 230, 230, 255, 0, 1, 0, 1);
            }
            // Front & back top rim trim
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(halfL - wallThick * 0.5)).add(0, floorThick + wallH + 0.025 * s, 0),
                    bodyRight, WORLD_UP, bodyFwd, halfW + 0.01 * s, 0.03 * s, wallThick * 0.62, 240, 240, 240, 255, 0, 1, 0, 1);
            emitOrientedBox(pose, vc, camPos, base.add(bodyFwd.scale(-(halfL - wallThick * 0.5))).add(0, floorThick + wallH + 0.025 * s, 0),
                    bodyRight, WORLD_UP, bodyFwd, halfW + 0.01 * s, 0.03 * s, wallThick * 0.62, 230, 230, 230, 255, 0, 1, 0, 1);
        });
    }

    // =================================================================================================================
    // 4. FACETED MULTI-BAND ROLLING BALL (3 Interlocking Spinning Hoops + Equator Stripe)
    // =================================================================================================================
    private static void renderRollingBallShell(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos, Vec3 playerPos,
            Vec3 bodyFwd, Vec3 bodyRight, float fp, float scale, float rotor
    ) {
        double s = fp * scale;
        double rad = 0.62 * s;
        Vec3 center = playerPos.add(0, rad + 0.04, 0);
        int segs = 12;
        float u0 = 20f / 64f, u1 = 28f / 64f, v0 = 20f / 64f, v1 = 32f / 64f;

        // Ring 1: Forward rolling tire ring (spins around bodyRight!)
        double spin = rotor * 1.45;
        for (int i = 0; i < segs; i++) {
            double a0 = spin + (i * 2.0 * Math.PI) / segs;
            double a1 = spin + ((i + 1) * 2.0 * Math.PI) / segs;
            Vec3 p0 = center.add(bodyFwd.scale(Math.cos(a0) * rad)).add(0, Math.sin(a0) * rad, 0);
            Vec3 p1 = center.add(bodyFwd.scale(Math.cos(a1) * rad)).add(0, Math.sin(a1) * rad, 0);
            Vec3 segFwd = p1.subtract(p0).normalize();
            Vec3 segOut = p0.add(p1).scale(0.5).subtract(center).normalize();
            emitOrientedBox(pose, vc, camPos, p0.add(p1).scale(0.5), bodyRight, segOut, segFwd,
                    0.34 * s, 0.095 * s, p1.distanceTo(p0) * 0.56, 255, 255, 255, 255, u0, u1, v0, v1);
        }
        // Ring 2: Cross structural meridian ribs (left & right hemispheres)
        for (int side = -1; side <= 1; side += 2) {
            double rSub = rad * 0.80;
            Vec3 subCenter = center.add(bodyRight.scale(side * 0.34 * s));
            for (int i = 0; i < 8; i++) {
                double a0 = spin + (i * 2.0 * Math.PI) / 8.0;
                double a1 = spin + ((i + 1) * 2.0 * Math.PI) / 8.0;
                Vec3 p0 = subCenter.add(bodyFwd.scale(Math.cos(a0) * rSub)).add(0, Math.sin(a0) * rSub, 0);
                Vec3 p1 = subCenter.add(bodyFwd.scale(Math.cos(a1) * rSub)).add(0, Math.sin(a1) * rSub, 0);
                Vec3 segFwd = p1.subtract(p0).normalize();
                Vec3 segOut = p0.add(p1).scale(0.5).subtract(subCenter).normalize();
                emitOrientedBox(pose, vc, camPos, p0.add(p1).scale(0.5), bodyRight, segOut, segFwd,
                        0.16 * s, 0.08 * s, p1.distanceTo(p0) * 0.58, 232, 232, 232, 255, u0, u1, v0, v1);
            }
        }
    }

    private static void renderRollingBallStripe(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, Vec3 bodyFwd, Vec3 bodyRight,
            float fp, float scale, float rotor
    ) {
        double s = fp * scale;
        double rad = 0.65 * s;
        Vec3 center = playerPos.add(0, rad + 0.02, 0);
        double spin = rotor * 1.45;
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_YELLOW_CONCRETE), (pose, vc) -> {
            for (int i = 0; i < 12; i++) {
                double a0 = spin + (i * 2.0 * Math.PI) / 12.0;
                double a1 = spin + ((i + 1) * 2.0 * Math.PI) / 12.0;
                Vec3 p0 = center.add(bodyFwd.scale(Math.cos(a0) * rad)).add(0, Math.sin(a0) * rad, 0);
                Vec3 p1 = center.add(bodyFwd.scale(Math.cos(a1) * rad)).add(0, Math.sin(a1) * rad, 0);
                Vec3 segFwd = p1.subtract(p0).normalize();
                Vec3 segOut = p0.add(p1).scale(0.5).subtract(center).normalize();
                emitOrientedBox(pose, vc, camPos, p0.add(p1).scale(0.5), bodyRight, segOut, segFwd,
                        0.085 * s, 0.045 * s, p1.distanceTo(p0) * 0.54, 56, 210, 255, 255, 0, 1, 0, 1);
            }
        });
    }

    // =================================================================================================================
    // 5. REALISTIC MULTI-SEGMENT ARTICULATED FEATHERED WINGS (3 Skeletal Joints + 6 Secondary + 7 Primary Feathers/Side!)
    // =================================================================================================================
    private static void renderFeatheredWings(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, boolean firstPerson,
            Vec3 bodyFwd, Vec3 bodyRight, float fp, float scale, float spread, float rotor
    ) {
        double s = fp * scale;
        // Anchor cleanly on upper shoulder blades behind torso (and further back in 1st-person so center view is 100% clear!)
        double backPull = firstPerson ? 0.52 * s : 0.16 * s;
        double shoulderY = playerPos.y + (firstPerson ? 1.24 * scale : 1.32 * scale);
        Vec3 backAnchor = new Vec3(playerPos.x, shoulderY, playerPos.z).subtract(bodyFwd.scale(backPull));

        // Smooth grounded-folded (spread ~ 0.18) -> airborne full wingspan (spread = 1.0)!
        double open = Mth.clamp(spread, 0.15, 1.0);
        // 3-Joint Phase-Lagged Biomechanical Flap Wave (Humerus leads -> Elbow bends -> Wrist/Primaries whip!)
        double flapAmp = Mth.lerp(open, 0.08, 0.52);
        double beat1 = Math.sin(rotor) * flapAmp;
        double beat2 = Math.sin(rotor - 0.42) * flapAmp * 1.18;
        double beat3 = Math.sin(rotor - 0.88) * flapAmp * 1.35;

        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_WHITE_WOOL), (pose, vc) -> {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 root = backAnchor.add(bodyRight.scale(side * 0.14 * s));

                // --- SEGMENT 1: Humerus (Shoulder -> Elbow) ---
                double out1 = Mth.lerp(open, 0.34, 0.72) * s;
                double back1 = Mth.lerp(open, 0.44, 0.24) * s;
                double up1 = (Mth.lerp(open, 0.28, 0.32) + beat1 * 0.52) * s;
                Vec3 elbow = root.add(bodyRight.scale(side * out1))
                        .subtract(bodyFwd.scale(back1))
                        .add(0, up1, 0);

                // --- SEGMENT 2: Ulna / Radius (Elbow -> Wrist) ---
                double out2 = Mth.lerp(open, 0.36, 0.94) * s;
                double back2 = Mth.lerp(open, 0.48, 0.04) * s;
                double up2 = (Mth.lerp(open, -0.18, 0.22) + beat2 * 0.68) * s;
                Vec3 wrist = elbow.add(bodyRight.scale(side * out2))
                        .subtract(bodyFwd.scale(back2))
                        .add(0, up2, 0);

                // --- SEGMENT 3: Manus / Hand (Wrist -> Wingtip) ---
                double out3 = Mth.lerp(open, 0.26, 0.86) * s;
                double back3 = Mth.lerp(open, 0.42, 0.34) * s;
                double up3 = (Mth.lerp(open, -0.32, 0.02) + beat3 * 0.82) * s;
                Vec3 tip = wrist.add(bodyRight.scale(side * out3))
                        .subtract(bodyFwd.scale(back3))
                        .add(0, up3, 0);

                // 1) Leading-edge Muscular Wing Bones & Warm Ivory Coverts (3 solid tapered segments!)
                emitWingBone(pose, vc, camPos, root, elbow, 0.105 * s, 0.088 * s, 252, 245, 228);
                emitWingBone(pose, vc, camPos, elbow, wrist, 0.088 * s, 0.066 * s, 255, 250, 240);
                emitWingBone(pose, vc, camPos, wrist, tip, 0.064 * s, 0.032 * s, 248, 248, 252);

                // 2) Upper Covert Shingle Plumes (overlapping shoulder/mid-wing plumage!)
                for (int c = 0; c < 4; c++) {
                    double t = (c + 0.5) / 4.0;
                    Vec3 cBase = root.lerp(elbow, t).add(0, -0.04 * s, 0);
                    Vec3 cDir = bodyFwd.scale(-0.78).add(0, -0.45 + beat1 * 0.2, 0).add(bodyRight.scale(side * 0.25)).normalize();
                    emitFeatherBlade(pose, vc, camPos, cBase, cDir, bodyRight.scale(side), 0.13 * s, 0.44 * s, 248, 240, 220);
                }

                // 3) 6 Layered Scalloped Secondary Flight Feathers (trailing off Inner & Mid Wing!)
                for (int f = 0; f < 6; f++) {
                    double t = (f + 0.4) / 6.0;
                    Vec3 anchor = (t < 0.45)
                            ? root.lerp(elbow, t / 0.45)
                            : elbow.lerp(wrist, (t - 0.45) / 0.55);
                    double featherLen = (0.68 + Math.sin(t * Math.PI) * 0.34) * s * Mth.lerp(open, 0.78, 1.08);
                    double droop = Mth.lerp(open, -0.68, -0.22) + beat2 * 0.28;
                    Vec3 fDir = bodyFwd.scale(-0.82)
                            .add(bodyRight.scale(side * (0.28 + t * 0.18)))
                            .add(0, droop, 0)
                            .normalize();
                    int shade = 248 - (f % 2) * 14; // Alternating pearl/cream contrast so every feather pops!
                    emitFeatherBlade(pose, vc, camPos, anchor, fDir, bodyRight.scale(side), 0.115 * s, featherLen, shade, shade - 4, shade - 10);
                }

                // 4) 7 Long Splayed Primary Flight Feathers (fanned radially from Wrist -> Wingtip like an Eagle!)
                for (int p = 0; p < 7; p++) {
                    double t = p / 6.0; // 0 = innermost primary at wrist, 1 = longest leading pinion at tip!
                    Vec3 anchor = wrist.lerp(tip, t * 0.92);
                    // Splay fan angle sweeps smoothly from trailing-back to outward-wingtip!
                    double outWeight = Mth.lerp(t, 0.38, 0.96) * Mth.lerp(open, 0.45, 1.0);
                    double backWeight = Mth.lerp(t, 0.88, 0.24);
                    double liftWeight = Mth.lerp(open, -0.58, -0.06 + t * 0.18) + beat3 * (0.25 + t * 0.35);
                    Vec3 fDir = bodyRight.scale(side * outWeight)
                            .subtract(bodyFwd.scale(backWeight))
                            .add(0, liftWeight, 0)
                            .normalize();
                    // Stepped eagle pinion silhouette (longest near outer 2/3, tapered gracefully!)
                    double featherLen = (0.86 + Math.sin((0.25 + t * 0.75) * Math.PI) * 0.42) * s * Mth.lerp(open, 0.72, 1.12);
                    int rCol = (int) Mth.lerp(t, 250, 215);
                    int gCol = (int) Mth.lerp(t, 248, 222);
                    int bCol = (int) Mth.lerp(t, 244, 236); // Cool silver-white outer primary tips!
                    emitFeatherBlade(pose, vc, camPos, anchor, fDir, WORLD_UP, 0.105 * s, featherLen, rCol, gCol, bCol);
                }
            }
        });
    }

    private static void emitWingBone(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos,
            Vec3 a, Vec3 b, double rA, double rB, int cr, int cg, int cb
    ) {
        Vec3 diff = b.subtract(a);
        if (diff.lengthSqr() < 1e-5) return;
        Vec3 dir = diff.normalize();
        Vec3 sideA = dir.cross(WORLD_UP);
        sideA = sideA.lengthSqr() > 1e-5 ? sideA.normalize() : new Vec3(1, 0, 0);
        Vec3 sideB = sideA.cross(dir).normalize();
        emitTaperedPrism(pose, vc, camPos, a, b, sideA, sideB, rA, rB, cr, cg, cb, 255, 0, 1, 0, 1);
    }

    private static void emitFeatherBlade(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos,
            Vec3 base, Vec3 dir, Vec3 spanHint, double halfWidth, double length,
            int cr, int cg, int cb
    ) {
        Vec3 normal = dir.cross(spanHint);
        if (normal.lengthSqr() < 1e-5) {
            normal = dir.cross(new Vec3(1, 0, 0));
        }
        normal = normal.normalize();
        Vec3 across = normal.cross(dir).normalize();

        // Two-part cambered feather: wider base shaft + sleek tapered tip!
        Vec3 mid = base.add(dir.scale(length * 0.58));
        Vec3 tipCenter = base.add(dir.scale(length * 0.84)).add(normal.scale(-0.025 * length));

        emitOrientedBox(pose, vc, camPos, base.add(dir.scale(length * 0.30)), across, normal, dir,
                halfWidth, 0.018, length * 0.32, cr, cg, cb, 255, 0, 1, 0, 1);
        emitOrientedBox(pose, vc, camPos, tipCenter, across, normal, dir,
                halfWidth * 0.62, 0.014, length * 0.24, Math.max(170, cr - 18), Math.max(175, cg - 16), Math.max(185, cb - 10), 255, 0, 1, 0, 1);
    }

    // =================================================================================================================
    // 6. REALISTIC MULTI-SEGMENT HELICOPTER (Mast + Swashplate + 4 Yellow-Tipped Blades + Tail Boom + Tail Rotor + Skids!)
    // =================================================================================================================
    private static void renderHelicopterForm(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, boolean firstPerson,
            Vec3 bodyFwd, Vec3 bodyRight, float fp, float scale, float rotor
    ) {
        double s = fp * scale;
        // Rotor hub cleanly ABOVE head (and well above eye level in 1st-person so forward view is 100% unobstructed!)
        double hubY = firstPerson ? (camPos.y + 0.78) : (playerPos.y + 2.12 * scale);
        Vec3 hubPos = firstPerson
                ? new Vec3(camPos.x, hubY, camPos.z).subtract(bodyFwd.scale(0.10))
                : new Vec3(playerPos.x, hubY, playerPos.z);

        double mainSpin = rotor * 2.2;
        double tailSpin = rotor * 4.5;

        // Tail boom anchor behind player's back
        Vec3 packCenter = new Vec3(playerPos.x, playerPos.y + 1.15 * scale, playerPos.z).subtract(bodyFwd.scale(0.32 * s));
        Vec3 tailEnd = packCenter.subtract(bodyFwd.scale(2.05 * s)).add(0, 0.24 * s, 0);
        Vec3 tailRotorHub = tailEnd.add(0, 0.42 * s, 0).add(bodyRight.scale(0.14 * s));

        // Pass A: Gunmetal Rotor Blades, Turbine Pack, Tail Boom & Vertical Fin
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_DEEPSLATE_TILES), (pose, vc) -> {
            // 4 Long Tapered Main Rotor Blades (90° cross, 4.4 blocks diameter!)
            for (int b = 0; b < 4; b++) {
                double ang = mainSpin + (b * Math.PI * 0.5);
                Vec3 bDir = bodyFwd.scale(Math.cos(ang)).add(bodyRight.scale(Math.sin(ang))).normalize();
                Vec3 bSide = bDir.cross(WORLD_UP).normalize();
                // Blade main airfoil span
                emitOrientedBox(pose, vc, camPos, hubPos.add(bDir.scale(1.02 * s)), bSide, WORLD_UP, bDir,
                        0.095 * s, 0.022 * s, 0.92 * s, 64, 70, 76, 255, 0, 1, 0, 1);
            }

            // Rear Tail Boom, Vertical Fin & Anti-Torque Tail Rotor (rendered cleanly behind camera in 1st-person too!)
            emitTaperedPrism(pose, vc, camPos, packCenter, tailEnd, bodyRight, WORLD_UP,
                    0.16 * s, 0.065 * s, 82, 96, 108, 255, 0, 1, 0, 1);
            // Swept-up Vertical Tail Fin
            emitOrientedBox(pose, vc, camPos, tailEnd.add(0, 0.34 * s, 0).subtract(bodyFwd.scale(0.08 * s)),
                    bodyRight, WORLD_UP, bodyFwd, 0.045 * s, 0.38 * s, 0.22 * s, 74, 88, 100, 255, 0, 1, 0, 1);
            // Twin Horizontal Tail Stabilizers
            emitOrientedBox(pose, vc, camPos, tailEnd.add(bodyFwd.scale(0.35 * s)).add(0, 0.04 * s, 0),
                    bodyRight, WORLD_UP, bodyFwd, 0.52 * s, 0.028 * s, 0.13 * s, 90, 104, 116, 255, 0, 1, 0, 1);

            // 4-Blade Spinning Anti-Torque Tail Rotor!
            for (int tb = 0; tb < 4; tb++) {
                double tang = tailSpin + (tb * Math.PI * 0.5);
                Vec3 tDir = bodyFwd.scale(Math.cos(tang)).add(0, Math.sin(tang), 0).normalize();
                Vec3 tSide = tDir.cross(bodyRight).normalize();
                emitOrientedBox(pose, vc, camPos, tailRotorHub.add(tDir.scale(0.20 * s)), bodyRight, tSide, tDir,
                        0.018 * s, 0.042 * s, 0.20 * s, 58, 64, 70, 255, 0, 1, 0, 1);
            }

            if (!firstPerson) {
                // Dorsal Turbine Engine Housing Pack on player's back
                emitOrientedBox(pose, vc, camPos, packCenter.add(0, 0.16 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                        0.26 * s, 0.32 * s, 0.22 * s, 72, 86, 98, 255, 0, 1, 0, 1);
            }
        });

        // Pass B: Steel Rotor Mast, Swashplate Hub, Blade Root Grips & Twin Tubular Landing Skids
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_IRON_BLOCK), (pose, vc) -> {
            // Swashplate Hub Cap & Vertical Steel Drive Mast
            emitOrientedBox(pose, vc, camPos, hubPos.add(0, 0.04 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                    0.16 * s, 0.07 * s, 0.16 * s, 185, 195, 205, 255, 0, 1, 0, 1);
            if (!firstPerson) {
                emitOrientedBox(pose, vc, camPos, hubPos.add(0, -0.22 * s, 0), bodyRight, WORLD_UP, bodyFwd,
                        0.065 * s, 0.24 * s, 0.065 * s, 165, 175, 185, 255, 0, 1, 0, 1);
            }
            // Tail Rotor Steel Hub
            emitOrientedBox(pose, vc, camPos, tailRotorHub, bodyRight, WORLD_UP, bodyFwd,
                    0.06 * s, 0.055 * s, 0.055 * s, 185, 195, 205, 255, 0, 1, 0, 1);

            // Twin Tubular Landing Skids + 4 Strut Legs (3rd-person / multiplayer!)
            if (!firstPerson) {
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 skidCenter = playerPos.add(bodyRight.scale(side * 0.56 * s)).add(0, 0.05 * s, 0);
                    // Main horizontal skid runner
                    emitOrientedBox(pose, vc, camPos, skidCenter, bodyRight, WORLD_UP, bodyFwd,
                            0.045 * s, 0.042 * s, 0.84 * s, 170, 180, 190, 255, 0, 1, 0, 1);
                    // Upturned front ski tip
                    Vec3 skiFront = skidCenter.add(bodyFwd.scale(0.88 * s)).add(0, 0.08 * s, 0);
                    emitTaperedPrism(pose, vc, camPos, skidCenter.add(bodyFwd.scale(0.76 * s)), skiFront,
                            bodyRight, WORLD_UP, 0.042 * s, 0.036 * s, 185, 195, 205, 255, 0, 1, 0, 1);
                    // Front & Rear diagonal strut tubes up to waist
                    for (int fb = -1; fb <= 1; fb += 2) {
                        Vec3 strutBot = skidCenter.add(bodyFwd.scale(fb * 0.36 * s));
                        Vec3 strutTop = playerPos.add(bodyRight.scale(side * 0.26 * s)).add(bodyFwd.scale(fb * 0.22 * s)).add(0, 0.58 * s, 0);
                        emitWingBone(pose, vc, camPos, strutBot, strutTop, 0.035 * s, 0.035 * s, 160, 170, 180);
                    }
                }
            }
        });

        // Pass C: High-Visibility Yellow Safety Warning Stripes on All 4 Main Rotor Blade Tips + Tail Fin Stripe!
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_YELLOW_CONCRETE), (pose, vc) -> {
            for (int b = 0; b < 4; b++) {
                double ang = mainSpin + (b * Math.PI * 0.5);
                Vec3 bDir = bodyFwd.scale(Math.cos(ang)).add(bodyRight.scale(Math.sin(ang))).normalize();
                Vec3 bSide = bDir.cross(WORLD_UP).normalize();
                emitOrientedBox(pose, vc, camPos, hubPos.add(bDir.scale(2.06 * s)), bSide, WORLD_UP, bDir,
                        0.095 * s, 0.024 * s, 0.16 * s, 255, 224, 48, 255, 0, 1, 0, 1);
            }
            // High-vis yellow stripe on tail fin tip
            emitOrientedBox(pose, vc, camPos, tailEnd.add(0, 0.68 * s, 0).subtract(bodyFwd.scale(0.08 * s)),
                    bodyRight, WORLD_UP, bodyFwd, 0.048 * s, 0.06 * s, 0.19 * s, 255, 224, 48, 255, 0, 1, 0, 1);
        });
    }

    // =================================================================================================================
    // 7. 3D HELICAL METALLIC SPRING COIL (5 Full Spiral Turns Wrapping Legs — Physically Compresses Under Charge!)
    // =================================================================================================================
    private static void renderSpringCoil(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, float fp, float scale, float springCharge
    ) {
        double s = fp * scale;
        double totalHeight = Math.max(0.28, 0.86 * (1.0 - springCharge * 0.58)) * s;
        double coilRadius = (0.34 + springCharge * 0.09) * s;
        int turns = 5;
        int totalSegs = turns * 10;

        // Glows warm steel -> fiery amber as charge builds!
        int cr = (int) Mth.lerp(springCharge, 195, 255);
        int cg = (int) Mth.lerp(springCharge, 205, 175);
        int cb = (int) Mth.lerp(springCharge, 215, 60);

        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_IRON_BLOCK), (pose, vc) -> {
            Vec3 prev = null;
            for (int i = 0; i <= totalSegs; i++) {
                double t = (double) i / totalSegs;
                double ang = t * turns * 2.0 * Math.PI;
                Vec3 pt = playerPos.add(Math.cos(ang) * coilRadius, 0.05 * s + t * totalHeight, Math.sin(ang) * coilRadius);
                if (prev != null) {
                    emitWingBone(pose, vc, camPos, prev, pt, 0.045 * s, 0.045 * s, cr, cg, cb);
                }
                prev = pt;
            }
            // Bottom & Top steel mounting base plates
            emitOrientedBox(pose, vc, camPos, playerPos.add(0, 0.04 * s, 0), new Vec3(1, 0, 0), WORLD_UP, new Vec3(0, 0, 1),
                    coilRadius * 1.05, 0.035 * s, coilRadius * 1.05, 135, 145, 155, 255, 0, 1, 0, 1);
            emitOrientedBox(pose, vc, camPos, playerPos.add(0, 0.06 * s + totalHeight, 0), new Vec3(1, 0, 0), WORLD_UP, new Vec3(0, 0, 1),
                    coilRadius * 1.02, 0.035 * s, coilRadius * 1.02, 150, 160, 170, 255, 0, 1, 0, 1);
        });
    }

    // =================================================================================================================
    // 8. 4-STAGE SPINNING SPIRAL AUGER DRILL TORPEDO (Stepped Metallic Cone + Hazard Collar + Twin Helical Flutes!)
    // =================================================================================================================
    private static void renderDrillTorpedo(
            LevelRenderContext ctx, Vec3 camPos, Vec3 playerPos, boolean firstPerson,
            Vec3 look, Vec3 camRight, Vec3 camUp, float fp, float scale, float rotor
    ) {
        double s = firstPerson ? (0.68 * fp) : (fp * scale);
        Vec3 aimPoint = camPos.add(look.scale(18.0));
        // Non-obstructive lower-right corner in 1st-person; centered nose-cone in 3rd-person!
        Vec3 base = firstPerson
                ? camPos.add(camRight.scale(0.46)).add(camUp.scale(-0.38)).add(look.scale(0.85))
                : playerPos.add(0, 0.84 * scale, 0).add(look.scale(0.55 * scale));
        Vec3 dir = firstPerson ? aimPoint.subtract(base).normalize() : look;
        Vec3 rRaw = dir.cross(WORLD_UP);
        Vec3 rVec = rRaw.lengthSqr() > 1e-5 ? rRaw.normalize() : camRight;
        Vec3 uVec = rVec.cross(dir).normalize();

        double spin = rotor * 2.4;
        double drillLen = 1.65 * s;

        // Pass A: Yellow/Black Hazard Drive Collar at base of drill
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_YELLOW_CONCRETE), (pose, vc) -> {
            emitOrientedBox(pose, vc, camPos, base.add(dir.scale(0.08 * s)), rVec, uVec, dir,
                    0.34 * s, 0.34 * s, 0.11 * s, 250, 205, 38, 255, 0, 1, 0, 1);
        });

        // Pass B: 4-Stage Tapered Steel Auger Cone + Twin Raised Helical Spiral Flutes + Rear Mounting Shaft!
        ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(TEX_IRON_BLOCK), (pose, vc) -> {
            if (firstPerson) {
                // Continuous rear drive shaft extending off bottom-right edge so drill NEVER floats cut-off!
                Vec3 rearStart = base.subtract(dir.scale(1.15));
                emitTaperedPrism(pose, vc, camPos, rearStart, base.add(dir.scale(0.05 * s)), rVec, uVec,
                        0.15 * s, 0.22 * s, 145, 155, 165, 255, 0, 1, 0, 1);
            }
            int stages = 4;
            for (int st = 0; st < stages; st++) {
                double t0 = (double) st / stages;
                double t1 = (double) (st + 1) / stages;
                Vec3 a = base.add(dir.scale(0.16 * s + t0 * drillLen));
                Vec3 b = base.add(dir.scale(0.16 * s + t1 * drillLen));
                double rA = Mth.lerp(t0, 0.30, 0.03) * s;
                double rB = Mth.lerp(t1, 0.30, 0.015) * s;
                double stageSpin = spin + st * 0.45;
                Vec3 sA = rVec.scale(Math.cos(stageSpin)).add(uVec.scale(Math.sin(stageSpin)));
                Vec3 sB = rVec.scale(-Math.sin(stageSpin)).add(uVec.scale(Math.cos(stageSpin)));
                int shade = 210 - st * 14;
                emitTaperedPrism(pose, vc, camPos, a, b, sA, sB, rA, rB, shade, shade + 6, shade + 14, 255, 0, 1, 0, 1);
            }

            // Twin Raised Helical Spiral Cutting Flutes wrapping around the drill cone!
            for (int flute = 0; flute < 2; flute++) {
                Vec3 prev = null;
                int steps = 14;
                for (int i = 0; i <= steps; i++) {
                    double t = (double) i / steps;
                    double ang = spin + flute * Math.PI + t * 3.0 * Math.PI;
                    double rad = Mth.lerp(t, 0.34, 0.04) * s;
                    Vec3 pt = base.add(dir.scale(0.18 * s + t * drillLen))
                            .add(rVec.scale(Math.cos(ang) * rad))
                            .add(uVec.scale(Math.sin(ang) * rad));
                    if (prev != null) {
                        double th = Mth.lerp(t, 0.048, 0.018) * s;
                        emitWingBone(pose, vc, camPos, prev, pt, th, th * 0.9, 235, 242, 250);
                    }
                    prev = pt;
                }
            }
        });
    }

    // =================================================================================================================
    // ELASTIC SKINNED LIMB & CLOSED 6-FACE 3D GEOMETRY PRIMITIVES (Zero Hollow Tubes!)
    // =================================================================================================================

    private static void renderElasticLimb(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos,
            Vec3 start, Vec3 end, double radius, double fistRadius,
            float u0, float u1, float v0, float v1, double sagStrength, double socketEmbed
    ) {
        Vec3 diff = end.subtract(start);
        double totalLen = diff.length();
        if (totalLen < 0.08) return;

        int segments = Math.max(4, Math.min(14, (int) (totalLen * 0.55) + 4));
        Vec3 forward = diff.scale(1.0 / totalLen);
        Vec3 upRef = Math.abs(forward.y) > 0.92 ? new Vec3(1, 0, 0) : WORLD_UP;
        Vec3 sideA = forward.cross(upRef).normalize();
        Vec3 sideB = forward.cross(sideA).normalize();

        // Embed shoulder root snugly inside the torso shoulder socket in 3rd-person so it NEVER detaches!
        Vec3 anchoredStart = socketEmbed > 0.001 ? start.subtract(forward.scale(socketEmbed)) : start;
        double sag = Math.min(1.5, totalLen * 0.042) * sagStrength;
        Vec3 prevPt = anchoredStart;
        double prevR = radius;

        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            double curveSag = Math.sin(t * Math.PI) * sag;
            Vec3 nextPt = anchoredStart.lerp(end, t).add(0.0, -curveSag, 0.0);
            double nextR = radius * (1.0 - 0.22 * Math.sin(t * Math.PI));

            emitTaperedPrism(pose, vc, camPos, prevPt, nextPt, sideA, sideB, prevR, nextR, 255, 255, 255, 255, u0, u1, v0, v1);
            prevPt = nextPt;
            prevR = nextR;
        }

        if (fistRadius > 0.01) {
            Vec3 fistStart = end.subtract(forward.scale(fistRadius * 1.4));
            emitTaperedPrism(pose, vc, camPos, fistStart, end, sideA, sideB, fistRadius, fistRadius,
                    255, 255, 255, 255, u0, u1, v0 + (v1 - v0) * 0.65f, v1);
        }
    }

    /**
     * Emits a completely closed 6-face oriented 3D box with Minecraft-style directional shading
     * (top bright, sides shaded, bottom dark) so multi-segment models look crisp and solid from every angle.
     */
    private static void emitOrientedBox(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos,
            Vec3 center, Vec3 right, Vec3 up, Vec3 forward,
            double halfW, double halfH, double halfL,
            int cr, int cg, int cb, int ca,
            float u0, float u1, float v0, float v1
    ) {
        Vec3 dx = right.scale(halfW);
        Vec3 dy = up.scale(halfH);
        Vec3 dz = forward.scale(halfL);
        Vec3 c = center.subtract(camPos);

        // 8 corners
        Vec3 nnn = c.subtract(dx).subtract(dy).subtract(dz);
        Vec3 pnn = c.add(dx).subtract(dy).subtract(dz);
        Vec3 ppn = c.add(dx).add(dy).subtract(dz);
        Vec3 npn = c.subtract(dx).add(dy).subtract(dz);

        Vec3 nnp = c.subtract(dx).subtract(dy).add(dz);
        Vec3 pnp = c.add(dx).subtract(dy).add(dz);
        Vec3 ppp = c.add(dx).add(dy).add(dz);
        Vec3 npp = c.subtract(dx).add(dy).add(dz);

        // Directional shading multipliers (crisp Blockbench-style face contrast!)
        int topR = cr, topG = cg, topB = cb;
        int botR = (int) (cr * 0.58f), botG = (int) (cg * 0.58f), botB = (int) (cb * 0.58f);
        int fbR = (int) (cr * 0.88f), fbG = (int) (cg * 0.88f), fbB = (int) (cb * 0.88f);
        int lrR = (int) (cr * 0.78f), lrG = (int) (cg * 0.78f), lrB = (int) (cb * 0.78f);

        // +up (Top)
        emitQuad(pose, vc, npn, ppn, ppp, npp, (float) up.x, (float) up.y, (float) up.z, topR, topG, topB, ca, u0, u1, v0, v1);
        // -up (Bottom)
        emitQuad(pose, vc, nnp, pnp, pnn, nnn, (float) -up.x, (float) -up.y, (float) -up.z, botR, botG, botB, ca, u0, u1, v0, v1);
        // +forward (Front)
        emitQuad(pose, vc, nnp, pnp, ppp, npp, (float) forward.x, (float) forward.y, (float) forward.z, fbR, fbG, fbB, ca, u0, u1, v0, v1);
        // -forward (Back)
        emitQuad(pose, vc, pnn, nnn, npn, ppn, (float) -forward.x, (float) -forward.y, (float) -forward.z, fbR, fbG, fbB, ca, u0, u1, v0, v1);
        // +right (Right)
        emitQuad(pose, vc, pnp, pnn, ppn, ppp, (float) right.x, (float) right.y, (float) right.z, lrR, lrG, lrB, ca, u0, u1, v0, v1);
        // -right (Left)
        emitQuad(pose, vc, nnn, nnp, npp, npn, (float) -right.x, (float) -right.y, (float) -right.z, lrR, lrG, lrB, ca, u0, u1, v0, v1);
    }

    /**
     * Emits a completely closed 6-face tapered rectangular prism from {@code a} (radius {@code rA}) to {@code b} (radius {@code rB}).
     * Includes BOTH front and back caps so cameras can NEVER peer into a hollow open tube!
     */
    private static void emitTaperedPrism(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 camPos,
            Vec3 a, Vec3 b, Vec3 sideA, Vec3 sideB,
            double rA, double rB,
            int cr, int cg, int cb, int ca,
            float u0, float u1, float v0, float v1
    ) {
        Vec3 a00 = a.add(sideA.scale(-rA)).add(sideB.scale(-rA)).subtract(camPos);
        Vec3 a10 = a.add(sideA.scale(rA)).add(sideB.scale(-rA)).subtract(camPos);
        Vec3 a11 = a.add(sideA.scale(rA)).add(sideB.scale(rA)).subtract(camPos);
        Vec3 a01 = a.add(sideA.scale(-rA)).add(sideB.scale(rA)).subtract(camPos);

        Vec3 b00 = b.add(sideA.scale(-rB)).add(sideB.scale(-rB)).subtract(camPos);
        Vec3 b10 = b.add(sideA.scale(rB)).add(sideB.scale(-rB)).subtract(camPos);
        Vec3 b11 = b.add(sideA.scale(rB)).add(sideB.scale(rB)).subtract(camPos);
        Vec3 b01 = b.add(sideA.scale(-rB)).add(sideB.scale(rB)).subtract(camPos);

        int r90 = (int) (cr * 0.90f), g90 = (int) (cg * 0.90f), b90 = (int) (cb * 0.90f);
        int r78 = (int) (cr * 0.78f), g78 = (int) (cg * 0.78f), b78 = (int) (cb * 0.78f);
        int r65 = (int) (cr * 0.65f), g65 = (int) (cg * 0.65f), b65 = (int) (cb * 0.65f);

        // 4 longitudinal faces
        emitQuad(pose, vc, a00, a10, b10, b00, (float) -sideB.x, (float) -sideB.y, (float) -sideB.z, r65, g65, b65, ca, u0, u1, v0, v1);
        emitQuad(pose, vc, a10, a11, b11, b10, (float) sideA.x, (float) sideA.y, (float) sideA.z, r78, g78, b78, ca, u0, u1, v0, v1);
        emitQuad(pose, vc, a11, a01, b01, b11, (float) sideB.x, (float) sideB.y, (float) sideB.z, cr, cg, cb, ca, u0, u1, v0, v1);
        emitQuad(pose, vc, a01, a00, b00, b01, (float) -sideA.x, (float) -sideA.y, (float) -sideA.z, r78, g78, b78, ca, u0, u1, v0, v1);
        // Closed Start Cap AND Closed End Cap!
        emitQuad(pose, vc, a00, a01, a11, a10, 0f, 1f, 0f, r90, g90, b90, ca, u0, u1, v0, v1);
        emitQuad(pose, vc, b00, b10, b11, b01, 0f, 1f, 0f, r90, g90, b90, ca, u0, u1, v0, v1);
    }

    private static void emitQuad(
            PoseStack.Pose pose, VertexConsumer vc,
            Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
            float nx, float ny, float nz,
            int r, int g, int b, int a,
            float u0, float u1, float v0, float v1
    ) {
        // Ensure outward counter-clockwise winding regardless of left/right-handed local basis
        Vec3 e1 = p1.subtract(p0);
        Vec3 e2 = p2.subtract(p0);
        Vec3 cross = e1.cross(e2);
        double dot = cross.x * nx + cross.y * ny + cross.z * nz;
        if (dot >= 0.0) {
            putVertex(pose, vc, p0, u0, v0, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p1, u1, v0, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p2, u1, v1, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p3, u0, v1, nx, ny, nz, r, g, b, a);
        } else {
            putVertex(pose, vc, p0, u0, v0, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p3, u0, v1, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p2, u1, v1, nx, ny, nz, r, g, b, a);
            putVertex(pose, vc, p1, u1, v0, nx, ny, nz, r, g, b, a);
        }
    }

    private static void putVertex(
            PoseStack.Pose pose, VertexConsumer vc, Vec3 p,
            float u, float v, float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
