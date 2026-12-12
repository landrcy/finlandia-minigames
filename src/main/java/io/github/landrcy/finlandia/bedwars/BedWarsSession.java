package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.BridgeEggTracker;
import io.github.landrcy.finlandia.core.FireballRules;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Complete Hypixel-style bare-bones BedWars session engine:
 * generators, beds, dual custom villager GUIs, diamond upgrades, traps, sounds,
 * fireball/TNT safe explosions, Adventure Ghost Mode (fly + invisible + weakness + no pickup),
 * lethal Nothing Block border handling, 5s respawn, and full arena reset.
 */
public final class BedWarsSession {

    public enum State {
        WAITING,
        STARTING,
        ACTIVE,
        ENDING
    }

    public enum ShopNpcKind {
        ITEM_SHOP,
        UPGRADE_SHOP
    }

    private record TrackedTnt(UUID entityUuid, UUID placerUuid) {}

    private static final int MAX_PLAYERS = 16;
    private static final int COUNTDOWN_SECONDS = 10;
    private static final int RESPAWN_TICKS = 5 * 20;
    private static final int ENDING_SECONDS = 6;
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20;
    private static final long FIREBALL_COOLDOWN_TICKS = 8L;
    private static final long BRIDGE_EGG_COOLDOWN_TICKS = 6L;
    private static final long BEDBUG_COOLDOWN_TICKS = 6L;
    private static final long RIDE_PEARL_COOLDOWN_TICKS = 10L;
    public static final int MAGIC_MILK_DURATION_TICKS = 30 * 20;
    public static final int VOID_TOTEM_BLINDNESS_TICKS = 20;
    public static final float VOID_TOTEM_RESCUE_HP = 6.0f; // 3 Hearts!
    public static final double VOID_TOTEM_HEART_PENALTY_HP = 4.0; // -2 heart containers per activation for that life!

    private final MinecraftServer server;
    private BedWarsArena arena;
    private final PlayerStateStore playerStates;

    private State state = State.WAITING;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, BedWarsTeamColor> preferredTeams = new HashMap<>();
    private final Map<BedWarsTeamColor, BedWarsTeamState> teamStates = new EnumMap<>(BedWarsTeamColor.class);
    private final Map<UUID, BedWarsPlayerState> playerGameStates = new LinkedHashMap<>();
    private final Map<UUID, Long> lastFireballTick = new HashMap<>();
    private final Map<UUID, Long> lastBridgeEggTick = new HashMap<>();
    private final Map<UUID, Long> lastBedbugTick = new HashMap<>();
    private final Map<UUID, Long> lastRidePearlTick = new HashMap<>();

    private final Map<UUID, ShopNpcKind> shopNpcs = new HashMap<>();
    private final List<UUID> hologramEntities = new ArrayList<>();
    private final List<BedWarsGenerator.ForgeGenerator> forgeGenerators = new ArrayList<>();
    private final List<BedWarsGenerator.TieredGenerator> tieredGenerators = new ArrayList<>();
    private final List<TrackedTnt> trackedTnts = new ArrayList<>();
    private final DecayGrateTracker decayGrates = new DecayGrateTracker();
    private final SonicBoomAbility sonicBooms = new SonicBoomAbility();
    private final PlayerFinderTracker playerFinders = new PlayerFinderTracker();
    private final BridgeEggTracker bridgeEggs = new BridgeEggTracker();
    private final PopUpTowerBuilder popUpTowers = new PopUpTowerBuilder();
    private final FrozenIceTracker frozenIce = new FrozenIceTracker();
    private final BedWarsMobTracker mobs = new BedWarsMobTracker();
    private BedWarsGameMode gameMode = BedWarsGameMode.DEFAULT;

    private long tickCount = 0L;
    private int countdownSeconds = COUNTDOWN_SECONDS;
    private int elapsedMatchSeconds = 0;
    private int endingSecondsRemaining = 0;
    private int diamondTier = 1;
    private int emeraldTier = 1;
    private boolean bedsAutoDestroyed = false;
    private boolean applyingFireballBlastDamage = false;
    private boolean applyingSonicBoomDamage = false;

    public BedWarsSession(MinecraftServer server, BedWarsArena arena, PlayerStateStore playerStates) {
        this.server = server;
        this.arena = arena;
        this.playerStates = playerStates;
        this.gameMode = arena.getMapSize().isDuel1v1() ? BedWarsGameMode.MODE_1V1 : BedWarsGameMode.DEFAULT;
        for (BedWarsTeamColor color : BedWarsTeamColor.values()) {
            teamStates.put(color, new BedWarsTeamState(color));
        }
    }

    /**
     * Strictly more than 50% of {@code totalPlayers}: {@code (totalPlayers / 2) + 1}.
     * Examples: 1->1, 2->2, 3->2, 4->3, 5->3, 6->4, 7->4, 8->5, 12->7, 16->9.
     */
    public static int requiredReadyCount(int totalPlayers) {
        if (totalPlayers <= 0) {
            return 1;
        }
        return (totalPlayers / 2) + 1;
    }

    public BedWarsArena getArena() {
        return arena;
    }

    public BedWarsGameMode getGameMode() {
        return gameMode;
    }

    public PlayerFinderTracker getPlayerFinders() {
        return playerFinders;
    }

    public BridgeEggTracker getBridgeEggs() {
        return bridgeEggs;
    }

    public PopUpTowerBuilder getPopUpTowers() {
        return popUpTowers;
    }

    public FrozenIceTracker getFrozenIce() {
        return frozenIce;
    }

    public BedWarsMobTracker getMobs() {
        return mobs;
    }

    public BedWarsTeamColor getTeamOf(UUID uuid) {
        BedWarsPlayerState ps = playerGameStates.get(uuid);
        return ps != null ? ps.getTeam() : null;
    }

    public State getState() {
        return state;
    }

    public boolean isActive() {
        return state == State.ACTIVE;
    }

    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    public boolean isReady(UUID uuid) {
        return readyPlayers.contains(uuid);
    }

    public int getReadyCount() {
        return readyPlayers.size();
    }

    public int getRequiredReadyCount() {
        return requiredReadyCount(participants.size());
    }

    public boolean isGhost(UUID uuid) {
        if (state != State.ACTIVE && state != State.ENDING) {
            return false;
        }
        BedWarsPlayerState pState = playerGameStates.get(uuid);
        return pState != null && (pState.isRespawning() || pState.isPermanentlyEliminated());
    }

    public int getParticipantCount() {
        return participants.size();
    }

    public ServerLevel getLevel() {
        ServerLevel lvl = server.getLevel(arena.getDimension());
        return lvl != null ? lvl : server.overworld();
    }

    public Optional<BedWarsPlayerState> getPlayerState(UUID uuid) {
        return Optional.ofNullable(playerGameStates.get(uuid));
    }

    public BedWarsPlayerState getPlayerGameState(UUID uuid) {
        return playerGameStates.get(uuid);
    }

    // --- Joining, Ready-Up, Map Size, Gamemode, Team Preference, Leaving ---

    public boolean join(ServerPlayer player) {
        if (state != State.WAITING && state != State.STARTING) {
            player.sendSystemMessage(Component.literal("That BedWars match is already in progress!").withStyle(ChatFormatting.RED));
            return false;
        }
        int maxCap = Math.min(MAX_PLAYERS, gameMode.getMaxPlayers());
        if (participants.size() >= maxCap) {
            player.sendSystemMessage(Component.literal("Arena " + arena.getName() + " ("
                    + gameMode.getDisplayName() + ") is full (" + participants.size() + "/" + maxCap + ")!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("You are already in this BedWars arena!").withStyle(ChatFormatting.YELLOW));
            return false;
        }

        playerStates.captureIfAbsent(player);
        playerStates.prepareClean(player, GameType.ADVENTURE);
        Vec3 lobby = arena.getLobbySpawn();
        player.teleportTo(getLevel(), lobby.x, lobby.y, lobby.z, Set.of(), 0.0f, 0.0f, true);

        participants.add(player.getUUID());
        readyPlayers.remove(player.getUUID());
        io.github.landrcy.finlandia.hub.HubItems.giveBedWarsLobbyHotbar(player, false, arena.getMapSize(), gameMode);
        SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
        int req = getRequiredReadyCount();
        broadcast(Component.literal(player.getName().getString()).withStyle(ChatFormatting.AQUA)
                .append(Component.literal(" joined BedWars [" + gameMode.getDisplayName() + "]! ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("(" + participants.size() + "/" + maxCap + " • Ready: "
                        + readyPlayers.size() + "/" + req + ")").withStyle(ChatFormatting.YELLOW)));
        player.sendSystemMessage(Component.literal("Map: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(arena.getMapSize().getMapName() + " (" + gameMode.getDisplayName() + ")").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" — Right-click ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" (or /ready) when ready! Need ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(req + "/" + participants.size()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal(" players ready (>50% auto-readies everyone!).").withStyle(ChatFormatting.GRAY)));

        evaluateReadyCountdown();
        return true;
    }

    /**
     * Toggles a waiting-lobby player's Ready status and starts or cancels the match countdown
     * according to the 2/3 rounded-up ready threshold.
     */
    public boolean toggleReady(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!participants.contains(uuid)) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            return false;
        }

        boolean nowReady;
        if (readyPlayers.contains(uuid)) {
            readyPlayers.remove(uuid);
            nowReady = false;
        } else {
            readyPlayers.add(uuid);
            nowReady = true;
        }

        io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                player,
                io.github.landrcy.finlandia.hub.HubItems.ID_START_GAME,
                0,
                io.github.landrcy.finlandia.hub.HubItems.createReadyStar(nowReady)
        );

        int ready = readyPlayers.size();
        int total = participants.size();
        int req = requiredReadyCount(total);

        if (nowReady) {
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.35f);
            broadcast(Component.literal("✔ ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                    .append(Component.literal(player.getName().getString()).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" is READY! ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("(" + ready + "/" + total + " ready — need " + req + ")").withStyle(ChatFormatting.YELLOW)));
        } else {
            SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.75f);
            broadcast(Component.literal("✗ ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal(player.getName().getString()).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" is no longer ready. ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + ready + "/" + total + " ready — need " + req + ")").withStyle(ChatFormatting.YELLOW)));
        }

