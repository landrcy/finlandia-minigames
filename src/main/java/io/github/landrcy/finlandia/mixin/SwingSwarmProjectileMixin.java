package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.swing.SwingSwarmManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures arrows/projectiles fired by Swing Swarm clones (or their owner) pass cleanly right through
 * sibling clones and the clones' owner without ever colliding, bouncing off, or dealing friendly fire.
 */
@Mixin(Projectile.class)
public abstract class SwingSwarmProjectileMixin {

    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void finlandia$ignoreFriendlySwarmClones(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (SwingSwarmManager.shouldProjectileIgnore((Entity) (Object) this, target)) {
            cir.setReturnValue(false);
        }
    }
}
