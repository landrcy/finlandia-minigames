package io.github.landrcy.finlandia.core;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Captures a player's full pre-minigame state and restores it cleanly when they leave.
 */
public final class PlayerSnapshot {

    private final ResourceKey<Level> dimension;
    private final double x;
    private final double y;
    private final double z;
    private final float yRot;
    private final float xRot;
    private final GameType gameMode;
    private final boolean mayfly;
    private final boolean flying;
    private final float health;
    private final int foodLevel;
    private final float saturation;
    private final int experienceLevel;
    private final float experienceProgress;
    private final List<ItemStack> inventoryItems;
    private final List<ItemStack> enderChestItems;
    private final List<MobEffectInstance> effects;
    private final ServerPlayer.RespawnConfig respawnConfig;

    private PlayerSnapshot(
            ResourceKey<Level> dimension,
            double x,
            double y,
            double z,
            float yRot,
            float xRot,
            GameType gameMode,
            boolean mayfly,
            boolean flying,
            float health,
            int foodLevel,
            float saturation,
            int experienceLevel,
            float experienceProgress,
            List<ItemStack> inventoryItems,
            List<ItemStack> enderChestItems,
            List<MobEffectInstance> effects,
            ServerPlayer.RespawnConfig respawnConfig
    ) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yRot = yRot;
        this.xRot = xRot;
        this.gameMode = gameMode;
        this.mayfly = mayfly;
        this.flying = flying;
        this.health = health;
        this.foodLevel = foodLevel;
        this.saturation = saturation;
        this.experienceLevel = experienceLevel;
        this.experienceProgress = experienceProgress;
        this.inventoryItems = inventoryItems;
        this.enderChestItems = enderChestItems;
        this.effects = effects;
        this.respawnConfig = respawnConfig;
    }

    public static PlayerSnapshot capture(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int size = inv.getContainerSize();
        List<ItemStack> items = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            items.add(inv.getItem(i).copy());
        }
        var eInv = player.getEnderChestInventory();
        int eSize = eInv.getContainerSize();
        List<ItemStack> eItems = new ArrayList<>(eSize);
        for (int i = 0; i < eSize; i++) {
            eItems.add(eInv.getItem(i).copy());
        }
        List<MobEffectInstance> activeEffects = new ArrayList<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            activeEffects.add(new MobEffectInstance(inst));
        }

        return new PlayerSnapshot(
                player.level().dimension(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot(),
                player.gameMode.getGameModeForPlayer(),
                player.getAbilities().mayfly,
                player.getAbilities().flying,
                player.getHealth(),
                player.getFoodData().getFoodLevel(),
                player.getFoodData().getSaturationLevel(),
                player.experienceLevel,
                player.experienceProgress,
                items,
                eItems,
                activeEffects,
                player.getRespawnConfig()
        );
    }

    public void restoreStateOnly(ServerPlayer player) {
        player.removeAllEffects();
        PlayerStateStore.resetPlayerAttributes(player);
        Inventory inv = player.getInventory();
        inv.clearContent();
        int size = Math.min(inv.getContainerSize(), inventoryItems.size());
        for (int i = 0; i < size; i++) {
            inv.setItem(i, inventoryItems.get(i).copy());
        }
        var eInv = player.getEnderChestInventory();
        eInv.clearContent();
        int eSize = Math.min(eInv.getContainerSize(), enderChestItems.size());
        for (int i = 0; i < eSize; i++) {
            eInv.setItem(i, enderChestItems.get(i).copy());
        }
        player.setGameMode(gameMode);
        player.getAbilities().mayfly = mayfly;
        player.getAbilities().flying = flying;
        player.onUpdateAbilities();
        player.setHealth(Math.max(1.0f, Math.min(health, player.getMaxHealth())));
        player.getFoodData().setFoodLevel(foodLevel);
        player.getFoodData().setSaturation(saturation);
        player.experienceLevel = experienceLevel;
        player.experienceProgress = experienceProgress;
        player.clearFire();
        player.fallDistance = 0.0;
        for (MobEffectInstance effect : effects) {
            player.addEffect(new MobEffectInstance(effect));
        }
        player.setRespawnPosition(respawnConfig, false);
        player.containerMenu.broadcastChanges();
    }

    public void restoreTo(ServerPlayer player, MinecraftServer server) {
        restoreStateOnly(player);

        ServerLevel targetLevel = server.getLevel(dimension);
        if (targetLevel == null) {
            targetLevel = server.overworld();
        }
        int cx = net.minecraft.core.BlockPos.containing(x, y, z).getX() >> 4;
        int cz = net.minecraft.core.BlockPos.containing(x, y, z).getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                targetLevel.getChunk(cx + dx, cz + dz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
            }
        }
        player.teleportTo(targetLevel, x, y, z, Set.of(), yRot, xRot, true);
        player.containerMenu.broadcastChanges();
    }
}
