package io.github.landrcy.finlandia.testing;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.gungame.FinlandiaItems;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import io.github.landrcy.finlandia.rounds.RoundsGame;
import io.github.landrcy.finlandia.rounds.RoundsPerk;
import io.github.landrcy.finlandia.swing.SwingEngine;
import io.github.landrcy.finlandia.tntfall.TntFallItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Testing Grounds</b> — Game-Wide Sandbox Arena &amp; Shooting Range where players can test
 * EVERY item, weapon, defense block, explosive, ROUNDS perk (including TITAN!), and Swing elastic
 * body morph from every Finlandia minigame in one giant 5-zone complex!
 */
public final class TestingGroundsGame implements FinlandiaGame {

    public static final String TEST_ITEM_TAG = "finlandia_test_item";
    public static final String ID_ARMORY_STAR = "test_armory";
    public static final String ID_TEST_FIREBALL = "test_fireball";

    private final PlayerStateStore sharedStates;
    private final SwingEngine swingEngine;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final List<UUID> spawnedDummies = new ArrayList<>();
    private final Map<UUID, Map<RoundsPerk, Integer>> activeTestPerks = new HashMap<>();
    private final Set<UUID> testKaiokenActive = new HashSet<>();
    private final Map<UUID, Double> testTitanPeakFall = new HashMap<>();
    private final Map<UUID, Double> testLastVy = new HashMap<>();
    private final Map<UUID, Long> testGadgetCooldown = new HashMap<>();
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
        clearTestPerks(player, true);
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
        clearTestPerks(player, true);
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
                clearTestPerks(sp, true);
                swingEngine.disablePlayer(sp);
            }
        }
        activeTestPerks.clear();
        testKaiokenActive.clear();
        testTitanPeakFall.clear();
        testLastVy.clear();
        testGadgetCooldown.clear();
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
            tickTestPerks(sp, level, server);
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

        // ROUNDS Perk Tester custom gadgets (Portal Gun, Magnetizer, Grapple Hook, Kaioken, Web-Shooters, The Force, Time Stop, Blue Shell, Domain Expansion, etc.)
        InteractionResult roundsGadget = tryHandleRoundsGadget(player, hand, stack, sl);
        if (roundsGadget != InteractionResult.PASS) {
            return roundsGadget;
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

    // =========================================================================
    //  ROUNDS PERKS TESTER SANDBOX ENGINE
    // =========================================================================

    public Map<RoundsPerk, Integer> getActiveTestPerks(UUID playerId) {
        Map<RoundsPerk, Integer> map = activeTestPerks.get(playerId);
        return map == null ? Collections.emptyMap() : Collections.unmodifiableMap(map);
    }

    public void addTestPerk(ServerPlayer player, RoundsPerk perk) {
        if (player == null || perk == null || !(player.level() instanceof ServerLevel sl)) return;
        Map<RoundsPerk, Integer> map = activeTestPerks.computeIfAbsent(player.getUUID(), k -> new LinkedHashMap<>());
        int newStacks = map.merge(perk, 1, Integer::sum);
        applyTestPerkAttributes(player, map);
        RoundsGame.grantSandboxPerkItems(player, sl, perk, newStacks);
        ensureUtilitySlots(player);
        SoundHelper.play(player, perk.isUltraRare() ? SoundEvents.WITHER_SPAWN : SoundEvents.PLAYER_LEVELUP,
                perk.isUltraRare() ? 0.65f : 0.75f, perk.isUltraRare() ? 0.8f : 1.35f);
        player.sendSystemMessage(Component.literal("[Perks Tester] ")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal("Equipped " + perk.getDisplayName() + (newStacks > 1 ? " (x" + newStacks + ")" : "") + "!")
                        .withStyle(perk.isUltraRare() ? ChatFormatting.RED : ChatFormatting.GREEN)));
    }

    public void removeTestPerk(ServerPlayer player, RoundsPerk perk) {
        if (player == null || perk == null) return;
        Map<RoundsPerk, Integer> map = activeTestPerks.get(player.getUUID());
        if (map == null || !map.containsKey(perk)) return;
        int cur = map.getOrDefault(perk, 0);
        if (cur <= 1) {
            map.remove(perk);
            if (perk == RoundsPerk.KAIOKEN) testKaiokenActive.remove(player.getUUID());
        } else {
            map.put(perk, cur - 1);
        }
        applyTestPerkAttributes(player, map);
        SoundHelper.play(player, SoundEvents.GRINDSTONE_USE, 0.8f, 1.15f);
        player.sendSystemMessage(Component.literal("[Perks Tester] ")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal("Removed 1 stack of " + perk.getDisplayName() + ".")
                        .withStyle(ChatFormatting.YELLOW)));
    }

    public void toggleTitanTest(ServerPlayer player) {
        if (player == null) return;
        Map<RoundsPerk, Integer> map = activeTestPerks.get(player.getUUID());
        if (map != null && map.getOrDefault(RoundsPerk.TITAN, 0) > 0) {
            map.remove(RoundsPerk.TITAN);
            applyTestPerkAttributes(player, map);
            SoundHelper.play(player, SoundEvents.GRINDSTONE_USE, 0.85f, 0.9f);
            player.sendSystemMessage(Component.literal("[Perks Tester] TITAN Boss mode disabled.").withStyle(ChatFormatting.YELLOW));
        } else {
            addTestPerk(player, RoundsPerk.TITAN);
        }
    }

    public void clearTestPerks(ServerPlayer player, boolean silent) {
        if (player == null) return;
        UUID id = player.getUUID();
        activeTestPerks.remove(id);
        testKaiokenActive.remove(id);
        testTitanPeakFall.remove(id);
        testLastVy.remove(id);
        testGadgetCooldown.remove(id);
        player.removeAllEffects();
        player.setInvisible(false);
        PlayerStateStore.resetPlayerAttributes(player);
        setAttr(player, Attributes.STEP_HEIGHT, 0.6);
        player.refreshDimensions();
        player.setHealth(player.getMaxHealth());
        syncAttributesToOnline(player);
        if (!silent) {
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 0.85f);
            player.sendSystemMessage(Component.literal("[Perks Tester] Cleared all active ROUNDS perks and reset your stats!")
                    .withStyle(ChatFormatting.RED));
        }
    }

    private void applyTestPerkAttributes(ServerPlayer player, Map<RoundsPerk, Integer> perks) {
        if (perks == null || perks.isEmpty()) {
            clearTestPerks(player, true);
            return;
        }
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(perks, 100);
        RoundsPerk.TitanScaling ts = stats.titanBoss() ? RoundsPerk.computeTitanScaling(3) : null;

        double maxHp = stats.effectiveMaxHealth();
        double scale = stats.effectiveScale();
        double reach = stats.effectiveReach();
        double kbRes = stats.knockbackResistance();
        double safeFall = Math.max(3.0, 3.0 * stats.safeFallMultiplier());
        if (ts != null) {
            maxHp = Math.max(maxHp, ts.maxHealth());
            scale = Math.max(scale, ts.scale());
            reach = Math.max(reach, 3.0 + ts.flatReachBonus());
            kbRes = Math.max(kbRes, ts.knockbackResistance());
            safeFall = Math.max(safeFall, 10.0);
            setAttr(player, Attributes.STEP_HEIGHT, 1.5);
        } else {
            setAttr(player, Attributes.STEP_HEIGHT, 0.6);
        }
        if (testKaiokenActive.contains(player.getUUID())) {
            reach += 1.0;
        }

        setAttr(player, Attributes.MAX_HEALTH, maxHp);
        setAttr(player, Attributes.ATTACK_SPEED, Math.max(0.16, Math.min(16.0, 4.0 * stats.attackSpeedMultiplier())));
        double moveSpd = stats.noMovement()
                ? 0.0
                : Math.max(0.04, Math.min(0.32, 0.10000000149011612 * stats.moveSpeedMultiplier()));
        setAttr(player, Attributes.MOVEMENT_SPEED, moveSpd);
        setAttr(player, Attributes.ENTITY_INTERACTION_RANGE, reach);
        setAttr(player, Attributes.SCALE, scale);
        setAttr(player, Attributes.GRAVITY, stats.effectiveGravity());
        double jumpStr = stats.noJump()
                ? 0.0
                : Math.max(0.25, Math.min(0.95, 0.41999998688697815 * stats.jumpMultiplier()));
        setAttr(player, Attributes.JUMP_STRENGTH, jumpStr);
        setAttr(player, Attributes.SAFE_FALL_DISTANCE, safeFall);
        setAttr(player, Attributes.KNOCKBACK_RESISTANCE, kbRes);
        setAttr(player, Attributes.ARMOR_TOUGHNESS, stats.armorToughnessBonus());
        player.refreshDimensions();
        player.setHealth((float) maxHp);

        player.removeAllEffects();
        if (stats.slownessLevels() > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 600, Math.min(5, stats.slownessLevels() - 1), true, false, true));
        }
        if (stats.jumpBoostLevels() > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 600, Math.min(5, stats.jumpBoostLevels() - 1), true, false, true));
        }
        if (stats.fireResistance()) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, true, false, true));
        }
        if (stats.timeBomb()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, 2, true, false, true));
        }
        if (stats.weepingAngel()) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, true, false, true));
        }
        if (stats.blindFury()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, 1, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 600, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 600, 0, true, false, true));
        }
        if (ts != null) {
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 600, ts.strengthAmplifier(), true, false, true));
            if (ts.resistanceAmplifier() >= 0) {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 600, ts.resistanceAmplifier(), true, false, true));
            }
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 600, 0, true, false, false));
        }
        PlayerStateStore.resyncEquipmentAttributes(player);
        syncAttributesToOnline(player);
    }

    private void syncAttributesToOnline(ServerPlayer player) {
        MinecraftServer srv = player.level().getServer();
        if (srv == null) return;
        var syncable = player.getAttributes().getSyncableAttributes();
        if (syncable.isEmpty()) return;
        ClientboundUpdateAttributesPacket pkt = new ClientboundUpdateAttributesPacket(player.getId(), syncable);
        for (UUID uid : participants) {
            ServerPlayer viewer = srv.getPlayerList().getPlayer(uid);
            if (viewer != null && viewer.connection != null) {
                viewer.connection.send(pkt);
            }
        }
    }

    private static void setAttr(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
        var inst = player.getAttribute(attr);
        if (inst != null) inst.setBaseValue(val);
    }

    private void tickTestPerks(ServerPlayer sp, ServerLevel level, MinecraftServer server) {
        Map<RoundsPerk, Integer> perks = activeTestPerks.get(sp.getUUID());
        if (perks == null || perks.isEmpty()) return;
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(perks, 100);

        // Spider wall climb
        if (stats.spiderAbility() && sp.horizontalCollision) {
            Vec3 v = sp.getDeltaMovement();
            sp.setDeltaMovement(v.x, 0.24, v.z);
            sp.fallDistance = 0.0;
            sp.syncVelocity = true;
            if (sp.connection != null) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }

        // Bouncy Player landing bounce
        double curVy = sp.getDeltaMovement().y;
        double prevVy = testLastVy.getOrDefault(sp.getUUID(), 0.0);
        if (stats.bouncyPlayer() && sp.onGround() && prevVy < -0.32 && !sp.isShiftKeyDown()) {
            double bounceY = Math.min(1.15, Math.max(0.55, -prevVy * 0.85));
            Vec3 dm = sp.getDeltaMovement();
            sp.setDeltaMovement(dm.x, bounceY, dm.z);
            sp.syncVelocity = true;
            if (sp.connection != null) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            SoundHelper.play(sp, SoundEvents.SLIME_JUMP, 0.7f, 1.25f);
        }
        testLastVy.put(sp.getUUID(), curVy);

        // Kaioken fiery aura
        if (testKaiokenActive.contains(sp.getUUID()) && server.getTickCount() % 4 == 0) {
            sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 30, 2, true, false, true));
            level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.9, sp.getZ(), 5, 0.35, 0.55, 0.35, 0.03);
        }

        // TITAN Seismic Stomp shockwave on landing in Testing Grounds!
        if (stats.titanBoss()) {
            if (!sp.onGround()) {
                testTitanPeakFall.put(sp.getUUID(), Math.max(testTitanPeakFall.getOrDefault(sp.getUUID(), 0.0), sp.fallDistance));
            } else {
                double peak = testTitanPeakFall.getOrDefault(sp.getUUID(), 0.0);
                if (peak >= 2.8) {
                    RoundsPerk.TitanScaling ts = RoundsPerk.computeTitanScaling(3);
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY() + 0.3, sp.getZ(), 1, 0, 0, 0, 0);
                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, sp.getX(), sp.getY() + 0.25, sp.getZ(), 24, 2.2, 0.2, 2.2, 0.08);
                    level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.55f);
                    AABB stompBox = sp.getBoundingBox().inflate(5.5, 2.5, 5.5);
                    for (Entity e : level.getEntities(sp, stompBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
                        Vec3 away = e.position().subtract(sp.position());
                        double hLen = Math.hypot(away.x, away.z);
                        double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                        double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                        e.setDeltaMovement(nx * 1.1, 0.7, nz * 1.1);
                        e.syncVelocity = true;
                        ((LivingEntity) e).hurtServer(level, level.damageSources().playerAttack(sp), (float) ts.stompDamage());
                    }
                }
                testTitanPeakFall.put(sp.getUUID(), 0.0);
            }
        }
    }

    private InteractionResult tryHandleRoundsGadget(ServerPlayer player, InteractionHand hand, ItemStack stack, ServerLevel sl) {
        String tagId = HubItems.getItemId(stack);
        if (tagId.isEmpty()) return InteractionResult.PASS;
        long now = sl.getGameTime();

        if (RoundsGame.ITEM_INSTANT_TNT.equals(tagId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            PrimedTnt tnt = new PrimedTnt(sl, eye.x + look.x, eye.y + look.y, eye.z + look.z, player);
            tnt.setFuse(25);
            tnt.setDeltaMovement(look.scale(1.1).add(0, 0.25, 0));
            sl.addFreshEntity(tnt);
            SoundHelper.play(player, SoundEvents.TNT_PRIMED, 0.9f, 1.2f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_GHOST_VEIL.equals(tagId)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, false, false, true));
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.35, 0.5, 0.35, 0.05);
            SoundHelper.play(player, SoundEvents.PHANTOM_FLAP, 0.9f, 1.3f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_KAIOKEN.equals(tagId)) {
            boolean on = !testKaiokenActive.contains(player.getUUID());
            if (on) {
                testKaiokenActive.add(player.getUUID());
                SoundHelper.play(player, SoundEvents.BLAZE_SHOOT, 0.9f, 1.3f);
                SoundHelper.sendActionBar(player, Component.literal("🔥 KAIOKEN ACTIVATED! (Speed III + +1 Reach)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            } else {
                testKaiokenActive.remove(player.getUUID());
                SoundHelper.play(player, SoundEvents.FIRE_EXTINGUISH, 0.8f, 1.1f);
                SoundHelper.sendActionBar(player, Component.literal("Kaioken deactivated.").withStyle(ChatFormatting.GRAY));
            }
            applyTestPerkAttributes(player, activeTestPerks.get(player.getUUID()));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_MAGNETIZER.equals(tagId)) {
            boolean repel = player.isShiftKeyDown();
            AABB box = player.getBoundingBox().inflate(14.0);
            int count = 0;
            for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                Vec3 dir = repel ? e.position().subtract(player.position()) : player.position().subtract(e.position());
                if (dir.lengthSqr() > 1e-4) {
                    e.setDeltaMovement(dir.normalize().scale(repel ? 1.55 : 1.35).add(0, 0.45, 0));
                    e.syncVelocity = true;
                    count++;
                }
            }
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.8, 0.8, 1.8, 0.15);
            SoundHelper.play(player, SoundEvents.BEACON_ACTIVATE, 0.8f, repel ? 1.5f : 0.85f);
            SoundHelper.sendActionBar(player, Component.literal((repel ? "🧲 MAGNET REPEL (" : "🧲 MAGNET YANK (") + count + " targets)")
                    .withStyle(repel ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_GRAPPLE_HOOK.equals(tagId) || RoundsGame.ITEM_WEB_SHOOTER.equals(tagId)) {
            boolean isWeb = RoundsGame.ITEM_WEB_SHOOTER.equals(tagId);
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            LivingEntity hitMob = findLookedAtEntity(sl, player, 28.0);
            if (hitMob != null) {
                if (isWeb) {
                    hitMob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 4));
                    sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, hitMob.getX(), hitMob.getY() + 1.0, hitMob.getZ(), 18, 0.4, 0.5, 0.4, 0.1);
                } else {
                    Vec3 pull = player.position().subtract(hitMob.position()).normalize().scale(1.5).add(0, 0.45, 0);
                    hitMob.setDeltaMovement(pull);
                    hitMob.syncVelocity = true;
                }
                SoundHelper.play(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0f, 1.25f);
                return InteractionResult.SUCCESS;
            }
            HitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(28.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.BLOCK) {
                Vec3 zip = hit.getLocation().subtract(player.position()).normalize().scale(1.85).add(0, 0.35, 0);
                player.setDeltaMovement(zip);
                player.syncVelocity = true;
                if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
                SoundHelper.play(player, SoundEvents.FISHING_BOBBER_THROW, 0.9f, 1.35f);
            }
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_PORTAL_GUN.equals(tagId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            HitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(24.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 dest = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(look.scale(1.2)) : eye.add(look.scale(18.0));
            sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.6, 0.4, 0.2);
            player.teleportTo(sl, dest.x, dest.y, dest.z, Set.of(), player.getYRot(), player.getXRot(), true);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, dest.x, dest.y + 1.0, dest.z, 24, 0.4, 0.6, 0.4, 0.15);
            SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.3f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_FORCE_FOCUS.equals(tagId)) {
            LivingEntity target = findLookedAtEntity(sl, player, 22.0);
            if (target != null) {
                Vec3 hurl = player.getLookAngle().normalize().scale(2.1).add(0, 0.9, 0);
                target.setDeltaMovement(hurl);
                target.syncVelocity = true;
                target.hurtServer(sl, sl.damageSources().magic(), 6.0f);
                sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.4, 0.5, 0.4, 0.12);
                SoundHelper.play(player, SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.4f);
            }
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_TIME_STOP.equals(tagId)) {
            AABB box = player.getBoundingBox().inflate(24.0);
            for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                ((LivingEntity) e).addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 9));
                sl.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.35, 0.5, 0.35, 0.04);
            }
            SoundHelper.play(player, SoundEvents.BELL_RESONATE, 1.0f, 0.6f);
            SoundHelper.sendActionBar(player, Component.literal("⏳ ZA WARUDO! Nearby dummies frozen!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_BLUE_SHELL.equals(tagId)) {
            LivingEntity target = findNearestLiving(sl, player, 40.0);
            if (target != null) {
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.getX(), target.getY() + 0.5, target.getZ(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 0.8, target.getZ(), 28, 0.8, 0.6, 0.8, 0.14);
                target.setDeltaMovement(0, 1.3, 0);
                target.syncVelocity = true;
                target.hurtServer(sl, sl.damageSources().explosion(player, player), 10.0f);
                SoundHelper.play(player, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.1f);
            }
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_DOMAIN_SEAL.equals(tagId)) {
            Vec3 c = player.position();
            for (int deg = 0; deg < 360; deg += 15) {
                double rad = Math.toRadians(deg);
                sl.sendParticles(ParticleTypes.WITCH, c.x + Math.cos(rad) * 8.0, c.y + 1.0, c.z + Math.sin(rad) * 8.0, 2, 0.1, 1.2, 0.1, 0.02);
            }
            for (Entity e : sl.getEntities(player, player.getBoundingBox().inflate(10.0), ent -> ent instanceof LivingEntity && ent.isAlive())) {
                ((LivingEntity) e).addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 90, 9));
            }
            SoundHelper.play(player, SoundEvents.END_PORTAL_SPAWN, 0.7f, 1.2f);
            SoundHelper.sendActionBar(player, Component.literal("✦ DOMAIN EXPANSION: Infinite Void!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_GRAVITY_WELL.equals(tagId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 center = eye.add(player.getLookAngle().normalize().scale(8.0));
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 36, 1.5, 1.5, 1.5, 0.08);
            AABB box = new AABB(center.x - 10, center.y - 6, center.z - 10, center.x + 10, center.y + 6, center.z + 10);
            for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                Vec3 pull = center.subtract(e.position()).normalize().scale(1.3);
                e.setDeltaMovement(pull);
                e.syncVelocity = true;
            }
            SoundHelper.play(player, SoundEvents.ENDER_EYE_DEATH, 1.0f, 0.65f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_SWAPPER_ORB.equals(tagId)) {
            LivingEntity target = findLookedAtEntity(sl, player, 28.0);
            if (target != null) {
                Vec3 pPos = player.position();
                Vec3 tPos = target.position();
                player.teleportTo(sl, tPos.x, tPos.y, tPos.z, Set.of(), player.getYRot(), player.getXRot(), true);
                target.setPos(pPos.x, pPos.y, pPos.z);
                SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.4f);
            }
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_DECOY_ORB.equals(tagId)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false, true));
            spawnDummyAhead(sl, player);
            SoundHelper.play(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9f, 1.15f);
            return InteractionResult.SUCCESS;
        }
        if ("rounds_pearlbound_pearl".equals(tagId)) {
            ThrownEnderpearl pearl = new ThrownEnderpearl(sl, player, new ItemStack(Items.ENDER_PEARL));
            pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.5f, 1.0f);
            sl.addFreshEntity(pearl);
            SoundHelper.play(player, SoundEvents.ENDER_PEARL_THROW, 0.8f, 1.1f);
            return InteractionResult.SUCCESS;
        }
        if ("rounds_machine_bow".equals(tagId)) {
            if (now - testGadgetCooldown.getOrDefault(player.getUUID(), 0L) < 4L) {
                return InteractionResult.SUCCESS;
            }
            testGadgetCooldown.put(player.getUUID(), now);
            Arrow arrow = new Arrow(sl, player, new ItemStack(Items.ARROW), stack);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 3.0f, 1.5f);
            arrow.setBaseDamage(3.0);
            sl.addFreshEntity(arrow);
            SoundHelper.play(player, SoundEvents.ARROW_SHOOT, 0.8f, 1.45f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_SMOKE_BOMB.equals(tagId)) {
            Vec3 c = player.position();
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 1.0, c.z, 40, 2.2, 1.2, 2.2, 0.04);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.8, c.z, 24, 2.0, 1.0, 2.0, 0.03);
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, true, false, true));
            SoundHelper.play(player, SoundEvents.FIRE_EXTINGUISH, 0.9f, 0.7f);
            SoundHelper.sendActionBar(player, Component.literal("💨 SMOKE BOMB deployed!").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_SPRING_CHARM.equals(tagId)) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize().scale(0.55);
            player.setDeltaMovement(horiz.x, 1.08, horiz.z);
            player.syncVelocity = true;
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 18, 0.45, 0.15, 0.45, 0.08);
            SoundHelper.play(player, SoundEvents.SLIME_JUMP, 1.0f, 1.35f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_FIRECRACKER_BOW.equals(tagId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            HitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(26.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 impact = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(22.0));
            for (int i = 1; i <= 14; i++) {
                Vec3 pt = eye.lerp(impact, i / 14.0);
                sl.sendParticles(ParticleTypes.FIREWORK, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.01);
            }
            sl.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 2, 0.3, 0.3, 0.3, 0.05);
            sl.sendParticles(ParticleTypes.FIREWORK, impact.x, impact.y, impact.z, 26, 0.8, 0.8, 0.8, 0.2);
            AABB blast = new AABB(impact.x - 3.6, impact.y - 3.6, impact.z - 3.6, impact.x + 3.6, impact.y + 3.6, impact.z + 3.6);
            for (Entity e : sl.getEntities(player, blast, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                e.setDeltaMovement(0, 0.55, 0);
                e.syncVelocity = true;
                ((LivingEntity) e).hurtServer(sl, sl.damageSources().explosion(player, player), 7.0f);
            }
            SoundHelper.play(player, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 1.05f);
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_FLASHBANG.equals(tagId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 burst = eye.add(player.getLookAngle().normalize().scale(7.5));
            sl.sendParticles(ParticleTypes.END_ROD, burst.x, burst.y, burst.z, 36, 1.8, 1.2, 1.8, 0.22);
            AABB box = new AABB(burst.x - 6, burst.y - 4, burst.z - 6, burst.x + 6, burst.y + 4, burst.z + 6);
            for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                ((LivingEntity) e).addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
                ((LivingEntity) e).addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
            }
            SoundHelper.play(player, SoundEvents.BELL_RESONATE, 1.0f, 1.85f);
            SoundHelper.sendActionBar(player, Component.literal("✨ FLASHBANG!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_BEEHIVE_BOMB.equals(tagId)) {
            Vec3 origin = player.getEyePosition().add(player.getLookAngle().normalize().scale(4.0));
            LivingEntity dummyTarget = findLookedAtEntity(sl, player, 24.0);
            for (int i = 0; i < 3; i++) {
                var bee = EntityTypes.BEE.create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                if (bee == null) continue;
                double ang = (i * 2.0 * Math.PI) / 3.0;
                bee.setPos(origin.x + Math.cos(ang) * 0.65, origin.y + 0.3, origin.z + Math.sin(ang) * 0.65);
                if (dummyTarget != null) {
                    bee.setTarget(dummyTarget);
                    bee.setPersistentAngerTarget(net.minecraft.world.entity.EntityReference.of(dummyTarget));
                    bee.setPersistentAngerEndTime(sl.getGameTime() + 200L);
                }
                sl.addFreshEntity(bee);
            }
            sl.sendParticles(ParticleTypes.FALLING_HONEY, origin.x, origin.y + 0.4, origin.z, 22, 0.7, 0.5, 0.7, 0.05);
            SoundHelper.play(player, SoundEvents.BEEHIVE_EXIT, 1.0f, 1.0f);
            SoundHelper.sendActionBar(player, Component.literal("🐝 Released 3 Angry Bees!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_LANDMINE.equals(tagId)) {
            Vec3 mp = player.position().add(player.getLookAngle().normalize().scale(3.0));
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mp.x, mp.y + 0.4, mp.z, 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.FLAME, mp.x, mp.y + 0.3, mp.z, 20, 0.6, 0.4, 0.6, 0.12);
            AABB blast = new AABB(mp.x - 3.8, mp.y - 2.0, mp.z - 3.8, mp.x + 3.8, mp.y + 3.0, mp.z + 3.8);
            for (Entity e : sl.getEntities(player, blast, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                e.setDeltaMovement(0, 0.78, 0);
                e.syncVelocity = true;
                ((LivingEntity) e).hurtServer(sl, sl.damageSources().explosion(player, player), 7.0f);
            }
            SoundHelper.play(player, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.2f);
            SoundHelper.sendActionBar(player, Component.literal("💣 Landmine test blast (3.5 ❤)!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        if (RoundsGame.ITEM_FORTRESS_WALL.equals(tagId)) {
            Vec3 wallPos = player.position().add(player.getLookAngle().normalize().scale(2.5));
            sl.sendParticles(ParticleTypes.CLOUD, wallPos.x, wallPos.y + 1.2, wallPos.z, 26, 1.8, 1.0, 1.8, 0.04);
            SoundHelper.play(player, SoundEvents.STONE_PLACE, 1.1f, 0.8f);
            SoundHelper.sendActionBar(player, Component.literal("🏰 Fortress Wall (5×3 Cobble & Glass in ROUNDS!)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private LivingEntity findLookedAtEntity(ServerLevel sl, ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5);
        LivingEntity best = null;
        double bestDist = range;
        for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist < bestDist && dist > 0.2 && to.normalize().dot(look) > 0.88) {
                bestDist = dist;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    private LivingEntity findNearestLiving(ServerLevel sl, ServerPlayer player, double range) {
        AABB box = player.getBoundingBox().inflate(range);
        LivingEntity best = null;
        double bestDistSq = range * range;
        for (Entity e : sl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            double dSq = e.distanceToSqr(player);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = (LivingEntity) e;
            }
        }
        return best;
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
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.FLY_INTO_WALL)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.ENDER_PEARL)) {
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
        int perkCount = getActiveTestPerks(viewer.getUUID()).size();
        List<String> lines = new ArrayList<>(List.of(
                "§6★ Slot 8: §fAll-Games Armory",
                "§cN: §7Gun Range §8| §bE: §7Swing",
                "§eW: §7Blast Pit §8| §dS: §7Combat",
                "§aV/C: §7Stilt Legs §8| §aR: §7Reload"
        ));
        if (perkCount > 0) {
            lines.add("§d✦ ROUNDS Perks: §f" + perkCount + " active");
        }
        return ServerHudSyncPayload.minigame(
                io.github.landrcy.finlandia.FinlandiaMod.SERVER_NAME,
                io.github.landrcy.finlandia.FinlandiaMod.getModVersion(),
                totalOnline,
                "Testing Grounds",
                zone,
                lines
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
