package io.github.landrcy.finlandia.swing;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Swing</b> — Fluid Elastic Body &amp; Dual-Arm Spider-Man Swinging Sandbox!
 * <p>
 * Stretch your actual skinned arms to stick &amp; swing across skyscrapers, grow smooth stilt legs
 * anytime with {@code V}/{@code C}, and stack all 6 body-part morphs (Stretch Punch/Grab, Giant Fists,
 * Balloon Torso bounce, Giraffe Neck roof-peek, Tiny 0.35x crawl mode)!
 */
public final class SwingGame implements FinlandiaGame {

    private final PlayerStateStore sharedStates;
    private final SwingEngine engine;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final List<UUID> punchingDummies = new ArrayList<>();
    private int dummyRespawnTicks = 0;

    public SwingGame(PlayerStateStore sharedStates, SwingEngine sharedEngine) {
        this.sharedStates = sharedStates;
        this.engine = sharedEngine;
    }

    public SwingEngine getEngine() {
        return engine;
    }

    @Override
    public String id() {
        return "swing";
    }

    @Override
    public String displayName() {
        return "Swing";
    }

    @Override
    public String shortDescription() {
        return "Elastic Spider-Man Swinging & Body-Morph City Sandbox!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Dual-Arm Spider-Man swinging with your actual skin!",
                "Smooth Stilt Legs (Hold V / C) + 6 stackable morphs",
                "Stretch Punch, Giant Fists, Balloon Bounce, Giraffe Neck & Tiny Mode",
                "Zero fall damage — City Test Plaza ready!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.SLIME_BALL;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return participants.isEmpty() ? "SANDBOX OPEN" : "SWINGING (" + participants.size() + ")";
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
    public boolean join(ServerPlayer player, MinecraftServer server) {
        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.SWING_DIMENSION);
        SwingArenaBuilder.ensureBuilt(level);
        ensureDummies(level);

        sharedStates.prepareClean(player, GameType.ADVENTURE);
        SwingEngine.giveSwingHotbar(player);
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();

        Vec3 spawn = SwingArenaBuilder.getSpawnPos();
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 0.0f, true);
        engine.enablePlayer(player);

        SoundHelper.sendTitle(
                player,
                Component.literal("SWING & SWARM").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                Component.literal("Swing Arms • 9 Body Forms • Full-Body Swarm!").withStyle(ChatFormatting.YELLOW),
                5, 55, 10
        );
        SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.9f, 1.25f);
        player.sendSystemMessage(Component.literal("[Swing] ")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal("Slot 1: Swing Arms | Slot 2: Body Morphs (Tank, Finger Gun, Boat, Ball, Wings, Heli, Spring, Drill!) | Slot 3: Swarm Controller (R = Cycle Clone #1..#10 / ALL) | Slot 4: Full-Body Dissolve / Reassemble | Slots 6-8: Swarm Mimic Sword, Bow & Blocks!")
                        .withStyle(ChatFormatting.GRAY)));
        return true;
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        participants.remove(player.getUUID());
        engine.disablePlayer(player);
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left Swing sandbox.").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        participants.remove(player.getUUID());
        engine.disablePlayer(player);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        starter.sendSystemMessage(Component.literal("Swing is already live! Shoot your arms, morph into a Tank/Boat/Ball/Wings, or dissolve into a Swarm!").withStyle(ChatFormatting.AQUA));
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        SwingMorphMenu.open(player, engine);
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID uuid : new ArrayList<>(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                engine.disablePlayer(sp);
            }
        }
        participants.clear();
    }

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) return;

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.SWING_DIMENSION);
        List<ServerPlayer> online = new ArrayList<>();
        List<UUID> stale = new ArrayList<>();
        Vec3 spawn = SwingArenaBuilder.getSpawnPos();

        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp == null || sp.hasDisconnected() || sp.isRemoved()) {
                stale.add(uuid);
                continue;
            }
            online.add(sp);
            sp.getFoodData().setFoodLevel(20);
            sp.setHealth(sp.getMaxHealth());
            if (sp.getY() < SwingArenaBuilder.ORIGIN_Y - 25) {
                sp.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 0.0f, 0.0f, true);
                sp.setDeltaMovement(Vec3.ZERO);
            }
        }
        participants.removeAll(stale);

        engine.tickPlayers(server, online);

        dummyRespawnTicks++;
        if (dummyRespawnTicks >= 80) {
            dummyRespawnTicks = 0;
            ensureDummies(level);
        }
    }

    private void ensureDummies(ServerLevel level) {
        punchingDummies.removeIf(id -> {
            var e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        if (punchingDummies.size() >= 3) return;

        double[][] spots = {
                {-6.5, SwingArenaBuilder.ORIGIN_Y + 1.0, -16.5},
                {0.5, SwingArenaBuilder.ORIGIN_Y + 1.0, -18.5},
                {6.5, SwingArenaBuilder.ORIGIN_Y + 1.0, -16.5}
        };
        for (int i = punchingDummies.size(); i < spots.length; i++) {
            var dummy = EntityTypes.MANNEQUIN.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (dummy == null) continue;
            dummy.setPos(spots[i][0], spots[i][1], spots[i][2]);
            ((io.github.landrcy.finlandia.mixin.MannequinAccessor) dummy).finlandia$setHideDescription(true);
            ((io.github.landrcy.finlandia.mixin.MannequinAccessor) dummy).finlandia$setImmovable(false);
            dummy.setCustomName(Component.literal("Punching Dummy").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            dummy.setCustomNameVisible(true);
            dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            dummy.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            level.addFreshEntity(dummy);
            punchingDummies.add(dummy.getUUID());
        }
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (HubItems.ID_RETURN_HUB.equals(HubItems.getItemId(stack))) {
            var server = player.level().getServer();
            if (server != null) {
                io.github.landrcy.finlandia.FinlandiaMod.getArcadeManager().sendToHub(player, server);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem
                && engine.getSwarmManager().getCloneCount(player.getUUID()) > 0
                && player.level() instanceof ServerLevel sl) {
            engine.getSwarmManager().commandMimicAction(sl, player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        victim.setHealth(victim.getMaxHealth());
        return false;
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        SwingEngine.ElasticState st = engine.getState(viewer.getUUID());
        String legStr = st != null ? String.format("%.2fx", st.legScale) : "1.00x";
        String formName = st != null ? st.bodyForm.getDisplayName() : "Normal Steve";
        int clones = engine.getSwarmManager().getCloneCount(viewer.getUUID());
        String sel = engine.getSwarmManager().getSelectionLabel(viewer.getUUID());
        String swarmStr = clones == 0 ? "0 Clones" : (clones + " (" + sel + ")");
        return ServerHudSyncPayload.minigame(
                io.github.landrcy.finlandia.FinlandiaMod.SERVER_NAME,
                io.github.landrcy.finlandia.FinlandiaMod.getModVersion(),
                totalOnline,
                "Swing",
                "TEST PLAZA",
                List.of(
                        "§6Form: §f" + formName,
                        "§dSwarm (R): §b" + swarmStr,
                        "§bLegs (V/C): §e" + legStr,
                        "§aSlot 2: §7Morphs §8| §aSlot 3-4: §7Swarm"
                )
        );
    }
}
