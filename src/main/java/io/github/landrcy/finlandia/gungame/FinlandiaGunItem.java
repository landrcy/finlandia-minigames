package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Shared base class for all Finlandia Gun Game ranged weapons.
 * <ul>
 *   <li><b>Left-Click</b> = Shoot (hold Left-Click for true Full-Auto on the M16A2 Rifle!)</li>
 *   <li><b>Right-Click Hold</b> = Aim Down Sights (ADS) with smooth sight alignment, FOV zoom, pinpoint accuracy,
 *       mil-dot Sniper Scope on Barrett .50, cyan Holo-Optic on Railgun, and draw-charge on Compound Bow!</li>
 *   <li><b>{@code R} Key</b> = Tactical Reload (plus auto-reload when clicking empty!)</li>
 *   <li>Fires actual physical {@link FinlandiaBulletEntity} projectiles with caliber-unique speed, drop, piercing,
 *       EMP arcs, glass shattering, deflection, and real recorded mono {@code .ogg} SFX!</li>
 * </ul>
 */
public abstract class FinlandiaGunItem extends Item {

    public enum HoldStyle {
        PISTOL,
        HEAVY_PISTOL,
        ASSAULT_RIFLE,
        SNIPER_RIFLE,
        RAILGUN,
        COMPOUND_BOW
    }

    public static final String TAG_AMMO = "sa35_ammo";
    public static final String TAG_SHOT_SEQ = "gun_shot_seq";
    public static final String TAG_RELOAD_SEQ = "gun_reload_seq";

    private static final DustParticleOptions TRACER_RAIL_CORE = new DustParticleOptions(0x30E8FF, 0.48f);
    private static final DustParticleOptions TRACER_ARROW_WAKE = new DustParticleOptions(0xD8E4EC, 0.24f);
    private static final DustParticleOptions BRASS_CASING = new DustParticleOptions(0xE8B93A, 0.36f);

    private static volatile BiConsumer<Integer, Float> clientShotHook = null;
    private static volatile BiConsumer<Integer, Integer> clientReloadHook = null;

    private final String shortLabel;
    private final HoldStyle holdStyle;
    private final int maxAmmo;
    private final double range;
    private final int fireCooldownTicks;
    private final int reloadCooldownTicks;
    private final float bodyDamage;
    private final float headshotDamage;
    private final float recoilPitchDeg;
    private final float recoilVisualStrength;
    private final Supplier<SoundEvent> fireSound;
    private final Supplier<SoundEvent> reloadSound;
    private final float fireSoundVolume;

    protected FinlandiaGunItem(
            Properties properties,
            String shortLabel,
            HoldStyle holdStyle,
            int maxAmmo,
            double range,
            int fireCooldownTicks,
            int reloadCooldownTicks,
            float bodyDamage,
            float headshotDamage,
            float recoilPitchDeg,
            float recoilVisualStrength,
            Supplier<SoundEvent> fireSound,
            Supplier<SoundEvent> reloadSound,
            float fireSoundVolume
    ) {
        super(properties);
        this.shortLabel = shortLabel;
        this.holdStyle = holdStyle;
        this.maxAmmo = maxAmmo;
        this.range = range;
        this.fireCooldownTicks = fireCooldownTicks;
        this.reloadCooldownTicks = reloadCooldownTicks;
        this.bodyDamage = bodyDamage;
        this.headshotDamage = headshotDamage;
        this.recoilPitchDeg = recoilPitchDeg;
        this.recoilVisualStrength = recoilVisualStrength;
        this.fireSound = fireSound;
        this.reloadSound = reloadSound;
        this.fireSoundVolume = fireSoundVolume;
    }

    public static void registerClientAnimationHooks(
            BiConsumer<Integer, Float> onShot,
            BiConsumer<Integer, Integer> onReload
    ) {
        clientShotHook = onShot;
        clientReloadHook = onReload;
    }

    public static void notifyLocalShot(int entityId, float strength) {
        BiConsumer<Integer, Float> hook = clientShotHook;
        if (hook != null) {
            hook.accept(entityId, strength);
        }
    }

