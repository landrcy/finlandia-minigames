package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.TestBootstrap;
import io.github.landrcy.finlandia.gungame.GunGameArenaBuilder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exhaustive geometric stair-continuity audit across EVERY walkable staircase in
 * Timberbasin Hollow (Gun Game) and all 24 ROUNDS arenas.
 */
class StairAuditTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void auditTimberbasinHollowStairsGoAllTheWayUpAndDown() {
        GunGameArenaBuilder.Blueprint bp = GunGameArenaBuilder.getBlueprint();
        List<String> issues = new ArrayList<>();

        for (Map.Entry<Long, BlockState> e : bp.rawBlocks().entrySet()) {
            BlockState st = e.getValue();
            if (!(st.getBlock() instanceof StairBlock)) continue;
            if (st.getValue(StairBlock.HALF) != Half.BOTTOM) continue;

            int x = GunGameArenaBuilder.Blueprint.unpackX(e.getKey());
            int y = GunGameArenaBuilder.Blueprint.unpackY(e.getKey());
            int z = GunGameArenaBuilder.Blueprint.unpackZ(e.getKey());
            Direction dir = st.getValue(StairBlock.FACING);
            int dx = dir.getStepX();
            int dz = dir.getStepZ();

            // 1. Headroom directly above this stair step (y+1, y+2)
            for (int h = 1; h <= 2; h++) {
                BlockState above = bp.get(x, y + h, z);
                if (!above.isAir()) {
                    issues.add("Timberbasin HEADROOM blocked at (" + x + "," + (y + h) + "," + z + ") above stair (" + x + "," + y + "," + z + " " + dir + "): " + above.getBlock());
                }
            }

            // 2. Check next block uphill (x+dx, y+1, z+dz)
            BlockState nextUp = bp.get(x + dx, y + 1, z + dz);
            if (!nextUp.isAir()) {
                boolean continuesUp = (nextUp.getBlock() instanceof StairBlock)
                        && nextUp.getValue(StairBlock.HALF) == Half.BOTTOM
                        && nextUp.getValue(StairBlock.FACING) == dir;
                if (!continuesUp) {
                    issues.add("Timberbasin STAIR STOPS EARLY at (" + x + "," + y + "," + z + " facing " + dir
                            + ") -> blocked by " + nextUp.getBlock() + " at (" + (x + dx) + "," + (y + 1) + "," + (z + dz) + ")");
                }
            } else {
                // Top of staircase! Check exit headroom at (x+dx, y+2, z+dz)
                BlockState exitHead = bp.get(x + dx, y + 2, z + dz);
                if (!exitHead.isAir()) {
                    issues.add("Timberbasin TOP EXIT head blocked at (" + (x + dx) + "," + (y + 2) + "," + (z + dz)
                            + ") exiting stair (" + x + "," + y + "," + z + " " + dir + "): " + exitHead.getBlock());
                }
            }

            // 3. Check bottom of staircase: if (x-dx, y-1, z-dz) is NOT a stair, check clean bottom approach!
            BlockState prevDown = bp.get(x - dx, y - 1, z - dz);
            boolean prevIsStair = (prevDown.getBlock() instanceof StairBlock) && prevDown.getValue(StairBlock.HALF) == Half.BOTTOM;
            if (!prevIsStair) {
                BlockState approachAtY = bp.get(x - dx, y, z - dz);
                if (!approachAtY.isAir()) {
                    issues.add("Timberbasin BOTTOM APPROACH blocked at (" + (x - dx) + "," + y + "," + (z - dz)
                            + ") before stair (" + x + "," + y + "," + z + " " + dir + "): " + approachAtY.getBlock());
                }
                if (prevDown.isAir()) {
                    issues.add("Timberbasin BOTTOM STAIR FLOATING at (" + x + "," + y + "," + z + " " + dir
                            + ") — empty air at (" + (x - dx) + "," + (y - 1) + "," + (z - dz) + ")");
                }
                // Check if the landing block (x-dx, y-1, z-dz) is itself 1 block above surrounding solid ground (forcing a jump!)
                BlockState stepBeforeLanding = bp.get(x - 2 * dx, y - 1, z - 2 * dz);
                BlockState belowStepBefore = bp.get(x - 2 * dx, y - 2, z - 2 * dz);
                if (stepBeforeLanding.isAir() && !belowStepBefore.isAir()
                        && !belowStepBefore.is(net.minecraft.world.level.block.Blocks.WATER)) {
                    issues.add("Timberbasin BOTTOM LANDING 1-BLOCK LIP at (" + (x - dx) + "," + (y - 1) + "," + (z - dz)
                            + ") above ground (" + (x - 2 * dx) + "," + (y - 2) + "," + (z - 2 * dz) + ") before stair (" + x + "," + y + "," + z + ")");
                }
            }
        }

