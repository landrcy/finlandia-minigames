package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Triggers a fire-safe, shop-villager-safe Lightning Bolt strike wherever a Bed Wars
 * {@code Lightning Arrow} (tagged {@code minecraft:spectral_arrow}) lands on a block or hits an entity.
 */
@Mixin(AbstractArrow.class)
public final class BedWarsLightningArrowMixin {

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void finlandia$lightningOnBlock(BlockHitResult hitResult, CallbackInfo ci) {
        triggerIfLightningArrow((AbstractArrow) (Object) this, hitResult.getLocation());
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void finlandia$lightningOnEntity(EntityHitResult hitResult, CallbackInfo ci) {
        triggerIfLightningArrow((AbstractArrow) (Object) this, hitResult.getEntity().position());
    }

    private static void triggerIfLightningArrow(AbstractArrow arrow, Vec3 hitPos) {
        if (!(arrow.level() instanceof ServerLevel level)) {
            return;
        }
        if (!BedWarsShopCatalog.isLightningArrow(arrow.getPickupItemStackOrigin())) {
            return;
        }
        if (arrow.entityTags().contains("finlandia_lightning_struck")) {
            return;
        }
        arrow.addTag("finlandia_lightning_struck");
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(hitPos.x, hitPos.y, hitPos.z);
            bolt.setVisualOnly(true);
            if (arrow.getOwner() instanceof ServerPlayer shooter) {
                bolt.setCause(shooter);
            }
            level.addFreshEntity(bolt);
        }

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitPos.x, hitPos.y + 0.5, hitPos.z, 24, 0.8, 1.0, 0.8, 0.15);

        Entity owner = arrow.getOwner();
        DamageSource ds = new DamageSource(level.damageSources().lightningBolt().typeHolder(), arrow, owner);
        double radius = 3.2;
        AABB box = new AABB(
                hitPos.x - radius, hitPos.y - radius, hitPos.z - radius,
                hitPos.x + radius, hitPos.y + radius, hitPos.z + radius
        );
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (target.isInvulnerable()
                    || target.entityTags().contains("finlandia_bw_entity")
                    || target.entityTags().contains("finlandia_hub_entity")) {
                continue;
            }
            if (target instanceof ServerPlayer sp && FinlandiaMod.getArcadeManager().isGhost(sp.getUUID())) {
                continue;
            }
            if (target.position().distanceTo(hitPos) <= radius) {
                target.setInvulnerableTime(0);
                target.hurtServer(level, ds, 6.0f);
            }
        }

        arrow.discard();
    }
}
