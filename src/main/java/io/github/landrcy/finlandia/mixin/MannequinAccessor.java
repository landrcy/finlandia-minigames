package io.github.landrcy.finlandia.mixin;

import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@link Mannequin}'s private profile, description-hiding, and immobility setters so
 * ROUNDS' <b>Decoy Clone</b> spawns a genuine full-skin player-model Mannequin with no "NPC"
 * subtitle and full sprinting/walking physics and limb animation.
 */
@Mixin(Mannequin.class)
public interface MannequinAccessor {

    @Invoker("setProfile")
    void finlandia$setProfile(ResolvableProfile profile);

    @Invoker("setHideDescription")
    void finlandia$setHideDescription(boolean hide);

    @Invoker("setImmovable")
    void finlandia$setImmovable(boolean immovable);
}
