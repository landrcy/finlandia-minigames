package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Routes Nether Portals strictly inside our isolated Advancement Hunters &amp; Manhunt
 * Overworld ↔ Nether dimension pairs (never touching vanilla Survival!) and notifies
 * {@code ManhuntGame} of Runner portal entries for cross-dimension Tracking Compasses.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {

    @Shadow
    private TeleportTransition getExitPortal(
            ServerLevel newLevel,
            Entity entity,
            BlockPos portalPos,
            BlockPos exitPos,
            boolean isNether,
            WorldBorder border
    ) {
        throw new AssertionError();
    }

    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void finlandia$routeCustomNetherPortal(
            ServerLevel oldLevel,
            Entity entity,
            BlockPos pos,
            CallbackInfoReturnable<TeleportTransition> cir
    ) {
        ResourceKey<Level> targetKey = FinlandiaWorlds.getNetherPortalTarget(oldLevel.dimension());
        if (targetKey == null) {
            return;
        }
        ServerLevel newLevel = oldLevel.getServer().getLevel(targetKey);
        if (newLevel == null) {
            cir.setReturnValue(null);
            return;
        }
        if (entity instanceof ServerPlayer sp && FinlandiaWorlds.isManhuntDimension(oldLevel.dimension())) {
            FinlandiaMod.getArcadeManager().getManhuntGame().recordPortalTransition(sp, oldLevel.dimension(), pos);
        }
        boolean isNether = FinlandiaWorlds.isCustomNether(targetKey);
        WorldBorder border = newLevel.getWorldBorder();
        double scale = DimensionType.getTeleportationScale(oldLevel.dimensionType(), newLevel.dimensionType());
        BlockPos exitPos = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
        cir.setReturnValue(this.getExitPortal(newLevel, entity, pos, exitPos, isNether, border));
    }
}
