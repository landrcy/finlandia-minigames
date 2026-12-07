package io.github.landrcy.finlandia.bedwars;

import com.mojang.math.Transformation;
import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Hypixel-style BedWars resource generators with:
 * <ul>
 *     <li><b>Player-count scaling</b>: Forges scale smoothly with team size ({@code 1p = 1.0x},
 *         {@code 2p = 1.5x}, {@code 3p = 2.0x}, {@code 4p = 2.5x}) and Diamond/Emerald generators
 *         scale faster as total match player count rises!</li>
 *     <li><b>True Even Splitting</b>: Whenever 2+ players stand inside any Forge, Diamond, or Emerald
 *         generator, both newly spawned resources and any accumulated pile on the ground are split
 *         strictly evenly across all players in the generator (round-robin for single drops / odd remainders)!</li>
 * </ul>
 */
public final class BedWarsGenerator {

    public static final double GENERATOR_SPLIT_RADIUS_H = 2.4;
    public static final double GENERATOR_SPLIT_RADIUS_V = 2.6;

    private BedWarsGenerator() {}

    /**
     * Forge output speed multiplier based on team player count:
     * 1 player = 1.0x, 2 players = 1.5x, 3 players = 2.0x, 4 players = 2.5x.
     */
    public static double forgeSpeedMultiplier(int teamPlayers) {
        int count = Math.max(1, teamPlayers);
        return 1.0 + 0.5 * (count - 1);
    }

    /**
     * Scaled Forge iron spawn interval in ticks for {@code forgeLevel} and {@code teamPlayers}.
     */
    public static int scaledForgeIronInterval(int forgeLevel, int teamPlayers) {
        int base = switch (forgeLevel) {
            case 0 -> 24;   // ~1.2s
            case 1 -> 16;   // +50%
            case 2 -> 12;   // +100%
            case 3 -> 10;   // +140% + Emeralds
            default -> 8;   // +200% + Emeralds
        };
        return Math.max(4, (int) Math.round(base / forgeSpeedMultiplier(teamPlayers)));
    }

    /**
     * Scaled Forge gold spawn interval in ticks for {@code forgeLevel} and {@code teamPlayers}.
     */
    public static int scaledForgeGoldInterval(int forgeLevel, int teamPlayers) {
        int base = switch (forgeLevel) {
            case 0 -> 100;  // 5.0s
            case 1 -> 70;
            case 2 -> 50;
            case 3 -> 45;
            default -> 35;
        };
        return Math.max(16, (int) Math.round(base / forgeSpeedMultiplier(teamPlayers)));
    }

    /**
     * Tiered (Diamond / Emerald) generator speed multiplier based on total active players in the match:
     * 2 players = 1.0x, 4 players = 1.3x, 8 players = 1.9x, 16 players = 3.1x.
     */
    public static double tieredSpeedMultiplier(int totalPlayers) {
        int extra = Math.max(0, totalPlayers - 2);
        return 1.0 + 0.15 * extra;
    }

    /**
     * Scaled Diamond / Emerald spawn interval in seconds for {@code kind}, {@code tier}, and {@code totalPlayers}.
     */
    public static int scaledTieredSeconds(TieredGenerator.Kind kind, int tier, int totalPlayers) {
        int base = kind.secondsForTier(tier);
        int minSec = kind == TieredGenerator.Kind.DIAMOND ? 5 : 10;
        return Math.max(minSec, (int) Math.round(base / tieredSpeedMultiplier(totalPlayers)));
    }

    /**
     * Pure helper computing exact even split counts for {@code totalItems} across {@code numPlayers}
     * starting from {@code startCursor} (round-robin for remainders).
     */
    public static int[] computeEvenSplit(int totalItems, int numPlayers, int startCursor) {
        int[] shares = new int[numPlayers];
        if (totalItems <= 0 || numPlayers <= 0) {
            return shares;
        }
        int base = totalItems / numPlayers;
        int rem = totalItems % numPlayers;
        for (int i = 0; i < numPlayers; i++) {
            shares[i] = base;
        }
        int cursor = Math.floorMod(startCursor, numPlayers);
        for (int r = 0; r < rem; r++) {
            shares[(cursor + r) % numPlayers]++;
        }
        return shares;
    }

