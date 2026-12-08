package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcadeRegistrationTest {

    @Test
    void registersSixActiveMinigamesAndExcludesRemovedGames() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();
        Set<String> ids = arcade.getGameIds();

        assertEquals(6, ids.size());
        assertTrue(ids.contains("bedwars"));
        assertTrue(ids.contains("makerswars"));
        assertTrue(ids.contains("pillars"));
        assertTrue(ids.contains("skywars"));
        assertTrue(ids.contains("arbalist"));
        assertTrue(ids.contains("ffa"));

        // Removed games must not be registered in active rotation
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
        assertEquals("arbalist", arcade.getGame("arb").orElseThrow().id());
        assertEquals("arbalist", arcade.getGame("dungeon").orElseThrow().id());
        assertEquals("arbalist", arcade.getGame("dungeonofthearbalist").orElseThrow().id());
        assertEquals("ffa", arcade.getGame("freeforall").orElseThrow().id());
        assertEquals("ffa", arcade.getGame("free_for_all").orElseThrow().id());
        assertEquals("ffa", arcade.getGame("kitpvp").orElseThrow().id());
        assertEquals("ffa", arcade.getGame("kit").orElseThrow().id());
    }

    @Test
    void activeRealMapSpecsAreValidAndHubHasSevenHeptagonalMegaIslands() {
        assertEquals(2, RealMapSpec.ALL.size());
        assertEquals("makerswars", RealMapSpec.ALL.get(0).id());
        assertEquals("arbalist", RealMapSpec.ALL.get(1).id());

        for (RealMapSpec spec : RealMapSpec.ALL) {
            assertTrue(spec.minForcedChunkX() <= spec.maxForcedChunkX(), spec.id() + " invalid forced chunk X range");
            assertTrue(spec.minForcedChunkZ() <= spec.maxForcedChunkZ(), spec.id() + " invalid forced chunk Z range");
        }
        assertEquals(7, HubBuilder.getIslandCount());
        assertTrue(HubBuilder.MAIN_RADIUS >= 24, "Main Sky Hub island should be spacious (r >= 24)");
        assertTrue(HubBuilder.SATELLITE_RADIUS >= 16, "Game islands should be much bigger (r >= 16)");
    }
}
