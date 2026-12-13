package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Shared base class for all Finlandia Gun Game ranged weapons (pistols, rifles, sniper, railgun, compound bow).
 * Features realistic supersonic micro-tracers, ejecting brass shell casings, material-authentic block debris
 * impacts ({@link BlockParticleOption}), MC 26.3 {@code damageCooldownTime}-safe rapid-fire hitscan,
 * headshot multipliers, bespoke custom {@code .ogg} audio, and 1st/3rd-person visible-hands animation hooks.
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

    // Crisp realistic ballistic dust particle palettes (razor-thin streaks, NOT puffy smoke!)
    private static final DustParticleOptions TRACER_HOT_CORE = new DustParticleOptions(0xFFD060, 0.34f);
    private static final DustParticleOptions TRACER_SUPERSONIC_WAKE = new DustParticleOptions(0xE8EFF5, 0.25f);
    private static final DustParticleOptions TRACER_BARRETT_CORE = new DustParticleOptions(0xFFE89E, 0.44f);
    private static final DustParticleOptions TRACER_BARRETT_WAKE = new DustParticleOptions(0xF0F6FA, 0.34f);
    private static final DustParticleOptions TRACER_RAIL_CORE = new DustParticleOptions(0x30E8FF, 0.48f);
    private static final DustParticleOptions TRACER_RAIL_OUTER = new DustParticleOptions(0xB8F8FF, 0.32f);
    private static final DustParticleOptions TRACER_ARROW_WAKE = new DustParticleOptions(0xD8E4EC, 0.24f);
    private static final DustParticleOptions BRASS_CASING = new DustParticleOptions(0xE8B93A, 0.36f);
    private static final DustParticleOptions HIT_BLOOD_MIST = new DustParticleOptions(0xC81E1E, 0.44f);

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

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        int ammo = getAmmo(stack);

        // Sneak is ADS scope zoom on Sniper & Railgun; for all others Sneak+RClick reloads manually!
        boolean isScopedClass = (holdStyle == HoldStyle.SNIPER_RIFLE || holdStyle == HoldStyle.RAILGUN);
        boolean wantsManualReload = !isScopedClass && player.isShiftKeyDown() && ammo < maxAmmo;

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

        if (level.isClientSide()) {
            float crouchRecoilMult = player.isShiftKeyDown() ? 0.72f : 1.0f;
            player.setXRot(Math.max(-90.0f, player.getXRot() - recoilPitchDeg * crouchRecoilMult));
            BiConsumer<Integer, Float> hook = clientShotHook;
            if (hook != null) {
                hook.accept(player.getId(), recoilVisualStrength * crouchRecoilMult);
            }
            return InteractionResult.CONSUME;
        }

        return performServerShot((ServerLevel) level, player, stack, hand);
    }

    public InteractionResult performReload(ServerLevel serverLevel, Player player, ItemStack stack) {
        setAmmo(stack, maxAmmo);
        bumpIntTag(stack, TAG_RELOAD_SEQ);
        player.getCooldowns().addCooldown(stack, reloadCooldownTicks);

        playReloadSounds(serverLevel, player);

        sendActionBar(player, Component.literal("↻ " + shortLabel + " Reloading... [ " + maxAmmo + " / " + maxAmmo + " ]")
                .withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    public InteractionResult performServerShot(ServerLevel serverLevel, Player player, ItemStack stack, InteractionHand hand) {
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
        Vec3 look = player.getLookAngle();
        Vec3 maxEnd = eyePos.add(look.scale(range));

        Vec3 rightRaw = look.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 right = rightRaw.lengthSqr() > 1.0e-6 ? rightRaw.normalize() : new Vec3(1.0, 0.0, 0.0);
        Vec3 up = right.cross(look).normalize();
        double handSign = (hand == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;
        double barrelForward = switch (holdStyle) {
            case SNIPER_RIFLE, RAILGUN -> 1.38;
            case ASSAULT_RIFLE -> 1.12;
            case COMPOUND_BOW -> 0.85;
            case PISTOL, HEAVY_PISTOL -> 0.80;
        };
        Vec3 muzzlePos = eyePos
                .add(look.scale(barrelForward))
                .add(right.scale(0.16 * handSign))
                .add(up.scale(-0.08));

        spawnMuzzleAndCasingVfx(serverLevel, eyePos, look, muzzlePos, right, up, handSign);

        // Block raycast (COLLIDER passes cleanly through grass/ferns/flowers)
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

                if (player instanceof ServerPlayer sp && living instanceof ServerPlayer victimSp) {
                    FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), headshot, shortLabel);
                }
                Vec3 prevVel = living.getDeltaMovement();
                living.damageCooldownTime = 0;
                living.setInvulnerableTime(0);
                boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), damage);
                if (damaged) {
                    hitEntity = true;
                    double flinchStrength = switch (holdStyle) {
                        case PISTOL, ASSAULT_RIFLE, COMPOUND_BOW -> 0.10;
                        case HEAVY_PISTOL -> 0.18;
                        case SNIPER_RIFLE, RAILGUN -> 0.30;
                    };
                    Vec3 flinch = new Vec3(look.x, 0.0, look.z);
                    if (flinch.lengthSqr() > 1.0e-6) {
                        flinch = flinch.normalize().scale(flinchStrength);
                    }
                    living.setDeltaMovement(prevVel.x * 0.6 + flinch.x, Math.min(prevVel.y + 0.05, 0.28), prevVel.z * 0.6 + flinch.z);
                    living.syncVelocity = true;

                    if (holdStyle == HoldStyle.RAILGUN) {
                        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, impactPos.x, impactPos.y, impactPos.z, 18, 0.22, 0.22, 0.22, 0.22);
                    }
                    if (headshot) {
                        serverLevel.sendParticles(ParticleTypes.CRIT, impactPos.x, impactPos.y, impactPos.z,
                                (holdStyle == HoldStyle.SNIPER_RIFLE || holdStyle == HoldStyle.RAILGUN) ? 18 : 10, 0.16, 0.16, 0.16, 0.16);
                        serverLevel.sendParticles(HIT_BLOOD_MIST, impactPos.x, impactPos.y, impactPos.z, 8, 0.12, 0.12, 0.12, 0.06);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.9f);
                    } else {
                        serverLevel.sendParticles(HIT_BLOOD_MIST, impactPos.x, impactPos.y, impactPos.z, 5, 0.10, 0.10, 0.10, 0.05);
                        serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, impactPos.x, impactPos.y, impactPos.z, 2, 0.08, 0.08, 0.08, 0.04);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.45f, 1.45f);
                    }
                }
            }
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            spawnRealisticBlockImpact(serverLevel, blockHit, impactPos);
        }

        // Realistic razor-thin supersonic tracer / plasma rail beam!
        spawnRealisticBulletTrail(serverLevel, muzzlePos, impactPos);

        ChatFormatting ammoColor = newAmmo == 0 ? ChatFormatting.RED
                : (newAmmo <= Math.max(1, maxAmmo / 4) ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        String suffix = newAmmo == 0 ? "  [EMPTY - Click to Reload]"
                : (hitEntity && headshot ? "  ✦ HEADSHOT!" : "");
        Component bar = Component.literal(shortLabel + "  [ " + newAmmo + " / " + maxAmmo + " ]" + suffix)
                .withStyle(hitEntity && headshot ? ChatFormatting.GOLD : ammoColor);
        sendActionBar(player, bar);

        return InteractionResult.CONSUME;
    }

    /**
     * Spawns material-authentic block chips/splinters ({@link BlockParticleOption}) + hot ricochet sparks
     * right at the exact bullet impact surface.
     */
    private void spawnRealisticBlockImpact(ServerLevel level, BlockHitResult blockHit, Vec3 impactPos) {
        BlockState hitState = level.getBlockState(blockHit.getBlockPos());
        Vec3 normal = Vec3.atLowerCornerOf(blockHit.getDirection().getUnitVec3i());
        Vec3 outPos = impactPos.add(normal.scale(0.05));

        if (!hitState.isAir()) {
            BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, hitState);
            int chipCount = (holdStyle == HoldStyle.SNIPER_RIFLE || holdStyle == HoldStyle.RAILGUN) ? 16
                    : (holdStyle == HoldStyle.HEAVY_PISTOL ? 11 : 7);
            level.sendParticles(debris, outPos.x, outPos.y, outPos.z, chipCount, 0.08, 0.08, 0.08, 0.14);
        }

        if (holdStyle == HoldStyle.RAILGUN) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, outPos.x, outPos.y, outPos.z, 16, 0.16, 0.16, 0.16, 0.22);
            level.sendParticles(TRACER_RAIL_CORE, outPos.x, outPos.y, outPos.z, 8, 0.14, 0.14, 0.14, 0.04);
        } else if (holdStyle == HoldStyle.COMPOUND_BOW) {
            level.sendParticles(ParticleTypes.CRIT, outPos.x, outPos.y, outPos.z, 3, 0.05, 0.05, 0.05, 0.05);
        } else {
            // Crisp bullet ricochet sparks + tiny dust puff
            int sparks = (holdStyle == HoldStyle.SNIPER_RIFLE) ? 10 : (holdStyle == HoldStyle.HEAVY_PISTOL ? 6 : 4);
            level.sendParticles(ParticleTypes.CRIT, outPos.x, outPos.y, outPos.z, sparks, 0.06, 0.06, 0.06, 0.10);
            level.sendParticles(ParticleTypes.SMOKE, outPos.x, outPos.y, outPos.z, 2, 0.04, 0.04, 0.04, 0.02);
        }
    }

    /**
     * Spawns a razor-thin realistic supersonic bullet trajectory (tiny glowing brass-gold tracer core near muzzle
     * fading into a tight supersonic air-wake streak — replacing cloudy Minecraft smoke puffs!).
     */
    private void spawnRealisticBulletTrail(ServerLevel level, Vec3 muzzlePos, Vec3 impactPos) {
        double dist = muzzlePos.distanceTo(impactPos);
        if (dist < 0.4) {
            return;
        }
        double spacing = switch (holdStyle) {
            case RAILGUN -> 0.45;
            case SNIPER_RIFLE -> 0.65;
            case HEAVY_PISTOL -> 0.85;
            default -> 0.95;
        };
        int maxSteps = (holdStyle == HoldStyle.RAILGUN || holdStyle == HoldStyle.SNIPER_RIFLE) ? 72 : 44;
        int steps = Math.min(maxSteps, Math.max(3, (int) (dist / spacing)));

        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            Vec3 p = muzzlePos.lerp(impactPos, t);
            switch (holdStyle) {
                case RAILGUN -> {
                    level.sendParticles(TRACER_RAIL_CORE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    if (i % 3 == 0) {
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.02);
                    } else if (i % 2 == 0) {
                        level.sendParticles(TRACER_RAIL_OUTER, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                }
                case SNIPER_RIFLE -> {
                    DustParticleOptions opt = (t < 0.35) ? TRACER_BARRETT_CORE : TRACER_BARRETT_WAKE;
                    level.sendParticles(opt, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    if (i % 5 == 0) {
                        level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0.0);
                    }
                }
                case COMPOUND_BOW -> level.sendParticles(TRACER_ARROW_WAKE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                default -> {
                    // Crisp glowing hot bullet core near muzzle fading into razor-thin supersonic wake!
                    DustParticleOptions opt = (t < 0.28) ? TRACER_HOT_CORE : TRACER_SUPERSONIC_WAKE;
                    level.sendParticles(opt, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    protected void spawnMuzzleAndCasingVfx(
            ServerLevel level, Vec3 eyePos, Vec3 look, Vec3 muzzlePos, Vec3 right, Vec3 up, double handSign
    ) {
        switch (holdStyle) {
            case PISTOL -> {
                level.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.015, 0.015, 0.015, 0.015);
                level.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.025, 0.025, 0.025, 0.02);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case HEAVY_PISTOL -> {
                level.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.04, 0.04, 0.04, 0.035);
                level.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.05, 0.05, 0.05, 0.03);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case ASSAULT_RIFLE -> {
                level.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.025);
                level.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.03, 0.03, 0.03, 0.025);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case SNIPER_RIFLE -> {
                level.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 7, 0.07, 0.07, 0.07, 0.05);
                Vec3 leftVent = muzzlePos.subtract(right.scale(0.35));
                Vec3 rightVent = muzzlePos.add(right.scale(0.35));
                level.sendParticles(ParticleTypes.SMOKE, leftVent.x, leftVent.y, leftVent.z, 4, 0.06, 0.04, 0.06, 0.04);
                level.sendParticles(ParticleTypes.SMOKE, rightVent.x, rightVent.y, rightVent.z, 4, 0.06, 0.04, 0.06, 0.04);
                spawnBrassCasing(level, eyePos, look, right, up, handSign);
            }
            case RAILGUN -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzlePos.x, muzzlePos.y, muzzlePos.z, 12, 0.12, 0.12, 0.12, 0.18);
                level.sendParticles(TRACER_RAIL_CORE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 6, 0.08, 0.08, 0.08, 0.04);
            }
            case COMPOUND_BOW -> {
                // Clean bowstring release — no firearm muzzle flash!
                level.sendParticles(TRACER_ARROW_WAKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.01);
            }
        }
    }

    private void spawnBrassCasing(ServerLevel level, Vec3 eyePos, Vec3 look, Vec3 right, Vec3 up, double handSign) {
        Vec3 breech = eyePos.add(look.scale(0.50)).add(right.scale(0.24 * handSign)).add(up.scale(-0.08));
        // Brief gleaming brass shell arc out to the right-up of the ejection port
        for (int k = 0; k < 3; k++) {
            double s = 0.08 * k;
            Vec3 cp = breech.add(right.scale((0.12 + s) * handSign)).add(up.scale(0.06 - s * 0.45));
            level.sendParticles(BRASS_CASING, cp.x, cp.y, cp.z, 1, 0.01, 0.01, 0.01, 0.0);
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
            return 0xE04040;
        }
        if (ammo <= maxAmmo / 2) {
            return 0xE6A832;
        }
        return (holdStyle == HoldStyle.RAILGUN) ? 0x38E8FF : 0xC8D0D2;
    }
}
