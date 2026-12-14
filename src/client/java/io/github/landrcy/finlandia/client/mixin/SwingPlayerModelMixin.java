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
        int bodyForm = morph.bodyForm;
        float fp = morph.getFormProgress(pt);
        float anim = morph.getAnimPhase(pt);
        float dissolve = morph.getSwarmDissolve(pt);
        float springCharge = morph.getSpringCharge(pt);

        // 1. Continuous Smooth Stilt Legs (keeps feet planted at y=24px while lifting upper body cleanly!)
        if (Math.abs(legScale - 1.0f) > 0.01f && bodyForm == 0) {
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

        // 5. Full-Body Transformations — Authentic Distinct Poses paired with Multi-Segment 3D Models in SwingLimbWorldRenderer!
        if (bodyForm != 0 && fp > 0.02f) {
            float rotor = morph.getRotorPhase(pt);
            float spread = morph.getWingSpread(pt);
            switch (bodyForm) {
                case 1 -> { // TANK COMMANDER: Seated upright inside turret cupola hatch; lower body & arms tucked inside armored hull!
                    this.leftLeg.xScale = 0.04f;
                    this.leftLeg.yScale = 0.04f;
                    this.leftLeg.zScale = 0.04f;
                    this.rightLeg.xScale = 0.04f;
                    this.rightLeg.yScale = 0.04f;
                    this.rightLeg.zScale = 0.04f;
                    this.leftArm.xScale = 0.04f;
                    this.leftArm.yScale = 0.04f;
                    this.leftArm.zScale = 0.04f;
                    this.rightArm.xScale = 0.04f;
                    this.rightArm.yScale = 0.04f;
                    this.rightArm.zScale = 0.04f;
                    this.body.y += 7.0f * fp;
                    this.body.yScale = 1.0f - 0.35f * fp;
                    this.head.y += 5.5f * fp; // Commander head peeking proudly out of the top cupola!
                }
                case 2 -> { // FINGER GUN: Crisp tactical pistol stance — right arm aimed straight ahead!
                    this.rightArm.xRot = -1.54f * fp;
                    this.rightArm.yRot = 0.0f;
                    this.rightArm.zRot = 0.0f;
                    this.leftArm.xRot = 0.25f * fp;
                    this.leftArm.zRot = -0.15f * fp;
                }
                case 3 -> { // MINECRAFT BOAT: Authentic vanilla seated boat pose + synchronized rowing arm grip!
                    this.body.y += 5.0f * fp;
                    this.head.y += 5.0f * fp;

                    // Legs bent forward 90° sitting cleanly on the oak boat cross-bench!
                    this.leftLeg.y += 5.0f * fp;
                    this.rightLeg.y += 5.0f * fp;
                    this.leftLeg.xRot = -1.42f * fp;
                    this.rightLeg.xRot = -1.42f * fp;
                    this.leftLeg.yRot = -0.24f * fp;
                    this.rightLeg.yRot = 0.24f * fp;

                    // Arms gripping the wooden oar handles, pulling smoothly with the elliptical stroke!
                    float rowStroke = (float) Math.sin(rotor) * 0.42f;
                    float rowLift = (float) Math.cos(rotor) * 0.14f;
                    this.leftArm.y += 5.0f * fp;
                    this.rightArm.y += 5.0f * fp;
                    this.leftArm.xRot = (-0.95f + rowStroke) * fp;
                    this.rightArm.xRot = (-0.95f + rowStroke) * fp;
                    this.leftArm.zRot = (-0.32f - rowLift) * fp;
                    this.rightArm.zRot = (0.32f + rowLift) * fp;
                }
                case 4 -> { // ROLLING BALL: Tight cannonball tuck spinning inside the multi-band elastic sphere!
                    this.leftArm.xScale = 0.04f;
                    this.leftArm.yScale = 0.04f;
                    this.leftArm.zScale = 0.04f;
                    this.rightArm.xScale = 0.04f;
                    this.rightArm.yScale = 0.04f;
                    this.rightArm.zScale = 0.04f;
                    this.leftLeg.xScale = 0.04f;
                    this.leftLeg.yScale = 0.04f;
                    this.leftLeg.zScale = 0.04f;
                    this.rightLeg.xScale = 0.04f;
                    this.rightLeg.yScale = 0.04f;
                    this.rightLeg.zScale = 0.04f;

                    this.body.y += 9.5f * fp;
                    this.body.xScale = 1.0f + 0.55f * fp;
                    this.body.yScale = 1.0f - 0.10f * fp;
                    this.body.zScale = 1.0f + 1.25f * fp;
                    this.body.xRot = rotor * 1.4f;

                    this.head.y += 12.0f * fp;
                    this.head.xRot = rotor * 1.4f;
                }
                case 5 -> { // FEATHERED WINGS: Graceful aerial soaring posture (NO stretched stick-arms — real 3-segment feathered wings drawn in world space!)
                    float flightTilt = spread * fp;
                    this.leftArm.xRot = 0.25f * flightTilt;
                    this.rightArm.xRot = 0.25f * flightTilt;
                    this.leftArm.zRot = -0.22f * flightTilt;
                    this.rightArm.zRot = 0.22f * flightTilt;
                    this.leftLeg.xRot = 0.35f * flightTilt;
                    this.rightLeg.xRot = 0.22f * flightTilt;
                }
                case 6 -> { // HELICOPTER PILOT: Compact seated pilot crouch holding forward flight controls inside skid frame!
                    this.body.y += 3.5f * fp;
                    this.head.y += 3.5f * fp;
                    this.body.xRot = 0.14f * fp;

                    this.leftLeg.y += 3.5f * fp;
                    this.rightLeg.y += 3.5f * fp;
                    this.leftLeg.xRot = -1.05f * fp;
                    this.rightLeg.xRot = -1.05f * fp;
                    this.leftLeg.yRot = -0.18f * fp;
                    this.rightLeg.yRot = 0.18f * fp;

                    // Right hand on cyclic stick (center), left hand on collective lever (left side)
                    this.rightArm.y += 3.5f * fp;
                    this.leftArm.y += 3.5f * fp;
                    this.rightArm.xRot = -0.82f * fp;
                    this.rightArm.zRot = -0.18f * fp;
                    this.leftArm.xRot = -0.58f * fp;
                    this.leftArm.zRot = -0.25f * fp;
                }
                case 7 -> { // SPRING COIL: Legs compress smoothly inside the 5-turn helical steel coil as charge builds!
                    float c = springCharge;
                    float legY = Math.max(0.35f, 1.0f - c * 0.62f);
                    float dropPx = (1.0f - legY) * 12.0f;
                    this.leftLeg.yScale = legY;
                    this.rightLeg.yScale = legY;
                    this.leftLeg.y += dropPx;
                    this.rightLeg.y += dropPx;
                    this.body.y += dropPx;
                    this.leftArm.y += dropPx;
                    this.rightArm.y += dropPx;
                    this.head.y += dropPx;
                    this.leftArm.xRot = -0.35f * c;
                    this.rightArm.xRot = -0.35f * c;
                }
                case 8 -> { // DRILL TORPEDO: Streamlined horizontal dive behind the 4-stage spinning spiral auger drill!
                    this.body.xRot = 1.48f * fp;
                    this.body.y += 9.5f * fp;
                    this.head.y += 9.0f * fp;
                    this.head.z -= 5.0f * fp;
                    this.leftLeg.y += 10.5f * fp;
                    this.rightLeg.y += 10.5f * fp;
                    this.leftLeg.z += 5.5f * fp;
                    this.rightLeg.z += 5.5f * fp;
                    this.leftLeg.xRot = 1.52f * fp;
                    this.rightLeg.xRot = 1.52f * fp;
                    this.leftArm.xScale = 0.04f;
                    this.leftArm.yScale = 0.04f;
                    this.leftArm.zScale = 0.04f;
                    this.rightArm.xScale = 0.04f;
                    this.rightArm.yScale = 0.04f;
                    this.rightArm.zScale = 0.04f;
                }
                default -> {}
            }
        }

        // 6. Piece-by-piece FULL-BODY SWARM DISSOLVE (Head -> Arms -> Torso -> Legs peel off!)
        if (dissolve > 0.01f && dissolve < 0.96f) {
            float headRemain = Math.max(0.02f, 1.0f - Math.min(1.0f, dissolve / 0.25f));
            float armsRemain = Math.max(0.02f, 1.0f - Math.min(1.0f, Math.max(0.0f, (dissolve - 0.25f) / 0.25f)));
            float bodyRemain = Math.max(0.02f, 1.0f - Math.min(1.0f, Math.max(0.0f, (dissolve - 0.50f) / 0.25f)));
            float legsRemain = Math.max(0.02f, 1.0f - Math.min(1.0f, Math.max(0.0f, (dissolve - 0.75f) / 0.22f)));

            this.head.xScale *= headRemain;
            this.head.yScale *= headRemain;
            this.head.zScale *= headRemain;
            this.leftArm.xScale *= armsRemain;
            this.leftArm.yScale *= armsRemain;
            this.leftArm.zScale *= armsRemain;
            this.rightArm.xScale *= armsRemain;
            this.rightArm.yScale *= armsRemain;
            this.rightArm.zScale *= armsRemain;
            this.body.xScale *= bodyRemain;
            this.body.yScale *= bodyRemain;
            this.body.zScale *= bodyRemain;
            this.leftLeg.xScale *= legsRemain;
            this.leftLeg.yScale *= legsRemain;
            this.leftLeg.zScale *= legsRemain;
            this.rightLeg.xScale *= legsRemain;
            this.rightLeg.yScale *= legsRemain;
            this.rightLeg.zScale *= legsRemain;
        }

        // 7. While an arm is actively stretched across the city by SwingLimbWorldRenderer, tuck its stub arm neatly!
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
