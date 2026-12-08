package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bed Wars <b>Sonic Boom</b> ability (Warden's Heart — 1 use, 4 Emeralds, 20-second cooldown):
 * <ul>
 *     <li>Right-clicking consumes 1 Warden's Heart and starts a 1-second ({@value #CHARGE_TICKS}-tick) charge-up.</li>
 *     <li>Enforces a {@value #COOLDOWN_SECONDS}-second ({@value #COOLDOWN_TICKS}-tick) per-player cooldown after firing
 *         (plus vanilla item-cooldown overlay synced on remaining Warden's Hearts).</li>
 *     <li>Applies high-level {@link MobEffects#SLOWNESS} during the 1s charge so the caster's camera zooms in smoothly while aiming.</li>
 *     <li>Plays the Warden's {@link SoundEvents#WARDEN_SONIC_CHARGE} wind-up and focuses sculk energy along the caster's live sightline.</li>
 *     <li>At 1.0 second, clears Slowness (instant FOV snap-back) and unleashes the real Warden's {@link ParticleTypes#SONIC_BOOM}
 *         beam + {@link SoundEvents#WARDEN_SONIC_BOOM} out to {@value #RANGE_BLOCKS} blocks where the caster is looking.</li>
 *     <li>Deals {@value #DAMAGE_HP} HP (7 full hearts) via {@code DamageTypes.SONIC_BOOM} (pierces all armor &amp; enchantments)
 *         and launches hit targets with massive synced knockback — hits enemies AND teammates!</li>
 * </ul>
 */
public final class SonicBoomAbility {

    public static final int CHARGE_TICKS = 20;               // 1.0 second charge
    public static final int COOLDOWN_SECONDS = 20;           // 20-second cooldown after firing
    public static final int COOLDOWN_TICKS = COOLDOWN_SECONDS * 20; // 400 ticks
    public static final double RANGE_BLOCKS = 20.0;          // 20-block beam range
    public static final float DAMAGE_HP = 14.0f;             // 7 full hearts (pierces armor)
    public static final double HIT_RADIUS = 1.45;            // Generous beam corridor around ray
    public static final double KNOCKBACK_HORIZONTAL = 3.0;   // Massive horizontal void-launching push
    public static final double KNOCKBACK_VERTICAL = 0.85;    // High upward pop
    public static final int CHARGE_SLOWNESS_AMPLIFIER = 5;   // Slowness VI (-90% speed -> dramatic FOV zoom-in!)

    private record ChargeEntry(UUID casterUuid, long startTick, long fireTick) {}

    private final Map<UUID, ChargeEntry> activeCharges = new LinkedHashMap<>();
    private final Map<UUID, Long> cooldownUntilTick = new LinkedHashMap<>();

    public boolean isCharging(UUID playerUuid) {
        return activeCharges.containsKey(playerUuid);
    }

    public boolean isOnCooldown(UUID playerUuid, long currentTick) {
        return getRemainingCooldownTicks(playerUuid, currentTick) > 0L;
    }

    public long getRemainingCooldownTicks(UUID playerUuid, long currentTick) {
        Long until = cooldownUntilTick.get(playerUuid);
        if (until == null) {
            return 0L;
        }
        return Math.max(0L, until - currentTick);
    }

    public int activeChargeCount() {
        return activeCharges.size();
    }

    /**
     * Begins a 1-second Sonic Boom charge for {@code caster}, zooming in their camera via Slowness
     * and playing the Warden sonic charge sound.
     *
     * @return {@code true} if the charge started; {@code false} if this player is already charging
     *         or still on the 20-second Sonic Boom cooldown.
     */
    public boolean startCharge(ServerLevel level, ServerPlayer caster, long currentTick) {
        UUID uuid = caster.getUUID();
        if (activeCharges.containsKey(uuid)) {
            return false;
        }
        long cdRemaining = getRemainingCooldownTicks(uuid, currentTick);
        if (cdRemaining > 0L) {
            String secs = String.format(java.util.Locale.ROOT, "%.1fs", cdRemaining / 20.0);
            SoundHelper.sendActionBar(caster,
                    Component.literal("⏱ Sonic Boom on cooldown (" + secs + ")!")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            SoundHelper.play(caster, SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.7f);
            return false;
        }
        activeCharges.put(uuid, new ChargeEntry(uuid, currentTick, currentTick + CHARGE_TICKS));

        // High-level Slowness zooms the client camera FOV in cleanly during the 1s charge
        caster.addEffect(new MobEffectInstance(
                MobEffects.SLOWNESS,
                CHARGE_TICKS + 4,
                CHARGE_SLOWNESS_AMPLIFIER,
                false,
                false,
                true
        ));

        // Real Warden charge-up sound pitched slightly up so the crescendo hits right at 1.0 second
        level.playSound(
                null,
                caster.getX(),
                caster.getY(),
                caster.getZ(),
                SoundEvents.WARDEN_SONIC_CHARGE,
                SoundSource.PLAYERS,
                3.0f,
                1.45f
        );

        SoundHelper.sendActionBar(caster,
                Component.literal("⚡ Charging Sonic Boom... 1.0s")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return true;
    }

    /**
     * Cancels an in-progress charge for {@code player} (e.g., on death or leaving the arena)
     * and cleanly clears the charge Slowness zoom.
     */
    public void cancelCharge(ServerPlayer player) {
        if (player == null) {
            return;
        }
        if (activeCharges.remove(player.getUUID()) != null) {
            player.removeEffect(MobEffects.SLOWNESS);
        }
    }

    public void clearAll(ServerLevel level) {
        if (level != null && level.getServer() != null) {
            var echoKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(net.minecraft.world.item.Items.ECHO_SHARD);
            for (UUID uuid : activeCharges.keySet()) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uuid);
                if (sp != null) {
                    sp.removeEffect(MobEffects.SLOWNESS);
                }
            }
            for (UUID uuid : cooldownUntilTick.keySet()) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uuid);
                if (sp != null) {
                    sp.getCooldowns().removeCooldown(echoKey);
                }
            }
        }
        activeCharges.clear();
        cooldownUntilTick.clear();
    }

    /**
     * Ticks all active 1-second charges, rendering live aim charge particles and firing the
     * 20-block Warden Sonic Boom once 20 ticks elapse.
     */
    public void tick(ServerLevel level, BedWarsSession session, long currentTick) {
        if (activeCharges.isEmpty()) {
            return;
        }
        List<ServerPlayer> readyToFire = null;
        Iterator<Map.Entry<UUID, ChargeEntry>> it = activeCharges.entrySet().iterator();
        while (it.hasNext()) {
            ChargeEntry entry = it.next().getValue();
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(entry.casterUuid());
            if (caster == null || !caster.isAlive() || caster.level() != level
                    || (session != null && session.isGhost(caster.getUUID()))) {
                if (caster != null) {
                    caster.removeEffect(MobEffects.SLOWNESS);
                }
                it.remove();
                continue;
            }

            long remaining = entry.fireTick() - currentTick;
            if (remaining <= 0L) {
                it.remove();
                caster.removeEffect(MobEffects.SLOWNESS);
                cooldownUntilTick.put(caster.getUUID(), currentTick + COOLDOWN_TICKS);
                caster.getCooldowns().addCooldown(BedWarsShopCatalog.createSonicBoom(), COOLDOWN_TICKS);
                if (readyToFire == null) {
                    readyToFire = new ArrayList<>();
                }
                readyToFire.add(caster);
                continue;
            }

            // Refresh Slowness zoom cleanly if anything cleared it mid-charge
            MobEffectInstance slow = caster.getEffect(MobEffects.SLOWNESS);
            if (slow == null || slow.getAmplifier() < CHARGE_SLOWNESS_AMPLIFIER) {
                caster.addEffect(new MobEffectInstance(
                        MobEffects.SLOWNESS,
                        (int) remaining + 4,
                        CHARGE_SLOWNESS_AMPLIFIER,
                        false,
                        false,
                        true
                ));
            }

            long elapsed = currentTick - entry.startTick();
            if (elapsed % 2L == 0L) {
                Vec3 origin = caster.getEyePosition().subtract(0.0, 0.25, 0.0);
                Vec3 look = caster.getLookAngle().normalize();

                // Focus glowing cyan sculk soul energy around the caster's chest & along their live aim
                level.sendParticles(
                        ParticleTypes.SCULK_SOUL,
                        origin.x + look.x * 0.6,
                        origin.y + look.y * 0.6,
                        origin.z + look.z * 0.6,
                        2,
                        0.28, 0.28, 0.28,
                        0.02
                );
                double chargeDist = 1.2 + (elapsed / (double) CHARGE_TICKS) * 3.5;
                Vec3 aimTip = origin.add(look.scale(chargeDist));
                level.sendParticles(
                        ParticleTypes.SCULK_CHARGE_POP,
                        aimTip.x, aimTip.y, aimTip.z,
                        2,
                        0.08, 0.08, 0.08,
                        0.01
                );

                String secs = String.format(java.util.Locale.ROOT, "%.1fs", remaining / 20.0);
                int filledBars = (int) Math.min(5, (elapsed * 5) / CHARGE_TICKS);
                String bar = "█".repeat(filledBars) + "░".repeat(5 - filledBars);
                SoundHelper.sendActionBar(caster,
                        Component.literal("⚡ SONIC BOOM [" + bar + "] " + secs)
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
        }

        if (readyToFire != null) {
            for (ServerPlayer caster : readyToFire) {
                fireSonicBoom(level, caster, session);
            }
        }
    }

    /**
     * Fires the real Warden's Sonic Boom up to 20 blocks along {@code caster}'s current look vector
     * (stopping at solid walls), dealing 7 hearts ({@value #DAMAGE_HP} HP, piercing all armor &amp;
     * enchantments) and massive knockback to every unobstructed enemy AND teammate along the beam.
     *
     * @return the list of living entities hit by this Sonic Boom.
     */
    public static List<LivingEntity> fireSonicBoom(ServerLevel level, ServerPlayer caster, BedWarsSession session) {
        Vec3 eyeOrigin = caster.getEyePosition();
        Vec3 beamOrigin = eyeOrigin.subtract(0.0, 0.2, 0.0);
        Vec3 dir = caster.getLookAngle().normalize();
        Vec3 maxEnd = eyeOrigin.add(dir.scale(RANGE_BLOCKS));

        // Raycast against solid walls so Sonic Boom stops cleanly on impact instead of passing through walls!
        var blockHit = level.clip(new net.minecraft.world.level.ClipContext(
                eyeOrigin,
                maxEnd,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                caster
        ));
        boolean hitWall = blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
        Vec3 end = hitWall ? blockHit.getLocation() : maxEnd;
        double effectiveRange = eyeOrigin.distanceTo(end);

        // 1. Authentic Warden Sonic Boom particle rings every 1.0 block up to the wall (or 20 blocks)
        int steps = (int) Math.floor(effectiveRange);
        for (int d = 1; d <= steps; d++) {
            Vec3 p = beamOrigin.add(dir.scale(d));
            level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (hitWall) {
            Vec3 impact = end.subtract(dir.scale(0.15));
            level.sendParticles(ParticleTypes.SONIC_BOOM, impact.x, impact.y, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, impact.x, impact.y, impact.z, 8, 0.25, 0.25, 0.25, 0.05);
        }

        // 2. Real thunderous Warden Sonic Boom sound
        level.playSound(
                null,
                caster.getX(),
                caster.getY(),
                caster.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS,
                3.0f,
                1.0f
        );

        // 3. Collect all unobstructed valid targets intersecting the beam cylinder before the wall
        AABB queryBox = new AABB(eyeOrigin, end).inflate(HIT_RADIUS + 1.0);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, queryBox, entity -> {
            if (entity == caster || !entity.isAlive() || entity.isSpectator()) {
                return false;
            }
            if (entity instanceof Villager || entity.isInvulnerable() || entity.entityTags().contains("finlandia_bw_shop")) {
                return false;
            }
            if (session != null && entity instanceof ServerPlayer sp && session.isGhost(sp.getUUID())) {
                return false;
            }
            AABB expanded = entity.getBoundingBox().inflate(HIT_RADIUS);
            if (!(expanded.contains(eyeOrigin) || expanded.clip(eyeOrigin, end).isPresent())) {
                return false;
            }
            return hasUnobstructedLineOfSight(level, caster, eyeOrigin, entity.getBoundingBox().getCenter())
                    || hasUnobstructedLineOfSight(level, caster, eyeOrigin, entity.getEyePosition());
        });

        List<LivingEntity> hitTargets = new ArrayList<>();
        Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
        double hLen = horiz.length();
        Vec3 horizUnit = hLen > 1.0e-4 ? horiz.scale(1.0 / hLen) : new Vec3(1.0, 0.0, 0.0);

        for (LivingEntity target : candidates) {
            boolean isTeammate = session != null
                    && target instanceof ServerPlayer tp
                    && session.areTeammates(caster.getUUID(), tp.getUUID());

            // Use DamageTypes.SONIC_BOOM (bypasses armor & enchantments):
            // - For enemies: attribute to caster for kill credit & death message
            // - For teammates: null attacker bypasses vanilla team friendly-fire while keeping exact Sonic Boom damage!
            DamageSource ds = isTeammate
                    ? level.damageSources().sonicBoom(null)
                    : level.damageSources().sonicBoom(caster);

            boolean damaged;
            if (session != null) {
                damaged = session.applySonicBoomDamage(level, target, ds, DAMAGE_HP);
            } else {
                damaged = target.hurtServer(level, ds, DAMAGE_HP);
            }

            if (damaged) {
                hitTargets.add(target);

                // Apply huge synced knockback AFTER hurtServer so vanilla hit-knockback never overwrites it!
                boolean stillValid = target.isAlive()
                        && !(session != null && target instanceof ServerPlayer sp && session.isGhost(sp.getUUID()));
                if (stillValid) {
                    double vx = horizUnit.x * KNOCKBACK_HORIZONTAL;
                    double vz = horizUnit.z * KNOCKBACK_HORIZONTAL;
                    double vy = Math.max(KNOCKBACK_VERTICAL, dir.y * 1.4 + 0.65);
                    target.setDeltaMovement(vx, vy, vz);
                    target.syncVelocity = true;
                    if (target instanceof ServerPlayer sp && sp.connection != null) {
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                    }
                }

                // Impact sculk soul burst on hit target
                level.sendParticles(
                        ParticleTypes.SCULK_SOUL,
                        target.getX(),
                        target.getY() + target.getBbHeight() * 0.5,
                        target.getZ(),
                        12,
                        0.4, 0.5, 0.4,
                        0.12
                );
            }
        }

        if (hitTargets.isEmpty()) {
            SoundHelper.sendActionBar(caster,
                    Component.literal("⚡ SONIC BOOM!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        } else {
            SoundHelper.sendActionBar(caster,
                    Component.literal("⚡ SONIC BOOM! Hit " + hitTargets.size() + (hitTargets.size() == 1 ? " target!" : " targets!"))
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }
        return hitTargets;
    }

    private static boolean hasUnobstructedLineOfSight(
            ServerLevel level,
            ServerPlayer caster,
            Vec3 from,
            Vec3 to
    ) {
        var hit = level.clip(new net.minecraft.world.level.ClipContext(
                from,
                to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                caster
        ));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }
}
