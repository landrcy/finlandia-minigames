package io.github.landrcy.finlandia.core;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stores and restores player pre-game snapshots across minigame sessions.
 */
public final class PlayerStateStore {

    private final Map<UUID, PlayerSnapshot> snapshots = new HashMap<>();

    public void captureIfAbsent(ServerPlayer player) {
        snapshots.computeIfAbsent(player.getUUID(), ignored -> PlayerSnapshot.capture(player));
    }

    public void captureOrUpdate(ServerPlayer player) {
        snapshots.put(player.getUUID(), PlayerSnapshot.capture(player));
    }

    public boolean hasSnapshot(UUID uuid) {
        return snapshots.containsKey(uuid);
    }

    public void prepareClean(ServerPlayer player, GameType mode) {
        player.removeAllEffects();
        player.getInventory().clearContent();
        player.setGameMode(mode);
        boolean allowFlight = (mode == GameType.CREATIVE || mode == GameType.SPECTATOR);
        player.getAbilities().mayfly = allowFlight;
        player.getAbilities().flying = (mode == GameType.SPECTATOR);
        player.onUpdateAbilities();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0f);
        player.experienceLevel = 0;
        player.experienceProgress = 0.0f;
        player.clearFire();
        player.fallDistance = 0.0;
        player.containerMenu.broadcastChanges();
    }

    public void restore(ServerPlayer player, MinecraftServer server) {
        PlayerSnapshot snapshot = snapshots.remove(player.getUUID());
        if (snapshot != null) {
            snapshot.restoreTo(player, server);
        }
    }

    public void restoreWithoutTeleport(ServerPlayer player) {
        PlayerSnapshot snapshot = snapshots.remove(player.getUUID());
        if (snapshot != null) {
            snapshot.restoreStateOnly(player);
        }
    }

    public void discard(UUID uuid) {
        snapshots.remove(uuid);
    }
}
