package io.github.landrcy.finlandia.testing;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.gungame.FinlandiaItems;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import io.github.landrcy.finlandia.swing.SwingEngine;
import io.github.landrcy.finlandia.tntfall.TntFallItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Testing Grounds</b> — Game-Wide Sandbox Arena &amp; Shooting Range where players can test
 * EVERY item, weapon, defense block, explosive, and Swing elastic body morph from every Finlandia
 * minigame in one giant 5-zone complex!
 */
public final class TestingGroundsGame implements FinlandiaGame {

    public static final String TEST_ITEM_TAG = "finlandia_test_item";
    public static final String ID_ARMORY_STAR = "test_armory";
    public static final String ID_TEST_FIREBALL = "test_fireball";

    private final PlayerStateStore sharedStates;
    private final SwingEngine swingEngine;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final List<UUID> spawnedDummies = new ArrayList<>();
    private int dummyRespawnTicks = 0;

    public TestingGroundsGame(PlayerStateStore sharedStates, SwingEngine sharedSwingEngine) {
        this.sharedStates = sharedStates;
        this.swingEngine = sharedSwingEngine;
    }

    @Override
    public String id() {
        return "testing";
    }

    @Override
    public String displayName() {
        return "Testing Grounds";
    }

    @Override
    public String shortDescription() {
        return "All-Games Shooting Range, Blast Pit & Swing Sandbox!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "North: 100m Gun Game Shooting Range + Shatterable Glass",
                "East: Swing Skyscrapers, Stilt Hurdles & 1-Block Vents",
                "West: Bed Wars Blast Pit (Electric Fence, Bramble, Aegis)",
                "South: ROUNDS / Pit Combat Ring + ★ All-Games Armory!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.TARGET;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return participants.isEmpty() ? "SANDBOX OPEN" : "TESTING (" + participants.size() + ")";
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return !participants.isEmpty();
    }

    private void setRangeChunksForced(ServerLevel level, boolean forced) {
        for (int cx = -1; cx <= 0; cx++) {
            for (int cz = -7; cz <= 2; cz++) {
                level.setChunkForced(cx, cz, forced);
            }
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION);
        setRangeChunksForced(level, true);
        TestingGroundsArenaBuilder.ensureBuilt(level);
        ensureRangeDummies(level);

        sharedStates.prepareClean(player, GameType.SURVIVAL);
        // Starter kit: Slot 1 Elastic Swing Hands, Slot 2 M16A2 Rifle, Slot 3 Barrett .50, Slot 4 Railgun,
        // Slot 5 Bouncy Balls, Slot 6 Fireballs, Slot 8 ★ All-Games Armory, Slot 9 Return to Hub Bed!
        SwingEngine.giveSwingHotbar(player);
        player.getInventory().setItem(1, FinlandiaItems.createWeaponStack(FinlandiaItems.M16A2_RIFLE));
        player.getInventory().setItem(2, FinlandiaItems.createWeaponStack(FinlandiaItems.BARRETT_M82A1));
        player.getInventory().setItem(3, FinlandiaItems.createWeaponStack(FinlandiaItems.RAILGUN));
        player.getInventory().setItem(4, BedWarsShopCatalog.createBouncyBall(32));
        player.getInventory().setItem(5, createTestFireball(16));
        ensureUtilitySlots(player);

        Vec3 spawn = TestingGroundsArenaBuilder.getCenterSpawn();
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 0.0f, true);
        swingEngine.enablePlayer(player);

