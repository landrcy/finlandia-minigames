package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.advancements.predicates.LocationPredicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Aliases our isolated Advancement Hunters &amp; Manhunt Overworld/Nether/End dimensions inside
 * {@link LocationPredicate#matches} so location-scoped advancements ({@code Uneasy Alliance},
 * {@code Feels Like Home}, {@code Eye Spy}, etc.) match seamlessly!
 */
@Mixin(LocationPredicate.class)
public abstract class LocationPredicateMixin {

    @Redirect(
            method = "matches",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;dimension()Lnet/minecraft/resources/ResourceKey;")
    )
    private ResourceKey<Level> finlandia$aliasLocationDimension(ServerLevel level) {
        return FinlandiaWorlds.aliasToVanillaDimension(level.dimension());
    }
}
