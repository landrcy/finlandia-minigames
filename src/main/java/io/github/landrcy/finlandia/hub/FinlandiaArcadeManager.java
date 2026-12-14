package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsArcadeAdapter;
import io.github.landrcy.finlandia.bedwars.BedWarsManager;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.ffa.FfaGame;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import io.github.landrcy.finlandia.pillars.PillarsOfFortuneGame;
import io.github.landrcy.finlandia.pit.PitGame;
import io.github.landrcy.finlandia.realmaps.RealMapGame;
import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import io.github.landrcy.finlandia.skywars.SkyWarsGame;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Master controller for the • finlandia • Grand Realms Sky Hub,
 * parabolic Slime Launch Pads, ornate walk-in island portals, island Villager NPCs,
 * Nether Star Game Selector, Survival Overworld portal, Void Bed Wars, Makers Wars II,
 * Custom Pillars of Fortune, Custom SkyWars, Dungeon of the Arbalist, 16×16 Chunk Open-Void FFA,
 * and Standalone The Pit (Gladiator Ring)!
 */
public final class FinlandiaArcadeManager {

    private static final long PORTAL_COOLDOWN_TICKS = 50L;
    private static final long HUB_ITEM_COOLDOWN_TICKS = 10L;
    private static final int HUB_BUFF_DURATION_TICKS = 80;
    private static final int LAUNCH_DURATION_TICKS = 28; // 1.4s snappy parabolic arc for d=88 realms!
    private static final int ELYTRA_LAUNCH_DURATION_TICKS = 20; // 1.0s thrilling vertical rocket launch above the Sakura canopy!
    private static final long LAUNCH_COOLDOWN_TICKS = 30L;
    private static final int HUB_SAFE_RADIUS = 140;

    private static final class ActiveLaunch {
        final HubBuilder.LaunchPad pad;
        final HubBuilder.ElytraLaunchPad elytraPad;
        final Vec3 from;
        final Vec3 to;
        final double apexY;
        final int durationTicks;
        int tick = 0;

        ActiveLaunch(HubBuilder.LaunchPad pad, Vec3 from) {
            this.pad = pad;
            this.elytraPad = null;
            this.from = from;
            this.to = pad.destPos();
            this.apexY = pad.apexY();
            this.durationTicks = LAUNCH_DURATION_TICKS;
        }

        ActiveLaunch(HubBuilder.ElytraLaunchPad elytraPad, Vec3 from) {
            this.pad = null;
            this.elytraPad = elytraPad;
            this.from = from;
            this.to = new Vec3(from.x, elytraPad.peakY(), from.z);
            this.apexY = elytraPad.peakY();
            this.durationTicks = ELYTRA_LAUNCH_DURATION_TICKS;
        }

        boolean isElytraSkyLaunch() {
            return elytraPad != null;
        }
    }

    private final PlayerStateStore sharedStates = new PlayerStateStore();
    private final PlayerStateStore survivalStates = new PlayerStateStore();
    private final io.github.landrcy.finlandia.core.PartyManager partyManager = new io.github.landrcy.finlandia.core.PartyManager();
    private final BedWarsManager bedWarsManager = new BedWarsManager();
    private final PillarsOfFortuneGame pillarsGame = new PillarsOfFortuneGame(sharedStates);
    private final SkyWarsGame skyWarsGame = new SkyWarsGame(sharedStates);
    private final FfaGame ffaGame = new FfaGame(sharedStates);
    private final PitGame pitGame = new PitGame(sharedStates);
    private final io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame advancementHuntersGame =
            new io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame(sharedStates);
    private final io.github.landrcy.finlandia.manhunt.ManhuntGame manhuntGame =
            new io.github.landrcy.finlandia.manhunt.ManhuntGame(sharedStates);
    private final io.github.landrcy.finlandia.tntfall.TntFallGame tntFallGame =
            new io.github.landrcy.finlandia.tntfall.TntFallGame(sharedStates);
    private final io.github.landrcy.finlandia.rounds.RoundsGame roundsGame =
            new io.github.landrcy.finlandia.rounds.RoundsGame(sharedStates);
    private final io.github.landrcy.finlandia.kitevolution.KitEvolutionGame kitEvolutionGame =
            new io.github.landrcy.finlandia.kitevolution.KitEvolutionGame(sharedStates);
    private final io.github.landrcy.finlandia.gungame.GunGame gunGame =
            new io.github.landrcy.finlandia.gungame.GunGame(sharedStates);
    private final io.github.landrcy.finlandia.swing.SwingEngine swingEngine =
            new io.github.landrcy.finlandia.swing.SwingEngine();
    private final io.github.landrcy.finlandia.swing.SwingGame swingGame =
            new io.github.landrcy.finlandia.swing.SwingGame(sharedStates, swingEngine);
    private final io.github.landrcy.finlandia.testing.TestingGroundsGame testingGroundsGame =
            new io.github.landrcy.finlandia.testing.TestingGroundsGame(sharedStates, swingEngine);
    private final io.github.landrcy.finlandia.classtrees.ClassTreesGame classTreesGame =
            new io.github.landrcy.finlandia.classtrees.ClassTreesGame(sharedStates);
    private final io.github.landrcy.finlandia.letterwipe.LetterWipeGame letterWipeGame =
            new io.github.landrcy.finlandia.letterwipe.LetterWipeGame(sharedStates);
    private final Map<String, FinlandiaGame> games = new LinkedHashMap<>();
    private final Map<UUID, FinlandiaGame> playerGames = new LinkedHashMap<>();
    private final Map<UUID, Long> portalCooldownUntil = new java.util.HashMap<>();
    private final Map<UUID, Long> hubItemCooldownUntil = new java.util.HashMap<>();
    private final Map<UUID, ActiveLaunch> activeLaunches = new java.util.HashMap<>();
    private final Map<UUID, Long> launchCooldownUntil = new java.util.HashMap<>();
    private long serverTick = 0L;

