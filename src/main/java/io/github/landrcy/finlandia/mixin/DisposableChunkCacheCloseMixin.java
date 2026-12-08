package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.DynamicRandomWorldManager;
import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips redundant {@link ServerChunkCache#save(boolean)} (and its blocking {@code ChunkMap.saveAllChunks}
 * wait on in-flight worldgen futures) strictly while {@link DynamicRandomWorldManager} is closing a
 * disposable previous match dimension whose region folder is about to be deleted immediately!
 */
@Mixin(ServerChunkCache.class)
public abstract class DisposableChunkCacheCloseMixin {

    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void finlandia$skipSaveWhenDisposingOldMinigameWorld(boolean flush, CallbackInfo ci) {
        if (DynamicRandomWorldManager.isDisposingOldWorld()) {
            ci.cancel();
        }
    }
}
