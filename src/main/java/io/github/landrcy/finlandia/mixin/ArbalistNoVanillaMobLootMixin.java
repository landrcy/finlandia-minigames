package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents Dungeon of the Arbalist mobs from dropping vanilla death loot (rotten flesh, carrots,
 * potatoes, bones, arrows, totems), vanilla equipment (dyed Depth Strider boots, armor, stone buttons,
 * custom heads, swords/bows), or stray vanilla XP orbs inside {@code finlandia:arbalist}.
 *
 * <p>The original standalone Arbalist map relied on global {@code doMobLoot=false} and spawns all
 * intentional drops (treasure nuggets/emeralds, health potions, keys, stat boosters) explicitly
 * via {@code loot spawn ... loot game:enemy_drops/*}. Scoping this strictly to
 * {@link FinlandiaWorlds#ARBALIST_DIMENSION} keeps Survival Overworld mob loot 100% intact.</p>
 */
@Mixin(LivingEntity.class)
public final class ArbalistNoVanillaMobLootMixin {

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void finlandia$suppressArbalistVanillaMobDrops(ServerLevel level, DamageSource damageSource, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player) && level.dimension().equals(FinlandiaWorlds.ARBALIST_DIMENSION)) {
            ci.cancel();
        }
    }
}
