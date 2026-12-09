package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Shared controlled Fireball physics & selective block destruction rules used across
 * Bed Wars and Pillars of Fortune.
 *
 * <p>Fireballs only break soft/fragile blocks (wool, wood planks/logs, dirt, sand, leaves,
 * ladders, scaffolding, cobwebs, snow, carpets, etc. with blast resistance &le; 3.0) and
 * NEVER destroy bedrock, obsidian, end stone, stone/cobblestone, terracotta/hardened clay,
 * metal blocks, beds, Nothing Blocks, or (in Bed Wars) Blast-Proof Glass.</p>
 */
public final class FireballRules {

    /** Soft-block blast-resistance ceiling: wool (0.8) &amp; wood (2.0-3.0) break; terracotta (4.2), stone (6.0), end stone (9.0) survive. */
    public static final float MAX_DESTRUCTIBLE_RESISTANCE = 3.0f;

    private FireballRules() {}

    /**
     * Pure block-level check for whether a Fireball explosion is allowed to destroy {@code state}.
     *
     * @param state        block state at the blast position
     * @param protectGlass true in Bed Wars (where glass &amp; stained glass are Blast-Proof Glass)
     */
    public static boolean isFireballDestructible(BlockState state, boolean protectGlass) {
        if (state == null || state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        Block block = state.getBlock();
        if (block == Blocks.BEDROCK
                || block == Blocks.OBSIDIAN
                || block == Blocks.CRYING_OBSIDIAN
                || block == Blocks.REINFORCED_DEEPSLATE
                || block == Blocks.END_PORTAL_FRAME
                || block == Blocks.BARRIER
                || block == Blocks.COMMAND_BLOCK
                || block == Blocks.CHAIN_COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK
                || block == Blocks.STRUCTURE_BLOCK
                || block == Blocks.JIGSAW
                || block == Blocks.RESPAWN_ANCHOR
                || block == Blocks.END_STONE
                || block == FinlandiaBlocks.NOTHING_BLOCK
                || block instanceof BedBlock) {
            return false;
        }
        if (protectGlass && isBlastProofGlass(block)) {
            return false;
        }
        return block.getExplosionResistance() <= MAX_DESTRUCTIBLE_RESISTANCE;
    }

    public static boolean isBlastProofGlass(Block block) {
        return block == Blocks.GLASS || Blocks.STAINED_GLASS.asList().contains(block);
    }

    /**
     * Pure block-level check for whether a TNT explosion is allowed to break {@code state}
     * (before ray attenuation / blast resistance is applied).
     */
    public static boolean isTntDestructible(BlockState state, boolean protectGlass) {
        if (state == null || state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        Block block = state.getBlock();
        if (block == Blocks.BEDROCK
                || block == Blocks.OBSIDIAN
                || block == Blocks.CRYING_OBSIDIAN
                || block == Blocks.REINFORCED_DEEPSLATE
                || block == Blocks.END_PORTAL_FRAME
                || block == Blocks.BARRIER
                || block == Blocks.COMMAND_BLOCK
                || block == Blocks.CHAIN_COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK
                || block == Blocks.STRUCTURE_BLOCK
                || block == Blocks.JIGSAW
                || block == Blocks.RESPAWN_ANCHOR
                || block == FinlandiaBlocks.NOTHING_BLOCK
                || block instanceof BedBlock) {
            return false;
        }
        if (protectGlass && isBlastProofGlass(block)) {
            return false;
        }
        return block.getExplosionResistance() < 100.0f;
    }

    /**
     * Effective Minecraft blast resistance used by the 1,352-ray explosion raycaster.
     * Water &amp; Lava return {@code 100.0f}; Blast-Proof Glass (when {@code protectGlass} is true)
     * and indestructible blocks return {@code 3600000.0f} so they completely block rays behind them.
     */
    public static float getEffectiveBlastResistance(
            BlockState state,
            net.minecraft.world.level.material.FluidState fluidState,
            boolean protectGlass
    ) {
        float res = 0.0f;
        if (state != null && !state.isAir()) {
            Block block = state.getBlock();
            if (block == FinlandiaBlocks.NOTHING_BLOCK || (protectGlass && isBlastProofGlass(block))) {
                return 3600000.0f;
            }
            res = Math.max(res, block.getExplosionResistance());
        }
        if (fluidState != null && !fluidState.isEmpty()) {
            res = Math.max(res, fluidState.getExplosionResistance());
        }
        return res;
    }

    public record ExplosionRaycastResult(
            java.util.Set<net.minecraft.core.BlockPos> blocksToBreak,
            java.util.Set<net.minecraft.core.BlockPos> aegisToCrack
    ) {}

    /**
     * Authentic Minecraft Java Edition {@code 16x16x16} cube-shell ({@code 1,352}-ray) explosion
     * raycaster matching {@code ServerExplosion#calculateExplodedPositions}.
     *
     * <p>Every block and fluid along a ray drains {@code (resistance + 0.3) * 0.3} intensity per
     * {@code 0.3}-block step (plus {@code 0.225} air attenuation), so sturdy blocks like End Stone,
     * Wood, Terracotta, Water, Blast-Proof Glass, Obsidian, Electric Fence, Bramble Brick, and
     * shielded Aegis Blocks naturally absorb shockwaves and shield inner layers behind them.</p>
     */
    public static ExplosionRaycastResult computeRaytracedExplosion(
            net.minecraft.server.level.ServerLevel level,
            Vec3 origin,
            float power,
            boolean isFireball,
            boolean protectGlass,
            java.util.function.Predicate<net.minecraft.core.BlockPos> canBreakPos
    ) {
        java.util.Set<net.minecraft.core.BlockPos> toBreak = new java.util.HashSet<>();
        java.util.Set<net.minecraft.core.BlockPos> toCrackAegis = new java.util.HashSet<>();
        var random = level.getRandom();

        for (int ix = 0; ix < 16; ix++) {
            for (int iy = 0; iy < 16; iy++) {
                for (int iz = 0; iz < 16; iz++) {
                    if (ix != 0 && ix != 15 && iy != 0 && iy != 15 && iz != 0 && iz != 15) {
                        continue;
                    }
                    double dx = (double) ix / 15.0 * 2.0 - 1.0;
                    double dy = (double) iy / 15.0 * 2.0 - 1.0;
                    double dz = (double) iz / 15.0 * 2.0 - 1.0;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx /= len;
                    dy /= len;
                    dz /= len;

                    float intensity = power * (0.7f + random.nextFloat() * 0.6f);
                    double x = origin.x;
                    double y = origin.y;
                    double z = origin.z;

                    while (intensity > 0.0f) {
                        net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(x, y, z);
                        if (!level.isInWorldBounds(bp)) {
                            break;
                        }
                        BlockState bs = level.getBlockState(bp);
                        var fs = bs.getFluidState();
                        if (!bs.isAir() || !fs.isEmpty()) {
                            float res = getEffectiveBlastResistance(bs, fs, protectGlass);
                            intensity -= (res + 0.3f) * 0.3f;
                            if (intensity > 0.0f) {
                                if (!isFireball && io.github.landrcy.finlandia.block.AegisBlock.isShielded(bs)) {
                                    if (canBreakPos.test(bp)) {
                                        toCrackAegis.add(bp);
                                    }
                                    // Shielded Aegis ward absorbs the ray completely on the first TNT blast
                                    intensity = 0.0f;
                                } else if (canBreakPos.test(bp)) {
                                    if (isFireball) {
                                        if (isFireballDestructible(bs, protectGlass)) {
                                            toBreak.add(bp);
                                        }
                                    } else if (isTntDestructible(bs, protectGlass)) {
                                        toBreak.add(bp);
                                    }
                                }
                            }
                        }
                        x += dx * 0.30000001192092896;
                        y += dy * 0.30000001192092896;
                        z += dz * 0.30000001192092896;
                        intensity -= 0.22500001f;
                    }
                }
            }
        }
        return new ExplosionRaycastResult(toBreak, toCrackAegis);
    }

    /**
     * Applies crisp, high-impact Fireball knockback AFTER damage has been dealt so vanilla
     * {@code LivingEntity#knockback} cannot halve or overwrite the launch impulse, and syncs
     * the velocity packet directly to {@link ServerPlayer} clients.
     */
    public static Vec3 applyFireballKnockback(
            LivingEntity target,
            Vec3 origin,
            double entityRadius,
            double horizontalStrength,
            double verticalStrength
    ) {
        double dist = target.position().distanceTo(origin);
        double falloff = Math.max(0.0, 1.0 - (dist / Math.max(0.001, entityRadius)));
        double scale = 0.45 + 0.55 * falloff;

        Vec3 dir = target.position().add(0.0, 0.75, 0.0).subtract(origin);
        Vec3 push = dir.lengthSqr() > 1.0e-4 ? dir.normalize() : new Vec3(0.0, 1.0, 0.0);

        double vx = push.x * horizontalStrength * scale;
        double vy = Math.max(0.55, push.y * verticalStrength * scale + 0.42);
        double vz = push.z * horizontalStrength * scale;

        Vec3 current = target.getDeltaMovement();
        Vec3 launched = new Vec3(current.x * 0.35 + vx, Math.max(current.y * 0.25 + vy, vy), current.z * 0.35 + vz);
        target.setDeltaMovement(launched);
        target.syncVelocity = true;
        if (target instanceof ServerPlayer sp && sp.connection != null) {
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        }
        return launched;
    }
}
