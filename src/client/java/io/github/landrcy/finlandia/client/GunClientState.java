package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client-side per-player firearm animation state driving realistic 1st-person &amp; 3rd-person
 * tactical pistol holding, crisp recoil kickback, sprint low-ready transitions, and 3-phase
 * magazine-swap reload animations for both the local player AND all remote players in multiplayer!
 */
public final class GunClientState {

    public static final class AnimState {
        float prevRecoil = 0.0f;
        float recoil = 0.0f;
        float prevSprint = 0.0f;
        float sprint = 0.0f;
        int reloadDuration = 0;
        int prevReloadRemaining = 0;
        int reloadRemaining = 0;
        int lastShotSeq = -1;
        int lastReloadSeq = -1;
        int staleTicks = 0;
        long lastLocalShotMs = 0L;
        long lastLocalReloadMs = 0L;
    }

    private static final Map<Integer, AnimState> STATES = new HashMap<>();

    private GunClientState() {}

    public static void reset() {
        STATES.clear();
    }

    /**
     * Triggered immediately (0ms latency) when the local player fires a gun on the client.
     */
    public static void triggerLocalShot(int entityId, float strength) {
        AnimState s = STATES.computeIfAbsent(entityId, k -> new AnimState());
        s.recoil = Math.min(1.45f, Math.max(s.recoil * 0.45f, 0.0f) + Math.max(0.5f, strength));
        s.prevRecoil = Math.max(s.prevRecoil, s.recoil * 0.35f);
        s.reloadRemaining = 0;
        s.prevReloadRemaining = 0;
        s.lastLocalShotMs = System.currentTimeMillis();
        s.staleTicks = 0;
    }

    /**
     * Triggered immediately (0ms latency) when the local player starts a reload on the client.
     */
    public static void triggerLocalReload(int entityId, int durationTicks) {
        AnimState s = STATES.computeIfAbsent(entityId, k -> new AnimState());
        s.reloadDuration = Math.max(1, durationTicks);
        s.reloadRemaining = s.reloadDuration;
        s.prevReloadRemaining = s.reloadDuration;
        s.lastLocalReloadMs = System.currentTimeMillis();
        s.staleTicks = 0;
    }

    /**
     * Called once every client tick to decay recoil/reload timers smoothly, track sprint low-ready
     * blend, and detect remote players' shots &amp; reloads from their synced held ItemStack NBT.
     */
    public static void tick(Minecraft client) {
        if (client == null || client.level == null) {
            STATES.clear();
            return;
        }

        int localId = client.player != null ? client.player.getId() : Integer.MIN_VALUE;
        long nowMs = System.currentTimeMillis();

        for (AnimState s : STATES.values()) {
            s.staleTicks++;
        }

        for (AbstractClientPlayer player : client.level.players()) {
            ItemStack held = getHeldGun(player);
            int id = player.getId();
            if (held.isEmpty()) {
                AnimState existing = STATES.get(id);
                if (existing != null) {
                    existing.prevRecoil = existing.recoil;
                    existing.recoil *= 0.45f;
                    existing.prevSprint = existing.sprint;
                    existing.sprint *= 0.6f;
                    existing.prevReloadRemaining = existing.reloadRemaining;
                    existing.reloadRemaining = Math.max(0, existing.reloadRemaining - 1);
                    existing.lastShotSeq = -1;
                    existing.lastReloadSeq = -1;
                }
                continue;
            }

            FinlandiaGunItem gun = (FinlandiaGunItem) held.getItem();
            AnimState s = STATES.computeIfAbsent(id, k -> new AnimState());
            s.staleTicks = 0;

            s.prevRecoil = s.recoil;
            s.recoil *= 0.56f;
            if (s.recoil < 0.005f) {
                s.recoil = 0.0f;
            }

            s.prevReloadRemaining = s.reloadRemaining;
            if (s.reloadRemaining > 0) {
                s.reloadRemaining--;
            }

            // Detect server-synced shots & reloads (drives 3rd-person animations for remote players!)
            int shotSeq = FinlandiaGunItem.getShotSeq(held);
            int reloadSeq = FinlandiaGunItem.getReloadSeq(held);

            if (s.lastShotSeq >= 0 && shotSeq != s.lastShotSeq) {
                boolean skipLocalEcho = (id == localId) && (nowMs - s.lastLocalShotMs < 180L);
                if (!skipLocalEcho) {
                    s.recoil = Math.min(1.45f, s.recoil * 0.4f + gun.getRecoilVisualStrength());
                }
            }
            s.lastShotSeq = shotSeq;

            if (s.lastReloadSeq >= 0 && reloadSeq != s.lastReloadSeq) {
                boolean skipLocalEcho = (id == localId) && (nowMs - s.lastLocalReloadMs < 300L);
                if (!skipLocalEcho) {
                    s.reloadDuration = Math.max(1, gun.getReloadCooldownTicks());
                    s.reloadRemaining = s.reloadDuration;
                    s.prevReloadRemaining = s.reloadDuration;
                }
            }
            s.lastReloadSeq = reloadSeq;

            // Smooth tactical sprint low-ready blend (suppressed while actively firing or reloading)
            s.prevSprint = s.sprint;
            boolean wantSprintPose = player.isSprinting() && s.recoil < 0.08f && s.reloadRemaining <= 0;
            float targetSprint = wantSprintPose ? 1.0f : 0.0f;
            s.sprint = Mth.lerp(0.28f, s.sprint, targetSprint);
            if (Math.abs(s.sprint - targetSprint) < 0.004f) {
                s.sprint = targetSprint;
            }
        }

        Iterator<Map.Entry<Integer, AnimState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().staleTicks > 80) {
                it.remove();
            }
        }
    }

    private static ItemStack getHeldGun(AbstractClientPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (FinlandiaGunItem.isGun(main)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (FinlandiaGunItem.isGun(off)) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    public static float getRecoil(int entityId, float partialTick) {
        AnimState s = STATES.get(entityId);
        if (s == null) {
            return 0.0f;
        }
        return Mth.lerp(partialTick, s.prevRecoil, s.recoil);
    }

    public static float getSprintBlend(int entityId, float partialTick) {
        AnimState s = STATES.get(entityId);
        if (s == null) {
            return 0.0f;
        }
        return Mth.lerp(partialTick, s.prevSprint, s.sprint);
    }

    /**
     * Returns reload progress in {@code [0, 1]} while actively reloading, or {@code 0.0f} when idle.
     */
    public static float getReloadProgress(int entityId, float partialTick) {
        AnimState s = STATES.get(entityId);
        if (s == null || s.reloadDuration <= 0 || (s.reloadRemaining <= 0 && s.prevReloadRemaining <= 0)) {
            return 0.0f;
        }
        float remaining = Mth.lerp(partialTick, (float) s.prevReloadRemaining, (float) s.reloadRemaining);
        return Mth.clamp(1.0f - (remaining / (float) s.reloadDuration), 0.0f, 1.0f);
    }

    public static boolean isReloading(int entityId) {
        AnimState s = STATES.get(entityId);
        return s != null && (s.reloadRemaining > 0 || s.prevReloadRemaining > 0);
    }
}
