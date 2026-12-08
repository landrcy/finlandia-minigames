package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates BedWars arenas, sessions, event routing, and live HUD sync broadcasts across the server.
 */
public final class BedWarsManager {

    private final PlayerStateStore playerStates = new PlayerStateStore();
    private final Map<String, BedWarsSession> sessionsByArena = new LinkedHashMap<>();
    private final Map<UUID, BedWarsSession> sessionByPlayer = new LinkedHashMap<>();
    private long serverTick = 0L;

    public BedWarsSession createAndBuildArena(MinecraftServer server, ServerLevel level, String rawName, BlockPos center) {
        return createAndBuildArena(server, level, rawName, center, BedWarsMapSize.DEFAULT);
    }

    public BedWarsSession createAndBuildArena(
            MinecraftServer server,
            ServerLevel level,
            String rawName,
            BlockPos center,
            BedWarsMapSize mapSize
    ) {
        String name = normalize(rawName);
        if (sessionsByArena.containsKey(name)) {
            throw new IllegalStateException("BedWars arena '" + name + "' already exists!");
        }
        BedWarsArena arena = BedWarsMapBuilder.buildArena(level, name, center, mapSize);
        BedWarsSession session = new BedWarsSession(server, arena, playerStates);
        sessionsByArena.put(name, session);
        return session;
    }

