package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.realmaps.RealMapInstaller;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extracts bundled MC 26.3 real minigame world regions into their dedicated custom dimension folders
 * immediately before {@link MinecraftServer#createLevels()} opens any {@code ServerLevel} region files.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerCreateLevelsMixin {

    @Shadow
    @Final
    protected LevelStorageSource.LevelStorageAccess storageSource;

    @Inject(method = "createLevels", at = @At("HEAD"))
    private void finlandia$extractRealMapsBeforeLevelsLoad(CallbackInfo ci) {
        RealMapInstaller.installWorldFilesBeforeLoad(this.storageSource);
    }
}
