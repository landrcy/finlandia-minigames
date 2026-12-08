package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.DynamicRandomWorldManager;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Supplies each isolated random-seed minigame dimension ({@code finlandia:manhunt_*},
 * {@code finlandia:adv_*}) its own independent world seed so every match generates brand-new terrain,
 * biomes, villages, fortresses, bastions, and strongholds without ever altering vanilla Survival!
 */
@Mixin(ServerLevel.class)
public abstract class CustomSeedServerLevelMixin {

    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true)
    private void finlandia$overrideCustomDimensionSeed(CallbackInfoReturnable<Long> cir) {
        ServerLevel self = (ServerLevel) (Object) this;
        Long override = DynamicRandomWorldManager.getSeedOverride(self.dimension());
        if (override != null) {
            cir.setReturnValue(override);
        }
    }
}
