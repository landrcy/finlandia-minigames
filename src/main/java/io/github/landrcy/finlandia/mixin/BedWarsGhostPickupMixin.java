package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents BedWars ghosts (respawning or permanently eliminated players) from picking up dropped items.
 */
@Mixin(ItemEntity.class)
public final class BedWarsGhostPickupMixin {

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void finlandia$blockGhostPickup(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp
                && FinlandiaMod.getArcadeManager().getBedWarsManager().isGhost(sp.getUUID())) {
            ci.cancel();
        }
    }
}
