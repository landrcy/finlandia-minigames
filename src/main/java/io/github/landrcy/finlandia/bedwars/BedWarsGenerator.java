package io.github.landrcy.finlandia.bedwars;

import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * Hypixel-style BedWars resource generators:
 * <ul>
 *     <li>{@link ForgeGenerator}: Team base Iron / Gold (+ Emerald at Forge Tier 3+) pit generator</li>
 *     <li>{@link TieredGenerator}: Floating rotating Diamond/Emerald block + 3-line countdown hologram</li>
 * </ul>
 */
public final class BedWarsGenerator {

    private BedWarsGenerator() {}

    public static final class ForgeGenerator {
        private final BedWarsTeamColor team;
        private final Vec3 dropPos;
        private int ironTick = 0;
        private int goldTick = 0;
        private int emeraldTick = 0;

        public ForgeGenerator(BedWarsTeamColor team, Vec3 dropPos) {
            this.team = team;
            this.dropPos = dropPos;
        }

        public BedWarsTeamColor getTeam() {
            return team;
        }

        public void tick(ServerLevel level, int forgeLevel) {
            int ironInterval = switch (forgeLevel) {
                case 0 -> 24;   // ~1.2s
                case 1 -> 16;   // +50%
                case 2 -> 12;   // +100%
                case 3 -> 10;   // +140% + Emeralds
                default -> 8;   // +200% + Emeralds
            };
            int goldInterval = switch (forgeLevel) {
                case 0 -> 100;  // 5s
                case 1 -> 70;
                case 2 -> 50;
                case 3 -> 45;
                default -> 35;
            };

            ironTick++;
            if (ironTick >= ironInterval) {
                ironTick = 0;
                spawnCappedItem(level, dropPos, Items.IRON_INGOT, 48);
            }

            goldTick++;
            if (goldTick >= goldInterval) {
                goldTick = 0;
                spawnCappedItem(level, dropPos, Items.GOLD_INGOT, 16);
            }

            if (forgeLevel >= 3) {
                int emeraldInterval = forgeLevel >= 4 ? 400 : 600;
                emeraldTick++;
                if (emeraldTick >= emeraldInterval) {
                    emeraldTick = 0;
                    spawnCappedItem(level, dropPos, Items.EMERALD, 4);
                }
            }
        }
    }

    public static final class TieredGenerator {
        public enum Kind {
            DIAMOND("Diamond", ChatFormatting.AQUA, Items.DIAMOND, Blocks.DIAMOND_BLOCK, 4, new int[]{30, 20, 12}),
            EMERALD("Emerald", ChatFormatting.DARK_GREEN, Items.EMERALD, Blocks.EMERALD_BLOCK, 2, new int[]{60, 40, 25});

            private final String displayName;
            private final ChatFormatting color;
            private final Item dropItem;
            private final Block displayBlock;
            private final int groundCap;
            private final int[] tierSeconds;

            Kind(String displayName, ChatFormatting color, Item dropItem, Block displayBlock, int groundCap, int[] tierSeconds) {
                this.displayName = displayName;
                this.color = color;
                this.dropItem = dropItem;
                this.displayBlock = displayBlock;
                this.groundCap = groundCap;
                this.tierSeconds = tierSeconds;
            }

            public int secondsForTier(int tier) {
                int idx = Math.max(0, Math.min(tierSeconds.length - 1, tier - 1));
                return tierSeconds[idx];
            }
        }

        private final Kind kind;
        private final BlockPos basePos;
        private final Vec3 dropPos;
        private int tier = 1;
        private int secondsRemaining;
        private float spinAngle = 0.0f;
        private UUID textDisplayUuid;
        private UUID blockDisplayUuid;

        public TieredGenerator(Kind kind, BlockPos basePos) {
            this.kind = kind;
            this.basePos = basePos.immutable();
            this.dropPos = new Vec3(basePos.getX() + 0.5, basePos.getY() + 1.25, basePos.getZ() + 0.5);
            this.secondsRemaining = kind.secondsForTier(1);
        }

        public Kind getKind() {
            return kind;
        }

        public int getTier() {
            return tier;
        }

        public void setTier(int newTier, ServerLevel level) {
            this.tier = Math.max(1, Math.min(3, newTier));
            if (secondsRemaining > kind.secondsForTier(this.tier)) {
                secondsRemaining = kind.secondsForTier(this.tier);
            }
            updateHologramText(level);
        }

