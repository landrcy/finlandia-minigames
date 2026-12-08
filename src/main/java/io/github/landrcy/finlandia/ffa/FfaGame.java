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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Custom native Java <b>FFA (Free-For-All)</b> minigame in {@code finlandia:ffa}:
 * <ul>
 *   <li><b>16 Randomly Generated Chunks (4×4 = 64×64 blocks)</b> from a genuine Overworld noise world,
 *       automatically rotating to a fresh 16-chunk slice every <b>10 minutes (600s)</b></li>
 *   <li><b>Creative Mode Kit-Builder Sky Lobby</b> where players freely design custom kits
 *       (strictly <b>NO</b> command blocks, barriers, spawn eggs, or OP/NBT exploit items!) and
 *       enchant held items via {@code /enchant <enchantment> [level]} (or {@code /ench}, {@code /ffa enchant})</li>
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

        FfaPlayerState(UUID uuid) {
            this.uuid = uuid;
        }
    }

    public static final int ROTATION_INTERVAL_SECONDS = 600; // 10 minutes!
    public static final int ROTATION_INTERVAL_TICKS = ROTATION_INTERVAL_SECONDS * 20; // 12,000 ticks
    public static final BlockPos LOBBY_CENTER = new BlockPos(0, 260, 0);
    public static final Vec3 LOBBY_SPAWN = new Vec3(0.5, 261.0, 4.5);
    private static final int LOBBY_HALF_SIZE = 12;
    private static final int LOBBY_HEIGHT = 9;
    private static final AABB DROP_PORTAL_BOX = new AABB(-2.5, 260.5, -10.5, 3.5, 265.5, -6.5);
    private static final String FFA_ENTITY_TAG = "finlandia_ffa_entity";
    private static final String NPC_DROP_TAG = "finlandia_ffa_drop_npc";
    private static final String NPC_MENU_TAG = "finlandia_ffa_menu_npc";
    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Map<UUID, FfaPlayerState> playerStates = new LinkedHashMap<>();
    private final Map<UUID, FfaKitSanitizer.KitSnapshot> persistentKits = new HashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ FFA • 16-Chunk Rotation: 10:00 ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private boolean lobbyBuilt = false;
    private FfaArenaSlice currentArena = null;
    private int rotationCount = 0;
    private int ticksUntilRotation = ROTATION_INTERVAL_TICKS;
    private long tickCount = 0L;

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
        return "16-Chunk Rotating World PvP • Creative Custom Kits & Elytra Sky-Drop!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "16 randomly generated world chunks (4x4) rotating every 10 min!",
                "Build custom kits in Creative Lobby (NO command items!)",
                "Enchant held gear with /enchant <enchant> [level] (or /ench)",
                "Spawn in the sky gliding with Elytra (invincible) -> Kit on landing!"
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
                ? "16-Chunk PvP Ready"
                : fighting + " Fighting • " + (participants.size() - fighting) + " Building Kits";
    }

    private ServerLevel getLevel(MinecraftServer server) {
        if (server == null) {
            return null;
        }
        return server.getLevel(FinlandiaWorlds.FFA_DIMENSION);
    }

    /**
     * Pre-builds the Sky Kit-Builder Lobby and initializes the first 16-chunk arena slice.
     */
    public void ensureLobbyAndArenaReady(ServerLevel level) {
        if (level == null) {
            return;
        }
        if (!lobbyBuilt) {
            buildKitLobby(level);
            lobbyBuilt = true;
        }
        if (currentArena == null) {
            rotateArenaSlice(level, null, false);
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
        int lcx = LOBBY_CENTER.getX() >> 4;
        int lcz = LOBBY_CENTER.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(lcx + dx, lcz + dz, ChunkStatus.FULL, true);
            }
        }

        applyDimensionRespawn(player);
        sendToKitLobby(player, level, pState);
        updateBossBar();

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("  ⚔ Welcome to FFA (16-Chunk Custom Kit PvP)! ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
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

    private void applyDimensionRespawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(FinlandiaWorlds.FFA_DIMENSION, BlockPos.containing(LOBBY_SPAWN), 180.0f, 0.0f),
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

        player.teleportTo(level, LOBBY_SPAWN.x, LOBBY_SPAWN.y, LOBBY_SPAWN.z, Set.of(), 180.0f, 0.0f, true);
        if (level.getServer() != null) {
            level.getServer().getCommands().sendCommands(player);
        }
        SoundHelper.sendActionBar(player, Component.literal("✦ Kit-Builder Lobby • Build & /enchant your kit, then walk into the Drop Portal!")
                .withStyle(ChatFormatting.AQUA));
    }

    /**
     * Saves the player's current sanitized Creative kit (if in lobby) and launches them high into
     * the sky above the active 16-chunk arena wearing an unbreakable Elytra (invincible until landing!).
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

        // Pre-warm arena chunks before sky teleport
        for (ChunkPos cp : currentArena.getChunks()) {
            level.getChunk(cp.x(), cp.z(), ChunkStatus.FULL, true);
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

        Vec3 dropPos = currentArena.pickSkyDropPos(level.getRandom());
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

        FfaKitSanitizer.applyKit(player, pState.savedKit);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);

        SoundHelper.sendTitle(
                player,
                Component.literal("⚔ FIGHT! ⚔").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("Custom Kit Equipped • 16-Chunk FFA").withStyle(ChatFormatting.GOLD),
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

    /**
     * Picks a brand-new random 16-chunk (4×4) slice of {@code finlandia:ffa}, force-loads all 16
     * chunks, builds the invisible {@code NothingBlock} perimeter wall, unloads the old slice,
     * and sky-drops all active fighters into the brand-new chunks!
     */
    public FfaArenaSlice rotateArenaSlice(ServerLevel level, MinecraftServer server, boolean announceAndRedrop) {
        if (level == null) {
            return null;
        }
        // Un-force-load previous 16 chunks cleanly
        if (currentArena != null) {
            for (ChunkPos oldCp : currentArena.getChunks()) {
                level.setChunkForced(oldCp.x(), oldCp.z(), false);
            }
        }

        RandomSource rng = level.getRandom();
        int prevCX = currentArena != null ? currentArena.originChunkX() : 0;
        int prevCZ = currentArena != null ? currentArena.originChunkZ() : 0;

        int chosenCX = 24;
        int chosenCZ = 24;
        int bestMinY = 63;
        int bestMaxY = 80;
        int bestLandScore = -1;

        // Sample up to 6 random 4x4 chunk squares far from Lobby (0,0) and previous slice to find great playable terrain!
        for (int attempt = 0; attempt < 6; attempt++) {
            int stepX = (rng.nextBoolean() ? 1 : -1) * (40 + rng.nextInt(160));
            int stepZ = (rng.nextBoolean() ? 1 : -1) * (40 + rng.nextInt(160));
            int candCX = prevCX + stepX;
            int candCZ = prevCZ + stepZ;
            // Keep well clear of the Sky Kit-Builder Lobby around chunk (0,0)
            if (Math.abs(candCX) < 16 && Math.abs(candCZ) < 16) {
                candCX += 32;
            }
            // Clamp within +/- 15,000 chunks so coords stay clean
            if (Math.abs(candCX) > 15000) candCX = (candCX > 0 ? 1 : -1) * (60 + rng.nextInt(200));
            if (Math.abs(candCZ) > 15000) candCZ = (candCZ > 0 ? 1 : -1) * (60 + rng.nextInt(200));

            int minY = 320;
            int maxY = -64;
            int landHits = 0;
            int[][] probes = {{0, 0}, {3, 0}, {0, 3}, {3, 3}, {1, 1}, {2, 2}};
            for (int[] pr : probes) {
                int wx = ((candCX + pr[0]) << 4) + 8;
                int wz = ((candCZ + pr[1]) << 4) + 8;
                var chunk = level.getChunk(candCX + pr[0], candCZ + pr[1], ChunkStatus.FULL, true);
                int sy = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx & 15, wz & 15);
                minY = Math.min(minY, sy);
                maxY = Math.max(maxY, sy);
                BlockState surfaceState = level.getBlockState(new BlockPos(wx, sy, wz));
                if (sy >= 63 && !surfaceState.is(Blocks.WATER)) {
                    landHits++;
                }
            }
            if (landHits > bestLandScore) {
                bestLandScore = landHits;
                chosenCX = candCX;
                chosenCZ = candCZ;
                bestMinY = minY;
                bestMaxY = maxY;
                if (landHits >= 4) {
                    break;
                }
            }
        }

        rotationCount++;
        FfaArenaSlice next = new FfaArenaSlice(rotationCount, chosenCX, chosenCZ,
                Math.max(0, bestMinY), Math.max(66, bestMaxY));

        // Force-load all 16 chunks (4x4) and measure exact surface range
        int exactMinY = 320;
        int exactMaxY = -64;
        for (ChunkPos cp : next.getChunks()) {
            level.setChunkForced(cp.x(), cp.z(), true);
            var chunk = level.getChunk(cp.x(), cp.z(), ChunkStatus.FULL, true);
            int sy = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8);
            exactMinY = Math.min(exactMinY, sy);
            exactMaxY = Math.max(exactMaxY, sy);
        }
        next = new FfaArenaSlice(rotationCount, chosenCX, chosenCZ,
                Math.max(-50, Math.min(bestMinY, exactMinY)),
                Math.max(66, Math.max(bestMaxY, exactMaxY)));
        currentArena = next;
        ticksUntilRotation = ROTATION_INTERVAL_TICKS;

        buildPerimeterBorder(level, next);

        FinlandiaMod.LOGGER.info("Generated FFA 16-chunk arena #{} at chunks ({}..{}, {}..{}) blocks=[{}..{}, {}..{}], skyDropY={}.",
                next.rotationNumber(),
                next.originChunkX(), next.originChunkX() + 3,
                next.originChunkZ(), next.originChunkZ() + 3,
                next.minBlockX(), next.maxBlockX(),
                next.minBlockZ(), next.maxBlockZ(),
                next.skyDropY());

        if (announceAndRedrop && server != null) {
            broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));
            broadcast(server, Component.literal("  ✦ NEW 16-CHUNK FFA ARENA (#" + next.rotationNumber() + ")! ✦")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            broadcast(server, Component.literal("  Fresh random terrain generated — fighters are sky-dropping now!")
                    .withStyle(ChatFormatting.YELLOW));
            broadcast(server, Component.literal("========================================").withStyle(ChatFormatting.GOLD));

            for (FfaPlayerState st : playerStates.values()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(st.uuid);
                if (sp == null) {
                    continue;
                }
                if (st.phase == Phase.FIGHTING || st.phase == Phase.SKY_DROPPING) {
                    launchSkyDrop(sp, level, st);
                } else {
                    SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 1.2f);
                }
            }
        }
        updateBossBar();
        return next;
    }

    /**
     * Places sleek invisible {@link FinlandiaBlocks#NOTHING_BLOCK} perimeter walls 1 block outside
     * the 16-chunk (64×64) square so players see the subtle edge shimmer within 5 blocks and never
     * cross outside the 16 chunks.
     */
    private static void buildPerimeterBorder(ServerLevel level, FfaArenaSlice arena) {
        BlockState border = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        int minX = arena.minBlockX() - 1;
        int maxX = arena.maxBlockX() + 1;
        int minZ = arena.minBlockZ() - 1;
        int maxZ = arena.maxBlockZ() + 1;
        int bottomY = Math.max(level.getMinY() + 1, arena.minSurfaceY() - 6);
        int topY = Math.min(level.getMaxY() - 1, arena.skyDropY() + 10);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = bottomY; y <= topY; y++) {
                if (level.getBlockState(cursor.set(x, y, minZ)).isAir()) {
                    level.setBlock(cursor, border, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                if (level.getBlockState(cursor.set(x, y, maxZ)).isAir()) {
                    level.setBlock(cursor, border, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        for (int z = minZ + 1; z <= maxZ - 1; z++) {
            for (int y = bottomY; y <= topY; y++) {
                if (level.getBlockState(cursor.set(minX, y, z)).isAir()) {
                    level.setBlock(cursor, border, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                if (level.getBlockState(cursor.set(maxX, y, z)).isAir()) {
                    level.setBlock(cursor, border, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /**
     * Builds the enclosed Quartz &amp; Glass Sky Kit-Builder Lobby at {@code (0, 260, 0)} with
     * the glowing Drop Portal, Enchanting Table decor, interactive NPCs, and hologram guide.
     */
    private static void buildKitLobby(ServerLevel level) {
        int cx = LOBBY_CENTER.getX();
        int cy = LOBBY_CENTER.getY();
        int cz = LOBBY_CENTER.getZ();

        // Force-load 3x3 chunks around Lobby
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setChunkForced(dx, dz, true);
                level.getChunk(dx, dz, ChunkStatus.FULL, true);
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
                Component.literal("✈ DROP INTO 16-CHUNK FFA ARENA ✈").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                        .append(Component.literal("\n"))
                        .append(Component.literal("Walk in to save your Kit & Sky-Drop with Elytra!").withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal("\n"))
                        .append(Component.literal("Invincible in the sky • Kit equips on landing!").withStyle(ChatFormatting.GREEN)));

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
                        .append(Component.literal("16 Random World Chunks rotate every 10 minutes!").withStyle(ChatFormatting.AQUA)));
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
        if (participants.isEmpty()) {
            return;
        }
        ServerLevel level = getLevel(server);
        if (level == null) {
            return;
        }
        ensureLobbyAndArenaReady(level);

        // 1. 10-minute (12,000-tick) 16-chunk arena rotation countdown
        ticksUntilRotation--;
        if (ticksUntilRotation <= 0) {
            rotateArenaSlice(level, server, true);
        } else if ((ticksUntilRotation % 20) == 0) {
            int secsLeft = ticksUntilRotation / 20;
            if (secsLeft == 60 || secsLeft == 30 || secsLeft == 10 || (secsLeft >= 1 && secsLeft <= 5)) {
                broadcast(server, Component.literal("⏱ New 16-chunk FFA arena in ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(secsLeft + "s").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
            }
            updateBossBar();
        }

        // 2. Shimmering Drop Portal particles in Kit Lobby
        if ((tickCount % 5L) == 0L) {
            level.sendParticles(ParticleTypes.END_ROD,
                    LOBBY_CENTER.getX() + 0.5, LOBBY_CENTER.getY() + 2.2, LOBBY_CENTER.getZ() - 8.0,
                    6, 1.8, 1.4, 1.0, 0.02);
        }

        // 3. Per-player tick logic
        boolean sanitizeTick = (tickCount % 4L) == 0L;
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
                    if (Math.abs(player.getX() - (LOBBY_CENTER.getX() + 0.5)) > LOBBY_HALF_SIZE - 0.8
                            || Math.abs(player.getZ() - (LOBBY_CENTER.getZ() + 0.5)) > LOBBY_HALF_SIZE - 0.8
                            || player.getY() < LOBBY_CENTER.getY() + 0.5
                            || player.getY() > LOBBY_CENTER.getY() + LOBBY_HEIGHT - 1.0) {
                        player.teleportTo(level, LOBBY_SPAWN.x, LOBBY_SPAWN.y, LOBBY_SPAWN.z, Set.of(), 180.0f, 0.0f, true);
                    }
                    // Entering the glowing Drop Portal launches Sky-Drop immediately!
                    if (DROP_PORTAL_BOX.contains(player.position())) {
                        dropIntoArena(player, server);
                    }
                }
                case SKY_DROPPING -> {
                    st.skyTicks++;
                    player.fallDistance = 0.0;
                    player.getFoodData().setFoodLevel(20);
                    player.getFoodData().setSaturation(0.0f);
                    clampInsideArena(player, level);

                    // Keep Elytra glide engaged right after launch
                    if (st.skyTicks <= 5 && !player.onGround() && !player.isFallFlying()) {
                        player.startFallFlying();
                    }

                    if ((tickCount % 10L) == 0L) {
                        SoundHelper.sendActionBar(player,
                                Component.literal("✈ Gliding down — INVINCIBLE until you land!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    }

                    // Landed on ground or water -> immediately equip full Custom Kit & begin FIGHTING!
                    boolean landed = (st.skyTicks >= 6 && (player.onGround() || player.isInWater()))
                            || (currentArena != null && player.getY() <= currentArena.minSurfaceY() - 2)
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
                    clampInsideArena(player, level);
                    if (player.getY() < level.getMinY() - 8) {
                        handleFfaDeath(player, st, server, level);
                    }
                }
            }
        }
    }

    private void clampInsideArena(ServerPlayer player, ServerLevel level) {
        if (currentArena == null) {
            return;
        }
        double x = player.getX();
        double z = player.getZ();
        double minX = currentArena.minBlockX() + 0.5;
        double maxX = currentArena.maxBlockX() + 0.5;
        double minZ = currentArena.minBlockZ() + 0.5;
        double maxZ = currentArena.maxBlockZ() + 0.5;
        double cx = Math.max(minX, Math.min(maxX, x));
        double cz = Math.max(minZ, Math.min(maxZ, z));
        if (Math.abs(cx - x) > 0.01 || Math.abs(cz - z) > 0.01) {
            player.teleportTo(level, cx, player.getY(), cz, Set.of(), player.getYRot(), player.getXRot(), true);
            SoundHelper.sendActionBar(player, Component.literal("Reached the edge of the 16-chunk FFA arena!")
                    .withStyle(ChatFormatting.RED));
        }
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
        // 100% INVINCIBLE in Kit Lobby AND while gliding down in the sky!
        if (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING) {
            return false;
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
        if (st.phase == Phase.KIT_LOBBY || st.phase == Phase.SKY_DROPPING) {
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
        if (currentArena != null && !currentArena.isBlockInside(placedPos)) {
            return InteractionResult.FAIL;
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
        if (currentArena != null && !currentArena.isBlockInside(pos)) {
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
        bossBar.removeAllPlayers();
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
            case FIGHTING -> "⚔ Fighting in 16 Chunks";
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
                "New 16 Chunks: " + formatClock(secs),
                secs,
                kills,
                deaths,
                streak,
                List.of(),
                List.of(
                        "§7Arena: §b#" + rotationCount + " §7(16 Chunks)",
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
        bossBar.setName(Component.literal("⚔ FFA • New 16 Chunks in " + formatClock(secs)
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
