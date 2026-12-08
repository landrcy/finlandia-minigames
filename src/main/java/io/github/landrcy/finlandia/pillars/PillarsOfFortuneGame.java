package io.github.landrcy.finlandia.pillars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.FireballRules;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Custom native Java <b>Pillars of Fortune</b> minigame in {@code finlandia:pillars_of_fortune}.
 *
 * <ul>
 *   <li>Up to 8 players — 8 tall indestructible Bedrock pillars over the void, 1 player per pillar</li>
 *   <li>Live BossBar at the top counting down every 1–6 seconds for a random item from EVERY item in Minecraft</li>
 *   <li>Throwable Fireballs (selective soft-block destruction, strong knockback, damages everyone) and
 *       Bridge Eggs (builds a 2-wide wool bridge in mid-air) in the pool at 3&times; normal weight</li>
 *   <li>Last-one-standing PvP with Adventure Ghost Mode AND full Solo Mode support</li>
 * </ul>
 */
public final class PillarsOfFortuneGame implements FinlandiaGame {

    public enum State {
        WAITING,
        STARTING,
        CAGE_COUNTDOWN,
        ACTIVE,
        ENDING
    }

    private static final class PillarPlayer {
        final UUID uuid;
        final int pillarIndex;
        boolean eliminated = false;
        UUID lastAttacker = null;
        long lastAttackedTick = -1000L;

        PillarPlayer(UUID uuid, int pillarIndex) {
            this.uuid = uuid;
            this.pillarIndex = pillarIndex;
        }
    }

    private static final class TrackedBridgeEgg {
        final UUID entityUuid;
        final UUID ownerUuid;
        final DyeColor woolColor;
        int ticksLived = 0;

        TrackedBridgeEgg(UUID entityUuid, UUID ownerUuid, DyeColor woolColor) {
            this.entityUuid = entityUuid;
            this.ownerUuid = ownerUuid;
            this.woolColor = woolColor;
        }
    }

    public static final int MAX_PLAYERS = PillarsArenaBuilder.MAX_PLAYERS;
    public static final int ITEM_INTERVAL_MIN_SECONDS = 1;
    public static final int ITEM_INTERVAL_MAX_SECONDS = 6;
    public static final int ITEM_INTERVAL_MIN_TICKS = ITEM_INTERVAL_MIN_SECONDS * 20;
    public static final int ITEM_INTERVAL_MAX_TICKS = ITEM_INTERVAL_MAX_SECONDS * 20;
    private static final int CAGE_COUNTDOWN_TICKS = 3 * 20;
    private static final int ENDING_SECONDS_MULTI = 6;
    private static final int ENDING_SECONDS_SOLO = 4;
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;
    private static final long FIREBALL_COOLDOWN_TICKS = 8L;
    private static final long BRIDGE_EGG_COOLDOWN_TICKS = 6L;
    private static final int BRIDGE_EGG_MAX_TICKS = 36;

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, PillarPlayer> activePlayers = new LinkedHashMap<>();
    private final Set<UUID> spectatorGhosts = new HashSet<>();
    private final Map<UUID, Long> lastFireballTick = new HashMap<>();
    private final Map<UUID, Long> lastBridgeEggTick = new HashMap<>();
    private final List<TrackedBridgeEgg> trackedBridgeEggs = new ArrayList<>();
    private final Set<BlockPos> placedBlocks = new HashSet<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("✦ Pillars of Fortune • Waiting (0/8) ✦").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private State state = State.WAITING;
    private boolean arenaBuilt = false;
    private boolean soloMode = false;
    private long tickCount = 0L;
    private int countdownSeconds = 5;
    private int cageCountdownTicks = 0;
    private int currentWaveIntervalTicks = ITEM_INTERVAL_MAX_TICKS;
    private int ticksUntilNextItem = ITEM_INTERVAL_MAX_TICKS;
    private int elapsedMatchSeconds = 0;
    private int itemsDistributed = 0;
    private int endingSecondsRemaining = 0;
    private int initialPlayerCount = 0;

    public PillarsOfFortuneGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    /** Rolls the next random-item interval cleanly between 1 and 6 seconds (20–120 ticks). */
    public static int rollNextItemIntervalTicks(RandomSource rng) {
        int seconds = ITEM_INTERVAL_MIN_SECONDS + rng.nextInt(ITEM_INTERVAL_MAX_SECONDS - ITEM_INTERVAL_MIN_SECONDS + 1);
        return seconds * 20;
    }

