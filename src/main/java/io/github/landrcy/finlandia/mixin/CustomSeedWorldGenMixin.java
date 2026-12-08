package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.DynamicRandomWorldManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Temporarily returns a {@link WorldGenSettings} carrying the fresh random seed while
 * {@link DynamicRandomWorldManager} constructs a new isolated {@code ServerLevel} (so
 * {@code StructureCheck} and {@code EnderDragonFight} bind to the exact random match seed!).
 */
@Mixin(MinecraftServer.class)
public abstract class CustomSeedWorldGenMixin {

    @Inject(method = "getWorldGenSettings", at = @At("RETURN"), cancellable = true)
    private void finlandia$overrideWorldGenSeedDuringBuild(CallbackInfoReturnable<WorldGenSettings> cir) {
        Long activeSeed = DynamicRandomWorldManager.getActiveBuildSeed();
        if (activeSeed != null && cir.getReturnValue() != null) {
            WorldGenSettings orig = cir.getReturnValue();
            cir.setReturnValue(new WorldGenSettings(new WorldOptions(activeSeed, true, false), orig.dimensions()));
        }
    }
}
