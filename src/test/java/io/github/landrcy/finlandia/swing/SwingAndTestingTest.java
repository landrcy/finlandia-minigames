package io.github.landrcy.finlandia.swing;

import io.github.landrcy.finlandia.TestBootstrap;
import io.github.landrcy.finlandia.testing.TestingGroundsArenaBuilder;
import io.github.landrcy.finlandia.testing.TestingGroundsGame;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingAndTestingTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void swingPendulumRedirectsOutwardVelocityAndReelsTowardAnchor() {
        Vec3 anchor = new Vec3(0.0, 30.0, 0.0);
        Vec3 playerPos = new Vec3(0.0, 15.0, 0.0); // 15 blocks straight below anchor
        double ropeLen = 14.0; // slightly stretched past taut rope

        // Falling straight down -> taut pendulum must eliminate downward velocity and pull up!
        Vec3 nextVel = SwingEngine.solvePendulumStep(playerPos, new Vec3(0.4, -0.8, 0.0), anchor, ropeLen, new Vec3(1, 0, 0), false);
        assertTrue(nextVel.y > -0.2, "Taut rope should arrest downward fall cleanly; got vy=" + nextVel.y);
        assertTrue(nextVel.x > 0.35, "Tangential swing momentum should be preserved; got vx=" + nextVel.x);

        // Reeling in (Shift) must accelerate player cleanly toward the anchor!
        Vec3 reelVel = SwingEngine.solvePendulumStep(playerPos, Vec3.ZERO, anchor, ropeLen, new Vec3(0, 0, 1), true);
        assertTrue(reelVel.y > 0.25, "Reeling should zip player up toward anchor; got vy=" + reelVel.y);
    }

    @Test
    void stiltLegsAndGiraffeNeckComputeSmoothExtraEyeHeight() {
        assertEquals(0.0, SwingEngine.computeExtraEyeHeight(1.0f, 0.0f, 0.0f), 0.0001);
        double maxStilt = SwingEngine.computeExtraEyeHeight(SwingEngine.MAX_LEG_SCALE, 0.0f, 0.0f);
        assertTrue(maxStilt > 4.0 && maxStilt < 4.5, "6.5x legs should lift eyes ~4.125 blocks; got " + maxStilt);
        double neckPeek = SwingEngine.computeExtraEyeHeight(1.0f, 1.0f, 0.0f);
        assertEquals(3.5, neckPeek, 0.01, "Full Giraffe Neck should raise eyes +3.5 blocks");
        double tinyLeg = SwingEngine.computeExtraEyeHeight(SwingEngine.MIN_LEG_SCALE, 0.0f, 0.0f);
        assertTrue(tinyLeg < -0.4, "0.35x stubby legs should lower eye height smoothly");
    }

    @Test
    void swingTestPlazaHasSkyscrapersSwingBeamsStiltHurdlesAndCrawlVent() {
        Map<BlockPos, BlockState> blocks = SwingArenaBuilder.computeBlocks();
        assertTrue(blocks.size() > 15_000, "Swing Test Plaza should be rich and substantial");
        int oy = SwingArenaBuilder.ORIGIN_Y;

        // Spawn floor solid
        assertNotNull(blocks.get(new BlockPos(0, oy, 0)));
        // Central overhead steel swing beam right over spawn
        assertNotNull(blocks.get(new BlockPos(0, oy + 18, 0)));
        // Tall skyscraper tower present at +20..-34 rising to +42
        assertNotNull(blocks.get(new BlockPos(20, oy + 40, -34)));
        // 5-block stilt hurdle at X=-14, Z=11
        assertEquals(Blocks.CONCRETE.white(), blocks.get(new BlockPos(-14, oy + 5, 11)).getBlock());
        // 1-block Tiny-Mode crawl tunnel: air at oy+1, glass ceiling at oy+2
        assertEquals(Blocks.AIR, blocks.get(new BlockPos(15, oy + 1, 0)).getBlock());
        assertEquals(Blocks.GLASS, blocks.get(new BlockPos(15, oy + 2, 0)).getBlock());
    }

    @Test
    void testingGroundsHasAllFiveWingsAndEditableBlastPit() {
        Map<BlockPos, BlockState> blocks = TestingGroundsArenaBuilder.computeBlocks();
        assertTrue(blocks.size() > 25_000, "Testing Grounds should span all 5 zones");
        int oy = TestingGroundsArenaBuilder.ORIGIN_Y;

        // North Wing: 100m Gun Shooting Range floor & shatterable glass pane wall
        assertNotNull(blocks.get(new BlockPos(0, oy, -108)));
        assertEquals(Blocks.GLASS_PANE, blocks.get(new BlockPos(-9, oy + 2, -32)).getBlock());
        // East Wing: Swing Skyscraper + 1-block crawl vent
        assertNotNull(blocks.get(new BlockPos(44, oy + 36, -22)));
        assertEquals(Blocks.AIR, blocks.get(new BlockPos(28, oy + 1, 6)).getBlock());
        assertEquals(Blocks.GLASS, blocks.get(new BlockPos(28, oy + 2, 6)).getBlock());
        // West Wing: Bed Wars Blast Pit defense walls + editable region check
        assertEquals(Blocks.END_STONE, blocks.get(new BlockPos(-28, oy + 2, -2)).getBlock());
        assertTrue(TestingGroundsArenaBuilder.isInBlastPit(new BlockPos(-28, oy + 2, -2)));
        assertFalse(TestingGroundsArenaBuilder.isInBlastPit(new BlockPos(0, oy + 2, 0)));
        // South Wing: Combat Ring pillar
        assertEquals(Blocks.QUARTZ_PILLAR, blocks.get(new BlockPos(7, oy + 2, 27)).getBlock());

        // Zone HUD labels
        assertEquals("GUN RANGE", TestingGroundsGame.resolveZoneLabel(TestingGroundsArenaBuilder.getGunRangeSpawn().add(0, 0, -5)));
        assertEquals("SWING TOWERS", TestingGroundsGame.resolveZoneLabel(TestingGroundsArenaBuilder.getSwingZoneSpawn()));
        assertEquals("BLAST PIT", TestingGroundsGame.resolveZoneLabel(TestingGroundsArenaBuilder.getBlastPitSpawn()));
        assertEquals("COMBAT RING", TestingGroundsGame.resolveZoneLabel(TestingGroundsArenaBuilder.getCombatRingSpawn()));
        assertEquals("CENTER PLAZA", TestingGroundsGame.resolveZoneLabel(TestingGroundsArenaBuilder.getCenterSpawn()));
    }

    @Test
    void swingHasAllNineBodyFormsSpeedboatCanalAndCleanSyncCodec() {
        assertEquals(9, SwingBodyForm.values().length, "Swing should expose 9 body forms (Normal + Tank, Finger Gun, Boat, Ball, Wings, Helicopter, Spring Coil, Drill)");
        assertEquals(SwingBodyForm.TANK, SwingBodyForm.NONE.next());
        assertEquals(SwingBodyForm.NONE, SwingBodyForm.DRILL.next());

        // Speedboat Water Canal present in West Lagoon
        Map<BlockPos, BlockState> blocks = SwingArenaBuilder.computeBlocks();
        assertEquals(Blocks.WATER, blocks.get(new BlockPos(-26, SwingArenaBuilder.ORIGIN_Y, 0)).getBlock(),
                "Swing Test Plaza should include the Speedboat Water Canal for testing Auto-Boat Form");

        // SwingStateSyncPayload round-trip with Body Form + Swarm Dissolve + Spring Charge
        var pm = new io.github.landrcy.finlandia.network.SwingStateSyncPayload.PlayerMorph(
                42, true, 1, 2, 3, false, 0, 0, 0, false, true, 0, 0, 0,
                1.5f, 0.2f, 0.0f, 0.0f, 0.0f, 0.0f,
                SwingBodyForm.TANK.ordinal(), 1.0f, 3.14f, 0.5f, 0.75f
        );
        var payload = new io.github.landrcy.finlandia.network.SwingStateSyncPayload(true, java.util.List.of(pm));
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), null);
        io.github.landrcy.finlandia.network.SwingStateSyncPayload.CODEC.encode(buf, payload);
        var decoded = io.github.landrcy.finlandia.network.SwingStateSyncPayload.CODEC.decode(buf);
        assertEquals(0, buf.readableBytes());
        assertTrue(decoded.swingEnabled());
        assertEquals(1, decoded.players().size());
        assertEquals(SwingBodyForm.TANK.ordinal(), decoded.players().get(0).bodyForm());
        assertEquals(0.5f, decoded.players().get(0).swarmDissolve(), 1e-5f);
        assertEquals(0.75f, decoded.players().get(0).springCharge(), 1e-5f);
        buf.release();

        // Swarm friendly-fire tagging invariants
        java.util.UUID ownerId = java.util.UUID.randomUUID();
        String tag = SwingSwarmManager.ownerTag(ownerId);
        assertTrue(tag.startsWith(SwingSwarmManager.TAG_OWNER_PREFIX));
        assertTrue(tag.endsWith(ownerId.toString()));
        assertFalse(SwingSwarmManager.isFriendlySwarmDamage(null, null));
        assertFalse(SwingSwarmManager.shouldProjectileIgnore(null, null));
    }
}
