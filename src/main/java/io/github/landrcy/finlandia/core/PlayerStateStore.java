package io.github.landrcy.finlandia.core;

import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stores and restores player pre-game snapshots across minigame sessions, and resets all
 * player attributes cleanly so minigames can never leak instabreak ({@code block_break_speed})
 * or modified combat/movement attributes into other games or Survival.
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

    /**
     * Resets all vanilla player attributes (including {@link Attributes#BLOCK_BREAK_SPEED},
     * {@link Attributes#MINING_EFFICIENCY}, {@link Attributes#ATTACK_SPEED}, {@link Attributes#MAX_HEALTH},
     * {@link Attributes#ENTITY_INTERACTION_RANGE}, etc.) back to exact vanilla defaults and clears
     * leaked datapack/minigame modifiers. Automatically heals existing saves affected by Spleef's
     * {@code block_break_speed = 999999}.
     */
    public static void resetPlayerAttributes(ServerPlayer player) {
        resetAttribute(player, Attributes.BLOCK_BREAK_SPEED, 1.0);
        resetAttribute(player, Attributes.MINING_EFFICIENCY, 0.0);
        resetAttribute(player, Attributes.BLOCK_INTERACTION_RANGE, 4.5);
        resetAttribute(player, Attributes.ENTITY_INTERACTION_RANGE, 3.0);
        resetAttribute(player, Attributes.ATTACK_SPEED, 4.0);
        resetAttribute(player, Attributes.ATTACK_DAMAGE, 1.0);
        resetAttribute(player, Attributes.ATTACK_KNOCKBACK, 0.0);
        resetAttribute(player, Attributes.KNOCKBACK_RESISTANCE, 0.0);
        resetAttribute(player, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.0);
        resetAttribute(player, Attributes.MAX_HEALTH, 20.0);
        resetAttribute(player, Attributes.MOVEMENT_SPEED, 0.10000000149011612);
        resetAttribute(player, Attributes.JUMP_STRENGTH, 0.41999998688697815);
        resetAttribute(player, Attributes.GRAVITY, 0.08);
        resetAttribute(player, Attributes.SCALE, 1.0);
        resetAttribute(player, Attributes.SAFE_FALL_DISTANCE, 3.0);
        resetAttribute(player, Attributes.STEP_HEIGHT, 0.6);
        resetAttribute(player, Attributes.ARMOR_TOUGHNESS, 0.0);
    }

    private static void resetAttribute(ServerPlayer player, Holder<Attribute> attr, double defaultValue) {
        var inst = player.getAttribute(attr);
        if (inst != null) {
            inst.removeModifiers();
            inst.setBaseValue(defaultValue);
        }
    }

    public void prepareClean(ServerPlayer player, GameType mode) {
        player.removeAllEffects();
        resetPlayerAttributes(player);
        player.getInventory().clearContent();
        player.setGameMode(mode);
        boolean allowFlight = (mode == GameType.CREATIVE || mode == GameType.SPECTATOR);
        player.getAbilities().mayfly = allowFlight;
        player.getAbilities().flying = (mode == GameType.SPECTATOR);
        player.onUpdateAbilities();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);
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
