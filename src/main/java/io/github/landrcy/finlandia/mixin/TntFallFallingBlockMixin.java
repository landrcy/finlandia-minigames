package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.tntfall.TntFallGame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Powers real-physics organic floating-gravity avalanches strictly inside {@code finlandia:tnt_fall}:
 * <ul>
 *   <li>Keeps unsupported floating gravity islands pristine during lobby &amp; cage countdown</li>
 *   <li>Unleashes staggered, escalating percolating landslides whenever explosions, mining, or tremors
 *       disturb unsupported floating sand/gravel/concrete-powder columns</li>
 *   <li>Allows falling debris from upper decks to smash straight through lower floating decks</li>
 *   <li>Prevents Leaf Bridge placement/decay, Landmines, or Chests from accidentally self-wiping islands</li>
 *   <li>Disables item drops on every spawned {@link FallingBlockEntity} in TNT Fall</li>
 * </ul>
 */
@Mixin(FallingBlock.class)
public abstract class TntFallFallingBlockMixin {

    @Inject(method = "falling", at = @At("HEAD"))
    private void finlandia$disableTntFallBlockDrops(FallingBlockEntity entity, CallbackInfo ci) {
        if (entity.level() instanceof ServerLevel serverLevel
                && serverLevel.dimension().equals(FinlandiaWorlds.TNT_FALL_DIMENSION)) {
            entity.disableDrop();
        }
    }

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void finlandia$tntFallOrganicCascade(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess tickAccess,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random,
            CallbackInfoReturnable<BlockState> cir
    ) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.dimension().equals(FinlandiaWorlds.TNT_FALL_DIMENSION)) return;

        var arcade = FinlandiaMod.getArcadeManager();
        TntFallGame game = arcade != null ? arcade.getTntFallGame() : null;
        if (game == null || game.getState() != TntFallGame.State.ACTIVE) {
            cir.setReturnValue(state);
            return;
        }

        FallingBlock self = (FallingBlock) (Object) this;
        boolean belowFree = FallingBlock.isFree(serverLevel.getBlockState(pos.below()));

        if (!belowFree) {
            // Upper block of a 2-block-thick floating deck: if falling debris from an upper deck
            // just landed on top of us, let the impact smash straight through the lower floating block!
            if (direction == Direction.UP
                    && !neighborState.isAir()
                    && !(neighborState.getBlock() instanceof LeavesBlock)
                    && !neighborState.is(Blocks.CRIMSON_PRESSURE_PLATE)
                    && !neighborState.is(Blocks.CHEST)) {
                BlockPos lowerPos = pos.below();
                BlockState lowerState = serverLevel.getBlockState(lowerPos);
                if (lowerState.getBlock() instanceof FallingBlock lowerFall
                        && FallingBlock.isFree(serverLevel.getBlockState(lowerPos.below()))
                        && random.nextDouble() < game.getDeckSmashThroughChance()) {
                    tickAccess.scheduleTick(lowerPos, lowerFall, 2 + random.nextInt(3));
                }
            }
            cir.setReturnValue(state);
            return;
        }

        // Pure unsupported floating gravity block hanging directly over open void air!
        if (direction == Direction.DOWN) {
            // Real gravity: whenever the block underneath disappears, ALWAYS drop immediately.
            tickAccess.scheduleTick(pos, self, 2);
            cir.setReturnValue(state);
            return;
        }

        // Placing Leaf Bridges, TNT Landmines, or Chests never accidentally wipes your own island.
        if (neighborState.getBlock() instanceof LeavesBlock
                || neighborState.is(Blocks.CRIMSON_PRESSURE_PLATE)
                || neighborState.is(Blocks.CHEST)) {
            cir.setReturnValue(state);
            return;
        }

        if (direction == Direction.UP) {
            // Top layer broke/blasted above us OR falling debris smashed onto a 1-block-thin floating layer!
            double chance = neighborState.isAir() ? 0.90 : game.getDeckSmashThroughChance();
            if (random.nextDouble() < chance) {
                tickAccess.scheduleTick(pos, self, 2 + random.nextInt(2));
            }
            cir.setReturnValue(state);
            return;
        }

        // Horizontal neighbor changed -> staggered organic fracture cascade!
        double chance;
        if (neighborState.isAir()) {
            chance = game.getHorizontalCascadeChance();
            int openSides = 0;
            if (serverLevel.getBlockState(pos.north()).isAir()) openSides++;
            if (serverLevel.getBlockState(pos.south()).isAir()) openSides++;
            if (serverLevel.getBlockState(pos.east()).isAir()) openSides++;
            if (serverLevel.getBlockState(pos.west()).isAir()) openSides++;
            if (openSides >= 2) {
                chance = Math.min(0.92, chance + game.getOverhangBonusChance());
            }
        } else {
            // Debris landed beside a floating block -> minor shock tremor
            chance = 0.22;
        }

        if (random.nextDouble() < chance) {
            tickAccess.scheduleTick(pos, self, 2 + random.nextInt(4));
        }
        cir.setReturnValue(state);
    }
}