        public void spawnVisuals(ServerLevel level) {
            despawnVisuals(level);

            Display.BlockDisplay blockDisp = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.COMMAND);
            if (blockDisp != null) {
                blockDisp.setPos(basePos.getX() + 0.5, basePos.getY() + 2.15, basePos.getZ() + 0.5);
                blockDisp.setBlockState(kind.displayBlock.defaultBlockState());
                blockDisp.setNoGravity(true);
                blockDisp.setPermanentlyInvulnerable(true);
                blockDisp.addTag("finlandia_bw_entity");
                applySpin(blockDisp, 0.0f);
                level.addFreshEntity(blockDisp);
                blockDisplayUuid = blockDisp.getUUID();
            }

            Display.TextDisplay textDisp = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.COMMAND);
            if (textDisp != null) {
                textDisp.setPos(basePos.getX() + 0.5, basePos.getY() + 3.05, basePos.getZ() + 0.5);
                textDisp.setBillboardConstraints(Display.BillboardConstraints.CENTER);
                textDisp.setNoGravity(true);
                textDisp.setPermanentlyInvulnerable(true);
                textDisp.addTag("finlandia_bw_entity");
                textDisp.setText(buildHologramComponent());
                level.addFreshEntity(textDisp);
                textDisplayUuid = textDisp.getUUID();
            }
        }

        public void despawnVisuals(ServerLevel level) {
            removeEntity(level, blockDisplayUuid);
            removeEntity(level, textDisplayUuid);
            blockDisplayUuid = null;
            textDisplayUuid = null;
        }

        public void tickAnimation(ServerLevel level) {
            spinAngle += 0.09f;
            if (blockDisplayUuid != null) {
                Entity entity = level.getEntity(blockDisplayUuid);
                if (entity instanceof Display.BlockDisplay blockDisp) {
                    applySpin(blockDisp, spinAngle);
                }
            }
        }

        public void tickSecond(ServerLevel level) {
            secondsRemaining--;
            if (secondsRemaining <= 0) {
                spawnCappedItem(level, dropPos, kind.dropItem, kind.groundCap);
                secondsRemaining = kind.secondsForTier(tier);
            }
            updateHologramText(level);
        }

        private void updateHologramText(ServerLevel level) {
            if (textDisplayUuid == null) {
                return;
            }
            Entity entity = level.getEntity(textDisplayUuid);
            if (entity instanceof Display.TextDisplay textDisp) {
                textDisp.setText(buildHologramComponent());
            }
        }

        private Component buildHologramComponent() {
            String roman = switch (tier) {
                case 1 -> "I";
                case 2 -> "II";
                default -> "III";
            };
            return Component.literal("Tier " + roman).withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal("\n"))
                    .append(Component.literal(kind.displayName).withStyle(kind.color, ChatFormatting.BOLD))
                    .append(Component.literal("\n"))
                    .append(Component.literal("Spawns in ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(String.valueOf(secondsRemaining)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                    .append(Component.literal(secondsRemaining == 1 ? " second" : " seconds").withStyle(ChatFormatting.YELLOW));
        }

        private static void applySpin(Display.BlockDisplay blockDisp, float angle) {
            float bobY = (float) Math.sin(angle * 0.7) * 0.12f;
            Quaternionf rot = new Quaternionf().rotationY(angle);
            Vector3f scale = new Vector3f(0.55f, 0.55f, 0.55f);
            // Offset by -scale/2 rotated so block spins centered around its own center
            Vector3f offset = new Vector3f(-0.275f, bobY, -0.275f).rotate(rot);
            blockDisp.setTransformation(new Transformation(offset, rot, scale, new Quaternionf()));
        }

        private static void removeEntity(ServerLevel level, UUID uuid) {
            if (uuid == null) {
                return;
            }
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    public static void spawnCappedItem(ServerLevel level, Vec3 pos, Item item, int maxCount) {
        AABB searchBox = new AABB(pos.x - 2.0, pos.y - 1.5, pos.z - 2.0, pos.x + 2.0, pos.y + 2.0, pos.z + 2.0);
        List<ItemEntity> nearby = level.getEntitiesOfClass(ItemEntity.class, searchBox, e -> e.getItem().is(item));
        int total = 0;
        for (ItemEntity ie : nearby) {
            total += ie.getItem().getCount();
        }
        if (total >= maxCount) {
            return;
        }
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(item, 1), 0.0, 0.04, 0.0);
        drop.setPickUpDelay(5);
        drop.addTag("finlandia_bw_entity");
        level.addFreshEntity(drop);
    }
}
