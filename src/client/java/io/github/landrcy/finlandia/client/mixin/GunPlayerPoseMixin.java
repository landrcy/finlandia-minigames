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
 * Adds authentic 3rd-person two-handed firearm stances to {@link PlayerModel} for all {@link FinlandiaGunItem}
 * classes (visible in F5 AND to all other players in multiplayer):
 * <ul>
 *   <li><b>Pistols (SA-35, Desert Eagle .429)</b>: Weaver/Isosceles two-handed pistol stance</li>
 *   <li><b>Assault Rifle (M16A2)</b>: Shouldered military rifle hold with support hand extended onto handguard</li>
 *   <li><b>Sniper Rifle (Barrett M82A1 .50 BMG)</b>: Heavy braced shoulder hold with massive recoil kick</li>
 * </ul>
 */
@Mixin(PlayerModel.class)
public abstract class GunPlayerPoseMixin extends HumanoidModel<AvatarRenderState> {

    protected GunPlayerPoseMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void finlandia$poseTacticalFirearmHold(AvatarRenderState state, CallbackInfo ci) {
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

        boolean gunInRight = rightGun && (!leftGun || state.mainArm == HumanoidArm.RIGHT);
        ItemStack activeStack = gunInRight ? rightStack : leftStack;
        FinlandiaGunItem gun = (FinlandiaGunItem) activeStack.getItem();
        FinlandiaGunItem.HoldStyle style = gun.getHoldStyle();

        ModelPart primary = gunInRight ? this.rightArm : this.leftArm;
        ModelPart support = gunInRight ? this.leftArm : this.rightArm;
        ItemStack otherStack = gunInRight ? leftStack : rightStack;
        boolean useTwoHanded = otherStack == null || otherStack.isEmpty();
        float sign = gunInRight ? 1.0f : -1.0f;

        float partialTick = 0.5f;
        float recoil = GunClientState.getRecoil(state.id, partialTick);
        float sprint = GunClientState.getSprintBlend(state.id, partialTick);
        float reloadP = GunClientState.getReloadProgress(state.id, partialTick);
        boolean reloading = GunClientState.isReloading(state.id);

        float headPitch = Mth.clamp(this.head.xRot, -1.35f, 1.35f);
        float headYaw = Mth.clamp(this.head.yRot, -0.85f, 0.85f);
        float breath = Mth.sin(state.ageInTicks * 0.09f) * (state.isCrouching ? 0.011f : 0.022f);
        float strideBob = Mth.cos(state.walkAnimationPos * 0.6662f) * state.walkAnimationSpeed * 0.08f;

        // Weapon-class-tailored shoulder/grip angles and recoil intensity
        boolean isRifle = (style == FinlandiaGunItem.HoldStyle.ASSAULT_RIFLE || style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE);
        float basePrimaryPitch = isRifle ? -1.44f : -1.52f;
        float basePrimaryYaw = isRifle ? (-sign * 0.20f) : (-sign * 0.14f);
        float baseSupportPitch = (style == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE) ? -1.34f
                : (style == FinlandiaGunItem.HoldStyle.ASSAULT_RIFLE ? -1.38f : -1.44f);
        float baseSupportYaw = isRifle ? (sign * 0.66f) : (sign * 0.52f);
        float recoilScale = switch (style) {
            case PISTOL -> 0.26f;
            case HEAVY_PISTOL -> 0.34f;
            case ASSAULT_RIFLE -> 0.19f;
            case SNIPER_RIFLE -> 0.32f;
        };

        float recoilKick = Math.min(2.2f, recoil) * recoilScale;
        float sprintPitchDip = (isRifle ? 0.60f : 0.52f) * sprint + strideBob * sprint;
        float sprintYawIn = -sign * (isRifle ? 0.42f : 0.26f) * sprint;

        primary.xRot = basePrimaryPitch + headPitch + breath - recoilKick + sprintPitchDip;
        primary.yRot = basePrimaryYaw + headYaw + sprintYawIn;
        primary.zRot = (-sign * 0.05f) + (sign * 0.10f * sprint);

        if (useTwoHanded) {
            support.xRot = baseSupportPitch + headPitch + breath - recoilKick * 0.82f + sprintPitchDip * 0.90f;
            support.yRot = baseSupportYaw + headYaw + (sign * 0.12f * sprint);
            support.zRot = (sign * (isRifle ? 0.18f : 0.14f)) - (sign * 0.05f * sprint);
        }

        // 3-phase 3rd-person reload choreography (cant weapon -> grab mag -> seat mag -> rack bolt/slide)
        if (reloading && reloadP > 0.0f && reloadP < 1.0f) {
            float env = reloadP < 0.15f ? (reloadP / 0.15f)
                    : (reloadP > 0.85f ? ((1.0f - reloadP) / 0.15f) : 1.0f);
            env = env * env * (3.0f - 2.0f * env);

            primary.xRot = Mth.lerp(env, primary.xRot, -1.16f + headPitch * 0.5f);
            primary.yRot = Mth.lerp(env, primary.yRot, -sign * 0.42f + headYaw * 0.5f);
            primary.zRot = Mth.lerp(env, primary.zRot, sign * 0.32f);

            if (useTwoHanded) {
                if (reloadP < 0.38f) {
                    float t = Mth.clamp(reloadP / 0.38f, 0.0f, 1.0f);
                    float s = t * t * (3.0f - 2.0f * t);
                    support.xRot = Mth.lerp(s, support.xRot, -0.35f);
                    support.yRot = Mth.lerp(s, support.yRot, sign * 0.08f + headYaw * 0.3f);
                    support.zRot = Mth.lerp(s, support.zRot, -sign * 0.10f);
                } else if (reloadP < 0.70f) {
                    float t = Mth.clamp((reloadP - 0.38f) / 0.32f, 0.0f, 1.0f);
                    float s = t * t * (3.0f - 2.0f * t);
                    support.xRot = Mth.lerp(s, -0.35f, -1.24f + headPitch * 0.5f);
                    support.yRot = Mth.lerp(s, sign * 0.08f, sign * 0.64f + headYaw * 0.5f);
                    support.zRot = Mth.lerp(s, -sign * 0.10f, sign * 0.22f);
                } else {
                    float t = Mth.clamp((reloadP - 0.70f) / 0.30f, 0.0f, 1.0f);
                    float rackBump = Mth.sin(t * (float) Math.PI) * 0.20f;
                    support.xRot = Mth.lerp(t, -1.24f, baseSupportPitch) + headPitch * (0.5f + 0.5f * t) - rackBump;
                    support.yRot = Mth.lerp(t, sign * 0.64f, baseSupportYaw) + headYaw * (0.5f + 0.5f * t);
                    support.zRot = sign * 0.16f;
                }
            }
        }
    }
}
