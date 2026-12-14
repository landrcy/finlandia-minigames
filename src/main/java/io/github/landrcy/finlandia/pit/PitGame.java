package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.FireballRules;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Standalone native Java <b>The Pit</b> minigame on the monumental <b>Gladiator Ring</b> Colosseum:
 * <ul>
 *   <li><b>Floating Sky-Dome Sanctuary ({@code Y + 35})</b>: 100% PvP-safe spawn ring with Pit Upgrade
 *       Shop NPC, Pit Perks NPC, Enchanting Tables &amp; Anvils</li>
 *   <li><b>Slow-Falling Drop Oculus</b>: jump right through the central golden hole for automatic
 *       Slow Falling into the {@code 60×60} Sandy Pit &amp; 4 Molten Lava Ravines!</li>
 *   <li><b>Continuous Pit PvP, Gold, XP Levels, Kill Streaks, Bounties &amp; Golden Heads</b>:
 *       earn Gold &amp; XP on every kill, build kill streaks for escalating Gold Bounties, unlock &amp;
 *       toggle up to 3 Perks, and buy Diamond armor, swords, Obsidian, Wind Charges &amp; Fishing Rods!</li>
 * </ul>
 */
public final class PitGame implements FinlandiaGame {

    public static final int STARTING_GOLD = 100;
    public static final int KILL_GOLD_REWARD = 25;
    public static final int KILL_XP_REWARD = 20;
    public static final int XP_PER_LEVEL = 100;
    public static final int OBSIDIAN_LIFETIME_TICKS = 60 * 20;
    public static final int SPAWN_CHANNEL_TICKS = 10 * 20;
    public static final double SPAWN_CHANNEL_MAX_MOVE_SQR = 0.35 * 0.35;
    public static final double JUGGERNAUT_MAX_HEALTH = 24.0;
    public static final int BOUNTY_HUNTER_BONUS_GOLD = 15;
    public static final int TRICKLE_DOWN_BONUS_XP = 15;
    public static final String GOLDEN_HEAD_TAG = "finlandia_pit_ghead";
    public static final String PIT_FIREBALL_TAG = "finlandia_pit_fireball";

    private static final long COMBAT_CREDIT_WINDOW_TICKS = 10 * 20L;

    public static final class PitProfile {
        int gold = STARTING_GOLD;
        int xp = 0;
        int kills = 0;
        int deaths = 0;
        int currentStreak = 0;
        int bestStreak = 0;
        int bounty = 0;
        final Set<PitPerk> unlockedPerks = EnumSet.of(PitPerk.GOLDEN_HEADS);
        final Set<PitPerk> activePerks = EnumSet.of(PitPerk.GOLDEN_HEADS);
        final java.util.EnumMap<PitGearUpgrade, Integer> gearTiers = new java.util.EnumMap<>(PitGearUpgrade.class);

        public int getLevel() {
            return 1 + (xp / XP_PER_LEVEL);
        }
    }

    private static final class ActivePitPlayer {
        final UUID uuid;
        boolean inSkyDome = true;
        boolean slowFallingDrop = false;
        int landingGraceTicks = 0;
        UUID lastAttacker = null;
        long lastAttackedTick = -1000L;
        long lastCombatTick = -1000L;
        int spawnChannelTicks = 0;
        Vec3 spawnChannelAnchor = null;
        final Set<UUID> firstStrikeVictims = new HashSet<>();

        ActivePitPlayer(UUID uuid) {
            this.uuid = uuid;
        }
    }

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Map<UUID, ActivePitPlayer> activePlayers = new LinkedHashMap<>();
    private final Map<UUID, PitProfile> profiles = new HashMap<>();
    private final Map<BlockPos, Long> tempObsidianExpiry = new LinkedHashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ THE PIT • Gladiator Ring • Jump Down to Fight! ⚔")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private boolean arenaBuilt = false;
    private long tickCount = 0L;

    public PitGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    public static int bountyForStreak(int streak) {
        if (streak >= 25) return 500;
        if (streak >= 15) return 250;
        if (streak >= 10) return 100;
        if (streak >= 5) return 50;
        return 0;
    }

