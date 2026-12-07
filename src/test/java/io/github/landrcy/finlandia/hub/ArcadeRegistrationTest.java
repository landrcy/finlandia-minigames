package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcadeRegistrationTest {

    @Test
    void registersFourActiveMinigamesAndExcludesRemovedAndVaultedGames() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();
        Set<String> ids = arcade.getGameIds();

        assertEquals(4, ids.size());
        assertTrue(ids.contains("bedwars"));
        assertTrue(ids.contains("makerswars"));
        assertTrue(ids.contains("pillars"));
        assertTrue(ids.contains("skywars"));

        // Removed & vaulted games must not be registered in active rotation
        assertFalse(ids.contains("arbalist")); // Vaulted!
        assertFalse(ids.contains("islandfall"));
        assertFalse(ids.contains("spleef"));
        assertFalse(ids.contains("elytrarace"));
        assertFalse(ids.contains("beaconators"));
        assertFalse(ids.contains("luckypillars"));
        assertFalse(ids.contains("mobhide"));
        assertFalse(ids.contains("prophunt"));
        assertFalse(ids.contains("murdermystery"));

        // Friendly aliases
        assertEquals("bedwars", arcade.getGame("bw").orElseThrow().id());
        assertEquals("makerswars", arcade.getGame("mw").orElseThrow().id());
        assertEquals("pillars", arcade.getGame("pof").orElseThrow().id());
        assertEquals("skywars", arcade.getGame("sw").orElseThrow().id());
        assertEquals("skywars", arcade.getGame("sky_wars").orElseThrow().id());
    }

    @Test
    void activeRealMapSpecsAreValidAndHubHasFivePentagonalMegaIslands() {
        assertEquals(1, RealMapSpec.ALL.size());
        assertEquals("makerswars", RealMapSpec.ALL.get(0).id());
        // Arbalist spec remains preserved for future unvaulting
        assertEquals("arbalist", RealMapSpec.ARBALIST.id());

        for (RealMapSpec spec : RealMapSpec.ALL) {
            assertTrue(spec.minForcedChunkX() <= spec.maxForcedChunkX(), spec.id() + " invalid forced chunk X range");
            assertTrue(spec.minForcedChunkZ() <= spec.maxForcedChunkZ(), spec.id() + " invalid forced chunk Z range");
        }
        assertEquals(5, HubBuilder.getIslandCount());
        assertTrue(HubBuilder.MAIN_RADIUS >= 24, "Main Sky Hub island should be spacious (r >= 24)");
        assertTrue(HubBuilder.SATELLITE_RADIUS >= 16, "Game islands should be much bigger (r >= 16)");
    }
}
