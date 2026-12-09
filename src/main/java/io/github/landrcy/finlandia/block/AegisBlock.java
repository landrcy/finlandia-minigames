package io.github.landrcy.finlandia.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * <b>Aegis Block</b> ({@code finlandia:aegis_block}): a 2-stage arcane ward defense block.
 *
 * <p>Starts with {@link #SHIELDED} {@code = true}. The first time a player mines it — or the first
 * time a TNT blast hits it — its arcane ward absorbs the blow and shatters to {@code shielded = false}
 * (cracked appearance, dimmer glow) instead of breaking! A second break or blast destroys it cleanly.</p>
 */
public final class AegisBlock extends Block {

    public static final BooleanProperty SHIELDED = BooleanProperty.create("shielded");

    public AegisBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SHIELDED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHIELDED);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SHIELDED) && random.nextInt(5) == 0) {
            double x = pos.getX() + 0.15 + random.nextDouble() * 0.7;
            double y = pos.getY() + 0.15 + random.nextDouble() * 0.7;
            double z = pos.getZ() + 0.15 + random.nextDouble() * 0.7;
            level.addParticle(ParticleTypes.ENCHANT, x, y + 0.25, z, 0.0, 0.03, 0.0);
        }
    }

    public static boolean isShielded(BlockState state) {
        return state != null && state.getBlock() instanceof AegisBlock && state.getValue(SHIELDED);
    }

    /**
     * Attempts to absorb a break or blast against an {@link AegisBlock} at {@code pos}.
     *
     * @return {@code true} if the block was shielded and has now cracked to {@code shielded=false}
     *         (caller should cancel destruction); {@code false} if already cracked (proceed with break).
     */
    public static boolean tryAbsorbBreak(ServerLevel level, BlockPos pos, BlockState state) {
        if (!isShielded(state)) {
            return false;
        }
        level.setBlock(pos, state.setValue(SHIELDED, false), Block.UPDATE_ALL);
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y, z, 18, 0.45, 0.45, 0.45, 0.14);
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 8, 0.35, 0.35, 0.35, 0.05);
        level.playSound(
                null,
                x, y, z,
                SoundEvents.AMETHYST_CLUSTER_BREAK,
                SoundSource.BLOCKS,
                1.0f,
                1.35f
        );
        level.playSound(
                null,
                x, y, z,
                SoundEvents.SHIELD_BLOCK.value(),
                SoundSource.BLOCKS,
                0.85f,
                1.25f
        );
        return true;
    }
}
