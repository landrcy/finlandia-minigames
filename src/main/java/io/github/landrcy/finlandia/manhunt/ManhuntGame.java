package io.github.landrcy.finlandia.manhunt;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.advancementhunt.AdvancementSnapshotStore;
import io.github.landrcy.finlandia.bedwars.BedWarsSession;
import io.github.landrcy.finlandia.core.DynamicRandomWorldManager;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Classic native Java <b>Minecraft Manhunt</b> minigame:
 * <ul>
 *   <li><b>Runners vs. Hunters</b> in a brand-new, isolated <b>Random-Seed</b> Overworld + Nether + End trio!</li>
 *   <li><b>Customizable Runner Head Start</b> (0s–300s, default 30s): Hunters wait safely inside a removable
 *       glass sky cage above spawn watching the countdown while Runners sprint out into the fresh world!</li>
 *   <li><b>Full Cross-Dimension Tracking Compass</b>: Uses native MC 26.3 {@code LodestoneTracker} to point
 *       directly at the Runner in Overworld, Nether, AND The End — and automatically locks onto the Runner's
 *       last Nether/End portal entry when they enter another dimension!</li>
 *   <li><b>Classic Win Conditions</b>: Runners win by slaying the Ender Dragon in {@code finlandia:manhunt_end};
 *       Hunters win by eliminating all Runners (Hunters respawn infinitely with their compass; dead Runners become Ghosts!).</li>
 * </ul>
 */
public final class ManhuntGame implements FinlandiaGame {

    public enum State {
        WAITING,
        HEAD_START,
        ACTIVE,
        ENDING
    }

    private static final int[] HEAD_START_PRESETS = {0, 15, 30, 45, 60, 90, 120, 180};
    private static final int ENDING_DURATION_TICKS = 10 * 20;
    private static final int CAGE_HEIGHT_OFFSET = 14;
    private static final int HUNTER_DROP_GRACE_TICKS = 80;

    private final PlayerStateStore sharedStates;
    private final AdvancementSnapshotStore advancementSnapshots = new AdvancementSnapshotStore();

    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, ManhuntRole> preferredRoles = new HashMap<>();

    // Match runtime state
    private final Set<UUID> runners = new LinkedHashSet<>();
    private final Set<UUID> aliveRunners = new LinkedHashSet<>();
    private final Set<UUID> hunters = new LinkedHashSet<>();
    private final Set<UUID> spectatorGhosts = new HashSet<>();
    private final Map<UUID, UUID> hunterLockedTarget = new HashMap<>();
    private final Map<UUID, Map<ResourceKey<Level>, BlockPos>> runnerLastPortalPos = new HashMap<>();
    private final Map<UUID, Integer> dropGraceTicks = new HashMap<>();

    // Customizable settings
    private int headStartSeconds = 30;
    private boolean autoUpdateCompass = true;
    private boolean hunterFriendlyFire = false;
    private OptionalLong customSeedOverride = OptionalLong.empty();

