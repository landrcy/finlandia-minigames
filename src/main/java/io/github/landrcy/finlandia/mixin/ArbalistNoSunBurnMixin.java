package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents undead enemies (zombies, skeletons, strays, phantoms) from burning in sunlight inside
 * {@link FinlandiaWorlds#ARBALIST_DIMENSION} so outdoor Castle/Kingdom courtyards work cleanly even
 * while the Finlandia server remains Always Day.
 */
@Mixin(Mob.class)
public final class ArbalistNoSunBurnMixin {

    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventArbalistSunBurn(CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        if (!self.level().isClientSide() && FinlandiaWorlds.ARBALIST_DIMENSION.equals(self.level().dimension())) {
            cir.setReturnValue(false);
        }
    }
}
