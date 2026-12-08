package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Manages team-loyal Bed Wars defender mobs with strict enemy-only targeting and timed auto-despawn:
 * <ul>
 *     <li><b>Dream Defender</b> ({@link IronGolem}, 120 Iron): hunts enemies only; auto-dies at <b>120s</b> (2400t).</li>
 *     <li><b>Bedbug</b> (Snowball &rarr; {@link Silverfish}, 40 Iron): hunts enemies only; auto-dies at <b>15s</b> (300t).</li>
 *     <li><b>Turret</b> (Stationary {@link Skeleton} with Iron Helmet, 12 Gold): stands locked on its placement
 *         block, shoots enemies only at <b>2&times; slower</b> cadence (80t / 4.0s per arrow), auto-dies at <b>40s</b> (800t).</li>
 * </ul>
 */
public final class BedWarsMobTracker {

    public static final int DREAM_DEFENDER_LIFETIME_SECONDS = 120;
    public static final int DREAM_DEFENDER_LIFETIME_TICKS = DREAM_DEFENDER_LIFETIME_SECONDS * 20;

    public static final int BEDBUG_LIFETIME_SECONDS = 15;
    public static final int BEDBUG_LIFETIME_TICKS = BEDBUG_LIFETIME_SECONDS * 20;

    public static final int TURRET_LIFETIME_SECONDS = 40;
    public static final int TURRET_LIFETIME_TICKS = TURRET_LIFETIME_SECONDS * 20;
    public static final int TURRET_SHOT_INTERVAL_TICKS = 80; // 4.0s = 2x slower than vanilla skeleton (~2.0s)!
    public static final double TURRET_RANGE_BLOCKS = 18.0;

    public enum MobKind {
        DREAM_DEFENDER("Dream Defender", DREAM_DEFENDER_LIFETIME_TICKS, 24.0),
        BEDBUG("Bedbug", BEDBUG_LIFETIME_TICKS, 20.0),
        TURRET("Turret", TURRET_LIFETIME_TICKS, TURRET_RANGE_BLOCKS);

        final String label;
        final int lifetimeTicks;
        final double aggroRange;

        MobKind(String label, int lifetimeTicks, double aggroRange) {
            this.label = label;
            this.lifetimeTicks = lifetimeTicks;
            this.aggroRange = aggroRange;
        }
    }

    public static final class TrackedMob {
        final UUID entityUuid;
        final BedWarsTeamColor team;
        final MobKind kind;
        final Vec3 anchorPos;
        int ageTicks = 0;
        int shotCooldownTicks = 25; // Initial aim beat before first turret shot

        TrackedMob(UUID entityUuid, BedWarsTeamColor team, MobKind kind, Vec3 anchorPos) {
            this.entityUuid = entityUuid;
            this.team = team;
            this.kind = kind;
            this.anchorPos = anchorPos;
        }

        public UUID getEntityUuid() {
            return entityUuid;
        }

        public BedWarsTeamColor getTeam() {
            return team;
        }

        public MobKind getKind() {
            return kind;
        }

        public int getAgeTicks() {
            return ageTicks;
        }

        public int getRemainingTicks() {
            return Math.max(0, kind.lifetimeTicks - ageTicks);
        }
    }

    private final List<TrackedMob> activeMobs = new ArrayList<>();

    /** Spawns a team-loyal Dream Defender Iron Golem (auto-dies at 120s). */
    public TrackedMob spawnDreamDefender(ServerLevel level, Vec3 pos, BedWarsTeamColor team, BedWarsSession session) {
        IronGolem golem = new IronGolem(EntityTypes.IRON_GOLEM, level) {
            @Override
            protected void registerGoals() {
                this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
                this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 12.0f));
                this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
            }

