package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Tracks alive <b>enemy</b> players (never the holder or teammates) for the Bed Wars
 * {@code Player Finder} compass (3 Emeralds, ★ Special).
 * <ul>
 *   <li>Right-clicking cycles to the next alive enemy player.</li>
 *   <li>Continuously updates {@link DataComponents#LODESTONE_TRACKER} so the 32-frame needle
 *       spins directly toward the tracked enemy, and writes the target's UUID &amp; name into
 *       {@link DataComponents#CUSTOM_DATA} so the client patches the target enemy's actual skin face
 *       onto the compass icon!</li>
 * </ul>
 */
public final class PlayerFinderTracker {

    public static final String TAG_TARGET_UUID = "finlandia_pf_target_uuid";
    public static final String TAG_TARGET_NAME = "finlandia_pf_target_name";

    /**
     * Collects all alive, non-respawning enemy players for {@code holder} in deterministic UUID order.
     */
    public List<ServerPlayer> getAliveEnemies(ServerPlayer holder, BedWarsSession session) {
        BedWarsPlayerState holderState = session.getPlayerGameState(holder.getUUID());
        BedWarsTeamColor holderTeam = holderState != null ? holderState.getTeam() : null;
        List<ServerPlayer> enemies = new ArrayList<>();
        for (ServerPlayer candidate : session.getOnlineParticipants()) {
            if (candidate.getUUID().equals(holder.getUUID())) {
                continue;
            }
            BedWarsPlayerState candState = session.getPlayerGameState(candidate.getUUID());
            if (candState == null || candState.isPermanentlyEliminated() || candState.isRespawning()) {
                continue;
            }
            if (holderTeam != null && candState.getTeam() == holderTeam) {
                continue;
            }
            enemies.add(candidate);
        }
        enemies.sort(Comparator.comparing(p -> p.getUUID().toString()));
        return enemies;
    }

    /**
     * Cycles to the next alive enemy player on right-click and immediately updates the compass tracker.
     */
    public boolean cycleTarget(ServerLevel level, ServerPlayer holder, ItemStack stack, BedWarsSession session) {
        if (!BedWarsShopCatalog.isPlayerFinder(stack)) {
            return false;
        }
        List<ServerPlayer> enemies = getAliveEnemies(holder, session);
        if (enemies.isEmpty()) {
            clearTarget(stack);
            holder.sendOverlayMessage(Component.literal("Player Finder: ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("No enemy players to track!").withStyle(ChatFormatting.RED)));
            SoundHelper.play(holder, SoundEvents.VILLAGER_NO, 0.7f, 1.1f);
            return false;
        }

        UUID currentUuid = readTargetUuid(stack);
        int nextIdx = 0;
        if (currentUuid != null) {
            for (int i = 0; i < enemies.size(); i++) {
                if (enemies.get(i).getUUID().equals(currentUuid)) {
                    nextIdx = (i + 1) % enemies.size();
                    break;
                }
            }
        }
        ServerPlayer target = enemies.get(nextIdx);
        applyTarget(level, holder, stack, target, session, true);
        SoundHelper.play(holder, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, 1.35f);
        return true;
    }

    /**
     * Periodically updates every {@code Player Finder} item in active players' inventories so
     * compass needles stay locked onto the tracked enemy's live coordinates and auto-retarget if
     * the tracked enemy dies or disconnects.
     */
    public void tick(ServerLevel level, BedWarsSession session, long tickCount) {
        if (tickCount % 4L != 0L) {
            return;
        }
        for (ServerPlayer holder : session.getOnlineParticipants()) {
            BedWarsPlayerState pState = session.getPlayerGameState(holder.getUUID());
            if (pState == null || pState.isPermanentlyEliminated() || pState.isRespawning()) {
                continue;
            }
            List<ServerPlayer> enemies = null;
            int invSize = holder.getInventory().getContainerSize();
            for (int slot = 0; slot < invSize; slot++) {
                ItemStack stack = holder.getInventory().getItem(slot);
                if (!BedWarsShopCatalog.isPlayerFinder(stack)) {
                    continue;
                }
                if (enemies == null) {
                    enemies = getAliveEnemies(holder, session);
                }
                if (enemies.isEmpty()) {
                    clearTarget(stack);
                    continue;
                }
                UUID curUuid = readTargetUuid(stack);
                ServerPlayer chosen = null;
                if (curUuid != null) {
                    for (ServerPlayer e : enemies) {
                        if (e.getUUID().equals(curUuid)) {
                            chosen = e;
                            break;
                        }
                    }
                }
                if (chosen == null) {
                    chosen = enemies.getFirst();
                }
                boolean holdingInHand = (stack == holder.getMainHandItem() || stack == holder.getOffhandItem());
                applyTarget(level, holder, stack, chosen, session, holdingInHand);
            }
        }
    }

    public void applyTarget(
            ServerLevel level,
            ServerPlayer holder,
            ItemStack stack,
            ServerPlayer target,
            BedWarsSession session,
            boolean showActionBar
    ) {
        CustomData existing = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = existing != null ? existing.copyTag() : new CompoundTag();
        tag.putString(BedWarsShopCatalog.BW_ITEM_TAG, BedWarsShopCatalog.ID_PLAYER_FINDER);
        tag.putString(TAG_TARGET_UUID, target.getUUID().toString());
        tag.putString(TAG_TARGET_NAME, target.getName().getString());
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);

        // tracked=false prevents MC from clearing the tracker when no lodestone block is at target's feet!
        stack.set(DataComponents.LODESTONE_TRACKER,
                new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), target.blockPosition())), false));

        BedWarsPlayerState tState = session.getPlayerGameState(target.getUUID());
        ChatFormatting teamColor = tState != null ? tState.getTeam().getChatColor() : ChatFormatting.RED;
        String teamLabel = tState != null ? tState.getTeam().getDisplayName() : "Enemy";
        int dist = (int) Math.round(holder.position().distanceTo(target.position()));

        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Player Finder ")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true))
                .append(Component.literal("(" + target.getName().getString() + " • " + dist + "m)")
                        .withStyle(s -> s.withItalic(false).withColor(teamColor).withBold(false))));

        if (showActionBar) {
            holder.sendOverlayMessage(Component.literal("Tracking ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(target.getName().getString()).withStyle(teamColor, ChatFormatting.BOLD))
                    .append(Component.literal(" [" + teamLabel + "] • " + dist + "m ")
                            .withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal("(Right-click to swap)").withStyle(ChatFormatting.DARK_GRAY)));
        }
    }

    public static void clearTarget(ItemStack stack) {
        CustomData existing = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = existing != null ? existing.copyTag() : new CompoundTag();
        tag.putString(BedWarsShopCatalog.BW_ITEM_TAG, BedWarsShopCatalog.ID_PLAYER_FINDER);
        tag.remove(TAG_TARGET_UUID);
        tag.remove(TAG_TARGET_NAME);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        stack.remove(DataComponents.LODESTONE_TRACKER);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Player Finder")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
    }

    public static UUID readTargetUuid(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return null;
        }
        String raw = data.copyTag().getStringOr(TAG_TARGET_UUID, "");
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
