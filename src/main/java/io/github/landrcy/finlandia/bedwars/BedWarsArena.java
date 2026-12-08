package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.ArenaLaunchPad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Spatial geometry, spawns, beds, villagers, generators, launch pads, and Hypixel-style protection zones
 * for a BedWars arena.
 */
public final class BedWarsArena {

    public static final double SPAWN_PROTECT_RADIUS_SQ = 3.0 * 3.0;
    public static final double FORGE_PROTECT_RADIUS_SQ = 2.8 * 2.8;
    public static final double VILLAGER_PROTECT_RADIUS_SQ = 2.5 * 2.5;
    public static final double GEN_PROTECT_RADIUS_SQ = 2.8 * 2.8;

    public record TeamBase(
            BedWarsTeamColor color,
            BlockPos islandCenter,
            Vec3 spawnPos,
            float spawnYaw,
            Vec3 forgePos,
            BlockPos bedFootPos,
            BlockPos bedHeadPos,
            Direction bedFacing,
            Vec3 itemShopPos,
            float itemShopYaw,
            Vec3 upgradeShopPos,
            float upgradeShopYaw
    ) {}

    private final String name;
    private final ResourceKey<Level> dimension;
    private final BedWarsMapSize mapSize;
    private final BlockPos center;
    private final Vec3 lobbySpawn;
    private final Map<BedWarsTeamColor, TeamBase> bases;
    private final List<BlockPos> diamondGenerators;
    private final List<BlockPos> emeraldGenerators;
    private final List<ArenaLaunchPad> launchPads;
    private final Set<BlockPos> playerPlacedBlocks = new HashSet<>();

    public BedWarsArena(
            String name,
            ResourceKey<Level> dimension,
            BlockPos center,
            Vec3 lobbySpawn,
            Map<BedWarsTeamColor, TeamBase> bases,
            List<BlockPos> diamondGenerators,
            List<BlockPos> emeraldGenerators
    ) {
        this(name, dimension, BedWarsMapSize.DEFAULT, center, lobbySpawn, bases, diamondGenerators, emeraldGenerators, List.of());
    }

    public BedWarsArena(
            String name,
            ResourceKey<Level> dimension,
            BedWarsMapSize mapSize,
            BlockPos center,
            Vec3 lobbySpawn,
            Map<BedWarsTeamColor, TeamBase> bases,
            List<BlockPos> diamondGenerators,
            List<BlockPos> emeraldGenerators
    ) {
        this(name, dimension, mapSize, center, lobbySpawn, bases, diamondGenerators, emeraldGenerators, List.of());
    }

    public BedWarsArena(
            String name,
            ResourceKey<Level> dimension,
            BedWarsMapSize mapSize,
            BlockPos center,
            Vec3 lobbySpawn,
            Map<BedWarsTeamColor, TeamBase> bases,
            List<BlockPos> diamondGenerators,
            List<BlockPos> emeraldGenerators,
            List<ArenaLaunchPad> launchPads
    ) {
        this.name = name;
        this.dimension = dimension;
        this.mapSize = mapSize == null ? BedWarsMapSize.DEFAULT : mapSize;
        this.center = center.immutable();
        this.lobbySpawn = lobbySpawn;
        this.bases = new EnumMap<>(bases);
        this.diamondGenerators = List.copyOf(diamondGenerators);
        this.emeraldGenerators = List.copyOf(emeraldGenerators);
        this.launchPads = launchPads == null ? List.of() : List.copyOf(launchPads);
    }

