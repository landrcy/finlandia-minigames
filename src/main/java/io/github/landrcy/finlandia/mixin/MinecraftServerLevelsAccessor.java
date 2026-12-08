package io.github.landrcy.finlandia.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Exposes {@link MinecraftServer}'s internal level map, storage access, and background executor
 * so {@code DynamicRandomWorldManager} can cleanly close and recreate isolated random-seed minigame worlds.
 */
@Mixin(MinecraftServer.class)
public interface MinecraftServerLevelsAccessor {

    @Accessor("levels")
    Map<ResourceKey<Level>, ServerLevel> finlandia$getLevels();

    @Accessor("storageSource")
    LevelStorageSource.LevelStorageAccess finlandia$getStorageSource();

    @Accessor("executor")
    Executor finlandia$getExecutor();
}
