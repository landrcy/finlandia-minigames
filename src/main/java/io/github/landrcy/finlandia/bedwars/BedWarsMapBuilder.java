package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/**
 * Pastes authentic, real Hypixel 4-team Bed Wars maps ({@code Dreamgrove} for Small,
 * {@code Eastwood} for Medium, and {@code Aquarium} for Large) from bundled lossless
 * MC 26.3 {@code .bwt} templates suspended inside a hollow
 * {@link io.github.landrcy.finlandia.block.NothingBlock} border shell in strict 3-step order:
 * <ol>
 *     <li>Remove ALL blocks strictly inside the Nothing Block boundary</li>
 *     <li>Place the 6-sided hollow Nothing Block border surrounding the arena</li>
 *     <li>Stamp the real Hypixel Bed Wars map, place all 4 colored Team Beds, and build the Waiting Lobby</li>
 * </ol>
 */
public final class BedWarsMapBuilder {

    private static final int FAST_PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int TEMPLATE_MAGIC = 0x46425731; // "FBW1"

    private record RawTemplate(String[] paletteStrings, short[] xs, short[] ys, short[] zs, short[] pids) {}

    private static final Map<BedWarsMapSize, RawTemplate> TEMPLATE_CACHE = new ConcurrentHashMap<>();

    // Exact 90-degree clockwise rotations around (0, 0): (x, z) -> (-z, x)
    private static final int[][] ROT_90 = {
            {1, 0, 0, 1},   // 0 deg
            {0, -1, 1, 0},  // 90 deg CW
            {-1, 0, 0, -1}, // 180 deg
            {0, 1, -1, 0}   // 270 deg CW
    };

    private BedWarsMapBuilder() {}

    public static BedWarsArena buildArena(ServerLevel level, String name, BlockPos center) {
        return buildArena(level, name, center, BedWarsMapSize.DEFAULT);
    }

    /**
     * Builds the real Hypixel Bed Wars arena at {@code center} for the given {@link BedWarsMapSize}
     * ({@code Dreamgrove} / {@code Eastwood} / {@code Aquarium}) inside a hollow Nothing Block shell.
     */
    public static BedWarsArena buildArena(ServerLevel level, String name, BlockPos center, BedWarsMapSize size) {
        BedWarsMapSize mapSize = size == null ? BedWarsMapSize.DEFAULT : size;

        // STEP 1: Clear every block inside the Nothing Block boundary box
        clearInteriorInsideBorder(level, center, mapSize);

        // STEP 2: Build the complete 6-sided hollow Nothing Block border shell
        buildNothingBlockBorder(level, center, mapSize);

        // STEP 3 & 4: Stamp authentic Hypixel template, 1v1 procedural gallery map, OR Crazy 4-Team Arena map!
        Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases = new EnumMap<>(BedWarsTeamColor.class);
        List<BlockPos> diamondGens = new ArrayList<>(4);
        List<BlockPos> emeraldGens = new ArrayList<>(4);
        io.github.landrcy.finlandia.core.CrazyArenaMaps.Theme crazyTheme = mapSize.getCrazyTheme();
        if (crazyTheme != null) {
            var built = io.github.landrcy.finlandia.core.CrazyArenaMaps.buildBedWars(level, center, crazyTheme);
            bases.putAll(built.bases());
            diamondGens.addAll(built.diamondGens());
            emeraldGens.addAll(built.emeraldGens());
            FinlandiaMod.LOGGER.info("Built crazy 4-Team Bed Wars map '{}' ({}) at {}.",
                    mapSize.getMapName(), mapSize.getDisplayName(), center);
        } else if (mapSize.isProcedural()) {
            BedWarsProceduralMaps.build(level, center, mapSize);
            populateRealMapAnchors(center, mapSize, bases, diamondGens, emeraldGens);
            placeProcedural1v1Chests(level, bases);
            FinlandiaMod.LOGGER.info("Built procedural 1v1 Bed Wars map '{}' ({}) at {}.",
                    mapSize.getMapName(), mapSize.getDisplayName(), center);
        } else {
            int pasted = pasteTemplate(level, center, mapSize);
            populateRealMapAnchors(center, mapSize, bases, diamondGens, emeraldGens);
            FinlandiaMod.LOGGER.info("Stamped real Hypixel Bed Wars map '{}' ({}) at {} ({} blocks).",
                    mapSize.getMapName(), mapSize.getDisplayName(), center, pasted);
        }

        // Place all team-colored beds at their exact verified pedestals
        for (BedWarsArena.TeamBase base : bases.values()) {
            placeBed(level, base.bedFootPos(), base.bedHeadPos(), base.bedFacing(), base.color().getBedBlock());
        }

        // Build clean elevated glass waiting lobby directly above the map
        buildWaitingLobby(level, center, mapSize);

        Vec3 lobbySpawn = new Vec3(
                center.getX() + 0.5,
                center.getY() + mapSize.getLobbyOffsetY() + 1.0,
                center.getZ() + 0.5
        );

        return new BedWarsArena(
                name,
                level.dimension(),
                mapSize,
                center,
                lobbySpawn,
                bases,
                diamondGens,
                emeraldGens,
                List.of()
        );
    }

