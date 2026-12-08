package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Provides isolated, authentic {@code Dungeon of the Arbalist} game rules strictly inside
 * {@link FinlandiaWorlds#ARBALIST_DIMENSION} — matching the original Command Realm map's
 * {@code level.dat} without altering Survival Overworld, Bed Wars, SkyWars, Pillars, Makers Wars II,
 * or the Grand Sky Hub!
 */
@Mixin(ServerLevel.class)
public abstract class ArbalistDimensionRulesMixin {

    @Unique
    private GameRules finlandia$arbalistRules;

    @Inject(method = "getGameRules", at = @At("HEAD"), cancellable = true)
    private void finlandia$overrideArbalistGameRules(CallbackInfoReturnable<GameRules> cir) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (FinlandiaWorlds.ARBALIST_DIMENSION.equals(self.dimension())) {
            if (finlandia$arbalistRules == null) {
                GameRules rules = new GameRules(self.enabledFeatures());
                rules.set(GameRules.NATURAL_HEALTH_REGENERATION, false, null);
                rules.set(GameRules.KEEP_INVENTORY, true, null);
                rules.set(GameRules.IMMEDIATE_RESPAWN, true, null);
                rules.set(GameRules.SHOW_DEATH_MESSAGES, false, null);
                rules.set(GameRules.MOB_GRIEFING, false, null);
                rules.set(GameRules.MOB_DROPS, false, null);
                rules.set(GameRules.BLOCK_DROPS, false, null);
                rules.set(GameRules.ENTITY_DROPS, false, null);
                rules.set(GameRules.SPAWN_MOBS, false, null);
                rules.set(GameRules.SPAWN_MONSTERS, false, null);
                rules.set(GameRules.SPAWN_PHANTOMS, false, null);
                rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, null);
                rules.set(GameRules.RANDOM_TICK_SPEED, 0, null);
                rules.set(GameRules.RESPAWN_RADIUS, 0, null);
                rules.set(GameRules.COMMAND_BLOCKS_WORK, true, null);
                rules.set(GameRules.COMMAND_BLOCK_OUTPUT, false, null);
                rules.set(GameRules.SEND_COMMAND_FEEDBACK, false, null);
                rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null);
                rules.set(GameRules.ADVANCE_TIME, false, null);
                rules.set(GameRules.ADVANCE_WEATHER, false, null);
                finlandia$arbalistRules = rules;
            }
            cir.setReturnValue(finlandia$arbalistRules);
        }
    }
}
