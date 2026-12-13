package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applies 3× incoming knockback for ROUNDS players with the <b>Shrink Ray</b> card.
 */
@Mixin(LivingEntity.class)
public abstract class RoundsShrinkKnockbackMixin {

    @ModifyVariable(
            method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private double finlandia$shrinkRayKnockback(double strength) {
        if ((Object) this instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            if (arcade != null && arcade.getRoundsGame().hasShrinkKnockback(sp.getUUID())) {
                return strength * 3.0;
            }
        }
        return strength;
    }
}
