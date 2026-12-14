package io.github.landrcy.finlandia.hub;

import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcadeRegistrationTest {

    @Test
    void registersElevenActiveMinigamesAndExcludesRemovedGames() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();
        Set<String> ids = arcade.getGameIds();

        assertEquals(16, ids.size());
        assertTrue(ids.contains("bedwars"));
        assertTrue(ids.contains("makerswars"));
        assertTrue(ids.contains("pillars"));
        assertTrue(ids.contains("skywars"));
        assertTrue(ids.contains("arbalist"));
        assertTrue(ids.contains("ffa"));
        assertTrue(ids.contains("pit"));
        assertTrue(ids.contains("advancementhunters"));
        assertTrue(ids.contains("manhunt"));
        assertTrue(ids.contains("tntfall"));
        assertTrue(ids.contains("rounds"));
        assertTrue(ids.contains("kitevolution"));
        assertTrue(ids.contains("gungame"));
        assertTrue(ids.contains("swing"));
        assertTrue(ids.contains("testing"));
        assertTrue(ids.contains("letterwipe"));

        // Removed / vaulted games must not be registered in active rotation
        assertFalse(ids.contains("classtrees"));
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
        assertEquals("pit", arcade.getGame("thepit").orElseThrow().id());
        assertEquals("pit", arcade.getGame("the_pit").orElseThrow().id());
        assertEquals("pit", arcade.getGame("gladiator").orElseThrow().id());
        assertEquals("advancementhunters", arcade.getGame("ah").orElseThrow().id());
        assertEquals("advancementhunters", arcade.getGame("adv").orElseThrow().id());
        assertEquals("advancementhunters", arcade.getGame("advancement").orElseThrow().id());
        assertEquals("manhunt", arcade.getGame("mh").orElseThrow().id());
        assertEquals("manhunt", arcade.getGame("speedrun").orElseThrow().id());
        assertEquals("manhunt", arcade.getGame("hunt").orElseThrow().id());
        assertEquals("tntfall", arcade.getGame("tnt").orElseThrow().id());
        assertEquals("tntfall", arcade.getGame("tnt_fall").orElseThrow().id());
        assertEquals("tntfall", arcade.getGame("tf").orElseThrow().id());
        assertEquals("tntfall", arcade.getGame("boom").orElseThrow().id());
        assertEquals("rounds", arcade.getGame("round").orElseThrow().id());
        assertEquals("rounds", arcade.getGame("1v1").orElseThrow().id());
        assertEquals("rounds", arcade.getGame("roguelike").orElseThrow().id());
        assertEquals("rounds", arcade.getGame("cards").orElseThrow().id());
        assertEquals("gungame", arcade.getGame("gg").orElseThrow().id());
        assertEquals("gungame", arcade.getGame("gun").orElseThrow().id());
        assertEquals("gungame", arcade.getGame("pistol").orElseThrow().id());
        assertEquals("gungame", arcade.getGame("sa35").orElseThrow().id());
        assertEquals("swing", arcade.getGame("spiderman").orElseThrow().id());
        assertEquals("swing", arcade.getGame("elastic").orElseThrow().id());
        assertEquals("swing", arcade.getGame("stilts").orElseThrow().id());
        assertEquals("testing", arcade.getGame("test").orElseThrow().id());
        assertEquals("testing", arcade.getGame("range").orElseThrow().id());
        assertEquals("testing", arcade.getGame("sandbox").orElseThrow().id());
        assertEquals("letterwipe", arcade.getGame("lw").orElseThrow().id());
        assertEquals("letterwipe", arcade.getGame("wipe").orElseThrow().id());
        assertEquals("letterwipe", arcade.getGame("letter_wipe").orElseThrow().id());
    }

    @Test
    void activeRealMapSpecsAreValidAndHubHasTenDecagonalIslands() {
        assertEquals(2, RealMapSpec.ALL.size());
        assertEquals("makerswars", RealMapSpec.ALL.get(0).id());
        assertEquals("arbalist", RealMapSpec.ALL.get(1).id());

        for (RealMapSpec spec : RealMapSpec.ALL) {
            assertTrue(spec.minForcedChunkX() <= spec.maxForcedChunkX(), spec.id() + " invalid forced chunk X range");
            assertTrue(spec.minForcedChunkZ() <= spec.maxForcedChunkZ(), spec.id() + " invalid forced chunk Z range");
        }
        assertEquals(10, HubBuilder.getIslandCount());
        assertEquals(37, HubBuilder.MAIN_RADIUS, "Alpine Sakura Sky Hub center island should be r=37");
        assertEquals(17, HubBuilder.SATELLITE_RADIUS, "Satellite realm islands should be r=17");
        assertEquals(88, HubBuilder.SATELLITE_DIST, "10 decagonal satellite realms should sit cleanly at d=88 around the r=37 center");
        assertEquals(100, AlpineSakuraHubCenter.hubHeight(
                AlpineSakuraHubCenter.SPAWN_OFFSET_X, AlpineSakuraHubCenter.SPAWN_OFFSET_Z, 100),
                "Spawn Compass Plaza should flatten cleanly to baseY");
        assertTrue(AlpineSakuraHubCenter.hubHeight(
                AlpineSakuraHubCenter.TREE_OFFSET_X, AlpineSakuraHubCenter.TREE_OFFSET_Z, 100) >= 104,
                "Northern Sakura Ridge should rise organically above baseY");
        for (String id : java.util.List.of("arbalist", "bedwars", "skywars", "pillars", "makerswars", "ffa", "pit", "advancementhunters", "manhunt")) {
            assertTrue(OuterIslandsBuilder.supports(id), "OuterIslandsBuilder should build redesigned island for " + id);
        }
        assertFalse(OuterIslandsBuilder.supports(HubBuilder.TARGET_SURVIVAL), "Survival Overworld keeps its bespoke farmhouse island");
        assertFalse(OuterIslandsBuilder.supports("tntfall"), "TNT Fall does not have an outer island yet");
        assertEquals(0, OuterIslandsBuilder.cardinalRotation(0.31, -0.95), "18 deg NNE faces South (+Z)");
        assertEquals(1, OuterIslandsBuilder.cardinalRotation(1.0, 0.0), "90 deg East faces West (-X)");
        assertEquals(2, OuterIslandsBuilder.cardinalRotation(0.31, 0.95), "162 deg SSE faces North (-Z)");
        assertEquals(3, OuterIslandsBuilder.cardinalRotation(-1.0, 0.0), "270 deg West faces East (+X)");
    }
}
