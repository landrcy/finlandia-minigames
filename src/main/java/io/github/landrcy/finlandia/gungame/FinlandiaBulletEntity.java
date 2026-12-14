package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Physical high-speed ballistic projectile entity for Finlandia Gun Game!
 * <p>
 * Supports 6 distinct weapon calibers/projectiles with real flight speed, subtle caliber-accurate gravity drop,
 * swept sub-step raycast collision (never tunnels through walls or players), piercing (.50 BMG &amp; Railgun),
 * EMP chain-lightning (Railgun), knockback stagger + glass shattering (Desert Eagle), sticky broadhead bolts
 * (Compound Bow), Plasma Sword / Gravity Hammer bullet deflection, and real recorded impact/ricochet audio!
 */
public final class FinlandiaBulletEntity extends Projectile {

    public enum BulletStyle {
        BULLET_9MM(0, 0xFFE624, 0xFFAE08, 0.058f, 0.48f, 3.8, 0.011, 0, false, false, false, 0.12),
        MAGNUM_429(1, 0xFFD818, 0xFF8E00, 0.078f, 0.60f, 4.3, 0.010, 0, true, false, false, 0.52),
        RIFLE_556(2, 0xFFEE2A, 0xFFB810, 0.062f, 0.64f, 5.4, 0.006, 0, false, false, false, 0.14),
        SNIPER_50BMG(3, 0xFFF438, 0xFFAA00, 0.085f, 0.92f, 7.0, 0.003, 2, true, false, false, 0.48),
        RAILGUN_SLUG(4, 0x30F2FF, 0x00A8FF, 0.095f, 1.15f, 8.5, 0.000, 4, true, true, false, 0.36),
        CARBON_ARROW(5, 0x3A434D, 0xFF5252, 0.048f, 0.78f, 4.4, 0.024, 0, false, false, true, 0.24);

        public final int id;
        public final int coreRgb;
        public final int trailRgb;
        public final float radius;
        public final float length;
        public final double baseSpeed;
        public final double gravity;
        public final int maxPierces;
        public final boolean shattersGlass;
        public final boolean empChain;
        public final boolean sticksInBlock;
        public final double knockback;

        BulletStyle(int id, int coreRgb, int trailRgb, float radius, float length,
                    double baseSpeed, double gravity, int maxPierces,
                    boolean shattersGlass, boolean empChain, boolean sticksInBlock, double knockback) {
            this.id = id;
            this.coreRgb = coreRgb;
            this.trailRgb = trailRgb;
            this.radius = radius;
            this.length = length;
            this.baseSpeed = baseSpeed;
            this.gravity = gravity;
            this.maxPierces = maxPierces;
            this.shattersGlass = shattersGlass;
            this.empChain = empChain;
            this.sticksInBlock = sticksInBlock;
            this.knockback = knockback;
        }

