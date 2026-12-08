package io.github.landrcy.finlandia.block;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * <b>Nothing Block</b> ({@code finlandia:nothing_block}):
 * <ul>
 *     <li>Invisible when farther than 5 blocks away; renders tinted red &amp; transparent within 5 blocks on the client</li>
 *     <li>Cannot have blocks placed on it</li>
 *     <li>Instantly kills any living (non-ghost, non-creative) player who touches it</li>
 * </ul>
 */
public final class NothingBlock extends Block {

    // Slightly inset collision box (like Cactus) so touching ANY of the 6 faces triggers entityInside immediately!
    private static final VoxelShape TOUCH_COLLISION_SHAPE = Block.box(1.0, 1.0, 1.0, 15.0, 15.0, 15.0);

    public NothingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        // Static chunk rendering draws nothing — NothingBlockClientRenderer renders tinted red transparent faces within 5 blocks!
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        // Critical: lets full daylight pass straight through the Nothing Block ceiling & walls into Bed Wars!
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TOUCH_COLLISION_SHAPE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (stack.getItem() instanceof BlockItem
                || stack.is(net.minecraft.world.item.Items.WATER_BUCKET)
                || stack.is(net.minecraft.world.item.Items.LAVA_BUCKET)
                || stack.is(net.minecraft.world.item.Items.POWDER_SNOW_BUCKET)) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.literal("You can't place blocks on Nothing Blocks!").withStyle(ChatFormatting.RED));
                SoundHelper.play(sp, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void entityInside(
            BlockState state,
            Level level,
            BlockPos pos,
            Entity entity,
            InsideBlockEffectApplier effectApplier,
            boolean isPrecise
    ) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        // If inside BedWars, route through BedWars lethal border handler (respects Ghost immunity + kill credit + 5s respawn)
        if (FinlandiaMod.getArcadeManager().getBedWarsManager().handleNothingBlockTouch(player)) {
            return;
        }
        // In FFA, perimeter NothingBlocks act as clean invisible sky-cliff walls with pure void behind them (never insta-kill!)
        if (FinlandiaMod.getArcadeManager().getFfaGame().isParticipant(player.getUUID())) {
            return;
        }
        // Outside BedWars/FFA: touching a Nothing Block kills instantly
        player.hurtServer((ServerLevel) level, level.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
    }
}