    public FinlandiaArcadeManager() {
        registerGame(new BedWarsArcadeAdapter(bedWarsManager));
        registerGame(new RealMapGame(RealMapSpec.MAKERS_WARS, sharedStates));
        registerGame(pillarsGame);
        registerGame(skyWarsGame);
        registerGame(new RealMapGame(RealMapSpec.ARBALIST, sharedStates));
        registerGame(ffaGame);
        registerGame(pitGame);
        registerGame(advancementHuntersGame);
        registerGame(manhuntGame);
        registerGame(tntFallGame);
        registerGame(roundsGame);
        registerGame(kitEvolutionGame);
        registerGame(gunGame);
        registerGame(swingGame);
        registerGame(testingGroundsGame);
        registerGame(letterWipeGame);
        // Vaulted: Class Trees (kept cleanly in codebase for future unvaulting)
    }

    private void registerGame(FinlandiaGame game) {
        games.put(game.id().toLowerCase(Locale.ROOT), game);
    }

    public io.github.landrcy.finlandia.core.PartyManager getPartyManager() {
        return partyManager;
    }

    public BedWarsManager getBedWarsManager() {
        return bedWarsManager;
    }

    public PillarsOfFortuneGame getPillarsGame() {
        return pillarsGame;
    }

    public SkyWarsGame getSkyWarsGame() {
        return skyWarsGame;
    }

    public FfaGame getFfaGame() {
        return ffaGame;
    }

    public PitGame getPitGame() {
        return pitGame;
    }

    public io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame getAdvancementHuntersGame() {
        return advancementHuntersGame;
    }

    public io.github.landrcy.finlandia.manhunt.ManhuntGame getManhuntGame() {
        return manhuntGame;
    }

    public io.github.landrcy.finlandia.tntfall.TntFallGame getTntFallGame() {
        return tntFallGame;
    }

    public io.github.landrcy.finlandia.rounds.RoundsGame getRoundsGame() {
        return roundsGame;
    }

    public io.github.landrcy.finlandia.kitevolution.KitEvolutionGame getKitEvolutionGame() {
        return kitEvolutionGame;
    }

    public io.github.landrcy.finlandia.gungame.GunGame getGunGame() {
        return gunGame;
    }

    public io.github.landrcy.finlandia.swing.SwingEngine getSwingEngine() {
        return swingEngine;
    }

    public io.github.landrcy.finlandia.swing.SwingGame getSwingGame() {
        return swingGame;
    }

    public io.github.landrcy.finlandia.testing.TestingGroundsGame getTestingGroundsGame() {
        return testingGroundsGame;
    }

    public io.github.landrcy.finlandia.letterwipe.LetterWipeGame getLetterWipeGame() {
        return letterWipeGame;
    }

    public boolean shouldAllowNaturalDayNight() {
        return advancementHuntersGame.getState() == io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame.State.ACTIVE
                || manhuntGame.getState() == io.github.landrcy.finlandia.manhunt.ManhuntGame.State.HEAD_START
                || manhuntGame.getState() == io.github.landrcy.finlandia.manhunt.ManhuntGame.State.ACTIVE
                || letterWipeGame.getState() == io.github.landrcy.finlandia.letterwipe.LetterWipeGame.State.ACTIVE;
    }

    public boolean isLaunching(UUID playerId) {
        return activeLaunches.containsKey(playerId);
    }

    private void cancelLaunch(ServerPlayer player) {
        if (player == null) return;
        if (activeLaunches.remove(player.getUUID()) != null) {
            player.setNoGravity(false);
            player.fallDistance = 0.0;
        }
    }

    public boolean isGhost(UUID playerId) {
        return bedWarsManager.isGhost(playerId)
                || pillarsGame.isGhost(playerId)
                || skyWarsGame.isGhost(playerId)
                || manhuntGame.isGhost(playerId)
                || tntFallGame.isGhost(playerId);
    }

