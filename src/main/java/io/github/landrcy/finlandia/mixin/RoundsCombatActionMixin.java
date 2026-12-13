package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks MC 26.3's dedicated {@code handlePunch} (air-swing/miss) and {@code handleAttack} (entity strike)
 * packets for ROUNDS Super Rare perks:
 * <ul>
 *   <li><b>One-Punch Man</b>: missing your single punch launches you high into the skies!</li>
 *   <li><b>Berserker's Debt</b>: every swing (hit or miss!) costs 1.5 ❤ of your own HP.</li>
 * </ul>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RoundsCombatActionMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handlePunch", at = @At("TAIL"))
    private void finlandia$onMissedPunch(ServerboundPunchPacket packet, CallbackInfo ci) {
        if (this.player == null) return;
        var arcade = FinlandiaMod.getArcadeManager();
        if (arcade != null) {
            arcade.getRoundsGame().onPlayerMissedSwing(this.player);
        }
    }

    @Inject(method = "handleAttack", at = @At("TAIL"))
    private void finlandia$onEntityAttack(ServerboundAttackPacket packet, CallbackInfo ci) {
        if (this.player == null) return;
        var arcade = FinlandiaMod.getArcadeManager();
        if (arcade != null) {
            arcade.getRoundsGame().onPlayerAttackSwing(this.player);
        }
    }
}
