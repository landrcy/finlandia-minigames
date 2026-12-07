package io.github.landrcy.finlandia.bedwars;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedWarsProgressionTest {

    @Test
    void armorNeverDowngradesAndToolsDowngradeOneTierOnDeath() {
        BedWarsPlayerState state = new BedWarsPlayerState(UUID.randomUUID(), BedWarsTeamColor.BLUE);
        state.setArmorTier(BedWarsPlayerState.ARMOR_IRON);
        state.setArmorTier(BedWarsPlayerState.ARMOR_CHAINMAIL); // must not downgrade
        assertEquals(BedWarsPlayerState.ARMOR_IRON, state.getArmorTier());

        state.setPickaxeTier(4);
        state.setAxeTier(1);
        state.downgradeToolsOnDeath();
        assertEquals(3, state.getPickaxeTier());
        assertEquals(1, state.getAxeTier()); // stays at minimum tier 1 once owned
    }

    @Test
    void trapQueueScalesDiamondCostAndCapsAtThreeTraps() {
        BedWarsTeamState team = new BedWarsTeamState(BedWarsTeamColor.GREEN);
        assertEquals(1, team.getNextTrapCost());
        assertTrue(team.queueTrap(BedWarsTeamState.TrapType.ITS_A_TRAP));
        assertEquals(2, team.getNextTrapCost());
        assertTrue(team.queueTrap(BedWarsTeamState.TrapType.ALARM));
        assertEquals(4, team.getNextTrapCost());
        assertTrue(team.queueTrap(BedWarsTeamState.TrapType.MINER_FATIGUE));
        assertEquals(-1, team.getNextTrapCost());
        assertFalse(team.queueTrap(BedWarsTeamState.TrapType.COUNTER_OFFENSIVE));

        assertEquals(BedWarsTeamState.TrapType.ITS_A_TRAP, team.pollTrap());
        assertEquals(4, team.getNextTrapCost());
    }
}