    /**
     * Populates the exact verified team spawns, forges, shop villagers, beds, diamond generators,
     * and emerald generators for all 7 Bed Wars maps (Ruins, Lighthouse, Temple, Sakura,
     * Dreamgrove, Eastwood, and Aquarium).
     */
    private static void populateRealMapAnchors(
            BlockPos center,
            BedWarsMapSize mapSize,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            List<BlockPos> diamondGens,
            List<BlockPos> emeraldGens
    ) {
        switch (mapSize) {
            case DUEL -> {
                // RUINS (1v1 / 2-Team): exact 180-degree rotational symmetry around (0, 0): RED (South +Z) <-> BLUE (North -Z)
                BedWarsTeamColor[] order = {BedWarsTeamColor.RED, BedWarsTeamColor.BLUE};
                int[] rotIndices = {0, 2};
                Direction[] bedFacings = {Direction.NORTH, Direction.SOUTH};
                for (int i = 0; i < 2; i++) {
                    BedWarsTeamColor team = order[i];
                    int r = rotIndices[i];
                    BlockPos islandCenter = rotPos(center, 0, 0, 77, r);
                    BlockPos bedFoot = rotPos(center, 4, 2, 65, r);
                    BlockPos bedHead = rotPos(center, 4, 2, 64, r);
                    BlockPos spawnBlk = rotPos(center, 0, 3, 77, r);
                    BlockPos forgeBlk = rotPos(center, 0, 2, 82, r);
                    BlockPos itemShopBlk = rotPos(center, -6, 3, 79, r);
                    BlockPos upgradeShopBlk = rotPos(center, 6, 3, 79, r);

                    Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY(), spawnBlk.getZ() + 0.5);
                    Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.65, forgeBlk.getZ() + 0.5);
                    Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
                    Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

                    float spawnYaw = yawToward(spawnPos.x, spawnPos.z, center.getX() + 0.5, center.getZ() + 0.5);
                    float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
                    float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

                    bases.put(team, new BedWarsArena.TeamBase(
                            team, islandCenter, spawnPos, spawnYaw, forgePos,
                            bedFoot, bedHead, bedFacings[i], itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
                    ));
                }
                diamondGens.add(center.offset(-47, 0, -10));
                diamondGens.add(center.offset(47, 0, 10));
                emeraldGens.add(center.offset(-17, 0, 6));
                emeraldGens.add(center.offset(17, 0, -6));
            }
            case LIGHTHOUSE -> {
                populateSymmetric2TeamBase(center, bases, 42, 46, 43, 37, 36);
                diamondGens.add(center.offset(-30, 0, 0));
                diamondGens.add(center.offset(30, 0, 0));
                emeraldGens.add(center.offset(-9, 0, 0));
                emeraldGens.add(center.offset(9, 0, 0));
            }
            case TEMPLE -> {
                populateSymmetric2TeamBase(center, bases, 46, 49, 47, 41, 40);
                diamondGens.add(center.offset(-34, 1, 0));
                diamondGens.add(center.offset(34, 1, 0));
                emeraldGens.add(center.offset(-7, 4, 0));
                emeraldGens.add(center.offset(7, 4, 0));
            }
            case SAKURA -> {
                populateSymmetric2TeamBase(center, bases, 38, 41, 38, 33, 32);
                diamondGens.add(center.offset(-28, 0, 0));
                diamondGens.add(center.offset(28, 0, 0));
                emeraldGens.add(center.offset(-8, 0, 0));
                emeraldGens.add(center.offset(8, 0, 0));
            }
            case SMALL -> {
                // DREAMGROVE: 4-fold rotational symmetry around (0, 0): RED -> BLUE -> GREEN -> YELLOW
                BedWarsTeamColor[] order = {
                        BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN, BedWarsTeamColor.YELLOW
                };
                Direction[] bedFacings = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
                for (int i = 0; i < 4; i++) {
                    BedWarsTeamColor team = order[i];
                    BlockPos islandCenter = rotPos(center, 44, 0, -52, i);
                    BlockPos bedFoot = rotPos(center, 32, 1, -48, i);
                    BlockPos bedHead = rotPos(center, 33, 1, -48, i);
                    BlockPos spawnBlk = rotPos(center, 46, 4, -54, i);
                    BlockPos forgeBlk = rotPos(center, 48, 4, -57, i);
                    BlockPos itemShopBlk = rotPos(center, 44, 4, -58, i);
                    BlockPos upgradeShopBlk = rotPos(center, 48, 4, -50, i);

                    Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY(), spawnBlk.getZ() + 0.5);
                    Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.15, forgeBlk.getZ() + 0.5);
                    Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
                    Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

