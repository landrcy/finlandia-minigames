package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/**
 * Shared base class for all Finlandia Gun Game firearms.
 * Provides hitscan raycasting, headshot multipliers, i-frame-safe rapid-fire damage,
 * smooth ammo tracking, tactical reload, tracer/muzzle VFX, and client animation hooks
 * (1st-person + 3rd-person realistic holding, recoil, sprint low-ready, and reload).
 */
public abstract class FinlandiaGunItem extends Item {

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
    private final int maxAmmo;
    private final double range;
    private final int fireCooldownTicks;
    private final int reloadCooldownTicks;
    private final float bodyDamage;
    private final float headshotDamage;
    private final float recoilPitchDeg;
    private final float recoilVisualStrength;

    protected FinlandiaGunItem(
            Properties properties,
            String shortLabel,
            int maxAmmo,
            double range,
            int fireCooldownTicks,
            int reloadCooldownTicks,
            float bodyDamage,
            float headshotDamage,
            float recoilPitchDeg,
            float recoilVisualStrength
    ) {
        super(properties);
        this.shortLabel = shortLabel;
        this.maxAmmo = maxAmmo;
        this.range = range;
        this.fireCooldownTicks = fireCooldownTicks;
        this.reloadCooldownTicks = reloadCooldownTicks;
        this.bodyDamage = bodyDamage;
        this.headshotDamage = headshotDamage;
        this.recoilPitchDeg = recoilPitchDeg;
        this.recoilVisualStrength = recoilVisualStrength;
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
        if (ammo <= 0 || (player.isShiftKeyDown() && ammo < maxAmmo)) {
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
            player.setXRot(Math.max(-90.0f, player.getXRot() - recoilPitchDeg));
            BiConsumer<Integer, Float> hook = clientShotHook;
            if (hook != null) {
                hook.accept(player.getId(), recoilVisualStrength);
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

        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.8f, 1.45f);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.65f, 1.75f);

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

        // Layered realistic 9mm pistol gunshot audio
        playFireSounds(serverLevel, player);

        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 maxEnd = eyePos.add(look.scale(range));

        // Guard straight-up/down look vectors so cross((0,1,0)) never produces NaN/degenerate offsets
        Vec3 rightRaw = look.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 right = rightRaw.lengthSqr() > 1.0e-6 ? rightRaw.normalize() : new Vec3(1.0, 0.0, 0.0);
        double handSign = (hand == InteractionHand.MAIN_HAND) ? 1.0 : -1.0;
        Vec3 muzzlePos = eyePos
                .add(look.scale(0.85))
                .add(right.scale(0.18 * handSign))
                .add(0.0, -0.10, 0.0);

        // Muzzle flash + smoke puff
        serverLevel.sendParticles(ParticleTypes.FLAME, muzzlePos.x, muzzlePos.y, muzzlePos.z, 2, 0.02, 0.02, 0.02, 0.02);
        serverLevel.sendParticles(ParticleTypes.SMOKE, muzzlePos.x, muzzlePos.y, muzzlePos.z, 4, 0.04, 0.04, 0.04, 0.03);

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

                // CRITICAL FIX: Reset vanilla 10-tick damage invulnerability frames so rapid 4-tick
                // semi-auto shots ALWAYS register cleanly (still respecting Gun Game spawn protection
                // via ServerLivingEntityEvents.ALLOW_DAMAGE!).
                if (player instanceof ServerPlayer sp && living instanceof ServerPlayer victimSp) {
                    FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), headshot);
                }
                Vec3 prevVel = living.getDeltaMovement();
                living.damageCooldownTime = 0;
                living.setInvulnerableTime(0);
                boolean damaged = living.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), damage);
                if (damaged) {
                    hitEntity = true;
                    // Crisp light bullet flinch instead of huge vanilla melee knockback
                    Vec3 flinch = new Vec3(look.x, 0.0, look.z);
                    if (flinch.lengthSqr() > 1.0e-6) {
                        flinch = flinch.normalize().scale(0.11);
                    }
                    living.setDeltaMovement(prevVel.x * 0.6 + flinch.x, Math.min(prevVel.y + 0.04, 0.25), prevVel.z * 0.6 + flinch.z);
                    living.syncVelocity = true;

                    if (headshot) {
                        serverLevel.sendParticles(ParticleTypes.CRIT, impactPos.x, impactPos.y, impactPos.z, 10, 0.14, 0.14, 0.14, 0.14);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.55f, 1.9f);
                    } else {
                        serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, impactPos.x, impactPos.y, impactPos.z, 3, 0.1, 0.1, 0.1, 0.05);
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.45f, 1.45f);
                    }
                }
            }
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            // Crisp bullet impact sparks & dust on wood/stone/terrain
            serverLevel.sendParticles(ParticleTypes.SMOKE, impactPos.x, impactPos.y, impactPos.z, 5, 0.08, 0.08, 0.08, 0.03);
            serverLevel.sendParticles(ParticleTypes.CRIT, impactPos.x, impactPos.y, impactPos.z, 3, 0.06, 0.06, 0.06, 0.06);
        }

        // Crisp smoke tracer beam from muzzle to impact
        double dist = muzzlePos.distanceTo(impactPos);
        int steps = Math.min(28, Math.max(2, (int) (dist / 2.2)));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            Vec3 p = muzzlePos.lerp(impactPos, t);
            serverLevel.sendParticles(ParticleTypes.WHITE_SMOKE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        // Action-bar ammo + headshot feedback
        ChatFormatting ammoColor = newAmmo == 0 ? ChatFormatting.RED
                : (newAmmo <= Math.max(3, maxAmmo / 4) ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        String suffix = newAmmo == 0 ? "  [EMPTY - Click to Reload]"
                : (hitEntity && headshot ? "  ✦ HEADSHOT!" : "");
        Component bar = Component.literal(shortLabel + "  [ " + newAmmo + " / " + maxAmmo + " ]" + suffix)
                .withStyle(hitEntity && headshot ? ChatFormatting.GOLD : ammoColor);
        sendActionBar(player, bar);

        return InteractionResult.CONSUME;
    }

    protected void playFireSounds(ServerLevel serverLevel, Player player) {
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.42f, 2.0f);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.85f, 1.85f);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.35f, 2.0f);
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
        if (ammo <= Math.max(2, maxAmmo / 5)) {
            return 0xE04040; // Red - critical
        }
        if (ammo <= maxAmmo / 2) {
            return 0xE6A832; // Amber - half mag
        }
        return 0xC8D0D2; // Crisp steel-white
    }
}
