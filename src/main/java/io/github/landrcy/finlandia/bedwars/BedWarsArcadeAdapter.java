package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapts {@link BedWarsManager} to the unified {@link FinlandiaGame} arcade interface,
 * automatically hosting the default BedWars arena inside the pure void dimension ({@code finlandia:void_arena}).
 */
public final class BedWarsArcadeAdapter implements FinlandiaGame {

    public static final String DEFAULT_ARENA = "void_bedwars";

    private final BedWarsManager manager;

    public BedWarsArcadeAdapter(BedWarsManager manager) {
        this.manager = manager;
    }

    public BedWarsManager getManager() {
        return manager;
    }

    private BedWarsSession ensureVoidArena(MinecraftServer server) {
        Optional<BedWarsSession> existing = manager.getSession(DEFAULT_ARENA);
        if (existing.isPresent()) {
            return existing.get();
        }
        ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
        return manager.createAndBuildArena(server, voidLevel, DEFAULT_ARENA, FinlandiaWorlds.BEDWARS_CENTER);
    }

    @Override
    public String id() {
        return "bedwars";
    }

    @Override
    public String displayName() {
        return "Bed Wars";
    }

    @Override
    public String shortDescription() {
        return "Authentic Hypixel Bed Wars (Ruins, Dreamgrove, Eastwood, Aquarium) — 1v1 to 4v4v4v4!";
    }

    @Override
    public List<String> menuLore() {
        BedWarsMapSize current = manager.getSession(DEFAULT_ARENA)
                .map(s -> s.getArena().getMapSize())
                .orElse(BedWarsMapSize.DEFAULT);
        BedWarsGameMode mode = manager.getSession(DEFAULT_ARENA)
                .map(BedWarsSession::getGameMode)
                .orElse(BedWarsGameMode.DEFAULT);
        return List.of(
                "Map: " + current.getMapName() + " (" + current.getDisplayName() + ") • Mode: " + mode.getDisplayName(),
                "Modes: 1v1..4v4 & 1v1v1v1..4v4v4v4",
                "Ready-Up Start: 2/3 of players (rounded up)",
                "Player-Scaled Split Forges, /party & ★ Special Shop"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.BED.red();
    }

    @Override
    public int getParticipantCount() {
        return manager.getSession(DEFAULT_ARENA).map(BedWarsSession::getParticipantCount).orElse(0);
    }

    @Override
    public String getStatusBadge() {
        return manager.getSession(DEFAULT_ARENA).map(s -> s.getState().name()).orElse("READY");
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return manager.getPlayerSession(uuid).isPresent();
    }

    @Override
    public boolean isActive() {
        return manager.getSession(DEFAULT_ARENA).map(BedWarsSession::isActive).orElse(false);
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        ensureVoidArena(server);
        return manager.joinArena(player, DEFAULT_ARENA);
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        manager.leaveArena(player, silent, true);
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        manager.leaveArena(player, true, false);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        return manager.getPlayerSession(starter.getUUID())
                .map(s -> s.toggleReady(starter))
                .orElse(false);
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        manager.getPlayerSession(player.getUUID()).ifPresent(s -> s.cyclePreferredTeam(player));
    }

    @Override
    public void openMapSizeMenu(ServerPlayer player, MinecraftServer server) {
        manager.getPlayerSession(player.getUUID()).ifPresent(session ->
                BedWarsMapSizeMenu.open(player, session, server, FinlandiaMod.getArcadeManager()));
    }

    @Override
    public void openGameModeMenu(ServerPlayer player, MinecraftServer server) {
        manager.getPlayerSession(player.getUUID()).ifPresent(session ->
                BedWarsModeMenu.open(player, session, server, FinlandiaMod.getArcadeManager()));
    }

    @Override
    public void forceStop(MinecraftServer server) {
        manager.forceStop(DEFAULT_ARENA, server);
    }

    @Override
    public void tick(MinecraftServer server) {
        manager.tickSessions();
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        return manager.getPlayerSession(viewer.getUUID())
                .map(s -> s.buildHudPayload(viewer, totalOnline))
                .orElseGet(() -> ServerHudSyncPayload.lobby(FinlandiaMod.SERVER_NAME, FinlandiaMod.getModVersion(), totalOnline));
    }

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        return manager.onUseEntity(player, target);
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        return manager.onAttackEntity(player, target);
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        return manager.onUseBlock(player, hand, hit);
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        return manager.onUseItem(player, hand);
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return manager.onBeforeBlockBreak(player, pos);
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        return manager.onAllowDamage(victim, source, amount);
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        return manager.onAllowDeath(victim, source, damageAmount);
    }
}
