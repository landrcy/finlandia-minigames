package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Grants 30 seconds of Bed Wars enemy-trap immunity when a player finishes drinking
 * {@link BedWarsShopCatalog#MAGIC_MILK} (without stripping Speed/Jump/Invis potions or leaving an empty bucket).
 */
@Mixin(LivingEntity.class)
public abstract class BedWarsMagicMilkMixin {

    @Shadow
    protected ItemStack useItem;

    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void finlandia$onFinishMagicMilk(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer sp && BedWarsShopCatalog.isMagicMilk(this.useItem)) {
            FinlandiaMod.getArcadeManager().getBedWarsManager().onDrinkMagicMilk(sp);
        }
    }
}
