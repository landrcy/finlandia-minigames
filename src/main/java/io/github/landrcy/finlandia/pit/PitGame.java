package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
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
    public static final String GOLDEN_HEAD_TAG = "finlandia_pit_ghead";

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
                Component.literal("Right-click for instant Regen II (5s),").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal("Absorption II (4 hearts) & Speed I (8s)!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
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
                "Upgrade Diamond Gear (/pit shop) & unlock 6 Combat Perks (/pit perks)!"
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

        sharedStates.prepareClean(player, GameType.SURVIVAL);
        PlayerStateStore.resetPlayerAttributes(player);
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.fallDistance = 0.0;
        player.clearFire();

        equipStarterPitGear(player);

        Vec3 spawn = PitArenaBuilder.getSkyDomeSpawn(resolveCenter(level));
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 12.0f, true);
        SoundHelper.sendActionBar(player,
                Component.literal("✦ Sky-Dome Safe Zone • Jump down the Drop Oculus to enter Gladiator Ring!")
                        .withStyle(ChatFormatting.GOLD));
    }

    public void equipStarterPitGear(ServerPlayer player) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        player.getInventory().clearContent();
        player.getInventory().setItem(0, PitShopMenu.makeUnbreakable(Items.IRON_SWORD, 1));
        player.getInventory().setItem(1, PitShopMenu.makeUnbreakable(Items.BOW, 1));
        player.getInventory().setItem(8, new ItemStack(Items.ARROW, 16));

        player.setItemSlot(EquipmentSlot.HEAD,
                profile.activePerks.contains(PitPerk.SAFETY_FIRST)
                        ? PitShopMenu.makeUnbreakable(Items.CHAINMAIL_HELMET, 1)
                        : ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, PitShopMenu.makeUnbreakable(Items.CHAINMAIL_CHESTPLATE, 1));
        player.setItemSlot(EquipmentSlot.LEGS, PitShopMenu.makeUnbreakable(Items.CHAINMAIL_LEGGINGS, 1));
        player.setItemSlot(EquipmentSlot.FEET, PitShopMenu.makeUnbreakable(Items.IRON_BOOTS, 1));
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.getInventory().setSelectedSlot(0);
        player.containerMenu.sendAllDataToRemote();
    }

    // --- Shop & Perks API ---

    public boolean purchaseShopOffer(ServerPlayer player, PitShopMenu.ShopOffer offer) {
        PitProfile profile = getOrCreateProfile(player.getUUID());
        if (profile.gold < offer.goldCost()) {
            player.sendSystemMessage(Component.literal("✖ Need " + offer.goldCost() + "g (you have " + profile.gold + "g)!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        profile.gold -= offer.goldCost();
        if ("iron_set".equals(offer.id())) {
            player.setItemSlot(EquipmentSlot.HEAD, PitShopMenu.makeUnbreakable(Items.IRON_HELMET, 1));
            player.setItemSlot(EquipmentSlot.CHEST, PitShopMenu.makeUnbreakable(Items.IRON_CHESTPLATE, 1));
            player.setItemSlot(EquipmentSlot.LEGS, PitShopMenu.makeUnbreakable(Items.IRON_LEGGINGS, 1));
            player.setItemSlot(EquipmentSlot.FEET, PitShopMenu.makeUnbreakable(Items.IRON_BOOTS, 1));
        } else if ("golden_head".equals(offer.id())) {
            player.getInventory().add(createGoldenHead());
        } else if (offer.autoEquipSlot() != null) {
            player.setItemSlot(offer.autoEquipSlot(), PitShopMenu.makeUnbreakable(offer.icon(), 1));
        } else if ("diamond_sword".equals(offer.id())) {
            ItemStack sword = PitShopMenu.makeUnbreakable(Items.DIAMOND_SWORD, 1);
            if (player.getInventory().getItem(0).is(Items.IRON_SWORD)) {
                player.getInventory().setItem(0, sword);
            } else {
                player.getInventory().add(sword);
            }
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
            if (perk == PitPerk.SAFETY_FIRST && isInSkyDome(player.getUUID())) {
                equipStarterPitGear(player);
            }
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
            if (perk == PitPerk.SAFETY_FIRST && isInSkyDome(player.getUUID())) {
                equipStarterPitGear(player);
            }
        }
        return true;
    }

    public void openShop(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join The Pit first (/pit) to open the Shop!").withStyle(ChatFormatting.RED));
            return;
        }
        PitShopMenu.open(player, this);
    }

    public void openPerks(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join The Pit first (/pit) to manage Perks!").withStyle(ChatFormatting.RED));
            return;
        }
        PitPerksMenu.open(player, this);
    }

    public boolean respawnCommand(ServerPlayer player, MinecraftServer server) {
        ActivePitPlayer ap = activePlayers.get(player.getUUID());
        ServerLevel level = resolveLevel(server);
        if (ap == null || level == null) {
            return false;
        }
        if (!ap.inSkyDome && (tickCount - ap.lastCombatTick) < 100L) {
            int rem = (int) Math.ceil((100L - (tickCount - ap.lastCombatTick)) / 20.0);
            player.sendSystemMessage(Component.literal("✖ In combat! Wait " + rem + "s before returning to Sky-Dome!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        respawnInSkyDome(player, level, ap);
        return true;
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
        respawnInSkyDome(player, level, ap);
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

            double dist = Math.hypot(player.getX() - (ox + 0.5), player.getZ() - (oz + 0.5));
            double py = player.getY();

            if (ap.inSkyDome) {
                player.fallDistance = 0.0;
                player.clearFire();
                // Player stepped off / jumped into the Central Drop Oculus (or out a Sky-Dome arch) -> Slow Falling drop!
                if (py < domeY - 0.6) {
                    ap.inSkyDome = false;
                    ap.slowFallingDrop = true;
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 180, 0, false, true, true));
                    SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 1.3f);
                    SoundHelper.sendActionBar(player,
                            Component.literal("✈ Dropping into Gladiator Ring — Slow Falling Active!")
                                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    updateBossBar();
                }
            } else {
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
        int totalGold = KILL_GOLD_REWARD + claimedBounty;
        kProfile.kills++;
        kProfile.currentStreak++;
        kProfile.bestStreak = Math.max(kProfile.bestStreak, kProfile.currentStreak);
        kProfile.gold += totalGold;
        kProfile.xp += KILL_XP_REWARD;

        int newBounty = bountyForStreak(kProfile.currentStreak);
        boolean bountyRaised = newBounty > kProfile.bounty;
        if (bountyRaised) {
            kProfile.bounty = newBounty;
        }

        // Perk rewards on kill!
        if (kProfile.activePerks.contains(PitPerk.GOLDEN_HEADS)) {
            killer.getInventory().add(createGoldenHead());
            killer.containerMenu.sendAllDataToRemote();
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

        SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.35f);
        killer.sendSystemMessage(Component.literal("⚔ KILL! ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal("+" + totalGold + "g").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" • +" + KILL_XP_REWARD + " XP").withStyle(ChatFormatting.AQUA))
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
            if (hasActivePerk(attacker.getUUID(), PitPerk.VAMPIRE)) {
                attacker.setHealth(Math.min(attacker.getMaxHealth(), attacker.getHealth() + 1.5f));
            }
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

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ActivePitPlayer st = activePlayers.get(player.getUUID());
        if (st == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (isGoldenHead(held)) {
            held.shrink(1);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0, false, true, true));
            SoundHelper.play(player, SoundEvents.PLAYER_BURP, 0.9f, 1.25f);
            SoundHelper.sendActionBar(player,
                    Component.literal("✦ Ate Golden Head! Regen II + Absorption II + Speed I!")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.containerMenu.sendAllDataToRemote();
            return InteractionResult.SUCCESS;
        }
        if (st.inSkyDome && (held.is(Items.BOW) || held.is(Items.WIND_CHARGE) || held.is(Items.FISHING_ROD))) {
            return InteractionResult.FAIL;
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
        // Only allow placing temporary Pit Shop Obsidian inside the Sandy Pit!
        if (st.inSkyDome) {
            BlockPos clicked = hit.getBlockPos();
            Block clickedBlock = player.level().getBlockState(clicked).getBlock();
            if (clickedBlock == Blocks.ENCHANTING_TABLE || clickedBlock == Blocks.ANVIL || clickedBlock == Blocks.ENDER_CHEST) {
                return InteractionResult.PASS;
            }
            return InteractionResult.FAIL;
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
        String zone = (ap == null || ap.inSkyDome) ? "Sky-Dome (Safe)" : (ap.slowFallingDrop ? "✈ Slow-Falling Drop!" : "⚔ Gladiator Pit");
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
                        "§6/pit shop §7• §b/pit perks §7• §e/pit spawn"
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