            @Override
            public boolean doHurtTarget(ServerLevel lvl, Entity target) {
                if (target instanceof ServerPlayer sp && isFriendlyOrInvalid(sp, team, session)) {
                    return false;
                }
                return super.doHurtTarget(lvl, target);
            }
        };
        golem.setPos(pos.x, pos.y, pos.z);
        golem.setPlayerCreated(true);
        golem.setPersistenceRequired();
        golem.addTag("finlandia_bw_entity");
        updateMobLabel(golem, team, MobKind.DREAM_DEFENDER, DREAM_DEFENDER_LIFETIME_SECONDS);
        level.addFreshEntity(golem);

        TrackedMob rec = new TrackedMob(golem.getUUID(), team, MobKind.DREAM_DEFENDER, pos);
        activeMobs.add(rec);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 0.9f, 1.1f);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 1.2, pos.z, 10, 0.4, 0.6, 0.4, 0.03);
        return rec;
    }

    /** Throws a Bedbug Snowball that spawns a team-loyal Silverfish (auto-dies at 15s) wherever it lands. */
    public void launchBedbugSnowball(ServerLevel level, ServerPlayer thrower, BedWarsTeamColor team, BedWarsSession session) {
        Snowball ball = new Snowball(level, thrower, new ItemStack(Items.SNOWBALL)) {
            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == thrower && this.tickCount <= 3) {
                    return false;
                }
                if (session.isProtectedEntity(target)) {
                    return false;
                }
                if (target instanceof ServerPlayer sp && isFriendlyOrInvalid(sp, team, session)) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    Vec3 loc = hitResult.getLocation();
                    spawnBedbug((ServerLevel) this.level(), loc.add(0.0, 0.25, 0.0), team, session);
                    this.discard();
                }
            }
        };
        ball.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0f, 1.45f, 0.5f);
        ball.addTag("finlandia_bw_entity");
        level.addFreshEntity(ball);
        SoundHelper.play(thrower, SoundEvents.SNOWBALL_THROW, 0.9f, 1.15f);
    }

    /** Spawns a team-loyal Bedbug Silverfish directly (auto-dies at 15s, never buries into stone). */
    public TrackedMob spawnBedbug(ServerLevel level, Vec3 pos, BedWarsTeamColor team, BedWarsSession session) {
        Silverfish bug = new Silverfish(EntityTypes.SILVERFISH, level) {
            @Override
            protected void registerGoals() {
                // Intentionally omit SilverfishMergeWithStoneGoal so Bedbugs never burrow into arena blocks!
                this.goalSelector.addGoal(1, new FloatGoal(this));
                this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
                this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0f));
            }

            @Override
            public boolean doHurtTarget(ServerLevel lvl, Entity target) {
                if (target instanceof ServerPlayer sp && isFriendlyOrInvalid(sp, team, session)) {
                    return false;
                }
                return super.doHurtTarget(lvl, target);
            }
        };
        bug.setPos(pos.x, pos.y, pos.z);
        bug.setPersistenceRequired();
        bug.addTag("finlandia_bw_entity");
        updateMobLabel(bug, team, MobKind.BEDBUG, BEDBUG_LIFETIME_SECONDS);
        level.addFreshEntity(bug);

        TrackedMob rec = new TrackedMob(bug.getUUID(), team, MobKind.BEDBUG, pos);
        activeMobs.add(rec);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 0.9f, 1.2f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 0.3, pos.z, 8, 0.25, 0.2, 0.25, 0.03);
        return rec;
    }

    /**
     * Spawns a stationary Skeleton <b>Turret</b> wearing an unbreakable Iron Helmet &amp; Bow,
     * pinned to its exact placement position, firing arrows at enemies only 2&times; slower (every 4.0s),
     * and auto-dying after <b>40 seconds</b>.
     */
    public TrackedMob spawnTurret(ServerLevel level, Vec3 pos, BedWarsTeamColor team) {
        Skeleton turret = new Skeleton(EntityTypes.SKELETON, level) {
            @Override
            protected void registerGoals() {
                // Stationary turret AI is controlled strictly by BedWarsMobTracker (no walking, no fast vanilla shots!)
            }

            @Override
            public void reassessWeaponGoal() {
                // Prevent equipping a bow from re-adding vanilla fast RangedBowAttackGoal!
            }
        };
        turret.setPos(pos.x, pos.y, pos.z);
        turret.setPersistenceRequired();
        turret.addTag("finlandia_bw_entity");

        ItemStack ironHelmet = new ItemStack(Items.IRON_HELMET);
        ironHelmet.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        turret.setItemSlot(EquipmentSlot.HEAD, ironHelmet);
        turret.setDropChance(EquipmentSlot.HEAD, 0.0f);

        ItemStack bow = new ItemStack(Items.BOW);
        bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        turret.setItemSlot(EquipmentSlot.MAINHAND, bow);
        turret.setDropChance(EquipmentSlot.MAINHAND, 0.0f);

        var moveAttr = turret.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveAttr != null) {
            moveAttr.setBaseValue(0.0);
        }
        var kbAttr = turret.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) {
            kbAttr.setBaseValue(1.0);
        }

        updateMobLabel(turret, team, MobKind.TURRET, TURRET_LIFETIME_SECONDS);
        level.addFreshEntity(turret);

        TrackedMob rec = new TrackedMob(turret.getUUID(), team, MobKind.TURRET, pos);
        activeMobs.add(rec);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SKELETON_AMBIENT, SoundSource.HOSTILE, 0.9f, 1.05f);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 1.0, pos.z, 8, 0.3, 0.5, 0.3, 0.02);
        return rec;
    }

    /** Ticks all Dream Defenders, Bedbugs, and Stationary Turrets (targeting, shooting, countdowns, auto-death). */
    public void tick(ServerLevel level, BedWarsSession session, List<ServerPlayer> alivePlayers) {
        if (activeMobs.isEmpty() || level == null) {
            return;
        }
        Iterator<TrackedMob> it = activeMobs.iterator();
        while (it.hasNext()) {
            TrackedMob rec = it.next();
            Entity ent = level.getEntity(rec.entityUuid);
            if (!(ent instanceof Mob mob) || !mob.isAlive() || mob.isRemoved()) {
                it.remove();
                continue;
            }
            rec.ageTicks++;

            // Auto-die cleanly when lifetime expires (120s Dream Defender / 15s Bedbug / 40s Turret) or fell in void
            if (rec.ageTicks >= rec.kind.lifetimeTicks || mob.getY() < session.getArena().getVoidY()) {
                Vec3 p = mob.position();
                level.sendParticles(ParticleTypes.POOF, p.x, p.y + 0.8, p.z, 10, 0.3, 0.4, 0.3, 0.03);
                level.playSound(null, p.x, p.y, p.z,
                        rec.kind == MobKind.DREAM_DEFENDER ? SoundEvents.IRON_GOLEM_DEATH
                                : (rec.kind == MobKind.BEDBUG ? SoundEvents.SILVERFISH_DEATH : SoundEvents.SKELETON_DEATH),
                        SoundSource.NEUTRAL, 0.8f, 1.0f);
                mob.discard();
                it.remove();
                continue;
            }

            // Refresh live countdown nametag every second
            if ((rec.ageTicks % 20) == 0) {
                int secsLeft = Math.max(1, (rec.getRemainingTicks() + 19) / 20);
                updateMobLabel(mob, rec.team, rec.kind, secsLeft);
            }

            // Find nearest alive non-ghost ENEMY player (never teammates!)
            ServerPlayer target = findNearestEnemy(mob, rec, alivePlayers, session);

            if (rec.kind == MobKind.TURRET) {
                tickTurret(level, (Skeleton) mob, rec, target, session);
            } else {
                // Enforce enemy-only target on Dream Defenders & Bedbugs
                LivingEntity currentTarget = mob.getTarget();
                if (currentTarget instanceof ServerPlayer sp && isFriendlyOrInvalid(sp, rec.team, session)) {
                    mob.setTarget(null);
                }
                if (target != null) {
                    mob.setTarget(target);
                } else {
                    mob.setTarget(null);
                }
            }
        }
    }

    private void tickTurret(
            ServerLevel level,
            Skeleton turret,
            TrackedMob rec,
            ServerPlayer target,
            BedWarsSession session
    ) {
        // Keep the Turret strictly standing in the exact spot it was placed!
        turret.setDeltaMovement(Vec3.ZERO);
        if (turret.position().distanceToSqr(rec.anchorPos) > 0.0025) {
            turret.setPos(rec.anchorPos.x, rec.anchorPos.y, rec.anchorPos.z);
        }
        turret.getNavigation().stop();

        if (rec.shotCooldownTicks > 0) {
            rec.shotCooldownTicks--;
        }

        if (target == null || !turret.hasLineOfSight(target)) {
            turret.setAggressive(false);
            return;
        }

        // Aim body & head smoothly toward the enemy target
        double dx = target.getX() - turret.getX();
        double dy = (target.getY() + target.getBbHeight() * 0.55) - turret.getEyeY();
        double dz = target.getZ() - turret.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.max(0.01, horiz))));
        turret.setYRot(yaw);
        turret.setYHeadRot(yaw);
        turret.yBodyRot = yaw;
        turret.setXRot(pitch);
        turret.setAggressive(rec.shotCooldownTicks <= 20);

        if (rec.shotCooldownTicks <= 0) {
            fireTurretArrow(level, turret, target, rec.team, session);
            rec.shotCooldownTicks = TURRET_SHOT_INTERVAL_TICKS;
        }
    }

    private void fireTurretArrow(
            ServerLevel level,
            Skeleton turret,
            ServerPlayer target,
            BedWarsTeamColor team,
            BedWarsSession session
    ) {
        Arrow arrow = new Arrow(level, turret, new ItemStack(Items.ARROW), turret.getMainHandItem()) {
            @Override
            protected boolean canHitEntity(Entity candidate) {
                if (candidate == turret || session.isProtectedEntity(candidate)) {
                    return false;
                }
                if (candidate instanceof ServerPlayer sp && isFriendlyOrInvalid(sp, team, session)) {
                    return false;
                }
                if (isFriendlyMob(candidate.getUUID(), team)) {
                    return false;
                }
                return super.canHitEntity(candidate);
            }
        };
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(2.5);
        arrow.addTag("finlandia_bw_entity");

        double dx = target.getX() - turret.getX();
        double dz = target.getZ() - turret.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        double dy = (target.getY() + target.getBbHeight() * 0.5) - arrow.getY() + horiz * 0.16;
        arrow.shoot(dx, dy, dz, 1.6f, 2.5f);
        level.addFreshEntity(arrow);
        level.playSound(null, turret.getX(), turret.getY(), turret.getZ(),
                SoundEvents.SKELETON_SHOOT, SoundSource.HOSTILE, 0.9f, 1.0f);
    }

    private ServerPlayer findNearestEnemy(
            Mob mob,
            TrackedMob rec,
            List<ServerPlayer> alivePlayers,
            BedWarsSession session
    ) {
        double maxDistSq = rec.kind.aggroRange * rec.kind.aggroRange;
        ServerPlayer best = null;
        double bestDistSq = maxDistSq;
        for (ServerPlayer sp : alivePlayers) {
            if (isFriendlyOrInvalid(sp, rec.team, session)) {
                continue;
            }
            double dSq = mob.distanceToSqr(sp);
            if (dSq <= bestDistSq) {
                if (rec.kind == MobKind.TURRET && !mob.hasLineOfSight(sp)) {
                    continue;
                }
                bestDistSq = dSq;
                best = sp;
            }
        }
        return best;
    }

    private static boolean isFriendlyOrInvalid(ServerPlayer sp, BedWarsTeamColor mobTeam, BedWarsSession session) {
        if (sp == null || !sp.isAlive() || sp.isRemoved() || session.isGhost(sp.getUUID())) {
            return true;
        }
        BedWarsTeamColor playerTeam = session.getTeamOf(sp.getUUID());
        return playerTeam == null || playerTeam == mobTeam;
    }

    private static void updateMobLabel(Mob mob, BedWarsTeamColor team, MobKind kind, int secondsLeft) {
        mob.setCustomName(Component.literal(team.getDisplayName() + "'s " + kind.label + " ")
                .withStyle(team.getChatColor(), ChatFormatting.BOLD)
                .append(Component.literal("[" + secondsLeft + "s]").withStyle(ChatFormatting.GRAY)));
        mob.setCustomNameVisible(true);
    }

    /** Returns {@code true} if {@code entityUuid} belongs to a tracked defender mob owned by {@code team}. */
    public boolean isFriendlyMob(UUID entityUuid, BedWarsTeamColor team) {
        if (entityUuid == null || team == null) {
            return false;
        }
        for (TrackedMob rec : activeMobs) {
            if (rec.entityUuid.equals(entityUuid)) {
                return rec.team == team;
            }
        }
        return false;
    }

    /** Returns the owning team of a tracked defender mob, or {@code null} if not tracked. */
    public BedWarsTeamColor getMobTeam(UUID entityUuid) {
        if (entityUuid == null) {
            return null;
        }
        for (TrackedMob rec : activeMobs) {
            if (rec.entityUuid.equals(entityUuid)) {
                return rec.team;
            }
        }
        return null;
    }

    public int size() {
        return activeMobs.size();
    }

    public void clearAll(ServerLevel level) {
        if (level != null) {
            for (TrackedMob rec : activeMobs) {
                Entity e = level.getEntity(rec.entityUuid);
                if (e != null && !e.isRemoved()) {
                    e.discard();
                }
            }
        }
        activeMobs.clear();
    }
}
