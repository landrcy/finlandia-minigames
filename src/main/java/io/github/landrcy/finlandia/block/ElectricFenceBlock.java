package io.github.landrcy.finlandia.block;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * <b>Electric Fence</b> ({@code finlandia:electric_fence}): glowing cyan iron bars that zap
 * <em>anyone</em> who touches them — including whoever placed them — for <b>1 full heart</b>
 * ({@code 2.0f} HP) with a tiny electric jolt knockback, and take exactly <b>2.0 seconds</b>
 * ({@code 40} ticks) to break with any iron tool.
 */
public final class ElectricFenceBlock extends IronBarsBlock {

    /** One full heart of damage on contact (2.0 HP). */
    public static final float TOUCH_DAMAGE = 2.0f;

    /** Tiny electric jolt pushback applied on contact. */
    public static final double KNOCKBACK_HORIZONTAL = 0.28;
    public static final double KNOCKBACK_VERTICAL = 0.14;

    /** Exact break duration with any iron tool: 2.0 seconds = 40 ticks. */
    public static final int IRON_TOOL_BREAK_TICKS = 40;
    public static final float IRON_TOOL_PROGRESS_PER_TICK = 1.0f / IRON_TOOL_BREAK_TICKS;

    /** Minimum ticks between shocks per entity so contact zaps cleanly without particle spam. */
    public static final long SHOCK_COOLDOWN_TICKS = 10L;

    private static final Map<UUID, Long> LAST_SHOCK_TICK = new ConcurrentHashMap<>();

    /** Slightly padded 4px envelope around the 2px iron bars so brushing any side triggers a shock. */
    private final Function<BlockState, VoxelShape> touchShapes;

    public ElectricFenceBlock(Properties properties) {
        super(properties);
        this.touchShapes = this.makeShapes(4.0f, 16.0f, 4.0f, 0.0f, 16.0f);
    }

