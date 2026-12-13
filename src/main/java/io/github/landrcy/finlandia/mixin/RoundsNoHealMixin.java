package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks all healing for ROUNDS players holding the Super Rare <b>Berserker's Debt</b> curse.
 */
@Mixin(LivingEntity.class)
public abstract class RoundsNoHealMixin {

    @Inject(method = "heal(F)V", at = @At("HEAD"), cancellable = true)
    private void finlandia$blockBerserkersDebtHeal(float amount, CallbackInfo ci) {
        if (amount > 0.0f && (Object) this instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            if (arcade != null && arcade.getRoundsGame().isHealingBlocked(sp.getUUID())) {
                ci.cancel();
            }
        }
    }
}