                    float spawnYaw = yawToward(spawnPos.x, spawnPos.z, bedFoot.getX() + 0.5, bedFoot.getZ() + 0.5);
                    float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
                    float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

                    bases.put(team, new BedWarsArena.TeamBase(
                            team, islandCenter, spawnPos, spawnYaw, forgePos,
                            bedFoot, bedHead, bedFacings[i], itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
                    ));
                    diamondGens.add(rotPos(center, -6, 2, -64, i));
                    emeraldGens.add(rotPos(center, 6, -2, 0, i));
                }
            }
            case MEDIUM -> {
                // EASTWOOD: 4-fold rotational symmetry: YELLOW (N) -> RED (E) -> BLUE (S) -> GREEN (W)
                BedWarsTeamColor[] order = {
                        BedWarsTeamColor.YELLOW, BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN
                };
                Direction[] bedFacings = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
                for (int i = 0; i < 4; i++) {
                    BedWarsTeamColor team = order[i];
                    BlockPos islandCenter = rotPos(center, 0, 0, -64, i);
                    BlockPos bedFoot = rotPos(center, 0, 1, -55, i);
                    BlockPos bedHead = rotPos(center, 0, 1, -56, i);
                    BlockPos spawnBlk = rotPos(center, 0, 1, -67, i);
                    BlockPos forgeBlk = rotPos(center, 0, 1, -70, i);
                    BlockPos itemShopBlk = rotPos(center, -4, 1, -68, i);
                    BlockPos upgradeShopBlk = rotPos(center, 4, 1, -68, i);

                    Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY() + 0.1, spawnBlk.getZ() + 0.5);
                    Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.15, forgeBlk.getZ() + 0.5);
                    Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
                    Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

                    float spawnYaw = yawToward(spawnPos.x, spawnPos.z, center.getX() + 0.5, center.getZ() + 0.5);
                    float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
                    float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

                    bases.put(team, new BedWarsArena.TeamBase(
                            team, islandCenter, spawnPos, spawnYaw, forgePos,
                            bedFoot, bedHead, bedFacings[i], itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
                    ));
                    diamondGens.add(rotPos(center, -40, -1, -40, i));
                }
                emeraldGens.add(center.offset(-10, -1, -10));
                emeraldGens.add(center.offset(10, -1, 10));
                emeraldGens.add(center.offset(0, 0, -10));
                emeraldGens.add(center.offset(0, 0, 10));
            }
            case LARGE -> {
                // AQUARIUM: 4-fold rotational symmetry: YELLOW (N) -> RED (E) -> BLUE (S) -> GREEN (W)
                BedWarsTeamColor[] order = {
                        BedWarsTeamColor.YELLOW, BedWarsTeamColor.RED, BedWarsTeamColor.BLUE, BedWarsTeamColor.GREEN
                };
                Direction[] bedFacings = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
                for (int i = 0; i < 4; i++) {
                    BedWarsTeamColor team = order[i];
                    BlockPos islandCenter = rotPos(center, 0, 0, -56, i);
                    BlockPos bedFoot = rotPos(center, 0, 1, -49, i);
                    BlockPos bedHead = rotPos(center, 0, 1, -48, i);
                    BlockPos spawnBlk = rotPos(center, 0, 1, -59, i);
                    BlockPos forgeBlk = rotPos(center, 0, 1, -62, i);
                    BlockPos itemShopBlk = rotPos(center, -3, 1, -53, i);
                    BlockPos upgradeShopBlk = rotPos(center, 3, 1, -53, i);

                    Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY(), spawnBlk.getZ() + 0.5);
                    Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.15, forgeBlk.getZ() + 0.5);
                    Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
                    Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

                    float spawnYaw = yawToward(spawnPos.x, spawnPos.z, center.getX() + 0.5, center.getZ() + 0.5);
                    float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
                    float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

                    bases.put(team, new BedWarsArena.TeamBase(
                            team, islandCenter, spawnPos, spawnYaw, forgePos,
                            bedFoot, bedHead, bedFacings[i], itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
                    ));
                    diamondGens.add(rotPos(center, -43, -3, -43, i));
                    emeraldGens.add(rotPos(center, 0, 0, -9, i));
                }
            }
            default -> {}
        }
    }

    private static void populateSymmetric2TeamBase(
            BlockPos center,
            Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases,
            int baseD,
            int forgeZ,
            int shopZ,
            int bedFootZ,
            int bedHeadZ
    ) {
        BedWarsTeamColor[] order = {BedWarsTeamColor.RED, BedWarsTeamColor.BLUE};
        int[] rotIndices = {0, 2};
        Direction[] bedFacings = {Direction.NORTH, Direction.SOUTH};
        for (int i = 0; i < 2; i++) {
            BedWarsTeamColor team = order[i];
            int r = rotIndices[i];
            BlockPos islandCenter = rotPos(center, 0, 0, baseD, r);
            BlockPos bedFoot = rotPos(center, 0, 1, bedFootZ, r);
            BlockPos bedHead = rotPos(center, 0, 1, bedHeadZ, r);
            BlockPos spawnBlk = rotPos(center, 0, 1, forgeZ - 1, r);
            BlockPos forgeBlk = rotPos(center, 0, 1, forgeZ, r);
            BlockPos itemShopBlk = rotPos(center, -4, 1, shopZ, r);
            BlockPos upgradeShopBlk = rotPos(center, 4, 1, shopZ, r);

            Vec3 spawnPos = new Vec3(spawnBlk.getX() + 0.5, spawnBlk.getY() + 0.05, spawnBlk.getZ() + 0.5);
            Vec3 forgePos = new Vec3(forgeBlk.getX() + 0.5, forgeBlk.getY() + 0.35, forgeBlk.getZ() + 0.5);
            Vec3 itemShopPos = new Vec3(itemShopBlk.getX() + 0.5, itemShopBlk.getY(), itemShopBlk.getZ() + 0.5);
            Vec3 upgradeShopPos = new Vec3(upgradeShopBlk.getX() + 0.5, upgradeShopBlk.getY(), upgradeShopBlk.getZ() + 0.5);

            float spawnYaw = yawToward(spawnPos.x, spawnPos.z, center.getX() + 0.5, center.getZ() + 0.5);
            float itemYaw = yawToward(itemShopPos.x, itemShopPos.z, spawnPos.x, spawnPos.z);
            float upgradeYaw = yawToward(upgradeShopPos.x, upgradeShopPos.z, spawnPos.x, spawnPos.z);

            bases.put(team, new BedWarsArena.TeamBase(
                    team, islandCenter, spawnPos, spawnYaw, forgePos,
                    bedFoot, bedHead, bedFacings[i], itemShopPos, itemYaw, upgradeShopPos, upgradeYaw
            ));
        }
    }

    private static BlockPos rotPos(BlockPos center, int x, int y, int z, int rotIdx) {
        int[] r = ROT_90[rotIdx];
        return center.offset(r[0] * x + r[1] * z, y, r[2] * x + r[3] * z);
    }

    private static float yawToward(double fromX, double fromZ, double toX, double toZ) {
        return (float) Math.toDegrees(Math.atan2(-(toX - fromX), toZ - fromZ));
    }

    private static int pasteTemplate(ServerLevel level, BlockPos center, BedWarsMapSize mapSize) {
        RawTemplate tpl = loadTemplate(mapSize);
        if (tpl == null) {
            FinlandiaMod.LOGGER.error("Missing Bed Wars map template resource: {}", mapSize.getTemplateResource());
            return 0;
        }
        HolderLookup<Block> lookup = level.holderLookup(Registries.BLOCK);
        BlockState[] states = new BlockState[tpl.paletteStrings().length];
        for (int i = 0; i < states.length; i++) {
            String raw = tpl.paletteStrings()[i];
            try {
                states[i] = BlockStateParser.parseForBlock(lookup, raw, false).blockState();
            } catch (Exception ex) {
                FinlandiaMod.LOGGER.warn("Fallback to stone for unparseable template state '{}': {}", raw, ex.getMessage());
                states[i] = Blocks.STONE.defaultBlockState();
            }
        }

        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int count = tpl.xs().length;
        List<BlockPos> connectable = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            m.set(cx + tpl.xs()[i], cy + tpl.ys()[i], cz + tpl.zs()[i]);
            BlockState bs = states[tpl.pids()[i] & 0xFFFF];
            if (bs != null && !bs.isAir()) {
                level.setBlock(m, bs, FAST_PLACE_FLAGS);
                Block blk = bs.getBlock();
                if (blk instanceof net.minecraft.world.level.block.CrossCollisionBlock
                        || blk instanceof net.minecraft.world.level.block.WallBlock
                        || blk instanceof net.minecraft.world.level.block.FenceGateBlock) {
                    connectable.add(m.immutable());
                }
            }
        }

        // Reconnect all fences, glass panes, iron bars, fence gates & walls to their pasted neighbors!
        var rng = level.getRandom();
        Direction[] horizontalDirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (BlockPos pos : connectable) {
            BlockState orig = level.getBlockState(pos);
            BlockState updated = orig;
            for (Direction dir : horizontalDirs) {
                BlockPos np = pos.relative(dir);
                updated = updated.updateShape(level, level, pos, dir, np, level.getBlockState(np), rng);
            }
            if (updated.getBlock() instanceof net.minecraft.world.level.block.WallBlock) {
                BlockPos up = pos.above();
                updated = updated.updateShape(level, level, pos, Direction.UP, up, level.getBlockState(up), rng);
            }
            if (!updated.equals(orig)) {
                level.setBlock(pos, updated, FAST_PLACE_FLAGS);
            }
        }
        return count;
    }

    private static RawTemplate loadTemplate(BedWarsMapSize mapSize) {
        return TEMPLATE_CACHE.computeIfAbsent(mapSize, size -> {
            String path = size.getTemplateResource();
            try (InputStream rawIn = BedWarsMapBuilder.class.getClassLoader().getResourceAsStream(path)) {
                if (rawIn == null) {
                    FinlandiaMod.LOGGER.error("Bed Wars template not found on classpath: {}", path);
                    return null;
                }
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(rawIn)))) {
                    int magic = in.readInt();
                    if (magic != TEMPLATE_MAGIC) {
                        throw new IllegalStateException("Bad template magic 0x" + Integer.toHexString(magic) + " in " + path);
                    }
                    int palSize = in.readInt();
                    String[] pal = new String[palSize];
                    for (int i = 0; i < palSize; i++) {
                        pal[i] = in.readUTF();
                    }
                    int count = in.readInt();
                    short[] xs = new short[count];
                    short[] ys = new short[count];
                    short[] zs = new short[count];
                    short[] pids = new short[count];
                    for (int i = 0; i < count; i++) {
                        xs[i] = in.readShort();
                        ys[i] = in.readShort();
                        zs[i] = in.readShort();
                        pids[i] = in.readShort();
                    }
                    return new RawTemplate(pal, xs, ys, zs, pids);
                }
            } catch (Exception ex) {
                FinlandiaMod.LOGGER.error("Failed reading Bed Wars template {}: {}", path, ex.getMessage(), ex);
                return null;
            }
        });
    }

    /**
     * Clears an entire previous arena volume INCLUDING its old Nothing Block border shell,
     * used when switching maps in-place (e.g. Aquarium -> Dreamgrove) so zero old blocks remain.
     */
    public static void clearFullArenaBox(ServerLevel level, BedWarsArena oldArena) {
        clearBox(
                level,
                oldArena.getBorderMinX(),
                oldArena.getBorderMinY(),
                oldArena.getBorderMinZ(),
                oldArena.getBorderMaxX(),
                oldArena.getBorderMaxY(),
                oldArena.getBorderMaxZ()
        );
    }

    public static void buildWaitingLobby(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int baseY = center.getY() + size.getLobbyOffsetY();
        int radius = size.getLobbyRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean border = Math.abs(dx) == radius || Math.abs(dz) == radius;
                BlockPos floorPos = new BlockPos(center.getX() + dx, baseY, center.getZ() + dz);
                level.setBlock(
                        floorPos,
                        (border ? Blocks.SMOOTH_STONE : Blocks.STAINED_GLASS.white()).defaultBlockState(),
                        Block.UPDATE_CLIENTS
                );
                if (border) {
                    for (int dy = 1; dy <= 3; dy++) {
                        level.setBlock(
                                floorPos.above(dy),
                                (dy == 1 ? Blocks.STONE_BRICKS : Blocks.STAINED_GLASS.lightGray()).defaultBlockState(),
                                Block.UPDATE_CLIENTS
                        );
                    }
                } else {
                    for (int dy = 1; dy <= 4; dy++) {
                        level.setBlock(floorPos.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    public static void clearWaitingLobby(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int baseY = center.getY() + size.getLobbyOffsetY();
        int radius = size.getLobbyRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(
                            new BlockPos(center.getX() + dx, baseY + dy, center.getZ() + dz),
                            Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS
                    );
                }
            }
        }
    }

    /**
     * Removes all blocks placed by players during the match, restores all 4 team beds,
     * and rebuilds the Waiting Lobby.
     */
    public static void resetArenaBlocks(ServerLevel level, BedWarsArena arena) {
        for (BlockPos pos : arena.getPlayerPlacedBlocks()) {
            if (!arena.isOnNothingBorder(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        arena.clearPlayerPlacedTracking();
        clearTeamChests(level, arena);
        restoreBeds(level, arena);
        buildWaitingLobby(level, arena.getCenter(), arena.getMapSize());
    }

    public static void clearTeamChests(ServerLevel level, BedWarsArena arena) {
        if (level == null || arena == null) {
            return;
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            BlockPos ic = base.islandCenter();
            for (int dx = -14; dx <= 14; dx++) {
                for (int dy = -2; dy <= 5; dy++) {
                    for (int dz = -14; dz <= 14; dz++) {
                        m.set(ic.getX() + dx, ic.getY() + dy, ic.getZ() + dz);
                        BlockState bs = level.getBlockState(m);
                        if (bs.is(Blocks.CHEST) || bs.is(Blocks.TRAPPED_CHEST)) {
                            var be = level.getBlockEntity(m);
                            if (be instanceof net.minecraft.world.Container cont) {
                                cont.clearContent();
                            }
                        }
                    }
                }
            }
        }
    }

    private static void placeProcedural1v1Chests(ServerLevel level, Map<BedWarsTeamColor, BedWarsArena.TeamBase> bases) {
        for (BedWarsArena.TeamBase base : bases.values()) {
            Direction fwd = base.bedFacing();
            BlockPos ic = base.islandCenter();
            BlockPos itemBlk = BlockPos.containing(base.itemShopPos());
            BlockPos upgBlk = BlockPos.containing(base.upgradeShopPos());
            Direction inwardFromItem = horizontalToward(itemBlk, ic);
            Direction inwardFromUpg = horizontalToward(upgBlk, ic);

            BlockPos teamChestPos = itemBlk.relative(fwd).relative(inwardFromItem);
            BlockPos enderChestPos = upgBlk.relative(fwd).relative(inwardFromUpg);

            placeBaseChest(level, teamChestPos, false, inwardFromItem);
            placeBaseChest(level, enderChestPos, true, inwardFromUpg);
        }
    }

    private static void placeBaseChest(ServerLevel level, BlockPos pos, boolean enderChest, Direction facing) {
        if (level.getBlockState(pos.below()).isAir()) {
            level.setBlock(pos.below(), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockState state = enderChest
                ? Blocks.ENDER_CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.EnderChestBlock.FACING, facing)
                : Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, facing);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static Direction horizontalToward(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    public static void restoreBeds(ServerLevel level, BedWarsArena arena) {
        for (BedWarsArena.TeamBase base : arena.getBases().values()) {
            placeBed(level, base.bedFootPos(), base.bedHeadPos(), base.bedFacing(), base.color().getBedBlock());
        }
    }

    private static void clearInteriorInsideBorder(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        int r = size.getBorderRadius();
        int minX = center.getX() - r + 1;
        int maxX = center.getX() + r - 1;
        int minY = center.getY() + size.getBorderMinYOffset() + 1;
        int maxY = center.getY() + size.getBorderMaxYOffset() - 1;
        int minZ = center.getZ() - r + 1;
        int maxZ = center.getZ() + r - 1;
        clearBox(level, minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static void buildNothingBlockBorder(ServerLevel level, BlockPos center, BedWarsMapSize size) {
        if (FinlandiaBlocks.NOTHING_BLOCK == null) {
            return;
        }
        BlockState nothing = FinlandiaBlocks.NOTHING_BLOCK.defaultBlockState();
        int r = size.getBorderRadius();
        int minX = center.getX() - r;
        int maxX = center.getX() + r;
        int minY = center.getY() + size.getBorderMinYOffset();
        int maxY = center.getY() + size.getBorderMaxYOffset();
        int minZ = center.getZ() - r;
        int maxZ = center.getZ() + r;

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                m.set(x, minY, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(x, maxY, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                } else if (level.getBrightness(LightLayer.SKY, m.below()) < 15) {
                    level.setBlock(m, air, FAST_PLACE_FLAGS);
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                m.set(x, y, minZ);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(x, y, maxZ);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }

        for (int z = minZ + 1; z <= maxZ - 1; z++) {
            for (int y = minY + 1; y <= maxY - 1; y++) {
                m.set(minX, y, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
                m.set(maxX, y, z);
                if (!level.getBlockState(m).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                    level.setBlock(m, nothing, FAST_PLACE_FLAGS);
                }
            }
        }
    }

    private static void clearBox(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int minChunkX = x1 >> 4;
        int maxChunkX = x2 >> 4;
        int minChunkZ = z1 >> 4;
        int maxChunkZ = z2 >> 4;
        int minSecY = y1 >> 4;
        int maxSecY = y2 >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            int bx1 = Math.max(x1, cx << 4);
            int bx2 = Math.min(x2, (cx << 4) + 15);
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                int bz1 = Math.max(z1, cz << 4);
                int bz2 = Math.min(z2, (cz << 4) + 15);
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int sy = minSecY; sy <= maxSecY; sy++) {
                    int secIdx = chunk.getSectionIndexFromSectionY(sy);
                    if (secIdx < 0 || secIdx >= sections.length) {
                        continue;
                    }
                    LevelChunkSection sec = sections[secIdx];
                    if (sec == null || sec.hasOnlyAir()) {
                        continue;
                    }
                    int by1 = Math.max(y1, sy << 4);
                    int by2 = Math.min(y2, (sy << 4) + 15);
                    for (int x = bx1; x <= bx2; x++) {
                        for (int z = bz1; z <= bz2; z++) {
                            for (int y = by1; y <= by2; y++) {
                                m.set(x, y, z);
                                if (!level.getBlockState(m).isAir()) {
                                    level.setBlock(m, air, FAST_PLACE_FLAGS);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void placeBed(
            ServerLevel level,
            BlockPos footPos,
            BlockPos headPos,
            Direction facing,
            Block bedBlock
    ) {
        BlockState footState = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, facing)
                .setValue(BedBlock.PART, BedPart.FOOT)
                .setValue(BedBlock.OCCUPIED, false);
        BlockState headState = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, facing)
                .setValue(BedBlock.PART, BedPart.HEAD)
                .setValue(BedBlock.OCCUPIED, false);
        level.setBlock(footPos, footState, FAST_PLACE_FLAGS);
        level.setBlock(headPos, headState, FAST_PLACE_FLAGS);
    }
}