    private State state = State.WAITING;
    private boolean lobbyBuilt = false;
    private long activeSeed = 0L;
    private BlockPos matchSpawnPos = new BlockPos(0, 80, 0);
    private int headStartTicksRemaining = 0;
    private int elapsedMatchTicks = 0;
    private int endingTicksRemaining = 0;
    private boolean restoringSnapshots = false;
    private final List<BlockPos> hunterCageBlocks = new ArrayList<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ MANHUNT • Waiting Lobby ⚔").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS
    );

    public ManhuntGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    // --- Accessors & Settings ---

    public State getState() {
        return state;
    }

    public int getHeadStartSeconds() {
        return headStartSeconds;
    }

    public boolean isAutoUpdateCompass() {
        return autoUpdateCompass;
    }

    public boolean isHunterFriendlyFire() {
        return hunterFriendlyFire;
    }

    public long getActiveSeed() {
        return activeSeed;
    }

    public BlockPos getMatchSpawnPos() {
        return matchSpawnPos;
    }

    public ManhuntRole getPreferredRole(UUID uuid) {
        return preferredRoles.getOrDefault(uuid, ManhuntRole.AUTO);
    }

    public boolean isRunner(UUID uuid) {
        return runners.contains(uuid);
    }

    public boolean isAliveRunner(UUID uuid) {
        return aliveRunners.contains(uuid);
    }

    public boolean isHunter(UUID uuid) {
        return hunters.contains(uuid);
    }

    public boolean isGhost(UUID uuid) {
        return spectatorGhosts.contains(uuid);
    }

    public int getAliveRunnerCount() {
        return aliveRunners.size();
    }

    public int getHunterCount() {
        return hunters.size();
    }

    public boolean shouldAllowVanillaAdvancements(UUID uuid) {
        return restoringSnapshots || ((state == State.HEAD_START || state == State.ACTIVE) && participants.contains(uuid));
    }

    public void setPreferredRole(ServerPlayer player, ManhuntRole role, MinecraftServer server) {
        if (player == null || role == null) return;
        preferredRoles.put(player.getUUID(), role);
        player.sendSystemMessage(Component.literal("⚔ Manhunt Role preference set to: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(role.getDisplayName()).withStyle(
                        role == ManhuntRole.RUNNER ? ChatFormatting.GREEN : (role == ManhuntRole.HUNTER ? ChatFormatting.RED : ChatFormatting.AQUA),
                        ChatFormatting.BOLD)));
        updateBossBar(server);
    }

    public void cyclePreferredRole(ServerPlayer player, MinecraftServer server) {
        setPreferredRole(player, getPreferredRole(player.getUUID()).next(), server);
    }

    public void setHeadStartSeconds(int seconds, ServerPlayer actor, MinecraftServer server) {
        this.headStartSeconds = Math.max(0, Math.min(300, seconds));
        String who = actor != null ? actor.getName().getString() : "Admin";
        broadcast(server, Component.literal("⏱ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(who).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" set Runner Head Start to ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(this.headStartSeconds + "s").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        updateBossBar(server);
    }

    public void cycleHeadStartSeconds(ServerPlayer actor, MinecraftServer server) {
        int next = HEAD_START_PRESETS[0];
        for (int i = 0; i < HEAD_START_PRESETS.length; i++) {
            if (HEAD_START_PRESETS[i] == headStartSeconds) {
                next = HEAD_START_PRESETS[(i + 1) % HEAD_START_PRESETS.length];
                break;
            }
        }
        setHeadStartSeconds(next, actor, server);
    }

    public void toggleAutoUpdateCompass(ServerPlayer actor, MinecraftServer server) {
        this.autoUpdateCompass = !this.autoUpdateCompass;
        String who = actor != null ? actor.getName().getString() : "Admin";
        broadcast(server, Component.literal("🧭 " + who + " set Tracking Compass mode → "
                + (autoUpdateCompass ? "Live Auto-Track" : "Classic Click-to-Ping")).withStyle(ChatFormatting.AQUA));
    }

    public void toggleHunterFriendlyFire(ServerPlayer actor, MinecraftServer server) {
        this.hunterFriendlyFire = !this.hunterFriendlyFire;
        String who = actor != null ? actor.getName().getString() : "Admin";
        broadcast(server, Component.literal("⚔ " + who + " set Hunter Friendly Fire → "
                + (hunterFriendlyFire ? "ON" : "OFF")).withStyle(ChatFormatting.YELLOW));
    }

    public void setCustomSeed(OptionalLong seed, ServerPlayer actor, MinecraftServer server) {
        this.customSeedOverride = seed == null ? OptionalLong.empty() : seed;
        String who = actor != null ? actor.getName().getString() : "Admin";
        broadcast(server, Component.literal("🌍 " + who + " set Manhunt Seed → "
                + (this.customSeedOverride.isPresent() ? this.customSeedOverride.getAsLong() : "Random"))
                .withStyle(ChatFormatting.GREEN));
    }

    // --- FinlandiaGame Identity ---

    @Override
    public String id() {
        return "manhunt";
    }

    @Override
    public String displayName() {
        return "Manhunt";
    }

    @Override
    public String shortDescription() {
        return "Classic Speedrunner vs. Hunters • Random Seed, Tracking Compass & Head Start!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Fresh random-seed Overworld + Nether + End every match!",
                "Customizable Runner Head Start (" + headStartSeconds + "s default, /mh headstart)!",
                "Hunters track Runners across Overworld, Nether & End via Tracking Compass!",
                "Runners win by slaying the Ender Dragon • Hunters win by eliminating Runners!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.COMPASS;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state == State.HEAD_START || state == State.ACTIVE || state == State.ENDING;
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case WAITING -> "Waiting (" + participants.size() + "p • Headstart " + headStartSeconds + "s)";
            case HEAD_START -> "Head Start (" + (headStartTicksRemaining / 20) + "s)";
            case ACTIVE -> "Live (" + aliveRunners.size() + "R vs " + hunters.size() + "H)";
            case ENDING -> "Finished!";
        };
    }

    // --- Join / Leave / Ready ---

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player == null || player.isRemoved() || server == null) {
            return false;
        }
        if (participants.contains(player.getUUID())) {
            if (state == State.WAITING) {
                sendToWaitingLobby(player, server);
            }
            return true;
        }
        if (state != State.WAITING) {
            // Late joiners join cleanly as Hunters (or Ghost if ending)
            sharedStates.captureIfAbsent(player);
            participants.add(player.getUUID());
            bossBar.addPlayer(player);
            if (state == State.ENDING) {
                enterGhostMode(player, server);
                return true;
            }
            hunters.add(player.getUUID());
            restoringSnapshots = true;
            try {
                advancementSnapshots.captureAndReset(player, server);
            } finally {
                restoringSnapshots = false;
            }
            ServerLevel ow = server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
            if (ow != null) {
                if (state == State.HEAD_START) {
                    placeHunterInHeadStartCage(player, ow);
                } else {
                    releaseHunterAtSpawn(player, ow);
                }
                broadcast(server, Component.literal("⚔ " + player.getName().getString() + " joined the hunt as a HUNTER!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                return true;
            }
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        readyPlayers.remove(player.getUUID());
        preferredRoles.putIfAbsent(player.getUUID(), ManhuntRole.AUTO);
        bossBar.addPlayer(player);

        sendToWaitingLobby(player, server);
        updateBossBar(server);

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.1f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("  ⚔ Welcome to MINECRAFT MANHUNT! ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  • Head Start: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(headStartSeconds + "s").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" • World: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("Fresh Random Seed").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.literal("  • Right-click ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("⚙ Manhunt Settings").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" (or /mh runner | /mh hunter | /mh headstart <sec>) then click ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.RED));
        return true;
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
        if (player == null) return;
        UUID uuid = player.getUUID();
        if (!participants.remove(uuid)) {
            return;
        }
        readyPlayers.remove(uuid);
        runners.remove(uuid);
        boolean wasAliveRunner = aliveRunners.remove(uuid);
        hunters.remove(uuid);
        spectatorGhosts.remove(uuid);
        hunterLockedTarget.remove(uuid);
        runnerLastPortalPos.remove(uuid);
        dropGraceTicks.remove(uuid);
        bossBar.removePlayer(player);

        restoringSnapshots = true;
        try {
            advancementSnapshots.restoreAndDiscard(player, server);
        } finally {
            restoringSnapshots = false;
        }

        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }

        if (!silent) {
            broadcast(server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(" left Manhunt.").withStyle(ChatFormatting.DARK_GRAY)));
        }

        if (participants.isEmpty() && state != State.WAITING) {
            resetToWaiting(server, false);
        } else if (wasAliveRunner && (state == State.HEAD_START || state == State.ACTIVE) && aliveRunners.isEmpty() && !hunters.isEmpty()) {
            concludeHuntersWin(server, "All Runners left or were eliminated!");
        } else if (state == State.WAITING && !participants.isEmpty()) {
            evaluateAutoReadyAndStart(server);
        } else {
            updateBossBar(server);
        }
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (state != State.WAITING) {
            player.sendSystemMessage(Component.literal("Manhunt settings can only be changed in the Waiting Lobby!")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        ManhuntConfigMenu.open(player, this);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        return toggleReady(starter, server);
    }

    public boolean toggleReady(ServerPlayer player, MinecraftServer server) {
        if (state != State.WAITING || !participants.contains(player.getUUID())) {
            return false;
        }
        boolean nowReady;
        if (readyPlayers.contains(player.getUUID())) {
            readyPlayers.remove(player.getUUID());
            nowReady = false;
        } else {
            readyPlayers.add(player.getUUID());
            nowReady = true;
        }
        HubItems.replaceHubItem(player, HubItems.ID_START_GAME, 0, HubItems.createReadyStar(nowReady));
        int req = BedWarsSession.requiredReadyCount(participants.size());
        broadcast(server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.AQUA)
                .append(Component.literal(nowReady ? " is READY! " : " un-readied. ")
                        .withStyle(nowReady ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
                .append(Component.literal("(" + readyPlayers.size() + "/" + req + " needed)").withStyle(ChatFormatting.GRAY)));
        SoundHelper.play(player, SoundEvents.NOTE_BLOCK_PLING, 0.8f, nowReady ? 1.5f : 0.8f);

        evaluateAutoReadyAndStart(server);
        return true;
    }

    private void evaluateAutoReadyAndStart(MinecraftServer server) {
        int total = participants.size();
        if (state != State.WAITING || total == 0) {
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
        int req = BedWarsSession.requiredReadyCount(total);
        if (readyPlayers.size() >= req) {
            startMatch(server);
        } else {
            updateBossBar(server);
        }
    }

    // --- Match Start, Role Assignment & Customizable Head Start ---

    public boolean startMatch(MinecraftServer server) {
        if (server == null || participants.isEmpty()) {
            return false;
        }
        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            return false;
        }

        broadcast(server, Component.literal("🌍 Generating a fresh random-seed Manhunt world (Overworld + Nether + End)...")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        DynamicRandomWorldManager.FreshWorldTrio trio = DynamicRandomWorldManager.recreateRandomSeedTrio(
                server,
                FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION,
                FinlandiaWorlds.MANHUNT_NETHER_DIMENSION,
                FinlandiaWorlds.MANHUNT_END_DIMENSION,
                customSeedOverride
        );
        if (trio == null) {
            broadcast(server, Component.literal("✖ Could not create random-seed Manhunt world!").withStyle(ChatFormatting.RED));
            return false;
        }

        this.activeSeed = trio.seed();
        this.matchSpawnPos = trio.spawnPos();
        this.readyPlayers.clear();
        this.runners.clear();
        this.aliveRunners.clear();
        this.hunters.clear();
        this.spectatorGhosts.clear();
        this.hunterLockedTarget.clear();
        this.runnerLastPortalPos.clear();
        this.dropGraceTicks.clear();
        this.hunterCageBlocks.clear();
        this.elapsedMatchTicks = 0;
        this.endingTicksRemaining = 0;

        assignRoles(online);

        // Snapshot & reset advancements cleanly so Manhunt speedrun milestones announce fresh!
        restoringSnapshots = true;
        try {
            for (ServerPlayer sp : online) {
                advancementSnapshots.captureAndReset(sp, server);
            }
        } finally {
            restoringSnapshots = false;
        }

        boolean useHeadStart = headStartSeconds > 0 && !hunters.isEmpty();
        if (useHeadStart) {
            this.state = State.HEAD_START;
            this.headStartTicksRemaining = headStartSeconds * 20;
            buildHunterReleaseCage(trio.overworld());
        } else {
            this.state = State.ACTIVE;
            this.headStartTicksRemaining = 0;
        }

        for (ServerPlayer sp : online) {
            if (runners.contains(sp.getUUID())) {
                spawnRunnerAtStart(sp, trio.overworld());
            } else {
                if (useHeadStart) {
                    placeHunterInHeadStartCage(sp, trio.overworld());
                } else {
                    releaseHunterAtSpawn(sp, trio.overworld());
                }
            }
        }

        StringBuilder runnerNames = new StringBuilder();
        StringBuilder hunterNames = new StringBuilder();
        for (ServerPlayer sp : online) {
            if (runners.contains(sp.getUUID())) {
                if (!runnerNames.isEmpty()) runnerNames.append(", ");
                runnerNames.append(sp.getName().getString());
            } else {
                if (!hunterNames.isEmpty()) hunterNames.append(", ");
                hunterNames.append(sp.getName().getString());
            }
        }

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.RED));
        broadcast(server, Component.literal("  ⚔ MINECRAFT MANHUNT STARTED! ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  Runners (" + runners.size() + "): ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal(runnerNames.isEmpty() ? "None" : runnerNames.toString()).withStyle(ChatFormatting.WHITE)));
        broadcast(server, Component.literal("  Hunters (" + hunters.size() + "): ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal(hunterNames.isEmpty() ? "Solo Practice Mode" : hunterNames.toString()).withStyle(ChatFormatting.WHITE)));
        if (useHeadStart) {
            broadcast(server, Component.literal("  ⏱ Runners have a " + headStartSeconds + "-second head start! RUN!")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        } else {
            broadcast(server, Component.literal("  ⚔ ZERO head start — THE HUNT BEGINS IMMEDIATELY!")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.RED));

        refreshAllHunterCompasses(server, false);
        updateBossBar(server);
        return true;
    }

    /**
     * Pure, deterministic-friendly role assignment honoring explicit preferences while ensuring
     * multiplayer matches always have at least 1 Runner and 1 Hunter (and solo play starts as Runner,
     * unless the solo player explicitly chose Hunter for testing!).
     */
    public void assignRoles(List<ServerPlayer> online) {
        runners.clear();
        aliveRunners.clear();
        hunters.clear();

        if (online.size() == 1) {
            ServerPlayer solo = online.getFirst();
            if (getPreferredRole(solo.getUUID()) == ManhuntRole.HUNTER) {
                hunters.add(solo.getUUID());
            } else {
                runners.add(solo.getUUID());
                aliveRunners.add(solo.getUUID());
            }
            return;
        }

        List<UUID> wantRunner = new ArrayList<>();
        List<UUID> wantHunter = new ArrayList<>();
        List<UUID> autoPool = new ArrayList<>();
        for (ServerPlayer sp : online) {
            switch (getPreferredRole(sp.getUUID())) {
                case RUNNER -> wantRunner.add(sp.getUUID());
                case HUNTER -> wantHunter.add(sp.getUUID());
                case AUTO -> autoPool.add(sp.getUUID());
            }
        }

        runners.addAll(wantRunner);
        hunters.addAll(wantHunter);

        // Ensure at least 1 Runner
        if (runners.isEmpty()) {
            if (!autoPool.isEmpty()) {
                UUID chosen = autoPool.remove(ThreadLocalRandom.current().nextInt(autoPool.size()));
                runners.add(chosen);
            } else if (!hunters.isEmpty()) {
                UUID chosen = hunters.iterator().next();
                hunters.remove(chosen);
                runners.add(chosen);
            }
        }
        // Remaining auto players become Hunters (classic 1 Runner vs N Hunters!)
        hunters.addAll(autoPool);

        // If everybody picked Runner in a 2+ player game, turn 1 into a Hunter so there's a chase!
        if (hunters.isEmpty() && runners.size() > 1) {
            List<UUID> rList = new ArrayList<>(runners);
            UUID chosenHunter = rList.get(ThreadLocalRandom.current().nextInt(rList.size()));
            runners.remove(chosenHunter);
            hunters.add(chosenHunter);
        }

        aliveRunners.addAll(runners);
    }

    private void spawnRunnerAtStart(ServerPlayer runner, ServerLevel ow) {
        sharedStates.prepareClean(runner, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(runner);
        runner.getAbilities().mayfly = false;
        runner.getAbilities().flying = false;
        runner.onUpdateAbilities();
        runner.setHealth(runner.getMaxHealth());
        runner.getFoodData().setFoodLevel(20);
        runner.getFoodData().setSaturation(5.0f);
        runner.fallDistance = 0.0;
        applyDimensionRespawn(runner, ow);
        runner.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.1, matchSpawnPos.getZ() + 0.5,
                Set.of(), 0.0f, 0.0f, true);
        SoundHelper.sendTitle(
                runner,
                Component.literal("🏃 YOU ARE A RUNNER!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal(headStartSeconds > 0 && !hunters.isEmpty()
                        ? headStartSeconds + "s Head Start — Slay the Ender Dragon!"
                        : "Slay the Ender Dragon before Hunters kill you!").withStyle(ChatFormatting.YELLOW),
                5, 65, 10
        );
        SoundHelper.play(runner, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.2f);
    }

    private void placeHunterInHeadStartCage(ServerPlayer hunter, ServerLevel ow) {
        sharedStates.prepareClean(hunter, GameType.ADVENTURE);
        PlayerStateStore.resetPlayerAttributes(hunter);
        hunter.getAbilities().mayfly = false;
        hunter.getAbilities().flying = false;
        hunter.onUpdateAbilities();
        hunter.setHealth(hunter.getMaxHealth());
        hunter.getFoodData().setFoodLevel(20);
        hunter.getFoodData().setSaturation(5.0f);
        hunter.fallDistance = 0.0;
        applyDimensionRespawn(hunter, ow);
        ManhuntCompass.ensureHunterHasCompass(hunter);
        hunter.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + CAGE_HEIGHT_OFFSET + 1.0, matchSpawnPos.getZ() + 0.5,
                Set.of(), 0.0f, 25.0f, true);
        SoundHelper.sendTitle(
                hunter,
                Component.literal("⚔ YOU ARE A HUNTER!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Released in " + headStartSeconds + "s — Track & Eliminate Runners!").withStyle(ChatFormatting.YELLOW),
                5, 65, 10
        );
        SoundHelper.play(hunter, SoundEvents.NOTE_BLOCK_BASS, 1.0f, 0.8f);
    }

    private void releaseHunterAtSpawn(ServerPlayer hunter, ServerLevel ow) {
        sharedStates.prepareClean(hunter, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(hunter);
        hunter.getAbilities().mayfly = false;
        hunter.getAbilities().flying = false;
        hunter.onUpdateAbilities();
        hunter.setHealth(hunter.getMaxHealth());
        hunter.getFoodData().setFoodLevel(20);
        hunter.getFoodData().setSaturation(5.0f);
        hunter.fallDistance = 0.0;
        applyDimensionRespawn(hunter, ow);
        ManhuntCompass.ensureHunterHasCompass(hunter);
        dropGraceTicks.put(hunter.getUUID(), HUNTER_DROP_GRACE_TICKS);
        hunter.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.1, matchSpawnPos.getZ() + 0.5,
                Set.of(), 0.0f, 0.0f, true);
        SoundHelper.sendTitle(
                hunter,
                Component.literal("⚔ HUNT BEGINS! ⚔").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Follow your Tracking Compass to hunt the Runner!").withStyle(ChatFormatting.GOLD),
                5, 50, 10
        );
        SoundHelper.play(hunter, SoundEvents.WITHER_SPAWN, 0.7f, 1.15f);
    }

    private void releaseAllHuntersFromHeadStart(MinecraftServer server) {
        ServerLevel ow = server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
        clearHunterReleaseCage(ow);
        this.state = State.ACTIVE;
        this.headStartTicksRemaining = 0;

        if (ow != null) {
            for (UUID hunterId : hunters) {
                ServerPlayer h = server.getPlayerList().getPlayer(hunterId);
                if (h != null && !h.isRemoved()) {
                    h.setGameMode(GameType.SURVIVAL);
                    h.fallDistance = 0.0;
                    dropGraceTicks.put(hunterId, HUNTER_DROP_GRACE_TICKS);
                    ManhuntCompass.ensureHunterHasCompass(h);
                    SoundHelper.sendTitle(
                            h,
                            Component.literal("⚔ RELEASED! HUNT! ⚔").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                            Component.literal("Track the Runner with your Compass!").withStyle(ChatFormatting.YELLOW),
                            0, 45, 10
                    );
                    SoundHelper.play(h, SoundEvents.WITHER_SPAWN, 0.7f, 1.2f);
                }
            }
        }
        for (UUID runnerId : aliveRunners) {
            ServerPlayer r = server.getPlayerList().getPlayer(runnerId);
            if (r != null && !r.isRemoved()) {
                SoundHelper.sendTitle(
                        r,
                        Component.literal("⚠ HUNTERS RELEASED! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("They are tracking you now!").withStyle(ChatFormatting.YELLOW),
                        0, 45, 10
                );
                SoundHelper.play(r, SoundEvents.WITHER_SPAWN, 0.6f, 1.1f);
            }
        }
        broadcast(server, Component.literal("⚔ THE HEAD START IS OVER — HUNTERS HAVE BEEN RELEASED! ⚔")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        refreshAllHunterCompasses(server, false);
        updateBossBar(server);
    }

    private void buildHunterReleaseCage(ServerLevel ow) {
        hunterCageBlocks.clear();
        BlockPos base = matchSpawnPos.above(CAGE_HEIGHT_OFFSET);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    boolean shell = dy == 0 || dy == 3 || Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    BlockPos bp = base.offset(dx, dy, dz);
                    hunterCageBlocks.add(bp);
                    if (shell) {
                        ow.setBlock(bp, (dy == 0 ? Blocks.STAINED_GLASS.red() : Blocks.GLASS).defaultBlockState(), Block.UPDATE_CLIENTS);
                    } else {
                        ow.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private void clearHunterReleaseCage(ServerLevel ow) {
        if (ow != null) {
            for (BlockPos bp : hunterCageBlocks) {
                ow.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        hunterCageBlocks.clear();
    }

    private void applyDimensionRespawn(ServerPlayer player, ServerLevel ow) {
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(ow.dimension(), matchSpawnPos, 0.0f, 0.0f),
                true
        );
        player.setRespawnPosition(respawnConfig, false);
    }

    // --- Cross-Dimension Tracking Compass & Portal Tracking ---

    /**
     * Called by {@link io.github.landrcy.finlandia.mixin.NetherPortalBlockMixin} and
     * {@link io.github.landrcy.finlandia.mixin.EndPortalBlockMixin} whenever a Manhunt Runner
     * enters a portal, so Hunters' Tracking Compasses point right to the portal they took!
     */
    public void recordPortalTransition(ServerPlayer player, ResourceKey<Level> fromDim, BlockPos portalPos) {
        if (player == null || fromDim == null || portalPos == null) return;
        if (!aliveRunners.contains(player.getUUID())) {
            return;
        }
        runnerLastPortalPos.computeIfAbsent(player.getUUID(), k -> new HashMap<>()).put(fromDim, portalPos.immutable());
    }

    public BlockPos getRecordedPortalPos(UUID runnerId, ResourceKey<Level> dimension) {
        Map<ResourceKey<Level>, BlockPos> map = runnerLastPortalPos.get(runnerId);
        return map != null ? map.get(dimension) : null;
    }

    private ServerPlayer resolveTargetRunnerForHunter(ServerPlayer hunter, MinecraftServer server) {
        if (server == null || aliveRunners.isEmpty()) {
            return null;
        }
        UUID locked = hunterLockedTarget.get(hunter.getUUID());
        if (locked != null && aliveRunners.contains(locked)) {
            ServerPlayer lockedPlayer = server.getPlayerList().getPlayer(locked);
            if (lockedPlayer != null && !lockedPlayer.isRemoved()) {
                return lockedPlayer;
            }
        }
        // Default: nearest alive Runner in the same dimension, else first online alive Runner
        ServerPlayer nearestSameDim = null;
        double bestDistSq = Double.MAX_VALUE;
        ServerPlayer anyAlive = null;
        for (UUID rid : aliveRunners) {
            ServerPlayer r = server.getPlayerList().getPlayer(rid);
            if (r == null || r.isRemoved()) continue;
            if (anyAlive == null) anyAlive = r;
            if (r.level().dimension().equals(hunter.level().dimension())) {
                double dSq = r.distanceToSqr(hunter);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearestSameDim = r;
                }
            }
        }
        return nearestSameDim != null ? nearestSameDim : anyAlive;
    }

    public boolean updateHunterCompass(ServerPlayer hunter, MinecraftServer server, boolean showFeedback) {
        if (hunter == null || server == null || !hunters.contains(hunter.getUUID())) {
            return false;
        }
        ManhuntCompass.ensureHunterHasCompass(hunter);
        ServerPlayer target = resolveTargetRunnerForHunter(hunter, server);
        if (target == null) {
            if (showFeedback) {
                SoundHelper.sendActionBar(hunter, Component.literal("🧭 No alive Runners to track!").withStyle(ChatFormatting.GRAY));
            }
            return false;
        }

        ResourceKey<Level> hunterDim = hunter.level().dimension();
        ResourceKey<Level> runnerDim = target.level().dimension();

        if (hunterDim.equals(runnerDim)) {
            BlockPos pos = target.blockPosition();
            ManhuntCompass.pointCompassTo(hunter, hunterDim, pos);
            if (showFeedback) {
                int dist = (int) Math.round(Math.hypot(target.getX() - hunter.getX(), target.getZ() - hunter.getZ()));
                SoundHelper.sendActionBar(hunter, Component.literal("🧭 Tracking ")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal(target.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal(" (" + dist + "m away • " + prettyDimName(runnerDim) + ")")
                                .withStyle(ChatFormatting.AQUA)));
                SoundHelper.play(hunter, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.55f, 1.4f);
            }
            return true;
        }

        // Cross-dimension tracking: point to the exact portal the Runner last entered from the Hunter's dimension!
        BlockPos portalPos = getRecordedPortalPos(target.getUUID(), hunterDim);
        if (portalPos != null) {
            ManhuntCompass.pointCompassTo(hunter, hunterDim, portalPos);
            if (showFeedback) {
                int dist = (int) Math.round(Math.hypot(portalPos.getX() - hunter.getX(), portalPos.getZ() - hunter.getZ()));
                SoundHelper.sendActionBar(hunter, Component.literal("🧭 " + target.getName().getString()
                        + " is in " + prettyDimName(runnerDim) + " — tracking their portal (" + dist + "m)!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                SoundHelper.play(hunter, SoundEvents.PORTAL_AMBIENT, 0.5f, 1.4f);
            }
            return true;
        }

        if (showFeedback) {
            SoundHelper.sendActionBar(hunter, Component.literal("🧭 " + target.getName().getString()
                    + " is in " + prettyDimName(runnerDim) + " (no portal recorded in " + prettyDimName(hunterDim) + ")!")
                    .withStyle(ChatFormatting.YELLOW));
        }
        return false;
    }

    private void cycleLockedRunnerTarget(ServerPlayer hunter, MinecraftServer server) {
        if (aliveRunners.size() <= 1) {
            updateHunterCompass(hunter, server, true);
            return;
        }
        List<UUID> list = new ArrayList<>(aliveRunners);
        UUID current = hunterLockedTarget.get(hunter.getUUID());
        int idx = current == null ? -1 : list.indexOf(current);
        UUID next = list.get((idx + 1) % list.size());
        hunterLockedTarget.put(hunter.getUUID(), next);
        updateHunterCompass(hunter, server, true);
    }

    private void refreshAllHunterCompasses(MinecraftServer server, boolean showFeedback) {
        for (UUID hid : hunters) {
            ServerPlayer h = server.getPlayerList().getPlayer(hid);
            if (h != null && !h.isRemoved()) {
                updateHunterCompass(h, server, showFeedback);
            }
        }
    }

    private static String prettyDimName(ResourceKey<Level> dim) {
        if (FinlandiaWorlds.isCustomOverworld(dim) || Level.OVERWORLD.equals(dim)) return "Overworld";
        if (FinlandiaWorlds.isCustomNether(dim) || Level.NETHER.equals(dim)) return "The Nether";
        if (FinlandiaWorlds.isCustomEnd(dim) || Level.END.equals(dim)) return "The End";
        return dim.identifier().getPath();
    }

    // --- Victory Conditions ---

    @Override
    public void onLivingDeath(LivingEntity entity, DamageSource source, MinecraftServer server) {
        if ((state != State.ACTIVE && state != State.HEAD_START) || entity == null || server == null) {
            return;
        }
        if (entity instanceof EnderDragon
                && entity.level().dimension().equals(FinlandiaWorlds.MANHUNT_END_DIMENSION)) {
            concludeRunnersWin(server);
        }
    }

    private void concludeRunnersWin(MinecraftServer server) {
        if (state == State.ENDING || state == State.WAITING) return;
        this.state = State.ENDING;
        this.endingTicksRemaining = ENDING_DURATION_TICKS;
        clearHunterReleaseCage(server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GREEN));
        broadcast(server, Component.literal("  🐉 THE ENDER DRAGON HAS BEEN SLAIN! 🐉").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  🏆 RUNNERS WIN MANHUNT! 🏆").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  Speedrun Time: " + formatDuration(elapsedMatchTicks / 20)
                + " • World Seed: " + activeSeed).withStyle(ChatFormatting.AQUA));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GREEN));

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            boolean won = runners.contains(sp.getUUID());
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(won ? "🏆 RUNNERS WIN! 🏆" : "🐉 DRAGON SLAIN!").withStyle(won ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("Time: " + formatDuration(elapsedMatchTicks / 20) + " • Seed: " + activeSeed).withStyle(ChatFormatting.YELLOW),
                    5, 90, 15
            );
            SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
        updateBossBar(server);
    }

    private void concludeHuntersWin(MinecraftServer server, String reason) {
        if (state == State.ENDING || state == State.WAITING) return;
        this.state = State.ENDING;
        this.endingTicksRemaining = ENDING_DURATION_TICKS;
        clearHunterReleaseCage(server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.RED));
        broadcast(server, Component.literal("  ⚔ HUNTERS WIN MANHUNT! ⚔").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  " + reason).withStyle(ChatFormatting.YELLOW));
        broadcast(server, Component.literal("  Match Time: " + formatDuration(elapsedMatchTicks / 20)
                + " • World Seed: " + activeSeed).withStyle(ChatFormatting.AQUA));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.RED));

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            boolean won = hunters.contains(sp.getUUID());
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(won ? "⚔ HUNTERS WIN! ⚔" : "☠ RUN ENDED! ☠").withStyle(won ? ChatFormatting.GOLD : ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal(reason).withStyle(ChatFormatting.YELLOW),
                    5, 90, 15
            );
            SoundHelper.play(sp, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.0f);
        }
        updateBossBar(server);
    }

    // --- Admin Helpers (Secret P Panel) ---

    public boolean adminForceStart(MinecraftServer server) {
        if (state != State.WAITING || participants.isEmpty()) return false;
        return startMatch(server);
    }

    public boolean adminSkipHeadStart(MinecraftServer server) {
        if (state != State.HEAD_START) return false;
        releaseAllHuntersFromHeadStart(server);
        return true;
    }

    public void adminResetMatch(MinecraftServer server) {
        resetToWaiting(server, true);
    }

    public boolean adminWarpToEnd(ServerPlayer player, MinecraftServer server) {
        ServerLevel end = server.getLevel(FinlandiaWorlds.MANHUNT_END_DIMENSION);
        if (end == null || player == null) return false;
        BlockPos platform = ServerLevel.END_SPAWN_POINT;
        net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(end, platform.below(), true);
        player.teleportTo(end, platform.getX() + 0.5, platform.getY(), platform.getZ() + 0.5, Set.of(), 90.0f, 0.0f, true);
        return true;
    }

    // --- Tick & Event Callbacks ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) {
            return;
        }
        if (state == State.WAITING) {
            ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                if (sp.level() == voidLevel && sp.getY() < FinlandiaWorlds.MANHUNT_LOBBY_CENTER.getY() - 12) {
                    teleportToLobbyPad(sp, voidLevel);
                }
            }
            return;
        }

        if (state == State.HEAD_START || state == State.ACTIVE) {
            elapsedMatchTicks++;
            dropGraceTicks.entrySet().removeIf(e -> {
                e.setValue(e.getValue() - 1);
                return e.getValue() <= 0;
            });

            if (state == State.HEAD_START) {
                headStartTicksRemaining--;
                if (headStartTicksRemaining <= 0) {
                    releaseAllHuntersFromHeadStart(server);
                } else if (headStartTicksRemaining % 20 == 0) {
                    int sec = headStartTicksRemaining / 20;
                    if (sec <= 5 || sec == 10 || sec == 15 || sec == 30 || sec == 60) {
                        broadcast(server, Component.literal("⏱ Hunters released in " + sec + "s!")
                                .withStyle(sec <= 5 ? ChatFormatting.RED : ChatFormatting.YELLOW, ChatFormatting.BOLD));
                        for (ServerPlayer sp : getOnlineParticipants(server)) {
                            SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_PLING, 0.8f, sec <= 5 ? 1.6f : 1.0f);
                        }
                    }
                    updateBossBar(server);
                }
            } else {
                if (elapsedMatchTicks % 20 == 0) {
                    if (autoUpdateCompass) {
                        refreshAllHunterCompasses(server, false);
                    }
                    updateBossBar(server);
                }
            }

            // Maintain ghost state for eliminated Runners
            for (UUID gid : spectatorGhosts) {
                ServerPlayer ghost = server.getPlayerList().getPlayer(gid);
                if (ghost != null && !ghost.isRemoved()) {
                    if (!ghost.getAbilities().mayfly) {
                        ghost.getAbilities().mayfly = true;
                        ghost.onUpdateAbilities();
                    }
                    if (!ghost.hasEffect(MobEffects.INVISIBILITY)) {
                        ghost.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, true, false, false));
                    }
                    ghost.fallDistance = 0.0;
                }
            }
        } else if (state == State.ENDING) {
            endingTicksRemaining--;
            if (endingTicksRemaining <= 0) {
                resetToWaiting(server, true);
            }
        }
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (ManhuntCompass.isTrackingCompass(held) && hunters.contains(player.getUUID())) {
            MinecraftServer server = player.level().getServer();
            if (player.isShiftKeyDown()) {
                cycleLockedRunnerTarget(player, server);
            } else {
                updateHunterCompass(player, server, true);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state == State.WAITING || state == State.ENDING || spectatorGhosts.contains(victim.getUUID())) {
            return false;
        }
        if (state == State.HEAD_START && hunters.contains(victim.getUUID())) {
            return false;
        }
        if (dropGraceTicks.containsKey(victim.getUUID())
                && source.is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
            return false;
        }
        if (!hunterFriendlyFire
                && hunters.contains(victim.getUUID())
                && source.getEntity() instanceof ServerPlayer attacker
                && hunters.contains(attacker.getUUID())) {
            return false;
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        MinecraftServer server = victim.level().getServer();
        if ((state != State.HEAD_START && state != State.ACTIVE) || server == null) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }

        if (aliveRunners.contains(victim.getUUID())) {
            // RUNNER ELIMINATED! Drop their loot naturally, switch them into Ghost mode!
            dropInventoryOnDeath(victim, false);
            aliveRunners.remove(victim.getUUID());
            String killerName = source.getEntity() instanceof ServerPlayer kp ? kp.getName().getString() : null;
            broadcast(server, Component.literal("☠ RUNNER ELIMINATED! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal(victim.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(killerName != null ? " was slain by " + killerName + "!" : " died!")
                            .withStyle(ChatFormatting.GRAY)));
            if (victim.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1.0, victim.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
            }
            enterGhostMode(victim, server);

            if (aliveRunners.isEmpty()) {
                concludeHuntersWin(server, "All Runners were eliminated!");
            } else {
                broadcast(server, Component.literal("  " + aliveRunners.size() + " Runner(s) still alive!").withStyle(ChatFormatting.YELLOW));
                updateBossBar(server);
            }
            return false;
        }

        if (hunters.contains(victim.getUUID())) {
            // HUNTER DEATH: drop non-compass items, respawn cleanly with fresh Tracking Compass!
            dropInventoryOnDeath(victim, true);
            victim.setHealth(victim.getMaxHealth());
            victim.getFoodData().setFoodLevel(20);
            victim.getFoodData().setSaturation(5.0f);
            victim.removeAllEffects();
            victim.clearFire();
            victim.fallDistance = 0.0;

            ServerLevel ow = server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION);
            if (ow != null) {
                BlockPos respawnPos = resolveHunterRespawnPos(victim, ow);
                victim.teleportTo(ow, respawnPos.getX() + 0.5, respawnPos.getY() + 0.1, respawnPos.getZ() + 0.5,
                        Set.of(), 0.0f, 0.0f, true);
            }
            ManhuntCompass.ensureHunterHasCompass(victim);
            updateHunterCompass(victim, server, false);
            victim.sendSystemMessage(Component.literal("☠ You died and respawned with a fresh Tracking Compass!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        victim.setHealth(victim.getMaxHealth());
        return false;
    }

    private BlockPos resolveHunterRespawnPos(ServerPlayer hunter, ServerLevel ow) {
        var cfg = hunter.getRespawnConfig();
        if (cfg != null && ow.dimension().equals(cfg.respawnData().dimension())) {
            BlockPos bp = cfg.respawnData().pos();
            if (bp != null) return bp;
        }
        return matchSpawnPos;
    }

    private static void dropInventoryOnDeath(ServerPlayer player, boolean skipTrackingCompass) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
                if (!(skipTrackingCompass && ManhuntCompass.isTrackingCompass(st))) {
                    sl.addFreshEntity(new ItemEntity(sl, player.getX(), player.getY() + 0.3, player.getZ(), st.copy()));
                }
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
            ItemStack st = player.getItemBySlot(slot);
            if (!st.isEmpty()) {
                if (!(skipTrackingCompass && ManhuntCompass.isTrackingCompass(st))) {
                    sl.addFreshEntity(new ItemEntity(sl, player.getX(), player.getY() + 0.3, player.getZ(), st.copy()));
                }
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    private void enterGhostMode(ServerPlayer player, MinecraftServer server) {
        spectatorGhosts.add(player.getUUID());
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, true, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 255, true, false, false));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
        SoundHelper.sendTitle(
                player,
                Component.literal("☠ ELIMINATED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Spectating Manhunt in Ghost Mode").withStyle(ChatFormatting.GRAY),
                5, 50, 10
        );
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state == State.WAITING || state == State.ENDING || spectatorGhosts.contains(player.getUUID())) {
            return false;
        }
        if (state == State.HEAD_START && hunters.contains(player.getUUID())) {
            return false;
        }
        return true;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (state == State.WAITING || state == State.ENDING || spectatorGhosts.contains(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        if (ManhuntCompass.isTrackingCompass(player.getItemInHand(hand))) {
            return onUseItem(player, hand);
        }
        if (state == State.HEAD_START && hunters.contains(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (state == State.WAITING || state == State.ENDING || spectatorGhosts.contains(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        if (state == State.HEAD_START && hunters.contains(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void forceStop(MinecraftServer server) {
        if (server != null) {
            clearHunterReleaseCage(server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                bossBar.removePlayer(sp);
                restoringSnapshots = true;
                try {
                    advancementSnapshots.restoreAndDiscard(sp, server);
                } finally {
                    restoringSnapshots = false;
                }
                sharedStates.restore(sp, server);
            }
        }
        participants.clear();
        readyPlayers.clear();
        runners.clear();
        aliveRunners.clear();
        hunters.clear();
        spectatorGhosts.clear();
        hunterLockedTarget.clear();
        runnerLastPortalPos.clear();
        dropGraceTicks.clear();
        advancementSnapshots.clearAll();
        state = State.WAITING;
        bossBar.removeAllPlayers();
    }

    private void resetToWaiting(MinecraftServer server, boolean returnPlayersToLobby) {
        if (server != null) {
            clearHunterReleaseCage(server.getLevel(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));
        }
        state = State.WAITING;
        readyPlayers.clear();
        runners.clear();
        aliveRunners.clear();
        hunters.clear();
        spectatorGhosts.clear();
        hunterLockedTarget.clear();
        runnerLastPortalPos.clear();
        dropGraceTicks.clear();
        headStartTicksRemaining = 0;
        elapsedMatchTicks = 0;
        endingTicksRemaining = 0;

        if (server != null) {
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                restoringSnapshots = true;
                try {
                    advancementSnapshots.restoreAndDiscard(sp, server);
                } finally {
                    restoringSnapshots = false;
                }
                if (returnPlayersToLobby) {
                    sendToWaitingLobby(sp, server);
                }
            }
        }
        updateBossBar(server);
    }

    // --- Waiting Lobby Construction & HUD ---

    private void sendToWaitingLobby(ServerPlayer player, MinecraftServer server) {
        ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
        ensureLobbyBuilt(voidLevel);
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        giveLobbyHotbar(player);
        teleportToLobbyPad(player, voidLevel);
    }

    private void giveLobbyHotbar(ServerPlayer player) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, HubItems.createReadyStar(readyPlayers.contains(player.getUUID())));
        player.getInventory().setItem(2, HubItems.createConfigItem(
                Items.COMPASS,
                "⚙ Manhunt Settings",
                "Pick Role (Runner/Hunter), Head Start Time & Compass Mode!"
        ));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private void teleportToLobbyPad(ServerPlayer player, ServerLevel voidLevel) {
        BlockPos c = FinlandiaWorlds.MANHUNT_LOBBY_CENTER;
        voidLevel.getChunk(c.getX() >> 4, c.getZ() >> 4, ChunkStatus.FULL, true);
        player.teleportTo(voidLevel, c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
    }

    private void ensureLobbyBuilt(ServerLevel voidLevel) {
        if (lobbyBuilt || voidLevel == null) return;
        BlockPos c = FinlandiaWorlds.MANHUNT_LOBBY_CENTER;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 8.2) continue;
                Block b = d >= 7.2 ? Blocks.CRYING_OBSIDIAN
                        : (d <= 2.4 ? Blocks.END_STONE_BRICKS : (((dx + dz) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES));
                voidLevel.setBlock(c.offset(dx, 0, dz), b.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = 1; y <= 6; y++) {
                    voidLevel.setBlock(c.offset(dx, y, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (d >= 7.2) {
                    voidLevel.setBlock(c.offset(dx, 1, dz), Blocks.STAINED_GLASS_PANE.red().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Decorative Ender Eye & Obsidian Shrine
        voidLevel.setBlock(c.offset(0, 1, -5), Blocks.LODESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(-2, 1, -5), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(2, 1, -5), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(-2, 2, -5), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(2, 2, -5), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        lobbyBuilt = true;
    }

    private void updateBossBar(MinecraftServer server) {
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            bossBar.setColor(BossEvent.BossBarColor.RED);
            bossBar.setProgress(Math.min(1.0f, readyPlayers.size() / (float) Math.max(1, req)));
            bossBar.setName(Component.literal("⚔ MANHUNT • Ready: " + readyPlayers.size() + "/" + req
                    + " • Head Start: " + headStartSeconds + "s")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        } else if (state == State.HEAD_START) {
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            float prog = headStartSeconds > 0 ? Math.min(1.0f, headStartTicksRemaining / (float) (headStartSeconds * 20)) : 0f;
            bossBar.setProgress(prog);
            bossBar.setName(Component.literal("⏱ HEAD START • Hunters released in " + (headStartTicksRemaining / 20) + "s!")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        } else if (state == State.ACTIVE) {
            bossBar.setColor(BossEvent.BossBarColor.PURPLE);
            bossBar.setProgress(1.0f);
            bossBar.setName(Component.literal("⚔ MANHUNT • " + aliveRunners.size() + " Runner(s) vs "
                    + hunters.size() + " Hunter(s) • " + formatDuration(elapsedMatchTicks / 20))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            bossBar.setColor(BossEvent.BossBarColor.GREEN);
            bossBar.setProgress(1.0f);
            bossBar.setName(Component.literal("🏆 MANHUNT COMPLETE! 🏆").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            lines.add("§aReady: §f" + readyPlayers.size() + "/" + req);
            lines.add("§eRole: §f" + getPreferredRole(viewer.getUUID()).getDisplayName());
            lines.add("§6Head Start: §f" + headStartSeconds + "s");
            lines.add("§bCompass: §f" + (autoUpdateCompass ? "Auto-Track" : "Click-Ping"));
            lines.add("§7Fresh Random Seed on Start!");
        } else {
            String roleStr = runners.contains(viewer.getUUID())
                    ? (aliveRunners.contains(viewer.getUUID()) ? "§aRUNNER (Alive)" : "§7GHOST")
                    : "§cHUNTER";
            lines.add("§7Role: " + roleStr);
            if (state == State.HEAD_START) {
                lines.add("§e⏱ Head Start: §f" + (headStartTicksRemaining / 20) + "s");
            } else {
                lines.add("§bTime: §f" + formatDuration(elapsedMatchTicks / 20));
            }
            lines.add("§aRunners: §f" + aliveRunners.size() + "/" + runners.size()
                    + " §7• §cHunters: §f" + hunters.size());
            lines.add("§dDim: §f" + prettyDimName(viewer.level().dimension()));
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "Manhunt",
                state == State.WAITING ? "LOBBY" : (state == State.HEAD_START ? "HEAD START" : (state == State.ACTIVE ? "HUNTING" : "ENDED")),
                lines
        );
    }

    private List<ServerPlayer> getOnlineParticipants(MinecraftServer server) {
        List<ServerPlayer> list = new ArrayList<>();
        if (server == null) return list;
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null && !sp.isRemoved()) {
                list.add(sp);
            }
        }
        return list;
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sp.sendSystemMessage(msg);
        }
    }

    private static String formatDuration(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        return String.format("%d:%02d", m, s);
    }
}
