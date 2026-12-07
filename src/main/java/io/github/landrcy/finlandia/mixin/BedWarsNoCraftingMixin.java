package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Disables ALL crafting (both 2x2 inventory crafting grid and 3x3 crafting tables) while in BedWars.
 */
@Mixin(CraftingMenu.class)
public final class BedWarsNoCraftingMixin {

    @Inject(method = "slotChangedCraftingGrid", at = @At("HEAD"), cancellable = true)
    private static void finlandia$blockBedWarsCrafting(
            AbstractContainerMenu menu,
            ServerLevel level,
            Player player,
            CraftingContainer craftSlots,
            ResultContainer resultSlots,
            RecipeHolder<CraftingRecipe> recipeHint,
            CallbackInfo ci
    ) {
        if (player instanceof ServerPlayer sp
                && FinlandiaMod.getArcadeManager().getBedWarsManager().isInBedWars(sp.getUUID())) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            menu.setRemoteSlot(0, ItemStack.EMPTY);
            sp.connection.send(new ClientboundContainerSetSlotPacket(
                    menu.containerId,
                    menu.incrementStateId(),
                    0,
                    ItemStack.EMPTY
            ));
            ci.cancel();
        }
    }
}