    /** Exact ceiling of two-thirds: 1->1 (Solo ready!), 2->2, 3->2, 4->3, 6->4, 8->6. */
    public static int requiredReadyCount(int totalPlayers) {
        if (totalPlayers <= 0) {
            return 1;
        }
        return (2 * totalPlayers + 2) / 3;
    }

    public State getState() {
        return state;
    }

    public boolean isSoloMode() {
        return soloMode;
    }

    public int getTicksUntilNextItem() {
        return ticksUntilNextItem;
    }

    public int getItemsDistributed() {
        return itemsDistributed;
    }

    public boolean isGhost(UUID uuid) {
        if (spectatorGhosts.contains(uuid)) {
            return true;
        }
        PillarPlayer pp = activePlayers.get(uuid);
        return pp != null && pp.eliminated;
    }

    @Override
    public String id() {
        return "pillars";
    }

    @Override
    public String displayName() {
        return "Pillars of Fortune";
    }

    @Override
    public String shortDescription() {
        return "8 Bedrock pillars over the void • Random item every 1–6s!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Up to 8 players — 1 player on each tall Bedrock pillar",
                "BossBar timer: EVERY item in Minecraft every 1–6 seconds!",
                "3x Fireballs (knockback + soft-block blast) & Bridge Eggs!",
                "Last one standing wins — or play Solo anytime!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.BEDROCK;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case WAITING -> "Waiting (" + participants.size() + "/" + MAX_PLAYERS + ")";
            case STARTING -> "Starting (" + countdownSeconds + "s)";
            case CAGE_COUNTDOWN -> "Dropping Cages...";
            case ACTIVE -> soloMode
                    ? "Solo (" + ((ticksUntilNextItem + 19) / 20) + "s)"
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
        return server.getLevel(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
    }

    private void ensureBuilt(ServerLevel level) {
        if (!arenaBuilt && level != null) {
            PillarsArenaBuilder.ensureLobbyAndPillarsBuilt(level);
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
            player.sendSystemMessage(Component.literal("Dimension finlandia:pillars_of_fortune is unavailable.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ensureBuilt(level);

        if (participants.contains(player.getUUID())) {
            return true;
        }
        if ((state == State.WAITING || state == State.STARTING) && participants.size() >= MAX_PLAYERS) {
            player.sendSystemMessage(Component.literal("Pillars of Fortune is full (" + MAX_PLAYERS + "/" + MAX_PLAYERS + " players)!")
                    .withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return false;
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        bossBar.addPlayer(player);

        // Pre-warm 3x3 chunks around spawn so the client never stalls on "Loading terrain..."
        int scx = BlockPos.containing(PillarsArenaBuilder.LOBBY_SPAWN).getX() >> 4;
        int scz = BlockPos.containing(PillarsArenaBuilder.LOBBY_SPAWN).getZ() >> 4;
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
                    .append(Component.literal("Pillars of Fortune").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                    .append(Component.literal(" as a Spectator! You'll join automatically next round.").withStyle(ChatFormatting.GRAY)));
        } else {
            PillarsArenaBuilder.buildWaitingLobby(level);
            sendToWaitingLobby(player, level);
            broadcast(server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(" joined Pillars of Fortune! ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + participants.size() + "/" + MAX_PLAYERS + ")").withStyle(ChatFormatting.AQUA)));
            player.sendSystemMessage(Component.literal("Right-click ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" (or run ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("/ready").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(") to start — Solo or up to 8 players!").withStyle(ChatFormatting.GRAY)));
        }

        updateBossBar(server);
        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        return true;
    }

    private void sendToWaitingLobby(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 spawn = PillarsArenaBuilder.LOBBY_SPAWN;
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 25.0f, true);
        giveLobbyHotbar(player, readyPlayers.contains(player.getUUID()));
    }

    private static void giveLobbyHotbar(ServerPlayer player, boolean isReady) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, HubItems.createReadyStar(isReady));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private static void applyDimensionRespawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig cfg = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(
                        FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION,
                        BlockPos.containing(PillarsArenaBuilder.LOBBY_SPAWN),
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
        lastFireballTick.remove(id);
        lastBridgeEggTick.remove(id);
        bossBar.removePlayer(player);

        PillarPlayer pp = activePlayers.remove(id);
        boolean wasAlive = pp != null && !pp.eliminated;

        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.removeAllEffects();

        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }

        if (!silent) {
            player.sendSystemMessage(Component.literal("Left Pillars of Fortune.").withStyle(ChatFormatting.YELLOW));
        }

        if (participants.isEmpty()) {
            resetToWaiting(server, false);
            return;
        }

        if (state == State.STARTING && readyPlayers.size() < requiredReadyCount(participants.size())) {
            state = State.WAITING;
            broadcast(server, Component.literal("Countdown cancelled — waiting for players to ready up.")
                    .withStyle(ChatFormatting.YELLOW));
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
            player.sendSystemMessage(Component.literal("A Pillars of Fortune match is already in progress!")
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

        if (state == State.WAITING && ready >= req) {
            state = State.STARTING;
            countdownSeconds = (total == 1 || ready >= total) ? 3 : 5;
            broadcast(server, Component.literal(total == 1
                    ? "Starting Pillars of Fortune in SOLO MODE (" + countdownSeconds + "s)!"
                    : "Enough players ready (" + ready + "/" + total + ")! Launching in " + countdownSeconds + "s!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (state == State.STARTING && ready < req) {
            state = State.WAITING;
            broadcast(server, Component.literal("Countdown cancelled — need " + req + " ready players.")
                    .withStyle(ChatFormatting.YELLOW));
        }
        updateBossBar(server);
        return true;
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        return toggleReady(starter, server);
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("Pillars of Fortune: 8 Bedrock Pillars • Random Item every 1–6s • Solo or up to 8 players!")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public void forceStop(MinecraftServer server) {
        ServerLevel level = server != null ? getLevel(server) : null;
        for (ServerPlayer player : getOnlineParticipants(server)) {
            bossBar.removePlayer(player);
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.removeAllEffects();
            sharedStates.restore(player, server);
        }
        bossBar.removeAllPlayers();
        participants.clear();
        readyPlayers.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        lastFireballTick.clear();
        trackedBridgeEggs.clear();
        if (level != null && arenaBuilt) {
            PillarsArenaBuilder.resetArena(level, placedBlocks);
        }
        placedBlocks.clear();
        state = State.WAITING;
        soloMode = false;
        itemsDistributed = 0;
        elapsedMatchSeconds = 0;
        currentWaveIntervalTicks = ITEM_INTERVAL_MAX_TICKS;
        ticksUntilNextItem = ITEM_INTERVAL_MAX_TICKS;
    }

    public boolean adminForceStart(MinecraftServer server) {
        if (state != State.WAITING || participants.isEmpty()) {
            return false;
        }
        beginPillarCountdown(server);
        return true;
    }

    public boolean adminDropRandomItemNow(MinecraftServer server, int count) {
        if (state != State.ACTIVE) {
            return false;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return false;
        }
        int drops = Math.max(1, Math.min(10, count));
        for (int i = 0; i < drops; i++) {
            distributeRandomItemWave(server, level, false);
        }
        return true;
    }

    public void adminResetMatch(MinecraftServer server) {
        resetToWaiting(server, true);
    }

    // --- Match Lifecycle ---

    private void beginPillarCountdown(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            resetToWaiting(server, false);
            return;
        }

        // Clean any leftover builds, remove waiting lobby deck, ensure all 8 Bedrock pillars are pristine
        PillarsArenaBuilder.resetArena(level, placedBlocks);
        placedBlocks.clear();
        PillarsArenaBuilder.clearWaitingLobby(level);
        trackedBridgeEggs.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        lastFireballTick.clear();
        readyPlayers.clear();

        int count = Math.min(online.size(), MAX_PLAYERS);
        soloMode = (count == 1);
        initialPlayerCount = count;
        itemsDistributed = 0;
        elapsedMatchSeconds = 0;
        currentWaveIntervalTicks = rollNextItemIntervalTicks(level.getRandom());
        ticksUntilNextItem = currentWaveIntervalTicks;
        cageCountdownTicks = CAGE_COUNTDOWN_TICKS;
        state = State.CAGE_COUNTDOWN;

        for (int i = 0; i < count; i++) {
            ServerPlayer sp = online.get(i);
            int pillarIdx = PillarsArenaBuilder.SPAWN_ASSIGNMENT_ORDER[i];
            activePlayers.put(sp.getUUID(), new PillarPlayer(sp.getUUID(), pillarIdx));
            PillarsArenaBuilder.buildStartCage(level, pillarIdx);

            sharedStates.prepareClean(sp, GameType.SURVIVAL);
            sp.getAbilities().mayfly = false;
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();

            Vec3 spawn = PillarsArenaBuilder.getPillarSpawnPos(pillarIdx);
            float yaw = PillarsArenaBuilder.getPillarSpawnYaw(pillarIdx);
            sp.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), yaw, 0.0f, true);
            SoundHelper.sendTitle(
                    sp,
                    Component.literal("PILLARS OF FORTUNE").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                    Component.literal(soloMode
                            ? "Solo Mode • Cages drop in 3s!"
                            : count + " Players • Last One Standing Wins!").withStyle(ChatFormatting.YELLOW),
                    5, 35, 5
            );
            SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.9f, 1.2f);
        }

        // Any overflow players beyond 8 spectate cleanly
        for (int i = count; i < online.size(); i++) {
            ServerPlayer spec = online.get(i);
            spectatorGhosts.add(spec.getUUID());
            enterGhostMode(spec, level);
        }
        updateBossBar(server);
    }

    private void releaseCagesAndStart(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        for (int i = 0; i < MAX_PLAYERS; i++) {
            PillarsArenaBuilder.clearStartCage(level, i);
        }

        state = State.ACTIVE;
        currentWaveIntervalTicks = rollNextItemIntervalTicks(level.getRandom());
        ticksUntilNextItem = currentWaveIntervalTicks;
        elapsedMatchSeconds = 0;

        // Give every alive player their starter random item immediately on GO!
        distributeRandomItemWave(server, level, true);

        for (ServerPlayer sp : getAliveOnlinePlayers(server)) {
            SoundHelper.sendTitle(
                    sp,
                    Component.literal("GO!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Component.literal(soloMode
                            ? "Solo Mode • Random item every 1–6 seconds!"
                            : "Knock everyone off their pillars • Item every 1–6s!").withStyle(ChatFormatting.AQUA),
                    0, 35, 10
            );
            SoundHelper.play(sp, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.15f);
        }

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.LIGHT_PURPLE));
        broadcast(server, Component.literal("  PILLARS OF FORTUNE" + (soloMode ? " (SOLO MODE)" : "")).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  Random item from ALL of Minecraft every 1–6s!").withStyle(ChatFormatting.YELLOW));
        broadcast(server, Component.literal("  Watch for 3x Fireballs & Bridge Eggs!").withStyle(ChatFormatting.AQUA));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.LIGHT_PURPLE));
        updateBossBar(server);
    }

    private void distributeRandomItemWave(MinecraftServer server, ServerLevel level, boolean isOpeningDrop) {
        itemsDistributed++;
        for (ServerPlayer player : getAliveOnlinePlayers(server)) {
            ItemStack item = PillarsLootPool.rollRandomItem(level.getRandom(), server.registryAccess());
            giveOrDrop(player, item);

            boolean special = PillarsLootPool.isFireballItem(item) || PillarsLootPool.isBridgeEggItem(item);
            Component itemName = item.getHoverName();
            player.sendOverlayMessage(Component.literal("✦ " + (isOpeningDrop ? "Starter Item: " : "Random Item: "))
                    .withStyle(special ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                    .append(itemName.copy().withStyle(special ? ChatFormatting.YELLOW : ChatFormatting.WHITE)));
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, special ? 1.55f : 1.15f);
        }
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.level().addFreshEntity(new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack));
        }
        player.containerMenu.broadcastChanges();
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
                        beginPillarCountdown(server);
                    } else {
                        for (ServerPlayer sp : getOnlineParticipants(server)) {
                            SoundHelper.sendTitle(
                                    sp,
                                    Component.literal(String.valueOf(countdownSeconds))
                                            .withStyle(countdownSeconds <= 3 ? ChatFormatting.RED : ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                    Component.literal(participants.size() == 1 ? "Launching Solo Mode..." : "Teleporting to Bedrock Pillars...")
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
                // Keep players safely atop their pillars during the 3-second glass cage freeze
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
                                Component.literal("Get ready!").withStyle(ChatFormatting.YELLOW),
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
                    } else if (sp.getY() < PillarsArenaBuilder.VOID_Y) {
                        sp.teleportTo(level, 0.5, PillarsArenaBuilder.PILLAR_TOP_Y + 12.0, 0.5, Set.of(), 0.0f, 35.0f, true);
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
            if (player.getY() < PillarsArenaBuilder.LOBBY_Y - 6) {
                Vec3 spawn = PillarsArenaBuilder.LOBBY_SPAWN;
                player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 25.0f, true);
            }
        }
    }

    private void tickActive(MinecraftServer server, ServerLevel level, boolean isSecond) {
        if (isSecond) {
            elapsedMatchSeconds++;
        }

        // 1. 1–6 second random item timer & BossBar
        ticksUntilNextItem--;
        if (ticksUntilNextItem <= 0) {
            distributeRandomItemWave(server, level, false);
            currentWaveIntervalTicks = rollNextItemIntervalTicks(level.getRandom());
            ticksUntilNextItem = currentWaveIntervalTicks;
        }
        if (tickCount % 2L == 0L) {
            updateBossBar(server);
        }

        // 2. Tick active Bridge Eggs (lay 2-wide wool bridges mid-air behind each egg!)
        tickBridgeEggs(level);

        // 3. Void checks & ghost maintenance
        for (ServerPlayer player : List.copyOf(getOnlineParticipants(server))) {
            if (isGhost(player.getUUID())) {
                maintainGhostState(player, level);
                continue;
            }
            if (player.getY() < PillarsArenaBuilder.VOID_Y) {
                PillarPlayer pp = activePlayers.get(player.getUUID());
                ServerPlayer killer = resolveRecentAttacker(pp, server);
                eliminatePlayer(player, killer, true, server, level);
            }
        }
    }

    private void tickBridgeEggs(ServerLevel level) {
        if (trackedBridgeEggs.isEmpty()) {
            return;
        }
        Iterator<TrackedBridgeEgg> it = trackedBridgeEggs.iterator();
        while (it.hasNext()) {
            TrackedBridgeEgg tracked = it.next();
            Entity entity = level.getEntity(tracked.entityUuid);
            if (!(entity instanceof ThrownEgg egg) || !egg.isAlive() || egg.isRemoved()) {
                it.remove();
                continue;
            }
            tracked.ticksLived++;
            if (tracked.ticksLived > BRIDGE_EGG_MAX_TICKS
                    || egg.getY() < PillarsArenaBuilder.VOID_Y
                    || Math.abs(egg.getX()) > PillarsArenaBuilder.ARENA_HORIZONTAL_LIMIT
                    || Math.abs(egg.getZ()) > PillarsArenaBuilder.ARENA_HORIZONTAL_LIMIT) {
                egg.discard();
                it.remove();
                continue;
            }
            if (tracked.ticksLived >= 2) {
                Vec3 vel = egg.getDeltaMovement();
                BlockPos base = BlockPos.containing(egg.getX(), egg.getY() - 1.6, egg.getZ());
                int sideX = Math.abs(vel.x) >= Math.abs(vel.z) ? 0 : 1;
                int sideZ = sideX == 0 ? 1 : 0;
                BlockState wool = Blocks.WOOL.pick(tracked.woolColor).defaultBlockState();

                boolean placedAny = false;
                for (int s = 0; s <= 1; s++) {
                    BlockPos bp = base.offset(sideX * s, 0, sideZ * s);
                    if (PillarsArenaBuilder.isWithinBuildBounds(bp)
                            && !PillarsArenaBuilder.isProtectedPillarBlock(bp)
                            && level.getBlockState(bp).isAir()) {
                        level.setBlock(bp, wool, Block.UPDATE_ALL);
                        placedBlocks.add(bp.immutable());
                        placedAny = true;
                    }
                }
                if (placedAny) {
                    level.sendParticles(ParticleTypes.CLOUD,
                            base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5,
                            2, 0.25, 0.1, 0.25, 0.01);
                    if ((tracked.ticksLived % 2) == 0) {
                        level.playSound(null, base, SoundEvents.WOOL_PLACE,
                                net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.25f);
                    }
                }
            }
        }
    }

    private void updateBossBar(MinecraftServer server) {
        switch (state) {
            case WAITING -> {
                int req = requiredReadyCount(participants.size());
                bossBar.setName(Component.literal("✦ Pillars of Fortune • Waiting (" + participants.size() + "/" + MAX_PLAYERS
                        + ") • Ready: " + readyPlayers.size() + "/" + req + " ✦")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.BLUE);
                bossBar.setProgress(1.0f);
            }
            case STARTING -> {
                bossBar.setName(Component.literal("✦ Starting Pillars of Fortune in " + Math.max(0, countdownSeconds) + "s... ✦")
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
                int secs = Math.max(0, (ticksUntilNextItem + 19) / 20);
                int denom = Math.max(1, currentWaveIntervalTicks);
                float progress = Math.clamp(ticksUntilNextItem / (float) denom, 0.0f, 1.0f);
                String rightSide = soloMode
                        ? "Solo Mode • Drops: " + itemsDistributed
                        : "Alive: " + countAlivePlayers() + "/" + Math.max(1, initialPlayerCount);
                bossBar.setName(Component.literal("✦ Next Random Item: ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(secs + "s").withStyle(secs <= 3 ? ChatFormatting.YELLOW : ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal(" ✦  |  ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(rightSide).withStyle(ChatFormatting.WHITE)));
                bossBar.setColor(ticksUntilNextItem >= denom - 20
                        ? BossEvent.BossBarColor.GREEN
                        : (secs <= 3 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE));
                bossBar.setProgress(progress);
            }
            case ENDING -> {
                bossBar.setName(Component.literal("✦ Match Complete! Resetting arena in " + Math.max(1, endingSecondsRemaining) + "s ✦")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.GREEN);
                bossBar.setProgress(1.0f);
            }
        }
    }

    // --- Fireball & Bridge Egg Projectiles ---

    private InteractionResult launchFireball(ServerPlayer player, InteractionHand hand) {
        long last = lastFireballTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - last < FIREBALL_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastFireballTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = player.level();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.4));
        LargeFireball fireball = new LargeFireball(level, player, look.scale(1.25), 0) {
            @Override
            public void tick() {
                super.tick();
                if (!this.level().isClientSide() && this.tickCount > 200) {
                    this.discard();
                }
            }

            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == player && this.tickCount <= 3) {
                    return false;
                }
                if (target instanceof ServerPlayer sp && isGhost(sp.getUUID())) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled exclusively by onHit() below for controlled blast & knockback
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    if (hitResult instanceof EntityHitResult ehr && ehr.getEntity() == player && this.tickCount <= 3) {
                        return;
                    }
                    detonatePillarsFireball((ServerLevel) this.level(), this.position(), player);
                    this.discard();
                }
            }
        };
        fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        fireball.setDeltaMovement(look.scale(1.25));
        fireball.addTag("finlandia_pof_entity");
        level.addFreshEntity(fireball);
        SoundHelper.play(player, SoundEvents.GHAST_SHOOT, 0.9f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    /**
     * Controlled Pillars of Fortune Fireball blast:
     * breaks ONLY soft/fragile blocks (wool/wood/dirt/leaves/sand — NEVER Bedrock, Stone, Cobble,
     * Terracotta, End Stone, Obsidian), deals explosion damage to EVERYONE in radius (including self),
     * and applies strong synced knockback AFTER damage.
     */
    public void detonatePillarsFireball(ServerLevel level, Vec3 origin, ServerPlayer shooter) {
        double blockRadius = 2.6;
        double entityRadius = 4.6;
        double maxDamage = 6.0;

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, origin.x, origin.y, origin.z, 1, 0, 0, 0, 0);
        SoundHelper.playAll(getOnlineParticipants(level.getServer()), SoundEvents.GENERIC_EXPLODE, 0.9f, 1.0f);

        // 1. Selective soft-block destruction (spares Bedrock, Stone, End Stone, Terracotta, Obsidian, etc.)
        int r = (int) Math.ceil(blockRadius);
        BlockPos center = BlockPos.containing(origin);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    if (Vec3.atCenterOf(bp).distanceToSqr(origin) > blockRadius * blockRadius) {
                        continue;
                    }
                    if (PillarsArenaBuilder.isProtectedPillarBlock(bp)) {
                        continue;
                    }
                    BlockState bs = level.getBlockState(bp);
                    if (FireballRules.isFireballDestructible(bs, false)) {
                        level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        placedBlocks.remove(bp);
                    }
                }
            }
        }

        // 2. Explosion damage + strong synced knockback to EVERYONE (self, other players, and mobs!)
        AABB box = new AABB(
                origin.x - entityRadius, origin.y - entityRadius, origin.z - entityRadius,
                origin.x + entityRadius, origin.y + entityRadius, origin.z + entityRadius
        );
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);
        for (LivingEntity victim : victims) {
            if (victim instanceof ServerPlayer sp) {
                if (!participants.contains(sp.getUUID()) || isGhost(sp.getUUID())) {
                    continue;
                }
            }
            double dist = victim.position().distanceTo(origin);
            if (dist > entityRadius) {
                continue;
            }
            double falloff = Math.max(0.0, 1.0 - (dist / entityRadius));
            float dmg = (float) Math.max(1.5, maxDamage * (0.35 + 0.65 * falloff));

            if (victim instanceof ServerPlayer sp && shooter != null && !shooter.getUUID().equals(sp.getUUID())) {
                PillarPlayer pp = activePlayers.get(sp.getUUID());
                if (pp != null) {
                    pp.lastAttacker = shooter.getUUID();
                    pp.lastAttackedTick = tickCount;
                }
            }

            DamageSource ds = (shooter != null && victim != shooter)
                    ? level.damageSources().explosion(shooter, shooter)
                    : level.damageSources().explosion(null, null);
            victim.hurtServer(level, ds, dmg);

            // Apply Fireball knockback AFTER hurtServer so vanilla hit-knockback never overwrites our launch!
            if (victim.isAlive() && (!(victim instanceof ServerPlayer sp) || !isGhost(sp.getUUID()))) {
                FireballRules.applyFireballKnockback(victim, origin, entityRadius, 1.45, 0.95);
            }
        }
    }

    private InteractionResult launchBridgeEgg(ServerPlayer player, InteractionHand hand) {
        long last = lastBridgeEggTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - last < BRIDGE_EGG_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastBridgeEggTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = player.level();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }

        PillarPlayer pp = activePlayers.get(player.getUUID());
        DyeColor woolColor = pp != null ? PillarsArenaBuilder.getPillarColor(pp.pillarIndex) : DyeColor.WHITE;

        ThrownEgg egg = new ThrownEgg(level, player, new ItemStack(Items.EGG)) {
            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    // Never hatch random chickens on bridge egg impact
                    this.discard();
                }
            }
        };
        egg.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.35f, 0.4f);
        egg.addTag("finlandia_pof_entity");
        level.addFreshEntity(egg);
        trackedBridgeEggs.add(new TrackedBridgeEgg(egg.getUUID(), player.getUUID(), woolColor));
        SoundHelper.play(player, SoundEvents.EGG_THROW, 0.9f, 1.2f);
        return InteractionResult.SUCCESS;
    }

    // --- Elimination, Ghosts, Victory & Reset ---

    private ServerPlayer resolveRecentAttacker(PillarPlayer victim, MinecraftServer server) {
        if (victim == null || victim.lastAttacker == null) {
            return null;
        }
        if (tickCount - victim.lastAttackedTick > COMBAT_CREDIT_WINDOW_TICKS) {
            return null;
        }
        return server.getPlayerList().getPlayer(victim.lastAttacker);
    }

    private void eliminatePlayer(ServerPlayer victim, ServerPlayer killer, boolean voidDeath, MinecraftServer server, ServerLevel level) {
        PillarPlayer pp = activePlayers.get(victim.getUUID());
        if (pp == null || pp.eliminated) {
            return;
        }
        pp.eliminated = true;
        spectatorGhosts.add(victim.getUUID());

        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            String verb = voidDeath ? " was knocked into the void by " : " was eliminated by ";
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
                        ? "Survived " + formatClock(elapsedMatchSeconds) + " • " + itemsDistributed + " random item(s)!"
                        : "You are now spectating (Ghost Mode).").withStyle(ChatFormatting.YELLOW),
                5, 55, 10
        );
        SoundHelper.playAll(getOnlineParticipants(server), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.45f, 1.35f);

        checkVictoryOrSoloEnd(server);
        updateBossBar(server);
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
                broadcast(server, Component.literal("Solo Run Complete! Survived ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(formatClock(elapsedMatchSeconds)).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal(" (" + itemsDistributed + " random item waves). Returning to lobby...")
                                .withStyle(ChatFormatting.GRAY)));
            }
            return;
        }

        if (alive.size() <= 1) {
            state = State.ENDING;
            endingSecondsRemaining = ENDING_SECONDS_MULTI;
            ServerPlayer winner = alive.isEmpty() ? null : alive.getFirst();
            broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
            if (winner != null) {
                broadcast(server, Component.literal("  VICTORY! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(winner.getName().getString()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                        .append(Component.literal(" is the LAST ONE STANDING!").withStyle(ChatFormatting.YELLOW)));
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
                                ? winner.getName().getString() + " wins Pillars of Fortune!"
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
        ServerLevel level = server != null ? getLevel(server) : null;
        if (level != null) {
            PillarsArenaBuilder.resetArena(level, placedBlocks);
        }
        placedBlocks.clear();
        trackedBridgeEggs.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        readyPlayers.clear();
        lastFireballTick.clear();
        state = State.WAITING;
        soloMode = false;
        elapsedMatchSeconds = 0;
        itemsDistributed = 0;
        currentWaveIntervalTicks = ITEM_INTERVAL_MAX_TICKS;
        ticksUntilNextItem = ITEM_INTERVAL_MAX_TICKS;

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

        player.teleportTo(level, 0.5, PillarsArenaBuilder.PILLAR_TOP_Y + 14.0, 0.5, Set.of(), 0.0f, 35.0f, true);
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
        double limit = PillarsArenaBuilder.ARENA_HORIZONTAL_LIMIT + 6.0;
        if (Math.abs(player.getX()) > limit || Math.abs(player.getZ()) > limit
                || player.getY() < PillarsArenaBuilder.VOID_Y || player.getY() > PillarsArenaBuilder.LOBBY_Y + 12) {
            player.teleportTo(level, 0.5, PillarsArenaBuilder.PILLAR_TOP_Y + 14.0, 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        }
    }

    private static void applyGhostEffects(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MobEffectInstance.INFINITE_DURATION, 255, false, false, false));
    }

    // --- Event Callbacks ---

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (PillarsLootPool.isFireballItem(held)) {
            return launchFireball(player, hand);
        }
        if (PillarsLootPool.isBridgeEggItem(held)) {
            return launchBridgeEgg(player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        if (PillarsLootPool.isFireballItem(held)) {
            return launchFireball(player, hand);
        }
        if (PillarsLootPool.isBridgeEggItem(held)) {
            return launchBridgeEgg(player, hand);
        }

        boolean placingBlock = held.getItem() instanceof BlockItem;
        boolean placingLiquid = held.is(Items.WATER_BUCKET) || held.is(Items.LAVA_BUCKET) || held.is(Items.POWDER_SNOW_BUCKET);
        if (placingBlock || placingLiquid) {
            BlockPos clicked = hit.getBlockPos();
            BlockState clickedState = player.level().getBlockState(clicked);
            BlockPos placePos = clickedState.canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
            if (!PillarsArenaBuilder.isWithinBuildBounds(placePos)) {
                player.sendOverlayMessage(Component.literal("You can't build outside the arena bounds!").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            placedBlocks.add(placePos.immutable());
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return false;
        }
        if (PillarsArenaBuilder.isProtectedPillarBlock(pos)) {
            player.sendOverlayMessage(Component.literal("Bedrock pillars cannot be broken!").withStyle(ChatFormatting.RED));
            return false;
        }
        placedBlocks.remove(pos);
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
        if (source.getEntity() instanceof ServerPlayer attacker) {
            if (isGhost(attacker.getUUID())) {
                return false;
            }
            if (!attacker.getUUID().equals(victim.getUUID())) {
                PillarPlayer pp = activePlayers.get(victim.getUUID());
                if (pp != null) {
                    pp.lastAttacker = attacker.getUUID();
                    pp.lastAttackedTick = tickCount;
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
        PillarPlayer pp = activePlayers.get(victim.getUUID());
        ServerPlayer attacker = (source.getEntity() instanceof ServerPlayer sp && !sp.getUUID().equals(victim.getUUID()))
                ? sp
                : resolveRecentAttacker(pp, server);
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
            case WAITING -> "Waiting (" + participants.size() + "/" + MAX_PLAYERS + ")";
            case STARTING -> "Starting in " + Math.max(0, countdownSeconds) + "s";
            case CAGE_COUNTDOWN -> "Cages Drop (" + Math.max(1, (cageCountdownTicks + 19) / 20) + "s)";
            case ACTIVE -> (soloMode ? "Solo • " : "") + formatClock(elapsedMatchSeconds);
            case ENDING -> "Ended (" + Math.max(1, endingSecondsRemaining) + "s)";
        };
        int nextSecs = Math.max(0, (ticksUntilNextItem + 19) / 20);
        String nextEvent = state == State.ACTIVE ? "Next Item in " + nextSecs + "s" : "";

        List<String> extra;
        if (state == State.WAITING || state == State.STARTING) {
            int req = requiredReadyCount(participants.size());
            boolean r = readyPlayers.contains(viewer.getUUID());
            extra = List.of(
                    r ? "§a✔ Ready: §f" + readyPlayers.size() + "/" + req : "§e★ Ready: §f" + readyPlayers.size() + "/" + req + " §7(/ready)",
                    "§7Pillars: §d8 Bedrock Pillars",
                    "§7Mode: §bSolo or up to 8 Players"
            );
        } else {
            extra = List.of(
                    soloMode ? "§bMode: §fSolo Survival" : "§aAlive: §f" + countAlivePlayers() + "/" + Math.max(1, initialPlayerCount),
                    "§dItem Drops: §f" + itemsDistributed,
                    "§73x §6Fireballs §7& §bBridge Eggs"
            );
        }

        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "PILLARS OF FORTUNE",
                phase,
                nextEvent,
                0, 0, 0, 0,
                List.of(),
                extra
        );
    }

    private int countAlivePlayers() {
        int count = 0;
        for (PillarPlayer pp : activePlayers.values()) {
            if (!pp.eliminated) {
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
        for (PillarPlayer pp : activePlayers.values()) {
            if (!pp.eliminated) {
                ServerPlayer sp = server.getPlayerList().getPlayer(pp.uuid);
                if (sp != null) {
                    list.add(sp);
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
