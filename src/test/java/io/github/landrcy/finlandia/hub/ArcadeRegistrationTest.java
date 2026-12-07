package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.block.LuckyBlock;
import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcadeRegistrationTest {

    @Test
    void registersBedWarsAndAllTenRealImportedMapsWithoutBeaconators() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();
        Set<String> ids = arcade.getGameIds();

        assertEquals(11, ids.size());
        assertTrue(ids.contains("bedwars"));
        assertTrue(ids.contains("makerswars"));
        assertTrue(ids.contains("arbalist"));
        assertTrue(ids.contains("islandfall"));
        assertTrue(ids.contains("pillars"));
        assertTrue(ids.contains("luckypillars"));
        assertTrue(ids.contains("spleef"));
        assertTrue(ids.contains("elytrarace"));
        assertTrue(ids.contains("mobhide"));
        assertTrue(ids.contains("prophunt"));
        assertTrue(ids.contains("murdermystery"));
        assertFalse(ids.contains("beaconators"));

        // Friendly aliases
        assertEquals("islandfall", arcade.getGame("tntfall").orElseThrow().id());
        assertEquals("pillars", arcade.getGame("pof").orElseThrow().id());
        assertEquals("luckypillars", arcade.getGame("lucky").orElseThrow().id());
        assertEquals("elytrarace", arcade.getGame("elytra").orElseThrow().id());
        assertEquals("mobhide", arcade.getGame("hns").orElseThrow().id());
        assertEquals("prophunt", arcade.getGame("ph").orElseThrow().id());
        assertEquals("murdermystery", arcade.getGame("backstabbed").orElseThrow().id());
    }

    @Test
    void allRealMapSpecsHaveDistinctDimensionsAndTags() {
        assertEquals(10, RealMapSpec.ALL.size());
        long distinctDims = RealMapSpec.ALL.stream().map(s -> s.dimension().identifier()).distinct().count();
        long distinctTags = RealMapSpec.ALL.stream().map(RealMapSpec::playerTag).distinct().count();
        assertEquals(10, distinctDims);
        assertEquals(10, distinctTags);

        for (RealMapSpec spec : RealMapSpec.ALL) {
            assertTrue(spec.minForcedChunkX() <= spec.maxForcedChunkX(), spec.id() + " invalid forced chunk X range");
            assertTrue(spec.minForcedChunkZ() <= spec.maxForcedChunkZ(), spec.id() + " invalid forced chunk Z range");
        }
        assertTrue(RealMapSpec.ARBALIST.hasMapsData());
        assertTrue(RealMapSpec.ISLAND_FALL.hasMapsData());
        assertTrue(RealMapSpec.MOB_HIDE_AND_SEEK.hasMapsData());
        assertTrue(RealMapSpec.MURDER_MYSTERY.hasMapsData());
        assertEquals(12, HubBuilder.getIslandCount());
        assertTrue(LuckyBlock.OUTCOME_COUNT >= 30);
    }
}