    public static final class ForgeGenerator {
        private final BedWarsTeamColor team;
        private final Vec3 dropPos;
        private int ironTick = 0;
        private int goldTick = 0;
        private int emeraldTick = 0;
        private int ironSplitCursor = 0;
        private int goldSplitCursor = 0;
        private int emeraldSplitCursor = 0;

        public ForgeGenerator(BedWarsTeamColor team, Vec3 dropPos) {
            this.team = team;
            this.dropPos = dropPos;
        }

        public BedWarsTeamColor getTeam() {
            return team;
        }

        public Vec3 getDropPos() {
            return dropPos;
        }

        public void tick(ServerLevel level, int forgeLevel) {
            tick(level, forgeLevel, 1, List.of());
        }

        public void tick(ServerLevel level, int forgeLevel, int teamPlayers, List<ServerPlayer> alivePlayers) {
            int scaledPlayers = Math.max(1, teamPlayers);
            List<ServerPlayer> inForge = findPlayersInGenerator(dropPos, alivePlayers);

            // If 2+ players are standing in the forge, evenly split any accumulated ground stacks immediately!
            if (inForge.size() >= 2) {
                ironSplitCursor = sweepAndSplitGroundItems(level, dropPos, Items.IRON_INGOT, inForge, ironSplitCursor);
                goldSplitCursor = sweepAndSplitGroundItems(level, dropPos, Items.GOLD_INGOT, inForge, goldSplitCursor);
                if (forgeLevel >= 3) {
                    emeraldSplitCursor = sweepAndSplitGroundItems(level, dropPos, Items.EMERALD, inForge, emeraldSplitCursor);
                }
            }

            int ironInterval = scaledForgeIronInterval(forgeLevel, scaledPlayers);
            int goldInterval = scaledForgeGoldInterval(forgeLevel, scaledPlayers);

            ironTick++;
            if (ironTick >= ironInterval) {
                ironTick = 0;
                ironSplitCursor = deliverOrSpawn(level, dropPos, Items.IRON_INGOT, 48 * scaledPlayers, inForge, ironSplitCursor);
            }

            goldTick++;
            if (goldTick >= goldInterval) {
                goldTick = 0;
                goldSplitCursor = deliverOrSpawn(level, dropPos, Items.GOLD_INGOT, 16 * scaledPlayers, inForge, goldSplitCursor);
            }

            if (forgeLevel >= 3) {
                int baseEm = forgeLevel >= 4 ? 400 : 600;
                int emeraldInterval = Math.max(120, (int) Math.round(baseEm / forgeSpeedMultiplier(scaledPlayers)));
                emeraldTick++;
                if (emeraldTick >= emeraldInterval) {
                    emeraldTick = 0;
                    emeraldSplitCursor = deliverOrSpawn(level, dropPos, Items.EMERALD, 4 * scaledPlayers, inForge, emeraldSplitCursor);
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
        private int splitCursor = 0;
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

        public Vec3 getDropPos() {
            return dropPos;
        }

        public int getTier() {
            return tier;
        }

        public void setTier(int newTier, ServerLevel level) {
            setTier(newTier, level, 2);
        }

        public void setTier(int newTier, ServerLevel level, int totalPlayers) {
            this.tier = Math.max(1, Math.min(3, newTier));
            int cap = scaledTieredSeconds(kind, this.tier, totalPlayers);
            if (secondsRemaining > cap) {
                secondsRemaining = cap;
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
            tickAnimation(level, List.of());
        }

        public void tickAnimation(ServerLevel level, List<ServerPlayer> alivePlayers) {
            spinAngle += 0.09f;
            if (blockDisplayUuid != null) {
                Entity entity = level.getEntity(blockDisplayUuid);
                if (entity instanceof Display.BlockDisplay blockDisp) {
                    applySpin(blockDisp, spinAngle);
                }
            }
            // Evenly split accumulated ground diamonds/emeralds if 2+ players stand inside the generator
            if (alivePlayers.size() >= 2) {
                List<ServerPlayer> inGen = findPlayersInGenerator(dropPos, alivePlayers);
                if (inGen.size() >= 2) {
                    splitCursor = sweepAndSplitGroundItems(level, dropPos, kind.dropItem, inGen, splitCursor);
                }
            }
        }

        public void tickSecond(ServerLevel level) {
            tickSecond(level, 2, List.of());
        }

        public void tickSecond(ServerLevel level, int totalPlayers, List<ServerPlayer> alivePlayers) {
            int targetSec = scaledTieredSeconds(kind, tier, totalPlayers);
            if (secondsRemaining > targetSec) {
                secondsRemaining = targetSec;
            }
            secondsRemaining--;
            if (secondsRemaining <= 0) {
                List<ServerPlayer> inGen = findPlayersInGenerator(dropPos, alivePlayers);
                int scaledCap = Math.max(kind.groundCap, kind.groundCap * Math.max(1, totalPlayers / 4));
                splitCursor = deliverOrSpawn(level, dropPos, kind.dropItem, scaledCap, inGen, splitCursor);
                secondsRemaining = targetSec;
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

    private static List<ServerPlayer> findPlayersInGenerator(Vec3 genPos, List<ServerPlayer> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        double rSq = GENERATOR_SPLIT_RADIUS_H * GENERATOR_SPLIT_RADIUS_H;
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer sp : candidates) {
            if (sp == null || !sp.isAlive() || sp.isSpectator()) {
                continue;
            }
            double dx = sp.getX() - genPos.x;
            double dz = sp.getZ() - genPos.z;
            double dy = Math.abs(sp.getY() - genPos.y);
            if ((dx * dx + dz * dz) <= rSq && dy <= GENERATOR_SPLIT_RADIUS_V) {
                inside.add(sp);
            }
        }
        if (inside.size() > 1) {
            inside.sort(Comparator.comparing(p -> p.getUUID().toString()));
        }
        return inside;
    }

    /**
     * When 2+ players stand in a generator, delivers the newly generated item round-robin so every
     * player gets an exact even share instead of one player vacuuming all drops.
     * When 0 or 1 player is present, spawns the standard floating {@link ItemEntity}.
     */
    private static int deliverOrSpawn(
            ServerLevel level,
            Vec3 pos,
            Item item,
            int maxCount,
            List<ServerPlayer> inGen,
            int cursor
    ) {
        if (inGen.size() >= 2) {
            int idx = Math.floorMod(cursor, inGen.size());
            ServerPlayer recipient = inGen.get(idx);
            giveItemQuietly(recipient, item, 1);
            return (idx + 1) % inGen.size();
        }
        spawnCappedItem(level, pos, item, maxCount);
        return cursor;
    }

    /**
     * Sweeps any unclaimed {@link ItemEntity} stacks of {@code item} sitting on the generator floor
     * and splits their combined total evenly across all {@code inGen} players.
     */
    public static int sweepAndSplitGroundItems(
            ServerLevel level,
            Vec3 pos,
            Item item,
            List<ServerPlayer> inGen,
            int cursor
    ) {
        if (inGen.size() < 2) {
            return cursor;
        }
        AABB searchBox = new AABB(pos.x - 2.2, pos.y - 1.5, pos.z - 2.2, pos.x + 2.2, pos.y + 2.0, pos.z + 2.2);
        List<ItemEntity> piles = level.getEntitiesOfClass(ItemEntity.class, searchBox,
                e -> e.isAlive() && e.getItem().is(item) && !e.getItem().isEmpty());
        if (piles.isEmpty()) {
            return cursor;
        }
        int total = 0;
        for (ItemEntity pile : piles) {
            total += pile.getItem().getCount();
            pile.discard();
        }
        if (total <= 0) {
            return cursor;
        }
        int[] shares = computeEvenSplit(total, inGen.size(), cursor);
        for (int i = 0; i < inGen.size(); i++) {
            if (shares[i] > 0) {
                giveItemQuietly(inGen.get(i), item, shares[i]);
            }
        }
        return Math.floorMod(cursor + (total % inGen.size()), inGen.size());
    }

    private static void giveItemQuietly(ServerPlayer player, Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            ItemEntity overflow = new ItemEntity(
                    player.level(), player.getX(), player.getY() + 0.3, player.getZ(), stack, 0.0, 0.05, 0.0);
            overflow.setPickUpDelay(10);
            overflow.addTag("finlandia_bw_entity");
            player.level().addFreshEntity(overflow);
        }
        player.containerMenu.broadcastChanges();
        SoundHelper.play(player, SoundEvents.ITEM_PICKUP, 0.35f, 1.45f);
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
