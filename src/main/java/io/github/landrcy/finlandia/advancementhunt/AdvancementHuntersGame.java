package io.github.landrcy.finlandia.advancementhunt;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsSession;
import io.github.landrcy.finlandia.core.DynamicRandomWorldManager;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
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
 * Native Java <b>Advancement Hunters</b> minigame:
 * <ul>
 *   <li>Spawns all players into a pristine, isolated <b>Random-Seed</b> Minecraft Overworld (+ Nether + End)</li>
 *   <li>Rolls a random Minecraft advancement from a customizable pool (Dimensions, Difficulty, Category)</li>
 *   <li>First player to complete the active target scores {@code +1} point and triggers the next random target!</li>
 *   <li>First player to reach {@code pointsToWin} (configurable: 1 / 3 / 5 / 7 / 10) wins the match!</li>
 *   <li>Snapshots &amp; restores original Survival advancements cleanly so Survival progress is never touched.</li>
 * </ul>
 */
public final class AdvancementHuntersGame implements FinlandiaGame {

    public enum State {
        WAITING,
        ACTIVE,
        ENDING
    }

    private static final int[] POINT_PRESETS = {1, 3, 5, 7, 10};
    private static final int ENDING_DURATION_TICKS = 8 * 20;
    private static final int SPAWN_GRACE_TICKS = 5 * 20;

    private final PlayerStateStore sharedStates;
    private final AdvancementSnapshotStore advancementSnapshots = new AdvancementSnapshotStore();

    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    private final Set<UUID> skipVotes = new HashSet<>();
    private final Set<Identifier> scoredAdvancementIds = new HashSet<>();

    // Match configuration (customizable in Waiting Lobby GUI or via /ah commands!)
    private int pointsToWin = 5;
    private AdvancementDimensionFilter dimensionFilter = AdvancementDimensionFilter.OVERWORLD_ONLY;
    private AdvancementDifficultyFilter difficultyFilter = AdvancementDifficultyFilter.NORMAL;
    private AdvancementCategoryFilter categoryFilter = AdvancementCategoryFilter.ALL_TABS;
    private boolean pvpEnabled = false;
    private boolean keepInventory = true;
    private OptionalLong customSeedOverride = OptionalLong.empty();