    public static ItemStack createGoldenHead() {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD, 1);
        head.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Golden Head")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        head.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click for instant healing and speed.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(GOLDEN_HEAD_TAG, true);
        head.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return head;
    }

    public static boolean isGoldenHead(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.PLAYER_HEAD)) {
            return false;
        }
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd != null && cd.copyTag().getBooleanOr(GOLDEN_HEAD_TAG, false);
    }

    public static ItemStack createPitFireball(int count) {
        ItemStack fb = new ItemStack(Items.FIRE_CHARGE, count);
        fb.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Pit Fireball")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        fb.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-click to hurl an explosive fireball.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(PIT_FIREBALL_TAG, true);
        fb.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return fb;
    }

    public static ItemStack createOneUsePitMace() {
        ItemStack mace = new ItemStack(Items.MACE, 1);
        mace.set(DataComponents.CUSTOM_NAME, Component.literal("✦ 1-Use Mace")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        mace.set(DataComponents.MAX_DAMAGE, 1);
        mace.set(DataComponents.DAMAGE, 0);
        mace.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("A devastating single-use aerial smash.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return mace;
    }

    private static void applyEnchant(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key, int lvl) {
        if (level == null || stack.isEmpty()) return;
        var reg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        stack.enchant(reg.getOrThrow(key), lvl);
    }

    public PitProfile getOrCreateProfile(UUID uuid) {
        return profiles.computeIfAbsent(uuid, k -> new PitProfile());
    }

    public int getGold(UUID uuid) {
        return getOrCreateProfile(uuid).gold;
    }

    public int getLevel(UUID uuid) {
        return getOrCreateProfile(uuid).getLevel();
    }

    public int getKillStreak(UUID uuid) {
        return getOrCreateProfile(uuid).currentStreak;
    }

    public int getBounty(UUID uuid) {
        return getOrCreateProfile(uuid).bounty;
    }

    public boolean isInSkyDome(UUID uuid) {
        ActivePitPlayer ap = activePlayers.get(uuid);
        return ap != null && ap.inSkyDome;
    }

    public boolean isSlowFallingDrop(UUID uuid) {
        ActivePitPlayer ap = activePlayers.get(uuid);
        return ap != null && ap.slowFallingDrop;
    }

    public boolean isSpawnChanneling(UUID uuid) {
        ActivePitPlayer ap = activePlayers.get(uuid);
        return ap != null && ap.spawnChannelTicks > 0;
    }

    public int getSpawnChannelTicks(UUID uuid) {
        ActivePitPlayer ap = activePlayers.get(uuid);
        return ap != null ? ap.spawnChannelTicks : 0;
    }

    public boolean hasUnlockedPerk(UUID uuid, PitPerk perk) {
        return getOrCreateProfile(uuid).unlockedPerks.contains(perk);
    }

    public boolean hasActivePerk(UUID uuid, PitPerk perk) {
        return getOrCreateProfile(uuid).activePerks.contains(perk);
    }

    public Set<PitPerk> getActivePerks(UUID uuid) {
        return EnumSet.copyOf(getOrCreateProfile(uuid).activePerks);
    }

    public ServerLevel resolveLevel(MinecraftServer server) {
        if (server == null) return null;
        ServerLevel dedicated = server.getLevel(FinlandiaWorlds.THE_PIT_DIMENSION);
        if (dedicated != null) {
            return dedicated;
        }
        return FinlandiaWorlds.getVoidLevel(server);
    }

    public BlockPos resolveCenter(ServerLevel level) {
        if (level != null && level.dimension().equals(FinlandiaWorlds.VOID_DIMENSION)) {
            return PitArenaBuilder.FALLBACK_CENTER;
        }
        return PitArenaBuilder.PRIMARY_CENTER;
    }

    public void ensureArenaBuilt(ServerLevel level) {
        if (level == null || arenaBuilt) {
            return;
        }
        PitArenaBuilder.ensureBuilt(level, resolveCenter(level));
        arenaBuilt = true;
    }

    @Override
    public String id() {
        return "pit";
    }

    @Override
    public String displayName() {
        return "The Pit";
    }

    @Override
    public String shortDescription() {
        return "Gladiator Ring Colosseum • Slow-Falling Drop PvP, Gold, Streaks & Perks!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Drop from the Y+35 Floating Sky-Dome with Slow Falling into Gladiator Ring!",
                "60x60 Sandy Colosseum Pit + 4 Molten Lava Ravines & Bridges!",
                "Continuous PvP: earn Gold, XP Levels, Kill-Streak Bounties & Golden Heads!",
                "Expanded Shop (/pit shop), 14 Combat Perks (/pit perks) & /pit spawn warp!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.GOLDEN_SWORD;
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
        for (ActivePitPlayer ap : activePlayers.values()) {
            if (!ap.inSkyDome) fighting++;
        }
        return participants.isEmpty()
                ? "Gladiator Ring Ready"
                : fighting + " in Pit • " + (participants.size() - fighting) + " in Sky-Dome";
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player.isRemoved()) return false;
        ServerLevel level = resolveLevel(server);
        if (level == null) {
            player.sendSystemMessage(Component.literal("The Pit dimension is unavailable!").withStyle(ChatFormatting.RED));
            return false;
        }
        ensureArenaBuilt(level);

        if (participants.contains(player.getUUID())) {
            respawnInSkyDome(player, level, activePlayers.get(player.getUUID()));
            return true;
        }

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        ActivePitPlayer ap = new ActivePitPlayer(player.getUUID());
        activePlayers.put(player.getUUID(), ap);
        PitProfile profile = getOrCreateProfile(player.getUUID());
        bossBar.addPlayer(player);

        BlockPos center = resolveCenter(level);
        Vec3 spawn = PitArenaBuilder.getSkyDomeSpawn(center);
        ServerPlayer.RespawnConfig respawnCfg = new ServerPlayer.RespawnConfig(
                LevelData.RespawnData.of(level.dimension(), BlockPos.containing(spawn), 180.0f, 0.0f),
                true
        );
        player.setRespawnPosition(respawnCfg, false);

        respawnInSkyDome(player, level, ap);
        updateBossBar();

        SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.85f, 1.15f);
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("  ⚔ Welcome to THE PIT • Gladiator Ring! ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  • You are safe in the ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Floating Sky-Dome (Y+35)").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" — jump through the center Drop Oculus (Slow Falling) to fight!").withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("  • Level ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("[" + profile.getLevel() + "]").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" • Gold: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(profile.gold + "g").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("  "))
                .append(Component.literal("[⚔ Pit Shop]")
                        .withStyle(s -> s.withColor(ChatFormatting.GOLD).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/pit shop"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Spend Gold on Diamond gear & utilities")))))
                .append(Component.literal("  "))
                .append(Component.literal("[✦ Perks]")
                        .withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/pit perks"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Unlock & equip up to 3 Pit Perks")))))
                .append(Component.literal("  "))
                .append(Component.literal("[★ Hub]")
                        .withStyle(s -> s.withColor(ChatFormatting.YELLOW).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/hub"))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Return to Finlandia Sky Hub"))))));
        player.sendSystemMessage(Component.literal("========================================").withStyle(ChatFormatting.GOLD));
        return true;
    }

    public void respawnInSkyDome(ServerPlayer player, ServerLevel level, ActivePitPlayer ap) {
        if (ap == null) return;
        ap.inSkyDome = true;
        ap.slowFallingDrop = false;
        ap.landingGraceTicks = 0;
        ap.lastAttacker = null;
        ap.spawnChannelTicks = 0;
        ap.spawnChannelAnchor = null;
        ap.firstStrikeVictims.clear();

        sharedStates.prepareClean(player, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.fallDistance = 0.0;
        player.clearFire();

        equipStarterPitGear(player);
        syncPerkAttributes(player, true);

        Vec3 spawn = PitArenaBuilder.getSkyDomeSpawn(resolveCenter(level));
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 12.0f, true);
        SoundHelper.sendActionBar(player,
                Component.literal("✦ Sky-Dome Safe Zone • Jump down the Drop Oculus to enter Gladiator Ring!")
                        .withStyle(ChatFormatting.GOLD));
    }

    /**
     * Teleports a Pit participant back up to the Sky-Dome Sanctuary <b>keeping all of their gear, armor,
     * potions, and inventory intact</b>! Used when {@code /pit spawn} completes its 10-second stand-still warp.
     */
    public void returnToSkyDomeKeepGear(ServerPlayer player, ServerLevel level, ActivePitPlayer ap, boolean announce) {
        if (ap == null || level == null) return;
        ap.inSkyDome = true;
        ap.slowFallingDrop = false;
        ap.landingGraceTicks = 0;
        ap.lastAttacker = null;
        ap.spawnChannelTicks = 0;
        ap.spawnChannelAnchor = null;
        ap.firstStrikeVictims.clear();

        player.removeEffect(MobEffects.SLOW_FALLING);
        player.fallDistance = 0.0;
        player.clearFire();
        syncPerkAttributes(player, true);
        player.setHealth(player.getMaxHealth());

        Vec3 spawn = PitArenaBuilder.getSkyDomeSpawn(resolveCenter(level));
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 12.0f, true);
        updateBossBar();
        if (announce) {
            SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.2f);
            SoundHelper.sendTitle(
                    player,
                    Component.literal("SKY-DOME").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("Returned safely with your gear!").withStyle(ChatFormatting.YELLOW),
                    4, 28, 8
            );
        }
    }

    private void syncPerkAttributes(ServerPlayer player, boolean healUp) {
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp == null) return;
        double target = hasActivePerk(player.getUUID(), PitPerk.JUGGERNAUT) ? JUGGERNAUT_MAX_HEALTH : 20.0;
        if (Math.abs(maxHp.getBaseValue() - target) > 0.01) {
            maxHp.setBaseValue(target);
        }
        if (player.getHealth() > (float) target) {
            player.setHealth((float) target);
        } else if (healUp && hasActivePerk(player.getUUID(), PitPerk.JUGGERNAUT) && player.getHealth() >= 19.9f) {
            player.setHealth((float) target);
        }
    }

    public void equipStarterPitGear(ServerPlayer player) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        ServerLevel level = resolveLevel(player.level().getServer());
        player.getInventory().clearContent();

        int swordTier = getGearTier(player.getUUID(), PitGearUpgrade.SWORD);
        ItemStack sword = swordTier > 0
                ? PitGearUpgrade.SWORD.buildUpgradedStack(level, swordTier)
                : PitShopMenu.makeUnbreakable(Items.IRON_SWORD, 1);
        player.getInventory().setItem(0, sword);

        int bowTier = getGearTier(player.getUUID(), PitGearUpgrade.BOW);
        ItemStack bow = bowTier > 0
                ? PitGearUpgrade.BOW.buildUpgradedStack(level, bowTier)
                : PitShopMenu.makeUnbreakable(Items.BOW, 1);
        player.getInventory().setItem(1, bow);

        int axeTier = getGearTier(player.getUUID(), PitGearUpgrade.AXE);
        if (axeTier > 0) {
            player.getInventory().setItem(2, PitGearUpgrade.AXE.buildUpgradedStack(level, axeTier));
        }

        player.getInventory().setItem(8, new ItemStack(Items.ARROW, 16));

        int helmTier = getGearTier(player.getUUID(), PitGearUpgrade.HELMET);
        ItemStack helm = helmTier > 0
                ? PitGearUpgrade.HELMET.buildUpgradedStack(level, helmTier)
                : (profile.activePerks.contains(PitPerk.SAFETY_FIRST)
                        ? PitShopMenu.makeUnbreakable(Items.CHAINMAIL_HELMET, 1)
                        : ItemStack.EMPTY);
        int chestTier = getGearTier(player.getUUID(), PitGearUpgrade.CHESTPLATE);
        ItemStack chest = chestTier > 0
                ? PitGearUpgrade.CHESTPLATE.buildUpgradedStack(level, chestTier)
                : PitShopMenu.makeUnbreakable(Items.CHAINMAIL_CHESTPLATE, 1);
        int legsTier = getGearTier(player.getUUID(), PitGearUpgrade.LEGGINGS);
        ItemStack legs = legsTier > 0
                ? PitGearUpgrade.LEGGINGS.buildUpgradedStack(level, legsTier)
                : PitShopMenu.makeUnbreakable(Items.CHAINMAIL_LEGGINGS, 1);
        int bootsTier = getGearTier(player.getUUID(), PitGearUpgrade.BOOTS);
        ItemStack boots = bootsTier > 0
                ? PitGearUpgrade.BOOTS.buildUpgradedStack(level, bootsTier)
                : PitShopMenu.makeUnbreakable(Items.IRON_BOOTS, 1);

        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.getInventory().setSelectedSlot(0);
        player.containerMenu.sendAllDataToRemote();
    }

    // --- Shop, Gear Upgrades & Perks API ---

    public int getGearTier(UUID uuid, PitGearUpgrade track) {
        if (uuid == null || track == null) return 0;
        return getOrCreateProfile(uuid).gearTiers.getOrDefault(track, 0);
    }

    public boolean purchaseGearUpgrade(ServerPlayer player, PitGearUpgrade track) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        int current = profile.gearTiers.getOrDefault(track, 0);
        var nextOpt = track.nextTier(current);
        if (nextOpt.isEmpty()) {
            player.sendSystemMessage(Component.literal("★ " + track.getTitle() + " is already MAX tier!")
                    .withStyle(ChatFormatting.GREEN));
            return false;
        }
        PitGearUpgrade.TierSpec next = nextOpt.get();
        if (profile.gold < next.goldCost()) {
            player.sendSystemMessage(Component.literal("✖ Need " + next.goldCost() + "g to upgrade to "
                    + next.name() + " (you have " + profile.gold + "g)!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        profile.gold -= next.goldCost();
        int newTier = current + 1;
        profile.gearTiers.put(track, newTier);

        ServerLevel level = resolveLevel(player.level().getServer());
        applyGearUpgradeToPlayer(player, level, track, newTier);
        player.containerMenu.sendAllDataToRemote();
        player.sendSystemMessage(Component.literal("⬆ UPGRADED ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal(next.name()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" permanently for " + next.goldCost() + "g! (Balance: " + profile.gold + "g)")
                        .withStyle(ChatFormatting.GOLD)));
        return true;
    }

    private void applyGearUpgradeToPlayer(ServerPlayer player, ServerLevel level, PitGearUpgrade track, int tier) {
        ItemStack upgraded = track.buildUpgradedStack(level, tier);
        if (upgraded.isEmpty()) return;
        if (track.getArmorSlot() != null) {
            player.setItemSlot(track.getArmorSlot(), upgraded);
            return;
        }
        var inv = player.getInventory();
        switch (track) {
            case SWORD -> {
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack st = inv.getItem(i);
                    if (st.is(Items.IRON_SWORD) || st.is(Items.DIAMOND_SWORD) || st.is(Items.NETHERITE_SWORD)) {
                        inv.setItem(i, upgraded);
                        return;
                    }
                }
                if (inv.getItem(0).isEmpty()) {
                    inv.setItem(0, upgraded);
                } else {
                    inv.add(upgraded);
                }
            }
            case BOW -> {
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    if (inv.getItem(i).is(Items.BOW)) {
                        inv.setItem(i, upgraded);
                        return;
                    }
                }
                if (inv.getItem(1).isEmpty()) {
                    inv.setItem(1, upgraded);
                } else {
                    inv.add(upgraded);
                }
            }
            case AXE -> {
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack st = inv.getItem(i);
                    if (st.is(Items.IRON_AXE) || st.is(Items.DIAMOND_AXE) || st.is(Items.NETHERITE_AXE)) {
                        inv.setItem(i, upgraded);
                        return;
                    }
                }
                if (inv.getItem(2).isEmpty()) {
                    inv.setItem(2, upgraded);
                } else {
                    inv.add(upgraded);
                }
            }
            default -> inv.add(upgraded);
        }
    }

    public boolean purchaseShopOffer(ServerPlayer player, PitShopMenu.ShopOffer offer) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        if (profile.gold < offer.goldCost()) {
            player.sendSystemMessage(Component.literal("✖ Need " + offer.goldCost() + "g (you have " + profile.gold + "g)!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        profile.gold -= offer.goldCost();
        ServerLevel level = resolveLevel(player.level().getServer());
        Holder<Potion> potion = PitShopMenu.potionForOffer(offer.id());

        if ("iron_set".equals(offer.id())) {
            player.setItemSlot(EquipmentSlot.HEAD, PitShopMenu.makeUnbreakable(Items.IRON_HELMET, 1));
            player.setItemSlot(EquipmentSlot.CHEST, PitShopMenu.makeUnbreakable(Items.IRON_CHESTPLATE, 1));
            player.setItemSlot(EquipmentSlot.LEGS, PitShopMenu.makeUnbreakable(Items.IRON_LEGGINGS, 1));
            player.setItemSlot(EquipmentSlot.FEET, PitShopMenu.makeUnbreakable(Items.IRON_BOOTS, 1));
        } else if ("golden_head".equals(offer.id())) {
            player.getInventory().add(createGoldenHead());
        } else if ("diamond_sword".equals(offer.id())) {
            ItemStack sword = PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1);
            if (player.getInventory().getItem(0).is(Items.IRON_SWORD)) {
                player.getInventory().setItem(0, sword);
            } else {
                player.getInventory().add(sword);
            }
        } else if ("sharp_diamond_sword".equals(offer.id())) {
            ItemStack sword = PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1);
            sword.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Gladiator's Blade")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
            applyEnchant(level, sword, Enchantments.SHARPNESS, 1);
            ItemStack slot0 = player.getInventory().getItem(0);
            if (slot0.is(Items.IRON_SWORD) || (slot0.is(Items.DIAMOND_SWORD) && slot0.getEnchantments().isEmpty())) {
                player.getInventory().setItem(0, sword);
            } else {
                player.getInventory().add(sword);
            }
        } else if ("prot_diamond_chest".equals(offer.id())) {
            ItemStack chest = PitShopMenu.makeUnbreakable(Items.DIAMOND_CHESTPLATE, 1);
            chest.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Aegis Chestplate")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
            applyEnchant(level, chest, Enchantments.PROTECTION, 1);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
        } else if ("power_bow".equals(offer.id())) {
            ItemStack bow = PitShopMenu.makeUnbreakable(Items.BOW, 1);
            bow.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Marksman Bow")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
            applyEnchant(level, bow, Enchantments.POWER, 1);
            ItemStack slot1 = player.getInventory().getItem(1);
            if (slot1.is(Items.BOW) && slot1.getEnchantments().isEmpty()) {
                player.getInventory().setItem(1, bow);
            } else {
                player.getInventory().add(bow);
            }
        } else if ("quick_crossbow".equals(offer.id())) {
            ItemStack xbow = PitShopMenu.makeUnbreakable(Items.CROSSBOW, 1);
            xbow.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Rapid Crossbow")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
            applyEnchant(level, xbow, Enchantments.QUICK_CHARGE, 2);
            player.getInventory().add(xbow);
        } else if ("kb_stick".equals(offer.id())) {
            ItemStack stick = new ItemStack(Items.STICK, 1);
            stick.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Ravine Stick")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
            applyEnchant(level, stick, Enchantments.KNOCKBACK, 2);
            player.getInventory().add(stick);
        } else if ("pit_mace".equals(offer.id())) {
            player.getInventory().add(createOneUsePitMace());
        } else if ("pit_fireball".equals(offer.id())) {
            player.getInventory().add(createPitFireball(offer.count()));
        } else if (potion != null) {
            ItemStack brew = PotionContents.createItemStack(offer.icon(), potion);
            brew.set(DataComponents.CUSTOM_NAME, Component.literal("✦ " + offer.name())
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
            player.getInventory().add(brew);
        } else if (offer.autoEquipSlot() != null) {
            player.setItemSlot(offer.autoEquipSlot(), PitShopMenu.makeUnbreakable(offer.icon(), 1));
        } else {
            player.getInventory().add(PitShopMenu.makeUnbreakable(offer.icon(), offer.count()));
        }
        player.containerMenu.sendAllDataToRemote();
        player.sendSystemMessage(Component.literal("✦ Purchased ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(offer.name()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" for " + offer.goldCost() + "g! (Balance: " + profile.gold + "g)")
                        .withStyle(ChatFormatting.GOLD)));
        return true;
    }

    public boolean toggleOrUnlockPerk(ServerPlayer player, PitPerk perk) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        if (!profile.unlockedPerks.contains(perk)) {
            if (profile.gold < perk.getGoldCost()) {
                player.sendSystemMessage(Component.literal("✖ Need " + perk.getGoldCost() + "g to unlock " + perk.getDisplayName() + "!")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            profile.gold -= perk.getGoldCost();
            profile.unlockedPerks.add(perk);
            if (profile.activePerks.size() < PitPerk.MAX_ACTIVE_PERKS) {
                profile.activePerks.add(perk);
            }
            player.sendSystemMessage(Component.literal("✦ Unlocked Pit Perk: ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                    .append(Component.literal(perk.getDisplayName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" (" + profile.gold + "g left)").withStyle(ChatFormatting.GOLD)));
            if (perk == PitPerk.SAFETY_FIRST && isInSkyDome(player.getUUID())
                    && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                player.setItemSlot(EquipmentSlot.HEAD, PitShopMenu.makeUnbreakable(Items.CHAINMAIL_HELMET, 1));
                player.containerMenu.sendAllDataToRemote();
            }
            syncPerkAttributes(player, isInSkyDome(player.getUUID()));
            return true;
        }
        if (profile.activePerks.contains(perk)) {
            profile.activePerks.remove(perk);
            player.sendSystemMessage(Component.literal("Unequipped perk: " + perk.getDisplayName()).withStyle(ChatFormatting.YELLOW));
        } else {
            if (profile.activePerks.size() >= PitPerk.MAX_ACTIVE_PERKS) {
                player.sendSystemMessage(Component.literal("✖ Max " + PitPerk.MAX_ACTIVE_PERKS + " active perks — unequip one first!")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            profile.activePerks.add(perk);
            player.sendSystemMessage(Component.literal("✔ Equipped perk: " + perk.getDisplayName()).withStyle(ChatFormatting.GREEN));
            if (perk == PitPerk.SAFETY_FIRST && isInSkyDome(player.getUUID())
                    && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                player.setItemSlot(EquipmentSlot.HEAD, PitShopMenu.makeUnbreakable(Items.CHAINMAIL_HELMET, 1));
                player.containerMenu.sendAllDataToRemote();
            }
        }
        syncPerkAttributes(player, isInSkyDome(player.getUUID()));
        return true;
    }

    public void openShop(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join The Pit first (/pit) to open the Shop!").withStyle(ChatFormatting.RED));
            return;
        }
        PitShopMenu.open(player, this);
    }

    public void openUpgrades(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join The Pit first (/pit) to open Gear Upgrades!").withStyle(ChatFormatting.RED));
            return;
        }
        PitShopMenu.openUpgrades(player, this);
    }

    public void openPerks(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join The Pit first (/pit) to manage Perks!").withStyle(ChatFormatting.RED));
            return;
        }
        PitPerksMenu.open(player, this);
    }

    /**
     * Handles {@code /pit spawn}:
     * <ul>
     *   <li>If already safe in Sky-Dome: warps cleanly to the Sky-Dome pad keeping all gear.</li>
     *   <li>If fighting down in the Pit: starts a 10-second ({@link #SPAWN_CHANNEL_TICKS}) stand-still warp;
     *       moving or getting hit cancels it immediately, while holding still unhit teleports you back up
     *       to Sky-Dome keeping ALL of your gear and inventory!</li>
     * </ul>
     */
    public boolean respawnCommand(ServerPlayer player, MinecraftServer server) {
        ActivePitPlayer ap = activePlayers.get(player.getUUID());
        ServerLevel level = resolveLevel(server);
        if (ap == null || level == null) {
            return false;
        }
        if (ap.inSkyDome) {
            returnToSkyDomeKeepGear(player, level, ap, false);
            SoundHelper.sendActionBar(player,
                    Component.literal("✦ Teleported to Sky-Dome Spawn!").withStyle(ChatFormatting.GOLD));
            return true;
        }
        if (ap.spawnChannelTicks > 0) {
            int rem = Math.max(1, (int) Math.ceil(ap.spawnChannelTicks / 20.0));
            SoundHelper.sendActionBar(player,
                    Component.literal("✦ Returning to Spawn in " + rem + "s — stand still!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            return true;
        }
        ap.spawnChannelTicks = SPAWN_CHANNEL_TICKS;
        ap.spawnChannelAnchor = player.position();
        SoundHelper.play(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.85f, 1.15f);
        SoundHelper.sendTitle(
                player,
                Component.literal("WARPING TO SPAWN").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                Component.literal("Stand still for 10s without being hit!").withStyle(ChatFormatting.YELLOW),
                3, 30, 8
        );
        return true;
    }

    private void cancelSpawnChannel(ServerPlayer player, ActivePitPlayer ap, String reason) {
        if (ap.spawnChannelTicks <= 0) return;
        ap.spawnChannelTicks = 0;
        ap.spawnChannelAnchor = null;
        SoundHelper.play(player, SoundEvents.VILLAGER_NO, 0.85f, 0.9f);
        SoundHelper.sendTitle(
                player,
                Component.literal("SPAWN CANCELLED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal(reason).withStyle(ChatFormatting.YELLOW),
                2, 24, 6
        );
    }

    /** Test/audit helper that credits a kill to {@code killer} with full Gold, XP, Streak, Bounty & Golden Head rewards. */
    public void grantKillRewardForTest(ServerPlayer killer, int victimBounty) {
        applyKillRewards(killer, "GladiatorBot", victimBounty, killer.level().getServer());
    }

    public void adminAddGold(ServerPlayer player, int amount) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        profile.gold = Math.max(0, profile.gold + amount);
    }

    public void adminAddXp(ServerPlayer player, int amount) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        profile.xp = Math.max(0, profile.xp + amount);
    }

    public void adminBoostStreak(ServerPlayer player, int delta) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        profile.currentStreak = Math.max(0, profile.currentStreak + delta);
        if (profile.currentStreak > profile.bestStreak) {
            profile.bestStreak = profile.currentStreak;
        }
        profile.bounty = Math.max(profile.bounty, bountyForStreak(profile.currentStreak));
    }

    public void adminUnlockAllPerks(ServerPlayer player) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        profile.unlockedPerks.addAll(java.util.EnumSet.allOf(PitPerk.class));
    }

    public void adminGiveDiamondKit(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, PitShopMenu.makeUnbreakable(Items.DIAMOND_HELMET, 1));
        player.setItemSlot(EquipmentSlot.CHEST, PitShopMenu.makeUnbreakable(Items.DIAMOND_CHESTPLATE, 1));
        player.setItemSlot(EquipmentSlot.LEGS, PitShopMenu.makeUnbreakable(Items.DIAMOND_LEGGINGS, 1));
        player.setItemSlot(EquipmentSlot.FEET, PitShopMenu.makeUnbreakable(Items.DIAMOND_BOOTS, 1));
        player.getInventory().setItem(0, PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1));
        player.getInventory().add(createGoldenHead());
        player.getInventory().add(createGoldenHead());
        player.containerMenu.sendAllDataToRemote();
    }

    public boolean adminTeleportSkyDome(ServerPlayer player, MinecraftServer server) {
        ActivePitPlayer ap = activePlayers.get(player.getUUID());
        ServerLevel level = resolveLevel(server);
        if (ap == null || level == null) {
            return false;
        }
        returnToSkyDomeKeepGear(player, level, ap, true);
        return true;
    }

    // --- Tick Loop ---

    @Override
    public void tick(MinecraftServer server) {
        tickCount++;
        ServerLevel level = resolveLevel(server);
        if (level == null) return;

        // Expire temporary Pit Obsidian blocks cleanly after 60s
        if (!tempObsidianExpiry.isEmpty() && (tickCount % 20L) == 0L) {
            Iterator<Map.Entry<BlockPos, Long>> it = tempObsidianExpiry.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<BlockPos, Long> entry = it.next();
                if (tickCount >= entry.getValue()) {
                    if (level.getBlockState(entry.getKey()).is(Blocks.OBSIDIAN)) {
                        level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    it.remove();
                }
            }
        }

        if (participants.isEmpty()) {
            return;
        }

        BlockPos center = resolveCenter(level);
        int ox = center.getX();
        int oy = center.getY();
        int oz = center.getZ();
        int domeY = oy + PitArenaBuilder.DOME_OFFSET_Y;

        // Shimmering golden particles around the Sky-Dome Drop Oculus
        if ((tickCount % 6L) == 0L) {
            level.sendParticles(ParticleTypes.FLAME,
                    ox + 0.5, domeY + 0.4, oz + 0.5,
                    6, 3.2, 0.2, 3.2, 0.01);
        }

        boolean perkPulse = (tickCount % 20L) == 0L;
        for (UUID uuid : List.copyOf(participants)) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            ActivePitPlayer ap = activePlayers.get(uuid);
            if (player == null || ap == null || player.level() != level) {
                continue;
            }

            // Never starve in The Pit (consistent non-infinite saturation like other Finlandia games)
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(0.0f);

            // Passive Pit perks refreshed cleanly every second
            if (perkPulse) {
                syncPerkAttributes(player, false);
                if (hasActivePerk(uuid, PitPerk.FIREPROOF)) {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
                }
                if (hasActivePerk(uuid, PitPerk.OVERHEAL)) {
                    MobEffectInstance abs = player.getEffect(MobEffects.ABSORPTION);
                    if (abs != null && abs.getAmplifier() == 0 && abs.getDuration() > 2000) {
                        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, abs.getDuration(), 1, false, true, true));
                    }
                }
            }

            double dist = Math.hypot(player.getX() - (ox + 0.5), player.getZ() - (oz + 0.5));
            double py = player.getY();

            if (ap.inSkyDome) {
                player.fallDistance = 0.0;
                player.clearFire();
                // Player stepped off / jumped into the Central Drop Oculus (or out a Sky-Dome arch) -> Slow Falling drop!
                if (py < domeY - 0.6) {
                    ap.inSkyDome = false;
                    ap.slowFallingDrop = true;
                    ap.spawnChannelTicks = 0;
                    ap.spawnChannelAnchor = null;
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 180, 0, false, true, true));
                    SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 1.3f);
                    SoundHelper.sendActionBar(player,
                            Component.literal("✈ Dropping into Gladiator Ring — Slow Falling Active!")
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    updateBossBar();
                }
            } else {
                // /pit spawn 10-second stand-still warp channel
                if (ap.spawnChannelTicks > 0) {
                    if (ap.spawnChannelAnchor == null
                            || player.position().distanceToSqr(ap.spawnChannelAnchor) > SPAWN_CHANNEL_MAX_MOVE_SQR) {
                        cancelSpawnChannel(player, ap, "You moved!");
                    } else {
                        ap.spawnChannelTicks--;
                        if ((ap.spawnChannelTicks % 5) == 0) {
                            level.sendParticles(ParticleTypes.PORTAL,
                                    player.getX(), player.getY() + 1.0, player.getZ(),
                                    6, 0.35, 0.6, 0.35, 0.05);
                        }
                        if (ap.spawnChannelTicks <= 0) {
                            returnToSkyDomeKeepGear(player, level, ap, true);
                            continue;
                        } else if ((ap.spawnChannelTicks % 20) == 0) {
                            int secsLeft = ap.spawnChannelTicks / 20;
                            SoundHelper.sendActionBar(player,
                                    Component.literal("✦ Returning to Spawn in " + secsLeft + "s — stand still!")
                                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                            SoundHelper.play(player, SoundEvents.NOTE_BLOCK_HAT.value(), 0.45f,
                                    1.0f + (10 - secsLeft) * 0.05f);
                        }
                    }
                }

                if (ap.slowFallingDrop) {
                    player.fallDistance = 0.0;
                    if (player.onGround() || py <= oy + 2.5) {
                        ap.slowFallingDrop = false;
                        ap.landingGraceTicks = 25;
                        player.removeEffect(MobEffects.SLOW_FALLING);
                        SoundHelper.sendActionBar(player,
                                Component.literal("⚔ Landed in the Sandy Pit — FIGHT! ⚔")
                                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                } else if (ap.landingGraceTicks > 0) {
                    ap.landingGraceTicks--;
                    player.fallDistance = 0.0;
                }

                // Gladiator Perk: Resistance I while fighting in the Pit with nearby fighters
                if (perkPulse && hasActivePerk(uuid, PitPerk.GLADIATOR)) {
                    int nearby = 0;
                    for (UUID otherId : participants) {
                        if (otherId.equals(uuid)) continue;
                        ActivePitPlayer oap = activePlayers.get(otherId);
                        if (oap != null && !oap.inSkyDome) {
                            ServerPlayer other = server.getPlayerList().getPlayer(otherId);
                            if (other != null && other.distanceToSqr(player) <= 18.0 * 18.0) {
                                nearby++;
                            }
                        }
                    }
                    if (nearby >= 1) {
                        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 35, 0, true, false, true));
                    }
                }

                // Keep players inside Colosseum outer wall or rescue if somehow over void
                if (py < oy - 16 || dist > PitArenaBuilder.OUTER_RADIUS + 4) {
                    handlePitDeath(player, ap, server, level);
                }
            }
        }
    }

    private void handlePitDeath(ServerPlayer victim, ActivePitPlayer vState, MinecraftServer server, ServerLevel level) {
        PitProfile vProfile = getOrCreateProfile(victim.getUUID());
        int claimedBounty = vProfile.bounty;
        vProfile.deaths++;
        vProfile.currentStreak = 0;
        vProfile.bounty = 0;

        // Allow other players' First Strike perk to trigger again on the respawned player
        for (ActivePitPlayer other : activePlayers.values()) {
            other.firstStrikeVictims.remove(victim.getUUID());
        }

        ServerPlayer killer = null;
        if (vState.lastAttacker != null && (tickCount - vState.lastAttackedTick) <= COMBAT_CREDIT_WINDOW_TICKS) {
            killer = server.getPlayerList().getPlayer(vState.lastAttacker);
        }

        if (killer != null && !killer.getUUID().equals(victim.getUUID())) {
            applyKillRewards(killer, victim.getName().getString(), claimedBounty, server);
        } else {
            broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.RED)
                    .append(Component.literal(victim.getName().getString()).withStyle(ChatFormatting.RED))
                    .append(Component.literal(" fell in Gladiator Ring!").withStyle(ChatFormatting.GRAY)));
        }

        SoundHelper.sendTitle(
                victim,
                Component.literal("DEFEATED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Respawned in Sky-Dome — jump right back in!").withStyle(ChatFormatting.YELLOW),
                5, 30, 8
        );
        respawnInSkyDome(victim, level, vState);
        updateBossBar();
    }

    private void applyKillRewards(ServerPlayer killer, String victimName, int claimedBounty, MinecraftServer server) {
        PitProfile kProfile = getOrCreateProfile(killer.getUUID());
        int prevLevel = kProfile.getLevel();
        int bonusGold = kProfile.activePerks.contains(PitPerk.BOUNTY_HUNTER)
                ? BOUNTY_HUNTER_BONUS_GOLD + (claimedBounty / 4)
                : 0;
        int totalGold = KILL_GOLD_REWARD + claimedBounty + bonusGold;
        int totalXp = KILL_XP_REWARD + (kProfile.activePerks.contains(PitPerk.TRICKLE_DOWN) ? TRICKLE_DOWN_BONUS_XP : 0);

        kProfile.kills++;
        kProfile.currentStreak++;
        kProfile.bestStreak = Math.max(kProfile.bestStreak, kProfile.currentStreak);
        kProfile.gold += totalGold;
        kProfile.xp += totalXp;

        int newBounty = bountyForStreak(kProfile.currentStreak);
        boolean bountyRaised = newBounty > kProfile.bounty;
        if (bountyRaised) {
            kProfile.bounty = newBounty;
        }

        // Perk rewards on kill!
        if (kProfile.activePerks.contains(PitPerk.GOLDEN_HEADS)) {
            popGoldenHead(killer);
        }
        if (kProfile.activePerks.contains(PitPerk.SPEEDSTER)) {
            killer.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, false, true, true));
        }
        if (kProfile.activePerks.contains(PitPerk.STRENGTH_CHAINING)) {
            killer.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0, false, true, true));
        }
        if (kProfile.activePerks.contains(PitPerk.VAMPIRE)) {
            killer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, true, true));
        }
        if (kProfile.activePerks.contains(PitPerk.DIRTY)) {
            killer.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 1, false, true, true));
        }

        SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.35f);
        killer.sendSystemMessage(Component.literal("⚔ KILL! ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal("+" + totalGold + "g").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" • +" + totalXp + " XP").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" (Streak: " + kProfile.currentStreak + ")").withStyle(ChatFormatting.YELLOW)));

        if (kProfile.getLevel() > prevLevel) {
            SoundHelper.play(killer, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.15f);
            killer.sendSystemMessage(Component.literal("★ LEVEL UP! You reached Pit Level [" + kProfile.getLevel() + "]!")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }

        if (server != null) {
            if (claimedBounty > 0) {
                broadcast(server, Component.literal("✦ BOUNTY CLAIMED! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                        .append(Component.literal(" claimed " + claimedBounty + "g from " + victimName + "!").withStyle(ChatFormatting.YELLOW)));
            }
            if (bountyRaised) {
                broadcast(server, Component.literal("★ BOUNTY! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                        .append(Component.literal(" is on a " + kProfile.currentStreak + "-kill streak (" + kProfile.bounty + "g bounty)!")
                                .withStyle(ChatFormatting.YELLOW)));
            }
        }
    }

    // --- Event Hooks ---

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        ActivePitPlayer st = activePlayers.get(victim.getUUID());
        if (st == null) return true;

        // 100% PvP-safe & invincible inside the Floating Sky-Dome Sanctuary!
        if (st.inSkyDome) {
            return false;
        }
        // Zero fall damage while Slow-Falling or landing
        if ((st.slowFallingDrop || st.landingGraceTicks > 0) && source.is(DamageTypes.FALL)) {
            return false;
        }
        if (source.getEntity() instanceof ServerPlayer attacker) {
            ActivePitPlayer aState = activePlayers.get(attacker.getUUID());
            if (aState != null && aState.inSkyDome) {
                return false;
            }
            st.lastAttacker = attacker.getUUID();
            st.lastAttackedTick = tickCount;
            st.lastCombatTick = tickCount;
            if (aState != null) {
                aState.lastCombatTick = tickCount;
            }
            // Vampire perk heals attacker on melee hit!
            if (source.getDirectEntity() == attacker && hasActivePerk(attacker.getUUID(), PitPerk.VAMPIRE)) {
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + 1.5f));
            }
            // Endless Quiver perk replenishes arrows on bow hits!
            if (source.getDirectEntity() instanceof AbstractArrow && hasActivePerk(attacker.getUUID(), PitPerk.ENDLESS_QUIVER)) {
                int currentArrows = 0;
                for (int i = 0; i < attacker.getInventory().getContainerSize(); i++) {
                    ItemStack invStack = attacker.getInventory().getItem(i);
                    if (invStack.is(Items.ARROW)) currentArrows += invStack.getCount();
                }
                int addCount = Math.min(3, Math.max(0, 64 - currentArrows));
                if (addCount > 0) {
                    attacker.getInventory().add(new ItemStack(Items.ARROW, addCount));
                    attacker.containerMenu.sendAllDataToRemote();
                }
            }
            // First Strike perk: opening blow on a fresh target hits harder + grants Speed I!
            if (aState != null && !attacker.getUUID().equals(victim.getUUID())
                    && hasActivePerk(attacker.getUUID(), PitPerk.FIRST_STRIKE)
                    && aState.firstStrikeVictims.add(victim.getUUID())) {
                attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0, false, true, true));
                if (victim.getHealth() > 2.5f) {
                    victim.setHealth(Math.max(1.0f, victim.getHealth() - 2.0f));
                }
            }
        }
        // Any allowed damage while channeling /pit spawn cancels the warp immediately!
        if (amount > 0.0f && st.spawnChannelTicks > 0) {
            cancelSpawnChannel(victim, st, "You were hit!");
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        ActivePitPlayer st = activePlayers.get(victim.getUUID());
        if (st == null) return true;
        ServerLevel level = resolveLevel(victim.level().getServer());
        if (level == null) return true;
        if (st.inSkyDome) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        handlePitDeath(victim, st, victim.level().getServer(), level);
        return false;
    }

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        if (!participants.contains(player.getUUID())) return InteractionResult.PASS;
        if (target.entityTags().contains(PitArenaBuilder.NPC_SHOP_TAG)) {
            openShop(player);
            return InteractionResult.SUCCESS;
        }
        if (target.entityTags().contains(PitArenaBuilder.NPC_PERKS_TAG)) {
            openPerks(player);
            return InteractionResult.SUCCESS;
        }
        if (target.entityTags().contains(PitArenaBuilder.NPC_MENU_TAG)) {
            GameSelectorMenu.open(player, FinlandiaMod.getArcadeManager());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (target.entityTags().contains(PitArenaBuilder.PIT_ENTITY_TAG)) {
            return InteractionResult.FAIL;
        }
        ActivePitPlayer st = activePlayers.get(player.getUUID());
        if (st != null && st.inSkyDome) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private InteractionResult launchPitFireball(ServerPlayer player, ItemStack stack) {
        ServerLevel level = resolveLevel(player.level().getServer());
        if (level == null) return InteractionResult.FAIL;
        if (!player.isCreative()) {
            stack.shrink(1);
            player.containerMenu.sendAllDataToRemote();
        }
        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.5));
        LargeFireball fireball = new LargeFireball(level, player, look.scale(1.25), 0) {
            @Override
            public void tick() {
                super.tick();
                if (!this.level().isClientSide() && this.tickCount > 160) {
                    this.discard();
                }
            }

            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == player && this.tickCount <= 3) return false;
                if (target.entityTags().contains(PitArenaBuilder.PIT_ENTITY_TAG)) return false;
                if (target instanceof ServerPlayer sp && isInSkyDome(sp.getUUID())) return false;
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled exclusively by onHit() below
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    if (hitResult instanceof EntityHitResult ehr && ehr.getEntity() == player && this.tickCount <= 3) {
                        return;
                    }
                    detonatePitFireball((ServerLevel) this.level(), this.position(), player);
                    this.discard();
                }
            }
        };
        fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        fireball.setDeltaMovement(look.scale(1.25));
        level.addFreshEntity(fireball);
        SoundHelper.play(player, SoundEvents.GHAST_SHOOT, 0.85f, 1.05f);
        return InteractionResult.SUCCESS;
    }

    private void detonatePitFireball(ServerLevel level, Vec3 impact, ServerPlayer shooter) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 18, 0.8, 0.8, 0.8, 0.12);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.1f, 1.0f);

        // Break only player-placed temporary Obsidian within 2.5 blocks (never grief the Colosseum!)
        Iterator<BlockPos> it = tempObsidianExpiry.keySet().iterator();
        while (it.hasNext()) {
            BlockPos bp = it.next();
            if (Vec3.atCenterOf(bp).distanceToSqr(impact) <= 2.5 * 2.5) {
                if (level.getBlockState(bp).is(Blocks.OBSIDIAN)) {
                    level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                it.remove();
            }
        }

        // Knockback + controlled blast damage to Pit fighters outside the Sky-Dome
        double radius = 3.5;
        AABB box = new AABB(impact.x - radius, impact.y - radius, impact.z - radius,
                impact.x + radius, impact.y + radius, impact.z + radius);
        for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (target.isSpectator()) continue;
            ActivePitPlayer tState = activePlayers.get(target.getUUID());
            if (tState == null || tState.inSkyDome) continue;
            double dist = target.position().distanceTo(impact);
            if (dist > radius) continue;
            float dmg = target.getUUID().equals(shooter.getUUID()) ? 2.5f : (float) (6.0 * (1.0 - (dist / (radius + 1.0))));
            target.hurtServer(level, level.damageSources().explosion(shooter, shooter), Math.max(1.5f, dmg));
            if (!tState.inSkyDome) {
                FireballRules.applyFireballKnockback(target, impact, radius, 1.35, 0.90);
            }
        }
    }

    private void popGoldenHead(ServerPlayer player) {
        int absAmp = hasActivePerk(player.getUUID(), PitPerk.OVERHEAL) ? 2 : 1;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, absAmp, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0, false, true, true));
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    player.getX(), player.getY() + 1.1, player.getZ(),
                    10, 0.45, 0.45, 0.45, 0.05);
        }
        SoundHelper.play(player, SoundEvents.PLAYER_BURP, 0.9f, 1.25f);
        SoundHelper.sendTitle(
                player,
                Component.literal("GOLDEN HEAD").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Restored your strength!").withStyle(ChatFormatting.YELLOW),
                2, 18, 6
        );
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ActivePitPlayer st = activePlayers.get(player.getUUID());
        if (st == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (isGoldenHead(held)) {
            held.shrink(1);
            popGoldenHead(player);
            player.containerMenu.sendAllDataToRemote();
            return InteractionResult.SUCCESS;
        }
        if (st.inSkyDome && (held.is(Items.BOW) || held.is(Items.CROSSBOW) || held.is(Items.WIND_CHARGE)
                || held.is(Items.FISHING_ROD) || held.is(Items.ENDER_PEARL)
                || held.is(Items.FIRE_CHARGE) || held.is(Items.SPLASH_POTION))) {
            return InteractionResult.FAIL;
        }
        if (!st.inSkyDome && held.is(Items.FIRE_CHARGE)) {
            return launchPitFireball(player, held);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        ActivePitPlayer st = activePlayers.get(player.getUUID());
        if (st == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (isGoldenHead(held)) {
            return onUseItem(player, hand);
        }
        // Only allow Sky-Dome stations when inside the Sanctuary!
        if (st.inSkyDome) {
            BlockPos clicked = hit.getBlockPos();
            Block clickedBlock = player.level().getBlockState(clicked).getBlock();
            if (clickedBlock == Blocks.ENCHANTING_TABLE || clickedBlock == Blocks.ANVIL || clickedBlock == Blocks.ENDER_CHEST) {
                return InteractionResult.PASS;
            }
            if (held.is(Items.GOLDEN_APPLE) || held.is(Items.POTION)) {
                return InteractionResult.PASS;
            }
            return InteractionResult.FAIL;
        }
        if (held.is(Items.FIRE_CHARGE)) {
            return launchPitFireball(player, held);
        }
        if (held.is(Items.OBSIDIAN)) {
            ServerLevel level = resolveLevel(player.level().getServer());
            BlockPos center = resolveCenter(level);
            BlockPos placed = hit.getBlockPos().relative(hit.getDirection());
            double d = Math.hypot(placed.getX() - center.getX(), placed.getZ() - center.getZ());
            if (d <= PitArenaBuilder.PIT_RADIUS - 0.5 && placed.getY() >= center.getY() + 1 && placed.getY() <= center.getY() + 16) {
                tempObsidianExpiry.put(placed.immutable(), tickCount + OBSIDIAN_LIFETIME_TICKS);
                return InteractionResult.PASS;
            }
            return InteractionResult.FAIL;
        }
        // Allow Pit consumables, potions, throwables & weapons to activate even when clicking on a block!
        if (held.is(Items.GOLDEN_APPLE) || held.is(Items.POTION) || held.is(Items.SPLASH_POTION)
                || held.is(Items.ENDER_PEARL) || held.is(Items.WIND_CHARGE) || held.is(Items.BOW)
                || held.is(Items.CROSSBOW) || held.is(Items.SHIELD) || held.is(Items.FISHING_ROD)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.FAIL;
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (!participants.contains(player.getUUID())) return true;
        if (tempObsidianExpiry.remove(pos) != null) {
            return true;
        }
        return false; // Protect the Gladiator Ring Colosseum & Sky-Dome!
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
        activePlayers.remove(player.getUUID());
        bossBar.removePlayer(player);
        player.removeAllEffects();
        player.clearFire();
        PlayerStateStore.resetPlayerAttributes(player);
        if (restorePosition) {
            sharedStates.restore(player, server);
        } else {
            sharedStates.restoreWithoutTeleport(player);
        }
        updateBossBar();
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left The Pit.").withStyle(ChatFormatting.YELLOW));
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
        ServerLevel level = resolveLevel(server);
        if (level != null) {
            for (BlockPos bp : tempObsidianExpiry.keySet()) {
                if (level.getBlockState(bp).is(Blocks.OBSIDIAN)) {
                    level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        tempObsidianExpiry.clear();
        participants.clear();
        activePlayers.clear();
        bossBar.removeAllPlayers();
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        openShop(starter);
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        openPerks(player);
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer player, int totalOnline) {
        PitProfile p = getOrCreateProfile(player.getUUID());
        ActivePitPlayer ap = activePlayers.get(player.getUUID());
        String zone;
        if (ap == null || ap.inSkyDome) {
            zone = "Sky-Dome (Safe)";
        } else if (ap.spawnChannelTicks > 0) {
            int rem = Math.max(1, (int) Math.ceil(ap.spawnChannelTicks / 20.0));
            zone = "✦ Warping to Spawn (" + rem + "s)";
        } else if (ap.slowFallingDrop) {
            zone = "✈ Slow-Falling Drop!";
        } else {
            zone = "⚔ Gladiator Pit";
        }
        String bountyLine = p.bounty > 0 ? "§6Bounty: §e" + p.bounty + "g §7| §aStreak: §f" + p.currentStreak
                : "§aStreak: §f" + p.currentStreak + " §7(Best: " + p.bestStreak + ")";
        return new ServerHudSyncPayload(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "THE PIT",
                zone,
                "Level [" + p.getLevel() + "] • " + p.gold + "g",
                p.gold,
                p.kills,
                p.deaths,
                p.currentStreak,
                List.of(),
                List.of(
                        "§7Level: §b[" + p.getLevel() + "] §7• Gold: §6" + p.gold + "g",
                        bountyLine,
                        "§6/pit shop §7• §d/pit upgrades §7• §b/pit perks §7• §e/pit spawn"
                )
        );
    }

    private void updateBossBar() {
        int fighting = 0;
        for (ActivePitPlayer ap : activePlayers.values()) {
            if (!ap.inSkyDome) fighting++;
        }
        bossBar.setName(Component.literal("⚔ THE PIT • Gladiator Ring • " + fighting + " Fighting • " + participants.size() + " Online ⚔")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        bossBar.setProgress(1.0f);
    }

    private void broadcast(MinecraftServer server, Component msg) {
        if (server == null) return;
        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                sp.sendSystemMessage(msg);
            }
        }
    }
}
