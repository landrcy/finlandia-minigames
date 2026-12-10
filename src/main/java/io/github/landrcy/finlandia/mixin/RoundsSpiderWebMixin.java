package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.rounds.RoundsSpiderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Allows players with the ROUNDS <b>Spider</b> upgrade to move freely through cobwebs
 * with zero slowdown (identical to vanilla Spiders).
 */
@Mixin(Entity.class)
public abstract class RoundsSpiderWebMixin {

    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void finlandia$spiderWebImmunity(BlockState state, Vec3 motionMultiplier, CallbackInfo ci) {
        if (state.is(Blocks.COBWEB) && RoundsSpiderState.hasSpiderAbility((Entity) (Object) this)) {
            ci.cancel();
        }
    }
}
