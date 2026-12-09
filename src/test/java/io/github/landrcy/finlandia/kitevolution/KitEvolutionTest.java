package io.github.landrcy.finlandia.kitevolution;

import io.github.landrcy.finlandia.TestBootstrap;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KitEvolutionTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void defaultBaseKitHasFullLeatherStoneSwordAndStoneAxe() {
        KitEvolutionGame game = new KitEvolutionGame(new PlayerStateStore());
        ItemStack[] kit = game.getSharedKitCopy();
        assertEquals(41, kit.length);
        assertTrue(kit[0].is(Items.STONE_SWORD), "Slot 0 must be Stone Sword");
        assertTrue(kit[1].is(Items.STONE_AXE), "Slot 1 must be Stone Axe");
        assertTrue(kit[36].is(Items.LEATHER_BOOTS), "Slot 36 must be Leather Boots");
        assertTrue(kit[37].is(Items.LEATHER_LEGGINGS), "Slot 37 must be Leather Leggings");
        assertTrue(kit[38].is(Items.LEATHER_CHESTPLATE), "Slot 38 must be Leather Chestplate");
        assertTrue(kit[39].is(Items.LEATHER_HELMET), "Slot 39 must be Leather Helmet");
        assertTrue(kit[40].isEmpty(), "Offhand starts empty");
        for (int i = 2; i < 36; i++) {
            assertTrue(kit[i].isEmpty(), "Extra inventory slots start empty");
        }
        assertEquals(0, game.getEvolutionCount());
    }

    @Test
    void ringSpawnsSitOnStoneBaseplateAndFaceCenter() {
        for (int n = 1; n <= 8; n++) {
            for (int i = 0; i < n; i++) {
                Vec3 pos = KitEvolutionArenaBuilder.getRingSpawn(i, n);
                assertEquals(KitEvolutionArenaBuilder.BASE_Y + 1.0, pos.y, 1e-6);
                double dist = Math.hypot(pos.x - 0.5, pos.z - 0.5);
                assertEquals(KitEvolutionArenaBuilder.SPAWN_RING_RADIUS, dist, 1e-4);
                assertTrue(Math.abs(pos.x) < KitEvolutionArenaBuilder.HALF_SIZE);
                assertTrue(Math.abs(pos.z) < KitEvolutionArenaBuilder.HALF_SIZE);
            }
        }
    }
}
