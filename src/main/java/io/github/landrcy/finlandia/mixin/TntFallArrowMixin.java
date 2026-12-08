package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.tntfall.TntFallItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Triggers explosive TNT Bow arrow impacts and fiery smoke trails inside {@code finlandia:tnt_fall}
 * and {@code finlandia:pillars_of_fortune}.
 */
@Mixin(AbstractArrow.class)
public final class TntFallArrowMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void finlandia$tntBowTrail(CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (!(arrow.level() instanceof ServerLevel level)) return;
        boolean inTntFall = level.dimension().equals(FinlandiaWorlds.TNT_FALL_DIMENSION);
        boolean inPillars = level.dimension().equals(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
        if (!inTntFall && !inPillars) return;
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || !TntFallItems.isTntBow(weapon)) return;
        if (!arrow.onGround()) {
            level.sendParticles(ParticleTypes.FLAME, arrow.getX(), arrow.getY(), arrow.getZ(), 1, 0.03, 0.03, 0.03, 0.01);
            level.sendParticles(ParticleTypes.SMOKE, arrow.getX(), arrow.getY(), arrow.getZ(), 1, 0.02, 0.02, 0.02, 0.01);
        }
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void finlandia$tntBowOnBlock(BlockHitResult hitResult, CallbackInfo ci) {
        triggerIfTntBowArrow((AbstractArrow) (Object) this, hitResult.getLocation());
    }

    @Inject(method = "onHitEntity", at = @At("TAIL"))
    private void finlandia$tntBowOnEntity(EntityHitResult hitResult, CallbackInfo ci) {
        triggerIfTntBowArrow((AbstractArrow) (Object) this, hitResult.getEntity().position().add(0, 0.6, 0));
    }

    private static void triggerIfTntBowArrow(AbstractArrow arrow, Vec3 hitPos) {
        if (!(arrow.level() instanceof ServerLevel level)) return;
        boolean inTntFall = level.dimension().equals(FinlandiaWorlds.TNT_FALL_DIMENSION);
        boolean inPillars = level.dimension().equals(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
        if (!inTntFall && !inPillars) return;
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || !TntFallItems.isTntBow(weapon)) return;
        if (arrow.entityTags().contains("finlandia_tntbow_exploded")) return;
        arrow.addTag("finlandia_tntbow_exploded");
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

        Entity owner = arrow.getOwner();
        if (inTntFall) {
            UUID ownerId = owner != null ? owner.getUUID() : null;
            FinlandiaMod.getArcadeManager().getTntFallGame().onTntArrowImpact(level, hitPos, ownerId);
        } else {
            net.minecraft.server.level.ServerPlayer shooter = owner instanceof net.minecraft.server.level.ServerPlayer sp ? sp : null;
            FinlandiaMod.getArcadeManager().getPillarsGame().detonatePillarsFireball(level, hitPos, shooter);
        }
        arrow.discard();
    }
}