    public static void notifyLocalReload(int entityId, int durationTicks) {
        BiConsumer<Integer, Integer> hook = clientReloadHook;
        if (hook != null) {
            hook.accept(entityId, durationTicks);
        }
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public HoldStyle getHoldStyle() {
        return holdStyle;
    }

    public int getMaxAmmo() {
        return maxAmmo;
    }

    public double getRange() {
        return range;
    }

    public int getFireCooldownTicks() {
        return fireCooldownTicks;
    }

    public int getReloadCooldownTicks() {
        return reloadCooldownTicks;
    }

    public float getBodyDamage() {
        return bodyDamage;
    }

    public float getHeadshotDamage() {
        return headshotDamage;
    }

    public float getRecoilPitchDeg() {
        return recoilPitchDeg;
    }

    public float getRecoilVisualStrength() {
        return recoilVisualStrength;
    }

    public SoundEvent getFireSound() {
        return fireSound.get();
    }

    public SoundEvent getReloadSound() {
        return reloadSound.get();
    }

    /** True for automatic rifles (M16A2 holds Left-Click to fire continuously!). */
    public boolean isFullAuto() {
        return holdStyle == HoldStyle.ASSAULT_RIFLE;
    }

    /** True for scoped optics that render a full-screen reticle overlay at full ADS. */
    public boolean hasScopeOverlay() {
        return holdStyle == HoldStyle.SNIPER_RIFLE || holdStyle == HoldStyle.RAILGUN;
    }

    /** True for draw-charged bows (holding Right-Click ADS draws power 0 -> 1). */
    public boolean isDrawCharged() {
        return holdStyle == HoldStyle.COMPOUND_BOW;
    }

    /** True for charge-up energy weapons (hold Left-Click to charge damage & laser size, release to fire!). */
    public boolean isChargeFire() {
        return holdStyle == HoldStyle.RAILGUN;
    }

    /** Number of ticks holding Left-Click to reach 100% Railgun Overcharge (22 ticks = 1.1s). */
    public int getMaxChargeTicks() {
        return 22;
    }

    /** FOV zoom multiplier when fully Aiming Down Sights (lower = stronger zoom). */
    public float getAdsFovMultiplier() {
        return switch (holdStyle) {
            case SNIPER_RIFLE -> 0.31f;  // ~3.2x Barrett .50 sniper scope!
            case RAILGUN -> 0.48f;       // ~2.1x holographic rail optic!
            case ASSAULT_RIFLE -> 0.74f; // ~1.35x iron-sight / ACOG!
            case COMPOUND_BOW -> 0.76f;  // ~1.32x archer draw focus!
            case PISTOL, HEAVY_PISTOL -> 0.86f; // ~1.16x crisp sidearm ADS!
        };
    }

    /** Physical bullet style fired by this weapon. */
    public FinlandiaBulletEntity.BulletStyle getBulletStyle() {
        return switch (holdStyle) {
            case PISTOL -> FinlandiaBulletEntity.BulletStyle.BULLET_9MM;
            case HEAVY_PISTOL -> FinlandiaBulletEntity.BulletStyle.MAGNUM_429;
            case ASSAULT_RIFLE -> FinlandiaBulletEntity.BulletStyle.RIFLE_556;
            case SNIPER_RIFLE -> FinlandiaBulletEntity.BulletStyle.SNIPER_50BMG;
            case RAILGUN -> FinlandiaBulletEntity.BulletStyle.RAILGUN_SLUG;
            case COMPOUND_BOW -> FinlandiaBulletEntity.BulletStyle.CARBON_ARROW;
        };
    }

    /** Hip-fire angular spread (radians) — drops to near-zero pinpoint laser accuracy while holding Right-Click ADS! */
    public double getHipfireSpread() {
        return switch (holdStyle) {
            case PISTOL -> 0.016;
            case HEAVY_PISTOL -> 0.022;
            case ASSAULT_RIFLE -> 0.028;
            case SNIPER_RIFLE -> 0.048; // Must ADS for pinpoint sniper precision!
            case RAILGUN -> 0.012;
            case COMPOUND_BOW -> 0.014;
        };
    }

    public abstract ItemStack createLoadedGunStack();

    public static boolean isGun(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof FinlandiaGunItem;
    }

    public int getAmmo(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return maxAmmo;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(TAG_AMMO)) {
            return maxAmmo;
        }
        return Math.max(0, Math.min(maxAmmo, tag.getIntOr(TAG_AMMO, maxAmmo)));
    }

