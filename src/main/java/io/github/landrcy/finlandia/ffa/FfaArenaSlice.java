package io.github.landrcy.finlandia.ffa;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable descriptor for a randomly generated <b>16×16 chunk (256 chunks = 256×256 blocks)</b>
 * FFA floating world cutout suspended inside pure void, copied cleanly from a random
 * {@code 16×16} Overworld noise coordinate ({@link #sourceOriginChunkX()}, {@link #sourceOriginChunkZ()}).
 */
public record FfaArenaSlice(
        int rotationNumber,
        int originChunkX,
        int originChunkZ,
        int sourceOriginChunkX,
        int sourceOriginChunkZ,
        int minSurfaceY,
        int maxSurfaceY
) {
    public static final int CHUNKS_PER_SIDE = 16;
    public static final int TOTAL_CHUNKS = CHUNKS_PER_SIDE * CHUNKS_PER_SIDE; // Exact 16×16 = 256 chunks!
    public static final int SIZE_BLOCKS = CHUNKS_PER_SIDE * 16; // 256 blocks per side
    public static final int SKY_DROP_HEIGHT_ABOVE_TERRAIN = 64;

    public FfaArenaSlice(int rotationNumber, int originChunkX, int originChunkZ, int minSurfaceY, int maxSurfaceY) {
        this(rotationNumber, originChunkX, originChunkZ, originChunkX, originChunkZ, minSurfaceY, maxSurfaceY);
    }

    public int minBlockX() {
        return originChunkX << 4;
    }

    public int maxBlockX() {
        return ((originChunkX + CHUNKS_PER_SIDE) << 4) - 1;
    }

    public int minBlockZ() {
        return originChunkZ << 4;
    }

    public int maxBlockZ() {
        return ((originChunkZ + CHUNKS_PER_SIDE) << 4) - 1;
    }

    public double centerX() {
        return minBlockX() + (SIZE_BLOCKS / 2.0);
    }

    public double centerZ() {
        return minBlockZ() + (SIZE_BLOCKS / 2.0);
    }

    public int skyDropY() {
        return Math.min(305, Math.max(135, maxSurfaceY + SKY_DROP_HEIGHT_ABOVE_TERRAIN));
    }

    public List<ChunkPos> getChunks() {
        List<ChunkPos> chunks = new ArrayList<>(TOTAL_CHUNKS);
        for (int dx = 0; dx < CHUNKS_PER_SIDE; dx++) {
            for (int dz = 0; dz < CHUNKS_PER_SIDE; dz++) {
                chunks.add(new ChunkPos(originChunkX + dx, originChunkZ + dz));
            }
        }
        return chunks;
    }

    public boolean isBlockInside(BlockPos pos) {
        return pos.getX() >= minBlockX() && pos.getX() <= maxBlockX()
                && pos.getZ() >= minBlockZ() && pos.getZ() <= maxBlockZ();
    }

    public boolean isPositionInside(double x, double z) {
        return x >= minBlockX() + 0.3 && x <= maxBlockX() + 0.7
                && z >= minBlockZ() + 0.3 && z <= maxBlockZ() + 0.7;
    }

    /**
     * Picks a randomized sky-drop coordinate safely inside the inner 180×180 core of the 16×16 chunk
     * (256×256 block) arena so the player glides smoothly down anywhere over the terrain.
     */
    public Vec3 pickSkyDropPos(RandomSource rng) {
        double offsetX = (rng.nextDouble() - 0.5) * 180.0;
        double offsetZ = (rng.nextDouble() - 0.5) * 180.0;
        return new Vec3(centerX() + offsetX, skyDropY(), centerZ() + offsetZ);
    }

    public float yawTowardCenter(Vec3 pos) {
        double dx = centerX() - pos.x;
        double dz = centerZ() - pos.z;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
