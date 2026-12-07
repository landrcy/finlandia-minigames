package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Proximity renderer for {@link io.github.landrcy.finlandia.block.NothingBlock}:
 * <ul>
 *     <li><b>100% invisible</b> when farther than 5 blocks from the player</li>
 *     <li>Smoothly becomes <b>tinted red &amp; transparent</b> when within 5 blocks</li>
 *     <li>Culls shared faces between adjacent Nothing Blocks so walls render as a clean seamless crimson barrier</li>
 * </ul>
 */
public final class NothingBlockClientRenderer {

    private static final double VISIBLE_RADIUS = 5.0;
    private static final double VISIBLE_RADIUS_SQ = VISIBLE_RADIUS * VISIBLE_RADIUS;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Identifier NOTHING_TEX = FinlandiaMod.id("textures/block/nothing_block.png");

    private record VisibleBlock(BlockPos pos, int alpha, int exposedMask) {}

    private NothingBlockClientRenderer() {}

    public static void collect(LevelRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || FinlandiaBlocks.NOTHING_BLOCK == null) {
            return;
        }

        Vec3 eyePos = mc.player.getEyePosition();
        Vec3 bodyPos = mc.player.position().add(0.0, mc.player.getBbHeight() * 0.5, 0.0);
        int px = BlockPos.containing(bodyPos).getX();
        int py = BlockPos.containing(bodyPos).getY();
        int pz = BlockPos.containing(bodyPos).getZ();

        List<VisibleBlock> nearby = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();

        int scan = 6;
        for (int dx = -scan; dx <= scan; dx++) {
            for (int dy = -scan; dy <= scan; dy++) {
                for (int dz = -scan; dz <= scan; dz++) {
                    cursor.set(px + dx, py + dy, pz + dz);
                    if (!level.getBlockState(cursor).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                        continue;
                    }
                    double distSq = Math.min(
                            distanceSqToBlock(eyePos, cursor),
                            distanceSqToBlock(bodyPos, cursor)
                    );
                    if (distSq > VISIBLE_RADIUS_SQ) {
                        continue;
                    }

                    // Determine exposed faces (skip shared faces between adjacent Nothing Blocks)
                    int mask = 0;
                    for (Direction dir : Direction.values()) {
                        neighbor.setWithOffset(cursor, dir);
                        if (!level.getBlockState(neighbor).is(FinlandiaBlocks.NOTHING_BLOCK)) {
                            mask |= (1 << dir.ordinal());
                        }
                    }
                    if (mask == 0) {
                        continue;
                    }

                    double dist = Math.sqrt(distSq);
                    // Smooth fade-in from 5.0 blocks (subtle tint) to <= 1.5 blocks (clear red translucent barrier)
                    double factor = Math.max(0.0, Math.min(1.0, (VISIBLE_RADIUS - dist) / 3.5));
                    int alpha = Math.max(28, (int) Math.round(factor * 175.0));
                    nearby.add(new VisibleBlock(cursor.immutable(), alpha, mask));
                }
            }
        }

        if (nearby.isEmpty()) {
            return;
        }

        Vec3 camPos = context.levelState().cameraRenderState.pos;
        context.submitNodeCollector().submitCustomGeometry(
                context.poseStack(),
                RenderTypes.entityTranslucent(NOTHING_TEX),
                (pose, consumer) -> {
                    for (VisibleBlock vb : nearby) {
                        float x0 = (float) (vb.pos().getX() - camPos.x);
                        float y0 = (float) (vb.pos().getY() - camPos.y);
                        float z0 = (float) (vb.pos().getZ() - camPos.z);
                        float x1 = x0 + 1.0f;
                        float y1 = y0 + 1.0f;
                        float z1 = z0 + 1.0f;
                        int a = vb.alpha();
                        int mask = vb.exposedMask();

                        // RenderTypes.entityTranslucent disables backface culling, so a single quad per exposed face
                        // renders cleanly from both inside and outside the arena with zero Z-fighting!
                        if ((mask & (1 << Direction.DOWN.ordinal())) != 0) {
                            emitQuad(pose, consumer, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, a);
                        }
                        if ((mask & (1 << Direction.UP.ordinal())) != 0) {
                            emitQuad(pose, consumer, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, a);
                        }
                        if ((mask & (1 << Direction.NORTH.ordinal())) != 0) {
                            emitQuad(pose, consumer, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, a);
                        }
                        if ((mask & (1 << Direction.SOUTH.ordinal())) != 0) {
                            emitQuad(pose, consumer, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, a);
                        }
                        if ((mask & (1 << Direction.WEST.ordinal())) != 0) {
                            emitQuad(pose, consumer, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, a);
                        }
                        if ((mask & (1 << Direction.EAST.ordinal())) != 0) {
                            emitQuad(pose, consumer, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, a);
                        }
                    }
                }
        );
    }

    private static double distanceSqToBlock(Vec3 point, BlockPos pos) {
        double cx = Math.max(pos.getX(), Math.min(point.x, pos.getX() + 1.0));
        double cy = Math.max(pos.getY(), Math.min(point.y, pos.getY() + 1.0));
        double cz = Math.max(pos.getZ(), Math.min(point.z, pos.getZ() + 1.0));
        double dx = point.x - cx;
        double dy = point.y - cy;
        double dz = point.z - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static void emitQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int alpha
    ) {
        vertex(pose, consumer, x0, y0, z0, 0f, 1f, nx, ny, nz, alpha);
        vertex(pose, consumer, x1, y1, z1, 1f, 1f, nx, ny, nz, alpha);
        vertex(pose, consumer, x2, y2, z2, 1f, 0f, nx, ny, nz, alpha);
        vertex(pose, consumer, x3, y3, z3, 0f, 0f, nx, ny, nz, alpha);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            int alpha
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 220, 220, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
