package io.github.landrcy.finlandia.realmaps;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * {@link FinlandiaGame} host for an authentic, community-created Minecraft minigame map
 * running natively inside its own isolated custom dimension ({@link RealMapSpec#dimension()}).
 *
 * <p>All gameplay mechanics, command blocks, shops, datapacks, structures, and custom items
 * run 100% natively inside the imported real map. Sets per-dimension respawn config + after-respawn
 * safeguard so dying inside a real map never dumps the player back into the Overworld, and keeps
 * the {@code ★ Game Selector} Nether Star available in lobbies alongside {@code /lobby}, {@code /hub},
 * {@code /menu}, and {@code /leave}.</p>
 */
public final class RealMapGame implements FinlandiaGame {

    private static final int[] LOBBY_STAR_SLOT_ORDER = {8, 6, 5, 3, 2, 1, 7, 4, 0};

    private final RealMapSpec spec;
    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private long tickCounter = 0L;

    public RealMapGame(RealMapSpec spec, PlayerStateStore sharedStates) {
        this.spec = spec;
        this.sharedStates = sharedStates;
    }

    public RealMapSpec spec() {
        return spec;
    }

    @Override
    public String id() {
        return spec.id();
    }

    @Override
    public String displayName() {
        return spec.displayName();
    }

    @Override
    public String shortDescription() {
        return spec.shortDescription();
    }

    @Override
    public List<String> menuLore() {
        return spec.menuLore();
    }

    @Override
    public Item menuIcon() {
        return spec.menuIcon();
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) {
            return false;
        }
        ServerLevel targetLevel = server.getLevel(spec.dimension());
        if (targetLevel == null) {
            player.sendSystemMessage(Component.literal("Dimension " + spec.dimension().identifier()
                    + " is not available in this world save. Create a new world to play real imported maps!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        // Ensure Arbalist & combat maps never lose hostile mobs/NPCs due to Peaceful difficulty
        if ("arbalist".equals(spec.id()) && server.getWorldData().getDifficulty() == Difficulty.PEACEFUL) {
            server.setDifficulty(Difficulty.NORMAL, true);
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());

        // Clear player cleanly and tag them for this map's dimension-scoped datapack & command blocks
        player.getInventory().clearContent();
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);
        player.setExperienceLevels(0);
        player.setExperiencePoints(0);
        player.setGameMode(spec.defaultGameMode());
        player.addTag(spec.playerTag());

        Vec3 sp = spec.spawnPos();
        // Pre-load the 3x3 chunk region around spawn BEFORE teleporting so the client receives its
        // spawn chunk immediately after ClientboundRespawnPacket (prevents "Loading terrain..." stalls!)
        int spawnCX = BlockPos.containing(sp).getX() >> 4;
        int spawnCZ = BlockPos.containing(sp).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                targetLevel.getChunk(spawnCX + dx, spawnCZ + dz, ChunkStatus.FULL, true);
            }
        }

        // Force respawn inside THIS map's dimension so dying never sends the player to the Overworld!
        applyMapRespawnPoint(player);
        player.teleportTo(targetLevel, sp.x, sp.y, sp.z, Set.of(), spec.spawnYaw(), spec.spawnPitch(), true);
        if ("arbalist".equals(spec.id())) {
            // Match authentic Arbalist doImmediateRespawn=true on the client while in finlandia:arbalist
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.IMMEDIATE_RESPAWN, 1.0f));
        }

        // Defer the real map's own join function (e.g. mw:event/player_joined, general:join_game, island_fall:intro)
        // by 1 server tick so ClientboundRespawnPacket + LEVEL_CHUNKS_LOAD_START + spawn chunks flush cleanly first!
        if (spec.joinFunction() != null) {
            UUID joiningId = player.getUUID();
            FinlandiaMod.scheduleNextTick(server, () -> {
                ServerPlayer current = server.getPlayerList().getPlayer(joiningId);
                if (current == null || current.isRemoved() || !participants.contains(joiningId) || current.level() != targetLevel) {
                    return;
                }
                server.getFunctions().get(spec.joinFunction()).ifPresent(fn -> {
                    CommandSourceStack src = server.getFunctions().getGameLoopSender()
                            .withLevel(targetLevel)
                            .withEntity(current)
                            .withPosition(sp);
                    server.getFunctions().execute(fn, src);
                });
                ensureLobbyMenuStarIfSafe(current);
            });
        }

        // Keep ★ Game Selector Nether Star in an empty hotbar slot so players can switch games anytime!
        ensureLobbyMenuStarIfSafe(player);

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        player.sendSystemMessage(Component.literal("Warped to authentic map ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(spec.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" (" + spec.authorBadge() + ")!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("Exit anytime: ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("[★ Game Menu]")
                        .withStyle(s -> s.withColor(ChatFormatting.GOLD).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/menu"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to open ★ Game Selector (/menu)")))))
                .append(Component.literal("  "))
                .append(Component.literal("[⌂ Return to Lobby]")
                        .withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/lobby"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to warp back to • finlandia • Hub (/lobby)")))))
                .append(Component.literal(" (or right-click your ★ Star)").withStyle(ChatFormatting.DARK_GRAY)));
        return true;
    }

    private void applyMapRespawnPoint(ServerPlayer player) {
        Vec3 sp = spec.spawnPos();
        ServerPlayer.RespawnConfig respawnConfig = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(spec.dimension(), BlockPos.containing(sp), spec.spawnYaw(), spec.spawnPitch()),
                true
        );
        player.setRespawnPosition(respawnConfig, false);
    }

    /**
     * Places the {@code ★ Game Selector} Nether Star in an open hotbar slot without overwriting
     * any real-map items, skipping active combat/inventory-checked runs.
     */
    private void ensureLobbyMenuStarIfSafe(ServerPlayer player) {
        if (!player.isAlive()) {
            return;
        }
        GameType gm = player.gameMode.getGameModeForPlayer();
        if (gm != GameType.ADVENTURE) {
            return;
        }
        if ("arbalist".equals(spec.id()) && player.entityTags().contains("playing")) {
            return;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (HubItems.ID_GAME_MENU.equals(HubItems.getItemId(inv.getItem(i)))) {
                return;
            }
        }
        for (int slot : LOBBY_STAR_SLOT_ORDER) {
            if (inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, HubItems.createGameMenuStar());
                player.containerMenu.broadcastChanges();
                return;
            }
        }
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
        participants.remove(player.getUUID());
        player.removeTag(spec.playerTag());
        if ("arbalist".equals(spec.id())) {
            for (String tag : List.of("playing", "mechanics", "in_generation", "parkour", "tutorial",
                    "in_boss_room", "holding_map", "shown_item_message", "temporary_tag", "spectatorable",
                    "needs_spectator_fix", "needs_effect_description")) {
                player.removeTag(tag);
            }
            var sb = server.getScoreboard();
            var readyObj = sb.getObjective("ready");
            if (readyObj != null) {
                sb.getOrCreatePlayerScore(player, readyObj, true).set(0);
            }
            var joinedObj = sb.getObjective("has_joined");
            if (joinedObj != null) {
                sb.resetSinglePlayerScore(player, joinedObj);
            }
            // Restore global IMMEDIATE_RESPAWN setting on client upon leaving Arbalist
            boolean globalImm = Boolean.TRUE.equals(server.getGameRules().get(
                    net.minecraft.world.level.gamerules.GameRules.IMMEDIATE_RESPAWN));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.IMMEDIATE_RESPAWN,
                    globalImm ? 1.0f : 0.0f));

            // If the last player left mid-run, cleanly end & reset the Arbalist dungeon so next join is fresh!
            if (participants.isEmpty()) {
                var stateObj = sb.getObjective("state");
                int gameState = stateObj != null
                        ? sb.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly("$game"), stateObj, true).get()
                        : 0;
                if (gameState == 1) {
                    ServerLevel arbLevel = server.getLevel(spec.dimension());
                    if (arbLevel != null) {
                        server.getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("game", "end"))
                                .ifPresent(fn -> {
                                    CommandSourceStack src = server.getFunctions().getGameLoopSender()
                                            .withLevel(arbLevel)
                                            .withPosition(spec.spawnPos());
                                    server.getFunctions().execute(fn, src);
                                });
                    }
                }
            }
        }
        server.getScoreboard().removePlayerFromTeam(player.getScoreboardName());
        player.removeAllEffects();
        player.setGlowingTag(false);
        player.setInvisible(false);
        server.getCustomBossEvents().getEvents().forEach(bossbar -> bossbar.removePlayer(player));
        PlayerStateStore.resetPlayerAttributes(player);
        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left " + spec.displayName() + ".")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public void onAfterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive, MinecraftServer server) {
        if (alive || !participants.contains(newPlayer.getUUID())) {
            return;
        }
        ServerLevel targetLevel = server.getLevel(spec.dimension());
        if (targetLevel == null) {
            return;
        }
        newPlayer.addTag(spec.playerTag());
        ServerPlayer.RespawnConfig currentRespawn = newPlayer.getRespawnConfig();
        if (currentRespawn == null || !spec.dimension().equals(currentRespawn.respawnData().dimension())) {
            applyMapRespawnPoint(newPlayer);
        }
        if (newPlayer.level() != targetLevel) {
            Vec3 sp = spec.spawnPos();
            newPlayer.teleportTo(targetLevel, sp.x, sp.y, sp.z, Set.of(), spec.spawnYaw(), spec.spawnPitch(), true);
        }
        ensureLobbyMenuStarIfSafe(newPlayer);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        starter.sendSystemMessage(Component.literal("Use the in-map lobby buttons/NPCs inside "
                + spec.displayName() + " to start the match!").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("Configure match settings directly inside "
                + spec.displayName() + "'s authentic map lobby!").withStyle(ChatFormatting.AQUA));
    }

    @Override
    public void tick(MinecraftServer server) {
        tickCounter++;
        if (participants.isEmpty()) {
            return;
        }
        ServerLevel level = server.getLevel(spec.dimension());
        if (level == null) {
            participants.clear();
            return;
        }

        // Guarantee Arbalist's RNG chest chunk (0, 0) & lobby spawn chunks stay force-loaded even across game resets!
        boolean isArbalist = "arbalist".equals(spec.id());
        boolean checkLobbyStar = (tickCounter % 20L) == 0L;
        if (checkLobbyStar && isArbalist) {
            level.setChunkForced(0, 0, true);
            level.setChunkForced(0, 1, true);
        }

        // Remove disconnected players or living players who manually teleported out of this dimension
        participants.removeIf(uuid -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp == null) {
                return true;
            }
            // Never kick a dead player waiting on the death screen before AFTER_RESPAWN fires!
            if (!sp.isAlive()) {
                return false;
            }
            if (sp.level() != level) {
                sp.removeTag(spec.playerTag());
                return true;
            }
            sp.addTag(spec.playerTag());
            if (isArbalist) {
                // Keep full sprint hunger with ZERO saturation (no passive regen — authentic Arbalist healing!)
                sp.getFoodData().setFoodLevel(20);
                sp.getFoodData().setSaturation(0.0f);
            }
            if (checkLobbyStar) {
                ensureLobbyMenuStarIfSafe(sp);
            }
            return false;
        });

        // Tick the real map's native datapack function ONLY while players are present in this dimension
        if (!participants.isEmpty() && spec.tickFunction() != null) {
            server.getFunctions().get(spec.tickFunction()).ifPresent(fn -> {
                CommandSourceStack src = server.getFunctions().getGameLoopSender()
                        .withLevel(level)
                        .withPosition(spec.spawnPos());
                server.getFunctions().execute(fn, src);
            });
        }
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                leave(sp, server, true);
            }
        }
        participants.clear();
    }

    @Override
    public boolean isParticipant(UUID playerId) {
        return participants.contains(playerId);
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public boolean isActive() {
        return !participants.isEmpty();
    }

    @Override
    public String getStatusBadge() {
        return participants.isEmpty() ? "REAL MAP READY" : "IN MAP (" + participants.size() + ")";
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer player, int totalOnline) {
        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                spec.displayName(),
                spec.authorBadge(),
                "/lobby or /menu to exit",
                0,
                0,
                0,
                0,
                List.of(),
                List.of(
                        "§7In Map: §f" + participants.size() + " player" + (participants.size() == 1 ? "" : "s"),
                        "§e/lobby §7or §6★ Star §7to switch"
                )
        );
    }

    // --- Pass all gameplay hooks natively to the authentic map ---

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if ("makerswars".equals(spec.id())) {
            ItemStack held = player.getItemInHand(hand);
            if (held.is(net.minecraft.world.item.Items.FIRE_CHARGE)
                    && held.getHoverName().getString().contains("Explosive Fireball")) {
                if (player.getCooldowns().isOnCooldown(held)) {
                    return InteractionResult.FAIL;
                }
                ServerLevel level = player.level();
                Vec3 look = player.getLookAngle();
                Vec3 spawnPos = player.getEyePosition().add(look.scale(1.1));
                var fb = new net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball(level, player, look.scale(1.35), 2);
                fb.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                level.addFreshEntity(fb);
                if (!player.isCreative()) {
                    held.shrink(1);
                    player.containerMenu.broadcastChanges();
                }
                player.getCooldowns().addCooldown(held, 12);
                SoundHelper.play(player, SoundEvents.GHAST_SHOOT, 0.9f, 1.0f);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        return true;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        return true;
    }
}
