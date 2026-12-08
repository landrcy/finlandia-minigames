package io.github.landrcy.finlandia.manhunt;

import io.github.landrcy.finlandia.TestBootstrap;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManhuntTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void roleEnumParsesAliasesAndCycles() {
        assertEquals(ManhuntRole.RUNNER, ManhuntRole.fromName("speedrunner").orElseThrow());
        assertEquals(ManhuntRole.HUNTER, ManhuntRole.fromName("chaser").orElseThrow());
        assertEquals(ManhuntRole.AUTO, ManhuntRole.fromName("random").orElseThrow());
        assertEquals(ManhuntRole.RUNNER, ManhuntRole.AUTO.next());
        assertEquals(ManhuntRole.HUNTER, ManhuntRole.RUNNER.next());
        assertEquals(ManhuntRole.AUTO, ManhuntRole.HUNTER.next());
    }

    @Test
    void trackingCompassIsTaggedDistinctFromPlainCompass() {
        ItemStack tracker = ManhuntCompass.createTrackingCompass();
        ItemStack plain = new ItemStack(Items.COMPASS);

        assertTrue(ManhuntCompass.isTrackingCompass(tracker));
        assertFalse(ManhuntCompass.isTrackingCompass(plain));
        assertFalse(ManhuntCompass.isTrackingCompass(ItemStack.EMPTY));
    }

    @Test
    void headStartClampsSafelyAndPortalsIsolateManhuntDimensions() {
        ManhuntGame game = new ManhuntGame(new PlayerStateStore());
        assertEquals(30, game.getHeadStartSeconds());
        game.setHeadStartSeconds(-50, null, null);
        assertEquals(0, game.getHeadStartSeconds());
        game.setHeadStartSeconds(999, null, null);
        assertEquals(300, game.getHeadStartSeconds());
        game.setHeadStartSeconds(45, null, null);
        assertEquals(45, game.getHeadStartSeconds());

        assertEquals(FinlandiaWorlds.MANHUNT_NETHER_DIMENSION, FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION, FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.MANHUNT_NETHER_DIMENSION));
        assertEquals(FinlandiaWorlds.MANHUNT_END_DIMENSION, FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION, FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.MANHUNT_END_DIMENSION));
        assertEquals(Level.OVERWORLD, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.MANHUNT_OVERWORLD_DIMENSION));
        assertEquals(Level.NETHER, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.MANHUNT_NETHER_DIMENSION));
        assertEquals(Level.END, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.MANHUNT_END_DIMENSION));
    }
}
