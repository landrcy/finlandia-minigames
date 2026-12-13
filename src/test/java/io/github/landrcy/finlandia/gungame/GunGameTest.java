package io.github.landrcy.finlandia.gungame;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Timberbasin Hollow geometry (0 water leaks, 8 clear FFA spawns, unobstructed mine tunnels,
 * persistent leaves, 0 slime launch pads) and SA-35 Hi-Power 9mm pistol specifications.
 */
class GunGameTest {

    @Test
    void timberbasinHollowHasEightClearSpawnsZeroWaterLeaksAndZeroLaunchPads() {
        GunGameArenaBuilder.Blueprint bp = GunGameArenaBuilder.getBlueprint();
        assertTrue(bp.rawBlocks().size() > 30_000, "Timberbasin Hollow should generate a full 75x75 circular valley");

        // 1. All 8 FFA spawns present, solid emerald pad + 3 blocks air headroom!
        List<GunGameArenaBuilder.SpawnPoint> spawns = bp.spawns();
        assertEquals(8, spawns.size(), "Timberbasin Hollow must have exactly 8 FFA spawns");
        for (GunGameArenaBuilder.SpawnPoint sp : spawns) {
            assertTrue(bp.get(sp.localX(), sp.localY(), sp.localZ()).is(Blocks.EMERALD_BLOCK),
                    sp.label() + " pad center must be emerald");
            for (int dy = 1; dy <= 3; dy++) {
                assertTrue(bp.isAir(sp.localX(), sp.localY() + dy, sp.localZ()),
                        sp.label() + " must have clear headroom at dy=" + dy);
            }
        }

        // 2. Zero water leaks (every water block has solid bed beneath & solid/water on all 4 horizontal sides)
        //    AND zero slime launch pads AND all leaves are persistent!
        int waterCount = 0;
        int leafCount = 0;
        int[][] card = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (Map.Entry<Long, BlockState> e : bp.rawBlocks().entrySet()) {
            long k = e.getKey();
            int x = GunGameArenaBuilder.Blueprint.unpackX(k);
            int y = GunGameArenaBuilder.Blueprint.unpackY(k);
            int z = GunGameArenaBuilder.Blueprint.unpackZ(k);
            BlockState st = e.getValue();

            assertFalse(st.is(Blocks.SLIME_BLOCK), "Gun Game map must have zero slime launch pads");

            if (st.is(Blocks.WATER)) {
                waterCount++;
                assertFalse(bp.isAir(x, y - 1, z), "Water leak below at (" + x + "," + y + "," + z + ")");
                for (int[] d : card) {
                    assertFalse(bp.isAir(x + d[0], y, z + d[1]),
                            "Water horizontal leak at (" + (x + d[0]) + "," + y + "," + (z + d[1]) + ")");
                }
            }

            if (st.getBlock() instanceof LeavesBlock) {
                leafCount++;
                assertTrue(st.getValue(LeavesBlock.PERSISTENT),
                        "All foliage leaves must be persistent to prevent decay");
            }
        }
        assertTrue(waterCount > 100, "Shallow mountain brook must contain water blocks");
        assertTrue(leafCount > 200, "Timberbasin Hollow must include alpine pines & oaks");

        // 3. All 4 underground mine-cavern entrances have 3-block headroom at mouth (Y=20..22)
        int[][] mouths = {{0, -16}, {0, 16}, {-16, 9}, {16, -9}};
        for (int[] m : mouths) {
            for (int y = 20; y <= 22; y++) {
                assertTrue(bp.isAir(m[0], y, m[1]),
                        "Mine mouth at (" + m[0] + "," + m[1] + ") must be unobstructed at y=" + y);
            }
        }

        // 4. Watchtower deck (Y=24) & central bridge (Y=20) exist and are clear
        assertFalse(bp.isAir(0, 24, -7), "Watchtower lookout deck must exist at (0,24,-7)");
        assertTrue(bp.isAir(0, 25, -7) && bp.isAir(0, 26, -7), "Watchtower deck must be walkable");
        assertFalse(bp.isAir(0, 20, 0), "Central mossy stone bridge must exist at (0,20,0)");
        assertTrue(bp.isAir(0, 21, 0) && bp.isAir(0, 22, 0), "Central bridge deck must be walkable");
    }

    @Test
    void sa35PistolStatsAndGunGameDefaultsAreBalanced() {
        assertEquals(15, Sa35PistolItem.MAX_AMMO);
        assertEquals(64.0, Sa35PistolItem.RANGE);
        assertEquals(4, Sa35PistolItem.FIRE_COOLDOWN_TICKS);
        assertEquals(26, Sa35PistolItem.RELOAD_COOLDOWN_TICKS);
        assertEquals(6.0f, Sa35PistolItem.BODY_DAMAGE);
        assertEquals(10.0f, Sa35PistolItem.HEADSHOT_DAMAGE);
        assertTrue(Sa35PistolItem.HEADSHOT_DAMAGE > Sa35PistolItem.BODY_DAMAGE,
                "Headshots must deal higher damage than body shots");
    }
}
