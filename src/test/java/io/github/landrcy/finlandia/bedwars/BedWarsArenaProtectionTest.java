package io.github.landrcy.finlandia.bedwars;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedWarsArenaProtectionTest {

    @BeforeAll
    static void bootMinecraftRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BedWarsArena sampleArena(BedWarsMapSize size) {
        BlockPos center = new BlockPos(0, 120, 0);
        int dist = size.getIslandDistance();
        int dd = size.getDiamondDistance();
        int halfW = size.getTeamHalfWidth();
        int halfL = size.getTeamHalfLength();
        int villagerR = halfW - 2;
        int bedFootF = halfL - 4;
        int bedHeadF = halfL - 3;
        int spawnF = -halfL + 5;
        int forgeF = -halfL + 2;

        // Red island sits at (0, 120, -dist), forward = SOUTH (+Z), right = WEST (-X)
        BlockPos redCenter = new BlockPos(0, 120, -dist);
        Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases = new EnumMap<>(BedWarsTeamColor.class);
        bases.put(BedWarsTeamColor.RED, new BedWarsArena.TeamBase(
                BedWarsTeamColor.RED,
                redCenter,
                new Vec3(0.5, 121.0, -dist + spawnF + 0.5),
                0.0f,
                new Vec3(0.5, 121.15, -dist + forgeF + 0.5),
                new BlockPos(0, 121, -dist + bedFootF),
                new BlockPos(0, 121, -dist + bedHeadF),
                Direction.SOUTH,
                new Vec3(villagerR + 0.5, 121.0, -dist - 1 + 0.5),
                90.0f,
                new Vec3(-villagerR + 0.5, 121.0, -dist - 1 + 0.5),
                -90.0f
        ));
        return new BedWarsArena(
                "stone_arena_" + size.getId(),
                null,
                size,
                center,
                new Vec3(0.5, 120 + size.getLobbyOffsetY() + 1.0, 0.5),
                bases,
                List.of(new BlockPos(dd, 120, -dd)),
                List.of(new BlockPos(0, 120, -Math.max(6, (size.getMidRadius() * 5) / 9)))
        );
    }

    @Test
    void deniesBlockPlacementInSpawnZoneAndNearVillagersAndGenerators() {
        BedWarsArena arena = sampleArena(BedWarsMapSize.MEDIUM);
        BedWarsArena.TeamBase red = arena.getBase(BedWarsTeamColor.RED);

        assertTrue(arena.getPlacementDenialReason(BlockPos.containing(red.spawnPos())).isPresent(),
                "Spawn zone should block placement");
        assertTrue(arena.getPlacementDenialReason(BlockPos.containing(red.itemShopPos())).isPresent(),
                "Near Item Shop villager should block placement");
        assertTrue(arena.getPlacementDenialReason(BlockPos.containing(red.upgradeShopPos())).isPresent(),
                "Near Upgrade Shop villager should block placement");
        assertTrue(arena.getPlacementDenialReason(arena.getDiamondGenerators().get(0).above()).isPresent(),
                "Near Diamond Generator should block placement");
        assertTrue(arena.getPlacementDenialReason(arena.getEmeraldGenerators().get(0).above()).isPresent(),
                "Near Emerald Generator should block placement");
    }

    @Test
    void allowsBlockPlacementOnBridgesAndBedDefenses() {
        BedWarsArena arena = sampleArena(BedWarsMapSize.MEDIUM);
        BedWarsArena.TeamBase red = arena.getBase(BedWarsTeamColor.RED);

        // Bridging between Red island and Mid
        assertTrue(arena.getPlacementDenialReason(new BlockPos(0, 120, -35)).isEmpty());
        // Placing wool defense right beside/above the Red bed (away from spawn & villagers)
        assertTrue(arena.getPlacementDenialReason(red.bedHeadPos().above()).isEmpty());
    }

    @Test
    void identifiesBedOwnerOnBothFootAndHead() {
        BedWarsArena arena = sampleArena(BedWarsMapSize.MEDIUM);
        BedWarsArena.TeamBase red = arena.getBase(BedWarsTeamColor.RED);
        assertEquals(BedWarsTeamColor.RED, arena.getBedOwnerAt(red.bedFootPos()).orElseThrow());
        assertEquals(BedWarsTeamColor.RED, arena.getBedOwnerAt(red.bedHeadPos()).orElseThrow());
        assertTrue(arena.getBedOwnerAt(new BlockPos(0, 121, -35)).isEmpty());
    }

    @Test
    void surroundsAllThreeMapSizesWithNothingBlockBorderAndStrictInteriorContainment() {
        for (BedWarsMapSize size : BedWarsMapSize.values()) {
            BedWarsArena arena = sampleArena(size);

            // All 6 faces of the Nothing Block shell are detected and deny block placement
            BlockPos[] borderSamples = {
                    new BlockPos(arena.getBorderMinX(), 120, 0),
                    new BlockPos(arena.getBorderMaxX(), 120, 0),
                    new BlockPos(0, arena.getBorderMinY(), 0),
                    new BlockPos(0, arena.getBorderMaxY(), 0),
                    new BlockPos(0, 120, arena.getBorderMinZ()),
                    new BlockPos(0, 120, arena.getBorderMaxZ())
            };
            for (BlockPos borderPos : borderSamples) {
                assertTrue(arena.isOnNothingBorder(borderPos), size + ": Expected border shell at " + borderPos);
                assertFalse(arena.isInsideNothingBorder(borderPos), size + ": Border shell is not strictly inside at " + borderPos);
                assertTrue(arena.getPlacementDenialReason(borderPos).isPresent(), size + ": Must deny building on Nothing Block border");
            }

            // Mid, outer team island back wall, diamond outer corner, and waiting lobby ceiling strictly inside border
            int teamBackZ = -(size.getIslandDistance() + size.getTeamHalfLength());
            int diamondOuter = size.getDiamondDistance() + size.getDiamondRadius();
            assertTrue(arena.isInsideNothingBorder(new BlockPos(0, 120, 0)), size + ": Mid must be inside border");
            assertTrue(arena.isInsideNothingBorder(new BlockPos(0, 125, teamBackZ)), size + ": Team back wall must be inside border");
            assertTrue(arena.isInsideNothingBorder(new BlockPos(diamondOuter, 120, -diamondOuter)), size + ": Diamond island must be inside border");
            assertTrue(arena.isInsideNothingBorder(new BlockPos(0, 120 + size.getLobbyOffsetY() + 4, 0)), size + ": Lobby ceiling must be inside border");

            // No overlap between Team Island, Mid Island, and Diamond Islands
            int minBridgeGap = size.isProcedural() ? 12 : 30;
            int minDiaClearance = size.isProcedural() ? 10 : 15;
            assertTrue(size.getBridgeGapToMid() >= minBridgeGap, size + ": Expected generous bridge gap to Mid");
            assertTrue(size.getDiamondDistance() - size.getDiamondRadius() > size.getTeamHalfWidth() + minDiaClearance,
                    size + ": Diamond island must stay well clear of Team island");

            // Outside the Nothing Block box is also denied
            BlockPos outside = new BlockPos(arena.getBorderMaxX() + 1, 120, 0);
            assertFalse(arena.isOnNothingBorder(outside));
            assertFalse(arena.isInsideNothingBorder(outside));
            assertTrue(arena.getPlacementDenialReason(outside).isPresent());
        }
    }

    @Test
    void mapSizesScaleStrictlyFromSmallToMediumToLarge() {
        assertTrue(BedWarsMapSize.SMALL.getIslandDistance() < BedWarsMapSize.MEDIUM.getIslandDistance());
        assertTrue(BedWarsMapSize.MEDIUM.getIslandDistance() < BedWarsMapSize.LARGE.getIslandDistance());

        assertTrue(BedWarsMapSize.SMALL.getTeamHalfWidth() < BedWarsMapSize.MEDIUM.getTeamHalfWidth());
        assertTrue(BedWarsMapSize.MEDIUM.getTeamHalfWidth() < BedWarsMapSize.LARGE.getTeamHalfWidth());

        assertTrue(BedWarsMapSize.SMALL.getMidRadius() < BedWarsMapSize.MEDIUM.getMidRadius());
        assertTrue(BedWarsMapSize.MEDIUM.getMidRadius() < BedWarsMapSize.LARGE.getMidRadius());

        assertTrue(BedWarsMapSize.SMALL.getDiamondRadius() < BedWarsMapSize.MEDIUM.getDiamondRadius());
        assertTrue(BedWarsMapSize.MEDIUM.getDiamondRadius() < BedWarsMapSize.LARGE.getDiamondRadius());

        assertTrue(BedWarsMapSize.SMALL.getBorderRadius() < BedWarsMapSize.MEDIUM.getBorderRadius());
        assertTrue(BedWarsMapSize.MEDIUM.getBorderRadius() < BedWarsMapSize.LARGE.getBorderRadius());

        assertEquals(12, BedWarsMapSize.values().length);
        assertEquals(BedWarsMapSize.DUEL, BedWarsMapSize.fromName("1v1").orElseThrow());
        assertEquals(BedWarsMapSize.DUEL, BedWarsMapSize.fromName("ruins").orElseThrow());
        assertEquals(BedWarsMapSize.DUEL, BedWarsMapSize.fromName("duel").orElseThrow());
        assertEquals(BedWarsMapSize.LIGHTHOUSE, BedWarsMapSize.fromName("lighthouse").orElseThrow());
        assertEquals(BedWarsMapSize.TEMPLE, BedWarsMapSize.fromName("temple").orElseThrow());
        assertEquals(BedWarsMapSize.SAKURA, BedWarsMapSize.fromName("sakura").orElseThrow());
        assertEquals(BedWarsMapSize.SAKURA, BedWarsMapSize.fromName("cherry").orElseThrow());

        for (BedWarsMapSize twoTeam : List.of(
                BedWarsMapSize.DUEL, BedWarsMapSize.LIGHTHOUSE, BedWarsMapSize.TEMPLE, BedWarsMapSize.SAKURA)) {
            assertTrue(twoTeam.isDuel1v1(), twoTeam + " should be a 2-team map");
            assertEquals(2, twoTeam.getTeamCount(), twoTeam + " should have 2 teams");
            assertTrue(twoTeam.hasTeam(BedWarsTeamColor.RED));
            assertTrue(twoTeam.hasTeam(BedWarsTeamColor.BLUE));
            assertFalse(twoTeam.hasTeam(BedWarsTeamColor.GREEN));
            assertFalse(twoTeam.hasTeam(BedWarsTeamColor.YELLOW));
            assertEquals(2, twoTeam.getDiamondGeneratorCount());
            assertEquals(2, twoTeam.getEmeraldGeneratorCount());
        }
        assertFalse(BedWarsMapSize.DUEL.isProcedural());
        assertTrue(BedWarsMapSize.LIGHTHOUSE.isProcedural());
        assertTrue(BedWarsMapSize.TEMPLE.isProcedural());
        assertTrue(BedWarsMapSize.SAKURA.isProcedural());

        assertEquals(BedWarsMapSize.SMALL, BedWarsMapSize.fromName("small").orElseThrow());
        assertEquals(BedWarsMapSize.SMALL, BedWarsMapSize.fromName("dreamgrove").orElseThrow());
        assertEquals(BedWarsMapSize.MEDIUM, BedWarsMapSize.fromName("medium").orElseThrow());
        assertEquals(BedWarsMapSize.MEDIUM, BedWarsMapSize.fromName("eastwood").orElseThrow());
        assertEquals(BedWarsMapSize.LARGE, BedWarsMapSize.fromName("large").orElseThrow());
        assertEquals(BedWarsMapSize.LARGE, BedWarsMapSize.fromName("aquarium").orElseThrow());

        assertEquals(BedWarsMapSize.ORBITAL_CRUCIBLE, BedWarsMapSize.fromName("orbital").orElseThrow());
        assertEquals(BedWarsMapSize.ORBITAL_CRUCIBLE, BedWarsMapSize.fromName("shattered_earth").orElseThrow());
        assertEquals(BedWarsMapSize.HEAVEN_HELL, BedWarsMapSize.fromName("heaven_hell").orElseThrow());
        assertEquals(BedWarsMapSize.HEAVEN_HELL, BedWarsMapSize.fromName("heaven").orElseThrow());
        assertEquals(BedWarsMapSize.SOLAR_SYSTEM, BedWarsMapSize.fromName("solar").orElseThrow());
        assertEquals(BedWarsMapSize.SOLAR_SYSTEM, BedWarsMapSize.fromName("planets").orElseThrow());
        assertEquals(BedWarsMapSize.VERITY, BedWarsMapSize.fromName("verity").orElseThrow());
        assertEquals(BedWarsMapSize.VERITY, BedWarsMapSize.fromName("smiley").orElseThrow());
        assertEquals(BedWarsMapSize.ISHOWSPEED, BedWarsMapSize.fromName("ishowspeed").orElseThrow());
        assertEquals(BedWarsMapSize.ISHOWSPEED, BedWarsMapSize.fromName("cr7").orElseThrow());
        assertTrue(BedWarsMapSize.fromName("unknown").isEmpty());

        for (BedWarsMapSize crazy : List.of(
                BedWarsMapSize.ORBITAL_CRUCIBLE,
                BedWarsMapSize.HEAVEN_HELL,
                BedWarsMapSize.SOLAR_SYSTEM,
                BedWarsMapSize.VERITY,
                BedWarsMapSize.ISHOWSPEED)) {
            assertTrue(crazy.isProcedural(), crazy + " should be procedural");
            assertFalse(crazy.isDuel1v1(), crazy + " should be a 4-team map");
            assertEquals(4, crazy.getTeamCount(), crazy + " should have 4 teams");
            assertEquals(4, crazy.getDiamondGeneratorCount());
            assertEquals(4, crazy.getEmeraldGeneratorCount());
            assertTrue(crazy.getCrazyTheme() != null, crazy + " must expose CrazyArenaMaps.Theme");

            var built = io.github.landrcy.finlandia.core.CrazyArenaMaps.buildBedWars(null, new BlockPos(0, 120, 0), crazy.getCrazyTheme());
            assertEquals(4, built.bases().size(), crazy + " built bases count");
            assertEquals(4, built.diamondGens().size(), crazy + " built diamond gen count");
            assertEquals(4, built.emeraldGens().size(), crazy + " built emerald gen count");
            assertEquals(0, built.launchPads().size(), crazy + " must have 0 launch pads in Bed Wars");

            BedWarsArena builtArena = new BedWarsArena(
                    "test_" + crazy.getId(),
                    null,
                    crazy,
                    new BlockPos(0, 120, 0),
                    new Vec3(0.5, 120 + crazy.getLobbyOffsetY() + 1.0, 0.5),
                    built.bases(),
                    built.diamondGens(),
                    built.emeraldGens(),
                    built.launchPads()
            );
            for (BedWarsArena.TeamBase base : builtArena.getBases().values()) {
                Direction back = base.bedFacing().getOpposite();
                Direction left = base.bedFacing().getCounterClockWise();
                Direction right = base.bedFacing().getClockWise();
                BlockPos[] defensePositions = {
                        base.bedFootPos().relative(back),
                        base.bedFootPos().relative(back, 2),
                        base.bedFootPos().relative(back).above(),
                        base.bedFootPos().relative(back).relative(left),
                        base.bedFootPos().relative(back).relative(right),
                        base.bedFootPos().relative(left),
                        base.bedFootPos().relative(right),
                        base.bedFootPos().above(),
                        base.bedHeadPos().above(),
                        base.bedHeadPos().relative(left),
                        base.bedHeadPos().relative(right),
                        base.bedHeadPos().relative(base.bedFacing()),
                        base.bedHeadPos().relative(base.bedFacing(), 2)
                };
                for (BlockPos defPos : defensePositions) {
                    assertTrue(builtArena.getPlacementDenialReason(defPos).isEmpty(),
                            crazy + " " + base.color() + " blocked bed defense at " + defPos
                                    + ": " + builtArena.getPlacementDenialReason(defPos).orElse(""));
                }
            }
        }

        for (BedWarsMapSize size : BedWarsMapSize.values()) {
            if (!size.isProcedural()) {
                assertTrue(getClass().getClassLoader().getResource(size.getTemplateResource()) != null,
                        "Missing real Hypixel Bed Wars template: " + size.getTemplateResource());
            } else {
                assertEquals(null, size.getTemplateResource(),
                        "Procedural map " + size + " should not require a .bwt template");
            }
        }
    }

    @Test
    void readyUpRequiresTwoThirdsOfPlayersRoundedUp() {
        int[][] expected = {
                {1, 1},
                {2, 2},
                {3, 2},
                {4, 3},
                {5, 4},
                {6, 4},
                {7, 5},
                {8, 6},
                {9, 6},
                {10, 7},
                {11, 8},
                {12, 8},
                {13, 9},
                {14, 10},
                {15, 10},
                {16, 11}
        };
        for (int[] pair : expected) {
            int players = pair[0];
            int required = pair[1];
            assertEquals(required, BedWarsSession.requiredReadyCount(players),
                    "ceil(2/3 * " + players + ") should be " + required);
        }
    }

    @Test
    void allEightBedWarsGameModesParseAndMapTeamsCorrectly() {
        assertEquals(8, BedWarsGameMode.values().length);
        assertEquals(BedWarsGameMode.MODE_1V1, BedWarsGameMode.fromName("1v1").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_2V2, BedWarsGameMode.fromName("2v2").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_3V3, BedWarsGameMode.fromName("3v3").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_4V4, BedWarsGameMode.fromName("4v4").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_1V1V1V1, BedWarsGameMode.fromName("1v1v1v1").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_2V2V2V2, BedWarsGameMode.fromName("2v2v2v2").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_3V3V3V3, BedWarsGameMode.fromName("3v3v3v3").orElseThrow());
        assertEquals(BedWarsGameMode.MODE_4V4V4V4, BedWarsGameMode.fromName("4v4v4v4").orElseThrow());
        assertTrue(BedWarsGameMode.fromName("5v5").isEmpty());

        assertEquals(2, BedWarsGameMode.MODE_1V1.getMaxPlayers());
        assertEquals(8, BedWarsGameMode.MODE_4V4.getMaxPlayers());
        assertEquals(4, BedWarsGameMode.MODE_1V1V1V1.getMaxPlayers());
        assertEquals(16, BedWarsGameMode.MODE_4V4V4V4.getMaxPlayers());

        assertEquals(BedWarsGameMode.MODE_2V2, BedWarsGameMode.MODE_2V2V2V2.withTeamCount(2));
        assertEquals(BedWarsGameMode.MODE_3V3V3V3, BedWarsGameMode.MODE_3V3.withTeamCount(4));
        assertEquals(2, BedWarsGameMode.MODE_2V2.getTeamCount());
        assertEquals(4, BedWarsGameMode.MODE_2V2V2V2.getTeamCount());
    }

    @Test
    void generatorsScaleWithPlayerCountAndSplitEvenly() {
        // Team forge scales strictly faster as team size increases (1 -> 2 -> 3 -> 4)
        int iron1p = BedWarsGenerator.scaledForgeIronInterval(0, 1);
        int iron2p = BedWarsGenerator.scaledForgeIronInterval(0, 2);
        int iron4p = BedWarsGenerator.scaledForgeIronInterval(0, 4);
        assertTrue(iron2p < iron1p, "2p forge iron interval must be faster than 1p");
        assertTrue(iron4p < iron2p, "4p forge iron interval must be faster than 2p");
        assertTrue(BedWarsGenerator.scaledForgeGoldInterval(0, 4) < BedWarsGenerator.scaledForgeGoldInterval(0, 1));

        // Tiered Diamond & Emerald generators scale strictly faster with total match players
        int dia2p = BedWarsGenerator.scaledTieredSeconds(BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 1, 2);
        int dia8p = BedWarsGenerator.scaledTieredSeconds(BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 1, 8);
        int dia16p = BedWarsGenerator.scaledTieredSeconds(BedWarsGenerator.TieredGenerator.Kind.DIAMOND, 1, 16);
        assertTrue(dia8p < dia2p && dia16p < dia8p, "Diamond gen must speed up with more match players");

        int em2p = BedWarsGenerator.scaledTieredSeconds(BedWarsGenerator.TieredGenerator.Kind.EMERALD, 1, 2);
        int em16p = BedWarsGenerator.scaledTieredSeconds(BedWarsGenerator.TieredGenerator.Kind.EMERALD, 1, 16);
        assertTrue(em16p < em2p, "Emerald gen must speed up with more match players");

        // Exact even splitting with round-robin remainder cursor
        int[] split6by2 = BedWarsGenerator.computeEvenSplit(6, 2, 0);
        assertEquals(3, split6by2[0]);
        assertEquals(3, split6by2[1]);

        int[] split5by2a = BedWarsGenerator.computeEvenSplit(5, 2, 0);
        assertEquals(3, split5by2a[0]);
        assertEquals(2, split5by2a[1]);

        int[] split5by2b = BedWarsGenerator.computeEvenSplit(5, 2, 1);
        assertEquals(2, split5by2b[0]);
        assertEquals(3, split5by2b[1]);

        int[] split7by3 = BedWarsGenerator.computeEvenSplit(7, 3, 2);
        assertEquals(2, split7by3[0]);
        assertEquals(2, split7by3[1]);
        assertEquals(3, split7by3[2]);
    }

    @Test
    void partyManagerMaintainsLeaderMembershipPromoteAndAutoPromotion() {
        var pm = new io.github.landrcy.finlandia.core.PartyManager();
        var leader = java.util.UUID.randomUUID();
        var memberA = java.util.UUID.randomUUID();
        var memberB = java.util.UUID.randomUUID();

        var party = pm.createPartyDirect(leader);
        assertTrue(pm.isLeader(leader));
        assertEquals(1, party.size());

        assertTrue(pm.addMemberDirect(leader, memberA));
        assertTrue(pm.addMemberDirect(leader, memberB));
        assertEquals(3, party.size());
        assertEquals(party, pm.getParty(memberA));
        assertFalse(pm.isLeader(memberA));

        assertTrue(pm.promoteDirect(leader, memberA));
        assertTrue(pm.isLeader(memberA));
        assertFalse(pm.isLeader(leader));

        // When current leader leaves, remaining member automatically becomes leader
        assertTrue(pm.removeMemberDirect(memberA));
        assertTrue(pm.getParty(memberA) == null);
        var updated = pm.getParty(memberB);
        assertTrue(updated != null && updated.size() == 2);
        assertEquals(leader, updated.getLeader());
    }

    @Test
    void endStoneIsMoreBlastResistantToTntThanSoftBlocksAndShieldsInnerLayers() {
        double base = 3.8;
        double woolR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.WOOL.white(), base);
        double woodR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.OAK_PLANKS, base);
        double clayR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.TERRACOTTA, base);
        double endR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.END_STONE, base);
        double glassR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.GLASS, base);
        double obbyR = BedWarsSession.tntEffectiveBreakRadius(net.minecraft.world.level.block.Blocks.OBSIDIAN, base);

        assertEquals(3.8, woolR, 0.001);
        assertEquals(3.8, woodR, 0.001);
        assertTrue(clayR < woolR && clayR > endR, "Terracotta should sit between wool and end stone");
        assertTrue(endR > 1.5 && endR < 2.5, "End Stone should only crack near direct TNT blast core");
        assertEquals(0.0, glassR, 0.001);
        assertEquals(0.0, obbyR, 0.001);

        assertTrue(BedWarsSession.tntRayAttenuation(net.minecraft.world.level.block.Blocks.END_STONE)
                > BedWarsSession.tntRayAttenuation(net.minecraft.world.level.block.Blocks.TERRACOTTA));
        assertTrue(BedWarsSession.tntRayAttenuation(net.minecraft.world.level.block.Blocks.TERRACOTTA)
                > BedWarsSession.tntRayAttenuation(net.minecraft.world.level.block.Blocks.OAK_PLANKS));
        assertTrue(BedWarsSession.tntRayAttenuation(net.minecraft.world.level.block.Blocks.GLASS) >= 50.0);
    }

    @Test
    void defenseBlocksShopAndElectricFenceBreakTiming() {
        var blocksTab = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.BLOCKS);
        var specialTab = BedWarsShopCatalog.getOffersForTab(BedWarsShopCatalog.ShopTab.SPECIAL);
        assertEquals(7, blocksTab.size(), "Blocks tab should hold the 7 classic blocks sorted least-to-greatest");
        assertFalse(blocksTab.contains(BedWarsShopCatalog.ELECTRIC_FENCE));
        assertFalse(blocksTab.contains(BedWarsShopCatalog.BRAMBLE_BRICK));
        assertFalse(blocksTab.contains(BedWarsShopCatalog.AEGIS_BLOCK));

        assertTrue(specialTab.contains(BedWarsShopCatalog.ELECTRIC_FENCE));
        assertTrue(specialTab.contains(BedWarsShopCatalog.BRAMBLE_BRICK));
        assertTrue(specialTab.contains(BedWarsShopCatalog.AEGIS_BLOCK));

        // Electric Fence: gives 3, crafted with 9 Gold (3x replaced Diamonds) + 16 Iron
        assertEquals(3, BedWarsShopCatalog.ELECTRIC_FENCE.amount());
        assertEquals(2, BedWarsShopCatalog.ELECTRIC_FENCE.costs().size());
        assertEquals(net.minecraft.world.item.Items.GOLD_INGOT, BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(0).item());
        assertEquals(9, BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(0).amount());
        assertEquals(net.minecraft.world.item.Items.IRON_INGOT, BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(1).item());
        assertEquals(16, BedWarsShopCatalog.ELECTRIC_FENCE.costs().get(1).amount());

        // Bramble Brick: gives 4, crafted with 4 Wood + 8 Ladders
        assertEquals(4, BedWarsShopCatalog.BRAMBLE_BRICK.amount());
        assertEquals(2, BedWarsShopCatalog.BRAMBLE_BRICK.costs().size());
        assertEquals(net.minecraft.world.item.Items.OAK_PLANKS, BedWarsShopCatalog.BRAMBLE_BRICK.costs().get(0).item());
        assertEquals(4, BedWarsShopCatalog.BRAMBLE_BRICK.costs().get(0).amount());
        assertEquals(net.minecraft.world.item.Items.LADDER, BedWarsShopCatalog.BRAMBLE_BRICK.costs().get(1).item());
        assertEquals(8, BedWarsShopCatalog.BRAMBLE_BRICK.costs().get(1).amount());

        // Aegis Block: gives 12, crafted with 4 Gold + 12 End Stone
        assertEquals(12, BedWarsShopCatalog.AEGIS_BLOCK.amount());
        assertEquals(2, BedWarsShopCatalog.AEGIS_BLOCK.costs().size());
        assertEquals(net.minecraft.world.item.Items.GOLD_INGOT, BedWarsShopCatalog.AEGIS_BLOCK.costs().get(0).item());
        assertEquals(4, BedWarsShopCatalog.AEGIS_BLOCK.costs().get(0).amount());
        assertEquals(net.minecraft.world.item.Items.END_STONE, BedWarsShopCatalog.AEGIS_BLOCK.costs().get(1).item());
        assertEquals(12, BedWarsShopCatalog.AEGIS_BLOCK.costs().get(1).amount());

        assertEquals(2.0f, io.github.landrcy.finlandia.block.ElectricFenceBlock.TOUCH_DAMAGE, 0.0001f);
        assertTrue(io.github.landrcy.finlandia.block.ElectricFenceBlock.KNOCKBACK_HORIZONTAL > 0.1
                && io.github.landrcy.finlandia.block.ElectricFenceBlock.KNOCKBACK_HORIZONTAL < 0.5,
                "Electric Fence should deal a tiny knockback jolt");

        // Verify authentic blast resistance values (Water=100, Blast-Proof Glass=3.6M, End Stone=9, Terracotta=4.2, Wood=3, Wool=0.8)
        var water = net.minecraft.world.level.block.Blocks.WATER.defaultBlockState();
        assertTrue(io.github.landrcy.finlandia.core.FireballRules.getEffectiveBlastResistance(water, water.getFluidState(), true) >= 100.0f);
        var glass = net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState();
        assertTrue(io.github.landrcy.finlandia.core.FireballRules.getEffectiveBlastResistance(glass, glass.getFluidState(), true) >= 1000000.0f);
        var endStone = net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState();
        assertEquals(9.0f, io.github.landrcy.finlandia.core.FireballRules.getEffectiveBlastResistance(endStone, endStone.getFluidState(), true), 0.01f);
        assertTrue(io.github.landrcy.finlandia.core.FireballRules.isTntDestructible(endStone, true));
        assertFalse(io.github.landrcy.finlandia.core.FireballRules.isTntDestructible(glass, true));

        // Exact 2.0 seconds (40 ticks => 0.025f per tick) with ANY iron tool (including Master Tool!)
        float expectedIron = 1.0f / 40.0f;
        for (var tool : new net.minecraft.world.item.Item[]{
                net.minecraft.world.item.Items.IRON_PICKAXE,
                net.minecraft.world.item.Items.IRON_AXE,
                net.minecraft.world.item.Items.IRON_SHOVEL,
                net.minecraft.world.item.Items.IRON_HOE,
                net.minecraft.world.item.Items.IRON_SWORD
        }) {
            var stack = new net.minecraft.world.item.ItemStack(tool);
            assertTrue(io.github.landrcy.finlandia.block.ElectricFenceBlock.isIronTool(stack));
            assertEquals(expectedIron, io.github.landrcy.finlandia.block.ElectricFenceBlock.computeDestroyProgressForTool(stack), 0.00001f);
        }
        var masterTool = BedWarsShopCatalog.createMasterTool();
        assertTrue(io.github.landrcy.finlandia.block.ElectricFenceBlock.isIronTool(masterTool));
        assertEquals(expectedIron, io.github.landrcy.finlandia.block.ElectricFenceBlock.computeDestroyProgressForTool(masterTool), 0.00001f);

        // Slower with hand/wood/stone, faster with diamond/gold/netherite
        float hand = io.github.landrcy.finlandia.block.ElectricFenceBlock.computeDestroyProgressForTool(net.minecraft.world.item.ItemStack.EMPTY);
        float stone = io.github.landrcy.finlandia.block.ElectricFenceBlock.computeDestroyProgressForTool(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE));
        float diamond = io.github.landrcy.finlandia.block.ElectricFenceBlock.computeDestroyProgressForTool(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        assertTrue(hand < stone && stone < expectedIron && expectedIron < diamond);
    }
}

