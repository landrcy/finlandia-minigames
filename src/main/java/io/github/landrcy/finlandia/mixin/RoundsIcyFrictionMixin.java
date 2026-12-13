package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.rounds.RoundsSpiderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes every block feel as slippery as ice (0.98 friction) for ROUNDS players with the <b>Icy</b> card.
 */
@Mixin(LivingEntity.class)
public abstract class RoundsIcyFrictionMixin {

    private static final float FINLANDIA$ICE_FRICTION = 0.98f;

    @Redirect(
            method = "travelInAir",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F")
    )
    private float finlandia$icyFriction(Block block) {
        float base = block.getFriction();
        return RoundsSpiderState.hasIcyAbility((LivingEntity) (Object) this)
                ? Math.max(base, FINLANDIA$ICE_FRICTION)
                : base;
    }
}
