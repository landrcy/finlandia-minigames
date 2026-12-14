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
 * aiming down sights (Right-Click Hold ADS), Compound Bow draw charge, recoil kickback,
 * sprint low-ready transitions, and 3-phase magazine-swap reload animations!
 */
public final class GunClientState {

    public static final class AnimState {
        float prevRecoil = 0.0f;
        float recoil = 0.0f;
        float prevSprint = 0.0f;
        float sprint = 0.0f;
        float prevAds = 0.0f;
        float ads = 0.0f;
        float prevDrawCharge = 0.0f;
        float drawCharge = 0.0f;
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
    private static boolean localAdsHeld = false;
    private static float localSmoothAds = 0.0f;
    private static long lastAdsFrameNs = 0L;
    private static int localDrawTicks = 0;
    private static boolean localRailCharging = false;
    private static int localRailChargeTicks = 0;
    private static int prevLocalRailChargeTicks = 0;
    private static int localRailMaxTicks = 22;
    private static int localKatanaParryTicks = 0;
    private static int prevLocalKatanaParryTicks = 0;
    private static int localKatanaIaidoTicks = 0;
    private static int prevLocalKatanaIaidoTicks = 0;

    private GunClientState() {}

    public static void reset() {
        STATES.clear();
        localAdsHeld = false;
        localSmoothAds = 0.0f;
        lastAdsFrameNs = 0L;
        localDrawTicks = 0;
        localRailCharging = false;
        localRailChargeTicks = 0;
        prevLocalRailChargeTicks = 0;
        localKatanaParryTicks = 0;
        prevLocalKatanaParryTicks = 0;
        localKatanaIaidoTicks = 0;
        prevLocalKatanaIaidoTicks = 0;
    }

    public static void triggerLocalKatanaParry() {
        localKatanaParryTicks = 12;
        prevLocalKatanaParryTicks = 12;
    }

    public static void triggerLocalKatanaIaido() {
        localKatanaIaidoTicks = 7;
        prevLocalKatanaIaidoTicks = 7;
    }

    public static void tickLocalKatanaTimers() {
        prevLocalKatanaParryTicks = localKatanaParryTicks;
        if (localKatanaParryTicks > 0) localKatanaParryTicks--;
        prevLocalKatanaIaidoTicks = localKatanaIaidoTicks;
        if (localKatanaIaidoTicks > 0) localKatanaIaidoTicks--;
    }

    public static float getLocalKatanaParryBlend(float partialTick) {
        if (localKatanaParryTicks <= 0 && prevLocalKatanaParryTicks <= 0) return 0.0f;
        float rem = Mth.lerp(partialTick, (float) prevLocalKatanaParryTicks, (float) localKatanaParryTicks);
        return Mth.clamp(rem / 3.0f, 0.0f, 1.0f);
    }

    public static float getLocalKatanaIaidoProgress(float partialTick) {
        if (localKatanaIaidoTicks <= 0 && prevLocalKatanaIaidoTicks <= 0) return 0.0f;
        float rem = Mth.lerp(partialTick, (float) prevLocalKatanaIaidoTicks, (float) localKatanaIaidoTicks);
        return Mth.clamp(1.0f - rem / 7.0f, 0.0f, 1.0f);
    }

    public static boolean isLocalAdsHeld() {
        return localAdsHeld;
    }

    public static float getLocalDrawCharge() {
        return Mth.clamp(localDrawTicks / 11.0f, 0.0f, 1.0f);
    }

    public static boolean isLocalRailCharging() {
        return localRailCharging;
    }

    public static void startLocalRailCharge(int maxTicks) {
        localRailCharging = true;
        localRailMaxTicks = Math.max(1, maxTicks);
        localRailChargeTicks = 0;
        prevLocalRailChargeTicks = 0;
    }

    public static int advanceLocalRailCharge() {
        prevLocalRailChargeTicks = localRailChargeTicks;
        if (localRailCharging) {
            localRailChargeTicks = Math.min(localRailMaxTicks, localRailChargeTicks + 1);
        }
        return localRailChargeTicks;
    }

    public static float getLocalRailCharge(float partialTick) {
        if (!localRailCharging && localRailChargeTicks <= 0 && prevLocalRailChargeTicks <= 0) {
            return 0.0f;
        }
        float t = Mth.lerp(partialTick, (float) prevLocalRailChargeTicks, (float) localRailChargeTicks);
        return Mth.clamp(t / (float) Math.max(1, localRailMaxTicks), 0.0f, 1.0f);
    }

    public static void resetLocalRailCharge() {
        localRailCharging = false;
        localRailChargeTicks = 0;
        prevLocalRailChargeTicks = 0;
    }

    public static void setLocalAdsInput(boolean held, boolean isDrawChargedWeapon) {
        localAdsHeld = held;
        if (held && isDrawChargedWeapon) {
            localDrawTicks = Math.min(11, localDrawTicks + 1);
        } else {
            localDrawTicks = 0;
        }
    }