    public void setAmmo(ItemStack stack, int ammo) {
        int clamped = Math.max(0, Math.min(maxAmmo, ammo));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_AMMO, clamped));
    }

    public void refillAmmo(ItemStack stack) {
        setAmmo(stack, maxAmmo);
    }

    public static int getShotSeq(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0;
        }
        return data.copyTag().getIntOr(TAG_SHOT_SEQ, 0);
    }

    public static int getReloadSeq(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0;
        }
        return data.copyTag().getIntOr(TAG_RELOAD_SEQ, 0);
    }

    private static void bumpIntTag(ItemStack stack, String key) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key, tag.getIntOr(key, 0) + 1));
    }

    private static void sendActionBar(Player player, Component message) {
        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(message);
        }
    }

    /**
     * Right-Click is now dedicated to <b>Hold-to-ADS</b> (handled smoothly on the client with zero walk-freeze
     * and synced to the server via {@link io.github.landrcy.finlandia.network.GunActionPayload}).
     * Returning {@link InteractionResult#CONSUME} prevents accidentally opening doors/buttons while aiming!
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.CONSUME;
    }

    public InteractionResult performReload(ServerLevel serverLevel, Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        int ammo = getAmmo(stack);
        if (ammo >= maxAmmo) {
            sendActionBar(player, Component.literal(shortLabel + "  [ FULL " + maxAmmo + " / " + maxAmmo + " ]")
                    .withStyle(ChatFormatting.GREEN));
            return InteractionResult.PASS;
        }
        setAmmo(stack, maxAmmo);
        bumpIntTag(stack, TAG_RELOAD_SEQ);
        player.getCooldowns().addCooldown(stack, reloadCooldownTicks);

        playReloadSounds(serverLevel, player);

        sendActionBar(player, Component.literal("↻ " + shortLabel + " Reloading... [ " + maxAmmo + " / " + maxAmmo + " ]")
                .withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    /** Backwards-compatible overload used by automated audits/tests (defaults to ADS=true, full charge=1.0). */
    public InteractionResult performServerShot(ServerLevel serverLevel, Player player, ItemStack stack, InteractionHand hand) {
        return performServerShot(serverLevel, player, stack, hand, true, 1.0f);
    }

    /**
     * Fires an actual physical {@link FinlandiaBulletEntity} projectile on the server!
     * Called on Left-Click press / hold via {@link io.github.landrcy.finlandia.network.GunActionPayload}.
     */
    public InteractionResult performServerShot(
            ServerLevel serverLevel, Player player, ItemStack stack, InteractionHand hand, boolean adsActive, float charge
    ) {
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        int ammo = getAmmo(stack);
        if (ammo <= 0) {
            return performReload(serverLevel, player, stack);
        }

        if (player instanceof ServerPlayer sp) {
            var gunGame = FinlandiaMod.getArcadeManager().getGunGame();
            if (gunGame.isParticipant(sp.getUUID()) && !gunGame.canPlayerShoot(sp)) {
                return InteractionResult.PASS;
            }
        }

        int newAmmo = ammo - 1;
        setAmmo(stack, newAmmo);
        bumpIntTag(stack, TAG_SHOT_SEQ);
        player.getCooldowns().addCooldown(stack, fireCooldownTicks);

        playFireSounds(serverLevel, player);

        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        Vec3 rightRaw = look.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 right = rightRaw.lengthSqr() > 1.0e-6 ? rightRaw.normalize() : new Vec3(1.0, 0.0, 0.0);
        Vec3 up = right.cross(look).normalize();
        double handSign = (hand == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;

        // When ADS, bullet spawns straight from center optic sightline; from hip, slight side muzzle offset!
        double barrelForward = switch (holdStyle) {
            case SNIPER_RIFLE, RAILGUN -> 1.15;
            case ASSAULT_RIFLE -> 0.95;
            case COMPOUND_BOW -> 0.72;
            case PISTOL, HEAVY_PISTOL -> 0.68;
        };
        Vec3 muzzlePos = adsActive
                ? eyePos.add(look.scale(barrelForward)).add(up.scale(-0.04))
                : eyePos.add(look.scale(barrelForward)).add(right.scale(0.14 * handSign)).add(up.scale(-0.07));

        spawnMuzzleAndCasingVfx(serverLevel, eyePos, look, muzzlePos, right, up, handSign);

        // Pinpoint laser accuracy while ADS; realistic hip-fire spread when firing from the hip!
        double spread = adsActive ? 0.0015 : getHipfireSpread();
        var rng = serverLevel.getRandom();
        double sx = (rng.nextDouble() - 0.5) * 2.0 * spread;
        double sy = (rng.nextDouble() - 0.5) * 2.0 * spread;
        Vec3 shotDir = look.add(right.scale(sx)).add(up.scale(sy)).normalize();

        // Compound Bow scales speed & damage with Right-Click draw; Railgun scales damage & laser beam size with Left-Click charge!
        float effectiveCharge;
        float shotBodyDmg;
        float shotHeadDmg;
        float bulletCharge = 0.0f;
        if (isDrawCharged()) {
            effectiveCharge = Math.max(0.45f, Math.min(1.0f, adsActive ? Math.max(0.55f, charge) : 0.60f));
            shotBodyDmg = bodyDamage * effectiveCharge;
            shotHeadDmg = headshotDamage * effectiveCharge;
        } else if (isChargeFire()) {
            bulletCharge = Math.max(0.0f, Math.min(1.0f, charge));
            effectiveCharge = 1.0f + bulletCharge * 0.35f; // Faster hypervelocity bolt at full charge!
            float dmgScale = 0.72f + bulletCharge * 1.00f; // 10..24 body, 17..41 headshot!
            shotBodyDmg = bodyDamage * dmgScale;
            shotHeadDmg = headshotDamage * dmgScale;
            if (bulletCharge >= 0.35f) {
                int extraRings = Math.round(2 + bulletCharge * 6.0f);
                serverLevel.sendParticles(FinlandiaParticles.RAILGUN_PLASMA,
                        muzzlePos.x, muzzlePos.y, muzzlePos.z, extraRings,
                        0.08 + bulletCharge * 0.14, 0.08 + bulletCharge * 0.14, 0.08 + bulletCharge * 0.14,
                        0.06 + bulletCharge * 0.08);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS,
                        0.38f + bulletCharge * 0.58f, 1.15f + bulletCharge * 0.45f);
            }
        } else {
            effectiveCharge = 1.0f;
            shotBodyDmg = bodyDamage;
            shotHeadDmg = headshotDamage;
        }

        FinlandiaBulletEntity.launch(
                serverLevel,
                player,
                muzzlePos,
                shotDir,
                getBulletStyle(),
                shotBodyDmg,
                shotHeadDmg,
                shortLabel,
                effectiveCharge,
                bulletCharge
        );

        ChatFormatting ammoColor = newAmmo == 0 ? ChatFormatting.RED
                : (newAmmo <= Math.max(1, maxAmmo / 4) ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        String suffix = newAmmo == 0 ? "  [EMPTY - Press R to Reload]"
                : (isChargeFire() && bulletCharge >= 0.90f ? "  ⚡ OVERCHARGED!"
                : (isChargeFire() && bulletCharge >= 0.35f ? "  ⚡ " + Math.round(bulletCharge * 100.0f) + "% CHARGE"
                : (adsActive ? "  [ADS]" : "")));
        Component bar = Component.literal(shortLabel + "  [ " + newAmmo + " / " + maxAmmo + " ]" + suffix)
                .withStyle(ammoColor);
        sendActionBar(player, bar);

        return InteractionResult.CONSUME;
    }

    protected void spawnMuzzleAndCasingVfx(
            ServerLevel level, Vec3 eyePos, Vec3 look, Vec3 muzzlePos, Vec3 right, Vec3 up, double handSign
    ) {
        switch (holdStyle) {
            case PISTOL -> {
                level.sendParticles(FinlandiaParticles.MUZZLE_FLASH, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.015, 0.015, 0.015, 0.01);
                level.sendParticles(FinlandiaParticles.IMPACT_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.03, 0.03, 0.03, 0.08);
                level.sendParticles(FinlandiaParticles.GUN_SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.025, 0.025, 0.025, 0.018);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case HEAVY_PISTOL -> {
                level.sendParticles(FinlandiaParticles.MUZZLE_FLASH, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.04, 0.04, 0.04, 0.025);
                level.sendParticles(FinlandiaParticles.IMPACT_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 5, 0.05, 0.05, 0.05, 0.14);
                level.sendParticles(FinlandiaParticles.GUN_SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.05, 0.05, 0.05, 0.026);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case ASSAULT_RIFLE -> {
                level.sendParticles(FinlandiaParticles.MUZZLE_FLASH, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.018);
                level.sendParticles(FinlandiaParticles.IMPACT_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 3, 0.03, 0.03, 0.03, 0.11);
                level.sendParticles(FinlandiaParticles.GUN_SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.03, 0.03, 0.03, 0.022);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case SNIPER_RIFLE -> {
                level.sendParticles(FinlandiaParticles.MUZZLE_FLASH, muzzlePos.x, muzzlePos.y, muzzlePos.z, 5, 0.06, 0.06, 0.06, 0.035);
                level.sendParticles(FinlandiaParticles.IMPACT_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 8, 0.07, 0.07, 0.07, 0.18);
                Vec3 leftVent = muzzlePos.subtract(right.scale(0.32));
                Vec3 rightVent = muzzlePos.add(right.scale(0.32));
                level.sendParticles(FinlandiaParticles.GUN_SMOKE, leftVent.x, leftVent.y, leftVent.z, 4, 0.06, 0.04, 0.06, 0.035);
                level.sendParticles(FinlandiaParticles.GUN_SMOKE, rightVent.x, rightVent.y, rightVent.z, 4, 0.06, 0.04, 0.06, 0.035);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case RAILGUN -> {
                level.sendParticles(FinlandiaParticles.RAILGUN_PLASMA, muzzlePos.x, muzzlePos.y, muzzlePos.z, 3, 0.05, 0.05, 0.05, 0.04);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 10, 0.10, 0.10, 0.10, 0.18);
                level.sendParticles(TRACER_RAIL_CORE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.06, 0.06, 0.06, 0.03);
            }
            case COMPOUND_BOW -> {
                level.sendParticles(TRACER_ARROW_WAKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.01);
            }
        }
    }

    private void spawnBrassCasing(ServerLevel level, Vec3 eyePos, Vec3 look, Vec3 right, Vec3 up, double handSign) {
        var rng = level.getRandom();
        Vec3 breech = eyePos.add(look.scale(0.46)).add(right.scale(0.22 * handSign)).add(up.scale(-0.07));
        // count=0 sends exact (vx, vy, vz) ejection velocity so the custom brass casing arcs & bounces realistically!
        double vx = right.x * (0.14 + rng.nextDouble() * 0.06) * handSign - look.x * 0.03 + (rng.nextDouble() - 0.5) * 0.02;
        double vy = up.y * (0.11 + rng.nextDouble() * 0.05) + 0.04;
        double vz = right.z * (0.14 + rng.nextDouble() * 0.06) * handSign - look.z * 0.03 + (rng.nextDouble() - 0.5) * 0.02;
        level.sendParticles(FinlandiaParticles.SHELL_CASING, breech.x, breech.y, breech.z, 0, vx, vy, vz, 1.0);
    }

    protected void playFireSounds(ServerLevel serverLevel, Player player) {
        float pitchJitter = 0.96f + (serverLevel.getRandom().nextFloat() * 0.08f);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                fireSound.get(), SoundSource.PLAYERS, fireSoundVolume, pitchJitter);
    }

    protected void playReloadSounds(ServerLevel serverLevel, Player player) {
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                reloadSound.get(), SoundSource.PLAYERS, 0.95f, 1.0f);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getAmmo(stack) < maxAmmo;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(getAmmo(stack) * 13.0f / (float) maxAmmo);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int ammo = getAmmo(stack);
        if (ammo <= Math.max(1, maxAmmo / 5)) {
            return 0xE04040;
        }
        if (ammo <= maxAmmo / 2) {
            return 0xE6A832;
        }
        return (holdStyle == HoldStyle.RAILGUN) ? 0x38E8FF : 0xC8D0D2;
    }
}
