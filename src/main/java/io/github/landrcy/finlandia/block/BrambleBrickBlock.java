package io.github.landrcy.finlandia.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * <b>Bramble Brick</b> ({@code finlandia:bramble_brick}): thorny mossy defense stone that slows
 * anyone brushing or standing on it (Slowness II) and releases a thorny spore burst that applies
 * brief Mining Fatigue I to whoever breaks it.
 */
public final class BrambleBrickBlock extends Block {

    public static final int TOUCH_SLOWNESS_TICKS = 30;
    public static final int TOUCH_SLOWNESS_AMPLIFIER = 1; // Slowness II
    public static final int BREAK_FATIGUE_TICKS = 50;
    public static final int BREAK_FATIGUE_AMPLIFIER = 0; // Mining Fatigue I

    /** Slightly inset collision box (0.5px on sides & top) so brushing against the wall triggers Slowness. */
    private static final VoxelShape COLLISION_SHAPE = Block.box(0.5, 0.0, 0.5, 15.5, 15.5, 15.5);

    public BrambleBrickBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    protected void entityInside(
            BlockState state,
            Level level,
            BlockPos pos,
            Entity entity,
            InsideBlockEffectApplier applier,
            boolean intersects
    ) {
        snareEntity(level, pos, entity);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        snareEntity(level, pos, entity);
        super.stepOn(level, pos, state, entity);
    }

    public static void snareEntity(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        if (living instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return;
        }
        MobEffectInstance current = living.getEffect(MobEffects.SLOWNESS);
        if (current == null || current.getDuration() < 16 || current.getAmplifier() < TOUCH_SLOWNESS_AMPLIFIER) {
            living.addEffect(new MobEffectInstance(
                    MobEffects.SLOWNESS,
                    TOUCH_SLOWNESS_TICKS,
                    TOUCH_SLOWNESS_AMPLIFIER,
                    false,
                    true,
                    true
            ));
            serverLevel.sendParticles(
                    ParticleTypes.SPORE_BLOSSOM_AIR,
                    pos.getX() + 0.5,
                    pos.getY() + 0.8,
                    pos.getZ() + 0.5,
                    5,
                    0.35,
                    0.25,
                    0.35,
                    0.02
            );
        }
    }

    /**
     * Releases a thorny spore burst when {@code breaker} destroys a Bramble Brick, inflicting brief
     * Mining Fatigue I to slow down bed rushers.
     */
    public static void applyBreakFatigue(ServerLevel level, BlockPos pos, ServerPlayer breaker) {
        if (level == null || pos == null) {
            return;
        }
        if (breaker != null && !breaker.isCreative() && !breaker.isSpectator()) {
            breaker.addEffect(new MobEffectInstance(
                    MobEffects.MINING_FATIGUE,
                    BREAK_FATIGUE_TICKS,
                    BREAK_FATIGUE_AMPLIFIER,
                    false,
                    true,
                    true
            ));
        }
        level.sendParticles(
                ParticleTypes.SPORE_BLOSSOM_AIR,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                16,
                0.4,
                0.4,
                0.4,
                0.06
        );
        level.playSound(
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                SoundEvents.SWEET_BERRY_BUSH_BREAK,
                SoundSource.BLOCKS,
                0.9f,
                0.75f
        );
    }
}
