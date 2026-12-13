package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Shared base class for all Finlandia Gun Game firearms.
 * Supports distinct {@link HoldStyle} 1st/3rd-person stances, bespoke custom {@code .ogg} gunshot &amp;
 * reload sound events, MC 26.3 {@code damageCooldownTime}-safe rapid-fire hitscan, headshot multipliers,
 * weapon-class muzzle/tracer VFX, and client animation hooks.
 */
public abstract class FinlandiaGunItem extends Item {

    public enum HoldStyle {
        PISTOL,
        HEAVY_PISTOL,
        ASSAULT_RIFLE,
        SNIPER_RIFLE
    }

    public static final String TAG_AMMO = "sa35_ammo";
    public static final String TAG_SHOT_SEQ = "gun_shot_seq";
    public static final String TAG_RELOAD_SEQ = "gun_reload_seq";

    /**
     * Optional client-side animation hooks wired by {@code FinlandiaClientMod}
     * (keeps common/server code completely decoupled from client classes).
     */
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

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Guard against firing/reloading while on cooldown (prevents recoil misfires & double-use)
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        int ammo = getAmmo(stack);

        // Manual tactical reload (Sneak + Right-Click) or empty-magazine auto-reload
        // Note: For SNIPER_RIFLE, crouching is used for ADS scope zoom! So only Sneak+Reload on sniper when ammo == 0
        // OR wait: let's allow Sneak+RClick reload when NOT at full mag for pistols/rifles, and for Barrett allow
        // Sneak+RClick ONLY when ammo == 0 (or crouch-zoom while firing cleanly!).
        boolean wantsManualReload = (holdStyle != HoldStyle.SNIPER_RIFLE)
                && player.isShiftKeyDown()
                && ammo < maxAmmo;

        if (ammo <= 0 || wantsManualReload) {
            if (level.isClientSide()) {
                BiConsumer<Integer, Integer> hook = clientReloadHook;
                if (hook != null) {
                    hook.accept(player.getId(), reloadCooldownTicks);
                }
                return InteractionResult.CONSUME;
            }
            return performReload((ServerLevel) level, player, stack);
        }

        // Client side: immediate 0ms snappy recoil + muzzle climb (clamped safely to [-90, 90])
        if (level.isClientSide()) {
            float crouchRecoilMult = player.isShiftKeyDown() ? 0.72f : 1.0f;
            player.setXRot(Math.max(-90.0f, player.getXRot() - recoilPitchDeg * crouchRecoilMult));
            BiConsumer<Integer, Float> hook = clientShotHook;
            if (hook != null) {
                hook.accept(player.getId(), recoilVisualStrength * crouchRecoilMult);
            }
            // Return CONSUME instead of SUCCESS so vanilla does NOT play the awkward sword swing!
            return InteractionResult.CONSUME;
        }

