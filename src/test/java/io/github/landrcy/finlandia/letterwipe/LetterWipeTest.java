package io.github.landrcy.finlandia.letterwipe;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LetterWipeTest {

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void blockNamesResolveFirstLetterAccurately() {
        assertEquals('S', LetterWipeBlockNames.firstLetter(Blocks.STONE));
        assertTrue(LetterWipeBlockNames.startsWith(Blocks.STONE, 'S'));
        assertFalse(LetterWipeBlockNames.startsWith(Blocks.STONE, 'G'));

        assertEquals('G', LetterWipeBlockNames.firstLetter(Blocks.GRASS_BLOCK));
        assertEquals('D', LetterWipeBlockNames.firstLetter(Blocks.DIRT));
        assertEquals('D', LetterWipeBlockNames.firstLetter(Blocks.DIAMOND_ORE));
        assertEquals('O', LetterWipeBlockNames.firstLetter(Blocks.OAK_LOG));
        assertEquals('B', LetterWipeBlockNames.firstLetter(Blocks.BEDROCK));

        assertTrue(LetterWipeBlockNames.countStartingWith('S') > 20, "Many blocks should start with S");
        assertTrue(LetterWipeBlockNames.countStartingWith('B') > 20, "Many blocks should start with B");
    }

    @Test
    void letterWipeDimensionRoutingAndAliasingIsIsolated() {
        assertTrue(FinlandiaWorlds.isLetterWipeDimension(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION));
        assertTrue(FinlandiaWorlds.isLetterWipeDimension(FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION));
        assertTrue(FinlandiaWorlds.isLetterWipeDimension(FinlandiaWorlds.LETTERWIPE_END_DIMENSION));

        assertEquals(FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION,
                FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION,
                FinlandiaWorlds.getNetherPortalTarget(FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION));
        assertEquals(FinlandiaWorlds.LETTERWIPE_END_DIMENSION,
                FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION));
        assertEquals(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION,
                FinlandiaWorlds.getEndPortalTarget(FinlandiaWorlds.LETTERWIPE_END_DIMENSION));

        assertEquals(Level.OVERWORLD, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.LETTERWIPE_OVERWORLD_DIMENSION));
        assertEquals(Level.NETHER, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.LETTERWIPE_NETHER_DIMENSION));
        assertEquals(Level.END, FinlandiaWorlds.aliasToVanillaDimension(FinlandiaWorlds.LETTERWIPE_END_DIMENSION));
    }
}
