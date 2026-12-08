package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import net.minecraft.advancements.triggers.ChangeDimensionTrigger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aliases our isolated Advancement Hunters &amp; Manhunt Overworld/Nether/End dimensions to their
 * vanilla keys inside {@link ChangeDimensionTrigger#trigger} so advancements like
 * {@code We Need to Go Deeper}, {@code Nether}, {@code The End?}, and {@code The End} unlock natively!
 */
@Mixin(ChangeDimensionTrigger.class)
public abstract class ChangeDimensionTriggerMixin {

    @Shadow
    public abstract void trigger(ServerPlayer player, ResourceKey<Level> from, ResourceKey<Level> to);

    @Inject(method = "trigger", at = @At("HEAD"), cancellable = true)
    private void finlandia$aliasCustomDimensionsOnChange(
            ServerPlayer player,
            ResourceKey<Level> from,
            ResourceKey<Level> to,
            CallbackInfo ci
    ) {
        ResourceKey<Level> aliasedFrom = FinlandiaWorlds.aliasToVanillaDimension(from);
        ResourceKey<Level> aliasedTo = FinlandiaWorlds.aliasToVanillaDimension(to);
        if (aliasedFrom != from || aliasedTo != to) {
            ci.cancel();
            this.trigger(player, aliasedFrom, aliasedTo);
        }
    }
}