    public boolean toggleReady(ServerPlayer player, MinecraftServer server) {
        if (pillarsGame.isParticipant(player.getUUID())) {
            boolean ok = pillarsGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (skyWarsGame.isParticipant(player.getUUID())) {
            boolean ok = skyWarsGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (advancementHuntersGame.isParticipant(player.getUUID())) {
            boolean ok = advancementHuntersGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (manhuntGame.isParticipant(player.getUUID())) {
            boolean ok = manhuntGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (tntFallGame.isParticipant(player.getUUID())) {
            boolean ok = tntFallGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (gunGame.isParticipant(player.getUUID())) {
            boolean ok = gunGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        if (letterWipeGame.isParticipant(player.getUUID())) {
            boolean ok = letterWipeGame.toggleReady(player, server);
            if (ok) {
                syncHudToAll(server);
            }
            return ok;
        }
        return bedWarsManager.toggleReady(player);
    }

    public List<FinlandiaGame> getGames() {
        return Collections.unmodifiableList(new ArrayList<>(games.values()));
    }

    public Optional<FinlandiaGame> getGame(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String key = id.trim().toLowerCase(Locale.ROOT);
        key = switch (key) {
            case "bw", "bed_wars" -> "bedwars";
            case "mw", "makers_wars" -> "makerswars";
            case "pof", "pillarsoffortune", "pillars_of_fortune" -> "pillars";
            case "sw", "sky_wars" -> "skywars";
            case "arb", "dungeon", "dungeonofthearbalist", "dungeon_of_the_arbalist" -> "arbalist";
            case "freeforall", "free_for_all", "kitpvp", "kit" -> "ffa";
            case "thepit", "the_pit", "gladiator", "colosseum", "gladiator_ring" -> "pit";
            case "ah", "adv", "advancement", "advancements", "advancement_hunters", "advancementhunt", "hunters" -> "advancementhunters";
            case "mh", "man_hunt", "speedrun", "hunt" -> "manhunt";
            case "tnt", "tnt_fall", "tf", "explosions", "boom" -> "tntfall";
            case "round", "1v1", "duel", "roguelike", "cards" -> "rounds";
            case "ke", "evolve", "evolution", "kit_evolution", "baseplate", "evolveffa" -> "kitevolution";
            case "gg", "gun", "gun_game", "pistol", "pistolffa", "sa35" -> "gungame";
            case "spiderman", "elastic", "stilts", "swingcity" -> "swing";
            case "test", "testinggrounds", "testing_grounds", "range", "sandbox", "shootingrange", "armory" -> "testing";
            case "lw", "letter", "letter_wipe", "wipe" -> "letterwipe";
            default -> key;
        };
        return Optional.ofNullable(games.get(key));
    }

    public Set<String> getGameIds() {
        return Collections.unmodifiableSet(games.keySet());
    }

    // --- Grand Sky Hub, Survival Overworld & Joining ---

    public void onPlayerConnect(ServerPlayer player, MinecraftServer server) {
        // Heal any leaked attributes (e.g. legacy Spleef block_break_speed=999999) immediately on connect!
        PlayerStateStore.resetPlayerAttributes(player);
        // Save regular Survival world snapshot before auto-spawning on the Grand Sky Hub!
        if (isInRegularVanillaDimension(player)) {
            survivalStates.captureOrUpdate(player);
        }
        sendToHub(player, server);
        player.sendSystemMessage(Component.literal("Welcome to ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("• " + FinlandiaMod.SERVER_NAME + " •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" v" + FinlandiaMod.getModVersion() + "! Ride any Slime Launch Pad, talk to an Island NPC, or right-click your ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("★ Game Selector").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" star (or ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/survival").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(").").withStyle(ChatFormatting.GRAY)));
        if (!FinlandiaWorlds.isVoidDimensionActive(server)) {
            player.sendSystemMessage(Component.literal("Tip: ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                    .append(Component.literal("This older world doesn't have the ")
                            .withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("finlandia:void_arena").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" void dimension enabled. Create a fresh world (or enable the ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("finlandia").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" datapack) for 100% pure sky-void worlds!").withStyle(ChatFormatting.GRAY)));
        }
    }

    public void sendToHub(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) {
            return;
        }
        cancelLaunch(player);
        if (isInRegularVanillaDimension(player) && !isInAnyGame(player.getUUID())) {
            survivalStates.captureOrUpdate(player);
        }
        // Exit any current game WITHOUT triggering a redundant intermediate teleport
        leaveCurrentGameForWarp(player, server);
        sharedStates.discard(player.getUUID());
        ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
        HubBuilder.ensureHubBuilt(voidLevel);

        Vec3 hubSpawn = HubBuilder.getSpawnPos();
        int hcx = BlockPos.containing(hubSpawn).getX() >> 4;
        int hcz = BlockPos.containing(hubSpawn).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                voidLevel.getChunk(hcx + dx, hcz + dz, ChunkStatus.FULL, true);
            }
        }

        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);
        player.setNoGravity(false);
        player.getInventory().clearContent();
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);
        player.clearFire();
        player.stopFallFlying();
        player.fallDistance = 0.0;
        portalCooldownUntil.put(player.getUUID(), serverTick + PORTAL_COOLDOWN_TICKS);
        launchCooldownUntil.put(player.getUUID(), serverTick + LAUNCH_COOLDOWN_TICKS);
        player.teleportTo(voidLevel, hubSpawn.x, hubSpawn.y, hubSpawn.z, Set.of(), 180.0f, 0.0f, true);
        applyHubMovementBuffs(player);
        ensurePlayerHasMenuStar(player);

        SoundHelper.sendTitle(
                player,
                Component.literal("• " + FinlandiaMod.SERVER_NAME + " •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Alpine Sakura Hub • Elytra Pad, Slime Pads or ★ Star!").withStyle(ChatFormatting.AQUA),
                5, 45, 10
        );
        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.2f);
        syncHudToAll(server);
    }

    /**
     * Grants Speed II + Jump Boost II (ambient, no particles/icon) while exploring the Grand Sky Hub.
     */
    private static void applyHubMovementBuffs(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, HUB_BUFF_DURATION_TICKS, 1, true, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, HUB_BUFF_DURATION_TICKS, 1, true, false, false));
    }

    public void sendToSurvival(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) {
            return;
        }
        cancelLaunch(player);
        player.stopFallFlying();
        HubItems.stripHubElytraAndRockets(player);
        leaveCurrentGameForWarp(player, server);
        sharedStates.discard(player.getUUID());
        portalCooldownUntil.put(player.getUUID(), serverTick + PORTAL_COOLDOWN_TICKS);

        if (survivalStates.hasSnapshot(player.getUUID())) {
            survivalStates.restore(player, server);
        } else {
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getRespawnData().pos();
            int scx = spawn.getX() >> 4;
            int scz = spawn.getZ() >> 4;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    overworld.getChunk(scx + dx, scz + dz, ChunkStatus.FULL, true);
                }
            }
            int safeY = Math.max(overworld.getMinY() + 1,
                    overworld.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            spawn.getX(), spawn.getZ()));
            player.getInventory().clearContent();
            player.removeAllEffects();
            PlayerStateStore.resetPlayerAttributes(player);
            player.setGameMode(GameType.SURVIVAL);
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.teleportTo(overworld, spawn.getX() + 0.5, safeY + 0.5, spawn.getZ() + 0.5, Set.of(), 0.0f, 0.0f, true);
        }

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.0f);
        player.sendSystemMessage(Component.literal("Warped to ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Survival Overworld").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal("! Use ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/hub").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" or ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/menu").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" anytime to return to the Sky Hub.").withStyle(ChatFormatting.GRAY)));
        syncHudToAll(server);
    }

    public boolean joinGame(ServerPlayer player, String gameId, MinecraftServer server) {
        return joinGameInternal(player, gameId, server, true);
    }

    private boolean joinGameInternal(ServerPlayer player, String gameId, MinecraftServer server, boolean pullParty) {
        if (player.isRemoved()) {
            return false;
        }
        cancelLaunch(player);
        player.stopFallFlying();
        HubItems.stripHubElytraAndRockets(player);
        if (HubBuilder.TARGET_SURVIVAL.equalsIgnoreCase(gameId)) {
            sendToSurvival(player, server);
            return true;
        }
        Optional<FinlandiaGame> targetOpt = getGame(gameId);
        if (targetOpt.isEmpty()) {
            player.sendSystemMessage(Component.literal("Unknown minigame: " + gameId).withStyle(ChatFormatting.RED));
            return false;
        }
        if (isInRegularVanillaDimension(player) && !isInAnyGame(player.getUUID())) {
            survivalStates.captureOrUpdate(player);
        }
        // Exit any prior game cleanly WITHOUT a redundant intermediate teleport to Hub!
        leaveCurrentGameForWarp(player, server);
        // Clear Hub Speed/Jump buffs & any leaked attributes cleanly before entering the minigame
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);

        portalCooldownUntil.put(player.getUUID(), serverTick + PORTAL_COOLDOWN_TICKS);
        FinlandiaGame target = targetOpt.get();
        if (target.join(player, server)) {
            playerGames.put(player.getUUID(), target);
            if (pullParty && partyManager.isPartyLeader(player.getUUID())) {
                for (UUID memberUuid : partyManager.getPartyMembersOrdered(player.getUUID())) {
                    if (memberUuid.equals(player.getUUID())) {
                        continue;
                    }
                    ServerPlayer mate = server.getPlayerList().getPlayer(memberUuid);
                    if (mate != null && !mate.isRemoved()) {
                        mate.sendSystemMessage(Component.literal("[PARTY] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                                .append(Component.literal("Party Leader " + player.getName().getString()
                                        + " warped you into " + target.displayName() + "!").withStyle(ChatFormatting.YELLOW)));
                        joinGameInternal(mate, gameId, server, false);
                    }
                }
            }
            syncHudToAll(server);
            return true;
        }
        return false;
    }

    public boolean warpPartyToLeader(ServerPlayer leader, MinecraftServer server) {
        if (!partyManager.isPartyLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.literal("[PARTY] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                    .append(Component.literal("Only the Party Leader can warp the party!").withStyle(ChatFormatting.RED)));
            return false;
        }
        FinlandiaGame leaderGame = resolveGameFor(leader.getUUID());
        int warped = 0;
        for (UUID memberUuid : partyManager.getPartyMembersOrdered(leader.getUUID())) {
            if (memberUuid.equals(leader.getUUID())) {
                continue;
            }
            ServerPlayer mate = server.getPlayerList().getPlayer(memberUuid);
            if (mate == null || mate.isRemoved()) {
                continue;
            }
            if (leaderGame != null) {
                joinGameInternal(mate, leaderGame.id(), server, false);
            } else if (isInVoidHub(leader)) {
                sendToHub(mate, server);
            } else {
                sendToSurvival(mate, server);
            }
            warped++;
        }
        leader.sendSystemMessage(Component.literal("[PARTY] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                .append(Component.literal("Warped " + warped + " party member" + (warped == 1 ? "" : "s") + " to your location!").withStyle(ChatFormatting.GREEN)));
        return true;
    }

    public void onPlayerDisconnect(ServerPlayer player, MinecraftServer server) {
        cancelLaunch(player);
        player.stopFallFlying();
        HubItems.stripHubElytraAndRockets(player);
        partyManager.onPlayerDisconnect(player, server);
        leaveCurrentGame(player, server, false);
        // Restore any saved Survival Overworld inventory before playerdata saves to disk
        // so singleplayer quit / server restart NEVER loses a player's Survival gear!
        if (survivalStates.hasSnapshot(player.getUUID())) {
            survivalStates.restore(player, server);
        }
        portalCooldownUntil.remove(player.getUUID());
        hubItemCooldownUntil.remove(player.getUUID());
        launchCooldownUntil.remove(player.getUUID());
    }

    private void leaveCurrentGameForWarp(ServerPlayer player, MinecraftServer server) {
        FinlandiaGame game = playerGames.remove(player.getUUID());
        if (game != null) {
            game.leaveForWarp(player, server);
            return;
        }
        bedWarsManager.leaveArena(player, true, false);
    }

    public void leaveCurrentGame(ServerPlayer player, MinecraftServer server, boolean silent) {
        FinlandiaGame game = playerGames.remove(player.getUUID());
        if (game != null) {
            game.leave(player, server, silent);
            if (!isInRegularVanillaDimension(player)) {
                ensurePlayerHasMenuStar(player);
            }
            syncHudToAll(server);
            return;
        }
        // Also handle players who joined a custom named /bw arena directly
        if (bedWarsManager.leaveArena(player, silent)) {
            if (!isInRegularVanillaDimension(player)) {
                ensurePlayerHasMenuStar(player);
            }
            syncHudToAll(server);
        } else if (!silent) {
            player.sendSystemMessage(Component.literal("You are not currently in a minigame.").withStyle(ChatFormatting.GRAY));
        }
    }

    public void ensurePlayerHasMenuStar(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (HubItems.ID_GAME_MENU.equals(HubItems.getItemId(player.getInventory().getItem(i)))) {
                return;
            }
        }
        if (player.getInventory().getItem(4).isEmpty()) {
            player.getInventory().setItem(4, HubItems.createGameMenuStar());
        } else {
            player.getInventory().add(HubItems.createGameMenuStar());
        }
        player.containerMenu.broadcastChanges();
    }

    // --- Server Tick, Slime Launch Pads, Walk-In Portals & Live Right-Side HUD Sync ---

    public void tickServer(MinecraftServer server) {
        serverTick++;
        if (serverTick % 10L == 0L) {
            FinlandiaWorlds.enforcePermanentDaytime(server);
        }
        for (FinlandiaGame game : games.values()) {
            game.tick(server);
        }
        // Clean out player mappings after games reset
        playerGames.entrySet().removeIf(e -> !e.getValue().isParticipant(e.getKey()));

        // Keep players standing on the Grand Realms Sky Hub safe, buffed with Speed II + Jump Boost II,
        // drive parabolic Slime Launch Pad flights, emit portal & launch-arc particles, sweep stray mobs, & handle walk-in portals
        ServerLevel hubLevel = FinlandiaWorlds.getVoidLevel(server);
        boolean voidActive = FinlandiaWorlds.isVoidDimensionActive(server);
        boolean refreshHubBuffs = (serverTick % 20L == 0L);
        if (hubLevel != null) {
            boolean anyOnHub = false;
            BlockPos hc = FinlandiaWorlds.HUB_CENTER;
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
                boolean onHub = player.level() == hubLevel
                        && !isInAnyGame(player.getUUID())
                        && (voidActive || (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE
                                && Math.abs(player.getX() - hc.getX()) <= HUB_SAFE_RADIUS
                                && Math.abs(player.getZ() - hc.getZ()) <= HUB_SAFE_RADIUS));
                if (onHub) {
                    anyOnHub = true;
                    player.getFoodData().setFoodLevel(20);
                    if (refreshHubBuffs) {
                        applyHubMovementBuffs(player);
                        // Keep Hub Sky Boost Rockets topped up to 3 whenever wearing the Hub-only Sky Elytra!
                        if (HubItems.ID_HUB_ELYTRA.equals(HubItems.getItemId(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)))) {
                            HubItems.equipHubElytraAndRockets(player);
                        }
                    }

                    // 1. Active parabolic Slime Launch Pad / Vertical Elytra Sky-Launch takes precedence over void rescue & portal checks!
                    ActiveLaunch launch = activeLaunches.get(player.getUUID());
                    if (launch != null) {
                        stepActiveLaunch(player, hubLevel, launch);
                        continue;
                    }

                    // 2. Void safety rescue (below deepest organic island spire)
                    if (player.getY() < hc.getY() - 28) {
                        Vec3 hubSpawn = HubBuilder.getSpawnPos();
                        player.stopFallFlying();
                        player.fallDistance = 0.0;
                        player.teleportTo(hubLevel, hubSpawn.x, hubSpawn.y, hubSpawn.z, Set.of(), 180.0f, 0.0f, true);
                        continue;
                    }

                    // 3. South Overlook Vertical Elytra Launch Pad + 20 Grounded Slime Launch Pads (with post-landing cooldown)
                    long launchReadyAt = launchCooldownUntil.getOrDefault(player.getUUID(), 0L);
                    if (serverTick >= launchReadyAt) {
                        Vec3 feetPos = player.position().add(0.0, 0.35, 0.0);
                        HubBuilder.ElytraLaunchPad elytraPad = HubBuilder.getElytraLaunchPad();
                        if (elytraPad != null && elytraPad.triggerBox().contains(feetPos)) {
                            startElytraLaunch(player, hubLevel, elytraPad);
                            continue;
                        }
                        boolean launched = false;
                        for (HubBuilder.LaunchPad pad : HubBuilder.getLaunchPads()) {
                            if (pad.triggerBox().contains(feetPos)) {
                                startLaunch(player, hubLevel, pad);
                                launched = true;
                                break;
                            }
                        }
                        if (launched) {
                            continue;
                        }
                    }

                    // 4. Ornate walk-in island portal detection (with warp cooldown)
                    long cooldown = portalCooldownUntil.getOrDefault(player.getUUID(), 0L);
                    if (serverTick >= cooldown) {
                        Vec3 feetMid = player.position().add(0.0, 0.6, 0.0);
                        for (HubBuilder.IslandPortal portal : HubBuilder.getPortals()) {
                            if (portal.triggerBox().contains(feetMid)) {
                                portalCooldownUntil.put(player.getUUID(), serverTick + PORTAL_COOLDOWN_TICKS);
                                if (HubBuilder.TARGET_SURVIVAL.equals(portal.targetId())) {
                                    sendToSurvival(player, server);
                                } else {
                                    joinGame(player, portal.targetId(), server);
                                }
                                break;
                            }
                        }
                    }
                } else {
                    cancelLaunch(player);
                }
            }
            if (anyOnHub && (serverTick % 5L == 0L)) {
                HubBuilder.emitPortalParticles(hubLevel);
                HubBuilder.emitLaunchArcParticles(hubLevel);
            }
            if (serverTick % 40L == 0L) {
                HubBuilder.sweepStrayHubMobs(hubLevel);
            }
        }

        if (serverTick % 20L == 0L) {
            syncHudToAll(server);
        }
    }

    private void startLaunch(ServerPlayer player, ServerLevel hubLevel, HubBuilder.LaunchPad pad) {
        // Pre-warm destination chunks so the target island is rendered before touchdown!
        int dcx = BlockPos.containing(pad.destPos()).getX() >> 4;
        int dcz = BlockPos.containing(pad.destPos()).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                hubLevel.getChunk(dcx + dx, dcz + dz, ChunkStatus.FULL, true);
            }
        }

        player.stopFallFlying();
        Vec3 start = new Vec3(pad.padCenter().getX() + 0.5, pad.padCenter().getY() + 1.15, pad.padCenter().getZ() + 0.5);
        ActiveLaunch launch = new ActiveLaunch(pad, start);
        activeLaunches.put(player.getUUID(), launch);
        player.setNoGravity(true);
        player.fallDistance = 0.0;

        Vec3 firstStep = HubBuilder.evalLaunchArc(launch.from, launch.to, launch.apexY, 1.0 / launch.durationTicks);
        player.setDeltaMovement(firstStep.subtract(player.position()));
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }

        SoundHelper.play(player, SoundEvents.SLIME_BLOCK_PLACE, 1.0f, 1.15f);
        SoundHelper.play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.85f, 1.25f);
        SoundHelper.sendActionBar(player, Component.literal("✈ Launching to " + pad.targetLabel() + "!")
                .withStyle(pad.color(), ChatFormatting.BOLD));
        hubLevel.sendParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 10, 0.6, 0.25, 0.6, 0.05);
    }

    private void startElytraLaunch(ServerPlayer player, ServerLevel hubLevel, HubBuilder.ElytraLaunchPad elytraPad) {
        player.stopFallFlying();
        HubItems.equipHubElytraAndRockets(player);

        Vec3 start = new Vec3(
                elytraPad.padCenter().getX() + 0.5,
                elytraPad.padCenter().getY() + 1.15,
                elytraPad.padCenter().getZ() + 0.5
        );
        ActiveLaunch launch = new ActiveLaunch(elytraPad, start);
        activeLaunches.put(player.getUUID(), launch);
        player.setNoGravity(true);
        player.fallDistance = 0.0;

        double firstFrac = 1.0 - Math.pow(1.0 - (1.0 / launch.durationTicks), 2.0);
        Vec3 firstStep = new Vec3(start.x, start.y + (launch.to.y - start.y) * firstFrac, start.z);
        player.setDeltaMovement(firstStep.subtract(player.position()));
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }

        SoundHelper.play(player, SoundEvents.SLIME_BLOCK_PLACE, 1.0f, 1.1f);
        SoundHelper.play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.95f, 1.2f);
        SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.9f, 1.25f);
        SoundHelper.sendActionBar(player, Component.literal("↑ Sky-Launching! Hub Elytra & Boost Rockets Equipped!")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        hubLevel.sendParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 16, 0.85, 0.3, 0.85, 0.08);
        hubLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, start.x, start.y + 0.5, start.z, 12, 0.9, 0.4, 0.9, 0.04);
    }

    private void stepActiveLaunch(ServerPlayer player, ServerLevel hubLevel, ActiveLaunch launch) {
        launch.tick++;
        player.setNoGravity(true);
        player.fallDistance = 0.0;

        if (launch.tick >= launch.durationTicks) {
            activeLaunches.remove(player.getUUID());
            player.setNoGravity(false);
            player.fallDistance = 0.0;
            launchCooldownUntil.put(player.getUUID(), serverTick + LAUNCH_COOLDOWN_TICKS);

            if (launch.isElytraSkyLaunch()) {
                player.teleportTo(hubLevel, launch.to.x, launch.to.y, launch.to.z, Set.of(), player.getYRot(), player.getXRot(), true);
                Vec3 look = player.getLookAngle();
                double hLen = Math.hypot(look.x, look.z);
                double gx = hLen > 0.1 ? (look.x / hLen) * 0.95 : 0.0;
                double gz = hLen > 0.1 ? (look.z / hLen) * 0.95 : -0.95;
                player.setDeltaMovement(gx, 0.25, gz);
                player.startFallFlying();
                if (player.connection != null) {
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
                SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.95f, 1.15f);
                SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                hubLevel.sendParticles(ParticleTypes.FIREWORK, launch.to.x, launch.to.y, launch.to.z, 16, 0.8, 0.4, 0.8, 0.08);
                hubLevel.sendParticles(ParticleTypes.END_ROD, launch.to.x, launch.to.y, launch.to.z, 10, 0.7, 0.4, 0.7, 0.05);
                SoundHelper.sendActionBar(player, Component.literal("✦ Glide across the Sakura Hub! Right-click Sky Rockets to boost!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                return;
            }

            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(hubLevel, launch.to.x, launch.to.y, launch.to.z, Set.of(), player.getYRot(), player.getXRot(), true);
            if (player.connection != null) {
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.25f);
            hubLevel.sendParticles(ParticleTypes.FIREWORK, launch.to.x, launch.to.y + 0.3, launch.to.z, 10, 0.5, 0.3, 0.5, 0.05);
            SoundHelper.sendActionBar(player, Component.literal("✦ Arrived at " + launch.pad.targetLabel() + "!")
                    .withStyle(launch.pad.color(), ChatFormatting.BOLD));
            return;
        }

        double rawT = launch.tick / (double) launch.durationTicks;
        Vec3 targetPos;
        Vec3 nextTarget;
        if (launch.isElytraSkyLaunch()) {
            double ease = 1.0 - (1.0 - rawT) * (1.0 - rawT);
            double nextRaw = Math.min(1.0, (launch.tick + 1) / (double) launch.durationTicks);
            double nextEase = 1.0 - (1.0 - nextRaw) * (1.0 - nextRaw);
            targetPos = new Vec3(launch.from.x, launch.from.y + (launch.to.y - launch.from.y) * ease, launch.from.z);
            nextTarget = new Vec3(launch.from.x, launch.from.y + (launch.to.y - launch.from.y) * nextEase, launch.from.z);
        } else {
            double smooth = rawT * rawT * (3.0 - 2.0 * rawT);
            double t = 0.35 * smooth + 0.65 * rawT;
            targetPos = HubBuilder.evalLaunchArc(launch.from, launch.to, launch.apexY, t);
            double nextRaw = Math.min(1.0, (launch.tick + 1) / (double) launch.durationTicks);
            double nextSmooth = nextRaw * nextRaw * (3.0 - 2.0 * nextRaw);
            nextTarget = HubBuilder.evalLaunchArc(launch.from, launch.to, launch.apexY, 0.35 * nextSmooth + 0.65 * nextRaw);
        }

        Vec3 curPos = player.position();
        Vec3 vel = targetPos.subtract(curPos);

        // Guide real clients smoothly via velocity packets (zero rubberband stutter!), while also advancing
        // server position cleanly when drift exceeds 2.2 blocks (covers WASD resistance & headless test players)
        if (curPos.distanceToSqr(targetPos) > 4.84) {
            player.setPos(targetPos.x, targetPos.y, targetPos.z);
            player.setDeltaMovement(nextTarget.subtract(targetPos));
        } else {
            player.setDeltaMovement(vel);
        }
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }

        // Sparkling colored contrail behind the soaring player
        if ((launch.tick & 1) == 0) {
            int colorRgb = launch.isElytraSkyLaunch()
                    ? ((launch.tick % 4 == 0) ? 0x10B981 : 0xF472B6)
                    : launch.pad.arcColorRgb();
            DustParticleOptions dust = new DustParticleOptions(colorRgb, 1.35f);
            hubLevel.sendParticles(dust, targetPos.x, targetPos.y + 0.2, targetPos.z, 3, 0.25, 0.15, 0.25, 0.0);
            hubLevel.sendParticles(launch.isElytraSkyLaunch() ? ParticleTypes.END_ROD : ParticleTypes.CLOUD,
                    targetPos.x, targetPos.y, targetPos.z, 2, 0.15, 0.1, 0.15, 0.02);
        }
    }

    public void syncHudToAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        int totalOnline = server.getPlayerList().getPlayerCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!ServerPlayNetworking.canSend(player, ServerHudSyncPayload.TYPE)) {
                continue;
            }
            FinlandiaGame game = resolveGameFor(player.getUUID());
            ServerHudSyncPayload payload = game != null
                    ? game.buildHudPayload(player, totalOnline)
                    : ServerHudSyncPayload.lobby(FinlandiaMod.SERVER_NAME, FinlandiaMod.getModVersion(), totalOnline);
            ServerPlayNetworking.send(player, payload);
        }
    }

    // --- Event Routing ---

    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        String hubItem = HubItems.getItemId(held);
        MinecraftServer server = player.level().getServer();

        if (HubItems.ID_HUB_ROCKET.equals(hubItem)) {
            if (isInVoidHub(player) && player.isFallFlying()) {
                // Allow vanilla firework boost while gliding on the Hub, and keep stack refilled!
                if (server != null && held.getCount() <= 1) {
                    FinlandiaMod.scheduleNextTick(server, () -> {
                        if (!player.hasDisconnected() && isInVoidHub(player)) {
                            HubItems.equipHubElytraAndRockets(player);
                        }
                    });
                }
                return InteractionResult.PASS;
            }
            return InteractionResult.FAIL;
        }

        if (!hubItem.isEmpty()) {
            long readyAt = hubItemCooldownUntil.getOrDefault(player.getUUID(), 0L);
            if (serverTick < readyAt) {
                return InteractionResult.SUCCESS;
            }
            hubItemCooldownUntil.put(player.getUUID(), serverTick + HUB_ITEM_COOLDOWN_TICKS);

            switch (hubItem) {
                case HubItems.ID_GAME_MENU -> {
                    GameSelectorMenu.open(player, this);
                    SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
                    return InteractionResult.SUCCESS;
                }
                case HubItems.ID_START_GAME -> {
                    FinlandiaGame game = resolveGameFor(player.getUUID());
                    if (game != null && game.startFromLobby(player, server)) {
                        syncHudToAll(server);
                    } else {
                        player.sendSystemMessage(Component.literal("Match is already running!")
                                .withStyle(ChatFormatting.YELLOW));
                    }
                    return InteractionResult.SUCCESS;
                }
                case HubItems.ID_MAP_SIZE -> {
                    FinlandiaGame game = resolveGameFor(player.getUUID());
                    if (game != null) {
                        game.openMapSizeMenu(player, server);
                        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.25f);
                    }
                    return InteractionResult.SUCCESS;
                }
                case HubItems.ID_GAME_MODE -> {
                    FinlandiaGame game = resolveGameFor(player.getUUID());
                    if (game != null) {
                        game.openGameModeMenu(player, server);
                        SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.25f);
                    }
                    return InteractionResult.SUCCESS;
                }
                case HubItems.ID_GAME_CONFIG -> {
                    FinlandiaGame game = resolveGameFor(player.getUUID());
                    if (game != null) {
                        game.openLobbyConfig(player);
                        syncHudToAll(server);
                    }
                    return InteractionResult.SUCCESS;
                }
                case HubItems.ID_RETURN_HUB -> {
                    sendToHub(player, server);
                    return InteractionResult.SUCCESS;
                }
                default -> {}
            }
        }

        FinlandiaGame game = resolveGameFor(player.getUUID());
        return game != null ? game.onUseItem(player, hand) : InteractionResult.PASS;
    }

    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        String npcTarget = HubBuilder.getNpcTarget(target);
        if (npcTarget != null && isInVoidHub(player)) {
            MinecraftServer server = player.level().getServer();
            SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
            FinlandiaMod.scheduleNextTick(server, () -> {
                if (player.hasDisconnected() || player.isRemoved()) {
                    return;
                }
                if (HubBuilder.TARGET_SURVIVAL.equals(npcTarget)) {
                    sendToSurvival(player, server);
                } else {
                    joinGame(player, npcTarget, server);
                }
            });
            return InteractionResult.SUCCESS;
        }
        FinlandiaGame game = resolveGameFor(player.getUUID());
        if (game != null) {
            return game.onUseEntity(player, target);
        }
        return bedWarsManager.onUseEntity(player, target);
    }

    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (target.entityTags().contains("finlandia_hub_entity")) {
            return InteractionResult.FAIL;
        }
        FinlandiaGame game = resolveGameFor(player.getUUID());
        if (game != null) {
            return game.onAttackEntity(player, target);
        }
        return bedWarsManager.onAttackEntity(player, target);
    }

    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        String hubItem = HubItems.getItemId(player.getItemInHand(hand));
        if (!hubItem.isEmpty()) {
            if (HubItems.ID_HUB_ROCKET.equals(hubItem)) {
                return InteractionResult.FAIL;
            }
            return onUseItem(player, hand);
        }
        FinlandiaGame game = resolveGameFor(player.getUUID());
        if (game != null) {
            return game.onUseBlock(player, hand, hit);
        }
        if (isInVoidHub(player)) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        FinlandiaGame game = resolveGameFor(player.getUUID());
        if (game != null) {
            return game.onBeforeBlockBreak(player, pos);
        }
        return !isInVoidHub(player);
    }

    public InteractionResult onAttackBlock(ServerPlayer player, BlockPos pos) {
        return bedWarsManager.onAttackBlock(player, pos);
    }

    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        FinlandiaGame game = resolveGameFor(victim.getUUID());
        if (game != null) {
            return game.onAllowDamage(victim, source, amount);
        }
        return !isInVoidHub(victim);
    }

    public void onLivingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (classTreesGame.isActive()) {
            classTreesGame.onLivingDamage(entity, source, amount);
        }
    }

    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        FinlandiaGame game = resolveGameFor(victim.getUUID());
        if (game != null) {
            return game.onAllowDeath(victim, source, damageAmount);
        }
        return true;
    }

    public void onAfterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive, MinecraftServer server) {
        FinlandiaGame game = resolveGameFor(newPlayer.getUUID());
        if (game != null) {
            game.onAfterRespawn(oldPlayer, newPlayer, alive, server);
        }
        syncHudToAll(server);
    }

    public void onLivingDeath(LivingEntity entity, DamageSource source, MinecraftServer server) {
        for (FinlandiaGame game : games.values()) {
            if (game.isActive()) {
                game.onLivingDeath(entity, source, server);
            }
        }
    }

    public void shutdownAll(MinecraftServer server) {
        for (FinlandiaGame game : games.values()) {
            game.forceStop(server);
        }
        bedWarsManager.shutdownAll();
        swingEngine.clearAll(server);
        if (server != null && server.getPlayerList() != null) {
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
                cancelLaunch(player);
                if (survivalStates.hasSnapshot(player.getUUID())) {
                    survivalStates.restore(player, server);
                }
            }
        }
        playerGames.clear();
        portalCooldownUntil.clear();
        hubItemCooldownUntil.clear();
        activeLaunches.clear();
        launchCooldownUntil.clear();
        HubBuilder.markNeedsRebuild();
    }

    public FinlandiaGame resolveGameFor(UUID playerId) {
        FinlandiaGame tracked = playerGames.get(playerId);
        if (tracked != null && tracked.isParticipant(playerId)) {
            return tracked;
        }
        if (bedWarsManager.getPlayerSession(playerId).isPresent()) {
            return games.get("bedwars");
        }
        return null;
    }

    private boolean isInAnyGame(UUID playerId) {
        return resolveGameFor(playerId) != null;
    }

    private boolean isInVoidHub(ServerPlayer player) {
        if (isInAnyGame(player.getUUID())) {
            return false;
        }
        if (player.level().dimension().equals(FinlandiaWorlds.VOID_DIMENSION)) {
            return true;
        }
        MinecraftServer server = player.level().getServer();
        if (server != null && !FinlandiaWorlds.isVoidDimensionActive(server)
                && player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            BlockPos hc = FinlandiaWorlds.HUB_CENTER;
            return Math.abs(player.getX() - hc.getX()) <= HUB_SAFE_RADIUS
                    && Math.abs(player.getZ() - hc.getZ()) <= HUB_SAFE_RADIUS;
        }
        return false;
    }

    private boolean isInRegularVanillaDimension(ServerPlayer player) {
        var dim = player.level().dimension();
        return dim.equals(net.minecraft.world.level.Level.OVERWORLD)
                || dim.equals(net.minecraft.world.level.Level.NETHER)
                || dim.equals(net.minecraft.world.level.Level.END);
    }
}