        public static BulletStyle byId(int id) {
            for (BulletStyle s : values()) {
                if (s.id == id) return s;
            }
            return BULLET_9MM;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(FinlandiaBulletEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STUCK =
            SynchedEntityData.defineId(FinlandiaBulletEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_CHARGE =
            SynchedEntityData.defineId(FinlandiaBulletEntity.class, EntityDataSerializers.FLOAT);

    private static final DustParticleOptions HIT_BLOOD_MIST = new DustParticleOptions(0xC81E1E, 0.46f);
    private static final DustParticleOptions RAIL_COIL = new DustParticleOptions(0x28EEFF, 0.44f);
    private static final DustParticleOptions TRACER_BRASS = new DustParticleOptions(0xFFD966, 0.26f);
    private static final DustParticleOptions TRACER_WAKE = new DustParticleOptions(0xE8F1F8, 0.20f);

    private float bodyDamage = 6.0f;
    private float headshotDamage = 9.0f;
    private String weaponLabel = "SA-35 9mm";
    private int maxLifeTicks = 35;
    private int piercesRemaining = 0;
    private int stuckTicks = 0;
    private final Set<UUID> alreadyHit = new HashSet<>();

    public FinlandiaBulletEntity(EntityType<? extends FinlandiaBulletEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static FinlandiaBulletEntity launch(
            ServerLevel level,
            Player shooter,
            Vec3 muzzlePos,
            Vec3 direction,
            BulletStyle style,
            float bodyDamage,
            float headshotDamage,
            String weaponLabel,
            double speedMultiplier
    ) {
        return launch(level, shooter, muzzlePos, direction, style, bodyDamage, headshotDamage, weaponLabel, speedMultiplier, 0.0f);
    }

    public static FinlandiaBulletEntity launch(
            ServerLevel level,
            Player shooter,
            Vec3 muzzlePos,
            Vec3 direction,
            BulletStyle style,
            float bodyDamage,
            float headshotDamage,
            String weaponLabel,
            double speedMultiplier,
            float chargeLevel
    ) {
        FinlandiaBulletEntity bullet = new FinlandiaBulletEntity(FinlandiaEntities.BULLET, level);
        bullet.setOwner(shooter);
        bullet.setPos(muzzlePos.x, muzzlePos.y, muzzlePos.z);
        bullet.setBulletStyle(style);
        float clampedCharge = Mth.clamp(chargeLevel, 0.0f, 1.0f);
        bullet.setChargeLevel(clampedCharge);
        bullet.bodyDamage = bodyDamage;
        bullet.headshotDamage = headshotDamage;
        bullet.weaponLabel = weaponLabel;
        int bonusPierces = (style == BulletStyle.RAILGUN_SLUG)
                ? (clampedCharge >= 0.75f ? 4 : (clampedCharge >= 0.35f ? 2 : 0))
                : 0;
        bullet.piercesRemaining = style.maxPierces + bonusPierces;
        bullet.maxLifeTicks = (style == BulletStyle.CARBON_ARROW) ? 80 : 32;

        Vec3 dir = direction.normalize();
        double speed = style.baseSpeed * Math.max(0.35, speedMultiplier);
        bullet.setDeltaMovement(dir.scale(speed));
        bullet.syncOrientationFromVelocity(bullet.getDeltaMovement());
        level.addFreshEntity(bullet);
        return bullet;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STYLE, BulletStyle.BULLET_9MM.id);
        builder.define(DATA_STUCK, false);
        builder.define(DATA_CHARGE, 0.0f);
    }

    public BulletStyle getBulletStyle() {
        return BulletStyle.byId(this.entityData.get(DATA_STYLE));
    }

    public void setBulletStyle(BulletStyle style) {
        this.entityData.set(DATA_STYLE, style.id);
    }

    public boolean isStuckInBlock() {
        return this.entityData.get(DATA_STUCK);
    }

    public float getChargeLevel() {
        return this.entityData.get(DATA_CHARGE);
    }

    public void setChargeLevel(float charge) {
        this.entityData.set(DATA_CHARGE, Mth.clamp(charge, 0.0f, 1.0f));
    }

    private void syncOrientationFromVelocity(Vec3 vel) {
        double horiz = Math.hypot(vel.x, vel.z);
        if (horiz > 1.0e-6 || Math.abs(vel.y) > 1.0e-6) {
            float yaw = (float) (Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI));
            float pitch = (float) (Mth.atan2(vel.y, horiz) * (180.0 / Math.PI));
            this.setYRot(yaw);
            this.setXRot(pitch);
            this.yRotO = yaw;
            this.xRotO = pitch;
        }
    }

    @Override
    public void tick() {
        super.tick();
        BulletStyle style = getBulletStyle();

        if (isStuckInBlock()) {
            stuckTicks++;
            if (!level().isClientSide() && stuckTicks > 70) {
                discard();
            }
            return;
        }

        if (!level().isClientSide() && this.tickCount > maxLifeTicks) {
            discard();
            return;
        }

        Vec3 pos = position();
        Vec3 vel = getDeltaMovement();
        Vec3 nextPos = pos.add(vel);

        if (level() instanceof ServerLevel sl) {
            // Check Plasma Sword / Gravity Hammer active deflection shield along flight path!
            if (tryMeleeDeflect(sl, pos, nextPos, vel)) {
                return;
            }

            // Swept block clip along exact tick segment (COLLIDER passes cleanly through tall grass/flowers!)
            BlockHitResult blockHit = sl.clip(new ClipContext(
                    pos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this
            ));
            Vec3 endPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : nextPos;

            // Swept entity check (supports piercing multiple targets in a single tick!)
            Vec3 segStart = pos;
            boolean stoppedByEntity = false;
            int safety = 0;
            while (safety++ < 6) {
                AABB box = new AABB(segStart, endPos).inflate(0.32);
                EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                        this,
                        segStart,
                        endPos,
                        box,
                        e -> !e.isSpectator()
                                && e.isPickable()
                                && e.isAlive()
                                && e != getOwner()
                                && !alreadyHit.contains(e.getUUID()),
                        segStart.distanceToSqr(endPos)
                );
                if (entityHit == null) {
                    break;
                }
                Entity target = entityHit.getEntity();
                Vec3 hitPos = entityHit.getLocation();
                alreadyHit.add(target.getUUID());
                handleEntityHit(sl, target, hitPos, vel, style);

                if (piercesRemaining > 0) {
                    piercesRemaining--;
                    segStart = hitPos.add(vel.normalize().scale(0.15));
                    if (segStart.distanceToSqr(endPos) < 0.04) {
                        break;
                    }
                } else {
                    spawnFlightTrail(sl, pos, hitPos, style);
                    discard();
                    stoppedByEntity = true;
                    break;
                }
            }
            if (stoppedByEntity) {
                return;
            }

            // Block impact handling
            if (blockHit.getType() != HitResult.Type.MISS) {
                BlockPos hitBlockPos = blockHit.getBlockPos();
                BlockState hitState = sl.getBlockState(hitBlockPos);

                // Heavy calibers (.429 Deagle, .50 BMG Barrett, Railgun) shatter glass & panes!
                if (style.shattersGlass && isShatterableGlass(hitState)) {
                    sl.destroyBlock(hitBlockPos, false);
                    sl.playSound(null, endPos.x, endPos.y, endPos.z,
                            SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                    // Continue flying slightly slower after shattering glass!
                    setPos(endPos.x, endPos.y, endPos.z);
                    setDeltaMovement(vel.scale(0.85));
                    spawnFlightTrail(sl, pos, endPos, style);
                    return;
                }

                spawnFlightTrail(sl, pos, endPos, style);
                handleBlockImpact(sl, blockHit, endPos, hitState, style);

                if (style.sticksInBlock) {
                    setPos(endPos.x, endPos.y, endPos.z);
                    setDeltaMovement(Vec3.ZERO);
                    this.entityData.set(DATA_STUCK, true);
                } else {
                    discard();
                }
                return;
            }

            // Crisp live flight trail between pos -> nextPos
            spawnFlightTrail(sl, pos, nextPos, style);
        }

        // Advance position + apply subtle caliber gravity
        setPos(nextPos.x, nextPos.y, nextPos.z);
        Vec3 newVel = new Vec3(vel.x, vel.y - style.gravity, vel.z);
        setDeltaMovement(newVel);
        syncOrientationFromVelocity(newVel);
    }

    private boolean tryMeleeDeflect(ServerLevel sl, Vec3 start, Vec3 end, Vec3 vel) {
        AABB box = new AABB(start, end).inflate(2.4);
        List<Player> deflectors = sl.getEntitiesOfClass(Player.class, box,
                p -> p.isAlive() && !p.isSpectator() && p != getOwner() && FinlandiaMeleeWeaponItem.isDeflecting(p.getUUID(), sl.getGameTime()));
        if (deflectors.isEmpty()) {
            return false;
        }
        Player deflector = deflectors.get(0);
        Vec3 reflectDir = deflector.getLookAngle().normalize();
        double speed = Math.max(vel.length(), 4.2);
        setOwner(deflector);
        alreadyHit.clear();
        setPos(deflector.getEyePosition().add(reflectDir.scale(1.1)));
        setDeltaMovement(reflectDir.scale(speed));
        syncOrientationFromVelocity(getDeltaMovement());

        sl.playSound(null, deflector.getX(), deflector.getY(), deflector.getZ(),
                FinlandiaSounds.BULLET_RICOCHET, SoundSource.PLAYERS, 1.1f, 1.35f);
        sl.sendParticles(FinlandiaParticles.IMPACT_SPARK, getX(), getY(), getZ(), 14, 0.22, 0.22, 0.22, 0.26);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 10, 0.22, 0.22, 0.22, 0.20);
        if (deflector instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("⚡ DEFLECTED BULLET!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        return true;
    }

    private void handleEntityHit(ServerLevel sl, Entity target, Vec3 hitPos, Vec3 vel, BulletStyle style) {
        if (!(target instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        Entity owner = getOwner();
        boolean headshot = hitPos.y >= target.getY() + target.getBbHeight() * 0.72;
        float dmg = headshot ? headshotDamage : bodyDamage;

        if (owner instanceof ServerPlayer sp && living instanceof ServerPlayer victimSp) {
            FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), headshot, weaponLabel);
        }

        Vec3 prevVel = living.getDeltaMovement();
        living.damageCooldownTime = 0;
        living.setInvulnerableTime(0);
        boolean damaged = living.hurtServer(
                sl,
                owner instanceof Player p ? sl.damageSources().playerAttack(p) : sl.damageSources().generic(),
                dmg
        );
        if (!damaged) {
            return;
        }

        // Caliber-specific knockback impulse!
        Vec3 dir = new Vec3(vel.x, 0.0, vel.z);
        if (dir.lengthSqr() > 1.0e-6) {
            dir = dir.normalize().scale(style.knockback);
        }
        double lift = (style == BulletStyle.MAGNUM_429 || style == BulletStyle.SNIPER_50BMG) ? 0.16 : 0.05;
        living.setDeltaMovement(prevVel.x * 0.55 + dir.x, Math.min(prevVel.y + lift, 0.36), prevVel.z * 0.55 + dir.z);
        living.syncVelocity = true;

        // Desert Eagle .429 unique stagger punch!
        if (style == BulletStyle.MAGNUM_429) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 0, false, true, true));
        }

        // Electromagnetic Railgun unique EMP Chain-Lightning arc!
        if (style.empChain) {
            sl.sendParticles(FinlandiaParticles.RAILGUN_PLASMA, hitPos.x, hitPos.y, hitPos.z, 5, 0.16, 0.16, 0.16, 0.05);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitPos.x, hitPos.y, hitPos.z, 18, 0.25, 0.25, 0.25, 0.26);
            triggerRailgunEmpChain(sl, living, hitPos, owner);
        }

