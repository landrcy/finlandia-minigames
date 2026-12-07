package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcadeRegistrationTest {

    @Test
    void registersBedWarsAndSixAuthenticRealImportedMaps() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();
        Set<String> ids = arcade.getGameIds();

        assertEquals(7, ids.size());
        assertTrue(ids.contains("bedwars"));
        assertTrue(ids.contains("makerswars"));
        assertTrue(ids.contains("arbalist"));
        assertTrue(ids.contains("islandfall"));
        assertTrue(ids.contains("pillars"));
        assertTrue(ids.contains("spleef"));
        assertTrue(ids.contains("elytrarace"));

        // Removed games must not be registered
        assertFalse(ids.contains("beaconators"));
        assertFalse(ids.contains("luckypillars"));
        assertFalse(ids.contains("mobhide"));
        assertFalse(ids.contains("prophunt"));
        assertFalse(ids.contains("murdermystery"));

        // Friendly aliases
        assertEquals("islandfall", arcade.getGame("tntfall").orElseThrow().id());
        assertEquals("pillars", arcade.getGame("pof").orElseThrow().id());
        assertEquals("spleef", arcade.getGame("ultimatespleef").orElseThrow().id());
        assertEquals("elytrarace", arcade.getGame("elytra").orElseThrow().id());
    }

    @Test
    void allRealMapSpecsHaveDistinctDimensionsAndTagsAndMegaHubHasEightIslands() {
        assertEquals(5, RealMapSpec.ALL.size());
        long distinctDims = RealMapSpec.ALL.stream().map(s -> s.dimension().identifier()).distinct().count();
        long distinctTags = RealMapSpec.ALL.stream().map(RealMapSpec::playerTag).distinct().count();
        assertEquals(5, distinctDims);
        assertEquals(5, distinctTags);

        for (RealMapSpec spec : RealMapSpec.ALL) {
            assertTrue(spec.minForcedChunkX() <= spec.maxForcedChunkX(), spec.id() + " invalid forced chunk X range");
            assertTrue(spec.minForcedChunkZ() <= spec.maxForcedChunkZ(), spec.id() + " invalid forced chunk Z range");
        }
        assertTrue(RealMapSpec.ARBALIST.hasMapsData());
        assertTrue(RealMapSpec.ISLAND_FALL.hasMapsData());
        assertEquals(8, HubBuilder.getIslandCount());
        assertTrue(HubBuilder.MAIN_RADIUS >= 24, "Main Sky Hub island should be spacious (r >= 24)");
        assertTrue(HubBuilder.SATELLITE_RADIUS >= 16, "Game islands should be much bigger (r >= 16)");
    }
}
