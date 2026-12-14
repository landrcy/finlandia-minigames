package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.ArenaLaunchController;
import io.github.landrcy.finlandia.core.BouncyBallHelper;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.FireballRules;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.mixin.AbstractArrowAccessor;
import io.github.landrcy.finlandia.mixin.MannequinAccessor;
import io.github.landrcy.finlandia.network.RoundsCardOfferPayload;
import io.github.landrcy.finlandia.network.RoundsCardPickPayload;
import io.github.landrcy.finlandia.network.RoundsScoreHudPayload;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * <b>ROUNDS</b> — Roguelike 1v1 Duel Minigame in {@code finlandia:rounds}.
 * <ul>
 *   <li>Default First to <b>5 Rounds</b>, each round requiring <b>2 Points</b> to win</li>
 *   <li><b>24 Custom Arenas</b> (18 1v1 Duel + 6 Larger FFA) — selects a <b>random map every round</b> (zero back-to-back repeats!)</li>
 *   <li>Opening Upgrade Card draft before Round 1 + <b>Round Loser Only</b> Upgrade Card draft after every round</li>
 *   <li>Mouse-unlocked custom client-side <b>Card Picker Screen</b> ({@link RoundsCardOfferPayload})
 *       with equal-odds upgrades + rare animated SUPER RARE cursed cards</li>
 *   <li>Left-side <b>ROUNDS Circle Scoreboard HUD</b> ({@link RoundsScoreHudPayload}) + Public Upgrade Visibility</li>
 * </ul>
 */
public final class RoundsGame implements FinlandiaGame {

    public static final String ITEM_OPEN_CARDS = "rounds_open_cards";
    public static final String ITEM_GHOST_VEIL = "rounds_ghost_veil";
    public static final String ITEM_SWAPPER_ORB = "rounds_swapper_orb";
    public static final String ITEM_INSTANT_TNT = "rounds_instant_tnt";
    public static final String ITEM_GUST_KNOCKER = "rounds_gust_knocker";
    public static final String ITEM_DECOY_ORB = "rounds_decoy_orb";
    public static final String ITEM_GRAVITY_WELL = "rounds_gravity_well";
    public static final String ITEM_PORTAL_GUN = "rounds_portal_gun";
    public static final String ITEM_MAGNETIZER = "rounds_magnetizer";
    public static final String ITEM_GRAPPLE_HOOK = "rounds_grapple_hook";
    public static final String ITEM_KAIOKEN = "rounds_kaioken";
    public static final String ITEM_WEB_SHOOTER = "rounds_web_shooter";
    public static final String ITEM_FORCE_FOCUS = "rounds_force_focus";
    public static final String ITEM_TIME_STOP = "rounds_time_stop";
    public static final String ITEM_BLUE_SHELL = "rounds_blue_shell";
    public static final String ITEM_DOMAIN_SEAL = "rounds_domain_seal";
    public static final String ITEM_SMOKE_BOMB = "rounds_smoke_bomb";
    public static final String ITEM_SPRING_CHARM = "rounds_spring_charm";
    public static final String ITEM_FIRECRACKER_BOW = "rounds_firecracker_bow";
    public static final String ITEM_FLASHBANG = "rounds_flashbang";
    public static final String ITEM_HOT_POTATO = "rounds_hot_potato";
    public static final String ITEM_BEEHIVE_BOMB = "rounds_beehive_bomb";
    public static final String ITEM_LANDMINE = "rounds_landmine";
    public static final String ITEM_FORTRESS_WALL = "rounds_fortress_wall";
    public static final int ARROW_REGEN_INTERVAL_TICKS = 10 * 20; // +2 arrows every 10s (when holding a Bow)
    public static final int ARROW_REGEN_AMOUNT = 2;
    public static final int RANDOMIZER_INTERVAL_TICKS = 5 * 20; // Rotate good + bad effect every 5s
    public static final int PHOENIX_REBIRTH_TICKS = 30; // 1.5s outward-burst -> particle convergence -> rebirth explosion!
    public static final int DOUBLE_JUMP_COOLDOWN_TICKS = 5 * 20; // 5s cooldown
    public static final int GHOST_DURATION_TICKS = 4 * 20; // 4s invisibility + Speed II
    public static final int DECOY_DURATION_TICKS = 4 * 20; // 4s sprinting decoy clone
    public static final int DECOY_INVIS_TICKS = 30; // 1.5s caster invisibility on decoy spawn
    public static final int GRAVITY_WELL_DURATION_TICKS = 3 * 20; // 3s black hole vortex
    public static final double GRAVITY_WELL_RADIUS = 7.5;
    public static final int DEMO_TNT_FUSE_TICKS = 40; // 2.0s snappy Demolitionist fuse

    private static final List<Holder<MobEffect>> RANDOMIZER_GOOD_EFFECTS = List.of(
            MobEffects.SPEED,
            MobEffects.STRENGTH,
            MobEffects.JUMP_BOOST,
            MobEffects.REGENERATION,
            MobEffects.RESISTANCE,
            MobEffects.HASTE,
            MobEffects.ABSORPTION,
            MobEffects.FIRE_RESISTANCE,
            MobEffects.SLOW_FALLING
    );

    private static final List<Holder<MobEffect>> RANDOMIZER_BAD_EFFECTS = List.of(
            MobEffects.SLOWNESS,
            MobEffects.WEAKNESS,
            MobEffects.MINING_FATIGUE,
            MobEffects.POISON,
            MobEffects.DARKNESS,
            MobEffects.BLINDNESS,
            MobEffects.LEVITATION
    );

    public enum State {
        LOBBY,
        DRAFTING,
        POINT_COUNTDOWN,
        FIGHTING,
        POINT_PAUSE,
        ROUND_PAUSE,
        MATCH_END
    }

    private static final class VfxShard {
        Vec3 pos;
        Vec3 vel;
        final BlockState block;
        final int colorRgb;
        int lifeTicks;

        VfxShard(Vec3 pos, Vec3 vel, BlockState block, int colorRgb, int lifeTicks) {
            this.pos = pos;
            this.vel = vel;
            this.block = block;
            this.colorRgb = colorRgb;
            this.lifeTicks = lifeTicks;
        }
    }

    private static final class TrackedDemoTnt {
        final PrimedTnt entity;
        final UUID ownerId;
        int fuseTicks;

        TrackedDemoTnt(PrimedTnt entity, UUID ownerId, int fuseTicks) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.fuseTicks = fuseTicks;
        }
    }

    private record CardGrant(RoundsPerk perk, String via) {}

    private record PendingThor(UUID attacker, UUID victim, float amount) {}

    public static final class DuelistState {
        public final UUID uuid;
        public String name;
        public final int side; // 0=Cyan, 1=Rose, 2=Emerald, 3=Gold, 4+=cycle
        public int roundWins = 0;
        public int pointWins = 0;
        public boolean eliminatedThisPoint = false;
        public final Map<RoundsPerk, Integer> pickedPerks = new LinkedHashMap<>();
        /** Per-slot Armor Forge upgrade level: [0]=Helmet, [1]=Chestplate, [2]=Leggings, [3]=Boots. */
        public final int[] armorTiers = new int[4];
        public List<RoundsPerk> currentOffer = List.of();
        public int picksRemaining = 0;
        public boolean removingUpgradeMode = false;
        public List<RoundsPerk> removalOptions = List.of();

        // Per-point runtime state for Phoenix, Randomizer, Birdy, Double Jump, Ghost, Thor's Hammer, Bouncy & Pack 2 perks
        public int phoenixRevivesRemaining = 0;
        public int phoenixRevivesUsed = 0;
        public boolean phoenixRebirthing = false;
        public int phoenixRebirthTicks = 0;
        public Vec3 phoenixAnchor = Vec3.ZERO;
        public final List<Holder<MobEffect>> activeRandomizerEffects = new ArrayList<>();
        public boolean birdyGroundPoisonActive = false;
        public int doubleJumpCooldownTicks = 0;
        public int ghostTicksRemaining = 0;
        public int thorHitCounter = 0;
        public boolean wasAirborne = false;
        public double lastTrackedVy = 0.0;
        public double lastTrackedY = 0.0;
        public int lastBreathCooldownTicks = 0;
        public AbstractArrow sniperArrow = null;
        public long sniperArrowTick = 0L;
        public String lastGrantNotice = null;
        public final Map<UUID, Long> biteLastTick = new HashMap<>();

        // Super Rare per-point runtime state
        public long lastPearlboundTick = -100L;
        public long pearlboundBuffUntilTick = -1L;
        public Vec3 lastTrackedPos = Vec3.ZERO;
        public boolean weepingFrozen = false;
        public int timeBombTicks = 0;
        public int skyboundGroundTicks = 0;
        public long lastBerserkerSwingTick = -100L;
        public long lastMachineShotTick = -100L;
        public boolean onePunchUsed = false;
        public int onePunchesUsed = 0;
        public long onePunchHitTick = -100L;
        public double bonusGrowScale = 0.0;
        public boolean midairBonusActive = false;
        public int juggernautSprintTicks = 0;
        public float juggernautLastYaw = 0.0f;
        public boolean juggernautReady = false;
        public boolean nextPortalOrange = false;
        public long magnetizerCooldownUntilTick = 0L;
        public long grappleCooldownUntilTick = 0L;
        public long grappleFallImmunityUntilTick = 0L;
        public long parryActiveUntilTick = -1L;
        public long parryCooldownUntilTick = -1L;
        public boolean kaiokenActive = false;
        public int domainBurnoutTicks = 0;
        public long forceCooldownUntilTick = 0L;
        public long timeStopCooldownUntilTick = 0L;
        public long webCooldownUntilTick = 0L;
        public long webFallImmunityUntilTick = 0L;
        public double titanPeakFallDistance = 0.0;
        public int bloodlustHitCounter = 0;
        public int disarmHitCounter = 0;
        public int secondWindCharges = 0;
        public int leadBootsTicks = 0;
        public int leadBootsStacks = 0;
        public long springLeapCooldownUntilTick = 0L;
        public long springFallImmunityUntilTick = 0L;
        public int hotPotatoTicks = 0;
        public UUID hotPotatoSourceId = null;
        /** Each player gets 1 free full-draft reroll per match. */
        public int rerollsRemaining = 1;
        public int comboChainHits = 0;
        public int venomAntiHealTicks = 0;
        public float lastTrackedHealth = 20.0f;
        public BlockPos lastCrumblePos = null;

        DuelistState(UUID uuid, String name, int side) {
            this.uuid = uuid;
            this.name = name;
            this.side = side;
        }

        public void resetPointRuntimeState(int initialPhoenixRevives) {
            this.eliminatedThisPoint = false;
            this.phoenixRevivesRemaining = Math.max(0, initialPhoenixRevives);
            this.phoenixRevivesUsed = 0;
            this.phoenixRebirthing = false;
            this.phoenixRebirthTicks = 0;
            this.phoenixAnchor = Vec3.ZERO;
            this.activeRandomizerEffects.clear();
            this.birdyGroundPoisonActive = false;
            this.doubleJumpCooldownTicks = 0;
            this.ghostTicksRemaining = 0;
            this.thorHitCounter = 0;
            this.wasAirborne = false;
            this.lastTrackedVy = 0.0;
            this.lastTrackedY = 0.0;
            this.lastBreathCooldownTicks = 0;
            this.sniperArrow = null;
            this.sniperArrowTick = 0L;
            this.biteLastTick.clear();
            this.lastPearlboundTick = -100L;
            this.pearlboundBuffUntilTick = -1L;
            this.lastTrackedPos = Vec3.ZERO;
            this.weepingFrozen = false;
            this.timeBombTicks = TIME_BOMB_INITIAL_TICKS;
            this.skyboundGroundTicks = 0;
            this.lastBerserkerSwingTick = -100L;
            this.lastMachineShotTick = -100L;
            this.onePunchUsed = false;
            this.onePunchesUsed = 0;
            this.onePunchHitTick = -100L;
            this.bonusGrowScale = 0.0;
            this.midairBonusActive = false;
            this.juggernautSprintTicks = 0;
            this.juggernautLastYaw = 0.0f;
            this.juggernautReady = false;
            this.nextPortalOrange = false;
            this.magnetizerCooldownUntilTick = 0L;
            this.grappleCooldownUntilTick = 0L;
            this.grappleFallImmunityUntilTick = 0L;
            this.parryActiveUntilTick = -1L;
            this.parryCooldownUntilTick = -1L;
            this.kaiokenActive = false;
            this.domainBurnoutTicks = 0;
            this.forceCooldownUntilTick = 0L;
            this.timeStopCooldownUntilTick = 0L;
            this.webCooldownUntilTick = 0L;
            this.webFallImmunityUntilTick = 0L;
            this.titanPeakFallDistance = 0.0;
            this.bloodlustHitCounter = 0;
            this.disarmHitCounter = 0;
            this.secondWindCharges = 0;
            this.leadBootsTicks = 0;
            this.leadBootsStacks = 0;
            this.springLeapCooldownUntilTick = 0L;
            this.springFallImmunityUntilTick = 0L;
            this.hotPotatoTicks = 0;
            this.hotPotatoSourceId = null;
            this.comboChainHits = 0;
            this.venomAntiHealTicks = 0;
            this.lastTrackedHealth = 20.0f;
            this.lastCrumblePos = null;
        }

        public int totalPerkCount() {
            int total = 0;
            for (int c : pickedPerks.values()) {
                total += c;
            }
            return total;
        }

        public void recordPerk(RoundsPerk perk) {
            pickedPerks.merge(perk, 1, Integer::sum);
            if (perk == RoundsPerk.ARMOR_FORGE) {
                for (int k = 0; k < 2; k++) {
                    int minIdx = 0;
                    for (int i = 1; i < 4; i++) {
                        if (armorTiers[i] < armorTiers[minIdx]) {
                            minIdx = i;
                        }
                    }
                    armorTiers[minIdx]++;
                }
            }
        }

        public boolean removePerk(RoundsPerk perk) {
            Integer count = pickedPerks.get(perk);
            if (count == null || count <= 0) {
                return false;
            }
            if (count <= 1) {
                pickedPerks.remove(perk);
            } else {
                pickedPerks.put(perk, count - 1);
            }
            if (perk == RoundsPerk.ARMOR_FORGE) {
                for (int k = 0; k < 2; k++) {
                    int maxIdx = 0;
                    for (int i = 1; i < 4; i++) {
                        if (armorTiers[i] > armorTiers[maxIdx]) {
                            maxIdx = i;
                        }
                    }
                    if (armorTiers[maxIdx] > 0) {
                        armorTiers[maxIdx]--;
                    }
                }
            }
            return true;
        }

        public List<String> formatPerkBadges() {
            List<String> out = new ArrayList<>();
            for (var e : pickedPerks.entrySet()) {
                if (e.getValue() <= 0) continue;
                String badge = e.getKey().getDisplayName();
                if (e.getValue() > 1) {
                    badge += " x" + e.getValue();
                }
                out.add(badge);
            }
            return out;
        }

        public String formatCompactSummary() {
            List<String> badges = formatPerkBadges();
            return badges.isEmpty() ? "None" : String.join(", ", badges);
        }
    }

    public static final String CARD_ID_REMOVE_UPGRADE = "__remove_upgrade__";
    public static final String CARD_ID_REMOVE_TARGET_PREFIX = "__remove_target__:";
    public static final String CARD_ID_BACK_TO_DRAFT = "__back_to_draft__";

    private static final int POINT_COUNTDOWN_TICKS = 3 * 20;
    private static final int POINT_PAUSE_TICKS = 50; // 2.5s
    public static final int ROUND_PAUSE_TICKS = 60; // 3.0s smooth celebration before Perk Draft!
    private static final int MATCH_END_TICKS = 6 * 20;
    private static final int LAST_BREATH_COOLDOWN_TICKS = 15 * 20;
    private static final int LAVA_FIRE_MAX = 48;
    private boolean stormDamageBypassingRevives = false;
    private static final String ITEM_SNIPER_BOW = "rounds_sniper_bow";
    private static final String ITEM_PEARLBOUND_PEARL = "rounds_pearlbound_pearl";
    private static final String ITEM_MACHINE_BOW = "rounds_machine_bow";
    private static final String ITEM_OLD_FAITHFUL_CROSSBOW = "rounds_old_faithful_crossbow";
    private static final String ITEM_OLD_FAITHFUL_AXE = "rounds_old_faithful_axe";
    private static final int TIME_BOMB_INITIAL_TICKS = 20 * 20;
    private static final int TIME_BOMB_KILL_RESET_TICKS = 15 * 20;
    private static final int PEARLBOUND_COOLDOWN_TICKS = 0;
    private static final int MACHINE_BOW_COOLDOWN_TICKS = 6;

    private static final ChatFormatting[] FIGHTER_CHAT_COLORS = {
            ChatFormatting.AQUA,
            ChatFormatting.RED,
            ChatFormatting.GREEN,
            ChatFormatting.GOLD,
            ChatFormatting.LIGHT_PURPLE,
            ChatFormatting.YELLOW
    };

    private final PlayerStateStore sharedStates;
    private final RoundsSettings settings = new RoundsSettings();
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Random rng = new Random();
    private final ArenaLaunchController launchController = new ArenaLaunchController();
    private final Map<RoundsMap, RoundsArenaBuilder.BuiltArena> builtArenas = new EnumMap<>(RoundsMap.class);
    private final Deque<RoundsMap> mapBag = new ArrayDeque<>();
    private final List<VfxShard> activeShards = new ArrayList<>();
    private final Set<BlockPos> placedRoundBlocks = new HashSet<>();
    private final Set<BlockPos> placedWaterSources = new HashSet<>();
    private final Map<BlockPos, BlockState> brokenArenaBlocks = new LinkedHashMap<>();
    private static final class TrackedDecoy {
        final Mannequin entity;
        final UUID ownerId;
        final String ownerName;
        final int ownerSide;
        final double dirX;
        final double dirZ;
        final float yaw;
        final int stacks;
        int ticksRemaining;
        int ageTicks;

        TrackedDecoy(Mannequin entity, UUID ownerId, String ownerName, int ownerSide, double dirX, double dirZ, float yaw, int ticksRemaining, int stacks) {
            this.entity = entity;
            this.ownerId = ownerId;
            this.ownerName = ownerName;
            this.ownerSide = ownerSide;
            this.dirX = dirX;
            this.dirZ = dirZ;
            this.yaw = yaw;
            this.ticksRemaining = ticksRemaining;
            this.stacks = Math.max(1, stacks);
        }
    }

    private static final class TrackedGravityWell {
        final Vec3 center;
        final UUID ownerId;
        final int stacks;
        int ticksRemaining;
        int ageTicks;

        TrackedGravityWell(Vec3 center, UUID ownerId, int ticksRemaining, int stacks) {
            this.center = center;
            this.ownerId = ownerId;
            this.ticksRemaining = ticksRemaining;
            this.stacks = Math.max(1, stacks);
        }
    }

    private record PortalNode(Vec3 center, Vec3 normal, BlockPos supportBlock, boolean isOrange) {}

    private static final class RicochetArrowState {
        final UUID ownerId;
        Vec3 lastVel;
        int bouncesDone;
        final int maxBounces;
        double baseDamage;

        RicochetArrowState(UUID ownerId, Vec3 lastVel, int bouncesDone, int maxBounces, double baseDamage) {
            this.ownerId = ownerId;
            this.lastVel = lastVel;
            this.bouncesDone = bouncesDone;
            this.maxBounces = maxBounces;
            this.baseDamage = baseDamage;
        }
    }

    private static final class TrackedDomain {
        final UUID ownerId;
        final Vec3 center;
        int ticksRemaining;
        final double radius;
        final int stacks;

        TrackedDomain(UUID ownerId, Vec3 center, int ticksRemaining, double radius, int stacks) {
            this.ownerId = ownerId;
            this.center = center;
            this.ticksRemaining = ticksRemaining;
            this.radius = radius;
            this.stacks = stacks;
        }
    }

    private static final class TrackedForceGrab {
        final UUID casterId;
        final UUID victimId;
        int ticksRemaining;
        final int stacks;

        TrackedForceGrab(UUID casterId, UUID victimId, int ticksRemaining, int stacks) {
            this.casterId = casterId;
            this.victimId = victimId;
            this.ticksRemaining = ticksRemaining;
            this.stacks = stacks;
        }
    }

    private static final class TrackedTimeStop {
        final UUID casterId;
        int ticksRemaining;
        final Map<UUID, Float> storedDamage = new HashMap<>();
        final Map<UUID, Vec3> frozenPlayerPos = new HashMap<>();
        final Map<UUID, Vec3> frozenProjVel = new HashMap<>();

        TrackedTimeStop(UUID casterId, int ticksRemaining) {
            this.casterId = casterId;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class TrackedBlueShell {
        final UUID ownerId;
        UUID targetId;
        Vec3 pos;
        Vec3 vel;
        int ticksRemaining;
        final int stacks;

        TrackedBlueShell(UUID ownerId, UUID targetId, Vec3 pos, Vec3 vel, int ticksRemaining, int stacks) {
            this.ownerId = ownerId;
            this.targetId = targetId;
            this.pos = pos;
            this.vel = vel;
            this.ticksRemaining = ticksRemaining;
            this.stacks = stacks;
        }
    }

    private final List<TrackedDemoTnt> activeDemoTnts = new ArrayList<>();
    private final List<TrackedDecoy> activeDecoys = new ArrayList<>();
    private final List<TrackedGravityWell> activeGravityWells = new ArrayList<>();
    private final List<PendingThor> pendingThor = new ArrayList<>();
    private final Map<BlockPos, Long> lavaFires = new LinkedHashMap<>();
    private final Map<UUID, PortalNode> bluePortals = new HashMap<>();
    private final Map<UUID, PortalNode> orangePortals = new HashMap<>();
    private final Map<UUID, Long> entityPortalCooldownUntil = new HashMap<>();
    private final Map<UUID, RicochetArrowState> ricochetArrows = new HashMap<>();
    private final List<TrackedDomain> activeDomains = new ArrayList<>();
    private final List<TrackedForceGrab> activeForceGrabs = new ArrayList<>();
    private TrackedTimeStop activeTimeStop = null;
    private final List<TrackedBlueShell> activeBlueShells = new ArrayList<>();
    private final Map<BlockPos, Long> tempWebBlocks = new LinkedHashMap<>();
    private record TrackedSmokeCloud(UUID casterId, Vec3 center, long expiresAtTick) {}
    private final List<TrackedSmokeCloud> activeSmokeClouds = new ArrayList<>();
    private record TrackedBee(UUID ownerId, Bee entity, long expiresAtTick) {}
    private final List<TrackedBee> activeBees = new ArrayList<>();
    private record TrackedLandmine(UUID ownerId, Vec3 pos, long armedAtTick, long expiresAtTick) {}
    private final List<TrackedLandmine> activeLandmines = new ArrayList<>();
    private static final class TrackedCrumbleBlock {
        final BlockPos pos;
        final BlockState originalState;
        final long vanishAtTick;
        final long restoreAtTick;
        boolean vanished;

        TrackedCrumbleBlock(BlockPos pos, BlockState originalState, long vanishAtTick, long restoreAtTick) {
            this.pos = pos;
            this.originalState = originalState;
            this.vanishAtTick = vanishAtTick;
            this.restoreAtTick = restoreAtTick;
            this.vanished = false;
        }
    }
    private final Map<BlockPos, TrackedCrumbleBlock> activeCrumbles = new LinkedHashMap<>();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ ROUNDS • Waiting in Lobby ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private State state = State.LOBBY;
    private RoundsMap currentMap = RoundsMap.SAKURA_TORII;
    private RoundsArenaBuilder.BuiltArena builtArena = null;
    private final List<DuelistState> duelists = new ArrayList<>();
    private boolean soloPractice = false;
    private boolean openingDraftPending = false;
    private boolean currentDraftIsOpening = false;
    private UUID pendingRoundWinnerId = null;
    private String roundPauseWinnerName = "";
    private int currentRoundNumber = 1;
    private int phaseTicksRemaining = 0;
    private int draftMaxTicks = 0;
    private int draftTicksElapsed = 0;
    private int fightElapsedTicks = 0;
    private long tickCount = 0L;
    private boolean applyingExtraDamage = false;
    private UUID pendingCritVictimId = null;
    private UUID rageExploderId = null;
    private UUID activeTitanId = null;
    private boolean pendingHunterTeamRoundWin = false;

    public UUID getActiveTitanId() {
        return activeTitanId;
    }

    private boolean isTitanModeActive() {
        return activeTitanId != null && getDuelist(activeTitanId) != null;
    }

    /** True when Titan 1-vs-ALL Raid Mode is active and BOTH players are allied Hunters! */
    private boolean areAlliedHunters(UUID a, UUID b) {
        if (!isTitanModeActive() || a == null || b == null || a.equals(b)) return false;
        return !a.equals(activeTitanId) && !b.equals(activeTitanId);
    }

    private boolean isEnemyOf(UUID a, UUID b) {
        if (a == null || b == null || a.equals(b)) return false;
        return !areAlliedHunters(a, b);
    }

    private int getTitanOpponentCount() {
        return Math.max(2, duelists.size() - 1);
    }

    private boolean has(DuelistState d, RoundsPerk perk) {
        return stacksOf(d, perk) > 0;
    }

    private int stacksOf(DuelistState d, RoundsPerk perk) {
        return d == null ? 0 : d.pickedPerks.getOrDefault(perk, 0);
    }

    private static String romanNumeral(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            default -> String.valueOf(level);
        };
    }

    public boolean hasActiveIcy(UUID playerId) {
        if (playerId == null || (state != State.FIGHTING && state != State.POINT_COUNTDOWN)) {
            return false;
        }
        DuelistState d = getDuelist(playerId);
        return d != null && !d.eliminatedThisPoint && has(d, RoundsPerk.ICY);
    }

    public boolean hasShrinkKnockback(UUID playerId) {
        if (playerId == null || state != State.FIGHTING) {
            return false;
        }
        DuelistState d = getDuelist(playerId);
        return d != null && !d.eliminatedThisPoint && has(d, RoundsPerk.SHRINK_RAY);
    }

    public double getIncomingKnockbackMultiplier(UUID playerId) {
        if (playerId == null || state != State.FIGHTING) {
            return 1.0;
        }
        DuelistState d = getDuelist(playerId);
        if (d == null || d.eliminatedThisPoint) {
            return 1.0;
        }
        double mult = 1.0;
        if (has(d, RoundsPerk.SHRINK_RAY)) {
            mult *= 3.0;
        }
        if (has(d, RoundsPerk.GRAVITY_FLIP)) {
            mult *= 4.0;
        }
        return mult;
    }

    public boolean isHealingBlocked(UUID playerId) {
        if (playerId == null || state != State.FIGHTING) {
            return false;
        }
        DuelistState d = getDuelist(playerId);
        return d != null && !d.eliminatedThisPoint && has(d, RoundsPerk.BERSERKERS_DEBT);
    }

    /**
     * Weeping Angels are always invisible, but their worn armor stays visible so enemies can still
     * spot and lock eyes on the haunting suit of armor (unless they temporarily activate Ghost!).
     */
    public boolean shouldKeepArmorVisibleWhileInvisible(UUID playerId) {
        if (playerId == null || state != State.FIGHTING) {
            return false;
        }
        DuelistState d = getDuelist(playerId);
        return d != null && !d.eliminatedThisPoint && has(d, RoundsPerk.WEEPING_ANGEL) && d.ghostTicksRemaining <= 0;
    }

    /**
     * Called by {@link io.github.landrcy.finlandia.mixin.RoundsCombatActionMixin} when a player swings
     * at thin air (missed punch):
     * <ul>
     *   <li><b>Berserker's Debt</b>: deducts 1.5 ❤ (3.0 HP) of your own health!</li>
     *   <li><b>One-Punch Man</b>: consumes your single punch and launches YOU sky-high!</li>
     * </ul>
     */
    public void onPlayerMissedSwing(ServerPlayer player) {
        if (player == null || state != State.FIGHTING) return;
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || d.phoenixRebirthing) return;
        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();

        if (has(d, RoundsPerk.BERSERKERS_DEBT)) {
            chargeBerserkersDebtSwing(player, d, level);
            if (state != State.FIGHTING || d.eliminatedThisPoint) return;
        }
        int opmStacks = stacksOf(d, RoundsPerk.ONE_PUNCH_MAN);
        if (opmStacks > 0 && d.onePunchesUsed < opmStacks && d.onePunchHitTick != tickCount) {
            d.onePunchesUsed++;
            if (d.onePunchesUsed >= opmStacks) {
                d.onePunchUsed = true;
            }
            Vec3 cur = player.getDeltaMovement();
            player.setDeltaMovement(cur.x * 1.4, 2.45, cur.z * 1.4);
            player.syncVelocity = true;
            if (player.connection != null) {
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.4, player.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 28, 0.5, 0.4, 0.5, 0.15);
            SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 1.2f, 0.7f);
            SoundHelper.play(player, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.3f);
            SoundHelper.sendActionBar(player,
                    Component.literal("🚀 WHIFFED ONE PUNCH — BLASTED INTO THE SKIES!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            if (server != null) {
                broadcast(server, Component.literal("🚀 ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                        .append(Component.literal(" MISSED their One Punch and blasted off into the skies!").withStyle(ChatFormatting.RED)));
            }
        }
    }

    /**
     * Called by {@link io.github.landrcy.finlandia.mixin.RoundsCombatActionMixin} when a player attacks an entity.
     */
    public void onPlayerAttackSwing(ServerPlayer player) {
        if (player == null || state != State.FIGHTING) return;
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || d.phoenixRebirthing) return;
        if (has(d, RoundsPerk.BERSERKERS_DEBT)) {
            chargeBerserkersDebtSwing(player, d, player.level());
        }
    }

    public static float computeBerserkersDebtSelfDamage(float maxHealth) {
        return Math.max(0.25f, maxHealth * 0.15f);
    }

    private void chargeBerserkersDebtSwing(ServerPlayer player, DuelistState d, ServerLevel level) {
        if (tickCount - d.lastBerserkerSwingTick < 5L) return;
        d.lastBerserkerSwingTick = tickCount;
        float selfDmg = computeBerserkersDebtSelfDamage(player.getMaxHealth());
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1.2, player.getZ(), 4, 0.25, 0.3, 0.25, 0.05);
        SoundHelper.sendActionBar(player,
                Component.literal(String.format("🩸 Blood Debt: -15%% HP (-%.1f ❤)", selfDmg / 2.0f))
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        applyTrueDamage(level, player, selfDmg, level.damageSources().magic());
    }

    public static boolean isSniperBow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ITEM_SNIPER_BOW.equals(HubItems.getItemId(stack));
    }

    public static boolean isMachineBow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ITEM_MACHINE_BOW.equals(HubItems.getItemId(stack));
    }

    public static boolean isPearlboundPearl(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ITEM_PEARLBOUND_PEARL.equals(HubItems.getItemId(stack));
    }

    public static boolean isOldFaithfulCrossbow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ITEM_OLD_FAITHFUL_CROSSBOW.equals(HubItems.getItemId(stack));
    }

    public static boolean isOldFaithfulAxe(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ITEM_OLD_FAITHFUL_AXE.equals(HubItems.getItemId(stack));
    }

    private static ItemStack createOldFaithfulCrossbow(ServerLevel level, int faithfulStacks) {
        ItemStack crossbow = HubItems.tagged(
                Items.CROSSBOW,
                ITEM_OLD_FAITHFUL_CROSSBOW,
                Component.literal("Old Faithful").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("1 Durability • Pre-loaded Crossbow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Breaks → Swaps to 1-Dur Iron Axe (loops forever!)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        crossbow.set(DataComponents.MAX_DAMAGE, 1);
        crossbow.set(DataComponents.DAMAGE, 0);
        if (faithfulStacks >= 2) {
            enchant(level, crossbow, Enchantments.PIERCING, Math.min(4, faithfulStacks - 1));
        }
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW, 1))));
        return crossbow;
    }

    private static ItemStack createOldFaithfulAxe(ServerLevel level, int faithfulStacks) {
        ItemStack axe = HubItems.tagged(
                Items.IRON_AXE,
                ITEM_OLD_FAITHFUL_AXE,
                Component.literal("Old Faithful Axe").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("1 Durability • Iron Axe").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Breaks → Swaps to Pre-loaded Crossbow (loops forever!)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        axe.set(DataComponents.MAX_DAMAGE, 1);
        axe.set(DataComponents.DAMAGE, 0);
        if (faithfulStacks >= 2) {
            enchant(level, axe, Enchantments.SHARPNESS, Math.min(4, faithfulStacks - 1));
        }
        return axe;
    }

    /**
     * Called from {@link io.github.landrcy.finlandia.mixin.RoundsOldFaithfulBreakMixin} whenever a player's
     * equipped item breaks. Cycles Old Faithful's 1-durability Pre-loaded Crossbow ↔ 1-durability Iron Axe
     * in the exact same hand/slot forever!
     */
    public void onEquippedItemBroken(ServerPlayer player, ItemStack brokenStack, EquipmentSlot slot) {
        if (player == null || brokenStack == null || brokenStack.isEmpty()) {
            return;
        }
        if (state != State.FIGHTING && state != State.POINT_COUNTDOWN) {
            return;
        }
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint) {
            return;
        }
        int stacks = stacksOf(d, RoundsPerk.OLD_FAITHFUL);
        if (stacks <= 0) {
            return;
        }
        String id = HubItems.getItemId(brokenStack);
        boolean wasCrossbow = ITEM_OLD_FAITHFUL_CROSSBOW.equals(id);
        boolean wasAxe = ITEM_OLD_FAITHFUL_AXE.equals(id);
        if (!wasCrossbow && !wasAxe) {
            return;
        }
        ServerLevel level = player.level();
        ItemStack replacement = wasCrossbow
                ? createOldFaithfulAxe(level, stacks)
                : createOldFaithfulCrossbow(level, stacks);
        boolean isOffhand = slot == EquipmentSlot.OFFHAND;
        int targetHotbarSlot = player.getInventory().getSelectedSlot();
        if (isOffhand) {
            player.setItemSlot(EquipmentSlot.OFFHAND, replacement);
        } else {
            player.getInventory().setItem(targetHotbarSlot, replacement);
        }
        player.containerMenu.broadcastChanges();

        if (wasCrossbow) {
            SoundHelper.play(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.9f, 1.15f);
            SoundHelper.sendActionBar(player,
                    Component.literal("⚔ Old Faithful → 1-Dur Iron Axe!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            SoundHelper.play(player, SoundEvents.CROSSBOW_LOADING_END.value(), 0.9f, 1.15f);
            SoundHelper.sendActionBar(player,
                    Component.literal("🏹 Old Faithful → Pre-loaded Crossbow!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        // Same-tick safeguard: vanilla Player attack/interact paths sometimes clear the hand slot to EMPTY
        // right after hurtAndBreak() returns (when checking the local broken stack reference). If that clears
        // our slot, immediately restore the replacement on the same tick!
        MinecraftServer server = level.getServer();
        if (server != null) {
            UUID playerId = player.getUUID();
            int capturedRound = currentRoundNumber;
            server.execute(() -> {
                if ((state != State.FIGHTING && state != State.POINT_COUNTDOWN) || currentRoundNumber != capturedRound) return;
                DuelistState curD = getDuelist(playerId);
                if (curD == null || curD.eliminatedThisPoint) return;
                ServerPlayer curPlayer = server.getPlayerList().getPlayer(playerId);
                if (curPlayer == null || !curPlayer.isAlive()) return;
                ItemStack curInSlot = isOffhand
                        ? curPlayer.getOffhandItem()
                        : curPlayer.getInventory().getItem(targetHotbarSlot);
                if (curInSlot.isEmpty()) {
                    if (isOffhand) {
                        curPlayer.setItemSlot(EquipmentSlot.OFFHAND, replacement);
                    } else {
                        curPlayer.getInventory().setItem(targetHotbarSlot, replacement);
                    }
                    curPlayer.containerMenu.broadcastChanges();
                }
            });
        }
    }

    private static ItemStack createSniperBow() {
        ItemStack bow = HubItems.tagged(
                Items.BOW,
                ITEM_SNIPER_BOW,
                Component.literal("Sniper Rifle").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Fires ONLY at full charge").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Hit = instant kill").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)),
                        Component.literal("Miss = YOU die").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                )
        );
        bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return bow;
    }

    private static ItemStack createPearlboundPearl() {
        ItemStack pearl = HubItems.tagged(
                Items.ENDER_PEARL,
                ITEM_PEARLBOUND_PEARL,
                Component.literal("✦ Pearlbound Pearl ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                List.of(
                        Component.literal("Infinite • 0 Damage • Instant (No Cooldown)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)),
                        Component.literal("+20% Melee Dmg for 2s after blinking").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                        Component.literal("You cannot walk, sprint, or jump!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                )
        );
        // Strip vanilla 1.0s Ender Pearl UseCooldown component so both client & server allow instant throws!
        pearl.remove(DataComponents.USE_COOLDOWN);
        return pearl;
    }

    private static ItemStack createMachineBow(ServerLevel level) {
        ItemStack bow = HubItems.tagged(
                Items.BOW,
                ITEM_MACHINE_BOW,
                Component.literal("✦ Rapid-Fire Machine Bow ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Right-click to rapid-fire infinite arrows!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)),
                        Component.literal("3× Fire Rate • Juggernaut Turret").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        enchant(level, bow, Enchantments.INFINITY, 1);
        return bow;
    }

    private InteractionResult launchPearlboundPearl(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        int pbStacks = stacksOf(d, RoundsPerk.PEARLBOUND);
        if (d == null || d.eliminatedThisPoint || pbStacks <= 0) {
            return InteractionResult.PASS;
        }
        d.lastPearlboundTick = tickCount;
        ItemStack held = player.getItemInHand(hand);
        // Zero cooldown & instant replenishment: clear any vanilla ender pearl cooldown and keep pearl in hand immediately!
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(held));
        if (!isPearlboundPearl(held) || held.getCount() < 1) {
            player.setItemInHand(hand, createPearlboundPearl());
            player.containerMenu.broadcastChanges();
        }
        ServerLevel level = player.level();
        ThrownEnderpearl pearl = new ThrownEnderpearl(level, player, new ItemStack(Items.ENDER_PEARL));
        pearl.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.65f, 0.8f);
        pearl.addTag("rounds_pearlbound");
        level.addFreshEntity(pearl);
        SoundHelper.play(player, SoundEvents.ENDER_PEARL_THROW, 0.8f, 1.15f);
        return InteractionResult.SUCCESS;
    }

    private InteractionResult fireMachineBow(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        int jugStacks = stacksOf(d, RoundsPerk.JUGGERNAUT_TURRET);
        if (d == null || d.eliminatedThisPoint || jugStacks <= 0) {
            return InteractionResult.PASS;
        }
        int cd = Math.max(2, MACHINE_BOW_COOLDOWN_TICKS - 2 * (jugStacks - 1));
        if (tickCount - d.lastMachineShotTick < cd) {
            return InteractionResult.FAIL;
        }
        d.lastMachineShotTick = tickCount;
        ItemStack held = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(held, cd);
        ServerLevel level = player.level();
        Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), held);
        arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        arrow.setBaseDamage(2.0 + 0.5 * (jugStacks - 1));
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 2.65f, 1.5f);
        level.addFreshEntity(arrow);
        SoundHelper.play(player, SoundEvents.ARROW_SHOOT, 0.7f, 1.35f);
        return InteractionResult.SUCCESS;
    }

    /**
     * Returns true when {@code playerId} is an active ROUNDS fighter with the <b>Spider</b> upgrade
     * (enabling wall-climbing and zero cobweb slowdown).
     */
    public boolean hasActiveSpider(UUID playerId) {
        if (playerId == null || (state != State.FIGHTING && state != State.POINT_COUNTDOWN)) {
            return false;
        }
        DuelistState d = getDuelist(playerId);
        return d != null && !d.eliminatedThisPoint && d.pickedPerks.getOrDefault(RoundsPerk.SPIDER, 0) > 0;
    }

    public RoundsGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    @Override
    public String id() {
        return "rounds";
    }

    @Override
    public String displayName() {
        return "ROUNDS";
    }

    @Override
    public String shortDescription() {
        return "Roguelike 1v1 & Unlimited-Player FFA with stacked Perk Cards!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "First to " + settings.getRoundsToWin() + " rounds (" + settings.getPointsPerRound() + " pts/round)",
                "Unlimited Players! 6 Compact 1v1 + 6 Larger FFA Arenas",
                "All Losers Draft Perk Cards between rounds (mouse-unlocked!)",
                "Only ONE Champion wins — Random Map Every Round!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.ENCHANTED_BOOK;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case LOBBY -> "WAITING (" + participants.size() + "P)";
            case DRAFTING -> "CARD DRAFT";
            case POINT_COUNTDOWN, FIGHTING, POINT_PAUSE, ROUND_PAUSE -> "ROUND " + currentRoundNumber;
            case MATCH_END -> "FINISHING";
        };
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state != State.LOBBY;
    }

    public State getState() {
        return state;
    }

    public RoundsSettings getSettings() {
        return settings;
    }

    public RoundsMap getCurrentMap() {
        return currentMap;
    }

    public RoundsArenaBuilder.BuiltArena getBuiltArena() {
        return builtArena;
    }

    public DuelistState getDuelistA() {
        return duelists.isEmpty() ? null : duelists.get(0);
    }

    public DuelistState getDuelistB() {
        return duelists.size() > 1 ? duelists.get(1) : null;
    }

    public List<DuelistState> getDuelists() {
        return List.copyOf(duelists);
    }

    public DuelistState getDuelist(UUID uuid) {
        if (uuid == null) return null;
        for (DuelistState d : duelists) {
            if (uuid.equals(d.uuid)) return d;
        }
        return null;
    }

    public DuelistState getOpponent(UUID uuid) {
        if (uuid == null) return null;
        for (DuelistState d : duelists) {
            if (!uuid.equals(d.uuid)) return d;
        }
        return null;
    }

    private static ChatFormatting fighterColor(int side) {
        return FIGHTER_CHAT_COLORS[Math.floorMod(side, FIGHTER_CHAT_COLORS.length)];
    }

    private ServerLevel resolveLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.ROUNDS_DIMENSION);
    }

    public RoundsArenaBuilder.BuiltArena getOrBuildArena(ServerLevel level, RoundsMap map) {
        return builtArenas.computeIfAbsent(map, m -> RoundsArenaBuilder.buildMap(level, m));
    }

    private void ensureArenaBuilt(ServerLevel level) {
        if (builtArena == null) {
            builtArena = getOrBuildArena(level, currentMap);
        }
    }

    /**
     * Shuffle-bag randomizer across the active pool (6 compact 1v1 arenas for &lt;=2P, or 6 larger FFA
     * arenas for 3+P) — guarantees every round plays on a random map with zero back-to-back repeats!
     */
    public RoundsMap rollNextRandomMap(RoundsMap exclude) {
        return rollNextRandomMap(exclude, duelists.size() > 2, isTitanModeActive());
    }

    public RoundsMap rollNextRandomMap(RoundsMap exclude, boolean multiplayerPool) {
        return rollNextRandomMap(exclude, multiplayerPool, false);
    }

    public RoundsMap rollNextRandomMap(RoundsMap exclude, boolean multiplayerPool, boolean titanMode) {
        List<RoundsMap> titanMaps = RoundsMap.getTitanMaps();
        boolean useTitanPool = titanMode && !titanMaps.isEmpty();
        List<RoundsMap> pool = useTitanPool
                ? titanMaps
                : (multiplayerPool ? RoundsMap.getMultiplayerMaps() : RoundsMap.getDuelMaps());
        if (!mapBag.isEmpty()) {
            RoundsMap head = mapBag.peekFirst();
            boolean poolMismatch = useTitanPool
                    ? !head.isTitanOnly()
                    : (head.isTitanOnly() || head.isMultiplayer() != multiplayerPool);
            if (poolMismatch) {
                mapBag.clear();
            }
        }
        if (mapBag.isEmpty()) {
            List<RoundsMap> shuffled = new ArrayList<>(pool);
            Collections.shuffle(shuffled, rng);
            if (exclude != null && shuffled.size() > 1 && shuffled.get(0) == exclude) {
                Collections.swap(shuffled, 0, shuffled.size() - 1);
            }
            mapBag.addAll(shuffled);
        }
        RoundsMap picked = mapBag.pollFirst();
        if (picked == exclude && !mapBag.isEmpty()) {
            RoundsMap alt = mapBag.pollFirst();
            mapBag.addLast(picked);
            picked = alt;
        }
        return picked != null ? picked : pool.get(0);
    }

    private void switchRoundMap(ServerLevel level, MinecraftServer server, boolean announce) {
        launchController.clearAll(server);
        if (builtArena != null) {
            RoundsArenaBuilder.clearArenaEntities(level, builtArena);
        }
        boolean useLargerFfa = duelists.size() > 2;
        currentMap = rollNextRandomMap(currentMap, useLargerFfa, isTitanModeActive());
        builtArena = getOrBuildArena(level, currentMap);
        RoundsArenaBuilder.clearArenaEntities(level, builtArena);

        // Move any spectators to the elevated glass deck overlooking this round's new arena
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (getDuelist(sp.getUUID()) == null) {
                teleport(sp, level, builtArena.lobbySpawn(), 0.0f, 35.0f);
            }
        }

        if (announce) {
            String prefix = isTitanModeActive() ? "☠ Round " + currentRoundNumber + " TITAN RAID ARENA: " : "🗺 Round " + currentRoundNumber + " Arena: ";
            broadcast(server, Component.literal(prefix).withStyle(isTitanModeActive() ? ChatFormatting.DARK_RED : ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(currentMap.getDisplayName()).withStyle(currentMap.getColor(), ChatFormatting.BOLD))
                    .append(Component.literal(" [" + currentMap.getStyleBadge() + "]").withStyle(ChatFormatting.GRAY)));
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        bossBar.addPlayer(player);

        if (state == State.LOBBY) {
            sendToLobbyPlatform(player, level);
            String poolNote = participants.size() > 2 ? " • Larger FFA Arenas Active!" : "";
            broadcast(server, Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(player.getName().getString()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" joined ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("ROUNDS").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" (" + participants.size() + " Players" + poolNote + ")").withStyle(ChatFormatting.YELLOW)));
        } else if (state == State.FIGHTING) {
            // Mid-match joiner spectates the arena live in SPECTATOR mode with fighter HP HUD
            sharedStates.prepareClean(player, GameType.SPECTATOR);
            Vec3 specPos = new Vec3(
                    (builtArena.minX() + builtArena.maxX()) * 0.5,
                    Math.min(builtArena.maxY() + 6.0, builtArena.origin().getY() + 30.0),
                    (builtArena.minZ() + builtArena.maxZ()) * 0.5
            );
            teleport(player, level, specPos, 0.0f, 35.0f);
            player.sendSystemMessage(Component.literal("👁 Match in progress! You are SPECTATING — fly around the map to watch (live fighter HP shown below).")
                    .withStyle(ChatFormatting.AQUA));
        } else {
            // Drafting/Pause joiner waits inside the enclosed glass lobby (with parkour!)
            sharedStates.prepareClean(player, GameType.ADVENTURE);
            teleport(player, level, builtArena.lobbySpawn(), 0.0f, 35.0f);
            player.getInventory().setItem(4, HubItems.createGameMenuStar());
            player.getInventory().setItem(8, HubItems.createReturnHubBed());
            player.containerMenu.broadcastChanges();
            player.sendSystemMessage(Component.literal("⚔ Match in progress! Try the Lobby Parkour while you wait — use /rounds perks to inspect builds.")
                    .withStyle(ChatFormatting.YELLOW));
        }

        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    private void sendToLobbyPlatform(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        teleport(player, level, builtArena.lobbySpawn(), 0.0f, 30.0f);
        ItemStack settingsItem = HubItems.createConfigItem(
                Items.COMPARATOR,
                "⚙ ROUNDS Settings",
                "Customize rounds, points, perks & perk strength!"
        );
        HubItems.giveWaitingLobbyHotbar(player, "ROUNDS", settingsItem);
        SoundHelper.sendTitle(
                player,
                Component.literal("⚔ ROUNDS ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Unlimited-Player Roguelike Card Battles • Right-click ★ Star!").withStyle(ChatFormatting.AQUA),
                5, 45, 10
        );
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        UUID id = player.getUUID();
        boolean wasParticipant = participants.remove(id);
        bossBar.removePlayer(player);
        launchController.cancel(player);
        sendCloseCardScreen(player);
        sendHideScoreHud(player);
        if (!wasParticipant) {
            return;
        }

        PlayerStateStore.resetPlayerAttributes(player);
        resyncExperience(player);
        if (!silent) {
            sharedStates.restore(player, server);
        }

        // Handle active fighter leaving mid-match (support N-player FFA continuation while >=2 fighters remain!)
        DuelistState leaving = getDuelist(id);
        if (state != State.LOBBY && leaving != null) {
            duelists.remove(leaving);
            if (id.equals(activeTitanId)) {
                activeTitanId = null;
                pendingHunterTeamRoundWin = false;
                broadcast(server, Component.literal("☠ The TITAN disconnected — normal FFA battle resumes!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else if (isTitanModeActive() && duelists.size() < 3) {
                activeTitanId = null;
                pendingHunterTeamRoundWin = false;
            }
            if (duelists.isEmpty()) {
                resetToLobby(server);
            } else if (!soloPractice && duelists.size() == 1) {
                DuelistState remaining = duelists.get(0);
                broadcast(server, Component.literal("⚔ " + player.getName().getString() + " left the match — ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal(remaining.name + " wins the match!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
                resetToLobby(server);
            } else {
                broadcast(server, Component.literal("⚔ " + player.getName().getString() + " left ROUNDS (" + duelists.size() + " fighters remain).")
                        .withStyle(ChatFormatting.YELLOW));
                if (state == State.DRAFTING && allPicksDone()) {
                    beginPointCountdown(server);
                } else if (state == State.FIGHTING) {
                    if (isTitanModeActive()) {
                        DuelistState titan = getDuelist(activeTitanId);
                        boolean anyHunterAlive = getAliveDuelists().stream().anyMatch(d -> !d.uuid.equals(activeTitanId));
                        if (!anyHunterAlive && titan != null) {
                            awardPoint(titan, leaving, server);
                        }
                    } else {
                        List<DuelistState> alive = getAliveDuelists();
                        if (alive.size() == 1) {
                            awardPoint(alive.get(0), leaving, server);
                        }
                    }
                }
            }
        }
        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        leave(player, server, true);
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        String tagId = HubItems.getItemId(held);
        if (ITEM_OPEN_CARDS.equals(tagId) && state == State.DRAFTING) {
            DuelistState d = getDuelist(player.getUUID());
            if (d != null && d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                sendCardOfferTo(player, d, currentDraftIsOpening);
                SoundHelper.play(player, SoundEvents.BOOK_PAGE_TURN, 0.9f, 1.1f);
                return InteractionResult.SUCCESS;
            }
        }
        if (state == State.FIGHTING && getDuelist(player.getUUID()) != null) {
            if (ITEM_PEARLBOUND_PEARL.equals(tagId)) {
                return launchPearlboundPearl(player, hand);
            }
            if (ITEM_MACHINE_BOW.equals(tagId)) {
                return fireMachineBow(player, hand);
            }
            if (held.is(Items.FIRE_CHARGE)) {
                return launchRoundsFireball(player, hand);
            }
            if (ITEM_GHOST_VEIL.equals(tagId)) {
                return activateGhostVeil(player, hand);
            }
            if (ITEM_SWAPPER_ORB.equals(tagId)) {
                return launchSwapperOrb(player, hand);
            }
            if (ITEM_DECOY_ORB.equals(tagId)) {
                return activateDecoyClone(player, hand);
            }
            if (ITEM_GRAVITY_WELL.equals(tagId)) {
                return launchGravityWell(player, hand);
            }
            if (ITEM_PORTAL_GUN.equals(tagId)) {
                return usePortalGun(player, hand);
            }
            if (ITEM_MAGNETIZER.equals(tagId)) {
                return activateMagnetizer(player, hand);
            }
            if (ITEM_GRAPPLE_HOOK.equals(tagId)) {
                return activateGrappleHook(player, hand);
            }
            if (ITEM_KAIOKEN.equals(tagId)) {
                return toggleKaioken(player);
            }
            if (ITEM_WEB_SHOOTER.equals(tagId)) {
                return fireWebShooter(player, hand);
            }
            if (ITEM_FORCE_FOCUS.equals(tagId)) {
                return activateForceGrab(player);
            }
            if (ITEM_TIME_STOP.equals(tagId)) {
                return activateTimeStop(player);
            }
            if (ITEM_BLUE_SHELL.equals(tagId)) {
                return launchBlueShell(player, hand);
            }
            if (ITEM_DOMAIN_SEAL.equals(tagId)) {
                return activateDomainExpansion(player, hand);
            }
            if (ITEM_SMOKE_BOMB.equals(tagId)) {
                return activateSmokeBomb(player, hand);
            }
            if (ITEM_SPRING_CHARM.equals(tagId)) {
                return activateSpringLeap(player);
            }
            if (ITEM_FIRECRACKER_BOW.equals(tagId)) {
                return fireFirecrackerRocket(player, hand);
            }
            if (ITEM_FLASHBANG.equals(tagId)) {
                return activateFlashbang(player, hand);
            }
            if (ITEM_BEEHIVE_BOMB.equals(tagId)) {
                return activateBeehiveBomb(player, hand);
            }
            if (ITEM_LANDMINE.equals(tagId)) {
                return placeLandmine(player, hand, null);
            }
            if (ITEM_FORTRESS_WALL.equals(tagId)) {
                return activateFortressWall(player, hand);
            }
            if (isAnySword(held) && has(getDuelist(player.getUUID()), RoundsPerk.PARRY_MASTER)) {
                return activateParryStance(player);
            }
            if (BedWarsShopCatalog.ID_BOUNCY_BALL.equals(tagId)) {
                return launchRoundsBouncyBall(player, hand);
            }
            if (ITEM_INSTANT_TNT.equals(tagId) || held.is(Items.TNT)) {
                return spawnDemolitionistTnt(player, hand, null);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseBlock(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (!participants.contains(player.getUUID())) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        String tagId = HubItems.getItemId(held);
        if (state == State.FIGHTING && getDuelist(player.getUUID()) != null) {
            if (ITEM_PEARLBOUND_PEARL.equals(tagId)) {
                return launchPearlboundPearl(player, hand);
            }
            if (ITEM_MACHINE_BOW.equals(tagId)) {
                return fireMachineBow(player, hand);
            }
            if (held.is(Items.FIRE_CHARGE)) {
                return launchRoundsFireball(player, hand);
            }
            if (ITEM_GHOST_VEIL.equals(tagId)) {
                return activateGhostVeil(player, hand);
            }
            if (ITEM_SWAPPER_ORB.equals(tagId)) {
                return launchSwapperOrb(player, hand);
            }
            if (ITEM_DECOY_ORB.equals(tagId)) {
                return activateDecoyClone(player, hand);
            }
            if (ITEM_GRAVITY_WELL.equals(tagId)) {
                return launchGravityWell(player, hand);
            }
            if (ITEM_PORTAL_GUN.equals(tagId)) {
                return usePortalGun(player, hand);
            }
            if (ITEM_MAGNETIZER.equals(tagId)) {
                return activateMagnetizer(player, hand);
            }
            if (ITEM_GRAPPLE_HOOK.equals(tagId)) {
                return activateGrappleHook(player, hand);
            }
            if (ITEM_KAIOKEN.equals(tagId)) {
                return toggleKaioken(player);
            }
            if (ITEM_WEB_SHOOTER.equals(tagId)) {
                return fireWebShooter(player, hand);
            }
            if (ITEM_FORCE_FOCUS.equals(tagId)) {
                return activateForceGrab(player);
            }
            if (ITEM_TIME_STOP.equals(tagId)) {
                return activateTimeStop(player);
            }
            if (ITEM_BLUE_SHELL.equals(tagId)) {
                return launchBlueShell(player, hand);
            }
            if (ITEM_DOMAIN_SEAL.equals(tagId)) {
                return activateDomainExpansion(player, hand);
            }
            if (ITEM_SMOKE_BOMB.equals(tagId)) {
                return activateSmokeBomb(player, hand);
            }
            if (ITEM_SPRING_CHARM.equals(tagId)) {
                return activateSpringLeap(player);
            }
            if (ITEM_FIRECRACKER_BOW.equals(tagId)) {
                return fireFirecrackerRocket(player, hand);
            }
            if (ITEM_FLASHBANG.equals(tagId)) {
                return activateFlashbang(player, hand);
            }
            if (ITEM_BEEHIVE_BOMB.equals(tagId)) {
                return activateBeehiveBomb(player, hand);
            }
            if (ITEM_LANDMINE.equals(tagId)) {
                return placeLandmine(player, hand, hit.getBlockPos().relative(hit.getDirection()));
            }
            if (ITEM_FORTRESS_WALL.equals(tagId)) {
                return activateFortressWall(player, hand);
            }
            if (isAnySword(held) && has(getDuelist(player.getUUID()), RoundsPerk.PARRY_MASTER)) {
                return activateParryStance(player);
            }
            if (BedWarsShopCatalog.ID_BOUNCY_BALL.equals(tagId)) {
                return launchRoundsBouncyBall(player, hand);
            }
            if (ITEM_INSTANT_TNT.equals(tagId) || held.is(Items.TNT)) {
                BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
                return spawnDemolitionistTnt(player, hand, placePos);
            }
            if (held.is(Items.WATER_BUCKET)) {
                BlockPos target = hit.getBlockPos().relative(hit.getDirection());
                if (builtArena != null && target.getY() < builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
                    ServerLevel level = player.level();
                    if (!level.getBlockState(target).is(Blocks.WATER)) {
                        placedWaterSources.add(target.immutable());
                    }
                    return InteractionResult.PASS;
                }
                return InteractionResult.FAIL;
            }
            if (held.getItem() instanceof BlockItem) {
                BlockPos target = hit.getBlockPos().relative(hit.getDirection());
                if (builtArena != null && target.getY() < builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
                    placedRoundBlocks.add(target.immutable());
                    return InteractionResult.PASS;
                }
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (target instanceof Mannequin clone && clone.entityTags().contains("rounds_decoy_clone")) {
            TrackedDecoy hitDecoy = findTrackedDecoy(clone);
            if (hitDecoy != null) {
                if (!player.getUUID().equals(hitDecoy.ownerId) && state == State.FIGHTING) {
                    detonateDecoy(hitDecoy, player, player.level(), player.level().getServer());
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        if (target instanceof Mannequin clone && clone.entityTags().contains("rounds_decoy_clone")) {
            return InteractionResult.FAIL; // Prevent interacting with a Decoy Clone!
        }
        return InteractionResult.PASS;
    }

    private TrackedDecoy findTrackedDecoy(Mannequin clone) {
        for (TrackedDecoy decoy : activeDecoys) {
            if (decoy.entity == clone) {
                return decoy;
            }
        }
        return null;
    }

    private InteractionResult activateDecoyClone(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        ItemStack held = player.getItemInHand(hand);
        if (d == null || held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        int decoyStacks = Math.max(1, stacksOf(d, RoundsPerk.DECOY_CLONE));
        ServerLevel level = player.level();
        // Turn caster invisible for 1.5s (+0.75s per extra stack)!
        int invisTicks = DECOY_INVIS_TICKS + 15 * (decoyStacks - 1);
        d.ghostTicksRemaining = Math.max(d.ghostTicksRemaining, invisTicks);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, invisTicks, 0, true, false, true));

        Vec3 look = player.getLookAngle();
        double hLen = Math.hypot(look.x, look.z);
        double dx = hLen > 1e-4 ? look.x / hLen : 0.0;
        double dz = hLen > 1e-4 ? look.z / hLen : 1.0;
        float yaw = player.getYRot();

        // Spawn a REAL player-model Mannequin with the caster's exact Minecraft skin, armor, weapon, scale & nameplate!
        Mannequin clone = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.TRIGGERED);
        if (clone != null) {
            clone.setPos(player.getX(), player.getY(), player.getZ());
            clone.setYRot(yaw);
            clone.setYHeadRot(yaw);
            clone.setYBodyRot(yaw);
            clone.setXRot(0.0f);
            MannequinAccessor acc = (MannequinAccessor) clone;
            acc.finlandia$setProfile(ResolvableProfile.createResolved(player.getGameProfile()));
            acc.finlandia$setHideDescription(true); // Hide "NPC" subtitle so it looks 100% like a real player!
            acc.finlandia$setImmovable(false);
            clone.setMainArm(player.getMainArm());
            clone.setCustomName(Component.literal(d.name).withStyle(fighterColor(d.side)));
            clone.setCustomNameVisible(true);
            clone.setSprinting(true);
            clone.addTag("rounds_decoy_clone");

            // Match caster's exact body scale (Dwarf / Level Up / Glass Titan!)
            var ownerScaleAttr = player.getAttribute(Attributes.SCALE);
            var cloneScaleAttr = clone.getAttribute(Attributes.SCALE);
            if (ownerScaleAttr != null && cloneScaleAttr != null) {
                cloneScaleAttr.setBaseValue(ownerScaleAttr.getValue());
                clone.refreshDimensions();
            }

            // Copy caster's exact equipped armor, mainhand sword/weapon & offhand!
            clone.setItemSlot(EquipmentSlot.HEAD, player.getItemBySlot(EquipmentSlot.HEAD).copy());
            clone.setItemSlot(EquipmentSlot.CHEST, player.getItemBySlot(EquipmentSlot.CHEST).copy());
            clone.setItemSlot(EquipmentSlot.LEGS, player.getItemBySlot(EquipmentSlot.LEGS).copy());
            clone.setItemSlot(EquipmentSlot.FEET, player.getItemBySlot(EquipmentSlot.FEET).copy());
            ItemStack mainCopy = player.getInventory().getItem(0);
            if (!mainCopy.isEmpty()) {
                clone.setItemSlot(EquipmentSlot.MAINHAND, mainCopy.copy());
            }
            ItemStack offCopy = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (!offCopy.isEmpty() && !ITEM_DECOY_ORB.equals(HubItems.getItemId(offCopy))) {
                clone.setItemSlot(EquipmentSlot.OFFHAND, offCopy.copy());
            }
            level.addFreshEntity(clone);

            activeDecoys.add(new TrackedDecoy(clone, player.getUUID(), d.name, d.side, dx, dz, yaw, DECOY_DURATION_TICKS, decoyStacks));
        }

        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.35, 0.5, 0.35, 0.08);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
        SoundHelper.play(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9f, 1.25f);
        String invisSec = String.format(java.util.Locale.US, "%.2g", invisTicks / 20.0);
        SoundHelper.sendActionBar(player,
                Component.literal("🪞 DECOY DEPLOYED! (" + invisSec + "s Invis • Explodes if hit!)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private void detonateDecoy(TrackedDecoy decoy, ServerPlayer triggerEnemy, ServerLevel level, MinecraftServer server) {
        activeDecoys.remove(decoy);
        Vec3 pos = decoy.entity.position().add(0.0, 0.9, 0.0);
        if (decoy.entity.isAlive()) {
            decoy.entity.discard();
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 36, 0.8, 0.8, 0.8, 0.18);
        level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 20, 0.6, 0.6, 0.6, 0.08);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25f, 1.15f);

        ServerPlayer owner = server != null ? server.getPlayerList().getPlayer(decoy.ownerId) : null;
        DamageSource blastSrc = owner != null
                ? level.damageSources().explosion(owner, owner)
                : level.damageSources().explosion(null);

        double blastRadius = 4.8 + 0.6 * (decoy.stacks - 1);
        double baseDmg = 7.0 + 3.0 * (decoy.stacks - 1);
        double baseKb = 0.95 + 0.25 * (decoy.stacks - 1);
        for (DuelistState d : activeDuelists()) {
            if (d.eliminatedThisPoint || d.phoenixRebirthing || d.uuid.equals(decoy.ownerId)) continue;
            if (server == null) continue;
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp == null || sp.hasDisconnected()) continue;
            double dist = sp.position().add(0, 0.9, 0).distanceTo(pos);
            if (dist <= blastRadius) {
                double falloff = Math.max(0.45, 1.0 - (dist / (blastRadius + 1.2)));
                float dmg = (float) (baseDmg * falloff);
                Vec3 away = sp.position().subtract(pos);
                double hLen = Math.hypot(away.x, away.z);
                double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                double kbMult = getIncomingKnockbackMultiplier(sp.getUUID());
                sp.setDeltaMovement(nx * baseKb * falloff * kbMult, (0.56 + 0.10 * (decoy.stacks - 1)) * falloff, nz * baseKb * falloff * kbMult);
                sp.syncVelocity = true;
                if (sp.connection != null) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
                applyingExtraDamage = true;
                try {
                    sp.hurtServer(level, blastSrc, dmg);
                } finally {
                    applyingExtraDamage = false;
                }
                SoundHelper.sendActionBar(sp,
                        Component.literal("💥 BAITED! Hit " + decoy.ownerName + "'s Decoy Clone!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
        if (owner != null && !owner.hasDisconnected()) {
            String victimName = triggerEnemy != null ? triggerEnemy.getScoreboardName() : "Enemy";
            SoundHelper.play(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
            SoundHelper.sendActionBar(owner,
                    Component.literal("💥 " + victimName + " triggered your Decoy explosion!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    private void tickDecoys(ServerLevel level, MinecraftServer server) {
        if (activeDecoys.isEmpty()) return;
        List<TrackedDecoy> snapshot = new ArrayList<>(activeDecoys);
        for (TrackedDecoy decoy : snapshot) {
            if (!activeDecoys.contains(decoy)) continue;
            Mannequin clone = decoy.entity;
            if (clone == null || !clone.isAlive() || clone.isRemoved() || clone.getHealth() < clone.getMaxHealth() - 0.1f) {
                ServerPlayer lastAttacker = clone != null && clone.getLastHurtByMob() instanceof ServerPlayer sp ? sp : null;
                detonateDecoy(decoy, lastAttacker, level, server);
                continue;
            }
            decoy.ticksRemaining--;
            decoy.ageTicks++;
            if (decoy.ticksRemaining <= 0 || (builtArena != null && clone.getY() < builtArena.voidDeathY())) {
                Vec3 p = clone.position().add(0, 0.9, 0);
                level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 10, 0.3, 0.4, 0.3, 0.04);
                clone.discard();
                activeDecoys.remove(decoy);
                continue;
            }

            // Sprint forward with authentic player leg/arm running animation, jumping over 1-block steps!
            clone.setSprinting(true);
            clone.setYRot(decoy.yaw);
            clone.setYHeadRot(decoy.yaw);
            clone.setYBodyRot(decoy.yaw);
            double vy = clone.getDeltaMovement().y;
            BlockPos ahead = BlockPos.containing(clone.getX() + decoy.dirX * 0.55, clone.getY() + 0.1, clone.getZ() + decoy.dirZ * 0.55);
            if (clone.onGround()
                    && !level.getBlockState(ahead).getCollisionShape(level, ahead).isEmpty()
                    && level.getBlockState(ahead.above()).getCollisionShape(level, ahead.above()).isEmpty()) {
                vy = 0.42; // Natural sprint-jump over 1-block steps / stairs!
            }
            clone.setDeltaMovement(decoy.dirX * 0.28, vy, decoy.dirZ * 0.28);
            clone.syncVelocity = true;

            // Convincingly swing weapon when rushing near an enemy!
            if (decoy.ageTicks % 14 == 0 && server != null) {
                for (DuelistState other : activeDuelists()) {
                    if (other.eliminatedThisPoint || other.uuid.equals(decoy.ownerId)) continue;
                    ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                    if (enemy != null && enemy.distanceToSqr(clone) <= 20.25) {
                        clone.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                        break;
                    }
                }
            }

            // Detonate if any enemy arrow / snowball / fireball hits the decoy!
            AABB hitBox = clone.getBoundingBox().inflate(0.45);
            List<Projectile> incoming = level.getEntitiesOfClass(Projectile.class, hitBox,
                    proj -> proj.isAlive() && (proj.getOwner() == null || !proj.getOwner().getUUID().equals(decoy.ownerId)));
            if (!incoming.isEmpty()) {
                Projectile hitProj = incoming.get(0);
                ServerPlayer shooter = hitProj.getOwner() instanceof ServerPlayer sp ? sp : null;
                hitProj.discard();
                detonateDecoy(decoy, shooter, level, server);
            }
        }
    }

    private InteractionResult launchGravityWell(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        ServerLevel level = player.level();
        UUID ownerId = player.getUUID();
        int wellStacks = Math.max(1, stacksOf(getDuelist(ownerId), RoundsPerk.GRAVITY_WELL));
        Snowball orb = new Snowball(level, player, new ItemStack(Items.DRAGON_BREATH)) {
            private int flightTicks = 0;

            @Override
            public void tick() {
                super.tick();
                if (!this.level().isClientSide() && this.isAlive()) {
                    flightTicks++;
                    ((ServerLevel) this.level()).sendParticles(ParticleTypes.PORTAL,
                            this.getX(), this.getY(), this.getZ(), 4, 0.12, 0.12, 0.12, 0.08);
                    // Auto-bloom mid-air after 22 ticks so you can open a Black Hole right over the void!
                    if (flightTicks >= 22) {
                        spawnGravityWell((ServerLevel) this.level(), this.position(), ownerId, wellStacks);
                        this.discard();
                    }
                }
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide() && this.isAlive()) {
                    if (hitResult instanceof EntityHitResult ehr && ehr.getEntity().getUUID().equals(ownerId)) {
                        return;
                    }
                    spawnGravityWell((ServerLevel) this.level(), hitResult.getLocation(), ownerId, wellStacks);
                    this.discard();
                    return;
                }
                super.onHit(hitResult);
            }
        };
        orb.addTag("rounds_gravity_well_orb");
        orb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.55f, 0.4f);
        level.addFreshEntity(orb);
        SoundHelper.play(player, SoundEvents.ENDER_PEARL_THROW, 0.9f, 0.65f);
        SoundHelper.sendActionBar(player,
                Component.literal("🌀 VORTEX LAUNCHED!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private void spawnGravityWell(ServerLevel level, Vec3 center, UUID ownerId, int stacks) {
        if (state != State.FIGHTING) return;
        int dur = GRAVITY_WELL_DURATION_TICKS + 20 * (Math.max(1, stacks) - 1);
        activeGravityWells.add(new TrackedGravityWell(center, ownerId, dur, stacks));
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y + 0.5, center.z, 35, 0.8, 0.8, 0.8, 0.25);
        level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y + 0.5, center.z, 16, 0.4, 0.4, 0.4, 0.08);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 1.1f, 0.55f);
    }

    private void tickGravityWells(ServerLevel level, MinecraftServer server) {
        if (activeGravityWells.isEmpty()) return;
        Iterator<TrackedGravityWell> it = activeGravityWells.iterator();
        while (it.hasNext()) {
            TrackedGravityWell well = it.next();
            well.ticksRemaining--;
            well.ageTicks++;
            if (well.ticksRemaining <= 0) {
                level.sendParticles(ParticleTypes.PORTAL, well.center.x, well.center.y + 0.5, well.center.z, 22, 0.6, 0.6, 0.6, 0.3);
                level.playSound(null, well.center.x, well.center.y, well.center.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.6f);
                it.remove();
                continue;
            }

            // Swirling black-hole vortex particles!
            double angle = well.ageTicks * 0.45;
            for (int arm = 0; arm < 3; arm++) {
                double a = angle + arm * (Math.PI * 2.0 / 3.0);
                double r = 1.4 + 0.6 * Math.sin(well.ageTicks * 0.25 + arm);
                double px = well.center.x + Math.cos(a) * r;
                double pz = well.center.z + Math.sin(a) * r;
                level.sendParticles(ParticleTypes.PORTAL, px, well.center.y + 0.6, pz, 2, 0.1, 0.15, 0.1, 0.05);
            }
            if (well.ageTicks % 2 == 0) {
                level.sendParticles(ParticleTypes.SQUID_INK, well.center.x, well.center.y + 0.5, well.center.z, 3, 0.25, 0.25, 0.25, 0.02);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, well.center.x, well.center.y + 0.5, well.center.z, 5, 0.35, 0.35, 0.35, 0.12);
            }
            if (well.ageTicks % 15 == 0) {
                level.playSound(null, well.center.x, well.center.y, well.center.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.7f, 0.55f);
            }

            // Pull all enemy duelists within scaled Gravity Well radius inward!
            double radius = GRAVITY_WELL_RADIUS + 1.5 * (well.stacks - 1);
            double pullMult = 1.0 + 0.25 * (well.stacks - 1);
            for (DuelistState d : activeDuelists()) {
                if (d.eliminatedThisPoint || d.phoenixRebirthing || d.uuid.equals(well.ownerId)) continue;
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                if (sp == null || sp.hasDisconnected()) continue;
                Vec3 toCore = well.center.add(0.0, 0.35, 0.0).subtract(sp.position());
                double dist = toCore.length();
                if (dist > 0.35 && dist <= radius) {
                    RoundsPerk.ComputedStats vicStats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                    if (vicStats.knockbackResistance() >= 0.99 || vicStats.noMovement()) {
                        continue; // 100% KB-immune / rooted targets resist the vortex
                    }
                    double strength = (0.12 + 0.08 * (1.0 - dist / radius)) * pullMult * (1.0 - vicStats.knockbackResistance() * 0.65);
                    Vec3 dir = toCore.normalize();
                    double pullY = Math.max(-0.10, Math.min(0.16, dir.y * strength + (sp.onGround() ? 0.045 : 0.0)));
                    Vec3 cur = sp.getDeltaMovement();
                    sp.setDeltaMovement(cur.x * 0.84 + dir.x * strength, cur.y * 0.88 + pullY, cur.z * 0.84 + dir.z * strength);
                    sp.syncVelocity = true;
                    if (sp.connection != null) {
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    }
                    if (well.ageTicks % 10 == 0) {
                        SoundHelper.sendActionBar(sp,
                                Component.literal("🌀 PULLED BY GRAVITY WELL!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    }
                }
            }
        }
    }

    @Override
    public boolean onBeforeBlockBreak(ServerPlayer player, BlockPos pos) {
        if (state != State.FIGHTING || getDuelist(player.getUUID()) == null) {
            return false;
        }
        boolean removed = placedRoundBlocks.remove(pos);
        if (removed && player.level().getBlockState(pos).is(Blocks.ICE)) {
            player.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            SoundHelper.play(player, SoundEvents.GLASS_BREAK, 0.6f, 1.3f);
            return false;
        }
        return removed;
    }

    private void clearPlacedRoundBlocks(ServerLevel level) {
        for (TrackedDemoTnt tracked : activeDemoTnts) {
            if (tracked.entity != null && tracked.entity.isAlive()) {
                tracked.entity.discard();
            }
        }
        activeDemoTnts.clear();
        for (TrackedDecoy decoy : activeDecoys) {
            if (decoy.entity != null && decoy.entity.isAlive()) {
                decoy.entity.discard();
            }
        }
        activeDecoys.clear();
        activeGravityWells.clear();
        bluePortals.clear();
        orangePortals.clear();
        entityPortalCooldownUntil.clear();
        ricochetArrows.clear();
        activeDomains.clear();
        activeForceGrabs.clear();
        activeTimeStop = null;
        activeBlueShells.clear();
        for (TrackedBee tb : activeBees) {
            if (tb.entity() != null && !tb.entity().isRemoved()) {
                tb.entity().discard();
            }
        }
        activeBees.clear();
        activeLandmines.clear();
        if (level != null && !activeCrumbles.isEmpty()) {
            for (TrackedCrumbleBlock cb : activeCrumbles.values()) {
                if (cb.vanished) {
                    level.setBlock(cb.pos, cb.originalState, Block.UPDATE_ALL);
                }
            }
        }
        activeCrumbles.clear();
        if (level != null) {
            for (BlockPos wb : tempWebBlocks.keySet()) {
                if (level.getBlockState(wb).is(Blocks.COBWEB)) {
                    level.setBlock(wb, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        tempWebBlocks.clear();
        clearLavaFires(level);
        pendingThor.clear();
        if (level == null) {
            placedRoundBlocks.clear();
            placedWaterSources.clear();
            brokenArenaBlocks.clear();
            return;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos bp : placedRoundBlocks) {
            if (!level.getBlockState(bp).isAir()) {
                level.setBlock(bp, air, Block.UPDATE_ALL);
            }
        }
        placedRoundBlocks.clear();
        if (!placedWaterSources.isEmpty()) {
            for (BlockPos src : placedWaterSources) {
                if (level.getBlockState(src).is(Blocks.WATER)) {
                    level.setBlock(src, air, Block.UPDATE_ALL);
                }
                for (int dx = -8; dx <= 8; dx++) {
                    for (int dy = -6; dy <= 2; dy++) {
                        for (int dz = -8; dz <= 8; dz++) {
                            BlockPos p = src.offset(dx, dy, dz);
                            BlockState st = level.getBlockState(p);
                            if (st.is(Blocks.WATER) && !st.getFluidState().isSource()) {
                                level.setBlock(p, air, Block.UPDATE_ALL);
                            }
                        }
                    }
                }
            }
            placedWaterSources.clear();
        }
        // Restore every arena block shattered by Demolitionist TNT back to its exact original BlockState!
        if (!brokenArenaBlocks.isEmpty()) {
            for (var entry : brokenArenaBlocks.entrySet()) {
                level.setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_ALL);
            }
            brokenArenaBlocks.clear();
        }
    }

    private InteractionResult activateGhostVeil(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        ItemStack held = player.getItemInHand(hand);
        if (d == null || held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        int ghostStacks = Math.max(1, stacksOf(d, RoundsPerk.GHOST));
        int durTicks = GHOST_DURATION_TICKS + 30 * (ghostStacks - 1);
        int speedAmp = Math.min(3, ghostStacks); // 1x = Speed II, 2x = Speed III, 3x = Speed IV
        d.ghostTicksRemaining = durTicks;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, durTicks, 0, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, durTicks, speedAmp, true, false, true));
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.35, 0.5, 0.35, 0.08);
        SoundHelper.play(player, SoundEvents.PHANTOM_FLAP, 0.9f, 1.35f);
        String durSec = String.format(java.util.Locale.US, "%.2g", durTicks / 20.0);
        SoundHelper.sendActionBar(player,
                Component.literal("👻 GHOST VEIL! (" + durSec + "s Invis + Speed " + romanNumeral(speedAmp + 1) + ")").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private void breakGhostVeil(ServerPlayer attacker, DuelistState d) {
        if (d == null || d.ghostTicksRemaining <= 0) return;
        d.ghostTicksRemaining = 0;
        attacker.removeEffect(MobEffects.INVISIBILITY);
        attacker.setInvisible(false);
        if (!d.activeRandomizerEffects.contains(MobEffects.SPEED)) {
            attacker.removeEffect(MobEffects.SPEED);
        }
        SoundHelper.play(attacker, SoundEvents.PHANTOM_HURT, 0.8f, 1.25f);
        SoundHelper.sendActionBar(attacker, Component.literal("👻 Ghost Veil broken on attack!").withStyle(ChatFormatting.GRAY));
    }

    private InteractionResult launchSwapperOrb(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        ServerLevel level = player.level();
        Snowball orb = new Snowball(level, player, new ItemStack(Items.ENDER_EYE)) {
            @Override
            protected void onHitEntity(EntityHitResult hitResult) {
                if (!this.level().isClientSide() && hitResult.getEntity() instanceof ServerPlayer target) {
                    if (state == State.FIGHTING && !target.getUUID().equals(player.getUUID())
                            && getDuelist(target.getUUID()) != null && getDuelist(player.getUUID()) != null) {
                        swapDuelistPositions(player, target, (ServerLevel) this.level());
                        this.discard();
                        return;
                    }
                }
                super.onHitEntity(hitResult);
            }
        };
        orb.addTag("rounds_swapper_orb");
        orb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.85f, 0.4f);
        level.addFreshEntity(orb);
        SoundHelper.play(player, SoundEvents.ENDER_PEARL_THROW, 0.9f, 1.3f);
        return InteractionResult.SUCCESS;
    }

    public void swapDuelistPositions(ServerPlayer a, ServerPlayer b, ServerLevel level) {
        if (a == null || b == null || level == null) return;
        Vec3 posA = a.position();
        float yawA = a.getYRot();
        float pitchA = a.getXRot();
        Vec3 posB = b.position();
        float yawB = b.getYRot();
        float pitchB = b.getXRot();

        teleport(a, level, posB, yawB, pitchB);
        teleport(b, level, posA, yawA, pitchA);

        level.sendParticles(ParticleTypes.PORTAL, posA.x, posA.y + 1.0, posA.z, 35, 0.4, 0.7, 0.4, 0.2);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, posB.x, posB.y + 1.0, posB.z, 35, 0.4, 0.7, 0.4, 0.2);
        SoundHelper.play(a, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.15f);
        SoundHelper.play(b, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.15f);
        SoundHelper.sendActionBar(a, Component.literal("⇄ SWAPPED POSITIONS!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        SoundHelper.sendActionBar(b, Component.literal("⇄ SWAPPED POSITIONS!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
    }

    private InteractionResult launchRoundsBouncyBall(ServerPlayer player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();
        BouncyBallHelper.launchHandThrown(
                player.level(),
                player,
                target -> target instanceof ServerPlayer sp
                        && !sp.getUUID().equals(player.getUUID())
                        && getDuelist(sp.getUUID()) != null,
                "rounds_bouncy_ball"
        );
        return InteractionResult.SUCCESS;
    }

    private InteractionResult spawnDemolitionistTnt(ServerPlayer player, InteractionHand hand, BlockPos placePos) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        ServerLevel level = player.level();
        Vec3 pos;
        Vec3 vel;
        if (placePos != null) {
            pos = Vec3.atBottomCenterOf(placePos).add(0.0, 0.05, 0.0);
            vel = new Vec3(0.0, 0.14, 0.0);
        } else {
            Vec3 look = player.getLookAngle().normalize();
            pos = player.getEyePosition().add(look.scale(0.8));
            vel = look.scale(0.65).add(0.0, 0.18, 0.0);
        }
        PrimedTnt tnt = new PrimedTnt(level, pos.x, pos.y, pos.z, player);
        tnt.setFuse(200); // Managed directly by activeDemoTnts so we control exact block destruction & restoration!
        tnt.setDeltaMovement(vel);
        tnt.addTag("rounds_demo_tnt");
        level.addFreshEntity(tnt);
        activeDemoTnts.add(new TrackedDemoTnt(tnt, player.getUUID(), DEMO_TNT_FUSE_TICKS));
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0f, 1.15f);
        return InteractionResult.SUCCESS;
    }

    /**
     * Detonates a <b>Demolitionist</b> Instant-TNT charge: breaks <b>ALL</b> blocks in a 3.8-block blast
     * sphere (saving original {@link BlockState}s for seamless restoration between points!) and deals
     * heavy blast damage &amp; knockback!
     */
    public void detonateDemolitionistTnt(ServerLevel level, Vec3 impact, UUID ownerId) {
        if (level == null || impact == null) return;
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 45, 1.0, 1.0, 1.0, 0.18);
        level.sendParticles(ParticleTypes.LAVA, impact.x, impact.y, impact.z, 22, 0.9, 0.9, 0.9, 0.14);
        level.sendParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z, 28, 0.8, 0.8, 0.8, 0.22);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.15f, 0.95f);

        int maxBreakY = (builtArena != null)
                ? builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2
                : (int) Math.floor(impact.y) + 5;
        double blockRadius = 3.8;
        int rCeil = (int) Math.ceil(blockRadius);
        BlockPos center = BlockPos.containing(impact);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -rCeil; dx <= rCeil; dx++) {
            for (int dy = -rCeil; dy <= rCeil; dy++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    if (dx * dx + dy * dy + dz * dz > blockRadius * blockRadius) continue;
                    BlockPos bp = center.offset(dx, dy, dz);
                    if (bp.getY() >= maxBreakY) continue;
                    BlockState st = level.getBlockState(bp);
                    if (st.isAir() || st.is(Blocks.BEDROCK) || st.is(Blocks.BARRIER)) continue;
                    if (!placedRoundBlocks.remove(bp)) {
                        brokenArenaBlocks.putIfAbsent(bp.immutable(), st);
                    }
                    level.setBlock(bp, air, Block.UPDATE_ALL);
                }
            }
        }

        double entityRadius = 5.0;
        AABB box = new AABB(impact.x - entityRadius, impact.y - entityRadius, impact.z - entityRadius,
                impact.x + entityRadius, impact.y + entityRadius, impact.z + entityRadius);
        ServerPlayer owner = (ownerId != null && level.getServer() != null)
                ? level.getServer().getPlayerList().getPlayer(ownerId)
                : null;
        for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            DuelistState tState = getDuelist(target.getUUID());
            if (tState == null || tState.eliminatedThisPoint || target.isSpectator() || state != State.FIGHTING) continue;
            double dist = target.position().distanceTo(impact);
            if (dist > entityRadius) continue;
            float dmg = (float) Math.max(1.5, 11.0 * (1.0 - (dist / (entityRadius + 0.8))));
            DamageSource src = (owner != null)
                    ? level.damageSources().explosion(owner, owner)
                    : level.damageSources().explosion(null, null);
            target.hurtServer(level, src, dmg);
            if (state == State.FIGHTING && !tState.eliminatedThisPoint && !target.isSpectator()) {
                FireballRules.applyFireballKnockback(target, impact, entityRadius, 1.55, 0.95);
            }
        }
    }

    private InteractionResult launchRoundsFireball(ServerPlayer player, InteractionHand hand) {
        ServerLevel level = player.level();
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !held.is(Items.FIRE_CHARGE)) {
            return InteractionResult.PASS;
        }
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.1));
        LargeFireball fireball = new LargeFireball(level, player, look.scale(0.1), 0) {
            @Override
            protected boolean canHitEntity(Entity target) {
                if (target.isSpectator()) return false;
                if (target == player && this.tickCount <= 3) return false;
                return super.canHitEntity(target);
            }

            @Override
            protected void onHitEntity(EntityHitResult entityHitResult) {
                // Handled in onHit below
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    if (hitResult instanceof EntityHitResult ehr && (ehr.getEntity().isSpectator() || (ehr.getEntity() == player && this.tickCount <= 3))) {
                        return;
                    }
                    detonateRoundsFireball((ServerLevel) this.level(), this.position(), player);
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

    private void detonateRoundsFireball(ServerLevel level, Vec3 impact, ServerPlayer shooter) {
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 22, 0.7, 0.7, 0.7, 0.14);
        level.sendParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z, 16, 0.5, 0.5, 0.5, 0.16);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0f, 1.1f);

        // Break ONLY player-placed wool blocks within 3.2 blocks (never griefs the 6 arenas!)
        Iterator<BlockPos> it = placedRoundBlocks.iterator();
        while (it.hasNext()) {
            BlockPos bp = it.next();
            if (Vec3.atCenterOf(bp).distanceToSqr(impact) <= 3.2 * 3.2) {
                level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                it.remove();
            }
        }

        double radius = 3.6;
        AABB box = new AABB(impact.x - radius, impact.y - radius, impact.z - radius,
                impact.x + radius, impact.y + radius, impact.z + radius);
        for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            DuelistState tState = getDuelist(target.getUUID());
            if (tState == null || tState.eliminatedThisPoint || target.isSpectator() || state != State.FIGHTING) continue;
            double dist = target.position().distanceTo(impact);
            if (dist > radius) continue;
            float dmg = target.getUUID().equals(shooter.getUUID()) ? 2.0f : (float) (5.5 * (1.0 - (dist / (radius + 1.0))));
            target.hurtServer(level, level.damageSources().explosion(shooter, shooter), Math.max(1.0f, dmg));
            if (state == State.FIGHTING && !tState.eliminatedThisPoint && !target.isSpectator()) {
                FireballRules.applyFireballKnockback(target, impact, radius, 1.40, 0.92);
            }
        }
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join ROUNDS first (/play rounds)!").withStyle(ChatFormatting.RED));
            return;
        }
        if (state != State.LOBBY) {
            player.sendSystemMessage(Component.literal("Match is already in progress!").withStyle(ChatFormatting.YELLOW));
            return;
        }
        RoundsConfigMenu.open(player, this);
    }

    public void broadcastSettingsChanged(ServerPlayer editor, MinecraftServer server) {
        broadcast(server, Component.literal("⚙ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(editor.getName().getString()).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" updated ROUNDS: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("FT" + settings.getRoundsToWin()
                        + " • " + settings.getPointsPerRound() + " pts/rd"
                        + " • " + settings.getPerksPerDraft() + " perk(s)/draft"
                        + " • " + settings.getCardsOffered() + " cards"
                        + " • " + settings.getPerkStrengthPercent() + "% str"
                        + " • " + settings.getDraftMode().getDisplayName()
                        + " • Timer " + settings.getDraftTimerLabel()
                        + (settings.isOpeningPerk() ? " • Opening Perk" : ""))
                        .withStyle(ChatFormatting.YELLOW)));
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        if (state != State.LOBBY || participants.isEmpty()) {
            return false;
        }
        ServerLevel level = resolveLevel(server);
        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            return false;
        }

        // Put starter as Duelist A if possible, next player as Duelist B
        List<ServerPlayer> ordered = new ArrayList<>();
        if (starter != null && online.contains(starter)) {
            ordered.add(starter);
        }
        for (ServerPlayer sp : online) {
            if (!ordered.contains(sp)) {
                ordered.add(sp);
            }
        }

        duelists.clear();
        for (int i = 0; i < ordered.size(); i++) {
            ServerPlayer sp = ordered.get(i);
            duelists.add(new DuelistState(sp.getUUID(), sp.getName().getString(), i));
        }
        soloPractice = duelists.size() <= 1;

        currentRoundNumber = 1;
        openingDraftPending = settings.isOpeningPerk();
        pendingRoundWinnerId = null;
        activeTitanId = null;
        pendingHunterTeamRoundWin = false;
        mapBag.clear();
        switchRoundMap(level, server, false);

        String matchup;
        if (soloPractice) {
            matchup = duelists.get(0).name + " (Solo Practice)";
        } else if (duelists.size() == 2) {
            matchup = duelists.get(0).name + " vs " + duelists.get(1).name;
        } else {
            matchup = duelists.size() + "-Player FFA (" + duelists.stream().map(d -> d.name).collect(java.util.stream.Collectors.joining(", ")) + ")";
        }
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_GRAY));
        broadcast(server, Component.literal("⚔ ROUNDS MATCH STARTED! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(matchup).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        broadcast(server, Component.literal("First to " + settings.getRoundsToWin() + " rounds • "
                + settings.getPointsPerRound() + " pts/round • "
                + (duelists.size() > 2 ? "All Losers Draft • Larger FFA Arenas!" : settings.getDraftMode().getDisplayName() + " • Random Map Every Round!"))
                .withStyle(ChatFormatting.GRAY));
        broadcast(server, Component.literal("🗺 Round 1 Arena: ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(currentMap.getDisplayName()).withStyle(currentMap.getColor(), ChatFormatting.BOLD))
                .append(Component.literal(" [" + currentMap.getStyleBadge() + "]").withStyle(ChatFormatting.GRAY)));
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_GRAY));

        if (openingDraftPending) {
            openingDraftPending = false;
            beginDraftPhase(server, true, null);
        } else {
            beginPointCountdown(server);
        }
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    private static ItemStack createOpenCardsBook() {
        ItemStack book = HubItems.tagged(
                Items.ENCHANTED_BOOK,
                ITEM_OPEN_CARDS,
                Component.literal("✦ Open Perk Cards").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true))
                        .append(Component.literal(" (Right Click)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))),
                List.of(Component.literal("Right-click to open your Perk Card draft screen anytime!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)))
        );
        return book;
    }

    /**
     * Enters the mouse-unlocked Perk Card Draft phase.
     *
     * @param isOpening     true for the pre-Round-1 Opening Perk draft (all players always draft)
     * @param roundWinnerId UUID of the round winner (in {@code LOSER_ONLY} mode, EVERY fighter except
     *                      {@code roundWinnerId} drafts Upgrade Cards — all losers get perks!)
     */
    private void beginDraftPhase(MinecraftServer server, boolean isOpening, UUID roundWinnerId) {
        state = State.DRAFTING;
        currentDraftIsOpening = isOpening;
        draftMaxTicks = settings.getDraftSeconds() > 0 ? settings.getDraftSeconds() * 20 : 0;
        phaseTicksRemaining = draftMaxTicks;
        draftTicksElapsed = 0;

        ServerLevel level = resolveLevel(server);
        clearPlacedRoundBlocks(level);
        boolean everyoneDrafts = isOpening || settings.getDraftMode() == RoundsSettings.DraftMode.BOTH_PLAYERS || soloPractice;

        List<RoundsPerk> activePool = RoundsPerk.getActivePerks(duelists.size() >= 3);
        if (activePool.isEmpty()) {
            beginPointCountdown(server);
            return;
        }

        boolean huntersWonRound = pendingHunterTeamRoundWin && isTitanModeActive();
        pendingHunterTeamRoundWin = false;
        for (DuelistState d : activeDuelists()) {
            // In LOSER_ONLY mode, EVERY loser drafts (or ONLY the Titan if the allied Hunter team won the round!)
            boolean drafts;
            if (everyoneDrafts) {
                drafts = true;
            } else if (huntersWonRound) {
                drafts = d.uuid.equals(activeTitanId);
            } else {
                drafts = (roundWinnerId == null || !roundWinnerId.equals(d.uuid));
            }
            d.picksRemaining = drafts ? settings.getPerksPerDraft() : 0;
            d.currentOffer = drafts ? rollOfferFor(d) : List.of();
            d.removingUpgradeMode = false;
            d.removalOptions = List.of();

            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                sharedStates.prepareClean(sp, GameType.ADVENTURE);
                teleportDuelistToSpawn(sp, d, level);
                if (drafts) {
                    sp.getInventory().setItem(0, createOpenCardsBook());
                    sp.containerMenu.broadcastChanges();
                    sendCardOfferTo(sp, d, isOpening);
                    sendChatCardFallback(sp, d);
                } else {
                    sendCloseCardScreen(sp);
                    String waitMsg = duelists.size() > 2
                            ? "⏳ Round winner! Waiting for the other fighters to pick their comeback Upgrades..."
                            : "⏳ Round winner! Waiting for your opponent to pick their comeback Upgrade...";
                    sp.sendSystemMessage(Component.literal(waitMsg).withStyle(ChatFormatting.GRAY));
                }
            }
        }

        if (allPicksDone()) {
            beginPointCountdown(server);
            return;
        }

        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private static RoundsCardOfferPayload.CardEntry buildAlwaysRemoveCard(boolean hasOwnedUpgrades) {
        return new RoundsCardOfferPayload.CardEntry(
                CARD_ID_REMOVE_UPGRADE,
                "Remove Upgrade",
                "ALWAYS AVAILABLE",
                0xFFF43F5E,
                "minecraft:barrier",
                "Shed an unwanted upgrade or curse",
                hasOwnedUpgrades
                        ? List.of("Pick any owned upgrade to remove", "Removes 1 stack from your build")
                        : List.of("Unlocks once you own an upgrade"),
                hasOwnedUpgrades
                        ? List.of("Uses this draft pick")
                        : List.of("You have 0 upgrades to remove yet"),
                false
        );
    }

    private static RoundsCardOfferPayload.CardEntry buildBackToDraftCard() {
        return new RoundsCardOfferPayload.CardEntry(
                CARD_ID_BACK_TO_DRAFT,
                "Back to Draft",
                "CANCEL",
                0xFF38BDF8,
                "minecraft:arrow",
                "Return to your offered upgrade cards",
                List.of("Keep this draft pick", "Returns to the same cards"),
                List.of(),
                false
        );
    }

    private RoundsCardOfferPayload.CardEntry buildRemovalTargetCard(RoundsPerk perk, int count) {
        RoundsCardOfferPayload.CardEntry base = perk.toCardEntry(settings.getPerkStrengthPercent());
        String ribbon = count > 1 ? ("REMOVE 1 (OWNED x" + count + ")") : "REMOVE UPGRADE";
        return new RoundsCardOfferPayload.CardEntry(
                CARD_ID_REMOVE_TARGET_PREFIX + perk.getId(),
                base.name(),
                ribbon,
                0xFFEF4444,
                base.itemId(),
                base.tagline(),
                base.buffs(),
                base.tradeoffs(),
                false
        );
    }

    private void sendCardOfferTo(ServerPlayer player, DuelistState d, boolean isOpening) {
        if (player == null || d == null) return;
        if (!d.removingUpgradeMode && d.currentOffer.isEmpty()) return;
        if (!ServerPlayNetworking.canSend(player, RoundsCardOfferPayload.TYPE)) {
            return;
        }
        int remSec = draftMaxTicks > 0 ? Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0)) : 0;
        int maxSec = draftMaxTicks > 0 ? Math.max(1, draftMaxTicks / 20) : 0;
        String oppLabel;
        List<String> oppBadges;
        if (duelists.size() <= 1) {
            oppLabel = "Solo Practice";
            oppBadges = List.of();
        } else if (duelists.size() == 2) {
            DuelistState opp = getOpponent(d.uuid);
            oppLabel = opp != null ? opp.name : "Opponent";
            oppBadges = opp != null ? opp.formatPerkBadges() : List.of();
        } else {
            oppLabel = "Opponents (" + (duelists.size() - 1) + ")";
            List<String> combined = new ArrayList<>();
            for (DuelistState other : duelists) {
                if (other == d) continue;
                List<String> ob = other.formatPerkBadges();
                if (!ob.isEmpty()) {
                    combined.add(other.name + ": " + String.join(", ", ob));
                }
            }
            oppBadges = List.copyOf(combined);
        }

        String header;
        String subtitle;
        List<RoundsCardOfferPayload.CardEntry> entries = new ArrayList<>();
        if (d.removingUpgradeMode && !d.removalOptions.isEmpty()) {
            header = "REMOVE AN UPGRADE • ROUND " + currentRoundNumber;
            subtitle = "Click any owned upgrade below to remove 1 stack (or click Back to cancel)";
            for (RoundsPerk owned : d.removalOptions) {
                if (owned == null) continue;
                int count = d.pickedPerks.getOrDefault(owned, 1);
                entries.add(buildRemovalTargetCard(owned, count));
            }
            entries.add(buildBackToDraftCard());
        } else {
            d.removingUpgradeMode = false;
            d.removalOptions = List.of();
            if (d.currentOffer.isEmpty()) {
                return;
            }
            for (RoundsPerk p : d.currentOffer) {
                if (p != null) {
                    entries.add(p.toCardEntry(settings.getPerkStrengthPercent()));
                }
            }
            entries.add(buildAlwaysRemoveCard(d.totalPerkCount() > 0));
            header = isOpening
                    ? "OPENING UPGRADE DRAFT • ROUND 1"
                    : "CHOOSE AN UPGRADE • ROUND " + currentRoundNumber;
            subtitle = d.picksRemaining > 1
                    ? "Pick " + d.picksRemaining + " cards • Click a card or press 1-" + entries.size() + " (" + settings.getPerkStrengthPercent() + "% Strength)"
                    : "Click any card (or press 1-" + entries.size() + ") • " + currentMap.getDisplayName();
        }

        try {
            ServerPlayNetworking.send(player, new RoundsCardOfferPayload(
                    true,
                    header,
                    subtitle,
                    remSec,
                    maxSec,
                    entries,
                    d.formatPerkBadges(),
                    oppLabel,
                    oppBadges,
                    d.rerollsRemaining
            ));
        } catch (Exception e) {
            FinlandiaMod.LOGGER.error("Failed to send ROUNDS card offer to {}", player.getGameProfile().name(), e);
        }
    }

    private void sendCloseCardScreen(ServerPlayer player) {
        if (player == null) return;
        if (ServerPlayNetworking.canSend(player, RoundsCardOfferPayload.TYPE)) {
            try {
                ServerPlayNetworking.send(player, RoundsCardOfferPayload.closePacket());
            } catch (Exception e) {
                FinlandiaMod.LOGGER.error("Failed to send ROUNDS card close packet to {}", player.getGameProfile().name(), e);
            }
        }
    }

    private void sendChatCardFallback(ServerPlayer player, DuelistState d) {
        if (d.removingUpgradeMode && !d.removalOptions.isEmpty()) {
            int maxSlot = d.removalOptions.size() + 1;
            player.sendSystemMessage(Component.literal("✕ Remove an Upgrade (or /rounds pick <1-" + maxSlot + ">):")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            for (int i = 0; i < d.removalOptions.size(); i++) {
                RoundsPerk p = d.removalOptions.get(i);
                int cnt = d.pickedPerks.getOrDefault(p, 1);
                player.sendSystemMessage(Component.literal("  [" + (i + 1) + "] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(Component.literal(p.getDisplayName() + (cnt > 1 ? " (x" + cnt + ")" : ""))
                                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
            }
            player.sendSystemMessage(Component.literal("  [" + maxSlot + "] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("← Back to Draft").withStyle(ChatFormatting.GRAY)));
            return;
        }
        int totalSlots = d.currentOffer.size() + 1;
        player.sendSystemMessage(Component.literal("✦ Choose an Upgrade (or /rounds pick <1-" + totalSlots + ">):")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < d.currentOffer.size(); i++) {
            RoundsPerk p = d.currentOffer.get(i);
            Component prefix = p.isSuperRare()
                    ? Component.literal("✦ SUPER RARE ✦ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    : Component.literal("");
            player.sendSystemMessage(Component.literal("  [" + (i + 1) + "] ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                    .append(prefix)
                    .append(Component.literal(p.getDisplayName())
                            .withStyle(p.isSuperRare() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE, ChatFormatting.BOLD))
                    .append(Component.literal(" — " + p.getTagline()).withStyle(ChatFormatting.GRAY)));
        }
        player.sendSystemMessage(Component.literal("  [" + totalSlots + "] ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("Remove Upgrade").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal(" — Shed an unwanted upgrade or curse").withStyle(ChatFormatting.GRAY)));
        if (d.rerollsRemaining > 0) {
            player.sendSystemMessage(Component.literal("  [R] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("🎲 Reroll All Cards").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" — " + d.rerollsRemaining + " left this match (/rounds reroll)").withStyle(ChatFormatting.GRAY)));
        }
    }

    /**
     * Uses the player's once-per-match Reroll to replace all offered perk cards with a fresh set.
     */
    public boolean handleCardReroll(ServerPlayer player) {
        if (player == null || state != State.DRAFTING) {
            return false;
        }
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.picksRemaining <= 0 || d.removingUpgradeMode || d.currentOffer.isEmpty()) {
            return false;
        }
        if (d.rerollsRemaining <= 0) {
            SoundHelper.sendActionBar(player,
                    Component.literal("🎲 You already used your 1 free Reroll this match!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            return false;
        }

        List<RoundsPerk> previous = d.currentOffer;
        List<RoundsPerk> fresh = rollOfferFor(d);
        for (int attempt = 0; attempt < 8; attempt++) {
            boolean anyOverlap = false;
            for (RoundsPerk p : fresh) {
                if (previous.contains(p)) {
                    anyOverlap = true;
                    break;
                }
            }
            if (!anyOverlap) {
                break;
            }
            fresh = rollOfferFor(d);
        }

        d.rerollsRemaining--;
        d.currentOffer = fresh;
        SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, 1.45f);
        SoundHelper.sendActionBar(player,
                Component.literal("🎲 Rerolled all upgrade cards! (0 rerolls left this match)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        sendCardOfferTo(player, d, currentDraftIsOpening);
        sendChatCardFallback(player, d);
        return true;
    }

    /**
     * Handles a card pick from either the mouse-unlocked client {@code RoundsCardScreen}
     * ({@code RoundsCardPickPayload}) or the {@code /rounds pick <1..N>} command.
     */
    public boolean handleCardPick(ServerPlayer player, int cardIndex) {
        if (cardIndex == RoundsCardPickPayload.ACTION_REROLL) {
            return handleCardReroll(player);
        }
        if (player == null || state != State.DRAFTING) {
            return false;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return false;
        }
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.picksRemaining <= 0) {
            return false;
        }
        if (!d.removingUpgradeMode && d.currentOffer.isEmpty()) {
            return false;
        }

        try {
            // Sub-flow: choosing WHICH owned upgrade to remove (or clicking Back to cancel)
            if (d.removingUpgradeMode) {
                if (cardIndex == d.removalOptions.size()) {
                    d.removingUpgradeMode = false;
                    d.removalOptions = List.of();
                    sendCardOfferTo(player, d, currentDraftIsOpening);
                    sendChatCardFallback(player, d);
                    return true;
                }
                if (cardIndex < 0 || cardIndex >= d.removalOptions.size()) {
                    return false;
                }
                RoundsPerk target = d.removalOptions.get(cardIndex);
                applyPerkRemoval(player, d, target, server);
                return true;
            }

            // Always-available "Remove Upgrade" card at slot d.currentOffer.size()!
            if (cardIndex == d.currentOffer.size()) {
                List<RoundsPerk> owned = new ArrayList<>();
                for (var e : d.pickedPerks.entrySet()) {
                    if (e.getValue() > 0) {
                        owned.add(e.getKey());
                    }
                }
                if (owned.isEmpty()) {
                    player.sendSystemMessage(Component.literal("You don't have any upgrades to remove yet — pick an upgrade card instead!")
                            .withStyle(ChatFormatting.RED));
                    SoundHelper.sendActionBar(player,
                            Component.literal("No upgrades to remove yet!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    return false;
                }
                d.removingUpgradeMode = true;
                d.removalOptions = List.copyOf(owned);
                sendCardOfferTo(player, d, currentDraftIsOpening);
                sendChatCardFallback(player, d);
                return true;
            }

            if (cardIndex < 0 || cardIndex >= d.currentOffer.size()) {
                return false;
            }

            RoundsPerk chosen = d.currentOffer.get(cardIndex);
            applyPerkSelection(player, d, chosen, server, false);
            return true;
        } catch (Exception e) {
            FinlandiaMod.LOGGER.error("Error handling ROUNDS card pick {} for {}", cardIndex, d.name, e);
            d.removingUpgradeMode = false;
            d.removalOptions = List.of();
            if (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                sendCardOfferTo(player, d, currentDraftIsOpening);
            }
            return false;
        }
    }

    /**
     * Test/audit helper that replaces a duelist's current offer with deterministic cards
     * so live server audits can test specific cards (like double TANK or Armor Forge).
     */
    public void setCurrentOfferForTest(UUID playerId, List<RoundsPerk> offer) {
        DuelistState d = getDuelist(playerId);
        if (d != null && offer != null && !offer.isEmpty()) {
            d.currentOffer = List.copyOf(offer);
            d.removingUpgradeMode = false;
            d.removalOptions = List.of();
            if (d.picksRemaining <= 0) {
                d.picksRemaining = 1;
            }
        }
    }

    private void applyPerkRemoval(ServerPlayer player, DuelistState d, RoundsPerk target, MinecraftServer server) {
        if (!d.removePerk(target)) {
            d.removingUpgradeMode = false;
            d.removalOptions = List.of();
            if (player != null) {
                sendCardOfferTo(player, d, currentDraftIsOpening);
            }
            return;
        }
        d.removingUpgradeMode = false;
        d.removalOptions = List.of();
        d.picksRemaining = Math.max(0, d.picksRemaining - 1);
        int remainingStacks = d.pickedPerks.getOrDefault(target, 0);
        if (target == RoundsPerk.TITAN && remainingStacks <= 0 && d.uuid.equals(activeTitanId)) {
            activeTitanId = null;
            pendingHunterTeamRoundWin = false;
            broadcast(server, Component.literal("☠ " + d.name + " surrendered TITAN power — normal FFA battle resumes!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        Component removeMsg = Component.literal("✕ ")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                .append(Component.literal(" removed ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(target.getDisplayName() + (remainingStacks > 0 ? " (now x" + remainingStacks + ")" : ""))
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GRAY));
        broadcast(server, removeMsg);

        if (player != null) {
            SoundHelper.play(player, SoundEvents.GRINDSTONE_USE, 0.9f, 1.15f);
        }

        if (d.picksRemaining > 0) {
            d.currentOffer = rollOfferFor(d);
            if (player != null) {
                sendCardOfferTo(player, d, false);
                sendChatCardFallback(player, d);
            }
        } else {
            d.currentOffer = List.of();
            if (player != null) {
                sendCloseCardScreen(player);
            }
        }

        // Refresh other drafting players' screens immediately so they see the updated build live!
        for (DuelistState other : activeDuelists()) {
            if (other != d && other.picksRemaining > 0 && !other.currentOffer.isEmpty()) {
                ServerPlayer otherSp = server.getPlayerList().getPlayer(other.uuid);
                if (otherSp != null) {
                    sendCardOfferTo(otherSp, other, false);
                }
            }
        }

        if (allPicksDone()) {
            beginPointCountdown(server);
        } else {
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void applyPerkSelection(ServerPlayer player, DuelistState d, RoundsPerk chosen, MinecraftServer server, boolean autoPicked) {
        d.removingUpgradeMode = false;
        d.removalOptions = List.of();
        RoundsPerk pickedCard = chosen;
        String via = null;
        if (pickedCard.isInstantCard()) {
            CardGrant grant = resolveInstantCard(d, pickedCard);
            chosen = grant.perk();
            via = grant.via();
        }
        d.recordPerk(chosen);
        d.picksRemaining = Math.max(0, d.picksRemaining - 1);
        int stackCount = d.pickedPerks.getOrDefault(chosen, 1);

        notifyInstantGrant(player, d, pickedCard, chosen, via, stackCount);

        boolean isTitanAwakening = (chosen == RoundsPerk.TITAN && activeTitanId == null && duelists.size() >= 3);
        if (isTitanAwakening) {
            activeTitanId = d.uuid;
            // Ensure no other player still has TITAN sitting in their open draft offer!
            for (DuelistState other : activeDuelists()) {
                if (other != d && other.currentOffer.contains(RoundsPerk.TITAN)) {
                    other.currentOffer = rollOfferFor(other);
                }
            }
            int oppCount = getTitanOpponentCount();
            RoundsPerk.TitanScaling ts = RoundsPerk.computeTitanScaling(oppCount);
            broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_RED));
            broadcast(server, Component.literal("☠ A TITAN HAS AWAKENED! ☠ ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                    .append(Component.literal(d.name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" vs. ALL " + oppCount + " HUNTERS!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
            broadcast(server, Component.literal("All other players are now ALLIED HUNTERS (friendly fire OFF)! Take down the "
                    + (int) Math.round(ts.maxHealth() / 2.0) + " ❤ TITAN together!")
                    .withStyle(ChatFormatting.YELLOW));
            broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_RED));
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                SoundHelper.sendTitle(sp,
                        Component.literal("☠ TITAN AWAKENED! ☠").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Component.literal(d.name + " vs. EVERYONE! Hunters, unite!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        8, 70, 15);
                SoundHelper.play(sp, SoundEvents.WITHER_SPAWN, 0.7f, 0.75f);
                SoundHelper.play(sp, SoundEvents.ENDER_DRAGON_GROWL, 0.65f, 0.85f);
            }
            // If dedicated Titan-only maps exist, immediately switch onto one!
            if (!RoundsMap.getTitanMaps().isEmpty() && !currentMap.isTitanOnly()) {
                ServerLevel lvl = resolveLevel(server);
                switchRoundMap(lvl, server, true);
                for (DuelistState du : activeDuelists()) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(du.uuid);
                    if (sp != null) {
                        teleportDuelistToSpawn(sp, du, lvl);
                    }
                }
            }
        }

        boolean isSuperRare = chosen.isSuperRare();
        Component pickMsg = Component.literal(chosen == RoundsPerk.TITAN ? "☠ ULTRA RARE ☠ " : (isSuperRare ? "✦ SUPER RARE ✦ " : "✦ "))
                .withStyle(chosen == RoundsPerk.TITAN ? ChatFormatting.DARK_RED : ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                .append(Component.literal(autoPicked ? " auto-picked " : " picked ").withStyle(ChatFormatting.GRAY))
                .append(pickedCard != chosen
                        ? Component.literal(pickedCard.getDisplayName() + " → ").withStyle(ChatFormatting.LIGHT_PURPLE)
                        : Component.literal(""))
                .append(Component.literal(chosen.getDisplayName() + (stackCount > 1 ? " (x" + stackCount + ")" : ""))
                        .withStyle(isSuperRare ? ChatFormatting.RED : ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GOLD));
        broadcast(server, pickMsg);

        if (isSuperRare && !isTitanAwakening) {
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.75f, 1.1f);
            }
        } else if (!isTitanAwakening && player != null) {
            SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.35f);
        }

        if (d.picksRemaining > 0) {
            d.currentOffer = rollOfferFor(d);
            if (player != null) {
                sendCardOfferTo(player, d, false);
                sendChatCardFallback(player, d);
            }
        } else {
            d.currentOffer = List.of();
            if (player != null) {
                sendCloseCardScreen(player);
            }
        }

        // Refresh other drafting players' screens immediately so they see the newly picked card live!
        for (DuelistState other : activeDuelists()) {
            if (other != d && other.picksRemaining > 0 && !other.currentOffer.isEmpty()) {
                ServerPlayer otherSp = server.getPlayerList().getPlayer(other.uuid);
                if (otherSp != null) {
                    sendCardOfferTo(otherSp, other, false);
                }
            }
        }

        if (allPicksDone()) {
            beginPointCountdown(server);
        } else {
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private List<RoundsPerk> rollOfferFor(DuelistState d) {
        boolean isFfa = duelists.size() >= 3;
        boolean allowTitan = isFfa && activeTitanId == null;
        return RoundsPerk.rollDistinctCards(
                settings.getCardsOffered(),
                rng,
                isFfa,
                d.totalPerkCount() > 0,
                allowTitan
        );
    }

    public List<RoundsPerk> randomizePool(DuelistState d) {
        List<RoundsPerk> pool = RoundsPerk.getRegularActivePerks(duelists.size() >= 3);
        pool.remove(RoundsPerk.RANDOMIZE);
        if (d.totalPerkCount() <= 0) {
            pool.remove(RoundsPerk.DUPLICATE);
        }
        return pool;
    }

    private RoundsPerk pickToDuplicate(DuelistState d) {
        List<RoundsPerk> owned = new ArrayList<>();
        for (var entry : d.pickedPerks.entrySet()) {
            if (entry.getValue() > 0 && !entry.getKey().isInstantCard() && entry.getKey() != RoundsPerk.TITAN) {
                owned.add(entry.getKey());
            }
        }
        return owned.isEmpty() ? null : owned.get(rng.nextInt(owned.size()));
    }

    private CardGrant resolveInstantCard(DuelistState d, RoundsPerk card) {
        if (card == RoundsPerk.RANDOMIZE) {
            if (duelists.size() >= 3 && activeTitanId == null && rng.nextDouble() < RoundsPerk.TITAN_ULTRA_RARE_SLOT_CHANCE) {
                return new CardGrant(RoundsPerk.TITAN, "Randomize");
            }
            List<RoundsPerk> superRare = new ArrayList<>(RoundsPerk.getSuperRarePerks(false));
            if (!superRare.isEmpty() && rng.nextDouble() < RoundsPerk.SUPER_RARE_SLOT_CHANCE) {
                return new CardGrant(superRare.get(rng.nextInt(superRare.size())), "Randomize");
            }
            List<RoundsPerk> pool = randomizePool(d);
            if (pool.isEmpty()) {
                return new CardGrant(RoundsPerk.SHARPENED_SWORDS, "Randomize");
            }
            RoundsPerk rolled = pool.get(rng.nextInt(pool.size()));
            if (rolled != RoundsPerk.DUPLICATE) {
                return new CardGrant(rolled, "Randomize");
            }
            card = RoundsPerk.DUPLICATE;
        }
        RoundsPerk dup = pickToDuplicate(d);
        if (dup != null) {
            return new CardGrant(dup, "Duplicate");
        }
        List<RoundsPerk> fallback = randomizePool(d);
        fallback.remove(RoundsPerk.DUPLICATE);
        if (fallback.isEmpty()) {
            return new CardGrant(RoundsPerk.SHARPENED_SWORDS, "Duplicate (nothing to copy, random card instead)");
        }
        return new CardGrant(
                fallback.get(rng.nextInt(fallback.size())),
                "Duplicate (nothing to copy, random card instead)"
        );
    }

    private void notifyInstantGrant(
            ServerPlayer player,
            DuelistState d,
            RoundsPerk pickedCard,
            RoundsPerk granted,
            String via,
            int stackCount
    ) {
        if (!pickedCard.isInstantCard()) return;
        String suffix = stackCount > 1 ? " (x" + stackCount + ")" : "";
        String notice = (pickedCard == RoundsPerk.RANDOMIZE ? "🎲 Randomize gave you: " : "➕ Duplicate copied: ")
                + granted.getDisplayName() + suffix;
        if (via != null && via.startsWith("Duplicate")) {
            if (pickedCard == RoundsPerk.RANDOMIZE) {
                notice = "🎲 Randomize → Duplicate copied: " + granted.getDisplayName() + " (x" + stackCount + ")";
            } else if (via.length() > "Duplicate".length()) {
                notice = "➕ Duplicate had nothing to copy — gave you: " + granted.getDisplayName();
            }
        }
        d.lastGrantNotice = notice;
        if (player != null) {
            player.sendSystemMessage(Component.literal(notice).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            SoundHelper.sendActionBar(player, Component.literal(notice).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
    }

    private boolean allPicksDone() {
        for (DuelistState d : activeDuelists()) {
            if (d.picksRemaining > 0) return false;
        }
        return true;
    }

    private void beginPointCountdown(MinecraftServer server) {
        state = State.POINT_COUNTDOWN;
        phaseTicksRemaining = POINT_COUNTDOWN_TICKS;

        ServerLevel level = resolveLevel(server);
        launchController.clearAll(server);
        activeSmokeClouds.clear();
        clearPlacedRoundBlocks(level);
        RoundsArenaBuilder.clearArenaEntities(level, builtArena);

        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                sendCloseCardScreen(sp);
                equipDuelistForPoint(sp, d, level);
                teleportDuelistToSpawn(sp, d, level);
                d.lastTrackedPos = sp.position();
                syncPlayerAttributesAndDimensions(sp, server);
                if (has(d, RoundsPerk.TIME_BOMB)) {
                    pushTimeBombBar(sp, d);
                } else {
                    pushLastBreathBar(sp, d);
                }
            }
        }

        broadcastScoreTitle(server, "ROUND " + currentRoundNumber, currentMap.getDisplayName() + " • Get Ready!");
        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    /**
     * Forces server hitbox/eye-height dimension refresh and explicitly broadcasts all syncable
     * attributes (especially {@link Attributes#SCALE} &amp; {@link Attributes#MAX_HEALTH}) to every
     * online ROUNDS participant so body size &amp; hitboxes ALWAYS update reliably on both clients!
     */
    private void syncPlayerAttributesAndDimensions(ServerPlayer player, MinecraftServer server) {
        if (player == null) return;
        player.refreshDimensions();
        if (server == null) return;
        var syncable = player.getAttributes().getSyncableAttributes();
        if (syncable.isEmpty()) return;
        ClientboundUpdateAttributesPacket pkt = new ClientboundUpdateAttributesPacket(player.getId(), syncable);
        for (ServerPlayer viewer : getOnlineParticipants(server)) {
            viewer.connection.send(pkt);
        }
    }

    /**
     * Equips the duelist with the clean ROUNDS base kit (Full Iron Armor + plain Iron Sword;
     * NO bow/arrows &amp; NO Sharpness at start!) plus all 14 active equal-odds Upgrade Cards.
     */
    public void equipDuelistForPoint(ServerPlayer player, DuelistState d, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.SURVIVAL);
        player.removeAllEffects();
        player.removeEffect(MobEffects.INVISIBILITY);
        player.setInvisible(false);
        player.setPermanentlyInvulnerable(false);
        player.setInvulnerableTime(0);
        player.clearFire();
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
        d.resetPointRuntimeState(stats.phoenixRevives());

        boolean anyOpponentHasShield = false;
        boolean anyOpponentHasSpider = false;
        for (DuelistState other : activeDuelists()) {
            if (other == d) continue;
            RoundsPerk.ComputedStats oStats = RoundsPerk.computeStats(other.pickedPerks, settings.getPerkStrengthPercent());
            if (oStats.shieldStacks() > 0) anyOpponentHasShield = true;
            if (oStats.spiderAbility()) anyOpponentHasSpider = true;
        }

        // 1. Armor (Full Iron base — TITAN gets scaled Full Prot Netherite; Berserker's Debt gives Full Prot II Diamond; Bedwars removes Head & Chest; Birdy/Skybound equip Elytra!)
        RoundsPerk.TitanScaling titanScaling = stats.titanBoss()
                ? RoundsPerk.computeTitanScaling(getTitanOpponentCount())
                : null;
        if (titanScaling != null) {
            equipTitanArmor(player, level, titanScaling, stats.birdyElytra() || stats.skybound());
            if (stats.blastProtBoots()) {
                enchant(level, player.getItemBySlot(EquipmentSlot.FEET), Enchantments.BLAST_PROTECTION, 4);
            }
        } else if (stats.berserkersDebt()) {
            ItemStack dHelm = makeUnbreakable(Items.DIAMOND_HELMET, 1);
            ItemStack dChest = makeUnbreakable(Items.DIAMOND_CHESTPLATE, 1);
            ItemStack dLegs = makeUnbreakable(Items.DIAMOND_LEGGINGS, 1);
            ItemStack dBoots = makeUnbreakable(Items.DIAMOND_BOOTS, 1);
            enchant(level, dHelm, Enchantments.PROTECTION, 2);
            enchant(level, dChest, Enchantments.PROTECTION, 2);
            enchant(level, dLegs, Enchantments.PROTECTION, 2);
            enchant(level, dBoots, Enchantments.PROTECTION, 2);
            if (stats.blastProtBoots()) {
                enchant(level, dBoots, Enchantments.BLAST_PROTECTION, 4);
            }
            player.setItemSlot(EquipmentSlot.HEAD, stats.bedwarsArmorOnly() ? ItemStack.EMPTY : dHelm);
            player.setItemSlot(EquipmentSlot.CHEST, stats.bedwarsArmorOnly() ? ItemStack.EMPTY : dChest);
            player.setItemSlot(EquipmentSlot.LEGS, dLegs);
            player.setItemSlot(EquipmentSlot.FEET, dBoots);
        } else {
            if (stats.bedwarsArmorOnly()) {
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            } else {
                player.setItemSlot(EquipmentSlot.HEAD, buildArmorPiece(level, 0, d.armorTiers[0]));
                player.setItemSlot(EquipmentSlot.CHEST, buildArmorPiece(level, 1, d.armorTiers[1]));
            }
            player.setItemSlot(EquipmentSlot.LEGS, buildArmorPiece(level, 2, d.armorTiers[2]));
            ItemStack boots = buildArmorPiece(level, 3, d.armorTiers[3]);
            if (stats.blastProtBoots()) {
                enchant(level, boots, Enchantments.BLAST_PROTECTION, 4);
            }
            player.setItemSlot(EquipmentSlot.FEET, boots);
        }
        if (stats.birdyElytra() || stats.skybound()) {
            ItemStack elytra = makeUnbreakable(Items.ELYTRA, 1);
            String wingsName = stats.skybound() ? "✦ Skybound Wings ✦" : "Birdy Wings";
            elytra.set(DataComponents.CUSTOM_NAME,
                    Component.literal(wingsName).withStyle(s -> s.withItalic(false)
                            .withColor(stats.skybound() ? ChatFormatting.GOLD : ChatFormatting.AQUA).withBold(true)));
            player.setItemSlot(EquipmentSlot.CHEST, elytra);
        }
        if (stats.weepingAngel()) {
            for (EquipmentSlot slot : io.github.landrcy.finlandia.core.InvisibleArmorHelper.ARMOR_SLOTS) {
                io.github.landrcy.finlandia.core.InvisibleArmorHelper.markKeepArmorVisible(player.getItemBySlot(slot));
            }
        }

        // 2. Sword (Plain unbreakable Iron Sword at start — TITAN gets Huge Titan Greatsword; Berserker's Debt gives Sharp V Netherite; Giant Sword makes it 2x!)
        ItemStack sword;
        if (titanScaling != null) {
            sword = createTitanGreatsword(level, titanScaling);
            int extraSharp = stats.swordUpgradeStacks() + stats.swordSharpnessBonus();
            if (extraSharp > 0) {
                enchant(level, sword, Enchantments.SHARPNESS, Math.min(8, titanScaling.swordSharpness() + extraSharp));
            }
        } else {
            Item swordItem = stats.berserkersDebt()
                    ? Items.NETHERITE_SWORD
                    : switch (Math.min(2, stats.swordUpgradeStacks())) {
                        case 0 -> Items.IRON_SWORD;
                        case 1 -> Items.DIAMOND_SWORD;
                        default -> Items.NETHERITE_SWORD;
                    };
            sword = makeUnbreakable(swordItem, 1);
            int totalSharp = stats.swordUpgradeStacks() + stats.swordSharpnessBonus();
            if (stats.berserkersDebt()) {
                int debtStacks = Math.max(1, stacksOf(d, RoundsPerk.BERSERKERS_DEBT));
                totalSharp = Math.max(5 + (debtStacks - 1), totalSharp);
                sword.set(DataComponents.CUSTOM_NAME,
                        Component.literal("✦ Blood-Debt Blade ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
            }
            if (totalSharp > 0) {
                enchant(level, sword, Enchantments.SHARPNESS, Math.min(8, totalSharp));
            }
            if (stats.swordKnockbackStacks() > 0) {
                enchant(level, sword, Enchantments.KNOCKBACK, Math.min(6, stats.swordKnockbackStacks()));
            }
            if (stats.swordFireAspect()) {
                enchant(level, sword, Enchantments.FIRE_ASPECT, 2);
            }
            if (stats.giantSwordStacks() > 0) {
                String modelName = swordItem == Items.NETHERITE_SWORD ? "giant_netherite_sword"
                        : (swordItem == Items.DIAMOND_SWORD ? "giant_diamond_sword" : "giant_iron_sword");
                sword.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(modelName));
                sword.set(DataComponents.CUSTOM_NAME,
                        Component.literal("Giant Sword").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
                sword.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("2× Size • 2× Damage • 3× Wind-up")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )));
            }
        }
        int giantPerkStacks = stacksOf(d, RoundsPerk.GIANT);
        if (stats.giantSwordStacks() > 0 || giantPerkStacks > 0) {
            double totalCooldownMult = Math.pow(3.0, Math.max(0, stats.giantSwordStacks()))
                    * Math.pow(5.0, Math.max(0, giantPerkStacks));
            applyWeaponAttackCooldownMultiplier(sword, totalCooldownMult, Math.max(0.16, 4.0 * stats.attackSpeedMultiplier()));
        }
        player.getInventory().setItem(0, sword);

        int slot = 1;
        if (titanScaling != null) {
            slot = giveNextSlot(player, slot, createTitanGreatbow(level, titanScaling));
            player.getInventory().setItem(8, new ItemStack(Items.ARROW, 1));
        }

        // 3. Old Faithful: 1-Dur Pre-loaded Crossbow ↔ 1-Dur Iron Axe infinite cycle (stacking adds Piercing/Sharpness!)
        int faithfulStacks = stats.loadedCrossbows();
        for (int i = 0; i < Math.min(4, faithfulStacks); i++) {
            slot = giveNextSlot(player, slot, createOldFaithfulCrossbow(level, faithfulStacks));
        }

        // 4. Dash: 3-use Lunge Netherite Spear(s) — stacking boosts Lunge III -> IV -> V!
        int dashStacks = stats.dashSpears();
        int lungeLevel = Math.min(5, 2 + dashStacks);
        for (int i = 0; i < Math.min(3, dashStacks); i++) {
            ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR, 1);
            spear.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Dash Spear").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
            spear.set(DataComponents.MAX_DAMAGE, 3);
            spear.set(DataComponents.DAMAGE, 0);
            enchant(level, spear, Enchantments.LUNGE, lungeLevel);
            spear.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal("3-use Lunge " + romanNumeral(lungeLevel) + " dash • Uses zero hunger!")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
            )));
            slot = giveNextSlot(player, slot, spear);
        }

        // 5. THE MACE: 2-durability/stack Wind Burst Mace — stacking upgrades Wind Burst I -> II -> III (+ Density)!
        if (stats.theMaceDurability() > 0) {
            int maceStacks = Math.max(1, stacksOf(d, RoundsPerk.THE_MACE));
            int windBurstLvl = Math.min(3, maceStacks);
            ItemStack mace = new ItemStack(Items.MACE, 1);
            mace.set(DataComponents.CUSTOM_NAME,
                    Component.literal("THE MACE").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
            mace.set(DataComponents.MAX_DAMAGE, stats.theMaceDurability());
            mace.set(DataComponents.DAMAGE, 0);
            enchant(level, mace, Enchantments.WIND_BURST, windBurstLvl);
            if (maceStacks >= 4) {
                enchant(level, mace, Enchantments.DENSITY, Math.min(5, maceStacks - 3));
            }
            mace.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(stats.theMaceDurability() + "-use Wind Burst " + romanNumeral(windBurstLvl) + " smasher")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
            )));
            slot = giveNextSlot(player, slot, mace);
        }

        // 6. Sharp Shooter (Bow + 2 Arrows/stack — stacking upgrades Power I -> II -> III!) or legacy vaulted bow perks
        if (stats.sharpShooterStacks() > 0 || stats.bowPowerStacks() > 0 || stats.bowFlame() || stats.bonusArrows() > 0) {
            ItemStack bow = makeUnbreakable(Items.BOW, 1);
            int totalBowPower = stats.bowPowerStacks() + Math.max(0, stats.sharpShooterStacks() - 1);
            if (totalBowPower > 0) {
                enchant(level, bow, Enchantments.POWER, Math.min(6, totalBowPower));
            }
            if (stats.bowFlame()) {
                enchant(level, bow, Enchantments.FLAME, 1);
            }
            slot = giveNextSlot(player, slot, bow);
            int arrowAmt = stats.sharpShooterStacks() * 2 + stats.bonusArrows();
            if (arrowAmt <= 0) {
                arrowAmt = 2;
            }
            player.getInventory().setItem(8, new ItemStack(Items.ARROW, Math.min(64, arrowAmt)));
        }

        // 7. Optional Executioner's Axe OR automatic Wooden Axe counter if any opponent has vaulted Aegis Shield
        if (stats.axeStacks() > 0) {
            Item axeItem = switch (Math.min(3, stats.axeStacks())) {
                case 1 -> Items.IRON_AXE;
                case 2 -> Items.DIAMOND_AXE;
                default -> Items.NETHERITE_AXE;
            };
            ItemStack axe = makeUnbreakable(axeItem, 1);
            if (stats.axeStacks() >= 4) {
                enchant(level, axe, Enchantments.SHARPNESS, stats.axeStacks() - 3);
            }
            slot = giveNextSlot(player, slot, axe);
        } else if (anyOpponentHasShield) {
            slot = giveNextSlot(player, slot, makeUnbreakable(Items.WOODEN_AXE, 1));
        }

        // 8. Offhand Shield: vaulted Aegis Shield (unbreakable) OR Protector (3-durability/stack shield, 1 dur/hit!)
        if (stats.shieldStacks() > 0) {
            player.setItemSlot(EquipmentSlot.OFFHAND, makeUnbreakable(Items.SHIELD, 1));
        } else if (stats.protectorShieldDurability() > 0) {
            player.setItemSlot(EquipmentSlot.OFFHAND, createProtectorShield(stats.protectorShieldDurability()));
        }

        // 9. Consumables & Utility: Perks!, Bedwars, Spider, Birdy, Demolitionist, Witch's Brew, Ghost, Blink, Swapper, Bouncy!
        if (stats.goldenApples() > 0) {
            slot = giveNextSlot(player, slot, new ItemStack(Items.GOLDEN_APPLE, Math.min(16, stats.goldenApples())));
        }
        if (stats.windCharges() > 0) {
            slot = giveNextSlot(player, slot, new ItemStack(Items.WIND_CHARGE, Math.min(64, stats.windCharges())));
        }
        if (stats.birdyFireworks() > 0) {
            ItemStack rockets = new ItemStack(Items.FIREWORK_ROCKET, Math.min(64, stats.birdyFireworks()));
            rockets.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
            slot = giveNextSlot(player, slot, rockets);
        }
        if (stats.fireballs() > 0) {
            ItemStack fb = new ItemStack(Items.FIRE_CHARGE, Math.min(16, stats.fireballs()));
            fb.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Fireball").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
            slot = giveNextSlot(player, slot, fb);
        }
        if (stats.instantTnt() > 0) {
            ItemStack tnt = HubItems.tagged(
                    Items.TNT,
                    ITEM_INSTANT_TNT,
                    Component.literal("Instant TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                    List.of(Component.literal("Right-click or place to ignite • Breaks ALL blocks!")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            tnt.setCount(Math.min(16, stats.instantTnt()));
            slot = giveNextSlot(player, slot, tnt);
        }
        if (stats.ghostVeils() > 0) {
            int ghostStacks = Math.max(1, stacksOf(d, RoundsPerk.GHOST));
            int gDur = GHOST_DURATION_TICKS + 30 * (ghostStacks - 1);
            int gSpd = Math.min(4, ghostStacks + 1);
            ItemStack veil = HubItems.tagged(
                    Items.PHANTOM_MEMBRANE,
                    ITEM_GHOST_VEIL,
                    Component.literal("Ghost Veil").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                    List.of(Component.literal("Right-click: " + String.format(java.util.Locale.US, "%.2g", gDur / 20.0)
                                    + "s Invis + Speed " + romanNumeral(gSpd) + " • Breaks on attack")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            veil.setCount(Math.min(8, stats.ghostVeils()));
            slot = giveNextSlot(player, slot, veil);
        }
        if (stats.gustKnockerDurability() > 0) {
            int gustStacks = Math.max(1, stacksOf(d, RoundsPerk.GUST_KNOCKER));
            int kbLevel = Math.min(6, 1 + gustStacks); // 1x = Knockback II, 2x = Knockback III, 3x = Knockback IV!
            ItemStack stick = HubItems.tagged(
                    Items.STICK,
                    ITEM_GUST_KNOCKER,
                    Component.literal("Gust Knocker").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                    List.of(Component.literal(stats.gustKnockerDurability() + "-use Knockback " + romanNumeral(kbLevel) + " Stick")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            stick.set(DataComponents.MAX_STACK_SIZE, 1);
            stick.set(DataComponents.MAX_DAMAGE, stats.gustKnockerDurability());
            stick.set(DataComponents.DAMAGE, 0);
            stick.set(DataComponents.WEAPON, new Weapon(1));
            enchant(level, stick, Enchantments.KNOCKBACK, kbLevel);
            slot = giveNextSlot(player, slot, stick);
        }
        if (stats.swapperOrbs() > 0) {
            ItemStack orb = HubItems.tagged(
                    Items.SNOWBALL,
                    ITEM_SWAPPER_ORB,
                    Component.literal("Swapper Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                    List.of(Component.literal("Throw at your enemy to swap positions!")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            orb.setCount(Math.min(8, stats.swapperOrbs()));
            slot = giveNextSlot(player, slot, orb);
        }
        if (stats.decoyClones() > 0) {
            ItemStack decoyOrb = HubItems.tagged(
                    Items.AMETHYST_SHARD,
                    ITEM_DECOY_ORB,
                    Component.literal("Mirror Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                    List.of(Component.literal("Right-click: Invis + sprinting clone (EXPLODES if enemy hits it!)")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            decoyOrb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            decoyOrb.setCount(Math.min(8, stats.decoyClones()));
            slot = giveNextSlot(player, slot, decoyOrb);
        }
        if (stats.gravityWells() > 0) {
            ItemStack vortex = HubItems.tagged(
                    Items.DRAGON_BREATH,
                    ITEM_GRAVITY_WELL,
                    Component.literal("Gravity Well").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                    List.of(Component.literal("Throw to open a Black Hole sucking enemies inward!")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
            );
            vortex.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            vortex.setCount(Math.min(16, stats.gravityWells()));
            slot = giveNextSlot(player, slot, vortex);
        }
        if (stats.portalGunStacks() > 0) {
            slot = giveNextSlot(player, slot, createPortalGunItem());
        }
        if (stats.magnetizerStacks() > 0) {
            slot = giveNextSlot(player, slot, createMagnetizerItem());
        }
        if (stats.ricochetStacks() > 0) {
            if (player.getInventory().countItem(Items.BOW) == 0) {
                ItemStack rBow = makeUnbreakable(Items.BOW, 1);
                rBow.set(DataComponents.CUSTOM_NAME,
                        Component.literal("🏹 Ricochet Bow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
                slot = giveNextSlot(player, slot, rBow);
            }
            player.getInventory().add(new ItemStack(Items.ARROW, Math.min(24, 3 * stats.ricochetStacks())));
        }
        if (stats.grappleHookStacks() > 0) {
            slot = giveNextSlot(player, slot, createGrappleHookItem(5 * stats.grappleHookStacks()));
        }
        if (stats.kaiokenStacks() > 0) {
            slot = giveNextSlot(player, slot, createKaiokenItem());
        }
        if (stats.webShooterStacks() > 0) {
            slot = giveNextSlot(player, slot, createWebShooterItem(6 * stats.webShooterStacks()));
        }
        if (stats.theForceStacks() > 0) {
            slot = giveNextSlot(player, slot, createForceFocusItem());
        }
        if (stats.timeStopStacks() > 0) {
            slot = giveNextSlot(player, slot, createTimeStopItem());
        }
        if (stats.blueShellStacks() > 0) {
            slot = giveNextSlot(player, slot, createBlueShellItem(stats.blueShellStacks()));
        }
        if (stats.domainExpansionStacks() > 0) {
            slot = giveNextSlot(player, slot, createDomainSealItem(stats.domainExpansionStacks()));
        }
        if (stats.smokeBombs() > 0) {
            slot = giveNextSlot(player, slot, createSmokeBombItem(Math.min(16, stats.smokeBombs())));
        }
        if (stats.springBootsStacks() > 0) {
            slot = giveNextSlot(player, slot, createSpringCharmItem());
        }
        if (stats.firecrackerStacks() > 0) {
            slot = giveNextSlot(player, slot, createFirecrackerBowItem(3 * stats.firecrackerStacks()));
        }
        if (stats.flashbangs() > 0) {
            slot = giveNextSlot(player, slot, createFlashbangItem(Math.min(16, stats.flashbangs())));
        }
        if (stats.hotPotatoStacks() > 0) {
            slot = giveNextSlot(player, slot, createHotPotatoItem(Math.min(8, stats.hotPotatoStacks())));
        }
        if (stats.beehiveBombs() > 0) {
            slot = giveNextSlot(player, slot, createBeehiveBombItem(Math.min(12, stats.beehiveBombs())));
        }
        if (stats.landmines() > 0) {
            slot = giveNextSlot(player, slot, createLandmineItem(Math.min(18, stats.landmines())));
        }
        if (stats.fortressWalls() > 0) {
            slot = giveNextSlot(player, slot, createFortressWallItem(Math.min(12, stats.fortressWalls())));
        }
        d.secondWindCharges = stats.secondWindStacks();
        if (stats.bouncyBalls() > 0) {
            slot = giveNextSlot(player, slot, BedWarsShopCatalog.createBouncyBall(Math.min(64, stats.bouncyBalls())));
        }
        if (stats.witchsBrewSets() > 0) {
            int sets = Math.min(4, stats.witchsBrewSets());
            for (int w = 0; w < sets; w++) {
                slot = giveNextSlot(player, slot, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                slot = giveNextSlot(player, slot, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING));
                slot = giveNextSlot(player, slot, createWitchSlownessSplash());
            }
        }
        if (stats.spiderCobwebs() > 0) {
            slot = giveNextSlot(player, slot, new ItemStack(Items.COBWEB, Math.min(64, stats.spiderCobwebs())));
        }
        if (stats.woolCount() > 0) {
            Item woolItem = switch (Math.floorMod(d.side, 6)) {
                case 0 -> Items.WOOL.cyan();
                case 1 -> Items.WOOL.red();
                case 2 -> Items.WOOL.lime();
                case 3 -> Items.WOOL.yellow();
                case 4 -> Items.WOOL.purple();
                default -> Items.WOOL.orange();
            };
            int remaining = Math.min(128, stats.woolCount());
            while (remaining > 0) {
                int stackAmt = Math.min(64, remaining);
                slot = giveNextSlot(player, slot, new ItemStack(woolItem, stackAmt));
                remaining -= stackAmt;
            }
        }
        int totalPearls = Math.min(16, stats.enderPearls() + stats.zeroDmgPearls());
        if (totalPearls > 0) {
            ItemStack pearls = new ItemStack(Items.ENDER_PEARL, totalPearls);
            if (stats.zeroDmgPearls() > 0) {
                pearls.set(DataComponents.CUSTOM_NAME,
                        Component.literal("Blink Pearl").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_AQUA).withBold(true)));
            }
            slot = giveNextSlot(player, slot, pearls);
        }
        if (anyOpponentHasSpider) {
            ItemStack water = new ItemStack(Items.WATER_BUCKET, 1);
            water.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Web Cleaner").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
            slot = giveNextSlot(player, slot, water);
        }
        if (stats.icy()) {
            int iceCount = Math.min(64, 12 * Math.max(1, stacksOf(d, RoundsPerk.ICY)));
            ItemStack ice = new ItemStack(Items.ICE, iceCount);
            ice.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Ice Block").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            slot = giveNextSlot(player, slot, ice);
        }
        if (has(d, RoundsPerk.SNIPER_SHOT)) {
            slot = giveNextSlot(player, slot, createSniperBow());
            player.getInventory().add(new ItemStack(Items.ARROW, 3));
        }
        if (stats.pearlbound()) {
            slot = giveNextSlot(player, slot, createPearlboundPearl());
        }
        if (stats.juggernautTurret()) {
            slot = giveNextSlot(player, slot, createMachineBow(level));
            player.getInventory().add(new ItemStack(Items.ARROW, 1));
        }
        // ONE-PUNCH MAN: All weapons, bows & offensive items are locked out — bare fists ONLY!
        if (stats.onePunchMan()) {
            for (int invIdx = 0; invIdx < 36; invIdx++) {
                player.getInventory().setItem(invIdx, ItemStack.EMPTY);
            }
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }

        // 10. Apply multiplicative & flat attributes (including FIXED Attributes.SCALE & dynamic TITAN scaling!)
        double effectiveMaxHp = stats.effectiveMaxHealth();
        double effectiveReach = stats.effectiveReach();
        double effectiveScale = stats.effectiveScale();
        double effectiveKbRes = stats.knockbackResistance();
        double effectiveSafeFall = Math.max(3.0, 3.0 * stats.safeFallMultiplier());
        if (titanScaling != null) {
            effectiveMaxHp = Math.max(effectiveMaxHp, titanScaling.maxHealth());
            effectiveScale = Math.max(effectiveScale, titanScaling.scale());
            effectiveReach = Math.max(effectiveReach, 3.0 + titanScaling.flatReachBonus());
            effectiveKbRes = Math.max(effectiveKbRes, titanScaling.knockbackResistance());
            effectiveSafeFall = Math.max(effectiveSafeFall, 10.0);
            setAttr(player, Attributes.STEP_HEIGHT, 1.5);
        } else {
            setAttr(player, Attributes.STEP_HEIGHT, 0.6);
        }
        setAttr(player, Attributes.MAX_HEALTH, effectiveMaxHp);
        double playerBaseAtkSpeed = Math.max(0.16, Math.min(16.0, 4.0 * stats.attackSpeedMultiplier()));
        setAttr(player, Attributes.ATTACK_SPEED, playerBaseAtkSpeed);
        double baseMoveSpeed = stats.noMovement()
                ? 0.0
                : Math.max(0.04, Math.min(0.32, 0.10000000149011612 * stats.moveSpeedMultiplier()));
        setAttr(player, Attributes.MOVEMENT_SPEED, baseMoveSpeed);
        setAttr(player, Attributes.ENTITY_INTERACTION_RANGE, effectiveReach);
        setAttr(player, Attributes.SCALE, effectiveScale);
        setAttr(player, Attributes.GRAVITY, stats.effectiveGravity());
        double baseJumpStrength = stats.noJump()
                ? 0.0
                : Math.max(0.25, Math.min(0.95, 0.41999998688697815 * stats.jumpMultiplier()));
        setAttr(player, Attributes.JUMP_STRENGTH, baseJumpStrength);
        setAttr(player, Attributes.SAFE_FALL_DISTANCE, effectiveSafeFall);
        setAttr(player, Attributes.KNOCKBACK_RESISTANCE, effectiveKbRes);
        setAttr(player, Attributes.ARMOR_TOUGHNESS, stats.armorToughnessBonus());
        player.refreshDimensions();

        // CRITICAL FIX: Set saturation to 0.0f so neither player EVER gets rapid-saturation invincibility!
        player.setHealth((float) effectiveMaxHp);
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(0.0f);
        d.lastTrackedHealth = (float) effectiveMaxHp;
        d.lastTrackedY = player.getY();
        d.lastTrackedPos = player.position();

        // 11. Apply permanent perk potion effects & force immediate sword/armor attribute modifier resync!
        applyPermanentEffects(player, stats);
        if (titanScaling != null) {
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 600, titanScaling.strengthAmplifier(), true, false, true));
            if (titanScaling.resistanceAmplifier() >= 0) {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 600, titanScaling.resistanceAmplifier(), true, false, true));
            }
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 600, 0, true, false, false));
        }
        PlayerStateStore.resyncEquipmentAttributes(player);

        player.containerMenu.broadcastChanges();
    }

    public static ItemStack createTitanGreatsword(ServerLevel level, RoundsPerk.TitanScaling ts) {
        ItemStack sword = makeUnbreakable(Items.NETHERITE_SWORD, 1);
        sword.set(DataComponents.ITEM_MODEL, FinlandiaMod.id("titan_greatsword"));
        sword.set(DataComponents.CUSTOM_NAME,
                Component.literal("☠ TITAN GREATSWORD ☠").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        enchant(level, sword, Enchantments.SHARPNESS, ts.swordSharpness());
        enchant(level, sword, Enchantments.SWEEPING_EDGE, 3);
        enchant(level, sword, Enchantments.KNOCKBACK, 1);
        enchant(level, sword, Enchantments.FIRE_ASPECT, 1);
        sword.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Colossal Raid Boss Blade (Scaled for " + ts.opponents() + " Hunters!)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal(String.format(java.util.Locale.US, "%.2fx Melee Dmg • +%.1f Block Reach", ts.meleeDamageMult(), ts.flatReachBonus()))
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
        )));
        return sword;
    }

    public static ItemStack createTitanGreatbow(ServerLevel level, RoundsPerk.TitanScaling ts) {
        ItemStack bow = makeUnbreakable(Items.BOW, 1);
        bow.set(DataComponents.ITEM_MODEL, FinlandiaMod.id("titan_greatbow"));
        bow.set(DataComponents.CUSTOM_NAME,
                Component.literal("☠ TITAN GREATBOW ☠").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        enchant(level, bow, Enchantments.POWER, ts.bowPower());
        enchant(level, bow, Enchantments.PUNCH, 2);
        enchant(level, bow, Enchantments.FLAME, 1);
        enchant(level, bow, Enchantments.INFINITY, 1);
        bow.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Colossal Siege Bow • Infinite Flaming Arrows!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                Component.literal(String.format(java.util.Locale.US, "%.2fx Bow Dmg • Power %s • Punch II", ts.bowDamageMult(), romanNumeral(ts.bowPower())))
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
        )));
        return bow;
    }

    public static void equipTitanArmor(ServerPlayer player, ServerLevel level, RoundsPerk.TitanScaling ts, boolean keepElytra) {
        ItemStack helm = makeUnbreakable(Items.NETHERITE_HELMET, 1);
        ItemStack chest = makeUnbreakable(Items.NETHERITE_CHESTPLATE, 1);
        ItemStack legs = makeUnbreakable(Items.NETHERITE_LEGGINGS, 1);
        ItemStack boots = makeUnbreakable(Items.NETHERITE_BOOTS, 1);
        helm.set(DataComponents.CUSTOM_NAME, Component.literal("☠ Titan's Crown").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        chest.set(DataComponents.CUSTOM_NAME, Component.literal("☠ Titan's Warplate").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        legs.set(DataComponents.CUSTOM_NAME, Component.literal("☠ Titan's Greaves").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("☠ Titan's Sabatons").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
        enchant(level, helm, Enchantments.PROTECTION, ts.protectionLevel());
        enchant(level, chest, Enchantments.PROTECTION, ts.protectionLevel());
        enchant(level, legs, Enchantments.PROTECTION, ts.protectionLevel());
        enchant(level, boots, Enchantments.PROTECTION, ts.protectionLevel());
        enchant(level, boots, Enchantments.FEATHER_FALLING, 4);
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        if (!keepElytra) {
            player.setItemSlot(EquipmentSlot.CHEST, chest);
        }
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }

    /**
     * Adjusts a melee weapon's {@link Attributes#ATTACK_SPEED} modifier so its full attack cooldown
     * is slowed by {@code cooldownMult} (e.g. {@code 3×} for Giant Sword, {@code 5×} for Giant, or
     * {@code 15×} when stacked!), accurately displayed on the vanilla crosshair swing bar!
     */
    private static void applyWeaponAttackCooldownMultiplier(ItemStack sword, double cooldownMult, double playerBaseAttackSpeed) {
        double targetSpeed = Math.max(0.10, 1.6 / Math.max(1.0, cooldownMult));
        double newModifierAmount = targetSpeed - playerBaseAttackSpeed;
        ItemAttributeModifiers existing = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (var entry : existing.modifiers()) {
            if (entry.attribute().equals(Attributes.ATTACK_SPEED)) {
                AttributeModifier orig = entry.modifier();
                builder.add(
                        entry.attribute(),
                        new AttributeModifier(orig.id(), newModifierAmount, orig.operation()),
                        entry.slot(),
                        entry.display()
                );
            } else {
                builder.add(entry.attribute(), entry.modifier(), entry.slot(), entry.display());
            }
        }
        sword.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
    }

    private static ItemStack createWitchSlownessSplash() {
        ItemStack pot = new ItemStack(Items.SPLASH_POTION, 1);
        pot.set(DataComponents.POTION_CONTENTS, new PotionContents(
                Optional.empty(),
                Optional.of(0x5A6C81),
                List.of(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1)),
                Optional.empty()
        ));
        pot.set(DataComponents.CUSTOM_NAME,
                Component.literal("Splash Potion of Slowness (4s)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        return pot;
    }

    private static int giveNextSlot(ServerPlayer player, int slot, ItemStack stack) {
        while (slot < 8 && !player.getInventory().getItem(slot).isEmpty()) {
            slot++;
        }
        if (slot < 8) {
            player.getInventory().setItem(slot, stack);
            return slot + 1;
        }
        player.getInventory().add(stack);
        return slot;
    }

    /**
     * Builds the <b>Protector</b> Shield with exact {@code maxDurability} (3 per stack) and a
     * fixed 1-durability-per-block {@link BlocksAttacks.ItemDamageFunction} so it genuinely
     * blocks 3 full sword/arrow hits instead of shattering on the very first high-damage swing!
     */
    private static ItemStack createProtectorShield(int maxDurability) {
        ItemStack shield = new ItemStack(Items.SHIELD, 1);
        shield.set(DataComponents.CUSTOM_NAME,
                Component.literal("Protector Shield").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        shield.set(DataComponents.MAX_DAMAGE, Math.max(1, maxDurability));
        shield.set(DataComponents.DAMAGE, 0);
        BlocksAttacks base = shield.get(DataComponents.BLOCKS_ATTACKS);
        if (base != null) {
            shield.set(DataComponents.BLOCKS_ATTACKS, new BlocksAttacks(
                    base.blockDelaySeconds(),
                    base.disableCooldownScale(),
                    base.damageReductions(),
                    new BlocksAttacks.ItemDamageFunction(0.0f, 1.0f, 0.0f),
                    base.bypassedBy(),
                    base.blockSound(),
                    base.disableSound()
            ));
        }
        shield.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Blocks " + maxDurability + " hits before breaking")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return shield;
    }

    private void applyPermanentEffects(ServerPlayer player, RoundsPerk.ComputedStats stats) {
        if (stats.slownessLevels() > 0) {
            int amp = Math.min(5, stats.slownessLevels() - 1); // 1 stack = Slowness I (amp 0), 2 stacks = Slowness II (amp 1)
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 600, amp, true, false, true));
        }
        if (stats.jumpBoostLevels() > 0) {
            int amp = Math.min(5, stats.jumpBoostLevels() - 1);
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 600, amp, true, false, true));
        }
        if (stats.fireResistance()) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, true, false, true));
        }
        if (stats.timeBomb()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, 2, true, false, true)); // Speed III
        }
        if (stats.weepingAngel()) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, true, false, true));
        }
        if (stats.blindFury()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, 1, true, false, true)); // Speed II
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 600, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 600, 0, true, false, true));
        }
    }

    private static ItemStack buildArmorPiece(ServerLevel level, int slotIdx, int upgradeTier) {
        Item item = switch (slotIdx) {
            case 0 -> upgradeTier == 0 ? Items.IRON_HELMET : (upgradeTier == 1 ? Items.DIAMOND_HELMET : Items.NETHERITE_HELMET);
            case 1 -> upgradeTier == 0 ? Items.IRON_CHESTPLATE : (upgradeTier == 1 ? Items.DIAMOND_CHESTPLATE : Items.NETHERITE_CHESTPLATE);
            case 2 -> upgradeTier == 0 ? Items.IRON_LEGGINGS : (upgradeTier == 1 ? Items.DIAMOND_LEGGINGS : Items.NETHERITE_LEGGINGS);
            default -> upgradeTier == 0 ? Items.IRON_BOOTS : (upgradeTier == 1 ? Items.DIAMOND_BOOTS : Items.NETHERITE_BOOTS);
        };
        ItemStack stack = makeUnbreakable(item, 1);
        if (upgradeTier > 0) {
            enchant(level, stack, Enchantments.PROTECTION, Math.min(4, upgradeTier));
        }
        return stack;
    }

    private static ItemStack makeUnbreakable(Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return stack;
    }

    private static void enchant(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key, int lvl) {
        if (level == null || lvl <= 0) return;
        level.registryAccess()
                .lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .ifPresent(holder -> stack.enchant(holder, lvl));
    }

    private static void setAttr(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
        var inst = player.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    private int resolveSpawnIndex(DuelistState d) {
        if (d == null) return 0;
        if (isTitanModeActive() && currentMap != null && currentMap.isTitanOnly()) {
            if (d.uuid.equals(activeTitanId)) {
                return 0; // Always spawn TITAN on dedicated North Boss Throne!
            }
            int hunterOrd = 0;
            for (DuelistState other : duelists) {
                if (other.uuid.equals(activeTitanId)) continue;
                if (other == d) break;
                hunterOrd++;
            }
            int hunterSlots = (builtArena != null && builtArena.spawns().size() > 1) ? (builtArena.spawns().size() - 1) : 7;
            return 1 + (hunterOrd % hunterSlots); // Indices 1..7 = South Hunter Staging Gallery!
        }
        return d.side;
    }

    private void teleportDuelistToSpawn(ServerPlayer player, DuelistState d, ServerLevel level) {
        int idx = resolveSpawnIndex(d);
        Vec3 pos = builtArena.spawnForIndex(idx);
        float yaw = builtArena.yawForIndex(idx);
        teleport(player, level, pos, yaw, 0.0f);
    }

    private static void teleport(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0;
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
    }

    // --- Combat & Point Resolution ---

    /**
     * Called by {@link io.github.landrcy.finlandia.mixin.RoundsDamageScaleMixin} at the head of
     * {@code ServerPlayer#hurtServer} to apply perk damage multipliers IN-PLACE so vanilla
     * {@code Player.attack()} always receives {@code true} and natively renders vanilla crit particles,
     * enchanted-hit stars, damage-indicator hearts, knockback, and strong attack sounds!
     */
    public float scaleIncomingDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.FIGHTING || applyingExtraDamage || amount <= 0.0f || victim == null) {
            return amount;
        }
        DuelistState victimState = getDuelist(victim.getUUID());
        if (victimState == null || victimState.phoenixRebirthing) {
            return amount;
        }
        float effectiveAmount = amount;
        int pyroDefStacks = stacksOf(victimState, RoundsPerk.PYROMANCER);
        if (source.is(DamageTypeTags.IS_FIRE) && pyroDefStacks > 0) {
            effectiveAmount *= (1.0f + pyroDefStacks); // Pyromancer curse: 1x = 2×, 2x = 3× fire & lava damage!
        }
        if (victimState.domainBurnoutTicks > 0) {
            effectiveAmount *= 1.30f; // Domain Expansion Cursed Burnout: +30% incoming damage!
        }
        Entity attackerEntity = source.getEntity();
        if (attackerEntity instanceof ServerPlayer attacker && !attacker.getUUID().equals(victim.getUUID())) {
            if (areAlliedHunters(attacker.getUUID(), victim.getUUID())) {
                return amount;
            }
            DuelistState atkState = getDuelist(attacker.getUUID());
            if (atkState != null && !atkState.phoenixRebirthing) {
                RoundsPerk.ComputedStats atkStats = RoundsPerk.computeStats(atkState.pickedPerks, settings.getPerkStrengthPercent());
                boolean isProjectile = source.getDirectEntity() instanceof AbstractArrow;
                double dmgMult = isProjectile ? atkStats.bowDamageMultiplier() : atkStats.meleeDamageMultiplier();

                // TITAN dynamic damage scaling when facing 3+ Hunters (beyond baseline 2-Hunter scaling)
                if (atkStats.titanBoss()) {
                    RoundsPerk.TitanScaling baseTs = RoundsPerk.computeTitanScaling(2);
                    RoundsPerk.TitanScaling liveTs = RoundsPerk.computeTitanScaling(getTitanOpponentCount());
                    double ratio = isProjectile
                            ? (liveTs.bowDamageMult() / Math.max(0.1, baseTs.bowDamageMult()))
                            : (liveTs.meleeDamageMult() / Math.max(0.1, baseTs.meleeDamageMult()));
                    dmgMult *= ratio;
                }

                if (atkState.kaiokenActive && atkStats.kaiokenStacks() > 0) {
                    dmgMult *= (2.0 + 0.50 * (atkStats.kaiokenStacks() - 1));
                }
                if (isInsideOwnDomain(attacker.getUUID(), attacker.position())) {
                    dmgMult *= 1.35;
                }

                if (atkStats.rageBerserkerStacks() > 0) {
                    double hpFrac = attacker.getHealth() / Math.max(1.0, attacker.getMaxHealth());
                    double rage = Math.max(0.0, Math.min(1.0, (1.0 - hpFrac) / 0.70));
                    dmgMult *= (1.0 + 0.40 * rage * atkStats.rageBerserkerStacks());
                }
                if (!isProjectile && atkStats.pearlbound() && tickCount <= atkState.pearlboundBuffUntilTick) {
                    dmgMult *= (1.0 + 0.20 * Math.max(1, stacksOf(atkState, RoundsPerk.PEARLBOUND)));
                }
                if (!isProjectile && atkStats.weepingAngel() && !atkState.weepingFrozen) {
                    dmgMult *= (1.0 + 0.50 * Math.max(1, stacksOf(atkState, RoundsPerk.WEEPING_ANGEL)));
                }
                if (atkStats.skybound() && !attacker.onGround()) {
                    dmgMult *= (1.0 + 0.40 * Math.max(1, stacksOf(atkState, RoundsPerk.SKYBOUND)));
                }
                if (isProjectile && atkStats.gravityFlip() && !attacker.onGround()) {
                    dmgMult *= (1.0 + 0.60 * Math.max(1, stacksOf(atkState, RoundsPerk.GRAVITY_FLIP)));
                }
                if (atkStats.comboChainStacks() > 0 && atkState.comboChainHits > 0) {
                    int maxCombo = 4 + atkStats.comboChainStacks();
                    int activeCombo = Math.min(maxCombo, atkState.comboChainHits);
                    dmgMult *= (1.0 + 0.15 * activeCombo);
                }

                if (atkStats.critChance() > 0.0 && rng.nextDouble() < atkStats.critChance()) {
                    dmgMult *= atkStats.critMultiplier();
                    pendingCritVictimId = victim.getUUID();
                } else {
                    pendingCritVictimId = null;
                }

                double airborneFlatBonus = (atkStats.hasAirbornePerk() && isHighMidair(attacker)) ? 1.0 : 0.0;
                double scaled = effectiveAmount * dmgMult + atkStats.flatDamageBonus() + airborneFlatBonus;
                if (Math.abs(scaled - amount) > 0.01) {
                    return (float) Math.max(0.5, scaled);
                }
            }
        }
        return effectiveAmount;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.FIGHTING) {
            return false;
        }
        DuelistState victimState = getDuelist(victim.getUUID());
        if (victimState == null || victimState.phoenixRebirthing || victimState.eliminatedThisPoint) {
            return false; // Spectators, eliminated & Phoenix-rebirthing players cannot take damage
        }
        // BEEHIVE: Bees NEVER sting their own thrower (or allied Hunters in TITAN mode!)
        if (source.getEntity() instanceof Bee bee) {
            for (TrackedBee tb : activeBees) {
                if (tb.entity() == bee) {
                    if (tb.ownerId().equals(victim.getUUID()) || areAlliedHunters(tb.ownerId(), victim.getUUID())) {
                        return false;
                    }
                    break;
                }
            }
        }
        // TITAN 1-vs-EVERYONE RAID: Allied Hunters CANNOT damage each other!
        if (source.getEntity() instanceof ServerPlayer atkCheck && areAlliedHunters(atkCheck.getUUID(), victim.getUUID())) {
            SoundHelper.sendActionBar(atkCheck,
                    Component.literal("🛡 Allied Hunter! Focus your attacks on the TITAN!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            return false;
        }
        // SNIPER: Full-charge Sniper Rifle arrow kills instantly (ignores armor)!
        if (source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.entityTags().contains("rounds_sniper")
                && arrow.getOwner() instanceof ServerPlayer shooter
                && !shooter.getUUID().equals(victim.getUUID())) {
            DuelistState shooterState = getDuelist(shooter.getUUID());
            if (shooterState != null && !shooterState.eliminatedThisPoint
                    && !shooterState.phoenixRebirthing && shooterState.sniperArrow == arrow) {
                resolveSniperHit(shooter, shooterState, victim, arrow);
                return false;
            }
        }
        if (source.getEntity() instanceof ServerPlayer atk && !atk.getUUID().equals(victim.getUUID())) {
            DuelistState atkState = getDuelist(atk.getUUID());
            if (atkState != null) {
                if (atkState.phoenixRebirthing) {
                    return false;
                }
                if (atkState.eliminatedThisPoint && !atk.getUUID().equals(rageExploderId)) {
                    return false;
                }
                // PARRY MASTER: Active 0.5s parry stance negates 100% dmg, STUNS attacker 1s, and reflects 50% dmg!
                if (!applyingExtraDamage && tickCount <= victimState.parryActiveUntilTick && amount > 0.0f) {
                    victimState.parryActiveUntilTick = -1L;
                    long remCd = victimState.parryCooldownUntilTick - tickCount;
                    if (remCd > 20L) {
                        victimState.parryCooldownUntilTick = tickCount + (remCd / 2L);
                    }
                    ServerLevel level = victim.level();
                    int parryStacks = Math.max(1, stacksOf(victimState, RoundsPerk.PARRY_MASTER));
                    double reflectFrac = Math.min(1.0, 0.50 + 0.25 * (parryStacks - 1));
                    float reflected = (float) Math.max(1.0, amount * reflectFrac);

                    // Stun attacker for 1.0s (20 ticks) + stagger knockback
                    atk.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 4, true, false, true));
                    atk.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 1, true, false, true));
                    atk.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 20, 2, true, false, true));
                    Vec3 away = atk.position().subtract(victim.position());
                    double hLen = Math.hypot(away.x, away.z);
                    double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                    double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                    atk.setDeltaMovement(nx * 0.75, 0.32, nz * 0.75);
                    atk.syncVelocity = true;
                    if (atk.connection != null) {
                        atk.connection.send(new ClientboundSetEntityMotionPacket(atk));
                    }

                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, victim.getX(), victim.getY(0.5), victim.getZ(), 22, 0.35, 0.45, 0.35, 0.28);
                    level.sendParticles(ParticleTypes.CRIT, atk.getX(), atk.getY(0.5), atk.getZ(), 16, 0.35, 0.4, 0.35, 0.2);
                    level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0f, 1.35f);
                    level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.75f, 1.65f);

                    SoundHelper.sendActionBar(victim,
                            Component.literal("✦ PERFECT PARRY! Negated 100% • Stunned & Reflected " + String.format(java.util.Locale.ROOT, "%.1f", reflected / 2.0f) + " ❤!")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    SoundHelper.sendActionBar(atk,
                            Component.literal("💥 PARRIED by " + victimState.name + "! STUNNED (1s)!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

                    applyingExtraDamage = true;
                    try {
                        applyTrueDamage(level, atk, reflected, level.damageSources().thorns(victim));
                    } finally {
                        applyingExtraDamage = false;
                    }
                    return false;
                }
                // TIME STOP (ZA WARUDO): Hits dealt by the caster onto frozen targets are STORED and detonate when time resumes!
                if (!applyingExtraDamage && activeTimeStop != null
                        && activeTimeStop.casterId.equals(atk.getUUID())
                        && !activeTimeStop.casterId.equals(victim.getUUID())
                        && amount > 0.0f) {
                    activeTimeStop.storedDamage.merge(victim.getUUID(), amount, Float::sum);
                    float totalStored = activeTimeStop.storedDamage.get(victim.getUUID());
                    ServerLevel level = victim.level();
                    level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.5), victim.getZ(), 10, 0.3, 0.4, 0.3, 0.12);
                    level.sendParticles(ParticleTypes.END_ROD, victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.25, 0.3, 0.25, 0.04);
                    SoundHelper.play(atk, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.65f);
                    SoundHelper.sendActionBar(atk,
                            Component.literal("⏳ STORED " + String.format(java.util.Locale.ROOT, "%.1f", totalStored / 2.0f) + " ❤ on " + victimState.name + "!")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    return false;
                }
                // ONE-PUNCH MAN: Bare fist deals 100 true damage (1-SHOT KILL!) with massive comic knockback — 1 punch per stack!
                boolean isDirectMelee = !(source.getDirectEntity() instanceof AbstractArrow);
                int opmStacks = stacksOf(atkState, RoundsPerk.ONE_PUNCH_MAN);
                if (isDirectMelee && !applyingExtraDamage && opmStacks > 0
                        && atk.getMainHandItem().isEmpty()) {
                    if (atkState.onePunchesUsed < opmStacks) {
                        atkState.onePunchesUsed++;
                        if (atkState.onePunchesUsed >= opmStacks) {
                            atkState.onePunchUsed = true;
                        }
                        atkState.onePunchHitTick = tickCount;
                        ServerLevel level = victim.level();
                        Vec3 dir = victim.position().subtract(atk.position());
                        double hLen = Math.hypot(dir.x, dir.z);
                        double nx = hLen > 1e-4 ? dir.x / hLen : 0.0;
                        double nz = hLen > 1e-4 ? dir.z / hLen : 0.0;
                        double kbMult = getIncomingKnockbackMultiplier(victim.getUUID());
                        victim.push(nx * 2.2 * kbMult, 1.05, nz * 2.2 * kbMult);
                        victim.syncVelocity = true;
                        if (victim.connection != null) {
                            victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
                        }
                        level.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY(0.5), victim.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
                        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, victim.getX(), victim.getY(0.5), victim.getZ(), 1, 0, 0, 0, 0);
                        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2f, 1.15f);
                        MinecraftServer srv = level.getServer();
                        if (srv != null) {
                            broadcast(srv, Component.literal("💥 ONE PUNCH!! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                    .append(Component.literal(atkState.name).withStyle(fighterColor(atkState.side), ChatFormatting.BOLD))
                                    .append(Component.literal(" obliterated ").withStyle(ChatFormatting.RED))
                                    .append(Component.literal(victimState.name).withStyle(fighterColor(victimState.side), ChatFormatting.BOLD))
                                    .append(Component.literal("!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
                        }
                        applyTrueDamage(level, victim, 100.0f, source);
                        return false;
                    } else {
                        SoundHelper.sendActionBar(atk,
                                Component.literal("👊 Your One Punch is already spent!").withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        }
        RoundsPerk.ComputedStats vicStatsPre = RoundsPerk.computeStats(victimState.pickedPerks, settings.getPerkStrengthPercent());
        if (source.is(DamageTypes.FALL)
                && (launchController.hasFallDamageImmunity(victim.getUUID(), tickCount)
                || tickCount <= victimState.grappleFallImmunityUntilTick
                || tickCount <= victimState.webFallImmunityUntilTick
                || tickCount <= victimState.springFallImmunityUntilTick
                || vicStatsPre.bouncyPlayer()
                || vicStatsPre.zeroFallDamage())) {
            return false;
        }
        if (source.is(DamageTypes.ENDER_PEARL) && (vicStatsPre.zeroDmgPearls() > 0 || vicStatsPre.pearlbound())) {
            if (vicStatsPre.pearlbound()) {
                victimState.pearlboundBuffUntilTick = tickCount + 40L;
                SoundHelper.sendActionBar(victim,
                        Component.literal("⚡ Blink Strike: +20% Melee Dmg (2s)").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
            return false; // Blink & Pearlbound: ZERO Ender Pearl teleport damage!
        }
        if (source.is(DamageTypeTags.IS_FIRE) && has(victimState, RoundsPerk.LAVA_WALKER)) {
            victim.clearFire();
            return false; // Lava Walker: 100% fire & lava immunity!
        }
        if (source.is(DamageTypeTags.IS_FIRE) && vicStatsPre.frostbiteStacks() > 0 && !applyingExtraDamage && amount > 0.0f) {
            float extraFire = amount * (0.25f * vicStatsPre.frostbiteStacks());
            if (extraFire >= 0.25f) {
                applyingExtraDamage = true;
                try {
                    applyTrueDamage(victim.level(), victim, extraFire, source);
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }
        if (applyingExtraDamage || amount <= 0.0f) {
            return true;
        }

        boolean procCrit = victim.getUUID().equals(pendingCritVictimId);
        pendingCritVictimId = null;

        Entity attackerEntity = source.getEntity();
        if (attackerEntity instanceof ServerPlayer attacker && !attacker.getUUID().equals(victim.getUUID())) {
            DuelistState atkState = getDuelist(attacker.getUUID());
            if (atkState != null && !atkState.eliminatedThisPoint) {
                // Ghost Veil breaks immediately when the ghost attacks!
                if (atkState.ghostTicksRemaining > 0) {
                    breakGhostVeil(attacker, atkState);
                }
                RoundsPerk.ComputedStats atkStats = RoundsPerk.computeStats(atkState.pickedPerks, settings.getPerkStrengthPercent());
                boolean isProjectile = source.getDirectEntity() instanceof AbstractArrow;
                applyPostHitPerkEffects(attacker, atkState, victim, atkStats, vicStatsPre, isProjectile, amount, procCrit);
            }
        }
        return true; // Always return true so vanilla Player.attack() emits real crit particles & damage hearts!
    }

    private void applyPostHitPerkEffects(
            ServerPlayer attacker,
            DuelistState atkState,
            ServerPlayer victim,
            RoundsPerk.ComputedStats atkStats,
            RoundsPerk.ComputedStats vicStats,
            boolean isProjectile,
            float dealtDamage,
            boolean procCrit
    ) {
        ServerLevel level = victim.level();

        // For arrow hits (which don't pass through Player.attack), emit vanilla damage-indicator hearts!
        if (isProjectile && dealtDamage > 2.0f) {
            int hearts = Math.max(1, (int) (dealtDamage * 0.5));
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, victim.getX(), victim.getY(0.5), victim.getZ(), hearts, 0.1, 0.0, 0.1, 0.2);
        }

        // Critical Strike perk proc uses authentic vanilla crit burst + sound
        if (procCrit) {
            attacker.crit(victim);
            SoundHelper.play(attacker, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 1.35f);
            SoundHelper.sendActionBar(attacker, Component.literal("✦ CRITICAL STRIKE!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        // Thor's Hammer: every 4th melee hit calls down a visual Lightning Bolt (+2 hearts true bonus dmg queued cleanly + KB!)
        if (!isProjectile && atkStats.thorsHammerStacks() > 0 && victim.isAlive()) {
            atkState.thorHitCounter++;
            if (atkState.thorHitCounter % 4 == 0) {
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    bolt.setPos(victim.getX(), victim.getY(), victim.getZ());
                    level.addFreshEntity(bolt);
                }
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.65f, 1.25f);
                SoundHelper.sendActionBar(attacker, Component.literal("⚡ THOR'S LIGHTNING!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                float bonusDmg = 4.0f * atkStats.thorsHammerStacks();
                pendingThor.add(new PendingThor(attacker.getUUID(), victim.getUUID(), bonusDmg));
                if (state == State.FIGHTING && victim.isAlive()) {
                    Vec3 away = victim.position().subtract(attacker.position());
                    double hLen = Math.hypot(away.x, away.z);
                    double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                    double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                    double kbMult = getIncomingKnockbackMultiplier(victim.getUUID());
                    victim.setDeltaMovement(nx * 0.55 * kbMult, 0.42, nz * 0.55 * kbMult);
                    victim.syncVelocity = true;
                    if (victim.connection != null) {
                        victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
                    }
                }
            }
        }

        // Vampire Bite: every hit (melee or arrow) heals ½ ❤ (1 HP) per stack (10-tick per-target debounce)
        int biteStacks = atkState.pickedPerks.getOrDefault(RoundsPerk.VAMPIRE_BITE, 0);
        if (biteStacks > 0 && !attacker.getUUID().equals(victim.getUUID())) {
            Long lastTick = atkState.biteLastTick.get(victim.getUUID());
            if (lastTick == null || tickCount - lastTick >= 10L) {
                atkState.biteLastTick.put(victim.getUUID(), tickCount);
                attacker.heal(1.0f * biteStacks);
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, attacker.getX(), attacker.getY() + 1.4, attacker.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
                level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.7, attacker.getZ(), 1, 0.25, 0.2, 0.25, 0.0);
            }
        }

        // Grow Ray: every hit (melee or projectile) makes the enemy grow +10% per stack for this point!
        int growStacks = atkState.pickedPerks.getOrDefault(RoundsPerk.GROW_RAY, 0);
        DuelistState growVicState = growStacks > 0 ? getDuelist(victim.getUUID()) : null;
        if (growStacks > 0 && growVicState != null && !attacker.getUUID().equals(victim.getUUID()) && victim.isAlive()) {
            growVicState.bonusGrowScale = Math.min(3.0, growVicState.bonusGrowScale + 0.10 * growStacks);
            RoundsPerk.ComputedStats vicStatsNow = RoundsPerk.computeStats(growVicState.pickedPerks, settings.getPerkStrengthPercent());
            double newScale = Math.min(4.0, vicStatsNow.effectiveScale() + growVicState.bonusGrowScale);
            setAttr(victim, Attributes.SCALE, newScale);
            syncPlayerAttributesAndDimensions(victim, level.getServer());
            level.sendParticles(ParticleTypes.END_ROD, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(), 8, 0.35, 0.45, 0.35, 0.06);
            SoundHelper.play(victim, SoundEvents.PUFFER_FISH_BLOW_UP, 0.65f, 0.9f);
            SoundHelper.play(attacker, SoundEvents.PUFFER_FISH_BLOW_UP, 0.55f, 1.25f);
            int pct = (int) Math.round(newScale * 100.0);
            SoundHelper.sendActionBar(victim,
                    Component.literal("🎈 GROW RAY — You grew to " + pct + "% size!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        }

        // Legacy Vampire lifesteal (melee)
        if (!isProjectile && atkStats.lifestealFraction() > 0.0) {
            float heal = (float) (dealtDamage * atkStats.lifestealFraction());
            if (heal > 0.05f) {
                attacker.heal(heal);
                level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.5, attacker.getZ(), 2, 0.25, 0.2, 0.25, 0.0);
            }
        }

        // Pyromancer: melee hits set enemies on fire for 3s per stack!
        if (!isProjectile && atkStats.pyromancer() && victim.isAlive()) {
            int pyroStacks = Math.max(1, stacksOf(atkState, RoundsPerk.PYROMANCER));
            victim.igniteForSeconds(3.0f * pyroStacks);
            level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 1.0, victim.getZ(), 10, 0.3, 0.4, 0.3, 0.06);
        }

        // Frostbite: Slowness II + Powder Snow Freeze overlay (2.5s) & +25% shatter bonus vs slowed/frozen foes!
        if (atkStats.frostbiteStacks() > 0 && victim.isAlive()) {
            int frostStacks = atkStats.frostbiteStacks();
            boolean alreadyChilled = victim.hasEffect(MobEffects.SLOWNESS) || victim.getTicksFrozen() > 20;
            int durTicks = 50 + (frostStacks - 1) * 20;
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, durTicks, 1, true, false, true));
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 160 + (frostStacks - 1) * 40));
            level.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), victim.getY(0.5), victim.getZ(), 12, 0.35, 0.45, 0.35, 0.05);
            if (alreadyChilled && !applyingExtraDamage) {
                float frostBonus = dealtDamage * (0.25f * frostStacks);
                if (frostBonus >= 0.3f) {
                    level.sendParticles(ParticleTypes.ITEM_SNOWBALL, victim.getX(), victim.getY(0.5), victim.getZ(), 10, 0.3, 0.4, 0.3, 0.12);
                    SoundHelper.play(attacker, SoundEvents.GLASS_BREAK, 0.45f, 1.85f);
                    SoundHelper.play(victim, SoundEvents.POWDER_SNOW_BREAK, 0.85f, 1.2f);
                    applyingExtraDamage = true;
                    try {
                        applyTrueDamage(level, victim, frostBonus, level.damageSources().freeze());
                    } finally {
                        applyingExtraDamage = false;
                    }
                }
            }
        }

        // Soul Breaker: +20% execute bonus damage per stack against enemies below 40% HP!
        int soulBreakerStacks = atkState.pickedPerks.getOrDefault(RoundsPerk.SOUL_BREAKER, 0);
        if (soulBreakerStacks > 0 && victim.isAlive() && !applyingExtraDamage
                && victim.getHealth() <= victim.getMaxHealth() * 0.40f) {
            float execBonus = dealtDamage * (0.20f * soulBreakerStacks);
            if (execBonus >= 0.4f) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY(0.5), victim.getZ(), 10, 0.3, 0.4, 0.3, 0.06);
                SoundHelper.play(attacker, SoundEvents.WITHER_HURT, 0.45f, 1.55f);
                applyingExtraDamage = true;
                try {
                    applyTrueDamage(level, victim, execBonus, level.damageSources().playerAttack(attacker));
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }

        // BLOODLUST: Every 3rd hit (melee or projectile) heals 1.5 ❤ (3 HP) per stack & grants 2s Speed!
        if (atkStats.bloodlustStacks() > 0 && attacker.isAlive() && !attacker.getUUID().equals(victim.getUUID())) {
            atkState.bloodlustHitCounter++;
            if (atkState.bloodlustHitCounter % 3 == 0) {
                int bl = atkStats.bloodlustStacks();
                attacker.heal(3.0f * bl);
                attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, Math.min(2, bl - 1), true, false, true));
                level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.6, attacker.getZ(), 4, 0.3, 0.25, 0.3, 0.02);
                SoundHelper.play(attacker, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.45f);
                SoundHelper.sendActionBar(attacker,
                        Component.literal("🩸 BLOODLUST! +" + String.format(java.util.Locale.US, "%.1f", 1.5 * bl) + " ❤ & Speed!")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }

        // HEAVY HITTER: +45% Extra Knockback dealt per stack on every melee hit!
        if (!isProjectile && atkStats.heavyHitterStacks() > 0 && victim.isAlive()) {
            Vec3 away = victim.position().subtract(attacker.position());
            double hLen = Math.hypot(away.x, away.z);
            double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
            double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
            double kbMult = getIncomingKnockbackMultiplier(victim.getUUID());
            double push = 0.42 * atkStats.heavyHitterStacks() * kbMult;
            victim.push(nx * push, 0.14 * Math.min(2.5, atkStats.heavyHitterStacks()), nz * push);
            victim.syncVelocity = true;
            if (victim.connection != null) {
                victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
            }
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.35f, 0.65f);
        }

        // LEAD BOOTS: Every hit weighs enemies down (+75% Gravity & Slowness I for 3s — grounds flyers!)
        DuelistState vicDuelist = getDuelist(victim.getUUID());
        if (atkStats.leadBootsStacks() > 0 && vicDuelist != null && victim.isAlive()) {
            int lb = atkStats.leadBootsStacks();
            vicDuelist.leadBootsTicks = 60;
            vicDuelist.leadBootsStacks = Math.max(vicDuelist.leadBootsStacks, lb);
            double weightedGrav = Math.min(0.24, vicStats.effectiveGravity() * (1.0 + 0.75 * lb));
            setAttr(victim, Attributes.GRAVITY, weightedGrav);
            syncPlayerAttributesAndDimensions(victim, level.getServer());
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, Math.min(2, lb - 1), true, false, true));
            if (!victim.onGround()) {
                Vec3 dm = victim.getDeltaMovement();
                victim.setDeltaMovement(dm.x, Math.min(dm.y, -0.48), dm.z);
                victim.syncVelocity = true;
                if (victim.connection != null) victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
            }
            level.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY() + 0.2, victim.getZ(), 10, 0.3, 0.15, 0.3, 0.02);
            SoundHelper.sendActionBar(victim,
                    Component.literal("⛓ LEAD BOOTS — Weighed down (+Gravity)!").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
        }

        // DISARM: Every 5th melee hit (4th at 2x, 3rd at 3x+) scrambles enemy's held hotbar slot + 1.5 ❤ bonus dmg!
        if (!isProjectile && atkStats.disarmStacks() > 0 && victim.isAlive() && !applyingExtraDamage) {
            atkState.disarmHitCounter++;
            int cadence = Math.max(3, 6 - atkStats.disarmStacks());
            if (atkState.disarmHitCounter % cadence == 0) {
                int sel = victim.getInventory().getSelectedSlot();
                int targetSlot = rng.nextInt(9);
                if (targetSlot == sel) targetSlot = (sel + 1 + rng.nextInt(8)) % 9;
                ItemStack heldItem = victim.getInventory().getItem(sel).copy();
                ItemStack otherItem = victim.getInventory().getItem(targetSlot).copy();
                victim.getInventory().setItem(sel, otherItem);
                victim.getInventory().setItem(targetSlot, heldItem);
                victim.containerMenu.broadcastChanges();
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.35, 0.4, 0.35, 0.18);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.9f, 1.35f);
                SoundHelper.sendActionBar(attacker, Component.literal("✂ DISARMED " + (vicDuelist != null ? vicDuelist.name : "enemy") + "!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                SoundHelper.sendActionBar(victim, Component.literal("✂ DISARMED! Your weapon was knocked to another slot!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                applyingExtraDamage = true;
                try {
                    applyTrueDamage(level, victim, 3.0f, level.damageSources().playerAttack(attacker));
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }

        // HOT POTATO: Melee hit with Hot Potato item OR while carrying the ticking bomb passes a 6s ticking bomb!
        if (!isProjectile && vicDuelist != null && victim.isAlive()) {
            ItemStack mainHand = attacker.getMainHandItem();
            boolean usedPotatoItem = ITEM_HOT_POTATO.equals(HubItems.getItemId(mainHand));
            boolean passingActiveBomb = atkState.hotPotatoTicks > 0;
            if (usedPotatoItem || passingActiveBomb) {
                int nextTicks = passingActiveBomb ? Math.max(40, atkState.hotPotatoTicks) : 120;
                if (usedPotatoItem) {
                    mainHand.shrink(1);
                    attacker.containerMenu.broadcastChanges();
                }
                if (passingActiveBomb) {
                    atkState.hotPotatoTicks = 0;
                    atkState.hotPotatoSourceId = null;
                }
                vicDuelist.hotPotatoTicks = nextTicks;
                vicDuelist.hotPotatoSourceId = attacker.getUUID();
                level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY(0.7), victim.getZ(), 16, 0.35, 0.4, 0.35, 0.08);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.35f);
                SoundHelper.sendActionBar(attacker,
                        Component.literal("🥔 PASSED THE HOT POTATO to " + vicDuelist.name + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                SoundHelper.sendActionBar(victim,
                        Component.literal("🥔 HOT POTATO! Hit someone within " + String.format(java.util.Locale.US, "%.1f", nextTicks / 20.0) + "s or BOOM!")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }

        // VENOM BLADE: Melee hits apply light nerfed Poison I (2s) + 50% Anti-Heal for 4s (+1s per extra stack)!
        if (!isProjectile && atkStats.venomBladeStacks() > 0 && vicDuelist != null && victim.isAlive() && !attacker.getUUID().equals(victim.getUUID())) {
            int vb = atkStats.venomBladeStacks();
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0, true, true, true));
            int antiHealTicks = 80 + 20 * (vb - 1);
            vicDuelist.venomAntiHealTicks = Math.max(vicDuelist.venomAntiHealTicks, antiHealTicks);
            level.sendParticles(ParticleTypes.ITEM_SLIME, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.3, 0.35, 0.3, 0.08);
            SoundHelper.sendActionBar(victim,
                    Component.literal("☠ VENOM! Poison I (2s) & -50% Healing (" + (antiHealTicks / 20) + "s)!")
                            .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        }

        // COMBO CHAIN: Taking a hit from an enemy breaks your combo; landing consecutive hits ramps damage +15%/hit!
        if (vicDuelist != null && !attacker.getUUID().equals(victim.getUUID()) && vicDuelist.comboChainHits > 0) {
            vicDuelist.comboChainHits = 0;
            if (has(vicDuelist, RoundsPerk.COMBO_CHAIN)) {
                SoundHelper.sendActionBar(victim,
                        Component.literal("💔 Combo Chain broken!").withStyle(ChatFormatting.GRAY));
            }
        }
        if (atkStats.comboChainStacks() > 0 && !attacker.getUUID().equals(victim.getUUID()) && !applyingExtraDamage) {
            int maxCombo = 4 + atkStats.comboChainStacks();
            atkState.comboChainHits = Math.min(maxCombo, atkState.comboChainHits + 1);
            int pct = atkState.comboChainHits * 15;
            float pitch = Math.min(2.0f, 1.0f + 0.14f * atkState.comboChainHits);
            SoundHelper.play(attacker, SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, pitch);
            SoundHelper.sendActionBar(attacker,
                    Component.literal("🔥 COMBO ×" + atkState.comboChainHits + " (+" + pct + "% DMG next hit!)")
                            .withStyle(atkState.comboChainHits >= maxCombo ? ChatFormatting.GOLD : ChatFormatting.YELLOW, ChatFormatting.BOLD));
        }

        // Cactus / Thorns Barrier reflection (on melee hits taken)
        if (!isProjectile && vicStats.thornsFraction() > 0.0) {
            float reflect = (float) (dealtDamage * vicStats.thornsFraction());
            if (reflect >= 0.4f && attacker.isAlive()) {
                applyingExtraDamage = true;
                try {
                    attacker.hurtServer(level, level.damageSources().thorns(victim), reflect);
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }

        // SUPER RARE — Mirror Match: reflects 50% (stackable) of ALL damage taken (melee & projectiles!) back at the attacker!
        if (vicStats.mirrorReflectFraction() > 0.0 && !attacker.getUUID().equals(victim.getUUID()) && !applyingExtraDamage) {
            float mirrorDmg = (float) (dealtDamage * vicStats.mirrorReflectFraction());
            if (mirrorDmg >= 0.3f && attacker.isAlive()) {
                Vec3 from = victim.getEyePosition().add(0, -0.35, 0);
                Vec3 to = attacker.getEyePosition().add(0, -0.35, 0);
                int steps = Math.max(4, Math.min(20, (int) (from.distanceTo(to) * 2.5)));
                for (int i = 1; i <= steps; i++) {
                    Vec3 p = from.lerp(to, i / (double) steps);
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
                }
                level.sendParticles(ParticleTypes.ENCHANT, attacker.getX(), attacker.getY(0.5), attacker.getZ(), 14, 0.35, 0.45, 0.35, 0.15);
                SoundHelper.play(attacker, SoundEvents.AMETHYST_BLOCK_HIT, 0.85f, 1.55f);
                SoundHelper.play(victim, SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.6f);
                SoundHelper.sendActionBar(attacker,
                        Component.literal("🪞 MIRROR MATCH reflected " + String.format(java.util.Locale.ROOT, "%.1f", mirrorDmg / 2.0f) + " ❤ back at you!")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                applyingExtraDamage = true;
                try {
                    applyTrueDamage(level, attacker, mirrorDmg, level.damageSources().thorns(victim));
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.FIGHTING) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        DuelistState loser = getDuelist(victim.getUUID());
        if (loser == null || loser.eliminatedThisPoint) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        if (loser.phoenixRebirthing) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }

        ServerPlayer killer = (source.getEntity() instanceof ServerPlayer atk && !atk.getUUID().equals(victim.getUUID()))
                ? atk
                : null;
        DuelistState killerState = killer != null ? getDuelist(killer.getUUID()) : null;
        boolean soulBreakerPierce = killerState != null && has(killerState, RoundsPerk.SOUL_BREAKER);
        boolean stormPierce = stormDamageBypassingRevives;
        boolean waterExtinguish = victim.isInWater();
        ServerLevel level = victim.level();
        MinecraftServer server = level.getServer();

        // LAST BREATH: Survive a lethal hit at ½ ❤ (1 HP) with a 15-second recharge — countered by Storm, Void & Soul Breaker!
        if (has(loser, RoundsPerk.LAST_BREATH) && loser.lastBreathCooldownTicks <= 0) {
            if (!stormPierce && !soulBreakerPierce) {
                triggerLastBreath(victim, loser);
                return false;
            }
            if (server != null) {
                String cause = soulBreakerPierce ? ("☠ SOUL BREAKER (" + killerState.name + ")") : "⚡ STORM";
                broadcast(server, Component.literal(cause + " shattered ").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(loser.name).withStyle(fighterColor(loser.side), ChatFormatting.BOLD))
                        .append(Component.literal("'s Last Breath!").withStyle(ChatFormatting.RED)));
            }
            level.sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY(0.5), victim.getZ(), 24, 0.4, 0.6, 0.4, 0.12);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 0.65f);
        }
        // PHOENIX UPGRADE: Countered by Water (extinguishes flames!), Storm Circle, Void, and Soul Breaker!
        if (loser.phoenixRevivesRemaining > 0) {
            if (!stormPierce && !soulBreakerPierce && !waterExtinguish) {
                startPhoenixRebirth(victim, loser, victim.position(), level, server);
                return false;
            }
            if (server != null) {
                String cause = soulBreakerPierce
                        ? ("☠ SOUL BREAKER (" + killerState.name + ") extinguished ")
                        : (waterExtinguish ? "💧 WATER extinguished " : "⚡ STORM extinguished ");
                ChatFormatting col = waterExtinguish ? ChatFormatting.AQUA : ChatFormatting.DARK_PURPLE;
                broadcast(server, Component.literal(cause).withStyle(col, ChatFormatting.BOLD)
                        .append(Component.literal(loser.name).withStyle(fighterColor(loser.side), ChatFormatting.BOLD))
                        .append(Component.literal("'s Phoenix rebirth!").withStyle(ChatFormatting.RED)));
            }
            level.sendParticles(waterExtinguish ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.SOUL_FIRE_FLAME,
                    victim.getX(), victim.getY(0.5), victim.getZ(), 28, 0.45, 0.6, 0.45, 0.08);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                    waterExtinguish ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.9f, 1.15f);
        }

        handleFighterElimination(victim, loser, level, server, killer, victim.position());
        return false; // Never show vanilla death screen in ROUNDS!
    }

    /**
     * Eliminates {@code loser} from the current point (blasting them into VFX shards and sending them
     * to the overhead glass deck). In 3+ player FFA, the fight continues until only ONE survivor remains!
     */
    private void handleFighterElimination(
            ServerPlayer victim,
            DuelistState loser,
            ServerLevel level,
            MinecraftServer server,
            ServerPlayer killer,
            Vec3 deathPos
    ) {
        if (loser == null || loser.eliminatedThisPoint || state != State.FIGHTING) {
            return;
        }
        loser.eliminatedThisPoint = true;
        if (killer != null) {
            creditKill(killer, loser);
        }
        spawnShatterVfxShards(level, victim, loser.side);
        if (victim != null) {
            victim.setHealth(victim.getMaxHealth());
            victim.clearFire();
            victim.removeEffect(MobEffects.INVISIBILITY);
            victim.setInvisible(false);
            victim.getAbilities().mayfly = false;
            victim.getAbilities().flying = false;
            victim.onUpdateAbilities();
            victim.setGameMode(GameType.SPECTATOR);
            resyncExperience(victim);
            if (builtArena != null) {
                double sx = deathPos != null ? Math.max(builtArena.minX(), Math.min(builtArena.maxX(), deathPos.x)) : (builtArena.minX() + builtArena.maxX()) * 0.5;
                double sz = deathPos != null ? Math.max(builtArena.minZ(), Math.min(builtArena.maxZ(), deathPos.z)) : (builtArena.minZ() + builtArena.maxZ()) * 0.5;
                double sy = deathPos != null ? Math.max(builtArena.voidDeathY() + 10.0, Math.min(builtArena.maxY() + 12.0, deathPos.y + 3.5)) : builtArena.origin().getY() + 26.0;
                teleport(victim, level, new Vec3(sx, sy, sz), victim.getYRot(), 30.0f);
                SoundHelper.sendActionBar(victim,
                        Component.literal("👁 SPECTATING — Fly around the arena! Live fighter HP shown below.")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
        }

        // RAGE QUIT (3+ player FFA only): explode at death position with TNT power (breaks no blocks)!
        if (duelists.size() >= 3 && has(loser, RoundsPerk.RAGE_QUIT) && victim != null && deathPos != null) {
            rageQuitExplosion(victim, loser, server, deathPos);
            if (state != State.FIGHTING) {
                return;
            }
        }

        if (soloPractice) {
            awardPoint(loser, loser, server);
            return;
        }

        // TITAN 1-vs-EVERYONE RAID MODE:
        //  • If the TITAN dies → ALL HUNTERS win the point!
        //  • If all Hunters die → TITAN wins the point!
        if (isTitanModeActive()) {
            DuelistState titanState = getDuelist(activeTitanId);
            if (loser.uuid.equals(activeTitanId)) {
                DuelistState slayer = (killer != null && !killer.getUUID().equals(activeTitanId))
                        ? getDuelist(killer.getUUID())
                        : null;
                awardTitanHunterTeamPoint(slayer, loser, server);
                return;
            }
            List<DuelistState> aliveHunters = getAliveDuelists().stream()
                    .filter(d -> !d.uuid.equals(activeTitanId))
                    .toList();
            if (aliveHunters.isEmpty() && titanState != null) {
                awardPoint(titanState, loser, server);
            } else {
                broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                        .append(Component.literal(loser.name).withStyle(fighterColor(loser.side), ChatFormatting.BOLD))
                        .append(Component.literal(" was crushed by the TITAN! ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("(" + aliveHunters.size() + " Hunter" + (aliveHunters.size() == 1 ? "" : "s") + " left)")
                                .withStyle(ChatFormatting.YELLOW)));
                updateBossBar(server);
                syncRoundsScoreHud(server);
                FinlandiaMod.getArcadeManager().syncHudToAll(server);
            }
            return;
        }

        List<DuelistState> alive = getAliveDuelists();
        if (alive.size() == 1) {
            awardPoint(alive.get(0), loser, server);
        } else if (alive.isEmpty()) {
            awardPoint(loser, loser, server);
        } else {
            broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal(loser.name).withStyle(fighterColor(loser.side), ChatFormatting.BOLD))
                    .append(Component.literal(" shattered! ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("(" + alive.size() + " fighters left)").withStyle(ChatFormatting.YELLOW)));
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    /**
     * Called when the Allied Hunters slay the {@link RoundsPerk#TITAN}: EVERY Hunter scores +1 point!
     */
    private void awardTitanHunterTeamPoint(DuelistState slayer, DuelistState titanState, MinecraftServer server) {
        if (server == null) return;
        ServerLevel level = resolveLevel(server);
        List<DuelistState> hunters = activeDuelists().stream()
                .filter(d -> !d.uuid.equals(activeTitanId))
                .toList();
        if (hunters.isEmpty()) {
            awardPoint(titanState, titanState, server);
            return;
        }
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null && (sp.getAbilities().mayfly || sp.getAbilities().flying)) {
                sp.getAbilities().mayfly = false;
                sp.getAbilities().flying = false;
                sp.onUpdateAbilities();
            }
        }

        DuelistState topHunter = slayer != null ? slayer : hunters.get(0);
        boolean roundClaimed = false;
        for (DuelistState h : hunters) {
            h.pointWins++;
            if (h.pointWins >= settings.getPointsPerRound()) {
                roundClaimed = true;
            }
            ServerPlayer hsp = server.getPlayerList().getPlayer(h.uuid);
            if (hsp != null) {
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, hsp.getX(), hsp.getY() + 1.0, hsp.getZ(), 18, 0.4, 0.5, 0.4, 0.15);
                SoundHelper.play(hsp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.15f);
            }
        }
        String slayerNote = slayer != null ? ("Slain by " + slayer.name + "!") : "The Raid Boss fell!";

        if (roundClaimed) {
            DuelistState champion = null;
            for (DuelistState h : hunters) {
                h.roundWins++;
                if (h.roundWins >= settings.getRoundsToWin() && (champion == null || h == topHunter)) {
                    champion = h;
                }
            }
            for (DuelistState d : activeDuelists()) {
                d.pointWins = 0;
            }
            broadcast(server, Component.literal("⚔ THE TITAN HAS FALLEN! ⚔ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(slayerNote + " ALL HUNTERS won Round " + currentRoundNumber + "! ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("(" + formatRoundScore() + ")").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
            if (champion != null) {
                finishMatch(champion, server);
                return;
            }
            pendingRoundWinnerId = topHunter.uuid;
            pendingHunterTeamRoundWin = true;
            roundPauseWinnerName = "HUNTERS";
            state = State.ROUND_PAUSE;
            phaseTicksRemaining = ROUND_PAUSE_TICKS;
            launchController.clearAll(server);
            playToAll(server, SoundEvents.PLAYER_LEVELUP, 0.9f, 1.15f);
            String draftNote = settings.getDraftMode() == RoundsSettings.DraftMode.LOSER_ONLY
                    ? (titanState.name + " (TITAN) drafts a comeback Perk next...")
                    : "Perk Draft next...";
            broadcastScoreTitle(server, "⚔ THE TITAN HAS FALLEN! ⚔", slayerNote + " • " + draftNote);
            updateBossBar(server);
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
            return;
        }

        state = State.POINT_PAUSE;
        phaseTicksRemaining = POINT_PAUSE_TICKS;
        launchController.clearAll(server);
        broadcastScoreTitle(server, "⚔ TITAN SLAIN! ⚔", slayerNote + " • All Hunters score +1!");
        broadcast(server, Component.literal("⚔ THE TITAN FELL! " + slayerNote + " All Hunters scored a point! ")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal("(Points: " + formatPointScore() + ")").withStyle(ChatFormatting.GRAY)));
        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void applyTrueDamage(ServerLevel level, ServerPlayer victim, float amount, DamageSource source) {
        if (state != State.FIGHTING || amount <= 0.0f || !victim.isAlive()) return;
        DuelistState d = getDuelist(victim.getUUID());
        if (d == null || d.eliminatedThisPoint || d.phoenixRebirthing) return;
        level.broadcastEntityEvent(victim, (byte) 2);
        float nextHp = victim.getHealth() - amount;
        if (nextHp > 0.0f) {
            victim.setHealth(nextHp);
        } else {
            victim.setHealth(0.5f);
            onAllowDeath(victim, source, amount);
        }
    }

    private int lastBreathCooldownFor(DuelistState d) {
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.LAST_BREATH));
        return Math.max(120, LAST_BREATH_COOLDOWN_TICKS - 60 * (stacks - 1)); // 1x = 15s, 2x = 12s, 3x = 9s, 4x+ = 6s!
    }

    private void triggerLastBreath(ServerPlayer player, DuelistState d) {
        int lbStacks = Math.max(1, stacksOf(d, RoundsPerk.LAST_BREATH));
        int cdTicks = lastBreathCooldownFor(d);
        d.lastBreathCooldownTicks = cdTicks;
        float reviveHp = Math.min(player.getMaxHealth(), (float) lbStacks); // 1x = 1 HP (½ ❤), 2x = 2 HP (1 ❤), 3x = 3 HP!
        player.setHealth(reviveHp);
        player.clearFire();
        player.fallDistance = 0.0;
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY(0.5), player.getZ(), 30, 0.4, 0.7, 0.4, 0.35);
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.9, player.getZ(), 3, 0.25, 0.1, 0.25, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 1.7f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2f, 0.9f);
        int cdSec = Math.max(1, cdTicks / 20);
        String heartsTxt = (lbStacks == 1) ? "½ ❤" : (lbStacks % 2 == 0 ? (lbStacks / 2) + " ❤" : (lbStacks / 2) + "½ ❤");
        SoundHelper.sendActionBar(player,
                Component.literal("♥ LAST BREATH! You cling on at " + heartsTxt + " — recharges in " + cdSec + "s").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        MinecraftServer server = level.getServer();
        if (server != null) {
            broadcast(server, Component.literal("♥ ").withStyle(ChatFormatting.RED)
                    .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                    .append(Component.literal(" cheated death with Last Breath! (" + cdSec + "s cd)").withStyle(ChatFormatting.GRAY)));
        }
        pushLastBreathBar(player, d);
    }

    private void pushLastBreathBar(ServerPlayer player, DuelistState d) {
        if (player == null || player.connection == null) return;
        if (!has(d, RoundsPerk.LAST_BREATH)) {
            resyncExperience(player);
            return;
        }
        int cd = d.lastBreathCooldownTicks;
        float maxCd = (float) lastBreathCooldownFor(d);
        float progress = cd <= 0 ? 1.0f : Math.max(0.0f, Math.min(1.0f, 1.0f - (cd / maxCd)));
        int sec = cd <= 0 ? 0 : (cd + 19) / 20;
        player.connection.send(new ClientboundSetExperiencePacket(progress, 0, sec));
    }

    private void resyncExperience(ServerPlayer player) {
        if (player == null || player.connection == null) return;
        player.connection.send(new ClientboundSetExperiencePacket(
                player.experienceProgress,
                player.totalExperience,
                player.experienceLevel
        ));
    }

    private void pushTimeBombBar(ServerPlayer player, DuelistState d) {
        if (player == null || player.connection == null) return;
        if (!has(d, RoundsPerk.TIME_BOMB)) return;
        int rem = Math.max(0, d.timeBombTicks);
        float progress = Math.max(0.0f, Math.min(1.0f, rem / (float) TIME_BOMB_INITIAL_TICKS));
        int sec = (rem + 19) / 20;
        player.connection.send(new ClientboundSetExperiencePacket(progress, 0, sec));
    }

    private void creditKill(ServerPlayer killer, DuelistState loser) {
        if (state != State.FIGHTING || killer == null || !killer.isAlive()) return;
        DuelistState kd = getDuelist(killer.getUUID());
        if (kd == null || kd.eliminatedThisPoint) return;
        ServerLevel level = killer.level();
        int vampStacks = stacksOf(kd, RoundsPerk.VAMPIRE_KILLER);
        if (vampStacks > 0) {
            killer.heal(4.0f * vampStacks);
            int spdAmp = Math.min(3, vampStacks); // 1x = Speed II, 2x = Speed III, 3x = Speed IV
            killer.addEffect(new MobEffectInstance(MobEffects.SPEED, 60 * vampStacks, spdAmp, true, true, true));
            level.sendParticles(ParticleTypes.HEART, killer.getX(), killer.getY() + 1.6, killer.getZ(), 8, 0.35, 0.3, 0.35, 0.0);
            SoundHelper.play(killer, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.6f);
            SoundHelper.sendActionBar(killer,
                    Component.literal("🩸 Vampire feast! +" + (2 * vampStacks) + " ❤ & Speed " + romanNumeral(spdAmp + 1)).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        if (has(kd, RoundsPerk.TIME_BOMB)) {
            kd.timeBombTicks = Math.max(kd.timeBombTicks, TIME_BOMB_KILL_RESET_TICKS);
            pushTimeBombBar(killer, kd);
            SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.5f);
            SoundHelper.sendActionBar(killer,
                    Component.literal("⏱ KILL! Time Bomb reset to 15s!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        // ONE-PUNCH MAN: Every kill recharges +1 One Punch so you can chain kills in multi-player FFA!
        if (has(kd, RoundsPerk.ONE_PUNCH_MAN)) {
            kd.onePunchesUsed = Math.max(0, kd.onePunchesUsed - 1);
            kd.onePunchUsed = false;
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, killer.getX(), killer.getY(0.5), killer.getZ(), 16, 0.35, 0.5, 0.35, 0.25);
            SoundHelper.play(killer, SoundEvents.ANVIL_LAND, 0.6f, 1.75f);
            SoundHelper.sendActionBar(killer,
                    Component.literal("👊 KILL! ONE PUNCH RECHARGED!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        // Multi-player FFA (3+ players) kill-chain recharges & Mimic perk stealing!
        if (duelists.size() >= 3) {
            if (has(kd, RoundsPerk.MAGNETIZER)) {
                kd.magnetizerCooldownUntilTick = 0L;
            }
            if (has(kd, RoundsPerk.GRAPPLE_HOOK)) {
                boolean repairedHook = false;
                for (int i = 0; i < killer.getInventory().getContainerSize(); i++) {
                    ItemStack st = killer.getInventory().getItem(i);
                    if (ITEM_GRAPPLE_HOOK.equals(HubItems.getItemId(st)) && st.getDamageValue() > 0) {
                        st.setDamageValue(Math.max(0, st.getDamageValue() - 1));
                        repairedHook = true;
                        break;
                    }
                }
                if (!repairedHook && killer.getInventory().countItem(Items.FISHING_ROD) == 0) {
                    killer.getInventory().add(createGrappleHookItem(1));
                }
            }
            if (has(kd, RoundsPerk.WEB_SHOOTER)) {
                killer.getInventory().add(createWebShooterItem(2));
            }
            if (has(kd, RoundsPerk.BLUE_SHELL)) {
                killer.getInventory().add(createBlueShellItem(1));
            }
            if (has(kd, RoundsPerk.DOMAIN_EXPANSION)) {
                killer.getInventory().add(createDomainSealItem(1));
            }
            if (has(kd, RoundsPerk.MIMIC) && loser != null && !loser.uuid.equals(kd.uuid)) {
                triggerMimicSteal(killer, kd, loser, level);
            }
            if (has(kd, RoundsPerk.SNIPER_SHOT)) {
                killer.getInventory().add(new ItemStack(Items.ARROW, 1));
                SoundHelper.sendActionBar(killer,
                        Component.literal("🎯 KILL! +1 Sniper Arrow recharged!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            if (has(kd, RoundsPerk.THE_MACE)) {
                boolean repaired = false;
                for (int i = 0; i < killer.getInventory().getContainerSize(); i++) {
                    ItemStack st = killer.getInventory().getItem(i);
                    if (st.is(Items.MACE) && st.getDamageValue() > 0) {
                        st.setDamageValue(Math.max(0, st.getDamageValue() - 1));
                        repaired = true;
                        break;
                    }
                }
                if (!repaired) {
                    killer.getInventory().add(new ItemStack(Items.WIND_CHARGE, 1));
                }
            }
            if (has(kd, RoundsPerk.DASH)) {
                for (int i = 0; i < killer.getInventory().getContainerSize(); i++) {
                    ItemStack st = killer.getInventory().getItem(i);
                    if (st.is(Items.NETHERITE_SPEAR) && st.getDamageValue() > 0) {
                        st.setDamageValue(Math.max(0, st.getDamageValue() - 1));
                        break;
                    }
                }
            }
            if (has(kd, RoundsPerk.SWAPPER)) {
                ItemStack orb = HubItems.tagged(
                        Items.SNOWBALL,
                        ITEM_SWAPPER_ORB,
                        Component.literal("Swapper Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                        List.of(Component.literal("Throw at your enemy to swap positions!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                );
                orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                killer.getInventory().add(orb);
            }
            if (has(kd, RoundsPerk.DECOY_CLONE)) {
                ItemStack decoyOrb = HubItems.tagged(
                        Items.AMETHYST_SHARD,
                        ITEM_DECOY_ORB,
                        Component.literal("Mirror Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                        List.of(Component.literal("Right-click: Invis + sprinting clone (EXPLODES if enemy hits it!)")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                );
                decoyOrb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                killer.getInventory().add(decoyOrb);
            }
            if (has(kd, RoundsPerk.GRAVITY_WELL)) {
                ItemStack vortex = HubItems.tagged(
                        Items.DRAGON_BREATH,
                        ITEM_GRAVITY_WELL,
                        Component.literal("Gravity Well").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                        List.of(Component.literal("Throw to open a Black Hole sucking enemies inward!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                );
                vortex.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                killer.getInventory().add(vortex);
            }
            killer.containerMenu.broadcastChanges();
        }
    }

    private void rageQuitExplosion(ServerPlayer victim, DuelistState d, MinecraftServer server, Vec3 pos) {
        ServerLevel level = resolveLevel(server);
        if (level == null) return;
        int rqStacks = Math.max(1, stacksOf(d, RoundsPerk.RAGE_QUIT));
        float power = Math.min(8.5f, 4.0f + 1.5f * (rqStacks - 1));
        broadcast(server, Component.literal("💥 ").withStyle(ChatFormatting.RED)
                .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                .append(Component.literal(" RAGE QUIT!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
        rageExploderId = victim.getUUID();
        try {
            level.explode(victim, pos.x, pos.y + 0.5, pos.z, power, Level.ExplosionInteraction.NONE);
        } finally {
            rageExploderId = null;
        }
    }

    private void resolveSniperHit(ServerPlayer shooter, DuelistState shooterState, ServerPlayer victim, AbstractArrow arrow) {
        shooterState.sniperArrow = null;
        ServerLevel level = victim.level();
        DamageSource ds = level.damageSources().arrow(arrow, shooter);
        arrow.discard();
        level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.5), victim.getZ(), 25, 0.3, 0.5, 0.3, 0.4);
        SoundHelper.play(shooter, SoundEvents.PLAYER_LEVELUP, 0.7f, 2.0f);
        SoundHelper.sendActionBar(shooter, Component.literal("🎯 SNIPED!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        applyTrueDamage(level, victim, victim.getHealth() + 1.0f, ds);
    }

    /**
     * Returns true if any other living opponent has an unobstructed line of sight within a ~38° cone
     * aimed at {@code angel}. Used by the Super Rare <b>Weeping Angel</b> perk!
     */
    public boolean isObservedByAnyEnemy(ServerPlayer angel, DuelistState angelState, ServerLevel level, MinecraftServer server) {
        if (angel == null || angelState == null || level == null || server == null) return false;
        Vec3 angelEye = angel.getEyePosition();
        for (DuelistState other : getAliveDuelists()) {
            if (other == angelState || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
            ServerPlayer observer = server.getPlayerList().getPlayer(other.uuid);
            if (observer == null || observer.hasDisconnected() || !observer.isAlive() || observer.level() != level) {
                continue;
            }
            // While an enemy has Darkness, they CANNOT freeze the Weeping Angel at all!
            if (observer.hasEffect(MobEffects.DARKNESS)) {
                continue;
            }
            Vec3 obsEye = observer.getEyePosition();
            Vec3 toAngel = angelEye.subtract(obsEye);
            double distSq = toAngel.lengthSqr();
            if (distSq < 1e-4 || distSq > 96.0 * 96.0) continue;
            // Blindness fog cuts vision down to ~5 blocks — if the blinded enemy can't see the Angel, it can move!
            if (observer.hasEffect(MobEffects.BLINDNESS) && distSq > 25.0) {
                continue;
            }
            Vec3 dirToAngel = toAngel.normalize();
            double dot = observer.getLookAngle().normalize().dot(dirToAngel);
            if (dot < 0.78) continue; // ~38.7 deg half-angle field of view
            HitResult hit = level.clip(new ClipContext(obsEye, angelEye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, observer));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private boolean tickNewCards(MinecraftServer server, ServerLevel level) {
        if (!pendingThor.isEmpty()) {
            List<PendingThor> batch = new ArrayList<>(pendingThor);
            pendingThor.clear();
            for (PendingThor pt : batch) {
                ServerPlayer atk = server.getPlayerList().getPlayer(pt.attacker());
                ServerPlayer vic = server.getPlayerList().getPlayer(pt.victim());
                if (atk != null && vic != null && state == State.FIGHTING) {
                    applyTrueDamage(level, vic, pt.amount(), level.damageSources().playerAttack(atk));
                }
            }
            if (state != State.FIGHTING) return true;
        }

        for (DuelistState d : new ArrayList<>(getAliveDuelists())) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (d.eliminatedThisPoint || sp == null || sp.hasDisconnected()) continue;

            // Last Breath cooldown recharge + XP bar sync (yields XP bar to Time Bomb if both are owned)
            if (d.lastBreathCooldownTicks > 0) {
                d.lastBreathCooldownTicks--;
                if (d.lastBreathCooldownTicks == 0) {
                    SoundHelper.play(sp, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.4f);
                    SoundHelper.sendActionBar(sp, Component.literal("♥ Last Breath recharged").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                }
                if (d.lastBreathCooldownTicks % 5 == 0 && !has(d, RoundsPerk.TIME_BOMB)) {
                    pushLastBreathBar(sp, d);
                }
            }

            if (d.phoenixRebirthing) continue;

            // Lava Walker: fire immunity + short-lived fire trail
            if (has(d, RoundsPerk.LAVA_WALKER)) {
                if (!sp.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                    sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, true, false, true));
                }
                if (sp.isInLava() || sp.isOnFire()) {
                    sp.clearFire();
                }
                if (tickCount % 3L == 0L && sp.onGround()) {
                    placeLavaFire(level, sp.blockPosition());
                }
            }

            // Pyromancer curse: BURNS IN WATER! (Ignites & deals doubled fire damage while wet!)
            if (has(d, RoundsPerk.PYROMANCER) && !has(d, RoundsPerk.LAVA_WALKER) && sp.isInWater()) {
                sp.setRemainingFireTicks(Math.max(sp.getRemainingFireTicks(), 40));
                if (tickCount % 4L == 0L) {
                    level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.9, sp.getZ(), 6, 0.3, 0.4, 0.3, 0.04);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 3, 0.25, 0.3, 0.25, 0.02);
                }
                if (tickCount % 15L == 0L) {
                    level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7f, 1.3f);
                    SoundHelper.sendActionBar(sp,
                            Component.literal("🔥 WATER BURNS YOU!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    // 1.0f fire damage gets doubled to 2.0f (1 heart) by Pyromancer's 2x fire vulnerability!
                    sp.hurtServer(level, level.damageSources().onFire(), 1.0f);
                    if (state != State.FIGHTING) return true;
                }
            }

            // PEARLBOUND: Infinite instant Pearlbound Pearl in inventory + detect blink teleport for +20% melee buff
            if (has(d, RoundsPerk.PEARLBOUND)) {
                if (!has(d, RoundsPerk.ONE_PUNCH_MAN)) {
                    boolean hasPearl = false;
                    for (int s = 0; s < sp.getInventory().getContainerSize(); s++) {
                        if (isPearlboundPearl(sp.getInventory().getItem(s))) {
                            hasPearl = true;
                            break;
                        }
                    }
                    if (!hasPearl) {
                        giveNextSlot(sp, 1, createPearlboundPearl());
                        sp.containerMenu.broadcastChanges();
                    }
                }
                if (d.lastTrackedPos != Vec3.ZERO && sp.position().distanceToSqr(d.lastTrackedPos) > 6.25) {
                    d.pearlboundBuffUntilTick = tickCount + 40L;
                    level.sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY(0.5), sp.getZ(), 18, 0.35, 0.6, 0.35, 0.25);
                }
            }
            d.lastTrackedPos = sp.position();

            // WEEPING ANGEL: Always Invisible + pulses 2s Darkness onto enemies every 5s + Freeze when observed (still attacks!), Speed IV & +50% dmg when unseen!
            if (has(d, RoundsPerk.WEEPING_ANGEL)) {
                if (!sp.hasEffect(MobEffects.INVISIBILITY)) {
                    sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, true, false, true));
                }
                // Every 5 seconds (100 ticks), pulse 2 seconds (40 ticks, +0.5s/extra stack) of Darkness onto every living enemy!
                if (fightElapsedTicks > 0 && fightElapsedTicks % 100 == 0) {
                    int waStacks = Math.max(1, stacksOf(d, RoundsPerk.WEEPING_ANGEL));
                    int darkTicks = 40 + 10 * (waStacks - 1);
                    boolean pulsedAny = false;
                    for (DuelistState other : getAliveDuelists()) {
                        if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                        ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                        if (enemy != null && !enemy.hasDisconnected() && enemy.isAlive() && enemy.level() == level) {
                            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, darkTicks, 0, false, false, true));
                            SoundHelper.play(enemy, SoundEvents.WARDEN_HEARTBEAT, 0.9f, 0.8f);
                            SoundHelper.sendActionBar(enemy,
                                    Component.literal("🌑 LIGHTS OUT — THE ANGEL MOVES!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                            pulsedAny = true;
                        }
                    }
                    if (pulsedAny) {
                        SoundHelper.play(sp, SoundEvents.WARDEN_HEARTBEAT, 0.7f, 1.15f);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("🌑 LIGHTS OUT (" + String.format(java.util.Locale.US, "%.1f", darkTicks / 20.0) + "s) — STRIKE NOW!")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                    }
                }

                boolean observed = isObservedByAnyEnemy(sp, d, level, server);
                if (observed) {
                    if (!d.weepingFrozen) {
                        d.weepingFrozen = true;
                        SoundHelper.play(sp, SoundEvents.STONE_PLACE, 0.9f, 0.7f);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("🗿 OBSERVED — FROZEN! (You can still attack!)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    }
                    setAttr(sp, Attributes.MOVEMENT_SPEED, 0.0);
                    setAttr(sp, Attributes.JUMP_STRENGTH, 0.0);
                    sp.removeEffect(MobEffects.SPEED);
                    Vec3 dm = sp.getDeltaMovement();
                    if (Math.abs(dm.x) > 0.001 || Math.abs(dm.z) > 0.001 || dm.y > 0.01) {
                        sp.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
                        sp.syncVelocity = true;
                        if (sp.connection != null) {
                            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        }
                    }
                } else {
                    if (d.weepingFrozen) {
                        d.weepingFrozen = false;
                        RoundsPerk.ComputedStats curStats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                        double moveSpd = curStats.noMovement()
                                ? 0.0
                                : Math.max(0.04, Math.min(0.32, 0.10000000149011612 * curStats.moveSpeedMultiplier()));
                        double jumpStr = curStats.noJump()
                                ? 0.0
                                : Math.max(0.25, Math.min(0.95, 0.41999998688697815 * curStats.jumpMultiplier()));
                        setAttr(sp, Attributes.MOVEMENT_SPEED, moveSpd);
                        setAttr(sp, Attributes.JUMP_STRENGTH, jumpStr);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("⚡ UNSEEN — Speed IV & +50% Melee Dmg!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 30, 3, true, false, true)); // Speed IV!
                }
            }

            // TIME BOMB: 20s ticking countdown on XP bar — hits 0 and YOU EXPLODE & DIE!
            if (has(d, RoundsPerk.TIME_BOMB)) {
                d.timeBombTicks--;
                if (d.timeBombTicks <= 100 || d.timeBombTicks % 5 == 0) {
                    pushTimeBombBar(sp, d);
                }
                if (d.timeBombTicks > 0 && d.timeBombTicks <= 100) {
                    int interval = d.timeBombTicks <= 40 ? 5 : 10;
                    if (d.timeBombTicks % interval == 0) {
                        float pitch = d.timeBombTicks <= 40 ? 1.8f : 1.3f;
                        SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f, pitch);
                        String secStr = String.format(java.util.Locale.US, "%.1f", d.timeBombTicks / 20.0);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("💣 TIME BOMB: " + secStr + "s!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    }
                }
                if (d.timeBombTicks <= 0) {
                    broadcast(server, Component.literal("💣 BOOM!! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                            .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                            .append(Component.literal("'s Time Bomb detonated!").withStyle(ChatFormatting.GOLD)));
                    level.explode(sp, sp.getX(), sp.getY() + 0.6, sp.getZ(), 4.5f, Level.ExplosionInteraction.NONE);
                    handleFighterElimination(sp, d, level, server, null, sp.position());
                    if (state != State.FIGHTING) return true;
                    continue;
                }
            }

            // BLIND FURY: Permanent Blindness + Darkness + Speed II + 8-block enemy sonar glow!
            if (has(d, RoundsPerk.BLIND_FURY)) {
                if (tickCount % 20L == 0L) {
                    sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, true, false, true));
                    sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, true));
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, true));
                }
                if (tickCount % 10L == 0L) {
                    double nearestDist = Double.MAX_VALUE;
                    String nearestName = null;
                    for (DuelistState other : getAliveDuelists()) {
                        if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                        ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                        if (enemy == null || enemy.hasDisconnected() || enemy.level() != level) continue;
                        double dist = enemy.distanceTo(sp);
                        if (dist <= 8.0) {
                            enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 16, 0, true, false, false));
                            if (dist < nearestDist) {
                                nearestDist = dist;
                                nearestName = other.name;
                            }
                        }
                    }
                    if (nearestName != null) {
                        SoundHelper.play(sp, SoundEvents.WARDEN_HEARTBEAT, 0.9f, 1.15f);
                        String dStr = String.format(java.util.Locale.US, "%.1f", nearestDist);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("👁 SONAR: " + nearestName + " (" + dStr + "m)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    }
                }
            }

            // SKYBOUND: Infinite regenerating Wind Charges (1 per 1.5s up to 4) + >1.5s grounded = 2 ❤/sec true fire burn!
            if (has(d, RoundsPerk.SKYBOUND)) {
                if (tickCount % 30L == 0L && !has(d, RoundsPerk.ONE_PUNCH_MAN)
                        && sp.getInventory().countItem(Items.WIND_CHARGE) < 4) {
                    sp.getInventory().add(new ItemStack(Items.WIND_CHARGE, 1));
                }
                if (sp.onGround()) {
                    d.skyboundGroundTicks++;
                    if (d.skyboundGroundTicks > 30 && (d.skyboundGroundTicks - 30) % 10 == 0) {
                        level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.2, sp.getZ(), 10, 0.35, 0.15, 0.35, 0.04);
                        SoundHelper.play(sp, SoundEvents.GENERIC_BURN, 0.7f, 1.2f);
                        SoundHelper.sendActionBar(sp,
                                Component.literal("🔥 THE FLOOR IS LAVA! GET AIRBORNE!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        applyTrueDamage(level, sp, 2.0f, level.damageSources().onFire());
                        if (state != State.FIGHTING || d.eliminatedThisPoint) {
                            if (state != State.FIGHTING) return true;
                            continue;
                        }
                    }
                } else {
                    d.skyboundGroundTicks = 0;
                }
            }

            // TITAN RAID BOSS: Seismic Stomp shockwave when landing from a 2.8+ block drop + live Boss Bar HP refresh!
            if (has(d, RoundsPerk.TITAN)) {
                if (!sp.onGround()) {
                    d.titanPeakFallDistance = Math.max(d.titanPeakFallDistance, sp.fallDistance);
                } else {
                    if (d.titanPeakFallDistance >= 2.8) {
                        RoundsPerk.TitanScaling ts = RoundsPerk.computeTitanScaling(getTitanOpponentCount());
                        double stompRadius = 5.5;
                        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY() + 0.3, sp.getZ(), 1, 0, 0, 0, 0);
                        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, sp.getX(), sp.getY() + 0.25, sp.getZ(), 28, 2.2, 0.2, 2.2, 0.08);
                        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.1f, 0.55f);
                        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 0.7f);
                        for (DuelistState other : getAliveDuelists()) {
                            if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                            ServerPlayer hunter = server.getPlayerList().getPlayer(other.uuid);
                            if (hunter == null || hunter.hasDisconnected() || !hunter.isAlive() || hunter.level() != level) continue;
                            double dist = hunter.position().distanceTo(sp.position());
                            if (dist <= stompRadius) {
                                double falloff = Math.max(0.35, 1.0 - (dist / (stompRadius + 1.0)));
                                float dmg = (float) (ts.stompDamage() * falloff);
                                Vec3 away = hunter.position().subtract(sp.position());
                                double hLen = Math.hypot(away.x, away.z);
                                double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                                double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                                hunter.setDeltaMovement(nx * 1.15 * falloff, 0.65 * falloff + 0.25, nz * 1.15 * falloff);
                                hunter.syncVelocity = true;
                                if (hunter.connection != null) {
                                    hunter.connection.send(new ClientboundSetEntityMotionPacket(hunter));
                                }
                                hunter.hurtServer(level, level.damageSources().playerAttack(sp), dmg);
                                if (state != State.FIGHTING) return true;
                            }
                        }
                    }
                    d.titanPeakFallDistance = 0.0;
                }
                if (tickCount % 5L == 0L) {
                    updateBossBar(server);
                }
            }

            // SECOND WIND: Drop below 4 ❤ (8 HP) -> instant clutch burst heal +4 ❤, Speed II & Resistance I!
            if (d.secondWindCharges > 0 && sp.isAlive() && sp.getHealth() > 0.0f && sp.getHealth() <= 8.0f) {
                d.secondWindCharges--;
                sp.heal(8.0f);
                sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false, true));
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY(0.5), sp.getZ(), 22, 0.4, 0.6, 0.4, 0.25);
                level.sendParticles(ParticleTypes.HEART, sp.getX(), sp.getY() + 1.8, sp.getZ(), 6, 0.35, 0.2, 0.35, 0.02);
                level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.35f);
                SoundHelper.sendActionBar(sp,
                        Component.literal("💨 SECOND WIND! +4 ❤, Speed II & Resistance I!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            }

            // LEAD BOOTS: Restore normal gravity when timer expires
            if (d.leadBootsTicks > 0) {
                d.leadBootsTicks--;
                if (d.leadBootsTicks == 0) {
                    d.leadBootsStacks = 0;
                    RoundsPerk.ComputedStats curStats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                    setAttr(sp, Attributes.GRAVITY, curStats.effectiveGravity());
                    syncPlayerAttributesAndDimensions(sp, server);
                }
            }

            // HOT POTATO: Ticking bomb countdown — pass on melee hit or BOOM (5 ❤)!
            if (d.hotPotatoTicks > 0) {
                d.hotPotatoTicks--;
                if (d.hotPotatoTicks % 5 == 0) {
                    level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.2, sp.getZ(), 5, 0.25, 0.3, 0.25, 0.03);
                    level.sendParticles(ParticleTypes.SMOKE, sp.getX(), sp.getY() + 1.5, sp.getZ(), 4, 0.25, 0.25, 0.25, 0.02);
                }
                int interval = d.hotPotatoTicks <= 40 ? 5 : 10;
                if (d.hotPotatoTicks > 0 && d.hotPotatoTicks % interval == 0) {
                    float pitch = d.hotPotatoTicks <= 40 ? 1.85f : 1.25f;
                    SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_HAT.value(), 0.9f, pitch);
                    SoundHelper.sendActionBar(sp,
                            Component.literal("🥔 HOT POTATO: " + String.format(java.util.Locale.US, "%.1f", d.hotPotatoTicks / 20.0) + "s — HIT SOMEONE TO PASS IT!")
                                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
                if (d.hotPotatoTicks <= 0) {
                    UUID srcId = d.hotPotatoSourceId;
                    d.hotPotatoSourceId = null;
                    ServerPlayer srcPlayer = srcId != null ? server.getPlayerList().getPlayer(srcId) : null;
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY(0.5), sp.getZ(), 1, 0, 0, 0, 0);
                    level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.15f);
                    sp.setDeltaMovement(sp.getDeltaMovement().x, 0.85, sp.getDeltaMovement().z);
                    sp.syncVelocity = true;
                    if (sp.connection != null) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    broadcast(server, Component.literal("🥔 BOOM! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                            .append(Component.literal(" got blown up by the Hot Potato!").withStyle(ChatFormatting.RED)));
                    DamageSource ds = srcPlayer != null ? level.damageSources().explosion(srcPlayer, srcPlayer) : level.damageSources().generic();
                    applyTrueDamage(level, sp, 10.0f, ds);
                    if (state != State.FIGHTING) return true;
                    continue;
                }
            }

            // VENOM BLADE ANTI-HEAL: Cuts ALL healing by 50% while active!
            if (d.venomAntiHealTicks > 0) {
                d.venomAntiHealTicks--;
                float curHp = sp.getHealth();
                if (curHp > d.lastTrackedHealth + 0.05f) {
                    float gain = curHp - d.lastTrackedHealth;
                    float reduced = Math.max(0.5f, d.lastTrackedHealth + gain * 0.5f);
                    sp.setHealth(reduced);
                    curHp = reduced;
                    level.sendParticles(ParticleTypes.ITEM_SLIME, sp.getX(), sp.getY() + 1.3, sp.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                }
                d.lastTrackedHealth = curHp;
            } else {
                d.lastTrackedHealth = sp.getHealth();
            }

            // CRUMBLE: Blocks you sprint over crack and vanish 1.5s later (respawn after 6s)!
            if (has(d, RoundsPerk.CRUMBLE) && sp.isSprinting() && sp.onGround() && builtArena != null) {
                BlockPos under = BlockPos.containing(sp.getX(), sp.getY() - 0.15, sp.getZ());
                if (!under.equals(d.lastCrumblePos)) {
                    d.lastCrumblePos = under;
                    if (!activeCrumbles.containsKey(under)
                            && under.getY() > builtArena.voidDeathY() + 1
                            && under.getY() < builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
                        BlockState bs = level.getBlockState(under);
                        if (!bs.isAir()
                                && !bs.is(Blocks.BEDROCK)
                                && !bs.is(Blocks.BARRIER)
                                && bs.getFluidState().isEmpty()
                                && !bs.getCollisionShape(level, under).isEmpty()) {
                            int crumbleStacks = Math.max(1, stacksOf(d, RoundsPerk.CRUMBLE));
                            long delay = Math.max(16L, 30L - 4L * (crumbleStacks - 1));
                            activeCrumbles.put(under.immutable(), new TrackedCrumbleBlock(under.immutable(), bs, tickCount + delay, tickCount + delay + 120L));
                            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bs),
                                    under.getX() + 0.5, under.getY() + 1.05, under.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.04);
                            level.playSound(null, under.getX() + 0.5, under.getY() + 0.5, under.getZ() + 0.5,
                                    SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.45f, 1.3f);
                        }
                    }
                }
            }

            // ONE-PUNCH MAN: Keep weapons/items locked out of hands!
            if (has(d, RoundsPerk.ONE_PUNCH_MAN) && !sp.getMainHandItem().isEmpty()) {
                sp.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }

            // Sniper: detect missed shot -> instant self-death!
            AbstractArrow sa = d.sniperArrow;
            if (sa != null) {
                boolean dead = sa.isRemoved() || !sa.isAlive();
                boolean inGround = ((AbstractArrowAccessor) sa).finlandia$isInGround();
                boolean inVoid = builtArena != null && sa.getY() < builtArena.voidDeathY();
                boolean expired = (tickCount - d.sniperArrowTick) > 200L;
                if (dead || inGround || inVoid || expired) {
                    d.sniperArrow = null;
                    if (!sa.isRemoved()) sa.discard();
                    broadcast(server, Component.literal("🎯 ").withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                            .append(Component.literal(" missed their Sniper shot and paid with their life!").withStyle(ChatFormatting.GRAY)));
                    handleFighterElimination(sp, d, level, server, null, sp.position());
                    if (state != State.FIGHTING) return true;
                }
            }
        }

        // Tick CRUMBLE blocks: crack -> vanish after 1.5s -> respawn after 6s!
        if (!activeCrumbles.isEmpty()) {
            Iterator<Map.Entry<BlockPos, TrackedCrumbleBlock>> cit = activeCrumbles.entrySet().iterator();
            while (cit.hasNext()) {
                TrackedCrumbleBlock cb = cit.next().getValue();
                if (!cb.vanished) {
                    if (tickCount % 6L == 0L) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cb.originalState),
                                cb.pos.getX() + 0.5, cb.pos.getY() + 1.02, cb.pos.getZ() + 0.5, 4, 0.28, 0.05, 0.28, 0.03);
                    }
                    if (tickCount >= cb.vanishAtTick) {
                        cb.vanished = true;
                        level.setBlock(cb.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cb.originalState),
                                cb.pos.getX() + 0.5, cb.pos.getY() + 0.5, cb.pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.08);
                        level.playSound(null, cb.pos.getX() + 0.5, cb.pos.getY() + 0.5, cb.pos.getZ() + 0.5,
                                SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.55f, 0.9f);
                    }
                } else if (tickCount >= cb.restoreAtTick) {
                    if (level.getBlockState(cb.pos).isAir()) {
                        level.setBlock(cb.pos, cb.originalState, Block.UPDATE_ALL);
                        level.sendParticles(ParticleTypes.CLOUD, cb.pos.getX() + 0.5, cb.pos.getY() + 1.05, cb.pos.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
                    }
                    cit.remove();
                }
            }
        }

        // Tick HIDDEN LANDMINES: subtle spark + enemy proximity trigger (3.5 ❤ blast + upward launch!)
        if (!activeLandmines.isEmpty()) {
            Iterator<TrackedLandmine> mit = activeLandmines.iterator();
            while (mit.hasNext()) {
                TrackedLandmine mine = mit.next();
                if (tickCount >= mine.expiresAtTick()) {
                    mit.remove();
                    continue;
                }
                if (tickCount % 10L == 0L) {
                    level.sendParticles(new DustParticleOptions(0xFF3B30, 0.7f),
                            mine.pos().x, mine.pos().y + 0.08, mine.pos().z, 1, 0.05, 0.02, 0.05, 0.0);
                }
                if (tickCount < mine.armedAtTick()) continue;
                boolean triggered = false;
                for (DuelistState other : getAliveDuelists()) {
                    if (other.uuid.equals(mine.ownerId()) || areAlliedHunters(mine.ownerId(), other.uuid)) continue;
                    ServerPlayer ep = server.getPlayerList().getPlayer(other.uuid);
                    if (ep == null || !ep.isAlive()) continue;
                    double dx = ep.getX() - mine.pos().x;
                    double dz = ep.getZ() - mine.pos().z;
                    double dy = Math.abs(ep.getY() - mine.pos().y);
                    if (dx * dx + dz * dz <= 1.65 * 1.65 && dy <= 1.6) {
                        triggered = true;
                        break;
                    }
                }
                if (triggered) {
                    mit.remove();
                    Vec3 mp = mine.pos();
                    ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(mine.ownerId());
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mp.x, mp.y + 0.4, mp.z, 1, 0, 0, 0, 0);
                    level.sendParticles(ParticleTypes.FLAME, mp.x, mp.y + 0.3, mp.z, 24, 0.6, 0.4, 0.6, 0.14);
                    level.playSound(null, mp.x, mp.y, mp.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.2f);
                    for (DuelistState other : getAliveDuelists()) {
                        if (other.uuid.equals(mine.ownerId()) || areAlliedHunters(mine.ownerId(), other.uuid)) continue;
                        ServerPlayer ep = server.getPlayerList().getPlayer(other.uuid);
                        if (ep == null || !ep.isAlive()) continue;
                        if (ep.position().distanceToSqr(mp) <= 3.8 * 3.8) {
                            Vec3 away = ep.position().subtract(mp);
                            double h = Math.hypot(away.x, away.z);
                            double nx = h > 1e-4 ? away.x / h : 0.0;
                            double nz = h > 1e-4 ? away.z / h : 0.0;
                            double kbMult = getIncomingKnockbackMultiplier(ep.getUUID());
                            ep.setDeltaMovement(nx * 0.72 * kbMult, 0.78 * Math.min(1.8, kbMult), nz * 0.72 * kbMult);
                            ep.syncVelocity = true;
                            if (ep.connection != null) ep.connection.send(new ClientboundSetEntityMotionPacket(ep));
                            DamageSource ds = ownerPlayer != null
                                    ? level.damageSources().explosion(ownerPlayer, ownerPlayer)
                                    : level.damageSources().generic();
                            applyTrueDamage(level, ep, 7.0f, ds);
                            SoundHelper.sendActionBar(ep, Component.literal("💣 BOOM! You stepped on a Landmine!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                            if (state != State.FIGHTING) return true;
                        }
                    }
                    if (ownerPlayer != null) {
                        SoundHelper.sendActionBar(ownerPlayer, Component.literal("💣 Landmine detonated!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                }
            }
        }

        // Tick BEEHIVE SWARM BEES: relentlessly chase nearest alive enemy (never owner/allies) & expire after 12s!
        if (!activeBees.isEmpty()) {
            Iterator<TrackedBee> bit = activeBees.iterator();
            while (bit.hasNext()) {
                TrackedBee tb = bit.next();
                Bee bee = tb.entity();
                if (bee == null || bee.isRemoved() || !bee.isAlive() || tickCount >= tb.expiresAtTick()) {
                    if (bee != null && !bee.isRemoved()) bee.discard();
                    bit.remove();
                    continue;
                }
                if (tickCount % 5L == 0L) {
                    ServerPlayer nearestEnemy = null;
                    double bestDistSq = Double.MAX_VALUE;
                    for (DuelistState other : getAliveDuelists()) {
                        if (other.uuid.equals(tb.ownerId()) || areAlliedHunters(tb.ownerId(), other.uuid)) continue;
                        ServerPlayer ep = server.getPlayerList().getPlayer(other.uuid);
                        if (ep == null || !ep.isAlive()) continue;
                        double d2 = ep.distanceToSqr(bee);
                        if (d2 < bestDistSq) {
                            bestDistSq = d2;
                            nearestEnemy = ep;
                        }
                    }
                    if (nearestEnemy != null) {
                        bee.setTarget(nearestEnemy);
                        bee.setPersistentAngerTarget(EntityReference.of(nearestEnemy));
                        bee.setPersistentAngerEndTime(level.getGameTime() + 200L);
                        Vec3 toward = nearestEnemy.getEyePosition().subtract(bee.position());
                        if (toward.lengthSqr() > 0.4) {
                            Vec3 step = toward.normalize().scale(0.32);
                            bee.setDeltaMovement(bee.getDeltaMovement().scale(0.55).add(step));
                        }
                    }
                }
            }
        }

        // Tick Smoke Bomb clouds: dense blinding smoke for enemies, Speed II for caster!
        if (!activeSmokeClouds.isEmpty()) {
            activeSmokeClouds.removeIf(sc -> tickCount >= sc.expiresAtTick());
            for (TrackedSmokeCloud sc : activeSmokeClouds) {
                if (tickCount % 3L == 0L) {
                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, sc.center().x, sc.center().y + 1.0, sc.center().z, 18, 2.4, 1.3, 2.4, 0.02);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, sc.center().x, sc.center().y + 0.8, sc.center().z, 12, 2.2, 1.1, 2.2, 0.02);
                }
                if (tickCount % 6L == 0L) {
                    for (DuelistState other : getAliveDuelists()) {
                        ServerPlayer p = server.getPlayerList().getPlayer(other.uuid);
                        if (p == null || p.hasDisconnected() || p.level() != level) continue;
                        if (p.position().distanceToSqr(sc.center()) <= 20.25) { // 4.5-block radius
                            if (p.getUUID().equals(sc.casterId())) {
                                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 1, true, false, true));
                            } else if (isEnemyOf(sc.casterId(), p.getUUID())) {
                                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, true, false, true));
                                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0, true, false, true));
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private void placeLavaFire(ServerLevel level, BlockPos pos) {
        if (lavaFires.size() >= LAVA_FIRE_MAX || builtArena == null || lavaFires.containsKey(pos)) return;
        BlockState at = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        if (!at.isAir() || !below.isFaceSturdy(level, pos.below(), Direction.UP) || below.is(Blocks.ICE)) {
            return;
        }
        // Never ignite flammable blocks (wool/wood/leaves) near the trail!
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (level.getBlockState(pos.offset(dx, dy, dz)).ignitedByLava()) {
                        return;
                    }
                }
            }
        }
        level.setBlock(pos, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
        lavaFires.put(pos.immutable(), tickCount + 50L + rng.nextInt(30));
    }

    private void tickLavaFires(ServerLevel level) {
        if (lavaFires.isEmpty() || level == null) return;
        Iterator<Map.Entry<BlockPos, Long>> it = lavaFires.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (!level.getBlockState(entry.getKey()).is(Blocks.FIRE)) {
                it.remove();
            } else if (tickCount >= entry.getValue()) {
                level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                it.remove();
            }
        }
    }

    private void clearLavaFires(ServerLevel level) {
        if (level != null) {
            for (BlockPos pos : lavaFires.keySet()) {
                if (level.getBlockState(pos).is(Blocks.FIRE)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        lavaFires.clear();
    }

    /**
     * Awards 1 point to {@code winner}, advancing the round (or ending the match) when thresholds are met.
     * Also callable directly by live server audits!
     */
    public void awardPoint(DuelistState winner, DuelistState loser, MinecraftServer server) {
        if (winner == null || server == null) return;
        ServerLevel level = resolveLevel(server);
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null && (sp.getAbilities().mayfly || sp.getAbilities().flying)) {
                sp.getAbilities().mayfly = false;
                sp.getAbilities().flying = false;
                sp.onUpdateAbilities();
            }
        }

        winner.pointWins++;
        ServerPlayer winPlayer = server.getPlayerList().getPlayer(winner.uuid);
        if (winPlayer != null) {
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, winPlayer.getX(), winPlayer.getY() + 1.0, winPlayer.getZ(), 18, 0.4, 0.5, 0.4, 0.15);
            SoundHelper.play(winPlayer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        }

        // Check if winner claimed this Round!
        if (winner.pointWins >= settings.getPointsPerRound()) {
            winner.roundWins++;
            for (DuelistState d : activeDuelists()) {
                d.pointWins = 0;
            }

            broadcast(server, Component.literal("★ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(winner.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" won Round " + currentRoundNumber + "! ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("(" + formatRoundScore() + ")").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

            if (winner.roundWins >= settings.getRoundsToWin()) {
                finishMatch(winner, server);
                return;
            }

            // Smooth 3-second Round Win celebration before switching maps & opening the Perk Draft!
            // In LOSER_ONLY mode, EVERY fighter except winner.uuid drafts Upgrade Cards!
            pendingRoundWinnerId = winner.uuid;
            roundPauseWinnerName = winner.name;
            state = State.ROUND_PAUSE;
            phaseTicksRemaining = ROUND_PAUSE_TICKS;
            launchController.clearAll(server);

            if (winPlayer != null) {
                level.sendParticles(ParticleTypes.FIREWORK, winPlayer.getX(), winPlayer.getY() + 1.2, winPlayer.getZ(), 24, 0.6, 0.5, 0.6, 0.14);
            }
            playToAll(server, SoundEvents.PLAYER_LEVELUP, 0.85f, 1.15f);
            String draftNote;
            if (settings.getDraftMode() == RoundsSettings.DraftMode.LOSER_ONLY && !soloPractice) {
                draftNote = duelists.size() > 2
                        ? "All other fighters draft a Perk next..."
                        : ((loser != null && loser != winner) ? loser.name : "Loser") + " drafts a Perk next...";
            } else {
                draftNote = "Perk Draft next...";
            }
            broadcastScoreTitle(
                    server,
                    "★ " + winner.name + " WON ROUND " + currentRoundNumber + "! ★",
                    formatRoundScore() + " • " + draftNote
            );
            updateBossBar(server);
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
            return;
        }

        // Otherwise pause briefly before the next point in the same round
        state = State.POINT_PAUSE;
        phaseTicksRemaining = POINT_PAUSE_TICKS;
        launchController.clearAll(server);
        broadcastScoreTitle(
                server,
                winner.name + " SCORES!",
                "Round " + currentRoundNumber + " Points: " + formatPointScore()
        );
        broadcast(server, Component.literal("⚔ " + winner.name + " scored a point! ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal("(Points: " + formatPointScore() + " • Rounds: " + formatRoundScore() + ")").withStyle(ChatFormatting.GRAY)));
        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void finishMatch(DuelistState champion, MinecraftServer server) {
        state = State.MATCH_END;
        phaseTicksRemaining = MATCH_END_TICKS;
        pendingRoundWinnerId = null;
        roundPauseWinnerName = "";
        launchController.clearAll(server);
        ServerLevel level = resolveLevel(server);

        broadcastScoreTitle(server, "✦ " + champion.name + " WINS! ✦", "Final Score: " + formatRoundScore());
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("🏆 ROUNDS CHAMPION: ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(champion.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" (" + formatRoundScore() + ")").withStyle(ChatFormatting.YELLOW)));
        for (DuelistState d : activeDuelists()) {
            broadcast(server, Component.literal("  • " + d.name + "'s Perks: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(d.formatCompactSummary()).withStyle(ChatFormatting.WHITE)));
        }
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
            level.sendParticles(ParticleTypes.FIREWORK, sp.getX(), sp.getY() + 1.5, sp.getZ(), 20, 0.8, 0.6, 0.8, 0.12);
        }
        updateBossBar(server);
        syncRoundsScoreHud(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void resetToLobby(MinecraftServer server) {
        launchController.clearAll(server);
        activeShards.clear();
        activeSmokeClouds.clear();
        state = State.LOBBY;
        duelists.clear();
        soloPractice = false;
        pendingRoundWinnerId = null;
        activeTitanId = null;
        pendingHunterTeamRoundWin = false;
        roundPauseWinnerName = "";
        currentRoundNumber = 1;
        phaseTicksRemaining = 0;

        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);
        clearPlacedRoundBlocks(level);
        RoundsArenaBuilder.clearArenaEntities(level, builtArena);

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            sendHideScoreHud(sp);
            resyncExperience(sp);
            sendToLobbyPlatform(sp, level);
        }
        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    @Override
    public void forceStop(MinecraftServer server) {
        launchController.clearAll(server);
        activeShards.clear();
        activeSmokeClouds.clear();
        activeTitanId = null;
        pendingHunterTeamRoundWin = false;
        clearPlacedRoundBlocks(resolveLevel(server));
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            sendHideScoreHud(sp);
            resyncExperience(sp);
            bossBar.removePlayer(sp);
            PlayerStateStore.resetPlayerAttributes(sp);
            sharedStates.restore(sp, server);
        }
        participants.clear();
        state = State.LOBBY;
        duelists.clear();
        soloPractice = false;
        pendingRoundWinnerId = null;
        roundPauseWinnerName = "";
        currentRoundNumber = 1;
        phaseTicksRemaining = 0;
    }

    // --- Explosive VFX Shatter Shards on Death ---

    public void spawnShatterVfxShards(ServerLevel level, ServerPlayer victim, int side) {
        if (level == null || victim == null) return;
        Vec3 center = victim.position().add(0.0, 1.0, 0.0);
        BlockState primary = switch (Math.floorMod(side, 6)) {
            case 0 -> Blocks.STAINED_GLASS.cyan().defaultBlockState();
            case 1 -> Blocks.STAINED_GLASS.red().defaultBlockState();
            case 2 -> Blocks.STAINED_GLASS.lime().defaultBlockState();
            case 3 -> Blocks.STAINED_GLASS.yellow().defaultBlockState();
            case 4 -> Blocks.STAINED_GLASS.purple().defaultBlockState();
            default -> Blocks.STAINED_GLASS.orange().defaultBlockState();
        };
        BlockState secondary = switch (Math.floorMod(side, 6)) {
            case 0 -> Blocks.SEA_LANTERN.defaultBlockState();
            case 1 -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case 2 -> Blocks.EMERALD_BLOCK.defaultBlockState();
            case 3 -> Blocks.GOLD_BLOCK.defaultBlockState();
            case 4 -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            default -> Blocks.SHROOMLIGHT.defaultBlockState();
        };
        int rgbA = switch (Math.floorMod(side, 6)) {
            case 0 -> 0x38BDF8;
            case 1 -> 0xFB7185;
            case 2 -> 0x4ADE80;
            case 3 -> 0xFACC15;
            case 4 -> 0xC084FC;
            default -> 0xFB923C;
        };
        int rgbB = (side % 2 == 0) ? 0xE0F2FE : 0xFBBF24;

        // Crisp crystal shatter burst: 3D glass/amethyst shards + end rod & firework sparkles (zero smoke clouds!)
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, primary), center.x, center.y, center.z, 65, 0.45, 0.65, 0.45, 0.35);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, secondary), center.x, center.y, center.z, 40, 0.4, 0.6, 0.4, 0.30);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 36, 0.3, 0.5, 0.3, 0.28);
        level.sendParticles(ParticleTypes.FIREWORK, center.x, center.y, center.z, 24, 0.3, 0.4, 0.3, 0.24);
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 24, 0.35, 0.5, 0.35, 0.25);

        // 28 ballistic 3D flying VFX shards blasting outward in a full sphere!
        for (int i = 0; i < 28; i++) {
            double theta = rng.nextDouble() * Math.PI * 2.0;
            double phi = (rng.nextDouble() - 0.15) * Math.PI * 0.75;
            double speed = 0.28 + rng.nextDouble() * 0.42;
            Vec3 vel = new Vec3(
                    Math.cos(theta) * Math.cos(phi) * speed,
                    Math.max(0.12, Math.sin(phi) * speed + 0.22),
                    Math.sin(theta) * Math.cos(phi) * speed
            );
            activeShards.add(new VfxShard(
                    center.add((rng.nextDouble() - 0.5) * 0.5, (rng.nextDouble() - 0.5) * 0.8, (rng.nextDouble() - 0.5) * 0.5),
                    vel,
                    (i % 3 == 0) ? secondary : primary,
                    (i % 2 == 0) ? rgbA : rgbB,
                    14 + rng.nextInt(12)
            ));
        }

        MinecraftServer server = level.getServer();
        playToAll(server, SoundEvents.GLASS_BREAK, 1.0f, 0.85f);
        playToAll(server, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.25f);
        playToAll(server, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.35f);
    }

    private void tickVfxShards(ServerLevel level) {
        if (activeShards.isEmpty()) return;
        Iterator<VfxShard> it = activeShards.iterator();
        while (it.hasNext()) {
            VfxShard s = it.next();
            s.pos = s.pos.add(s.vel);
            s.vel = s.vel.scale(0.92).add(0.0, -0.042, 0.0);
            s.lifeTicks--;

            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s.block), s.pos.x, s.pos.y, s.pos.z, 3, 0.05, 0.05, 0.05, 0.04);
            if ((s.lifeTicks & 1) == 0) {
                level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y, s.pos.z, 1, 0.02, 0.02, 0.02, 0.01);
            }
            if (s.lifeTicks <= 0) {
                level.sendParticles(ParticleTypes.CRIT, s.pos.x, s.pos.y, s.pos.z, 3, 0.08, 0.08, 0.08, 0.06);
                it.remove();
            }
        }
    }

    // --- Tick Loop ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) {
            return;
        }
        tickCount++;
        ServerLevel level = resolveLevel(server);
        if (builtArena == null) {
            return;
        }

        // Tick flying VFX shatter shards and short-lived Lava Walker fire trails smoothly across all phases
        tickVfxShards(level);
        tickLavaFires(level);

        // Prevent hunger drain in all ROUNDS phases AND clamp saturation to 0.0f so neither player
        // can EVER trigger rapid-saturation invincibility (Golden Apples still give real Regen II + Absorption!)
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (sp.getFoodData().getFoodLevel() < 20) {
                sp.getFoodData().setFoodLevel(20);
            }
            if (sp.getFoodData().getSaturationLevel() > 0.0f) {
                sp.getFoodData().setSaturation(0.0f);
            }
        }

        switch (state) {
            case LOBBY -> {
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (sp.getY() < builtArena.origin().getY() - 5) {
                        teleport(sp, level, builtArena.lobbySpawn(), 0.0f, 30.0f);
                    }
                }
                tickLobbyParkour(server, level);
            }
            case DRAFTING -> {
                tickDrafting(server, level);
                tickLobbyParkour(server, level);
            }
            case POINT_COUNTDOWN -> tickPointCountdown(server, level);
            case FIGHTING -> {
                tickFighting(server, level);
                if (state == State.FIGHTING) {
                    tickPortals(server, level);
                    tickPopCulturePerks(server, level);
                    tickSpectatorsAndHealthHud(server, level);
                }
            }
            case POINT_PAUSE -> {
                tickLobbyParkour(server, level);
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    beginPointCountdown(server);
                }
            }
            case ROUND_PAUSE -> {
                tickLobbyParkour(server, level);
                phaseTicksRemaining--;
                if (phaseTicksRemaining > 0 && phaseTicksRemaining % 20 == 0) {
                    updateBossBar(server);
                }
                if (phaseTicksRemaining <= 0) {
                    UUID roundWinner = pendingRoundWinnerId;
                    pendingRoundWinnerId = null;
                    roundPauseWinnerName = "";
                    currentRoundNumber++;
                    switchRoundMap(level, server, true);
                    beginDraftPhase(server, false, roundWinner);
                }
            }
            case MATCH_END -> {
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    resetToLobby(server);
                }
            }
        }

        if (tickCount % 20 == 0) {
            updateBossBar(server);
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void tickDrafting(MinecraftServer server, ServerLevel level) {
        draftTicksElapsed++;

        // Hold fighters gently at spawn during card picking
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                Vec3 anchor = builtArena.spawnForIndex(resolveSpawnIndex(d));
                if (sp.position().distanceToSqr(anchor) > 4.0) {
                    teleportDuelistToSpawn(sp, d, level);
                }
            }
        }

        // 2-tick delayed card screen re-send guarantees container-close packets never swallow the card UI!
        if (draftTicksElapsed == 2) {
            for (DuelistState d : activeDuelists()) {
                if (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                    if (sp != null) {
                        sendCardOfferTo(sp, d, currentDraftIsOpening);
                    }
                }
            }
        }

        // Unlimited mode (draftMaxTicks <= 0): always wait until every drafter clicks a card!
        if (draftMaxTicks <= 0) {
            return;
        }

        phaseTicksRemaining--;
        if (phaseTicksRemaining > 0 && phaseTicksRemaining % 20 == 0) {
            for (DuelistState d : activeDuelists()) {
                if (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                    if (sp != null) {
                        sendCardOfferTo(sp, d, currentDraftIsOpening);
                    }
                }
            }
        }
        if (phaseTicksRemaining <= 0) {
            for (DuelistState d : activeDuelists()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                while (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                    applyPerkSelection(sp, d, d.currentOffer.get(0), server, true);
                    if (state != State.DRAFTING) return;
                }
            }
            if (state == State.DRAFTING) {
                beginPointCountdown(server);
            }
        }
    }

    private void tickPointCountdown(MinecraftServer server, ServerLevel level) {
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                Vec3 anchor = builtArena.spawnForIndex(resolveSpawnIndex(d));
                if (sp.position().distanceToSqr(anchor) > 1.5) {
                    teleportDuelistToSpawn(sp, d, level);
                }
            }
        }

        phaseTicksRemaining--;
        if (phaseTicksRemaining == 40) {
            broadcastScoreTitle(server, "2", "Round " + currentRoundNumber + " • " + formatPointScore());
            playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.0f);
        } else if (phaseTicksRemaining == 20) {
            broadcastScoreTitle(server, "1", "Round " + currentRoundNumber + " • " + formatPointScore());
            playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.25f);
        } else if (phaseTicksRemaining <= 0) {
            state = State.FIGHTING;
            fightElapsedTicks = 0;
            // Re-sync Attributes.SCALE & dimensions once all post-teleport chunk tracking has settled,
            // and arm Double Jump flight trigger!
            for (DuelistState d : activeDuelists()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                if (sp != null) {
                    syncPlayerAttributesAndDimensions(sp, server);
                    d.lastTrackedY = sp.getY();
                    d.wasAirborne = !sp.onGround();
                    RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                    if (stats.doubleJump()) {
                        sp.getAbilities().mayfly = true;
                        sp.getAbilities().flying = false;
                        sp.onUpdateAbilities();
                    }
                }
            }
            broadcastScoreTitle(server, "⚔ FIGHT! ⚔", currentMap.getDisplayName() + " • First to " + settings.getPointsPerRound() + " pts");
            playToAll(server, SoundEvents.ENDER_DRAGON_GROWL, 0.45f, 1.45f);
            updateBossBar(server);
            syncRoundsScoreHud(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void tickFighting(MinecraftServer server, ServerLevel level) {
        fightElapsedTicks++;

        // 0. Tick Demolitionist Instant-TNT charges -> detonate & break ALL blocks!
        if (!activeDemoTnts.isEmpty()) {
            Iterator<TrackedDemoTnt> tntIt = activeDemoTnts.iterator();
            while (tntIt.hasNext()) {
                TrackedDemoTnt tracked = tntIt.next();
                if (tracked.entity == null || !tracked.entity.isAlive()) {
                    tntIt.remove();
                    continue;
                }
                tracked.fuseTicks--;
                if (tracked.fuseTicks <= 0) {
                    Vec3 pos = tracked.entity.position();
                    tracked.entity.discard();
                    tntIt.remove();
                    detonateDemolitionistTnt(level, pos, tracked.ownerId);
                    if (state != State.FIGHTING) return;
                }
            }
        }

        // 0b. Tick PendingThor true damage, Last Breath cooldown, Lava Walker fire trail & Sniper miss detection
        if (tickNewCards(server, level)) {
            return;
        }

        // 1. Tick Phoenix Rebirth, Void Knockouts, Randomizer, Birdy, Ghost, Double Jump, Bouncy Player & Berserker!
        List<ServerPlayer> duelistPlayers = new ArrayList<>(duelists.size());
        for (DuelistState d : activeDuelists()) {
            if (d.eliminatedThisPoint) {
                continue;
            }
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null && !sp.hasDisconnected()) {
                duelistPlayers.add(sp);

                if (d.phoenixRebirthing) {
                    tickPhoenixRebirth(sp, d, level, server);
                    continue;
                }

                if (sp.getY() < builtArena.voidDeathY()) {
                    launchController.cancel(sp);
                    if ((has(d, RoundsPerk.LAST_BREATH) && d.lastBreathCooldownTicks <= 0) || d.phoenixRevivesRemaining > 0) {
                        broadcast(server, Component.literal("☠ VOID pierced ").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                                .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                                .append(Component.literal("'s death-save!").withStyle(ChatFormatting.RED)));
                    }
                    handleFighterElimination(sp, d, level, server, null, sp.position());
                    if (state != State.FIGHTING) return;
                    continue;
                }

                RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());

                // Juggernaut Charge: sprint 2s to charge a Ram; colliding slams enemies for 3 hearts + huge KB!
                if (stats.juggernautChargeStacks() > 0) {
                    tickJuggernautCharge(sp, d, stats, level, server);
                    if (state != State.FIGHTING || d.eliminatedThisPoint) return;
                }

                // Parry Master: golden glowing aura while the 0.5s parry window is active!
                if (tickCount <= d.parryActiveUntilTick && tickCount % 2L == 0L) {
                    DustParticleOptions goldDust = new DustParticleOptions(0xFFD700, 1.25f);
                    for (int i = 0; i < 6; i++) {
                        double ang = (Math.PI * 2.0 * i) / 6.0 + tickCount * 0.4;
                        level.sendParticles(goldDust, sp.getX() + Math.cos(ang) * 0.75, sp.getY(0.55), sp.getZ() + Math.sin(ang) * 0.75, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                }

                // Ghost Veil expiry cleanup
                if (d.ghostTicksRemaining > 0) {
                    d.ghostTicksRemaining--;
                    if (d.ghostTicksRemaining <= 0) {
                        sp.removeEffect(MobEffects.INVISIBILITY);
                        sp.setInvisible(false);
                    }
                }

                // Double Jump: mid-air Spacebar trigger with 5s cooldown!
                if (stats.doubleJump()) {
                    if (d.doubleJumpCooldownTicks > 0) {
                        d.doubleJumpCooldownTicks--;
                        if (sp.getAbilities().mayfly || sp.getAbilities().flying) {
                            sp.getAbilities().mayfly = false;
                            sp.getAbilities().flying = false;
                            sp.onUpdateAbilities();
                        }
                    } else if (sp.getAbilities().flying) {
                        sp.getAbilities().flying = false;
                        sp.getAbilities().mayfly = false;
                        sp.onUpdateAbilities();
                        int djStacks = Math.max(1, stacksOf(d, RoundsPerk.DOUBLE_JUMP));
                        int djCd = Math.max(30, DOUBLE_JUMP_COOLDOWN_TICKS - 40 * (djStacks - 1)); // 1x = 5s, 2x = 3s, 3x+ = 1.5s!
                        double djVy = Math.min(1.05, 0.74 + 0.10 * (djStacks - 1));
                        Vec3 look = sp.getLookAngle();
                        double hLen = Math.hypot(look.x, look.z);
                        double hx = hLen > 1e-4 ? (look.x / hLen) * (0.48 + 0.08 * (djStacks - 1)) : 0.0;
                        double hz = hLen > 1e-4 ? (look.z / hLen) * (0.48 + 0.08 * (djStacks - 1)) : 0.0;
                        sp.setDeltaMovement(hx, djVy, hz);
                        sp.fallDistance = 0.0;
                        sp.syncVelocity = true;
                        if (sp.connection != null) {
                            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        }
                        d.doubleJumpCooldownTicks = djCd;
                        level.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.1, sp.getZ(), 14, 0.3, 0.08, 0.3, 0.08);
                        SoundHelper.play(sp, SoundEvents.WIND_CHARGE_BURST.value(), 0.85f, 1.35f);
                        String cdTxt = String.format(java.util.Locale.US, "%.2g", djCd / 20.0);
                        SoundHelper.sendActionBar(sp, Component.literal("✦ DOUBLE JUMP! (" + cdTxt + "s cd)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    } else if (!sp.getAbilities().mayfly && !sp.isFallFlying()) {
                        sp.getAbilities().mayfly = true;
                        sp.onUpdateAbilities();
                    }
                }

                // Bouncy Player: landing from a jump or fall automatically BOINGS you back into the air!
                double dy = sp.getY() - d.lastTrackedY;
                double effectiveVy = Math.min(dy, sp.getDeltaMovement().y);
                if (stats.bouncyPlayer()) {
                    if (d.wasAirborne && sp.onGround() && !sp.isShiftKeyDown() && d.lastTrackedVy < -0.18) {
                        int bouncyStacks = Math.max(1, stacksOf(d, RoundsPerk.BOUNCY));
                        double bounceMult = Math.min(1.35, 1.0 + 0.12 * (bouncyStacks - 1));
                        double bounceVy = Math.min(1.25, Math.max(0.54, Math.abs(d.lastTrackedVy) * 0.90) * bounceMult);
                        Vec3 cur = sp.getDeltaMovement();
                        sp.setDeltaMovement(cur.x * 1.15, bounceVy, cur.z * 1.15);
                        sp.fallDistance = 0.0;
                        sp.syncVelocity = true;
                        if (sp.connection != null) {
                            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        }
                        level.sendParticles(BouncyBallHelper.PINK_DUST, sp.getX(), sp.getY() + 0.1, sp.getZ(), 12, 0.25, 0.08, 0.25, 0.06);
                        level.sendParticles(ParticleTypes.ITEM_SLIME, sp.getX(), sp.getY() + 0.1, sp.getZ(), 8, 0.22, 0.06, 0.22, 0.08);
                        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.85f, 1.35f);
                    }
                }
                d.wasAirborne = !sp.onGround();
                d.lastTrackedVy = effectiveVy;
                d.lastTrackedY = sp.getY();

                // Berserker dynamic movement speed boost (scales up to +25% per stack as HP drops!)
                if (stats.rageBerserkerStacks() > 0 && tickCount % 5 == 0) {
                    double hpFrac = sp.getHealth() / Math.max(1.0, sp.getMaxHealth());
                    double rage = Math.max(0.0, Math.min(1.0, (1.0 - hpFrac) / 0.70));
                    double speedMult = stats.moveSpeedMultiplier() * (1.0 + 0.25 * rage * stats.rageBerserkerStacks());
                    setAttr(sp, Attributes.MOVEMENT_SPEED, Math.max(0.04, Math.min(0.32, 0.10000000149011612 * speedMult)));
                }

                // Randomizer: rotate random Good (Lv I–II) + random Bad (Lv I–II) every 5 seconds!
                if (stats.randomizerStacks() > 0
                        && (fightElapsedTicks == 1 || (fightElapsedTicks - 1) % RANDOMIZER_INTERVAL_TICKS == 0)) {
                    applyRandomizerCycle(sp, d, stats.randomizerStacks());
                }

                // Birdy: Poison while standing on the ground; immediately cleared when airborne!
                if (stats.birdyElytra()) {
                    if (sp.onGround()) {
                        d.birdyGroundPoisonActive = true;
                        if (!sp.hasEffect(MobEffects.POISON)) {
                            sp.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, true, false, true));
                        }
                    } else if (d.birdyGroundPoisonActive) {
                        d.birdyGroundPoisonActive = false;
                        if (!d.activeRandomizerEffects.contains(MobEffects.POISON)) {
                            sp.removeEffect(MobEffects.POISON);
                        }
                    }
                }

                // All Airborne Perks (Birdy, Skybound, Gravity Flip, Double Jump, Bouncy, THE MACE):
                // +1.0 Reach ONLY while high midair (>1.45 blocks above ground, so normal jumps can't cheese it!)
                if (stats.hasAirbornePerk()) {
                    boolean midair = isHighMidair(sp);
                    if (midair != d.midairBonusActive) {
                        d.midairBonusActive = midair;
                        setAttr(sp, Attributes.ENTITY_INTERACTION_RANGE, stats.effectiveReach() + (midair ? 1.0 : 0.0));
                    }
                }
            }
        }
        if (!builtArena.launchPads().isEmpty()) {
            launchController.tick(level, duelistPlayers, builtArena.launchPads(), tickCount);
        }
        tickDecoys(level, server);
        if (state != State.FIGHTING) return;
        tickGravityWells(level, server);

        // 2. Arrows: boost velocity on launch, handle Ricochet wall-bounces, AND vanish cleanly when they land!
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, builtArena.arenaBounds());
        for (AbstractArrow arrow : arrows) {
            if (!arrow.entityTags().contains("rounds_boosted")) {
                arrow.addTag("rounds_boosted");
                if (arrow.getOwner() instanceof ServerPlayer shooter) {
                    DuelistState d = getDuelist(shooter.getUUID());
                    if (d != null && has(d, RoundsPerk.SNIPER_SHOT) && !d.eliminatedThisPoint
                            && (isSniperBow(shooter.getMainHandItem()) || isSniperBow(shooter.getOffhandItem()))) {
                        arrow.addTag("rounds_sniper");
                        d.sniperArrow = arrow;
                        d.sniperArrowTick = tickCount;
                    }
                    if (d != null) {
                        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                        if (Math.abs(stats.arrowSpeedMultiplier() - 1.0) > 0.02) {
                            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(Math.min(2.4, stats.arrowSpeedMultiplier())));
                        }
                        if (stats.ricochetStacks() > 0 && !ricochetArrows.containsKey(arrow.getUUID())) {
                            int maxBounces = 3 + (stats.ricochetStacks() - 1);
                            ricochetArrows.put(arrow.getUUID(), new RicochetArrowState(
                                    shooter.getUUID(), arrow.getDeltaMovement(), 0, maxBounces, 2.0 * Math.max(0.5, stats.bowDamageMultiplier())));
                        }
                    }
                }
            }
            RicochetArrowState rState = ricochetArrows.get(arrow.getUUID());
            boolean inGround = ((AbstractArrowAccessor) arrow).finlandia$isInGround();
            if (rState != null && rState.bouncesDone < rState.maxBounces) {
                Vec3 vel = arrow.getDeltaMovement();
                if (!inGround && vel.lengthSqr() > 0.04) {
                    rState.lastVel = vel;
                    if (rState.bouncesDone > 0) {
                        level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 1, 0.02, 0.02, 0.02, 0.0);
                    }
                    // Look-ahead block hit check so fast arrows reflect cleanly BEFORE sticking!
                    Vec3 pos = arrow.position();
                    BlockHitResult lookHit = level.clip(new ClipContext(
                            pos, pos.add(vel), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow));
                    if (lookHit.getType() == HitResult.Type.BLOCK) {
                        tryRicochetArrowBounce(level, server, arrow, rState, lookHit);
                        continue;
                    }
                } else if (inGround) {
                    tryRicochetArrowBounce(level, server, arrow, rState, null);
                    continue;
                }
            }
            if (inGround) {
                ricochetArrows.remove(arrow.getUUID());
                arrow.discard();
            }
        }

        // 3. Grant +2 Arrows every 10 seconds (200 ticks) ONLY if the duelist actually has a Bow!
        if (fightElapsedTicks > 0 && fightElapsedTicks % ARROW_REGEN_INTERVAL_TICKS == 0) {
            for (ServerPlayer sp : duelistPlayers) {
                if (sp.getInventory().countItem(Items.BOW) > 0) {
                    sp.getInventory().add(new ItemStack(Items.ARROW, ARROW_REGEN_AMOUNT));
                    sp.containerMenu.broadcastChanges();
                    SoundHelper.play(sp, SoundEvents.ITEM_PICKUP, 0.65f, 1.35f);
                    SoundHelper.sendActionBar(sp, Component.literal("🏹 +" + ARROW_REGEN_AMOUNT + " Arrows").withStyle(ChatFormatting.YELLOW));
                }
            }
        }

        // 4. Refresh permanent perk effects & verify Attributes.SCALE stays synced every second
        if (tickCount % 20 == 0) {
            for (DuelistState d : activeDuelists()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                if (sp != null) {
                    RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                    applyPermanentEffects(sp, stats);
                    double expectedScale = Math.min(4.0, stats.effectiveScale() + d.bonusGrowScale);
                    if (Math.abs(sp.getScale() - expectedScale) > 0.01) {
                        setAttr(sp, Attributes.SCALE, expectedScale);
                        syncPlayerAttributesAndDimensions(sp, server);
                    }
                }
            }
        }

        // 5. Shrinking Storm Circle Barrier after 1 minute (1200 ticks)!
        tickStormCircle(level, server);
    }

    public static final int STORM_START_TICKS = 60 * 20;      // 1 minute (1200 ticks)
    public static final int STORM_WARN_TICKS = 50 * 20;       // 10-second warning at 0:50
    public static final int STORM_MAIN_SHRINK_TICKS = 45 * 20; // Shrinks to 3.0m over 45s (1:00 -> 1:45)
    public static final int STORM_FINAL_CRUSH_TICKS = 15 * 20; // Final crush 3.0m -> 0.5m over 15s (1:45 -> 2:00)
    public static final double AIRBORNE_MIN_CLEARANCE = 1.45;  // Exceeds normal vanilla jump peak (1.252b)!

    /**
     * Returns true ONLY when the player is genuinely high midair (at least {@code 1.45} blocks of
     * clear air below their feet — above a normal vanilla jump's {@code 1.252}-block peak so players
     * cannot cheese airborne reach/damage bonuses by regular jumping!).
     */
    public static boolean isHighMidair(ServerPlayer player) {
        if (player == null || player.onGround()) {
            return false;
        }
        Vec3 feet = player.position();
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(
                feet.add(0.0, 0.05, 0.0),
                feet.subtract(0.0, AIRBORNE_MIN_CLEARANCE, 0.0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player
        ));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /**
     * Deterministic shrinking storm radius solver:
     * <ul>
     *   <li>{@code < 1:00}: returns {@code -1.0} (storm inactive)</li>
     *   <li>{@code 1:00 -> 1:45}: smoothly shrinks from {@code initialRadius} down to {@code 3.0} blocks</li>
     *   <li>{@code 1:45 -> 2:00}: final crush from {@code 3.0} blocks down to {@code 0.5} blocks</li>
     * </ul>
     */
    public static double computeStormRadius(int elapsedTicks, double initialRadius) {
        if (elapsedTicks < STORM_START_TICKS) {
            return -1.0;
        }
        int stormElapsed = elapsedTicks - STORM_START_TICKS;
        double startR = Math.max(8.0, initialRadius);
        if (stormElapsed <= STORM_MAIN_SHRINK_TICKS) {
            double t = stormElapsed / (double) STORM_MAIN_SHRINK_TICKS;
            return startR + (3.0 - startR) * t;
        }
        int crushElapsed = stormElapsed - STORM_MAIN_SHRINK_TICKS;
        double t = Math.min(1.0, crushElapsed / (double) STORM_FINAL_CRUSH_TICKS);
        return 3.0 + (0.5 - 3.0) * t;
    }

    private void tickStormCircle(ServerLevel level, MinecraftServer server) {
        if (builtArena == null || state != State.FIGHTING) {
            return;
        }
        double cx = (builtArena.minX() + builtArena.maxX() + 1.0) * 0.5;
        double cz = (builtArena.minZ() + builtArena.maxZ() + 1.0) * 0.5;
        double initialRadius = Math.max(18.0, Math.hypot(builtArena.maxX() - builtArena.minX(), builtArena.maxZ() - builtArena.minZ()) * 0.52);
        double minY = builtArena.voidDeathY() - 2.0;
        double maxY = builtArena.maxY() + 18.0;

        // 10-second warning at 0:50
        if (fightElapsedTicks == STORM_WARN_TICKS) {
            broadcast(server, Component.literal("⚡ STORM CIRCLE ")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                    .append(Component.literal("closing in 10 seconds! Move toward the center!").withStyle(ChatFormatting.YELLOW)));
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                SoundHelper.play(sp, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.45f, 1.35f);
            }
        }

        // Countdown banner sync during 0:50..0:59
        if (fightElapsedTicks >= STORM_WARN_TICKS && fightElapsedTicks < STORM_START_TICKS) {
            if (fightElapsedTicks % 10 == 0) {
                int secsLeft = (int) Math.ceil((STORM_START_TICKS - fightElapsedTicks) / 20.0);
                broadcastStormSync(server, new io.github.landrcy.finlandia.network.RoundsStormSyncPayload(
                        false, cx, cz, minY, maxY, initialRadius, secsLeft));
            }
            return;
        }

        double radius = computeStormRadius(fightElapsedTicks, initialRadius);
        if (radius < 0.0) {
            return;
        }

        // Storm Activation at exactly 1:00!
        if (fightElapsedTicks == STORM_START_TICKS) {
            broadcast(server, Component.literal("⚡ THE STORM CIRCLE IS CLOSING! ")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                    .append(Component.literal("Stay inside the glowing purple ring!").withStyle(ChatFormatting.LIGHT_PURPLE)));
            for (ServerPlayer sp : getOnlineParticipants(server)) {
                SoundHelper.sendTitle(sp,
                        Component.literal("⚡ STORM CLOSING").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                        Component.literal("Stay inside the safe circle!").withStyle(ChatFormatting.YELLOW),
                        5, 40, 10);
                SoundHelper.play(sp, SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 0.85f);
            }
        }

        // Sync 3D translucent Storm Wall smoothly every 2 ticks to all ROUNDS clients
        if (fightElapsedTicks % 2 == 0) {
            broadcastStormSync(server, new io.github.landrcy.finlandia.network.RoundsStormSyncPayload(
                    true, cx, cz, minY, maxY, radius, 0));
        }

        // Ambient glowing storm sparks along the circular perimeter every 6 ticks
        if (fightElapsedTicks % 6 == 0) {
            var stormDust = new net.minecraft.core.particles.DustParticleOptions(0xA855F7, 1.35f);
            int ringSamples = Math.max(12, Math.min(32, (int) (radius * 1.4)));
            double baseY = builtArena.origin().getY() + 1.5;
            for (int i = 0; i < ringSamples; i++) {
                double ang = (i / (double) ringSamples) * Math.PI * 2.0 + (fightElapsedTicks * 0.03);
                double px = cx + Math.cos(ang) * radius;
                double pz = cz + Math.sin(ang) * radius;
                level.sendParticles(stormDust, px, baseY + (i % 4) * 1.8, pz, 1, 0.05, 0.35, 0.05, 0.0);
            }
        }

        // Damage fighters caught OUTSIDE the storm circle every 1 second (20 ticks)
        if (fightElapsedTicks % 20 == 0) {
            float stormDmg = radius <= 6.0 ? 3.0f : 2.0f; // 1.0 ❤/s normal -> 1.5 ❤/s endgame crush!
            for (DuelistState d : getAliveDuelists()) {
                if (d.eliminatedThisPoint || d.phoenixRebirthing) continue;
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                if (sp == null || sp.hasDisconnected() || !sp.isAlive() || sp.level() != level) continue;
                double dist = Math.hypot(sp.getX() - cx, sp.getZ() - cz);
                if (dist > radius) {
                    level.sendParticles(ParticleTypes.WITCH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 10, 0.3, 0.5, 0.3, 0.06);
                    SoundHelper.play(sp, SoundEvents.GUARDIAN_ATTACK, 0.7f, 1.45f);
                    SoundHelper.sendActionBar(sp,
                            Component.literal(String.format("⚡ STORM DAMAGE! Get inside the circle! (%.1fm)", radius))
                                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                    stormDamageBypassingRevives = true;
                    try {
                        applyTrueDamage(level, sp, stormDmg, level.damageSources().magic());
                    } finally {
                        stormDamageBypassingRevives = false;
                    }
                    if (state != State.FIGHTING) return;
                }
            }
        }
    }

    private void broadcastStormSync(MinecraftServer server, io.github.landrcy.finlandia.network.RoundsStormSyncPayload payload) {
        if (server == null) return;
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (ServerPlayNetworking.canSend(sp, io.github.landrcy.finlandia.network.RoundsStormSyncPayload.TYPE)) {
                ServerPlayNetworking.send(sp, payload);
            }
        }
    }

    /**
     * Triggers the <b>Phoenix</b> rebirth animation:
     * <ol>
     *   <li>Ticks 0–13: Blazing fire particles explode outward in a full sphere.</li>
     *   <li>Ticks 14–29: Those particles swirl and converge back together toward the center.</li>
     *   <li>Tick 30: Rebirth explosion bursts outward and revives the player with <b>50% less Max HP</b>!</li>
     * </ol>
     */
    public void startPhoenixRebirth(ServerPlayer player, DuelistState d, Vec3 anchor, ServerLevel level, MinecraftServer server) {
        d.phoenixRevivesRemaining = Math.max(0, d.phoenixRevivesRemaining - 1);
        d.phoenixRevivesUsed++;
        d.phoenixRebirthing = true;
        d.phoenixRebirthTicks = 0;
        d.phoenixAnchor = anchor;

        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.setInvisible(true);
        player.setPermanentlyInvulnerable(true);
        teleport(player, level, anchor, player.getYRot(), player.getXRot());

        Vec3 center = anchor.add(0.0, 1.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 55, 0.4, 0.6, 0.4, 0.28);
        level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 22, 0.35, 0.5, 0.35, 0.16);
        level.sendParticles(ParticleTypes.FIREWORK, center.x, center.y, center.z, 24, 0.3, 0.4, 0.3, 0.22);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BLAZE_DEATH, SoundSource.PLAYERS, 1.0f, 1.2f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.85f);

        broadcast(server, Component.literal("🔥 " + d.name + " ignited Phoenix Rebirth!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    private void tickPhoenixRebirth(ServerPlayer player, DuelistState d, ServerLevel level, MinecraftServer server) {
        d.phoenixRebirthTicks++;
        player.setDeltaMovement(Vec3.ZERO);
        if (player.position().distanceToSqr(d.phoenixAnchor) > 0.25) {
            teleport(player, level, d.phoenixAnchor, player.getYRot(), player.getXRot());
        }
        Vec3 center = d.phoenixAnchor.add(0.0, 1.0, 0.0);

        if (d.phoenixRebirthTicks < 14) {
            // Phase 1: Blazing particle burst expanding outward
            double radius = 0.4 + (d.phoenixRebirthTicks / 14.0) * 2.6;
            for (int i = 0; i < 14; i++) {
                double angle = (i * (Math.PI * 2.0 / 14.0)) + d.phoenixRebirthTicks * 0.22;
                double yOff = Math.sin(angle * 2.0 + d.phoenixRebirthTicks * 0.3) * (radius * 0.45);
                double px = center.x + Math.cos(angle) * radius;
                double py = center.y + yOff;
                double pz = center.z + Math.sin(angle) * radius;
                level.sendParticles((i % 3 == 0) ? ParticleTypes.LAVA : ParticleTypes.FLAME, px, py, pz, 1, 0.04, 0.04, 0.04, 0.01);
            }
        } else if (d.phoenixRebirthTicks < PHOENIX_REBIRTH_TICKS) {
            // Phase 2: Particles spiral and converge back together toward the rebirth core!
            double progress = (d.phoenixRebirthTicks - 14) / (double) (PHOENIX_REBIRTH_TICKS - 14);
            double radius = Math.max(0.15, (1.0 - progress) * 3.0);
            for (int i = 0; i < 18; i++) {
                double angle = (i * (Math.PI * 2.0 / 18.0)) - d.phoenixRebirthTicks * 0.38;
                double yOff = Math.cos(angle * 2.0) * (radius * 0.5);
                double px = center.x + Math.cos(angle) * radius;
                double py = center.y + yOff;
                double pz = center.z + Math.sin(angle) * radius;
                level.sendParticles((i % 4 == 0) ? ParticleTypes.END_ROD : ParticleTypes.FLAME, px, py, pz, 1, 0.02, 0.02, 0.02, 0.01);
            }
            if (d.phoenixRebirthTicks % 4 == 0) {
                float pitch = 0.85f + (float) (progress * 0.95);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, pitch);
            }
        } else {
            // Phase 3: REBIRTH EXPLOSION & REVIVE WITH 50% LESS MAX HP!
            d.phoenixRebirthing = false;
            d.phoenixRebirthTicks = 0;

            double currentMax = player.getMaxHealth();
            double revivedMaxHp = Math.max(2.0, currentMax * 0.5);
            setAttr(player, Attributes.MAX_HEALTH, revivedMaxHp);
            player.setHealth((float) revivedMaxHp);
            player.setInvisible(false);
            player.setPermanentlyInvulnerable(false);
            player.setInvulnerableTime(10);
            player.clearFire();
            syncPlayerAttributesAndDimensions(player, server);

            // Massive fiery rebirth explosion burst!
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 90, 0.5, 0.6, 0.5, 0.36);
            level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 35, 0.5, 0.6, 0.5, 0.22);
            level.sendParticles(ParticleTypes.FIREWORK, center.x, center.y, center.z, 40, 0.4, 0.5, 0.4, 0.30);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, center.x, center.y, center.z, 32, 0.4, 0.6, 0.4, 0.25);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.05f);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 1.15f);

            // Knock back nearby enemy cleanly without griefing arena blocks
            AABB blastBox = new AABB(center.x - 4.5, center.y - 3.0, center.z - 4.5,
                    center.x + 4.5, center.y + 3.5, center.z + 4.5);
            for (ServerPlayer other : level.getEntitiesOfClass(ServerPlayer.class, blastBox)) {
                DuelistState oState = getDuelist(other.getUUID());
                if (!other.getUUID().equals(player.getUUID()) && oState != null && !oState.eliminatedThisPoint && !other.isSpectator()) {
                    FireballRules.applyFireballKnockback(other, center, 4.5, 1.15, 0.55);
                }
            }

            broadcast(server, Component.literal("🔥 ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(d.name).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(" rose from the ashes! (" + String.format(java.util.Locale.ROOT, "%.1f", revivedMaxHp / 2.0) + " ❤ Max HP)")
                            .withStyle(ChatFormatting.RED)));
        }
    }

    /**
     * Rotates the <b>Randomizer</b> upgrade every 5 seconds: clears previous Randomizer effects
     * and applies 1 random Good effect (Level I–II, 5s) + 1 random Bad effect (Level I–II, 5s).
     */
    private void applyRandomizerCycle(ServerPlayer player, DuelistState d, int stacks) {
        for (Holder<MobEffect> old : d.activeRandomizerEffects) {
            if (!(old.equals(MobEffects.POISON) && d.birdyGroundPoisonActive)) {
                player.removeEffect(old);
            }
        }
        d.activeRandomizerEffects.clear();

        int pairs = Math.min(2, Math.max(1, stacks));
        List<String> labels = new ArrayList<>();
        List<Holder<MobEffect>> goodPool = new ArrayList<>(RANDOMIZER_GOOD_EFFECTS);
        List<Holder<MobEffect>> badPool = new ArrayList<>(RANDOMIZER_BAD_EFFECTS);
        Collections.shuffle(goodPool, rng);
        Collections.shuffle(badPool, rng);

        for (int i = 0; i < pairs; i++) {
            Holder<MobEffect> good = goodPool.get(i % goodPool.size());
            int goodAmp = rng.nextInt(2); // Level I (0) or Level II (1)
            player.addEffect(new MobEffectInstance(good, RANDOMIZER_INTERVAL_TICKS + 5, goodAmp, true, false, true));
            d.activeRandomizerEffects.add(good);

            Holder<MobEffect> bad = badPool.get(i % badPool.size());
            int badAmp = rng.nextInt(2); // Level I (0) or Level II (1)
            player.addEffect(new MobEffectInstance(bad, RANDOMIZER_INTERVAL_TICKS + 5, badAmp, true, false, true));
            d.activeRandomizerEffects.add(bad);

            labels.add("§a+" + formatEffectName(good, goodAmp) + " §7/ §c-" + formatEffectName(bad, badAmp));
        }

        SoundHelper.play(player, SoundEvents.BREWING_STAND_BREW, 0.55f, 1.35f);
        SoundHelper.sendActionBar(player, Component.literal("🎲 Randomizer: " + String.join(" §7• ", labels)));
    }

    private static String formatEffectName(Holder<MobEffect> effect, int amp) {
        String name = effect.value().getDisplayName().getString();
        return name + (amp == 0 ? " I" : " II");
    }

    // --- Left-Side ROUNDS Circle Scoreboard HUD Sync ---

    private void syncRoundsScoreHud(MinecraftServer server) {
        if (server == null) return;
        boolean show = (state != State.LOBBY && !duelists.isEmpty());
        if (state != State.FIGHTING) {
            broadcastStormSync(server, io.github.landrcy.finlandia.network.RoundsStormSyncPayload.inactive());
        }
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (!ServerPlayNetworking.canSend(sp, RoundsScoreHudPayload.TYPE)) {
                continue;
            }
            if (!show) {
                ServerPlayNetworking.send(sp, RoundsScoreHudPayload.hidePacket());
                continue;
            }
            List<RoundsScoreHudPayload.PlayerScoreEntry> entries = new ArrayList<>(duelists.size());
            for (DuelistState d : duelists) {
                entries.add(new RoundsScoreHudPayload.PlayerScoreEntry(
                        d.name,
                        d.roundWins,
                        d.pointWins,
                        d.formatPerkBadges(),
                        d.uuid.equals(sp.getUUID()),
                        state == State.FIGHTING && d.eliminatedThisPoint
                ));
            }
            boolean viewerSpider = hasActiveSpider(sp.getUUID());
            boolean viewerIcy = hasActiveIcy(sp.getUUID());
            ServerPlayNetworking.send(sp, new RoundsScoreHudPayload(
                    true,
                    currentMap.getDisplayName(),
                    currentRoundNumber,
                    settings.getRoundsToWin(),
                    settings.getPointsPerRound(),
                    List.copyOf(entries),
                    viewerSpider,
                    viewerIcy
            ));
        }
    }

    private void sendHideScoreHud(ServerPlayer player) {
        if (player != null && ServerPlayNetworking.canSend(player, RoundsScoreHudPayload.TYPE)) {
            ServerPlayNetworking.send(player, RoundsScoreHudPayload.hidePacket());
        }
        if (player != null && ServerPlayNetworking.canSend(player, io.github.landrcy.finlandia.network.RoundsStormSyncPayload.TYPE)) {
            ServerPlayNetworking.send(player, io.github.landrcy.finlandia.network.RoundsStormSyncPayload.inactive());
        }
    }

    // --- Public Perk Inspection Command (/rounds perks) ---

    public void showPerksCommand(ServerPlayer viewer) {
        if (state == State.LOBBY || duelists.isEmpty()) {
            viewer.sendSystemMessage(Component.literal("No active ROUNDS match — join & start a match to draft Perk Cards!")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        viewer.sendSystemMessage(Component.literal("━━━━━━ ⚔ ROUNDS PUBLIC PERK BUILDS ⚔ ━━━━━━").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (DuelistState d : activeDuelists()) {
            RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
            viewer.sendSystemMessage(Component.literal("▸ " + d.name + " ")
                    .withStyle(fighterColor(d.side), ChatFormatting.BOLD)
                    .append(Component.literal("(Rounds: " + d.roundWins + "/" + settings.getRoundsToWin()
                            + ", HP: " + String.format("%.1f", stats.effectiveMaxHealth())
                            + ", Reach: " + String.format("%.2f", stats.effectiveReach())
                            + ", Dmg: " + Math.round(stats.meleeDamageMultiplier() * 100) + "%)")
                            .withStyle(ChatFormatting.GRAY)));
            viewer.sendSystemMessage(Component.literal("   Perks: ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(d.formatCompactSummary()).withStyle(ChatFormatting.WHITE)));
        }
    }

    // --- HUD & BossBar ---

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        if (state == State.LOBBY) {
            lines.add("§6First to §e" + settings.getRoundsToWin() + " §6(" + settings.getPointsPerRound() + " pts/rd)");
            lines.add(participants.size() > 2
                    ? "§dMaps: §f6 Larger FFA Arenas (3+P!)"
                    : "§dMaps: §f6 Compact 1v1 / 6 Larger FFA");
            lines.add("§bStrength: §f" + settings.getPerkStrengthPercent() + "% §7• §bCards: §f" + settings.getCardsOffered());
            lines.add("§aMode: §f" + settings.getDraftMode().getDisplayName());
            lines.add("§7Players: §e" + participants.size() + " §7(Unlimited!) • §6★ Star to Start");
        } else {
            lines.add("§dMap: §f" + currentMap.getDisplayName());
            lines.add("§6Score: §f" + truncate(formatRoundScore(), 30) + " §7(FT" + settings.getRoundsToWin() + ")");
            lines.add("§ePoints: §f" + truncate(formatPointScore(), 28) + " §7(of " + settings.getPointsPerRound() + ")");
            DuelistState mine = getDuelist(viewer.getUUID());
            if (mine != null) {
                lines.add("§aYour Perks: §f" + truncate(mine.formatCompactSummary(), 34));
                int shown = 0;
                for (DuelistState other : duelists) {
                    if (other == mine || shown >= 2) continue;
                    lines.add("§b" + other.name + ": §f" + truncate(other.formatCompactSummary(), 30));
                    shown++;
                }
            } else {
                int shown = 0;
                for (DuelistState d : duelists) {
                    if (shown >= 3) break;
                    lines.add("§b" + d.name + ": §f" + truncate(d.formatCompactSummary(), 30));
                    shown++;
                }
            }
            lines.add("§7/rounds perks for full list");
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "ROUNDS",
                getStatusBadge(),
                lines
        );
    }

    private void updateBossBar(MinecraftServer server) {
        if (state == State.LOBBY) {
            String poolLabel = participants.size() > 2 ? "6 Larger FFA Arenas" : "18 Random Arenas";
            bossBar.setName(Component.literal("⚔ ROUNDS • Lobby (" + participants.size() + "P) • " + poolLabel + " • FT"
                    + settings.getRoundsToWin() + " ⚔")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            bossBar.setProgress(1.0f);
        } else if (state == State.ROUND_PAUSE) {
            int sec = Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0));
            bossBar.setName(Component.literal("★ " + roundPauseWinnerName + " WON ROUND " + currentRoundNumber
                    + " (" + truncate(formatRoundScore(), 32) + ") • Perk Draft in " + sec + "s ★")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) ROUND_PAUSE_TICKS)));
        } else if (state == State.DRAFTING) {
            if (draftMaxTicks <= 0) {
                bossBar.setName(Component.literal("✦ PERK DRAFT • Round " + currentRoundNumber + " (" + currentMap.getDisplayName() + ") ✦")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                bossBar.setProgress(1.0f);
            } else {
                int sec = Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0));
                bossBar.setName(Component.literal("✦ PERK DRAFT • Round " + currentRoundNumber + " (" + currentMap.getDisplayName() + ") • " + sec + "s ✦")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) Math.max(1, draftMaxTicks))));
            }
            bossBar.setColor(BossEvent.BossBarColor.PURPLE);
        } else if (isTitanModeActive() && (state == State.FIGHTING || state == State.POINT_COUNTDOWN)) {
            DuelistState titanState = getDuelist(activeTitanId);
            ServerPlayer titanSp = server.getPlayerList().getPlayer(activeTitanId);
            long aliveHunters = getAliveDuelists().stream().filter(d -> !d.uuid.equals(activeTitanId)).count();
            float hp = titanSp != null ? titanSp.getHealth() : 0.0f;
            float maxHp = titanSp != null ? Math.max(1.0f, titanSp.getMaxHealth()) : 1.0f;
            String hpStr = String.format(java.util.Locale.US, "%.0f/%.0f ❤", hp / 2.0f, maxHp / 2.0f);
            bossBar.setName(Component.literal("☠ TITAN RAID: " + (titanState != null ? titanState.name : "TITAN")
                    + " • " + hpStr + " • " + aliveHunters + " Hunter" + (aliveHunters == 1 ? "" : "s") + " Left ☠")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.RED);
            bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, hp / maxHp)));
        } else {
            bossBar.setName(Component.literal("⚔ ROUNDS • " + currentMap.getDisplayName()
                    + " • Rounds " + truncate(formatRoundScore(), 32) + " • Pts " + truncate(formatPointScore(), 20) + " ⚔")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.GREEN);
            bossBar.setProgress(1.0f);
        }
    }

    private List<DuelistState> activeDuelists() {
        return List.copyOf(duelists);
    }

    private List<DuelistState> getAliveDuelists() {
        List<DuelistState> alive = new ArrayList<>(duelists.size());
        for (DuelistState d : duelists) {
            if (!d.eliminatedThisPoint) {
                alive.add(d);
            }
        }
        return alive;
    }

    private List<ServerPlayer> getOnlineParticipants(MinecraftServer server) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null && !sp.hasDisconnected()) {
                out.add(sp);
            }
        }
        return out;
    }

    private String formatRoundScore() {
        if (duelists.isEmpty()) return "0 - 0";
        if (duelists.size() == 1) return duelists.get(0).name + " " + duelists.get(0).roundWins;
        if (duelists.size() == 2) {
            return duelists.get(0).name + " " + duelists.get(0).roundWins + " - " + duelists.get(1).roundWins + " " + duelists.get(1).name;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < duelists.size(); i++) {
            if (i > 0) sb.append(" | ");
            sb.append(duelists.get(i).name).append(" ").append(duelists.get(i).roundWins);
        }
        return sb.toString();
    }

    private String formatPointScore() {
        if (duelists.isEmpty()) return "0 - 0";
        if (duelists.size() == 1) return duelists.get(0).pointWins + "/" + settings.getPointsPerRound();
        if (duelists.size() == 2) return duelists.get(0).pointWins + " - " + duelists.get(1).pointWins;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < duelists.size(); i++) {
            if (i > 0) sb.append(" / ");
            sb.append(duelists.get(i).pointWins);
        }
        return sb.toString();
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sp.sendSystemMessage(msg);
        }
    }

    private void broadcastScoreTitle(MinecraftServer server, String title, String subtitle) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal(subtitle).withStyle(ChatFormatting.AQUA),
                    3, 30, 6
            );
        }
    }

    private void playToAll(MinecraftServer server, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.play(sp, sound, vol, pitch);
        }
    }

    private final Map<UUID, Long> parkourFinishCooldown = new HashMap<>();

    /**
     * Keeps eliminated/mid-match spectators cleanly within the arena airspace during combat
     * AND streams a live color-coded Action Bar displaying every surviving fighter's exact hearts!
     */
    private void tickSpectatorsAndHealthHud(MinecraftServer server, ServerLevel level) {
        if (builtArena == null || state != State.FIGHTING) return;

        // Build live surviving fighters' health summary once every 5 ticks
        Component healthHud = null;
        if (tickCount % 5L == 0L) {
            net.minecraft.network.chat.MutableComponent bar = Component.literal("👁 ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            int shown = 0;
            for (DuelistState d : getAliveDuelists()) {
                ServerPlayer aliveSp = server.getPlayerList().getPlayer(d.uuid);
                if (aliveSp == null || aliveSp.hasDisconnected() || !aliveSp.isAlive()) continue;
                if (shown > 0) {
                    bar.append(Component.literal("  •  ").withStyle(ChatFormatting.DARK_GRAY));
                }
                float hp = aliveSp.getHealth();
                float maxHp = Math.max(1.0f, aliveSp.getMaxHealth());
                float ratio = hp / maxHp;
                ChatFormatting hpCol = ratio > 0.6f ? ChatFormatting.GREEN : (ratio > 0.3f ? ChatFormatting.YELLOW : ChatFormatting.RED);
                bar.append(Component.literal(d.name + " ").withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                        .append(Component.literal(String.format("❤%.1f/%.0f", hp / 2.0f, maxHp / 2.0f)).withStyle(hpCol, ChatFormatting.BOLD));
                shown++;
                if (shown >= 5) break;
            }
            if (shown > 0) {
                healthHud = bar;
            }
        }

        double minX = builtArena.minX() - 12.0;
        double maxX = builtArena.maxX() + 12.0;
        double minZ = builtArena.minZ() - 12.0;
        double maxZ = builtArena.maxZ() + 12.0;
        double minY = builtArena.voidDeathY() + 4.0;
        double maxY = builtArena.maxY() + 28.0;

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            DuelistState d = getDuelist(sp.getUUID());
            boolean isSpectating = (d == null || d.eliminatedThisPoint || sp.gameMode() == GameType.SPECTATOR);
            if (!isSpectating) continue;

            if (sp.gameMode() != GameType.SPECTATOR) {
                sp.setGameMode(GameType.SPECTATOR);
            }
            if (sp.getX() < minX || sp.getX() > maxX || sp.getZ() < minZ || sp.getZ() > maxZ
                    || sp.getY() < minY || sp.getY() > maxY) {
                double cx = Math.max(minX + 2.0, Math.min(maxX - 2.0, sp.getX()));
                double cz = Math.max(minZ + 2.0, Math.min(maxZ - 2.0, sp.getZ()));
                double cy = Math.max(minY + 2.0, Math.min(maxY - 2.0, sp.getY()));
                teleport(sp, level, new Vec3(cx, cy, cz), sp.getYRot(), sp.getXRot());
            }
            if (healthHud != null) {
                SoundHelper.sendActionBar(sp, healthHud);
            }
        }
    }

    /**
     * Celebrates when a player waiting inside the enclosed ROUNDS glass lobby completes
     * the built-in 10-jump spiraling Lobby Parkour Course and lands on the Golden Finish Pad!
     */
    private void tickLobbyParkour(MinecraftServer server, ServerLevel level) {
        if (builtArena == null || tickCount % 4L != 0L) return;
        int ox = builtArena.origin().getX();
        int ly = builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y;
        int oz = builtArena.origin().getZ();
        double finX = ox + 4.5;
        double finY = ly + 6.0;
        double finZ = oz + 2.5;

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (sp.level() != level || sp.gameMode() == GameType.SPECTATOR) continue;
            if (Math.abs(sp.getX() - finX) <= 1.3 && Math.abs(sp.getZ() - finZ) <= 1.3 && Math.abs(sp.getY() - finY) <= 0.85) {
                long last = parkourFinishCooldown.getOrDefault(sp.getUUID(), -200L);
                if (tickCount - last >= 100L) {
                    parkourFinishCooldown.put(sp.getUUID(), tickCount);
                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 0.8, sp.getZ(), 24, 0.4, 0.5, 0.4, 0.3);
                    SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
                    SoundHelper.sendActionBar(sp,
                            Component.literal("★ LOBBY PARKOUR COMPLETE! ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                }
            }
        }
    }

    // =========================================================================
    //  NEW PERKS: JUGGERNAUT CHARGE, PORTAL GUN, MAGNETIZER & MIMIC (FFA)
    // =========================================================================

    private static ItemStack createPortalGunItem() {
        ItemStack gun = HubItems.tagged(
                Items.ECHO_SHARD,
                ITEM_PORTAL_GUN,
                Component.literal("🌀 Portal Gun").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(
                        Component.literal("Right-click: Shoot Blue / Orange Portal (36m)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Shift + Right-click: Clear your portals").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
                )
        );
        gun.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return gun;
    }

    private static ItemStack createMagnetizerItem() {
        ItemStack mag = HubItems.tagged(
                Items.LODESTONE,
                ITEM_MAGNETIZER,
                Component.literal("🧲 Magnetizer").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                List.of(
                        Component.literal("Right-click: YANK enemies & projectiles toward you!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Shift + Right-click: REPEL enemies & projectiles away!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
                )
        );
        mag.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return mag;
    }

    private void tickJuggernautCharge(ServerPlayer sp, DuelistState d, RoundsPerk.ComputedStats stats, ServerLevel level, MinecraftServer server) {
        float curYaw = sp.getYRot();
        double yawDiff = Math.abs(Mth.wrapDegrees(curYaw - d.juggernautLastYaw));
        d.juggernautLastYaw = curYaw;

        boolean validSprint = sp.isSprinting() && !sp.isShiftKeyDown() && yawDiff <= 38.0;
        if (!validSprint) {
            if (d.juggernautReady) {
                SoundHelper.sendActionBar(sp, Component.literal("⚡ Juggernaut Charge cancelled!").withStyle(ChatFormatting.GRAY));
            }
            d.juggernautSprintTicks = 0;
            d.juggernautReady = false;
            return;
        }

        d.juggernautSprintTicks++;
        if (!d.juggernautReady) {
            if (d.juggernautSprintTicks >= 40) {
                d.juggernautReady = true;
                level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY(0.5), sp.getZ(), 18, 0.4, 0.45, 0.4, 0.08);
                level.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.2, sp.getZ(), 12, 0.35, 0.1, 0.35, 0.06);
                SoundHelper.play(sp, SoundEvents.RAVAGER_ROAR, 0.65f, 1.35f);
                SoundHelper.sendActionBar(sp, Component.literal("🐂 JUGGERNAUT RAM READY! Slam into an enemy!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else if (d.juggernautSprintTicks % 5 == 0) {
                int pct = Math.min(99, (d.juggernautSprintTicks * 100) / 40);
                level.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.15, sp.getZ(), 3, 0.2, 0.05, 0.2, 0.02);
                SoundHelper.sendActionBar(sp, Component.literal("⚡ Charging Ram... " + pct + "%").withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        // Ready & charging! Fiery trail + slam check on nearby living enemies
        if (tickCount % 2L == 0L) {
            level.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY(0.45), sp.getZ(), 4, 0.3, 0.35, 0.3, 0.03);
            level.sendParticles(ParticleTypes.CRIT, sp.getX(), sp.getY(0.5), sp.getZ(), 2, 0.25, 0.25, 0.25, 0.02);
        }

        int stacks = Math.max(1, stats.juggernautChargeStacks());
        for (DuelistState other : activeDuelists()) {
            if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
            ServerPlayer target = server.getPlayerList().getPlayer(other.uuid);
            if (target == null || !target.isAlive() || target.isSpectator()) continue;
            double dx = target.getX() - sp.getX();
            double dz = target.getZ() - sp.getZ();
            double dy = Math.abs(target.getY() - sp.getY());
            if (dx * dx + dz * dz <= 2.15 * 2.15 && dy <= 2.25) {
                d.juggernautReady = false;
                d.juggernautSprintTicks = 0;

                Vec3 look = sp.getLookAngle();
                double hLen = Math.hypot(look.x, look.z);
                double nx = hLen > 1e-4 ? look.x / hLen : (Math.hypot(dx, dz) > 1e-4 ? dx / Math.hypot(dx, dz) : 1.0);
                double nz = hLen > 1e-4 ? look.z / hLen : (Math.hypot(dx, dz) > 1e-4 ? dz / Math.hypot(dx, dz) : 0.0);
                double kbScale = (1.75 + 0.35 * (stacks - 1)) * getIncomingKnockbackMultiplier(target.getUUID());
                float ramDmg = 6.0f * stacks; // 3 hearts per stack!

                level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.5), target.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
                level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5), target.getZ(), 22, 0.45, 0.45, 0.45, 0.16);
                level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(), 16, 0.4, 0.4, 0.4, 0.2);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.85f, 0.85f);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.PLAYERS, 1.0f, 1.0f);

                target.hurtServer(level, level.damageSources().playerAttack(sp), ramDmg);
                if (state == State.FIGHTING && !other.eliminatedThisPoint && target.isAlive() && !target.isSpectator()) {
                    target.setDeltaMovement(nx * kbScale, 0.68, nz * kbScale);
                    target.syncVelocity = true;
                    if (target.connection != null) {
                        target.connection.send(new ClientboundSetEntityMotionPacket(target));
                    }
                }
                SoundHelper.sendActionBar(sp,
                        Component.literal("🐂 JUGGERNAUT SLAM! (-" + (3 * stacks) + " ❤)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                SoundHelper.sendActionBar(target,
                        Component.literal("💥 RAMMED by " + d.name + "!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                break;
            }
        }
    }

    private InteractionResult usePortalGun(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.PORTAL_GUN));

        if (player.isShiftKeyDown()) {
            bluePortals.remove(player.getUUID());
            orangePortals.remove(player.getUUID());
            d.nextPortalOrange = false;
            SoundHelper.play(player, SoundEvents.BEACON_DEACTIVATE, 0.7f, 1.4f);
            SoundHelper.sendActionBar(player, Component.literal("🌀 Portals cleared!").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        double range = 36.0 + 12.0 * (stacks - 1);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.5f, 1.5f);
            SoundHelper.sendActionBar(player, Component.literal("🌀 Aim at a solid arena surface!").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }
        if (builtArena != null && hit.getBlockPos().getY() >= builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
            SoundHelper.sendActionBar(player, Component.literal("🌀 Cannot place portals on the lobby ceiling!").withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        boolean isOrange = d.nextPortalOrange;
        d.nextPortalOrange = !d.nextPortalOrange;
        Direction face = hit.getDirection();
        Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 center = hit.getLocation().add(normal.scale(0.55));
        PortalNode node = new PortalNode(center, normal, hit.getBlockPos().immutable(), isOrange);
        if (isOrange) {
            orangePortals.put(player.getUUID(), node);
        } else {
            bluePortals.put(player.getUUID(), node);
        }

        // Laser beam from gun to placed portal
        int beamSteps = Math.max(6, Math.min(28, (int) (eye.distanceTo(center) * 1.5)));
        var beamParticle = isOrange ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME;
        for (int i = 1; i <= beamSteps; i++) {
            Vec3 p = eye.lerp(center, i / (double) beamSteps);
            level.sendParticles(beamParticle, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        renderPortalRing(level, node);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, isOrange ? 1.45f : 1.1f);

        boolean linked = bluePortals.containsKey(player.getUUID()) && orangePortals.containsKey(player.getUUID());
        if (isOrange) {
            SoundHelper.sendActionBar(player,
                    Component.literal(linked ? "🟠 Orange Portal LINKED! Walk or shoot through!" : "🟠 Orange Portal placed!")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            SoundHelper.sendActionBar(player,
                    Component.literal(linked ? "🔵 Blue Portal LINKED! Walk or shoot through!" : "🔵 Blue Portal placed! Right-click again for 🟠 Orange!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        return InteractionResult.SUCCESS;
    }

    private void tickPortals(MinecraftServer server, ServerLevel level) {
        if (bluePortals.isEmpty() && orangePortals.isEmpty()) return;

        Set<UUID> owners = new HashSet<>(bluePortals.keySet());
        owners.addAll(orangePortals.keySet());

        boolean renderNow = (tickCount % 3L == 0L);
        for (UUID ownerId : owners) {
            DuelistState ownerState = getDuelist(ownerId);
            if (ownerState == null || ownerState.eliminatedThisPoint) {
                bluePortals.remove(ownerId);
                orangePortals.remove(ownerId);
                continue;
            }
            PortalNode blue = bluePortals.get(ownerId);
            PortalNode orange = orangePortals.get(ownerId);
            if (renderNow) {
                if (blue != null) renderPortalRing(level, blue);
                if (orange != null) renderPortalRing(level, orange);
            }
            if (blue == null || orange == null) continue;

            int stacks = Math.max(1, stacksOf(ownerState, RoundsPerk.PORTAL_GUN));
            double exitBoost = 1.0 + 0.25 * (stacks - 1);

            // 1. Warp living fighters (self AND enemies knocked into either portal!)
            for (DuelistState f : activeDuelists()) {
                if (f.eliminatedThisPoint || f.phoenixRebirthing) continue;
                ServerPlayer sp = server.getPlayerList().getPlayer(f.uuid);
                if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;
                if (entityPortalCooldownUntil.getOrDefault(sp.getUUID(), 0L) > tickCount) continue;

                Vec3 bodyMid = sp.position().add(0, sp.getBbHeight() * 0.45, 0);
                if (bodyMid.distanceToSqr(blue.center) <= 1.45 * 1.45) {
                    warpPlayerThroughPortal(sp, level, blue, orange, exitBoost);
                } else if (bodyMid.distanceToSqr(orange.center) <= 1.45 * 1.45) {
                    warpPlayerThroughPortal(sp, level, orange, blue, exitBoost);
                }
            }

            // 2. Warp projectiles (arrows, snowballs, fireballs, wind charges, pearls, potions!)
            warpProjectilesForPortal(level, blue, orange, exitBoost);
            warpProjectilesForPortal(level, orange, blue, exitBoost);
        }
    }

    private void warpPlayerThroughPortal(ServerPlayer sp, ServerLevel level, PortalNode entry, PortalNode exit, double boost) {
        entityPortalCooldownUntil.put(sp.getUUID(), tickCount + 18L);
        Vec3 curVel = sp.getDeltaMovement();
        double speed = Math.min(2.4, Math.max(0.75, curVel.length()) * boost);

        double footOffsetY = (Math.abs(exit.normal.y) < 0.5) ? -0.65 : (exit.normal.y < 0 ? -sp.getBbHeight() - 0.15 : 0.05);
        Vec3 dest = exit.center.add(exit.normal.scale(0.95)).add(0, footOffsetY, 0);
        if (builtArena != null) {
            dest = new Vec3(
                    Math.max(builtArena.minX() + 0.5, Math.min(builtArena.maxX() - 0.5, dest.x)),
                    Math.max(builtArena.voidDeathY() + 3.0, Math.min(builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 3.0, dest.y)),
                    Math.max(builtArena.minZ() + 0.5, Math.min(builtArena.maxZ() - 0.5, dest.z))
            );
        }

        float newYaw = sp.getYRot();
        if (Math.hypot(exit.normal.x, exit.normal.z) > 0.5) {
            newYaw = (float) (Math.toDegrees(Math.atan2(-exit.normal.x, exit.normal.z)));
        }

        Vec3 outVel = exit.normal.scale(speed);
        if (Math.abs(exit.normal.y) < 0.5) {
            outVel = outVel.add(0, 0.22, 0);
        }

        level.sendParticles(ParticleTypes.PORTAL, entry.center.x, entry.center.y, entry.center.z, 18, 0.35, 0.45, 0.35, 0.2);
        teleport(sp, level, dest, newYaw, sp.getXRot());
        sp.fallDistance = 0.0;
        sp.setDeltaMovement(outVel);
        sp.syncVelocity = true;
        if (sp.connection != null) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
        level.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y + 0.8, dest.z, 22, 0.35, 0.45, 0.35, 0.25);
        level.playSound(null, entry.center.x, entry.center.y, entry.center.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.75f, 1.35f);
        level.playSound(null, dest.x, dest.y, dest.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.15f);
    }

    private void warpProjectilesForPortal(ServerLevel level, PortalNode entry, PortalNode exit, double boost) {
        AABB box = new AABB(entry.center.x - 1.5, entry.center.y - 1.5, entry.center.z - 1.5,
                entry.center.x + 1.5, entry.center.y + 1.5, entry.center.z + 1.5);
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, Entity::isAlive)) {
            if (entityPortalCooldownUntil.getOrDefault(proj.getUUID(), 0L) > tickCount) continue;
            entityPortalCooldownUntil.put(proj.getUUID(), tickCount + 12L);
            double speed = Math.min(3.5, Math.max(1.15, proj.getDeltaMovement().length()) * boost);
            Vec3 dest = exit.center.add(exit.normal.scale(1.05));
            Vec3 outVel = exit.normal.scale(speed);
            proj.setPos(dest.x, dest.y, dest.z);
            proj.setDeltaMovement(outVel);
            proj.syncVelocity = true;
            level.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y, dest.z, 10, 0.2, 0.2, 0.2, 0.15);
            level.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.55f, 1.65f);
        }
    }

    private static void renderPortalRing(ServerLevel level, PortalNode node) {
        Vec3 n = node.normal;
        Vec3 up = Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = n.cross(up).normalize();
        Vec3 v = n.cross(u).normalize();
        DustParticleOptions dust = new DustParticleOptions(node.isOrange ? 0xFF7A00 : 0x00BFFF, 1.35f);
        double rx = 0.62;
        double ry = Math.abs(n.y) < 0.5 ? 0.95 : 0.62;
        for (int i = 0; i < 10; i++) {
            double ang = (Math.PI * 2.0 * i) / 10.0;
            Vec3 pt = node.center.add(u.scale(Math.cos(ang) * rx)).add(v.scale(Math.sin(ang) * ry));
            level.sendParticles(dust, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        level.sendParticles(node.isOrange ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                node.center.x, node.center.y, node.center.z, 2, 0.2, 0.25, 0.2, 0.01);
    }

    private InteractionResult activateMagnetizer(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount < d.magnetizerCooldownUntilTick) {
            int remSec = (int) Math.ceil((d.magnetizerCooldownUntilTick - tickCount) / 20.0);
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.55f, 1.4f);
            SoundHelper.sendActionBar(player,
                    Component.literal("🧲 Magnetizer recharging... (" + remSec + "s)").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.MAGNETIZER));
        int cdTicks = Math.max(70, 160 - 30 * (stacks - 1)); // 8s -> 6.5s -> 5s -> 3.5s
        d.magnetizerCooldownUntilTick = tickCount + cdTicks;

        boolean repel = player.isShiftKeyDown();
        double radius = 14.0 + 4.0 * (stacks - 1);
        Vec3 origin = player.position().add(0, 1.0, 0);

        // Expanding magnetic pulse ring VFX
        DustParticleOptions ringDust = new DustParticleOptions(repel ? 0xFF5533 : 0x38BDF8, 1.5f);
        for (int i = 0; i < 24; i++) {
            double ang = (Math.PI * 2.0 * i) / 24.0;
            double r = repel ? 2.6 : 4.2;
            level.sendParticles(ringDust, origin.x + Math.cos(ang) * r, origin.y, origin.z + Math.sin(ang) * r, 1, 0.04, 0.04, 0.04, 0.0);
        }
        level.playSound(null, origin.x, origin.y, origin.z,
                repel ? SoundEvents.BREEZE_WIND_CHARGE_BURST.value() : SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.0f, repel ? 0.85f : 1.55f);

        int pulledPlayers = 0;
        if (server != null) {
            for (DuelistState other : activeDuelists()) {
                if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer target = server.getPlayerList().getPlayer(other.uuid);
                if (target == null || !target.isAlive() || target.isSpectator()) continue;
                Vec3 tPos = target.position().add(0, 1.0, 0);
                double dist = tPos.distanceTo(origin);
                if (dist > radius || dist < 0.05) continue;

                Vec3 dir = repel ? tPos.subtract(origin).normalize() : origin.subtract(tPos).normalize();
                double strength = (repel ? (1.65 + 0.30 * (stacks - 1)) : (1.35 + 0.25 * (stacks - 1)))
                        * getIncomingKnockbackMultiplier(target.getUUID());
                double vy = repel ? 0.52 : 0.42;
                target.setDeltaMovement(dir.x * strength, Math.max(vy, dir.y * strength + 0.25), dir.z * strength);
                target.syncVelocity = true;
                if (target.connection != null) {
                    target.connection.send(new ClientboundSetEntityMotionPacket(target));
                }
                for (int s = 1; s <= 10; s++) {
                    Vec3 p = tPos.lerp(origin, s / 10.0);
                    level.sendParticles(repel ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                SoundHelper.sendActionBar(target,
                        Component.literal(repel ? "🧲 BLASTED AWAY by " + d.name + "'s Magnetizer!" : "🧲 YANKED by " + d.name + "'s Magnetizer!")
                                .withStyle(repel ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD));
                pulledPlayers++;
            }
        }

        // Also pull or deflect every nearby projectile!
        AABB projBox = new AABB(origin.x - radius, origin.y - radius, origin.z - radius,
                origin.x + radius, origin.y + radius, origin.z + radius);
        int affectedProj = 0;
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, projBox, Entity::isAlive)) {
            Vec3 pPos = proj.position();
            if (pPos.distanceTo(origin) > radius) continue;
            Vec3 dir = repel ? pPos.subtract(origin).normalize() : origin.subtract(pPos).normalize();
            double speed = Math.max(1.45, proj.getDeltaMovement().length() * 1.25);
            if (repel) {
                proj.setOwner(player);
            }
            proj.setDeltaMovement(dir.scale(speed));
            proj.syncVelocity = true;
            level.sendParticles(ParticleTypes.CRIT, pPos.x, pPos.y, pPos.z, 4, 0.1, 0.1, 0.1, 0.05);
            affectedProj++;
        }

        String cdTxt = String.format(java.util.Locale.US, "%.2g", cdTicks / 20.0);
        SoundHelper.sendActionBar(player,
                Component.literal((repel ? "🧲 MAGNETIC REPEL! (" : "🧲 MAGNETIC PULL! (")
                        + pulledPlayers + " enemies, " + affectedProj + " proj • " + cdTxt + "s cd)")
                        .withStyle(repel ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private void triggerMimicSteal(ServerPlayer killer, DuelistState kd, DuelistState loser, ServerLevel level) {
        int mimicStacks = Math.max(1, stacksOf(kd, RoundsPerk.MIMIC));
        List<RoundsPerk> stealable = new ArrayList<>();
        for (var entry : loser.pickedPerks.entrySet()) {
            RoundsPerk p = entry.getKey();
            int c = entry.getValue() != null ? entry.getValue() : 0;
            if (c > 0 && p != RoundsPerk.MIMIC && p != RoundsPerk.TITAN && !p.isInstantCard()) {
                for (int i = 0; i < c; i++) {
                    stealable.add(p);
                }
            }
        }
        if (stealable.isEmpty()) {
            SoundHelper.sendActionBar(killer,
                    Component.literal("🎭 MIMIC — " + loser.name + " had no perks to steal!").withStyle(ChatFormatting.GRAY));
            return;
        }

        Collections.shuffle(stealable, rng);
        int steals = Math.min(mimicStacks, stealable.size());
        List<String> stolenNames = new ArrayList<>(steals);
        for (int i = 0; i < steals; i++) {
            RoundsPerk stolen = stealable.get(i);
            if (!loser.removePerk(stolen)) continue;
            kd.recordPerk(stolen);
            stolenNames.add(stolen.getDisplayName());
            grantMimicPerkGearMidFight(killer, kd, stolen, level);
        }
        if (stolenNames.isEmpty()) return;

        refreshMimicAttributesMidFight(killer, kd, level);
        level.sendParticles(ParticleTypes.WITCH, killer.getX(), killer.getY(0.5), killer.getZ(), 28, 0.45, 0.65, 0.45, 0.12);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, killer.getX(), killer.getY(0.6), killer.getZ(), 20, 0.35, 0.5, 0.35, 0.25);
        SoundHelper.play(killer, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0f, 1.15f);
        SoundHelper.play(killer, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.4f);

        String joined = String.join(", ", stolenNames);
        SoundHelper.sendActionBar(killer,
                Component.literal("🎭 MIMIC STOLE [" + joined + "] from " + loser.name + "!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        MinecraftServer server = level.getServer();
        if (server != null) {
            broadcast(server, Component.literal("🎭 ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)
                    .append(Component.literal(kd.name).withStyle(fighterColor(kd.side), ChatFormatting.BOLD))
                    .append(Component.literal(" MIMIC-STOLE ").withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal("[" + joined + "]").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" from ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(loser.name).withStyle(fighterColor(loser.side), ChatFormatting.BOLD))
                    .append(Component.literal("!").withStyle(ChatFormatting.LIGHT_PURPLE)));
            syncRoundsScoreHud(server);
        }
    }

    private void refreshMimicAttributesMidFight(ServerPlayer player, DuelistState d, ServerLevel level) {
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
        double prevMax = Math.max(1.0, player.getMaxHealth());
        double newMax = stats.effectiveMaxHealth();
        double hpGain = Math.max(0.0, newMax - prevMax);
        setAttr(player, Attributes.MAX_HEALTH, newMax);
        player.setHealth((float) Math.min(newMax, player.getHealth() + hpGain));

        double playerBaseAtkSpeed = Math.max(0.16, Math.min(16.0, 4.0 * stats.attackSpeedMultiplier()));
        setAttr(player, Attributes.ATTACK_SPEED, playerBaseAtkSpeed);
        double baseMoveSpeed = stats.noMovement()
                ? 0.0
                : Math.max(0.04, Math.min(0.32, 0.10000000149011612 * stats.moveSpeedMultiplier()));
        setAttr(player, Attributes.MOVEMENT_SPEED, baseMoveSpeed);
        setAttr(player, Attributes.ENTITY_INTERACTION_RANGE, stats.effectiveReach());
        setAttr(player, Attributes.SCALE, Math.min(4.0, stats.effectiveScale() + d.bonusGrowScale));
        setAttr(player, Attributes.GRAVITY, stats.effectiveGravity());
        double baseJumpStrength = stats.noJump()
                ? 0.0
                : Math.max(0.25, Math.min(0.95, 0.41999998688697815 * stats.jumpMultiplier()));
        setAttr(player, Attributes.JUMP_STRENGTH, baseJumpStrength);
        setAttr(player, Attributes.SAFE_FALL_DISTANCE, Math.max(3.0, 3.0 * stats.safeFallMultiplier()));
        setAttr(player, Attributes.KNOCKBACK_RESISTANCE, stats.knockbackResistance());
        setAttr(player, Attributes.ARMOR_TOUGHNESS, stats.armorToughnessBonus());
        syncPlayerAttributesAndDimensions(player, level.getServer());
        applyPermanentEffects(player, stats);
    }

    private void grantMimicPerkGearMidFight(ServerPlayer player, DuelistState d, RoundsPerk stolen, ServerLevel level) {
        switch (stolen) {
            case PERKS_PACK -> {
                player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 1));
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 8));
            }
            case OLD_FAITHFUL -> player.getInventory().add(createOldFaithfulCrossbow(level, Math.max(1, stacksOf(d, RoundsPerk.OLD_FAITHFUL))));
            case BEDWARS -> {
                player.getInventory().add(new ItemStack(Items.FIRE_CHARGE, 1));
                player.getInventory().add(new ItemStack(Items.WOOL.white(), 32));
            }
            case DASH -> {
                ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR, 1);
                spear.set(DataComponents.MAX_DAMAGE, 3);
                spear.set(DataComponents.DAMAGE, 0);
                enchant(level, spear, Enchantments.LUNGE, 3);
                player.getInventory().add(spear);
            }
            case SHARP_SHOOTER -> {
                player.getInventory().add(makeUnbreakable(Items.BOW, 1));
                player.getInventory().add(new ItemStack(Items.ARROW, 2));
            }
            case PROTECTOR -> {
                ItemStack sh = new ItemStack(Items.SHIELD, 1);
                sh.set(DataComponents.MAX_DAMAGE, 3);
                sh.set(DataComponents.DAMAGE, 0);
                player.getInventory().add(sh);
            }
            case THE_MACE -> {
                ItemStack mace = new ItemStack(Items.MACE, 1);
                mace.set(DataComponents.MAX_DAMAGE, 2);
                mace.set(DataComponents.DAMAGE, 0);
                enchant(level, mace, Enchantments.WIND_BURST, 1);
                player.getInventory().add(mace);
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 1));
            }
            case SPIDER -> player.getInventory().add(new ItemStack(Items.COBWEB, 8));
            case BIRDY -> {
                player.setItemSlot(EquipmentSlot.CHEST, makeUnbreakable(Items.ELYTRA, 1));
                ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET, 5);
                fw.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
                player.getInventory().add(fw);
            }
            case DEMOLITIONIST -> player.getInventory().add(new ItemStack(Items.TNT, 4));
            case WITCHS_BREW -> {
                player.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                player.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING));
                player.getInventory().add(createWitchSlownessSplash());
            }
            case BLINK -> player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 2));
            case SWAPPER -> {
                ItemStack orb = HubItems.tagged(Items.SNOWBALL, ITEM_SWAPPER_ORB,
                        Component.literal("Swapper Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                        List.of(Component.literal("Throw at your enemy to swap positions!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                player.getInventory().add(orb);
            }
            case DECOY_CLONE -> {
                ItemStack orb = HubItems.tagged(Items.AMETHYST_SHARD, ITEM_DECOY_ORB,
                        Component.literal("Mirror Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                        List.of(Component.literal("Right-click: Invis + sprinting clone (EXPLODES if enemy hits it!)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                player.getInventory().add(orb);
            }
            case GRAVITY_WELL -> {
                ItemStack vortex = HubItems.tagged(Items.DRAGON_BREATH, ITEM_GRAVITY_WELL,
                        Component.literal("Gravity Well").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                        List.of(Component.literal("Throw to open a Black Hole sucking enemies inward!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                vortex.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                vortex.setCount(2);
                player.getInventory().add(vortex);
            }
            case BOUNCY -> player.getInventory().add(BedWarsShopCatalog.createBouncyBall(16));
            case PYROMANCER -> player.getInventory().add(new ItemStack(Items.FIRE_CHARGE, 2));
            case PORTAL_GUN -> player.getInventory().add(createPortalGunItem());
            case MAGNETIZER -> player.getInventory().add(createMagnetizerItem());
            case RICOCHET -> {
                if (player.getInventory().countItem(Items.BOW) == 0) {
                    player.getInventory().add(makeUnbreakable(Items.BOW, 1));
                }
                player.getInventory().add(new ItemStack(Items.ARROW, 3));
            }
            case GRAPPLE_HOOK -> player.getInventory().add(createGrappleHookItem(5));
            case KAIOKEN -> player.getInventory().add(createKaiokenItem());
            case WEB_SHOOTER -> player.getInventory().add(createWebShooterItem(6));
            case THE_FORCE -> player.getInventory().add(createForceFocusItem());
            case TIME_STOP -> player.getInventory().add(createTimeStopItem());
            case BLUE_SHELL -> player.getInventory().add(createBlueShellItem(1));
            case DOMAIN_EXPANSION -> player.getInventory().add(createDomainSealItem(1));
            case PHOENIX -> d.phoenixRevivesRemaining += 1;
            case PEARLBOUND -> player.getInventory().add(createPearlboundPearl());
            case SKYBOUND -> {
                player.setItemSlot(EquipmentSlot.CHEST, makeUnbreakable(Items.ELYTRA, 1));
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 4));
            }
            case JUGGERNAUT_TURRET -> {
                player.getInventory().add(createMachineBow(level));
                player.getInventory().add(new ItemStack(Items.ARROW, 1));
            }
            default -> {}
        }
        player.containerMenu.broadcastChanges();
    }

    /**
     * Grants a {@link RoundsPerk}'s exact signature weapon(s), armor, or gadgets for sandbox testing
     * inside {@link io.github.landrcy.finlandia.testing.TestingGroundsGame}!
     */
    public static void grantSandboxPerkItems(ServerPlayer player, ServerLevel level, RoundsPerk perk, int stacks) {
        int st = Math.max(1, stacks);
        switch (perk) {
            case TITAN -> {
                RoundsPerk.TitanScaling ts = RoundsPerk.computeTitanScaling(3);
                equipTitanArmor(player, level, ts, false);
                player.getInventory().add(createTitanGreatsword(level, ts));
                player.getInventory().add(createTitanGreatbow(level, ts));
                player.getInventory().add(new ItemStack(Items.ARROW, 1));
            }
            case PERKS_PACK -> {
                player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 1));
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 8));
            }
            case OLD_FAITHFUL -> player.getInventory().add(createOldFaithfulCrossbow(level, st));
            case SHARPENED_SWORDS -> {
                ItemStack sw = makeUnbreakable(Items.IRON_SWORD, 1);
                enchant(level, sw, Enchantments.SHARPNESS, Math.min(8, st));
                player.getInventory().add(sw);
            }
            case BEDWARS -> {
                player.getInventory().add(new ItemStack(Items.WOOL.red(), 32));
                player.getInventory().add(io.github.landrcy.finlandia.testing.TestingGroundsGame.createTestFireball(4));
            }
            case DASH -> {
                ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR, 1);
                spear.set(DataComponents.CUSTOM_NAME,
                        Component.literal("Dash Spear").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
                spear.set(DataComponents.MAX_DAMAGE, 3);
                spear.set(DataComponents.DAMAGE, 0);
                enchant(level, spear, Enchantments.LUNGE, Math.min(5, 2 + st));
                player.getInventory().add(spear);
            }
            case SHARP_SHOOTER -> {
                ItemStack bow = makeUnbreakable(Items.BOW, 1);
                if (st > 1) enchant(level, bow, Enchantments.POWER, Math.min(5, st - 1));
                player.getInventory().add(bow);
                player.getInventory().add(new ItemStack(Items.ARROW, 16));
            }
            case PROTECTOR -> player.setItemSlot(EquipmentSlot.OFFHAND, createProtectorShield(3 * st));
            case THE_MACE -> {
                ItemStack mace = new ItemStack(Items.MACE, 1);
                mace.set(DataComponents.CUSTOM_NAME,
                        Component.literal("THE MACE").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
                mace.set(DataComponents.MAX_DAMAGE, 2 * st);
                mace.set(DataComponents.DAMAGE, 0);
                enchant(level, mace, Enchantments.WIND_BURST, Math.min(3, st));
                player.getInventory().add(mace);
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 4));
            }
            case SPIDER -> player.getInventory().add(new ItemStack(Items.COBWEB, 8));
            case BIRDY -> {
                ItemStack elytra = makeUnbreakable(Items.ELYTRA, 1);
                elytra.set(DataComponents.CUSTOM_NAME, Component.literal("Birdy Wings").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
                player.setItemSlot(EquipmentSlot.CHEST, elytra);
                ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET, 16);
                fw.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
                player.getInventory().add(fw);
            }
            case DEMOLITIONIST -> {
                ItemStack tnt = HubItems.tagged(Items.TNT, ITEM_INSTANT_TNT,
                        Component.literal("Instant TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                        List.of(Component.literal("Right-click or place to ignite!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                tnt.setCount(4);
                player.getInventory().add(tnt);
            }
            case WITCHS_BREW -> {
                player.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                player.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING));
                player.getInventory().add(createWitchSlownessSplash());
            }
            case GHOST -> {
                ItemStack veil = HubItems.tagged(Items.PHANTOM_MEMBRANE, ITEM_GHOST_VEIL,
                        Component.literal("Ghost Veil").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                        List.of(Component.literal("Right-click: 4s Invis + Speed II!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                veil.setCount(4);
                player.getInventory().add(veil);
            }
            case BLINK -> player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 8));
            case SWAPPER -> {
                ItemStack orb = HubItems.tagged(Items.SNOWBALL, ITEM_SWAPPER_ORB,
                        Component.literal("Swapper Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)),
                        List.of(Component.literal("Throw at a dummy or player to swap positions!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                orb.setCount(4);
                player.getInventory().add(orb);
            }
            case GIANT_SWORD -> {
                ItemStack gs = makeUnbreakable(Items.IRON_SWORD, 1);
                gs.set(DataComponents.ITEM_MODEL, FinlandiaMod.id("giant_iron_sword"));
                gs.set(DataComponents.CUSTOM_NAME, Component.literal("Giant Sword").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
                applyWeaponAttackCooldownMultiplier(gs, Math.pow(3.0, st), 4.0);
                player.getInventory().add(gs);
            }
            case BOUNCY -> player.getInventory().add(BedWarsShopCatalog.createBouncyBall(32));
            case ICY -> player.getInventory().add(new ItemStack(Items.ICE, 16));
            case SNIPER_SHOT -> {
                player.getInventory().add(createSniperBow());
                player.getInventory().add(new ItemStack(Items.ARROW, 16));
            }
            case PYROMANCER -> player.getInventory().add(io.github.landrcy.finlandia.testing.TestingGroundsGame.createTestFireball(8));
            case GUST_KNOCKER -> {
                ItemStack stick = HubItems.tagged(Items.STICK, ITEM_GUST_KNOCKER,
                        Component.literal("Gust Knocker").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                        List.of(Component.literal("Knockback " + romanNumeral(Math.min(6, 1 + st)) + " Stick").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                stick.set(DataComponents.MAX_STACK_SIZE, 1);
                stick.set(DataComponents.MAX_DAMAGE, 3 * st);
                stick.set(DataComponents.DAMAGE, 0);
                stick.set(DataComponents.WEAPON, new Weapon(1));
                enchant(level, stick, Enchantments.KNOCKBACK, Math.min(6, 1 + st));
                player.getInventory().add(stick);
            }
            case DECOY_CLONE -> {
                ItemStack orb = HubItems.tagged(Items.AMETHYST_SHARD, ITEM_DECOY_ORB,
                        Component.literal("Mirror Orb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                        List.of(Component.literal("Right-click: Invis + sprinting clone!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                orb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                orb.setCount(4);
                player.getInventory().add(orb);
            }
            case GRAVITY_WELL -> {
                ItemStack vortex = HubItems.tagged(Items.DRAGON_BREATH, ITEM_GRAVITY_WELL,
                        Component.literal("Gravity Well").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                        List.of(Component.literal("Right-click: Opens a Black Hole pulling dummies & foes!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))));
                vortex.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                vortex.setCount(4);
                player.getInventory().add(vortex);
            }
            case PORTAL_GUN -> player.getInventory().add(createPortalGunItem());
            case MAGNETIZER -> player.getInventory().add(createMagnetizerItem());
            case RICOCHET -> {
                ItemStack rBow = makeUnbreakable(Items.BOW, 1);
                rBow.set(DataComponents.CUSTOM_NAME, Component.literal("🏹 Ricochet Bow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
                player.getInventory().add(rBow);
                player.getInventory().add(new ItemStack(Items.ARROW, 16));
            }
            case GRAPPLE_HOOK -> player.getInventory().add(createGrappleHookItem(10 * st));
            case KAIOKEN -> player.getInventory().add(createKaiokenItem());
            case WEB_SHOOTER -> player.getInventory().add(createWebShooterItem(12 * st));
            case THE_FORCE -> player.getInventory().add(createForceFocusItem());
            case TIME_STOP -> player.getInventory().add(createTimeStopItem());
            case BLUE_SHELL -> player.getInventory().add(createBlueShellItem(4));
            case DOMAIN_EXPANSION -> player.getInventory().add(createDomainSealItem(4));
            case PEARLBOUND -> player.getInventory().add(createPearlboundPearl());
            case SKYBOUND -> {
                ItemStack elytra = makeUnbreakable(Items.ELYTRA, 1);
                elytra.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Skybound Wings ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
                player.setItemSlot(EquipmentSlot.CHEST, elytra);
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 16));
            }
            case BERSERKERS_DEBT -> {
                ItemStack sw = makeUnbreakable(Items.NETHERITE_SWORD, 1);
                sw.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Blood-Debt Blade ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)));
                enchant(level, sw, Enchantments.SHARPNESS, 5);
                player.getInventory().add(sw);
            }
            case JUGGERNAUT_TURRET -> {
                player.getInventory().add(createMachineBow(level));
                player.getInventory().add(new ItemStack(Items.ARROW, 1));
            }
            case SMOKE_BOMB -> player.getInventory().add(createSmokeBombItem(4));
            case SPRING_BOOTS -> player.getInventory().add(createSpringCharmItem());
            case FIRECRACKER -> player.getInventory().add(createFirecrackerBowItem(6 * st));
            case FLASHBANG -> player.getInventory().add(createFlashbangItem(4));
            case HOT_POTATO -> player.getInventory().add(createHotPotatoItem(4));
            case BEEHIVE -> player.getInventory().add(createBeehiveBombItem(4));
            case LANDMINE -> player.getInventory().add(createLandmineItem(6));
            case FORTRESS_WALL -> player.getInventory().add(createFortressWallItem(4));
            default -> {}
        }
        player.containerMenu.broadcastChanges();
    }

    // =========================================================================
    //  SIMPLE ARCADE UPGRADES (Smoke Bomb, Spring Boots, Firecracker, Flashbang, Hot Potato,
    //  Beehive, Landmine, Fortress Wall...)
    // =========================================================================

    private static ItemStack createBeehiveBombItem(int count) {
        ItemStack hive = HubItems.tagged(
                Items.BEE_NEST,
                ITEM_BEEHIVE_BOMB,
                Component.literal("🐝 Beehive Bomb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(Component.literal("Right-click: Spawns 3 angry Bees that hunt the nearest enemy!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)))
        );
        hive.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        hive.setCount(Math.max(1, Math.min(12, count)));
        return hive;
    }

    private static ItemStack createLandmineItem(int count) {
        ItemStack mine = HubItems.tagged(
                Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
                ITEM_LANDMINE,
                Component.literal("💣 Hidden Landmine").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(Component.literal("Right-click: Arms a hidden floor mine (3.5 ❤ + launch blast!)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
        mine.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        mine.setCount(Math.max(1, Math.min(18, count)));
        return mine;
    }

    private static ItemStack createFortressWallItem(int count) {
        ItemStack wall = HubItems.tagged(
                Items.COBBLESTONE_WALL,
                ITEM_FORTRESS_WALL,
                Component.literal("🏰 Fortress Wall Capsule").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(Component.literal("Right-click: Instantly erupts a 5×3 Cobblestone & Glass Barricade!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
        wall.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        wall.setCount(Math.max(1, Math.min(12, count)));
        return wall;
    }

    private InteractionResult activateBeehiveBomb(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(10.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spawnOrigin = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(0.6)).add(0, 0.4, 0)
                : eye.add(look.scale(6.0));

        ServerPlayer target = null;
        double bestDistSq = Double.MAX_VALUE;
        for (DuelistState other : getAliveDuelists()) {
            if (other.uuid.equals(player.getUUID()) || areAlliedHunters(player.getUUID(), other.uuid)) continue;
            ServerPlayer ep = level.getServer().getPlayerList().getPlayer(other.uuid);
            if (ep == null || !ep.isAlive()) continue;
            double distSq = ep.position().distanceToSqr(spawnOrigin);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                target = ep;
            }
        }

        // Spawn 3 angry Bees hunting the nearest enemy!
        for (int i = 0; i < 3; i++) {
            Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (bee == null) continue;
            double angle = (i * 2.0 * Math.PI) / 3.0;
            bee.setPos(spawnOrigin.x + Math.cos(angle) * 0.65, spawnOrigin.y + 0.35 + (i % 2) * 0.25, spawnOrigin.z + Math.sin(angle) * 0.65);
            bee.setCustomName(Component.literal("🐝 Angry Bee").withStyle(ChatFormatting.GOLD));
            if (target != null) {
                bee.setTarget(target);
                bee.setPersistentAngerTarget(EntityReference.of(target));
                bee.setPersistentAngerEndTime(level.getGameTime() + 260L);
            }
            level.addFreshEntity(bee);
            activeBees.add(new TrackedBee(player.getUUID(), bee, tickCount + 240L));
        }

        player.getItemInHand(hand).shrink(1);
        player.containerMenu.broadcastChanges();
        level.sendParticles(ParticleTypes.FALLING_HONEY, spawnOrigin.x, spawnOrigin.y + 0.4, spawnOrigin.z, 24, 0.7, 0.5, 0.7, 0.05);
        level.playSound(null, spawnOrigin.x, spawnOrigin.y, spawnOrigin.z, SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 1.0f, 1.0f);
        SoundHelper.sendActionBar(player, Component.literal("🐝 Released 3 Angry Bees!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult placeLandmine(ServerPlayer player, InteractionHand hand, BlockPos clickedAir) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        Vec3 minePos;
        if (clickedAir != null) {
            minePos = new Vec3(clickedAir.getX() + 0.5, clickedAir.getY() + 0.05, clickedAir.getZ() + 0.5);
        } else {
            minePos = new Vec3(player.getX(), player.getY() + 0.05, player.getZ());
        }
        activeLandmines.add(new TrackedLandmine(player.getUUID(), minePos, tickCount + 12L, tickCount + 20L * 90L));
        player.getItemInHand(hand).shrink(1);
        player.containerMenu.broadcastChanges();
        level.sendParticles(new DustParticleOptions(0xFF3B30, 1.0f), minePos.x, minePos.y + 0.15, minePos.z, 10, 0.25, 0.08, 0.25, 0.0);
        SoundHelper.play(player, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON, 0.9f, 1.4f);
        SoundHelper.sendActionBar(player, Component.literal("💣 Landmine ARMED! (Hidden to enemies)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult activateFortressWall(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING || builtArena == null) return InteractionResult.PASS;
        ServerLevel level = player.level();
        Direction facing = player.getDirection();
        Direction right = facing.getClockWise();
        BlockPos centerBase = player.blockPosition().relative(facing, 2);
        int maxY = builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2;
        int placed = 0;

        // 5-wide × 3-tall Cobblestone & Glass Barricade (glass peep-windows in middle row!)
        for (int side = -2; side <= 2; side++) {
            for (int dy = 0; dy < 3; dy++) {
                BlockPos bp = centerBase.relative(right, side).above(dy);
                if (bp.getY() <= builtArena.voidDeathY() || bp.getY() >= maxY) continue;
                BlockState cur = level.getBlockState(bp);
                if (cur.isAir() || cur.canBeReplaced()) {
                    BlockState wallState = (dy == 1 && Math.abs(side) == 1)
                            ? Blocks.GLASS.defaultBlockState()
                            : (dy == 2 && Math.abs(side) == 2
                                    ? Blocks.COBBLESTONE_SLAB.defaultBlockState()
                                    : Blocks.COBBLESTONE.defaultBlockState());
                    level.setBlock(bp, wallState, Block.UPDATE_ALL);
                    placedRoundBlocks.add(bp.immutable());
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wallState),
                            bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.05);
                    placed++;
                }
            }
        }
        if (placed <= 0) {
            SoundHelper.sendActionBar(player, Component.literal("No space in front for Fortress Wall!").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        player.getItemInHand(hand).shrink(1);
        player.containerMenu.broadcastChanges();
        level.playSound(null, centerBase.getX() + 0.5, centerBase.getY() + 1.0, centerBase.getZ() + 0.5,
                SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.1f, 0.8f);
        SoundHelper.sendActionBar(player, Component.literal("🏰 FORTRESS WALL deployed!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private static ItemStack createSmokeBombItem(int count) {
        ItemStack sb = HubItems.tagged(
                Items.FIREWORK_STAR,
                ITEM_SMOKE_BOMB,
                Component.literal("💨 Smoke Bomb").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY).withBold(true)),
                List.of(Component.literal("Right-click: 4s blinding smoke cloud + Speed II for YOU!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)))
        );
        sb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        sb.setCount(Math.max(1, Math.min(16, count)));
        return sb;
    }

    private static ItemStack createSpringCharmItem() {
        ItemStack charm = HubItems.tagged(
                Items.RABBIT_FOOT,
                ITEM_SPRING_CHARM,
                Component.literal("🐇 Spring Charm").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)),
                List.of(Component.literal("Right-click: Super-Leap skyward (4s cd, 0 fall dmg)!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)))
        );
        charm.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return charm;
    }

    private static ItemStack createFirecrackerBowItem(int uses) {
        int dur = Math.max(1, Math.min(24, uses));
        ItemStack cb = HubItems.tagged(
                Items.CROSSBOW,
                ITEM_FIRECRACKER_BOW,
                Component.literal("🎆 Firecracker Crossbow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Right-click: Fires explosive splash firework rockets!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)),
                        Component.literal("3.5 ❤ AoE blast + knockback (" + dur + " uses)")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        cb.set(DataComponents.MAX_DAMAGE, dur);
        cb.set(DataComponents.DAMAGE, 0);
        cb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return cb;
    }

    private static ItemStack createFlashbangItem(int count) {
        ItemStack fb = HubItems.tagged(
                Items.GLOWSTONE_DUST,
                ITEM_FLASHBANG,
                Component.literal("✨ Flashbang").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)),
                List.of(Component.literal("Right-click: Blinds, slows & glows enemies within 6 blocks (2.5s)!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        );
        fb.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        fb.setCount(Math.max(1, Math.min(16, count)));
        return fb;
    }

    private static ItemStack createHotPotatoItem(int count) {
        ItemStack hp = HubItems.tagged(
                Items.BAKED_POTATO,
                ITEM_HOT_POTATO,
                Component.literal("🥔 HOT POTATO").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(Component.literal("Melee hit an enemy to tag them with a 6s ticking bomb (5 ❤ BOOM)!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)))
        );
        hp.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        hp.setCount(Math.max(1, Math.min(8, count)));
        return hp;
    }

    private InteractionResult activateSmokeBomb(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        int sbStacks = Math.max(1, stacksOf(d, RoundsPerk.SMOKE_BOMB));
        long durTicks = 80L + 20L * (sbStacks - 1);
        Vec3 center = player.position();
        activeSmokeClouds.add(new TrackedSmokeCloud(player.getUUID(), center, tickCount + durTicks));
        player.getItemInHand(hand).shrink(1);
        player.containerMenu.broadcastChanges();
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 1.0, center.z, 40, 2.2, 1.2, 2.2, 0.05);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.7f);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, true));
        SoundHelper.sendActionBar(player, Component.literal("💨 SMOKE BOMB deployed!").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult activateSpringLeap(ServerPlayer player) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount < d.springLeapCooldownUntilTick) {
            double rem = (d.springLeapCooldownUntilTick - tickCount) / 20.0;
            SoundHelper.sendActionBar(player, Component.literal(String.format(java.util.Locale.US, "🐇 Spring Leap recharging (%.1fs)", rem)).withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }
        int spStacks = Math.max(1, stacksOf(d, RoundsPerk.SPRING_BOOTS));
        d.springLeapCooldownUntilTick = tickCount + 80L; // 4s cd
        d.springFallImmunityUntilTick = tickCount + 75L;
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize().scale(0.55);
        double vy = Math.min(1.45, 1.02 + 0.14 * (spStacks - 1));
        player.setDeltaMovement(horiz.x, vy, horiz.z);
        player.syncVelocity = true;
        if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 18, 0.45, 0.15, 0.45, 0.08);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 1.35f);
        SoundHelper.sendActionBar(player, Component.literal("🐇 SUPER LEAP!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult fireFirecrackerRocket(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        // Ray-trace 26 blocks for instant punchy rocket flight + fireworks trail!
        HitResult blockHit = level.clip(new ClipContext(eye, eye.add(look.scale(26.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceTo(blockHit.getLocation()) : 26.0;
        Vec3 impact = eye.add(look.scale(maxDist));
        MinecraftServer server = level.getServer();
        if (server != null) {
            for (DuelistState other : getAliveDuelists()) {
                if (!isEnemyOf(player.getUUID(), other.uuid) || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                if (enemy == null || enemy.hasDisconnected() || enemy.level() != level) continue;
                var hitOpt = enemy.getBoundingBox().inflate(0.55).clip(eye, impact);
                if (hitOpt.isPresent()) {
                    double ed = eye.distanceTo(hitOpt.get());
                    if (ed < maxDist) {
                        maxDist = ed;
                        impact = hitOpt.get();
                    }
                }
            }
        }
        int trailSteps = Math.max(4, (int) (maxDist * 1.8));
        for (int i = 1; i <= trailSteps; i++) {
            Vec3 pt = eye.lerp(impact, i / (double) trailSteps);
            level.sendParticles(ParticleTypes.FIREWORK, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.01);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 2, 0.3, 0.3, 0.3, 0.05);
        level.sendParticles(ParticleTypes.FIREWORK, impact.x, impact.y, impact.z, 28, 0.9, 0.9, 0.9, 0.22);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.9f, 1.2f);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.15f, 1.0f);

        int fcStacks = Math.max(1, stacksOf(d, RoundsPerk.FIRECRACKER));
        float blastDmg = 7.0f + 1.5f * (fcStacks - 1);
        if (server != null) {
            for (DuelistState other : new ArrayList<>(getAliveDuelists())) {
                if (!isEnemyOf(player.getUUID(), other.uuid) || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                if (enemy == null || enemy.hasDisconnected() || enemy.level() != level) continue;
                double dist = enemy.getBoundingBox().getCenter().distanceTo(impact);
                if (dist <= 3.6) {
                    double falloff = Math.max(0.45, 1.0 - (dist / 4.2));
                    Vec3 away = enemy.position().subtract(impact);
                    double hLen = Math.hypot(away.x, away.z);
                    double nx = hLen > 1e-4 ? away.x / hLen : look.x;
                    double nz = hLen > 1e-4 ? away.z / hLen : look.z;
                    enemy.push(nx * 0.85 * falloff, 0.45 * falloff, nz * 0.85 * falloff);
                    enemy.syncVelocity = true;
                    if (enemy.connection != null) enemy.connection.send(new ClientboundSetEntityMotionPacket(enemy));
                    enemy.hurtServer(level, level.damageSources().explosion(player, player), (float) (blastDmg * falloff));
                }
            }
        }
        int nextDmg = stack.getDamageValue() + 1;
        if (nextDmg >= stack.getMaxDamage()) {
            stack.shrink(1);
            SoundHelper.play(player, SoundEvents.ITEM_BREAK.value(), 0.8f, 1.1f);
        } else {
            stack.setDamageValue(nextDmg);
        }
        player.containerMenu.broadcastChanges();
        return InteractionResult.SUCCESS;
    }

    private InteractionResult activateFlashbang(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        HitResult blockHit = level.clip(new ClipContext(eye, eye.add(look.scale(8.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 burst = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation().subtract(look.scale(0.5)) : eye.add(look.scale(7.5));
        player.getItemInHand(hand).shrink(1);
        player.containerMenu.broadcastChanges();

        level.sendParticles(ParticleTypes.END_ROD, burst.x, burst.y, burst.z, 40, 1.8, 1.2, 1.8, 0.22);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, burst.x, burst.y, burst.z, 24, 1.6, 1.0, 1.6, 0.18);
        level.playSound(null, burst.x, burst.y, burst.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.1f, 1.85f);
        level.playSound(null, burst.x, burst.y, burst.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.9f, 1.6f);

        int fbStacks = Math.max(1, stacksOf(d, RoundsPerk.FLASHBANG));
        int dur = 50 + 15 * (fbStacks - 1);
        int hitCount = 0;
        MinecraftServer server = level.getServer();
        if (server != null) {
            for (DuelistState other : getAliveDuelists()) {
                if (!isEnemyOf(player.getUUID(), other.uuid) || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer enemy = server.getPlayerList().getPlayer(other.uuid);
                if (enemy == null || enemy.hasDisconnected() || enemy.level() != level) continue;
                if (enemy.position().distanceTo(burst) <= 6.2) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, dur, 0, true, false, true));
                    enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, dur + 20, 0, true, false, true));
                    enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, dur, 0, true, false, true));
                    SoundHelper.sendActionBar(enemy, Component.literal("✨ FLASHBANGED!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                    hitCount++;
                }
            }
        }
        SoundHelper.sendActionBar(player, Component.literal("✨ FLASHBANG! Blinded " + hitCount + " enem" + (hitCount == 1 ? "y" : "ies") + "!")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    // =========================================================================
    //  NEW PERKS: RICOCHET, GRAPPLE HOOK & PARRY MASTER
    // =========================================================================

    private static boolean isAnySword(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.WOODEN_SWORD)
                || stack.is(Items.STONE_SWORD)
                || stack.is(Items.IRON_SWORD)
                || stack.is(Items.GOLDEN_SWORD)
                || stack.is(Items.DIAMOND_SWORD)
                || stack.is(Items.NETHERITE_SWORD);
    }

    private static ItemStack createGrappleHookItem(int uses) {
        int dur = Math.max(1, Math.min(25, uses));
        ItemStack rod = HubItems.tagged(
                Items.FISHING_ROD,
                ITEM_GRAPPLE_HOOK,
                Component.literal("🪝 Grappling Hook").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Hit Enemy: YANK them straight into you!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Hit Block: ZIP straight toward it! (" + dur + " uses)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                )
        );
        rod.set(DataComponents.MAX_DAMAGE, dur);
        rod.set(DataComponents.DAMAGE, 0);
        rod.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return rod;
    }

    private InteractionResult activateGrappleHook(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount < d.grappleCooldownUntilTick) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        double maxRange = 28.0;

        // First clip blocks so enemies behind solid walls cannot be hooked through walls
        BlockHitResult blockHit = level.clip(new ClipContext(eye, eye.add(look.scale(maxRange)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxEntityDist = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceTo(blockHit.getLocation()) : maxRange;

        // 1. Check living enemy fighters along the aim ray (generous 1.35-block lock cone)
        ServerPlayer hookedEnemy = null;
        double bestDist = maxEntityDist;
        if (server != null) {
            for (DuelistState other : activeDuelists()) {
                if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer cand = server.getPlayerList().getPlayer(other.uuid);
                if (cand == null || !cand.isAlive() || cand.isSpectator()) continue;
                Vec3 center = cand.position().add(0, cand.getBbHeight() * 0.5, 0);
                Vec3 toCand = center.subtract(eye);
                double proj = toCand.dot(look);
                if (proj <= 0.5 || proj > bestDist) continue;
                Vec3 closestOnRay = eye.add(look.scale(proj));
                if (closestOnRay.distanceToSqr(center) <= 1.45 * 1.45) {
                    bestDist = proj;
                    hookedEnemy = cand;
                }
            }
        }

        if (hookedEnemy != null) {
            d.grappleCooldownUntilTick = tickCount + 14L;
            Vec3 enemyPos = hookedEnemy.position().add(0, hookedEnemy.getBbHeight() * 0.5, 0);
            drawGrappleRope(level, eye.add(0, -0.25, 0), enemyPos, true);

            Vec3 pullDir = eye.subtract(enemyPos).normalize();
            double kbMult = getIncomingKnockbackMultiplier(hookedEnemy.getUUID());
            double pullSpeed = Math.min(2.1, Math.max(1.25, bestDist * 0.12)) * kbMult;
            hookedEnemy.hurtServer(level, level.damageSources().playerAttack(player), 2.0f);
            if (state == State.FIGHTING && hookedEnemy.isAlive() && !hookedEnemy.isSpectator()) {
                hookedEnemy.setDeltaMovement(pullDir.x * pullSpeed, Math.max(0.48, pullDir.y * pullSpeed + 0.30), pullDir.z * pullSpeed);
                hookedEnemy.syncVelocity = true;
                if (hookedEnemy.connection != null) {
                    hookedEnemy.connection.send(new ClientboundSetEntityMotionPacket(hookedEnemy));
                }
            }
            level.playSound(null, enemyPos.x, enemyPos.y, enemyPos.z, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0f, 1.25f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.9f, 1.35f);
            SoundHelper.sendActionBar(player,
                    Component.literal("🪝 HOOKED " + hookedEnemy.getGameProfile().name() + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            SoundHelper.sendActionBar(hookedEnemy,
                    Component.literal("🪝 YANKED by " + d.name + "'s Grapple Hook!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            consumeGrappleDurability(player, hand, held);
            return InteractionResult.SUCCESS;
        }

        // 2. Otherwise grapple to solid arena block!
        if (blockHit.getType() != HitResult.Type.BLOCK) {
            SoundHelper.play(player, SoundEvents.FISHING_BOBBER_THROW, 0.6f, 0.7f);
            SoundHelper.sendActionBar(player, Component.literal("🪝 Missed! Aim at an enemy or block (28m)").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }
        if (builtArena != null && blockHit.getBlockPos().getY() >= builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
            SoundHelper.sendActionBar(player, Component.literal("🪝 Cannot grapple to the lobby ceiling!").withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        d.grappleCooldownUntilTick = tickCount + 14L;
        d.grappleFallImmunityUntilTick = tickCount + 55L;
        Vec3 anchor = blockHit.getLocation();
        drawGrappleRope(level, eye.add(0, -0.25, 0), anchor, false);

        Vec3 delta = anchor.subtract(player.position());
        double dist = Math.max(1.0, delta.length());
        Vec3 dir = delta.normalize();
        double zipSpeed = Math.min(2.15, Math.max(1.15, dist * 0.115));
        double vy = Math.max(0.55, dir.y * zipSpeed + 0.34);
        player.fallDistance = 0.0;
        player.setDeltaMovement(dir.x * zipSpeed, Math.min(1.55, vy), dir.z * zipSpeed);
        player.syncVelocity = true;
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.9f, 1.35f);
        level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.7f, 1.45f);
        SoundHelper.sendActionBar(player, Component.literal("🪝 GRAPPLE ZIP!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        consumeGrappleDurability(player, hand, held);
        return InteractionResult.SUCCESS;
    }

    private static void drawGrappleRope(ServerLevel level, Vec3 from, Vec3 to, boolean isEnemyYank) {
        int steps = Math.max(6, Math.min(28, (int) (from.distanceTo(to) * 1.8)));
        DustParticleOptions dust = new DustParticleOptions(isEnemyYank ? 0xFFAA00 : 0x38BDF8, 1.0f);
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        level.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 10, 0.2, 0.2, 0.2, 0.12);
    }

    private static void consumeGrappleDurability(ServerPlayer player, InteractionHand hand, ItemStack held) {
        int nextDmg = held.getDamageValue() + 1;
        if (nextDmg >= held.getMaxDamage()) {
            player.setItemInHand(hand, ItemStack.EMPTY);
            SoundHelper.play(player, SoundEvents.ITEM_BREAK.value(), 0.8f, 1.1f);
        } else {
            held.setDamageValue(nextDmg);
        }
        player.containerMenu.broadcastChanges();
    }

    private InteractionResult activateParryStance(ServerPlayer player) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount <= d.parryActiveUntilTick) {
            return InteractionResult.SUCCESS;
        }
        if (tickCount < d.parryCooldownUntilTick) {
            double remSec = (d.parryCooldownUntilTick - tickCount) / 20.0;
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.45f, 1.6f);
            SoundHelper.sendActionBar(player,
                    Component.literal(String.format(java.util.Locale.ROOT, "⚔ Parry recharging... (%.1fs)", remSec))
                            .withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.PARRY_MASTER));
        int windowTicks = 6 + 2 * (stacks - 1); // 0.3s (+0.1s per extra stack)
        int cdTicks = Math.max(40, 80 - 15 * (stacks - 1)); // 4.0s -> 3.25s -> 2.5s -> 2.0s
        d.parryActiveUntilTick = tickCount + windowTicks;
        d.parryCooldownUntilTick = tickCount + cdTicks;

        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.55), player.getZ(), 12, 0.4, 0.35, 0.4, 0.04);
        SoundHelper.play(player, SoundEvents.SHIELD_BLOCK.value(), 0.7f, 1.75f);
        SoundHelper.sendActionBar(player,
                Component.literal(String.format(java.util.Locale.ROOT, "⚔ PARRY STANCE! (%.1fs — block an attack!)", windowTicks / 20.0))
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private void tryRicochetArrowBounce(ServerLevel level, MinecraftServer server, AbstractArrow oldArrow,
                                        RicochetArrowState rState, BlockHitResult preHit) {
        ricochetArrows.remove(oldArrow.getUUID());
        Vec3 inVel = rState.lastVel;
        if (inVel == null || inVel.lengthSqr() < 0.01) {
            oldArrow.discard();
            return;
        }

        Vec3 hitPos;
        Vec3 normal;
        if (preHit != null) {
            hitPos = preHit.getLocation();
            Direction f = preHit.getDirection();
            normal = new Vec3(f.getStepX(), f.getStepY(), f.getStepZ());
        } else {
            // Arrow already stuck in ground/wall: probe backwards along lastVel to recover exact hit normal
            Vec3 back = oldArrow.position().subtract(inVel.normalize().scale(0.8));
            BlockHitResult probe = level.clip(new ClipContext(
                    back, oldArrow.position().add(inVel.normalize().scale(0.6)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, oldArrow));
            hitPos = probe.getType() == HitResult.Type.BLOCK ? probe.getLocation() : oldArrow.position();
            if (probe.getType() == HitResult.Type.BLOCK) {
                Direction f = probe.getDirection();
                normal = new Vec3(f.getStepX(), f.getStepY(), f.getStepZ());
            } else {
                normal = new Vec3(0, 1, 0);
            }
        }

        // Reflect velocity: v' = v - 2*(v·n)*n
        double dot = inVel.dot(normal);
        Vec3 reflected = inVel.subtract(normal.scale(2.0 * dot));
        double speed = Math.max(1.25, Math.min(3.2, reflected.length() * 0.96));
        Vec3 outVel = (reflected.lengthSqr() > 1e-4 ? reflected.normalize() : normal).scale(speed);
        Vec3 spawnPos = hitPos.add(normal.scale(0.32));

        ServerPlayer owner = server.getPlayerList().getPlayer(rState.ownerId);
        Arrow next = new Arrow(level, spawnPos.x, spawnPos.y, spawnPos.z, new ItemStack(Items.ARROW), null);
        if (owner != null) {
            next.setOwner(owner);
        }
        next.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        next.setCritArrow(true);
        double nextBaseDmg = Math.min(24.0, rState.baseDamage * 1.25); // +25% damage per bounce!
        next.setBaseDamage(nextBaseDmg);
        next.setDeltaMovement(outVel);
        next.addTag("rounds_boosted");
        level.addFreshEntity(next);

        int nextBounceCount = rState.bouncesDone + 1;
        ricochetArrows.put(next.getUUID(), new RicochetArrowState(
                rState.ownerId, outVel, nextBounceCount, rState.maxBounces, nextBaseDmg));

        level.sendParticles(ParticleTypes.END_ROD, hitPos.x, hitPos.y, hitPos.z, 10, 0.15, 0.15, 0.15, 0.08);
        level.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 8, 0.15, 0.15, 0.15, 0.12);
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.15f + 0.2f * nextBounceCount);
        oldArrow.discard();
    }

    // =========================================================================
    //  POP-CULTURE PERKS: KAIOKEN, WEB-SHOOTERS, THE FORCE, TIME STOP,
    //                     BLUE SHELL & SUPER RARE DOMAIN EXPANSION
    // =========================================================================

    private static ItemStack createKaiokenItem() {
        ItemStack st = HubItems.tagged(
                Items.BLAZE_POWDER,
                ITEM_KAIOKEN,
                Component.literal("⚡ Kaioken Aura").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Right-click: TOGGLE 2× Dmg, Speed III & +1 Reach!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Drains 0.5 ❤/s while active (stops at ½ ❤)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                )
        );
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private static ItemStack createWebShooterItem(int shots) {
        int amt = Math.max(1, Math.min(32, shots));
        ItemStack st = HubItems.tagged(
                Items.STRING,
                ITEM_WEB_SHOOTER,
                Component.literal("🕸 Web-Shooter").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE).withBold(true)),
                List.of(
                        Component.literal("Hit Enemy: 2.5s Web Prison + Hotbar Disarm!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Hit Wall/Ceiling: Pendulum Web-Swing!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        st.setCount(amt);
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private static ItemStack createForceFocusItem() {
        ItemStack st = HubItems.tagged(
                Items.END_ROD,
                ITEM_FORCE_FOCUS,
                Component.literal("✦ Force Focus").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)),
                List.of(
                        Component.literal("Right-click at enemy (7s cd): Telekinetic GRAB!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)),
                        Component.literal("Holds them in your aim for 1.5s, then HURLS them!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                )
        );
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private static ItemStack createTimeStopItem() {
        ItemStack st = HubItems.tagged(
                Items.RECOVERY_COMPASS,
                ITEM_TIME_STOP,
                Component.literal("⏳ Chronos Watch").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Right-click (12s cd): STOP TIME for 2.0s!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Hits land as STORED damage — detonates on resume!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
                )
        );
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private static ItemStack createBlueShellItem(int count) {
        ItemStack st = HubItems.tagged(
                Items.NAUTILUS_SHELL,
                ITEM_BLUE_SHELL,
                Component.literal("🐢 Spiny Blue Shell").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.BLUE).withBold(true)),
                List.of(
                        Component.literal("Right-click: Homing Blue Shell hunts 1st place!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("4 ❤ blast + massive sky-high launch!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
                )
        );
        st.setCount(Math.max(1, Math.min(8, count)));
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private static ItemStack createDomainSealItem(int count) {
        ItemStack st = HubItems.tagged(
                Items.NETHER_STAR,
                ITEM_DOMAIN_SEAL,
                Component.literal("✦ Domain Expansion: Infinite Void ✦").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                List.of(
                        Component.literal("Right-click: 10-block Void Dome FREEZES enemies 4.5s!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)),
                        Component.literal("Warning: 6s Cursed Burnout after Domain collapses!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                )
        );
        st.setCount(Math.max(1, Math.min(4, count)));
        st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return st;
    }

    private boolean isInsideOwnDomain(UUID playerId, Vec3 pos) {
        for (TrackedDomain dom : activeDomains) {
            if (dom.ownerId.equals(playerId) && pos.distanceToSqr(dom.center) <= dom.radius * dom.radius) {
                return true;
            }
        }
        return false;
    }

    private InteractionResult toggleKaioken(ServerPlayer player) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ServerLevel level = player.level();
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());

        if (!d.kaiokenActive && player.getHealth() <= 1.2f) {
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.2f);
            SoundHelper.sendActionBar(player, Component.literal("⚡ Too low on HP to ignite Kaioken!").withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        d.kaiokenActive = !d.kaiokenActive;
        double reachBonus = (d.kaiokenActive ? 1.0 : 0.0) + (d.midairBonusActive ? 1.0 : 0.0);
        setAttr(player, Attributes.ENTITY_INTERACTION_RANGE, stats.effectiveReach() + reachBonus);

        if (d.kaiokenActive) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 2, true, false, true)); // Speed III
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 28, 0.45, 0.65, 0.45, 0.14);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.5), player.getZ(), 14, 0.35, 0.6, 0.35, 0.10);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.7f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.45f, 1.6f);
            SoundHelper.sendActionBar(player,
                    Component.literal("⚡ KAIOKEN ACTIVE! 2× DMG • Speed III • +1 Reach (-0.5 ❤/s)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            player.removeEffect(MobEffects.SPEED);
            applyPermanentEffects(player, stats);
            SoundHelper.play(player, SoundEvents.FIRE_EXTINGUISH, 0.6f, 1.2f);
            SoundHelper.sendActionBar(player, Component.literal("⚡ Kaioken deactivated.").withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult fireWebShooter(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount < d.webCooldownUntilTick) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        double range = 26.0;

        BlockHitResult bHit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxEntDist = bHit.getType() == HitResult.Type.BLOCK ? eye.distanceTo(bHit.getLocation()) : range;

        // 1. Check enemy fighter along ray
        ServerPlayer webVictim = null;
        double bestDist = maxEntDist;
        if (server != null) {
            for (DuelistState other : activeDuelists()) {
                if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer cand = server.getPlayerList().getPlayer(other.uuid);
                if (cand == null || !cand.isAlive() || cand.isSpectator()) continue;
                Vec3 center = cand.position().add(0, cand.getBbHeight() * 0.5, 0);
                Vec3 toCand = center.subtract(eye);
                double proj = toCand.dot(look);
                if (proj <= 0.5 || proj > bestDist) continue;
                if (eye.add(look.scale(proj)).distanceToSqr(center) <= 1.35 * 1.35) {
                    bestDist = proj;
                    webVictim = cand;
                }
            }
        }

        if (webVictim != null) {
            d.webCooldownUntilTick = tickCount + 12L;
            held.shrink(1);
            player.containerMenu.broadcastChanges();

            Vec3 targetCenter = webVictim.position().add(0, 0.9, 0);
            drawWebLine(level, eye.add(0, -0.2, 0), targetCenter);

            // Spawn temporary 2.5s (50 ticks) cobweb trap around victim's feet & torso (auto-cleared cleanly!)
            BlockPos feet = webVictim.blockPosition();
            for (BlockPos bp : List.of(feet, feet.above())) {
                if (level.getBlockState(bp).isAir()) {
                    level.setBlock(bp, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
                    tempWebBlocks.put(bp.immutable(), tickCount + 50L);
                }
            }
            webVictim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, true, false, true));
            // Brief hotbar disarm scramble (pick a different hotbar slot!)
            int curSlot = webVictim.getInventory().getSelectedSlot();
            int scramble = (curSlot + 1 + rng.nextInt(8)) % 9;
            webVictim.getInventory().setSelectedSlot(scramble);
            webVictim.containerMenu.broadcastChanges();

            level.playSound(null, targetCenter.x, targetCenter.y, targetCenter.z, SoundEvents.COBWEB_PLACE, SoundSource.PLAYERS, 1.0f, 1.25f);
            SoundHelper.sendActionBar(player,
                    Component.literal("🕸 WEBBED " + webVictim.getGameProfile().name() + "! (2.5s Trap + Disarm!)")
                            .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            SoundHelper.sendActionBar(webVictim,
                    Component.literal("🕸 WEB-TRAPPED & DISARMED by " + d.name + "!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            return InteractionResult.SUCCESS;
        }

        // 2. Hit arena wall/ceiling -> Spider-Man Pendulum Web-Swing!
        if (bHit.getType() != HitResult.Type.BLOCK) {
            SoundHelper.play(player, SoundEvents.SNOWBALL_THROW, 0.5f, 1.7f);
            return InteractionResult.SUCCESS;
        }
        if (builtArena != null && bHit.getBlockPos().getY() >= builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 2) {
            SoundHelper.sendActionBar(player, Component.literal("🕸 Cannot web-swing off the lobby roof!").withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }

        d.webCooldownUntilTick = tickCount + 10L;
        d.webFallImmunityUntilTick = tickCount + 60L;
        held.shrink(1);
        player.containerMenu.broadcastChanges();

        Vec3 anchor = bHit.getLocation();
        drawWebLine(level, eye.add(0, -0.2, 0), anchor);

        // Smooth Spider-Man pendulum arc: combine toward-anchor pull + forward look momentum + lofty upward swing!
        Vec3 toAnchor = anchor.subtract(player.position()).normalize();
        Vec3 arcDir = toAnchor.scale(0.65).add(look.scale(0.55)).normalize();
        double swingSpeed = 1.65;
        player.fallDistance = 0.0;
        player.setDeltaMovement(arcDir.x * swingSpeed, Math.max(0.78, Math.min(1.35, arcDir.y * swingSpeed + 0.45)), arcDir.z * swingSpeed);
        player.syncVelocity = true;
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COBWEB_BREAK, SoundSource.PLAYERS, 0.9f, 1.55f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.65f, 1.5f);
        SoundHelper.sendActionBar(player, Component.literal("🕸 THWIP! WEB-SWING!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private static void drawWebLine(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = Math.max(6, Math.min(28, (int) (from.distanceTo(to) * 2.0)));
        DustParticleOptions whiteWeb = new DustParticleOptions(0xF8FAFC, 0.95f);
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(whiteWeb, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    private InteractionResult activateForceGrab(ServerPlayer player) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (tickCount < d.forceCooldownUntilTick) {
            int rem = (int) Math.ceil((d.forceCooldownUntilTick - tickCount) / 20.0);
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.5f, 1.3f);
            SoundHelper.sendActionBar(player, Component.literal("✦ The Force recharging... (" + rem + "s)").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        if (server == null) return InteractionResult.PASS;
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.THE_FORCE));
        double range = 16.0 + 4.0 * (stacks - 1);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        ServerPlayer target = null;
        double bestDist = range;
        for (DuelistState other : activeDuelists()) {
            if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
            ServerPlayer cand = server.getPlayerList().getPlayer(other.uuid);
            if (cand == null || !cand.isAlive() || cand.isSpectator()) continue;
            Vec3 center = cand.position().add(0, cand.getBbHeight() * 0.5, 0);
            Vec3 toCand = center.subtract(eye);
            double proj = toCand.dot(look);
            if (proj <= 0.5 || proj > bestDist) continue;
            if (eye.add(look.scale(proj)).distanceToSqr(center) <= 2.2 * 2.2) {
                bestDist = proj;
                target = cand;
            }
        }
        if (target == null) {
            SoundHelper.play(player, SoundEvents.BEACON_DEACTIVATE, 0.55f, 0.75f);
            SoundHelper.sendActionBar(player, Component.literal("✦ Aim at an enemy within " + (int) range + "m to Force-Grab!").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        int cdTicks = Math.max(70, 140 - 20 * (stacks - 1)); // 7s -> 6s -> 5s -> 3.5s
        d.forceCooldownUntilTick = tickCount + cdTicks;
        final UUID targetId = target.getUUID();
        activeForceGrabs.removeIf(fg -> fg.victimId.equals(targetId) || fg.casterId.equals(player.getUUID()));
        activeForceGrabs.add(new TrackedForceGrab(player.getUUID(), targetId, 30, stacks)); // 1.5s hold -> HURL!

        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 0.55f);
        SoundHelper.sendActionBar(player,
                Component.literal("✦ FORCE GRABBED " + target.getGameProfile().name() + "! Aim where to HURL them!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        SoundHelper.sendActionBar(target,
                Component.literal("✦ LIFTED BY THE FORCE (" + d.name + ")!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult activateTimeStop(ServerPlayer player) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        if (activeTimeStop != null) {
            SoundHelper.sendActionBar(player, Component.literal("⏳ Time is already stopped!").withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
        if (tickCount < d.timeStopCooldownUntilTick) {
            int rem = (int) Math.ceil((d.timeStopCooldownUntilTick - tickCount) / 20.0);
            SoundHelper.play(player, SoundEvents.DISPENSER_FAIL, 0.55f, 1.2f);
            SoundHelper.sendActionBar(player, Component.literal("⏳ Chronos Watch recharging... (" + rem + "s)").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.TIME_STOP));
        int durTicks = Math.min(80, 40 + 15 * (stacks - 1)); // 2.0s (+0.75s per extra stack, max 4s)
        d.timeStopCooldownUntilTick = tickCount + Math.max(140, 240 - 30 * (stacks - 1)); // 12s cd

        TrackedTimeStop ts = new TrackedTimeStop(player.getUUID(), durTicks);
        if (server != null) {
            for (DuelistState other : activeDuelists()) {
                if (other == d || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
                ServerPlayer opp = server.getPlayerList().getPlayer(other.uuid);
                if (opp != null && opp.isAlive() && !opp.isSpectator()) {
                    ts.frozenPlayerPos.put(opp.getUUID(), opp.position());
                }
            }
            broadcast(server, Component.literal("⏳ ZA WARUDO!! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                    .append(Component.literal(" STOPPED TIME! (" + String.format(java.util.Locale.US, "%.2g", durTicks / 20.0) + "s)")
                            .withStyle(ChatFormatting.YELLOW)));
        }
        activeTimeStop = ts;

        // Clockwork shockwave VFX + deep bass bell sound
        DustParticleOptions goldClock = new DustParticleOptions(0xFFD700, 1.7f);
        for (int i = 0; i < 32; i++) {
            double ang = (Math.PI * 2.0 * i) / 32.0;
            level.sendParticles(goldClock, player.getX() + Math.cos(ang) * 4.5, player.getY() + 1.0, player.getZ() + Math.sin(ang) * 4.5, 1, 0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.85f, 0.5f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0f, 0.55f);
        return InteractionResult.SUCCESS;
    }

    private InteractionResult launchBlueShell(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        if (server == null) return InteractionResult.PASS;

        // Lock onto the leading enemy (highest roundWins/pointWins/health alive enemy!)
        ServerPlayer leader = findBlueShellTarget(server, d);
        if (leader == null) {
            SoundHelper.sendActionBar(player, Component.literal("🐢 No enemy target found for Blue Shell!").withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        }

        held.shrink(1);
        player.containerMenu.broadcastChanges();
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.BLUE_SHELL));
        Vec3 spawn = player.getEyePosition().add(player.getLookAngle().normalize().scale(1.2));
        Vec3 initVel = leader.position().add(0, 1.5, 0).subtract(spawn).normalize().scale(0.95);
        activeBlueShells.add(new TrackedBlueShell(player.getUUID(), leader.getUUID(), spawn, initVel, 140, stacks));

        level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.35f);
        broadcast(server, Component.literal("🐢 BLUE SHELL INCOMING!! ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)
                .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                .append(Component.literal(" locked onto 1st-place ").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(leader.getGameProfile().name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD)));
        SoundHelper.sendTitle(leader,
                Component.literal("🐢 BLUE SHELL!").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD),
                Component.literal("Homing in on you — Parry or Portal!").withStyle(ChatFormatting.AQUA),
                2, 24, 6);
        return InteractionResult.SUCCESS;
    }

    private ServerPlayer findBlueShellTarget(MinecraftServer server, DuelistState caster) {
        ServerPlayer best = null;
        double bestScore = -1.0;
        for (DuelistState other : activeDuelists()) {
            if (other == caster || other.eliminatedThisPoint || other.phoenixRebirthing) continue;
            ServerPlayer sp = server.getPlayerList().getPlayer(other.uuid);
            if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;
            double score = other.roundWins * 1000.0 + other.pointWins * 100.0 + sp.getHealth();
            if (score > bestScore) {
                bestScore = score;
                best = sp;
            }
        }
        return best;
    }

    private InteractionResult activateDomainExpansion(ServerPlayer player, InteractionHand hand) {
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.eliminatedThisPoint || state != State.FIGHTING) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        held.shrink(1);
        player.containerMenu.broadcastChanges();

        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        int stacks = Math.max(1, stacksOf(d, RoundsPerk.DOMAIN_EXPANSION));
        double radius = 10.0 + 2.5 * (stacks - 1);
        int durTicks = 90 + 20 * (stacks - 1); // 4.5s (+1s per extra stack)
        activeDomains.add(new TrackedDomain(player.getUUID(), player.position(), durTicks, radius, stacks));

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.85f, 0.65f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.7f, 1.3f);
        if (server != null) {
            broadcast(server, Component.literal("✦ DOMAIN EXPANSION: INFINITE VOID!! ✦ ").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                    .append(Component.literal(d.name).withStyle(fighterColor(d.side), ChatFormatting.BOLD))
                    .append(Component.literal(" opened a 10m Void Dome!").withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        return InteractionResult.SUCCESS;
    }

    private void tickPopCulturePerks(MinecraftServer server, ServerLevel level) {
        if (state != State.FIGHTING) return;

        // 1. Kaioken Aura: crackling red/gold particles + Speed III + 0.5 heart/sec self-drain (stops at 1 HP)
        for (DuelistState d : activeDuelists()) {
            if (d.eliminatedThisPoint || d.phoenixRebirthing) continue;
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;

            if (d.kaiokenActive) {
                if (tickCount % 3L == 0L) {
                    DustParticleOptions redAura = new DustParticleOptions(0xFF2233, 1.35f);
                    DustParticleOptions goldAura = new DustParticleOptions(0xFFD700, 1.15f);
                    level.sendParticles(redAura, sp.getX(), sp.getY(0.5), sp.getZ(), 4, 0.4, 0.55, 0.4, 0.02);
                    level.sendParticles(goldAura, sp.getX(), sp.getY(0.6), sp.getZ(), 2, 0.35, 0.5, 0.35, 0.02);
                }
                if (tickCount % 20L == 0L) {
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 2, true, false, true));
                    float nextHp = sp.getHealth() - 1.0f; // 0.5 heart/sec drain
                    if (nextHp <= 1.0f) {
                        sp.setHealth(1.0f);
                        d.kaiokenActive = false;
                        RoundsPerk.ComputedStats st = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                        setAttr(sp, Attributes.ENTITY_INTERACTION_RANGE, st.effectiveReach() + (d.midairBonusActive ? 1.0 : 0.0));
                        sp.removeEffect(MobEffects.SPEED);
                        applyPermanentEffects(sp, st);
                        SoundHelper.play(sp, SoundEvents.FIRE_EXTINGUISH, 0.7f, 1.1f);
                        SoundHelper.sendActionBar(sp, Component.literal("⚡ Kaioken burned out at ½ ❤!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    } else {
                        sp.setHealth(nextHp);
                    }
                }
            }

            // Domain Expansion Cursed Burnout countdown
            if (d.domainBurnoutTicks > 0) {
                d.domainBurnoutTicks--;
                if (d.domainBurnoutTicks % 20 == 0 && d.domainBurnoutTicks > 0) {
                    sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 1, true, false, true));
                    sp.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 35, 1, true, false, true));
                    SoundHelper.sendActionBar(sp,
                            Component.literal("⚠ Cursed Burnout: " + (d.domainBurnoutTicks / 20) + "s (Weak/Slow/+30% Dmg Taken)")
                                    .withStyle(ChatFormatting.DARK_RED));
                }
            }
        }

        // 2. Domain Expansion active domes
        if (!activeDomains.isEmpty()) {
            Iterator<TrackedDomain> domIt = activeDomains.iterator();
            while (domIt.hasNext()) {
                TrackedDomain dom = domIt.next();
                dom.ticksRemaining--;
                if (tickCount % 4L == 0L) {
                    DustParticleOptions voidPurple = new DustParticleOptions(0x9333EA, 1.6f);
                    DustParticleOptions voidBlack = new DustParticleOptions(0x1E1B4B, 1.8f);
                    for (int i = 0; i < 24; i++) {
                        double ang = (Math.PI * 2.0 * i) / 24.0 + tickCount * 0.05;
                        double x = dom.center.x + Math.cos(ang) * dom.radius;
                        double z = dom.center.z + Math.sin(ang) * dom.radius;
                        level.sendParticles(i % 2 == 0 ? voidPurple : voidBlack, x, dom.center.y + 0.6, z, 1, 0.1, 0.3, 0.1, 0.0);
                        level.sendParticles(voidPurple, dom.center.x + Math.cos(ang) * (dom.radius * 0.7), dom.center.y + 4.5, dom.center.z + Math.sin(ang) * (dom.radius * 0.7), 1, 0.1, 0.1, 0.1, 0.0);
                    }
                }
                for (DuelistState f : activeDuelists()) {
                    if (f.eliminatedThisPoint || f.phoenixRebirthing) continue;
                    ServerPlayer sp = server.getPlayerList().getPlayer(f.uuid);
                    if (sp == null || !sp.isAlive() || sp.isSpectator()) continue;
                    if (sp.position().distanceToSqr(dom.center) > dom.radius * dom.radius) continue;
                    if (f.uuid.equals(dom.ownerId)) {
                        sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 1, true, false, true)); // Speed II inside own Domain
                    } else {
                        // Enemies trapped inside Infinite Void are completely frozen & blinded!
                        sp.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 6, true, false, true));
                        sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, true, false, true));
                        sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 25, 0, true, false, true));
                        sp.setDeltaMovement(0.0, Math.min(0.0, sp.getDeltaMovement().y), 0.0);
                        sp.syncVelocity = true;
                        if (sp.connection != null) {
                            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        }
                    }
                }
                if (dom.ticksRemaining <= 0) {
                    domIt.remove();
                    DuelistState ownerState = getDuelist(dom.ownerId);
                    ServerPlayer ownerSp = server.getPlayerList().getPlayer(dom.ownerId);
                    if (ownerState != null && !ownerState.eliminatedThisPoint) {
                        ownerState.domainBurnoutTicks = 120; // 6s Cursed Burnout!
                        if (ownerSp != null && ownerSp.isAlive()) {
                            ownerSp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1, true, false, true));
                            ownerSp.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1, true, false, true));
                            SoundHelper.play(ownerSp, SoundEvents.GLASS_BREAK, 1.0f, 0.65f);
                            SoundHelper.sendActionBar(ownerSp,
                                    Component.literal("⚠ DOMAIN COLLAPSED — 6s Cursed Burnout!").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                        }
                    }
                }
            }
        }

        // 3. The Force: telekinetic suspension in front of caster's crosshair -> Aim-HURL!
        if (!activeForceGrabs.isEmpty()) {
            Iterator<TrackedForceGrab> fgIt = activeForceGrabs.iterator();
            while (fgIt.hasNext()) {
                TrackedForceGrab fg = fgIt.next();
                ServerPlayer caster = server.getPlayerList().getPlayer(fg.casterId);
                ServerPlayer victim = server.getPlayerList().getPlayer(fg.victimId);
                DuelistState cState = getDuelist(fg.casterId);
                DuelistState vState = getDuelist(fg.victimId);
                if (caster == null || victim == null || !caster.isAlive() || !victim.isAlive()
                        || cState == null || vState == null || cState.eliminatedThisPoint || vState.eliminatedThisPoint) {
                    fgIt.remove();
                    continue;
                }
                fg.ticksRemaining--;
                Vec3 holdPos = caster.getEyePosition().add(caster.getLookAngle().normalize().scale(5.5));
                if (builtArena != null) {
                    holdPos = new Vec3(
                            Math.max(builtArena.minX() + 1.0, Math.min(builtArena.maxX() - 1.0, holdPos.x)),
                            Math.max(builtArena.voidDeathY() + 4.0, Math.min(builtArena.origin().getY() + RoundsArenaBuilder.LOBBY_OFFSET_Y - 3.5, holdPos.y)),
                            Math.max(builtArena.minZ() + 1.0, Math.min(builtArena.maxZ() - 1.0, holdPos.z))
                    );
                }
                if (fg.ticksRemaining > 0) {
                    Vec3 pull = holdPos.subtract(victim.position()).scale(0.55);
                    victim.fallDistance = 0.0;
                    victim.setDeltaMovement(pull);
                    victim.syncVelocity = true;
                    if (victim.connection != null) {
                        victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
                    }
                    if (fg.ticksRemaining % 3 == 0) {
                        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY(0.6), victim.getZ(), 4, 0.3, 0.35, 0.3, 0.02);
                    }
                    if (fg.ticksRemaining % 10 == 0) {
                        applyTrueDamage(level, victim, 1.0f, level.damageSources().magic());
                        if (state != State.FIGHTING || vState.eliminatedThisPoint) {
                            fgIt.remove();
                            continue;
                        }
                    }
                } else {
                    // HURL violently along caster's current look angle!
                    Vec3 throwDir = caster.getLookAngle().normalize();
                    double throwSpeed = (2.15 + 0.35 * (fg.stacks - 1)) * getIncomingKnockbackMultiplier(victim.getUUID());
                    victim.setDeltaMovement(throwDir.x * throwSpeed, Math.max(0.55, throwDir.y * throwSpeed + 0.35), throwDir.z * throwSpeed);
                    victim.syncVelocity = true;
                    if (victim.connection != null) {
                        victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
                    }
                    level.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY(0.5), victim.getZ(), 1, 0, 0, 0, 0);
                    level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.75f, 1.45f);
                    SoundHelper.sendActionBar(caster, Component.literal("✦ FORCE HURL!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    fgIt.remove();
                }
            }
        }

        // 4. Time Stop (Za Warudo): freeze enemies + projectiles -> detonate ALL stored damage when time resumes!
        if (activeTimeStop != null) {
            TrackedTimeStop ts = activeTimeStop;
            ts.ticksRemaining--;
            // Freeze enemies in place
            for (var entry : ts.frozenPlayerPos.entrySet()) {
                ServerPlayer opp = server.getPlayerList().getPlayer(entry.getKey());
                DuelistState oState = getDuelist(entry.getKey());
                if (opp == null || !opp.isAlive() || opp.isSpectator() || oState == null || oState.eliminatedThisPoint) continue;
                Vec3 lock = entry.getValue();
                if (opp.position().distanceToSqr(lock) > 0.04) {
                    teleport(opp, level, lock, opp.getYRot(), opp.getXRot());
                }
                opp.setDeltaMovement(Vec3.ZERO);
                opp.fallDistance = 0.0;
                opp.syncVelocity = true;
                if (opp.connection != null) {
                    opp.connection.send(new ClientboundSetEntityMotionPacket(opp));
                }
                if (tickCount % 5L == 0L) {
                    level.sendParticles(ParticleTypes.END_ROD, opp.getX(), opp.getY(0.5), opp.getZ(), 2, 0.3, 0.5, 0.3, 0.0);
                }
            }
            // Freeze all airborne projectiles in place!
            if (builtArena != null) {
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, builtArena.arenaBounds(), Entity::isAlive)) {
                    if (proj.getOwner() != null && proj.getOwner().getUUID().equals(ts.casterId)) continue;
                    ts.frozenProjVel.putIfAbsent(proj.getUUID(), proj.getDeltaMovement());
                    proj.setDeltaMovement(Vec3.ZERO);
                    proj.setNoGravity(true);
                    proj.syncVelocity = true;
                }
            }
            if (ts.ticksRemaining <= 0) {
                activeTimeStop = null;
                ServerPlayer caster = server.getPlayerList().getPlayer(ts.casterId);
                // Unfreeze projectiles
                if (builtArena != null) {
                    for (Projectile proj : level.getEntitiesOfClass(Projectile.class, builtArena.arenaBounds(), Entity::isAlive)) {
                        Vec3 saved = ts.frozenProjVel.remove(proj.getUUID());
                        if (saved != null) {
                            proj.setNoGravity(false);
                            proj.setDeltaMovement(saved);
                            proj.syncVelocity = true;
                        }
                    }
                }
                broadcast(server, Component.literal("⏱ TIME RESUMES!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                if (caster != null) {
                    level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.3f);
                }
                // Detonate ALL stored damage simultaneously!
                for (var dmgEntry : ts.storedDamage.entrySet()) {
                    ServerPlayer vic = server.getPlayerList().getPlayer(dmgEntry.getKey());
                    DuelistState vState = getDuelist(dmgEntry.getKey());
                    float total = dmgEntry.getValue();
                    if (vic == null || !vic.isAlive() || vState == null || vState.eliminatedThisPoint || total <= 0.0f) continue;
                    level.sendParticles(ParticleTypes.EXPLOSION, vic.getX(), vic.getY(0.5), vic.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                    level.sendParticles(ParticleTypes.CRIT, vic.getX(), vic.getY(0.5), vic.getZ(), 20, 0.4, 0.5, 0.4, 0.25);
                    if (caster != null) {
                        Vec3 away = vic.position().subtract(caster.position());
                        double hLen = Math.hypot(away.x, away.z);
                        double nx = hLen > 1e-4 ? away.x / hLen : 0.0;
                        double nz = hLen > 1e-4 ? away.z / hLen : 0.0;
                        double kbMult = getIncomingKnockbackMultiplier(vic.getUUID());
                        vic.setDeltaMovement(nx * 1.25 * kbMult, 0.55, nz * 1.25 * kbMult);
                        vic.syncVelocity = true;
                        if (vic.connection != null) {
                            vic.connection.send(new ClientboundSetEntityMotionPacket(vic));
                        }
                    }
                    applyingExtraDamage = true;
                    try {
                        DamageSource src = caster != null ? level.damageSources().playerAttack(caster) : level.damageSources().magic();
                        applyTrueDamage(level, vic, total, src);
                    } finally {
                        applyingExtraDamage = false;
                    }
                    if (state != State.FIGHTING) return;
                }
            }
        }

        // 5. Homing Spiny Blue Shells (Mario Kart!)
        if (!activeBlueShells.isEmpty()) {
            Iterator<TrackedBlueShell> shIt = activeBlueShells.iterator();
            while (shIt.hasNext()) {
                TrackedBlueShell shell = shIt.next();
                shell.ticksRemaining--;
                ServerPlayer target = shell.targetId != null ? server.getPlayerList().getPlayer(shell.targetId) : null;
                DuelistState tState = shell.targetId != null ? getDuelist(shell.targetId) : null;
                if (target == null || !target.isAlive() || target.isSpectator() || tState == null || tState.eliminatedThisPoint) {
                    DuelistState ownerD = getDuelist(shell.ownerId);
                    target = ownerD != null ? findBlueShellTarget(server, ownerD) : null;
                    shell.targetId = target != null ? target.getUUID() : null;
                }
                if (shell.ticksRemaining <= 0 || target == null) {
                    shIt.remove();
                    continue;
                }

                Vec3 goal = target.position().add(0, 1.1, 0);
                Vec3 toGoal = goal.subtract(shell.pos);
                double dist = toGoal.length();
                if (dist <= 1.75) {
                    // BOOM! Blue Shell impact!
                    ServerPlayer ownerSp = server.getPlayerList().getPlayer(shell.ownerId);
                    float blastDmg = 8.0f * shell.stacks; // 4 hearts per stack!
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, goal.x, goal.y, goal.z, 1, 0, 0, 0, 0);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, goal.x, goal.y, goal.z, 32, 0.7, 0.7, 0.7, 0.22);
                    level.playSound(null, goal.x, goal.y, goal.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 0.9f);

                    DamageSource src = ownerSp != null ? level.damageSources().explosion(ownerSp, ownerSp) : level.damageSources().magic();
                    boolean hit = target.hurtServer(level, src, blastDmg);
                    if (hit && state == State.FIGHTING && target.isAlive() && !target.isSpectator()) {
                        double kbMult = getIncomingKnockbackMultiplier(target.getUUID());
                        target.setDeltaMovement(shell.vel.x * 0.55 * kbMult, Math.min(1.6, 1.15 * kbMult), shell.vel.z * 0.55 * kbMult);
                        target.syncVelocity = true;
                        if (target.connection != null) {
                            target.connection.send(new ClientboundSetEntityMotionPacket(target));
                        }
                    }
                    shIt.remove();
                    if (state != State.FIGHTING) return;
                    continue;
                }

                // Smooth homing turn + hover cleanly over blocks
                Vec3 desired = toGoal.normalize().scale(0.92);
                shell.vel = shell.vel.scale(0.65).add(desired.scale(0.35)).normalize().scale(0.95);
                BlockPos nextBp = BlockPos.containing(shell.pos.add(shell.vel));
                if (!level.getBlockState(nextBp).isAir()) {
                    shell.pos = shell.pos.add(0, 0.85, 0); // Fly smoothly over obstacles!
                } else {
                    shell.pos = shell.pos.add(shell.vel);
                }

                DustParticleOptions blueShellDust = new DustParticleOptions(0x1D4ED8, 1.85f);
                DustParticleOptions wingWhite = new DustParticleOptions(0xFFFFFF, 1.15f);
                level.sendParticles(blueShellDust, shell.pos.x, shell.pos.y, shell.pos.z, 3, 0.15, 0.15, 0.15, 0.0);
                level.sendParticles(wingWhite, shell.pos.x, shell.pos.y + 0.35, shell.pos.z, 2, 0.35, 0.08, 0.35, 0.0);
                if (tickCount % 6L == 0L) {
                    level.playSound(null, shell.pos.x, shell.pos.y, shell.pos.z, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.65f, 1.65f);
                }
            }
        }

        // 6. Expire temporary Web-Shooter cobweb traps cleanly after 2.5s!
        if (!tempWebBlocks.isEmpty()) {
            Iterator<Map.Entry<BlockPos, Long>> webIt = tempWebBlocks.entrySet().iterator();
            while (webIt.hasNext()) {
                var e = webIt.next();
                if (tickCount >= e.getValue()) {
                    if (level.getBlockState(e.getKey()).is(Blocks.COBWEB)) {
                        level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    webIt.remove();
                }
            }
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
