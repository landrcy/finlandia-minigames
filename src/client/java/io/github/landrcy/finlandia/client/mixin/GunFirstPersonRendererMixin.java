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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds realistic FPS first-person firearm animations to all {@link FinlandiaGunItem} weapons:
 * <ul>
 *   <li>Subtle organic breathing &amp; tactical crouch stabilization</li>
 *   <li>Smooth low-ready tactical tilt while sprinting</li>
 *   <li>Snappy recoil kickback, muzzle climb, and slide-torque roll on every shot</li>
 *   <li>3-phase tactical magazine-swap reload animation (cant -&gt; drop/insert -&gt; slide rack)</li>
 * </ul>
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public final class GunFirstPersonRendererMixin {

    @Inject(
            method = "submitArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            )
    )
    private void finlandia$applyFirstPersonGunAnimations(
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
        if (!FinlandiaGunItem.isGun(stack)) {
            return;
        }
        AvatarRenderState avatar = playerRenderState.avatarRenderState;
        if (avatar == null) {
            return;
        }

        int entityId = avatar.id;
        boolean mainHand = hand == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? avatar.mainArm : avatar.mainArm.getOpposite();
        float side = (arm == HumanoidArm.RIGHT) ? 1.0f : -1.0f;

        float age = avatar.ageInTicks;
        float recoil = GunClientState.getRecoil(entityId, partialTick);
        float sprint = GunClientState.getSprintBlend(entityId, partialTick);
        float reloadP = GunClientState.getReloadProgress(entityId, partialTick);
        boolean reloading = GunClientState.isReloading(entityId);

        // 1. Subtle breathing & crouch stabilization (tighter sight picture when sneaking!)
        float crouchTighten = avatar.isCrouching ? 0.55f : 1.0f;
        float breathY = Mth.sin(age * 0.085f) * 0.0045f * crouchTighten;
        float breathX = Mth.cos(age * 0.0425f) * 0.0025f * crouchTighten;
        if (avatar.isCrouching) {
            // Pull sights slightly closer to eye center when crouching for tactical ADS feel
            poseStack.translate(-side * 0.055f, 0.035f, -0.025f);
        }
        poseStack.translate(breathX, breathY, 0.0f);

        // 2. Smooth tactical sprint low-ready pose (muzzle dips cleanly inward-down while running)
        if (sprint > 0.001f) {
            float runBob = Mth.sin(avatar.walkAnimationPos * 0.9f) * avatar.walkAnimationSpeed * 0.025f * sprint;
            poseStack.translate(-side * 0.07f * sprint, -0.085f * sprint + Math.abs(runBob), 0.03f * sprint);
            poseStack.rotateDegrees(Axis.YP, side * 26.0f * sprint);
            poseStack.rotateDegrees(Axis.XP, -15.0f * sprint);
            poseStack.rotateDegrees(Axis.ZP, side * -12.0f * sprint);
        }

        // 3. Snappy FPS recoil kickback + muzzle climb + slight rotational snap
        if (recoil > 0.001f) {
            float kick = Math.min(1.35f, recoil);
            poseStack.translate(0.0f, 0.028f * kick, 0.145f * kick);
            poseStack.rotateDegrees(Axis.XP, 13.0f * kick);
            poseStack.rotateDegrees(Axis.ZP, side * -3.5f * kick);
        }

        // 4. 3-phase tactical reload animation (cant -> mag drop & firm seat -> slide rack)
        if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
            // Smooth envelope in [0..0.16] and out [0.84..1.0]
            float env = 1.0f;
            if (reloadP < 0.16f) {
                env = smoothstep(reloadP / 0.16f);
            } else if (reloadP > 0.84f) {
                env = smoothstep((1.0f - reloadP) / 0.16f);
            }

            // Mag drop dip around p=0.30, crisp upward magazine seat bump at p=0.58, slide rack jolt at p=0.78
            float magDrop = -0.075f * bell(reloadP, 0.30f, 0.14f);
            float magSeat = 0.055f * bell(reloadP, 0.58f, 0.08f);
            float slideRackZ = 0.065f * bell(reloadP, 0.78f, 0.07f);
            float slideRackPitch = 6.5f * bell(reloadP, 0.78f, 0.07f);

            poseStack.translate(-side * 0.06f * env, -0.06f * env + magDrop + magSeat, 0.04f * env + slideRackZ);
            poseStack.rotateDegrees(Axis.ZP, side * 36.0f * env);
            poseStack.rotateDegrees(Axis.XP, -18.0f * env + slideRackPitch);
            poseStack.rotateDegrees(Axis.YP, side * 14.0f * env);
        }
    }

    private static float smoothstep(float t) {
        float x = Mth.clamp(t, 0.0f, 1.0f);
        return x * x * (3.0f - 2.0f * x);
    }

    private static float bell(float p, float center, float halfWidth) {
        float d = Math.abs(p - center) / halfWidth;
        if (d >= 1.0f) {
            return 0.0f;
        }
        float c = 1.0f - d;
        return c * c * (3.0f - 2.0f * c);
    }
}