        return performServerShot((ServerLevel) level, player, stack, hand);
    }

    /**
     * Executes a server-side tactical reload (callable directly by server/audit tests too).
     */
    public InteractionResult performReload(ServerLevel serverLevel, Player player, ItemStack stack) {
        setAmmo(stack, maxAmmo);
        bumpIntTag(stack, TAG_RELOAD_SEQ);
        player.getCooldowns().addCooldown(stack, reloadCooldownTicks);

        playReloadSounds(serverLevel, player);

        sendActionBar(player, Component.literal("↻ " + shortLabel + " Reloading... [ " + maxAmmo + " / " + maxAmmo + " ]")
                .withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    /**
     * Executes an authoritative server-side hitscan shot.
     */
    public InteractionResult performServerShot(ServerLevel serverLevel, Player player, ItemStack stack, InteractionHand hand) {
        int ammo = getAmmo(stack);
        if (ammo <= 0) {
            return performReload(serverLevel, player, stack);
        }

        // Prevent shooting during Gun Game lobby/countdown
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

        // Signature custom .ogg firearm gunshot audio!
        playFireSounds(serverLevel, player);

        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 maxEnd = eyePos.add(look.scale(range));

        // Guard straight-up/down look vectors so cross((0,1,0)) never produces NaN/degenerate offsets
        Vec3 rightRaw = look.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 right = rightRaw.lengthSqr() > 1.0e-6 ? rightRaw.normalize() : new Vec3(1.0, 0.0, 0.0);
        double handSign = (hand == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;
        double barrelForward = (holdStyle == HoldStyle.SNIPER_RIFLE) ? 1.45
                : (holdStyle == HoldStyle.ASSAULT_RIFLE ? 1.15 : 0.85);
        Vec3 muzzlePos = eyePos
                .add(look.scale(barrelForward))
                .add(right.scale(0.18 * handSign))
                .add(0.0, -0.09, 0.0);

        spawnMuzzleVfx(serverLevel, muzzlePos, right);

        // Block raycast (uses COLLIDER so shots pass cleanly through grass/ferns/flowers)
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        Vec3 blockEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        // Entity hitscan along [eyePos -> blockEnd]
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player,
                eyePos,
                blockEnd,
                searchBox,
                e -> !e.isSpectator() && e.isPickable() && e != player && e.isAlive(),
                eyePos.distanceToSqr(blockEnd)
        );

        Vec3 impactPos = blockEnd;
        boolean headshot = false;
        boolean hitEntity = false;

        if (entityHit != null) {
            Entity hit = entityHit.getEntity();
            impactPos = entityHit.getLocation();
            if (hit instanceof LivingEntity living && living.isAlive()) {
                headshot = impactPos.y >= hit.getY() + hit.getBbHeight() * 0.72;
                float damage = headshot ? headshotDamage : bodyDamage;

                // CRITICAL MC 26.3 FIX: Reset BOTH LivingEntity.damageCooldownTime AND Entity.invulnerableTime
                // so rapid semi-auto & assault-rifle shots never get swallowed by vanilla 10-tick damage cooldown!
                if (player instanceof ServerPlayer sp && living instanceof ServerPlayer victimSp) {
                    FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), headshot, shortLabel);
                }
                Vec3 prevVel = living.getDeltaMovement();
                living.damageCooldownTime = 0;
                living.setInvulnerableTime(0);
                boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), damage);
                if (damaged) {
                    hitEntity = true;
                    // Tailored bullet flinch (light for 9mm/5.56, punchy for .429 DE, heavy stagger for .50 BMG!)
                    double flinchStrength = switch (holdStyle) {
                        case PISTOL, ASSAULT_RIFLE -> 0.10;
                        case HEAVY_PISTOL -> 0.18;
                        case SNIPER_RIFLE -> 0.30;
                    };
                    Vec3 flinch = new Vec3(look.x, 0.0, look.z);
                    if (flinch.lengthSqr() > 1.0e-6) {
                        flinch = flinch.normalize().scale(flinchStrength);
                    }
                    living.setDeltaMovement(prevVel.x * 0.6 + flinch.x, Math.min(prevVel.y + 0.05, 0.28), prevVel.z * 0.6 + flinch.z);
                    living.syncVelocity = true;

                    if (headshot) {
                        serverLevel.sendParticles(ParticleTypes.CRIT, impactPos.x, impactPos.y, impactPos.z,
                                holdStyle == HoldStyle.SNIPER_RIFLE ? 18 : 10, 0.16, 0.16, 0.16, 0.16);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.9f);
                    } else {
                        serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, impactPos.x, impactPos.y, impactPos.z,
                                holdStyle == HoldStyle.SNIPER_RIFLE ? 6 : 3, 0.12, 0.12, 0.12, 0.05);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.45f, 1.45f);
                    }
                }
            }
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            int sparkCount = holdStyle == HoldStyle.SNIPER_RIFLE ? 10 : (holdStyle == HoldStyle.HEAVY_PISTOL ? 6 : 3);
            serverLevel.sendParticles(ParticleTypes.SMOKE, impactPos.x, impactPos.y, impactPos.z, sparkCount + 2, 0.09, 0.09, 0.09, 0.04);
            serverLevel.sendParticles(ParticleTypes.CRIT, impactPos.x, impactPos.y, impactPos.z, sparkCount, 0.07, 0.07, 0.07, 0.08);
            if (holdStyle == HoldStyle.SNIPER_RIFLE) {
                serverLevel.sendParticles(ParticleTypes.POOF, impactPos.x, impactPos.y, impactPos.z, 5, 0.14, 0.14, 0.14, 0.05);
            }
        }

        // Crisp bullet tracer beam from muzzle to impact (denser heavy vapor trail for .50 BMG!)
        double dist = muzzlePos.distanceTo(impactPos);
        double stepDiv = (holdStyle == HoldStyle.SNIPER_RIFLE) ? 1.15 : 2.1;
        int maxSteps = (holdStyle == HoldStyle.SNIPER_RIFLE) ? 56 : 28;
        int steps = Math.min(maxSteps, Math.max(2, (int) (dist / stepDiv)));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            Vec3 p = muzzlePos.lerp(impactPos, t);
            serverLevel.sendParticles(ParticleTypes.WHITE_SMOKE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (holdStyle == HoldStyle.SNIPER_RIFLE && i % 3 == 0) {
                serverLevel.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0.0);
            }
        }

        // Action-bar ammo + headshot feedback
        ChatFormatting ammoColor = newAmmo == 0 ? ChatFormatting.RED
                : (newAmmo <= Math.max(1, maxAmmo / 4) ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        String suffix = newAmmo == 0 ? "  [EMPTY - Click to Reload]"
                : (hitEntity && headshot ? "  ✦ HEADSHOT!" : "");
        Component bar = Component.literal(shortLabel + "  [ " + newAmmo + " / " + maxAmmo + " ]" + suffix)
                .withStyle(hitEntity && headshot ? ChatFormatting.GOLD : ammoColor);
        sendActionBar(player, bar);

        return InteractionResult.CONSUME;
    }

    protected void spawnMuzzleVfx(ServerLevel serverLevel, Vec3 muzzlePos, Vec3 right) {
        switch (holdStyle) {
            case PISTOL -> {
                serverLevel.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.02);
                serverLevel.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.04, 0.04, 0.04, 0.03);
            }
            case HEAVY_PISTOL -> {
                // Big magnum muzzle fireball + dense gunsmoke
                serverLevel.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 5, 0.05, 0.05, 0.05, 0.04);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 3, 0.06, 0.06, 0.06, 0.03);
            }
            case ASSAULT_RIFLE -> {
                serverLevel.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 3, 0.03, 0.03, 0.03, 0.03);
                serverLevel.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.04, 0.04, 0.04, 0.03);
            }
            case SNIPER_RIFLE -> {
                // Iconic Barrett dual-baffle arrowhead muzzle-brake side gas blasts + huge flash!
                serverLevel.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 8, 0.08, 0.08, 0.08, 0.06);
                serverLevel.sendParticles(ParticleTypes.POOF, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.09, 0.09, 0.09, 0.05);
                Vec3 leftVent = muzzlePos.subtract(right.scale(0.35));
                Vec3 rightVent = muzzlePos.add(right.scale(0.35));
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, leftVent.x, leftVent.y, leftVent.z, 2, 0.05, 0.04, 0.05, 0.03);
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, rightVent.x, rightVent.y, rightVent.z, 2, 0.05, 0.04, 0.05, 0.03);
            }
        }
    }

    protected void playFireSounds(ServerLevel serverLevel, Player player) {
        float pitchJitter = 0.97f + (serverLevel.getRandom().nextFloat() * 0.06f);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                fireSound.get(), SoundSource.PLAYERS, fireSoundVolume, pitchJitter);
    }

    protected void playReloadSounds(ServerLevel serverLevel, Player player) {
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                reloadSound.get(), SoundSource.PLAYERS, 0.90f, 1.0f);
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
            return 0xE04040; // Red - critical
        }
        if (ammo <= maxAmmo / 2) {
            return 0xE6A832; // Amber - half mag
        }
        return 0xC8D0D2; // Crisp steel-white
    }
}
