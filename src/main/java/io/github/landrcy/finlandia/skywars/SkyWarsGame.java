package io.github.landrcy.finlandia.skywars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Custom native Java <b>SkyWars</b> minigame in {@code finlandia:skywars}:
 * <ul>
 *   <li>Up to 8 players on floating Starter Sky Islands (3 chests each = 24 starter chests)
 *       surrounding a Grand Mid Citadel (8 main chests)</li>
 *   <li>Every chest locks 1 invisible quality tier at match start (never shown to players in
 *       chest titles, holograms, chat, or HUD) and keeps that exact same tier on every restock</li>
 *   <li>Opening (or breaking) a chest starts a floating countdown timer above THAT chest:
 *       <b>1:00</b> on the first open, then <b>+10 seconds</b> longer on every subsequent restock
 *       (1:00 &rarr; 1:10 &rarr; 1:20 &rarr; 1:30 &hellip; unlimited restocks) with quiet local restocking</li>
 *   <li>Every chest guarantees building blocks, includes Swords, Spears, Armor, Pearls, Wind Charges,
 *       and top-tier chests grant enchanted Netherite gear (including Netherite Spears), Fireworks &amp; Maces</li>
 * </ul>
 */
public final class SkyWarsGame implements FinlandiaGame {

    public enum State {
        WAITING,
        STARTING,
        CAGE_COUNTDOWN,
        ACTIVE,
        ENDING
    }

    private static final class SkyPlayer {
        final UUID uuid;
        final int islandIndex;
        boolean eliminated = false;
        int kills = 0;
        UUID lastAttacker = null;
        long lastAttackedTick = -1000L;

        SkyPlayer(UUID uuid, int islandIndex) {
            this.uuid = uuid;
            this.islandIndex = islandIndex;
        }
    }

    private static final class ChestState {
        final SkyWarsArenaBuilder.ChestAnchor anchor;
        final SkyWarsChestTier lockedTier;
        int restockCount = 0;
        int ticksRemaining = 0;
        int lastDisplayedSecond = -1;
        UUID timerHoloUuid = null;

        ChestState(SkyWarsArenaBuilder.ChestAnchor anchor, SkyWarsChestTier lockedTier) {
            this.anchor = anchor;
            this.lockedTier = lockedTier;
        }
    }

    public static final int MAX_PLAYERS = SkyWarsArenaBuilder.MAX_PLAYERS;
    public static final int INITIAL_RESTOCK_SECONDS = 60;
    public static final int RESTOCK_INCREMENT_SECONDS = 10;
    public static final String CHEST_TIMER_HOLO_TAG = "finlandia_sw_timer_holo";

    private static final int CAGE_COUNTDOWN_TICKS = 3 * 20;
    private static final int DROP_FALL_GRACE_TICKS = 4 * 20;
    private static final int ENDING_SECONDS_MULTI = 6;
    private static final int ENDING_SECONDS_SOLO = 4;
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, SkyPlayer> activePlayers = new LinkedHashMap<>();
    private final Set<UUID> spectatorGhosts = new HashSet<>();
    private final Map<BlockPos, ChestState> chestStates = new LinkedHashMap<>();
    private final io.github.landrcy.finlandia.core.ArenaLaunchController launchPads = new io.github.landrcy.finlandia.core.ArenaLaunchController();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("✦ SkyWars • Waiting (0/8) ✦").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private State state = State.WAITING;
    private SkyWarsMapSize currentMapSize = SkyWarsMapSize.DEFAULT;
    private boolean arenaBuilt = false;
    private boolean soloMode = false;
    private long tickCount = 0L;
    private int countdownSeconds = 5;
    private int cageCountdownTicks = 0;
    private int dropGraceTicks = 0;
    private int elapsedMatchSeconds = 0;
    private int endingSecondsRemaining = 0;
    private int initialPlayerCount = 0;

    public SkyWarsGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    public SkyWarsMapSize getMapSize() {
        return currentMapSize;
    }

    /** Strictly more than 50%: 1->1 (Solo supported!), 2->2, 3->2, 4->3, 5->3, 6->4, 7->4, 8->5. */
    public static int requiredReadyCount(int totalPlayers) {
        if (totalPlayers <= 0) {
            return 1;
        }
        return (totalPlayers / 2) + 1;
    }

    /**
     * Per-chest restock timer duration in seconds:
     * 0 restocks -> 60s (1:00), 1 restock -> 70s (1:10), 2 restocks -> 80s (1:20), etc. (no max cap).
     */
    public static int restockDurationSeconds(int completedRestocks) {
        return INITIAL_RESTOCK_SECONDS + Math.max(0, completedRestocks) * RESTOCK_INCREMENT_SECONDS;
    }

    public State getState() {
        return state;
    }

    public boolean isSoloMode() {
        return soloMode;
    }

    public Map<BlockPos, SkyWarsChestTier> getLockedChestTiers() {
        Map<BlockPos, SkyWarsChestTier> copy = new LinkedHashMap<>(chestStates.size());
        for (Map.Entry<BlockPos, ChestState> e : chestStates.entrySet()) {
            copy.put(e.getKey(), e.getValue().lockedTier);
        }
        return Collections.unmodifiableMap(copy);
    }

    public int getChestRestockCount(BlockPos pos) {
        ChestState cs = chestStates.get(pos);
        return cs != null ? cs.restockCount : 0;
    }

    public int getChestTimerTicksRemaining(BlockPos pos) {
        ChestState cs = chestStates.get(pos);
        return cs != null ? cs.ticksRemaining : 0;
    }

    /** Fast-forwards a running per-chest timer to 1 tick remaining so tests can verify the real tick-loop restock. */
    public boolean fastForwardChestTimerForTest(BlockPos pos) {
        ChestState cs = chestStates.get(pos);
        if (cs == null || cs.ticksRemaining <= 0) {
            return false;
        }
        cs.ticksRemaining = 1;
        return true;
    }

    public boolean isGhost(UUID uuid) {
        if (spectatorGhosts.contains(uuid)) {
            return true;
        }
        SkyPlayer sp = activePlayers.get(uuid);
        return sp != null && sp.eliminated;
    }

