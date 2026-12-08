package io.github.landrcy.finlandia.ffa;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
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
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Custom native Java <b>FFA (Free-For-All)</b> minigame in pure-void {@code finlandia:ffa}:
 * <ul>
 *   <li><b>16×16 Randomly Generated Chunks (256 chunks = 256×256 blocks)</b> copied cleanly from
 *       genuine Overworld terrain ({@code finlandia:ffa_source}) into a floating pure-void cutout,
 *       with <b>100% pure open void</b> immediately outside the chunks (no walls — going &gt;50
 *       blocks into the void warns <i>"Please return to the arena!"</i> and applies 2s Wither!),
 *       automatically rotating every <b>10 minutes (600s)</b></li>
 *   <li><b>Creative Mode Kit-Builder Sky Lobby</b> where players freely design custom kits
 *       (strictly <b>NO</b> command blocks, barriers, spawn eggs, or OP/NBT exploit items!) and
 *       enchant held items via {@code /enchant <enchantment> [level]} (or {@code /ench}, {@code /ffa enchant})</li>
 *   <li><b>Unbreakable Gear + Infinite Stacks + Kill-Refresh Totems</b>: all armor, tools &amp; weapons
 *       are automatically Unbreakable; wind charges, pearls, arrows, blocks, gapples &amp; consumables
 *       stay at infinite full stacks; Totems of Undying refresh exclusively on kills!</li>
 *   <li><b>Elytra Sky-Drop Spawn</b>: dropping into the arena spawns you high in the sky gliding
 *       down with an Elytra — <b>100% invincible while in the sky</b> — and instantly equips your
 *       saved Custom Kit the moment you land!</li>
 * </ul>
 */
public final class FfaGame implements FinlandiaGame {

    public enum Phase {
        KIT_LOBBY,
        SKY_DROPPING,
        FIGHTING
    }

    private static final class FfaPlayerState {
        final UUID uuid;
        Phase phase = Phase.KIT_LOBBY;
        FfaKitSanitizer.KitSnapshot savedKit = null;
        int skyTicks = 0;
        int fallGraceTicks = 0;
        int kills = 0;
        int deaths = 0;
        int killStreak = 0;
        UUID lastAttacker = null;
        long lastAttackedTick = -1000L;
        long lastOobWarnTick = -1000L;

        FfaPlayerState(UUID uuid) {
            this.uuid = uuid;
        }
    }

