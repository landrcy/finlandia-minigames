package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tracks Bed Wars <b>Frozen Fireball</b> ice blocks:
 * <ul>
 *     <li>Frozen Fireball turns eligible blocks within {@value #FREEZE_RADIUS} blocks into fragile Ice
 *         instead of destroying them (never touches beds, obsidian, glass, bedrock, or Nothing Blocks).</li>
 *     <li>Walking or standing on Frozen Ice advances vanilla block-breaking crack stages ({@code 0..9})
 *         every tick and shatters it after {@value #WALK_SHATTER_TICKS} ticks of footsteps.</li>
 *     <li>Punching/mining Frozen Ice is <b>insta-mine</b> (1 left-click shatters cleanly with zero water!).</li>
 *     <li>Player-placed frozen blocks shatter cleanly to {@code AIR}; original map surface blocks restore
 *         their original block when shattered so indestructible map terrain can never be griefed.</li>
 * </ul>
 */
public final class FrozenIceTracker {

    public static final double FREEZE_RADIUS = 2.6;
    public static final double SPLASH_RADIUS = 3.8;
    public static final int SLOWNESS_TICKS = 3 * 20;     // 3 seconds
    public static final int SLOWNESS_AMPLIFIER = 1;      // Slowness II
    public static final int WALK_SHATTER_TICKS = 12;     // 0.6s of walking cracks 0..9 & shatters!

    private static final class Entry {
        final BlockPos pos;
        final BlockState originalState;
        final boolean wasPlayerPlaced;
        final int breakerId;
        int walkTicks = 0;
        int lastCrackStage = -1;

        Entry(BlockPos pos, BlockState originalState, boolean wasPlayerPlaced, int breakerId) {
            this.pos = pos;
            this.originalState = originalState;
            this.wasPlayerPlaced = wasPlayerPlaced;
            this.breakerId = breakerId;
        }
    }

    private final Map<BlockPos, Entry> tracked = new LinkedHashMap<>();
    private int nextBreakerId = -200_000;

    /** Computes vanilla crack stage (0..9) for accumulated footstep ticks, or -1 if untouched. */
    public static int crackStageForWalkTicks(int walkTicks) {
        if (walkTicks <= 0 || walkTicks >= WALK_SHATTER_TICKS) {
            return -1;
        }
        return Math.min(9, (walkTicks * 10) / WALK_SHATTER_TICKS);
    }

    /**
     * Converts eligible solid blocks within {@value #FREEZE_RADIUS} of {@code origin} into fragile
     * tracked Ice (instead of destroying them). Returns how many blocks were frozen.
     */
    public int freezeBlast(ServerLevel level, Vec3 origin, BedWarsArena arena) {
        if (level == null || arena == null) {
            return 0;
        }
        BlockPos center = BlockPos.containing(origin);
        int rInt = (int) Math.ceil(FREEZE_RADIUS);
        double rSq = FREEZE_RADIUS * FREEZE_RADIUS;
        int frozenCount = 0;

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dy = -rInt; dy <= rInt; dy++) {
                for (int dz = -rInt; dz <= rInt; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz).immutable();
                    if (Vec3.atCenterOf(pos).distanceToSqr(origin) > rSq) {
                        continue;
                    }
                    if (tracked.containsKey(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (!canFreezeBlock(level, pos, state, arena)) {
                        continue;
                    }
                    boolean wasPlayerPlaced = arena.isPlayerPlaced(pos);
                    int breakerId = nextBreakerId--;
                    if (nextBreakerId < -950_000) {
                        nextBreakerId = -200_000;
                    }
                    level.setBlock(pos, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
                    tracked.put(pos, new Entry(pos, state, wasPlayerPlaced, breakerId));
                    frozenCount++;
                }
            }
        }
        return frozenCount;
    }

    private static boolean canFreezeBlock(ServerLevel level, BlockPos pos, BlockState state, BedWarsArena arena) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (state.getCollisionShape(level, pos).isEmpty()) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof BedBlock || arena.getBedOwnerAt(pos).isPresent()) {
            return false;
        }
        if (block == Blocks.OBSIDIAN
                || block == Blocks.BEDROCK
                || block == Blocks.GLASS
                || block == Blocks.ICE
                || block == FinlandiaBlocks.NOTHING_BLOCK
                || Blocks.STAINED_GLASS.asList().contains(block)) {
            return false;
        }
        boolean playerPlaced = arena.isPlayerPlaced(pos);
        if (!playerPlaced && arena.getPlacementDenialReason(pos).isPresent()) {
            return false;
        }
        return true;
    }

    /**
     * Ticks walking-induced cracking on every tracked Frozen Ice block currently stepped on by any alive player.
     */
    public void tick(ServerLevel level, BedWarsArena arena, List<ServerPlayer> alivePlayers) {
        if (tracked.isEmpty() || level == null) {
            return;
        }

        // Collect all tracked ice blocks currently under any alive player's boots (0.56x0.56 footprint)
        Set<BlockPos> steppedPositions = new HashSet<>();
        for (ServerPlayer player : alivePlayers) {
            double footY = player.getY() - 0.15;
            double px = player.getX();
            double pz = player.getZ();
            for (double ox : new double[]{-0.26, 0.0, 0.26}) {
                for (double oz : new double[]{-0.26, 0.0, 0.26}) {
                    BlockPos under = BlockPos.containing(px + ox, footY, pz + oz);
                    if (tracked.containsKey(under)) {
                        steppedPositions.add(under);
                    }
                }
            }
        }

        Iterator<Map.Entry<BlockPos, Entry>> it = tracked.entrySet().iterator();
        while (it.hasNext()) {
            Entry entry = it.next().getValue();
            if (!level.getBlockState(entry.pos).is(Blocks.ICE)) {
                if (entry.lastCrackStage >= 0) {
                    level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
                }
                it.remove();
                continue;
            }
            if (!steppedPositions.contains(entry.pos)) {
                continue;
            }
            entry.walkTicks++;
            if (entry.walkTicks >= WALK_SHATTER_TICKS) {
                shatterBlock(level, arena, entry);
                it.remove();
                continue;
            }
            int stage = crackStageForWalkTicks(entry.walkTicks);
            if (stage >= 0 && stage != entry.lastCrackStage) {
                level.destroyBlockProgress(entry.breakerId, entry.pos, stage);
                if (stage % 2 == 0) {
                    level.playSound(null, entry.pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.55f, 1.2f + stage * 0.04f);
                }
                entry.lastCrackStage = stage;
            }
        }
    }

    /**
     * Instantly shatters a tracked Frozen Ice block on first punch (insta-mine, zero water spawned!).
     * Returns {@code true} if {@code pos} was a tracked Frozen Ice block and was shattered.
     */
    public boolean instaMine(ServerLevel level, BedWarsArena arena, BlockPos pos) {
        Entry entry = tracked.remove(pos);
        if (entry == null) {
            return false;
        }
        shatterBlock(level, arena, entry);
        return true;
    }

    private static void shatterBlock(ServerLevel level, BedWarsArena arena, Entry entry) {
        if (entry.lastCrackStage >= 0) {
            level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
        }
        level.levelEvent(null, 2001, entry.pos, Block.getId(Blocks.ICE.defaultBlockState()));
        level.playSound(null, entry.pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.75f, 1.15f);
        if (entry.wasPlayerPlaced) {
            level.setBlock(entry.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (arena != null) {
                arena.unmarkPlayerPlaced(entry.pos);
            }
        } else {
            level.setBlock(entry.pos, entry.originalState, Block.UPDATE_ALL);
        }
    }

    public boolean isTracked(BlockPos pos) {
        return tracked.containsKey(pos);
    }

    public int getCrackStage(BlockPos pos) {
        Entry e = tracked.get(pos);
        return e != null ? e.lastCrackStage : -1;
    }

    public int size() {
        return tracked.size();
    }

    public void clearAll(ServerLevel level, BedWarsArena arena) {
        if (level != null) {
            for (Entry entry : tracked.values()) {
                if (entry.lastCrackStage >= 0) {
                    level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
                }
                if (!entry.wasPlayerPlaced && level.getBlockState(entry.pos).is(Blocks.ICE)) {
                    level.setBlock(entry.pos, entry.originalState, Block.UPDATE_ALL);
                }
            }
        }
        tracked.clear();
    }
}
