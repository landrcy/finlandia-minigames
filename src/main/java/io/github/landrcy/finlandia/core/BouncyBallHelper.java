package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * Shared <b>Bouncy Ball</b> projectile engine (hand-thrown and Bow-fired) used across Bed Wars,
 * Pillars of Fortune, and Survival.
 *
 * <ul>
 *     <li><b>Hand-thrown</b>: deals half a heart ({@value #HAND_DAMAGE} HP), small arrow-like knockback,
 *         bounces {@value #MAX_BOUNCES} times off walls/floors/ceilings before popping for good.</li>
 *     <li><b>Bow-fired</b>: travels faster (up to {@value #BOW_MAX_SPEED} speed), deals 1 full heart
 *         ({@value #BOW_DAMAGE} HP), arrow-like knockback, and still bounces {@value #MAX_BOUNCES} times!</li>
 * </ul>
 */
public final class BouncyBallHelper {

    public static final int MAX_BOUNCES = 3;
    public static final float HAND_DAMAGE = 1.0f;
    public static final float BOW_DAMAGE = 2.0f;
    public static final float HAND_THROW_SPEED = 1.35f;
    public static final float BOW_MAX_SPEED = 2.75f;
    public static final double ARROW_KB_HORIZONTAL = 0.44;
    public static final double ARROW_KB_VERTICAL = 0.16;
    public static final double BOUNCE_RESTITUTION = 0.84;
    public static final int MAX_AGE_TICKS = 140;

    public static final DustParticleOptions PINK_DUST = new DustParticleOptions(0xFF6EC7, 0.9f);

    private BouncyBallHelper() {}

    /** Diagnostic handle returned when launching a Bouncy Ball (used by live server audits too). */
    public static final class BouncyBallProjectile extends Snowball {
        private final float damage;
        private final boolean fromBow;
        private final Predicate<Entity> canHitFilter;
        private int bounces = 0;

        BouncyBallProjectile(
                ServerLevel level,
                ServerPlayer shooter,
                float damage,
                boolean fromBow,
                Predicate<Entity> canHitFilter
        ) {
            super(level, shooter, BedWarsShopCatalog.createBouncyBall(1));
            this.damage = damage;
            this.fromBow = fromBow;
            this.canHitFilter = canHitFilter;
        }

        public int getBounces() {
            return bounces;
        }

        public float getConfiguredDamage() {
            return damage;
        }

        public boolean isFromBow() {
            return fromBow;
        }

        @Override
        protected boolean canHitEntity(Entity target) {
            if (target == this.getOwner() && this.tickCount <= 3) {
                return false;
            }
            if (target.isInvulnerable()
                    || target.entityTags().contains("finlandia_bw_entity")
                    || target.entityTags().contains("finlandia_hub_entity")) {
                return false;
            }
            if (target instanceof ServerPlayer sp && FinlandiaMod.getArcadeManager().isGhost(sp.getUUID())) {
                return false;
            }
            if (canHitFilter != null && !canHitFilter.test(target)) {
                return false;
            }
            return super.canHitEntity(target);
        }

        @Override
        public void tick() {
            super.tick();
            if (this.level().isClientSide() || this.isRemoved()) {
                return;
            }
            ServerLevel sl = (ServerLevel) this.level();
            if (this.fromBow || (this.tickCount % 2) == 0) {
                sl.sendParticles(PINK_DUST, this.getX(), this.getY(), this.getZ(), 1, 0.03, 0.03, 0.03, 0.0);
            }
            if (this.tickCount >= MAX_AGE_TICKS) {
                pop(sl);
                this.discard();
            }
        }

        @Override
        protected void onHit(net.minecraft.world.phys.HitResult hitResult) {
            if (this.level().isClientSide() || this.isRemoved()) {
                return;
            }
            if (hitResult instanceof BlockHitResult bhr) {
                this.onHitBlock(bhr);
            } else if (hitResult instanceof EntityHitResult ehr) {
                this.onHitEntity(ehr);
            }
        }

        @Override
        protected void onHitBlock(BlockHitResult hitResult) {
            if (this.level().isClientSide() || this.isRemoved()) {
                return;
            }
            ServerLevel sl = (ServerLevel) this.level();
            if (this.bounces < MAX_BOUNCES) {
                this.bounces++;
                Vec3 v = this.getDeltaMovement();
                Direction dir = hitResult.getDirection();
                Vec3 reflected = reflectVelocity(v, dir, BOUNCE_RESTITUTION);
                Vec3 hitLoc = hitResult.getLocation();
                this.setPos(
                        hitLoc.x + dir.getStepX() * 0.12,
                        hitLoc.y + dir.getStepY() * 0.12,
                        hitLoc.z + dir.getStepZ() * 0.12
                );
                this.setDeltaMovement(reflected);
                this.syncVelocity = true;
                sl.sendParticles(PINK_DUST, hitLoc.x, hitLoc.y, hitLoc.z, 6, 0.12, 0.12, 0.12, 0.04);
                sl.playSound(
                        null,
                        hitLoc.x, hitLoc.y, hitLoc.z,
                        SoundEvents.SLIME_JUMP,
                        SoundSource.PLAYERS,
                        0.6f,
                        1.35f + this.bounces * 0.15f
                );
            } else {
                pop(sl);
                this.discard();
            }
        }

        @Override
        protected void onHitEntity(EntityHitResult hitResult) {
            if (this.level().isClientSide() || this.isRemoved()) {
                return;
            }
            ServerLevel sl = (ServerLevel) this.level();
            Entity target = hitResult.getEntity();
            Entity owner = this.getOwner();
            DamageSource ds = sl.damageSources().thrown(this, owner);
            Vec3 flight = this.getDeltaMovement();

            boolean hurt = target.hurtServer(sl, ds, this.damage);
            if (hurt && target instanceof LivingEntity living && living.isAlive()) {
                double horizLen = Math.hypot(flight.x, flight.z);
                double nx = horizLen > 1.0e-4 ? (flight.x / horizLen) : 0.0;
                double nz = horizLen > 1.0e-4 ? (flight.z / horizLen) : 0.0;
                Vec3 cur = living.getDeltaMovement();
                living.setDeltaMovement(
                        cur.x * 0.4 + nx * ARROW_KB_HORIZONTAL,
                        Math.max(cur.y, ARROW_KB_VERTICAL),
                        cur.z * 0.4 + nz * ARROW_KB_HORIZONTAL
                );
                living.syncVelocity = true;
                if (living instanceof ServerPlayer sp && sp.connection != null) {
                    sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                }
            }
            pop(sl);
            this.discard();
        }

        private void pop(ServerLevel sl) {
            sl.sendParticles(PINK_DUST, this.getX(), this.getY(), this.getZ(), 10, 0.18, 0.18, 0.18, 0.06);
            sl.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SLIME_SQUISH,
                    SoundSource.PLAYERS,
                    0.7f,
                    1.45f
            );
        }
    }

    public static Vec3 reflectVelocity(Vec3 v, Direction face, double restitution) {
        double vx = v.x;
        double vy = v.y;
        double vz = v.z;
        switch (face.getAxis()) {
            case X -> {
                vx = -vx * restitution;
                if (Math.abs(vx) < 0.25) vx = face.getStepX() * 0.25;
                vy *= 0.92;
                vz *= 0.92;
            }
            case Y -> {
                vy = -vy * restitution;
                if (Math.abs(vy) < 0.28) vy = face.getStepY() * 0.28;
                vx *= 0.92;
                vz *= 0.92;
            }
            case Z -> {
                vz = -vz * restitution;
                if (Math.abs(vz) < 0.25) vz = face.getStepZ() * 0.25;
                vx *= 0.92;
                vy *= 0.92;
            }
        }
        return new Vec3(vx, vy, vz);
    }

    public static BouncyBallProjectile launchHandThrown(
            ServerLevel level,
            ServerPlayer thrower,
            Predicate<Entity> canHitFilter,
            String entityTag
    ) {
        BouncyBallProjectile ball = new BouncyBallProjectile(level, thrower, HAND_DAMAGE, false, canHitFilter);
        ball.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0f, HAND_THROW_SPEED, 0.7f);
        if (entityTag != null && !entityTag.isEmpty()) {
            ball.addTag(entityTag);
        }
        level.addFreshEntity(ball);
        SoundHelper.play(thrower, SoundEvents.SLIME_JUMP, 0.7f, 1.55f);
        return ball;
    }

    public static BouncyBallProjectile launchBowShot(
            ServerLevel level,
            ServerPlayer shooter,
            float bowPower,
            Predicate<Entity> canHitFilter,
            String entityTag
    ) {
        float clampedPower = Math.max(0.25f, Math.min(1.0f, bowPower));
        float speed = Math.max(1.45f, clampedPower * BOW_MAX_SPEED);
        BouncyBallProjectile ball = new BouncyBallProjectile(level, shooter, BOW_DAMAGE, true, canHitFilter);
        ball.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0f, speed, 0.35f);
        if (entityTag != null && !entityTag.isEmpty()) {
            ball.addTag(entityTag);
        }
        level.addFreshEntity(ball);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0f, 1.2f);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.65f, 1.7f);
        return ball;
    }
}
