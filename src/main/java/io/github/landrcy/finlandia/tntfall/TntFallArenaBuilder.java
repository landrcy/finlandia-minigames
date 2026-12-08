package io.github.landrcy.finlandia.tntfall;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Builds the 3 themed multi-layered gravity-island arenas for <b>TNT Fall</b> inside {@code finlandia:tnt_fall}:
 * <ul>
 *   <li><b>Desert Dunes (Small · 4P)</b>: Sand &amp; Red Sand layered mesas (2 starter decks + 3-deck Pyramid Mid Crater)</li>
 *   <li><b>Volcanic Ash (Classic · 8P)</b>: Gravel &amp; Ash concrete-powder cliffs (2 starter decks + 3-deck Caldera Mid)</li>
 *   <li><b>Rainbow Powder (Mega · 12P)</b>: Vibrant concentric Concrete Powder rings (3 starter decks + 3-deck Prismatic Mid)</li>
 * </ul>
 *
 * <p>Over 97% of every island deck consists of <b>pure unsupported floating {@link FallingBlock} columns</b>
 * hovering directly over open void air (placed with {@link Block#UPDATE_SKIP_ON_PLACE}), dripping sand-dust
 * particles beneath them and poised to unleash massive cascading landslides the instant an explosion, pickaxe,
 * falling debris from an upper deck, or Island Collapse tremor disturbs them! Only minimal 1-block fragile
 * {@link Blocks#TINTED_GLASS} anchor pins sit directly beneath chests and each starter drop-cage center.</p>
 */
public final class TntFallArenaBuilder {

    public static final BlockPos ARENA_ORIGIN = new BlockPos(0, 120, 0);
    public static final int LOBBY_OFFSET_Y = 38;
    public static final int DECK_SPACING_Y = 7;
    public static final int VOID_Y = ARENA_ORIGIN.getY() - 36;
    private static final int WIPE_RADIUS = 72;
    private static final int WIPE_MIN_Y = ARENA_ORIGIN.getY() - 45;
    private static final int WIPE_MAX_Y = ARENA_ORIGIN.getY() + LOBBY_OFFSET_Y + 14;

    public static final Block SUPPORT_BLOCK = Blocks.TINTED_GLASS;

    public record ChestAnchor(BlockPos pos, TntFallLootTable.ChestTier tier) {}

    public record BuiltArena(
            TntFallMapSize mapSize,
            BlockPos origin,
            Vec3 lobbySpawn,
            List<Vec3> cageSpawns,
            List<BlockPos> cageCenters,
            List<ChestAnchor> chests,
            List<BlockPos> collapseOrderColumns,
            Set<BlockPos> supportSet
    ) {
        /** Fraction of deck columns backed by a minimal support pin (target &lt; 0.08, i.e., &gt;92% pure floating gravity!). */
        public double supportRatio() {
            return collapseOrderColumns.isEmpty() ? 0.0 : (double) supportSet.size() / (double) collapseOrderColumns.size();
        }
    }

    private static final Block[] RAINBOW_POWDERS = {
            Blocks.CONCRETE_POWDER.magenta(),
            Blocks.CONCRETE_POWDER.pink(),
            Blocks.CONCRETE_POWDER.orange(),
            Blocks.CONCRETE_POWDER.yellow(),
            Blocks.CONCRETE_POWDER.lime(),
            Blocks.CONCRETE_POWDER.cyan(),
            Blocks.CONCRETE_POWDER.lightBlue(),
            Blocks.CONCRETE_POWDER.purple()
    };

    private TntFallArenaBuilder() {}

    public static boolean isSupportBlock(BlockState state) {
        return state != null && state.is(SUPPORT_BLOCK);
    }

    public static boolean isGravityBlock(BlockState state) {
        return state != null && state.getBlock() instanceof FallingBlock;
    }

    public static BuiltArena buildArena(ServerLevel level, TntFallMapSize mapSize) {
        int ox = ARENA_ORIGIN.getX();
        int oy = ARENA_ORIGIN.getY();
        int oz = ARENA_ORIGIN.getZ();

        // 1. Clean wipe of previous arena blocks & stray entities (falling blocks, primed TNT, item drops)
        clearArenaFast(level, ox, oz);
        AABB entityBox = new AABB(
                ox - WIPE_RADIUS - 10, WIPE_MIN_Y - 20, oz - WIPE_RADIUS - 10,
                ox + WIPE_RADIUS + 10, WIPE_MAX_Y + 16, oz + WIPE_RADIUS + 10
        );
        for (Entity e : level.getEntities((Entity) null, entityBox, ent -> !(ent instanceof Player))) {
            e.discard();
        }

        List<ChestAnchor> chests = new ArrayList<>();
        Set<BlockPos> supportSet = new HashSet<>();
        Set<BlockPos> columnSeen = new HashSet<>();
        List<BlockPos> starterColumns = new ArrayList<>();
        List<BlockPos> midColumns = new ArrayList<>();

        // 2. Build Multi-Layered Giant Mid Crater (3 stacked PURE FLOATING gravity decks on ALL 3 maps!)
        // Deck 0: Crater Rim with open central oculus shaft so players can bomb straight down onto lower decks!
        buildGravityDeck(level, ox, oy + 1, oz, 12.2, 4.2, mapSize, 0, true, midColumns, columnSeen);
        // Deck 1: Middle Blast Ring (smaller central shaft)
        buildGravityDeck(level, ox, oy + 1 - DECK_SPACING_Y, oz, 10.2, 2.2, mapSize, 1, true, midColumns, columnSeen);
        // Deck 2: Deep Core Vault (solid floor catching anyone who drops through!)
        buildGravityDeck(level, ox, oy + 1 - DECK_SPACING_Y * 2, oz, 8.2, 0.0, mapSize, 2, true, midColumns, columnSeen);

        // Place Mid Chests across all 3 stacked decks (each with a single fragile 1-block pin directly beneath its column)
        for (int k = 0; k < 4; k++) {
            double ang = Math.toRadians(k * 90.0 + 45.0);
            int cx0 = ox + (int) Math.round(Math.cos(ang) * 8.0);
            int cz0 = oz + (int) Math.round(Math.sin(ang) * 8.0);
            placeChestWithPin(level, new BlockPos(cx0, oy + 3, cz0), facingToward(cx0, cz0, ox, oz),
                    TntFallLootTable.ChestTier.MID, chests, supportSet);

            int cx1 = ox + (int) Math.round(Math.cos(ang + Math.PI / 4.0) * 6.0);
            int cz1 = oz + (int) Math.round(Math.sin(ang + Math.PI / 4.0) * 6.0);
            placeChestWithPin(level, new BlockPos(cx1, oy + 3 - DECK_SPACING_Y, cz1), facingToward(cx1, cz1, ox, oz),
                    TntFallLootTable.ChestTier.MID, chests, supportSet);
        }
        // Deep Core Vault bonus Mid chests
        placeChestWithPin(level, new BlockPos(ox - 3, oy + 3 - DECK_SPACING_Y * 2, oz), Direction.EAST,
                TntFallLootTable.ChestTier.MID, chests, supportSet);
        placeChestWithPin(level, new BlockPos(ox + 3, oy + 3 - DECK_SPACING_Y * 2, oz), Direction.WEST,
                TntFallLootTable.ChestTier.MID, chests, supportSet);

        // 3. Build Multi-Layered Starter Islands + Glass Drop Cages around the ring!
        int players = mapSize.getMaxPlayers();
        int ringR = mapSize.getRingRadius();
        int starterDecks = mapSize.getStarterDecks();
        List<Vec3> cageSpawns = new ArrayList<>(players);
        List<BlockPos> cageCenters = new ArrayList<>(players);

        for (int i = 0; i < players; i++) {
            double ang = (2.0 * Math.PI * i) / players;
            int ix = ox + (int) Math.round(Math.sin(ang) * ringR);
            int iz = oz + (int) Math.round(-Math.cos(ang) * ringR);
            double toMidX = -Math.sin(ang);
            double toMidZ = Math.cos(ang);
            double perpX = -toMidZ;
            double perpZ = toMidX;

            for (int d = 0; d < starterDecks; d++) {
                int deckY = oy - d * DECK_SPACING_Y;
                double rad = d == 0 ? 5.6 : (d == 1 ? 5.0 : 4.4);
                buildGravityDeck(level, ix, deckY, iz, rad, 0.0, mapSize, d + i, false, starterColumns, columnSeen);

                // Chests on each deck (1 tiny fragile pin directly under each chest column only!)
                if (d == 0) {
                    // Single 1x1 landing pin directly below the drop-cage center; rest of deck is pure floating sand!
                    placeSupportPin(level, new BlockPos(ix, deckY - 1, iz), supportSet);

                    int c1x = ix + (int) Math.round(perpX * 3.0 - toMidX * 1.5);
                    int c1z = iz + (int) Math.round(perpZ * 3.0 - toMidZ * 1.5);
                    int c2x = ix + (int) Math.round(-perpX * 3.0 - toMidX * 1.5);
                    int c2z = iz + (int) Math.round(-perpZ * 3.0 - toMidZ * 1.5);
                    placeChestWithPin(level, new BlockPos(c1x, deckY + 2, c1z), facingToward(c1x, c1z, ix, iz),
                            TntFallLootTable.ChestTier.STARTER, chests, supportSet);
                    placeChestWithPin(level, new BlockPos(c2x, deckY + 2, c2z), facingToward(c2x, c2z, ix, iz),
                            TntFallLootTable.ChestTier.STARTER, chests, supportSet);
                } else {
                    int cx = ix + (int) Math.round(-toMidX * 2.0);
                    int cz = iz + (int) Math.round(-toMidZ * 2.0);
                    placeChestWithPin(level, new BlockPos(cx, deckY + 2, cz), facingToward(cx, cz, ix, iz),
                            TntFallLootTable.ChestTier.STARTER, chests, supportSet);
                }
            }

            // Glass Launch Cage suspended cleanly above starter island top deck!
            BlockPos cageCenter = new BlockPos(ix, oy + 8, iz);
            buildGlassCage(level, cageCenter, mapSize);
            cageCenters.add(cageCenter);
            cageSpawns.add(new Vec3(ix + 0.5, oy + 9.0, iz + 0.5));
        }

        // 4. Build Lobby Sky-Glass Deck overhead overlooking the entire crumbling arena
        int lobbyY = oy + LOBBY_OFFSET_Y;
        buildLobbyPlatform(level, ox, lobbyY, oz, mapSize);
        Vec3 lobbySpawn = new Vec3(ox + 0.5, lobbyY + 1.0, oz + 0.5);

        // 5. Sort ALL gravity columns outside-in: outermost starter island rims FIRST -> inner starter -> outer Mid -> inner Mid!
        Comparator<BlockPos> outsideIn = Comparator
                .comparingDouble((BlockPos p) -> -Math.hypot(p.getX() - ox, p.getZ() - oz))
                .thenComparingInt(p -> -p.getY());
        starterColumns.sort(outsideIn);
        midColumns.sort(outsideIn);
        List<BlockPos> collapseOrder = new ArrayList<>(starterColumns.size() + midColumns.size());
        collapseOrder.addAll(starterColumns);
        collapseOrder.addAll(midColumns);

        return new BuiltArena(
                mapSize,
                ARENA_ORIGIN,
                lobbySpawn,
                cageSpawns,
                cageCenters,
                chests,
                collapseOrder,
                supportSet
        );
    }

    /** Breaks all starter glass cages cleanly when the 3-second drop countdown finishes. */
    public static void openAllCages(ServerLevel level, BuiltArena arena) {
        if (arena == null) return;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos cc : arena.cageCenters()) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = 0; dy <= 4; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos p = cc.offset(dx, dy, dz);
                        if (!level.getBlockState(p).isAir()) {
                            level.setBlock(p, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
            }
        }
    }

    private static void buildGravityDeck(
            ServerLevel level,
            int cx,
            int deckY,
            int cz,
            double outerR,
            double innerHoleR,
            TntFallMapSize mapSize,
            int layerSeed,
            boolean isMid,
            List<BlockPos> columnList,
            Set<BlockPos> columnSeen
    ) {
        int ir = (int) Math.ceil(outerR) + 1;
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double dist = Math.hypot(dx, dz);
                double edgeJitter = (hash2(cx + dx, cz + dz, 31 + layerSeed * 13) - 0.5) * 0.9;
                if (dist > outerR + edgeJitter) continue;
                if (innerHoleR > 0.1 && dist < innerHoleR) continue;

                int wx = cx + dx;
                int wz = cz + dz;
                BlockPos lowerPos = new BlockPos(wx, deckY, wz);

                // 2-block-thick PURE UNSUPPORTED FLOATING gravity deck (no support glass underneath — open void air!)
                Block lowerBlk = pickGravityBlock(mapSize, wx, wz, dist, outerR, layerSeed, false, isMid);
                Block topBlk = pickGravityBlock(mapSize, wx, wz, dist, outerR, layerSeed, true, isMid);
                setFloating(level, lowerPos, lowerBlk.defaultBlockState());
                setFloating(level, new BlockPos(wx, deckY + 1, wz), topBlk.defaultBlockState());
                if (columnSeen.add(lowerPos)) {
                    columnList.add(lowerPos);
                }
            }
        }
    }

    private static Block pickGravityBlock(
            TntFallMapSize mapSize,
            int wx,
            int wz,
            double dist,
            double outerR,
            int seed,
            boolean isTop,
            boolean isMid
    ) {
        double h = hash2(wx, wz, seed * 17 + (isTop ? 7 : 3));
        return switch (mapSize) {
            case SMALL_DUNES -> {
                if (isMid && dist < outerR * 0.55) {
                    yield h < 0.5 ? Blocks.RED_SAND : Blocks.CONCRETE_POWDER.orange();
                }
                if (isTop) {
                    yield h < 0.58 ? Blocks.SAND : (h < 0.84 ? Blocks.CONCRETE_POWDER.yellow() : Blocks.RED_SAND);
                }
                yield h < 0.65 ? Blocks.RED_SAND : Blocks.SAND;
            }
            case CLASSIC_VOLCANIC -> {
                if (isMid && dist < outerR * 0.52) {
                    yield h < 0.45 ? Blocks.CONCRETE_POWDER.red() : (h < 0.78 ? Blocks.CONCRETE_POWDER.orange() : Blocks.CONCRETE_POWDER.black());
                }
                if (isTop) {
                    yield h < 0.48 ? Blocks.GRAVEL : (h < 0.76 ? Blocks.CONCRETE_POWDER.gray() : (h < 0.90 ? Blocks.CONCRETE_POWDER.black() : Blocks.CONCRETE_POWDER.red()));
                }
                yield h < 0.55 ? Blocks.CONCRETE_POWDER.black() : Blocks.GRAVEL;
            }
            case MEGA_RAINBOW -> {
                int band = Math.abs((int) Math.floor(dist * 0.85) + seed + (isTop ? 0 : 2)) % RAINBOW_POWDERS.length;
                yield RAINBOW_POWDERS[band];
            }
        };
    }

    private static void buildGlassCage(ServerLevel level, BlockPos center, TntFallMapSize mapSize) {
        Block glass = switch (mapSize) {
            case SMALL_DUNES -> Blocks.STAINED_GLASS.yellow();
            case CLASSIC_VOLCANIC -> Blocks.STAINED_GLASS.red();
            case MEGA_RAINBOW -> Blocks.STAINED_GLASS.magenta();
        };
        BlockState g = glass.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setFast(level, center.offset(dx, 0, dz), g);
                for (int dy = 1; dy <= 3; dy++) {
                    boolean wall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    setFast(level, center.offset(dx, dy, dz), wall ? g : air);
                }
            }
        }
    }

    private static void buildLobbyPlatform(ServerLevel level, int ox, int ly, int oz, TntFallMapSize mapSize) {
        Block accent = switch (mapSize) {
            case SMALL_DUNES -> Blocks.STAINED_GLASS.yellow();
            case CLASSIC_VOLCANIC -> Blocks.STAINED_GLASS.red();
            case MEGA_RAINBOW -> Blocks.STAINED_GLASS.magenta();
        };
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 6.3) continue;
                boolean rim = d >= 5.2;
                setFast(level, new BlockPos(ox + dx, ly, oz + dz),
                        (rim ? accent : Blocks.STAINED_GLASS.lightGray()).defaultBlockState());
                if (rim) {
                    setFast(level, new BlockPos(ox + dx, ly + 1, oz + dz), Blocks.GLASS_PANE.defaultBlockState());
                }
            }
        }
        setFast(level, new BlockPos(ox, ly, oz), Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void placeSupportPin(ServerLevel level, BlockPos pinPos, Set<BlockPos> supportSet) {
        setFloating(level, pinPos, SUPPORT_BLOCK.defaultBlockState());
        supportSet.add(pinPos.immutable());
    }

    private static void placeChestWithPin(
            ServerLevel level,
            BlockPos pos,
            Direction facing,
            TntFallLootTable.ChestTier tier,
            List<ChestAnchor> chests,
            Set<BlockPos> supportSet
    ) {
        // Anchor ONLY the single 1x1 column directly beneath this chest (deckY - 1 = pos.below(3))!
        placeSupportPin(level, pos.below(3), supportSet);
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        chests.add(new ChestAnchor(pos, tier));
    }

    private static Direction facingToward(int fx, int fz, int tx, int tz) {
        int dx = tx - fx;
        int dz = tz - fz;
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static void setFast(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Places a pure floating FallingBlock (or anchor pin) WITHOUT invoking onPlace gravity ticks! */
    private static void setFloating(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
    }

    private static void clearArenaFast(ServerLevel level, int ox, int oz) {
        int minCx = (ox - WIPE_RADIUS) >> 4;
        int maxCx = (ox + WIPE_RADIUS) >> 4;
        int minCz = (oz - WIPE_RADIUS) >> 4;
        int maxCz = (oz + WIPE_RADIUS) >> 4;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinY = chunk.getMinY();
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec == null || sec.hasOnlyAir()) continue;
                    int secY = chunkMinY + (si << 4);
                    if (secY + 15 < WIPE_MIN_Y || secY > WIPE_MAX_Y) continue;
                    int y0 = Math.max(0, WIPE_MIN_Y - secY);
                    int y1 = Math.min(15, WIPE_MAX_Y - secY);
                    for (int ly = y0; ly <= y1; ly++) {
                        int wy = secY + ly;
                        for (int lx = 0; lx < 16; lx++) {
                            for (int lz = 0; lz < 16; lz++) {
                                if (!sec.getBlockState(lx, ly, lz).isAir()) {
                                    level.setBlock(cursor.set(baseX + lx, wy, baseZ + lz),
                                            air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static double hash2(int x, int z, int seed) {
        long h = x * 374761393L + z * 668265263L + seed * 1442695041L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 0xFFFFL) / 65536.0;
    }
}
