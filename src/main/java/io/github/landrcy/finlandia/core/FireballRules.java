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
