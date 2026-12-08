package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores Minecraft 1.20.1 unscaled ({@code 1.0F}) {@code custom_effects} durations on tipped
 * crossbow arrows strictly inside <b>Dungeon of the Arbalist</b> ({@code finlandia:arbalist}).
 *
 * <p>In Minecraft 1.20.5–26.3, {@link Arrow#getPotionDurationScale()} applies {@code 0.125F}
 * (1/8th duration) to {@code custom_effects} as well as base potions. That crushed Arbalist's
 * {@code duration: 2} damage-trigger {@code luck} and shooter-ID {@code dolphins_grace} effects
 * down to 1 tick — causing direct hits to silently expire on the same server tick before
 * {@code game:mechanics/main} ever ran — and cut Frost/Glacier/Blizzard/Fog debuffs by 8×.</p>
 */
@Mixin(Arrow.class)
public final class ArbalistArrowPotionDurationMixin {

    @Inject(method = "getPotionDurationScale", at = @At("HEAD"), cancellable = true)
    private void finlandia$unscaledArbalistArrowCustomEffects(CallbackInfoReturnable<Float> cir) {
        Arrow self = (Arrow) (Object) this;
        if (self.level() != null && self.level().dimension().equals(FinlandiaWorlds.ARBALIST_DIMENSION)) {
            cir.setReturnValue(1.0F);
        }
    }
}