    @Override
    public String id() {
        return "skywars";
    }

    @Override
    public String displayName() {
        return "SkyWars";
    }

    @Override
    public String shortDescription() {
        return "8 Maps (Mini 4P → Mega 16P) • Floating Sky Islands, Restock Chests & Sky PvP!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "8 Custom Maps across 5 Scales: Mini 4P, Small/Med 8P, Large 12P & Mega 16P",
                "Clockwork, Cherry, Aqueduct, Frostspire, Citadel, Magma, Jade & Aetherium!",
                "Full Leather + Stone Tools & 32 Stone • Opened chests restock 1:00 (+10s)",
                "Swords, Spears, Pearls, Wind Charges, Fireworks & Maces • No Axes!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.ENDER_EYE;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case WAITING -> currentMapSize.getMapName() + " (" + participants.size() + "/" + currentMapSize.getMaxPlayers() + ")";
            case STARTING -> "Starting (" + countdownSeconds + "s)";
            case CAGE_COUNTDOWN -> "Dropping Cages...";
            case ACTIVE -> soloMode
                    ? "Solo (" + formatClock(elapsedMatchSeconds) + ")"
                    : "In Game (" + countAlivePlayers() + " alive)";
            case ENDING -> "Resetting...";
        };
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state == State.ACTIVE || state == State.CAGE_COUNTDOWN;
    }

    private ServerLevel getLevel(MinecraftServer server) {
        return server != null ? server.getLevel(FinlandiaWorlds.SKYWARS_DIMENSION) : null;
    }

    private void ensureBuilt(ServerLevel level) {
        if (!arenaBuilt && level != null) {
            SkyWarsArenaBuilder.ensureArenaAndLobbyBuilt(level, currentMapSize);
            arenaBuilt = true;
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) {
            return false;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            player.sendSystemMessage(Component.literal("Dimension finlandia:skywars is unavailable.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ensureBuilt(level);

        if (participants.contains(player.getUUID())) {
            return true;
        }
        int mapMax = currentMapSize.getMaxPlayers();
        if ((state == State.WAITING || state == State.STARTING) && participants.size() >= mapMax) {
            player.sendSystemMessage(Component.literal("SkyWars (" + currentMapSize.getMapName() + ") is full (" + mapMax + "/" + mapMax + " players)!")
                    .withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return false;
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        bossBar.addPlayer(player);

        // Pre-warm 3x3 chunks around Sky Lobby spawn so warping never stalls on "Loading terrain..."
        int scx = BlockPos.containing(SkyWarsArenaBuilder.LOBBY_SPAWN).getX() >> 4;
        int scz = BlockPos.containing(SkyWarsArenaBuilder.LOBBY_SPAWN).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(scx + dx, scz + dz, ChunkStatus.FULL, true);
            }
        }

        applyDimensionRespawn(player);

        if (state == State.ACTIVE || state == State.CAGE_COUNTDOWN || state == State.ENDING) {
            spectatorGhosts.add(player.getUUID());
            enterGhostMode(player, level);
            player.sendSystemMessage(Component.literal("Joined ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("SkyWars").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" as a Spectator! You'll join automatically next round.").withStyle(ChatFormatting.GRAY)));
        } else {
            SkyWarsArenaBuilder.buildWaitingLobby(level);
            sendToWaitingLobby(player, level);
            broadcast(server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(" joined SkyWars! ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + participants.size() + "/" + mapMax + ")").withStyle(ChatFormatting.AQUA)));
            player.sendSystemMessage(Component.literal("Right-click ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" (or run ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("/ready").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(") to launch — Solo or up to " + mapMax + " players on " + currentMapSize.getMapName() + "!").withStyle(ChatFormatting.GRAY)));
        }

        updateBossBar(server);
        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        return true;
    }

    private void sendToWaitingLobby(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 spawn = SkyWarsArenaBuilder.LOBBY_SPAWN;
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 30.0f, true);
        giveLobbyHotbar(player, readyPlayers.contains(player.getUUID()));
    }

    private void giveLobbyHotbar(ServerPlayer player, boolean isReady) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, HubItems.createReadyStar(isReady));
        player.getInventory().setItem(2, HubItems.createSkyWarsMapItem(currentMapSize));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private static void applyDimensionRespawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig cfg = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(
                        FinlandiaWorlds.SKYWARS_DIMENSION,
                        BlockPos.containing(SkyWarsArenaBuilder.LOBBY_SPAWN),
                        0.0f, 0.0f),
                true
        );
        player.setRespawnPosition(cfg, false);
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        leaveInternal(player, server, silent, true);
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        leaveInternal(player, server, true, false);
    }

    private void leaveInternal(ServerPlayer player, MinecraftServer server, boolean silent, boolean restorePosition) {
        UUID id = player.getUUID();
        if (!participants.remove(id)) {
            return;
        }
        readyPlayers.remove(id);
        spectatorGhosts.remove(id);
        bossBar.removePlayer(player);
        launchPads.cancel(player);

        SkyPlayer sp = activePlayers.remove(id);
        boolean wasAlive = sp != null && !sp.eliminated;

        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);

        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }

        if (!silent) {
            player.sendSystemMessage(Component.literal("Left SkyWars.").withStyle(ChatFormatting.YELLOW));
        }

        if (participants.isEmpty()) {
            resetToWaiting(server, false);
            return;
        }

        if (state == State.WAITING || state == State.STARTING) {
            evaluateReadyCountdown(server);
        } else if (wasAlive && (state == State.ACTIVE || state == State.CAGE_COUNTDOWN)) {
            broadcast(server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.RED)
                    .append(Component.literal(" left the match!").withStyle(ChatFormatting.GRAY)));
            checkVictoryOrSoloEnd(server);
        }
        updateBossBar(server);
    }

    public boolean toggleReady(ServerPlayer player, MinecraftServer server) {
        if (!participants.contains(player.getUUID())) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            player.sendSystemMessage(Component.literal("A SkyWars match is already in progress!")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }

        UUID id = player.getUUID();
        boolean nowReady;
        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id);
            nowReady = false;
        } else {
            readyPlayers.add(id);
            nowReady = true;
        }

        HubItems.replaceHubItem(player, HubItems.ID_START_GAME, 0, HubItems.createReadyStar(nowReady));
        if (nowReady) {
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
        } else {
            SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.9f);
        }

        int ready = readyPlayers.size();
        int total = participants.size();
        int req = requiredReadyCount(total);

        if (nowReady) {
            broadcast(server, Component.literal("✔ " + player.getName().getString()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                    .append(Component.literal(" is READY! ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + ready + "/" + req + " needed"
                            + (total == 1 ? " — Solo Mode!" : "") + ")").withStyle(ChatFormatting.AQUA)));
        } else {
            broadcast(server, Component.literal("✘ " + player.getName().getString()).withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(" is no longer ready. ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + ready + "/" + req + ")").withStyle(ChatFormatting.GRAY)));
        }

        evaluateReadyCountdown(server);
        updateBossBar(server);
        return true;
    }

    private void evaluateReadyCountdown(MinecraftServer server) {
        int total = participants.size();
        if (total == 0) {
            return;
        }
        if (total >= 2 && readyPlayers.size() * 2 > total && readyPlayers.size() < total) {
            readyPlayers.addAll(participants);
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                HubItems.replaceHubItem(sp, HubItems.ID_START_GAME, 0, HubItems.createReadyStar(true));
            }
            broadcast(server, Component.literal("⚡ >50% Ready! Auto-readying everyone (" + total + "/" + total + ")!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            SoundHelper.playAll(getOnlineParticipants(server), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
        }
        int ready = readyPlayers.size();
        int req = requiredReadyCount(total);
        if (state == State.WAITING && ready >= req) {
            state = State.STARTING;
            countdownSeconds = (total == 1 || ready >= total) ? 3 : 5;
            broadcast(server, Component.literal(total == 1
                    ? "Starting SkyWars in SOLO MODE (" + countdownSeconds + "s)!"
                    : "Enough players ready (" + ready + "/" + total + ")! Launching in " + countdownSeconds + "s!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (state == State.STARTING && ready < req) {
            state = State.WAITING;
            broadcast(server, Component.literal("Countdown cancelled — need " + req + " ready players.")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        return toggleReady(starter, server);
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (state != State.WAITING && state != State.STARTING) {
            player.sendSystemMessage(Component.literal("You can only switch the SkyWars map before the match starts!")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        SkyWarsMapSizeMenu.open(player, this, player.level().getServer(), FinlandiaMod.getArcadeManager());
    }

    /**
     * Switches the active SkyWars archipelago across all 8 maps (Mini 4P → Small/Medium 8P →
     * Large 8P/12P → Mega 16P) in-place while in the waiting lobby!
     */
    public boolean changeMapSize(ServerPlayer requester, SkyWarsMapSize newSize, MinecraftServer server) {
        if (newSize == null) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("You can only change the SkyWars map before the match starts!")
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }
        if (participants.size() > newSize.getMaxPlayers()) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("Too many players in lobby (" + participants.size() + ") for "
                                + newSize.getMapName() + " (" + newSize.getDisplayName() + ")!")
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }
        if (this.currentMapSize == newSize) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("SkyWars map is already ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(newSize.getMapName() + " (" + newSize.getDisplayName() + ")")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }

        this.currentMapSize = newSize;
        ServerLevel level = getLevel(server);
        if (level != null) {
            clearAllTimerHolograms(level);
            SkyWarsArenaBuilder.resetArena(level, currentMapSize);
            arenaBuilt = true;
        }
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            HubItems.replaceHubItem(sp, HubItems.ID_GAME_CONFIG, 2, HubItems.createSkyWarsMapItem(currentMapSize));
        }
        String actor = requester != null ? requester.getName().getString() : "Server";
        broadcast(server, Component.literal(actor).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(" switched SkyWars map to ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(newSize.getMapName() + " (" + newSize.getDisplayName() + ")")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" — " + newSize.getRushTag() + "!").withStyle(ChatFormatting.YELLOW)));
        SoundHelper.playAll(getOnlineParticipants(server), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.25f);
        updateBossBar(server);
        return true;
    }

    /** Cycles cleanly through all 8 SkyWars maps, skipping any map smaller than the current lobby size. */
    public boolean cycleMapSize(ServerPlayer requester, MinecraftServer server) {
        SkyWarsMapSize candidate = currentMapSize.next();
        int tries = SkyWarsMapSize.values().length;
        while (tries-- > 0 && candidate != currentMapSize) {
            if (participants.size() <= candidate.getMaxPlayers()) {
                return changeMapSize(requester, candidate, server);
            }
            candidate = candidate.next();
        }
        return false;
    }

    @Override
    public void forceStop(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        for (ServerPlayer player : getOnlineParticipants(server)) {
            bossBar.removePlayer(player);
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.removeAllEffects();
            PlayerStateStore.resetPlayerAttributes(player);
            sharedStates.restore(player, server);
        }
        launchPads.clearAll(server);
        bossBar.removeAllPlayers();
        participants.clear();
        readyPlayers.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        if (level != null && arenaBuilt) {
            clearAllTimerHolograms(level);
            SkyWarsArenaBuilder.resetArena(level, currentMapSize);
        }
        chestStates.clear();
        state = State.WAITING;
        soloMode = false;
        elapsedMatchSeconds = 0;
    }

    public boolean adminForceStart(MinecraftServer server) {
        if (state != State.WAITING || participants.isEmpty()) {
            return false;
        }
        beginCageCountdown(server);
        return true;
    }

    public boolean adminRefillAllChests(MinecraftServer server) {
        if (state != State.ACTIVE && state != State.CAGE_COUNTDOWN) {
            return false;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return false;
        }
        initializeAllChests(level, server);
        broadcast(server, Component.literal("📦 ALL SkyWars chests have been refilled!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return true;
    }

    public void adminResetMatch(MinecraftServer server) {
        resetToWaiting(server, true);
    }

    // --- Match Lifecycle & Per-Chest Locked Tiers / Open-Triggered Restock Timers ---

    private void beginCageCountdown(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            resetToWaiting(server, false);
            return;
        }

        // Rebuild pristine archipelago, open sky above Mid, and lock each chest's single invisible tier!
        SkyWarsArenaBuilder.resetArena(level, currentMapSize);
        SkyWarsArenaBuilder.clearWaitingLobby(level);
        activePlayers.clear();
        spectatorGhosts.clear();
        readyPlayers.clear();

        int mapMax = currentMapSize.getMaxPlayers();
        int count = Math.min(online.size(), mapMax);
        int[] spawnOrder = SkyWarsArenaBuilder.getSpawnAssignmentOrder(currentMapSize);
        soloMode = (count == 1);
        initialPlayerCount = count;
        elapsedMatchSeconds = 0;
        cageCountdownTicks = CAGE_COUNTDOWN_TICKS;
        dropGraceTicks = 0;
        state = State.CAGE_COUNTDOWN;

        initializeAllChests(level, server);

        for (int i = 0; i < count; i++) {
            ServerPlayer sp = online.get(i);
            int islandIdx = spawnOrder[i];
            activePlayers.put(sp.getUUID(), new SkyPlayer(sp.getUUID(), islandIdx));
            SkyWarsArenaBuilder.buildStartCage(level, currentMapSize, islandIdx);

            sharedStates.prepareClean(sp, GameType.SURVIVAL);
            PlayerStateStore.resetPlayerAttributes(sp);
            sp.getAbilities().mayfly = false;
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
            giveStarterKit(sp);

            Vec3 spawn = SkyWarsArenaBuilder.getStarterSpawnPos(currentMapSize, islandIdx);
            float yaw = SkyWarsArenaBuilder.getStarterSpawnYaw(currentMapSize, islandIdx);
            sp.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), yaw, 15.0f, true);
            SoundHelper.sendTitle(
                    sp,
                    Component.literal("SKYWARS • " + currentMapSize.getMapName().toUpperCase()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    Component.literal(soloMode
                            ? "Solo Mode • Cages drop in 3s!"
                            : count + " Players • Loot Your 3 Island Chests!").withStyle(ChatFormatting.YELLOW),
                    5, 35, 5
            );
            SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.9f, 1.2f);
        }

        for (int i = count; i < online.size(); i++) {
            ServerPlayer spec = online.get(i);
            spectatorGhosts.add(spec.getUUID());
            enterGhostMode(spec, level);
        }
        updateBossBar(server);
    }

    public static final int STARTER_STONE_COUNT = 32;

    /**
     * Equips every SkyWars player at match start with full Leather Armor, Stone Tools
     * (Stone Sword, Stone Pickaxe, Stone Shovel — strictly NO axes in SkyWars!), and 32 Stone blocks.
     */
    public static void giveStarterKit(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        player.getInventory().setItem(0, new ItemStack(Items.STONE_SWORD));
        player.getInventory().setItem(1, new ItemStack(Items.STONE_PICKAXE));
        player.getInventory().setItem(2, new ItemStack(Items.STONE_SHOVEL));
        player.getInventory().setItem(3, new ItemStack(Items.STONE, STARTER_STONE_COUNT));
        player.getInventory().setSelectedSlot(0);
        player.containerMenu.broadcastChanges();
    }

    private void releaseCagesAndStart(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        int mapMax = currentMapSize.getMaxPlayers();
        for (int i = 0; i < mapMax; i++) {
            SkyWarsArenaBuilder.removeStartCage(level, currentMapSize, i);
        }

        state = State.ACTIVE;
        dropGraceTicks = DROP_FALL_GRACE_TICKS;
        elapsedMatchSeconds = 0;

        for (ServerPlayer sp : getAliveOnlinePlayers(server)) {
            sp.fallDistance = 0.0;
            SoundHelper.sendTitle(
                    sp,
                    Component.literal("FIGHT!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Component.literal("Loot your island chests & bridge to Mid!").withStyle(ChatFormatting.GOLD),
                    0, 40, 10
            );
            SoundHelper.play(sp, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.2f);
        }

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.AQUA));
        broadcast(server, Component.literal("  SKYWARS • " + currentMapSize.getMapName() + (soloMode ? " (SOLO)" : "")).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  Loot your 3 island chests and bridge to Mid for stronger gear!").withStyle(ChatFormatting.YELLOW));
        broadcast(server, Component.literal("  Opened chests restock after 1:00 (+10s each restock)!").withStyle(ChatFormatting.GREEN));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.AQUA));
        updateBossBar(server);
    }

    /**
     * Rolls and LOCKS 1 invisible quality tier per chest at match start, fills every chest cleanly
     * with a plain vanilla title ("Chest"), and spawns ZERO holograms until a player opens a chest!
     */
    private void initializeAllChests(ServerLevel level, MinecraftServer server) {
        clearAllTimerHolograms(level);
        chestStates.clear();
        SkyWarsArenaBuilder.placeAllChestBlocks(level, currentMapSize);

        RandomSource rng = level.getRandom();
        var registries = server != null ? server.registryAccess() : level.registryAccess();

        for (SkyWarsArenaBuilder.ChestAnchor anchor : SkyWarsArenaBuilder.getAllChestAnchors(currentMapSize)) {
            SkyWarsChestTier lockedTier = SkyWarsChestTier.roll(rng, anchor.isMainChest());
            chestStates.put(anchor.pos(), new ChestState(anchor, lockedTier));
            if (level.getBlockEntity(anchor.pos()) instanceof ChestBlockEntity chestBe) {
                SkyWarsLootTable.fillChest(chestBe, lockedTier, rng, registries);
            }
        }
    }

    /**
     * Starts a chest's individual countdown hologram the first time it is opened (or broken)
     * since it was last stocked. Duration = 60s + 10s * restockCount (unlimited restocks).
     */
    private void triggerChestTimerIfIdle(ServerLevel level, BlockPos pos) {
        ChestState cs = chestStates.get(pos);
        if (cs == null || cs.ticksRemaining > 0) {
            return;
        }
        int durationSecs = restockDurationSeconds(cs.restockCount);
        cs.ticksRemaining = durationSecs * 20;
        cs.lastDisplayedSecond = durationSecs;
        spawnOrUpdateTimerHologram(level, cs, durationSecs);
    }

    private void tickChestTimers(ServerLevel level, MinecraftServer server) {
        if (chestStates.isEmpty()) {
            return;
        }
        var registries = server != null ? server.registryAccess() : level.registryAccess();
        RandomSource rng = level.getRandom();

        for (ChestState cs : chestStates.values()) {
            if (cs.ticksRemaining <= 0) {
                continue;
            }
            cs.ticksRemaining--;
            if (cs.ticksRemaining <= 0) {
                // Timer hit 0: quietly restock THIS chest with its SAME locked invisible tier!
                cs.restockCount++;
                cs.lastDisplayedSecond = -1;
                removeTimerHologram(level, cs);

                SkyWarsArenaBuilder.ensureChestPlaced(level, cs.anchor);
                if (level.getBlockEntity(cs.anchor.pos()) instanceof ChestBlockEntity chestBe) {
                    SkyWarsLootTable.fillChest(chestBe, cs.lockedTier, rng, registries);
                }

                BlockPos p = cs.anchor.pos();
                level.playSound(null, p, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.55f, 1.35f);
                level.sendParticles(ParticleTypes.CLOUD,
                        p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5,
                        6, 0.25, 0.2, 0.25, 0.02);
            } else {
                int secs = (cs.ticksRemaining + 19) / 20;
                if (secs != cs.lastDisplayedSecond) {
                    cs.lastDisplayedSecond = secs;
                    spawnOrUpdateTimerHologram(level, cs, secs);
                }
            }
        }
    }

    private void spawnOrUpdateTimerHologram(ServerLevel level, ChestState cs, int secondsLeft) {
        Component text = formatTimerHologram(secondsLeft);
        if (cs.timerHoloUuid != null) {
            Entity existing = level.getEntity(cs.timerHoloUuid);
            if (existing instanceof Display.TextDisplay td && !td.isRemoved()) {
                td.setText(text);
                return;
            }
        }
        Display.TextDisplay holo = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
        if (holo == null) {
            return;
        }
        BlockPos pos = cs.anchor.pos();
        holo.setPos(pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5);
        holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        holo.setNoGravity(true);
        holo.setPermanentlyInvulnerable(true);
        holo.addTag(CHEST_TIMER_HOLO_TAG);
        holo.setText(text);
        level.addFreshEntity(holo);
        cs.timerHoloUuid = holo.getUUID();
    }

    private static Component formatTimerHologram(int secondsLeft) {
        ChatFormatting color = secondsLeft <= 5
                ? ChatFormatting.GREEN
                : (secondsLeft <= 15 ? ChatFormatting.YELLOW : ChatFormatting.AQUA);
        return Component.literal("⏱ " + formatClock(secondsLeft))
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true));
    }

    private static void removeTimerHologram(ServerLevel level, ChestState cs) {
        if (cs.timerHoloUuid != null) {
            Entity e = level.getEntity(cs.timerHoloUuid);
            if (e != null) {
                e.discard();
            }
            cs.timerHoloUuid = null;
        }
    }

    private void clearAllTimerHolograms(ServerLevel level) {
        for (ChestState cs : chestStates.values()) {
            removeTimerHologram(level, cs);
        }
        AABB box = new AABB(-SkyWarsArenaBuilder.ARENA_HORIZONTAL_LIMIT - 8,
                SkyWarsArenaBuilder.VOID_Y,
                -SkyWarsArenaBuilder.ARENA_HORIZONTAL_LIMIT - 8,
                SkyWarsArenaBuilder.ARENA_HORIZONTAL_LIMIT + 8,
                SkyWarsArenaBuilder.LOBBY_Y + 4,
                SkyWarsArenaBuilder.ARENA_HORIZONTAL_LIMIT + 8);
        for (Entity e : level.getEntities((Entity) null, box, ent -> ent.entityTags().contains(CHEST_TIMER_HOLO_TAG))) {
            e.discard();
        }
    }

    // --- Main Tick Loop (20 TPS) ---

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        boolean isSecond = (tickCount % 20L) == 0L;
        if (participants.isEmpty() && state == State.WAITING) {
            return;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }

        switch (state) {
            case WAITING -> keepLobbyPlayersSafe(server, level);
            case STARTING -> {
                keepLobbyPlayersSafe(server, level);
                if (isSecond) {
                    if (countdownSeconds <= 0) {
                        beginCageCountdown(server);
                    } else {
                        for (ServerPlayer sp : getOnlineParticipants(server)) {
                            SoundHelper.sendTitle(
                                    sp,
                                    Component.literal(String.valueOf(countdownSeconds))
                                            .withStyle(countdownSeconds <= 3 ? ChatFormatting.RED : ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                    Component.literal(participants.size() == 1
                                            ? "Launching Solo SkyWars..."
                                            : "Teleporting to Starter Sky Islands...")
                                            .withStyle(ChatFormatting.GRAY),
                                    0, 22, 4
                            );
                            SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.8f, countdownSeconds <= 3 ? 1.4f : 1.0f);
                        }
                        countdownSeconds--;
                        updateBossBar(server);
                    }
                }
            }
            case CAGE_COUNTDOWN -> {
                cageCountdownTicks--;
                for (ServerPlayer sp : getAliveOnlinePlayers(server)) {
                    sp.getFoodData().setFoodLevel(20);
                    sp.setHealth(sp.getMaxHealth());
                    sp.fallDistance = 0.0;
                }
                if (cageCountdownTicks == 40 || cageCountdownTicks == 20) {
                    int sec = cageCountdownTicks / 20;
                    for (ServerPlayer sp : getAliveOnlinePlayers(server)) {
                        SoundHelper.sendTitle(
                                sp,
                                Component.literal(String.valueOf(sec)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                                Component.literal("Get ready to loot!").withStyle(ChatFormatting.YELLOW),
                                0, 22, 2
                        );
                        SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_PLING, 0.9f, 1.0f + (3 - sec) * 0.2f);
                    }
                }
                if (cageCountdownTicks <= 0) {
                    releaseCagesAndStart(server);
                } else if (tickCount % 2L == 0L) {
                    updateBossBar(server);
                }
            }
            case ACTIVE -> tickActive(server, level, isSecond);
            case ENDING -> {
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (isGhost(sp.getUUID())) {
                        maintainGhostState(sp, level);
                    } else if (sp.getY() < SkyWarsArenaBuilder.VOID_Y) {
                        sp.teleportTo(level, 0.5, SkyWarsArenaBuilder.MAIN_ISLAND_Y + 12.0, 0.5, Set.of(), 0.0f, 35.0f, true);
                    }
                }
                if (isSecond) {
                    endingSecondsRemaining--;
                    if (endingSecondsRemaining <= 0) {
                        resetToWaiting(server, true);
                    } else {
                        updateBossBar(server);
                    }
                }
            }
        }
    }

    private void keepLobbyPlayersSafe(MinecraftServer server, ServerLevel level) {
        for (ServerPlayer player : getOnlineParticipants(server)) {
            player.getFoodData().setFoodLevel(20);
            player.setHealth(player.getMaxHealth());
            player.fallDistance = 0.0;
            if (player.getY() < SkyWarsArenaBuilder.LOBBY_Y - 6) {
                Vec3 spawn = SkyWarsArenaBuilder.LOBBY_SPAWN;
                player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 30.0f, true);
            }
        }
    }

    private void tickActive(MinecraftServer server, ServerLevel level, boolean isSecond) {
        if (dropGraceTicks > 0) {
            dropGraceTicks--;
        }
        if (isSecond) {
            elapsedMatchSeconds++;
            updateBossBar(server);
        }

        // 1. Per-chest countdown timers (started individually when opened, +10s per restock, unlimited!)
        tickChestTimers(level, server);

        // 1b. Guided Slime Launch Pads (Shattered Earth)
        launchPads.tick(level, getAliveOnlinePlayers(server), SkyWarsArenaBuilder.getLaunchPads(currentMapSize), tickCount);

        // 2. Void elimination & ghost maintenance
        for (ServerPlayer player : List.copyOf(getOnlineParticipants(server))) {
            if (isGhost(player.getUUID())) {
                maintainGhostState(player, level);
                continue;
            }
            if (player.getY() < SkyWarsArenaBuilder.VOID_Y) {
                SkyPlayer sp = activePlayers.get(player.getUUID());
                ServerPlayer killer = resolveRecentAttacker(sp, server);
                eliminatePlayer(player, killer, true, server, level);
            }
        }
    }

    private void updateBossBar(MinecraftServer server) {
        switch (state) {
            case WAITING -> {
                int req = requiredReadyCount(participants.size());
                bossBar.setName(Component.literal("✦ SkyWars • " + currentMapSize.getMapName() + " ("
                        + participants.size() + "/" + currentMapSize.getMaxPlayers()
                        + ") • Ready: " + readyPlayers.size() + "/" + req + " ✦")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.BLUE);
                bossBar.setProgress(1.0f);
            }
            case STARTING -> {
                bossBar.setName(Component.literal("✦ Starting SkyWars in " + Math.max(0, countdownSeconds) + "s... ✦")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
                bossBar.setProgress(Math.clamp(countdownSeconds / 5.0f, 0.0f, 1.0f));
            }
            case CAGE_COUNTDOWN -> {
                int sec = Math.max(1, (cageCountdownTicks + 19) / 20);
                bossBar.setName(Component.literal("✦ Cages dropping in " + sec + "s! ✦")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
                bossBar.setProgress(Math.clamp(cageCountdownTicks / (float) CAGE_COUNTDOWN_TICKS, 0.0f, 1.0f));
            }
            case ACTIVE -> {
                String info = soloMode
                        ? "Solo Mode • " + formatClock(elapsedMatchSeconds)
                        : "Alive: " + countAlivePlayers() + "/" + Math.max(1, initialPlayerCount) + " • " + formatClock(elapsedMatchSeconds);
                bossBar.setName(Component.literal("✦ SkyWars • ")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                        .append(Component.literal(info).withStyle(ChatFormatting.WHITE)));
                bossBar.setColor(BossEvent.BossBarColor.BLUE);
                bossBar.setProgress(1.0f);
            }
            case ENDING -> {
                bossBar.setName(Component.literal("✦ SkyWars Complete! Resetting arena in " + Math.max(1, endingSecondsRemaining) + "s ✦")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.GREEN);
                bossBar.setProgress(1.0f);
            }
        }
    }

    // --- Elimination, Ghosts, Victory & Reset ---

    private ServerPlayer resolveRecentAttacker(SkyPlayer victim, MinecraftServer server) {
        if (victim == null || victim.lastAttacker == null) {
            return null;
        }
        if (tickCount - victim.lastAttackedTick > COMBAT_CREDIT_WINDOW_TICKS) {
            return null;
        }
        return server.getPlayerList().getPlayer(victim.lastAttacker);
    }

    private void eliminatePlayer(ServerPlayer victim, ServerPlayer killer, boolean voidDeath, MinecraftServer server, ServerLevel level) {
        SkyPlayer sp = activePlayers.get(victim.getUUID());
        if (sp == null || sp.eliminated) {
            return;
        }
        sp.eliminated = true;
        spectatorGhosts.add(victim.getUUID());
        launchPads.cancel(victim);

        if (!voidDeath) {
            dropInventoryOnDeath(victim, level);
        }

        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            SkyPlayer killerState = activePlayers.get(killer.getUUID());
            if (killerState != null) {
                killerState.kills++;
            }
            String verb = voidDeath ? " was knocked into the void by " : " was slain by ";
            broadcast(server, Component.literal(victim.getName().getString()).withStyle(ChatFormatting.RED)
                    .append(Component.literal(verb).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal("!").withStyle(ChatFormatting.GRAY)));
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.6f);
        } else {
            String verb = voidDeath ? " fell into the void!" : " was eliminated!";
            broadcast(server, Component.literal(victim.getName().getString()).withStyle(ChatFormatting.RED)
                    .append(Component.literal(verb).withStyle(ChatFormatting.GRAY)));
        }

        enterGhostMode(victim, level);
        SoundHelper.sendTitle(
                victim,
                Component.literal(soloMode ? "RUN ENDED!" : "ELIMINATED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal(soloMode
                        ? "Survived " + formatClock(elapsedMatchSeconds) + "!"
                        : "You are now spectating (Ghost Mode).").withStyle(ChatFormatting.YELLOW),
                5, 55, 10
        );
        SoundHelper.playAll(getOnlineParticipants(server), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.45f, 1.35f);

        checkVictoryOrSoloEnd(server);
        updateBossBar(server);
    }

    private static void dropInventoryOnDeath(ServerPlayer victim, ServerLevel level) {
        var inv = victim.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && HubItems.getItemId(st).isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, victim.getX(), victim.getY() + 0.5, victim.getZ(), st.copy()));
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
            ItemStack eq = victim.getItemBySlot(slot);
            if (!eq.isEmpty() && HubItems.getItemId(eq).isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, victim.getX(), victim.getY() + 0.5, victim.getZ(), eq.copy()));
                victim.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        inv.clearContent();
    }

    private void checkVictoryOrSoloEnd(MinecraftServer server) {
        if (state != State.ACTIVE && state != State.CAGE_COUNTDOWN) {
            return;
        }
        List<ServerPlayer> alive = getAliveOnlinePlayers(server);
        if (soloMode) {
            if (alive.isEmpty()) {
                state = State.ENDING;
                endingSecondsRemaining = ENDING_SECONDS_SOLO;
                broadcast(server, Component.literal("Solo SkyWars Run Complete! Survived ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(formatClock(elapsedMatchSeconds)).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal(". Returning to lobby...").withStyle(ChatFormatting.GRAY)));
            }
            return;
        }

        if (alive.size() <= 1) {
            state = State.ENDING;
            endingSecondsRemaining = ENDING_SECONDS_MULTI;
            ServerPlayer winner = alive.isEmpty() ? null : alive.getFirst();
            broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
            if (winner != null) {
                SkyPlayer ws = activePlayers.get(winner.getUUID());
                int kills = ws != null ? ws.kills : 0;
                broadcast(server, Component.literal("  VICTORY! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(winner.getName().getString()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal(" wins SkyWars (" + kills + " kills)!").withStyle(ChatFormatting.YELLOW)));
            } else {
                broadcast(server, Component.literal("  DRAW — Everyone fell!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            }
            broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

            for (ServerPlayer sp : getOnlineParticipants(server)) {
                boolean won = winner != null && winner.getUUID().equals(sp.getUUID());
                SoundHelper.sendTitle(
                        sp,
                        won ? Component.literal("VICTORY!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                : Component.literal("GAME OVER!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal(winner != null
                                ? winner.getName().getString() + " wins SkyWars!"
                                : "Draw!").withStyle(ChatFormatting.YELLOW),
                        5, 70, 15
                );
                SoundHelper.play(sp,
                        won ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP,
                        0.9f, 1.0f);
            }
        }
    }

    private void resetToWaiting(MinecraftServer server, boolean returnPlayersToLobby) {
        ServerLevel level = getLevel(server);
        if (level != null) {
            clearAllTimerHolograms(level);
            SkyWarsArenaBuilder.resetArena(level, currentMapSize);
        }
        launchPads.clearAll(server);
        chestStates.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        readyPlayers.clear();
        state = State.WAITING;
        soloMode = false;
        elapsedMatchSeconds = 0;
        dropGraceTicks = 0;

        if (returnPlayersToLobby && level != null && server != null) {
            for (ServerPlayer player : getOnlineParticipants(server)) {
                sendToWaitingLobby(player, level);
            }
        }
        updateBossBar(server);
    }

    private void enterGhostMode(ServerPlayer player, ServerLevel level) {
        player.closeContainer();
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        PlayerStateStore.resetPlayerAttributes(player);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);

        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        applyGhostEffects(player);

        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();

        player.teleportTo(level, 0.5, SkyWarsArenaBuilder.MAIN_ISLAND_Y + 18.0, 0.5, Set.of(), 0.0f, 35.0f, true);
    }

    private static void maintainGhostState(ServerPlayer player, ServerLevel level) {
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        if (!player.hasEffect(MobEffects.INVISIBILITY) || !player.hasEffect(MobEffects.WEAKNESS)) {
            applyGhostEffects(player);
        }
        player.fallDistance = 0.0;
        double limit = SkyWarsArenaBuilder.ARENA_HORIZONTAL_LIMIT + 10.0;
        if (Math.abs(player.getX()) > limit || Math.abs(player.getZ()) > limit
                || player.getY() < SkyWarsArenaBuilder.VOID_Y || player.getY() > SkyWarsArenaBuilder.LOBBY_Y + 12) {
            player.teleportTo(level, 0.5, SkyWarsArenaBuilder.MAIN_ISLAND_Y + 18.0, 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        }
    }

    private static void applyGhostEffects(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MobEffectInstance.INFINITE_DURATION, 255, false, false, false));
    }

    // --- Event Callbacks ---

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        BlockPos clicked = hit.getBlockPos();
        BlockState clickedState = player.level().getBlockState(clicked);
        ItemStack held = player.getItemInHand(hand);

        // Opening a SkyWars chest starts THAT chest's 1:00 (+10s per restock) floating timer!
        if (clickedState.is(Blocks.CHEST) && (!player.isShiftKeyDown() || held.isEmpty())) {
            triggerChestTimerIfIdle(player.level(), clicked);
            return InteractionResult.PASS;
        }

        boolean placingBlock = held.getItem() instanceof BlockItem;
        boolean placingLiquid = held.is(Items.WATER_BUCKET) || held.is(Items.LAVA_BUCKET) || held.is(Items.POWDER_SNOW_BUCKET);
        if (placingBlock || placingLiquid) {
            if (!player.isShiftKeyDown() && (clickedState.is(Blocks.ENCHANTING_TABLE)
                    || clickedState.is(Blocks.ANVIL)
                    || clickedState.is(Blocks.CRAFTING_TABLE))) {
                return InteractionResult.PASS;
            }
            BlockPos placePos = clickedState.canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
            if (!SkyWarsArenaBuilder.isWithinBuildBounds(placePos)) {
                player.sendOverlayMessage(Component.literal("You can't build outside the SkyWars arena bounds!")
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return false;
        }
        // Breaking an unopened chest also starts its restock timer so it respawns cleanly!
        if (chestStates.containsKey(pos)) {
            triggerChestTimerIfIdle(player.level(), pos);
        }
        return true;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        if (target instanceof ServerPlayer sp && isGhost(sp.getUUID())) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.ACTIVE || isGhost(victim.getUUID())) {
            return false;
        }
        if ((dropGraceTicks > 0 || launchPads.hasFallDamageImmunity(victim.getUUID(), tickCount))
                && source.is(DamageTypes.FALL)) {
            return false;
        }
        if (source.getEntity() instanceof ServerPlayer attacker) {
            if (isGhost(attacker.getUUID())) {
                return false;
            }
            if (!attacker.getUUID().equals(victim.getUUID())) {
                SkyPlayer sp = activePlayers.get(victim.getUUID());
                if (sp != null) {
                    sp.lastAttacker = attacker.getUUID();
                    sp.lastAttackedTick = tickCount;
                }
            }
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        MinecraftServer server = victim.level().getServer();
        ServerLevel level = getLevel(server);
        if (state != State.ACTIVE || isGhost(victim.getUUID()) || level == null) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        SkyPlayer sp = activePlayers.get(victim.getUUID());
        ServerPlayer attacker = (source.getEntity() instanceof ServerPlayer atk && !atk.getUUID().equals(victim.getUUID()))
                ? atk
                : resolveRecentAttacker(sp, server);
        eliminatePlayer(victim, attacker, false, server, level);
        return false;
    }

    @Override
    public void onAfterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive, MinecraftServer server) {
        if (!participants.contains(newPlayer.getUUID())) {
            return;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        bossBar.addPlayer(newPlayer);
        if (state == State.ACTIVE || state == State.CAGE_COUNTDOWN) {
            spectatorGhosts.add(newPlayer.getUUID());
            enterGhostMode(newPlayer, level);
        } else {
            sendToWaitingLobby(newPlayer, level);
        }
    }

    // --- HUD & Helpers ---

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        String phase = switch (state) {
            case WAITING -> "Waiting (" + participants.size() + "/" + currentMapSize.getMaxPlayers() + ")";
            case STARTING -> "Starting in " + Math.max(0, countdownSeconds) + "s";
            case CAGE_COUNTDOWN -> "Cages Drop (" + Math.max(1, (cageCountdownTicks + 19) / 20) + "s)";
            case ACTIVE -> (soloMode ? "Solo • " : "") + formatClock(elapsedMatchSeconds);
            case ENDING -> "Ended (" + Math.max(1, endingSecondsRemaining) + "s)";
        };

        List<String> extra;
        if (state == State.WAITING || state == State.STARTING) {
            int req = requiredReadyCount(participants.size());
            boolean r = readyPlayers.contains(viewer.getUUID());
            extra = List.of(
                    r ? "§a✔ Ready: §f" + readyPlayers.size() + "/" + req : "§e★ Ready: §f" + readyPlayers.size() + "/" + req + " §7(/ready)",
                    "§7Map: §b" + currentMapSize.getMapName() + " §8(" + currentMapSize.getDisplayName() + ")",
                    "§7Chests: §e" + currentMapSize.getExpectedTotalChestCount() + " §8(1:00 +10s)"
            );
        } else {
            SkyPlayer mine = activePlayers.get(viewer.getUUID());
            int myKills = mine != null ? mine.kills : 0;
            extra = List.of(
                    soloMode ? "§bMode: §fSolo • " + currentMapSize.getMapName() : "§aAlive: §f" + countAlivePlayers() + "/" + Math.max(1, initialPlayerCount) + " §7| §eKills: §f" + myKills,
                    "§7Map: §b" + currentMapSize.getMapName() + " §8• §f" + currentMapSize.getExpectedTotalChestCount() + " Chests",
                    "§7Open chest → §e1:00+ §7restock"
            );
        }

        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "SKYWARS",
                phase,
                "",
                0, 0, 0, 0,
                List.of(),
                extra
        );
    }

    private int countAlivePlayers() {
        int count = 0;
        for (SkyPlayer sp : activePlayers.values()) {
            if (!sp.eliminated) {
                count++;
            }
        }
        return count;
    }

    private List<ServerPlayer> getOnlineParticipants(MinecraftServer server) {
        if (server == null) {
            return List.of();
        }
        List<ServerPlayer> list = new ArrayList<>(participants.size());
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                list.add(sp);
            }
        }
        return list;
    }

    private List<ServerPlayer> getAliveOnlinePlayers(MinecraftServer server) {
        if (server == null) {
            return List.of();
        }
        List<ServerPlayer> list = new ArrayList<>();
        for (SkyPlayer sp : activePlayers.values()) {
            if (!sp.eliminated) {
                ServerPlayer player = server.getPlayerList().getPlayer(sp.uuid);
                if (player != null) {
                    list.add(player);
                }
            }
        }
        return list;
    }

    private void broadcast(MinecraftServer server, Component message) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sp.sendSystemMessage(message);
        }
    }

    private static String formatClock(int totalSeconds) {
        int m = Math.max(0, totalSeconds) / 60;
        int s = Math.max(0, totalSeconds) % 60;
        return String.format("%d:%02d", m, s);
    }
}
