package io.github.landrcy.finlandia.letterwipe;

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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * <b>Letter Wipe</b> (MC 26.3 Minigame port of Finley's {@code letterwipe-1.0.1}):
 * <ul>
 *   <li>Every match spins up a brand-new, isolated <b>Random-Seed</b> Overworld + Nether + End world trio!</li>
 *   <li>Every interval (default 60s), a random letter {@code A–Z} is announced; 2 seconds later, a sweeping 3×3-chunk
 *       wave deletes every block layer-by-layer from build limit down, pauses 3s, then sweeps back up restoring all
 *       blocks &amp; BlockEntities — ONLY blocks whose name starts with that letter survive!</li>
 *   <li>As soon as everyone leaves the minigame, all active sweeps cancel and the isolated world + all progress
 *       are permanently wiped from disk so the next run always starts 100% fresh!</li>
 * </ul>
 */
public final class LetterWipeGame implements FinlandiaGame {

    public enum State {
        WAITING,
        ACTIVE
    }

    private static final int[] INTERVAL_PRESETS = {30, 45, 60, 90, 120};

    private final PlayerStateStore sharedStates;
    private final AdvancementSnapshotStore advancementSnapshots = new AdvancementSnapshotStore();

    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, LetterWipeCycle> cycles = new HashMap<>();

    // Match settings
    private int intervalSeconds = 60;
    private boolean sharedLetter = true;
    private boolean pvpEnabled = false;
    private boolean keepInventory = false;
    private boolean wipesEnabled = true;
    private OptionalLong customSeedOverride = OptionalLong.empty();

    // Runtime state
    private State state = State.WAITING;
    private boolean lobbyBuilt = false;
    private long activeSeed = 0L;
    private BlockPos matchSpawnPos = new BlockPos(0, 80, 0);
    private int elapsedMatchTicks = 0;
    private int sharedLetterTimer = LetterWipeCycle.DEFAULT_INTERVAL_TICKS;
    private char lastSharedLetter = 'A';
    private boolean dragonDefeated = false;
    private boolean restoringSnapshots = false;

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("🔤 LETTER WIPE • Waiting Lobby").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    public LetterWipeGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    // --- Accessors & Settings ---

    public State getState() {
        return state;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }

    public boolean isSharedLetter() {
        return sharedLetter;
    }

    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public boolean isKeepInventory() {
        return keepInventory;
    }

    public boolean isWipesEnabled() {
        return wipesEnabled;
    }

    public long getActiveSeed() {
        return activeSeed;
    }

    public BlockPos getMatchSpawnPos() {
        return matchSpawnPos;
    }

    public boolean shouldAllowVanillaAdvancements(UUID uuid) {
        return restoringSnapshots || (state == State.ACTIVE && participants.contains(uuid));
    }

    public void cycleIntervalSeconds(ServerPlayer actor, MinecraftServer server) {
        int next = INTERVAL_PRESETS[0];
        for (int i = 0; i < INTERVAL_PRESETS.length; i++) {
            if (INTERVAL_PRESETS[i] == intervalSeconds) {
                next = INTERVAL_PRESETS[(i + 1) % INTERVAL_PRESETS.length];
                break;
            }
        }
        this.intervalSeconds = next;
        int ticks = next * 20;
        this.sharedLetterTimer = Math.min(this.sharedLetterTimer, ticks);
        for (LetterWipeCycle c : cycles.values()) {
            c.setIntervalTicks(ticks);
        }
        broadcastSetting(server, actor, "Wipe Interval → " + next + "s");
    }

    public void toggleSharedLetter(ServerPlayer actor, MinecraftServer server) {
        this.sharedLetter = !this.sharedLetter;
        broadcastSetting(server, actor, "Letter Mode → " + (sharedLetter ? "Shared (Synced)" : "Per-Player"));
    }

    public void togglePvp(ServerPlayer actor, MinecraftServer server) {
        this.pvpEnabled = !this.pvpEnabled;
        broadcastSetting(server, actor, "PvP → " + (pvpEnabled ? "ON" : "OFF"));
    }

    public void toggleKeepInventory(ServerPlayer actor, MinecraftServer server) {
        this.keepInventory = !this.keepInventory;
        broadcastSetting(server, actor, "Keep Inventory → " + (keepInventory ? "ON" : "OFF"));
    }

    public boolean setWipesEnabled(boolean enabled, MinecraftServer server) {
        this.wipesEnabled = enabled;
        if (!enabled) {
            for (LetterWipeCycle c : cycles.values()) {
                c.cancel(true);
            }
        }
        updateBossBar(server);
        return this.wipesEnabled;
    }

    /**
     * Triggers an immediate Letter Wipe sweep for the player (or everyone if Shared Letter mode is ON!).
     */
    public boolean triggerNow(ServerPlayer actor, Character explicitLetter, MinecraftServer server) {
        if (state != State.ACTIVE || actor == null || !participants.contains(actor.getUUID())) {
            return false;
        }
        char chosen = explicitLetter != null
                ? Character.toUpperCase(explicitLetter)
                : (char) ('A' + ThreadLocalRandom.current().nextInt(26));
        if (sharedLetter) {
            boolean anyStarted = false;
            this.lastSharedLetter = chosen;
            this.sharedLetterTimer = intervalSeconds * 20;
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                LetterWipeCycle c = cycles.computeIfAbsent(sp.getUUID(), u -> new LetterWipeCycle(intervalSeconds * 20));
                if (!c.isBusy()) {
                    c.start(sp, chosen);
                    anyStarted = true;
                }
            }
            return anyStarted;
        } else {
            LetterWipeCycle c = cycles.computeIfAbsent(actor.getUUID(), u -> new LetterWipeCycle(intervalSeconds * 20));
            if (c.isBusy()) {
                return false;
            }
            c.start(actor, chosen);
            return true;
        }
    }

    private void broadcastSetting(MinecraftServer server, ServerPlayer actor, String text) {
        String who = actor != null ? actor.getName().getString() : "Host";
        broadcast(server, Component.literal("⚙ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(who).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" set ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(text).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        updateBossBar(server);
    }

    // --- FinlandiaGame Identity ---

    @Override
    public String id() {
        return "letterwipe";
    }

    @Override
    public String displayName() {
        return "Letter Wipe";
    }

    @Override
    public String shortDescription() {
        return "Fresh Random-Seed Survival • Only blocks starting with the letter survive!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Fresh random-seed Overworld + Nether + End every run!",
                "Every " + intervalSeconds + "s a random letter A-Z is announced!",
                "2s later, 3×3 chunks sweep down & back up — stand on a matching block!",
                "World & progress auto-delete cleanly when everyone leaves!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.OAK_SIGN;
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
        return state == State.ACTIVE;
    }

    @Override
    public String getStatusBadge() {
        if (state == State.WAITING) {
            return "Waiting (" + participants.size() + "p • " + intervalSeconds + "s)";
        }
        return "LIVE (" + participants.size() + "p • Every " + intervalSeconds + "s)";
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

        if (state == State.ACTIVE) {
            // Allow late join right into the active random-seed Letter Wipe world!
            sharedStates.captureIfAbsent(player);
            participants.add(player.getUUID());
            bossBar.addPlayer(player);
            cycles.put(player.getUUID(), new LetterWipeCycle(intervalSeconds * 20));
            restoringSnapshots = true;
            try {
                advancementSnapshots.captureAndReset(player, server);
            } finally {
                restoringSnapshots = false;
            }
            ServerLevel ow = server.getLevel(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION);
            if (ow != null) {
                preparePlayerForSurvival(player, ow);
                player.sendSystemMessage(Component.literal("🔤 Joined live Letter Wipe world! (Seed: " + activeSeed + ")")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                updateBossBar(server);
                return true;
            }
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        readyPlayers.remove(player.getUUID());
        bossBar.addPlayer(player);

        sendToWaitingLobby(player, server);
        updateBossBar(server);

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.2f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.literal("  🔤 Welcome to LETTER WIPE! 🔤").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  • Every ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(intervalSeconds + "s").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" a random letter A-Z is announced — only blocks starting with that letter survive the 3×3 chunk sweep!")
                        .withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("  • Every match generates a ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("brand-new world & random seed").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal(", and deletes all progress once everyone leaves!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("  • Click ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("⚙ Wipe Settings").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" to customize, or click ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("★ Ready Up").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal(" to start!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.YELLOW));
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
        bossBar.removePlayer(player);

        LetterWipeCycle cycle = cycles.remove(uuid);
        if (cycle != null) {
            // If others are still playing, restore this player's mid-sweep blocks cleanly;
            // if nobody is left, we're about to delete the entire world anyway!
            cycle.cancel(!participants.isEmpty());
        }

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
                    .append(Component.literal(" left Letter Wipe.").withStyle(ChatFormatting.DARK_GRAY)));
        }

        // Once everyone leaves, wipe all runtime progress AND delete the isolated world from disk!
        if (participants.isEmpty()) {
            wipeWorldAndProgress(server);
        } else if (state == State.WAITING) {
            evaluateAutoReadyAndStart(server);
        } else {
            updateBossBar(server);
        }
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (state != State.WAITING) {
            player.sendSystemMessage(Component.literal("Settings can only be edited in the Waiting Lobby! (Use /letterwipe now [a-z] or /letterwipe toggle in-game)")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        LetterWipeConfigMenu.open(player, this);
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
        SoundHelper.play(player, SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, nowReady ? 1.5f : 0.8f);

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

    // --- Match Start & Fresh Random-Seed World Creation ---

    public boolean startMatch(MinecraftServer server) {
        if (server == null || participants.isEmpty()) {
            return false;
        }

        // Cancel any previous sweeps before recreating world
        for (LetterWipeCycle c : cycles.values()) {
            c.cancel(false);
        }
        cycles.clear();

        broadcast(server, Component.literal("🌍 Generating a brand-new random-seed Letter Wipe world...").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        DynamicRandomWorldManager.FreshWorldTrio trio = DynamicRandomWorldManager.recreateRandomSeedTrio(
                server,
                FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION,
                FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION,
                FinlandiaWorlds.LETTERWIPE_END_DIMENSION,
                customSeedOverride
        );
        if (trio == null) {
            broadcast(server, Component.literal("✖ Could not generate random-seed world!").withStyle(ChatFormatting.RED));
            return false;
        }

        this.activeSeed = trio.seed();
        this.matchSpawnPos = trio.spawnPos();
        this.state = State.ACTIVE;
        this.readyPlayers.clear();
        this.elapsedMatchTicks = 0;
        this.sharedLetterTimer = intervalSeconds * 20;
        this.dragonDefeated = false;
        this.wipesEnabled = true;

        List<ServerPlayer> online = getOnlineParticipants(server);
        restoringSnapshots = true;
        try {
            for (ServerPlayer sp : online) {
                advancementSnapshots.captureAndReset(sp, server);
            }
        } finally {
            restoringSnapshots = false;
        }

        for (ServerPlayer sp : online) {
            cycles.put(sp.getUUID(), new LetterWipeCycle(intervalSeconds * 20));
            preparePlayerForSurvival(sp, trio.overworld());
        }

        SoundHelper.playAll(online, SoundEvents.PLAYER_LEVELUP, 0.9f, 1.15f);
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("  🔤 LETTER WIPE STARTED! 🔤").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        broadcast(server, Component.literal("  • Fresh Seed: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(activeSeed)).withStyle(ChatFormatting.GREEN))
                .append(Component.literal(" • Wipe every ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(intervalSeconds + "s").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
        broadcast(server, Component.literal("  • Mode: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(sharedLetter ? "Shared Letter" : "Per-Player Letters").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" • PvP: " + (pvpEnabled ? "ON" : "OFF")
                        + " • KeepInv: " + (keepInventory ? "ON" : "OFF")).withStyle(ChatFormatting.GRAY)));
        broadcast(server, Component.literal("  • Commands: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("/letterwipe now [a-z]").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" • ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal("/hub").withStyle(ChatFormatting.RED))
                .append(Component.literal(" to leave (deletes progress when empty!)").withStyle(ChatFormatting.GRAY)));
        broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

        updateBossBar(server);
        return true;
    }

    private void preparePlayerForSurvival(ServerPlayer player, ServerLevel ow) {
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
        player.setGameMode(GameType.SURVIVAL);
    }

    private void applyDimensionRespawn(ServerPlayer player, ServerLevel ow) {
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(ow.dimension(), matchSpawnPos, 0.0f, 0.0f),
                true
        );
        player.setRespawnPosition(respawnConfig, false);
    }

    // --- Main Server Tick ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) {
            return;
        }

        // Remove disconnected players cleanly
        List<UUID> disconnected = new ArrayList<>();
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp == null || sp.hasDisconnected() || sp.isRemoved()) {
                disconnected.add(uuid);
            }
        }
        for (UUID uuid : disconnected) {
            participants.remove(uuid);
            readyPlayers.remove(uuid);
            LetterWipeCycle c = cycles.remove(uuid);
            if (c != null) c.cancel(!participants.isEmpty());
        }
        if (participants.isEmpty()) {
            wipeWorldAndProgress(server);
            return;
        }

        List<ServerPlayer> online = getOnlineParticipants(server);

        if (state == State.WAITING) {
            ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
            BlockPos c = FinlandiaWorlds.LETTERWIPE_LOBBY_CENTER;
            for (ServerPlayer sp : online) {
                if (sp.level() == voidLevel && sp.getY() < c.getY() - 12) {
                    teleportToLobbyPad(sp, voidLevel);
                }
            }
            return;
        }

        elapsedMatchTicks++;

        // Handle Shared vs Per-Player Letter Wipe cycles
        if (wipesEnabled) {
            char triggeredSharedLetter = '\0';
            if (sharedLetter) {
                boolean anyBusy = false;
                for (ServerPlayer sp : online) {
                    LetterWipeCycle c = cycles.get(sp.getUUID());
                    if (c != null && c.isBusy()) {
                        anyBusy = true;
                        break;
                    }
                }
                if (!anyBusy) {
                    if (--sharedLetterTimer <= 0) {
                        sharedLetterTimer = intervalSeconds * 20;
                        triggeredSharedLetter = (char) ('A' + ThreadLocalRandom.current().nextInt(26));
                        lastSharedLetter = triggeredSharedLetter;
                    }
                }
            }

            for (ServerPlayer sp : online) {
                if (!FinlandiaWorlds.isLetterWipeDimension(sp.level().dimension())) {
                    continue;
                }
                LetterWipeCycle c = cycles.computeIfAbsent(sp.getUUID(), u -> new LetterWipeCycle(intervalSeconds * 20));
                try {
                    if (sharedLetter) {
                        if (triggeredSharedLetter != '\0' && !c.isBusy()) {
                            c.start(sp, triggeredSharedLetter);
                        } else {
                            c.tick(sp, false, '\0');
                        }
                    } else {
                        c.tick(sp, true, '\0');
                    }
                } catch (Throwable t) {
                    FinlandiaMod.LOGGER.error("Letter Wipe failed for player {}; cancelling their sweep",
                            sp.getName().getString(), t);
                    c.cancel(true);
                }
            }
        }

        if (elapsedMatchTicks % 10 == 0) {
            updateBossBar(server);
        }
    }

    // --- Events & Cleanup ---

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (!participants.contains(player.getUUID())) {
            return InteractionResult.PASS;
        }
        if (state == State.WAITING) {
            String itemId = HubItems.getItemId(player.getItemInHand(hand));
            if (HubItems.ID_START_GAME.equals(itemId)) {
                toggleReady(player, player.level().getServer());
                return InteractionResult.SUCCESS;
            }
            if (HubItems.ID_GAME_CONFIG.equals(itemId)) {
                openLobbyConfig(player);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (!participants.contains(victim.getUUID())) {
            return true;
        }
        if (state == State.WAITING) {
            return false;
        }
        if (!pvpEnabled && source.getEntity() instanceof ServerPlayer attacker
                && !attacker.getUUID().equals(victim.getUUID())) {
            return false;
        }
        return true;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return state == State.ACTIVE;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        return state == State.ACTIVE ? InteractionResult.PASS : InteractionResult.FAIL;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        if (state != State.ACTIVE) {
            return InteractionResult.FAIL;
        }
        if (!pvpEnabled && target instanceof ServerPlayer) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (!participants.contains(victim.getUUID())) {
            return true;
        }
        if (state == State.WAITING) {
            return false;
        }
        if (keepInventory) {
            // Soft respawn right inside Letter Wipe Overworld while keeping full inventory!
            MinecraftServer server = victim.level().getServer();
            ServerLevel ow = server != null ? server.getLevel(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION) : null;
            if (ow != null) {
                victim.setHealth(victim.getMaxHealth());
                victim.getFoodData().setFoodLevel(20);
                victim.getFoodData().setSaturation(5.0f);
                victim.fallDistance = 0.0;
                victim.clearFire();
                victim.removeAllEffects();
                victim.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.2, matchSpawnPos.getZ() + 0.5,
                        Set.of(), 0.0f, 0.0f, true);
                broadcast(server, Component.literal("☠ " + victim.getName().getString() + " died during Letter Wipe! (Keep Inventory ON)")
                        .withStyle(ChatFormatting.YELLOW));
                return false;
            }
        }
        // Standard Survival death (drops items, respawns cleanly inside Letter Wipe Overworld via RespawnConfig!)
        return true;
    }

    @Override
    public void onAfterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive, MinecraftServer server) {
        if (!participants.contains(newPlayer.getUUID()) || state != State.ACTIVE) {
            return;
        }
        newPlayer.setGameMode(GameType.SURVIVAL);
        if (!FinlandiaWorlds.isLetterWipeDimension(newPlayer.level().dimension())) {
            ServerLevel ow = server.getLevel(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION);
            if (ow != null) {
                applyDimensionRespawn(newPlayer, ow);
                newPlayer.teleportTo(ow, matchSpawnPos.getX() + 0.5, matchSpawnPos.getY() + 0.2, matchSpawnPos.getZ() + 0.5,
                        Set.of(), 0.0f, 0.0f, true);
                newPlayer.setGameMode(GameType.SURVIVAL);
            }
        }
    }

    @Override
    public void onLivingDeath(LivingEntity entity, DamageSource source, MinecraftServer server) {
        if (state != State.ACTIVE || dragonDefeated) return;
        if (entity instanceof EnderDragon && entity.level().dimension().equals(FinlandiaWorlds.LETTERWIPE_END_DIMENSION)) {
            dragonDefeated = true;
            List<ServerPlayer> online = getOnlineParticipants(server);
            SoundHelper.playAll(online, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            for (ServerPlayer sp : online) {
                SoundHelper.sendTitle(sp,
                        Component.literal("🏆 LETTER WIPE BEATEN! 🏆").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("Ender Dragon slain in " + formatDuration(elapsedMatchTicks / 20) + "!").withStyle(ChatFormatting.GREEN),
                        5, 70, 15);
                if (sp.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 40, 1.0, 1.0, 1.0, 0.2);
                }
            }
            broadcast(server, Component.literal("🏆 VICTORY! You beat Letter Wipe in " + formatDuration(elapsedMatchTicks / 20)
                    + "! Keep playing or run /hub to delete progress and start fresh!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (LetterWipeCycle c : cycles.values()) {
            c.cancel(false);
        }
        cycles.clear();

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
        advancementSnapshots.clearAll();
        bossBar.removeAllPlayers();
        wipeWorldAndProgress(server);
    }

    /**
     * Permanently deletes the isolated Letter Wipe Overworld/Nether/End worlds and resets all
     * match progress back to a completely clean {@link State#WAITING} slate!
     */
    private void wipeWorldAndProgress(MinecraftServer server) {
        boolean hadActiveWorld = (state == State.ACTIVE || activeSeed != 0L);
        for (LetterWipeCycle c : cycles.values()) {
            c.cancel(false);
        }
        cycles.clear();
        readyPlayers.clear();
        state = State.WAITING;
        activeSeed = 0L;
        elapsedMatchTicks = 0;
        sharedLetterTimer = intervalSeconds * 20;
        dragonDefeated = false;
        bossBar.removeAllPlayers();

        if (server != null && hadActiveWorld) {
            DynamicRandomWorldManager.disposeWorldTrio(
                    server,
                    FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION,
                    FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION,
                    FinlandiaWorlds.LETTERWIPE_END_DIMENSION
            );
        }
    }

    // --- Waiting Lobby & HUD ---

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
                Items.OAK_SIGN,
                "⚙ Wipe Settings",
                "Customize Interval, Shared Letter, PvP & KeepInv!"
        ));
        player.getInventory().setItem(4, HubItems.createGameMenuStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private void teleportToLobbyPad(ServerPlayer player, ServerLevel voidLevel) {
        BlockPos c = FinlandiaWorlds.LETTERWIPE_LOBBY_CENTER;
        voidLevel.getChunk(c.getX() >> 4, c.getZ() >> 4, ChunkStatus.FULL, true);
        player.teleportTo(voidLevel, c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
    }

    private void ensureLobbyBuilt(ServerLevel voidLevel) {
        if (lobbyBuilt || voidLevel == null) return;
        BlockPos c = FinlandiaWorlds.LETTERWIPE_LOBBY_CENTER;
        io.github.landrcy.finlandia.hub.SkyParkourLobbyBuilder.build(
                voidLevel, c.getX(), c.getY(), c.getZ(), Blocks.STAINED_GLASS.yellow());
        lobbyBuilt = true;
    }

    private void updateBossBar(MinecraftServer server) {
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            bossBar.setProgress(Math.min(1.0f, readyPlayers.size() / (float) Math.max(1, req)));
            bossBar.setName(Component.literal("🔤 LETTER WIPE • Ready: " + readyPlayers.size() + "/" + req
                    + " • Every " + intervalSeconds + "s (" + (sharedLetter ? "Shared" : "Solo") + ")")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        } else {
            if (!wipesEnabled) {
                bossBar.setColor(BossEvent.BossBarColor.WHITE);
                bossBar.setProgress(0.0f);
                bossBar.setName(Component.literal("🔤 LETTER WIPE • PAUSED (/letterwipe on)")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
                return;
            }
            LetterWipeCycle activeSweep = null;
            for (LetterWipeCycle c : cycles.values()) {
                if (c.isBusy()) {
                    activeSweep = c;
                    break;
                }
            }
            if (activeSweep != null) {
                bossBar.setColor(BossEvent.BossBarColor.RED);
                bossBar.setProgress(1.0f);
                String phaseLabel = switch (activeSweep.getPhase()) {
                    case START_DELAY -> "2s WARNING!";
                    case SWEEP_DOWN -> "WIPING DOWN (Y=" + activeSweep.getCurrentY() + ")";
                    case BOTTOM_PAUSE -> "HOLD ON!";
                    case SWEEP_UP -> "RESTORING (Y=" + activeSweep.getCurrentY() + ")";
                    default -> "";
                };
                bossBar.setName(Component.literal("⚠ LETTER: " + activeSweep.getLetter() + "  •  " + phaseLabel)
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            } else {
                int maxTicks = Math.max(1, intervalSeconds * 20);
                int remaining = sharedLetter ? sharedLetterTimer : cycles.values().stream()
                        .mapToInt(LetterWipeCycle::getLetterTimer).min().orElse(maxTicks);
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, remaining / (float) maxTicks)));
                bossBar.setName(Component.literal("🔤 LETTER WIPE • Next Letter in " + ((remaining + 19) / 20) + "s")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        if (state == State.WAITING) {
            int req = BedWarsSession.requiredReadyCount(participants.size());
            lines.add("§eReady: §f" + readyPlayers.size() + "/" + req);
            lines.add("§bInterval: §fEvery " + intervalSeconds + "s");
            lines.add("§6Letters: §f" + (sharedLetter ? "Shared (Synced)" : "Per-Player"));
            lines.add("§7PvP: " + (pvpEnabled ? "§cON" : "§aOFF") + " §7• KeepInv: " + (keepInventory ? "§aON" : "§cOFF"));
        } else {
            LetterWipeCycle c = cycles.get(viewer.getUUID());
            if (c != null && c.isBusy()) {
                lines.add("§c⚠ SAFE LETTER: §e§l" + c.getLetter());
                lines.add("§7Phase: §f" + c.getPhase().name().replace('_', ' '));
            } else {
                int rem = sharedLetter ? sharedLetterTimer : (c != null ? c.getLetterTimer() : intervalSeconds * 20);
                lines.add("§eNext Wipe: §f" + (wipesEnabled ? ((rem + 19) / 20) + "s" : "PAUSED"));
                lines.add("§7Last Letter: §6" + (c != null && c.getWipesCompleted() > 0 ? c.getLetter() : (sharedLetter && elapsedMatchTicks > intervalSeconds * 20 ? lastSharedLetter : "-")));
            }
            int wipes = c != null ? c.getWipesCompleted() : 0;
            lines.add("§aWipes Survived: §f" + wipes);
            lines.add("§7Time: §f" + formatDuration(elapsedMatchTicks / 20) + " §8| §7Seed: §a" + shortSeed(activeSeed));
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "Letter Wipe",
                state == State.WAITING ? "LOBBY" : (dragonDefeated ? "VICTORY" : "SURVIVAL"),
                lines
        );
    }

    private static String shortSeed(long seed) {
        String s = String.valueOf(seed);
        return s.length() > 8 ? s.substring(0, 8) + "…" : s;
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