        SoundHelper.sendTitle(
                player,
                Component.literal("TESTING GROUNDS").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Right-Click ★ Armory Star for ALL items from EVERY game!").withStyle(ChatFormatting.AQUA),
                5, 55, 10
        );
        SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
        player.sendSystemMessage(Component.literal("[Testing Grounds] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("North = Gun Range • East = Swing Towers • West = Bed Wars Blast Pit • South = Combat Ring! Right-click your ★ All-Games Armory star for every item!")
                        .withStyle(ChatFormatting.GRAY)));
        return true;
    }

    public static void ensureUtilitySlots(ServerPlayer player) {
        player.getInventory().setItem(7, createArmoryStar());
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    public static ItemStack createArmoryStar() {
        ItemStack star = new ItemStack(Items.NETHER_STAR);
        star.set(DataComponents.CUSTOM_NAME, Component.literal("★ All-Games Armory")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true))
                .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
        star.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Grab ANY weapon, Swing morph, defense block or explosive!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Also teleports between wings & resets exploded walls/glass.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putString(TEST_ITEM_TAG, ID_ARMORY_STAR);
        star.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return star;
    }

    public static ItemStack createTestFireball(int count) {
        ItemStack fb = new ItemStack(Items.FIRE_CHARGE, Math.max(1, Math.min(64, count)));
        fb.set(DataComponents.CUSTOM_NAME, Component.literal("Bed Wars Fireball")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)));
        CompoundTag tag = new CompoundTag();
        tag.putString(TEST_ITEM_TAG, ID_TEST_FIREBALL);
        fb.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return fb;
    }

    private static String getTestTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd == null ? "" : cd.copyTag().getStringOr(TEST_ITEM_TAG, "");
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        participants.remove(player.getUUID());
        swingEngine.disablePlayer(player);
        if (participants.isEmpty() && server != null) {
            setRangeChunksForced(FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION), false);
        }
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left Testing Grounds.").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        participants.remove(player.getUUID());
        swingEngine.disablePlayer(player);
        if (participants.isEmpty() && server != null) {
            setRangeChunksForced(FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION), false);
        }
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        TestingGroundsMenu.open(starter, this);
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        TestingGroundsMenu.open(player, this);
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID uuid : new ArrayList<>(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                swingEngine.disablePlayer(sp);
            }
        }
        participants.clear();
        if (server != null) {
            setRangeChunksForced(FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION), false);
        }
    }

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) return;

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.TESTING_GROUNDS_DIMENSION);
        List<ServerPlayer> online = new ArrayList<>();
        List<UUID> stale = new ArrayList<>();
        Vec3 spawn = TestingGroundsArenaBuilder.getCenterSpawn();

        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp == null || sp.hasDisconnected() || sp.isRemoved()) {
                stale.add(uuid);
                continue;
            }
            online.add(sp);
            sp.getFoodData().setFoodLevel(20);
            if (sp.getHealth() < sp.getMaxHealth() && server.getTickCount() % 20 == 0) {
                sp.setHealth(Math.min(sp.getMaxHealth(), sp.getHealth() + 4.0f));
            }
            if (sp.getY() < TestingGroundsArenaBuilder.ORIGIN_Y - 22) {
                // Trigger Void Totem if carrying one, otherwise safe bounce back to Center!
                if (tryConsumeVoidTotem(sp, level)) {
                    continue;
                }
                sp.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 0.0f, true);
                sp.setDeltaMovement(Vec3.ZERO);
            }
        }
        participants.removeAll(stale);

        swingEngine.tickPlayers(server, online);

        dummyRespawnTicks++;
        if (dummyRespawnTicks >= 80) {
            dummyRespawnTicks = 0;
            ensureRangeDummies(level);
        }
    }

    private boolean tryConsumeVoidTotem(ServerPlayer player, ServerLevel level) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (BedWarsShopCatalog.isVoidTotem(st)) {
                st.shrink(1);
                player.containerMenu.broadcastChanges();
                Vec3 safe = TestingGroundsArenaBuilder.getBlastPitSpawn();
                player.teleportTo(level, safe.x, safe.y + 3.0, safe.z, Set.of(), 90.0f, 0.0f, true);
                player.setDeltaMovement(new Vec3(0, 0.55, 0));
                SoundHelper.sendTitle(player,
                        Component.literal("VOID TOTEM").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("saved you").withStyle(ChatFormatting.YELLOW),
                        4, 30, 8);
                SoundHelper.play(player, SoundEvents.TOTEM_USE, 0.9f, 1.15f);
                return true;
            }
        }
        return false;
    }

    public void resetArenaAndDummies(ServerLevel level) {
        for (UUID id : new ArrayList<>(spawnedDummies)) {
            Entity e = level.getEntity(id);
            if (e != null) e.discard();
        }
        spawnedDummies.clear();
        TestingGroundsArenaBuilder.resetArena(level);
        ensureRangeDummies(level);
    }

    public void spawnDummyAhead(ServerLevel level, ServerPlayer player) {
        Vec3 pos = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(4.0));
        spawnDummy(level, pos.x, player.getY(), pos.z, "Custom Dummy", true);
    }

    private void ensureRangeDummies(ServerLevel level) {
        spawnedDummies.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        if (spawnedDummies.size() >= 10) return;

        // Shooting Range targets (10m, 25m, 45m, 70m, 95m + 3 EMP cluster targets at 25m!)
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -24.5, "Target 10m", false);
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -39.5, "Armored 25m", true);
        spawnDummy(level, -3.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -39.5, "EMP Cluster A", false);
        spawnDummy(level, 4.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -39.5, "EMP Cluster B", false);
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -59.5, "Armored 45m", true);
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -84.5, "Sniper 70m", true);
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, -108.5, "Longshot 95m", true);

        // Combat Ring sparring dummies (South Wing)
        spawnDummy(level, -5.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, 34.5, "Melee Dummy", false);
        spawnDummy(level, 0.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, 38.5, "Tank Dummy", true);
        spawnDummy(level, 5.5, TestingGroundsArenaBuilder.ORIGIN_Y + 1.0, 34.5, "Knockback Dummy", false);
    }

    private void spawnDummy(ServerLevel level, double x, double y, double z, String label, boolean armored) {
        // Avoid stacking duplicates on the exact same tile
        AABB check = new AABB(x - 1.2, y - 1.0, z - 1.2, x + 1.2, y + 2.5, z + 1.2);
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class, check).isEmpty()) {
            return;
        }
        var dummy = EntityTypes.MANNEQUIN.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (dummy == null) {
            return;
        }
        dummy.setPos(x, y, z);
        ((io.github.landrcy.finlandia.mixin.MannequinAccessor) dummy).finlandia$setHideDescription(true);
        ((io.github.landrcy.finlandia.mixin.MannequinAccessor) dummy).finlandia$setImmovable(false);
        dummy.setCustomName(Component.literal(label).withStyle(armored ? ChatFormatting.AQUA : ChatFormatting.GOLD, ChatFormatting.BOLD));
        dummy.setCustomNameVisible(true);
        if (armored) {
            dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            dummy.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            dummy.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            dummy.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        }
        level.addFreshEntity(dummy);
        spawnedDummies.add(dummy.getUUID());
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
        String testTag = getTestTag(stack);
        if (ID_ARMORY_STAR.equals(testTag)) {
            TestingGroundsMenu.open(player, this);
            return InteractionResult.SUCCESS;
        }
        if (!(player.level() instanceof ServerLevel sl)) {
            return InteractionResult.PASS;
        }

        // Bed Wars Fireball / Frozen Fireball
        if (ID_TEST_FIREBALL.equals(testTag) || BedWarsShopCatalog.isFrozenFireball(stack)) {
            boolean frozen = BedWarsShopCatalog.isFrozenFireball(stack);
            Vec3 look = player.getLookAngle().normalize();
            LargeFireball fb = new LargeFireball(sl, player, look.scale(1.15), frozen ? 1 : 2);
            fb.setPos(player.getEyePosition().add(look.scale(1.2)));
            sl.addFreshEntity(fb);
            SoundHelper.play(player, frozen ? SoundEvents.GLASS_BREAK : SoundEvents.GHAST_SHOOT, 0.9f, frozen ? 1.4f : 1.0f);
            return InteractionResult.SUCCESS;
        }

        // Bed Wars Sonic Boom
        if (BedWarsShopCatalog.isSonicBoom(stack)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            for (int d = 1; d <= 16; d++) {
                Vec3 pt = eye.add(look.scale(d));
                sl.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                AABB hitBox = new AABB(pt.x - 1.4, pt.y - 1.4, pt.z - 1.4, pt.x + 1.4, pt.y + 1.4, pt.z + 1.4);
                for (Entity e : sl.getEntities(player, hitBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
                    ((LivingEntity) e).hurtServer(sl, sl.damageSources().sonicBoom(player), 12.0f);
                    e.setDeltaMovement(look.scale(1.6).add(0, 0.45, 0));
                    e.syncVelocity = true;
                }
            }
            SoundHelper.play(player, SoundEvents.WARDEN_SONIC_BOOM, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // Rideable Ender Pearl
        if (BedWarsShopCatalog.isRidePearl(stack)) {
            ThrownEnderpearl pearl = new ThrownEnderpearl(sl, player, stack.copy());
            pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.65f, 0.5f);
            sl.addFreshEntity(pearl);
            player.startRiding(pearl, true, false);
            SoundHelper.play(player, SoundEvents.ENDER_PEARL_THROW, 0.9f, 1.1f);
            return InteractionResult.SUCCESS;
        }

        // TNT Fall Throwable / Cluster / Launch / Black-Hole / Airstrike quick sandbox launch!
        String tntId = TntFallItems.getItemId(stack);
        if (!tntId.isEmpty() && !TntFallItems.ID_TNT_SWORD.equals(tntId)
                && !TntFallItems.ID_EXPLOSIVE_MACE.equals(tntId)
                && !TntFallItems.ID_TNT_BOW.equals(tntId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            PrimedTnt tnt = new PrimedTnt(sl, eye.x + look.x, eye.y + look.y, eye.z + look.z, player);
            tnt.setFuse(TntFallItems.ID_LAUNCH_TNT.equals(tntId) ? 20 : 40);
            tnt.setDeltaMovement(look.scale(1.25).add(0, 0.25, 0));
            sl.addFreshEntity(tnt);
            SoundHelper.play(player, SoundEvents.TNT_PRIMED, 0.9f, 1.1f);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (ID_ARMORY_STAR.equals(getTestTag(stack))) {
            TestingGroundsMenu.open(player, this);
            return InteractionResult.SUCCESS;
        }
        // Allow block placement inside the West Bed Wars Blast Pit!
        BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
        if (TestingGroundsArenaBuilder.isInBlastPit(placePos)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        // Players can mine/test tools freely in the West Blast Pit & Range Glass!
        return TestingGroundsArenaBuilder.isInBlastPit(pos)
                || (pos.getY() >= TestingGroundsArenaBuilder.ORIGIN_Y + 1 && pos.getZ() <= -15);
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
        String zone = resolveZoneLabel(viewer.position());
        return ServerHudSyncPayload.minigame(
                io.github.landrcy.finlandia.FinlandiaMod.SERVER_NAME,
                io.github.landrcy.finlandia.FinlandiaMod.getModVersion(),
                totalOnline,
                "Testing Grounds",
                zone,
                List.of(
                        "§6★ Slot 8: §fAll-Games Armory",
                        "§cN: §7Gun Range §8| §bE: §7Swing",
                        "§eW: §7Blast Pit §8| §dS: §7Combat",
                        "§aV/C: §7Stilt Legs §8| §aR: §7Reload"
                )
        );
    }

    public static String resolveZoneLabel(Vec3 pos) {
        if (pos.z < -14) return "GUN RANGE";
        if (pos.x > 14) return "SWING TOWERS";
        if (pos.x < -14) return "BLAST PIT";
        if (pos.z > 14) return "COMBAT RING";
        return "CENTER PLAZA";
    }
}
