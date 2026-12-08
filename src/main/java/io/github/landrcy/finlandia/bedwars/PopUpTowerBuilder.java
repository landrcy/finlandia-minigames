package io.github.landrcy.finlandia.bedwars;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Progressive classic Hypixel-style Bed Wars <b>Pop-Up Tower</b> builder:
 * erects a team-colored wool sniper tower with an interior doorway, climbing ladder,
 * 5&times;5 top platform, and crenellated sniper battlements over ~1 second (3 blocks/tick),
 * respecting arena protections and marking every placed block as player-placed.
 */
public final class PopUpTowerBuilder {

    public static final int BLOCKS_PER_TICK = 4;

    private record PlannedBlock(BlockPos pos, BlockState state) {}

    private static final class ActiveTower {
        final List<PlannedBlock> steps;
        int cursor = 0;
        int ticks = 0;

        ActiveTower(List<PlannedBlock> steps) {
            this.steps = steps;
        }
    }

    private final List<ActiveTower> activeTowers = new ArrayList<>();

    /**
     * Schedules a Pop-Up Tower anchored at {@code origin} facing away from the player along {@code facing}
     * (cardinal horizontal direction). Returns the total number of planned blocks.
     */
    public int startTower(BlockPos origin, Direction facing, BedWarsTeamColor team) {
        Direction fwd = (facing != null && facing.getAxis().isHorizontal()) ? facing : Direction.NORTH;
        Direction right = fwd.getClockWise();
        Direction ladderFacing = fwd.getOpposite();

        BlockState wool = team.getWoolBlock().defaultBlockState();
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ladderFacing);

        List<PlannedBlock> plan = new ArrayList<>(128);

        // Layers Y = 0..4: hollow 3x3 shaft (right = -1..+1, fwd = 0..2), doorway at (0, 0..1, 0), ladder at (0, 0..4, 1)
        for (int y = 0; y <= 4; y++) {
            for (int f = 0; f <= 2; f++) {
                for (int r = -1; r <= 1; r++) {
                    // Center interior column (r=0, f=1) holds the climbing ladder
                    if (r == 0 && f == 1) {
                        continue;
                    }
                    // Open 2-high entrance doorway facing the placer
                    if (r == 0 && f == 0 && y <= 1) {
                        continue;
                    }
                    plan.add(new PlannedBlock(offset(origin, fwd, right, r, y, f), wool));
                }
            }
            // Place ladder AFTER its back wool wall (0, y, 2) so the ladder always has support!
            plan.add(new PlannedBlock(offset(origin, fwd, right, 0, y, 1), ladder));
        }

        // Layer Y = 5: 5x5 sniper platform (right = -2..+2, fwd = -1..3) with ladder hatch at (0, 5, 1)
        for (int f = -1; f <= 3; f++) {
            for (int r = -2; r <= 2; r++) {
                if (r == 0 && f == 1) {
                    continue;
                }
                plan.add(new PlannedBlock(offset(origin, fwd, right, r, 5, f), wool));
            }
        }
        plan.add(new PlannedBlock(offset(origin, fwd, right, 0, 5, 1), ladder));

        // Layer Y = 6: full 5x5 perimeter parapet around the sniper deck
        for (int f = -1; f <= 3; f++) {
            for (int r = -2; r <= 2; r++) {
                boolean rim = Math.abs(r) == 2 || f == -1 || f == 3;
                if (rim) {
                    plan.add(new PlannedBlock(offset(origin, fwd, right, r, 6, f), wool));
                }
            }
        }

        // Layer Y = 7: alternating battlements (corners + edge midpoints for arrow slits)
        for (int f = -1; f <= 3; f++) {
            for (int r = -2; r <= 2; r++) {
                boolean rim = Math.abs(r) == 2 || f == -1 || f == 3;
                if (rim && ((r + f) & 1) == 0) {
                    plan.add(new PlannedBlock(offset(origin, fwd, right, r, 7, f), wool));
                }
            }
        }

        activeTowers.add(new ActiveTower(plan));
        return plan.size();
    }

    private static BlockPos offset(BlockPos origin, Direction fwd, Direction right, int r, int up, int f) {
        return origin.offset(
                fwd.getStepX() * f + right.getStepX() * r,
                up,
                fwd.getStepZ() * f + right.getStepZ() * r
        ).immutable();
    }

    public void tick(ServerLevel level, BedWarsArena arena) {
        if (activeTowers.isEmpty() || level == null || arena == null) {
            return;
        }
        Iterator<ActiveTower> it = activeTowers.iterator();
        while (it.hasNext()) {
            ActiveTower tower = it.next();
            tower.ticks++;
            int placed = 0;
            BlockPos lastSoundPos = null;
            while (tower.cursor < tower.steps.size() && placed < BLOCKS_PER_TICK) {
                PlannedBlock step = tower.steps.get(tower.cursor++);
                if (arena.getPlacementDenialReason(step.pos()).isEmpty()
                        && level.getBlockState(step.pos()).isAir()) {
                    level.setBlock(step.pos(), step.state(), Block.UPDATE_ALL);
                    arena.markPlayerPlaced(step.pos());
                    placed++;
                    lastSoundPos = step.pos();
                }
            }
            if (lastSoundPos != null && (tower.ticks % 2) == 0) {
                level.playSound(null, lastSoundPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7f, 1.15f);
            }
            if (tower.cursor >= tower.steps.size()) {
                it.remove();
            }
        }
    }

    public void clearAll() {
        activeTowers.clear();
    }

    public int getActiveCount() {
        return activeTowers.size();
    }
}
