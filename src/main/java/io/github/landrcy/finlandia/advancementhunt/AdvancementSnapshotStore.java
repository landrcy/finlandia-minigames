package io.github.landrcy.finlandia.advancementhunt;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Snapshots a player's existing Survival advancements before an <b>Advancement Hunters</b> or
 * <b>Manhunt</b> match, revokes them cleanly for a level playing field, and restores the exact
 * original advancement state when the player leaves (zero pollution of Survival progress!).
 */
public final class AdvancementSnapshotStore {

    private final Map<UUID, Map<Identifier, List<String>>> snapshots = new HashMap<>();

    public void captureAndReset(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) {
            return;
        }
        UUID uuid = player.getUUID();
        PlayerAdvancements advs = player.getAdvancements();

        if (!snapshots.containsKey(uuid)) {
            Map<Identifier, List<String>> saved = new HashMap<>();
            for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
                if (!isGameplayVanillaAdvancement(holder)) {
                    continue;
                }
                AdvancementProgress prog = advs.getOrStartProgress(holder);
                List<String> done = new ArrayList<>();
                for (String crit : prog.getCompletedCriteria()) {
                    done.add(crit);
                }
                if (!done.isEmpty()) {
                    saved.put(holder.id(), done);
                }
            }
            snapshots.put(uuid, saved);
        }

        revokeAllGameplayAdvancements(player, server);
    }

    public void revokeAllGameplayAdvancements(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) {
            return;
        }
        PlayerAdvancements advs = player.getAdvancements();
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (!isGameplayVanillaAdvancement(holder)) {
                continue;
            }
            AdvancementProgress prog = advs.getOrStartProgress(holder);
            if (!prog.hasProgress()) {
                continue;
            }
            List<String> toRevoke = new ArrayList<>();
            for (String crit : prog.getCompletedCriteria()) {
                toRevoke.add(crit);
            }
            for (String crit : toRevoke) {
                advs.revoke(holder, crit);
            }
        }
    }

    public void revokeSingleAdvancement(ServerPlayer player, AdvancementHolder holder) {
        if (player == null || holder == null) {
            return;
        }
        PlayerAdvancements advs = player.getAdvancements();
        AdvancementProgress prog = advs.getOrStartProgress(holder);
        if (!prog.hasProgress()) {
            return;
        }
        List<String> toRevoke = new ArrayList<>();
        for (String crit : prog.getCompletedCriteria()) {
            toRevoke.add(crit);
        }
        for (String crit : toRevoke) {
            advs.revoke(holder, crit);
        }
    }

    public void restoreAndDiscard(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) {
            return;
        }
        Map<Identifier, List<String>> saved = snapshots.remove(player.getUUID());
        if (saved == null) {
            return;
        }
        revokeAllGameplayAdvancements(player, server);
        PlayerAdvancements advs = player.getAdvancements();
        for (Map.Entry<Identifier, List<String>> entry : saved.entrySet()) {
            AdvancementHolder holder = server.getAdvancements().get(entry.getKey());
            if (holder == null) {
                continue;
            }
            for (String crit : entry.getValue()) {
                advs.award(holder, crit);
            }
        }
    }

    public boolean hasSnapshot(UUID uuid) {
        return snapshots.containsKey(uuid);
    }

    public void clearAll() {
        snapshots.clear();
    }

    private static boolean isGameplayVanillaAdvancement(AdvancementHolder holder) {
        if (holder == null || !"minecraft".equals(holder.id().getNamespace())) {
            return false;
        }
        String p = holder.id().getPath();
        return p.startsWith("story/")
                || p.startsWith("adventure/")
                || p.startsWith("husbandry/")
                || p.startsWith("nether/")
                || p.startsWith("end/");
    }
}
