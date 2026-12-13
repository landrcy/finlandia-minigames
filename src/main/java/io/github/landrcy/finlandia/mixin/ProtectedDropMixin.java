package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsManager;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.hub.HubItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents dropping:
 * <ul>
 *   <li>Hub / Lobby Nether Stars and selector items</li>
 *   <li>Any items while in Ghost Mode (BedWars / Pillars / SkyWars)</li>
 *   <li>Permanent starter BedWars tools (wooden sword, shears, pickaxes, axes)</li>
 *   <li><b>ANY items while falling into the void in BedWars</b> (both hotbar Q and inventory throws!)</li>
 *   <li>Any items in the FFA Creative Kit-Builder Lobby or during FFA Elytra Sky-Drop</li>
 * </ul>
 */
@Mixin(ServerPlayer.class)
public final class ProtectedDropMixin {

    @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventProtectedHotbarDrop(boolean dropStack, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ItemStack selected = self.getInventory().getSelectedItem();
        if (selected.isEmpty()) {
            return;
        }
        if (finlandia$shouldBlockDrop(self, selected)) {
            self.containerMenu.sendAllDataToRemote();
            ci.cancel();
        }
    }

    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void finlandia$preventProtectedInventoryDrop(
            ItemStack stack,
            boolean throwRandomly,
            Prediction prediction,
            CallbackInfoReturnable<ItemEntity> cir
    ) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (finlandia$shouldBlockDrop(self, stack)) {
            // Return survival/adventure items back into the player's inventory so throwing from
            // the inventory GUI while falling into the void never deletes or drops their resources!
            if (!self.isCreative()) {
                self.getInventory().add(stack.copy());
            }
            self.containerMenu.sendAllDataToRemote();
            cir.setReturnValue(null);
        }
    }

    @Unique
    private static boolean finlandia$shouldBlockDrop(ServerPlayer self, ItemStack stack) {
        // 1. Never drop Hub / Lobby stars, selector items, or Manhunt Hunter's Tracking Compass
        if (!HubItems.getItemId(stack).isEmpty()
                || io.github.landrcy.finlandia.manhunt.ManhuntCompass.isTrackingCompass(stack)) {
            return true;
        }

        var arcade = FinlandiaMod.getArcadeManager();
        // 2. Ghosts cannot drop items
        if (arcade.isGhost(self.getUUID())) {
            return true;
        }

        // 3. FFA Kit-Builder Lobby, Elytra Sky-Drop & Gun Game block item dropping
        if (arcade.getFfaGame().shouldBlockItemDrop(self.getUUID())
                || arcade.getGunGame().isParticipant(self.getUUID())) {
            return true;
        }

        // 4. BedWars: permanent starter tools AND ANY item while falling into the void!
        BedWarsManager bw = arcade.getBedWarsManager();
        if (bw.isInBedWars(self.getUUID())) {
            if (isProtectedBedWarsTool(stack)) {
                return true;
            }
            if (bw.isFallingIntoVoid(self)) {
                SoundHelper.sendActionBar(self, Component.literal("✖ You cannot drop items while falling into the void!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                return true;
            }
        }
        return false;
    }

    private static boolean isProtectedBedWarsTool(ItemStack stack) {
        return io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog.isMasterTool(stack)
                || stack.is(Items.WOODEN_SWORD)
                || stack.is(Items.SHEARS)
                || stack.is(Items.WOODEN_PICKAXE)
                || stack.is(Items.STONE_PICKAXE)
                || stack.is(Items.IRON_PICKAXE)
                || stack.is(Items.GOLDEN_PICKAXE)
                || stack.is(Items.DIAMOND_PICKAXE)
                || stack.is(Items.NETHERITE_PICKAXE)
                || stack.is(Items.WOODEN_AXE)
                || stack.is(Items.STONE_AXE)
                || stack.is(Items.IRON_AXE)
                || stack.is(Items.DIAMOND_AXE)
                || stack.is(Items.NETHERITE_AXE);
    }
}
