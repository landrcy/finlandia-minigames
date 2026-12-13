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
import net.minecraft.core.component.DataComponents;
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
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Gun Game (Pistol FFA)</b> on <b>Timberbasin Hollow</b>!
 * <ul>
 *   <li>Currently features the custom 3D <b>SA-35 Hi-Power 9mm</b> pistol in a fast-paced Free-For-All
 *       battle across Timberbasin Hollow (built cleanly to expand into a full multi-weapon Gun Game ladder
 *       as more custom guns are added!).</li>
 *   <li>8 equidistant natural-cover FFA spawns with smart farthest-from-enemies respawning and 2s spawn protection.</li>
 *   <li>Instant deathless respawn, headshot callouts, killstreaks, kill ammo/HP top-up, and &gt;50% auto-ready!</li>
 * </ul>
 */
public final class GunGame implements FinlandiaGame {

    public static final String ITEM_READY = "gg_ready";
    public static final String ITEM_KILLS_CYCLE = "gg_kills_cycle";

    public enum State {
        LOBBY,
        COUNTDOWN,
        PLAYING,
        VICTORY
    }

    private static final int[] KILLS_TO_WIN_OPTIONS = {10, 15, 20, 30};
    private static final int COUNTDOWN_TICKS = 3 * 20;
    private static final int VICTORY_TICKS = 4 * 20;
    private static final int SPAWN_PROTECTION_TICKS = 40; // 2.0s spawn shield (canceled early if player shoots)
    private static final int KILL_AMMO_REWARD = 5;
    private static final float KILL_HEAL_AMOUNT = 4.0f; // +2 hearts on elimination

    private record PendingShot(UUID shooterId, boolean headshot, long tick) {}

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
            Component.literal("🔫 GUN GAME • Timberbasin Hollow (Pistol FFA) 🔫").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private State state = State.LOBBY;
    private boolean arenaBuilt = false;
    private int killsOptionIndex = 1; // Default: 15 kills to win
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
        return "Pistol FFA battle on Timberbasin Hollow — SA-35 Hi-Power 9mm!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Map: Timberbasin Hollow (75×75 Mountain Valley)",
                "Weapon: SA-35 Hi-Power 9mm (15-Round Semi-Auto)",
                "Headshots deal 5❤ • Instant Smart Respawns",
                "First to " + getKillsToWin() + " kills wins! (More guns coming soon!)"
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

    public int getKillsToWin() {
        return KILLS_TO_WIN_OPTIONS[killsOptionIndex];
    }

    public State getState() {
        return state;
    }

    public int getKills(UUID uuid) {
        return kills.getOrDefault(uuid, 0);
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case LOBBY -> "LOBBY (" + participants.size() + "P)";
            case COUNTDOWN -> "STARTING";
            case PLAYING -> "PISTOL FFA (" + participants.size() + "P)";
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
        // Shooting immediately drops spawn protection so you can't fire while invincible
        spawnProtectedUntil.remove(player.getUUID());
        return true;
    }

    public void notePendingShot(UUID shooterId, UUID victimId, boolean headshot) {
        if (participants.contains(shooterId) && participants.contains(victimId)) {
            lastHitBy.put(victimId, new PendingShot(shooterId, headshot, tickCount));
        }
    }