    @Override
    protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return this.touchShapes.apply(state);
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
        shockEntity(level, pos, entity);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        shockEntity(level, pos, entity);
        super.stepOn(level, pos, state, entity);
    }

    /**
     * Shocks any living entity touching the fence for {@value #TOUCH_DAMAGE} HP (1 full heart)
     * plus a tiny electric jolt knockback away from the bars, regardless of team or placer.
     */
    public static boolean shockEntity(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (living instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
        }
        long now = serverLevel.getGameTime();
        Long last = LAST_SHOCK_TICK.get(living.getUUID());
        if (last != null && now - last < SHOCK_COOLDOWN_TICKS) {
            return false;
        }
        // Uses armor-bypassing magic damage (attacker == null) so electricity conducts through armor and shocks everyone including the placer
        boolean hurt = living.hurtServer(serverLevel, serverLevel.damageSources().magic(), TOUCH_DAMAGE);
        if (hurt) {
            LAST_SHOCK_TICK.put(living.getUUID(), now);

            // Apply a tiny crisp jolt knockback away from the fence center
            double dx = living.getX() - (pos.getX() + 0.5);
            double dz = living.getZ() - (pos.getZ() + 0.5);
            double horizLen = Math.hypot(dx, dz);
            double nx;
            double nz;
            if (horizLen > 1.0e-4) {
                nx = dx / horizLen;
                nz = dz / horizLen;
            } else {
                // Standing straight on top of the post: nudge gently opposite their look direction
                double yawRad = Math.toRadians(living.getYRot());
                nx = Math.sin(yawRad);
                nz = -Math.cos(yawRad);
            }
            var cur = living.getDeltaMovement();
            living.setDeltaMovement(
                    cur.x * 0.25 + nx * KNOCKBACK_HORIZONTAL,
                    Math.max(cur.y, KNOCKBACK_VERTICAL),
                    cur.z * 0.25 + nz * KNOCKBACK_HORIZONTAL
            );
            living.syncVelocity = true;
            if (living instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null) {
                sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
            }

            serverLevel.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    living.getX(),
                    living.getY() + living.getBbHeight() * 0.55,
                    living.getZ(),
                    8,
                    0.28,
                    0.35,
                    0.28,
                    0.12
            );
            serverLevel.playSound(
                    null,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    SoundEvents.REDSTONE_TORCH_BURNOUT,
                    SoundSource.BLOCKS,
                    0.45f,
                    2.0f
            );
        }
        if (LAST_SHOCK_TICK.size() > 512) {
            LAST_SHOCK_TICK.entrySet().removeIf(e -> now - e.getValue() > 200L);
        }
        return hurt;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 0.1 + random.nextDouble() * 0.85;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        float progress = computeDestroyProgressForTool(held);

        // Respect Mining Fatigue (e.g. from Bramble Brick combo)
        MobEffectInstance fatigue = player.getEffect(MobEffects.MINING_FATIGUE);
        if (fatigue != null) {
            int amp = fatigue.getAmplifier();
            float mult = switch (amp) {
                case 0 -> 0.3f;
                case 1 -> 0.09f;
                case 2 -> 0.0027f;
                default -> 0.00081f;
            };
            progress *= mult;
        }
        return progress;
    }

    /**
     * Pure helper returning per-tick break progress ({@code 1.0f / breakTicks}) for {@code held}.
     * Any iron tool (Pickaxe, Axe, Shovel, Hoe, Sword, or Bed Wars Master Tool) yields
     * exact {@code 1.0f / 40.0f = 0.025f} (exact 2.0 seconds).
     */
    public static float computeDestroyProgressForTool(ItemStack held) {
        if (isIronTool(held)) {
            return IRON_TOOL_PROGRESS_PER_TICK;
        }
        if (held != null && !held.isEmpty()) {
            Item item = held.getItem();
            if (isNetheriteOrGoldTool(item)) {
                return 1.0f / 24.0f; // 1.2s
            }
            if (isDiamondTool(item)) {
                return 1.0f / 28.0f; // 1.4s
            }
            if (isStoneTool(item)) {
                return 1.0f / 60.0f; // 3.0s
            }
            if (isWoodTool(item)) {
                return 1.0f / 80.0f; // 4.0s
            }
        }
        return 1.0f / 120.0f; // 6.0s bare hand / non-tool
    }

    public static boolean isIronTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (BedWarsShopCatalog.isMasterTool(stack)) {
            return true;
        }
        Item item = stack.getItem();
        return item == Items.IRON_PICKAXE
                || item == Items.IRON_AXE
                || item == Items.IRON_SHOVEL
                || item == Items.IRON_HOE
                || item == Items.IRON_SWORD;
    }

    private static boolean isWoodTool(Item item) {
        return item == Items.WOODEN_PICKAXE || item == Items.WOODEN_AXE
                || item == Items.WOODEN_SHOVEL || item == Items.WOODEN_HOE || item == Items.WOODEN_SWORD;
    }

    private static boolean isStoneTool(Item item) {
        return item == Items.STONE_PICKAXE || item == Items.STONE_AXE
                || item == Items.STONE_SHOVEL || item == Items.STONE_HOE || item == Items.STONE_SWORD;
    }

    private static boolean isDiamondTool(Item item) {
        return item == Items.DIAMOND_PICKAXE || item == Items.DIAMOND_AXE
                || item == Items.DIAMOND_SHOVEL || item == Items.DIAMOND_HOE || item == Items.DIAMOND_SWORD;
    }

    private static boolean isNetheriteOrGoldTool(Item item) {
        return item == Items.GOLDEN_PICKAXE || item == Items.GOLDEN_AXE
                || item == Items.GOLDEN_SHOVEL || item == Items.GOLDEN_HOE || item == Items.GOLDEN_SWORD
                || item == Items.NETHERITE_PICKAXE || item == Items.NETHERITE_AXE
                || item == Items.NETHERITE_SHOVEL || item == Items.NETHERITE_HOE || item == Items.NETHERITE_SWORD;
    }

    public static void clearCooldownFor(UUID uuid) {
        if (uuid != null) {
            LAST_SHOCK_TICK.remove(uuid);
        }
    }
}
