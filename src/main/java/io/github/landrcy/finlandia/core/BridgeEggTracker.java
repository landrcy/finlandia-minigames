package io.github.landrcy.finlandia.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Shared every-tick, gap-free <b>Bridge Egg</b> projectile engine for Bed Wars and Pillars of Fortune.
 *
 * <p>Hooked directly into {@link ThrownEgg#tick()} so wool blocks are laid on <b>every single tick</b>
 * from tick&nbsp;1 through impact/expiry, with sub-block interpolation ({@value #INTERP_STEP_BLOCKS}b steps)
 * along each tick's flight segment so fast/diagonal throws never leave holes, plus automatic next-tick
 * deferral if a steep downward throw would otherwise collide with its own wool.</p>
 */
public final class BridgeEggTracker {

    public static final int MAX_FLIGHT_TICKS = 30;
    public static final float THROW_SPEED = 1.35f;
    public static final float THROW_INACCURACY = 0.2f;
    public static final double INTERP_STEP_BLOCKS = 0.30;
    public static final double FLOOR_Y_OFFSET = 1.85;
    public static final int BRIDGE_WIDTH = 2;

    @FunctionalInterface
    public interface PlacementPolicy {
        /** Returns {@code true} if the Bridge Egg is allowed to place a wool block at {@code pos}. */
        boolean canPlace(ServerLevel level, BlockPos pos);
    }

    /** Live diagnostics for a launched Bridge Egg (also inspected by live server audits). */
    public static final class FlightRecord {
        private final UUID entityUuid;
        private final UUID throwerUuid;
        private final BlockState woolState;
        private final PlacementPolicy policy;
        private final Consumer<BlockPos> onPlaced;
        private final int maxTicks;
        private final double minY;
        private final List<BlockPos> deferredBlocks = new ArrayList<>();
        private Vec3 impactPos = null;
        private Vec3 lastVel = Vec3.ZERO;
        private int ticksLived = 0;
        private int ticksWithPlacement = 0;
        private int totalBlocksPlaced = 0;
        private int bounces = 0;
        private boolean finished = false;

        FlightRecord(
                UUID entityUuid,
                UUID throwerUuid,
                BlockState woolState,
                PlacementPolicy policy,
                Consumer<BlockPos> onPlaced,
                int maxTicks,
                double minY
        ) {
            this.entityUuid = entityUuid;
            this.throwerUuid = throwerUuid;
            this.woolState = woolState;
            this.policy = policy;
            this.onPlaced = onPlaced;
            this.maxTicks = maxTicks;
            this.minY = minY;
        }

        public UUID getEntityUuid() {
            return entityUuid;
        }

        public int getTicksLived() {
            return ticksLived;
        }

        public int getTicksWithPlacement() {
            return ticksWithPlacement;
        }

        public int getTotalBlocksPlaced() {
            return totalBlocksPlaced;
        }

        public int getBounces() {
            return bounces;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    private final List<FlightRecord> activeFlights = new ArrayList<>();
    private FlightRecord lastFlight = null;

    /**
     * Launches a Bridge Egg from {@code thrower} that places a continuous 2-wide trail of
     * {@code woolState} blocks on every single flight tick (never hatching chickens).
     */
    public FlightRecord launch(
            ServerLevel level,
            ServerPlayer thrower,
            BlockState woolState,
            PlacementPolicy policy,
            Consumer<BlockPos> onPlaced,
            Predicate<Entity> canHitEntityFilter,
            double minY,
            String entityTag
    ) {
        return launch(level, thrower, woolState, policy, onPlaced, canHitEntityFilter, MAX_FLIGHT_TICKS, minY, entityTag, 0, new ItemStack(Items.EGG));
    }

    /**
     * Launches a chaotic <b>Bouncy Bridge Egg</b> that bounces up to {@code maxBounces} times off
     * walls, floors, and ceilings while laying a continuous wool bridge!
     */
    public FlightRecord launchBouncy(
            ServerLevel level,
            ServerPlayer thrower,
            BlockState woolState,
            PlacementPolicy policy,
            Consumer<BlockPos> onPlaced,
            Predicate<Entity> canHitEntityFilter,
            double minY,
            String entityTag,
            ItemStack displayItem
    ) {
        return launch(level, thrower, woolState, policy, onPlaced, canHitEntityFilter, 55, minY, entityTag, BouncyBallHelper.MAX_BOUNCES, displayItem);
    }

    public FlightRecord launch(
            ServerLevel level,
            ServerPlayer thrower,
            BlockState woolState,
            PlacementPolicy policy,
            Consumer<BlockPos> onPlaced,
            Predicate<Entity> canHitEntityFilter,
            int maxTicks,
            double minY,
            String entityTag
    ) {
        return launch(level, thrower, woolState, policy, onPlaced, canHitEntityFilter, maxTicks, minY, entityTag, 0, new ItemStack(Items.EGG));
    }

    public FlightRecord launch(
            ServerLevel level,
            ServerPlayer thrower,
            BlockState woolState,
            PlacementPolicy policy,
            Consumer<BlockPos> onPlaced,
            Predicate<Entity> canHitEntityFilter,
            int maxTicks,
            double minY,
            String entityTag,
            int maxBounces,
            ItemStack displayItem
    ) {
        final FlightRecord[] holder = new FlightRecord[1];
        ItemStack visualStack = (displayItem != null && !displayItem.isEmpty()) ? displayItem.copyWithCount(1) : new ItemStack(Items.EGG);
        ThrownEgg egg = new ThrownEgg(level, thrower, visualStack) {
            private Vec3 tickStartPos = Vec3.ZERO;

            @Override
            public void tick() {
                if (this.level().isClientSide()) {
                    super.tick();
                    return;
                }
                Vec3 startPos = this.position();
                Vec3 startVel = this.getDeltaMovement();
                this.tickStartPos = startPos;
                super.tick();
                FlightRecord rec = holder[0];
                if (rec != null && !rec.finished) {
                    handleEntityTick((ServerLevel) this.level(), this, rec, startPos, startVel);
                    if (maxBounces > 0 && !this.isRemoved()) {
                        ((ServerLevel) this.level()).sendParticles(
                                BouncyBallHelper.PINK_DUST,
                                this.getX(), this.getY(), this.getZ(),
                                1, 0.04, 0.04, 0.04, 0.0
                        );
                    }
                }
            }

            @Override
            protected boolean canHitEntity(Entity target) {
                if (target == thrower && this.tickCount <= 3) {
                    return false;
                }
                if (canHitEntityFilter != null && !canHitEntityFilter.test(target)) {
                    return false;
                }
                return super.canHitEntity(target);
            }

            @Override
            protected void onHit(HitResult hitResult) {
                if (!this.level().isClientSide()) {
                    ServerLevel sl = (ServerLevel) this.level();
                    FlightRecord rec = holder[0];
                    net.minecraft.world.phys.BlockHitResult resolvedBlockHit =
                            (hitResult instanceof net.minecraft.world.phys.BlockHitResult bhr) ? bhr : null;

                    // Bouncy Bridge Egg phases cleanly through ANY wool block (all 16 colors)!
                    if (maxBounces > 0
                            && resolvedBlockHit != null
                            && sl.getBlockState(resolvedBlockHit.getBlockPos()).is(net.minecraft.tags.BlockTags.WOOL)) {
                        Vec3 fullEnd = this.tickStartPos.add(this.getDeltaMovement());
                        net.minecraft.world.phys.BlockHitResult nonWoolHit =
                                clipIgnoringWool(sl, this.tickStartPos, fullEnd, this);
                        if (nonWoolHit == null) {
                            this.setPos(fullEnd);
                            return;
                        }
                        resolvedBlockHit = nonWoolHit;
                        hitResult = nonWoolHit;
                    }

                    if (maxBounces > 0
                            && rec != null
                            && rec.bounces < maxBounces
                            && resolvedBlockHit != null) {
                        rec.bounces++;
                        Vec3 v = this.getDeltaMovement();
                        var dir = resolvedBlockHit.getDirection();
                        Vec3 reflected = BouncyBallHelper.reflectVelocity(v, dir, 0.88);
                        // Chaotic slight upward lift on bounce so ricocheting bridges stay dramatic!
                        if (dir.getAxis().isHorizontal()) {
                            reflected = reflected.add(0.0, 0.16, 0.0);
                        }
                        Vec3 hitLoc = resolvedBlockHit.getLocation();
                        this.setPos(
                                hitLoc.x + dir.getStepX() * 0.15,
                                hitLoc.y + dir.getStepY() * 0.15,
                                hitLoc.z + dir.getStepZ() * 0.15
                        );
                        this.setDeltaMovement(reflected);
                        this.syncVelocity = true;
                        rec.lastVel = reflected;
                        sl.sendParticles(BouncyBallHelper.PINK_DUST, hitLoc.x, hitLoc.y, hitLoc.z, 10, 0.18, 0.18, 0.18, 0.05);
                        sl.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z,
                                SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.8f, 1.3f + rec.bounces * 0.15f);
                        return;
                    }
                    // Never hatch random chickens on bridge egg impact; preserve exact impact point for final segment
                    if (rec != null) {
                        rec.impactPos = hitResult.getLocation();
                    }
                    this.discard();
                }
            }
        };

        egg.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0f, THROW_SPEED, THROW_INACCURACY);
        if (entityTag != null && !entityTag.isEmpty()) {
            egg.addTag(entityTag);
        }

        FlightRecord record = new FlightRecord(
                egg.getUUID(),
                thrower.getUUID(),
                woolState,
                policy,
                onPlaced,
                Math.max(1, maxTicks),
                minY
        );
        record.lastVel = egg.getDeltaMovement();
        holder[0] = record;

        level.addFreshEntity(egg);
        activeFlights.add(record);
        lastFlight = record;
        SoundHelper.play(thrower, maxBounces > 0 ? SoundEvents.SLIME_JUMP : SoundEvents.EGG_THROW, 0.9f, 1.25f);
        return record;
    }

    private void handleEntityTick(
            ServerLevel level,
            ThrownEgg egg,
            FlightRecord rec,
            Vec3 startPos,
            Vec3 startVel
    ) {
        rec.ticksLived++;
        Vec3 currVel = egg.getDeltaMovement();
        if (currVel.lengthSqr() > 1e-6) {
            rec.lastVel = currVel;
        } else if (startVel.lengthSqr() > 1e-6) {
            rec.lastVel = startVel;
        }

        Vec3 endPos = rec.impactPos != null ? rec.impactPos : egg.position();
        boolean done = !egg.isAlive()
                || egg.isRemoved()
                || rec.impactPos != null
                || rec.ticksLived >= rec.maxTicks
                || endPos.y < rec.minY;

        Entity thrower = level.getEntity(rec.throwerUuid);
        AABB throwerBox = thrower != null ? thrower.getBoundingBox() : null;
        Vec3 nextRayEnd = done ? null : endPos.add(rec.lastVel);

        int placedThisTick = 0;
        Set<BlockPos> seenThisTick = new HashSet<>();
        BlockPos lastPlacedPos = null;

        // 1. Flush any blocks deferred from the previous tick (steep downward throw self-collision guard)
        if (!rec.deferredBlocks.isEmpty()) {
            List<BlockPos> stillDeferred = new ArrayList<>();
            for (BlockPos bp : rec.deferredBlocks) {
                if (!seenThisTick.add(bp)) {
                    continue;
                }
                if (nextRayEnd != null && new AABB(bp).inflate(0.15).clip(endPos, nextRayEnd).isPresent()) {
                    stillDeferred.add(bp);
                    continue;
                }
                if (tryPlaceWool(level, bp, rec, throwerBox)) {
                    placedThisTick++;
                    lastPlacedPos = bp;
                }
            }
            rec.deferredBlocks.clear();
            rec.deferredBlocks.addAll(stillDeferred);
        }

        // 2. Sub-block interpolate across [startPos, endPos] so EVERY tick places a continuous gap-free 2-wide ribbon
        Vec3 delta = endPos.subtract(startPos);
        double dist = delta.length();
        int steps = Math.max(1, (int) Math.ceil(dist / INTERP_STEP_BLOCKS));
        Vec3 dir = dist > 1e-5 ? delta : rec.lastVel;
        int sideX = Math.abs(dir.x) >= Math.abs(dir.z) ? 0 : 1;
        int sideZ = sideX == 0 ? 1 : 0;

        for (int step = 1; step <= steps; step++) {
            double t = step / (double) steps;
            double sx = startPos.x + delta.x * t;
            double sy = startPos.y + delta.y * t;
            double sz = startPos.z + delta.z * t;
            BlockPos base = BlockPos.containing(sx, sy - FLOOR_Y_OFFSET, sz);

            for (int s = 0; s < BRIDGE_WIDTH; s++) {
                BlockPos bp = base.offset(sideX * s, 0, sideZ * s).immutable();
                if (!seenThisTick.add(bp)) {
                    continue;
                }
                if (nextRayEnd != null && new AABB(bp).inflate(0.15).clip(endPos, nextRayEnd).isPresent()) {
                    rec.deferredBlocks.add(bp);
                    continue;
                }
                if (tryPlaceWool(level, bp, rec, throwerBox)) {
                    placedThisTick++;
                    lastPlacedPos = bp;
                }
            }
        }

        // 3. If finishing on this tick, flush any remaining deferred blocks immediately before discarding
        if (done && !rec.deferredBlocks.isEmpty()) {
            for (BlockPos bp : rec.deferredBlocks) {
                if (tryPlaceWool(level, bp, rec, throwerBox)) {
                    placedThisTick++;
                    lastPlacedPos = bp;
                }
            }
            rec.deferredBlocks.clear();
        }

        if (placedThisTick > 0) {
            rec.totalBlocksPlaced += placedThisTick;
            rec.ticksWithPlacement++;
            BlockPos fxPos = lastPlacedPos != null ? lastPlacedPos : BlockPos.containing(endPos.x, endPos.y - FLOOR_Y_OFFSET, endPos.z);
            level.sendParticles(ParticleTypes.CLOUD,
                    fxPos.getX() + 0.5, fxPos.getY() + 0.5, fxPos.getZ() + 0.5,
                    2, 0.25, 0.1, 0.25, 0.01);
            level.playSound(null, fxPos, SoundEvents.WOOL_PLACE,
                    SoundSource.BLOCKS, 0.65f, 1.15f + (rec.ticksLived % 4) * 0.05f);
        }

        if (done) {
            rec.finished = true;
            if (egg.isAlive() && !egg.isRemoved()) {
                egg.discard();
            }
            activeFlights.remove(rec);
        }
    }

    private static boolean tryPlaceWool(
            ServerLevel level,
            BlockPos bp,
            FlightRecord rec,
            AABB throwerBox
    ) {
        if (!level.getBlockState(bp).isAir()) {
            return false;
        }
        if (throwerBox != null && throwerBox.intersects(new AABB(bp))) {
            return false;
        }
        if (rec.policy != null && !rec.policy.canPlace(level, bp)) {
            return false;
        }
        level.setBlock(bp, rec.woolState, Block.UPDATE_ALL);
        if (rec.onPlaced != null) {
            rec.onPlaced.accept(bp);
        }
        return true;
    }

    /** Discards any in-flight Bridge Eggs cleanly on match reset / arena teardown. */
    public void clearAll(ServerLevel level) {
        if (level != null) {
            Iterator<FlightRecord> it = activeFlights.iterator();
            while (it.hasNext()) {
                FlightRecord rec = it.next();
                rec.finished = true;
                Entity ent = level.getEntity(rec.entityUuid);
                if (ent != null && !ent.isRemoved()) {
                    ent.discard();
                }
                it.remove();
            }
        } else {
            for (FlightRecord rec : activeFlights) {
                rec.finished = true;
            }
            activeFlights.clear();
        }
        lastFlight = null;
    }

    public int getActiveCount() {
        return activeFlights.size();
    }

    public FlightRecord getLastFlight() {
        return lastFlight;
    }

    /**
     * Raycasts from {@code from} to {@code to} while skipping every block in {@code BlockTags.WOOL}
     * (all 16 wool colors), returning the first non-wool {@link net.minecraft.world.phys.BlockHitResult}
     * or {@code null} if the path only crosses air and wool.
     */
    private static net.minecraft.world.phys.BlockHitResult clipIgnoringWool(
            ServerLevel level,
            Vec3 from,
            Vec3 to,
            Entity entity
    ) {
        if (to.distanceToSqr(from) < 1.0e-10) {
            return null;
        }
        return net.minecraft.world.level.BlockGetter.traverseBlocks(from, to, null, (ctx, pos) -> {
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || st.is(net.minecraft.tags.BlockTags.WOOL)) {
                return null;
            }
            net.minecraft.world.phys.shapes.VoxelShape shape = st.getCollisionShape(
                    level, pos, net.minecraft.world.phys.shapes.CollisionContext.of(entity));
            if (shape.isEmpty()) {
                return null;
            }
            return level.clipWithInteractionOverride(from, to, pos, shape, st);
        }, ctx -> null);
    }
}
