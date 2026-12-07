package io.github.landrcy.finlandia.games;

import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.UUID;

/**
 * Unified contract implemented by every minigame on the Finlandia server.
 */
public interface FinlandiaGame {

    String id();

    String displayName();

    String shortDescription();

    List<String> menuLore();

    Item menuIcon();

    int getParticipantCount();

    String getStatusBadge();

    boolean isParticipant(UUID uuid);

    boolean isActive();

    boolean join(ServerPlayer player, MinecraftServer server);

    void leave(ServerPlayer player, MinecraftServer server, boolean silent);

    /**
     * Leaves the game silently without performing a return-to-snapshot teleport, used when
     * the caller is immediately warping the player to another game, the Sky Hub, or Survival.
     */
    default void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        leave(player, server, true);
    }

    boolean startFromLobby(ServerPlayer starter, MinecraftServer server);

    void openLobbyConfig(ServerPlayer player);

    default void openMapSizeMenu(ServerPlayer player, MinecraftServer server) {}

    default void openGameModeMenu(ServerPlayer player, MinecraftServer server) {}

    void forceStop(MinecraftServer server);

    void tick(MinecraftServer server);

    ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline);

    // Optional gameplay hooks
    default InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        return InteractionResult.PASS;
    }

    default InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        return InteractionResult.PASS;
    }

    default InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    default InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    default boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return false;
    }

    default boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        return isActive();
    }

    default boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        return true;
    }

    default void onAfterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive, MinecraftServer server) {}

    default void onLivingDeath(LivingEntity entity, DamageSource source, MinecraftServer server) {}
}
