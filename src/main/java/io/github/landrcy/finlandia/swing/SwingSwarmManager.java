package io.github.landrcy.finlandia.swing;

import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.mixin.MannequinAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Complete <b>Swing Swarm</b> subsystem:
 * <ul>
 *   <li>Summons up to <b>10 miniature skinned avatar clones</b> ({@code 0.30x} scale {@link Mannequin}s with the player's
 *       exact skin) walking and hopping around the player's legs</li>
 *   <li><b>Individual Clone Control</b>: cycle between {@code ALL} or any specific clone ({@code #1..#10}) with a glowing
 *       cyan selection ring to march, guard, attack, shoot, or build independently!</li>
 *   <li><b>Live Held-Item Mimicry</b>: every clone mirrors your held item — mini Swords slash enemies, mini Bows fire
 *       synchronized mini-arrow volleys, and held Blocks build cute scaled-down mini pillars!</li>
 *   <li><b>Full-Body Dissolve into Swarm &amp; Reassemble</b>: piece-by-piece animation starting at your <b>Head</b>, then
 *       <b>Arms</b>, <b>Torso</b>, and <b>Legs</b> jumping off into tiny clones as you shrink into the Lead Mini-Clone —
 *       and leaps back together in reverse order to rebuild full Steve!</li>
 *   <li><b>3 Swarm Hive Specials</b>: Dogpile Tackle, Living Clone Tower (ladder boost), and 360° Decoy Scatter!</li>
 * </ul>
 */
public final class SwingSwarmManager {

    public static final int MAX_CLONES = 10;
    public static final int FULL_BODY_CLONE_TARGET = 9; // + real mini-player = 10 tiny guys!
    public static final int DISSOLVE_TICKS = 36;        // 1.8s Head -> Arms -> Torso -> Legs jump-off!
    public static final int REASSEMBLE_TICKS = 28;      // 1.4s Legs -> Torso -> Arms -> Head rebuild!

    public static final String TAG_CLONE = "finlandia_swing_clone";
    public static final String TAG_SWARM_ARROW = "finlandia_swarm_arrow";
    public static final String TAG_OWNER_PREFIX = "finlandia_swing_owner_";

    public static String ownerTag(UUID ownerId) {
        return TAG_OWNER_PREFIX + ownerId;
    }

    public static String extractOwnerTag(Entity entity) {
        if (entity == null) return null;
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(TAG_OWNER_PREFIX)) {
                return tag;
            }
        }
        return null;
    }

    public static boolean isOwnClone(Entity owner, Entity candidate) {
        if (owner == null || candidate == null || !candidate.entityTags().contains(TAG_CLONE)) {
            return false;
        }
        String candOwner = extractOwnerTag(candidate);
        if (candOwner == null) return false;
        if (candOwner.equals(ownerTag(owner.getUUID()))) {
            return true;
        }
        String srcOwner = extractOwnerTag(owner);
        return srcOwner != null && srcOwner.equals(candOwner);
    }

    /**
     * Prevents Swarm arrows AND the owner's own bow arrows from colliding with or hurting
     * sibling Swarm clones or the clones' owner.
     */
    public static boolean shouldProjectileIgnore(Entity projectile, Entity candidate) {
        if (projectile == null || candidate == null) return false;
        // 1. Swarm-fired arrows pass cleanly through sibling clones AND their owner!
        if (projectile.entityTags().contains(TAG_SWARM_ARROW)) {
            String projOwner = extractOwnerTag(projectile);
            if (projOwner != null) {
                if (projOwner.equals(ownerTag(candidate.getUUID()))) {
                    return true;
                }
                if (candidate.entityTags().contains(TAG_CLONE) && projOwner.equals(extractOwnerTag(candidate))) {
                    return true;
                }
            }
        }
        // 2. Owner's own bow/crossbow projectiles pass cleanly through their own Swarm clones!
        if (projectile instanceof Projectile proj && candidate.entityTags().contains(TAG_CLONE)) {
            Entity owner = proj.getOwner();
            if (owner != null && isOwnClone(owner, candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Cancels ALL friendly damage between an owner and their Swarm clones (and between sibling clones),
     * whether from Sword slashes, sweeping attacks, Bow arrows, or Swarm abilities.
     */
    public static boolean isFriendlySwarmDamage(LivingEntity victim, DamageSource source) {
        if (victim == null || source == null) return false;
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();

        if (victim.entityTags().contains(TAG_CLONE)) {
            String victimOwner = extractOwnerTag(victim);
            if (victimOwner != null) {
                if (attacker != null) {
                    if (victimOwner.equals(ownerTag(attacker.getUUID()))) return true;
                    if (victimOwner.equals(extractOwnerTag(attacker))) return true;
                }
                if (direct != null) {
                    if (victimOwner.equals(ownerTag(direct.getUUID()))) return true;
                    if (victimOwner.equals(extractOwnerTag(direct))) return true;
                }
            }
            return false;
        }

        // Prevent owner from being hurt by their own clones' arrows!
        if (direct != null && direct.entityTags().contains(TAG_SWARM_ARROW)) {
            String arrowOwner = extractOwnerTag(direct);
            if (arrowOwner != null && arrowOwner.equals(ownerTag(victim.getUUID()))) {
                return true;
            }
        }
        return false;
    }

    public enum CloneOrder {
        FOLLOW,
        MOVE_HOLD,
        ATTACK_TARGET,
        TOWER_STACK,
        SCATTER_DECOY,
        REASSEMBLING
    }

    public static final class MiniClone {
        public final int slotNumber; // 1-based display index
        public final UUID entityId;
        public Mannequin entity;
        public CloneOrder order = CloneOrder.FOLLOW;
        public Vec3 waypoint = Vec3.ZERO;
        public UUID targetEntityId = null;
        public int orderTicksRemaining = 0;
        public int attackCooldown = 0;
        public int towerRank = 0;
        public float orbitOffsetRad = 0.0f;
        public double orbitRadius = 1.35;
        public int reassembleDelayTicks = 0;
        public boolean absorbed = false;

        MiniClone(int slotNumber, Mannequin entity, float orbitOffsetRad, double orbitRadius) {
            this.slotNumber = slotNumber;
            this.entityId = entity.getUUID();
            this.entity = entity;
            this.orbitOffsetRad = orbitOffsetRad;
            this.orbitRadius = orbitRadius;
        }
    }

    public static final class PlayerSwarm {
        public final List<MiniClone> clones = new ArrayList<>();
        /** -1 = ALL clones selected; 0..clones.size()-1 = individual clone index. */
        public int selectedIndex = -1;
        public int specialCycle = 0; // 0 = Dogpile, 1 = Living Tower, 2 = 360 Scatter

        // Full-Body Dissolve / Reassemble state machine
        public boolean fullBodySwarmActive = false;
        public boolean dissolving = false;
        public boolean reassembling = false;
        public int sequenceTick = 0;
        public float dissolveProgress = 0.0f; // 0.0 = whole Steve, 1.0 = full tiny swarm!

        // Mini-pillar blocks placed by block-mimicking clones (auto-cleaned on leave/reset!)
        public final Set<BlockPos> placedMiniBlocks = new LinkedHashSet<>();
        public int actionCooldownTicks = 0;
    }

    private final Map<UUID, PlayerSwarm> swarms = new HashMap<>();
    private final Random rng = new Random();
    private long tickCounter = 0L;

    public PlayerSwarm getSwarm(UUID playerId) {
        return swarms.get(playerId);
    }

    public PlayerSwarm getOrCreateSwarm(UUID playerId) {
        return swarms.computeIfAbsent(playerId, k -> new PlayerSwarm());
    }

    public int getCloneCount(UUID playerId) {
        PlayerSwarm ps = swarms.get(playerId);
        return ps == null ? 0 : ps.clones.size();
    }

    public float getDissolveProgress(UUID playerId) {
        PlayerSwarm ps = swarms.get(playerId);
        return ps == null ? 0.0f : ps.dissolveProgress;
    }

    public boolean isFullBodyTiny(UUID playerId) {
        PlayerSwarm ps = swarms.get(playerId);
        return ps != null && (ps.fullBodySwarmActive || ps.dissolveProgress >= 0.85f);
    }

    public String getSelectionLabel(UUID playerId) {
        PlayerSwarm ps = swarms.get(playerId);
        if (ps == null || ps.clones.isEmpty()) return "None";
        if (ps.selectedIndex < 0 || ps.selectedIndex >= ps.clones.size()) {
            return "ALL (" + ps.clones.size() + ")";
        }
        return "#" + ps.clones.get(ps.selectedIndex).slotNumber + "/" + ps.clones.size();
    }

    // --- Clone Spawning & Cleanup ---

    public MiniClone spawnClone(ServerLevel level, ServerPlayer owner, Vec3 pos, Vec3 initialVel) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (ps.clones.size() >= MAX_CLONES) {
            return null;
        }
        Mannequin clone = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
        if (clone == null) {
            return null;
        }
        int num = nextSlotNumber(ps);
        clone.setPos(pos.x, pos.y, pos.z);
        clone.setYRot(owner.getYRot());
        clone.setYHeadRot(owner.getYRot());
        clone.setYBodyRot(owner.getYRot());

        MannequinAccessor acc = (MannequinAccessor) clone;
        acc.finlandia$setProfile(ResolvableProfile.createResolved(owner.getGameProfile()));
        acc.finlandia$setHideDescription(true);
        acc.finlandia$setImmovable(false);

        var scaleAttr = clone.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(0.30);
        }
        var maxHpAttr = clone.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(12.0);
        }
        var safeFallAttr = clone.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (safeFallAttr != null) {
            safeFallAttr.setBaseValue(64.0);
        }
        clone.setHealth(12.0f);
        clone.refreshDimensions();
        clone.setCustomName(Component.literal("#" + num).withStyle(ChatFormatting.AQUA));
        clone.setCustomNameVisible(true);
        clone.addTag(TAG_CLONE);
        clone.addTag(ownerTag(owner.getUUID()));

        // Mirror owner's currently held item immediately!
        mirrorHeldItem(owner, clone);

        if (initialVel != null && initialVel.lengthSqr() > 1e-4) {
            clone.setDeltaMovement(initialVel);
            clone.syncVelocity = true;
        }
        level.addFreshEntity(clone);

        float angle = (float) ((ps.clones.size() * 2.0 * Math.PI) / 6.0);
        double radius = 1.15 + (ps.clones.size() % 3) * 0.35;
        MiniClone mc = new MiniClone(num, clone, angle, radius);
        ps.clones.add(mc);
        refreshSelectionLabels(ps);
        return mc;
    }

    public int spawnPack(ServerLevel level, ServerPlayer owner, int count) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            double ang = (i * 2.0 * Math.PI) / Math.max(1, count);
            Vec3 p = owner.position().add(Math.cos(ang) * 1.1, 0.35, Math.sin(ang) * 1.1);
            Vec3 vel = new Vec3(Math.cos(ang) * 0.28, 0.36, Math.sin(ang) * 0.28);
            if (spawnClone(level, owner, p, vel) != null) {
                spawned++;
            }
        }
        if (spawned > 0) {
            level.sendParticles(ParticleTypes.CLOUD, owner.getX(), owner.getY() + 0.6, owner.getZ(), 16, 0.7, 0.4, 0.7, 0.06);
            SoundHelper.play(owner, SoundEvents.CHICKEN_EGG, 0.8f, 1.45f);
            SoundHelper.sendActionBar(owner, Component.literal("👥 Summoned " + spawned + " Mini-Clones! (Total: " + ps.clones.size() + " — Press R to select individual clones!)")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        return spawned;
    }

    public void dismissAll(ServerLevel level, ServerPlayer owner, boolean clearBlocks) {
        PlayerSwarm ps = swarms.get(owner.getUUID());
        if (ps == null) return;
        for (MiniClone mc : ps.clones) {
            if (mc.entity != null && !mc.entity.isRemoved()) {
                if (level != null) {
                    level.sendParticles(ParticleTypes.POOF, mc.entity.getX(), mc.entity.getY() + 0.3, mc.entity.getZ(), 4, 0.15, 0.15, 0.15, 0.02);
                }
                mc.entity.discard();
            }
        }
        ps.clones.clear();
        ps.selectedIndex = -1;
        ps.fullBodySwarmActive = false;
        ps.dissolving = false;
        ps.reassembling = false;
        ps.sequenceTick = 0;
        ps.dissolveProgress = 0.0f;
        if (clearBlocks && level != null) {
            clearMiniBlocks(level, ps);
        }
    }

    public void clearMiniBlocks(ServerLevel level, PlayerSwarm ps) {
        if (level == null || ps == null || ps.placedMiniBlocks.isEmpty()) return;
        for (BlockPos bp : ps.placedMiniBlocks) {
            if (!level.getBlockState(bp).isAir()) {
                level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        ps.placedMiniBlocks.clear();
    }

    public void removePlayer(ServerPlayer owner) {
        if (owner == null) return;
        ServerLevel level = owner.level() instanceof ServerLevel sl ? sl : null;
        dismissAll(level, owner, true);
        swarms.remove(owner.getUUID());
    }

    // --- Individual Clone Selection ---

    public void cycleSelection(ServerPlayer owner) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (ps.clones.isEmpty()) {
            SoundHelper.sendActionBar(owner, Component.literal("👥 No Mini-Clones out yet — Right-click Swarm Controller to summon!")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        if (ps.selectedIndex < 0) {
            ps.selectedIndex = 0;
        } else if (ps.selectedIndex + 1 < ps.clones.size()) {
            ps.selectedIndex++;
        } else {
            ps.selectedIndex = -1; // wrap back to ALL
        }
        refreshSelectionLabels(ps);
        SoundHelper.play(owner, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, ps.selectedIndex < 0 ? 1.0f : 1.35f);
        String msg = ps.selectedIndex < 0
                ? "👥 Controlling: ALL Mini-Clones (" + ps.clones.size() + ")"
                : "★ Individually Controlling: Clone #" + ps.clones.get(ps.selectedIndex).slotNumber + " of " + ps.clones.size() + "!";
        SoundHelper.sendActionBar(owner, Component.literal(msg)
                .withStyle(ps.selectedIndex < 0 ? ChatFormatting.AQUA : ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    public void selectCloneIndex(ServerPlayer owner, int index) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (index < 0 || index >= ps.clones.size()) {
            ps.selectedIndex = -1;
        } else {
            ps.selectedIndex = index;
        }
        refreshSelectionLabels(ps);
        SoundHelper.play(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.35f);
        SoundHelper.sendActionBar(owner, Component.literal("👥 Selected: " + getSelectionLabel(owner.getUUID()))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    public void recallAllToFollow(ServerPlayer owner) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        for (MiniClone mc : ps.clones) {
            mc.order = CloneOrder.FOLLOW;
            mc.targetEntityId = null;
            mc.orderTicksRemaining = 0;
        }
        SoundHelper.play(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
        SoundHelper.sendActionBar(owner, Component.literal("👥 All Mini-Clones rallying back around your legs!")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
    }

    // --- Full-Body Dissolve into Swarm (Head -> Arms -> Torso -> Legs) & Reassemble! ---

    public void toggleFullBodySwarm(ServerLevel level, ServerPlayer owner) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);

        if (ps.dissolving || ps.reassembling) {
            return; // let current transition finish smoothly
        }

        if (!ps.fullBodySwarmActive) {
            // Start PIECE-BY-PIECE DISSOLVE (Head -> Arms -> Torso -> Legs jump off!)
            ps.dissolving = true;
            ps.reassembling = false;
            ps.sequenceTick = 0;
            ps.dissolveProgress = 0.02f;
            SoundHelper.play(owner, SoundEvents.SLIME_SQUISH, 1.0f, 1.35f);
            SoundHelper.sendActionBar(owner,
                    Component.literal("🧩 DISSOLVING INTO FULL SWARM... (Head → Arms → Torso → Legs!)")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        } else {
            // Start REASSEMBLE (Clones jump back into Legs -> Torso -> Arms -> Head!)
            ps.reassembling = true;
            ps.dissolving = false;
            ps.sequenceTick = 0;
            int idx = 0;
            for (MiniClone mc : ps.clones) {
                mc.order = CloneOrder.REASSEMBLING;
                mc.absorbed = false;
                mc.reassembleDelayTicks = (idx * 2);
                idx++;
            }
            SoundHelper.play(owner, SoundEvents.BEACON_ACTIVATE, 0.7f, 1.4f);
            SoundHelper.sendActionBar(owner,
                    Component.literal("🧩 REASSEMBLING BODY... (Clones jumping back together!)")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
    }

    // --- Swarm Commands (Attack / Bow Volley / Mini-Pillar Build / March / Specials) ---

    public void commandMoveOrSummon(ServerLevel level, ServerPlayer owner) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (ps.clones.isEmpty()) {
            spawnPack(level, owner, 5);
            return;
        }
        List<MiniClone> controlled = getControlledClones(ps);
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(34.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 dest = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().add(0, 0.15, 0)
                : eye.add(look.scale(10.0));

        int i = 0;
        for (MiniClone mc : controlled) {
            double ang = (i * 2.0 * Math.PI) / Math.max(1, controlled.size());
            double spread = controlled.size() == 1 ? 0.0 : 0.75;
            mc.order = CloneOrder.MOVE_HOLD;
            mc.waypoint = dest.add(Math.cos(ang) * spread, 0, Math.sin(ang) * spread);
            mc.targetEntityId = null;
            mc.orderTicksRemaining = 20 * 25;
            i++;
        }
        level.sendParticles(new DustParticleOptions(0x38BDF8, 1.0f), dest.x, dest.y + 0.25, dest.z, 14, 0.35, 0.1, 0.35, 0.0);
        SoundHelper.play(owner, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.75f, 1.4f);
        SoundHelper.sendActionBar(owner, Component.literal("📍 Sent " + getSelectionLabel(owner.getUUID()) + " to march & hold position!")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
    }

    public void commandMimicAction(ServerLevel level, ServerPlayer owner) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (ps.clones.isEmpty() || ps.actionCooldownTicks > 0) {
            if (ps.clones.isEmpty()) {
                spawnPack(level, owner, 4);
            }
            return;
        }
        ps.actionCooldownTicks = 8;

        List<MiniClone> controlled = getControlledClones(ps);
        ItemStack mimic = resolveMimicItem(owner);

        // 1. Holding a BOW / CROSSBOW -> Synchronized Mini-Arrow Volley!
        if (mimic.getItem() instanceof BowItem || mimic.getItem() instanceof CrossbowItem) {
            Vec3 aimPoint = raycastAimPoint(level, owner, 42.0);
            int fired = 0;
            for (MiniClone mc : controlled) {
                if (mc.entity == null || !mc.entity.isAlive()) continue;
                Vec3 from = mc.entity.position().add(0, 0.50, 0);
                Vec3 dir = aimPoint.subtract(from).normalize();
                Vec3 muzzle = from.add(dir.scale(0.32));
                Arrow arrow = new Arrow(EntityTypes.ARROW, level);
                arrow.setOwner(owner);
                arrow.addTag(TAG_SWARM_ARROW);
                arrow.addTag(ownerTag(owner.getUUID()));
                arrow.setPos(muzzle.x, muzzle.y, muzzle.z);
                arrow.shoot(dir.x, dir.y + 0.04, dir.z, 2.35f, 2.4f);
                arrow.setBaseDamage(1.4);
                arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
                level.addFreshEntity(arrow);
                mc.entity.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                fired++;
            }
            SoundHelper.play(owner, SoundEvents.ARROW_SHOOT, 0.9f, 1.55f);
            SoundHelper.sendActionBar(owner, Component.literal("🏹 Swarm Volley! " + fired + " tiny arrows fired!")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            return;
        }

        // 2. Holding a BLOCK -> Each selected clone builds a cute scaled-down mini-pillar!
        if (mimic.getItem() instanceof BlockItem blockItem) {
            BlockState stateToPlace = blockItem.getBlock().defaultBlockState();
            Vec3 aimPoint = raycastAimPoint(level, owner, 24.0);
            BlockPos baseCenter = BlockPos.containing(aimPoint.x, aimPoint.y, aimPoint.z);
            int builtCount = 0;
            int idx = 0;
            for (MiniClone mc : controlled) {
                if (mc.entity == null || !mc.entity.isAlive()) continue;
                int ox = (controlled.size() == 1) ? 0 : ((idx % 3) - 1) * 2;
                int oz = (controlled.size() == 1) ? 0 : ((idx / 3) - 1) * 2;
                BlockPos col = baseCenter.offset(ox, 0, oz);
                // Drop col down to first solid ground within 6 blocks so pillars sit cleanly on floor!
                for (int d = 0; d < 6; d++) {
                    if (!level.getBlockState(col.below()).isAir()) break;
                    col = col.below();
                }
                // Build a 2-block-tall mini pillar (matching scaled mini-builder vibe!)
                int pillarH = 2;
                boolean placedAny = false;
                for (int dy = 0; dy < pillarH; dy++) {
                    BlockPos bp = col.above(dy);
                    if (level.getBlockState(bp).isAir() || level.getBlockState(bp).canBeReplaced()) {
                        level.setBlock(bp, stateToPlace, Block.UPDATE_ALL);
                        ps.placedMiniBlocks.add(bp.immutable());
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stateToPlace),
                                bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.04);
                        placedAny = true;
                    }
                }
                if (placedAny) {
                    builtCount++;
                    mc.order = CloneOrder.MOVE_HOLD;
                    mc.waypoint = new Vec3(col.getX() + 0.5, col.getY() + pillarH + 0.05, col.getZ() + 0.5);
                    mc.orderTicksRemaining = 80;
                    mc.entity.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                }
                idx++;
            }
            if (builtCount > 0) {
                level.playSound(null, baseCenter.getX() + 0.5, baseCenter.getY() + 0.5, baseCenter.getZ() + 0.5,
                        SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.9f, 1.45f);
                SoundHelper.sendActionBar(owner, Component.literal("🧱 Mini-Builders erected " + builtCount + " mini pillars!")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            }
            return;
        }

        // 3. Default / Sword -> Swarm Charge & Slash nearest enemy/dummy at crosshair!
        LivingEntity target = findTargetNearCrosshair(level, owner, 26.0, ps);
        Vec3 targetPos = target != null ? target.position() : raycastAimPoint(level, owner, 20.0);
        for (MiniClone mc : controlled) {
            mc.order = CloneOrder.ATTACK_TARGET;
            mc.targetEntityId = target != null ? target.getUUID() : null;
            mc.waypoint = targetPos;
            mc.orderTicksRemaining = 140;
            if (mc.entity != null && mc.entity.isAlive()) {
                Vec3 lunge = targetPos.subtract(mc.entity.position());
                if (lunge.lengthSqr() > 0.1) {
                    Vec3 dir = lunge.normalize();
                    mc.entity.setDeltaMovement(dir.x * 0.52, 0.34, dir.z * 0.52);
                    mc.entity.syncVelocity = true;
                }
                mc.entity.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            }
        }
        SoundHelper.play(owner, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.55f);
        SoundHelper.sendActionBar(owner, Component.literal("⚔ " + getSelectionLabel(owner.getUUID()) + " Swarm Attack!")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
    }

    public void triggerSwarmSpecial(ServerLevel level, ServerPlayer owner, int explicitMode) {
        PlayerSwarm ps = getOrCreateSwarm(owner.getUUID());
        pruneDeadClones(ps);
        if (ps.clones.isEmpty()) {
            spawnPack(level, owner, 6);
        }
        int mode = explicitMode >= 0 ? explicitMode : (ps.specialCycle++ % 3);
        switch (mode) {
            case 0 -> {
                // SWARM DOGPILE: Launch ALL clones flying onto target!
                LivingEntity target = findTargetNearCrosshair(level, owner, 28.0, ps);
                Vec3 dest = target != null ? target.position().add(0, 0.5, 0) : raycastAimPoint(level, owner, 18.0);
                for (MiniClone mc : ps.clones) {
                    if (mc.entity == null || !mc.entity.isAlive()) continue;
                    mc.order = CloneOrder.ATTACK_TARGET;
                    mc.targetEntityId = target != null ? target.getUUID() : null;
                    mc.waypoint = dest;
                    mc.orderTicksRemaining = 140;
                    Vec3 to = dest.subtract(mc.entity.position());
                    Vec3 dir = to.lengthSqr() > 0.05 ? to.normalize() : owner.getLookAngle();
                    mc.entity.setDeltaMovement(dir.x * 0.95, 0.55 + rng.nextDouble() * 0.25, dir.z * 0.95);
                    mc.entity.syncVelocity = true;
                }
                SoundHelper.play(owner, SoundEvents.SLIME_JUMP, 1.0f, 1.35f);
                SoundHelper.sendActionBar(owner, Component.literal("💥 SWARM DOGPILE! All " + ps.clones.size() + " mini-clones launched!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            case 1 -> {
                // LIVING SWARM TOWER: Stack clones vertically on each other's shoulders + boost player skyward!
                Vec3 towerBase = owner.position().add(owner.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2));
                int rank = 0;
                for (MiniClone mc : ps.clones) {
                    mc.order = CloneOrder.TOWER_STACK;
                    mc.waypoint = towerBase;
                    mc.towerRank = rank++;
                    mc.orderTicksRemaining = 140;
                }
                owner.setDeltaMovement(owner.getDeltaMovement().x, Math.max(0.95, 0.55 + Math.min(6, ps.clones.size()) * 0.12), owner.getDeltaMovement().z);
                owner.syncVelocity = true;
                owner.connection.send(new ClientboundSetEntityMotionPacket(owner));
                level.sendParticles(ParticleTypes.CLOUD, towerBase.x, towerBase.y + 1.0, towerBase.z, 18, 0.3, 1.4, 0.3, 0.04);
                SoundHelper.play(owner, SoundEvents.PISTON_EXTEND, 0.9f, 1.45f);
                SoundHelper.sendActionBar(owner, Component.literal("🗼 LIVING SWARM TOWER! Boosted up by your mini-clones!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
            default -> {
                // 360° DECOY SCATTER: Burst all clones outward so nobody knows which tiny guy is real!
                int n = Math.max(1, ps.clones.size());
                for (int i = 0; i < ps.clones.size(); i++) {
                    MiniClone mc = ps.clones.get(i);
                    double ang = (i * 2.0 * Math.PI) / n + rng.nextDouble() * 0.4;
                    double dist = 7.0 + rng.nextDouble() * 4.0;
                    mc.order = CloneOrder.SCATTER_DECOY;
                    mc.waypoint = owner.position().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
                    mc.orderTicksRemaining = 100;
                    if (mc.entity != null && mc.entity.isAlive()) {
                        mc.entity.setDeltaMovement(Math.cos(ang) * 0.65, 0.42, Math.sin(ang) * 0.65);
                        mc.entity.syncVelocity = true;
                    }
                }
                level.sendParticles(ParticleTypes.POOF, owner.getX(), owner.getY() + 0.5, owner.getZ(), 24, 0.7, 0.4, 0.7, 0.1);
                SoundHelper.play(owner, SoundEvents.FIREWORK_ROCKET_BLAST, 0.85f, 1.6f);
                SoundHelper.sendActionBar(owner, Component.literal("🌀 360° SWARM SCATTER! Good luck finding the real you!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
        }
    }

    /**
     * Fires a synchronized mini-arrow volley from all selected clones at the EXACT tick the player
     * releases their own Bow — matching the player's draw charge velocity, crit state, and crosshair aim!
     */
    public void onOwnerBowRelease(ServerLevel level, ServerPlayer owner, float power) {
        PlayerSwarm ps = swarms.get(owner.getUUID());
        if (ps == null) return;
        pruneDeadClones(ps);
        if (ps.clones.isEmpty()) return;

        List<MiniClone> controlled = getControlledClones(ps);
        Vec3 aimPoint = raycastAimPoint(level, owner, 52.0);
        float speed = Math.max(0.65f, power * 3.0f);
        boolean crit = power >= 0.98f;
        int fired = 0;

        for (MiniClone mc : controlled) {
            Mannequin ent = mc.entity;
            if (ent == null || !ent.isAlive() || ent.isRemoved()) continue;
            if (ent.isUsingItem()) {
                ent.stopUsingItem();
            }
            Vec3 from = ent.position().add(0, 0.50, 0);
            Vec3 toAim = aimPoint.subtract(from);
            double dist = toAim.length();
            Vec3 dir = dist > 1e-4 ? toAim.scale(1.0 / dist) : owner.getLookAngle().normalize();
            Vec3 muzzle = from.add(dir.scale(0.32));

            // Aim clone cleanly at the shot direction
            float yaw = (float) (Math.atan2(-dir.x, dir.z) * (180.0 / Math.PI));
            ent.setYRot(yaw);
            ent.setYHeadRot(yaw);
            ent.setYBodyRot(yaw);

            Arrow arrow = new Arrow(EntityTypes.ARROW, level);
            arrow.setOwner(owner);
            arrow.addTag(TAG_SWARM_ARROW);
            arrow.addTag(ownerTag(owner.getUUID()));
            arrow.setPos(muzzle.x, muzzle.y, muzzle.z);
            double arcLift = Math.min(0.14, dist * 0.0022);
            arrow.shoot(dir.x, dir.y + arcLift, dir.z, speed, 1.4f);
            arrow.setBaseDamage(1.0 + power * 1.4);
            arrow.setCritArrow(crit);
            arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
            ent.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            fired++;
        }

        if (fired > 0) {
            SoundHelper.play(owner, SoundEvents.ARROW_SHOOT, 0.7f, 1.55f);
            SoundHelper.sendActionBar(owner, Component.literal("🏹 Synced Swarm Volley! (" + fired + " tiny arrows @ " + Math.round(power * 100f) + "% power)")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        }
    }

    // --- Per-Tick Update ---

    public void tickAll(ServerLevel level, List<ServerPlayer> players) {
        tickCounter++;
        for (ServerPlayer owner : players) {
            PlayerSwarm ps = swarms.get(owner.getUUID());
            if (ps == null) continue;
            if (ps.actionCooldownTicks > 0) ps.actionCooldownTicks--;

            // 1. Tick piece-by-piece FULL-BODY DISSOLVE (Head -> Arms -> Torso -> Legs!)
            if (ps.dissolving) {
                tickDissolveSequence(level, owner, ps);
            } else if (ps.reassembling) {
                tickReassembleSequence(level, owner, ps);
            }

            pruneDeadClones(ps);
            if (ps.clones.isEmpty()) continue;

            boolean ownerDrawingBow = owner.isUsingItem() && owner.getUseItem().getItem() instanceof BowItem;
            Vec3 bowAimPoint = ownerDrawingBow ? raycastAimPoint(level, owner, 46.0) : null;

            // 2. Tick every mini-clone (live held-item mimicry, synchronized bow draw, movement, attack, selection ring!)
            for (int i = 0; i < ps.clones.size(); i++) {
                MiniClone mc = ps.clones.get(i);
                Mannequin ent = mc.entity;
                if (ent == null || !ent.isAlive() || ent.isRemoved()) continue;

                // Mirror held item immediately while drawing bow, or every 4 ticks otherwise
                if (ownerDrawingBow || (tickCounter + i) % 4L == 0L) {
                    mirrorHeldItem(owner, ent);
                }

                boolean cloneSelected = (ps.selectedIndex < 0 || ps.selectedIndex == i);
                if (ownerDrawingBow && cloneSelected && ent.getMainHandItem().getItem() instanceof BowItem) {
                    if (!ent.isUsingItem()) {
                        ent.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                    }
                    if (bowAimPoint != null) {
                        Vec3 toAim = bowAimPoint.subtract(ent.position().add(0, 0.50, 0));
                        if (toAim.lengthSqr() > 1e-4) {
                            Vec3 dir = toAim.normalize();
                            float yaw = (float) (Math.atan2(-dir.x, dir.z) * (180.0 / Math.PI));
                            float pitch = (float) (-Math.asin(Mth.clamp(dir.y, -1.0, 1.0)) * (180.0 / Math.PI));
                            ent.setYRot(yaw);
                            ent.setYHeadRot(yaw);
                            ent.setYBodyRot(yaw);
                            ent.setXRot(pitch);
                        }
                    }
                } else if (ent.isUsingItem()) {
                    ent.stopUsingItem();
                }

                // Glowing cyan selection ring around individually selected clone!
                if (ps.selectedIndex == i && tickCounter % 4L == 0L) {
                    level.sendParticles(new DustParticleOptions(0x22D3EE, 0.9f),
                            ent.getX(), ent.getY() + 0.65, ent.getZ(), 3, 0.18, 0.08, 0.18, 0.0);
                }

                if (mc.attackCooldown > 0) mc.attackCooldown--;
                if (mc.orderTicksRemaining > 0) {
                    mc.orderTicksRemaining--;
                    if (mc.orderTicksRemaining == 0 && mc.order != CloneOrder.REASSEMBLING) {
                        mc.order = CloneOrder.FOLLOW;
                        mc.targetEntityId = null;
                    }
                }

                tickCloneBehavior(level, owner, ps, mc, i);
            }
        }
    }

    private void tickDissolveSequence(ServerLevel level, ServerPlayer owner, PlayerSwarm ps) {
        ps.sequenceTick++;
        ps.dissolveProgress = Mth.clamp(ps.sequenceTick / (float) DISSOLVE_TICKS, 0.0f, 1.0f);

        // Piece-by-piece jump-off schedule:
        // Head (ticks 4, 8) -> Arms (13, 17) -> Torso (21, 24, 27) -> Legs (31, 35)!
        double spawnYOffset = -1.0;
        String stageName = null;
        if (ps.sequenceTick == 4 || ps.sequenceTick == 8) {
            spawnYOffset = 1.62;
            stageName = "HEAD";
        } else if (ps.sequenceTick == 13 || ps.sequenceTick == 17) {
            spawnYOffset = 1.32;
            stageName = "ARMS";
        } else if (ps.sequenceTick == 21 || ps.sequenceTick == 24 || ps.sequenceTick == 27) {
            spawnYOffset = 1.00;
            stageName = "TORSO";
        } else if (ps.sequenceTick == 31 || ps.sequenceTick == 35) {
            spawnYOffset = 0.42;
            stageName = "LEGS";
        }

        if (spawnYOffset >= 0.0 && ps.clones.size() < MAX_CLONES) {
            double ang = (ps.sequenceTick * 1.35) + rng.nextDouble() * 0.4;
            Vec3 spawnPos = owner.position().add(Math.cos(ang) * 0.35, spawnYOffset, Math.sin(ang) * 0.35);
            Vec3 hopVel = new Vec3(Math.cos(ang) * 0.34, 0.38 + rng.nextDouble() * 0.14, Math.sin(ang) * 0.34);
            spawnClone(level, owner, spawnPos, hopVel);
            level.sendParticles(ParticleTypes.POOF, spawnPos.x, spawnPos.y, spawnPos.z, 8, 0.18, 0.18, 0.18, 0.05);
            float pitch = 0.95f + ps.dissolveProgress * 0.85f;
            level.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8f, pitch);
            if (stageName != null && (ps.sequenceTick == 4 || ps.sequenceTick == 13 || ps.sequenceTick == 21 || ps.sequenceTick == 31)) {
                SoundHelper.sendActionBar(owner, Component.literal("🧩 " + stageName + " splitting into Mini-Clones...")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
        }

        if (ps.sequenceTick >= DISSOLVE_TICKS) {
            ps.dissolving = false;
            ps.fullBodySwarmActive = true;
            ps.dissolveProgress = 1.0f;
            level.sendParticles(ParticleTypes.CLOUD, owner.getX(), owner.getY() + 0.5, owner.getZ(), 20, 0.5, 0.35, 0.5, 0.08);
            SoundHelper.play(owner, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.75f, 1.65f);
            SoundHelper.sendActionBar(owner,
                    Component.literal("👥 FULL SWARM ACTIVE! You're now a tiny Lead Clone with " + ps.clones.size() + " buddies!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
    }

    private void tickReassembleSequence(ServerLevel level, ServerPlayer owner, PlayerSwarm ps) {
        ps.sequenceTick++;
        ps.dissolveProgress = Mth.clamp(1.0f - (ps.sequenceTick / (float) REASSEMBLE_TICKS), 0.0f, 1.0f);

        // Leap clones back into owner's body one-by-one (legs -> torso -> arms -> head!)
        Iterator<MiniClone> it = ps.clones.iterator();
        while (it.hasNext()) {
            MiniClone mc = it.next();
            if (mc.entity == null || mc.entity.isRemoved()) {
                it.remove();
                continue;
            }
            if (ps.sequenceTick < mc.reassembleDelayTicks) continue;

            // Target climbs from legs (0.35) up to head (1.65) as body rebuilds!
            double rebuildY = 0.35 + (1.0 - ps.dissolveProgress) * 1.30;
            Vec3 target = owner.position().add(0, rebuildY, 0);
            Vec3 diff = target.subtract(mc.entity.position());
            double dist = diff.length();
            if (dist < 0.75 || ps.sequenceTick >= REASSEMBLE_TICKS - 1) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.x, target.y, target.z, 5, 0.25, 0.25, 0.25, 0.03);
                float pitch = 0.9f + (1.0f - ps.dissolveProgress) * 0.95f;
                level.playSound(null, target.x, target.y, target.z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, pitch);
                mc.entity.discard();
                it.remove();
            } else {
                Vec3 pull = diff.scale(1.0 / dist).scale(Math.min(0.85, 0.45 + dist * 0.12));
                mc.entity.setDeltaMovement(pull.x, pull.y + 0.12, pull.z);
                mc.entity.syncVelocity = true;
            }
        }

        if (ps.sequenceTick >= REASSEMBLE_TICKS || ps.clones.isEmpty()) {
            // Discard any stragglers cleanly
            for (MiniClone mc : ps.clones) {
                if (mc.entity != null && !mc.entity.isRemoved()) mc.entity.discard();
            }
            ps.clones.clear();
            ps.selectedIndex = -1;
            ps.reassembling = false;
            ps.fullBodySwarmActive = false;
            ps.dissolveProgress = 0.0f;
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, owner.getX(), owner.getY() + 1.0, owner.getZ(), 24, 0.45, 0.7, 0.45, 0.22);
            SoundHelper.play(owner, SoundEvents.PLAYER_LEVELUP, 0.85f, 1.35f);
            SoundHelper.sendActionBar(owner,
                    Component.literal("✨ REASSEMBLED! Back to Full-Size Steve!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    private void tickCloneBehavior(ServerLevel level, ServerPlayer owner, PlayerSwarm ps, MiniClone mc, int index) {
        Mannequin ent = mc.entity;
        if (mc.order == CloneOrder.REASSEMBLING) return;

        if (mc.order == CloneOrder.TOWER_STACK) {
            Vec3 stackPos = mc.waypoint.add(0, mc.towerRank * 0.56, 0);
            Vec3 delta = stackPos.subtract(ent.position());
            ent.setDeltaMovement(delta.scale(0.45));
            ent.syncVelocity = true;
            ent.setYRot(owner.getYRot());
            ent.setYHeadRot(owner.getYRot());
            return;
        }

        Vec3 desired;
        LivingEntity attackTarget = null;
        if (mc.order == CloneOrder.ATTACK_TARGET) {
            if (mc.targetEntityId != null && level.getEntity(mc.targetEntityId) instanceof LivingEntity le && le.isAlive()) {
                attackTarget = le;
                desired = le.position();
            } else {
                desired = mc.waypoint;
            }
        } else if (mc.order == CloneOrder.MOVE_HOLD || mc.order == CloneOrder.SCATTER_DECOY) {
            desired = mc.waypoint;
        } else {
            // FOLLOW: Lively orbiting pack walking around the player's legs!
            double ang = mc.orbitOffsetRad + (tickCounter * 0.045) + index * 0.35;
            double r = ps.fullBodySwarmActive ? (0.85 + (index % 3) * 0.32) : mc.orbitRadius;
            desired = owner.position().add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
        }

        // Teleport catch-up if clone falls too far behind (> 34 blocks)
        double distSq = ent.position().distanceToSqr(desired);
        if (mc.order == CloneOrder.FOLLOW && distSq > 34.0 * 34.0) {
            ent.setPos(desired.x, owner.getY() + 0.3, desired.z);
            ent.setDeltaMovement(Vec3.ZERO);
            return;
        }

        Vec3 to = desired.subtract(ent.position());
        double horizDist = Math.hypot(to.x, to.z);
        if (horizDist > 0.28) {
            boolean drawingBow = ent.isUsingItem();
            double speed = drawingBow ? 0.14 : ((mc.order == CloneOrder.ATTACK_TARGET || mc.order == CloneOrder.SCATTER_DECOY) ? 0.34 : 0.25);
            if (!drawingBow && horizDist > 5.0) speed = 0.42;
            double nx = to.x / horizDist;
            double nz = to.z / horizDist;
            double vy = ent.getDeltaMovement().y;
            if (ent.onGround() && (ent.horizontalCollision || to.y > 0.55 || (!drawingBow && (tickCounter + index * 7) % 24 == 0))) {
                vy = 0.38;
            }
            ent.setDeltaMovement(nx * speed, vy, nz * speed);
            ent.syncVelocity = true;
            if (!drawingBow) {
                float yaw = (float) (Math.atan2(-nx, nz) * (180.0 / Math.PI));
                ent.setYRot(yaw);
                ent.setYHeadRot(yaw);
                ent.setYBodyRot(yaw);
            }
        }

        // Melee mini-slash when attacking a live target (NEVER own owner or sibling clones!)
        if (attackTarget != null
                && attackTarget != owner
                && !isOwnClone(owner, attackTarget)
                && mc.attackCooldown == 0
                && ent.position().distanceToSqr(attackTarget.position()) <= 2.4 * 2.4) {
            mc.attackCooldown = 14;
            ent.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            float dmg = isSwordLike(ent.getMainHandItem()) ? 2.2f : 1.2f;
            attackTarget.hurtServer(level, level.damageSources().playerAttack(owner), dmg);
            level.sendParticles(ParticleTypes.CRIT, attackTarget.getX(), attackTarget.getY(0.5), attackTarget.getZ(), 5, 0.25, 0.25, 0.25, 0.12);
            level.playSound(null, ent.getX(), ent.getY(), ent.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.55f, 1.65f);
            // Tiny celebratory hop!
            ent.setDeltaMovement(ent.getDeltaMovement().x, 0.32, ent.getDeltaMovement().z);
            ent.syncVelocity = true;
        }
    }

    // --- Helpers ---

    private List<MiniClone> getControlledClones(PlayerSwarm ps) {
        if (ps.selectedIndex >= 0 && ps.selectedIndex < ps.clones.size()) {
            return List.of(ps.clones.get(ps.selectedIndex));
        }
        return new ArrayList<>(ps.clones);
    }

    private void pruneDeadClones(PlayerSwarm ps) {
        boolean removed = ps.clones.removeIf(mc -> mc.entity == null || mc.entity.isRemoved() || !mc.entity.isAlive());
        if (removed) {
            if (ps.selectedIndex >= ps.clones.size()) {
                ps.selectedIndex = -1;
            }
            refreshSelectionLabels(ps);
        }
    }

    private void refreshSelectionLabels(PlayerSwarm ps) {
        for (int i = 0; i < ps.clones.size(); i++) {
            MiniClone mc = ps.clones.get(i);
            if (mc.entity == null || mc.entity.isRemoved()) continue;
            boolean sel = (ps.selectedIndex == i);
            mc.entity.setCustomName(sel
                    ? Component.literal("★ #" + mc.slotNumber + " ★").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    : Component.literal("#" + mc.slotNumber).withStyle(ChatFormatting.AQUA));
        }
    }

    private static int nextSlotNumber(PlayerSwarm ps) {
        for (int n = 1; n <= MAX_CLONES + 2; n++) {
            boolean used = false;
            for (MiniClone mc : ps.clones) {
                if (mc.slotNumber == n) {
                    used = true;
                    break;
                }
            }
            if (!used) return n;
        }
        return ps.clones.size() + 1;
    }

    private static ItemStack resolveMimicItem(ServerPlayer owner) {
        ItemStack main = owner.getMainHandItem();
        if (!main.isEmpty() && !SwingEngine.isSwingTool(main)) {
            return main;
        }
        // If holding Swarm Controller, check offhand or hotbar mimic slots (5=Sword, 6=Bow, 7=Blocks)
        ItemStack off = owner.getOffhandItem();
        if (!off.isEmpty() && !SwingEngine.isSwingTool(off)) {
            return off;
        }
        return main;
    }

    private static void mirrorHeldItem(ServerPlayer owner, Mannequin clone) {
        ItemStack held = owner.getMainHandItem();
        if (held.isEmpty() || SwingEngine.isSwingTool(held)) {
            // Check offhand; if empty, give tiny empty hand or keep subtle
            ItemStack off = owner.getOffhandItem();
            clone.setItemSlot(EquipmentSlot.MAINHAND, (!off.isEmpty() && !SwingEngine.isSwingTool(off)) ? off.copyWithCount(1) : ItemStack.EMPTY);
        } else {
            clone.setItemSlot(EquipmentSlot.MAINHAND, held.copyWithCount(1));
        }
    }

    private static boolean isSwordLike(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.IRON_SWORD) || stack.is(Items.DIAMOND_SWORD) || stack.is(Items.NETHERITE_SWORD)
                || stack.is(Items.STONE_SWORD) || stack.is(Items.WOODEN_SWORD) || stack.is(Items.GOLDEN_SWORD);
    }

    private static Vec3 raycastAimPoint(ServerLevel level, ServerPlayer owner, double range) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(range * 0.55));
    }

    private static LivingEntity findTargetNearCrosshair(ServerLevel level, ServerPlayer owner, double range, PlayerSwarm ps) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        AABB box = new AABB(eye, eye.add(look.scale(range))).inflate(2.5);
        LivingEntity best = null;
        double bestDist = range;
        for (Entity e : level.getEntities(owner, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator() && !ent.entityTags().contains("finlandia_swing_clone"))) {
            var hit = e.getBoundingBox().inflate(1.25).clip(eye, eye.add(look.scale(range)));
            if (hit.isPresent()) {
                double d = eye.distanceTo(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = (LivingEntity) e;
                }
            }
        }
        return best;
    }
}
