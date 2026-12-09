package io.github.landrcy.finlandia.kitevolution;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Builds and cleanly resets the <b>Kit Evolution FFA</b> Stone Baseplate arena in
 * {@code finlandia:kit_evolution}:
 * <ul>
 *   <li>Clean open <b>49×49 Stone Baseplate</b> at {@code Y = 80} (zero walls/borders!)</li>
 *   <li>Bedrock foundation at {@code Y = 78} + Cobblestone sub-layer at {@code Y = 79}</li>
 *   <li>Elevated <b>15×15 Glass Lobby &amp; Spectator Deck</b> at {@code Y = 98} overlooking the entire baseplate</li>
 *   <li>Fast full arena restoration between every round (wipes placed blocks, liquids, fire, TNT craters &amp; stray entities)</li>
 * </ul>
 */
public final class KitEvolutionArenaBuilder {

    public static final int BASE_Y = 80;
    public static final int HALF_SIZE = 24; // 49x49 baseplate (-24..+24)
    public static final int LOBBY_Y = 98;
    public static final int LOBBY_HALF = 7; // 15x15 glass viewing deck
    public static final int VOID_DEATH_Y = 62;
    public static final double SPAWN_RING_RADIUS = 14.5;

    private static final int CLEAR_MAX_Y = LOBBY_Y - 1;
    private static final int CLEAR_HALF = HALF_SIZE + 8;

    private KitEvolutionArenaBuilder() {}

    public static Vec3 getLobbySpawn() {
        return new Vec3(0.5, LOBBY_Y + 1.0, 0.5);
    }

    public static Vec3 getEditorSpawn() {
        return new Vec3(0.5, BASE_Y + 1.0, 0.5);
    }

    public static Vec3 getRingSpawn(int index, int total) {
        int count = Math.max(1, total);
        double angle = (2.0 * Math.PI * index) / count;
        double x = 0.5 + Math.cos(angle) * SPAWN_RING_RADIUS;
        double z = 0.5 + Math.sin(angle) * SPAWN_RING_RADIUS;
        return new Vec3(x, BASE_Y + 1.0, z);
    }

    public static float getYawFacingCenter(Vec3 pos) {
        double dx = 0.5 - pos.x;
        double dz = 0.5 - pos.z;
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    public static AABB getArenaEntityBounds() {
        return new AABB(
                -CLEAR_HALF - 16, VOID_DEATH_Y - 24, -CLEAR_HALF - 16,
                CLEAR_HALF + 16, LOBBY_Y + 24, CLEAR_HALF + 16
        );
    }

    /**
     * Builds the Stone Baseplate and overhead Glass Lobby Deck (idempotent, fast on empty void).
     */
    public static void buildFullArena(ServerLevel level) {
        if (level == null) return;
        placeStoneBaseplate(level);
        buildLobbyDeck(level);
    }

    /**
     * Rebuilds the 49×49 Stone Baseplate and clears all player-built blocks, liquids, fire,
     * and craters between FFA rounds!
     */
    public static void rebuildBaseplate(ServerLevel level) {
        if (level == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Wipe buildable airspace above and slightly outside the baseplate
        for (int x = -CLEAR_HALF; x <= CLEAR_HALF; x++) {
            for (int z = -CLEAR_HALF; z <= CLEAR_HALF; z++) {
                boolean onPlate = Math.abs(x) <= HALF_SIZE && Math.abs(z) <= HALF_SIZE;
                for (int y = BASE_Y + 1; y <= CLEAR_MAX_Y; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                    }
                }
                if (!onPlate) {
                    for (int y = BASE_Y - 2; y <= BASE_Y; y++) {
                        pos.set(x, y, z);
                        if (!level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        // 2. Restore solid 49×49 Stone Baseplate
        placeStoneBaseplate(level);
    }

    private static void placeStoneBaseplate(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState chiseled = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();

        for (int x = -HALF_SIZE; x <= HALF_SIZE; x++) {
            for (int z = -HALF_SIZE; z <= HALF_SIZE; z++) {
                boolean border = Math.abs(x) == HALF_SIZE || Math.abs(z) == HALF_SIZE;
                boolean innerTrim = Math.abs(x) == HALF_SIZE - 1 || Math.abs(z) == HALF_SIZE - 1;
                boolean center = Math.abs(x) <= 1 && Math.abs(z) <= 1;
                boolean cross = (x == 0 || z == 0) && Math.abs(x) <= 4 && Math.abs(z) <= 4;

                BlockState top;
                if (center) {
                    top = (x == 0 && z == 0) ? chiseled : smoothStone;
                } else if (border) {
                    top = stoneBricks;
                } else if (innerTrim || cross) {
                    top = smoothStone;
                } else {
                    top = stone;
                }

                pos.set(x, BASE_Y - 2, z);
                setIfDiff(level, pos, bedrock);
                pos.set(x, BASE_Y - 1, z);
                setIfDiff(level, pos, cobble);
                pos.set(x, BASE_Y, z);
                setIfDiff(level, pos, top);
            }
        }
    }

    private static void buildLobbyDeck(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState glass = Blocks.STAINED_GLASS.lightGray().defaultBlockState();
        BlockState trim = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState rail = Blocks.STAINED_GLASS_PANE.white().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int x = -LOBBY_HALF; x <= LOBBY_HALF; x++) {
            for (int z = -LOBBY_HALF; z <= LOBBY_HALF; z++) {
                boolean edge = Math.abs(x) == LOBBY_HALF || Math.abs(z) == LOBBY_HALF;
                boolean corner = Math.abs(x) == LOBBY_HALF && Math.abs(z) == LOBBY_HALF;

                pos.set(x, LOBBY_Y, z);
                setIfDiff(level, pos, corner ? lantern : (edge ? trim : glass));

                pos.set(x, LOBBY_Y + 1, z);
                setIfDiff(level, pos, edge ? rail : air);

                for (int y = LOBBY_Y + 2; y <= LOBBY_Y + 4; y++) {
                    pos.set(x, y, z);
                    setIfDiff(level, pos, air);
                }
            }
        }
    }

    public static void clearArenaEntities(ServerLevel level) {
        if (level == null) return;
        for (Entity e : level.getEntities((Entity) null, getArenaEntityBounds(), ent -> !(ent instanceof Player))) {
            e.discard();
        }
    }

    private static void setIfDiff(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }
}
