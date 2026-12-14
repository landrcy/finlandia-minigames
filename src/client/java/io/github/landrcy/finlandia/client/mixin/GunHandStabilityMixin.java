package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Eliminates the vanilla Minecraft hand-drop / re-equip "popping up" animation while Aiming Down
 * Sights (ADS) or firing {@link FinlandiaGunItem} weapons (which update ammo/sequence NBT components).
 */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class GunHandStabilityMixin {

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventGunAmmoNbtReequipBounce(
            ItemStack oldStack, ItemStack newStack, LocalPlayer player, CallbackInfoReturnable<Boolean> cir
    ) {
        if (oldStack != null && newStack != null
                && !oldStack.isEmpty() && !newStack.isEmpty()
                && oldStack.getItem() == newStack.getItem()
                && oldStack.getItem() instanceof FinlandiaGunItem) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventGunUseResetBounce(InteractionHand hand, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (FinlandiaGunItem.isGun(stack)) {
                ci.cancel();
            }
        }
    }
}
