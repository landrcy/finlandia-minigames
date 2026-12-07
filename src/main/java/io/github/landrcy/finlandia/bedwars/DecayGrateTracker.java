package io.github.landrcy.finlandia.bedwars;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tracks Bed Wars <b>Decay Grates</b> (copper grates) through their full 20-second lifecycle:
 * <ul>
 *     <li>0s..5s (0..99 ticks): Clean Copper Grate</li>
 *     <li>5s (100 ticks): Oxidizes to Exposed Copper Grate</li>
 *     <li>10s (200 ticks): Oxidizes to Weathered Copper Grate</li>
 *     <li>15s (300 ticks): Oxidizes to Oxidized Copper Grate (fully oxidized)</li>
 *     <li>15s..20s (300..399 ticks): Displays player-style breaking crack stages 0..9 over 5 seconds</li>
 *     <li>20s (400 ticks): Shatters with block-break particles &amp; sound and vanishes (no drop)</li>
 * </ul>
 */
public final class DecayGrateTracker {

    public static final int OXIDIZE_STEP_TICKS = 100;   // 5 seconds
    public static final int EXPOSED_TICK = 100;         // 5 seconds
    public static final int WEATHERED_TICK = 200;       // 10 seconds
    public static final int OXIDIZED_TICK = 300;        // 15 seconds (fully oxidized -> cracking starts)
    public static final int BREAK_DURATION_TICKS = 100; // 5 seconds of crack progress 0..9
    public static final int VANISH_TICK = OXIDIZED_TICK + BREAK_DURATION_TICKS; // 400 ticks (20s)

    private static final class Entry {
        final BlockPos pos;
        final int breakerId;
        long placedTick;
        int lastCrackStage = -1;
        boolean confirmedPlaced = false;

        Entry(BlockPos pos, int breakerId, long placedTick) {
            this.pos = pos;
            this.breakerId = breakerId;
            this.placedTick = placedTick;
        }
    }

    private final Map<BlockPos, Entry> tracked = new LinkedHashMap<>();
    private int nextBreakerId = -100_000;

    public static boolean isCopperGrateBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        Block b = state.getBlock();
        var w = Blocks.COPPER_GRATE.weathering();
        return b == w.unaffected() || b == w.exposed() || b == w.weathered() || b == w.oxidized();
    }

    /**
     * Computes the oxidation stage block for a given age in ticks.
     */
    public static Block blockForAge(long ageTicks) {
        var w = Blocks.COPPER_GRATE.weathering();
        if (ageTicks >= OXIDIZED_TICK) {
            return w.oxidized();
        }
        if (ageTicks >= WEATHERED_TICK) {
            return w.weathered();
        }
        if (ageTicks >= EXPOSED_TICK) {
            return w.exposed();
        }
        return w.unaffected();
    }

    /**
     * Computes the vanilla block-breaking crack stage (0..9) for an age in ticks, or -1 if not yet cracking.
     */
    public static int crackStageForAge(long ageTicks) {
        if (ageTicks < OXIDIZED_TICK || ageTicks >= VANISH_TICK) {
            return -1;
        }
        return (int) Math.min(9L, (ageTicks - OXIDIZED_TICK) / 10L);
    }

    public void trackPlacement(ServerLevel level, BlockPos pos, long currentTick) {
        BlockPos imm = pos.immutable();
        Entry existing = tracked.remove(imm);
        if (existing != null && existing.lastCrackStage >= 0) {
            level.destroyBlockProgress(existing.breakerId, imm, -1);
        }
        int breakerId = nextBreakerId--;
        if (nextBreakerId < -900_000) {
            nextBreakerId = -100_000;
        }
        tracked.put(imm, new Entry(imm, breakerId, currentTick));
    }

    public boolean isTracked(BlockPos pos) {
        return tracked.containsKey(pos);
    }

    public boolean untrack(ServerLevel level, BlockPos pos) {
        Entry removed = tracked.remove(pos);
        if (removed != null) {
            if (removed.lastCrackStage >= 0) {
                level.destroyBlockProgress(removed.breakerId, removed.pos, -1);
            }
            return true;
        }
        return false;
    }

    public void clearAll(ServerLevel level) {
        for (Entry entry : tracked.values()) {
            if (entry.lastCrackStage >= 0) {
                level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
            }
        }
        tracked.clear();
    }

    public int size() {
        return tracked.size();
    }

    public void tick(ServerLevel level, BedWarsArena arena, long currentTick) {
        if (tracked.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<BlockPos, Entry>> it = tracked.entrySet().iterator();
        while (it.hasNext()) {
            Entry entry = it.next().getValue();
            long age = currentTick - entry.placedTick;
            BlockState current = level.getBlockState(entry.pos);

            if (!isCopperGrateBlock(current)) {
                // Allow 1 tick grace right after UseBlockCallback before vanilla commits the placed block
                if (!entry.confirmedPlaced && age <= 1L) {
                    continue;
                }
                if (entry.lastCrackStage >= 0) {
                    level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
                }
                it.remove();
                continue;
            }
            entry.confirmedPlaced = true;

            // 1. Vanish after 20 seconds (15s oxidation + 5s cracking)
            if (age >= VANISH_TICK) {
                if (entry.lastCrackStage >= 0) {
                    level.destroyBlockProgress(entry.breakerId, entry.pos, -1);
                }
                level.levelEvent(null, 2001, entry.pos, Block.getId(current));
                level.setBlock(entry.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                if (arena != null) {
                    arena.unmarkPlayerPlaced(entry.pos);
                }
                it.remove();
                continue;
            }

            // 2. Step through oxidation every 5 seconds (100 ticks)
            Block targetBlock = blockForAge(age);
            if (!current.is(targetBlock)) {
                BlockState nextState = targetBlock.defaultBlockState();
                if (current.hasProperty(BlockStateProperties.WATERLOGGED)
                        && nextState.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    nextState = nextState.setValue(
                            BlockStateProperties.WATERLOGGED,
                            current.getValue(BlockStateProperties.WATERLOGGED)
                    );
                }
                level.setBlock(entry.pos, nextState, Block.UPDATE_ALL);
                level.playSound(null, entry.pos, SoundEvents.COPPER_GRATE_STEP, SoundSource.BLOCKS, 0.55f, 0.9f);
            }

            // 3. Once fully oxidized (age >= 300), show player-style block breaking cracks 0..9 over 5 seconds
            int stage = crackStageForAge(age);
            if (stage >= 0) {
                if (stage != entry.lastCrackStage || (age - OXIDIZED_TICK) % 20L == 0L) {
                    level.destroyBlockProgress(entry.breakerId, entry.pos, stage);
                    if (stage != entry.lastCrackStage && stage % 2 == 0) {
                        level.playSound(null, entry.pos, SoundEvents.COPPER_GRATE_HIT, SoundSource.BLOCKS, 0.4f, 0.85f + stage * 0.03f);
                    }
                    entry.lastCrackStage = stage;
                }
            }
        }
    }
}