        assertTrue(issues.isEmpty(), "Timberbasin Hollow stair issues (" + issues.size() + "):\n"
                + String.join("\n", issues.stream().limit(50).toList()));
    }

    @Test
    void auditAllTwentyFourRoundsArenasStairsGoAllTheWayUp() {
        List<String> issues = new ArrayList<>();
        // In RoundsArenaBuilder: SH_STAIR_N=3, SH_STAIR_S=4, SH_STAIR_E=5, SH_STAIR_W=6
        for (RoundsMap map : RoundsMap.values()) {
            RoundsArenaBuilder.Canvas c = RoundsArenaBuilder.buildCanvas(map);
            for (int[] top : c.topStepChecks) {
                int x = top[0], y = top[1], z = top[2], stShape = top[3];
                int dx = (stShape == 5) ? 1 : (stShape == 6 ? -1 : 0);
                int dz = (stShape == 4) ? 1 : (stShape == 3 ? -1 : 0);
                if (c.getShape(x, y, z) != stShape) {
                    issues.add(map.getId() + " topStep NOT A STAIR at (" + x + "," + y + "," + z + ") shape=" + c.getShape(x, y, z));
                }
                int exitFeet = c.getB(x + dx, y + 1, z + dz);
                int exitHead = c.getB(x + dx, y + 2, z + dz);
                if (exitFeet != 0) {
                    issues.add(map.getId() + " TOP STEP STOPS EARLY / BLOCKED EXIT at (" + (x + dx) + "," + (y + 1) + "," + (z + dz)
                            + ") blk=" + exitFeet + " shape=" + c.getShape(x + dx, y + 1, z + dz) + " from topStep(" + x + "," + y + "," + z + ")");
                }
                if (exitHead != 0) {
                    issues.add(map.getId() + " TOP STEP HEAD BLOCKED at (" + (x + dx) + "," + (y + 2) + "," + (z + dz)
                            + ") blk=" + exitHead + " from topStep(" + x + "," + y + "," + z + ")");
                }
            }

            // Scan EVERY bottom stair voxel in the entire map (including manual stairways!)
            for (Map.Entry<Long, Integer> e : c.voxels.entrySet()) {
                int packed = e.getValue();
                int shp = (packed >>> 16) & 0xFFFF;
                if (shp < 3 || shp > 6) continue;
                long key = e.getKey();
                int x = (int) ((key >>> 32) & 0xFFFFL) - 256;
                int y = (int) ((key >>> 16) & 0xFFFFL) - 256;
                int z = (int) (key & 0xFFFFL) - 256;
                int dx = (shp == 5) ? 1 : (shp == 6 ? -1 : 0);
                int dz = (shp == 4) ? 1 : (shp == 3 ? -1 : 0);

                // Ignore purely decorative roof stairs (no headroom or isolated decorative trim with air beneath)
                int head1 = c.getB(x, y + 1, z);
                int head2 = c.getB(x, y + 2, z);
                if (head1 != 0 || head2 != 0) continue; // decorative/roof/trapped — separate check already covers stairClearances

                // Check if this stair is part of a staircase (either previous step down or next step up is also a stair, or in stairClearances)
                int prevShp = c.getShape(x - dx, y - 1, z - dz);
                int nextUpBlk = c.getB(x + dx, y + 1, z + dz);
                int nextUpShp = c.getShape(x + dx, y + 1, z + dz);
                if (prevShp == shp && nextUpBlk != 0 && nextUpShp != shp) {
                    issues.add(map.getId() + " STAIR STOPS EARLY at (" + x + "," + y + "," + z + " shp=" + shp
                            + ") -> hit blk=" + nextUpBlk + " shp=" + nextUpShp + " at (" + (x + dx) + "," + (y + 1) + "," + (z + dz) + ")");
                }
            }
        }
        assertTrue(issues.isEmpty(), "ROUNDS 24-map stair issues (" + issues.size() + "):\n"
                + String.join("\n", issues.stream().limit(60).toList()));
    }

    @Test
    void auditZeroWaterLeaksAndZeroUnsupportedFallingBlocks() {
        List<String> issues = new ArrayList<>();

        // 1. Timberbasin Hollow (Gun Game) — zero sand/gravel over air, zero water over air/falling blocks, dry mine tunnels!
        GunGameArenaBuilder.Blueprint bp = GunGameArenaBuilder.getBlueprint();
        int[][] card = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (Map.Entry<Long, BlockState> e : bp.rawBlocks().entrySet()) {
            long k = e.getKey();
            int x = GunGameArenaBuilder.Blueprint.unpackX(k);
            int y = GunGameArenaBuilder.Blueprint.unpackY(k);
            int z = GunGameArenaBuilder.Blueprint.unpackZ(k);
            BlockState st = e.getValue();

            if (st.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
                BlockState below = bp.get(x, y - 1, z);
                if (below.isAir() || below.is(net.minecraft.world.level.block.Blocks.WATER)) {
                    issues.add("Timberbasin UNSUPPORTED FALLING BLOCK " + st.getBlock() + " at (" + x + "," + y + "," + z + ") over " + below.getBlock());
                }
            }
            if (st.is(net.minecraft.world.level.block.Blocks.WATER)) {
                BlockState floor = bp.get(x, y - 1, z);
                if (floor.isAir() || floor.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
                    issues.add("Timberbasin WATER OVER UNSAFE FLOOR at (" + x + "," + y + "," + z + ") floor=" + floor.getBlock());
                }
                for (int[] d : card) {
                    if (bp.isAir(x + d[0], y, z + d[1])) {
                        issues.add("Timberbasin WATER HORIZONTAL LEAK at (" + (x + d[0]) + "," + y + "," + (z + d[1]) + ")");
                    }
                }
                if (y < 17) {
                    issues.add("Timberbasin WATER INSIDE UNDERGROUND TUNNEL at (" + x + "," + y + "," + z + ")");
                }
            }
        }

        // 2. All 24 ROUNDS arenas — zero unsupported sand/red_sand/gravel!
        for (RoundsMap map : RoundsMap.values()) {
            RoundsArenaBuilder.Canvas c = RoundsArenaBuilder.buildCanvas(map);
            for (Map.Entry<Long, Integer> e : c.voxels.entrySet()) {
                int blk = e.getValue() & 0xFF;
                if (blk == 16 || blk == 137 || blk == 138) { // GRAVEL, SAND, RED_SAND
                    long key = e.getKey();
                    int x = (int) ((key >>> 32) & 0xFFFFL) - 256;
                    int y = (int) ((key >>> 16) & 0xFFFFL) - 256;
                    int z = (int) (key & 0xFFFFL) - 256;
                    if (c.getB(x, y - 1, z) == 0) {
                        issues.add(map.getId() + " UNSUPPORTED FALLING BLOCK blk=" + blk + " at (" + x + "," + y + "," + z + ")");
                    }
                }
            }
        }

        assertTrue(issues.isEmpty(), "Water/Falling-block issues (" + issues.size() + "):\n"
                + String.join("\n", issues.stream().limit(40).toList()));
    }
}
