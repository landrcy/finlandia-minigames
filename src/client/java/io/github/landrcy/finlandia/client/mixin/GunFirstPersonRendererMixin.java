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
 * Adds weapon-class-specific FPS first-person animations to all {@link FinlandiaGunItem} weapons:
 * <ul>
 *   <li><b>SA-35 (Pistol)</b>: nimble ready stance, snappy 9mm kickback</li>
 *   <li><b>Desert Eagle .429 (Heavy Pistol)</b>: dramatic magnum muzzle-flip &amp; slide slam</li>
 *   <li><b>M16A2 (Assault Rifle)</b>: tight shouldered recoil, tactical cheek-weld ADS when crouching</li>
 *   <li><b>Barrett M82A1 (Sniper Rifle)</b>: heavy cannon kickback, scope-centered ADS alignment when crouching</li>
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
        if (!(stack.getItem() instanceof FinlandiaGunItem gun)) {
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
        FinlandiaGunItem.HoldStyle style = gun.getHoldStyle();

        float age = avatar.ageInTicks;
        float recoil = GunClientState.getRecoil(entityId, partialTick);
        float sprint = GunClientState.getSprintBlend(entityId, partialTick);
        float reloadP = GunClientState.getReloadProgress(entityId, partialTick);
        boolean reloading = GunClientState.isReloading(entityId);

        // 1. Subtle breathing & crouch ADS sight alignment (extra-tight scope centering for Barrett .50!)
        float crouchTighten = avatar.isCrouching ? 0.35f : 1.0f;
        float breathY = Mth.sin(age * 0.085f) * 0.0045f * crouchTighten;
        float breathX = Mth.cos(age * 0.0425f) * 0.0025f * crouchTighten;
        if (avatar.isCrouching && !reloading) {
            switch (style) {
                case SNIPER_RIFLE -> poseStack.translate(-side * 0.14f, 0.045f, 0.04f);
                case ASSAULT_RIFLE -> poseStack.translate(-side * 0.09f, 0.042f, -0.02f);
                case PISTOL, HEAVY_PISTOL -> poseStack.translate(-side * 0.055f, 0.035f, -0.025f);
            }
        }
        poseStack.translate(breathX, breathY, 0.0f);

        // 2. Smooth tactical sprint low-ready pose (rifles sweep further across chest!)
        if (sprint > 0.001f) {
            boolean isLongGun = (style == FinlandiaGunItem.HoldStyle.ASSAULT_RIFLE || style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE);
            float runBob = Mth.sin(avatar.walkAnimationPos * 0.9f) * avatar.walkAnimationSpeed * 0.025f * sprint;
            float yawSweep = isLongGun ? 38.0f : 26.0f;
            float pitchDip = isLongGun ? -18.0f : -15.0f;
            poseStack.translate(-side * (isLongGun ? 0.10f : 0.07f) * sprint, -0.085f * sprint + Math.abs(runBob), 0.03f * sprint);
            poseStack.rotateDegrees(Axis.YP, side * yawSweep * sprint);
            poseStack.rotateDegrees(Axis.XP, pitchDip * sprint);
            poseStack.rotateDegrees(Axis.ZP, side * -12.0f * sprint);
        }

        // 3. Weapon-class-tuned FPS recoil kickback + muzzle climb + rotational snap
        if (recoil > 0.001f) {
            float kick = Math.min(2.5f, recoil);
            switch (style) {
                case PISTOL -> {
                    poseStack.translate(0.0f, 0.026f * kick, 0.135f * kick);
                    poseStack.rotateDegrees(Axis.XP, 12.5f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -3.2f * kick);
                }
                case HEAVY_PISTOL -> {
                    // Dramatic Desert Eagle .429 magnum upward muzzle-flip & wrist snap!
                    poseStack.translate(0.0f, 0.045f * kick, 0.165f * kick);
                    poseStack.rotateDegrees(Axis.XP, 20.5f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -5.5f * kick);
                }
                case ASSAULT_RIFLE -> {
                    // Crisp horizontal shouldered recoil straight back into cheek-weld
                    poseStack.translate(0.0f, 0.015f * kick, 0.125f * kick);
                    poseStack.rotateDegrees(Axis.XP, 7.2f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -2.0f * kick);
                }
                case SNIPER_RIFLE -> {
                    // Massive Barrett .50 BMG linear recoil-buffer slam + cannon muzzle lift!
                    poseStack.translate(0.0f, 0.042f * kick, 0.24f * kick);
                    poseStack.rotateDegrees(Axis.XP, 16.0f * kick);
                    poseStack.rotateDegrees(Axis.ZP, side * -4.0f * kick);
                }
            }
        }

        // 4. 3-phase tactical reload animation (cant -> mag drop & firm seat -> bolt/slide rack)
        if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
            float env = 1.0f;
            if (reloadP < 0.16f) {
                env = smoothstep(reloadP / 0.16f);
            } else if (reloadP > 0.84f) {
                env = smoothstep((1.0f - reloadP) / 0.16f);
            }
            boolean heavy = (style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE || style == FinlandiaGunItem.HoldStyle.HEAVY_PISTOL);
            float magDrop = (heavy ? -0.095f : -0.075f) * bell(reloadP, 0.30f, 0.14f);
            float magSeat = (heavy ? 0.072f : 0.055f) * bell(reloadP, 0.58f, 0.08f);
            float slideRackZ = (heavy ? 0.090f : 0.065f) * bell(reloadP, 0.78f, 0.07f);
            float slideRackPitch = (heavy ? 8.5f : 6.5f) * bell(reloadP, 0.78f, 0.07f);

            poseStack.translate(-side * 0.065f * env, -0.065f * env + magDrop + magSeat, 0.045f * env + slideRackZ);
            poseStack.rotateDegrees(Axis.ZP, side * 36.0f * env);
            poseStack.rotateDegrees(Axis.XP, -18.0f * env + slideRackPitch);
            poseStack.rotateDegrees(Axis.YP, side * 15.0f * env);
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