    public boolean joinArena(ServerPlayer player, String rawName) {
        if (sessionByPlayer.containsKey(player.getUUID())) {
            player.sendSystemMessage(Component.literal("You are already in a BedWars game! Use /bw leave first.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        BedWarsSession session = sessionsByArena.get(normalize(rawName));
        if (session == null) {
            player.sendSystemMessage(Component.literal("Unknown BedWars arena: " + rawName
                    + ". Run /bw create <name> first!").withStyle(ChatFormatting.RED));
            return false;
        }
        if (session.join(player)) {
            sessionByPlayer.put(player.getUUID(), session);
            syncHudToAll(player.level().getServer());
            return true;
        }
        return false;
    }

    public boolean leaveArena(ServerPlayer player, boolean silent) {
        return leaveArena(player, silent, true);
    }

    public boolean leaveArena(ServerPlayer player, boolean silent, boolean restorePosition) {
        BedWarsSession session = sessionByPlayer.remove(player.getUUID());
        if (session == null) {
            if (!silent) {
                player.sendSystemMessage(Component.literal("You are not currently in a BedWars game.")
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }
        session.leave(player, silent, restorePosition);
        if (player.level().getServer() != null) {
            syncHudToAll(player.level().getServer());
        }
        return true;
    }

    public boolean toggleReady(ServerPlayer player) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            player.sendSystemMessage(Component.literal("Join a BedWars lobby first (/bw) to ready up!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        boolean handled = session.toggleReady(player);
        if (handled && player.level().getServer() != null) {
            syncHudToAll(player.level().getServer());
        }
        return handled;
    }

    public boolean changeMapSize(ServerPlayer player, BedWarsMapSize newSize) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            session = sessionsByArena.get(normalize(BedWarsArcadeAdapter.DEFAULT_ARENA));
        }
        if (session == null) {
            player.sendSystemMessage(Component.literal("Join BedWars first (/bw) to change the map size!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        boolean changed = session.changeMapSize(player, newSize);
        if (changed && player.level().getServer() != null) {
            syncHudToAll(player.level().getServer());
        }
        return changed;
    }

    public boolean changeGameMode(ServerPlayer player, BedWarsGameMode newMode) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            session = sessionsByArena.get(normalize(BedWarsArcadeAdapter.DEFAULT_ARENA));
        }
        if (session == null) {
            player.sendSystemMessage(Component.literal("Join BedWars first (/bw) to change the gamemode!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        boolean changed = session.changeGameMode(player, newMode);
        if (changed && player.level().getServer() != null) {
            syncHudToAll(player.level().getServer());
        }
        return changed;
    }

    public boolean selectTeam(ServerPlayer player, BedWarsTeamColor color) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            player.sendSystemMessage(Component.literal("Join a BedWars arena first (/bw join <arena>).")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        boolean ok = session.selectPreferredTeam(player, color);
        if (ok && player.level().getServer() != null) {
            syncHudToAll(player.level().getServer());
        }
        return ok;
    }

    public boolean forceStart(String rawName, MinecraftServer server) {
        BedWarsSession session = sessionsByArena.get(normalize(rawName));
        if (session == null) {
            return false;
        }
        boolean started = session.forceStart();
        if (started) {
            syncHudToAll(server);
        }
        return started;
    }

    public boolean forceStop(String rawName, MinecraftServer server) {
        BedWarsSession session = sessionsByArena.get(normalize(rawName));
        if (session == null) {
            return false;
        }
        session.forceStop();
        cleanupStalePlayerMappings();
        syncHudToAll(server);
        return true;
    }

    public boolean deleteArena(String rawName, MinecraftServer server) {
        String key = normalize(rawName);
        BedWarsSession session = sessionsByArena.remove(key);
        if (session == null) {
            return false;
        }
        session.resetNow();
        cleanupStalePlayerMappings();
        syncHudToAll(server);
        return true;
    }

    public Optional<BedWarsSession> getSession(String rawName) {
        return Optional.ofNullable(sessionsByArena.get(normalize(rawName)));
    }

    public Optional<BedWarsSession> getPlayerSession(UUID uuid) {
        return Optional.ofNullable(sessionByPlayer.get(uuid));
    }

    public boolean isInBedWars(UUID uuid) {
        BedWarsSession session = sessionByPlayer.get(uuid);
        return session != null && session.isParticipant(uuid);
    }

    public boolean isGhost(UUID uuid) {
        BedWarsSession session = sessionByPlayer.get(uuid);
        return session != null && session.isGhost(uuid);
    }

    public boolean handleNothingBlockTouch(ServerPlayer player) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            return false;
        }
        return session.handleNothingBlockTouch(player);
    }

    public Collection<String> getArenaNames() {
        return Collections.unmodifiableSet(sessionsByArena.keySet());
    }

    public Collection<BedWarsSession> getSessions() {
        return Collections.unmodifiableCollection(sessionsByArena.values());
    }

    // --- Tick & Event Dispatch ---

    public void tickServer(MinecraftServer server) {
        serverTick++;
        tickSessions();

        // Sync right-side HUD panel once per second to every connected modded client
        if (serverTick % 20L == 0L) {
            syncHudToAll(server);
        }
    }

    public void tickSessions() {
        for (BedWarsSession session : sessionsByArena.values()) {
            session.tick();
        }
        cleanupStalePlayerMappings();
    }

    public void syncHudToAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        int totalOnline = server.getPlayerList().getPlayerCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncHudToPlayer(player, totalOnline);
        }
    }

    public void syncHudToPlayer(ServerPlayer player, int totalOnline) {
        if (!ServerPlayNetworking.canSend(player, ServerHudSyncPayload.TYPE)) {
            return;
        }
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        ServerHudSyncPayload payload = session != null
                ? session.buildHudPayload(player, totalOnline)
                : ServerHudSyncPayload.lobby(FinlandiaMod.SERVER_NAME, FinlandiaMod.getModVersion(), totalOnline);
        ServerPlayNetworking.send(player, payload);
    }

    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session != null) {
            return session.onUseEntity(player, target);
        }
        // Also guard shop NPCs against accidental clicks by non-participants
        for (BedWarsSession s : sessionsByArena.values()) {
            if (s.isProtectedEntity(target)) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        for (BedWarsSession s : sessionsByArena.values()) {
            if (s.isProtectedEntity(target)) {
                return InteractionResult.FAIL;
            }
        }
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session != null) {
            return session.onAttackEntity(player, target);
        }
        return InteractionResult.PASS;
    }

    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            return InteractionResult.PASS;
        }
        return session.onUseBlock(player, hand, hit);
    }

    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            return InteractionResult.PASS;
        }
        return session.onUseItem(player, hand);
    }

    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            return true;
        }
        return session.onBeforeBlockBreak(player, pos);
    }

    public InteractionResult onAttackBlock(ServerPlayer player, BlockPos pos) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null) {
            return InteractionResult.PASS;
        }
        return session.onAttackBlock(player, pos);
    }

    public void onDrinkMagicMilk(ServerPlayer player) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session != null) {
            session.onDrinkMagicMilk(player);
        }
    }

    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        BedWarsSession session = sessionByPlayer.get(victim.getUUID());
        if (session == null) {
            return true;
        }
        return session.onAllowDamage(victim, source, amount);
    }

    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        BedWarsSession session = sessionByPlayer.get(victim.getUUID());
        if (session == null) {
            return true;
        }
        return session.onAllowDeath(victim, source, damageAmount);
    }

    public void shutdownAll() {
        for (BedWarsSession session : sessionsByArena.values()) {
            session.resetNow();
        }
        sessionsByArena.clear();
        sessionByPlayer.clear();
    }

    /**
     * Returns true when a BedWars player is airborne over open void (no solid island/bridge block
     * below them down to {@code voidY}), preventing them from throwing emeralds/diamonds/gear into
     * the void while falling to their death.
     */
    public boolean isFallingIntoVoid(ServerPlayer player) {
        BedWarsSession session = sessionByPlayer.get(player.getUUID());
        if (session == null || player.onGround()) {
            return false;
        }
        ServerLevel level = player.level();
        int voidY = session.getArena().getVoidY();
        if (player.getY() <= voidY + 12) {
            return true;
        }
        int startY = Math.min(level.getMaxY(), (int) Math.floor(player.getY() - 0.1));
        int minY = Math.max(level.getMinY(), voidY - 2);
        double[] offsets = {-0.3, 0.3};
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (double ox : offsets) {
            for (double oz : offsets) {
                int bx = (int) Math.floor(player.getX() + ox);
                int bz = (int) Math.floor(player.getZ() + oz);
                for (int y = startY; y >= minY; y--) {
                    var state = level.getBlockState(cursor.set(bx, y, bz));
                    if (!state.isAir() && !state.is(io.github.landrcy.finlandia.block.FinlandiaBlocks.NOTHING_BLOCK)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public void cleanupStalePlayerMappings() {
        sessionByPlayer.entrySet().removeIf(entry -> !entry.getValue().isParticipant(entry.getKey()));
    }

    private static String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }
}
