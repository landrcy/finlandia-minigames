package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Eliminates rapid-fire crossbow arrows bouncing off enemy mob hitboxes inside
 * <b>Dungeon of the Arbalist</b> ({@code finlandia:arbalist}).
 *
 * <p>32 of Arbalist's 64 crossbows (including the starter {@code default} crossbow at {@code delay: 9}
 * ticks and fast elemental crossbows at {@code delay: 4..8} ticks) fire faster than vanilla's 10-tick
 * {@link LivingEntity#damageCooldownTime} invulnerability frames. Because Arbalist enemies carry
 * {@code Resistance 127} and track HP via scoreboard {@code enemy_health}, any shot hitting during
 * i-frames previously caused {@code hurtServer} to return {@code false} and deflected the arrow right
 * off the mob's hitbox with zero damage.</p>
 */
@Mixin(AbstractArrow.class)
public final class ArbalistArrowHitMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void finlandia$clearEnemyArrowIframesInArbalist(EntityHitResult hitResult, CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (self.level().isClientSide()
                || !self.level().dimension().equals(FinlandiaWorlds.ARBALIST_DIMENSION)) {
            return;
        }
        if (hitResult.getEntity() instanceof LivingEntity target
                && target.entityTags().contains("enemy")) {
            target.damageCooldownTime = 0;
        }
    }
}