    public String getName() {
        return name;
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public BedWarsMapSize getMapSize() {
        return mapSize;
    }

    public BlockPos getCenter() {
        return center;
    }

    public Vec3 getLobbySpawn() {
        return lobbySpawn;
    }

    public int getVoidY() {
        return center.getY() + mapSize.getVoidOffsetY();
    }

    public int getBorderMinX() {
        return center.getX() - mapSize.getBorderRadius();
    }

    public int getBorderMaxX() {
        return center.getX() + mapSize.getBorderRadius();
    }

    public int getBorderMinY() {
        return center.getY() + mapSize.getBorderMinYOffset();
    }

    public int getBorderMaxY() {
        return center.getY() + mapSize.getBorderMaxYOffset();
    }

    public int getBorderMinZ() {
        return center.getZ() - mapSize.getBorderRadius();
    }

    public int getBorderMaxZ() {
        return center.getZ() + mapSize.getBorderRadius();
    }

    /** Returns true if {@code pos} lies on the hollow 6-sided Nothing Block border shell. */
    public boolean isOnNothingBorder(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        int minX = getBorderMinX(), maxX = getBorderMaxX();
        int minY = getBorderMinY(), maxY = getBorderMaxY();
        int minZ = getBorderMinZ(), maxZ = getBorderMaxZ();
        if (x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) {
            return false;
        }
        return x == minX || x == maxX || y == minY || y == maxY || z == minZ || z == maxZ;
    }

    /** Returns true if {@code pos} is strictly inside the Nothing Block border box. */
    public boolean isInsideNothingBorder(BlockPos pos) {
        return pos.getX() > getBorderMinX() && pos.getX() < getBorderMaxX()
                && pos.getY() > getBorderMinY() && pos.getY() < getBorderMaxY()
                && pos.getZ() > getBorderMinZ() && pos.getZ() < getBorderMaxZ();
    }

    public int getMinBuildY() {
        return center.getY() + mapSize.getMinBuildOffsetY();
    }

    public int getMaxBuildY() {
        return center.getY() + mapSize.getMaxBuildOffsetY();
    }

    public int getMaxBuildRadius() {
        return mapSize.getMaxBuildRadius();
    }

    public TeamBase getBase(BedWarsTeamColor color) {
        return bases.get(color);
    }

    public Map<BedWarsTeamColor, TeamBase> getBases() {
        return Collections.unmodifiableMap(bases);
    }

    public List<BlockPos> getDiamondGenerators() {
        return diamondGenerators;
    }

    public List<BlockPos> getEmeraldGenerators() {
        return emeraldGenerators;
    }

    public List<ArenaLaunchPad> getLaunchPads() {
        return launchPads;
    }

    public Set<BlockPos> getPlayerPlacedBlocks() {
        return playerPlacedBlocks;
    }

    public void markPlayerPlaced(BlockPos pos) {
        playerPlacedBlocks.add(pos.immutable());
    }

    public boolean isPlayerPlaced(BlockPos pos) {
        return playerPlacedBlocks.contains(pos);
    }

    public void unmarkPlayerPlaced(BlockPos pos) {
        playerPlacedBlocks.remove(pos);
    }

    public void clearPlayerPlacedTracking() {
        playerPlacedBlocks.clear();
    }

    /**
     * Checks if the block coordinate belongs to any team's bed (head or foot).
     */
    public Optional<BedWarsTeamColor> getBedOwnerAt(BlockPos pos) {
        for (TeamBase base : bases.values()) {
            if (base.bedFootPos().equals(pos) || base.bedHeadPos().equals(pos)) {
                return Optional.of(base.color());
            }
        }
        return Optional.empty();
    }

    /**
     * Returns a non-empty denial reason if placing a block at {@code pos} violates
     * Hypixel-style BedWars protection rules (Nothing Block border, spawn zone, near villagers,
     * near generators, launch pads, or out of vertical/horizontal arena bounds).
     */
    public Optional<String> getPlacementDenialReason(BlockPos pos) {
        if (isOnNothingBorder(pos) || !isInsideNothingBorder(pos)) {
            return Optional.of("You can't place blocks on or outside the Nothing Block border!");
        }
        if (pos.getY() < getMinBuildY() || pos.getY() > getMaxBuildY()) {
            return Optional.of("Build height limit reached!");
        }
        int dx = Math.abs(pos.getX() - center.getX());
        int dz = Math.abs(pos.getZ() - center.getZ());
        if (dx > getMaxBuildRadius() || dz > getMaxBuildRadius()) {
            return Optional.of("You cannot build outside the arena!");
        }

        Vec3 p = Vec3.atCenterOf(pos);
        for (TeamBase base : bases.values()) {
            if (horizontalAndVerticalWithin(p, base.spawnPos(), SPAWN_PROTECT_RADIUS_SQ, 4.5)) {
                return Optional.of("You can't place blocks in spawn zones!");
            }
            if (horizontalAndVerticalWithin(p, base.forgePos(), FORGE_PROTECT_RADIUS_SQ, 4.0)) {
                return Optional.of("You can't place blocks on a team generator!");
            }
            if (horizontalAndVerticalWithin(p, base.itemShopPos(), VILLAGER_PROTECT_RADIUS_SQ, 4.0)
                    || horizontalAndVerticalWithin(p, base.upgradeShopPos(), VILLAGER_PROTECT_RADIUS_SQ, 4.0)) {
                return Optional.of("You can't place blocks near shop villagers!");
            }
        }
        for (BlockPos dGen : diamondGenerators) {
            if (horizontalAndVerticalWithin(p, Vec3.atCenterOf(dGen.above()), GEN_PROTECT_RADIUS_SQ, 4.0)) {
                return Optional.of("You can't place blocks near a Diamond Generator!");
            }
        }
        for (BlockPos eGen : emeraldGenerators) {
            if (horizontalAndVerticalWithin(p, Vec3.atCenterOf(eGen.above()), GEN_PROTECT_RADIUS_SQ, 4.0)) {
                return Optional.of("You can't place blocks near an Emerald Generator!");
            }
        }
        for (ArenaLaunchPad pad : launchPads) {
            if (pad.protects(pos)) {
                return Optional.of("You can't build on a Slime Launch Pad!");
            }
        }
        return Optional.empty();
    }

    private static boolean horizontalAndVerticalWithin(Vec3 a, Vec3 b, double horizSq, double maxDy) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        double dy = Math.abs(a.y - b.y);
        return (dx * dx + dz * dz) <= horizSq && dy <= maxDy;
    }
}
