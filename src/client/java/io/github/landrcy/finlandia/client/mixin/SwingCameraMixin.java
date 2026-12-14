package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.SwingClientState;
import io.github.landrcy.finlandia.swing.SwingEngine;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Smoothly elevates (or lowers) the player's camera eye height in real time when walking on tall
 * <b>Stilt Legs</b> or extending the <b>Giraffe Neck</b> to peek over rooftops — automatically
 * clamped below any solid ceiling so the camera never clips inside blocks!
 */
@Mixin(Camera.class)
public abstract class SwingCameraMixin {

    @Shadow
    private Level level;

    @Shadow
    private Entity entity;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void finlandia$applySwingCameraElevation(float partialTick, CallbackInfo ci) {
        if (!SwingClientState.isSwingEnabled() || this.entity == null || this.level == null) {
            return;
        }
        SwingClientState.ClientMorph morph = SwingClientState.getMorph(this.entity.getId());
        if (morph == null) {
            return;
        }

        double extraY = SwingEngine.computeExtraEyeHeight(
                morph.getLegScale(partialTick),
                morph.getNeckStretch(partialTick),
                morph.getTinyMode(partialTick)
        );
        if (Math.abs(extraY) < 0.01) {
            return;
        }

        Vec3 base = this.position();
        Vec3 target = base.add(0.0, extraY, 0.0);
        if (extraY > 0.0) {
            BlockHitResult hit = this.level.clip(new ClipContext(
                    base, target.add(0.0, 0.25, 0.0),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this.entity
            ));
            if (hit.getType() == HitResult.Type.BLOCK) {
                double safeY = Math.max(base.y, hit.getLocation().y - 0.28);
                target = new Vec3(base.x, safeY, base.z);
            }
        }
        this.setPosition(target);
    }
}
