package io.github.landrcy.finlandia.tntfall;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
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
 * Custom native Java <b>TNT Fall</b> minigame in {@code finlandia:tnt_fall}:
 * <ul>
 *   <li>Multi-layered pure-floating gravity-block islands (Desert Dunes 4P, Volcanic Ash 8P, Rainbow Powder 12P)
 *       with &gt;97% unsupported sand/gravel/powder over open air and only minimal fragile chest pins</li>
 *   <li>Leaves are the ONLY bridging block — every placed leaf decays cleanly after 8–10 seconds
 *       with progressive crack animation &amp; particle warnings</li>
 *   <li>Auto-lit TNT (2.0s snappy fuse) + ALL 8 custom explosive items (Throwable TNT, Cluster TNT,
 *       Launch/Bouncy TNT, TNT Bow, Mega Nuke TNT, Black-Hole TNT, TNT Landmine, TNT Rain Airstrike)</li>
 *   <li>Blasts trigger wide seismic shockwaves, fling massive {@link FallingBlockEntity} avalanches,
 *       smash straight through lower decks, and keep reduced 50% self-damage (max 0.75♥ for Launch TNT!)</li>
 *   <li>Early Rim Tremors (10s) + 60s Chest Refill + Escalating Island Collapse (35s Phase 1, 90s Phase 2)</li>
 * </ul>
 */
public final class TntFallGame implements FinlandiaGame {

    public enum State {
        WAITING,
        STARTING,
        CAGE_COUNTDOWN,
        ACTIVE,
        ENDING
    }

    public enum TntType {
        NORMAL(40, 3.6, 6.0, 10.0f, 1.45, 22, 0.50f),
        THROWABLE(36, 3.2, 5.5, 9.0f, 1.40, 18, 0.50f),
        CLUSTER(40, 3.4, 5.8, 8.5f, 1.35, 20, 0.50f),
        CLUSTER_MINI(22, 2.4, 4.4, 6.0f, 1.05, 12, 0.50f),
        LAUNCH(24, 2.6, 3.8, 5.5f, 2.25, 12, 0.15f),
        TNT_ARROW(0, 2.6, 4.6, 6.5f, 1.25, 14, 0.45f),
        NUKE(60, 7.5, 11.5, 16.0f, 2.40, 46, 0.50f),
        BLACK_HOLE(50, 5.2, 8.2, 11.0f, 2.35, 38, 0.50f),
        LANDMINE(0, 3.6, 6.2, 10.5f, 1.55, 22, 0.50f),
        AIRSTRIKE_BOMB(28, 3.2, 5.4, 8.5f, 1.35, 16, 0.50f),
        TNT_SWORD(0, 2.2, 4.0, 4.5f, 1.20, 10, 0.0f),
        EXPLOSIVE_MACE(0, 2.8, 5.0, 5.5f, 1.40, 14, 0.0f);

        public final int fuseTicks;
        public final double blastRadius;
        public final double supportRadius;
        public final float maxDamage;
        public final double knockback;
        public final int flingBlocks;
        public final float selfDamageMult;

        TntType(int fuseTicks, double blastRadius, double supportRadius, float maxDamage, double knockback, int flingBlocks, float selfDamageMult) {
            this.fuseTicks = fuseTicks;
            this.blastRadius = blastRadius;
            this.supportRadius = supportRadius;
            this.maxDamage = maxDamage;
            this.knockback = knockback;
            this.flingBlocks = flingBlocks;
            this.selfDamageMult = selfDamageMult;
        }
    }

    private static final class TntPlayer {
        final UUID uuid;
        final int islandIndex;
        boolean eliminated = false;
        int kills = 0;
        UUID lastAttacker = null;
        long lastAttackedTick = -1000L;

        TntPlayer(UUID uuid, int islandIndex) {
            this.uuid = uuid;
            this.islandIndex = islandIndex;
        }
    }

    private static final class LeafDecayEntry {
        final BlockPos pos;
        final int breakerId;
        int ticksRemaining;
        int lastStage = -1;

        LeafDecayEntry(BlockPos pos, int ticksRemaining, int breakerId) {
            this.pos = pos;
            this.ticksRemaining = ticksRemaining;
            this.breakerId = breakerId;
        }
    }

    private static final class TrackedTnt {
        final PrimedTnt entity;
        final UUID ownerId;
        final TntType type;
        final boolean detonateOnImpact;
        int ticksRemaining;
        int ageTicks = 0;

