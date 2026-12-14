package io.github.landrcy.finlandia.gungame;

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
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Gun Game</b> on <b>Timberbasin Hollow</b> featuring 10 custom 3D weapons &amp; 16 custom {@code .ogg} sound effects!
 * <ol>
 *   <li>SA-35 Hi-Power 9mm -&gt; 2. Desert Eagle .429 DE -&gt; 3. M16A2 5.56mm Rifle -&gt; 4. Barrett M82A1 .50 BMG</li>
 *   <li>5. Electromagnetic Railgun -&gt; 6. Tactical Compound Bow</li>
 *   <li>7. Honjo Katana -&gt; 8. Energy Plasma Sword -&gt; 9. Obsidian Greatsword -&gt; 10. Gravity Hammer (Final Kill!)</li>
 * </ol>
 */
public final class GunGame implements FinlandiaGame {

    public static final String ITEM_READY = "gg_ready";
    public static final String ITEM_MODE_CYCLE = "gg_mode_cycle";
    public static final String ITEM_KILLS_CYCLE = "gg_kills_cycle";

    public enum State {
        LOBBY,
        COUNTDOWN,
        PLAYING,
        VICTORY
    }

    public enum GameMode {
        FULL_ARSENAL("Full Arsenal (10 Guns)", "SA-35 -> Deagle -> M16 -> Barrett -> Railgun -> Bow -> Melee -> Hammer"),
        FIREARMS_ONLY("Firearms Ladder (5 Guns)", "SA-35 -> Deagle -> M16A2 -> Barrett .50 -> Railgun"),
        MELEE_BRAWL("Melee Ladder (4 Blades)", "Katana -> Plasma Sword -> Greatsword -> Gravity Hammer"),
        PISTOL_FFA("SA-35 Pistol FFA", "SA-35 Hi-Power 9mm Only"),
        DEAGLE_FFA("Deagle .429 FFA", "Desert Eagle .429 DE Only"),
        M16_FFA("M16A2 Rifle FFA", "M16A2 5.56mm Rifle Only"),
        BARRETT_FFA("Barrett .50 FFA", "Barrett M82A1 .50 BMG Sniper Only"),
        RAILGUN_FFA("Railgun FFA", "Electromagnetic Railgun Only");

        public final String displayName;
        public final String summary;

        GameMode(String displayName, String summary) {
            this.displayName = displayName;
            this.summary = summary;
        }

        public boolean isLadder() {
            return this == FULL_ARSENAL || this == FIREARMS_ONLY || this == MELEE_BRAWL;
        }
    }

    private static final int[] KILLS_PER_TIER_OPTIONS = {1, 2, 3};
    private static final int[] FFA_KILLS_TO_WIN_OPTIONS = {10, 15, 20};
    private static final int COUNTDOWN_TICKS = 3 * 20;
    private static final int VICTORY_TICKS = 4 * 20;
    private static final int SPAWN_PROTECTION_TICKS = 40;
    private static final float KILL_HEAL_AMOUNT = 4.0f;

    private record PendingShot(UUID shooterId, boolean headshot, String weaponLabel, long tick) {}

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> readyPlayers = new LinkedHashSet<>();
    private final Map<UUID, Integer> kills = new LinkedHashMap<>();
    private final Map<UUID, Integer> deaths = new HashMap<>();
    private final Map<UUID, Integer> headshots = new HashMap<>();
    private final Map<UUID, Integer> killstreaks = new HashMap<>();
    private final Map<UUID, String> knownNames = new HashMap<>();
    private final Map<UUID, Long> spawnProtectedUntil = new HashMap<>();
    private final Map<UUID, PendingShot> lastHitBy = new HashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("🔫 GUN GAME • Timberbasin Hollow 🔫").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private State state = State.LOBBY;
    private GameMode gameMode = GameMode.FULL_ARSENAL;
    private List<Item> matchLadder = List.of();
    private final java.util.Random ladderRng = new java.util.Random();
    private boolean arenaBuilt = false;
    private int killsOptionIndex = 0; // Default: 1 kill/weapon (= 10 kills across 10-weapon Full Arsenal!)
    private int phaseTicksRemaining = 0;
    private long tickCount = 0L;
    private UUID winnerId = null;
    private String winnerName = "";

    public GunGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    @Override
    public String id() {
        return "gungame";
    }

    @Override
    public String displayName() {
        return "Gun Game";
    }

