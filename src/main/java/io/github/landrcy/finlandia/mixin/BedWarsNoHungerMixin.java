package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents any food/hunger exhaustion in Bed Wars — including the heavy 12.0 exhaustion normally
 * applied by the Lunge III Spear enchantment — so players never lose hunger or saturation when lunging.
 */
@Mixin(Player.class)
public final class BedWarsNoHungerMixin {

    @Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventBedWarsExhaustion(float exhaustion, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            if (arcade != null && (arcade.getBedWarsManager().isInBedWars(sp.getUUID())
                    || arcade.getRoundsGame().isParticipant(sp.getUUID()))) {
                ci.cancel();
            }
        }
    }
}
