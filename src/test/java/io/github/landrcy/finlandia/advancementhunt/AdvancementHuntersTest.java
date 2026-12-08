package io.github.landrcy.finlandia.advancementhunt;

import io.github.landrcy.finlandia.TestBootstrap;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdvancementHuntersTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void classifiesDimensionTiersAccurately() {
        assertEquals(AdvancementPool.DIM_OVERWORLD, AdvancementPool.requiredDimensionTier("story/mine_stone"));
        assertEquals(AdvancementPool.DIM_OVERWORLD, AdvancementPool.requiredDimensionTier("husbandry/plant_seed"));
        assertEquals(AdvancementPool.DIM_OVERWORLD, AdvancementPool.requiredDimensionTier("adventure/kill_a_mob"));

        assertEquals(AdvancementPool.DIM_NETHER, AdvancementPool.requiredDimensionTier("story/enter_the_nether"));
        assertEquals(AdvancementPool.DIM_NETHER, AdvancementPool.requiredDimensionTier("nether/find_fortress"));
        assertEquals(AdvancementPool.DIM_NETHER, AdvancementPool.requiredDimensionTier("adventure/spyglass_at_ghast"));

        assertEquals(AdvancementPool.DIM_END, AdvancementPool.requiredDimensionTier("story/enter_the_end"));
        assertEquals(AdvancementPool.DIM_END, AdvancementPool.requiredDimensionTier("end/kill_dragon"));
        assertEquals(AdvancementPool.DIM_END, AdvancementPool.requiredDimensionTier("adventure/spyglass_at_dragon"));
    }

    @Test
    void classifiesDifficultyTiersAndExcludesMarathonGrindsFromNormalPools() {
        int easyTier = AdvancementPool.difficultyTier("story/smelt_iron", AdvancementType.TASK);
        int normalTier = AdvancementPool.difficultyTier("story/mine_diamond", AdvancementType.TASK);
        int challengeTier = AdvancementPool.difficultyTier("adventure/sniper_duel", AdvancementType.CHALLENGE);
        int marathonTier = AdvancementPool.difficultyTier("nether/all_effects", AdvancementType.CHALLENGE);

        assertEquals(AdvancementPool.TIER_EASY, easyTier);
        assertEquals(AdvancementPool.TIER_NORMAL, normalTier);
        assertEquals(AdvancementPool.TIER_CHALLENGE, challengeTier);
        assertEquals(AdvancementPool.TIER_MARATHON, marathonTier);

        assertTrue(AdvancementPool.matchesDifficulty(easyTier, AdvancementDifficultyFilter.EASY));
        assertTrue(AdvancementPool.matchesDifficulty(easyTier, AdvancementDifficultyFilter.NORMAL));
        assertFalse(AdvancementPool.matchesDifficulty(normalTier, AdvancementDifficultyFilter.EASY));
        assertTrue(AdvancementPool.matchesDifficulty(normalTier, AdvancementDifficultyFilter.NORMAL));

        // Marathon grinds must ONLY appear in ALL, never ruining EASY/NORMAL/HARD/CHALLENGE
        assertFalse(AdvancementPool.matchesDifficulty(marathonTier, AdvancementDifficultyFilter.EASY));
        assertFalse(AdvancementPool.matchesDifficulty(marathonTier, AdvancementDifficultyFilter.NORMAL));
        assertFalse(AdvancementPool.matchesDifficulty(marathonTier, AdvancementDifficultyFilter.HARD));
        assertFalse(AdvancementPool.matchesDifficulty(marathonTier, AdvancementDifficultyFilter.CHALLENGE));
        assertTrue(AdvancementPool.matchesDifficulty(marathonTier, AdvancementDifficultyFilter.ALL));
    }

    @Test
    void filterEnumsParseFriendlyAliasesAndCycleCleanly() {
        assertEquals(AdvancementDimensionFilter.OVERWORLD_ONLY, AdvancementDimensionFilter.fromName("ow").orElseThrow());
        assertEquals(AdvancementDimensionFilter.OVERWORLD_AND_NETHER, AdvancementDimensionFilter.fromName("nether").orElseThrow());
        assertEquals(AdvancementDimensionFilter.ALL_DIMENSIONS, AdvancementDimensionFilter.fromName("all").orElseThrow());

        assertEquals(AdvancementDifficultyFilter.EASY, AdvancementDifficultyFilter.fromName("fast").orElseThrow());
        assertEquals(AdvancementDifficultyFilter.CHALLENGE, AdvancementDifficultyFilter.fromName("challenges").orElseThrow());

        assertEquals(AdvancementCategoryFilter.HUSBANDRY, AdvancementCategoryFilter.fromName("animals").orElseThrow());
        assertTrue(AdvancementCategoryFilter.STORY.matchesPath("story/mine_stone"));
        assertFalse(AdvancementCategoryFilter.STORY.matchesPath("nether/find_fortress"));
    }

    @Test
    void customDimensionsRoutePortalsAndAliasToVanillaWithoutTouchingSurvival() {
        assertEquals(FinlandiaWorlds.ADV_NETHER_DIMENSION, FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION, FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.ADV_NETHER_DIMENSION));
        assertEquals(FinlandiaWorlds.ADV_END_DIMENSION, FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION, FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.ADV_END_DIMENSION));

        // Vanilla Survival dimensions MUST return null so vanilla portal behavior stays 100% untouched!
        assertNull(FinlandiaWorlds.getNetherPortalTarget(Level.OVERWORLD));
        assertNull(FinlandiaWorlds.getNetherPortalTarget(Level.NETHER));
        assertNull(FinlandiaWorlds.getEndPortalTarget(Level.OVERWORLD));
        assertNull(FinlandiaWorlds.getEndPortalTarget(Level.END));

        assertEquals(Level.OVERWORLD, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.ADV_OVERWORLD_DIMENSION));
        assertEquals(Level.NETHER, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.ADV_NETHER_DIMENSION));
        assertEquals(Level.END, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.ADV_END_DIMENSION));
    }
}
