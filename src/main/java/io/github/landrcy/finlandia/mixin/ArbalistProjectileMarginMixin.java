package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores authentic Minecraft 1.20.1 constant {@code 0.3F} projectile-to-mob hitbox inflation
 * strictly inside <b>Dungeon of the Arbalist</b> ({@code finlandia:arbalist}).
 *
 * <p>In Minecraft 1.21.6–26.3, {@link ProjectileUtil#computeMargin(Entity)} was changed from a
 * flat {@code 0.3F} to {@code clamp((tickCount - 2) / 20.0F, 0.0F, 0.3F)}, which shrank close-range
 * crossbow arrow hitboxes to {@code 0.0F} margin for the first ~9.5 blocks of flight — causing
 * arrows aimed at a mob's visual arms, shoulders, head edges, or cave spider hitbox in Arbalist's
 * tight dungeon rooms to pass right past them.</p>
 */
@Mixin(ProjectileUtil.class)
public final class ArbalistProjectileMarginMixin {

    private static final float CLASSIC_ARBALIST_MARGIN = 0.3F;

    @Inject(method = "computeMargin", at = @At("HEAD"), cancellable = true)
    private static void finlandia$restoreClassicArbalistHitboxMargin(
            Entity projectile,
            CallbackInfoReturnable<Float> cir
    ) {
        if (projectile != null
                && projectile.level() != null
                && projectile.level().dimension().equals(FinlandiaWorlds.ARBALIST_DIMENSION)) {
            cir.setReturnValue(CLASSIC_ARBALIST_MARGIN);
        }
    }
}