    private ServerLevel getLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.GUN_GAME_DIMENSION);
    }

    private void ensureArenaBuilt(MinecraftServer server) {
        if (arenaBuilt) {
            return;
        }
        GunGameArenaBuilder.buildInLevel(getLevel(server));
        arenaBuilt = true;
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
            // Hot-join directly into active Pistol FFA!
            spawnIntoCombat(player, server);
            player.sendSystemMessage(Component.literal("🔫 Joined ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Gun Game • Timberbasin Hollow").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" — First to " + getKillsToWin() + " kills wins!").withStyle(ChatFormatting.GRAY)));
        } else {
            teleportToSpawnIndex(player, server, (participants.size() - 1) % GunGameArenaBuilder.getSpawns().size());
            giveLobbyKit(player);
            broadcast(server, Component.literal("🔫 " + player.getName().getString() + " joined Gun Game! (" + participants.size() + "P)")
                    .withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("🔫 Click Ready Up (or /ready) to start Pistol FFA on Timberbasin Hollow! (Auto-starts at >50% ready)")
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

    public void setKillsToWinOption(int killsTarget) {
        for (int i = 0; i < KILLS_TO_WIN_OPTIONS.length; i++) {
            if (KILLS_TO_WIN_OPTIONS[i] == killsTarget) {
                killsOptionIndex = i;
                return;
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

        // Global rule: >50% ready auto-readies everyone and begins countdown!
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

        broadcast(server, Component.literal("🔫 GUN GAME starting on Timberbasin Hollow! First to "
                + getKillsToWin() + " kills wins!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    private void beginPlaying(MinecraftServer server) {
        state = State.PLAYING;
        phaseTicksRemaining = 0;
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        int idx = 0;
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                teleportToSpawnIndex(sp, server, idx % spawns.size());
                equipCombatLoadout(sp);
                spawnProtectedUntil.put(id, tickCount + SPAWN_PROTECTION_TICKS);
                SoundHelper.play(sp, SoundEvents.ENDER_DRAGON_GROWL, 0.35f, 1.7f);
                SoundHelper.sendTitle(sp,
                        Component.literal("🔫 PISTOL FFA!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("First to " + getKillsToWin() + " kills • RClick Shoot • Sneak+RClick Reload")
                                .withStyle(ChatFormatting.YELLOW),
                        5, 35, 10);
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
        killsOptionIndex = (killsOptionIndex + 1) % KILLS_TO_WIN_OPTIONS.length;
        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.3f);
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            broadcast(server, Component.literal("⚙ Gun Game Target Score set to ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(getKillsToWin() + " Kills").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            for (UUID id : participants) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) {
                    giveLobbyKit(sp);
                }
            }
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
        List<GunGameArenaBuilder.SpawnPoint> spawns = GunGameArenaBuilder.getSpawns();
        int idx = 0;
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                teleportToSpawnIndex(sp, server, idx % spawns.size());
                giveLobbyKit(sp);
            }
            idx++;
        }
    }

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        if (participants.isEmpty()) {
            return;
        }

        // Remove disconnected players cleanly
        participants.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (participants.isEmpty()) {
            resetToIdle(server);
            return;
        }

        // Keep hunger full & keep everyone safely inside Timberbasin Hollow bounds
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
                if (sp.getY() < GunGameArenaBuilder.ORIGIN_Y + 5 || horizDist > GunGameArenaBuilder.RADIUS + 5) {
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
                                    Component.literal("Timberbasin Hollow • SA-35 Pistol FFA").withStyle(ChatFormatting.YELLOW),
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
        bossBar.setName(Component.literal("🔫 GUN GAME LOBBY • Timberbasin Hollow • Ready: "
                + readyPlayers.size() + "/" + participants.size() + " • Target: " + getKillsToWin() + " Kills")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(participants.isEmpty() ? 0.0f : Math.min(1.0f, readyPlayers.size() / (float) participants.size()));
    }

    private void updatePlayingBossBar() {
        UUID leader = getLeaderId();
        int topKills = leader != null ? kills.getOrDefault(leader, 0) : 0;
        String leaderName = leader != null ? knownNames.getOrDefault(leader, "Player") : "None";
        bossBar.setName(Component.literal("🔫 PISTOL FFA • Leader: " + leaderName + " (" + topKills + "/" + getKillsToWin() + ")")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(Math.min(1.0f, topKills / (float) Math.max(1, getKillsToWin())));
    }

    private UUID getLeaderId() {
        return participants.stream()
                .max(Comparator.comparingInt(id -> kills.getOrDefault(id, 0)))
                .orElse(null);
    }

    // -------------------------------------------------------------------------
    // Combat, Respawn & Scoring
    // -------------------------------------------------------------------------

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.PLAYING) {
            return false;
        }
        // Cancel fall damage / magma burn so valley gunfights feel crisp and pure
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

        // Determine killer & headshot attribution
        UUID killerId = null;
        boolean headshot = false;
        PendingShot shot = lastHitBy.remove(victimId);
        if (shot != null && (tickCount - shot.tick) <= 60L && !shot.shooterId.equals(victimId)) {
            killerId = shot.shooterId;
            headshot = shot.headshot;
        } else if (source.getEntity() instanceof ServerPlayer attacker && !attacker.getUUID().equals(victimId)) {
            killerId = attacker.getUUID();
        }

        // Elimination particle burst at victim location
        if (victim.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.1, victim.getZ(),
                    16, 0.35, 0.55, 0.35, 0.12);
            sl.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY() + 1.0, victim.getZ(),
                    10, 0.3, 0.4, 0.3, 0.04);
        }

        ServerPlayer killer = killerId != null ? server.getPlayerList().getPlayer(killerId) : null;
        if (killer != null) {
            int newKills = kills.merge(killerId, 1, Integer::sum);
            int streak = killstreaks.merge(killerId, 1, Integer::sum);
            if (headshot) {
                headshots.merge(killerId, 1, Integer::sum);
            }

            // Reward killer with crisp heal + partial mag top-up to keep momentum rolling!
            killer.setHealth(Math.min(killer.getMaxHealth(), killer.getHealth() + KILL_HEAL_AMOUNT));
            topUpPistolAmmo(killer, KILL_AMMO_REWARD);
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, headshot ? 1.95f : 1.5f);

            String hsTag = headshot ? " ✦ HEADSHOT" : "";
            broadcast(server, Component.literal("🔫 ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" [SA-35" + hsTag + "] ").withStyle(headshot ? ChatFormatting.RED : ChatFormatting.GRAY))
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
        }

        // Instant deathless smart respawn at the safest FFA spawn!
        spawnIntoCombat(victim, server);
        SoundHelper.sendTitle(victim,
                Component.literal("ELIMINATED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                killer != null
                        ? Component.literal("by " + killer.getName().getString() + (headshot ? " (Headshot!)" : "")).withStyle(ChatFormatting.GRAY)
                        : Component.literal("Respawning...").withStyle(ChatFormatting.GRAY),
                2, 22, 6);
        return false;
    }

    private void topUpPistolAmmo(ServerPlayer player, int bonusRounds) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof FinlandiaGunItem gun) {
                gun.setAmmo(st, Math.min(gun.getMaxAmmo(), gun.getAmmo(st) + bonusRounds));
                break;
            }
        }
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
                        Component.literal("Timberbasin Hollow • Pistol FFA").withStyle(ChatFormatting.YELLOW),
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

        ItemStack pistol = Sa35PistolItem.createLoadedStack();
        player.getInventory().setItem(0, pistol);
        player.getInventory().setSelectedSlot(0);
        player.getCooldowns().removeCooldown(FinlandiaItems.SA35_PISTOL_ID);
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

        ItemStack configBtn = HubItems.tagged(
                Items.COMPARATOR,
                ITEM_KILLS_CYCLE,
                Component.literal("⚙ Target Score: " + getKillsToWin() + " Kills (Click to Cycle)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(Component.literal("Cycles between 10, 15, 20, and 30 kills to win.")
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
        if (ITEM_KILLS_CYCLE.equals(tag)) {
            openLobbyConfig(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        // Prevent opening barrels/doors while holding a firearm — fire the pistol smoothly instead!
        ItemStack stack = player.getItemInHand(hand);
        if (FinlandiaGunItem.isGun(stack)) {
            if (state == State.PLAYING && player.level() instanceof ServerLevel sl) {
                return stack.getItem().use(sl, player, hand);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        // Pure gunplay during Gun Game — disallow bare-fist/melee punching
        if (state != State.PLAYING || target instanceof ServerPlayer) {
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
        lines.add("§eMode: §fPistol FFA (SA-35)");
        lines.add("§bTarget: §f" + getKillsToWin() + " Kills");
        if (state == State.LOBBY) {
            lines.add("§7Players: §e" + participants.size() + " §7• Ready: §a" + readyPlayers.size() + "/" + participants.size());
            lines.add("§7Auto-Start at >50% Ready");
        } else {
            lines.add("§aKills: §f" + kills.getOrDefault(viewer.getUUID(), 0) + "/" + getKillsToWin()
                    + " §7• §cD: §f" + deaths.getOrDefault(viewer.getUUID(), 0)
                    + " §7• §6HS: §f" + headshots.getOrDefault(viewer.getUUID(), 0));
            lines.add("§6Streak: §f" + killstreaks.getOrDefault(viewer.getUUID(), 0));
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
