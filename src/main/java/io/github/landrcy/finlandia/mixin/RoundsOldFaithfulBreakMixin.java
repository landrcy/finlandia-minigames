package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks {@link LivingEntity#onEquippedItemBroken(ItemStack, EquipmentSlot)} so ROUNDS'
 * <b>Old Faithful</b> perk cycles seamlessly whenever its 1-durability Pre-loaded Crossbow
 * breaks (into a 1-durability Iron Axe) and whenever that 1-durability Iron Axe breaks
 * (back into a 1-durability Pre-loaded Crossbow), repeating infinitely.
 */
@Mixin(LivingEntity.class)
public abstract class RoundsOldFaithfulBreakMixin {

    @Inject(method = "onEquippedItemBroken", at = @At("TAIL"))
    private void finlandia$onEquippedItemBroken(ItemStack brokenStack, EquipmentSlot slot, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer sp)) {
            return;
        }
        var arcade = FinlandiaMod.getArcadeManager();
        if (arcade != null) {
            arcade.getRoundsGame().onEquippedItemBroken(sp, brokenStack, slot);
        }
    }
}
