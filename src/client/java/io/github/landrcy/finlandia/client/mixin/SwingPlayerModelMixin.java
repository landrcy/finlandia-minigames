package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.SwingClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fluidly morphs each Swing player's actual skinned {@link PlayerModel} parts in real time:
 * <ul>
 *   <li><b>Stilt Legs</b> ({@code 0.35x -> 6.5x}): stretches legs while keeping feet planted on the ground and lifting torso/arms/head smoothly onto stilts!</li>
 *   <li><b>Giant Fists</b>: swells both skinned arms/sleeves dramatically</li>
 *   <li><b>Balloon Torso</b>: inflates torso/jacket into a bouncy rubber balloon while shifting arms outward</li>
 *   <li><b>Giraffe Neck &amp; Big Head</b>: elevates head +3.5 blocks up on a skinned neck &amp; swells head during headbutts!</li>
 * </ul>
 */
@Mixin(PlayerModel.class)
public abstract class SwingPlayerModelMixin extends HumanoidModel<AvatarRenderState> {

    protected SwingPlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void finlandia$applySwingBodyMorphs(AvatarRenderState state, CallbackInfo ci) {
        if (state == null || !SwingClientState.isSwingEnabled()) {
            return;
        }
        SwingClientState.ClientMorph morph = SwingClientState.getMorph(state.id);
        if (morph == null || !morph.hasAnyVisualMorph()) {
            return;
        }

        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        float legScale = morph.getLegScale(pt);
        float giantFists = morph.getGiantFists(pt);
        float balloon = morph.getBalloonTorso(pt);
        float neck = morph.getNeckStretch(pt);
        float bigHead = morph.getBigHead(pt);

        // 1. Continuous Smooth Stilt Legs (keeps feet planted at y=24px while lifting upper body cleanly!)
        if (Math.abs(legScale - 1.0f) > 0.01f) {
            float liftPx = (legScale - 1.0f) * 12.0f;
            this.leftLeg.yScale = legScale;
            this.rightLeg.yScale = legScale;
            // Slightly slim super-tall stilt legs so they look fluid & stretchy!
            float legWidth = legScale > 1.5f ? Math.max(0.72f, 1.0f - (legScale - 1.5f) * 0.055f) : 1.0f;
            this.leftLeg.xScale = legWidth;
            this.leftLeg.zScale = legWidth;
            this.rightLeg.xScale = legWidth;
            this.rightLeg.zScale = legWidth;

            this.leftLeg.y -= liftPx;
            this.rightLeg.y -= liftPx;
            this.body.y -= liftPx;
            this.leftArm.y -= liftPx;
            this.rightArm.y -= liftPx;
            this.head.y -= liftPx;

            // Smooth stilt stride dampening so 6x legs swing majestically instead of flailing
            if (legScale > 1.2f) {
                float strideFactor = Math.max(0.32f, 1.0f / (float) Math.sqrt(legScale));
                this.leftLeg.xRot *= strideFactor;
                this.rightLeg.xRot *= strideFactor;
            }
        }

        // 2. Balloon Torso Inflation (pushes arms smoothly outside the inflated belly)
        if (balloon > 0.01f) {
            this.body.xScale = 1.0f + balloon * 1.65f;
            this.body.zScale = 1.0f + balloon * 2.15f;
            this.body.yScale = 1.0f + balloon * 0.25f;
            this.leftArm.x += balloon * 4.4f;
            this.rightArm.x -= balloon * 4.4f;
        }

        // 3. Giant Fists (swollen heavy skinned arms/fists!)
        if (giantFists > 0.01f) {
            float armThick = 1.0f + giantFists * 1.45f;
            float armLen = 1.0f + giantFists * 0.45f;
            this.leftArm.xScale = armThick;
            this.leftArm.zScale = armThick;
            this.leftArm.yScale = armLen;
            this.rightArm.xScale = armThick;
            this.rightArm.zScale = armThick;
            this.rightArm.yScale = armLen;
            this.leftArm.x += giantFists * 2.2f;
            this.rightArm.x -= giantFists * 2.2f;
        }

        // 4. Giraffe Neck Elevation (+3.5 blocks = 56px!) & Big Headbutt Swell
        if (neck > 0.01f) {
            this.head.y -= neck * 56.0f;
        }
        if (bigHead > 0.01f) {
            float hScale = 1.0f + bigHead * 1.35f;
            this.head.xScale = hScale;
            this.head.yScale = hScale;
            this.head.zScale = hScale;
        }

        // 5. While an arm is actively stretched across the city by SwingLimbWorldRenderer, tuck its stub arm neatly!
        if (morph.leftAnchored) {
            this.leftArm.xScale = 0.01f;
            this.leftArm.yScale = 0.01f;
            this.leftArm.zScale = 0.01f;
        }
        if (morph.rightAnchored) {
            this.rightArm.xScale = 0.01f;
            this.rightArm.yScale = 0.01f;
            this.rightArm.zScale = 0.01f;
        }
    }
}
