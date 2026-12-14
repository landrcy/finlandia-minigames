package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Routes End Portals strictly inside our isolated Advancement Hunters &amp; Manhunt
 * Overworld ↔ End dimension pairs (with native obsidian spawn platform + EnderDragonFight),
 * preventing any player from ever escaping into vanilla Survival's End or Overworld!
 */
@Mixin(EndPortalBlock.class)
public abstract class EndPortalBlockMixin {

    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void finlandia$routeCustomEndPortal(
            ServerLevel oldLevel,
            Entity entity,
            BlockPos pos,
            CallbackInfoReturnable<TeleportTransition> cir
    ) {
        ResourceKey<Level> targetKey = FinlandiaWorlds.getEndPortalTarget(oldLevel.dimension());
        if (targetKey == null) {
            return;
        }
        ServerLevel targetLevel = oldLevel.getServer().getLevel(targetKey);
        if (targetLevel == null) {
            cir.setReturnValue(null);
            return;
        }

        boolean leavingEnd = FinlandiaWorlds.isCustomEnd(oldLevel.dimension());
        if (!leavingEnd && entity instanceof ServerPlayer sp && FinlandiaWorlds.isManhuntDimension(oldLevel.dimension())) {
            FinlandiaMod.getArcadeManager().getManhuntGame().recordPortalTransition(sp, oldLevel.dimension(), pos);
        }

        if (!leavingEnd) {
            // Entering custom End dimension: build standard obsidian spawn platform at END_SPAWN_POINT
            Vec3 dest = Vec3.atBottomCenterOf(ServerLevel.END_SPAWN_POINT);
            EndPlatformFeature.createEndPlatform(targetLevel, BlockPos.containing(dest).below(), true);
            if (entity instanceof ServerPlayer) {
                dest = dest.subtract(0.0, 1.0, 0.0);
            }
            Set<Relative> rel = Relative.union(Relative.DELTA, Set.of(Relative.X_ROT));
            TeleportTransition transition = new TeleportTransition(
                    targetLevel,
                    dest,
                    Vec3.ZERO,
                    Direction.WEST.toYRot(),
                    0.0f,
                    rel,
                    TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
            );
            cir.setReturnValue(transition);
        } else {
            // Leaving custom End back to the minigame's own Overworld spawn
            BlockPos owSpawn;
            if (FinlandiaWorlds.isManhuntDimension(targetKey)) {
                owSpawn = FinlandiaMod.getArcadeManager().getManhuntGame().getMatchSpawnPos();
            } else if (FinlandiaWorlds.isLetterWipeDimension(targetKey)) {
                owSpawn = FinlandiaMod.getArcadeManager().getLetterWipeGame().getMatchSpawnPos();
            } else {
                owSpawn = FinlandiaMod.getArcadeManager().getAdvancementHuntersGame().getMatchSpawnPos();
            }
            if (owSpawn == null) {
                owSpawn = new BlockPos(0, 80, 0);
            }
            Vec3 dest = Vec3.atBottomCenterOf(owSpawn);
            Set<Relative> rel = Relative.union(Relative.DELTA, Relative.ROTATION);
            TeleportTransition transition = new TeleportTransition(
                    targetLevel,
                    dest,
                    Vec3.ZERO,
                    0.0f,
                    0.0f,
                    rel,
                    TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
            );
            cir.setReturnValue(transition);
        }
    }
}