    public static final int ROTATION_INTERVAL_SECONDS = 600; // 10 minutes!
    public static final int ROTATION_INTERVAL_TICKS = ROTATION_INTERVAL_SECONDS * 20; // 12,000 ticks
    public static final int OUT_OF_BOUNDS_VOID_BUFFER = FfaArenaSlice.OUT_OF_BOUNDS_VOID_BUFFER; // 50 blocks
    public static final int OUT_OF_BOUNDS_WITHER_TICKS = 40; // 2 seconds of Wither while out of bounds!
    public static final BlockPos LOBBY_CENTER = new BlockPos(0, 260, 0);
    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, 261.0, 4.5);
    private static final BlockPos FALLBACK_LOBBY_CENTER = new BlockPos(0, 260, 4000);
    private static final int FIXED_ARENA_CHUNK_X = 24;
    private static final int FIXED_ARENA_CHUNK_Z = 24;
    private static final int FALLBACK_ARENA_CHUNK_Z = 274; // Z = 4384..4639 in void_arena fallback
    private static final int LOBBY_HALF_SIZE = 12;
    private static final int LOBBY_HEIGHT = 9;
    private static final int PREWARM_WINDOW_TICKS = 140; // 7s before rotation, 2 chunks/tick -> all 256 chunks ready!
    private static final int PREWARM_CHUNKS_PER_TICK = 2;
    private static final String FFA_ENTITY_TAG = "finlandia_ffa_entity";
    private static final String NPC_DROP_TAG = "finlandia_ffa_drop_npc";
    private static final String NPC_MENU_TAG = "finlandia_ffa_menu_npc";
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;
    private static final Set<Heightmap.Types> ALL_HEIGHTMAPS = EnumSet.of(
            Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Heightmap.Types.OCEAN_FLOOR,
            Heightmap.Types.WORLD_SURFACE
    );

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Map<UUID, FfaPlayerState> playerStates = new LinkedHashMap<>();
    private final Map<UUID, FfaKitSanitizer.KitSnapshot> persistentKits = new HashMap<>();
    private final Set<BlockPos> voidPlacedBlocks = new LinkedHashSet<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ FFA • 16×16 Chunk Rotation: 10:00 ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private boolean lobbyBuilt = false;
    private boolean legacyWallsCleared = false;
    private FfaArenaSlice currentArena = null;
    private int rotationCount = 0;
    private int ticksUntilRotation = ROTATION_INTERVAL_TICKS;
    private long tickCount = 0L;

    // Background pre-warming state so the 10-minute 16×16 (256-chunk) swap has zero lag spike!
    private boolean hasPendingSource = false;
    private int pendingSourceCX = 0;
    private int pendingSourceCZ = 0;
    private int pendingPrewarmIndex = 0;

    public FfaGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    /** Used by {@code EnchantCommandMixin} to unlock non-OP {@code /enchant <ench> [lvl]} inside FFA Kit Lobby. */
    public static boolean canUseFfaEnchant(CommandSourceStack source) {
        if (source == null || !(source.getEntity() instanceof ServerPlayer player)) {
            return false;
        }
        return FinlandiaMod.getArcadeManager().getFfaGame().isInKitLobby(player.getUUID());
    }

    public boolean isInKitLobby(UUID uuid) {
        FfaPlayerState st = playerStates.get(uuid);
        return st != null && st.phase == Phase.KIT_LOBBY;
    }

    public boolean isSkyDropping(UUID uuid) {
        FfaPlayerState st = playerStates.get(uuid);
        return st != null && st.phase == Phase.SKY_DROPPING;
    }

    public boolean isFighting(UUID uuid) {
        FfaPlayerState st = playerStates.get(uuid);
        return st != null && st.phase == Phase.FIGHTING;
    }

    public Phase getPhase(UUID uuid) {
        FfaPlayerState st = playerStates.get(uuid);
        return st != null ? st.phase : null;
    }

    public boolean shouldBlockItemDrop(UUID uuid) {
        FfaPlayerState st = playerStates.get(uuid);
        return st != null && (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING);
    }

    public FfaArenaSlice getCurrentArena() {
        return currentArena;
    }

    public int getTicksUntilRotation() {
        return ticksUntilRotation;
    }

    @Override
    public String id() {
        return "ffa";
    }

    @Override
    public String displayName() {
        return "FFA";
    }

    @Override
    public String shortDescription() {
        return "16×16 Chunk Open-Void PvP • Unbreakable Kits, Infinite Stacks & Elytra Drop!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "16x16 random world chunks (256x256) in pure open void, rotating every 10 min!",
                "Unbreakable armor & tools • Infinite wind charges, pearls & blocks!",
                "Totems of Undying refresh on kill • >50b into void = Wither warning!",
                "Build & /enchant custom kits in Creative -> Elytra Sky-Drop (invincible)!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.ELYTRA;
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
        return !participants.isEmpty();
    }

    @Override
    public String getStatusBadge() {
        int fighting = 0;
        for (FfaPlayerState st : playerStates.values()) {
            if (st.phase != Phase.KIT_LOBBY) {
                fighting++;
            }
        }
        return participants.isEmpty()
                ? "16×16 Chunk PvP Ready"
                : fighting + " Fighting • " + (participants.size() - fighting) + " Building Kits";
    }

    /**
     * Resolves the pure-void dimension that hosts the floating 16×16 FFA arena & Sky Kit Lobby.
     * On fresh worlds this is {@code finlandia:ffa} ({@link FlatLevelSource}). On older saves where
     * {@code finlandia:ffa} was still a noise dimension, transparently hosts the void cutout inside
     * {@code finlandia:void_arena} at {@code Z = 4000} so walls ALWAYS open directly onto pure void!
     */
    public ServerLevel resolveArenaLevel(MinecraftServer server) {
        if (server == null) {
            return null;
        }
        ServerLevel ffa = server.getLevel(FinlandiaWorlds.FFA_DIMENSION);
        if (ffa != null && ffa.getChunkSource().getGenerator() instanceof FlatLevelSource) {
            return ffa;
        }
        ServerLevel voidArena = server.getLevel(FinlandiaWorlds.VOID_DIMENSION);
        if (voidArena != null && voidArena.getChunkSource().getGenerator() instanceof FlatLevelSource) {
            return voidArena;
        }
        return ffa != null ? ffa : FinlandiaWorlds.getVoidLevel(server);
    }

    /**
     * Resolves the hidden Overworld noise terrain source used to copy random 16×16 chunk cutouts.
     */
    public ServerLevel resolveSourceLevel(MinecraftServer server) {
        if (server == null) {
            return null;
        }
        ServerLevel source = server.getLevel(FinlandiaWorlds.FFA_SOURCE_DIMENSION);
        if (source != null) {
            return source;
        }
        ServerLevel ffa = server.getLevel(FinlandiaWorlds.FFA_DIMENSION);
        if (ffa != null && !(ffa.getChunkSource().getGenerator() instanceof FlatLevelSource)) {
            return ffa;
        }
        return server.overworld();
    }

    private ServerLevel getLevel(MinecraftServer server) {
        return resolveArenaLevel(server);
    }

    private static boolean isVoidArenaFallback(ServerLevel arenaLevel) {
        return arenaLevel != null && arenaLevel.dimension().equals(FinlandiaWorlds.VOID_DIMENSION);
    }

    private static BlockPos getLobbyCenter(ServerLevel arenaLevel) {
        return isVoidArenaFallback(arenaLevel) ? FALLBACK_LOBBY_CENTER : LOBBY_CENTER;
    }

    private static Vec3 getLobbySpawn(ServerLevel arenaLevel) {
        BlockPos c = getLobbyCenter(arenaLevel);
        return new Vec3(c.getX() + 0.5, c.getY() + 1.0, c.getZ() + 4.5);
    }

    private static AABB getDropPortalBox(ServerLevel arenaLevel) {
        BlockPos c = getLobbyCenter(arenaLevel);
        return new AABB(c.getX() - 2.5, c.getY() + 0.5, c.getZ() - 10.5,
                c.getX() + 3.5, c.getY() + 5.5, c.getZ() - 6.5);
    }

    private static int getFixedArenaChunkX(ServerLevel arenaLevel) {
        return FIXED_ARENA_CHUNK_X;
    }

    private static int getFixedArenaChunkZ(ServerLevel arenaLevel) {
        return isVoidArenaFallback(arenaLevel) ? FALLBACK_ARENA_CHUNK_Z : FIXED_ARENA_CHUNK_Z;
    }

    /**
     * Fast startup hook: builds the Sky Kit-Builder Lobby (~10ms) without blocking server boot
     * while the initial 16×16 (256-chunk) arena pre-warms smoothly in the background across server ticks!
     */
    public void ensureLobbyReadyOnly(ServerLevel level) {
        if (level == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        ServerLevel arenaLevel = server != null ? resolveArenaLevel(server) : level;
        if (arenaLevel == null) {
            return;
        }
        if (!lobbyBuilt) {
            buildKitLobby(arenaLevel);
            lobbyBuilt = true;
        }
    }

    /**
     * Pre-builds the Sky Kit-Builder Lobby and ensures the first 16×16 (256-chunk) void cutout arena is ready.
     */
    public void ensureLobbyAndArenaReady(ServerLevel level) {
        if (level == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        ServerLevel arenaLevel = server != null ? resolveArenaLevel(server) : level;
        if (arenaLevel == null) {
            return;
        }
        if (!lobbyBuilt) {
            buildKitLobby(arenaLevel);
            lobbyBuilt = true;
        }
        if (currentArena == null) {
            rotateArenaSlice(arenaLevel, server, false);
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) {
            return false;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            player.sendSystemMessage(Component.literal("Dimension finlandia:ffa is unavailable in this world save. Create a new world to play FFA!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ensureLobbyAndArenaReady(level);

        if (participants.contains(player.getUUID())) {
            sendToKitLobby(player, level, playerStates.get(player.getUUID()));
            return true;
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        FfaPlayerState pState = new FfaPlayerState(player.getUUID());
        pState.savedKit = persistentKits.get(player.getUUID());
        playerStates.put(player.getUUID(), pState);
        bossBar.addPlayer(player);

        // Pre-warm 3x3 chunks around Sky Kit Lobby so teleport never stalls
        BlockPos lc = getLobbyCenter(level);
        int lcx = lc.getX() >> 4;
        int lcz = lc.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(lcx + dx, lcz + dz, ChunkStatus.FULL, true);
            }
        }

        applyDimensionRespawn(player, level);
        sendToKitLobby(player, level, pState);
        updateBossBar();

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("  ⚔ Welcome to FFA (16×16 Chunk Pure-Void PvP)! ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  • Open your ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Creative Inventory (E)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" to build your custom kit (NO command/OP items!).").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("  • Enchant held item: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("/enchant <enchantment> [level]").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                .append(Component.literal(" (or ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/ench").withStyle(ChatFormatting.LIGHT_PURPLE))
                .append(Component.literal(")").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("  • Actions: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("[⚔ Drop Into Arena]")
                        .withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/ffa drop"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Save kit & Sky-Drop with Elytra!")))))
                .append(Component.literal("  "))
                .append(Component.literal("[✦ Starter Kit]")
                        .withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/ffa starter"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Load balanced Diamond PvP preset")))))
                .append(Component.literal("  "))
                .append(Component.literal("[★ Game Menu]")
                        .withStyle(s -> s.withColor(ChatFormatting.GOLD).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/menu"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Open ★ Game Selector"))))));
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        return true;
    }

    private void applyDimensionRespawn(ServerPlayer player, ServerLevel arenaLevel) {
        Vec3 spawn = getLobbySpawn(arenaLevel);
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(arenaLevel.dimension(), BlockPos.containing(spawn), 180.0f, 0.0f),
                true
        );
        player.setRespawnPosition(respawnConfig, false);
    }

    public void sendToKitLobby(ServerPlayer player, ServerLevel level, FfaPlayerState pState) {
        if (pState == null) {
            return;
        }
        pState.phase = Phase.KIT_LOBBY;
        pState.skyTicks = 0;
        pState.fallGraceTicks = 0;
        pState.lastAttacker = null;

        sharedStates.prepareClean(player, GameType.CREATIVE);
        PlayerStateStore.resetPlayerAttributes(player);
        player.stopFallFlying();
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();

        // Restore player's saved custom kit (or clean default kit on very first visit so they can tweak it right away!)
        if (pState.savedKit != null && !pState.savedKit.isEmpty()) {
            FfaKitSanitizer.applyKit(player, pState.savedKit);
        } else {
            FfaKitSanitizer.applyKit(player, FfaKitSanitizer.createDefaultKit());
        }

        Vec3 spawn = getLobbySpawn(level);
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 0.0f, true);
        if (level.getServer() != null) {
            level.getServer().getCommands().sendCommands(player);
        }
        SoundHelper.sendActionBar(player, Component.literal("✦ Kit-Builder Lobby • Build & /enchant your kit, then walk into the Drop Portal!")
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * Saves the player's current sanitized Creative kit (if in lobby) and launches them high into
     * the sky above the active 16×16 chunk arena wearing an unbreakable Elytra (invincible until landing!).
     */
    public boolean dropIntoArena(ServerPlayer player, MinecraftServer server) {
        FfaPlayerState pState = playerStates.get(player.getUUID());
        ServerLevel level = getLevel(server);
        if (pState == null || level == null) {
            return false;
        }
        ensureLobbyAndArenaReady(level);

        if (pState.phase == Phase.KIT_LOBBY) {
            int stripped = FfaKitSanitizer.sanitizePlayer(player, true);
            FfaKitSanitizer.KitSnapshot snap = FfaKitSanitizer.snapshotKit(player);
            if (snap.isEmpty()) {
                snap = FfaKitSanitizer.createDefaultKit();
                player.sendSystemMessage(Component.literal("Empty kit detected — loaded default PvP kit!")
                        .withStyle(ChatFormatting.YELLOW));
            }
            pState.savedKit = snap;
            persistentKits.put(player.getUUID(), snap);
            if (stripped > 0) {
                player.sendSystemMessage(Component.literal("Stripped " + stripped + " banned item(s) before dropping!")
                        .withStyle(ChatFormatting.RED));
            }
        } else if (pState.savedKit == null || pState.savedKit.isEmpty()) {
            pState.savedKit = FfaKitSanitizer.createDefaultKit();
            persistentKits.put(player.getUUID(), pState.savedKit);
        }

        launchSkyDrop(player, level, pState);
        return true;
    }

    private void launchSkyDrop(ServerPlayer player, ServerLevel level, FfaPlayerState pState) {
        if (currentArena == null) {
            return;
        }
        pState.phase = Phase.SKY_DROPPING;
        pState.skyTicks = 0;
        pState.fallGraceTicks = 0;
        pState.lastAttacker = null;

        // Pre-warm a 3x3 chunk radius around drop point so teleport never stalls
        Vec3 dropPos = currentArena.pickSkyDropPos(level.getRandom());
        int dcx = BlockPos.containing(dropPos).getX() >> 4;
        int dcz = BlockPos.containing(dropPos).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(dcx + dx, dcz + dz, ChunkStatus.FULL, true);
            }
        }

        sharedStates.prepareClean(player, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();

        // Equip ONLY the temporary unbreakable Drop Glider Elytra — full custom kit equips ON LANDING!
        ItemStack glider = new ItemStack(Items.ELYTRA);
        glider.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        glider.set(DataComponents.CUSTOM_NAME, Component.literal("✈ FFA Sky-Drop Glider")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        player.setItemSlot(EquipmentSlot.CHEST, glider);
        player.containerMenu.sendAllDataToRemote();

        float yaw = currentArena.yawTowardCenter(dropPos);
        player.teleportTo(level, dropPos.x, dropPos.y, dropPos.z, Set.of(), yaw, 22.0f, true);
        player.setYRot(yaw);
        player.setXRot(22.0f);

        // Give gentle forward glide velocity and engage Elytra flight immediately!
        double rad = Math.toRadians(yaw);
        player.setDeltaMovement(-Math.sin(rad) * 0.45, -0.15, Math.cos(rad) * 0.45);
        if (player.connection != null) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        }
        player.startFallFlying();

        SoundHelper.sendTitle(
                player,
                Component.literal("✈ SKY DROP ✈").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                Component.literal("Invincible in the sky — land to equip your Custom Kit!").withStyle(ChatFormatting.YELLOW),
                5, 45, 10
        );
        SoundHelper.play(player, SoundEvents.ELYTRA_FLYING, 0.8f, 1.15f);
        if (level.getServer() != null) {
            level.getServer().getCommands().sendCommands(player);
        }
        updateBossBar();
    }

    /**
     * Completes a sky-drop landing: removes the temporary glider, equips the player's full
     * saved Custom Kit, grants brief landing fall-damage grace, and enters active FFA combat!
     */
    public void completeSkyLanding(ServerPlayer player, FfaPlayerState pState) {
        pState.phase = Phase.FIGHTING;
        pState.skyTicks = 0;
        pState.fallGraceTicks = 25; // 1.25s post-landing fall/kinetic grace
        player.stopFallFlying();
        player.fallDistance = 0.0;

        FfaKitSanitizer.applyKit(player, pState.savedKit, true);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);

        SoundHelper.sendTitle(
                player,
                Component.literal("⚔ FIGHT! ⚔").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("Unbreakable Kit • Infinite Stacks • Totems Refresh on Kill!").withStyle(ChatFormatting.GOLD),
                0, 30, 8
        );
        SoundHelper.play(player, SoundEvents.ARMOR_EQUIP_DIAMOND.value(), 1.0f, 1.05f);
        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.25f);
        updateBossBar();
    }

    /** Test/audit helper that triggers the exact sky-drop touchdown transition for {@code player}. */
    public boolean completeSkyLandingForTest(ServerPlayer player) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || st.phase != Phase.SKY_DROPPING) {
            return false;
        }
        completeSkyLanding(player, st);
        return true;
    }

    /**
     * Enchants the player's held main-hand item cleanly inside the FFA Kit-Builder Lobby.
     * Supports level {@code 1..maxLevel} (or {@code 0} to remove that enchantment).
     */
    public boolean enchantHeldItem(ServerPlayer player, Holder<Enchantment> enchantmentHolder, int level) {
        if (!isInKitLobby(player.getUUID())) {
            player.sendSystemMessage(Component.literal("You can only use the FFA enchant command while in the FFA Kit-Builder Lobby!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand to enchant it!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (FfaKitSanitizer.isBannedItem(held)) {
            FfaKitSanitizer.sanitizePlayer(player, true);
            return false;
        }
        Enchantment ench = enchantmentHolder.value();
        int maxLevel = ench.getMaxLevel();
        if (level < 0 || level > maxLevel) {
            player.sendSystemMessage(Component.literal("Invalid level " + level + " — max level for ")
                    .withStyle(ChatFormatting.RED)
                    .append(ench.description().copy().withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" is " + maxLevel + "!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (level == 0) {
            ItemEnchantments current = held.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
            mutable.set(enchantmentHolder, 0);
            held.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
            player.containerMenu.sendAllDataToRemote();
            player.sendSystemMessage(Component.literal("Removed ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(ench.description().copy().withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" from ").withStyle(ChatFormatting.YELLOW))
                    .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
            return true;
        }
        if (!ench.canEnchant(held)) {
            player.sendSystemMessage(Component.literal("Cannot apply ")
                    .withStyle(ChatFormatting.RED)
                    .append(ench.description().copy().withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" to ").withStyle(ChatFormatting.RED))
                    .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("!").withStyle(ChatFormatting.RED)));
            return false;
        }
        held.enchant(enchantmentHolder, level);
        player.containerMenu.sendAllDataToRemote();
        SoundHelper.play(player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.9f, 1.15f);
        player.sendSystemMessage(Component.literal("✦ Enchanted ")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(held.getHoverName().copy().withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" with ").withStyle(ChatFormatting.GRAY))
                .append(Enchantment.getFullname(enchantmentHolder, level).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.LIGHT_PURPLE)));
        return true;
    }

    public boolean clearHeldEnchantments(ServerPlayer player) {
        if (!isInKitLobby(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Use /ench clear inside the FFA Kit-Builder Lobby!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand first!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        held.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        player.containerMenu.sendAllDataToRemote();
        player.sendSystemMessage(Component.literal("Cleared enchantments from ")
                .withStyle(ChatFormatting.YELLOW)
                .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
        return true;
    }

    public boolean saveCurrentKit(ServerPlayer player) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || st.phase != Phase.KIT_LOBBY) {
            player.sendSystemMessage(Component.literal("Return to the FFA Kit-Builder Lobby (/ffa lobby) to save your kit!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        FfaKitSanitizer.sanitizePlayer(player, true);
        FfaKitSanitizer.KitSnapshot snap = FfaKitSanitizer.snapshotKit(player);
        if (snap.isEmpty()) {
            player.sendSystemMessage(Component.literal("Your inventory is empty — grab items from Creative first!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        st.savedKit = snap;
        persistentKits.put(player.getUUID(), snap);
        SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        player.sendSystemMessage(Component.literal("✦ Custom FFA Kit saved! Walk into the Drop Portal or run /ffa drop to fight!")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        return true;
    }

    public boolean loadStarterKitInLobby(ServerPlayer player) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || st.phase != Phase.KIT_LOBBY) {
            player.sendSystemMessage(Component.literal("Use /ffa starter inside the FFA Kit-Builder Lobby!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        FfaKitSanitizer.KitSnapshot starter = FfaKitSanitizer.createDefaultKit();
        st.savedKit = starter;
        persistentKits.put(player.getUUID(), starter);
        FfaKitSanitizer.applyKit(player, starter);
        SoundHelper.play(player, SoundEvents.ARMOR_EQUIP_DIAMOND.value(), 0.9f, 1.1f);
        player.sendSystemMessage(Component.literal("✦ Loaded balanced starter PvP kit — customize & /enchant it however you like!")
                .withStyle(ChatFormatting.AQUA));
        return true;
    }

    public boolean clearLobbyInventory(ServerPlayer player) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null || st.phase != Phase.KIT_LOBBY) {
            player.sendSystemMessage(Component.literal("Use /ffa clear inside the FFA Kit-Builder Lobby!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        player.getInventory().clearContent();
        player.containerMenu.sendAllDataToRemote();
        player.sendSystemMessage(Component.literal("Cleared your kit workspace — open Creative (E) to build fresh!")
                .withStyle(ChatFormatting.YELLOW));
        return true;
    }

    public boolean returnToLobby(ServerPlayer player, MinecraftServer server) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        ServerLevel level = getLevel(server);
        if (st == null || level == null) {
            return false;
        }
        sendToKitLobby(player, level, st);
        updateBossBar();
        return true;
    }

    public void adminResetRotationTimer() {
        ticksUntilRotation = ROTATION_INTERVAL_TICKS;
        updateBossBar();
    }

    public int adminClearVoidBlocks(MinecraftServer server) {
        ServerLevel arenaLevel = resolveArenaLevel(server);
        int cleared = voidPlacedBlocks.size();
        if (arenaLevel != null && !voidPlacedBlocks.isEmpty()) {
            for (BlockPos bp : voidPlacedBlocks) {
                arenaLevel.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            voidPlacedBlocks.clear();
        }
        return cleared;
    }

    public void adminGiveOpKit(ServerPlayer player) {
        FfaKitSanitizer.KitSnapshot opKit = FfaKitSanitizer.createDefaultKit();
        FfaKitSanitizer.applyKit(player, opKit);
        // Upgrade armor & sword to unbreakable Netherite + bonus infinite Wind Charges & Totem!
        ItemStack helm = new ItemStack(Items.NETHERITE_HELMET);
        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        FfaKitSanitizer.makeUnbreakableIfDamageable(helm);
        FfaKitSanitizer.makeUnbreakableIfDamageable(chest);
        FfaKitSanitizer.makeUnbreakableIfDamageable(legs);
        FfaKitSanitizer.makeUnbreakableIfDamageable(boots);
        FfaKitSanitizer.makeUnbreakableIfDamageable(sword);
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.getInventory().setItem(0, sword);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 64));
        player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 16));
        player.getInventory().add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 8));
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st != null) {
            FfaKitSanitizer.KitSnapshot snap = FfaKitSanitizer.snapshotKit(player);
            st.savedKit = snap;
            persistentKits.put(player.getUUID(), snap);
        }
        player.containerMenu.sendAllDataToRemote();
    }

    /**
     * Picks a brand-new random <b>16×16 chunk (256 chunks = 256×256 blocks)</b> slice from
     * {@code finlandia:ffa_source}, copies every chunk's blocks, biomes, heightmaps, and sky/block
     * light cleanly into the fixed pure-void arena chunks so EVERYTHING outside the 1-block
     * {@code NothingBlock} perimeter walls is <b>100% pure open void</b>, and sky-drops active fighters!
     */
    public FfaArenaSlice rotateArenaSlice(ServerLevel passedLevel, MinecraftServer server, boolean announceAndRedrop) {
        MinecraftServer srv = server != null ? server : (passedLevel != null ? passedLevel.getServer() : null);
        ServerLevel arenaLevel = srv != null ? resolveArenaLevel(srv) : passedLevel;
        ServerLevel sourceLevel = srv != null ? resolveSourceLevel(srv) : passedLevel;
        if (arenaLevel == null || sourceLevel == null) {
            return null;
        }

        int dstOriginCX = getFixedArenaChunkX(arenaLevel);
        int dstOriginCZ = getFixedArenaChunkZ(arenaLevel);

        int srcOriginCX;
        int srcOriginCZ;
        if (hasPendingSource) {
            srcOriginCX = pendingSourceCX;
            srcOriginCZ = pendingSourceCZ;
            hasPendingSource = false;
            pendingPrewarmIndex = 0;
        } else {
            int[] picked = pickGoodSourceOrigin(sourceLevel);
            srcOriginCX = picked[0];
            srcOriginCZ = picked[1];
        }

        // Clear any blocks players bridged out into the 50-block open-void zone during the previous rotation
        if (!voidPlacedBlocks.isEmpty()) {
            for (BlockPos bp : voidPlacedBlocks) {
                arenaLevel.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            voidPlacedBlocks.clear();
        }

        // Sweep stray dropped items / arrows / non-player entities across the arena + 50-block void buffer
        int arenaMinX = dstOriginCX << 4;
        int arenaMaxX = ((dstOriginCX + FfaArenaSlice.CHUNKS_PER_SIDE) << 4) - 1;
        int arenaMinZ = dstOriginCZ << 4;
        int arenaMaxZ = ((dstOriginCZ + FfaArenaSlice.CHUNKS_PER_SIDE) << 4) - 1;
        int sweepPad = OUT_OF_BOUNDS_VOID_BUFFER + 16;
        AABB arenaBox = new AABB(arenaMinX - sweepPad, arenaLevel.getMinY(), arenaMinZ - sweepPad,
                arenaMaxX + sweepPad, arenaLevel.getMaxY(), arenaMaxZ + sweepPad);
        for (Entity e : arenaLevel.getEntities((Entity) null, arenaBox,
                ent -> !(ent instanceof Player) && !ent.entityTags().contains(FFA_ENTITY_TAG))) {
            e.discard();
        }

        // Copy all 16×16 (256) source chunks cleanly into the fixed pure-void cutout chunks!
        long t0 = System.currentTimeMillis();
        LevelLightEngine srcLight = sourceLevel.getLightEngine();
        ThreadedLevelLightEngine dstLight = arenaLevel.getChunkSource().getLightEngine();
        int exactMinY = 320;
        int exactMaxY = -64;
        List<LevelChunk> copiedChunks = new ArrayList<>(FfaArenaSlice.TOTAL_CHUNKS);
        List<CompletableFuture<?>> lightFutures = new ArrayList<>(FfaArenaSlice.TOTAL_CHUNKS);
        boolean hasWatchers = !arenaLevel.players().isEmpty();

        for (int dx = 0; dx < FfaArenaSlice.CHUNKS_PER_SIDE; dx++) {
            for (int dz = 0; dz < FfaArenaSlice.CHUNKS_PER_SIDE; dz++) {
                int sCX = srcOriginCX + dx;
                int sCZ = srcOriginCZ + dz;
                int dCX = dstOriginCX + dx;
                int dCZ = dstOriginCZ + dz;

                LevelChunk srcChunk = (LevelChunk) sourceLevel.getChunk(sCX, sCZ, ChunkStatus.FULL, true);
                LevelChunk dstChunk = (LevelChunk) arenaLevel.getChunk(dCX, dCZ, ChunkStatus.FULL, true);

                copyChunkCutout(srcChunk, srcLight, dstChunk, dstLight);
                copiedChunks.add(dstChunk);
                if (hasWatchers) {
                    lightFutures.add(dstLight.waitForPendingTasks(dCX, dCZ));
                }

                // Sample surface height across the copied chunk
                int sy = dstChunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8);
                if (sy > arenaLevel.getMinY() + 1) {
                    exactMinY = Math.min(exactMinY, sy);
                    exactMaxY = Math.max(exactMaxY, sy);
                }
            }
        }
        dstLight.tryScheduleUpdate();

        // Flush queued light updates briefly when real players are watching, then broadcast chunk packets!
        if (hasWatchers) {
            try {
                CompletableFuture.allOf(lightFutures.toArray(new CompletableFuture[0]))
                        .get(1500L, TimeUnit.MILLISECONDS);
            } catch (Exception ignored) {
                // Best-effort flush; vanilla light engine finishes asynchronously if still pending
            }
            for (LevelChunk dstChunk : copiedChunks) {
                ClientboundLevelChunkWithLightPacket pkt = new ClientboundLevelChunkWithLightPacket(dstChunk, dstLight, null, null);
                for (ServerPlayer viewer : arenaLevel.players()) {
                    if (viewer.connection != null) {
                        viewer.connection.send(pkt);
                    }
                }
            }
        }

        if (exactMinY > exactMaxY) {
            exactMinY = 62;
            exactMaxY = 80;
        }
        rotationCount++;
        FfaArenaSlice next = new FfaArenaSlice(
                rotationCount,
                dstOriginCX,
                dstOriginCZ,
                srcOriginCX,
                srcOriginCZ,
                Math.max(-50, exactMinY),
                Math.max(66, exactMaxY)
        );
        currentArena = next;
        ticksUntilRotation = ROTATION_INTERVAL_TICKS;

        // Pure open void immediately outside the 16×16 chunks! Remove any legacy NothingBlock walls on upgraded worlds.
        if (!legacyWallsCleared) {
            clearLegacyPerimeterBorderIfPresent(arenaLevel, next);
            legacyWallsCleared = true;
        }

        long elapsedMs = System.currentTimeMillis() - t0;
        FinlandiaMod.LOGGER.info("Generated FFA 16x16 (256-chunk) open-void cutout #{} in {}ms: void chunks ({}..{}, {}..{}) <- source ({}..{}, {}..{}), skyDropY={}.",
                next.rotationNumber(), elapsedMs,
                next.originChunkX(), next.originChunkX() + FfaArenaSlice.CHUNKS_PER_SIDE - 1,
                next.originChunkZ(), next.originChunkZ() + FfaArenaSlice.CHUNKS_PER_SIDE - 1,
                next.sourceOriginChunkX(), next.sourceOriginChunkX() + FfaArenaSlice.CHUNKS_PER_SIDE - 1,
                next.sourceOriginChunkZ(), next.sourceOriginChunkZ() + FfaArenaSlice.CHUNKS_PER_SIDE - 1,
                next.skyDropY());

        if (announceAndRedrop && srv != null) {
            broadcast(srv, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
            broadcast(srv, Component.literal("  ✦ NEW 16×16 CHUNK FFA ARENA (#" + next.rotationNumber() + ")! ✦")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            broadcast(srv, Component.literal("  256 fresh Overworld chunks floating in pure void — sky-dropping now!")
                    .withStyle(ChatFormatting.YELLOW));
            broadcast(srv, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

            for (FfaPlayerState st : playerStates.values()) {
                ServerPlayer sp = srv.getPlayerList().getPlayer(st.uuid);
                if (sp == null) {
                    continue;
                }
                if (st.phase == Phase.FIGHTING || st.phase == Phase.SKY_DROPPING) {
                    launchSkyDrop(sp, arenaLevel, st);
                } else {
                    SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 1.2f);
                }
            }
        }
        updateBossBar();
        return next;
    }

    /**
     * Picks a random 16×16 chunk source origin in {@code sourceLevel} with rich walkable land
     * (avoiding open ocean and always jumping far from the previous rotation).
     */
    private int[] pickGoodSourceOrigin(ServerLevel sourceLevel) {
        RandomSource rng = sourceLevel.getRandom();
        int prevSrcCX = currentArena != null ? currentArena.sourceOriginChunkX() : 0;
        int prevSrcCZ = currentArena != null ? currentArena.sourceOriginChunkZ() : 0;

        int chosenCX = prevSrcCX + 64;
        int chosenCZ = prevSrcCZ + 64;
        int bestLandScore = -1;

        int[][] probes = {{0, 0}, {7, 0}, {15, 0}, {0, 7}, {7, 7}, {15, 7}, {0, 15}, {7, 15}, {15, 15}};
        for (int attempt = 0; attempt < 5; attempt++) {
            int stepX = (rng.nextBoolean() ? 1 : -1) * (48 + rng.nextInt(180));
            int stepZ = (rng.nextBoolean() ? 1 : -1) * (48 + rng.nextInt(180));
            int candCX = prevSrcCX + stepX;
            int candCZ = prevSrcCZ + stepZ;
            if (Math.abs(candCX) > 15000) candCX = (candCX > 0 ? 1 : -1) * (80 + rng.nextInt(240));
            if (Math.abs(candCZ) > 15000) candCZ = (candCZ > 0 ? 1 : -1) * (80 + rng.nextInt(240));

            var generator = sourceLevel.getChunkSource().getGenerator();
            var randomState = sourceLevel.getChunkSource().randomState();
            int landHits = 0;
            for (int[] pr : probes) {
                int wx = ((candCX + pr[0]) << 4) + 8;
                int wz = ((candCZ + pr[1]) << 4) + 8;
                int solidY = generator.getBaseHeight(wx, wz, Heightmap.Types.OCEAN_FLOOR_WG, sourceLevel, randomState);
                if (solidY >= 63) {
                    landHits++;
                }
            }
            if (landHits > bestLandScore) {
                bestLandScore = landHits;
                chosenCX = candCX;
                chosenCZ = candCZ;
                if (landHits >= 6) {
                    break;
                }
            }
        }
        return new int[]{chosenCX, chosenCZ};
    }

    /**
     * Copies every {@link LevelChunkSection} (blocks + biomes), clears block entities, primes all
     * 4 heightmaps, and clones SKY + BLOCK lighting cleanly from {@code srcChunk} into {@code dstChunk}.
     */
    private static void copyChunkCutout(
            LevelChunk srcChunk,
            LevelLightEngine srcLight,
            LevelChunk dstChunk,
            ThreadedLevelLightEngine dstLight
    ) {
        dstChunk.clearAllBlockEntities();
        LevelChunkSection[] srcSecs = srcChunk.getSections();
        LevelChunkSection[] dstSecs = dstChunk.getSections();
        int count = Math.min(srcSecs.length, dstSecs.length);
        ChunkPos srcPos = srcChunk.getPos();
        ChunkPos dstPos = dstChunk.getPos();
        int minSecY = dstChunk.getMinSectionY();

        dstLight.setLightEnabled(dstPos, true);
        dstLight.retainData(dstPos, true);

        for (int i = 0; i < count; i++) {
            LevelChunkSection copied = srcSecs[i].copy();
            dstSecs[i] = copied;

            SectionPos srcSecPos = SectionPos.of(srcPos, minSecY + i);
            SectionPos dstSecPos = SectionPos.of(dstPos, minSecY + i);
            dstLight.updateSectionStatus(dstSecPos, copied.hasOnlyAir());

            DataLayer sky = srcLight.getLayerListener(LightLayer.SKY).getDataLayerData(srcSecPos);
            if (sky != null) {
                dstLight.queueSectionData(LightLayer.SKY, dstSecPos, sky.copy());
            }
            DataLayer block = srcLight.getLayerListener(LightLayer.BLOCK).getDataLayerData(srcSecPos);
            if (block != null) {
                dstLight.queueSectionData(LightLayer.BLOCK, dstSecPos, block.copy());
            }
        }

        Heightmap.primeHeightmaps(dstChunk, ALL_HEIGHTMAPS);
        dstChunk.markUnsaved();
    }

    /**
     * Ensures the area immediately outside the 16×16 cutout is <b>100% PURE OPEN VOID</b>.
     * On worlds upgraded from older builds that placed {@link FinlandiaBlocks#NOTHING_BLOCK} perimeter
     * walls around the cutout, strips those legacy walls cleanly back to {@link Blocks#AIR}.
     * On fresh worlds this is a single instant O(1) block check!
     */
    private static void clearLegacyPerimeterBorderIfPresent(ServerLevel level, FfaArenaSlice arena) {
        BlockPos probe = new BlockPos(arena.minBlockX() - 1, 80, arena.minBlockZ());
        level.getChunk(probe.getX() >> 4, probe.getZ() >> 4, ChunkStatus.FULL, true);
        if (!level.getBlockState(probe).is(FinlandiaBlocks.NOTHING_BLOCK)) {
            return; // Already pure open void!
        }

        BlockState air = Blocks.AIR.defaultBlockState();
        int bottomY = level.getMinY();
        int topY = Math.min(level.getMaxY() - 1, 318);
        int origCX = arena.originChunkX();
        int origCZ = arena.originChunkZ();
        int side = FfaArenaSlice.CHUNKS_PER_SIDE;
        List<LevelChunk> touched = new ArrayList<>(side * 4 + 4);

        for (int dx = 0; dx < side; dx++) {
            LevelChunk northChunk = (LevelChunk) level.getChunk(origCX + dx, origCZ - 1, ChunkStatus.FULL, true);
            fillChunkWallSliceZ(northChunk, 15, bottomY, topY, air);
            touched.add(northChunk);

            LevelChunk southChunk = (LevelChunk) level.getChunk(origCX + dx, origCZ + side, ChunkStatus.FULL, true);
            fillChunkWallSliceZ(southChunk, 0, bottomY, topY, air);
            touched.add(southChunk);
        }
        for (int dz = 0; dz < side; dz++) {
            LevelChunk westChunk = (LevelChunk) level.getChunk(origCX - 1, origCZ + dz, ChunkStatus.FULL, true);
            fillChunkWallSliceX(westChunk, 15, bottomY, topY, air);
            touched.add(westChunk);

            LevelChunk eastChunk = (LevelChunk) level.getChunk(origCX + side, origCZ + dz, ChunkStatus.FULL, true);
            fillChunkWallSliceX(eastChunk, 0, bottomY, topY, air);
            touched.add(eastChunk);
        }
        int[][] corners = {
                {origCX - 1, origCZ - 1, 15, 15},
                {origCX + side, origCZ - 1, 0, 15},
                {origCX - 1, origCZ + side, 15, 0},
                {origCX + side, origCZ + side, 0, 0}
        };
        for (int[] c : corners) {
            LevelChunk cc = (LevelChunk) level.getChunk(c[0], c[1], ChunkStatus.FULL, true);
            fillChunkColumn(cc, c[2], c[3], bottomY, topY, air);
            touched.add(cc);
        }

        ThreadedLevelLightEngine light = level.getChunkSource().getLightEngine();
        for (LevelChunk ch : touched) {
            ChunkPos cp = ch.getPos();
            light.setLightEnabled(cp, true);
            LevelChunkSection[] secs = ch.getSections();
            int minSecY = ch.getMinSectionY();
            for (int si = 0; si < secs.length; si++) {
                if (secs[si] != null) {
                    light.updateSectionStatus(SectionPos.of(cp, minSecY + si), secs[si].hasOnlyAir());
                }
            }
            Heightmap.primeHeightmaps(ch, ALL_HEIGHTMAPS);
            ch.markUnsaved();
            if (!level.players().isEmpty()) {
                ClientboundLevelChunkWithLightPacket pkt = new ClientboundLevelChunkWithLightPacket(ch, light, null, null);
                for (ServerPlayer viewer : level.players()) {
                    if (viewer.connection != null) {
                        viewer.connection.send(pkt);
                    }
                }
            }
        }
        light.tryScheduleUpdate();
        FinlandiaMod.LOGGER.info("Cleared legacy FFA NothingBlock walls -> 100% pure open void outside 16x16 cutout.");
    }

    private static void fillChunkWallSliceZ(LevelChunk chunk, int lz, int bottomY, int topY, BlockState state) {
        LevelChunkSection[] sections = chunk.getSections();
        int chunkMinY = chunk.getMinY();
        for (int si = 0; si < sections.length; si++) {
            int secBaseY = chunkMinY + (si << 4);
            if (secBaseY + 15 < bottomY || secBaseY > topY) continue;
            LevelChunkSection sec = sections[si];
            int ly0 = Math.max(0, bottomY - secBaseY);
            int ly1 = Math.min(15, topY - secBaseY);
            for (int ly = ly0; ly <= ly1; ly++) {
                for (int lx = 0; lx < 16; lx++) {
                    sec.setBlockState(lx, ly, lz, state, false);
                }
            }
        }
    }

    private static void fillChunkWallSliceX(LevelChunk chunk, int lx, int bottomY, int topY, BlockState state) {
        LevelChunkSection[] sections = chunk.getSections();
        int chunkMinY = chunk.getMinY();
        for (int si = 0; si < sections.length; si++) {
            int secBaseY = chunkMinY + (si << 4);
            if (secBaseY + 15 < bottomY || secBaseY > topY) continue;
            LevelChunkSection sec = sections[si];
            int ly0 = Math.max(0, bottomY - secBaseY);
            int ly1 = Math.min(15, topY - secBaseY);
            for (int ly = ly0; ly <= ly1; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    sec.setBlockState(lx, ly, lz, state, false);
                }
            }
        }
    }

    private static void fillChunkColumn(LevelChunk chunk, int lx, int lz, int bottomY, int topY, BlockState state) {
        LevelChunkSection[] sections = chunk.getSections();
        int chunkMinY = chunk.getMinY();
        for (int si = 0; si < sections.length; si++) {
            int secBaseY = chunkMinY + (si << 4);
            if (secBaseY + 15 < bottomY || secBaseY > topY) continue;
            LevelChunkSection sec = sections[si];
            int ly0 = Math.max(0, bottomY - secBaseY);
            int ly1 = Math.min(15, topY - secBaseY);
            for (int ly = ly0; ly <= ly1; ly++) {
                sec.setBlockState(lx, ly, lz, state, false);
            }
        }
    }

    /**
     * Builds the enclosed Quartz &amp; Glass Sky Kit-Builder Lobby with
     * the glowing Drop Portal, Enchanting Table decor, interactive NPCs, and hologram guide.
     */
    private static void buildKitLobby(ServerLevel level) {
        BlockPos lc = getLobbyCenter(level);
        int cx = lc.getX();
        int cy = lc.getY();
        int cz = lc.getZ();

        // Force-load 3x3 chunks around Lobby
        int lcx = cx >> 4;
        int lcz = cz >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setChunkForced(lcx + dx, lcz + dz, true);
                level.getChunk(lcx + dx, lcz + dz, ChunkStatus.FULL, true);
            }
        }

        // Remove any prior lobby entities
        AABB cleanBox = new AABB(cx - 20, cy - 5, cz - 20, cx + 20, cy + 16, cz + 20);
        for (Entity e : level.getEntities((Entity) null, cleanBox, ent -> ent.entityTags().contains(FFA_ENTITY_TAG))) {
            e.discard();
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -LOBBY_HALF_SIZE; dx <= LOBBY_HALF_SIZE; dx++) {
            for (int dz = -LOBBY_HALF_SIZE; dz <= LOBBY_HALF_SIZE; dz++) {
                boolean edge = Math.abs(dx) == LOBBY_HALF_SIZE || Math.abs(dz) == LOBBY_HALF_SIZE;
                boolean innerRing = Math.abs(dx) == LOBBY_HALF_SIZE - 1 || Math.abs(dz) == LOBBY_HALF_SIZE - 1;

                // Floor
                Block floor = edge ? Blocks.POLISHED_DEEPSLATE
                        : (innerRing ? Blocks.SEA_LANTERN
                        : (((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.QUARTZ_BLOCK));
                level.setBlock(pos.set(cx + dx, cy, cz + dz), floor.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

                // Clear interior + glass ceiling
                for (int dy = 1; dy < LOBBY_HEIGHT; dy++) {
                    Block wall = edge
                            ? (dy == 1 || dy == LOBBY_HEIGHT - 1 ? Blocks.QUARTZ_PILLAR : Blocks.GLASS)
                            : Blocks.AIR;
                    level.setBlock(pos.set(cx + dx, cy + dy, cz + dz), wall.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                Block roof = edge ? Blocks.POLISHED_DEEPSLATE : Blocks.GLASS;
                level.setBlock(pos.set(cx + dx, cy + LOBBY_HEIGHT, cz + dz), roof.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        // Glowing Drop-Into-Arena Portal Arch at North end (Z = -10..-7)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -10; dz <= -7; dz++) {
                boolean frame = Math.abs(dx) == 3;
                level.setBlock(pos.set(cx + dx, cy, cz + dz),
                        (frame ? Blocks.DIAMOND_BLOCK : Blocks.STAINED_GLASS.cyan()).defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(pos.set(cx + dx, cy - 1, cz + dz),
                        Blocks.SEA_LANTERN.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (Math.abs(dx) == 3) {
                for (int dy = 1; dy <= 5; dy++) {
                    level.setBlock(pos.set(cx + dx, cy + dy, cz - 8), Blocks.QUARTZ_PILLAR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            } else {
                level.setBlock(pos.set(cx + dx, cy + 5, cz - 8), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        // Decorative Enchanting Table + Anvil stations on East & West wings
        level.setBlock(pos.set(cx - 7, cy + 1, cz), Blocks.ENCHANTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos.set(cx - 9, cy + 1, cz - 1), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos.set(cx - 9, cy + 1, cz), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos.set(cx - 9, cy + 1, cz + 1), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(pos.set(cx + 7, cy + 1, cz), Blocks.ANVIL.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

        // NPC 1: Drop Into Arena (right beside portal)
        spawnLobbyNpc(level, cx + 4.5, cy + 1.0, cz - 5.5, 40.0f,
                Component.literal("⚔ DROP INTO ARENA!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                NPC_DROP_TAG);

        // NPC 2: Game Selector / Return to Hub
        spawnLobbyNpc(level, cx - 4.5, cy + 1.0, cz - 5.5, -40.0f,
                Component.literal("★ Game Selector / Hub").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                NPC_MENU_TAG);

        // Hologram 1: Above Drop Portal
        spawnLobbyHologram(level, cx + 0.5, cy + 6.4, cz - 8.0,
                Component.literal("✈ DROP INTO 16×16 CHUNK FFA ARENA ✈").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                        .append(Component.literal("\n"))
                        .append(Component.literal("Walk in to save your Kit & Sky-Drop with Elytra!").withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Open Void Edge (>50b = Wither!) • Unbreakable & Infinite Stacks!").withStyle(ChatFormatting.GREEN)));

        // Hologram 2: Center Kit Builder Guide
        spawnLobbyHologram(level, cx + 0.5, cy + 4.5, cz - 0.5,
                Component.literal("⚔ FFA KIT-BUILDER LOBBY ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal("\n"))
                        .append(Component.literal("Open Creative (E) to craft your custom kit (NO command items!)").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Hold any gear & type ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("/enchant <name> [level]").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                        .append(Component.literal(" (or /ench)").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Unbreakable Gear • Infinite Wind Charges/Pearls • Totems Refresh on Kill!").withStyle(ChatFormatting.AQUA)));
    }

    private static void spawnLobbyNpc(ServerLevel level, double x, double y, double z, float yaw, Component name, String tag) {
        Villager npc = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        if (npc == null) {
            return;
        }
        npc.setPos(x, y, z);
        npc.setYRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setNoAi(true);
        npc.setSilent(true);
        npc.setPermanentlyInvulnerable(true);
        npc.setPersistenceRequired();
        npc.setCustomName(name);
        npc.setCustomNameVisible(true);
        npc.addTag(FFA_ENTITY_TAG);
        npc.addTag(tag);
        level.addFreshEntity(npc);
    }

    private static void spawnLobbyHologram(ServerLevel level, double x, double y, double z, Component text) {
        Display.TextDisplay holo = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
        if (holo == null) {
            return;
        }
        holo.setPos(x, y, z);
        holo.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        holo.setNoGravity(true);
        holo.setPermanentlyInvulnerable(true);
        holo.addTag(FFA_ENTITY_TAG);
        holo.setText(text);
        level.addFreshEntity(holo);
    }

    // --- Tick Loop ---

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        // Smoothly pre-warm the initial 16×16 (256-chunk) arena in the background (4 chunks/tick -> ~3s)
        // so server boot is instant and the very first player into FFA gets an instant arena with zero stall!
        if (lobbyBuilt && currentArena == null) {
            ServerLevel sourceLevel = resolveSourceLevel(server);
            ServerLevel arenaLevel = resolveArenaLevel(server);
            if (sourceLevel != null && arenaLevel != null) {
                if (!hasPendingSource) {
                    int[] firstSrc = pickGoodSourceOrigin(sourceLevel);
                    pendingSourceCX = firstSrc[0];
                    pendingSourceCZ = firstSrc[1];
                    pendingPrewarmIndex = 0;
                    hasPendingSource = true;
                }
                for (int k = 0; k < 4 && pendingPrewarmIndex < FfaArenaSlice.TOTAL_CHUNKS; k++) {
                    int dx = pendingPrewarmIndex / FfaArenaSlice.CHUNKS_PER_SIDE;
                    int dz = pendingPrewarmIndex % FfaArenaSlice.CHUNKS_PER_SIDE;
                    sourceLevel.getChunk(pendingSourceCX + dx, pendingSourceCZ + dz, ChunkStatus.FULL, true);
                    pendingPrewarmIndex++;
                }
                if (pendingPrewarmIndex >= FfaArenaSlice.TOTAL_CHUNKS) {
                    rotateArenaSlice(arenaLevel, server, false);
                }
            }
        }
        if (participants.isEmpty()) {
            return;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        ensureLobbyAndArenaReady(level);

        // 1. 10-minute (12,000-tick) 16×16 chunk arena rotation countdown + smooth background pre-warm
        ticksUntilRotation--;
        if (ticksUntilRotation <= PREWARM_WINDOW_TICKS && ticksUntilRotation > 0) {
            ServerLevel sourceLevel = resolveSourceLevel(server);
            if (sourceLevel != null) {
                if (!hasPendingSource) {
                    int[] nextSrc = pickGoodSourceOrigin(sourceLevel);
                    pendingSourceCX = nextSrc[0];
                    pendingSourceCZ = nextSrc[1];
                    pendingPrewarmIndex = 0;
                    hasPendingSource = true;
                }
                for (int k = 0; k < PREWARM_CHUNKS_PER_TICK && pendingPrewarmIndex < FfaArenaSlice.TOTAL_CHUNKS; k++) {
                    int dx = pendingPrewarmIndex / FfaArenaSlice.CHUNKS_PER_SIDE;
                    int dz = pendingPrewarmIndex % FfaArenaSlice.CHUNKS_PER_SIDE;
                    sourceLevel.getChunk(pendingSourceCX + dx, pendingSourceCZ + dz, ChunkStatus.FULL, true);
                    pendingPrewarmIndex++;
                }
            }
        }
        if (ticksUntilRotation <= 0) {
            rotateArenaSlice(level, server, true);
        } else if ((ticksUntilRotation % 20) == 0) {
            int secsLeft = ticksUntilRotation / 20;
            if (secsLeft == 60 || secsLeft == 30 || secsLeft == 10 || (secsLeft >= 1 && secsLeft <= 5)) {
                broadcast(server, Component.literal("⏱ New 16×16 chunk FFA arena in ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(secsLeft + "s").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
            }
            updateBossBar();
        }

        BlockPos lc = getLobbyCenter(level);
        Vec3 lobbySpawn = getLobbySpawn(level);
        AABB dropBox = getDropPortalBox(level);

        // 2. Shimmering Drop Portal particles in Kit Lobby
        if ((tickCount % 5L) == 0L) {
            level.sendParticles(ParticleTypes.END_ROD,
                    lc.getX() + 0.5, lc.getY() + 2.2, lc.getZ() - 8.0,
                    6, 1.8, 1.4, 1.0, 0.02);
        }

        // 3. Per-player tick logic
        boolean sanitizeTick = (tickCount % 4L) == 0L;
        boolean refillTick = (tickCount & 1L) == 0L;
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            FfaPlayerState st = playerStates.get(uuid);
            if (player == null || st == null) {
                continue;
            }
            if (player.level() != level) {
                continue;
            }

            switch (st.phase) {
                case KIT_LOBBY -> {
                    if (player.gameMode.getGameModeForPlayer() != GameType.CREATIVE) {
                        player.setGameMode(GameType.CREATIVE);
                    }
                    if (sanitizeTick) {
                        FfaKitSanitizer.sanitizePlayer(player, true);
                    }
                    // Keep player inside the Kit-Builder Hall
                    if (Math.abs(player.getX() - (lc.getX() + 0.5)) > LOBBY_HALF_SIZE - 0.8
                            || Math.abs(player.getZ() - (lc.getZ() + 0.5)) > LOBBY_HALF_SIZE - 0.8
                            || player.getY() < lc.getY() + 0.5
                            || player.getY() > lc.getY() + LOBBY_HEIGHT - 1.0) {
                        player.teleportTo(level, lobbySpawn.x, lobbySpawn.y, lobbySpawn.z, Set.of(), 180.0f, 0.0f, true);
                    }
                    // Entering the glowing Drop Portal launches Sky-Drop immediately!
                    if (dropBox.contains(player.position())) {
                        dropIntoArena(player, server);
                    }
                }
                case SKY_DROPPING -> {
                    st.skyTicks++;
                    player.fallDistance = 0.0;
                    player.getFoodData().setFoodLevel(20);
                    player.getFoodData().setSaturation(0.0f);
                    boolean outOfBounds = enforceVoidOutOfBoundsWither(player, st);

                    // Keep Elytra glide engaged right after launch
                    if (st.skyTicks <= 5 && !player.onGround() && !player.isFallFlying()) {
                        player.startFallFlying();
                    }

                    if (!outOfBounds && (tickCount % 10L) == 0L) {
                        SoundHelper.sendActionBar(player,
                                Component.literal("✈ Gliding down — INVINCIBLE until you land!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    }

                    if (player.getY() < level.getMinY() - 8) {
                        handleFfaDeath(player, st, server, level);
                        continue;
                    }

                    // Landed on ground or water -> immediately equip full Custom Kit & begin FIGHTING!
                    boolean landed = (st.skyTicks >= 6 && (player.onGround() || player.isInWater()))
                            || (currentArena != null && player.getY() <= currentArena.minSurfaceY() - 2
                                && currentArena.isPositionInside(player.getX(), player.getZ()))
                            || st.skyTicks >= 400; // 20s safety fallback
                    if (landed) {
                        completeSkyLanding(player, st);
                    }
                }
                case FIGHTING -> {
                    if (st.fallGraceTicks > 0) {
                        st.fallGraceTicks--;
                        player.fallDistance = 0.0;
                    }
                    if (sanitizeTick) {
                        FfaKitSanitizer.sanitizePlayer(player, true);
                    }
                    if (refillTick && st.savedKit != null) {
                        FfaKitSanitizer.refillInfiniteKitItems(player, st.savedKit);
                    }
                    enforceVoidOutOfBoundsWither(player, st);
                    if (player.getY() < level.getMinY() - 8) {
                        handleFfaDeath(player, st, server, level);
                    }
                }
            }
        }
    }

    /**
     * Enforces the 50-block open-void out-of-bounds zone outside the 16×16 chunk cutout:
     * <ul>
     *   <li>{@code 0..50} blocks into the void: pure open void (no wall, no penalty!)</li>
     *   <li>{@code > 50} blocks into the void: warns <i>"Please return to the arena!"</i> and
     *       applies Wither for {@link #OUT_OF_BOUNDS_WITHER_TICKS} (2 seconds) continuously while in that zone!</li>
     * </ul>
     */
    private boolean enforceVoidOutOfBoundsWither(ServerPlayer player, FfaPlayerState st) {
        if (currentArena == null) {
            return false;
        }
        if (!currentArena.isInOutOfBoundsWitherZone(player.getX(), player.getZ())) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, OUT_OF_BOUNDS_WITHER_TICKS, 1, false, true, true));
        SoundHelper.sendActionBar(player, Component.literal("⚠ Please return to the arena!")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        if ((tickCount - st.lastOobWarnTick) >= 40L) {
            st.lastOobWarnTick = tickCount;
            player.sendSystemMessage(Component.literal("⚠ Please return to the arena!")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            SoundHelper.play(player, SoundEvents.NOTE_BLOCK_BASS.value(), 0.9f, 0.7f);
        }
        return true;
    }

    /** Test/audit helper to invoke the exact kill reward (including Totem refresh) on {@code killer}. */
    public int grantKillRewardForTest(ServerPlayer killer) {
        FfaPlayerState kState = playerStates.get(killer.getUUID());
        if (kState == null) {
            return 0;
        }
        kState.kills++;
        kState.killStreak++;
        return FfaKitSanitizer.refreshTotemsOnKill(killer, kState.savedKit);
    }

    private void handleFfaDeath(ServerPlayer victim, FfaPlayerState vState, MinecraftServer server, ServerLevel level) {
        vState.deaths++;
        vState.killStreak = 0;

        ServerPlayer killer = null;
        if (vState.lastAttacker != null && (tickCount - vState.lastAttackedTick) <= COMBAT_CREDIT_WINDOW_TICKS) {
            killer = server.getPlayerList().getPlayer(vState.lastAttacker);
        }

        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            FfaPlayerState kState = playerStates.get(killer.getUUID());
            if (kState != null) {
                kState.kills++;
                kState.killStreak++;
                // Totems of Undying refresh ONLY when scoring a kill!
                int refreshedTotems = FfaKitSanitizer.refreshTotemsOnKill(killer, kState.savedKit);
                if (refreshedTotems > 0) {
                    killer.sendSystemMessage(Component.literal("✦ Kill Reward: Refreshed " + refreshedTotems + " Totem(s) of Undying!")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                }
            }
            // Reward killer with instant heal + Regeneration II burst
            killer.setHealth(Math.min(killer.getMaxHealth(), killer.getHealth() + 6.0f));
            killer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, true, true));
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.35f);
            broadcast(server, Component.literal("⚔ ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(victim.getName().getString()).withStyle(ChatFormatting.RED))
                    .append(Component.literal(" was eliminated by ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                    .append(Component.literal("!").withStyle(ChatFormatting.GRAY)));
        } else {
            broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.RED)
                    .append(Component.literal(victim.getName().getString()).withStyle(ChatFormatting.RED))
                    .append(Component.literal(" died in FFA!").withStyle(ChatFormatting.GRAY)));
        }

        SoundHelper.sendTitle(
                victim,
                Component.literal("YOU DIED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Back in Kit Lobby — edit kit or jump right back in!").withStyle(ChatFormatting.YELLOW),
                5, 35, 10
        );
        sendToKitLobby(victim, level, vState);
        updateBossBar();
    }

    // --- Event Hooks ---

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        FfaPlayerState st = playerStates.get(victim.getUUID());
        if (st == null) {
            return true;
        }
        // 100% INVINCIBLE in Kit Lobby AND while gliding down in the sky (except out-of-bounds Wither >50b in void!)
        if (st.phase == Phase.KIT_LOBBY) {
            return false;
        }
        if (st.phase == Phase.SKY_DROPPING) {
            boolean oobWither = source.is(DamageTypes.WITHER)
                    && currentArena != null
                    && currentArena.isInOutOfBoundsWitherZone(victim.getX(), victim.getZ());
            return oobWither;
        }
        // Brief landing fall/flyIntoWall grace so fast Elytra touchdown never kills the player
        if (st.fallGraceTicks > 0 && (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL))) {
            return false;
        }
        if (source.getEntity() instanceof ServerPlayer attacker) {
            FfaPlayerState aState = playerStates.get(attacker.getUUID());
            if (aState != null && aState.phase != Phase.FIGHTING) {
                return false;
            }
            st.lastAttacker = attacker.getUUID();
            st.lastAttackedTick = tickCount;
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        FfaPlayerState st = playerStates.get(victim.getUUID());
        if (st == null) {
            return true;
        }
        ServerLevel level = getLevel(victim.level().getServer());
        if (level == null) {
            return true;
        }
        if (st.phase == Phase.KIT_LOBBY) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        if (st.phase == Phase.SKY_DROPPING
                && (currentArena == null || !currentArena.isInOutOfBoundsWitherZone(victim.getX(), victim.getZ()))) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        handleFfaDeath(victim, st, victim.level().getServer(), level);
        return false; // Cancel vanilla death screen & item explosion
    }

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        if (!participants.contains(player.getUUID())) {
            return InteractionResult.PASS;
        }
        if (target.entityTags().contains(NPC_DROP_TAG)) {
            dropIntoArena(player, player.level().getServer());
            return InteractionResult.SUCCESS;
        }
        if (target.entityTags().contains(NPC_MENU_TAG)) {
            GameSelectorMenu.open(player, FinlandiaMod.getArcadeManager());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (target.entityTags().contains(FFA_ENTITY_TAG)) {
            return InteractionResult.FAIL;
        }
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st != null && st.phase != Phase.FIGHTING) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null) {
            return InteractionResult.PASS;
        }
        // Never allow placing blocks, spawning entities, or modifying anything in Kit Lobby or Sky-Drop!
        if (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING) {
            FfaKitSanitizer.sanitizePlayer(player, true);
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        if (FfaKitSanitizer.isBannedItem(held)) {
            FfaKitSanitizer.sanitizePlayer(player, true);
            return InteractionResult.FAIL;
        }
        BlockPos placedPos = hit.getBlockPos().relative(hit.getDirection());
        if (currentArena != null && !currentArena.isBlockWithinPlayableVoidBuffer(placedPos)) {
            return InteractionResult.FAIL;
        }
        if (currentArena != null && !currentArena.isBlockInside(placedPos)) {
            voidPlacedBlocks.add(placedPos.immutable());
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (FfaKitSanitizer.isBannedItem(held)) {
            FfaKitSanitizer.sanitizePlayer(player, true);
            return InteractionResult.FAIL;
        }
        // Block using projectiles/potions/items while inside the Kit-Builder Lobby or Sky-Drop
        if (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        if (st == null) {
            return true;
        }
        if (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING) {
            return false;
        }
        if (currentArena != null && !currentArena.isBlockWithinPlayableVoidBuffer(pos)) {
            return false;
        }
        return !player.level().getBlockState(pos).is(FinlandiaBlocks.NOTHING_BLOCK)
                && !player.level().getBlockState(pos).is(Blocks.BEDROCK);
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
        FfaPlayerState st = playerStates.remove(player.getUUID());
        if (st != null && st.phase == Phase.KIT_LOBBY) {
            FfaKitSanitizer.KitSnapshot snap = FfaKitSanitizer.snapshotKit(player);
            if (!snap.isEmpty()) {
                persistentKits.put(player.getUUID(), snap);
            }
        }
        participants.remove(player.getUUID());
        bossBar.removePlayer(player);
        player.stopFallFlying();
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);
        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }
        if (server != null) {
            server.getCommands().sendCommands(player);
        }
        updateBossBar();
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left FFA.").withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer sp = server != null ? server.getPlayerList().getPlayer(uuid) : null;
            if (sp != null) {
                leave(sp, server, true);
            }
        }
        participants.clear();
        playerStates.clear();
        voidPlacedBlocks.clear();
        bossBar.removeAllPlayers();
        lobbyBuilt = false;
        legacyWallsCleared = false;
        currentArena = null;
        hasPendingSource = false;
        pendingPrewarmIndex = 0;
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        return dropIntoArena(starter, server);
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("Build your custom kit in Creative, enchant held items with /enchant <name> [level] (or /ench), then walk into the Drop Portal!")
                .withStyle(ChatFormatting.AQUA));
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer player, int totalOnline) {
        FfaPlayerState st = playerStates.get(player.getUUID());
        int secs = Math.max(0, (ticksUntilRotation + 19) / 20);
        String phaseLabel = st == null ? "FFA" : switch (st.phase) {
            case KIT_LOBBY -> "Kit-Builder Lobby (Creative)";
            case SKY_DROPPING -> "✈ Sky-Dropping (Invincible)";
            case FIGHTING -> "⚔ Fighting in 16×16 Chunks";
        };
        int kills = st != null ? st.kills : 0;
        int deaths = st != null ? st.deaths : 0;
        int streak = st != null ? st.killStreak : 0;
        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "FFA",
                phaseLabel,
                "New 16×16 Chunks: " + formatClock(secs),
                secs,
                kills,
                deaths,
                streak,
                List.of(),
                List.of(
                        "§7Arena: §b#" + rotationCount + " §7(16×16 Chunks • Void)",
                        "§7K/D: §a" + kills + "§7/§c" + deaths + (streak > 1 ? " §6(" + streak + " streak)" : ""),
                        "§d/enchant §7or §a/ffa drop"
                )
        );
    }

    private void updateBossBar() {
        int secs = Math.max(0, (ticksUntilRotation + 19) / 20);
        int fighting = 0;
        for (FfaPlayerState st : playerStates.values()) {
            if (st.phase != Phase.KIT_LOBBY) {
                fighting++;
            }
        }
        bossBar.setName(Component.literal("⚔ FFA • New 16×16 Chunks in " + formatClock(secs)
                        + " • " + fighting + " Fighting ⚔")
                .withStyle(secs <= 15 ? ChatFormatting.RED : ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, ticksUntilRotation / (float) ROTATION_INTERVAL_TICKS)));
        bossBar.setColor(secs <= 15 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                sp.sendSystemMessage(msg);
            }
        }
    }

    private static String formatClock(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        return m + ":" + (s < 10 ? "0" : "") + s;
    }
}
