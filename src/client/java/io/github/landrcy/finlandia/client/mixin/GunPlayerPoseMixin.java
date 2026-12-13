package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.GunClientState;
import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a realistic 3rd-person two-handed Weaver/Isosceles tactical pistol stance to {@link PlayerModel}
 * whenever a player holds a {@link FinlandiaGunItem} — visible in F5 AND to all other players in multiplayer!
 * Includes pitch/yaw head tracking, crouch brace, sprint low-ready carry, visible recoil kick,
 * and 3-phase magazine-swap reload arm choreography.
 */
@Mixin(PlayerModel.class)
public abstract class GunPlayerPoseMixin extends HumanoidModel<AvatarRenderState> {

    protected GunPlayerPoseMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void finlandia$poseTacticalPistolHold(AvatarRenderState state, CallbackInfo ci) {
        if (state == null || state.isSpectator || state.isVisuallySwimming || state.isFallFlying) {
            return;
        }

        ItemStack rightStack = state.rightHandItemStack;
        ItemStack leftStack = state.leftHandItemStack;
        boolean rightGun = FinlandiaGunItem.isGun(rightStack);
        boolean leftGun = FinlandiaGunItem.isGun(leftStack);
        if (!rightGun && !leftGun) {
            return;
        }

        // Choose primary gun arm (prefer mainArm if dual-wielded)
        boolean gunInRight = rightGun && (!leftGun || state.mainArm == HumanoidArm.RIGHT);
        ModelPart primary = gunInRight ? this.rightArm : this.leftArm;
        ModelPart support = gunInRight ? this.leftArm : this.rightArm;
        ItemStack otherStack = gunInRight ? leftStack : rightStack;
        boolean useTwoHanded = otherStack == null || otherStack.isEmpty();
        float sign = gunInRight ? 1.0f : -1.0f;

        // Fetch smooth recoil, sprint low-ready, and reload state for this player
        float partialTick = 0.5f;
        float recoil = GunClientState.getRecoil(state.id, partialTick);
        float sprint = GunClientState.getSprintBlend(state.id, partialTick);
        float reloadP = GunClientState.getReloadProgress(state.id, partialTick);
        boolean reloading = GunClientState.isReloading(state.id);

        float headPitch = Mth.clamp(this.head.xRot, -1.35f, 1.35f);
        float headYaw = Mth.clamp(this.head.yRot, -0.85f, 0.85f);
        float breath = Mth.sin(state.ageInTicks * 0.09f) * 0.022f;
        float strideBob = Mth.cos(state.walkAnimationPos * 0.6662f) * state.walkAnimationSpeed * 0.08f;

        // 1. Base two-handed Weaver/Isosceles aiming stance aligned directly with head pitch & yaw
        float aimPitch = -1.52f + headPitch + breath;
        float recoilKick = Math.min(1.25f, recoil) * 0.28f;

        // Sprint low-ready lowers muzzle ~28 degrees cleanly & sweeps slightly across chest
        float sprintPitchDip = 0.52f * sprint + strideBob * sprint;
        float sprintYawIn = -sign * 0.26f * sprint;

        primary.xRot = aimPitch - recoilKick + sprintPitchDip;
        primary.yRot = (-sign * 0.14f) + headYaw + sprintYawIn;
        primary.zRot = (-sign * 0.05f) + (sign * 0.08f * sprint);

        if (useTwoHanded) {
            // Support arm reaches cleanly across chest to cup underneath the primary grip & trigger guard
            support.xRot = -1.44f + headPitch + breath - recoilKick * 0.85f + sprintPitchDip * 0.92f;
            support.yRot = (sign * 0.52f) + headYaw + (sign * 0.10f * sprint);
            support.zRot = (sign * 0.14f) - (sign * 0.05f * sprint);
        }

        // 2. 3-phase 3rd-person reload choreography (cant gun -> grab mag -> insert -> rack slide)
        if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
            float env = reloadP < 0.15f ? (reloadP / 0.15f)
                    : (reloadP > 0.85f ? ((1.0f - reloadP) / 0.15f) : 1.0f);
            env = env * env * (3.0f - 2.0f * env);

            // Tilt pistol arm slightly up & inward toward chest so magwell is accessible
            primary.xRot = Mth.lerp(env, primary.xRot, -1.18f + headPitch * 0.5f);
            primary.yRot = Mth.lerp(env, primary.yRot, -sign * 0.42f + headYaw * 0.5f);
            primary.zRot = Mth.lerp(env, primary.zRot, sign * 0.32f);

            if (useTwoHanded) {
                if (reloadP < 0.38f) {
                    // Reach down toward belt magazine pouch
                    float t = Mth.clamp(reloadP / 0.38f, 0.0f, 1.0f);
                    float s = t * t * (3.0f - 2.0f * t);
                    support.xRot = Mth.lerp(s, support.xRot, -0.35f);
                    support.yRot = Mth.lerp(s, support.yRot, sign * 0.08f + headYaw * 0.3f);
                    support.zRot = Mth.lerp(s, support.zRot, -sign * 0.10f);
                } else if (reloadP < 0.70f) {
                    // Sweep fresh magazine upward into the pistol grip
                    float t = Mth.clamp((reloadP - 0.38f) / 0.32f, 0.0f, 1.0f);
                    float s = t * t * (3.0f - 2.0f * t);
                    support.xRot = Mth.lerp(s, -0.35f, -1.26f + headPitch * 0.5f);
                    support.yRot = Mth.lerp(s, sign * 0.08f, sign * 0.62f + headYaw * 0.5f);
                    support.zRot = Mth.lerp(s, -sign * 0.10f, sign * 0.22f);
                } else {
                    // Rack slide & return to support grip
                    float t = Mth.clamp((reloadP - 0.70f) / 0.30f, 0.0f, 1.0f);
                    float rackBump = Mth.sin(t * (float) Math.PI) * 0.18f;
                    support.xRot = Mth.lerp(t, -1.26f, -1.44f) + headPitch * (0.5f + 0.5f * t) - rackBump;
                    support.yRot = Mth.lerp(t, sign * 0.62f, sign * 0.52f) + headYaw * (0.5f + 0.5f * t);
                    support.zRot = sign * 0.16f;
                }
            }
        }
    }
}
