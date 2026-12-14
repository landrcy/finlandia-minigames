package io.github.landrcy.finlandia.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.landrcy.finlandia.client.GunClientState;
import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds realistic FPS first-person animations AND visible skinned two-handed player arms/hands
 * holding every {@link FinlandiaGunItem} (pistols, rifles, sniper, railgun, compound bow)!
 * <ul>
 *   <li>Renders the player's actual skinned trigger hand gripping the handle + support hand cupped beneath
 *       pistol grips or reaching forward onto rifle/railgun handguards!</li>
 *   <li>Support hand dynamically detaches during reload to grab a fresh magazine, seat it, and rack the slide/bolt!</li>
 *   <li>Tailored recoil kickback, sprint low-ready carry, and crouch ADS sight alignment per weapon class.</li>
 * </ul>
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class GunFirstPersonRendererMixin {

    @Shadow
    private void renderPlayerHand(
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            int packedLight,
            HumanoidArm arm,
            PlayerRenderState playerRenderState
    ) {
        throw new AssertionError();
    }

    @Inject(
            method = "submitArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            )
    )
    private void finlandia$applyFirstPersonGunAnimationsAndVisibleHands(
            PlayerRenderState playerRenderState,
            FirstPersonHandsAndItemsRenderState handsState,
            float partialTick,
            float pitch,
            InteractionHand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            int packedLight,
            CallbackInfo ci
    ) {
        AvatarRenderState avatar = playerRenderState.avatarRenderState;
        if (avatar == null) {
            return;
        }

        // 0. Honjo Katana 1st-person Samurai Parry Guard & Iaido Flash-Draw Slash animations!
        if (io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatana(stack)) {
            boolean mainHand = hand == InteractionHand.MAIN_HAND;
            HumanoidArm arm = mainHand ? avatar.mainArm : avatar.mainArm.getOpposite();
            float side = (arm == HumanoidArm.RIGHT) ? 1.0f : -1.0f;
            float parry = GunClientState.getLocalKatanaParryBlend(partialTick);
            if (parry > 0.001f) {
                float p = smoothstep(parry);
                // Crisp horizontal samurai guard blade held cleanly across lower-center blocking attacks!
                poseStack.translate(-side * 0.28f * p, 0.06f * p, -0.04f * p);
                poseStack.rotateDegrees(Axis.ZP, side * 56.0f * p);
                poseStack.rotateDegrees(Axis.YP, side * 32.0f * p);
                poseStack.rotateDegrees(Axis.XP, -18.0f * p);
            }
            float iaido = GunClientState.getLocalKatanaIaidoProgress(partialTick);
            if (iaido > 0.001f && iaido < 0.999f) {
                float sweep = Mth.sin(iaido * (float) Math.PI);
                poseStack.translate(-side * 0.42f * sweep, 0.14f * sweep, -0.18f * sweep);
                poseStack.rotateDegrees(Axis.YP, side * 95.0f * sweep);
                poseStack.rotateDegrees(Axis.XP, -42.0f * sweep);
                poseStack.rotateDegrees(Axis.ZP, side * -38.0f * sweep);
            }
            return;
        }

        if (!(stack.getItem() instanceof FinlandiaGunItem gun)) {
            return;
        }

        int entityId = avatar.id;
        boolean mainHand = hand == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? avatar.mainArm : avatar.mainArm.getOpposite();
        float side = (arm == HumanoidArm.RIGHT) ? 1.0f : -1.0f;
        FinlandiaGunItem.HoldStyle style = gun.getHoldStyle();

        float age = avatar.ageInTicks;
        float recoil = GunClientState.getRecoil(entityId, partialTick);
        float sprint = GunClientState.getSprintBlend(entityId, partialTick);
        float ads = GunClientState.getAdsBlend(entityId, partialTick);
        float drawCharge = GunClientState.getDrawCharge(entityId, partialTick);
        float reloadP = GunClientState.getReloadProgress(entityId, partialTick);
        boolean reloading = GunClientState.isReloading(entityId);

        // When zoomed into Barrett .50 BMG or Railgun clean full-screen scope overlay, hide 1st-person gun & hands!
        if (gun.hasScopeOverlay() && ads >= 0.48f && !reloading) {
            poseStack.scale(0.0f, 0.0f, 0.0f);
            return;
        }

        // 1. Subtle breathing & mathematically exact Right-Click Hold ADS iron-sight alignment!
        //    Each weapon's (adsX, adsY, adsZ) + counter-yaw cancels its hip-fire firstperson_righthand cant
        //    and places the front sight post tip dead-center at camera (0.000, -0.002) with zero clipping.
        float swayMult = Mth.lerp(ads, avatar.isCrouching ? 0.55f : 1.0f, 0.10f);
        float breathY = Mth.sin(age * 0.085f) * 0.0040f * swayMult;
        float breathX = Mth.cos(age * 0.0425f) * 0.0022f * swayMult;
        if (ads > 0.001f && !reloading) {
            float s = smoothstep(ads);
            switch (style) {
                case PISTOL -> {
                    poseStack.translate(-side * 0.4829f * s, 0.0496f * s, 0.0500f * s);
                    poseStack.rotateDegrees(Axis.YP, side * 2.0f * s);
                }
                case HEAVY_PISTOL -> {
                    poseStack.translate(-side * 0.4832f * s, 0.0276f * s, 0.0200f * s);
                    poseStack.rotateDegrees(Axis.YP, side * 2.0f * s);
                }
                case ASSAULT_RIFLE -> {
                    poseStack.translate(-side * 0.4815f * s, -0.0013f * s, -0.1400f * s);
                    poseStack.rotateDegrees(Axis.YP, side * 3.0f * s);
                }
                case SNIPER_RIFLE -> {
                    poseStack.translate(-side * 0.4740f * s, 0.0343f * s, -0.1200f * s);
                    poseStack.rotateDegrees(Axis.YP, side * 3.0f * s);
                }
                case RAILGUN -> {
                    poseStack.translate(-side * 0.4812f * s, 0.0258f * s, -0.1200f * s);
                    poseStack.rotateDegrees(Axis.YP, side * 3.0f * s);
                }
                case COMPOUND_BOW -> {
                    poseStack.translate(-side * 0.14f * s, 0.03f * s, 0.06f * drawCharge);
                    poseStack.rotateDegrees(Axis.ZP, side * -3.5f * s);
                }
            }
        }
        poseStack.translate(breathX, breathY, 0.0f);

        // 1b. Railgun electromagnetic coil charge-up hum vibration & slight braced pullback
        if (gun.isChargeFire() && !reloading) {
            float railC = GunClientState.getLocalRailCharge(partialTick);
            if (railC > 0.01f) {
                float vibeX = Mth.sin(age * 3.1f) * 0.0042f * railC;
                float vibeY = Mth.cos(age * 3.7f) * 0.0032f * railC;
                poseStack.translate(vibeX, vibeY, 0.026f * railC);
                poseStack.rotateDegrees(Axis.XP, 1.8f * railC);
            }
        }

        // 2. Smooth tactical sprint low-ready pose
        if (sprint > 0.001f) {
            boolean isLongGun = (style == FinlandiaGunItem.HoldStyle.ASSAULT_RIFLE
                    || style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE
                    || style == FinlandiaGunItem.HoldStyle.RAILGUN);
            float runBob = Mth.sin(avatar.walkAnimationPos * 0.9f) * avatar.walkAnimationSpeed * 0.022f * sprint;
            float yawSweep = isLongGun ? 36.0f : 24.0f;
            float pitchDip = isLongGun ? -18.0f : -14.0f;
            poseStack.translate(-side * (isLongGun ? 0.09f : 0.06f) * sprint, -0.08f * sprint + Math.abs(runBob), 0.03f * sprint);
            poseStack.rotateDegrees(Axis.YP, side * yawSweep * sprint);
            poseStack.rotateDegrees(Axis.XP, pitchDip * sprint);
            poseStack.rotateDegrees(Axis.ZP, side * -11.0f * sprint);
        }

        // 3. Weapon-class-tuned FPS recoil kickback + muzzle climb (tightened cleanly while ADS so sights stay clear!)
        if (recoil > 0.001f) {
            float adsDamp = Mth.lerp(ads, 1.0f, 0.36f);
            float kick = Math.min(2.5f, recoil) * adsDamp;
            switch (style) {
                case PISTOL -> {
                    poseStack.translate(0.0f, 0.018f * kick, 0.085f * kick);
                    poseStack.rotateDegrees(Axis.XP, 9.5f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -2.0f * kick);
                }
                case HEAVY_PISTOL -> {
                    poseStack.translate(0.0f, 0.036f * kick, 0.125f * kick);
                    poseStack.rotateDegrees(Axis.XP, 17.5f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -4.2f * kick);
                }
                case ASSAULT_RIFLE -> {
                    poseStack.translate(0.0f, 0.010f * kick, 0.060f * kick);
                    poseStack.rotateDegrees(Axis.XP, 5.2f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -1.2f * kick);
                }
                case SNIPER_RIFLE, RAILGUN -> {
                    poseStack.translate(0.0f, 0.032f * kick, 0.18f * kick);
                    poseStack.rotateDegrees(Axis.XP, 14.0f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -3.2f * kick);
                }
                case COMPOUND_BOW -> {
                    poseStack.translate(0.0f, -0.010f * kick, 0.055f * kick);
                    poseStack.rotateDegrees(Axis.XP, 4.0f * kick);
                }
            }
        }

        // 4. 3-phase tactical reload tilt on weapon
        if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
            float env = 1.0f;
            if (reloadP < 0.16f) {
                env = smoothstep(reloadP / 0.16f);
            } else if (reloadP > 0.84f) {
                env = smoothstep((1.0f - reloadP) / 0.16f);
            }
            boolean heavy = (style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE
                    || style == FinlandiaGunItem.HoldStyle.RAILGUN
                    || style == FinlandiaGunItem.HoldStyle.HEAVY_PISTOL);
            float magDrop = (heavy ? -0.085f : -0.065f) * bell(reloadP, 0.30f, 0.14f);
            float magSeat = (heavy ? 0.065f : 0.050f) * bell(reloadP, 0.58f, 0.08f);
            float slideRackZ = (heavy ? 0.080f : 0.058f) * bell(reloadP, 0.78f, 0.07f);
            float slideRackPitch = (heavy ? 8.0f : 6.0f) * bell(reloadP, 0.78f, 0.07f);

            poseStack.translate(-side * 0.055f * env, -0.055f * env + magDrop + magSeat, 0.040f * env + slideRackZ);
            poseStack.rotateDegrees(Axis.ZP, side * 34.0f * env);
            poseStack.rotateDegrees(Axis.XP, -16.0f * env + slideRackPitch);
            poseStack.rotateDegrees(Axis.YP, side * 14.0f * env);
        }

        // 5. Render visible 1st-person skinned player hands gripping firearms (skip on Compound Bow so the bow stays 100% unobstructed!)
        if (!avatar.isInvisible && style != FinlandiaGunItem.HoldStyle.COMPOUND_BOW) {
            boolean showSupportHand = mainHand && handsState.offHandItem.isEmpty();
            finlandia$renderSkinnedWeaponHands(
                    poseStack, submitCollector, packedLight, arm, playerRenderState,
                    style, showSupportHand, reloading, reloadP, drawCharge
            );
        }
    }

    /**
     * Renders the player's actual Minecraft skin arm(s) holding the weapon in 1st-person view.
     * <p>
     * Uses exact {@code PlayerModel} arm geometry (pivot at {@code (-side*0.3125, +0.125, 0)}, fist at
     * {@code (-side*0.375, +0.72, 0)} with {@code YP(180 + yaw)} + {@code XP(pitch)} so the forearm extends
     * cleanly from the bottom-corner shoulder straight onto the weapon grip/handguard).
     */
    @Unique
    private void finlandia$renderSkinnedWeaponHands(
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            int packedLight,
            HumanoidArm primaryArm,
            PlayerRenderState playerRenderState,
            FinlandiaGunItem.HoldStyle style,
            boolean showSupportHand,
            boolean reloading,
            float reloadP,
            float drawCharge
    ) {
        float side = (primaryArm == HumanoidArm.RIGHT) ? 1.0f : -1.0f;
        boolean isLongGun = (style == FinlandiaGunItem.HoldStyle.ASSAULT_RIFLE
                || style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE
                || style == FinlandiaGunItem.HoldStyle.RAILGUN);

        // --- A. Primary (Trigger / Grip) Hand ---
        // Exact item-space coordinates of each weapon's grip derived from its model elements + firstperson display transform
        float gripX = switch (style) {
            case COMPOUND_BOW -> side * 0.01f;
            default -> -side * 0.065f;
        };
        float gripY = switch (style) {
            case PISTOL, HEAVY_PISTOL -> 0.09f;
            case ASSAULT_RIFLE -> 0.07f;
            case SNIPER_RIFLE -> 0.05f;
            case RAILGUN -> 0.12f;
            case COMPOUND_BOW -> -0.02f;
        };
        float gripZ = switch (style) {
            case PISTOL -> 0.12f;
            case HEAVY_PISTOL -> 0.14f;
            case ASSAULT_RIFLE -> 0.18f;
            case SNIPER_RIFLE -> 0.20f;
            case RAILGUN -> 0.18f;
            case COMPOUND_BOW -> -0.22f;
        };

        finlandia$placeFistAtAnchor(
                poseStack, submitCollector, packedLight, primaryArm, playerRenderState,
                gripX, gripY, gripZ,
                0.76f,
                side * 16.0f,
                66.0f,
                side * -12.0f
        );

        // --- B. Support (Off) Hand ---
        if (showSupportHand) {
            HumanoidArm supportArm = primaryArm.getOpposite();
            float supSide = -side;

            // Cupped under/beside pistol grip, forward cradling rifle/railgun handguard, or dynamically drawing bow string!
            float supX = switch (style) {
                case PISTOL, HEAVY_PISTOL -> -side * 0.11f;
                case COMPOUND_BOW -> -side * 0.03f;
                default -> -side * 0.10f;
            };
            float supY = switch (style) {
                case PISTOL, HEAVY_PISTOL -> 0.05f;
                case ASSAULT_RIFLE -> 0.13f;
                case SNIPER_RIFLE -> 0.12f;
                case RAILGUN -> 0.16f;
                case COMPOUND_BOW -> 0.04f + drawCharge * 0.03f;
            };
            float supZ = switch (style) {
                case PISTOL -> 0.10f;
                case HEAVY_PISTOL -> 0.12f;
                case ASSAULT_RIFLE -> -0.22f;
                case SNIPER_RIFLE -> -0.26f;
                case RAILGUN -> -0.24f;
                case COMPOUND_BOW -> -0.02f + drawCharge * 0.24f;
            };

            // Dynamic 1st-person reload support-hand animation: drop for mag -> seat into grip -> rack slide/bolt!
            if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
                if (reloadP < 0.40f) {
                    float t = smoothstep(reloadP / 0.40f);
                    supY -= 0.40f * t;
                    supZ += 0.12f * t;
                } else if (reloadP < 0.68f) {
                    float t = smoothstep((reloadP - 0.40f) / 0.28f);
                    supX = Mth.lerp(t, supX, gripX - side * 0.03f);
                    supY = Mth.lerp(t, supY - 0.40f, gripY - 0.04f);
                    supZ = Mth.lerp(t, supZ + 0.12f, gripZ - 0.01f);
                } else if (reloadP < 0.86f) {
                    float t = smoothstep((reloadP - 0.68f) / 0.18f);
                    float rackPull = Mth.sin(t * (float) Math.PI) * 0.12f;
                    supX = gripX - side * 0.03f;
                    supY = gripY + 0.14f;
                    supZ = gripZ - 0.08f + rackPull;
                } else {
                    float t = smoothstep((reloadP - 0.86f) / 0.14f);
                    supX = Mth.lerp(t, gripX - side * 0.03f, supX);
                    supY = Mth.lerp(t, gripY + 0.14f, supY);
                    supZ = Mth.lerp(t, gripZ - 0.08f, supZ);
                }
            }

            float supYaw = supSide * (isLongGun ? 30.0f : 42.0f);
            float supPitch = isLongGun ? 74.0f : 62.0f;
            float supRoll = supSide * (isLongGun ? -18.0f : -22.0f);

            finlandia$placeFistAtAnchor(
                    poseStack, submitCollector, packedLight, supportArm, playerRenderState,
                    supX, supY, supZ,
                    0.76f,
                    supYaw,
                    supPitch,
                    supRoll
            );
        }
    }

    /**
     * Places the player's skinned fist directly at {@code (anchorX, anchorY, anchorZ)} in item space,
     * with the forearm extending cleanly back toward the player's shoulder along {@code (yaw, pitch, roll)}.
     */
    @Unique
    private void finlandia$placeFistAtAnchor(
            PoseStack poseStack,
            SubmitNodeCollector submitCollector,
            int packedLight,
            HumanoidArm arm,
            PlayerRenderState playerRenderState,
            float anchorX,
            float anchorY,
            float anchorZ,
            float scale,
            float yawFromBack,
            float pitchForward,
            float rollDeg
    ) {
        float armSide = (arm == HumanoidArm.RIGHT) ? 1.0f : -1.0f;
        poseStack.pushPose();
        poseStack.translate(anchorX, anchorY, anchorZ);
        poseStack.scale(scale, scale, scale);
        poseStack.rotateDegrees(Axis.YP, 180.0f + yawFromBack);
        poseStack.rotateDegrees(Axis.XP, pitchForward);
        poseStack.rotateDegrees(Axis.ZP, rollDeg);
        // Compensate ModelPart pivot (-armSide*0.3125, +0.125, 0) + zRot(±0.1rad) + fist tip (+0.72)
        poseStack.translate(armSide * 0.43f, -0.715f, 0.0f);
        this.renderPlayerHand(poseStack, submitCollector, packedLight, arm, playerRenderState);
        poseStack.popPose();
    }

    @Unique
    private static float smoothstep(float t) {
        float x = Mth.clamp(t, 0.0f, 1.0f);
        return x * x * (3.0f - 2.0f * x);
    }

    @Unique
    private static float bell(float p, float center, float halfWidth) {
        float d = Math.abs(p - center) / halfWidth;
        if (d >= 1.0f) {
            return 0.0f;
        }
        float c = 1.0f - d;
        return c * c * (3.0f - 2.0f * c);
    }
}