        evaluateReadyCountdown();
        return true;
    }

    /**
     * Switches the Bed Wars gamemode ({@code 1v1}, {@code 2v2}, {@code 3v3}, {@code 4v4},
     * {@code 1v1v1v1}, {@code 2v2v2v2}, {@code 3v3v3v3}, {@code 4v4v4v4}) while in lobby,
     * automatically syncing between Ruins (2-team) and 4-team maps when team count changes.
     */
    public boolean changeGameMode(ServerPlayer requester, BedWarsGameMode newMode) {
        if (newMode == null) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("You can only change the Bed Wars gamemode before the match starts!")
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }
        if (this.gameMode == newMode) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("Bed Wars gamemode is already ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(newMode.getDisplayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }

        this.gameMode = newMode;
        if (arena.getMapSize().getTeamCount() != newMode.getTeamCount()) {
            BedWarsMapSize syncedMap = newMode.isTwoTeam() ? BedWarsMapSize.DUEL : BedWarsMapSize.DEFAULT;
            rebuildMapInLobby(syncedMap);
        } else {
            for (ServerPlayer sp : getOnlineParticipants()) {
                io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                        sp,
                        io.github.landrcy.finlandia.hub.HubItems.ID_GAME_MODE,
                        3,
                        io.github.landrcy.finlandia.hub.HubItems.createGameModeItem(newMode)
                );
            }
        }

        String actor = requester != null ? requester.getName().getString() : "Server";
        broadcast(Component.literal(actor).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(" switched Bed Wars mode to ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(newMode.getDisplayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" on " + arena.getMapSize().getMapName() + "!").withStyle(ChatFormatting.YELLOW)));
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.25f);
        return true;
    }

    /**
     * Rebuilds the Bed Wars arena in-place to {@code newSize} while in lobby, keeping
     * {@link #gameMode}'s team count synced with the selected map.
     */
    public boolean changeMapSize(ServerPlayer requester, BedWarsMapSize newSize) {
        if (newSize == null) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("You can only change the Bed Wars map size before the match starts!")
                        .withStyle(ChatFormatting.RED));
            }
            return false;
        }
        if (arena.getMapSize() == newSize) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("The Bed Wars map is already set to ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(newSize.getDisplayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }

        if (this.gameMode.getTeamCount() != newSize.getTeamCount()) {
            this.gameMode = this.gameMode.withTeamCount(newSize.getTeamCount());
        }
        rebuildMapInLobby(newSize);

        String actor = requester != null ? requester.getName().getString() : "Server";
        broadcast(Component.literal(actor).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(" switched the Bed Wars map to ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(newSize.getMapName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" (" + gameMode.getDisplayName() + ")!").withStyle(ChatFormatting.YELLOW)));
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
        return true;
    }

    private void rebuildMapInLobby(BedWarsMapSize newSize) {
        ServerLevel level = getLevel();
        despawnManagedEntities(level);
        BedWarsMapBuilder.clearFullArenaBox(level, arena);
        this.arena = BedWarsMapBuilder.buildArena(level, arena.getName(), arena.getCenter(), newSize);

        Vec3 newLobby = arena.getLobbySpawn();
        preferredTeams.entrySet().removeIf(entry -> !newSize.hasTeam(entry.getValue()));
        for (ServerPlayer sp : getOnlineParticipants()) {
            boolean alreadyInLobby = sp.level() == level
                    && Math.abs(sp.getY() - newLobby.y) <= 4.0
                    && Math.abs(sp.getX() - newLobby.x) <= 9.0
                    && Math.abs(sp.getZ() - newLobby.z) <= 9.0;
            if (!alreadyInLobby) {
                sp.teleportTo(level, newLobby.x, newLobby.y, newLobby.z, Set.of(), sp.getYRot(), sp.getXRot(), true);
            }
            io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                    sp,
                    io.github.landrcy.finlandia.hub.HubItems.ID_MAP_SIZE,
                    1,
                    io.github.landrcy.finlandia.hub.HubItems.createMapSizeItem(newSize)
            );
            io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                    sp,
                    io.github.landrcy.finlandia.hub.HubItems.ID_GAME_CONFIG,
                    2,
                    io.github.landrcy.finlandia.hub.HubItems.createTeamChooserItem(newSize)
            );
            io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                    sp,
                    io.github.landrcy.finlandia.hub.HubItems.ID_GAME_MODE,
                    3,
                    io.github.landrcy.finlandia.hub.HubItems.createGameModeItem(gameMode)
            );
        }
    }

    private void evaluateReadyCountdown() {
        if (state != State.WAITING && state != State.STARTING) {
            return;
        }
        int total = participants.size();
        if (total >= 2 && readyPlayers.size() * 2 > total && readyPlayers.size() < total) {
            readyPlayers.addAll(participants);
            for (ServerPlayer sp : getOnlineParticipants()) {
                io.github.landrcy.finlandia.hub.HubItems.replaceHubItem(
                        sp,
                        io.github.landrcy.finlandia.hub.HubItems.ID_START_GAME,
                        0,
                        io.github.landrcy.finlandia.hub.HubItems.createReadyStar(true)
                );
            }
            broadcast(Component.literal("⚡ >50% Ready! Auto-readying everyone (" + total + "/" + total + ")!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            SoundHelper.playAll(getOnlineParticipants(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
        }

        int ready = readyPlayers.size();
        int req = requiredReadyCount(total);

        if (state == State.WAITING && total > 0 && ready >= req) {
            beginCountdown();
        } else if (state == State.STARTING && (total == 0 || ready < req)) {
            state = State.WAITING;
            countdownSeconds = COUNTDOWN_SECONDS;
            if (total > 0) {
                broadcast(Component.literal("Countdown paused — ").withStyle(ChatFormatting.RED)
                        .append(Component.literal(ready + "/" + total + " ready").withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal(" (need " + req + " ready to start).").withStyle(ChatFormatting.RED)));
                SoundHelper.playAll(getOnlineParticipants(), SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            }
        }
    }

    public void cyclePreferredTeam(ServerPlayer player) {
        List<BedWarsTeamColor> available = arena.getMapSize().getTeams();
        BedWarsTeamColor current = preferredTeams.get(player.getUUID());
        int idx = current == null ? -1 : available.indexOf(current);
        BedWarsTeamColor next = available.get((idx + 1) % available.size());
        selectPreferredTeam(player, next);
    }

    public boolean selectPreferredTeam(ServerPlayer player, BedWarsTeamColor color) {
        if (!participants.contains(player.getUUID())) {
            return false;
        }
        if (state != State.WAITING && state != State.STARTING) {
            player.sendSystemMessage(Component.literal("You can only pick a team before the match starts!").withStyle(ChatFormatting.RED));
            return false;
        }
        if (!arena.getMapSize().hasTeam(color)) {
            player.sendSystemMessage(Component.literal(arena.getMapSize().getMapName() + " ("
                    + arena.getMapSize().getDisplayName() + ") only supports Red & Blue teams!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        preferredTeams.put(player.getUUID(), color);
        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.2f);
        player.sendSystemMessage(Component.literal("Selected team preference: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(color.getDisplayName()).withStyle(color.getChatColor(), ChatFormatting.BOLD)));
        return true;
    }

    public void leave(ServerPlayer player, boolean silent) {
        leave(player, silent, true);
    }

    public void leave(ServerPlayer player, boolean silent, boolean restorePosition) {
        UUID uuid = player.getUUID();
        if (!participants.remove(uuid)) {
            return;
        }
        readyPlayers.remove(uuid);
        preferredTeams.remove(uuid);
        sonicBooms.cancelCharge(player);
        dismountRidePearl(player);

        BedWarsPlayerState pState = playerGameStates.remove(uuid);
        if (pState != null) {
            BedWarsTeamState tState = teamStates.get(pState.getTeam());
            if (tState != null) {
                tState.removeMember(uuid);
            }
        }

        if (restorePosition) {
            playerStates.restore(player, server);
        } else {
            playerStates.restoreWithoutTeleport(player);
        }

        if (!silent) {
            broadcast(Component.literal(player.getName().getString()).withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(" left BedWars.").withStyle(ChatFormatting.DARK_GRAY)));
        }

        if (state == State.WAITING || state == State.STARTING) {
            evaluateReadyCountdown();
        } else if (state == State.ACTIVE) {
            if (participants.isEmpty()) {
                resetNow();
            } else {
                checkTeamEliminationsAndVictory();
            }
        }
    }

    public boolean forceStart() {
        if (state != State.WAITING && state != State.STARTING) {
            return false;
        }
        if (participants.isEmpty()) {
            return false;
        }
        startMatch();
        return true;
    }

    public void forceStop() {
        broadcast(Component.literal("BedWars match stopped by an administrator.").withStyle(ChatFormatting.RED));
        resetNow();
    }

    public boolean adminMaxAllUpgrades() {
        if (state != State.ACTIVE) {
            return false;
        }
        for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
            BedWarsTeamState ts = teamStates.get(color);
            if (ts == null) continue;
            ts.setSharpnessLevel(1);
            ts.setProtectionLevel(4);
            ts.setHasteLevel(2);
            ts.setForgeLevel(4);
            ts.setHealPool(true);
            ts.setBaseSpeed(true);
            ts.setBaseHaste(true);
            applyTeamUpgradesToOnlineMembers(color);
        }
        broadcast(Component.literal("⚡ Admin maximized ALL team upgrades!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return true;
    }

    public boolean adminDestroyAllBeds() {
        if (state != State.ACTIVE) {
            return false;
        }
        ServerLevel level = getLevel();
        bedsAutoDestroyed = true;
        for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
            BedWarsTeamState ts = teamStates.get(color);
            if (ts != null && ts.isBedAlive()) {
                ts.setBedAlive(false);
                BedWarsArena.TeamBase base = arena.getBase(color);
                if (base != null && level != null) {
                    level.setBlock(base.bedFootPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(base.bedHeadPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        broadcast(Component.literal("💥 ALL BEDS DESTROYED BY ADMIN! Sudden Death active!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.ENDER_DRAGON_GROWL, 0.9f, 1.0f);
        return true;
    }

    public boolean adminMaxGenTiers() {
        if (state != State.ACTIVE) {
            return false;
        }
        ServerLevel level = getLevel();
        if (level == null) {
            return false;
        }
        upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 3);
        upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.EMERALD, 3);
        return true;
    }

    private void beginCountdown() {
        state = State.STARTING;
        countdownSeconds = COUNTDOWN_SECONDS;
        broadcast(Component.literal("Enough players ready! Game starting in ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(countdownSeconds + "s").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.NOTE_BLOCK_PLING, 0.8f, 1.0f);
    }

    // --- Match Start ---

    private void startMatch() {
        ServerLevel level = getLevel();
        state = State.ACTIVE;
        readyPlayers.clear();
        elapsedMatchSeconds = 0;
        diamondTier = 1;
        emeraldTier = 1;
        bedsAutoDestroyed = false;

        // Reset team states & assign players respecting BedWarsGameMode team caps and keeping /party members together!
        List<BedWarsTeamColor> mapTeams = arena.getMapSize().getTeams();
        for (BedWarsTeamColor color : BedWarsTeamColor.values()) {
            teamStates.put(color, new BedWarsTeamState(color));
        }
        playerGameStates.clear();
        lastFireballTick.clear();

        List<ServerPlayer> online = getOnlineParticipants();
        int capPerTeam = Math.min(gameMode.getPlayersPerTeam(),
                Math.max(1, (online.size() + mapTeams.size() - 1) / mapTeams.size()));
        var partyMgr = io.github.landrcy.finlandia.FinlandiaMod.getArcadeManager().getPartyManager();
        Set<UUID> placed = new java.util.HashSet<>();

        // 1. Place multi-player parties together onto a single team whenever team size allows (>= 2)
        if (capPerTeam >= 2) {
            Map<UUID, List<ServerPlayer>> partyGroups = new LinkedHashMap<>();
            for (ServerPlayer player : online) {
                partyMgr.getPartyOf(player.getUUID()).ifPresent(p -> {
                    if (p.size() > 1) {
                        partyGroups.computeIfAbsent(p.getLeader(), k -> new ArrayList<>()).add(player);
                    }
                });
            }
            for (List<ServerPlayer> group : partyGroups.values()) {
                if (group.size() <= 1 || group.size() > capPerTeam) {
                    continue;
                }
                // Honor party leader's preferred team if it fits the whole party, else smallest team with room
                BedWarsTeamColor targetTeam = null;
                BedWarsTeamColor leaderPref = preferredTeams.get(group.getFirst().getUUID());
                if (leaderPref != null && arena.getBase(leaderPref) != null
                        && teamStates.get(leaderPref).getMembers().size() + group.size() <= capPerTeam) {
                    targetTeam = leaderPref;
                } else {
                    int minSz = Integer.MAX_VALUE;
                    for (BedWarsTeamColor color : mapTeams) {
                        int sz = teamStates.get(color).getMembers().size();
                        if (sz + group.size() <= capPerTeam && sz < minSz) {
                            minSz = sz;
                            targetTeam = color;
                        }
                    }
                }
                if (targetTeam != null) {
                    for (ServerPlayer mate : group) {
                        assignToTeam(mate, targetTeam);
                        placed.add(mate.getUUID());
                    }
                }
            }
        }

        // 2. Assign remaining players with explicit preference first
        List<ServerPlayer> unassigned = new ArrayList<>();
        for (ServerPlayer player : online) {
            if (placed.contains(player.getUUID())) {
                continue;
            }
            BedWarsTeamColor pref = preferredTeams.get(player.getUUID());
            if (pref != null && arena.getBase(pref) != null && teamStates.get(pref).getMembers().size() < capPerTeam) {
                assignToTeam(player, pref);
            } else {
                unassigned.add(player);
            }
        }
        // 3. Distribute remaining players evenly to smallest active map teams
        for (ServerPlayer player : unassigned) {
            BedWarsTeamColor best = mapTeams.getFirst();
            int minSize = Integer.MAX_VALUE;
            for (BedWarsTeamColor color : mapTeams) {
                int sz = teamStates.get(color).getMembers().size();
                if (sz < minSize) {
                    minSize = sz;
                    best = color;
                }
            }
            assignToTeam(player, best);
        }

        // Empty or unused teams start with no bed & eliminated so victory logic works cleanly for 2, 3, or 4 teams
        BedWarsMapBuilder.clearWaitingLobby(level, arena.getCenter(), arena.getMapSize());
        BedWarsMapBuilder.clearTeamChests(level, arena);
        BedWarsMapBuilder.restoreBeds(level, arena);

        for (BedWarsTeamColor color : BedWarsTeamColor.values()) {
            BedWarsTeamState ts = teamStates.get(color);
            if (ts.getMembers().isEmpty()) {
                ts.setBedAlive(false);
                ts.setEliminated(true);
                BedWarsArena.TeamBase base = arena.getBase(color);
                if (base != null) {
                    level.setBlock(base.bedFootPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(base.bedHeadPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        // Spawn Villagers & Generators
        spawnShopVillagers(level);
        setupGenerators(level);

        // Teleport every player to their team island & equip starter kit (with fresh match Ender Chest!)
        for (ServerPlayer player : online) {
            player.getEnderChestInventory().clearContent();
            BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
            BedWarsTeamState tState = teamStates.get(pState.getTeam());
            spawnPlayerAtBase(player, pState, tState);

            SoundHelper.sendTitle(
                    player,
                    Component.literal("BED WARS").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal(arena.getMapSize().getMapName() + " (" + arena.getMapSize().getDisplayName() + ") — Protect your bed!").withStyle(ChatFormatting.YELLOW),
                    5, 45, 10
            );
            SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.9f, 1.1f);
        }

        broadcast(Component.literal("========================================").withStyle(ChatFormatting.GREEN));
        broadcast(Component.literal("  BED WARS — " + arena.getMapSize().getMapName().toUpperCase()
                + " (" + arena.getMapSize().getDisplayName() + ")").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        broadcast(Component.literal("  Protect your bed and destroy enemy beds!").withStyle(ChatFormatting.YELLOW));
        broadcast(Component.literal("  Upgrade yourself and your team at the Villagers!").withStyle(ChatFormatting.YELLOW));
        broadcast(Component.literal("========================================").withStyle(ChatFormatting.GREEN));
    }

    private void assignToTeam(ServerPlayer player, BedWarsTeamColor color) {
        teamStates.get(color).addMember(player.getUUID());
        playerGameStates.put(player.getUUID(), new BedWarsPlayerState(player.getUUID(), color));
    }

    private void spawnShopVillagers(ServerLevel level) {
        despawnManagedEntities(level);
        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            spawnVillagerNpc(level, base.itemShopPos(), base.itemShopYaw(), ShopNpcKind.ITEM_SHOP,
                    Component.literal("ITEM SHOP").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal("RIGHT CLICK").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
            spawnVillagerNpc(level, base.upgradeShopPos(), base.upgradeShopYaw(), ShopNpcKind.UPGRADE_SHOP,
                    Component.literal("TEAM UPGRADES").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                            .append(Component.literal("\n"))
                            .append(Component.literal("RIGHT CLICK").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        }
    }

    private void spawnVillagerNpc(ServerLevel level, Vec3 pos, float yaw, ShopNpcKind kind, Component hologramText) {
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        if (villager != null) {
            villager.setPos(pos.x, pos.y, pos.z);
            villager.setYRot(yaw);
            villager.setYHeadRot(yaw);
            villager.yBodyRot = yaw;
            villager.setNoAi(true);
            villager.setPermanentlyInvulnerable(true);
            villager.setSilent(true);
            villager.setPersistenceRequired();
            villager.addTag("finlandia_bw_entity");
            level.addFreshEntity(villager);
            shopNpcs.put(villager.getUUID(), kind);
        }

        Display.TextDisplay holo = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
        if (holo != null) {
            holo.setPos(pos.x, pos.y + 2.25, pos.z);
            holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            holo.setNoGravity(true);
            holo.setPermanentlyInvulnerable(true);
            holo.setText(hologramText);
            holo.addTag("finlandia_bw_entity");
            level.addFreshEntity(holo);
            hologramEntities.add(holo.getUUID());
        }
    }

    private void setupGenerators(ServerLevel level) {
        forgeGenerators.clear();
        tieredGenerators.clear();

        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            if (!teamStates.get(base.color()).getMembers().isEmpty()) {
                forgeGenerators.add(new BedWarsGenerator.ForgeGenerator(base.color(), base.forgePos()));
            }
        }
        int totalPlayers = Math.max(1, participants.size());
        for (BlockPos dPos : arena.getDiamondGenerators()) {
            BedWarsGenerator.TieredGenerator gen = new BedWarsGenerator.TieredGenerator(
                    BedWarsGenerator.TieredGenerator.Kind.DIAMOND, dPos);
            gen.spawnVisuals(level);
            gen.setTier(1, level, totalPlayers);
            tieredGenerators.add(gen);
        }
        for (BlockPos ePos : arena.getEmeraldGenerators()) {
            BedWarsGenerator.TieredGenerator gen = new BedWarsGenerator.TieredGenerator(
                    BedWarsGenerator.TieredGenerator.Kind.EMERALD, ePos);
            gen.spawnVisuals(level);
            gen.setTier(1, level, totalPlayers);
            tieredGenerators.add(gen);
        }
    }

    private void despawnManagedEntities(ServerLevel level) {
        for (UUID uuid : shopNpcs.keySet()) {
            Entity e = level.getEntity(uuid);
            if (e != null) {
                e.discard();
            }
        }
        shopNpcs.clear();

        for (UUID uuid : hologramEntities) {
            Entity e = level.getEntity(uuid);
            if (e != null) {
                e.discard();
            }
        }
        hologramEntities.clear();

        for (BedWarsGenerator.TieredGenerator gen : tieredGenerators) {
            gen.despawnVisuals(level);
        }
        tieredGenerators.clear();
        forgeGenerators.clear();
        trackedTnts.clear();
        decayGrates.clearAll(level);
        sonicBooms.clearAll(level);
        bridgeEggs.clearAll(level);
        popUpTowers.clearAll();
        frozenIce.clearAll(level, arena);
        mobs.clearAll(level);
        lastBridgeEggTick.clear();
        lastBedbugTick.clear();
        lastRidePearlTick.clear();

        // Sweep any stray dropped resources or BedWars-tagged entities inside the Nothing Block shell
        BlockPos c = arena.getCenter();
        int sweepR = arena.getMapSize().getBorderRadius() + 2;
        AABB box = new AABB(
                c.getX() - sweepR,
                arena.getBorderMinY() - 2,
                c.getZ() - sweepR,
                c.getX() + sweepR,
                arena.getBorderMaxY() + 2,
                c.getZ() + sweepR
        );
        for (Entity e : level.getEntities((Entity) null, box, ent -> ent.entityTags().contains("finlandia_bw_entity")
                || ent instanceof ItemEntity)) {
            e.discard();
        }
    }

    // --- Gear & Upgrades ---

    private void spawnPlayerAtBase(ServerPlayer player, BedWarsPlayerState pState, BedWarsTeamState tState) {
        BedWarsArena.TeamBase base = arena.getBase(pState.getTeam());
        pState.resetVoidTotemHeartsLost();
        playerStates.prepareClean(player, GameType.SURVIVAL);
        player.teleportTo(getLevel(), base.spawnPos().x, base.spawnPos().y, base.spawnPos().z,
                Set.of(), base.spawnYaw(), 0.0f, true);

        // Starter unbreakable Wooden Sword (+ Sharpness if upgraded)
        ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
        sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        if (tState.getSharpnessLevel() > 0) {
            BedWarsShopCatalog.tryEnchant(player, sword, Enchantments.SHARPNESS, tState.getSharpnessLevel());
        }
        player.getInventory().setItem(0, sword);

        // Permanent Shears, Permanent Master Tool, & Tiered Pickaxe/Axe
        if (pState.hasPermanentShears()) {
            ItemStack shears = new ItemStack(Items.SHEARS);
            shears.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            player.getInventory().add(shears);
        }
        if (pState.hasMasterTool()) {
            player.getInventory().add(BedWarsShopCatalog.createMasterTool());
        }
        syncPlayerTools(player, pState);
        equipTeamArmor(player, pState, tState);
        applyHasteEffect(player, tState);
        pState.setSpawnProtectTicks(60); // 3s spawn protection
    }

    public void equipTeamArmor(ServerPlayer player, BedWarsPlayerState pState, BedWarsTeamState tState) {
        int rgb = pState.getTeam().getArmorRgb();
        ItemStack helmet = dyedLeather(Items.LEATHER_HELMET, rgb);
        ItemStack chest = dyedLeather(Items.LEATHER_CHESTPLATE, rgb);
        ItemStack legs;
        ItemStack boots;
        boolean upgradeChest = tState != null && tState.hasTeamChestplates();

        switch (pState.getArmorTier()) {
            case BedWarsPlayerState.ARMOR_CHAINMAIL -> {
                if (upgradeChest) chest = unbreakable(Items.CHAINMAIL_CHESTPLATE);
                legs = unbreakable(Items.CHAINMAIL_LEGGINGS);
                boots = unbreakable(Items.CHAINMAIL_BOOTS);
            }
            case BedWarsPlayerState.ARMOR_IRON -> {
                if (upgradeChest) chest = unbreakable(Items.IRON_CHESTPLATE);
                legs = unbreakable(Items.IRON_LEGGINGS);
                boots = unbreakable(Items.IRON_BOOTS);
            }
            case BedWarsPlayerState.ARMOR_DIAMOND -> {
                if (upgradeChest) chest = unbreakable(Items.DIAMOND_CHESTPLATE);
                legs = unbreakable(Items.DIAMOND_LEGGINGS);
                boots = unbreakable(Items.DIAMOND_BOOTS);
            }
            case BedWarsPlayerState.ARMOR_NETHERITE -> {
                if (upgradeChest) chest = unbreakable(Items.NETHERITE_CHESTPLATE);
                legs = unbreakable(Items.NETHERITE_LEGGINGS);
                boots = unbreakable(Items.NETHERITE_BOOTS);
            }
            default -> {
                legs = dyedLeather(Items.LEATHER_LEGGINGS, rgb);
                boots = dyedLeather(Items.LEATHER_BOOTS, rgb);
            }
        }

        int prot = tState != null ? tState.getProtectionLevel() : 0;
        if (prot > 0) {
            BedWarsShopCatalog.tryEnchant(player, helmet, Enchantments.PROTECTION, prot);
            BedWarsShopCatalog.tryEnchant(player, chest, Enchantments.PROTECTION, prot);
            BedWarsShopCatalog.tryEnchant(player, legs, Enchantments.PROTECTION, prot);
            BedWarsShopCatalog.tryEnchant(player, boots, Enchantments.PROTECTION, prot);
        }

        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }

    public void syncPlayerTools(ServerPlayer player, BedWarsPlayerState pState) {
        // Remove older pickaxes/axes first, then grant exact current tier
        Inventory inv = player.getInventory();
        if (pState.getPickaxeTier() > 0) {
            removeMatching(inv, Items.WOODEN_PICKAXE, Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);
            BedWarsShopCatalog.nextPickaxeSpec(pState.getPickaxeTier() - 1).ifPresent(spec -> {
                ItemStack pick = unbreakable(spec.item());
                BedWarsShopCatalog.tryEnchant(player, pick, Enchantments.EFFICIENCY, spec.efficiencyLevel());
                inv.add(pick);
            });
        }
        if (pState.getAxeTier() > 0) {
            removeMatching(inv, Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);
            BedWarsShopCatalog.nextAxeSpec(pState.getAxeTier() - 1).ifPresent(spec -> {
                ItemStack axe = unbreakable(spec.item());
                BedWarsShopCatalog.applyAxeDamageReduction(axe);
                BedWarsShopCatalog.tryEnchant(player, axe, Enchantments.EFFICIENCY, spec.efficiencyLevel());
                inv.add(axe);
            });
        }
    }

    public void applyTeamUpgradesToOnlineMembers(BedWarsTeamColor color) {
        BedWarsTeamState tState = teamStates.get(color);
        for (ServerPlayer player : getOnlineTeamMembers(color)) {
            BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
            if (pState == null || pState.isPermanentlyEliminated()) {
                continue;
            }
            equipTeamArmor(player, pState, tState);
            applyHasteEffect(player, tState, isPlayerInTeamBase(player, color));
            if (tState.getSharpnessLevel() > 0) {
                Inventory inv = player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(Items.WOODEN_SWORD) || s.is(Items.STONE_SWORD)
                            || s.is(Items.IRON_SWORD) || s.is(Items.DIAMOND_SWORD)
                            || s.is(Items.NETHERITE_SWORD)) {
                        BedWarsShopCatalog.tryEnchant(player, s, Enchantments.SHARPNESS, tState.getSharpnessLevel());
                    }
                }
            }
        }
    }

    private boolean isPlayerInTeamBase(ServerPlayer player, BedWarsTeamColor color) {
        BedWarsArena.TeamBase base = arena.getBase(color);
        if (base == null) {
            return false;
        }
        double r = arena.getMapSize().getHealPoolRadius();
        return player.position().distanceToSqr(base.spawnPos()) <= r * r;
    }

    /**
     * Computes total effective mining-speed tier: global Maniac Miner (0..2) plus +1 from Haste Pool
     * while inside the team base (yielding tiers 1, 2, or 3 when stacked!).
     */
    public static int computeEffectiveHasteLevel(int manicMinerLevel, boolean hasHastePool, boolean inBase) {
        return Math.max(0, manicMinerLevel) + ((inBase && hasHastePool) ? 1 : 0);
    }

    /**
     * Converts effective Maniac Miner + Haste Pool level into a pure block-breaking speed multiplier
     * ({@code 1.0 + 0.2 * level} -> {@code 1.0x / 1.2x / 1.4x / 1.6x}) without altering attack cooldowns.
     */
    public static double computeBlockBreakSpeed(int effectiveHasteLevel) {
        return 1.0 + 0.2 * Math.max(0, effectiveHasteLevel);
    }

    private void applyHasteEffect(ServerPlayer player, BedWarsTeamState tState) {
        applyHasteEffect(player, tState, isPlayerInTeamBase(player, tState.getColor()));
    }

    public static void applyHasteEffect(ServerPlayer player, BedWarsTeamState tState, boolean inBase) {
        int globalLevel = tState.getHasteLevel();
        int effectiveLevel = computeEffectiveHasteLevel(globalLevel, tState.hasBaseHaste(), inBase);
        // Never use vanilla MobEffects.HASTE so Maniac Miner & Haste Pool ONLY boost block breaking, never attack cooldowns!
        if (player.hasEffect(MobEffects.HASTE)) {
            player.removeEffect(MobEffects.HASTE);
        }
        AttributeInstance breakSpeed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (breakSpeed != null) {
            breakSpeed.setBaseValue(computeBlockBreakSpeed(effectiveLevel));
        }
    }

    private static ItemStack unbreakable(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return stack;
    }

    private static ItemStack dyedLeather(Item item, int rgb) {
        ItemStack stack = unbreakable(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
        return stack;
    }

    private static void removeMatching(Inventory inv, Item... items) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (BedWarsShopCatalog.isMasterTool(s)) {
                continue;
            }
            for (Item target : items) {
                if (s.is(target)) {
                    inv.setItem(i, ItemStack.EMPTY);
                    break;
                }
            }
        }
    }

    // --- Main Tick Loop (20 TPS) ---

    public void tick() {
        tickCount++;
        boolean isSecond = (tickCount % 20L) == 0L;
        ServerLevel level = getLevel();

        switch (state) {
            case WAITING -> keepLobbyPlayersHealthy();
            case STARTING -> {
                keepLobbyPlayersHealthy();
                if (isSecond) {
                    if (countdownSeconds <= 0) {
                        startMatch();
                    } else {
                        if (countdownSeconds <= 5 || countdownSeconds == 10) {
                            broadcast(Component.literal("The game starts in ").withStyle(ChatFormatting.YELLOW)
                                    .append(Component.literal(String.valueOf(countdownSeconds)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                                    .append(Component.literal(countdownSeconds == 1 ? " second!" : " seconds!").withStyle(ChatFormatting.YELLOW)));
                            SoundHelper.sendTitleAll(
                                    getOnlineParticipants(),
                                    Component.literal(String.valueOf(countdownSeconds)).withStyle(
                                            countdownSeconds <= 3 ? ChatFormatting.RED : ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                    Component.literal("Prepare to fight!").withStyle(ChatFormatting.GRAY),
                                    0, 22, 5
                            );
                            SoundHelper.playAll(getOnlineParticipants(), SoundEvents.UI_BUTTON_CLICK, 0.8f,
                                    countdownSeconds <= 3 ? 1.5f : 1.0f);
                        }
                        countdownSeconds--;
                    }
                }
            }
            case ACTIVE -> tickActiveMatch(level, isSecond);
            case ENDING -> {
                if (isSecond) {
                    endingSecondsRemaining--;
                    if (endingSecondsRemaining <= 0) {
                        resetNow();
                    }
                }
            }
        }
    }

    private void keepLobbyPlayersHealthy() {
        int minLobbyY = arena.getCenter().getY() + arena.getMapSize().getLobbyOffsetY() - 5;
        for (ServerPlayer player : getOnlineParticipants()) {
            player.getFoodData().setFoodLevel(20);
            player.setHealth(player.getMaxHealth());
            if (player.getY() < minLobbyY) {
                Vec3 lobby = arena.getLobbySpawn();
                player.teleportTo(getLevel(), lobby.x, lobby.y, lobby.z, Set.of(), 0.0f, 0.0f, true);
            }
        }
    }

    private void tickActiveMatch(ServerLevel level, boolean isSecond) {
        // Collect alive (active, non-respawning, non-eliminated) participants once per tick for generator splitting
        List<ServerPlayer> onlineParticipants = getOnlineParticipants();
        List<ServerPlayer> alivePlayers = new ArrayList<>(onlineParticipants.size());
        for (ServerPlayer sp : onlineParticipants) {
            BedWarsPlayerState ps = playerGameStates.get(sp.getUUID());
            if (ps != null && !ps.isPermanentlyEliminated() && !ps.isRespawning()) {
                alivePlayers.add(sp);
            }
        }
        int totalMatchPlayers = Math.max(1, participants.size());

        // 1. Tick Base Forges (scaled by team player count + evenly split when 2+ players stand in forge)
        for (BedWarsGenerator.ForgeGenerator forge : forgeGenerators) {
            BedWarsTeamState ts = teamStates.get(forge.getTeam());
            if (!ts.isEliminated()) {
                int teamPlayerCount = Math.max(1, ts.getMembers().size());
                forge.tick(level, ts.getForgeLevel(), teamPlayerCount, alivePlayers);
            }
        }

        // 2. Tick Diamond/Emerald spinning block animations & 1Hz player-scaled timers (with even splitting)
        for (BedWarsGenerator.TieredGenerator gen : tieredGenerators) {
            gen.tickAnimation(level, alivePlayers);
            if (isSecond) {
                gen.tickSecond(level, totalMatchPlayers, alivePlayers);
            }
        }

        // 3. Intercept tracked BedWars TNT right before vanilla detonation so map stone & glass stay safe
        Iterator<TrackedTnt> tntIt = trackedTnts.iterator();
        while (tntIt.hasNext()) {
            TrackedTnt tracked = tntIt.next();
            Entity ent = level.getEntity(tracked.entityUuid());
            if (!(ent instanceof PrimedTnt tnt) || !tnt.isAlive()) {
                tntIt.remove();
                continue;
            }
            if (tnt.getFuse() <= 2) {
                Vec3 pos = tnt.position();
                tnt.discard();
                tntIt.remove();
                ServerPlayer placer = server.getPlayerList().getPlayer(tracked.placerUuid());
                detonateBedWarsBlast(level, pos, placer, 3.8, 6.0, 1.25, false);
            }
        }

        // 3b. Tick Decay Grates, Sonic Boom charges, Player Finder compasses, Pop-Up Towers, Frozen Ice & Defender Mobs
        decayGrates.tick(level, arena, tickCount);
        sonicBooms.tick(level, this, tickCount);
        playerFinders.tick(level, this, tickCount);
        popUpTowers.tick(level, arena);
        frozenIce.tick(level, arena, alivePlayers);
        mobs.tick(level, this, alivePlayers);

        // 4. Tick players: keep hunger full (no starvation / Lunge III zero hunger) WITHOUT infinite saturation!
        for (ServerPlayer player : onlineParticipants) {
            player.getFoodData().setFoodLevel(20);
            BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
            if (pState == null) {
                continue;
            }
            if (pState.isPermanentlyEliminated()) {
                maintainGhostState(player);
                continue;
            }

            if (pState.getSpawnProtectTicks() > 0) {
                pState.setSpawnProtectTicks(pState.getSpawnProtectTicks() - 1);
            }
            if (pState.getMagicMilkTicks() > 0) {
                int nextMilk = pState.getMagicMilkTicks() - 1;
                pState.setMagicMilkTicks(nextMilk);
                if (nextMilk == 0) {
                    SoundHelper.sendTitle(
                            player,
                            Component.literal("MAGIC MILK").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                            Component.literal("Wore off!").withStyle(ChatFormatting.GRAY),
                            2, 22, 6
                    );
                }
            }

            if (pState.isRespawning()) {
                maintainGhostState(player);
                int beforeSec = pState.getRespawnSecondsCeil();
                pState.setRespawnTicks(pState.getRespawnTicks() - 1);
                int afterSec = pState.getRespawnSecondsCeil();
                if (pState.getRespawnTicks() <= 0) {
                    BedWarsTeamState tState = teamStates.get(pState.getTeam());
                    spawnPlayerAtBase(player, pState, tState);
                    SoundHelper.sendTitle(
                            player,
                            Component.literal("RESPAWNED!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                            Component.empty(),
                            0, 20, 5
                    );
                    SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.5f);
                } else if (afterSec != beforeSec && afterSec > 0) {
                    SoundHelper.sendTitle(
                            player,
                            Component.literal("YOU DIED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                            Component.literal("You will respawn in ").withStyle(ChatFormatting.YELLOW)
                                    .append(Component.literal(String.valueOf(afterSec)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                                    .append(Component.literal(afterSec == 1 ? " second!" : " seconds!").withStyle(ChatFormatting.YELLOW)),
                            0, 25, 0
                    );
                    SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.6f, 1.0f);
                }
                continue;
            }

            // Void death fallback (in case player falls below Nothing Block floor)
            if (player.getY() < arena.getVoidY()) {
                UUID attackerUuid = pState.getRecentAttacker(tickCount, COMBAT_CREDIT_WINDOW_TICKS);
                ServerPlayer attacker = attackerUuid == null ? null : server.getPlayerList().getPlayer(attackerUuid);
                handlePlayerDeath(player, attacker, true);
            }
        }

        // 5. Base Heal Pool, Base Speed I, Base Haste I, global Haste refresh, and Traps check every 10 ticks
        if (tickCount % 10L == 0L) {
            tickBaseEffectsAndTraps();
        }

        // 6. Match timer & timed Hypixel escalation events
        if (isSecond) {
            elapsedMatchSeconds++;
            checkMatchEvents(level);
        }
    }

    /** Grants 30 seconds of enemy-trap immunity when a player finishes drinking Magic Milk. */
    public void onDrinkMagicMilk(ServerPlayer player) {
        if (state != State.ACTIVE || player == null) {
            return;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return;
        }
        pState.setMagicMilkTicks(MAGIC_MILK_DURATION_TICKS);
        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.45f);
        SoundHelper.sendTitle(
                player,
                Component.literal("MAGIC MILK").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                Component.literal("Hidden from traps!").withStyle(ChatFormatting.AQUA),
                2, 26, 8
        );
    }

    private void tickBaseEffectsAndTraps() {
        double healRadiusSq = arena.getMapSize().getHealPoolRadius() * arena.getMapSize().getHealPoolRadius();
        double trapRadiusSq = arena.getMapSize().getTrapTriggerRadius() * arena.getMapSize().getTrapTriggerRadius();
        for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
            BedWarsTeamState tState = teamStates.get(color);
            if (tState.isEliminated()) {
                continue;
            }
            tState.tickTrapCooldown();
            BedWarsArena.TeamBase base = arena.getBase(color);
            if (base == null) {
                continue;
            }
            Vec3 basePos = base.spawnPos();

            // Refresh global Haste & Base Auras (Heal Pool, Base Speed I, Base Haste I) for teammates
            for (ServerPlayer mate : getOnlineTeamMembers(color)) {
                BedWarsPlayerState ps = playerGameStates.get(mate.getUUID());
                if (ps == null || ps.isPermanentlyEliminated() || ps.isRespawning()) {
                    continue;
                }
                boolean inBase = mate.position().distanceToSqr(basePos) <= healRadiusSq;
                applyHasteEffect(mate, tState, inBase);
                if (inBase) {
                    if (tState.hasHealPool()) {
                        mate.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                    }
                    if (tState.hasBaseSpeed()) {
                        MobEffectInstance existingSpeed = mate.getEffect(MobEffects.SPEED);
                        if (existingSpeed == null || existingSpeed.getAmplifier() <= 0) {
                            mate.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, true, false));
                        }
                    }
                }
            }

            // Check intruder traps (skipped cleanly while intruder has active Magic Milk!)
            if (!tState.getTraps().isEmpty() && tState.getTrapCooldownTicks() <= 0) {
                Vec3 bedCenter = Vec3.atCenterOf(base.bedFootPos());
                for (ServerPlayer other : getOnlineParticipants()) {
                    BedWarsPlayerState otherPs = playerGameStates.get(other.getUUID());
                    if (otherPs == null || otherPs.getTeam() == color
                            || otherPs.isPermanentlyEliminated() || otherPs.isRespawning()
                            || otherPs.hasMagicMilk()) {
                        continue;
                    }
                    if (other.position().distanceToSqr(bedCenter) <= trapRadiusSq) {
                        BedWarsTeamState.TrapType triggered = tState.pollTrap();
                        if (triggered != null) {
                            tState.setTrapCooldownTicks(30 * 20);
                            activateTrap(color, triggered, other);
                            break;
                        }
                    }
                }
            }
        }
    }

    private void activateTrap(BedWarsTeamColor defenderTeam, BedWarsTeamState.TrapType trap, ServerPlayer intruder) {
        switch (trap) {
            case ITS_A_TRAP -> {
                intruder.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 8 * 20, 0));
                intruder.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 8 * 20, 0));
            }
            case COUNTER_OFFENSIVE -> {
                for (ServerPlayer mate : getOnlineTeamMembers(defenderTeam)) {
                    mate.addEffect(new MobEffectInstance(MobEffects.SPEED, 10 * 20, 0));
                    mate.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 10 * 20, 1));
                }
            }
            case ALARM -> intruder.removeEffect(MobEffects.INVISIBILITY);
            case MINER_FATIGUE -> intruder.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 10 * 20, 0));
        }

        for (ServerPlayer mate : getOnlineTeamMembers(defenderTeam)) {
            SoundHelper.sendTitle(
                    mate,
                    Component.literal("TRAP TRIGGERED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal(trap.getDisplayName()).withStyle(ChatFormatting.YELLOW),
                    5, 40, 10
            );
            SoundHelper.play(mate, SoundEvents.ENDERMAN_STARE, 0.9f, 1.2f);
        }
    }

    private void checkMatchEvents(ServerLevel level) {
        if (elapsedMatchSeconds == 360) {
            upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 2);
        } else if (elapsedMatchSeconds == 540) {
            upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.EMERALD, 2);
        } else if (elapsedMatchSeconds == 720) {
            upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 3);
        } else if (elapsedMatchSeconds == 900) {
            upgradeGenerators(level, BedWarsGenerator.TieredGenerator.Kind.EMERALD, 3);
        } else if (elapsedMatchSeconds == 1080 && !bedsAutoDestroyed) {
            bedsAutoDestroyed = true;
            for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
                BedWarsTeamState ts = teamStates.get(color);
                if (ts.isBedAlive()) {
                    ts.setBedAlive(false);
                    BedWarsArena.TeamBase base = arena.getBase(color);
                    if (base != null) {
                        level.setBlock(base.bedFootPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        level.setBlock(base.bedHeadPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            broadcast(Component.literal("BED DESTRUCTION > ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("All beds have been destroyed!").withStyle(ChatFormatting.WHITE)));
            SoundHelper.sendTitleAll(
                    getOnlineParticipants(),
                    Component.literal("ALL BEDS DESTROYED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("No more respawns!").withStyle(ChatFormatting.YELLOW),
                    5, 50, 10
            );
            SoundHelper.playAll(getOnlineParticipants(), SoundEvents.ENDER_DRAGON_GROWL, 1.0f, 1.0f);
        } else if (elapsedMatchSeconds >= 1320) {
            concludeMatch(null, "Time limit reached — Draw!");
        }
    }

    private void upgradeGenerators(ServerLevel level, BedWarsGenerator.TieredGenerator.Kind kind, int newTier) {
        if (kind == BedWarsGenerator.TieredGenerator.Kind.DIAMOND) {
            diamondTier = newTier;
        } else {
            emeraldTier = newTier;
        }
        int totalPlayers = Math.max(1, participants.size());
        for (BedWarsGenerator.TieredGenerator gen : tieredGenerators) {
            if (gen.getKind() == kind) {
                gen.setTier(newTier, level, totalPlayers);
            }
        }
        String label = (kind == BedWarsGenerator.TieredGenerator.Kind.DIAMOND ? "Diamond" : "Emerald")
                + " Generators have been upgraded to Tier " + (newTier == 2 ? "II" : "III") + "!";
        ChatFormatting col = kind == BedWarsGenerator.TieredGenerator.Kind.DIAMOND ? ChatFormatting.AQUA : ChatFormatting.DARK_GREEN;
        broadcast(Component.literal(label).withStyle(col, ChatFormatting.BOLD));
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
    }

    // --- Event Callbacks ---

    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        if (state != State.ACTIVE) {
            return InteractionResult.PASS;
        }
        ShopNpcKind npcKind = shopNpcs.get(target.getUUID());
        if (npcKind == null) {
            return InteractionResult.PASS;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return InteractionResult.FAIL;
        }
        BedWarsTeamState tState = teamStates.get(pState.getTeam());
        if (npcKind == ShopNpcKind.ITEM_SHOP) {
            BedWarsShopMenu.open(player, this, pState, tState);
        } else {
            BedWarsUpgradeMenu.open(player, this, tState);
        }
        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.6f, 1.2f);
        return InteractionResult.SUCCESS;
    }

    public boolean isProtectedEntity(Entity target) {
        return shopNpcs.containsKey(target.getUUID()) || hologramEntities.contains(target.getUUID());
    }

    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (isProtectedEntity(target)) {
            return InteractionResult.FAIL;
        }
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        BedWarsPlayerState attackerState = playerGameStates.get(player.getUUID());
        if (attackerState != null && mobs.isFriendlyMob(target.getUUID(), attackerState.getTeam())) {
            return InteractionResult.FAIL; // Never let teammates hit their own Dream Defenders, Bedbugs, or Turrets!
        }
        if (target instanceof ServerPlayer targetSp) {
            if (isGhost(targetSp.getUUID())) {
                return InteractionResult.FAIL;
            }
            BedWarsPlayerState targetState = playerGameStates.get(targetSp.getUUID());
            if (attackerState != null && targetState != null && attackerState.getTeam() == targetState.getTeam()) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    /**
     * Called when a player touches a {@link io.github.landrcy.finlandia.block.NothingBlock}.
     * Returns {@code true} if the player is a participant in this session (handling lethal BedWars death
     * for living players while keeping ghosts and lobby players safely immune).
     */
    public boolean handleNothingBlockTouch(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            return false;
        }
        if (state != State.ACTIVE || isGhost(player.getUUID())) {
            return true;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null) {
            return true;
        }
        UUID attackerUuid = pState.getRecentAttacker(tickCount, COMBAT_CREDIT_WINDOW_TICKS);
        ServerPlayer attacker = attackerUuid == null ? null : server.getPlayerList().getPlayer(attackerUuid);
        handlePlayerDeath(player, attacker, true);
        return true;
    }

    private BedWarsTeamColor findTeamChestOwner(BlockPos chestPos) {
        BedWarsTeamColor closest = null;
        double bestDistSq = 18.0 * 18.0;
        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            double distSq = base.islandCenter().distSqr(chestPos);
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                closest = base.color();
            }
        }
        return closest;
    }

    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (state != State.ACTIVE) {
            return InteractionResult.FAIL;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return InteractionResult.FAIL;
        }

        ItemStack held = player.getItemInHand(hand);

        // Intercept Frozen Fireball BEFORE regular Fire Charge!
        if (BedWarsShopCatalog.isFrozenFireball(held)) {
            return launchFrozenFireball(player, hand);
        }
        // Intercept Ride Pearl BEFORE regular Ender Pearl!
        if (BedWarsShopCatalog.isRidePearl(held)) {
            return launchRidePearl(player, hand);
        }
        // BUG FIX: Intercept Fire Charge BEFORE vanilla FireChargeItem#useOn so it NEVER lights blocks on fire!
        if (held.is(Items.FIRE_CHARGE)) {
            return launchFireball(player, hand);
        }
        // Intercept Bouncy Bridge Egg BEFORE regular Bridge Egg / EggItem!
        if (BedWarsShopCatalog.isBouncyBridgeEgg(held)) {
            return launchBouncyBridgeEgg(player, hand);
        }
        // Intercept Bouncy Ball (pink bouncing slimeball!)
        if (BedWarsShopCatalog.isBouncyBall(held)) {
            return launchBouncyBall(player, hand);
        }
        // Intercept Bridge Egg BEFORE vanilla EggItem so it lays a continuous team-wool bridge every tick!
        if (BedWarsShopCatalog.isBridgeEgg(held) || held.is(Items.EGG)) {
            return launchBridgeEgg(player, hand);
        }
        // Intercept Bedbug Snowball BEFORE vanilla SnowballItem
        if (BedWarsShopCatalog.isBedbug(held)) {
            return launchBedbug(player, hand, pState);
        }
        // Intercept 1-use Sonic Boom (Warden's Heart) before block interaction
        if (BedWarsShopCatalog.isSonicBoom(held)) {
            return activateSonicBoom(player, hand);
        }
        // Intercept Player Finder compass right-click to cycle tracked alive enemy players
        if (BedWarsShopCatalog.isPlayerFinder(held)) {
            playerFinders.cycleTarget(getLevel(), player, held, this);
            return InteractionResult.SUCCESS;
        }

        BlockPos clickedPos = hit.getBlockPos();
        BlockState clickedState = player.level().getBlockState(clickedPos);

        // No crafting tables in BedWars
        if (clickedState.is(Blocks.CRAFTING_TABLE)) {
            player.sendSystemMessage(Component.literal("Crafting is disabled in Bed Wars!").withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }

        // Prevent sleeping in BedWars beds (sneak-right-clicking with blocks still places bed defense!)
        if (clickedState.getBlock() instanceof net.minecraft.world.level.block.BedBlock && !player.isShiftKeyDown()) {
            return InteractionResult.FAIL;
        }

        // Allow opening Team Chests & Ender Chests cleanly even while holding wool/blocks/TNT!
        if (!player.isShiftKeyDown()) {
            if (clickedState.is(Blocks.ENDER_CHEST)) {
                return InteractionResult.PASS;
            }
            if (clickedState.is(Blocks.CHEST) || clickedState.is(Blocks.TRAPPED_CHEST)) {
                BedWarsTeamColor chestOwner = findTeamChestOwner(clickedPos);
                if (chestOwner != null && chestOwner != pState.getTeam()) {
                    BedWarsTeamState ownerState = teamStates.get(chestOwner);
                    if (ownerState != null && !ownerState.isEliminated()) {
                        player.sendSystemMessage(Component.literal("You can't open " + chestOwner.getDisplayName() + "'s Team Chest while they are still alive!")
                                .withStyle(ChatFormatting.RED));
                        SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                        return InteractionResult.FAIL;
                    }
                }
                return InteractionResult.PASS;
            }
        }

        BlockPos placePos = clickedState.canBeReplaced()
                ? clickedPos
                : clickedPos.relative(hit.getDirection());

        // Intercept Dream Defender (Iron Golem, 120s) & Skeleton Turret (Stationary Iron-Helmet Skeleton, 40s)
        if (BedWarsShopCatalog.isDreamDefender(held)) {
            return placeDreamDefender(player, held, placePos, pState);
        }
        if (BedWarsShopCatalog.isTurret(held)) {
            return placeTurret(player, held, placePos, pState);
        }
        // Intercept Pop-Up Tower (Compact Chest -> progressive team wool sniper tower!)
        if (BedWarsShopCatalog.isPopUpTower(held)) {
            return placePopUpTower(player, held, placePos, pState);
        }
        // Intercept Sponge (instantly dries nearby enemy water & vanishes with steam burst!)
        if (BedWarsShopCatalog.isSponge(held) || held.is(Items.SPONGE)) {
            return useSponge(player, held, placePos);
        }

        boolean isPlacingBlock = held.getItem() instanceof BlockItem;
        boolean isPlacingLiquid = held.is(Items.WATER_BUCKET) || held.is(Items.LAVA_BUCKET) || held.is(Items.POWDER_SNOW_BUCKET);
        if (!isPlacingBlock && !isPlacingLiquid) {
            return InteractionResult.PASS;
        }

        // Cannot place blocks or liquids on Nothing Blocks
        if (FinlandiaBlocks.NOTHING_BLOCK != null && clickedState.is(FinlandiaBlocks.NOTHING_BLOCK)) {
            player.sendSystemMessage(Component.literal("You can't place blocks on Nothing Blocks!").withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }

        Optional<String> denied = arena.getPlacementDenialReason(placePos);
        if (denied.isPresent()) {
            player.sendSystemMessage(Component.literal(denied.get()).withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }

        // Auto-ignite TNT on placement (classic Hypixel BedWars!)
        if (held.is(Items.TNT)) {
            ServerLevel level = getLevel();
            if (!player.isCreative()) {
                held.shrink(1);
            }
            PrimedTnt tnt = new PrimedTnt(level, placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5, player);
            tnt.setFuse(50);
            tnt.addTag("finlandia_bw_entity");
            level.addFreshEntity(tnt);
            trackedTnts.add(new TrackedTnt(tnt.getUUID(), player.getUUID()));
            SoundHelper.playAll(getOnlineParticipants(), SoundEvents.TNT_PRIMED, 0.9f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // Only mark replaceable positions so clicking non-replaceable map blocks never makes them breakable!
        if (player.level().getBlockState(placePos).canBeReplaced()) {
            arena.markPlayerPlaced(placePos);
            if (BedWarsShopCatalog.isDecayGrate(held)
                    || held.is(Items.COPPER_GRATE.weathering().unaffected())) {
                decayGrates.trackPlacement(getLevel(), placePos, tickCount);
            }
        }
        return InteractionResult.PASS;
    }

    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (state != State.ACTIVE) {
            return InteractionResult.PASS;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (BedWarsShopCatalog.isSonicBoom(stack)) {
            return activateSonicBoom(player, hand);
        }
        if (BedWarsShopCatalog.isPlayerFinder(stack)) {
            playerFinders.cycleTarget(getLevel(), player, stack, this);
            return InteractionResult.SUCCESS;
        }
        if (BedWarsShopCatalog.isBouncyBridgeEgg(stack)) {
            return launchBouncyBridgeEgg(player, hand);
        }
        if (BedWarsShopCatalog.isBouncyBall(stack)) {
            return launchBouncyBall(player, hand);
        }
        if (BedWarsShopCatalog.isBridgeEgg(stack) || stack.is(Items.EGG)) {
            return launchBridgeEgg(player, hand);
        }
        if (BedWarsShopCatalog.isBedbug(stack)) {
            return launchBedbug(player, hand, pState);
        }
        if (BedWarsShopCatalog.isRidePearl(stack)) {
            return launchRidePearl(player, hand);
        }
        if (BedWarsShopCatalog.isFrozenFireball(stack)) {
            return launchFrozenFireball(player, hand);
        }
        if (!stack.is(Items.FIRE_CHARGE)) {
            return InteractionResult.PASS;
        }
        return launchFireball(player, hand);
    }

    private void dismountRidePearl(ServerPlayer player) {
        if (player != null && player.getVehicle() instanceof ThrownEnderpearl oldPearl
                && oldPearl.entityTags().contains("finlandia_bw_entity")) {
            player.stopRiding();
            oldPearl.discard();
        }
    }

    private InteractionResult launchRidePearl(ServerPlayer player, InteractionHand hand) {
        long lastTick = lastRidePearlTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < RIDE_PEARL_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastRidePearlTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        spawnRidePearl(player);
        return InteractionResult.SUCCESS;
    }

    /**
     * Spawns a Bed Wars <b>Ride Pearl</b> ({@code 1 Ender Pearl + 1 Diamond}) and mounts {@code player}
     * directly onto it while it flies, landing cleanly with <b>ZERO Ender Pearl damage</b>!
     */
    public ThrownEnderpearl spawnRidePearl(ServerPlayer player) {
        ServerLevel level = getLevel();
        dismountRidePearl(player);

        ThrownEnderpearl pearl = new ThrownEnderpearl(level, player, BedWarsShopCatalog.createRidePearlPreview()) {
            private boolean dismountedEarly = false;

            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == player || target == this.getOwner() || this.hasPassenger(target)) {
                    return false;
                }
                if (isProtectedEntity(target)) {
                    return false;
                }
                if (target instanceof ServerPlayer sp && isGhost(sp.getUUID())) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled exclusively by onHit() below with zero Ender Pearl damage
            }

            @Override
            public void tick() {
                super.tick();
                if (this.level().isClientSide() || this.isRemoved()) {
                    return;
                }
                ServerLevel sl = (ServerLevel) this.level();
                if (!player.isAlive() || isGhost(player.getUUID()) || !participants.contains(player.getUUID())) {
                    this.ejectPassengers();
                    this.discard();
                    return;
                }
                if (this.hasPassenger(player)) {
                    player.resetFallDistance();
                } else if (this.tickCount >= 2) {
                    dismountedEarly = true;
                    this.discard();
                    return;
                }
                sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY(), this.getZ(), 3, 0.15, 0.15, 0.15, 0.04);
                if ((this.tickCount % 2) == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
                }
                if (this.tickCount > 200 || this.getY() < arena.getVoidY()) {
                    this.ejectPassengers();
                    this.discard();
                }
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (this.level().isClientSide() || this.isRemoved()) {
                    return;
                }
                ServerLevel sl = (ServerLevel) this.level();
                boolean stillRiding = !dismountedEarly && this.hasPassenger(player)
                        && player.isAlive() && !isGhost(player.getUUID()) && participants.contains(player.getUUID());
                if (stillRiding) {
                    boolean hitVoidFloor = false;
                    Vec3 dest = hitResult.getLocation();
                    if (hitResult instanceof BlockHitResult bhr) {
                        BlockPos hitPos = bhr.getBlockPos();
                        BlockState hitState = sl.getBlockState(hitPos);
                        net.minecraft.core.Direction dir = bhr.getDirection();
                        if (FinlandiaBlocks.NOTHING_BLOCK != null && hitState.is(FinlandiaBlocks.NOTHING_BLOCK)
                                && hitPos.getY() <= arena.getBorderMinY()) {
                            hitVoidFloor = true;
                        } else if (dir == net.minecraft.core.Direction.UP) {
                            dest = new Vec3(dest.x, hitPos.getY() + 1.0, dest.z);
                        } else if (dir == net.minecraft.core.Direction.DOWN) {
                            dest = new Vec3(dest.x, hitPos.getY() - 1.9, dest.z);
                        } else {
                            dest = dest.add(dir.getStepX() * 0.4, 0.05, dir.getStepZ() * 0.4);
                        }
                        if (!hitVoidFloor && FinlandiaBlocks.NOTHING_BLOCK != null && hitState.is(FinlandiaBlocks.NOTHING_BLOCK)) {
                            double minX = arena.getBorderMinX() + 1.25;
                            double maxX = arena.getBorderMaxX() - 0.25;
                            double minZ = arena.getBorderMinZ() + 1.25;
                            double maxZ = arena.getBorderMaxZ() - 0.25;
                            double maxY = arena.getBorderMaxY() - 2.1;
                            dest = new Vec3(
                                    Math.max(minX, Math.min(maxX, dest.x)),
                                    Math.min(maxY, dest.y),
                                    Math.max(minZ, Math.min(maxZ, dest.z))
                            );
                        }
                    }

                    player.stopRiding();
                    if (hitVoidFloor) {
                        this.discard();
                        handleNothingBlockTouch(player);
                        return;
                    }
                    player.setDeltaMovement(Vec3.ZERO);
                    player.resetFallDistance();
                    player.resetCurrentImpulseContext();
                    player.teleportTo(sl, dest.x, dest.y, dest.z, Set.of(), player.getYRot(), player.getXRot(), true);
                    player.resetFallDistance();
                    sl.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y + 0.8, dest.z, 28, 0.45, 0.55, 0.45, 0.12);
                    sl.playSound(null, dest.x, dest.y, dest.z, SoundEvents.PLAYER_TELEPORT,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
                } else {
                    this.ejectPassengers();
                }
                this.discard();
            }
        };
        pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.5f, 0.5f);
        pearl.addTag("finlandia_bw_entity");
        level.addFreshEntity(pearl);
        player.startRiding(pearl, true, true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_PEARL_THROW, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.1f);
        return pearl;
    }

    private InteractionResult launchBedbug(ServerPlayer player, InteractionHand hand, BedWarsPlayerState pState) {
        long lastTick = lastBedbugTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < BEDBUG_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastBedbugTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        mobs.launchBedbugSnowball(getLevel(), player, pState.getTeam(), this);
        return InteractionResult.SUCCESS;
    }

    private InteractionResult placeDreamDefender(ServerPlayer player, ItemStack held, BlockPos placePos, BedWarsPlayerState pState) {
        if (!arena.isInsideNothingBorder(placePos) || placePos.getY() < arena.getMinBuildY()) {
            player.sendSystemMessage(Component.literal("You can't summon a Dream Defender outside the arena!").withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            held.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        mobs.spawnDreamDefender(getLevel(), new Vec3(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5), pState.getTeam(), this);
        SoundHelper.sendTitle(
                player,
                Component.literal("DREAM DEFENDER").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("Summoned!").withStyle(ChatFormatting.WHITE),
                2, 22, 6
        );
        return InteractionResult.SUCCESS;
    }

    private InteractionResult placeTurret(ServerPlayer player, ItemStack held, BlockPos placePos, BedWarsPlayerState pState) {
        if (!arena.isInsideNothingBorder(placePos) || placePos.getY() < arena.getMinBuildY()) {
            player.sendSystemMessage(Component.literal("You can't deploy a Skeleton Turret outside the arena!").withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            held.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        mobs.spawnTurret(getLevel(), new Vec3(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5), pState.getTeam());
        SoundHelper.sendTitle(
                player,
                Component.literal("SKELETON TURRET").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Deployed!").withStyle(ChatFormatting.YELLOW),
                2, 22, 6
        );
        return InteractionResult.SUCCESS;
    }

    private InteractionResult placePopUpTower(ServerPlayer player, ItemStack held, BlockPos placePos, BedWarsPlayerState pState) {
        Optional<String> denied = arena.getPlacementDenialReason(placePos);
        if (denied.isPresent()) {
            player.sendSystemMessage(Component.literal(denied.get()).withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            held.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        popUpTowers.startTower(placePos, player.getDirection(), pState.getTeam());
        SoundHelper.play(player, SoundEvents.WOOL_PLACE, 0.9f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    private InteractionResult useSponge(ServerPlayer player, ItemStack held, BlockPos placePos) {
        Optional<String> denied = arena.getPlacementDenialReason(placePos);
        if (denied.isPresent()) {
            player.sendSystemMessage(Component.literal(denied.get()).withStyle(ChatFormatting.RED));
            SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            held.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        ServerLevel level = getLevel();
        int r = 4;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) {
                        continue;
                    }
                    BlockPos bp = placePos.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(bp);
                    if (st.is(Blocks.WATER)) {
                        level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        arena.unmarkPlayerPlaced(bp);
                    } else if (st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                            && st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
                        level.setBlock(bp, st.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false), Block.UPDATE_ALL);
                    }
                }
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, placePos.getX() + 0.5, placePos.getY() + 0.5, placePos.getZ() + 0.5,
                28, 1.8, 1.2, 1.8, 0.05);
        level.sendParticles(ParticleTypes.SPLASH, placePos.getX() + 0.5, placePos.getY() + 0.5, placePos.getZ() + 0.5,
                16, 1.4, 0.8, 1.4, 0.08);
        level.playSound(null, placePos, SoundEvents.SPONGE_ABSORB, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    /**
     * Launches a Bed Wars <b>Frozen Fireball</b> (1 Fireball + 2 Diamonds): flies straight like a Fireball,
     * trails snowflakes, turns blast blocks into fragile insta-mine cracking ice (no block destruction!),
     * and inflicts Slowness II for 3 seconds!
     */
    private InteractionResult launchFrozenFireball(ServerPlayer player, InteractionHand hand) {
        long lastTick = lastFireballTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < FIREBALL_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastFireballTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = getLevel();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.6));
        LargeFireball iceball = new LargeFireball(level, player, look.scale(1.25), 0) {
            @Override
            public void tick() {
                super.tick();
                if (!this.level().isClientSide()) {
                    ((ServerLevel) this.level()).sendParticles(ParticleTypes.SNOWFLAKE,
                            this.getX(), this.getY(), this.getZ(), 4, 0.2, 0.2, 0.2, 0.02);
                    if (this.tickCount > 200) {
                        this.discard();
                    }
                }
            }

            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == player && this.tickCount <= 3) {
                    return false;
                }
                if (isProtectedEntity(target)) {
                    return false;
                }
                if (target instanceof ServerPlayer sp && isGhost(sp.getUUID())) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled exclusively by onHit() below
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    if (hitResult instanceof EntityHitResult ehr && ehr.getEntity() == player && this.tickCount <= 3) {
                        return;
                    }
                    detonateFrozenFireballBlast((ServerLevel) this.level(), this.position(), player);
                    this.discard();
                }
            }
        };
        iceball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        iceball.setDeltaMovement(look.scale(1.25));
        iceball.addTag("finlandia_bw_entity");
        level.addFreshEntity(iceball);
        SoundHelper.play(player, SoundEvents.SNOW_GOLEM_SHOOT, 1.0f, 0.85f);
        SoundHelper.play(player, SoundEvents.GHAST_SHOOT, 0.55f, 1.55f);
        return InteractionResult.SUCCESS;
    }

    /**
     * Detonates a Bed Wars Frozen Fireball: freezes blocks within 2.6b into fragile insta-mine cracking ice
     * (never destroys blocks!), inflicts Slowness II for 3 seconds (60 ticks), and pushes nearby players.
     */
    public int detonateFrozenFireballBlast(ServerLevel level, Vec3 origin, ServerPlayer shooter) {
        int frozen = frozenIce.freezeBlast(level, origin, arena);
        level.sendParticles(ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 36, 1.6, 1.2, 1.6, 0.08);
        level.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 16, 1.2, 0.8, 1.2, 0.04);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.GLASS_BREAK,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.1f, 0.9f);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.WIND_CHARGE_BURST.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.25f);

        double r = FrozenIceTracker.SPLASH_RADIUS;
        AABB area = new AABB(origin.x - r, origin.y - r, origin.z - r, origin.x + r, origin.y + r, origin.z + r);
        for (Entity entity : level.getEntities((Entity) null, area, e -> e instanceof ServerPlayer)) {
            ServerPlayer victim = (ServerPlayer) entity;
            if (!victim.isAlive() || isGhost(victim.getUUID()) || !participants.contains(victim.getUUID())) {
                continue;
            }
            double dist = victim.position().distanceTo(origin);
            if (dist > r) {
                continue;
            }
            // Apply Slowness II for 3 seconds (60 ticks)
            victim.addEffect(new MobEffectInstance(
                    MobEffects.SLOWNESS,
                    FrozenIceTracker.SLOWNESS_TICKS,
                    FrozenIceTracker.SLOWNESS_AMPLIFIER,
                    false, true, true
            ));
            boolean selfHit = shooter != null && victim.getUUID().equals(shooter.getUUID());
            double falloff = Math.max(0.25, 1.0 - (dist / (r + 0.5)));
            float damage = (float) (4.0 * falloff * (selfHit ? 0.5 : 1.0));
            DamageSource dmgSource = shooter != null
                    ? level.damageSources().playerAttack(shooter)
                    : level.damageSources().freeze();
            applyingFireballBlastDamage = true;
            try {
                victim.hurtServer(level, dmgSource, damage);
            } finally {
                applyingFireballBlastDamage = false;
            }
            if (victim.isAlive() && !isGhost(victim.getUUID())) {
                FireballRules.applyFireballKnockback(victim, origin, r, 1.35, 0.85);
            }
        }
        return frozen;
    }

    /**
     * Launches a Bed Wars Bridge Egg that lays a continuous 2-wide team-colored wool bridge on every
     * single flight tick, respecting all arena placement/protection rules and marking placed blocks breakable.
     */
    private InteractionResult launchBridgeEgg(ServerPlayer player, InteractionHand hand) {
        long lastTick = lastBridgeEggTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < BRIDGE_EGG_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastBridgeEggTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = getLevel();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }

        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        BlockState teamWool = (pState != null ? pState.getTeam().getWoolBlock() : Blocks.WOOL.white()).defaultBlockState();
        bridgeEggs.launch(
                level,
                player,
                teamWool,
                (lvl, bp) -> arena.getPlacementDenialReason(bp).isEmpty() && lvl.getBlockState(bp).isAir(),
                arena::markPlayerPlaced,
                target -> !isProtectedEntity(target) && !(target instanceof ServerPlayer sp && isGhost(sp.getUUID())),
                arena.getMinBuildY(),
                "finlandia_bw_entity"
        );
        return InteractionResult.SUCCESS;
    }

    private InteractionResult launchBouncyBridgeEgg(ServerPlayer player, InteractionHand hand) {
        long lastTick = lastBridgeEggTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < BRIDGE_EGG_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastBridgeEggTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = getLevel();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }

        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        BlockState teamWool = (pState != null ? pState.getTeam().getWoolBlock() : Blocks.WOOL.white()).defaultBlockState();
        bridgeEggs.launchBouncy(
                level,
                player,
                teamWool,
                (lvl, bp) -> arena.getPlacementDenialReason(bp).isEmpty() && lvl.getBlockState(bp).isAir(),
                arena::markPlayerPlaced,
                target -> !isProtectedEntity(target) && !(target instanceof ServerPlayer sp && isGhost(sp.getUUID())),
                arena.getMinBuildY(),
                "finlandia_bw_entity",
                BedWarsShopCatalog.createBouncyBridgeEgg(1)
        );
        return InteractionResult.SUCCESS;
    }

    private InteractionResult launchBouncyBall(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = getLevel();
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        io.github.landrcy.finlandia.core.BouncyBallHelper.launchHandThrown(
                level,
                player,
                target -> !isProtectedEntity(target) && !(target instanceof ServerPlayer sp && isGhost(sp.getUUID())),
                "finlandia_bw_entity"
        );
        return InteractionResult.SUCCESS;
    }

    /**
     * Activates the 1-use Sonic Boom (Warden's Heart) ability: consumes 1 item and starts the
     * 1-second Slowness camera zoom-in charge before firing a 20-block Warden Sonic Boom.
     */
    private InteractionResult activateSonicBoom(ServerPlayer player, InteractionHand hand) {
        if (sonicBooms.isCharging(player.getUUID())) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!BedWarsShopCatalog.isSonicBoom(stack)) {
            return InteractionResult.PASS;
        }
        if (!sonicBooms.startCharge(getLevel(), player, tickCount)) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Launches a BedWars Fireball without ever creating vanilla fire on blocks,
     * with short cooldown protection and self-clip grace for sprinting players.
     */
    private InteractionResult launchFireball(ServerPlayer player, InteractionHand hand) {
        long lastTick = lastFireballTick.getOrDefault(player.getUUID(), -100L);
        if (tickCount - lastTick < FIREBALL_COOLDOWN_TICKS) {
            return InteractionResult.SUCCESS;
        }
        lastFireballTick.put(player.getUUID(), tickCount);

        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = getLevel();
        if (!player.isCreative()) {
            stack.shrink(1);
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.6));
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
                if (isProtectedEntity(target)) {
                    return false;
                }
                if (target instanceof ServerPlayer sp && isGhost(sp.getUUID())) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled exclusively by onHit() below so vanilla never sets fire or deals raw fireball damage
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    if (hitResult instanceof EntityHitResult ehr && ehr.getEntity() == player && this.tickCount <= 3) {
                        return;
                    }
                    detonateBedWarsBlast((ServerLevel) this.level(), this.position(), player, 2.6, 5.5, 1.45, true);
                    this.discard();
                }
            }
        };
        fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        fireball.setDeltaMovement(look.scale(1.25));
        fireball.addTag("finlandia_bw_entity");
        level.addFreshEntity(fireball);
        SoundHelper.play(player, SoundEvents.GHAST_SHOOT, 0.9f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    /** Instant 1-tap mining for Frozen Fireball ice blocks (zero water spawned!). */
    public InteractionResult onAttackBlock(ServerPlayer player, BlockPos pos) {
        if (state != State.ACTIVE) {
            return InteractionResult.PASS;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return InteractionResult.PASS;
        }
        if (frozenIce.instaMine(getLevel(), arena, pos)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state != State.ACTIVE) {
            return false;
        }
        BedWarsPlayerState pState = playerGameStates.get(player.getUUID());
        if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
            return false;
        }
        if (FinlandiaBlocks.NOTHING_BLOCK != null && getLevel().getBlockState(pos).is(FinlandiaBlocks.NOTHING_BLOCK)) {
            return false;
        }

        // Frozen Fireball ice is always insta-mine and shatters cleanly with zero water!
        if (frozenIce.instaMine(getLevel(), arena, pos)) {
            return false;
        }

        // Bed breaking check
        Optional<BedWarsTeamColor> bedOwnerOpt = arena.getBedOwnerAt(pos);
        if (bedOwnerOpt.isPresent()) {
            BedWarsTeamColor bedTeam = bedOwnerOpt.get();
            if (bedTeam == pState.getTeam()) {
                player.sendSystemMessage(Component.literal("You can't destroy your own bed!").withStyle(ChatFormatting.RED));
                SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.9f, 1.0f);
                return false;
            }
            BedWarsTeamState targetTeamState = teamStates.get(bedTeam);
            if (!targetTeamState.isBedAlive()) {
                return false;
            }
            destroyBed(bedTeam, player, pState);
            return false; // We already cleared both bed halves without dropping a bed item
        }

        if (!arena.isPlayerPlaced(pos)) {
            player.sendSystemMessage(Component.literal("You can only break blocks placed by a player!").withStyle(ChatFormatting.RED));
            return false;
        }

        ServerLevel level = getLevel();
        BlockState targetState = level.getBlockState(pos);
        // Aegis Block absorbs its first break attempt and cracks instead of vanishing!
        if (io.github.landrcy.finlandia.block.AegisBlock.tryAbsorbBreak(level, pos, targetState)) {
            return false;
        }
        // Bramble Brick releases a thorny spore burst applying Mining Fatigue I on break
        if (targetState.getBlock() instanceof io.github.landrcy.finlandia.block.BrambleBrickBlock) {
            io.github.landrcy.finlandia.block.BrambleBrickBlock.applyBreakFatigue(level, pos, player);
        }

        if (decayGrates.untrack(level, pos)) {
            BlockState oldState = level.getBlockState(pos);
            level.levelEvent(null, 2001, pos, Block.getId(oldState));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            arena.unmarkPlayerPlaced(pos);
            return false;
        }

        arena.unmarkPlayerPlaced(pos);
        return true;
    }

    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.ACTIVE) {
            return false;
        }
        BedWarsPlayerState victimState = playerGameStates.get(victim.getUUID());
        if (victimState == null || victimState.isPermanentlyEliminated() || victimState.isRespawning()) {
            return false;
        }
        if (victimState.getSpawnProtectTicks() > 0) {
            return false;
        }

        // Never allow friendly Dream Defenders, Bedbugs, or Turrets to damage their own team!
        if (source.getEntity() != null && mobs.isFriendlyMob(source.getEntity().getUUID(), victimState.getTeam())) {
            return false;
        }

        ServerPlayer attacker = null;
        if (source.getEntity() instanceof ServerPlayer sp) {
            attacker = sp;
        }
        if (attacker != null) {
            if (isGhost(attacker.getUUID())) {
                return false; // Ghosts can never deal damage
            }
            if (!attacker.getUUID().equals(victim.getUUID())) {
                BedWarsPlayerState attackerState = playerGameStates.get(attacker.getUUID());
                if (attackerState != null) {
                    if (attackerState.getTeam() == victimState.getTeam()) {
                        return applyingFireballBlastDamage || applyingSonicBoomDamage; // Fireballs & Sonic Boom hit teammates too; melee/arrows keep no friendly fire
                    }
                    victimState.recordDamageFrom(attacker.getUUID(), tickCount);
                }
            }
        }
        return true;
    }

    public boolean areTeammates(UUID first, UUID second) {
        if (first == null || second == null || first.equals(second)) {
            return false;
        }
        BedWarsPlayerState a = playerGameStates.get(first);
        BedWarsPlayerState b = playerGameStates.get(second);
        return a != null && b != null && a.getTeam() == b.getTeam();
    }

    public boolean applySonicBoomDamage(ServerLevel level, net.minecraft.world.entity.LivingEntity target, DamageSource source, float amount) {
        boolean prev = applyingSonicBoomDamage;
        applyingSonicBoomDamage = true;
        try {
            return target.hurtServer(level, source, amount);
        } finally {
            applyingSonicBoomDamage = prev;
        }
    }

    /**
     * Intercepts actual lethal damage AFTER armor, Protection enchantments, and absorption are applied,
     * transitioning the player cleanly into Adventure Ghost Mode without any vanilla death screen.
     */
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.ACTIVE) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        BedWarsPlayerState victimState = playerGameStates.get(victim.getUUID());
        if (victimState == null || victimState.isPermanentlyEliminated() || victimState.isRespawning()) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }

        ServerPlayer attacker = null;
        if (source.getEntity() instanceof ServerPlayer sp && !sp.getUUID().equals(victim.getUUID())) {
            BedWarsPlayerState attackerState = playerGameStates.get(sp.getUUID());
            if (attackerState != null && attackerState.getTeam() != victimState.getTeam()) {
                attacker = sp;
            }
        }
        ServerPlayer credited = attacker != null
                ? attacker
                : Optional.ofNullable(victimState.getRecentAttacker(tickCount, COMBAT_CREDIT_WINDOW_TICKS))
                .map(id -> server.getPlayerList().getPlayer(id))
                .orElse(null);

        handlePlayerDeath(victim, credited, false);
        return false;
    }

    private void destroyBed(BedWarsTeamColor bedTeam, ServerPlayer breaker, BedWarsPlayerState breakerState) {
        ServerLevel level = getLevel();
        BedWarsTeamState victimTeam = teamStates.get(bedTeam);
        victimTeam.setBedAlive(false);
        breakerState.incrementBedsBroken();

        BedWarsArena.TeamBase base = arena.getBase(bedTeam);
        level.setBlock(base.bedFootPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(base.bedHeadPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);

        // Broadcast dramatic Hypixel Bed Destruction message + Ender Dragon roar!
        broadcast(Component.empty());
        broadcast(Component.literal("BED DESTRUCTION > ").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                .append(Component.literal(bedTeam.getDisplayName() + " Bed ").withStyle(bedTeam.getChatColor(), ChatFormatting.BOLD))
                .append(Component.literal("was destroyed by ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(breaker.getName().getString()).withStyle(breakerState.getTeam().getChatColor()))
                .append(Component.literal("!").withStyle(ChatFormatting.GRAY)));
        broadcast(Component.empty());

        for (ServerPlayer online : getOnlineParticipants()) {
            BedWarsPlayerState ps = playerGameStates.get(online.getUUID());
            if (ps != null && ps.getTeam() == bedTeam) {
                SoundHelper.sendTitle(
                        online,
                        Component.literal("BED DESTROYED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("You will no longer respawn!").withStyle(ChatFormatting.WHITE),
                        5, 60, 10
                );
                SoundHelper.play(online, SoundEvents.ENDER_DRAGON_GROWL, 1.0f, 1.0f);
            } else {
                SoundHelper.play(online, SoundEvents.ENDER_DRAGON_GROWL, 0.7f, 1.15f);
            }
        }
    }

    /**
     * Checks if {@code victim} carries a <b>Void Totem</b> when falling/knocked into the void.
     * Consumes 1 Void Totem, warps them directly back to their base spawn, reduces their Max HP
     * by 1 heart container ({@value #VOID_TOTEM_HEART_PENALTY_HP} HP) for that life, and shows a
     * clean {@code VOID TOTEM} / {@code Saved you!} title.
     */
    private boolean tryTriggerVoidTotem(ServerPlayer victim, BedWarsPlayerState victimState) {
        ItemStack found = null;
        ItemStack offhand = victim.getOffhandItem();
        if (BedWarsShopCatalog.isVoidTotem(offhand)) {
            found = offhand;
        } else {
            Inventory inv = victim.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (BedWarsShopCatalog.isVoidTotem(st)) {
                    found = st;
                    break;
                }
            }
        }
        if (found == null || found.isEmpty()) {
            return false;
        }

        BedWarsArena.TeamBase base = arena.getBase(victimState.getTeam());
        if (base == null) {
            return false;
        }
        found.shrink(1);
        victim.containerMenu.broadcastChanges();

        victimState.incrementVoidTotemHeartsLost();
        double newMaxHp = Math.max(2.0, 20.0 - victimState.getVoidTotemHeartsLost() * VOID_TOTEM_HEART_PENALTY_HP);
        AttributeInstance maxHealthAttr = victim.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr != null) {
            maxHealthAttr.setBaseValue(newMaxHp);
        }

        ServerLevel level = getLevel();
        Vec3 spawn = base.spawnPos();
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0.0;
        victim.clearFire();
        victim.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), base.spawnYaw(), 0.0f, true);
        victim.setHealth(Math.min((float) newMaxHp, VOID_TOTEM_RESCUE_HP));
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, VOID_TOTEM_BLINDNESS_TICKS, 0, false, true, true));

        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, spawn.x, spawn.y + 1.0, spawn.z, 32, 0.5, 0.7, 0.5, 0.25);
        SoundHelper.play(victim, SoundEvents.TOTEM_USE, 0.9f, 1.1f);
        SoundHelper.sendTitle(
                victim,
                Component.literal("VOID TOTEM").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                Component.literal("Saved you!").withStyle(ChatFormatting.AQUA),
                2, 30, 8
        );
        return true;
    }

    private void handlePlayerDeath(ServerPlayer victim, ServerPlayer killer, boolean voidDeath) {
        sonicBooms.cancelCharge(victim);
        dismountRidePearl(victim);
        BedWarsPlayerState victimState = playerGameStates.get(victim.getUUID());
        if (victimState == null || victimState.isPermanentlyEliminated() || victimState.isRespawning()) {
            return;
        }
        if (voidDeath && tryTriggerVoidTotem(victim, victimState)) {
            return;
        }
        BedWarsTeamState victimTeam = teamStates.get(victimState.getTeam());
        boolean finalKill = !victimTeam.isBedAlive();

        // Transfer held BedWars currencies to killer (exact Hypixel mechanic)
        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            transferResources(victim, killer);
            BedWarsPlayerState killerState = playerGameStates.get(killer.getUUID());
            if (killerState != null) {
                if (finalKill) {
                    killerState.incrementFinalKills();
                } else {
                    killerState.incrementKills();
                }
            }
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, finalKill ? 1.8f : 1.3f);
        }

        // Death broadcast
        Component msg;
        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            BedWarsTeamColor killerColor = Optional.ofNullable(playerGameStates.get(killer.getUUID()))
                    .map(BedWarsPlayerState::getTeam).orElse(BedWarsTeamColor.RED);
            String verb = voidDeath ? " was knocked into the void by " : " was killed by ";
            msg = Component.literal(victim.getName().getString()).withStyle(victimState.getTeam().getChatColor())
                    .append(Component.literal(verb).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(killer.getName().getString()).withStyle(killerColor.getChatColor()))
                    .append(Component.literal(".").withStyle(ChatFormatting.GRAY));
        } else {
            String verb = voidDeath ? " fell into the void." : " died.";
            msg = Component.literal(victim.getName().getString()).withStyle(victimState.getTeam().getChatColor())
                    .append(Component.literal(verb).withStyle(ChatFormatting.GRAY));
        }
        if (finalKill) {
            msg = msg.copy().append(Component.literal(" FINAL KILL!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        broadcast(msg);

        // Move victim into Adventure Ghost Mode (fly + invisible + weakness + no item pickup)
        victimState.clearRecentAttacker();
        victimState.downgradeToolsOnDeath();
        victimState.resetVoidTotemHeartsLost();
        enterGhostMode(victim);

        if (finalKill) {
            victimState.setPermanentlyEliminated(true);
            SoundHelper.sendTitle(
                    victim,
                    Component.literal("YOU DIED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("You have been eliminated! (Ghost Mode)").withStyle(ChatFormatting.GRAY),
                    5, 60, 15
            );
            SoundHelper.playAll(getOnlineParticipants(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.3f);
            checkTeamEliminationsAndVictory();
        } else {
            victimState.setRespawnTicks(RESPAWN_TICKS);
            SoundHelper.sendTitle(
                    victim,
                    Component.literal("YOU DIED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("You will respawn in ").withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal("5").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                            .append(Component.literal(" seconds!").withStyle(ChatFormatting.YELLOW)),
                    0, 25, 0
            );
            SoundHelper.play(victim, SoundEvents.PLAYER_HURT, 0.9f, 0.9f);
        }
    }

    /**
     * Transitions a BedWars player into Ghost Mode:
     * Adventure mode, flight enabled, 100% invisible (no armor visible), Weakness 255, and item pickup blocked.
     */
    private void enterGhostMode(ServerPlayer player) {
        player.closeContainer();
        playerStates.prepareClean(player, GameType.ADVENTURE);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);

        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        applyGhostEffects(player);

        Vec3 spectatePos = new Vec3(arena.getCenter().getX() + 0.5, arena.getCenter().getY() + 14.0, arena.getCenter().getZ() + 0.5);
        player.teleportTo(getLevel(), spectatePos.x, spectatePos.y, spectatePos.z, Set.of(), 0.0f, 35.0f, true);
    }

    private void maintainGhostState(ServerPlayer player) {
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        if (!player.hasEffect(MobEffects.INVISIBILITY) || !player.hasEffect(MobEffects.WEAKNESS)) {
            applyGhostEffects(player);
        }
        player.fallDistance = 0.0;

        // Keep flying ghosts comfortably inside the Nothing Block border box
        double minX = arena.getBorderMinX() + 2.0;
        double maxX = arena.getBorderMaxX() - 2.0;
        double minY = arena.getBorderMinY() + 2.0;
        double maxY = arena.getBorderMaxY() - 2.0;
        double minZ = arena.getBorderMinZ() + 2.0;
        double maxZ = arena.getBorderMaxZ() - 2.0;
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        if (x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) {
            double cx = Math.max(minX, Math.min(maxX, x));
            double cy = Math.max(minY, Math.min(maxY, y));
            double cz = Math.max(minZ, Math.min(maxZ, z));
            player.teleportTo(getLevel(), cx, cy, cz, Set.of(), player.getYRot(), player.getXRot(), true);
        }
    }

    private static void applyGhostEffects(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MobEffectInstance.INFINITE_DURATION, 255, false, false, false));
    }

    private void transferResources(ServerPlayer victim, ServerPlayer killer) {
        for (BedWarsShopCatalog.Currency currency : BedWarsShopCatalog.Currency.values()) {
            int count = currency.countIn(victim);
            if (count > 0) {
                currency.consume(victim, count);
                killer.getInventory().add(new ItemStack(currency.getItem(), count));
                killer.sendSystemMessage(Component.literal("+" + count + " " + currency.getDisplayName())
                        .withStyle(currency.getColor()));
            }
        }
    }

    private void checkTeamEliminationsAndVictory() {
        List<BedWarsTeamColor> survivingTeams = new ArrayList<>();
        for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
            BedWarsTeamState ts = teamStates.get(color);
            if (ts.isEliminated()) {
                continue;
            }
            int activeMembers = countAliveMembers(color);
            if (activeMembers <= 0) {
                ts.setEliminated(true);
                broadcast(Component.literal("TEAM ELIMINATED > ").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                        .append(Component.literal(color.getDisplayName() + " Team ").withStyle(color.getChatColor(), ChatFormatting.BOLD))
                        .append(Component.literal("has been eliminated!").withStyle(ChatFormatting.RED)));
            } else {
                survivingTeams.add(color);
            }
        }

        // Only auto-end on victory if the match started with 2+ teams (so solo admin testing doesn't instantly end!)
        int initialTeamCount = 0;
        for (BedWarsTeamState ts : teamStates.values()) {
            if (!ts.getMembers().isEmpty()) {
                initialTeamCount++;
            }
        }
        if (initialTeamCount >= 2 && survivingTeams.size() == 1) {
            BedWarsTeamColor winner = survivingTeams.getFirst();
            concludeMatch(winner, winner.getDisplayName() + " Team wins the game!");
        } else if (survivingTeams.isEmpty()) {
            concludeMatch(null, "All teams eliminated!");
        }
    }

    private void concludeMatch(BedWarsTeamColor winner, String summary) {
        if (state == State.ENDING) {
            return;
        }
        state = State.ENDING;
        endingSecondsRemaining = ENDING_SECONDS;

        broadcast(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        if (winner != null) {
            broadcast(Component.literal("  VICTORY! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(winner.getDisplayName() + " Team").withStyle(winner.getChatColor(), ChatFormatting.BOLD))
                    .append(Component.literal(" wins BedWars!").withStyle(ChatFormatting.YELLOW)));
        } else {
            broadcast(Component.literal("  GAME OVER — " + summary).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        }
        broadcast(Component.literal("========================================").withStyle(ChatFormatting.GOLD));

        for (ServerPlayer player : getOnlineParticipants()) {
            BedWarsPlayerState ps = playerGameStates.get(player.getUUID());
            boolean won = winner != null && ps != null && ps.getTeam() == winner;
            SoundHelper.sendTitle(
                    player,
                    won ? Component.literal("VICTORY!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            : Component.literal("GAME OVER!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal(summary).withStyle(ChatFormatting.YELLOW),
                    5, 80, 15
            );
            SoundHelper.play(player,
                    won ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP,
                    0.9f, 1.0f);
        }
    }

    /**
     * Controlled BedWars explosion used by Fireballs and TNT:
     * <ul>
     *   <li><b>Fireballs</b> destroy ONLY player-placed soft blocks (wool, wood planks, ladders, etc. via
     *       {@link FireballRules#isFireballDestructible}) — never End Stone, Terracotta, Blast-Proof Glass,
     *       Obsidian, or map terrain — and deal explosion damage + strong synced knockback to <b>everyone</b>.</li>
     *   <li><b>TNT</b> blasts player-placed blocks (including End Stone &amp; Terracotta) while sparing Obsidian,
     *       Blast-Proof Glass, Nothing Blocks, and map terrain.</li>
     * </ul>
     */
    public void detonateBedWarsBlast(
            ServerLevel level,
            Vec3 origin,
            ServerPlayer sourcePlayer,
            double radius,
            double maxDamage,
            double knockbackStrength,
            boolean isFireball
    ) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, origin.x, origin.y, origin.z, 1, 0, 0, 0, 0);
        SoundHelper.playAll(getOnlineParticipants(), SoundEvents.GENERIC_EXPLODE, 0.85f, 1.0f);

        // Authentic Minecraft 16x16x16 (1,352-ray) blast-resistance explosion physics:
        // Fireballs (power 1.9) break wool & outer wood while stopping on End Stone/Terracotta/Glass/Water;
        // TNT (power 3.8) damages End Stone, Fence, Bramble, Aegis, Terracotta & Wood while outer shells shield inner layers!
        float blastPower = isFireball ? 1.9f : (float) radius;
        var blastResult = FireballRules.computeRaytracedExplosion(
                level,
                origin,
                blastPower,
                isFireball,
                true,
                arena::isPlayerPlaced
        );
        for (BlockPos bp : blastResult.aegisToCrack()) {
            io.github.landrcy.finlandia.block.AegisBlock.tryAbsorbBreak(level, bp, level.getBlockState(bp));
        }
        for (BlockPos bp : blastResult.blocksToBreak()) {
            level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            arena.unmarkPlayerPlaced(bp);
        }

        // Fireballs deal damage & strong knockback to EVERYONE (self, teammates, and enemies); TNT skips teammates
        BedWarsPlayerState sourceState = sourcePlayer != null ? playerGameStates.get(sourcePlayer.getUUID()) : null;
        double entityRadius = isFireball ? radius + 2.0 : radius + 1.4;
        for (ServerPlayer player : getOnlineParticipants()) {
            BedWarsPlayerState ps = playerGameStates.get(player.getUUID());
            if (ps == null || ps.isPermanentlyEliminated() || ps.isRespawning()) {
                continue;
            }
            boolean isSelf = sourcePlayer != null && sourcePlayer.getUUID().equals(player.getUUID());
            boolean isTeammate = !isSelf && sourceState != null && sourceState.getTeam() == ps.getTeam();
            if (!isFireball && isTeammate) {
                continue;
            }
            double dist = player.position().distanceTo(origin);
            if (dist <= entityRadius) {
                double falloff = Math.max(0.0, 1.0 - (dist / entityRadius));
                float dmg = (float) Math.max(1.5, maxDamage * (0.35 + 0.65 * falloff));
                DamageSource ds = (!isSelf && !isTeammate && sourcePlayer != null)
                        ? level.damageSources().explosion(sourcePlayer, sourcePlayer)
                        : level.damageSources().explosion(null, null);

                boolean prevFlag = applyingFireballBlastDamage;
                if (isFireball) {
                    applyingFireballBlastDamage = true;
                }
                try {
                    player.hurtServer(level, ds, dmg);
                } finally {
                    applyingFireballBlastDamage = prevFlag;
                }

                // Apply synced Fireball/TNT knockback AFTER hurtServer so vanilla hit-knockback never halves it!
                if (!ps.isPermanentlyEliminated() && !ps.isRespawning()) {
                    FireballRules.applyFireballKnockback(player, origin, entityRadius, knockbackStrength, 0.95);
                }
            }
        }
    }

    /**
     * Effective Bed Wars TNT destruction radius for a given block type:
     * <ul>
     *   <li>Obsidian / Bedrock / Blast-Proof Glass / Nothing Block: {@code 0.0} (blast-proof)</li>
     *   <li>End Stone / End Stone Bricks: {@code min(baseRadius, 2.15)} (sturdy blast resistance — only breaks right near TNT core)</li>
     *   <li>Cracked Aegis Block: {@code min(baseRadius, 2.5)} (shielded Aegis absorbs the first TNT blast)</li>
     *   <li>Electric Fence: {@code min(baseRadius, 2.6)}</li>
     *   <li>Terracotta / Hardened Clay / Bramble Brick: {@code min(baseRadius, 3.0)}</li>
     *   <li>Soft blocks (Wool, Planks, Ladders): full {@code baseRadius}</li>
     * </ul>
     */
    public static double tntEffectiveBreakRadius(Block block, double baseRadius) {
        if (isBlastProof(block)) {
            return 0.0;
        }
        if (isEndStone(block)) {
            return Math.min(baseRadius, 2.15);
        }
        if (block instanceof io.github.landrcy.finlandia.block.AegisBlock) {
            return Math.min(baseRadius, 2.5);
        }
        if (block instanceof io.github.landrcy.finlandia.block.ElectricFenceBlock) {
            return Math.min(baseRadius, 2.6);
        }
        if (isTerracotta(block) || block instanceof io.github.landrcy.finlandia.block.BrambleBrickBlock) {
            return Math.min(baseRadius, 3.0);
        }
        return baseRadius;
    }

    /**
     * Shockwave attenuation contributed when a TNT blast ray passes through {@code state}.
     * A shielded {@link io.github.landrcy.finlandia.block.AegisBlock} completely blocks TNT rays behind it.
     */
    public static double tntRayAttenuation(BlockState state) {
        if (state == null) {
            return 0.0;
        }
        if (io.github.landrcy.finlandia.block.AegisBlock.isShielded(state)) {
            return 100.0;
        }
        return tntRayAttenuation(state.getBlock());
    }

    /**
     * Shockwave attenuation contributed when a TNT blast ray passes through {@code block} on its way
     * to a target block behind it. Blast-proof blocks completely stop the ray; End Stone heavily dampens it.
     */
    public static double tntRayAttenuation(Block block) {
        if (isBlastProof(block)) {
            return 100.0;
        }
        if (isEndStone(block)) {
            return 1.75;
        }
        if (block instanceof io.github.landrcy.finlandia.block.AegisBlock) {
            return 1.2;
        }
        if (isTerracotta(block) || block instanceof io.github.landrcy.finlandia.block.BrambleBrickBlock) {
            return 0.95;
        }
        if (block instanceof io.github.landrcy.finlandia.block.ElectricFenceBlock) {
            return 0.6;
        }
        if (block == Blocks.OAK_PLANKS || block.getExplosionResistance() >= 2.0f) {
            return 0.35;
        }
        return 0.0;
    }

    private static double computeTntRayAttenuation(ServerLevel level, Vec3 origin, BlockPos targetPos, double budget) {
        Vec3 target = Vec3.atCenterOf(targetPos);
        Vec3 delta = target.subtract(origin);
        double totalLen = delta.length();
        if (totalLen <= 0.45) {
            return 0.0;
        }
        int steps = Math.max(2, (int) Math.ceil(totalLen / 0.35));
        double stepX = delta.x / steps;
        double stepY = delta.y / steps;
        double stepZ = delta.z / steps;

        double attenuation = 0.0;
        BlockPos lastChecked = null;
        for (int i = 1; i < steps; i++) {
            BlockPos sample = BlockPos.containing(origin.x + stepX * i, origin.y + stepY * i, origin.z + stepZ * i);
            if (sample.equals(targetPos) || sample.equals(lastChecked)) {
                continue;
            }
            lastChecked = sample;
            BlockState state = level.getBlockState(sample);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            attenuation += tntRayAttenuation(state);
            if (attenuation > budget) {
                return attenuation;
            }
        }
        return attenuation;
    }

    private static boolean isEndStone(Block block) {
        return block == Blocks.END_STONE || block == Blocks.END_STONE_BRICKS;
    }

    private static boolean isTerracotta(Block block) {
        return block == Blocks.TERRACOTTA || Blocks.DYED_TERRACOTTA.asList().contains(block);
    }

    private static boolean isBlastProof(Block block) {
        return block == Blocks.OBSIDIAN
                || block == Blocks.BEDROCK
                || block == Blocks.GLASS
                || block == FinlandiaBlocks.NOTHING_BLOCK
                || Blocks.STAINED_GLASS.asList().contains(block);
    }

    // --- Reset ---

    public void resetNow() {
        ServerLevel level = getLevel();
        decayGrates.clearAll(level);
        sonicBooms.clearAll(level);
        bridgeEggs.clearAll(level);
        popUpTowers.clearAll();
        frozenIce.clearAll(level, arena);
        mobs.clearAll(level);
        lastBridgeEggTick.clear();
        lastBedbugTick.clear();
        lastRidePearlTick.clear();
        for (ServerPlayer player : getOnlineParticipants()) {
            dismountRidePearl(player);
        }
        despawnManagedEntities(level);
        BedWarsMapBuilder.resetArenaBlocks(level, arena);

        for (ServerPlayer player : getOnlineParticipants()) {
            playerStates.restore(player, server);
        }
        for (UUID uuid : participants) {
            if (server.getPlayerList().getPlayer(uuid) == null) {
                playerStates.discard(uuid);
            }
        }

        participants.clear();
        readyPlayers.clear();
        preferredTeams.clear();
        playerGameStates.clear();
        lastFireballTick.clear();
        for (BedWarsTeamColor color : BedWarsTeamColor.values()) {
            teamStates.put(color, new BedWarsTeamState(color));
        }
        state = State.WAITING;
        countdownSeconds = COUNTDOWN_SECONDS;
        elapsedMatchSeconds = 0;
        endingSecondsRemaining = 0;
        diamondTier = 1;
        emeraldTier = 1;
        bedsAutoDestroyed = false;
    }

    // --- HUD Sync Payload Builder ---

    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        BedWarsPlayerState pState = playerGameStates.get(viewer.getUUID());
        BedWarsTeamColor viewerTeam = pState != null ? pState.getTeam() : preferredTeams.get(viewer.getUUID());

        int waitingCap = Math.min(MAX_PLAYERS, gameMode.getMaxPlayers());
        String phaseText = switch (state) {
            case WAITING -> "Waiting (" + participants.size() + "/" + waitingCap + ")";
            case STARTING -> "Starting in " + countdownSeconds + "s";
            case ACTIVE -> formatClock(elapsedMatchSeconds);
            case ENDING -> "Match Ended (" + endingSecondsRemaining + "s)";
        };

        String nextEventText = state == State.ACTIVE ? computeNextEventText() : "";
        List<ServerHudSyncPayload.TeamStatus> teams = new ArrayList<>();
        if (state == State.ACTIVE || state == State.ENDING) {
            for (BedWarsTeamColor color : arena.getMapSize().getTeams()) {
                BedWarsTeamState ts = teamStates.get(color);
                teams.add(new ServerHudSyncPayload.TeamStatus(
                        color.getShortLetter(),
                        color.getDisplayName(),
                        color.getArgbColor(),
                        ts.isBedAlive(),
                        countAliveMembers(color),
                        ts.isEliminated(),
                        color == viewerTeam
                ));
            }
        }

        List<String> extra;
        if (state == State.WAITING || state == State.STARTING) {
            int ready = readyPlayers.size();
            int req = getRequiredReadyCount();
            boolean viewerReady = readyPlayers.contains(viewer.getUUID());
            String readyLine = viewerReady
                    ? "§a✔ Ready: §f" + ready + "/" + req + " §7(2/3)"
                    : "§e★ Ready: §f" + ready + "/" + req + " §7(Click ★)";
            extra = List.of(
                    readyLine,
                    "§7Mode: §e" + gameMode.getDisplayName() + " §7• Map: §b" + arena.getMapSize().getMapName(),
                    viewerTeam != null ? "§7Team: §f" + viewerTeam.getDisplayName() : "§7Team: §fAuto"
            );
        } else {
            extra = List.of();
        }

        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "BED WARS",
                phaseText,
                nextEventText,
                pState != null ? pState.getKills() : 0,
                pState != null ? pState.getFinalKills() : 0,
                pState != null ? pState.getBedsBroken() : 0,
                pState != null ? pState.getRespawnSecondsCeil() : 0,
                teams,
                extra
        );
    }

    private String computeNextEventText() {
        if (elapsedMatchSeconds < 360) {
            return "Diamond II in " + formatClock(360 - elapsedMatchSeconds);
        }
        if (elapsedMatchSeconds < 540) {
            return "Emerald II in " + formatClock(540 - elapsedMatchSeconds);
        }
        if (elapsedMatchSeconds < 720) {
            return "Diamond III in " + formatClock(720 - elapsedMatchSeconds);
        }
        if (elapsedMatchSeconds < 900) {
            return "Emerald III in " + formatClock(900 - elapsedMatchSeconds);
        }
        if (elapsedMatchSeconds < 1080) {
            return "Bed Gone in " + formatClock(1080 - elapsedMatchSeconds);
        }
        return "Game End in " + formatClock(Math.max(0, 1320 - elapsedMatchSeconds));
    }

    private static String formatClock(int totalSeconds) {
        int m = Math.max(0, totalSeconds) / 60;
        int s = Math.max(0, totalSeconds) % 60;
        return String.format("%d:%02d", m, s);
    }

    // --- Helpers ---

    private int countAliveMembers(BedWarsTeamColor color) {
        int count = 0;
        for (UUID uuid : teamStates.get(color).getMembers()) {
            BedWarsPlayerState ps = playerGameStates.get(uuid);
            if (ps != null && !ps.isPermanentlyEliminated()) {
                count++;
            }
        }
        return count;
    }

    public List<ServerPlayer> getOnlineParticipants() {
        List<ServerPlayer> list = new ArrayList<>(participants.size());
        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                list.add(sp);
            }
        }
        return list;
    }

    public List<ServerPlayer> getOnlineTeamMembers(BedWarsTeamColor color) {
        List<ServerPlayer> list = new ArrayList<>();
        for (UUID uuid : teamStates.get(color).getMembers()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                list.add(sp);
            }
        }
        return list;
    }

    public void broadcast(Component message) {
        for (ServerPlayer player : getOnlineParticipants()) {
            player.sendSystemMessage(message);
        }
    }

    public void broadcastToTeam(BedWarsTeamColor color, Component message) {
        for (ServerPlayer player : getOnlineTeamMembers(color)) {
            player.sendSystemMessage(message);
        }
    }
}