        // Real recorded impact audio + custom sparks & blood/crit feedback!
        sl.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                FinlandiaSounds.BULLET_HIT_FLESH, SoundSource.PLAYERS, 0.85f, headshot ? 1.25f : 1.0f);

        if (headshot) {
            int sparkCount = (style == BulletStyle.SNIPER_50BMG || style == BulletStyle.RAILGUN_SLUG) ? 16 : 10;
            sl.sendParticles(style == BulletStyle.RAILGUN_SLUG ? FinlandiaParticles.RAILGUN_PLASMA : FinlandiaParticles.IMPACT_SPARK,
                    hitPos.x, hitPos.y, hitPos.z, sparkCount, 0.16, 0.16, 0.16, 0.22);
            sl.sendParticles(HIT_BLOOD_MIST, hitPos.x, hitPos.y, hitPos.z, 10, 0.12, 0.12, 0.12, 0.06);
            if (owner instanceof ServerPlayer sp) {
                sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, 1.95f);
                sp.sendOverlayMessage(Component.literal("✦ HEADSHOT! (" + weaponLabel + ")")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        } else {
            if (style != BulletStyle.CARBON_ARROW && style != BulletStyle.RAILGUN_SLUG) {
                sl.sendParticles(FinlandiaParticles.IMPACT_SPARK, hitPos.x, hitPos.y, hitPos.z, 4, 0.10, 0.10, 0.10, 0.15);
            }
            sl.sendParticles(HIT_BLOOD_MIST, hitPos.x, hitPos.y, hitPos.z, 5, 0.10, 0.10, 0.10, 0.05);
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, hitPos.x, hitPos.y, hitPos.z, 2, 0.08, 0.08, 0.08, 0.04);
            if (owner instanceof ServerPlayer sp) {
                sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        FinlandiaSounds.BULLET_HIT_FLESH, SoundSource.PLAYERS, 0.45f, 1.35f);
            }
        }
    }

    private void triggerRailgunEmpChain(ServerLevel sl, LivingEntity primary, Vec3 hitPos, Entity owner) {
        float charge = getChargeLevel();
        double chainRadius = 3.8 + charge * 2.8;
        float chainDmg = 4.0f + charge * 4.5f;
        AABB chainBox = new AABB(hitPos, hitPos).inflate(chainRadius);
        List<LivingEntity> nearby = sl.getEntitiesOfClass(LivingEntity.class, chainBox,
                e -> e != primary && e != owner && e.isAlive() && !e.isSpectator());
        for (LivingEntity chainTarget : nearby) {
            if (owner instanceof ServerPlayer sp && chainTarget instanceof ServerPlayer victimSp) {
                FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), false, weaponLabel);
            }
            chainTarget.damageCooldownTime = 0;
            chainTarget.setInvulnerableTime(0);
            chainTarget.hurtServer(sl,
                    owner instanceof Player p ? sl.damageSources().playerAttack(p) : sl.damageSources().lightningBolt(),
                    chainDmg);
            chainTarget.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50 + Math.round(charge * 40), 0, false, false, true));

            Vec3 targetCenter = chainTarget.position().add(0.0, chainTarget.getBbHeight() * 0.55, 0.0);
            for (int i = 1; i <= 8; i++) {
                Vec3 p = hitPos.lerp(targetCenter, i / 8.0);
                sl.sendParticles(RAIL_COIL, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
                if (i % 2 == 0) {
                    sl.sendParticles(FinlandiaParticles.RAILGUN_PLASMA, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.02);
                }
            }
        }
    }

    private void handleBlockImpact(ServerLevel sl, BlockHitResult blockHit, Vec3 impactPos, BlockState hitState, BulletStyle style) {
        Vec3 normal = Vec3.atLowerCornerOf(blockHit.getDirection().getUnitVec3i());
        Vec3 outPos = impactPos.add(normal.scale(0.06));
        var rng = sl.getRandom();

        if (!hitState.isAir()) {
            BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, hitState);
            int chips = (style == BulletStyle.SNIPER_50BMG || style == BulletStyle.RAILGUN_SLUG) ? 16
                    : (style == BulletStyle.MAGNUM_429 ? 11 : 7);
            sl.sendParticles(debris, outPos.x, outPos.y, outPos.z, chips, 0.08, 0.08, 0.08, 0.14);
        }

        // Material-authentic real recorded impact SFX + custom bouncing ricochet sparks & smoke!
        boolean isWood = hitState.is(BlockTags.LOGS) || hitState.is(BlockTags.PLANKS) || hitState.is(BlockTags.FENCES);
        if (style == BulletStyle.RAILGUN_SLUG) {
            float charge = getChargeLevel();
            int rings = Math.round(6 + charge * 10);
            int sparks = Math.round(14 + charge * 18);
            double spread = 0.12 + charge * 0.22;
            sl.sendParticles(FinlandiaParticles.RAILGUN_PLASMA, outPos.x, outPos.y, outPos.z, rings, spread, spread, spread, 0.05 + charge * 0.08);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, outPos.x, outPos.y, outPos.z, sparks, spread + 0.06, spread + 0.06, spread + 0.06, 0.22 + charge * 0.16);
            sl.playSound(null, outPos.x, outPos.y, outPos.z, FinlandiaSounds.BULLET_RICOCHET, SoundSource.BLOCKS, 0.9f + charge * 0.4f, 1.3f - charge * 0.25f);
        } else if (style == BulletStyle.CARBON_ARROW) {
            sl.playSound(null, outPos.x, outPos.y, outPos.z,
                    isWood ? FinlandiaSounds.BULLET_IMPACT_WOOD : SoundEvents.ARROW_HIT, SoundSource.BLOCKS, 0.7f, 1.15f);
        } else {
            // Spray bouncing fiery golden-orange ricochet sparks outward along the hit face normal!
            int sparkCount = (style == BulletStyle.SNIPER_50BMG) ? 14 : (style == BulletStyle.MAGNUM_429 ? 10 : 6);
            for (int i = 0; i < sparkCount; i++) {
                double vx = normal.x * (0.14 + rng.nextDouble() * 0.18) + (rng.nextDouble() - 0.5) * 0.24;
                double vy = normal.y * (0.14 + rng.nextDouble() * 0.18) + (rng.nextDouble() - 0.3) * 0.22;
                double vz = normal.z * (0.14 + rng.nextDouble() * 0.18) + (rng.nextDouble() - 0.5) * 0.24;
                sl.sendParticles(FinlandiaParticles.IMPACT_SPARK, outPos.x, outPos.y, outPos.z, 0, vx, vy, vz, 1.0);
            }
            sl.sendParticles(FinlandiaParticles.GUN_SMOKE, outPos.x, outPos.y, outPos.z,
                    style == BulletStyle.SNIPER_50BMG ? 4 : 2, 0.05, 0.05, 0.05, 0.02);
            SoundEvent impactSfx = isWood ? FinlandiaSounds.BULLET_IMPACT_WOOD : FinlandiaSounds.BULLET_IMPACT_STONE;
            sl.playSound(null, outPos.x, outPos.y, outPos.z, impactSfx, SoundSource.BLOCKS, 0.72f, 0.94f + rng.nextFloat() * 0.12f);
            if (!isWood && rng.nextFloat() < 0.35f) {
                sl.playSound(null, outPos.x, outPos.y, outPos.z, FinlandiaSounds.BULLET_RICOCHET, SoundSource.BLOCKS, 0.55f, 0.95f + rng.nextFloat() * 0.25f);
            }
        }
    }

    private void spawnFlightTrail(ServerLevel sl, Vec3 start, Vec3 end, BulletStyle style) {
        double dist = start.distanceTo(end);
        if (dist < 0.25) return;
        float charge = getChargeLevel();
        double spacing = switch (style) {
            case RAILGUN_SLUG -> 0.55 - charge * 0.22;
            case SNIPER_50BMG -> 0.75;
            case CARBON_ARROW -> 1.15;
            default -> 0.85;
        };
        int steps = Math.min(22, Math.max(2, (int) (dist / spacing)));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = start.lerp(end, (double) i / steps);
            switch (style) {
                case RAILGUN_SLUG -> {
                    int coilCount = charge >= 0.55f ? 2 : 1;
                    double coilSpread = charge * 0.08;
                    sl.sendParticles(RAIL_COIL, p.x, p.y, p.z, coilCount, coilSpread, coilSpread, coilSpread, 0.0);
                    if (charge >= 0.45f || i % 2 == 0) {
                        int ringCount = charge >= 0.80f ? 2 : 1;
                        sl.sendParticles(FinlandiaParticles.RAILGUN_PLASMA, p.x, p.y, p.z, ringCount, coilSpread * 0.8, coilSpread * 0.8, coilSpread * 0.8, charge * 0.02);
                    }
                    if (charge >= 0.65f && i % 3 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.08);
                    }
                }
                case SNIPER_50BMG -> {
                    sl.sendParticles(FinlandiaParticles.BULLET_TRACER, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    if (i % 3 == 0) {
                        sl.sendParticles(FinlandiaParticles.GUN_SMOKE, p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0.005);
                    }
                }
                case CARBON_ARROW -> {
                    if (i % 2 == 0) {
                        sl.sendParticles(TRACER_WAKE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
                default -> {
                    // Crisp luminous video-game yellow tracer particles trailing behind every yellow bullet!
                    sl.sendParticles(FinlandiaParticles.BULLET_TRACER, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    private static boolean isShatterableGlass(BlockState state) {
        return state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE) || state.is(Blocks.TINTED_GLASS);
    }
}
