package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows lighting Nether Portals (via Flint &amp; Steel, Fire Charge, or lava fire) inside
 * our isolated Advancement Hunters &amp; Manhunt Overworld/Nether dimensions.
 */
@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockPortalMixin {

    @Inject(method = "inPortalDimension", at = @At("HEAD"), cancellable = true)
    private static void finlandia$allowCustomSurvivalPortals(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (level != null && FinlandiaWorlds.getNetherPortalTarget(level.dimension()) != null) {
            cir.setReturnValue(true);
        }
    }
}
