package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.rounds.RoundsSpiderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows players with the ROUNDS <b>Spider</b> upgrade to climb solid walls identically to
 * vanilla Spiders (both client-side and server-side for smooth zero-rubberband climbing).
 */
@Mixin(LivingEntity.class)
public abstract class RoundsSpiderClimbMixin {

    @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
    private void finlandia$spiderClimbWalls(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.horizontalCollision && RoundsSpiderState.hasSpiderAbility(self)) {
            cir.setReturnValue(true);
        }
    }
}
