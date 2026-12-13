package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applies incoming knockback multipliers for ROUNDS players with <b>Shrink Ray</b> (3×)
 * and/or <b>Gravity Flip</b> (4×).
 */
@Mixin(LivingEntity.class)
public abstract class RoundsShrinkKnockbackMixin {

    @ModifyVariable(
            method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private double finlandia$roundsIncomingKnockback(double strength) {
        if ((Object) this instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            if (arcade != null) {
                double mult = arcade.getRoundsGame().getIncomingKnockbackMultiplier(sp.getUUID());
                if (mult != 1.0) {
                    return strength * mult;
                }
            }
        }
        return strength;
    }
}
