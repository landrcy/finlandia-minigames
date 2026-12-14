package io.github.landrcy.finlandia.classtrees;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClassTreesTest {

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void allFiveClassesHaveExactThreeTierSevenKitTreesAndValidCustomAssets() {
        assertEquals(5, ClassBranch.values().length, "Class Trees should have 5 core classes");
        assertEquals(35, ClassKit.values().length, "5 classes × 7 branching kits = 35 total kits");

        Path assetsRoot = Path.of("src/main/resources/assets/finlandia");
        for (ClassBranch branch : ClassBranch.values()) {
            var kits = ClassKit.kitsForBranch(branch);
            assertEquals(7, kits.size(), branch + " must have 7 kits (1 T1 + 2 T2 + 4 T3)");
            long t1 = kits.stream().filter(k -> k.tier == 1 && k.requiredKills == 0 && k.parent == null).count();
            long t2 = kits.stream().filter(k -> k.tier == 2 && k.requiredKills == 3 && k.parent != null && k.parent.tier == 1).count();
            long t3 = kits.stream().filter(k -> k.tier == 3 && k.requiredKills == 10 && k.parent != null && k.parent.tier == 2).count();
            assertEquals(1, t1, branch + " T1 count");
            assertEquals(2, t2, branch + " T2 count");
            assertEquals(4, t3, branch + " T3 count");

            Set<Integer> usedSlots = new HashSet<>();
            for (ClassKit kit : kits) {
                assertTrue(usedSlots.add(kit.menuSlot), "Duplicate menu slot in " + branch + ": " + kit.menuSlot);
                if (kit.primaryModel != null) {
                    assertTrue(Files.exists(assetsRoot.resolve("items/" + kit.primaryModel + ".json")),
                            "Missing item JSON for " + kit.primaryModel);
                    assertTrue(Files.exists(assetsRoot.resolve("models/item/" + kit.primaryModel + ".json")),
                            "Missing model JSON for " + kit.primaryModel);
                    assertTrue(Files.exists(assetsRoot.resolve("textures/item/" + kit.primaryModel + ".png")),
                            "Missing texture PNG for " + kit.primaryModel);
                }
                if (kit.secondaryModel != null) {
                    assertTrue(Files.exists(assetsRoot.resolve("items/" + kit.secondaryModel + ".json")),
                            "Missing bow item JSON for " + kit.secondaryModel);
                    assertTrue(Files.exists(assetsRoot.resolve("textures/item/" + kit.secondaryModel + "_pulling_2.png")),
                            "Missing bow pulling_2 PNG for " + kit.secondaryModel);
                }
            }
        }
    }

    @Test
    void permanentStoreSavesReloadsUnlocksTiersAndSupportsPrestige(@TempDir Path tempDir) {
        Path file = tempDir.resolve("class_trees_test.json");
        ClassTreeStore store = new ClassTreeStore(file);
        UUID playerId = UUID.randomUUID();

        assertEquals(ClassKit.SWORD_STARTER, store.getOrCreate(playerId).getSelectedKit());
        assertEquals(0, store.recordKill(playerId, ClassKit.SWORD_STARTER, 2));
        assertFalse(ClassKit.SWORD_GREATSWORD.isUnlocked(store.getOrCreate(playerId).getClassKills(ClassBranch.SWORD)));

        // 3rd Sword kill unlocks Tier 2!
        assertEquals(2, store.recordKill(playerId, ClassKit.SWORD_STARTER, 1));
        assertTrue(ClassKit.SWORD_GREATSWORD.isUnlocked(store.getOrCreate(playerId).getClassKills(ClassBranch.SWORD)));

        // 10th Sword kill unlocks Tier 3!
        assertEquals(3, store.recordKill(playerId, ClassKit.SWORD_GREATSWORD, 7));
        assertTrue(ClassKit.SWORD_COLOSSUS.isUnlocked(store.getOrCreate(playerId).getClassKills(ClassBranch.SWORD)));
        store.setSelectedKit(playerId, ClassKit.SWORD_COLOSSUS);

        // Reload fresh store from disk to verify permanent persistence!
        ClassTreeStore reloaded = new ClassTreeStore(file);
        assertEquals(10, reloaded.getOrCreate(playerId).getClassKills(ClassBranch.SWORD));
        assertEquals(ClassKit.SWORD_COLOSSUS, reloaded.getOrCreate(playerId).getSelectedKit());

        // Prestige resets trees & awards +1 Prestige star!
        assertTrue(reloaded.prestigeOrReset(playerId));
        assertEquals(1, reloaded.getOrCreate(playerId).prestige);
        assertEquals(0, reloaded.getOrCreate(playerId).getClassKills(ClassBranch.SWORD));
        assertEquals(ClassKit.SWORD_STARTER, reloaded.getOrCreate(playerId).getSelectedKit());

        // One-click Unlock All unlocks every kit across all 5 classes (35/35) and persists!
        reloaded.unlockAllClasses(playerId);
        ClassTreeStore afterUnlockAll = new ClassTreeStore(file);
        for (ClassKit kit : ClassKit.values()) {
            assertTrue(kit.isUnlocked(afterUnlockAll.getOrCreate(playerId).getClassKills(kit.branch)),
                    "Kit " + kit.id + " should be unlocked after unlockAllClasses()");
        }
    }

    @Test
    void arenaBuilderConstructsSkyHallDropShaftFfaArenaAndDuelPit() {
        Map<BlockPos, BlockState> blocks = ClassTreeArenaBuilder.computeBlocks();
        assertTrue(blocks.size() > 15_000, "Class Trees world should contain Sky Hall + FFA Arena + Duel Pit");

        // Center drop shaft in Sky Hall is open air so players can jump straight down!
        assertNull(blocks.get(new BlockPos(0, ClassTreeArenaBuilder.LOBBY_Y, 0)), "Center drop-shaft must be open");
        // Sky Hall Spawn floor is solid
        assertNotNull(blocks.get(new BlockPos(0, ClassTreeArenaBuilder.LOBBY_Y, 10)), "Sky Hall spawn floor must exist");
        // FFA Arena Center Landing Ring directly below drop-shaft is solid!
        assertNotNull(blocks.get(new BlockPos(0, ClassTreeArenaBuilder.ARENA_Y, 0)), "FFA center landing floor must exist");
        // South Gold 1v1 Duel Pad exists
        assertEquals(Blocks.GOLD_BLOCK, blocks.get(new BlockPos(0, ClassTreeArenaBuilder.LOBBY_Y, 19)).getBlock());
        // Dedicated 1v1 Duel Pit exists
        assertNotNull(blocks.get(new BlockPos(ClassTreeArenaBuilder.DUEL_CENTER_X, ClassTreeArenaBuilder.ARENA_Y, 0)));
    }
}
