package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import io.github.landrcy.finlandia.network.GunActionPayload;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * True FPS input controller for Finlandia Gun Game:
 * <ul>
 *   <li><b>Left-Click</b> = Shoot (hold Left-Click for Full-Auto on the M16A2 Rifle!)</li>
 *   <li><b>Right-Click Hold</b> = Smooth Aim Down Sights (ADS) + Sniper/Railgun Optics + Bow Draw Charge</li>
 *   <li><b>{@code R} Key</b> = Reload (configurable via Minecraft Controls -&gt; Gameplay)</li>
 * </ul>
 */
public final class GunClientControls {

    private static KeyMapping reloadKey;
    private static int localShotCooldownTicks = 0;

    private GunClientControls() {}

    public static void register() {
        reloadKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.finlandia.reload",
                InputConstants.KEY_R,
                KeyMapping.Category.GAMEPLAY
        ));
    }

    private static boolean hasOpenScreen(Minecraft mc) {
        return mc.gui != null && mc.gui.screen() != null;
    }

    /**
     * Called on every client tick to process {@code R} reload clicks, Right-Click Hold ADS state,
     * Compound Bow draw charging, and full-auto cooldown decay.
     */
    public static void tick(Minecraft mc) {
        if (localShotCooldownTicks > 0) {
            localShotCooldownTicks--;
        }
        GunClientState.tickLocalKatanaTimers();
        if (mc == null || mc.player == null || mc.level == null || hasOpenScreen(mc)) {
            GunClientState.setLocalAdsInput(false, false);
            GunClientState.resetLocalRailCharge();
            return;
        }

        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof FinlandiaGunItem gun)) {
            GunClientState.setLocalAdsInput(false, false);
            GunClientState.resetLocalRailCharge();
            if (reloadKey != null) {
                boolean pressedR = false;
                while (reloadKey.consumeClick()) {
                    pressedR = true;
                }
                // R key while holding Honjo Katana cleanly toggles Draw / Sheathe!
                if (pressedR && io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatana(held)) {
                    ClientPlayNetworking.send(new GunActionPayload(GunActionPayload.ACTION_KATANA_TOGGLE_SHEATH, false, 0.0f));
                }
            }
            return;
        }

        // 1. Handle R key Reload
        if (reloadKey != null) {
            boolean pressedReload = false;
            while (reloadKey.consumeClick()) {
                pressedReload = true;
            }
            if (pressedReload && !mc.player.getCooldowns().isOnCooldown(held) && !GunClientState.isReloading(mc.player.getId())) {
                int ammo = gun.getAmmo(held);
                if (ammo < gun.getMaxAmmo()) {
                    GunClientState.resetLocalRailCharge();
                    triggerClientReload(mc, gun);
                }
            }
        }

        // 2. Handle Right-Click Hold ADS (suppressed while reloading)
        boolean holdingRmb = mc.options.keyUse.isDown() && !GunClientState.isReloading(mc.player.getId());
        GunClientState.setLocalAdsInput(holdingRmb, gun.isDrawCharged());

        // 3. Handle Hold-Left-Click Railgun Charge-Up -> Release-to-Fire Bigger Laser!
        if (gun.isChargeFire()) {
            boolean blocked = mc.player.isSpectator()
                    || localShotCooldownTicks > 0
                    || mc.player.getCooldowns().isOnCooldown(held)
                    || GunClientState.isReloading(mc.player.getId());
            if (blocked) {
                GunClientState.resetLocalRailCharge();
            } else if (GunClientState.isLocalRailCharging()) {
                if (mc.options.keyAttack.isDown()) {
                    int maxT = gun.getMaxChargeTicks();
                    int prevT = Math.round(GunClientState.getLocalRailCharge(0.0f) * maxT);
                    int ticks = GunClientState.advanceLocalRailCharge();
                    float frac = ticks / (float) Math.max(1, maxT);
                    // Rising sci-fi gauss coil charge hum every 4 ticks + crisp 100% Overcharge lock chime!
                    if (ticks == maxT && prevT < maxT) {
                        mc.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 0.55f, 1.95f);
                        mc.player.playSound(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, 0.35f, 1.75f);
                    } else if (ticks < maxT && (ticks == 1 || ticks % 4 == 0)) {
                        mc.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.32f, 0.72f + frac * 1.15f);
                    }
                } else {
                    // Released Left-Click -> unleash Railgun laser scaled by exact charge (0.0 .. 1.0)!
                    float charge = GunClientState.getLocalRailCharge(1.0f);
                    GunClientState.resetLocalRailCharge();
                    tryShoot(mc, gun, held, charge);
                }
            }
        } else {
            GunClientState.resetLocalRailCharge();
        }

        // 4. Handle Hold-Left-Click Full-Auto (M16A2 Rifle!)
        if (gun.isFullAuto() && mc.options.keyAttack.isDown()) {
            tryShoot(mc, gun, held, 1.0f);
        }
    }

    /** Called by {@link io.github.landrcy.finlandia.client.mixin.GunInputMixin} when Left-Clicking a Sheathed Katana. */
    public static void onKatanaSheathedLeftClick(Minecraft mc) {
        if (mc == null || mc.player == null || hasOpenScreen(mc) || mc.player.isSpectator()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (mc.player.getCooldowns().isOnCooldown(held)) {
            return;
        }
        GunClientState.triggerLocalKatanaIaido();
        ClientPlayNetworking.send(new GunActionPayload(GunActionPayload.ACTION_KATANA_IAIDO_SLASH, false, 1.0f));
    }

    /** Called by {@link io.github.landrcy.finlandia.client.mixin.GunInputMixin} on initial Left-Click press. */
    public static void onLeftClickPress(Minecraft mc) {
        if (mc == null || mc.player == null || hasOpenScreen(mc)) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof FinlandiaGunItem gun) {
            if (gun.isChargeFire()) {
                if (mc.player.isSpectator()
                        || localShotCooldownTicks > 0
                        || mc.player.getCooldowns().isOnCooldown(held)
                        || GunClientState.isReloading(mc.player.getId())) {
                    return;
                }
                if (gun.getAmmo(held) <= 0) {
                    triggerClientReload(mc, gun);
                    return;
                }
                if (!GunClientState.isLocalRailCharging()) {
                    GunClientState.startLocalRailCharge(gun.getMaxChargeTicks());
                }
            } else {
                tryShoot(mc, gun, held, 1.0f);
            }
        }
    }

    /** Called by {@link io.github.landrcy.finlandia.client.mixin.GunInputMixin} while holding Left-Click. */
    public static void onLeftClickHold(Minecraft mc) {
        if (mc == null || mc.player == null || hasOpenScreen(mc)) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof FinlandiaGunItem gun && gun.isFullAuto()) {
            tryShoot(mc, gun, held, 1.0f);
        }
    }

    private static void tryShoot(Minecraft mc, FinlandiaGunItem gun, ItemStack held, float explicitCharge) {
        if (mc.player == null || mc.player.isSpectator()) {
            return;
        }
        if (localShotCooldownTicks > 0 || mc.player.getCooldowns().isOnCooldown(held) || GunClientState.isReloading(mc.player.getId())) {
            return;
        }

        int ammo = gun.getAmmo(held);
        if (ammo <= 0) {
            triggerClientReload(mc, gun);
            return;
        }

        boolean ads = GunClientState.isLocalAdsHeld();
        float charge;
        if (gun.isDrawCharged()) {
            charge = Math.max(0.45f, GunClientState.getLocalDrawCharge());
        } else if (gun.isChargeFire()) {
            charge = Math.max(0.0f, Math.min(1.0f, explicitCharge));
        } else {
            charge = 1.0f;
        }

        if (gun.isDrawCharged() && mc.player.isUsingItem()) {
            mc.player.stopUsingItem();
            GunClientState.resetLocalDrawCharge();
        }
        ClientPlayNetworking.send(new GunActionPayload(GunActionPayload.ACTION_SHOOT, ads, charge));
        localShotCooldownTicks = Math.max(1, gun.getFireCooldownTicks());

        if (gun.isDrawCharged()) {
            GunClientState.resetLocalDrawCharge();
        }

        // Instant 0ms local recoil kickback (tightened by 42% while ADS; amplified on full-charge Railgun!)
        float adsRecoilMult = ads ? 0.58f : (mc.player.isShiftKeyDown() ? 0.78f : 1.0f);
        float chargeRecoilMult = gun.isChargeFire() ? (0.75f + charge * 0.65f) : 1.0f;
        mc.player.setXRot(Math.max(-90.0f, mc.player.getXRot() - gun.getRecoilPitchDeg() * adsRecoilMult * chargeRecoilMult));
        GunClientState.triggerLocalShot(mc.player.getId(), gun.getRecoilVisualStrength() * adsRecoilMult * chargeRecoilMult);
    }

    private static void triggerClientReload(Minecraft mc, FinlandiaGunItem gun) {
        if (mc.player == null) {
            return;
        }
        ClientPlayNetworking.send(new GunActionPayload(GunActionPayload.ACTION_RELOAD, false, 0.0f));
        GunClientState.triggerLocalReload(mc.player.getId(), gun.getReloadCooldownTicks());
        GunClientState.setLocalAdsInput(false, false);
        GunClientState.resetLocalRailCharge();
        localShotCooldownTicks = Math.max(localShotCooldownTicks, gun.getReloadCooldownTicks());
    }
}