    public static void resetLocalDrawCharge() {
        localDrawTicks = 0;
    }

    public static void triggerLocalShot(int entityId, float strength) {
        AnimState s = STATES.computeIfAbsent(entityId, k -> new AnimState());
        s.recoil = Math.min(2.6f, Math.max(s.recoil * 0.42f, 0.0f) + Math.max(0.45f, strength));
        s.prevRecoil = Math.max(s.prevRecoil, s.recoil * 0.35f);
        s.reloadRemaining = 0;
        s.prevReloadRemaining = 0;
        s.lastLocalShotMs = System.currentTimeMillis();
        s.staleTicks = 0;
    }

    public static void triggerLocalReload(int entityId, int durationTicks) {
        AnimState s = STATES.computeIfAbsent(entityId, k -> new AnimState());
        s.reloadDuration = Math.max(1, durationTicks);
        s.reloadRemaining = s.reloadDuration;
        s.prevReloadRemaining = s.reloadDuration;
        s.lastLocalReloadMs = System.currentTimeMillis();
        s.staleTicks = 0;
    }

    public static void tick(Minecraft client) {
        if (client == null || client.level == null) {
            reset();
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
                    existing.prevAds = existing.ads;
                    existing.ads *= 0.5f;
                    existing.prevDrawCharge = existing.drawCharge;
                    existing.drawCharge = 0.0f;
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
            s.recoil *= 0.54f;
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
                    s.recoil = Math.min(2.6f, s.recoil * 0.4f + gun.getRecoilVisualStrength());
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

            // Smooth Right-Click Hold ADS blend (0 -> 1 in ~3 ticks; suppressed while reloading)
            s.prevAds = s.ads;
            boolean wantAds = (id == localId) && localAdsHeld && s.reloadRemaining <= 0;
            float targetAds = wantAds ? 1.0f : 0.0f;
            float adsRate = gun.hasScopeOverlay() ? 0.38f : 0.44f;
            s.ads = Mth.lerp(adsRate, s.ads, targetAds);
            if (Math.abs(s.ads - targetAds) < 0.004f) {
                s.ads = targetAds;
            }

            // Smooth Compound Bow draw charge
            s.prevDrawCharge = s.drawCharge;
            s.drawCharge = (id == localId && gun.isDrawCharged() && wantAds) ? getLocalDrawCharge() : 0.0f;

            // Smooth tactical sprint low-ready blend (suppressed while ADS, firing, or reloading)
            s.prevSprint = s.sprint;
            boolean wantSprintPose = player.isSprinting() && s.ads < 0.12f && s.recoil < 0.08f && s.reloadRemaining <= 0;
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
        return s == null ? 0.0f : Mth.lerp(partialTick, s.prevRecoil, s.recoil);
    }

    public static float getSprintBlend(int entityId, float partialTick) {
        AnimState s = STATES.get(entityId);
        return s == null ? 0.0f : Mth.lerp(partialTick, s.prevSprint, s.sprint);
    }

    public static float getAdsBlend(int entityId, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && mc.player.getId() == entityId) {
            return updateAndGetLocalSmoothAds(mc, entityId);
        }
        AnimState s = STATES.get(entityId);
        return s == null ? 0.0f : Mth.lerp(partialTick, s.prevAds, s.ads);
    }

    private static float updateAndGetLocalSmoothAds(Minecraft mc, int entityId) {
        long now = System.nanoTime();
        float dt = lastAdsFrameNs == 0L ? 0.016f : (float) ((now - lastAdsFrameNs) * 1e-9);
        lastAdsFrameNs = now;
        if (dt < 0.0f) dt = 0.0f;
        if (dt > 0.05f) dt = 0.05f;

        boolean holdingGun = FinlandiaGunItem.isGun(mc.player.getMainHandItem());
        boolean noOpenScreen = (mc.gui == null || mc.gui.screen() == null);
        boolean wantAds = holdingGun
                && noOpenScreen
                && !isReloading(entityId)
                && mc.options.keyUse.isDown();
        float target = wantAds ? 1.0f : 0.0f;
        // Snappy ~80ms frame-rate-independent FPS ADS snap (zero 20Hz stutter, zero input lag!)
        float step = Math.min(1.0f, dt * 13.0f);
        localSmoothAds += (target - localSmoothAds) * step;
        if (Math.abs(target - localSmoothAds) < 0.002f) {
            localSmoothAds = target;
        }
        return localSmoothAds;
    }

    public static float getDrawCharge(int entityId, float partialTick) {
        AnimState s = STATES.get(entityId);
        return s == null ? 0.0f : Mth.lerp(partialTick, s.prevDrawCharge, s.drawCharge);
    }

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