    @Override
    public String shortDescription() {
        return "Randomized 10-Weapon FPS Gun Game with Real Bullets & ADS on Timberbasin Hollow!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Map: Timberbasin Hollow (75×75 Mountain Valley)",
                "10 Unique Weapons • Real Physical Bullets • Real Recorded SFX",
                "Randomized Order Every Match • LMB Shoot | RMB ADS | R Reload",
                "Mode: " + gameMode.displayName + " • Target: " + getKillsToWin() + " Kills"
        );
    }

    @Override
    public Item menuIcon() {
        return FinlandiaItems.SA35_PISTOL != null ? FinlandiaItems.SA35_PISTOL : Items.CROSSBOW;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public List<Item> getBaseLadderForMode(GameMode mode) {
        return switch (mode) {
            case FULL_ARSENAL -> FinlandiaItems.getFullArsenalLadder();
            case FIREARMS_ONLY -> FinlandiaItems.getFirearmsLadder();
            case MELEE_BRAWL -> FinlandiaItems.getMeleeLadder();
            case PISTOL_FFA -> List.of(FinlandiaItems.SA35_PISTOL);
            case DEAGLE_FFA -> List.of(FinlandiaItems.DESERT_EAGLE_429);
            case M16_FFA -> List.of(FinlandiaItems.M16A2_RIFLE);
            case BARRETT_FFA -> List.of(FinlandiaItems.BARRETT_M82A1);
            case RAILGUN_FFA -> List.of(FinlandiaItems.RAILGUN);
        };
    }

    /** Shuffles a fresh randomized weapon progression ladder for the upcoming match! */
    public List<Item> rollRandomizedMatchLadder() {
        List<Item> pool = new ArrayList<>(getBaseLadderForMode(gameMode));
        if (gameMode.isLadder() && pool.size() > 1) {
            java.util.Collections.shuffle(pool, ladderRng);
        }
        this.matchLadder = List.copyOf(pool);
        return this.matchLadder;
    }

    public List<Item> getActiveLadder() {
        if (!matchLadder.isEmpty() && state != State.LOBBY) {
            return matchLadder;
        }
        return getBaseLadderForMode(gameMode);
    }

    public int getKillsPerTier() {
        return KILLS_PER_TIER_OPTIONS[killsOptionIndex];
    }

    public int getKillsToWin() {
        if (gameMode.isLadder()) {
            return getActiveLadder().size() * getKillsPerTier();
        }
        return FFA_KILLS_TO_WIN_OPTIONS[killsOptionIndex];
    }

    public State getState() {
        return state;
    }

    public int getKills(UUID uuid) {
        return kills.getOrDefault(uuid, 0);
    }

    public int getTierIndexForKills(int playerKills) {
        List<Item> ladder = getActiveLadder();
        int idx = Math.max(0, playerKills) / Math.max(1, getKillsPerTier());
        return Math.min(ladder.size() - 1, idx);
    }

    public Item getWeaponForPlayer(UUID playerId) {
        List<Item> ladder = getActiveLadder();
        if (gameMode.isLadder()) {
            return ladder.get(getTierIndexForKills(kills.getOrDefault(playerId, 0)));
        }
        return ladder.get(0);
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case LOBBY -> "LOBBY (" + participants.size() + "P)";
            case COUNTDOWN -> "STARTING";
            case PLAYING -> gameMode.displayName.toUpperCase(Locale.ROOT) + " (" + participants.size() + "P)";
            case VICTORY -> "VICTORY";
        };
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state == State.COUNTDOWN || state == State.PLAYING || state == State.VICTORY;
    }

    public boolean canPlayerShoot(ServerPlayer player) {
        if (state != State.PLAYING) {
            return false;
        }
        spawnProtectedUntil.remove(player.getUUID());
        return true;
    }

    public void notePendingShot(UUID shooterId, UUID victimId, boolean headshot, String weaponLabel) {
        if (participants.contains(shooterId) && participants.contains(victimId)) {
            lastHitBy.put(victimId, new PendingShot(shooterId, headshot, weaponLabel, tickCount));
        }
    }

    private ServerLevel getLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.GUN_GAME_DIMENSION);
    }

    private void ensureArenaBuilt(MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (!arenaBuilt) {
            GunGameArenaBuilder.buildInLevel(level);
            arenaBuilt = true;
        }
        if (state == State.LOBBY) {
            GunGameArenaBuilder.buildWaitingLobby(level);
        }
    }

    private void teleportToSkyLobby(ServerPlayer player, MinecraftServer server) {
        ServerLevel level = getLevel(server);
        if (level == null) return;
        Vec3 pos = GunGameArenaBuilder.LOBBY_SPAWN;
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), 0.0f, 0.0f, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0f;
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        UUID id = player.getUUID();
        ensureArenaBuilt(server);

        if (!participants.contains(id)) {
            sharedStates.captureIfAbsent(player);
            participants.add(id);
            knownNames.put(id, player.getName().getString());
            kills.putIfAbsent(id, 0);
            deaths.putIfAbsent(id, 0);
            headshots.putIfAbsent(id, 0);
            killstreaks.putIfAbsent(id, 0);
            bossBar.addPlayer(player);
        }

        if (state == State.PLAYING) {
            spawnIntoCombat(player, server);
            player.sendSystemMessage(Component.literal("🔫 Joined ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Gun Game • " + gameMode.displayName).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" — First to " + getKillsToWin() + " kills wins!").withStyle(ChatFormatting.GRAY)));
        } else {
            teleportToSkyLobby(player, server);
            giveLobbyKit(player);
            broadcast(server, Component.literal("🔫 " + player.getName().getString() + " joined Gun Game! (" + participants.size() + "P)")
                    .withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("🔫 Mode: " + gameMode.displayName + " — Click Ready Up or /ready!")
                    .withStyle(ChatFormatting.AQUA));
        }
        return true;
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        UUID id = player.getUUID();
        if (!participants.remove(id)) {
            return;
        }
        readyPlayers.remove(id);
        spawnProtectedUntil.remove(id);
        lastHitBy.remove(id);
        bossBar.removePlayer(player);

        if (!silent) {
            sharedStates.restore(player, server);
            broadcast(server, Component.literal("🔫 " + player.getName().getString() + " left Gun Game.")
                    .withStyle(ChatFormatting.GRAY));
        }

        if (participants.isEmpty()) {
            resetToIdle(server);
        }
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        UUID id = player.getUUID();
        participants.remove(id);
        readyPlayers.remove(id);
        spawnProtectedUntil.remove(id);
        lastHitBy.remove(id);
        bossBar.removePlayer(player);
        if (participants.isEmpty()) {
            resetToIdle(server);
        }
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        if (state == State.PLAYING || state == State.COUNTDOWN) {
            starter.sendSystemMessage(Component.literal("Gun Game is already running!").withStyle(ChatFormatting.YELLOW));
            return false;
        }
        if (participants.isEmpty()) {
            return false;
        }
        toggleReadyOrStart(starter, server, true);
        return true;
    }

    public boolean toggleReady(ServerPlayer player, MinecraftServer server) {
        if (state != State.LOBBY || !participants.contains(player.getUUID())) {
            return false;
        }
        toggleReadyOrStart(player, server, false);
        return true;
    }

    public boolean setGameModeByName(String raw, ServerPlayer caller) {
        if (state != State.LOBBY) {
            if (caller != null) {
                caller.sendSystemMessage(Component.literal("Mode can only be changed in the Gun Game lobby.").withStyle(ChatFormatting.RED));
            }
            return false;
        }
        String key = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        GameMode next = switch (key) {
            case "full", "arsenal", "ladder", "all", "gungame" -> GameMode.FULL_ARSENAL;
            case "firearms", "guns", "guns_only" -> GameMode.FIREARMS_ONLY;
            case "melee", "blades", "swords" -> GameMode.MELEE_BRAWL;
            case "pistol", "sa35" -> GameMode.PISTOL_FFA;
            case "deagle", "deserteagle", "429" -> GameMode.DEAGLE_FFA;
            case "m16", "m16a2", "rifle" -> GameMode.M16_FFA;
            case "barrett", "sniper", "m82", "50cal" -> GameMode.BARRETT_FFA;
            case "railgun", "rail" -> GameMode.RAILGUN_FFA;
            default -> null;
        };
        if (next == null) {
            return false;
        }
        gameMode = next;
        MinecraftServer server = caller != null ? caller.level().getServer() : null;
        if (server != null) {
            broadcast(server, Component.literal("🔫 Gun Game Mode set to ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(gameMode.displayName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" (" + gameMode.summary + ")").withStyle(ChatFormatting.GRAY)));
            refreshLobbyKits(server);
        }
        return true;
    }

    public void cycleGameMode(ServerPlayer player) {
        if (state != State.LOBBY) {
            player.sendSystemMessage(Component.literal("Mode can only be changed in the lobby.").withStyle(ChatFormatting.RED));
            return;
        }
        GameMode[] all = GameMode.values();
        gameMode = all[(gameMode.ordinal() + 1) % all.length];
        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.25f);
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            broadcast(server, Component.literal("🔫 Gun Game Mode: ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(gameMode.displayName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" — " + gameMode.summary).withStyle(ChatFormatting.GRAY)));
            refreshLobbyKits(server);
        }
    }

    public void setKillsToWinOption(int value) {
        int[] arr = gameMode.isLadder() ? KILLS_PER_TIER_OPTIONS : FFA_KILLS_TO_WIN_OPTIONS;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == value) {
                killsOptionIndex = i;
                return;
            }
        }
    }

    private void refreshLobbyKits(MinecraftServer server) {
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                giveLobbyKit(sp);
            }
        }
    }

    private void toggleReadyOrStart(ServerPlayer player, MinecraftServer server, boolean forceStartIfReady) {
        if (state != State.LOBBY) {
            return;
        }
        UUID id = player.getUUID();
        if (forceStartIfReady) {
            readyPlayers.add(id);
            beginCountdown(server);
            return;
        }

        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id);
            player.sendSystemMessage(Component.literal("✖ Unreadied (" + readyPlayers.size() + "/" + participants.size() + ")")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            readyPlayers.add(id);
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
            broadcast(server, Component.literal("✔ " + player.getName().getString() + " is READY! ("
                    + readyPlayers.size() + "/" + participants.size() + ")").withStyle(ChatFormatting.GREEN));
        }
        giveLobbyKit(player);

        if (!participants.isEmpty() && readyPlayers.size() * 2 > participants.size()) {
            readyPlayers.addAll(participants);
            beginCountdown(server);
        }
    }

    private void beginCountdown(MinecraftServer server) {
        ensureArenaBuilt(server);
        state = State.COUNTDOWN;
        phaseTicksRemaining = COUNTDOWN_TICKS;
        winnerId = null;
        winnerName = "";
        kills.clear();
        deaths.clear();
        headshots.clear();
        killstreaks.clear();
        spawnProtectedUntil.clear();
        lastHitBy.clear();
        List<Item> rolled = rollRandomizedMatchLadder();

        GunGameArenaBuilder.clearWaitingLobby(getLevel(server));
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        int idx = 0;
        for (UUID id : participants) {
            kills.put(id, 0);
            deaths.put(id, 0);
            headshots.put(id, 0);
            killstreaks.put(id, 0);
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                teleportToSpawnIndex(sp, server, idx % spawns.size());
                sp.setGameMode(GameType.ADVENTURE);
                sp.getInventory().clearContent();
                sp.setHealth(sp.getMaxHealth());
                sp.getFoodData().setFoodLevel(20);
                sp.getFoodData().setSaturation(20.0f);
                sp.removeAllEffects();
            }
            idx++;
        }

        broadcast(server, Component.literal("🔫 GUN GAME (" + gameMode.displayName + ") starting on Timberbasin Hollow! First to "
                + getKillsToWin() + " kills wins!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (gameMode.isLadder() && rolled.size() > 1) {
            String orderPreview = rolled.stream()
                    .map(FinlandiaItems::getWeaponShortLabel)
                    .collect(java.util.stream.Collectors.joining(" → "));
            broadcast(server, Component.literal("🎲 Randomized Order: ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal(orderPreview).withStyle(ChatFormatting.WHITE)));
        }
    }

    private void beginPlaying(MinecraftServer server) {
        state = State.PLAYING;
        phaseTicksRemaining = 0;
        if (matchLadder.isEmpty()) {
            rollRandomizedMatchLadder();
        }
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        List<Item> ladder = getActiveLadder();
        String firstWeapon = FinlandiaItems.getWeaponShortLabel(ladder.get(0));
        int idx = 0;
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                teleportToSpawnIndex(sp, server, idx % spawns.size());
                equipCombatLoadout(sp);
                spawnProtectedUntil.put(id, tickCount + SPAWN_PROTECTION_TICKS);
                SoundHelper.play(sp, SoundEvents.ENDER_DRAGON_GROWL, 0.35f, 1.7f);
                SoundHelper.sendTitle(sp,
                        Component.literal("🔫 " + gameMode.displayName.toUpperCase(Locale.ROOT) + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal(gameMode.isLadder()
                                ? "Tier 1/" + ladder.size() + ": " + firstWeapon + " • LMB Shoot | RMB ADS | R Reload"
                                : "LMB Shoot | RMB ADS | R Reload • First to " + getKillsToWin() + " kills!").withStyle(ChatFormatting.YELLOW),
                        5, 42, 10);
            }
            idx++;
        }
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (state != State.LOBBY) {
            player.sendSystemMessage(Component.literal("Match settings can only be changed in the lobby.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        killsOptionIndex = (killsOptionIndex + 1) % KILLS_PER_TIER_OPTIONS.length;
        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.3f);
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            String desc = gameMode.isLadder()
                    ? getKillsPerTier() + " Kill(s)/Weapon (" + getKillsToWin() + " Total)"
                    : getKillsToWin() + " Kills to Win";
            broadcast(server, Component.literal("⚙ Gun Game Target set to ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(desc).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            refreshLobbyKits(server);
        }
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID id : new ArrayList<>(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                bossBar.removePlayer(sp);
                sharedStates.restore(sp, server);
            }
        }
        resetToIdle(server);
    }

    private void resetToIdle(MinecraftServer server) {
        participants.clear();
        readyPlayers.clear();
        kills.clear();
        deaths.clear();
        headshots.clear();
        killstreaks.clear();
        spawnProtectedUntil.clear();
        lastHitBy.clear();
        bossBar.removeAllPlayers();
        state = State.LOBBY;
        phaseTicksRemaining = 0;
        winnerId = null;
        winnerName = "";
    }

    private void returnAllToLobby(MinecraftServer server) {
        state = State.LOBBY;
        readyPlayers.clear();
        spawnProtectedUntil.clear();
        lastHitBy.clear();
        phaseTicksRemaining = 0;
        GunGameArenaBuilder.buildWaitingLobby(getLevel(server));
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                teleportToSkyLobby(sp, server);
                giveLobbyKit(sp);
            }
        }
    }

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        if (participants.isEmpty()) {
            return;
        }

        participants.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (participants.isEmpty()) {
            resetToIdle(server);
            return;
        }

        ServerLevel level = getLevel(server);
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) {
                continue;
            }
            sp.getFoodData().setFoodLevel(20);
            sp.getFoodData().setSaturation(20.0f);
            sp.clearFire();

            if (sp.level() == level) {
                double horizDist = Math.hypot(sp.getX(), sp.getZ());
                if (state == State.LOBBY) {
                    if (sp.getY() < GunGameArenaBuilder.LOBBY_Y - 6 || horizDist > 26.0) {
                        teleportToSkyLobby(sp, server);
                    }
                } else if (sp.getY() < GunGameArenaBuilder.ORIGIN_Y + 5 || horizDist > GunGameArenaBuilder.RADIUS + 5) {
                    if (state == State.PLAYING) {
                        spawnIntoCombat(sp, server);
                    } else {
                        teleportToSpawnIndex(sp, server, 0);
                    }
                }
            }
        }

        switch (state) {
            case LOBBY -> updateLobbyBossBar();
            case COUNTDOWN -> {
                if (phaseTicksRemaining % 20 == 0 && phaseTicksRemaining > 0) {
                    int sec = phaseTicksRemaining / 20;
                    for (UUID id : participants) {
                        ServerPlayer sp = server.getPlayerList().getPlayer(id);
                        if (sp != null) {
                            SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 1.0f + (3 - sec) * 0.2f);
                            SoundHelper.sendTitle(sp,
                                    Component.literal(String.valueOf(sec)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                                    Component.literal("Timberbasin Hollow • " + gameMode.displayName).withStyle(ChatFormatting.YELLOW),
                                    2, 16, 4);
                        }
                    }
                }
                bossBar.setName(Component.literal("🔫 GUN GAME starting in " + Math.max(1, (phaseTicksRemaining + 19) / 20) + "s...")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) COUNTDOWN_TICKS)));
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    beginPlaying(server);
                }
            }
            case PLAYING -> updatePlayingBossBar();
            case VICTORY -> {
                if (phaseTicksRemaining % 15 == 0 && winnerId != null) {
                    ServerPlayer champ = server.getPlayerList().getPlayer(winnerId);
                    if (champ != null && champ.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.FIREWORK, champ.getX(), champ.getY() + 2.2, champ.getZ(),
                                18, 0.9, 0.7, 0.9, 0.14);
                    }
                }
                bossBar.setName(Component.literal("🏆 " + winnerName + " WINS GUN GAME! 🏆")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) VICTORY_TICKS)));
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    returnAllToLobby(server);
                }
            }
        }
    }

    private void updateLobbyBossBar() {
        bossBar.setName(Component.literal("🔫 GUN GAME • " + gameMode.displayName + " • Ready: "
                + readyPlayers.size() + "/" + participants.size() + " • Target: " + getKillsToWin() + " Kills")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(participants.isEmpty() ? 0.0f : Math.min(1.0f, readyPlayers.size() / (float) participants.size()));
    }

    private void updatePlayingBossBar() {
        UUID leader = getLeaderId();
        int topKills = leader != null ? kills.getOrDefault(leader, 0) : 0;
        String leaderName = leader != null ? knownNames.getOrDefault(leader, "Player") : "None";
        String leaderGun = leader != null ? FinlandiaItems.getWeaponShortLabel(getWeaponForPlayer(leader)) : "SA-35";
        bossBar.setName(Component.literal("🔫 " + gameMode.displayName.toUpperCase(Locale.ROOT)
                + " • Leader: " + leaderName + " [" + leaderGun + "] (" + topKills + "/" + getKillsToWin() + ")")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(Math.min(1.0f, topKills / (float) Math.max(1, getKillsToWin())));
    }

    private UUID getLeaderId() {
        return participants.stream()
                .max(Comparator.comparingInt(id -> kills.getOrDefault(id, 0)))
                .orElse(null);
    }

    // -------------------------------------------------------------------------
    // Combat, Progression, Respawn & Scoring
    // -------------------------------------------------------------------------

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.PLAYING) {
            return false;
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)
                || source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)
                || source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING)) {
            return false;
        }
        Long protUntil = spawnProtectedUntil.get(victim.getUUID());
        if (protUntil != null && tickCount < protUntil) {
            if (source.getEntity() instanceof ServerPlayer attacker) {
                SoundHelper.sendActionBar(attacker, Component.literal("⛨ Spawn Protected!")
                        .withStyle(ChatFormatting.AQUA));
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.PLAYING) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }

        MinecraftServer server = victim.level().getServer();
        if (server == null) {
            return false;
        }

        UUID victimId = victim.getUUID();
        deaths.merge(victimId, 1, Integer::sum);
        killstreaks.put(victimId, 0);

        UUID killerId = null;
        boolean headshot = false;
        String weaponLabel = "Weapon";
        PendingShot shot = lastHitBy.remove(victimId);
        if (shot != null && (tickCount - shot.tick) <= 60L && !shot.shooterId.equals(victimId)) {
            killerId = shot.shooterId;
            headshot = shot.headshot;
            weaponLabel = shot.weaponLabel;
        } else if (source.getEntity() instanceof ServerPlayer attacker && !attacker.getUUID().equals(victimId)) {
            killerId = attacker.getUUID();
            weaponLabel = FinlandiaItems.getWeaponShortLabel(getWeaponForPlayer(killerId));
        }

        if (victim.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.1, victim.getZ(),
                    16, 0.35, 0.55, 0.35, 0.12);
            sl.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY() + 1.0, victim.getZ(),
                    10, 0.3, 0.4, 0.3, 0.04);
        }

        ServerPlayer killer = killerId != null ? server.getPlayerList().getPlayer(killerId) : null;
        if (killer != null) {
            int oldTier = getTierIndexForKills(kills.getOrDefault(killerId, 0));
            int newKills = kills.merge(killerId, 1, Integer::sum);
            int streak = killstreaks.merge(killerId, 1, Integer::sum);
            if (headshot) {
                headshots.merge(killerId, 1, Integer::sum);
            }

            killer.setHealth(Math.min(killer.getMaxHealth(), killer.getHealth() + KILL_HEAL_AMOUNT));
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, headshot ? 1.95f : 1.5f);

            String hsTag = headshot ? " ✦ HEADSHOT" : "";
            broadcast(server, Component.literal("🔫 ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" [" + weaponLabel + hsTag + "] ").withStyle(headshot ? ChatFormatting.RED : ChatFormatting.GRAY))
                    .append(Component.literal(victim.getName().getString()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + newKills + "/" + getKillsToWin() + ")").withStyle(ChatFormatting.AQUA)));

            if (streak == 3 || streak == 5 || streak == 8 || streak == 10) {
                String label = streak == 3 ? "TRIPLE KILL" : (streak == 5 ? "UNSTOPPABLE" : (streak == 8 ? "RAMPAGE" : "GODLIKE"));
                broadcast(server, Component.literal("🔥 " + killer.getName().getString() + " is on a " + streak + "x " + label + "!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }

            if (newKills >= getKillsToWin()) {
                triggerVictory(killer, server);
                victim.setHealth(victim.getMaxHealth());
                return false;
            }

            int newTier = getTierIndexForKills(newKills);
            if (gameMode.isLadder() && newTier > oldTier) {
                promoteWeapon(killer, newTier, server);
            } else {
                topUpCurrentGunAmmo(killer);
            }
        }

        spawnIntoCombat(victim, server);
        SoundHelper.sendTitle(victim,
                Component.literal("ELIMINATED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                killer != null
                        ? Component.literal("by " + killer.getName().getString() + " [" + weaponLabel + "]"
                                + (headshot ? " (Headshot!)" : "")).withStyle(ChatFormatting.GRAY)
                        : Component.literal("Respawning...").withStyle(ChatFormatting.GRAY),
                2, 22, 6);
        return false;
    }

    public void promoteWeapon(ServerPlayer player, int newTierIndex, MinecraftServer server) {
        List<Item> ladder = getActiveLadder();
        int clamped = Math.max(0, Math.min(ladder.size() - 1, newTierIndex));
        Item nextWeapon = ladder.get(clamped);
        String label = FinlandiaItems.getWeaponShortLabel(nextWeapon);

        player.getInventory().setItem(0, FinlandiaItems.createWeaponStack(nextWeapon));
        player.getInventory().setSelectedSlot(0);
        clearWeaponCooldowns(player);
        player.containerMenu.broadcastChanges();

        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.85f, 1.3f);
        boolean isFinal = (clamped == ladder.size() - 1);
        SoundHelper.sendTitle(player,
                Component.literal(isFinal ? "⚡ FINAL TIER!" : "⬆ TIER " + (clamped + 1) + "/" + ladder.size())
                        .withStyle(isFinal ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal(label + " Unlocked!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                3, 30, 8);
        broadcast(server, Component.literal((isFinal ? "⚡ " : "⬆ ") + player.getName().getString() + " reached Tier "
                + (clamped + 1) + "/" + ladder.size() + ": ")
                .withStyle(isFinal ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA)
                .append(Component.literal(label).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
    }

    private void topUpCurrentGunAmmo(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof FinlandiaGunItem gun) {
                int bonus = Math.max(2, gun.getMaxAmmo() / 3);
                gun.setAmmo(st, Math.min(gun.getMaxAmmo(), gun.getAmmo(st) + bonus));
                break;
            }
        }
    }

    private void clearWeaponCooldowns(ServerPlayer player) {
        player.getCooldowns().removeCooldown(FinlandiaItems.SA35_PISTOL_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.DESERT_EAGLE_429_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.M16A2_RIFLE_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.BARRETT_M82A1_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.RAILGUN_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.COMPOUND_BOW_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.KATANA_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.PLASMA_SWORD_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.GREATSWORD_ID);
        player.getCooldowns().removeCooldown(FinlandiaItems.GRAVITY_HAMMER_ID);
    }

    private void triggerVictory(ServerPlayer champion, MinecraftServer server) {
        state = State.VICTORY;
        phaseTicksRemaining = VICTORY_TICKS;
        winnerId = champion.getUUID();
        winnerName = champion.getName().getString();

        List<UUID> ranked = new ArrayList<>(participants);
        ranked.sort(Comparator.comparingInt((UUID id) -> kills.getOrDefault(id, 0)).reversed());

        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("🏆 " + winnerName + " WINS GUN GAME! 🏆").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < Math.min(3, ranked.size()); i++) {
            UUID rid = ranked.get(i);
            String medal = i == 0 ? "🥇" : (i == 1 ? "🥈" : "🥉");
            broadcast(server, Component.literal(medal + " " + knownNames.getOrDefault(rid, "Player")
                    + " — " + kills.getOrDefault(rid, 0) + " Kills • "
                    + deaths.getOrDefault(rid, 0) + " Deaths • "
                    + headshots.getOrDefault(rid, 0) + " Headshots")
                    .withStyle(i == 0 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        }
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));

        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
                SoundHelper.sendTitle(sp,
                        Component.literal("🏆 " + winnerName + " WINS!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("Timberbasin Hollow • " + gameMode.displayName).withStyle(ChatFormatting.YELLOW),
                        5, 60, 15);
            }
        }
    }

    private void spawnIntoCombat(ServerPlayer player, MinecraftServer server) {
        GunGameArenaBuilder.SpawnPoint best = pickFarthestSpawn(player.getUUID(), server);
        teleportToSpawn(player, server, best);
        equipCombatLoadout(player);
        spawnProtectedUntil.put(player.getUUID(), tickCount + SPAWN_PROTECTION_TICKS);
    }

    private GunGameArenaBuilder.SpawnPoint pickFarthestSpawn(UUID playerId, MinecraftServer server) {
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        List<Vec3> enemyPositions = new ArrayList<>();
        for (UUID otherId : participants) {
            if (otherId.equals(playerId)) {
                continue;
            }
            ServerPlayer other = server.getPlayerList().getPlayer(otherId);
            if (other != null) {
                enemyPositions.add(other.position());
            }
        }
        if (enemyPositions.isEmpty()) {
            return spawns.get((int) (Math.abs(tickCount) % spawns.size()));
        }

        GunGameArenaBuilder.SpawnPoint best = spawns.get(0);
        double bestMinDistSq = -1.0;
        for (GunGameArenaBuilder.SpawnPoint sp : spawns) {
            Vec3 pos = sp.worldPos();
            double minDistSq = Double.MAX_VALUE;
            for (Vec3 ep : enemyPositions) {
                minDistSq = Math.min(minDistSq, pos.distanceToSqr(ep));
            }
            if (minDistSq > bestMinDistSq) {
                bestMinDistSq = minDistSq;
                best = sp;
            }
        }
        return best;
    }

    private void teleportToSpawnIndex(ServerPlayer player, MinecraftServer server, int index) {
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        teleportToSpawn(player, server, spawns.get(Math.floorMod(index, spawns.size())));
    }

    private void teleportToSpawn(ServerPlayer player, MinecraftServer server, GunGameArenaBuilder.SpawnPoint sp) {
        ServerLevel level = getLevel(server);
        Vec3 pos = sp.worldPos();
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), sp.facingCenterYaw(), 0.0f, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0f;
    }

    private void equipCombatLoadout(ServerPlayer player) {
        PlayerStateStore.resetPlayerAttributes(player);
        player.setGameMode(GameType.ADVENTURE);
        player.getInventory().clearContent();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0f);
        player.removeAllEffects();
        player.clearFire();

        Item weapon = getWeaponForPlayer(player.getUUID());
        player.getInventory().setItem(0, FinlandiaItems.createWeaponStack(weapon));
        player.getInventory().setSelectedSlot(0);
        clearWeaponCooldowns(player);
        player.containerMenu.broadcastChanges();
    }

    private void giveLobbyKit(ServerPlayer player) {
        player.setGameMode(GameType.ADVENTURE);
        player.getInventory().clearContent();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0f);
        player.removeAllEffects();

        boolean ready = readyPlayers.contains(player.getUUID());
        ItemStack readyBtn = HubItems.tagged(
                ready ? Items.DYE.lime() : Items.NETHER_STAR,
                ITEM_READY,
                Component.literal(ready ? "✔ READY! (Click to Unready)" : "★ Ready Up / Start Match")
                        .withStyle(s -> s.withItalic(false).withColor(ready ? ChatFormatting.GREEN : ChatFormatting.GOLD).withBold(true)),
                List.of(Component.literal("Auto-starts when >50% of players are ready!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
        player.getInventory().setItem(0, readyBtn);

        ItemStack modeBtn = HubItems.tagged(
                FinlandiaItems.RAILGUN != null ? FinlandiaItems.RAILGUN : Items.CROSSBOW,
                ITEM_MODE_CYCLE,
                Component.literal("🔫 Mode: " + gameMode.displayName + " (Click to Cycle)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)),
                List.of(
                        Component.literal(gameMode.summary).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Cycles: 10-Weapon Full Arsenal, 5-Gun Firearms, Melee Brawl, or Single-Gun FFA")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        player.getInventory().setItem(2, modeBtn);

        String targetLabel = gameMode.isLadder()
                ? getKillsPerTier() + " Kill(s)/Tier (" + getKillsToWin() + " Total)"
                : getKillsToWin() + " Kills";
        ItemStack configBtn = HubItems.tagged(
                Items.COMPARATOR,
                ITEM_KILLS_CYCLE,
                Component.literal("⚙ Target: " + targetLabel + " (Click to Cycle)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(Component.literal("Cycles kills per weapon (1/2/3) or FFA target (10/15/20).")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
        player.getInventory().setItem(4, configBtn);

        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    // -------------------------------------------------------------------------
    // Interactions & Protection
    // -------------------------------------------------------------------------

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String tag = HubItems.getItemId(stack);
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return InteractionResult.PASS;
        }
        if (ITEM_READY.equals(tag)) {
            toggleReadyOrStart(player, server, false);
            return InteractionResult.SUCCESS;
        }
        if (ITEM_MODE_CYCLE.equals(tag)) {
            cycleGameMode(player);
            return InteractionResult.SUCCESS;
        }
        if (ITEM_KILLS_CYCLE.equals(tag)) {
            openLobbyConfig(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (FinlandiaGunItem.isGun(stack) || FinlandiaMeleeWeaponItem.isCustomMelee(stack)) {
            if (state == State.PLAYING && player.level() instanceof ServerLevel sl) {
                return stack.getItem().use(sl, player, hand);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        if (state != State.PLAYING) {
            return InteractionResult.FAIL;
        }
        // Allow melee strikes when wielding a custom Gun Game melee weapon (Katana, Plasma Sword, Greatsword, Gravity Hammer)!
        ItemStack held = player.getMainHandItem();
        if (FinlandiaMeleeWeaponItem.isCustomMelee(held)) {
            spawnProtectedUntil.remove(player.getUUID());
            if (target instanceof ServerPlayer victimSp) {
                String lbl = ((FinlandiaMeleeWeaponItem) held.getItem()).getShortLabel();
                notePendingShot(player.getUUID(), victimSp.getUUID(), false, lbl);
            }
            return InteractionResult.PASS;
        }
        // Disallow bare-fist/gun melee punching during firearm tiers
        if (target instanceof ServerPlayer) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return false;
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        lines.add("§6Map: §fTimberbasin Hollow");
        lines.add("§eMode: §f" + gameMode.displayName);
        if (state == State.LOBBY) {
            lines.add("§bTarget: §f" + getKillsToWin() + " Kills");
            lines.add("§7Players: §e" + participants.size() + " §7• Ready: §a" + readyPlayers.size() + "/" + participants.size());
            lines.add("§7Auto-Start at >50% Ready");
        } else {
            int myKills = kills.getOrDefault(viewer.getUUID(), 0);
            String myGun = FinlandiaItems.getWeaponShortLabel(getWeaponForPlayer(viewer.getUUID()));
            if (gameMode.isLadder()) {
                int tier = getTierIndexForKills(myKills) + 1;
                lines.add("§6Weapon: §f" + myGun + " §7(T" + tier + "/" + getActiveLadder().size() + ")");
            } else {
                lines.add("§6Weapon: §f" + myGun);
            }
            lines.add("§aKills: §f" + myKills + "/" + getKillsToWin()
                    + " §7• §cD: §f" + deaths.getOrDefault(viewer.getUUID(), 0)
                    + " §7• §6HS: §f" + headshots.getOrDefault(viewer.getUUID(), 0));
            List<UUID> top = new ArrayList<>(participants);
            top.sort(Comparator.comparingInt((UUID id) -> kills.getOrDefault(id, 0)).reversed());
            for (int i = 0; i < Math.min(3, top.size()); i++) {
                UUID tid = top.get(i);
                lines.add("§e#" + (i + 1) + " §f" + knownNames.getOrDefault(tid, "Player")
                        + ": §6" + kills.getOrDefault(tid, 0));
            }
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "GUN GAME",
                getStatusBadge(),
                lines
        );
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                sp.sendSystemMessage(msg);
            }
        }
    }
}
