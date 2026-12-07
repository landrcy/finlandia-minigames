package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsManager;
import io.github.landrcy.finlandia.hub.HubItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents accidentally dropping Hub/Lobby Nether Stars, any items while in BedWars Ghost Mode,
 * or permanent/starter BedWars tools (wooden sword, shears, pickaxes, axes).
 */
@Mixin(ServerPlayer.class)
public final class ProtectedDropMixin {

    @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
    private void finlandia$preventProtectedDrop(boolean dropStack, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ItemStack selected = self.getInventory().getSelectedItem();
        if (selected.isEmpty()) {
            return;
        }

        boolean blockDrop = false;
        // 1. Never drop Hub / Lobby stars or selector items
        if (!HubItems.getItemId(selected).isEmpty()) {
            blockDrop = true;
        }

        // 2. BedWars / Pillars ghosts and permanent starter tools cannot be dropped
        BedWarsManager bw = FinlandiaMod.getArcadeManager().getBedWarsManager();
        if (!blockDrop && FinlandiaMod.getArcadeManager().isGhost(self.getUUID())) {
            blockDrop = true;
        }
        if (!blockDrop && bw.isInBedWars(self.getUUID()) && isProtectedBedWarsTool(selected)) {
            blockDrop = true;
        }

        if (blockDrop) {
            self.containerMenu.sendAllDataToRemote();
            ci.cancel();
        }
    }

    private static boolean isProtectedBedWarsTool(ItemStack stack) {
        return stack.is(Items.WOODEN_SWORD)
                || stack.is(Items.SHEARS)
                || stack.is(Items.WOODEN_PICKAXE)
                || stack.is(Items.STONE_PICKAXE)
                || stack.is(Items.IRON_PICKAXE)
                || stack.is(Items.GOLDEN_PICKAXE)
                || stack.is(Items.DIAMOND_PICKAXE)
                || stack.is(Items.WOODEN_AXE)
                || stack.is(Items.STONE_AXE)
                || stack.is(Items.IRON_AXE)
                || stack.is(Items.DIAMOND_AXE);
    }
}