        TrackedTnt(PrimedTnt entity, UUID ownerId, TntType type, int fuseTicks, boolean detonateOnImpact) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.type = type;
            this.ticksRemaining = fuseTicks;
            this.detonateOnImpact = detonateOnImpact;
        }
    }

    private static final class ArmedLandmine {
        final BlockPos pos;
        final UUID ownerId;
        int armTicksRemaining = 20; // 1.0s arming time
        int pulseTick = 0;

        ArmedLandmine(BlockPos pos, UUID ownerId) {
            this.pos = pos;
            this.ownerId = ownerId;
        }
    }

    private static final class TrackedAirstrikeFlare {
        final Snowball entity;
        final UUID ownerId;
        int ageTicks = 0;
        Vec3 lastPos;

        TrackedAirstrikeFlare(Snowball entity, UUID ownerId) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.lastPos = entity.position();
        }
    }

    private static final class ActiveAirstrike {
        final Vec3 target;
        final UUID ownerId;
        int bombsLeft = 10;
        int cooldown = 10;

        ActiveAirstrike(Vec3 target, UUID ownerId) {
            this.target = target;
            this.ownerId = ownerId;
        }
    }

    public static final int LEAF_DECAY_MIN_TICKS = 160; // 8.0s
    public static final int LEAF_DECAY_MAX_TICKS = 200; // 10.0s
    public static final int EARLY_TREMOR_SECONDS = 10;
    public static final int CHEST_REFILL_SECONDS = 60;
    public static final int COLLAPSE_PHASE1_SECONDS = 35;
    public static final int COLLAPSE_PHASE2_SECONDS = 90;
    public static final float LAUNCH_TNT_MAX_SELF_DAMAGE = 1.5f; // 0.75 hearts max!

    private static final int CAGE_COUNTDOWN_TICKS = 3 * 20;
    private static final int DROP_FALL_GRACE_TICKS = 4 * 20;
    private static final int ENDING_SECONDS_MULTI = 6;
    private static final int ENDING_SECONDS_SOLO = 4;
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;
    private static final int MAX_ACTIVE_FALLING_BLOCKS = 420;

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, TntPlayer> activePlayers = new LinkedHashMap<>();
    private final Set<UUID> spectatorGhosts = new HashSet<>();

    private final Map<BlockPos, LeafDecayEntry> leafDecayMap = new LinkedHashMap<>();
    private final List<TrackedTnt> activeTnts = new ArrayList<>();
    private final List<ArmedLandmine> armedLandmines = new ArrayList<>();
    private final List<TrackedAirstrikeFlare> activeFlares = new ArrayList<>();
    private final List<ActiveAirstrike> activeAirstrikes = new ArrayList<>();
    private final Map<UUID, Long> itemCooldownUntil = new HashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("☄ TNT Fall • Waiting (0/8) ☄").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private State state = State.WAITING;
    private TntFallMapSize currentMapSize = TntFallMapSize.DEFAULT;
    private TntFallArenaBuilder.BuiltArena builtArena = null;
    private boolean soloMode = false;
    private boolean chestRefillDone = false;
    private boolean adminTntRainChaos = false;
    private int collapseCursor = 0;
    private int totalCollapseBlocksBroken = 0;
    private int totalExplosionsTriggered = 0;
    private int leafBreakerIdSeed = 880_000;

    private long tickCount = 0L;
    private int countdownSeconds = 5;
    private int cageCountdownTicks = 0;
    private int dropGraceTicks = 0;
    private int elapsedMatchSeconds = 0;
    private int endingSecondsRemaining = 0;
    private int initialPlayerCount = 0;

    public TntFallGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    public static int requiredReadyCount(int totalPlayers) {
        if (totalPlayers <= 0) return 1;
        return (totalPlayers / 2) + 1;
    }

    public State getState() {
        return state;
    }

    public TntFallMapSize getMapSize() {
        return currentMapSize;
    }

    public TntFallArenaBuilder.BuiltArena getBuiltArena() {
        return builtArena;
    }

    public boolean isSoloMode() {
        return soloMode;
    }

    public boolean isGhost(UUID playerId) {
        return spectatorGhosts.contains(playerId);
    }

    public int getActiveLeafBridgeCount() {
        return leafDecayMap.size();
    }

    public int getActiveTntCount() {
        return activeTnts.size();
    }

    public int getArmedLandmineCount() {
        return armedLandmines.size();
    }

    public int getTotalExplosionsTriggered() {
        return totalExplosionsTriggered;
    }

    public int getTotalCollapseBlocksBroken() {
        return totalCollapseBlocksBroken;
    }

    public boolean isChestRefillDone() {
        return chestRefillDone;
    }

    public boolean isAdminTntRainChaos() {
        return adminTntRainChaos;
    }

    /** Horizontal chain-reaction avalanche probability for pure floating gravity blocks (scales with Collapse!). */
    public double getHorizontalCascadeChance() {
        if (elapsedMatchSeconds >= COLLAPSE_PHASE2_SECONDS) return 0.52;
        if (elapsedMatchSeconds >= COLLAPSE_PHASE1_SECONDS) return 0.44;
        return 0.38;
    }

    /** Extra shear probability when a floating block is already exposed on 2+ horizontal sides. */
    public double getOverhangBonusChance() {
        return elapsedMatchSeconds >= COLLAPSE_PHASE2_SECONDS ? 0.10 : 0.08;
    }

    /** Probability that falling sand/gravel/powder landing from an upper deck punches right through a lower deck! */
    public double getDeckSmashThroughChance() {
        if (elapsedMatchSeconds >= COLLAPSE_PHASE2_SECONDS) return 0.85;
        if (elapsedMatchSeconds >= COLLAPSE_PHASE1_SECONDS) return 0.70;
        return 0.55;
    }

    // --- FinlandiaGame Identity ---

    @Override
    public String id() {
        return "tntfall";
    }

    @Override
    public String displayName() {
        return "TNT Fall";
    }

    @Override
    public String shortDescription() {
        return "Gravity-island SkyWars chaos! Crumbling decks, decaying leaf bridges & 8 custom TNTs!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "3 Multi-Layered Gravity Maps (4P / 8P / 12P)",
                "ONLY Leaves for bridging (decay in 8–10s!)",
                "Auto-Lit TNT + 8 Custom Explosive Items",
                "60s Chest Refill & Escalating Island Collapse!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.TNT;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case WAITING -> "LOBBY (" + currentMapSize.getMapName() + ")";
            case STARTING -> "STARTING (" + countdownSeconds + "s)";
            case CAGE_COUNTDOWN -> "DROPPING!";
            case ACTIVE -> "LIVE (" + countAlivePlayers() + " alive)";
            case ENDING -> "VICTORY!";
        };
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state == State.CAGE_COUNTDOWN || state == State.ACTIVE || state == State.ENDING;
    }

    public ServerLevel resolveLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TNT_FALL_DIMENSION);
    }

    public void ensureArenaBuilt(ServerLevel level) {
        if (builtArena == null || builtArena.mapSize() != currentMapSize) {
            builtArena = TntFallArenaBuilder.buildArena(level, currentMapSize);
            collapseCursor = 0;
            chestRefillDone = false;
        }
    }

    // --- Join / Leave / Lobby Ready & Map Selection ---

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        if (level == null) return false;
        ensureArenaBuilt(level);

        if (isActive()) {
            // Join as spectator ghost if match is already live!
            participants.add(player.getUUID());
            spectatorGhosts.add(player.getUUID());
            prepareSpectator(player, level);
            bossBar.addPlayer(player);
            player.sendSystemMessage(Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("Match is live — you are spectating until the next round!").withStyle(ChatFormatting.GRAY)));
            return true;
        }

        if (participants.size() >= currentMapSize.getMaxPlayers() && !participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("Lobby is full (" + currentMapSize.getMaxPlayers() + "/" + currentMapSize.getMaxPlayers()
                            + ")! Switch to a bigger map!").withStyle(ChatFormatting.YELLOW)));
            return false;
        }

        participants.add(player.getUUID());
        readyPlayers.remove(player.getUUID());
        spectatorGhosts.remove(player.getUUID());
        bossBar.addPlayer(player);

        Vec3 lobby = builtArena.lobbySpawn();
        warmChunks(level, BlockPos.containing(lobby));
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);
        player.setNoGravity(false);
        player.stopFallFlying();
        player.getInventory().clearContent();
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.clearFire();
        player.fallDistance = 0.0;
        player.teleportTo(level, lobby.x, lobby.y, lobby.z, Set.of(), 0.0f, 15.0f, true);
        giveLobbyHotbar(player);

        SoundHelper.sendTitle(player,
                Component.literal("☄ TNT FALL ☄").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal(currentMapSize.getMapName() + " (" + currentMapSize.getScaleLabel() + ") • Right-click ★ Ready Up!")
                        .withStyle(ChatFormatting.YELLOW),
                5, 45, 10);
        SoundHelper.play(player, SoundEvents.TNT_PRIMED, 0.8f, 1.25f);
        updateBossBar();
        return true;
    }

    private void giveLobbyHotbar(ServerPlayer player) {
        boolean ready = readyPlayers.contains(player.getUUID());
        player.getInventory().clearContent();
        player.getInventory().setItem(0, HubItems.createReadyStar(ready));
        player.getInventory().setItem(2, HubItems.createTntFallMapItem(currentMapSize));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    public boolean toggleReady(ServerPlayer player, MinecraftServer server) {
        if (!participants.contains(player.getUUID()) || isActive()) return false;
        UUID id = player.getUUID();
        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id);
            SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.9f);
        } else {
            readyPlayers.add(id);
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.35f);
        }
        HubItems.replaceHubItem(player, HubItems.ID_START_GAME, 0, HubItems.createReadyStar(readyPlayers.contains(id)));

        int req = requiredReadyCount(participants.size());
        broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal(player.getPlainTextName() + (readyPlayers.contains(id) ? " is READY! " : " unreadied. "))
                        .withStyle(readyPlayers.contains(id) ? ChatFormatting.GREEN : ChatFormatting.GRAY))
                .append(Component.literal("(" + readyPlayers.size() + "/" + req + " needed)").withStyle(ChatFormatting.YELLOW)));

        evaluateReadyCountdown(server);
        updateBossBar();
        return true;
    }

    private void evaluateReadyCountdown(MinecraftServer server) {
        int total = participants.size();
        if (total == 0 || (state != State.WAITING && state != State.STARTING)) {
            return;
        }
        if (total >= 2 && readyPlayers.size() * 2 > total && readyPlayers.size() < total) {
            readyPlayers.addAll(participants);
            for (UUID pid : participants) {
                ServerPlayer sp = server.getPlayerList().getPlayer(pid);
                if (sp != null && !sp.isRemoved()) {
                    HubItems.replaceHubItem(sp, HubItems.ID_START_GAME, 0, HubItems.createReadyStar(true));
                    SoundHelper.play(sp, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
                }
            }
            broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("⚡ >50% Ready! Auto-readying everyone (" + total + "/" + total + ")!")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        }
        int req = requiredReadyCount(total);
        if (state == State.WAITING && readyPlayers.size() >= req) {
            state = State.STARTING;
            countdownSeconds = 5;
            broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("Starting in 5 seconds on " + currentMapSize.getMapName() + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        } else if (state == State.STARTING && readyPlayers.size() < req) {
            state = State.WAITING;
            countdownSeconds = 5;
            broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("Countdown cancelled — waiting for players to ready up.").withStyle(ChatFormatting.YELLOW)));
        }
    }

    public void selectMapSize(TntFallMapSize newSize, ServerPlayer actor, MinecraftServer server) {
        if (newSize == null || isActive()) {
            if (actor != null) {
                actor.sendSystemMessage(Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal("Cannot switch maps while a match is active!").withStyle(ChatFormatting.RED)));
            }
            return;
        }
        if (newSize == currentMapSize && builtArena != null) return;
        currentMapSize = newSize;
        ServerLevel level = resolveLevel(server);
        if (level != null) {
            builtArena = TntFallArenaBuilder.buildArena(level, currentMapSize);
            collapseCursor = 0;
            chestRefillDone = false;
            Vec3 lobby = builtArena.lobbySpawn();
            for (UUID pid : participants) {
                ServerPlayer sp = server.getPlayerList().getPlayer(pid);
                if (sp != null && !sp.isRemoved()) {
                    boolean alreadyInLobby = sp.level() == level
                            && Math.abs(sp.getY() - lobby.y) <= 4.0
                            && Math.abs(sp.getX() - lobby.x) <= 9.0
                            && Math.abs(sp.getZ() - lobby.z) <= 9.0;
                    if (!alreadyInLobby) {
                        sp.teleportTo(level, lobby.x, lobby.y, lobby.z, Set.of(), sp.getYRot(), sp.getXRot(), true);
                    }
                    HubItems.replaceHubItem(sp, HubItems.ID_GAME_CONFIG, 2, HubItems.createTntFallMapItem(currentMapSize));
                }
            }
        }
        broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("Map switched to ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(currentMapSize.getMapName() + " (" + currentMapSize.getScaleLabel() + ")")
                        .withStyle(currentMapSize.getColor(), ChatFormatting.BOLD)));
        updateBossBar();
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (!isActive()) {
            TntFallMapSizeMenu.open(player, this);
        }
    }

    @Override
    public void openMapSizeMenu(ServerPlayer player, MinecraftServer server) {
        openLobbyConfig(player);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        if (isActive()) return false;
        return toggleReady(starter, server);
    }

    public boolean forceStartMatch(MinecraftServer server) {
        if (isActive() || participants.isEmpty()) return false;
        beginCageDrop(server);
        return true;
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        leaveInternal(player, server, true, silent);
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        leaveInternal(player, server, false, true);
    }

    private void leaveInternal(ServerPlayer player, MinecraftServer server, boolean returnToHub, boolean silent) {
        UUID id = player.getUUID();
        boolean wasIn = participants.remove(id);
        readyPlayers.remove(id);
        spectatorGhosts.remove(id);
        bossBar.removePlayer(player);
        TntPlayer tp = activePlayers.get(id);
        if (tp != null) {
            tp.eliminated = true;
        }
        if (wasIn && state == State.ACTIVE) {
            checkWinCondition(server);
        }
        if (participants.isEmpty() && state != State.WAITING) {
            resetToLobby(server);
        } else {
            if (state == State.WAITING || state == State.STARTING) {
                evaluateReadyCountdown(server);
            }
            updateBossBar();
        }
        if (returnToHub && !player.hasDisconnected() && !player.isRemoved()) {
            FinlandiaMod.getArcadeManager().sendToHub(player, server);
        } else if (!silent && wasIn) {
            player.sendSystemMessage(Component.literal("[TNT Fall] Left TNT Fall.").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void forceStop(MinecraftServer server) {
        if (server == null) return;
        for (UUID pid : List.copyOf(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) bossBar.removePlayer(sp);
        }
        participants.clear();
        readyPlayers.clear();
        activePlayers.clear();
        spectatorGhosts.clear();
        clearMatchEntitiesAndTrackers(resolveLevel(server));
        state = State.WAITING;
        adminTntRainChaos = false;
        builtArena = null;
        updateBossBar();
    }

    // --- Match Lifecycle ---

    private void beginCageDrop(MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        if (level == null) return;
        clearMatchEntitiesAndTrackers(level);
        builtArena = TntFallArenaBuilder.buildArena(level, currentMapSize);
        collapseCursor = 0;
        chestRefillDone = false;
        totalCollapseBlocksBroken = 0;
        totalExplosionsTriggered = 0;
        adminTntRainChaos = false;

        // Fill all chests with explosive-focused Starter & Mid loot!
        RandomSource rng = level.getRandom();
        for (TntFallArenaBuilder.ChestAnchor anchor : builtArena.chests()) {
            BlockEntity be = level.getBlockEntity(anchor.pos());
            if (be instanceof ChestBlockEntity chest) {
                TntFallLootTable.fillChest(chest, anchor.tier(), rng, server.registryAccess());
            }
        }

        activePlayers.clear();
        spectatorGhosts.clear();
        List<UUID> roster = new ArrayList<>(participants);
        soloMode = roster.size() <= 1;
        initialPlayerCount = roster.size();

        for (int i = 0; i < roster.size() && i < builtArena.cageSpawns().size(); i++) {
            UUID pid = roster.get(i);
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp == null || sp.isRemoved()) continue;
            activePlayers.put(pid, new TntPlayer(pid, i));

            Vec3 cagePos = builtArena.cageSpawns().get(i);
            warmChunks(level, BlockPos.containing(cagePos));
            sp.removeAllEffects();
            PlayerStateStore.resetPlayerAttributes(sp);
            sp.setNoGravity(false);
            sp.stopFallFlying();
            sp.setGameMode(GameType.SURVIVAL);
            sp.setHealth(sp.getMaxHealth());
            sp.getFoodData().setFoodLevel(20);
            sp.getFoodData().setSaturation(8.0f);
            sp.clearFire();
            sp.fallDistance = 0.0;
            equipStarterKit(sp);

            float yawToMid = (float) Math.toDegrees(Math.atan2(
                    -(builtArena.origin().getX() + 0.5 - cagePos.x),
                    (builtArena.origin().getZ() + 0.5 - cagePos.z)));
            sp.teleportTo(level, cagePos.x, cagePos.y, cagePos.z, Set.of(), yawToMid, 12.0f, true);
        }

        state = State.CAGE_COUNTDOWN;
        cageCountdownTicks = CAGE_COUNTDOWN_TICKS;
        dropGraceTicks = DROP_FALL_GRACE_TICKS;
        elapsedMatchSeconds = 0;
        broadcast(server, Component.literal("[TNT Fall] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("Cages open in 3 seconds! ONLY Leaves bridge (decay 8–10s), TNT auto-lights!").withStyle(ChatFormatting.YELLOW)));
        updateBossBar();
    }

    private void equipStarterKit(ServerPlayer player) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, TntFallItems.createLeafBridge(Items.OAK_LEAVES, 64));
        player.getInventory().setItem(1, TntFallItems.createAutoTnt(2));
        player.getInventory().setItem(2, TntFallItems.createStarterPickaxe());
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        player.containerMenu.broadcastChanges();
    }

    private void openCagesAndStart(MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        if (level != null && builtArena != null) {
            TntFallArenaBuilder.openAllCages(level, builtArena);
        }
        state = State.ACTIVE;
        dropGraceTicks = DROP_FALL_GRACE_TICKS;
        for (UUID pid : activePlayers.keySet()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null && !sp.isRemoved()) {
                SoundHelper.sendTitle(sp,
                        Component.literal("☄ BOOM! GO! ☄").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("Shatter islands • Decaying Leaves • 8 Custom TNTs!").withStyle(ChatFormatting.GOLD),
                        2, 30, 8);
                SoundHelper.play(sp, SoundEvents.GLASS_BREAK, 1.0f, 1.0f);
                SoundHelper.play(sp, SoundEvents.TNT_PRIMED, 0.9f, 1.15f);
            }
        }
        updateBossBar();
    }

    private void resetToLobby(MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        clearMatchEntitiesAndTrackers(level);
        activePlayers.clear();
        spectatorGhosts.clear();
        readyPlayers.clear();
        adminTntRainChaos = false;
        state = State.WAITING;
        countdownSeconds = 5;
        elapsedMatchSeconds = 0;

        if (level != null) {
            builtArena = TntFallArenaBuilder.buildArena(level, currentMapSize);
            collapseCursor = 0;
            chestRefillDone = false;
            Vec3 lobby = builtArena.lobbySpawn();
            for (UUID pid : List.copyOf(participants)) {
                ServerPlayer sp = server.getPlayerList().getPlayer(pid);
                if (sp == null || sp.isRemoved()) {
                    participants.remove(pid);
                    continue;
                }
                sp.removeAllEffects();
                PlayerStateStore.resetPlayerAttributes(sp);
                sp.setNoGravity(false);
                sp.stopFallFlying();
                sp.setGameMode(GameType.ADVENTURE);
                sp.setHealth(sp.getMaxHealth());
                sp.getFoodData().setFoodLevel(20);
                sp.clearFire();
                sp.fallDistance = 0.0;
                sp.teleportTo(level, lobby.x, lobby.y, lobby.z, Set.of(), 0.0f, 15.0f, true);
                giveLobbyHotbar(sp);
            }
        }
        updateBossBar();
    }

    private void clearMatchEntitiesAndTrackers(ServerLevel level) {
        if (level != null) {
            for (LeafDecayEntry e : leafDecayMap.values()) {
                broadcastBreakStage(level, e.breakerId, e.pos, -1);
            }
            for (TrackedTnt t : activeTnts) {
                if (!t.entity.isRemoved()) t.entity.discard();
            }
            for (TrackedAirstrikeFlare f : activeFlares) {
                if (!f.entity.isRemoved()) f.entity.discard();
            }
        }
        leafDecayMap.clear();
        activeTnts.clear();
        armedLandmines.clear();
        activeFlares.clear();
        activeAirstrikes.clear();
        itemCooldownUntil.clear();
    }

    // --- Main Server Tick ---

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        ServerLevel level = resolveLevel(server);
        if (level == null) return;

        switch (state) {
            case WAITING -> {
                if ((tickCount % 20L) == 0L && builtArena != null) {
                    keepLobbyPlayersSafe(server, level);
                    updateBossBar();
                }
            }
            case STARTING -> {
                if ((tickCount % 20L) == 0L) {
                    keepLobbyPlayersSafe(server, level);
                    if (participants.isEmpty()) {
                        state = State.WAITING;
                        updateBossBar();
                        return;
                    }
                    if (countdownSeconds <= 0) {
                        beginCageDrop(server);
                    } else {
                        for (UUID pid : participants) {
                            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
                            if (sp != null) {
                                SoundHelper.sendTitle(sp,
                                        Component.literal(String.valueOf(countdownSeconds)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                                        Component.literal("TNT Fall • " + currentMapSize.getMapName()).withStyle(ChatFormatting.YELLOW),
                                        0, 18, 4);
                                SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_PLING.value(), 0.9f, 1.0f + (5 - countdownSeconds) * 0.1f);
                            }
                        }
                        countdownSeconds--;
                        updateBossBar();
                    }
                }
            }
            case CAGE_COUNTDOWN -> {
                cageCountdownTicks--;
                if (cageCountdownTicks % 20 == 0 && cageCountdownTicks > 0) {
                    int sec = cageCountdownTicks / 20;
                    for (UUID pid : activePlayers.keySet()) {
                        ServerPlayer sp = server.getPlayerList().getPlayer(pid);
                        if (sp != null) {
                            SoundHelper.sendTitle(sp,
                                    Component.literal("Drop in " + sec + "...").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                                    Component.literal("Prepare to blast!").withStyle(ChatFormatting.GOLD),
                                    0, 18, 4);
                            SoundHelper.play(sp, SoundEvents.UI_BUTTON_CLICK, 0.9f, 1.2f);
                        }
                    }
                }
                if (cageCountdownTicks <= 0) {
                    openCagesAndStart(server);
                }
            }
            case ACTIVE -> tickActiveMatch(server, level);
            case ENDING -> {
                if ((tickCount % 20L) == 0L) {
                    endingSecondsRemaining--;
                    if (endingSecondsRemaining <= 0) {
                        resetToLobby(server);
                    } else {
                        updateBossBar();
                    }
                }
            }
        }
    }

    private void tickActiveMatch(MinecraftServer server, ServerLevel level) {
        if (dropGraceTicks > 0) {
            dropGraceTicks--;
        }

        // 1. Tick Decaying Leaf Bridges (8-10s lifetime + final 2.5s crack animation!)
        tickLeafDecay(level);

        // 2. Tick Custom Primed TNTs (Auto-Lit, Throwable, Cluster, Launch, Nuke, Black-Hole, Airstrike Bombs)
        tickTrackedTnts(server, level);

        // 3. Tick Armed TNT Landmines (arming + enemy proximity trigger!)
        tickLandmines(server, level);

        // 4. Tick Airstrike Targeting Flares & Active TNT Rain Volleys!
        tickAirstrikes(server, level);

        // 5. Early Rim Tremors (10s+) + Escalating Island Collapse (35s Phase 1, 90s Phase 2!)
        if (elapsedMatchSeconds >= COLLAPSE_PHASE2_SECONDS) {
            if ((tickCount % 6L) == 0L) {
                triggerCollapseWave(server, level, 16, false);
            }
            if ((tickCount % 6L) == 0L) {
                tickCrumblingFootsteps(server, level, 0.58);
            }
        } else if (elapsedMatchSeconds >= COLLAPSE_PHASE1_SECONDS) {
            if ((tickCount % 10L) == 0L) {
                triggerCollapseWave(server, level, 8, false);
            }
            if ((tickCount % 6L) == 0L) {
                tickCrumblingFootsteps(server, level, 0.34);
            }
        } else if (elapsedMatchSeconds >= EARLY_TREMOR_SECONDS) {
            if ((tickCount % 30L) == 0L) {
                triggerCollapseWave(server, level, 3, false);
            }
        }

        // 5b. Auto-shatter any bare orphaned support pins & spill floating chests immediately!
        if ((tickCount % 10L) == 0L) {
            tickIntegrityCleanup(level);
        }

        // 6. Optional Admin TNT Rain Chaos mode
        if (adminTntRainChaos && (tickCount % 35L) == 0L) {
            for (TntPlayer tp : activePlayers.values()) {
                if (tp.eliminated) continue;
                ServerPlayer sp = server.getPlayerList().getPlayer(tp.uuid);
                if (sp != null && !sp.isRemoved()) {
                    double ox = (level.getRandom().nextDouble() - 0.5) * 8.0;
                    double oz = (level.getRandom().nextDouble() - 0.5) * 8.0;
                    spawnTrackedTnt(level, new Vec3(sp.getX() + ox, sp.getY() + 20.0, sp.getZ() + oz),
                            new Vec3(0, -0.25, 0), null, TntType.AIRSTRIKE_BOMB, 30, true);
                }
            }
        }

        // 7. Keep FallingBlockEntity count smooth & disable sand/gravel item drops!
        if ((tickCount % 5L) == 0L) {
            manageFallingBlockEntities(level);
        }

        // 8. Void fall check for active players & spectators
        for (TntPlayer tp : List.copyOf(activePlayers.values())) {
            if (tp.eliminated) continue;
            ServerPlayer sp = server.getPlayerList().getPlayer(tp.uuid);
            if (sp == null || sp.isRemoved()) {
                tp.eliminated = true;
                continue;
            }
            if (sp.level() == level && sp.getY() < TntFallArenaBuilder.VOID_Y) {
                eliminatePlayer(sp, server, level, true);
            }
        }
        for (UUID sid : spectatorGhosts) {
            ServerPlayer spec = server.getPlayerList().getPlayer(sid);
            if (spec != null && !spec.isRemoved()) {
                if (spec.gameMode() != GameType.SPECTATOR) {
                    spec.setGameMode(GameType.SPECTATOR);
                }
                if (spec.level() == level && spec.getY() < TntFallArenaBuilder.VOID_Y) {
                    Vec3 specPos = builtArena != null ? builtArena.lobbySpawn()
                            : new Vec3(0.5, TntFallArenaBuilder.ARENA_ORIGIN.getY() + 20.0, 0.5);
                    spec.teleportTo(level, specPos.x, specPos.y, specPos.z, Set.of(), spec.getYRot(), spec.getXRot(), true);
                }
            }
        }

        // 9. Per-second timer events (60s Chest Refill, 35s & 90s Collapse announcements, BossBar)
        if ((tickCount % 20L) == 0L) {
            elapsedMatchSeconds++;
            if (elapsedMatchSeconds == COLLAPSE_PHASE1_SECONDS) {
                broadcast(server, Component.literal("⚠ ISLAND COLLAPSE BEGUN! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal("Outer gravity edges are crumbling & sand shakes loose behind your steps!").withStyle(ChatFormatting.YELLOW)));
                playGlobalSound(server, SoundEvents.RAVAGER_ROAR, 0.7f, 0.85f);
            } else if (elapsedMatchSeconds == CHEST_REFILL_SECONDS && !chestRefillDone) {
                refillAllSurvivingChests(server, level);
            } else if (elapsedMatchSeconds == COLLAPSE_PHASE2_SECONDS) {
                broadcast(server, Component.literal("☢ HYPER-COLLAPSE! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal("Massive floating-sand avalanches ripping islands apart — fight at Mid!").withStyle(ChatFormatting.GOLD)));
                playGlobalSound(server, SoundEvents.WITHER_SPAWN, 0.75f, 1.15f);
            }
            checkWinCondition(server);
            updateBossBar();
        }
    }

    // --- Decaying Leaf Bridge Engine (8-10s) ---

    private void tickLeafDecay(ServerLevel level) {
        if (leafDecayMap.isEmpty()) return;
        Iterator<Map.Entry<BlockPos, LeafDecayEntry>> it = leafDecayMap.entrySet().iterator();
        while (it.hasNext()) {
            LeafDecayEntry entry = it.next().getValue();
            BlockState current = level.getBlockState(entry.pos);
            if (!(current.getBlock() instanceof LeavesBlock)) {
                if (entry.lastStage >= 0) {
                    broadcastBreakStage(level, entry.breakerId, entry.pos, -1);
                }
                it.remove();
                continue;
            }
            entry.ticksRemaining--;
            if (entry.ticksRemaining <= 0) {
                broadcastBreakStage(level, entry.breakerId, entry.pos, -1);
                level.setBlock(entry.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.playSound(null, entry.pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.55f, 1.25f);
                level.sendParticles(ParticleTypes.COMPOSTER,
                        entry.pos.getX() + 0.5, entry.pos.getY() + 0.5, entry.pos.getZ() + 0.5,
                        5, 0.35, 0.35, 0.35, 0.02);
                it.remove();
                continue;
            }
            // Final 2.5 seconds (50 ticks): progressive block crack + rustling particles!
            if (entry.ticksRemaining <= 50) {
                int stage = Math.min(9, Math.max(0, (int) (((50 - entry.ticksRemaining) / 50.0) * 10.0)));
                if (stage != entry.lastStage) {
                    entry.lastStage = stage;
                    broadcastBreakStage(level, entry.breakerId, entry.pos, stage);
                }
                if ((entry.ticksRemaining % 8) == 0) {
                    level.sendParticles(ParticleTypes.COMPOSTER,
                            entry.pos.getX() + 0.5, entry.pos.getY() + 0.2, entry.pos.getZ() + 0.5,
                            2, 0.3, 0.15, 0.3, 0.01);
                }
            }
        }
    }

    private void broadcastBreakStage(ServerLevel level, int breakerId, BlockPos pos, int stage) {
        ClientboundBlockDestructionPacket pkt = new ClientboundBlockDestructionPacket(breakerId, pos, stage);
        for (ServerPlayer sp : level.players()) {
            if (sp.connection != null) {
                sp.connection.send(pkt);
            }
        }
    }

    // --- Custom TNT & Airstrike & Landmine Ticks ---

    private void tickTrackedTnts(MinecraftServer server, ServerLevel level) {
        if (activeTnts.isEmpty()) return;
        List<TrackedTnt> toDetonate = new ArrayList<>();
        Iterator<TrackedTnt> it = activeTnts.iterator();
        while (it.hasNext()) {
            TrackedTnt t = it.next();
            if (t.entity.isRemoved() || t.entity.getY() < TntFallArenaBuilder.VOID_Y - 25) {
                if (!t.entity.isRemoved()) t.entity.discard();
                it.remove();
                continue;
            }
            t.ageTicks++;
            t.ticksRemaining--;
            // Keep vanilla fuse ahead of our custom fuse so OUR custom explosion engine always triggers!
            t.entity.setFuse(Math.max(15, t.ticksRemaining + 12));

            Vec3 pos = t.entity.position();

            // Type-specific visual FX & Black-Hole suction!
            if (t.type == TntType.NUKE) {
                if ((t.ageTicks % 6) == 0) {
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.NOTE_BLOCK_PLING.value(),
                            SoundSource.BLOCKS, 1.3f, 0.7f + (t.ageTicks / 60.0f) * 1.1f);
                    DustParticleOptions hazard = new DustParticleOptions((t.ageTicks % 12 == 0) ? 0xFACC15 : 0xEF4444, 1.8f);
                    for (int k = 0; k < 10; k++) {
                        double a = k * (Math.PI * 2.0 / 10.0) + t.ageTicks * 0.2;
                        level.sendParticles(hazard, pos.x + Math.cos(a) * 2.2, pos.y + 0.6, pos.z + Math.sin(a) * 2.2,
                                1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
            } else if (t.type == TntType.BLACK_HOLE) {
                // Pull nearby players, falling blocks, AND physically rip floating gravity chunks into the vortex!
                double pullR = 11.0;
                AABB box = new AABB(pos.x - pullR, pos.y - pullR, pos.z - pullR,
                        pos.x + pullR, pos.y + pullR, pos.z + pullR);
                for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box,
                        p -> !p.isRemoved() && !isGhost(p.getUUID()) && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL)) {
                    Vec3 delta = pos.add(0, 0.5, 0).subtract(sp.position());
                    double dist = delta.length();
                    if (dist > 0.6 && dist <= pullR) {
                        double strength = 0.22 * (1.0 - dist / (pullR + 2.0));
                        Vec3 pull = delta.normalize().scale(strength);
                        sp.setDeltaMovement(sp.getDeltaMovement().add(pull.x, Math.max(0.03, pull.y), pull.z));
                        if (sp.connection != null) {
                            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        }
                    }
                }
                if ((t.ageTicks % 3) == 0) {
                    RandomSource rng = level.getRandom();
                    int maxLobbyY = TntFallArenaBuilder.ARENA_ORIGIN.getY() + TntFallArenaBuilder.LOBBY_OFFSET_Y - 4;
                    BlockPos coreBlock = BlockPos.containing(pos);
                    int ripped = 0;
                    for (int attempt = 0; attempt < 12 && ripped < 3; attempt++) {
                        BlockPos probe = coreBlock.offset(rng.nextInt(13) - 6, rng.nextInt(7) - 3, rng.nextInt(13) - 6);
                        if (probe.getY() >= maxLobbyY) continue;
                        BlockState probeState = level.getBlockState(probe);
                        if (TntFallArenaBuilder.isGravityBlock(probeState)) {
                            FallingBlockEntity fb = FallingBlockEntity.fall(level, probe, probeState);
                            fb.disableDrop();
                            Vec3 toCore = pos.add(0, 1.0, 0).subtract(Vec3.atCenterOf(probe));
                            Vec3 pullVel = toCore.lengthSqr() > 0.25 ? toCore.normalize().scale(0.45) : new Vec3(0, 0.35, 0);
                            fb.setDeltaMovement(pullVel.x, Math.max(0.28, pullVel.y + 0.2), pullVel.z);
                            ripped++;
                        }
                    }
                }
                for (FallingBlockEntity fb : level.getEntitiesOfClass(FallingBlockEntity.class, box, e -> !e.isRemoved())) {
                    Vec3 delta = pos.add(0, 0.8, 0).subtract(fb.position());
                    if (delta.lengthSqr() > 0.4) {
                        fb.setDeltaMovement(fb.getDeltaMovement().scale(0.85).add(delta.normalize().scale(0.18)));
                    }
                }
                if ((t.ageTicks & 1) == 0) {
                    DustParticleOptions purple = new DustParticleOptions(0xA855F7, 1.5f);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 0.5, pos.z, 8, 1.4, 1.0, 1.4, 0.15);
                    level.sendParticles(purple, pos.x, pos.y + 0.5, pos.z, 5, 1.2, 0.8, 1.2, 0.0);
                }
            } else if (t.type == TntType.LAUNCH && (t.ageTicks % 3) == 0) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 0.5, pos.z, 3, 0.4, 0.3, 0.4, 0.02);
            } else if (t.type == TntType.CLUSTER && (t.ageTicks % 3) == 0) {
                level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.6, pos.z, 3, 0.35, 0.25, 0.35, 0.02);
            }

            // Early impact trigger for Throwable TNT & Airstrike Bombs!
            boolean hitGround = t.detonateOnImpact && t.ageTicks >= 5
                    && (t.entity.onGround() || t.entity.horizontalCollision || t.entity.verticalCollision);
            if (t.ticksRemaining <= 0 || hitGround) {
                toDetonate.add(t);
                it.remove();
            }
        }

        for (TrackedTnt det : toDetonate) {
            Vec3 pos = det.entity.position().add(0.0, 0.4, 0.0);
            det.entity.discard();
            detonateCustomExplosion(server, level, pos, det.ownerId, det.type);
        }
    }

    private void tickLandmines(MinecraftServer server, ServerLevel level) {
        if (armedLandmines.isEmpty()) return;
        List<ArmedLandmine> triggered = new ArrayList<>();
        Iterator<ArmedLandmine> it = armedLandmines.iterator();
        while (it.hasNext()) {
            ArmedLandmine mine = it.next();
            if (!level.getBlockState(mine.pos).is(Blocks.CRIMSON_PRESSURE_PLATE)) {
                it.remove();
                continue;
            }
            if (mine.armTicksRemaining > 0) {
                mine.armTicksRemaining--;
                if (mine.armTicksRemaining == 0) {
                    level.playSound(null, mine.pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 1.7f);
                }
                continue;
            }
            mine.pulseTick++;
            if ((mine.pulseTick % 20) == 0) {
                DustParticleOptions redLed = new DustParticleOptions(0xDC2626, 0.65f);
                level.sendParticles(redLed, mine.pos.getX() + 0.5, mine.pos.getY() + 0.12, mine.pos.getZ() + 0.5,
                        1, 0.05, 0.02, 0.05, 0.0);
            }
            // Instant 0-fuse detonation when ANY enemy (or solo self after 3s? no, enemies only unless solo test!) steps near!
            Vec3 center = new Vec3(mine.pos.getX() + 0.5, mine.pos.getY() + 0.5, mine.pos.getZ() + 0.5);
            AABB prox = new AABB(center.x - 1.6, center.y - 0.8, center.z - 1.6,
                    center.x + 1.6, center.y + 1.6, center.z + 1.6);
            for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, prox,
                    p -> !p.isRemoved() && !isGhost(p.getUUID()) && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL)) {
                boolean isOwner = mine.ownerId != null && mine.ownerId.equals(sp.getUUID());
                if (!isOwner) {
                    triggered.add(mine);
                    it.remove();
                    break;
                }
            }
        }
        for (ArmedLandmine mine : triggered) {
            level.setBlock(mine.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            detonateCustomExplosion(server, level,
                    new Vec3(mine.pos.getX() + 0.5, mine.pos.getY() + 0.3, mine.pos.getZ() + 0.5),
                    mine.ownerId, TntType.LANDMINE);
        }
    }

    private void tickAirstrikes(MinecraftServer server, ServerLevel level) {
        Iterator<TrackedAirstrikeFlare> fit = activeFlares.iterator();
        while (fit.hasNext()) {
            TrackedAirstrikeFlare f = fit.next();
            f.ageTicks++;
            if (!f.entity.isRemoved()) {
                f.lastPos = f.entity.position();
                level.sendParticles(ParticleTypes.FLAME, f.lastPos.x, f.lastPos.y, f.lastPos.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
            if (f.entity.isRemoved() || f.ageTicks >= 55 || f.lastPos.y < TntFallArenaBuilder.VOID_Y) {
                if (!f.entity.isRemoved()) f.entity.discard();
                Vec3 target = new Vec3(f.lastPos.x, Math.max(TntFallArenaBuilder.ARENA_ORIGIN.getY() - 10, f.lastPos.y), f.lastPos.z);
                activeAirstrikes.add(new ActiveAirstrike(target, f.ownerId));
                level.playSound(null, target.x, target.y, target.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.4f, 0.6f);
                broadcast(server, Component.literal("☄ INCOMING TNT AIRSTRIKE! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal("Take cover — 10 lit TNTs incoming!").withStyle(ChatFormatting.YELLOW)));
                fit.remove();
            }
        }

        Iterator<ActiveAirstrike> ait = activeAirstrikes.iterator();
        while (ait.hasNext()) {
            ActiveAirstrike strike = ait.next();
            // Red target ring on target island!
            if ((tickCount % 4L) == 0L) {
                DustParticleOptions red = new DustParticleOptions(0xEF4444, 1.6f);
                for (int k = 0; k < 12; k++) {
                    double a = k * (Math.PI * 2.0 / 12.0) + tickCount * 0.12;
                    level.sendParticles(red,
                            strike.target.x + Math.cos(a) * 5.0,
                            strike.target.y + 0.6,
                            strike.target.z + Math.sin(a) * 5.0,
                            1, 0.05, 0.1, 0.05, 0.0);
                }
            }
            strike.cooldown--;
            if (strike.cooldown <= 0 && strike.bombsLeft > 0) {
                strike.bombsLeft--;
                strike.cooldown = 6; // 10 bombs across 3 seconds!
                RandomSource rng = level.getRandom();
                double rx = (rng.nextDouble() - 0.5) * 9.0;
                double rz = (rng.nextDouble() - 0.5) * 9.0;
                Vec3 dropPos = new Vec3(strike.target.x + rx, strike.target.y + 24.0, strike.target.z + rz);
                spawnTrackedTnt(level, dropPos, new Vec3(0, -0.35, 0), strike.ownerId, TntType.AIRSTRIKE_BOMB, 32, true);
            }
            if (strike.bombsLeft <= 0) {
                ait.remove();
            }
        }
    }

    // --- Core Custom Explosion & Gravity Avalanche Engine ---

    public void onTntArrowImpact(ServerLevel level, Vec3 hitPos, UUID ownerId) {
        if (state != State.ACTIVE) return;
        MinecraftServer server = level.getServer();
        if (server == null) return;
        detonateCustomExplosion(server, level, hitPos, ownerId, TntType.TNT_ARROW);
    }

    public void detonateCustomExplosion(
            MinecraftServer server,
            ServerLevel level,
            Vec3 center,
            UUID ownerId,
            TntType type
    ) {
        detonateScaledExplosion(
                server, level, center, ownerId, type,
                type.blastRadius, type.supportRadius, type.maxDamage, type.knockback, type.flingBlocks, false
        );
    }

    /**
     * Triggers an <b>Explosive Mace</b> seismic blast whose radius, support shatter, flung sand debris,
     * damage, and knockback scale dynamically with {@code fallDistance} (synergizing with Launch TNT &amp; multi-layer drops!).
     */
    public void detonateMaceExplosion(
            MinecraftServer server,
            ServerLevel level,
            Vec3 center,
            UUID ownerId,
            double fallDistance
    ) {
        double clampedFall = Math.max(0.0, Math.min(14.0, fallDistance));
        double scale = clampedFall >= 2.0 ? (clampedFall - 1.5) / 12.5 : 0.0; // 0.0 -> 1.0 across 2..14 blocks
        double blastR = TntType.EXPLOSIVE_MACE.blastRadius + scale * 3.2;     // 2.8 -> 6.0 blocks!
        double supportR = TntType.EXPLOSIVE_MACE.supportRadius + scale * 3.8; // 4.0 -> 7.8 blocks!
        float maxDmg = (float) (TntType.EXPLOSIVE_MACE.maxDamage + scale * 8.0); // 5.5 -> 13.5 bonus blast dmg!
        double kb = TntType.EXPLOSIVE_MACE.knockback + scale * 0.85;          // 1.40 -> 2.25 knockback!
        int fling = TntType.EXPLOSIVE_MACE.flingBlocks + (int) Math.round(scale * 16.0); // 8 -> 24 chunks!
        boolean heavy = clampedFall >= 4.0;
        detonateScaledExplosion(server, level, center, ownerId, TntType.EXPLOSIVE_MACE,
                blastR, supportR, maxDmg, kb, fling, heavy);
    }

    private void detonateScaledExplosion(
            MinecraftServer server,
            ServerLevel level,
            Vec3 center,
            UUID ownerId,
            TntType type,
            double blastRadius,
            double supportRadius,
            float maxDamage,
            double knockback,
            int flingBlocks,
            boolean heavyMaceSmash
    ) {
        totalExplosionsTriggered++;

        // 1. Visual + Audio explosion punch
        boolean bigEmitter = (type == TntType.NUKE) || heavyMaceSmash;
        level.sendParticles(bigEmitter ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION,
                center.x, center.y, center.z, type == TntType.NUKE ? 6 : (heavyMaceSmash ? 3 : 2),
                bigEmitter ? 1.8 : 0.6, bigEmitter ? 1.4 : 0.6, bigEmitter ? 1.8 : 0.6, 0.05);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z,
                bigEmitter ? 28 : 12, blastRadius * 0.4, 0.8, blastRadius * 0.4, 0.08);
        if (type == TntType.BLACK_HOLE) {
            level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 0.5, center.z, 3, 1.2, 0.8, 1.2, 0.0);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.BLOCKS, 1.6f, 0.85f);
        } else if (type == TntType.LAUNCH) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 1.4f, 1.15f);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1.2f, 1.25f);
        } else if (type == TntType.EXPLOSIVE_MACE) {
            level.playSound(null, center.x, center.y, center.z,
                    heavyMaceSmash ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND,
                    SoundSource.PLAYERS, 1.6f, heavyMaceSmash ? 0.85f : 1.05f);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.BLOCKS, heavyMaceSmash ? 1.75f : 1.2f, heavyMaceSmash ? 0.8f : 1.1f);
            if (heavyMaceSmash) {
                level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 0.4, center.z, 2, 0.9, 0.4, 0.9, 0.0);
            }
        } else {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS,
                    type == TntType.NUKE ? 2.4f : (type == TntType.TNT_SWORD ? 1.05f : 1.35f),
                    type == TntType.NUKE ? 0.65f : (type == TntType.TNT_SWORD ? 1.3f : 1.0f));
        }

        // 2. Shatter sparse chest/spawn anchor pins + carve/fling core + trigger outer seismic floating-sand avalanches!
        int maxLobbyProtectedY = TntFallArenaBuilder.ARENA_ORIGIN.getY() + TntFallArenaBuilder.LOBBY_OFFSET_Y - 3;
        int ir = (int) Math.ceil(supportRadius);
        BlockPos origin = BlockPos.containing(center);
        List<BlockPos> gravityCandidates = new ArrayList<>();
        List<BlockPos> shockwaveGravity = new ArrayList<>();
        List<BlockPos> supportsToShatter = new ArrayList<>();
        List<BlockPos> leavesToBreak = new ArrayList<>();
        List<BlockPos> chestsToSpill = new ArrayList<>();

        for (int dx = -ir; dx <= ir; dx++) {
            for (int dy = -ir; dy <= ir; dy++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (p.getY() >= maxLobbyProtectedY) continue;
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > supportRadius) continue;

                    BlockState bs = level.getBlockState(p);
                    if (bs.isAir()) continue;

                    if (TntFallArenaBuilder.isSupportBlock(bs)) {
                        supportsToShatter.add(p);
                    } else if (dist <= blastRadius) {
                        if (TntFallArenaBuilder.isGravityBlock(bs)) {
                            gravityCandidates.add(p);
                        } else if (bs.getBlock() instanceof LeavesBlock) {
                            leavesToBreak.add(p);
                        } else if (bs.is(Blocks.CHEST) && dist <= blastRadius * 0.85) {
                            chestsToSpill.add(p);
                        } else if (bs.is(Blocks.CRIMSON_PRESSURE_PLATE)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    } else if (TntFallArenaBuilder.isGravityBlock(bs)) {
                        shockwaveGravity.add(p);
                    }
                }
            }
        }

        // 2a. Spill any chests caught in the blast core before dropping the deck
        for (BlockPos cp : chestsToSpill) {
            BlockEntity be = level.getBlockEntity(cp);
            if (be instanceof ChestBlockEntity chest) {
                Containers.dropContents(level, cp, chest);
                chest.clearContent();
            }
            level.setBlock(cp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        // 2b. Break decaying leaves cleanly
        for (BlockPos lp : leavesToBreak) {
            LeafDecayEntry removed = leafDecayMap.remove(lp);
            if (removed != null && removed.lastStage >= 0) {
                broadcastBreakStage(level, removed.breakerId, lp, -1);
            }
            level.setBlock(lp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        // 2c. Fling inner gravity blocks outward as real FallingBlockEntity projectiles + carve crater!
        RandomSource rng = level.getRandom();
        int flung = 0;
        int stride = Math.max(1, gravityCandidates.size() / Math.max(1, flingBlocks));
        for (int i = 0; i < gravityCandidates.size(); i++) {
            BlockPos gp = gravityCandidates.get(i);
            BlockState gs = level.getBlockState(gp);
            if (!TntFallArenaBuilder.isGravityBlock(gs)) continue;
            if (flung < flingBlocks && (i % stride == 0)) {
                FallingBlockEntity fb = FallingBlockEntity.fall(level, gp, gs);
                fb.disableDrop();
                Vec3 dir = new Vec3(gp.getX() + 0.5 - center.x, gp.getY() + 0.6 - center.y, gp.getZ() + 0.5 - center.z);
                if (dir.lengthSqr() < 0.04) {
                    dir = new Vec3(rng.nextDouble() - 0.5, 0.8, rng.nextDouble() - 0.5);
                }
                Vec3 v = dir.normalize().scale(0.55 + rng.nextDouble() * 0.65);
                fb.setDeltaMovement(v.x, Math.max(0.42, Math.abs(v.y) + 0.35), v.z);
                flung++;
            } else {
                level.setBlock(gp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        // 2d. Shatter any sparse fragile Tinted Glass pins within supportRadius FIRST so columns above them fall!
        for (BlockPos spPos : supportsToShatter) {
            if (TntFallArenaBuilder.isSupportBlock(level.getBlockState(spPos))) {
                level.setBlock(spPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        // 2e. Outer Seismic Shockwave Ring: shake pure-floating gravity blocks directly into cascading avalanches!
        int immediateDrops = 0;
        int immediateCap = flingBlocks + 16;
        for (BlockPos sg : shockwaveGravity) {
            BlockState gs = level.getBlockState(sg);
            if (!TntFallArenaBuilder.isGravityBlock(gs)) continue;
            if (!FallingBlock.isFree(level.getBlockState(sg.below()))) continue;
            if (rng.nextDouble() < 0.78) {
                if (immediateDrops < immediateCap) {
                    FallingBlockEntity fb = FallingBlockEntity.fall(level, sg, gs);
                    fb.disableDrop();
                    Vec3 out = new Vec3(sg.getX() + 0.5 - center.x, 0.0, sg.getZ() + 0.5 - center.z);
                    if (out.lengthSqr() > 0.04) {
                        Vec3 n = out.normalize().scale(0.14 + rng.nextDouble() * 0.14);
                        fb.setDeltaMovement(n.x, 0.08 + rng.nextDouble() * 0.12, n.z);
                    }
                    immediateDrops++;
                } else {
                    level.scheduleTick(sg, gs.getBlock(), 1 + rng.nextInt(4));
                }
            }
        }

        // 2f. Clean up any newly-exposed bare support pins or mid-air chests!
        tickIntegrityCleanup(level);

        // 3. Cluster TNT spawns 5 bouncing mini-TNTs!
        if (type == TntType.CLUSTER) {
            for (int k = 0; k < 5; k++) {
                double ang = (Math.PI * 2.0 * k) / 5.0 + rng.nextDouble() * 0.35;
                Vec3 vel = new Vec3(Math.cos(ang) * 0.48, 0.52 + rng.nextDouble() * 0.22, Math.sin(ang) * 0.48);
                int miniFuse = 18 + rng.nextInt(9);
                spawnTrackedTnt(level, center.add(0, 0.5, 0), vel, ownerId, TntType.CLUSTER_MINI, miniFuse, false);
            }
        }

        // 4. Player damage, knockback & void-kill credit (50% self-damage reduction; Launch TNT max 1.5 HP; TNT Sword/Mace ZERO self-hit!)
        double dmgRadius = blastRadius + 2.2;
        AABB hitBox = new AABB(
                center.x - dmgRadius, center.y - dmgRadius, center.z - dmgRadius,
                center.x + dmgRadius, center.y + dmgRadius, center.z + dmgRadius
        );
        ServerPlayer ownerPlayer = ownerId != null ? server.getPlayerList().getPlayer(ownerId) : null;
        DamageSource ds = level.damageSources().explosion(ownerPlayer, ownerPlayer);

        for (ServerPlayer victim : level.getEntitiesOfClass(ServerPlayer.class, hitBox,
                p -> !p.isRemoved() && !isGhost(p.getUUID()) && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL)) {
            Vec3 vPos = victim.position().add(0, 0.9, 0);
            double dist = vPos.distanceTo(center);
            if (dist > dmgRadius) continue;

            boolean isSelf = ownerId != null && ownerId.equals(victim.getUUID());
            if (isSelf && (type == TntType.TNT_SWORD || type == TntType.EXPLOSIVE_MACE)) {
                continue; // Melee explosive weapons never hurt or knock back their own wielder!
            }

            double falloff = Math.max(0.25, 1.0 - (dist / dmgRadius));
            float damage = (float) (maxDamage * falloff);
            if (isSelf) {
                damage *= type.selfDamageMult;
                if (type == TntType.LAUNCH) {
                    damage = Math.min(LAUNCH_TNT_MAX_SELF_DAMAGE, damage);
                }
            } else if (ownerId != null) {
                TntPlayer tp = activePlayers.get(victim.getUUID());
                if (tp != null) {
                    tp.lastAttacker = ownerId;
                    tp.lastAttackedTick = tickCount;
                }
            }

            if (damage > 0.1f) {
                victim.hurtServer(level, ds, damage);
            }

            // Crisp controlled blast knockback (super-jump on LAUNCH, sky-fling on BLACK_HOLE!)
            Vec3 pushDir = victim.position().add(0, 0.5, 0).subtract(center);
            if (pushDir.lengthSqr() < 0.04) {
                Vec3 look = victim.getLookAngle();
                pushDir = new Vec3(look.x, 0.9, look.z);
            }
            Vec3 norm = pushDir.normalize();
            double kbMag = knockback * (0.45 + 0.55 * falloff);
            double vy;
            if (type == TntType.LAUNCH) {
                Vec3 look = victim.getLookAngle();
                double hLen = Math.hypot(look.x, look.z);
                double hx = isSelf && hLen > 0.1 ? (look.x / hLen) * 1.15 : norm.x * kbMag;
                double hz = isSelf && hLen > 0.1 ? (look.z / hLen) * 1.15 : norm.z * kbMag;
                vy = isSelf ? 1.40 : Math.max(1.15, kbMag * 0.72);
                victim.setDeltaMovement(hx, vy, hz);
            } else if (type == TntType.BLACK_HOLE) {
                victim.setDeltaMovement(norm.x * kbMag * 0.95, Math.max(1.45, kbMag * 0.75), norm.z * kbMag * 0.95);
            } else {
                vy = Math.min(1.25, Math.max(0.45, norm.y * kbMag + 0.45));
                victim.setDeltaMovement(victim.getDeltaMovement().add(norm.x * kbMag, vy, norm.z * kbMag));
            }
            victim.fallDistance = 0.0;
            if (victim.connection != null) {
                victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
            }
        }
    }

    // --- Island Collapse, Crumbling Footsteps, Orphan Pin Cleanup & Chest Refill ---

    public int triggerCollapseWave(MinecraftServer server, ServerLevel level, int count, boolean announce) {
        if (builtArena == null || level == null) return 0;
        List<BlockPos> order = builtArena.collapseOrderColumns();
        int broken = 0;
        while (collapseCursor < order.size() && broken < count) {
            BlockPos col = order.get(collapseCursor++);
            BlockPos pinPos = col.below();
            BlockPos topPos = col.above();
            BlockState pinState = level.getBlockState(pinPos);
            BlockState lowerState = level.getBlockState(col);
            BlockState topState = level.getBlockState(topPos);

            boolean hadPin = TntFallArenaBuilder.isSupportBlock(pinState);
            boolean hadLower = TntFallArenaBuilder.isGravityBlock(lowerState);
            boolean hadTop = TntFallArenaBuilder.isGravityBlock(topState);
            if (!hadPin && !hadLower && !hadTop) continue;

            if (hadPin) {
                level.setBlock(pinPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            if (hadLower) {
                FallingBlockEntity fb = FallingBlockEntity.fall(level, col, lowerState);
                fb.disableDrop();
            } else if (hadTop) {
                FallingBlockEntity fb = FallingBlockEntity.fall(level, topPos, topState);
                fb.disableDrop();
            }
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    col.getX() + 0.5, col.getY() + 0.3, col.getZ() + 0.5, 2, 0.25, 0.25, 0.25, 0.02);
            if (broken == 0) {
                level.playSound(null, col, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.9f, 0.8f);
            }
            broken++;
            totalCollapseBlocksBroken++;
        }
        if (announce && server != null) {
            broadcast(server, Component.literal("⚠ Island Collapse Wave dropped " + broken + " gravity columns!").withStyle(ChatFormatting.GOLD));
        }
        return broken;
    }

    /** During Collapse Phase 1+, sprinting across unsupported floating sand shakes blocks loose behind your heels! */
    private void tickCrumblingFootsteps(MinecraftServer server, ServerLevel level, double crumbleChance) {
        RandomSource rng = level.getRandom();
        for (TntPlayer tp : activePlayers.values()) {
            if (tp.eliminated) continue;
            ServerPlayer sp = server.getPlayerList().getPlayer(tp.uuid);
            if (sp == null || sp.isRemoved() || sp.level() != level) continue;
            if (sp.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !sp.onGround()) continue;
            Vec3 vel = sp.getDeltaMovement();
            double horizSpeedSqr = vel.x * vel.x + vel.z * vel.z;
            if (horizSpeedSqr < 0.015) continue; // Only shakes loose while actively running/sprinting!
            if (rng.nextDouble() >= crumbleChance) continue;

            // Shake loose the floating column 1 step behind the player's stride so they feel the chase!
            double invLen = 1.0 / Math.sqrt(horizSpeedSqr);
            int bx = (int) Math.floor(sp.getX() - vel.x * invLen * 0.95);
            int by = (int) Math.floor(sp.getY() - 0.25);
            int bz = (int) Math.floor(sp.getZ() - vel.z * invLen * 0.95);
            BlockPos footPos = new BlockPos(bx, by, bz);
            BlockState footState = level.getBlockState(footPos);
            if (!TntFallArenaBuilder.isGravityBlock(footState)) continue;

            // Find the lowest unsupported gravity block in this column (1 or 2 blocks thick)
            BlockPos target = footPos;
            BlockState targetState = footState;
            if (TntFallArenaBuilder.isGravityBlock(level.getBlockState(footPos.below()))) {
                target = footPos.below();
                targetState = level.getBlockState(target);
            }
            if (!FallingBlock.isFree(level.getBlockState(target.below()))) continue;

            level.scheduleTick(target, targetState.getBlock(), 6);
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, footState),
                    footPos.getX() + 0.5, footPos.getY() + 0.1, footPos.getZ() + 0.5,
                    6, 0.3, 0.1, 0.3, 0.02);
            level.playSound(null, footPos, SoundEvents.SAND_STEP, SoundSource.BLOCKS, 0.65f, 0.7f);
        }
    }

    /** Immediately shatters bare orphaned support pins &amp; spills any chests whose floor vanished. */
    private void tickIntegrityCleanup(ServerLevel level) {
        if (builtArena == null || level == null) return;
        for (BlockPos pin : builtArena.supportSet()) {
            if (!TntFallArenaBuilder.isSupportBlock(level.getBlockState(pin))) continue;
            BlockState above1 = level.getBlockState(pin.above());
            BlockState above2 = level.getBlockState(pin.above(2));
            if (!TntFallArenaBuilder.isGravityBlock(above1) && !TntFallArenaBuilder.isGravityBlock(above2)) {
                level.setBlock(pin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        pin.getX() + 0.5, pin.getY() + 0.5, pin.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.01);
            }
        }
        for (TntFallArenaBuilder.ChestAnchor anchor : builtArena.chests()) {
            BlockPos cp = anchor.pos();
            if (!level.getBlockState(cp).is(Blocks.CHEST)) continue;
            if (level.getBlockState(cp.below()).isAir()) {
                BlockEntity be = level.getBlockEntity(cp);
                if (be instanceof ChestBlockEntity chest) {
                    Containers.dropContents(level, cp, chest);
                    chest.clearContent();
                }
                level.setBlock(cp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    public int refillAllSurvivingChests(MinecraftServer server, ServerLevel level) {
        if (builtArena == null || level == null) return 0;
        chestRefillDone = true;
        int refilled = 0;
        RandomSource rng = level.getRandom();
        for (TntFallArenaBuilder.ChestAnchor anchor : builtArena.chests()) {
            BlockEntity be = level.getBlockEntity(anchor.pos());
            if (be instanceof ChestBlockEntity chest) {
                TntFallLootTable.fillChest(chest, TntFallLootTable.ChestTier.REFILL, rng, server.registryAccess());
                refilled++;
            }
        }
        broadcast(server, Component.literal("✦ CHESTS REFILLED! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(refilled + " surviving chests restocked with Nukes, Black-Holes & Airstrikes!").withStyle(ChatFormatting.YELLOW)));
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) {
                SoundHelper.sendTitle(sp,
                        Component.literal("✦ CHESTS REFILLED! ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("Nukes, Black-Holes & Airstrikes restocked!").withStyle(ChatFormatting.YELLOW),
                        4, 32, 8);
                SoundHelper.play(sp, SoundEvents.CHEST_OPEN, 1.0f, 1.2f);
            }
        }
        return refilled;
    }

    public boolean toggleAdminTntRainChaos() {
        adminTntRainChaos = !adminTntRainChaos;
        return adminTntRainChaos;
    }

    private void manageFallingBlockEntities(ServerLevel level) {
        BlockPos o = TntFallArenaBuilder.ARENA_ORIGIN;
        AABB box = new AABB(o.getX() - 80, TntFallArenaBuilder.VOID_Y - 40, o.getZ() - 80,
                o.getX() + 80, o.getY() + 50, o.getZ() + 80);
        List<FallingBlockEntity> falling = level.getEntitiesOfClass(FallingBlockEntity.class, box, e -> !e.isRemoved());
        List<FallingBlockEntity> active = new ArrayList<>();
        for (FallingBlockEntity fb : falling) {
            fb.disableDrop();
            if (fb.getY() < TntFallArenaBuilder.VOID_Y - 12 || fb.time > 220) {
                fb.discard();
            } else {
                active.add(fb);
            }
        }
        if (active.size() > MAX_ACTIVE_FALLING_BLOCKS) {
            active.sort(Comparator.comparingDouble(Entity::getY));
            int excess = active.size() - MAX_ACTIVE_FALLING_BLOCKS;
            for (int i = 0; i < excess; i++) {
                active.get(i).discard();
            }
        }
        // Also discard any falling block item drops that slipped through in the void
        for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box, e -> !e.isRemoved() && e.getY() < TntFallArenaBuilder.VOID_Y)) {
            ie.discard();
        }
    }

    // --- Spawning Tracked TNTs & Flares ---

    private PrimedTnt spawnTrackedTnt(
            ServerLevel level,
            Vec3 pos,
            Vec3 velocity,
            UUID ownerId,
            TntType type,
            int fuseTicks,
            boolean detonateOnImpact
    ) {
        ServerPlayer owner = ownerId != null && level.getServer() != null
                ? level.getServer().getPlayerList().getPlayer(ownerId) : null;
        PrimedTnt tnt = new PrimedTnt(level, pos.x, pos.y, pos.z, owner);
        tnt.setFuse(fuseTicks + 15);
        tnt.setDeltaMovement(velocity);
        level.addFreshEntity(tnt);
        activeTnts.add(new TrackedTnt(tnt, ownerId, type, fuseTicks, detonateOnImpact));
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0f,
                type == TntType.NUKE ? 0.7f : (type == TntType.LAUNCH ? 1.4f : 1.05f));
        return tnt;
    }

    private boolean consumeOne(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return false;
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        player.containerMenu.broadcastChanges();
        return true;
    }

    // --- Gameplay Hooks (TNT Sword, Explosive Mace, Auto-Lit TNT, 8 Custom TNTs, Leaf-Only Bridges!) ---

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (state != State.ACTIVE || isGhost(player.getUUID()) || target == null || !target.isAlive()) {
            return InteractionResult.PASS;
        }
        if (target instanceof ServerPlayer spTarget && isGhost(spTarget.getUUID())) {
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || player.getCooldowns().isOnCooldown(held)) {
            return InteractionResult.PASS;
        }
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();
        if (server == null) return InteractionResult.PASS;

        if (TntFallItems.isTntSword(held)) {
            player.getCooldowns().addCooldown(held, 30); // 1.5s explosive strike cooldown
            detonateCustomExplosion(server, level, target.position().add(0.0, 0.5, 0.0),
                    player.getUUID(), TntType.TNT_SWORD);
            return InteractionResult.PASS; // Still apply normal iron sword hit!
        }
        if (TntFallItems.isExplosiveMace(held)) {
            double fallDist = player.fallDistance;
            player.getCooldowns().addCooldown(held, 40); // 2.0s seismic smash cooldown
            detonateMaceExplosion(server, level, target.position().add(0.0, 0.4, 0.0),
                    player.getUUID(), fallDist);
            if (fallDist >= 2.0) {
                player.fallDistance = 0.0;
                player.setDeltaMovement(player.getDeltaMovement().x * 0.5, 0.48, player.getDeltaMovement().z * 0.5);
                if (player.connection != null) {
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
                SoundHelper.sendTitle(
                        player,
                        Component.literal("EXPLOSIVE MACE").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("Seismic smash!").withStyle(ChatFormatting.YELLOW),
                        2, 20, 6
                );
            }
            return InteractionResult.PASS; // Still apply normal Mace hit!
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        String id = TntFallItems.getItemId(held);
        if (id.isEmpty()) return InteractionResult.PASS;

        long readyAt = itemCooldownUntil.getOrDefault(player.getUUID(), 0L);
        if (tickCount < readyAt) return InteractionResult.SUCCESS;

        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        return switch (id) {
            case TntFallItems.ID_THROWABLE_TNT -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 6L);
                consumeOne(player, hand);
                spawnTrackedTnt(level, eye.add(look.scale(0.6)), look.scale(1.38).add(0, 0.22, 0),
                        player.getUUID(), TntType.THROWABLE, TntType.THROWABLE.fuseTicks, true);
                yield InteractionResult.SUCCESS;
            }
            case TntFallItems.ID_CLUSTER_TNT -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 8L);
                consumeOne(player, hand);
                spawnTrackedTnt(level, eye.add(look.scale(0.6)), look.scale(1.10).add(0, 0.22, 0),
                        player.getUUID(), TntType.CLUSTER, TntType.CLUSTER.fuseTicks, false);
                yield InteractionResult.SUCCESS;
            }
            case TntFallItems.ID_LAUNCH_TNT -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 8L);
                consumeOne(player, hand);
                spawnTrackedTnt(level, player.position().add(0, 0.4, 0), Vec3.ZERO,
                        player.getUUID(), TntType.LAUNCH, TntType.LAUNCH.fuseTicks, false);
                yield InteractionResult.SUCCESS;
            }
            case TntFallItems.ID_BLACKHOLE_TNT -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 10L);
                consumeOne(player, hand);
                spawnTrackedTnt(level, eye.add(look.scale(0.6)), look.scale(1.18).add(0, 0.22, 0),
                        player.getUUID(), TntType.BLACK_HOLE, TntType.BLACK_HOLE.fuseTicks, false);
                SoundHelper.sendTitle(
                        player,
                        Component.literal("BLACK-HOLE TNT").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                        Component.literal("Singularity deployed!").withStyle(ChatFormatting.AQUA),
                        2, 22, 6
                );
                yield InteractionResult.SUCCESS;
            }
            case TntFallItems.ID_NUKE_TNT -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 12L);
                consumeOne(player, hand);
                spawnTrackedTnt(level, player.position().add(0, 0.35, 0), Vec3.ZERO,
                        player.getUUID(), TntType.NUKE, TntType.NUKE.fuseTicks, false);
                SoundHelper.sendTitleAll(
                        getOnlineParticipants(level.getServer()),
                        Component.literal("MEGA NUKE").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                        Component.literal("Take cover!").withStyle(ChatFormatting.RED),
                        2, 30, 8
                );
                yield InteractionResult.SUCCESS;
            }
            case TntFallItems.ID_AIRSTRIKE -> {
                itemCooldownUntil.put(player.getUUID(), tickCount + 12L);
                consumeOne(player, hand);
                Snowball flare = new Snowball(level, player, new ItemStack(Items.SNOWBALL));
                flare.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.55f, 0.5f);
                level.addFreshEntity(flare);
                activeFlares.add(new TrackedAirstrikeFlare(flare, player.getUUID()));
                SoundHelper.play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.9f, 1.3f);
                SoundHelper.sendTitle(
                        player,
                        Component.literal("AIRSTRIKE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("Incoming!").withStyle(ChatFormatting.GOLD),
                        2, 22, 6
                );
                yield InteractionResult.SUCCESS;
            }
            default -> InteractionResult.PASS;
        };
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        ServerLevel level = (ServerLevel) player.level();
        BlockPos clickedPos = hit.getBlockPos();
        BlockState clickedState = level.getBlockState(clickedPos);

        // Allow opening chests cleanly!
        if (clickedState.is(Blocks.CHEST) && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        // Explosive Mace Ground Slam when diving onto an island deck (fallDistance >= 2.5m)!
        if (TntFallItems.isExplosiveMace(held) && !player.getCooldowns().isOnCooldown(held) && player.fallDistance >= 2.5) {
            MinecraftServer server = level.getServer();
            if (server != null) {
                double fallDist = player.fallDistance;
                player.fallDistance = 0.0;
                player.getCooldowns().addCooldown(held, 60); // 3.0s ground-slam cooldown
                detonateMaceExplosion(server, level, Vec3.atCenterOf(clickedPos).add(0.0, 0.5, 0.0),
                        player.getUUID(), fallDist);
                SoundHelper.sendTitle(
                        player,
                        Component.literal("EXPLOSIVE MACE").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("Ground slam!").withStyle(ChatFormatting.YELLOW),
                        2, 20, 6
                );
                return InteractionResult.SUCCESS;
            }
        }

        String id = TntFallItems.getItemId(held);
        BlockPos placePos = clickedPos.relative(hit.getDirection());
        int maxBuildY = TntFallArenaBuilder.ARENA_ORIGIN.getY() + TntFallArenaBuilder.LOBBY_OFFSET_Y - 4;

        // 1. Auto-Lit Regular TNT (or plain vanilla TNT) -> immediate 2.0s PrimedTnt!
        if (TntFallItems.ID_AUTO_TNT.equals(id) || held.is(Items.TNT)) {
            TntType type = switch (id) {
                case TntFallItems.ID_CLUSTER_TNT -> TntType.CLUSTER;
                case TntFallItems.ID_NUKE_TNT -> TntType.NUKE;
                default -> TntType.NORMAL;
            };
            consumeOne(player, hand);
            spawnTrackedTnt(level, new Vec3(placePos.getX() + 0.5, placePos.getY() + 0.05, placePos.getZ() + 0.5),
                    new Vec3(0, 0.16, 0), player.getUUID(), type, type.fuseTicks, false);
            if (type == TntType.NUKE) {
                SoundHelper.sendTitleAll(
                        getOnlineParticipants(level.getServer()),
                        Component.literal("MEGA NUKE").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                        Component.literal("Take cover!").withStyle(ChatFormatting.RED),
                        2, 30, 8
                );
            }
            return InteractionResult.SUCCESS;
        }

        // 2. Launch / Black-Hole / Throwable / Airstrike clicked against a block
        if (TntFallItems.ID_LAUNCH_TNT.equals(id)) {
            consumeOne(player, hand);
            spawnTrackedTnt(level, new Vec3(placePos.getX() + 0.5, placePos.getY() + 0.05, placePos.getZ() + 0.5),
                    Vec3.ZERO, player.getUUID(), TntType.LAUNCH, TntType.LAUNCH.fuseTicks, false);
            return InteractionResult.SUCCESS;
        }
        if (TntFallItems.ID_BLACKHOLE_TNT.equals(id)) {
            consumeOne(player, hand);
            spawnTrackedTnt(level, new Vec3(placePos.getX() + 0.5, placePos.getY() + 0.05, placePos.getZ() + 0.5),
                    Vec3.ZERO, player.getUUID(), TntType.BLACK_HOLE, TntType.BLACK_HOLE.fuseTicks, false);
            return InteractionResult.SUCCESS;
        }
        if (TntFallItems.ID_THROWABLE_TNT.equals(id) || TntFallItems.ID_AIRSTRIKE.equals(id)) {
            return onUseItem(player, hand);
        }

        // 3. TNT Landmine placement!
        if (TntFallItems.ID_LANDMINE.equals(id)) {
            if (placePos.getY() >= maxBuildY || !level.getBlockState(placePos).isAir()
                    || level.getBlockState(placePos.below()).isAir()) {
                return InteractionResult.FAIL;
            }
            consumeOne(player, hand);
            level.setBlock(placePos, Blocks.CRIMSON_PRESSURE_PLATE.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            armedLandmines.add(new ArmedLandmine(placePos, player.getUUID()));
            level.playSound(null, placePos, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, SoundSource.BLOCKS, 0.8f, 1.3f);
            SoundHelper.sendTitle(
                    player,
                    Component.literal("LANDMINE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("Placed!").withStyle(ChatFormatting.GRAY),
                    2, 18, 5
            );
            return InteractionResult.SUCCESS;
        }

        // 4. Bridging Blocks: STRICTLY LEAVES ONLY — every placed leaf decays in 8-10 seconds!
        if (held.getItem() instanceof BlockItem blockItem) {
            Block blk = blockItem.getBlock();
            if (blk instanceof LeavesBlock) {
                if (placePos.getY() >= maxBuildY || !level.getBlockState(placePos).canBeReplaced()) {
                    return InteractionResult.FAIL;
                }
                AABB blockBox = new AABB(placePos);
                if (player.getBoundingBox().intersects(blockBox)) {
                    return InteractionResult.FAIL;
                }
                consumeOne(player, hand);
                BlockState leafState = blk.defaultBlockState();
                if (leafState.hasProperty(LeavesBlock.PERSISTENT)) {
                    leafState = leafState.setValue(LeavesBlock.PERSISTENT, true);
                }
                level.setBlock(placePos, leafState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.playSound(null, placePos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.9f, 1.1f);
                int decayTicks = LEAF_DECAY_MIN_TICKS
                        + level.getRandom().nextInt(LEAF_DECAY_MAX_TICKS - LEAF_DECAY_MIN_TICKS + 1);
                leafDecayMap.put(placePos.immutable(), new LeafDecayEntry(placePos.immutable(), decayTicks, ++leafBreakerIdSeed));
                return InteractionResult.SUCCESS;
            }
            SoundHelper.sendActionBar(player, Component.literal("Only Leaves & TNT can be placed in TNT Fall!").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return false;
        }
        if (pos.getY() >= TntFallArenaBuilder.ARENA_ORIGIN.getY() + TntFallArenaBuilder.LOBBY_OFFSET_Y - 3) {
            return false;
        }
        ServerLevel level = (ServerLevel) player.level();
        LeafDecayEntry removed = leafDecayMap.remove(pos);
        if (removed != null && removed.lastStage >= 0) {
            broadcastBreakStage(level, removed.breakerId, pos, -1);
        }
        // If mining the gravity block resting on one of the rare fragile pins, shatter the pin too!
        if (TntFallArenaBuilder.isGravityBlock(level.getBlockState(pos))) {
            BlockPos below = pos.below();
            if (TntFallArenaBuilder.isSupportBlock(level.getBlockState(below))) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        return true;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.ACTIVE || isGhost(victim.getUUID())) {
            return false;
        }
        if (dropGraceTicks > 0 && source.is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer sp && !sp.getUUID().equals(victim.getUUID())) {
            TntPlayer tp = activePlayers.get(victim.getUUID());
            if (tp != null) {
                tp.lastAttacker = sp.getUUID();
                tp.lastAttackedTick = tickCount;
            }
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.ACTIVE || isGhost(victim.getUUID())) {
            return false;
        }
        MinecraftServer server = victim.level().getServer();
        if (server != null) {
            eliminatePlayer(victim, server, (ServerLevel) victim.level(), false);
        }
        return false; // Intercept death cleanly -> spectator ghost without death screen!
    }

    private void eliminatePlayer(ServerPlayer victim, MinecraftServer server, ServerLevel level, boolean voidDeath) {
        TntPlayer tp = activePlayers.get(victim.getUUID());
        if (tp == null || tp.eliminated) return;
        tp.eliminated = true;
        spectatorGhosts.add(victim.getUUID());

        UUID killerId = (tp.lastAttacker != null && (tickCount - tp.lastAttackedTick) <= COMBAT_CREDIT_WINDOW_TICKS)
                ? tp.lastAttacker : null;
        String killerName = null;
        if (killerId != null) {
            TntPlayer kp = activePlayers.get(killerId);
            if (kp != null) kp.kills++;
            ServerPlayer killer = server.getPlayerList().getPlayer(killerId);
            if (killer != null) {
                killerName = killer.getPlainTextName();
                SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
            }
        }

        Component msg = killerName != null
                ? Component.literal("☄ " + victim.getPlainTextName()).withStyle(ChatFormatting.RED)
                        .append(Component.literal(voidDeath ? " was blasted into the void by " : " was blown up by ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(killerName + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                : Component.literal("☄ " + victim.getPlainTextName()).withStyle(ChatFormatting.RED)
                        .append(Component.literal(voidDeath ? " fell into the void!" : " exploded!").withStyle(ChatFormatting.GRAY));
        broadcast(server, msg);

        prepareSpectator(victim, level);
        SoundHelper.sendTitle(victim,
                Component.literal("ELIMINATED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Spectating remaining players...").withStyle(ChatFormatting.GRAY),
                4, 40, 10);
        checkWinCondition(server);
        updateBossBar();
    }

    private void prepareSpectator(ServerPlayer player, ServerLevel level) {
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.clearFire();
        player.fallDistance = 0.0;
        player.getInventory().clearContent();
        player.setGameMode(GameType.SPECTATOR);
        Vec3 specPos = builtArena != null ? builtArena.lobbySpawn()
                : new Vec3(0.5, TntFallArenaBuilder.ARENA_ORIGIN.getY() + 20.0, 0.5);
        player.teleportTo(level, specPos.x, specPos.y, specPos.z, Set.of(), 0.0f, 35.0f, true);
    }

    private void checkWinCondition(MinecraftServer server) {
        if (state != State.ACTIVE) return;
        List<TntPlayer> alive = new ArrayList<>();
        for (TntPlayer tp : activePlayers.values()) {
            if (!tp.eliminated) alive.add(tp);
        }
        boolean ended = soloMode ? alive.isEmpty() : alive.size() <= 1;
        if (!ended) return;

        state = State.ENDING;
        endingSecondsRemaining = soloMode ? ENDING_SECONDS_SOLO : ENDING_SECONDS_MULTI;
        ServerPlayer winner = (!alive.isEmpty()) ? server.getPlayerList().getPlayer(alive.getFirst().uuid) : null;
        String winText = winner != null ? winner.getPlainTextName() + " WINS TNT FALL!" : "ROUND COMPLETE!";
        broadcast(server, Component.literal("★ " + winText + " ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) {
                SoundHelper.sendTitle(sp,
                        Component.literal("★ VICTORY! ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal(winText).withStyle(ChatFormatting.YELLOW),
                        5, 60, 10);
                SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
            }
        }
        updateBossBar();
    }

    // --- Helpers & HUD ---

    private int countAlivePlayers() {
        int c = 0;
        for (TntPlayer tp : activePlayers.values()) {
            if (!tp.eliminated) c++;
        }
        return c;
    }

    private void keepLobbyPlayersSafe(MinecraftServer server, ServerLevel level) {
        if (builtArena == null) return;
        Vec3 lobby = builtArena.lobbySpawn();
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null && sp.level() == level && sp.getY() < lobby.y - 6.0) {
                sp.fallDistance = 0.0;
                sp.teleportTo(level, lobby.x, lobby.y, lobby.z, Set.of(), 0.0f, 15.0f, true);
            }
        }
    }

    private void updateBossBar() {
        switch (state) {
            case WAITING -> {
                int req = requiredReadyCount(participants.size());
                bossBar.setName(Component.literal("☄ TNT Fall • " + currentMapSize.getMapName()
                        + " • Ready " + readyPlayers.size() + "/" + req + " ☄").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                bossBar.setProgress(Math.min(1.0f, readyPlayers.size() / (float) Math.max(1, req)));
                bossBar.setColor(BossEvent.BossBarColor.RED);
            }
            case STARTING -> {
                bossBar.setName(Component.literal("☄ TNT Fall • Starting in " + countdownSeconds + "s! ☄")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setProgress(Math.max(0.0f, countdownSeconds / 5.0f));
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            }
            case CAGE_COUNTDOWN -> {
                bossBar.setName(Component.literal("☄ TNT Fall • Dropping into Gravity Islands! ☄")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                bossBar.setProgress(1.0f);
                bossBar.setColor(BossEvent.BossBarColor.RED);
            }
            case ACTIVE -> {
                String eventStr = elapsedMatchSeconds < COLLAPSE_PHASE1_SECONDS
                        ? "Collapse in " + (COLLAPSE_PHASE1_SECONDS - elapsedMatchSeconds) + "s"
                        : (!chestRefillDone
                                ? "Refill in " + Math.max(0, CHEST_REFILL_SECONDS - elapsedMatchSeconds) + "s"
                                : (elapsedMatchSeconds < COLLAPSE_PHASE2_SECONDS
                                        ? "Hyper-Collapse in " + (COLLAPSE_PHASE2_SECONDS - elapsedMatchSeconds) + "s"
                                        : "HYPER-COLLAPSE!"));
                bossBar.setName(Component.literal("☄ TNT Fall • Alive: " + countAlivePlayers() + " • " + eventStr + " ☄")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setProgress(Math.max(0.05f, countAlivePlayers() / (float) Math.max(1, initialPlayerCount)));
                bossBar.setColor(elapsedMatchSeconds >= COLLAPSE_PHASE1_SECONDS ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
            }
            case ENDING -> {
                bossBar.setName(Component.literal("★ TNT Fall • Resetting in " + endingSecondsRemaining + "s ★")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                bossBar.setProgress(1.0f);
                bossBar.setColor(BossEvent.BossBarColor.GREEN);
            }
        }
    }

    public void adminResetMatch(MinecraftServer server) {
        resetToLobby(server);
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        lines.add("§7Map: §e" + currentMapSize.getMapName());
        if (state == State.ACTIVE) {
            TntPlayer tp = activePlayers.get(viewer.getUUID());
            lines.add("§7Alive: §a" + countAlivePlayers() + "§7/" + initialPlayerCount);
            lines.add("§7Kills: §c" + (tp != null ? tp.kills : 0));
            lines.add("§7Leaf Bridges: §2" + leafDecayMap.size());
            lines.add(chestRefillDone ? "§6Chests: REFILLED" : "§7Refill: §e" + Math.max(0, CHEST_REFILL_SECONDS - elapsedMatchSeconds) + "s");
        } else {
            lines.add("§7Players: §b" + participants.size() + "§7/" + currentMapSize.getMaxPlayers());
            lines.add("§7Ready: §a" + readyPlayers.size() + "§7/" + requiredReadyCount(participants.size()));
            lines.add("§eRight-click §6★ Ready Up!");
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "TNT Fall",
                getStatusBadge(),
                lines
        );
    }

    private List<ServerPlayer> getOnlineParticipants(MinecraftServer server) {
        List<ServerPlayer> list = new ArrayList<>();
        if (server == null) return list;
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) list.add(sp);
        }
        return list;
    }

    private void broadcast(MinecraftServer server, Component msg) {
        if (server == null) return;
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) sp.sendSystemMessage(msg);
        }
    }

    private void playGlobalSound(MinecraftServer server, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        if (server == null) return;
        for (UUID pid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) SoundHelper.play(sp, sound, vol, pitch);
        }
    }

    private static void warmChunks(ServerLevel level, BlockPos center) {
        int cx = center.getX() >> 4;
        int cz = center.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(cx + dx, cz + dz, ChunkStatus.FULL, true);
            }
        }
    }
}