    // Live match runtime state
    private State state = State.WAITING;
    private boolean lobbyBuilt = false;
    private long activeSeed = 0L;
    private BlockPos matchSpawnPos = new BlockPos(0, 80, 0);
    private AdvancementHolder currentTarget = null;
    private int roundNumber = 0;
    private int elapsedMatchTicks = 0;
    private int endingTicksRemaining = 0;
    private boolean restoringSnapshots = false;

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("★ ADVANCEMENT HUNTERS • Waiting Lobby ★").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.PROGRESS
    );

    public AdvancementHuntersGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    // --- Accessors & Config API ---

    public State getState() {
        return state;
    }

    public int getPointsToWin() {
        return pointsToWin;
    }

    public AdvancementDimensionFilter getDimensionFilter() {
        return dimensionFilter;
    }

    public AdvancementDifficultyFilter getDifficultyFilter() {
        return difficultyFilter;
    }

    public AdvancementCategoryFilter getCategoryFilter() {
        return categoryFilter;
    }

    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public boolean isKeepInventory() {
        return keepInventory;
    }

    public long getActiveSeed() {
        return activeSeed;
    }

    public BlockPos getMatchSpawnPos() {
        return matchSpawnPos;
    }

    public AdvancementHolder getCurrentTarget() {
        return currentTarget;
    }

    public int getScore(UUID uuid) {
        return scores.getOrDefault(uuid, 0);
    }

    public boolean shouldAllowVanillaAdvancements(UUID uuid) {
        return restoringSnapshots || (state == State.ACTIVE && participants.contains(uuid));
    }

    public void setPointsToWin(int pts, ServerPlayer actor, MinecraftServer server) {
        this.pointsToWin = Math.max(1, Math.min(50, pts));
        broadcastSetting(server, actor, "Points to Win → " + this.pointsToWin);
    }

    public void cyclePointsToWin(ServerPlayer actor, MinecraftServer server) {
        int next = POINT_PRESETS[0];
        for (int i = 0; i < POINT_PRESETS.length; i++) {
            if (POINT_PRESETS[i] == pointsToWin) {
                next = POINT_PRESETS[(i + 1) % POINT_PRESETS.length];
                break;
            }
        }
        setPointsToWin(next, actor, server);
    }

    public void setDimensionFilter(AdvancementDimensionFilter filter, ServerPlayer actor, MinecraftServer server) {
        if (filter == null) return;
        this.dimensionFilter = filter;
        broadcastSetting(server, actor, "Dimensions → " + filter.getDisplayName());
    }

    public void cycleDimensionFilter(ServerPlayer actor, MinecraftServer server) {
        setDimensionFilter(dimensionFilter.next(), actor, server);
    }

    public void setDifficultyFilter(AdvancementDifficultyFilter filter, ServerPlayer actor, MinecraftServer server) {
        if (filter == null) return;
        this.difficultyFilter = filter;
        broadcastSetting(server, actor, "Difficulty → " + filter.getDisplayName());
    }

    public void cycleDifficultyFilter(ServerPlayer actor, MinecraftServer server) {
        setDifficultyFilter(difficultyFilter.next(), actor, server);
    }

    public void setCategoryFilter(AdvancementCategoryFilter filter, ServerPlayer actor, MinecraftServer server) {
        if (filter == null) return;
        this.categoryFilter = filter;
        broadcastSetting(server, actor, "Category → " + filter.getDisplayName());
    }

    public void cycleCategoryFilter(ServerPlayer actor, MinecraftServer server) {
        setCategoryFilter(categoryFilter.next(), actor, server);
    }

    public void togglePvp(ServerPlayer actor, MinecraftServer server) {
        this.pvpEnabled = !this.pvpEnabled;
        broadcastSetting(server, actor, "PvP → " + (pvpEnabled ? "ON" : "OFF"));
    }

    public void toggleKeepInventory(ServerPlayer actor, MinecraftServer server) {
        this.keepInventory = !this.keepInventory;
        broadcastSetting(server, actor, "Keep Inventory → " + (keepInventory ? "ON" : "OFF"));
    }

    public void setCustomSeed(OptionalLong seed, ServerPlayer actor, MinecraftServer server) {
        this.customSeedOverride = seed == null ? OptionalLong.empty() : seed;
        broadcastSetting(server, actor, this.customSeedOverride.isPresent()
                ? "Seed → " + this.customSeedOverride.getAsLong()
                : "Seed → Random");
    }

    private void broadcastSetting(MinecraftServer server, ServerPlayer actor, String text) {
        String who = actor != null ? actor.getName().getString() : "Admin";
        broadcast(server, Component.literal("⚙ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(who).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" set ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(text).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
        updateBossBar(server);
    }

    // --- FinlandiaGame Identity ---

    @Override
    public String id() {
        return "advancementhunters";
    }

    @Override
    public String displayName() {
        return "Advancement Hunters";
    }

    @Override
    public String shortDescription() {
        return "Random-Seed World • Race to earn random Minecraft advancements first!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Fresh random-seed world every match (Overworld + Nether + End)!",
                "Random advancement target rolled — first player to get it scores +1!",
                "Filter pool by Dimension, Difficulty & Category (/ah config)!",
                "First to " + pointsToWin + " points wins! Survival advancements safely preserved!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.ENCHANTED_BOOK;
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
        return state == State.ACTIVE || state == State.ENDING;
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case WAITING -> "Waiting (" + participants.size() + "p • First to " + pointsToWin + ")";
            case ACTIVE -> currentTarget != null
                    ? "Hunting: " + AdvancementPool.getTitleString(currentTarget)
                    : "In Progress";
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
            // Allow late join right into the ongoing random-seed hunt!
            sharedStates.captureIfAbsent(player);
            participants.add(player.getUUID());
            scores.put(player.getUUID(), 0);
            bossBar.addPlayer(player);
            restoringSnapshots = true;
            try {
                advancementSnapshots.captureAndReset(player, server);
            } finally {
                restoringSnapshots = false;
            }
            ServerLevel ow = server.getLevel(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION);
            if (ow != null) {
                preparePlayerForHunt(player, ow);
                announceCurrentTargetToPlayer(player);
                return true;
            }
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        readyPlayers.remove(player.getUUID());
        scores.put(player.getUUID(), 0);
        bossBar.addPlayer(player);

        sendToWaitingLobby(player, server);
        updateBossBar(server);

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.2f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("  ★ Welcome to ADVANCEMENT HUNTERS! ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  • First to ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(pointsToWin + " points").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" • Pool: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(dimensionFilter.getDisplayName() + " / " + difficultyFilter.getDisplayName())
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.literal("  • Right-click ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("⚙ Hunt Settings").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" (or /ah config) to customize pool & points, then click ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GREEN));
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
        skipVotes.remove(uuid);
        bossBar.removePlayer(player);

        // Restore player's exact original Survival advancements cleanly!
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
                    .append(Component.literal(" left Advancement Hunters.").withStyle(ChatFormatting.DARK_GRAY)));
        }

        if (participants.isEmpty() && state != State.WAITING) {
            resetToWaiting(server, false);
        } else if (state == State.WAITING && !participants.isEmpty()) {
            evaluateAutoReadyAndStart(server);
        } else {
            updateBossBar(server);
        }
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (state != State.WAITING) {
            player.sendSystemMessage(Component.literal("Settings can only be edited in the Waiting Lobby!")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        AdvancementConfigMenu.open(player, this);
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

    // --- Match Start, Target Rolling & Instant Advancement Detection ---

    public boolean startMatch(MinecraftServer server) {
        if (server == null || participants.isEmpty()) {
            return false;
        }
        List<AdvancementHolder> initialPool = AdvancementPool.buildFilteredPool(
                server, dimensionFilter, difficultyFilter, categoryFilter, Set.of());
        if (initialPool.isEmpty()) {
            broadcast(server, Component.literal("✖ Current filter matches 0 advancements! Resetting filter to Overworld / Normal.")
                    .withStyle(ChatFormatting.RED));
            dimensionFilter = AdvancementDimensionFilter.OVERWORLD_ONLY;
            difficultyFilter = AdvancementDifficultyFilter.NORMAL;
            categoryFilter = AdvancementCategoryFilter.ALL_TABS;
        }

        broadcast(server, Component.literal("🌍 Generating a fresh random-seed Minecraft world...").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        DynamicRandomWorldManager.FreshWorldTrio trio = DynamicRandomWorldManager.recreateRandomSeedTrio(
                server,
                FinlandiaWorlds.ADV_OVERWORLD_DIMENSION,
                FinlandiaWorlds.ADV_NETHER_DIMENSION,
                FinlandiaWorlds.ADV_END_DIMENSION,
                customSeedOverride
        );
        if (trio == null) {
            broadcast(server, Component.literal("✖ Could not create random-seed world!").withStyle(ChatFormatting.RED));
            return false;
        }

        this.activeSeed = trio.seed();
        this.matchSpawnPos = trio.spawnPos();
        this.state = State.ACTIVE;
        this.readyPlayers.clear();
        this.skipVotes.clear();
        this.scoredAdvancementIds.clear();
        this.scores.clear();
        this.currentTarget = null;
        this.roundNumber = 0;
        this.elapsedMatchTicks = 0;
        this.endingTicksRemaining = 0;

        // Snapshot & wipe advancements cleanly for every participant before releasing into the world!
        List<ServerPlayer> online = getOnlineParticipants(server);
        restoringSnapshots = true;
        try {
            for (ServerPlayer sp : online) {
                scores.put(sp.getUUID(), 0);
                advancementSnapshots.captureAndReset(sp, server);
            }
        } finally {
            restoringSnapshots = false;
        }

        for (ServerPlayer sp : online) {
            preparePlayerForHunt(sp, trio.overworld());
        }

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("  ★ ADVANCEMENT HUNTERS STARTED! ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  First to ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(pointsToWin + " points").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" wins! • PvP: " + (pvpEnabled ? "ON" : "OFF")
                        + " • KeepInv: " + (keepInventory ? "ON" : "OFF")).withStyle(ChatFormatting.GRAY)));
        broadcast(server, Component.literal("  Use ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("/ah target").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" for details or ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/ah skip").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" to vote-skip a hard target!").withStyle(ChatFormatting.GRAY)));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

        rollNextTarget(server, false);
        updateBossBar(server);
        return true;
    }

    private void preparePlayerForHunt(ServerPlayer player, ServerLevel ow) {
        sharedStates.prepareClean(player, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.fallDistance = 0.0;
        player.clearFire();

        applyDimensionRespawn(player, ow);
        player.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.1, matchSpawnPos.getZ() + 0.5,
                Set.of(), 0.0f, 0.0f, true);
    }

    private void applyDimensionRespawn(ServerPlayer player, ServerLevel ow) {
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(ow.dimension(), matchSpawnPos, 0.0f, 0.0f),
                true
        );
        player.setRespawnPosition(respawnConfig, false);
    }

    /**
     * Rolls the next random target advancement from the configured pool.
     * Prefers advancements nobody has earned yet; if all remaining ones were already earned,
     * revokes the rolled advancement cleanly from all players so every round is a 100% fair race!
     */
    public AdvancementHolder rollNextTarget(MinecraftServer server, boolean wasSkipped) {
        if (server == null) return null;
        List<AdvancementHolder> pool = AdvancementPool.buildFilteredPool(
                server, dimensionFilter, difficultyFilter, categoryFilter, scoredAdvancementIds);
        if (pool.isEmpty()) {
            // Exhausted scored set — clear scored set and draw again from the full filtered pool
            scoredAdvancementIds.clear();
            pool = AdvancementPool.buildFilteredPool(server, dimensionFilter, difficultyFilter, categoryFilter, Set.of());
        }
        if (pool.isEmpty()) {
            return null;
        }

        List<ServerPlayer> online = getOnlineParticipants(server);
        // Prefer targets not yet completed by ANY online participant during this match!
        List<AdvancementHolder> fresh = new ArrayList<>();
        for (AdvancementHolder h : pool) {
            if (currentTarget != null && h.id().equals(currentTarget.id()) && pool.size() > 1) {
                continue;
            }
            boolean anyoneHasIt = false;
            for (ServerPlayer sp : online) {
                if (sp.getAdvancements().getOrStartProgress(h).isDone()) {
                    anyoneHasIt = true;
                    break;
                }
            }
            if (!anyoneHasIt) {
                fresh.add(h);
            }
        }

        List<AdvancementHolder> candidates = fresh.isEmpty() ? pool : fresh;
        AdvancementHolder picked = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        if (currentTarget != null && picked.id().equals(currentTarget.id()) && candidates.size() > 1) {
            picked = candidates.get((candidates.indexOf(picked) + 1) % candidates.size());
        }

        // Guarantee fair race: if someone already earned this target earlier in the match, revoke it cleanly!
        for (ServerPlayer sp : online) {
            advancementSnapshots.revokeSingleAdvancement(sp, picked);
        }

        this.currentTarget = picked;
        this.roundNumber++;
        this.skipVotes.clear();

        String title = AdvancementPool.getTitleString(picked);
        String desc = AdvancementPool.getDescriptionString(picked);

        for (ServerPlayer sp : online) {
            SoundHelper.sendTitle(
                    sp,
                    Component.literal("🎯 " + title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal(desc).withStyle(ChatFormatting.AQUA),
                    5, 65, 15
            );
            if (wasSkipped) {
                SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_CHIME, 0.85f, 1.25f);
            } else {
                SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.25f);
            }
            announceCurrentTargetToPlayer(sp);
        }
        updateBossBar(server);
        return picked;
    }

    public void announceCurrentTargetToPlayer(ServerPlayer player) {
        if (player == null || currentTarget == null) {
            return;
        }
        String title = AdvancementPool.getTitleString(currentTarget);
        String desc = AdvancementPool.getDescriptionString(currentTarget);
        player.sendSystemMessage(Component.literal("🎯 TARGET #" + roundNumber + ": ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(title).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(desc).withStyle(ChatFormatting.AQUA)));
    }

    /**
     * Hook invoked live from {@link io.github.landrcy.finlandia.mixin.AdvancementSuppressMixin}
     * the exact tick any player completes an advancement!
     */
    public void onPlayerEarnedAdvancement(ServerPlayer player, AdvancementHolder holder, MinecraftServer server) {
        if (state != State.ACTIVE || restoringSnapshots || player == null || holder == null || currentTarget == null) {
            return;
        }
        if (!participants.contains(player.getUUID())) {
            return;
        }
        if (!holder.id().equals(currentTarget.id())) {
            return;
        }
        awardPointAndAdvance(player, server);
    }

    private void awardPointAndAdvance(ServerPlayer winner, MinecraftServer server) {
        if (currentTarget == null) return;
        String completedTitle = AdvancementPool.getTitleString(currentTarget);
        scoredAdvancementIds.add(currentTarget.id());

        int newScore = scores.getOrDefault(winner.getUUID(), 0) + 1;
        scores.put(winner.getUUID(), newScore);

        broadcast(server, Component.empty());
        broadcast(server, Component.literal("✦ POINT SCORED! ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal(winner.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" completed ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("[" + completedTitle + "]").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal("! (" + newScore + "/" + pointsToWin + ")").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        broadcast(server, Component.empty());

        if (winner.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, winner.getX(), winner.getY() + 1.2, winner.getZ(), 24, 0.5, 0.6, 0.5, 0.15);
        }

        if (newScore >= pointsToWin) {
            concludeVictory(winner, server);
        } else {
            rollNextTarget(server, false);
        }
    }

    private void concludeVictory(ServerPlayer champion, MinecraftServer server) {
        this.state = State.ENDING;
        this.endingTicksRemaining = ENDING_DURATION_TICKS;
        this.currentTarget = null;

        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("  🏆 " + champion.getName().getString().toUpperCase() + " WINS ADVANCEMENT HUNTERS! 🏆")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  Final Score: " + scores.getOrDefault(champion.getUUID(), pointsToWin)
                + "/" + pointsToWin + " • Time: " + formatDuration(elapsedMatchTicks / 20)
                + " • Seed: " + activeSeed).withStyle(ChatFormatting.AQUA));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            boolean won = sp.getUUID().equals(champion.getUUID());
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(won ? "🏆 VICTORY! 🏆" : "MATCH COMPLETE").withStyle(won ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD),
                    Component.literal(champion.getName().getString() + " reached " + pointsToWin + " points!").withStyle(ChatFormatting.YELLOW),
                    5, 80, 15
            );
            SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
        updateBossBar(server);
    }

    public boolean voteSkipTarget(ServerPlayer player, MinecraftServer server) {
        if (state != State.ACTIVE || !participants.contains(player.getUUID()) || currentTarget == null) {
            player.sendSystemMessage(Component.literal("No active target to skip right now!").withStyle(ChatFormatting.RED));
            return false;
        }
        skipVotes.add(player.getUUID());
        int onlineCount = Math.max(1, getOnlineParticipants(server).size());
        int needed = (onlineCount + 1) / 2;
        if (skipVotes.size() >= needed) {
            String skippedName = AdvancementPool.getTitleString(currentTarget);
            broadcast(server, Component.literal("⏭ Skipped target ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                    .append(Component.literal("[" + skippedName + "]").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" — rolling a fresh advancement!").withStyle(ChatFormatting.YELLOW)));
            rollNextTarget(server, true);
        } else {
            broadcast(server, Component.literal("⏭ " + player.getName().getString() + " voted to skip! ("
                    + skipVotes.size() + "/" + needed + " needed — run /ah skip)").withStyle(ChatFormatting.YELLOW));
        }
        return true;
    }

    // --- Admin Helpers (Secret P Panel) ---

    public boolean adminForceStart(MinecraftServer server) {
        if (state != State.WAITING || participants.isEmpty()) {
            return false;
        }
        return startMatch(server);
    }

    public boolean adminRerollTarget(MinecraftServer server) {
        if (state != State.ACTIVE) return false;
        return rollNextTarget(server, true) != null;
    }

    public boolean adminCompleteCurrentTarget(ServerPlayer player, MinecraftServer server) {
        if (state != State.ACTIVE || currentTarget == null || player == null) {
            return false;
        }
        if (!participants.contains(player.getUUID())) {
            return false;
        }
        awardPointAndAdvance(player, server);
        return true;
    }

    public void adminResetMatch(MinecraftServer server) {
        resetToWaiting(server, true);
    }

    public boolean adminTeleportToSpawn(ServerPlayer player, MinecraftServer server) {
        ServerLevel ow = server.getLevel(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION);
        if (ow == null || player == null) return false;
        player.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.1, matchSpawnPos.getZ() + 0.5,
                Set.of(), 0.0f, 0.0f, true);
        return true;
    }

    // --- Tick & Event Handling ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) {
            return;
        }
        if (state == State.WAITING) {
            ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                if (sp.level() == voidLevel && sp.getY() < FinlandiaWorlds.ADV_LOBBY_CENTER.getY() - 12) {
                    teleportToLobbyPad(sp, voidLevel);
                }
            }
            return;
        }

        if (state == State.ACTIVE) {
            elapsedMatchTicks++;
            if (elapsedMatchTicks % 20 == 0) {
                updateBossBar(server);
                if (currentTarget != null) {
                    String t = AdvancementPool.getTitleString(currentTarget);
                    for (ServerPlayer sp : getOnlineParticipants(server)) {
                        int myScore = scores.getOrDefault(sp.getUUID(), 0);
                        SoundHelper.sendActionBar(sp, Component.literal("🎯 Target: ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                .append(Component.literal(t).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                                .append(Component.literal("  •  Score: " + myScore + "/" + pointsToWin).withStyle(ChatFormatting.AQUA)));
                    }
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
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.ACTIVE) {
            return false;
        }
        if (elapsedMatchTicks < SPAWN_GRACE_TICKS) {
            return false;
        }
        if (!pvpEnabled && source.getEntity() instanceof ServerPlayer attacker && !attacker.getUUID().equals(victim.getUUID())) {
            return false;
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        MinecraftServer server = victim.level().getServer();
        if (state != State.ACTIVE || server == null) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }

        // Classic Survival death inside the isolated AdvHunt world (honoring keepInventory toggle!)
        if (!keepInventory) {
            dropAllInventory(victim);
        }
        victim.setHealth(victim.getMaxHealth());
        victim.getFoodData().setFoodLevel(20);
        victim.getFoodData().setSaturation(5.0f);
        victim.removeAllEffects();
        victim.clearFire();
        victim.fallDistance = 0.0;

        ServerLevel ow = server.getLevel(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION);
        if (ow != null) {
            BlockPos respawnAt = resolvePlayerRespawnInOverworld(victim, ow);
            victim.teleportTo(ow, respawnAt.getX() + 0.5, respawnAt.getY() + 0.1, respawnAt.getZ() + 0.5,
                    Set.of(), 0.0f, 0.0f, true);
        }
        SoundHelper.play(victim, SoundEvents.PLAYER_HURT, 0.9f, 0.85f);
        victim.sendSystemMessage(Component.literal("☠ You died and respawned at your spawn! ("
                + (keepInventory ? "Items kept" : "Items dropped at death location") + ")")
                .withStyle(ChatFormatting.RED));
        return false;
    }

    private BlockPos resolvePlayerRespawnInOverworld(ServerPlayer player, ServerLevel ow) {
        var cfg = player.getRespawnConfig();
        if (cfg != null && ow.dimension().equals(cfg.respawnData().dimension())) {
            BlockPos bp = cfg.respawnData().pos();
            if (bp != null) {
                return bp;
            }
        }
        return matchSpawnPos;
    }

    private static void dropAllInventory(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty()) {
                sl.addFreshEntity(new ItemEntity(sl, player.getX(), player.getY() + 0.3, player.getZ(), st.copy()));
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
            ItemStack st = player.getItemBySlot(slot);
            if (!st.isEmpty()) {
                sl.addFreshEntity(new ItemEntity(sl, player.getX(), player.getY() + 0.3, player.getZ(), st.copy()));
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        player.containerMenu.broadcastChanges();
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return state == State.ACTIVE;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        return state == State.ACTIVE ? InteractionResult.PASS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (state != State.ACTIVE) {
            return InteractionResult.FAIL;
        }
        if (!pvpEnabled && target instanceof ServerPlayer) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void forceStop(MinecraftServer server) {
        if (server != null) {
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
        scores.clear();
        skipVotes.clear();
        scoredAdvancementIds.clear();
        advancementSnapshots.clearAll();
        currentTarget = null;
        state = State.WAITING;
        bossBar.removeAllPlayers();
    }

    private void resetToWaiting(MinecraftServer server, boolean returnPlayersToLobby) {
        state = State.WAITING;
        currentTarget = null;
        readyPlayers.clear();
        skipVotes.clear();
        scoredAdvancementIds.clear();
        scores.clear();
        roundNumber = 0;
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
                Items.ENCHANTED_BOOK,
                "⚙ Hunt Settings",
                "Customize Points, Dimensions, Difficulty & PvP!"
        ));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private void teleportToLobbyPad(ServerPlayer player, ServerLevel voidLevel) {
        BlockPos c = FinlandiaWorlds.ADV_LOBBY_CENTER;
        voidLevel.getChunk(c.getX() >> 4, c.getZ() >> 4, ChunkStatus.FULL, true);
        player.teleportTo(voidLevel, c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
    }

    private void ensureLobbyBuilt(ServerLevel voidLevel) {
        if (lobbyBuilt || voidLevel == null) return;
        BlockPos c = FinlandiaWorlds.ADV_LOBBY_CENTER;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 8.2) continue;
                Block b = d >= 7.2 ? Blocks.EMERALD_BLOCK
                        : (d <= 2.4 ? Blocks.GOLD_BLOCK : (((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.CALCITE));
                voidLevel.setBlock(c.offset(dx, 0, dz), b.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = 1; y <= 6; y++) {
                    voidLevel.setBlock(c.offset(dx, y, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (d >= 7.2) {
                    voidLevel.setBlock(c.offset(dx, 1, dz), Blocks.STAINED_GLASS_PANE.lime().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        voidLevel.setBlock(c.offset(0, 1, -5), Blocks.ENCHANTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(-2, 1, -5), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(2, 1, -5), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(-2, 2, -5), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        voidLevel.setBlock(c.offset(2, 2, -5), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        lobbyBuilt = true;
    }

    private void updateBossBar(MinecraftServer server) {
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            bossBar.setColor(BossEvent.BossBarColor.GREEN);
            bossBar.setProgress(Math.min(1.0f, readyPlayers.size() / (float) Math.max(1, req)));
            bossBar.setName(Component.literal("★ ADVANCEMENT HUNTERS • Ready: " + readyPlayers.size() + "/" + req
                    + " • Goal: " + pointsToWin + " pts (" + dimensionFilter.getDisplayName() + ")")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        } else if (state == State.ACTIVE) {
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            int topScore = scores.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            bossBar.setProgress(Math.min(1.0f, topScore / (float) Math.max(1, pointsToWin)));
            String targetName = currentTarget != null ? AdvancementPool.getTitleString(currentTarget) : "Rolling...";
            bossBar.setName(Component.literal("🎯 TARGET: " + targetName + "  •  First to " + pointsToWin + " pts")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            bossBar.setColor(BossEvent.BossBarColor.PURPLE);
            bossBar.setProgress(1.0f);
            bossBar.setName(Component.literal("🏆 ADVANCEMENT HUNTERS COMPLETE! 🏆").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            lines.add("§aReady: §f" + readyPlayers.size() + "/" + req + " §7(Goal: §e" + pointsToWin + " pts§7)");
            lines.add("§bDims: §f" + dimensionFilter.getDisplayName());
            lines.add("§eDiff: §f" + difficultyFilter.getDisplayName());
            lines.add("§dCat: §f" + categoryFilter.getDisplayName());
            lines.add("§7PvP: " + (pvpEnabled ? "§cON" : "§aOFF") + " §7• KeepInv: " + (keepInventory ? "§aON" : "§cOFF"));
        } else {
            if (currentTarget != null) {
                lines.add("§6🎯 Target: §e" + AdvancementPool.getTitleString(currentTarget));
                String desc = AdvancementPool.getDescriptionString(currentTarget);
                if (desc.length() > 36) desc = desc.substring(0, 35) + "…";
                lines.add("§7" + desc);
            }
            lines.add("§bGoal: §f" + pointsToWin + " pts §7• §f" + formatDuration(elapsedMatchTicks / 20));
            // Top 3 leaderboard
            MinecraftServer srv = viewer.level().getServer();
            List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(scores.entrySet());
            sorted.sort(Map.Entry.<UUID, Integer>comparingByValue(Comparator.reverseOrder()));
            int shown = 0;
            for (var e : sorted) {
                if (shown >= 3) break;
                ServerPlayer p = srv != null ? srv.getPlayerList().getPlayer(e.getKey()) : null;
                String name = p != null ? p.getName().getString() : "Hunter";
                boolean isMe = e.getKey().equals(viewer.getUUID());
                lines.add((isMe ? "§e▶ " : "§7• ") + name + ": §a" + e.getValue() + "/" + pointsToWin);
                shown++;
            }
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "Advancement Hunters",
                state == State.WAITING ? "LOBBY" : (state == State.ACTIVE ? "HUNT #" + roundNumber : "VICTORY"),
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
