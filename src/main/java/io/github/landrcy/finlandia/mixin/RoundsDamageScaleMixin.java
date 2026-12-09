package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Scales ROUNDS Perk Card damage multipliers (Long Arms, Glass Cannon, TITAN, Tiny Demon,
 * Juggernaut, Critical Strike, etc.) in-place on {@link ServerPlayer#hurtServer} so vanilla
 * {@code Player.attack()} ALWAYS receives {@code true} and natively emits vanilla crit particles,
 * enchanted-hit stars, damage-indicator hearts, knockback, and attack sounds!
 */
@Mixin(ServerPlayer.class)
public abstract class RoundsDamageScaleMixin {

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float finlandia$scaleRoundsDamage(float amount, ServerLevel level, DamageSource source) {
        ServerPlayer victim = (ServerPlayer) (Object) this;
        var arcade = FinlandiaMod.getArcadeManager();
        if (arcade != null) {
            return arcade.getRoundsGame().scaleIncomingDamage(victim, source, amount);
        }
        return amount;
    }
}
