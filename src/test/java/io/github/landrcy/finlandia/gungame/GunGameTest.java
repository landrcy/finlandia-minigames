package io.github.landrcy.finlandia.gungame;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Timberbasin Hollow geometry, all 10 custom 3D Gun Game weapons (6 ranged + 4 melee),
 * refined realistic pistol first-person scales, and all 16 bespoke Ogg Vorbis weapon audio files.
 */
class GunGameTest {

    @Test
    void timberbasinHollowHasEightClearSpawnsZeroWaterLeaksAndZeroLaunchPads() {
        GunGameArenaBuilder.Blueprint bp = GunGameArenaBuilder.getBlueprint();
        assertTrue(bp.rawBlocks().size() > 30_000, "Timberbasin Hollow should generate a full 75x75 circular valley");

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

        int[][] mouths = {{0, -16}, {0, 16}, {-16, 9}, {16, -9}};
        for (int[] m : mouths) {
            for (int y = 20; y <= 22; y++) {
                assertTrue(bp.isAir(m[0], y, m[1]),
                        "Mine mouth at (" + m[0] + "," + m[1] + ") must be unobstructed at y=" + y);
            }
        }

        assertFalse(bp.isAir(0, 24, -7), "Watchtower lookout deck must exist at (0,24,-7)");
        assertTrue(bp.isAir(0, 25, -7) && bp.isAir(0, 26, -7), "Watchtower deck must be walkable");
        assertFalse(bp.isAir(0, 20, 0), "Central mossy stone bridge must exist at (0,20,0)");
        assertTrue(bp.isAir(0, 21, 0) && bp.isAir(0, 22, 0), "Central bridge deck must be walkable");
    }

    @Test
    void allTenWeaponsHaveDistinctBalancedStatsAndValidAssetsAndAllSixteenOggSounds() throws Exception {
        assertEquals(15, Sa35PistolItem.MAX_AMMO);
        assertEquals(7, DesertEagleItem.MAX_AMMO);
        assertEquals(30, M16A2RifleItem.MAX_AMMO);
        assertEquals(5, BarrettM82A1Item.MAX_AMMO);
        assertEquals(4, RailgunItem.MAX_AMMO);
        assertEquals(12, CompoundBowItem.MAX_AMMO);

        assertTrue(DesertEagleItem.BODY_DAMAGE > Sa35PistolItem.BODY_DAMAGE);
        assertTrue(BarrettM82A1Item.HEADSHOT_DAMAGE >= 20.0f);
        assertTrue(RailgunItem.HEADSHOT_DAMAGE >= 20.0f);
        assertTrue(M16A2RifleItem.FIRE_COOLDOWN_TICKS < Sa35PistolItem.FIRE_COOLDOWN_TICKS);
        assertTrue(FinlandiaMeleeWeaponItem.Style.GRAVITY_HAMMER.attackDamage > FinlandiaMeleeWeaponItem.Style.KATANA.attackDamage);

        ClassLoader cl = GunGameTest.class.getClassLoader();
        List<String> allTen = List.of(
                "sa35_pistol", "desert_eagle_429", "m16a2_rifle", "barrett_m82a1",
                "railgun", "compound_bow",
                "katana", "plasma_sword", "greatsword", "gravity_hammer"
        );
        for (String wid : allTen) {
            assertNotNull(cl.getResource("assets/finlandia/items/" + wid + ".json"), "Missing item JSON for " + wid);
            assertNotNull(cl.getResource("assets/finlandia/models/item/" + wid + ".json"), "Missing model JSON for " + wid);
            assertNotNull(cl.getResource("assets/finlandia/textures/item/" + wid + ".png"), "Missing texture PNG for " + wid);
        }

        // Verify SA-35 pistol scale was trimmed down from oversized 0.56 to sleek 0.38!
        try (InputStream is = cl.getResourceAsStream("assets/finlandia/models/item/sa35_pistol.json")) {
            assertNotNull(is);
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(json.contains("0.38"), "SA-35 pistol firstperson scale should be refined to 0.38");
        }

        assertNotNull(cl.getResource("assets/finlandia/sounds.json"), "Missing assets/finlandia/sounds.json");
        for (String snd : List.of(
                "sa35_fire", "sa35_reload",
                "deagle_fire", "deagle_reload",
                "m16a2_fire", "m16a2_reload",
                "barrett_fire", "barrett_reload",
                "railgun_fire", "railgun_reload",
                "compound_bow_fire", "compound_bow_reload",
                "katana_slash", "plasma_sword_slash",
                "greatsword_cleave", "gravity_hammer_slam",
                "bullet_ricochet", "bullet_hit_flesh",
                "bullet_impact_stone", "bullet_impact_wood"
        )) {
            try (InputStream is = cl.getResourceAsStream("assets/finlandia/sounds/gun/" + snd + ".ogg")) {
                assertNotNull(is, "Missing real recorded OGG sound: " + snd + ".ogg");
                byte[] hdr = is.readNBytes(4);
                assertEquals(4, hdr.length);
                assertEquals('O', hdr[0], snd + ".ogg must have OggS magic header");
                assertEquals('g', hdr[1]);
                assertEquals('g', hdr[2]);
                assertEquals('S', hdr[3]);
            }
        }

        // Verify all 6 physical bullet styles have unique speeds/traits
        assertTrue(FinlandiaBulletEntity.BulletStyle.RAILGUN_SLUG.empChain);
        assertEquals(0.0, FinlandiaBulletEntity.BulletStyle.RAILGUN_SLUG.gravity, 1e-6);
        assertTrue(FinlandiaBulletEntity.BulletStyle.SNIPER_50BMG.maxPierces >= 2);
        assertTrue(FinlandiaBulletEntity.BulletStyle.MAGNUM_429.shattersGlass);
        assertTrue(FinlandiaBulletEntity.BulletStyle.CARBON_ARROW.sticksInBlock);
        assertTrue(FinlandiaBulletEntity.BulletStyle.RAILGUN_SLUG.baseSpeed > FinlandiaBulletEntity.BulletStyle.BULLET_9MM.baseSpeed);
    }
}
