package io.github.landrcy.finlandia.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

/**
 * Exposes {@code LivingEntity#lastEquipmentItems} and {@code LivingEntity#detectEquipmentUpdates()}
 * so minigame kit resets never leave held swords or worn armor stripped of their
 * {@code ATTACK_DAMAGE}, {@code ATTACK_SPEED}, or {@code ARMOR_TOUGHNESS} attribute modifiers
 * when an identical item is re-equipped into the same hotbar slot.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityEquipmentAccessor {

    @Accessor("lastEquipmentItems")
    Map<EquipmentSlot, ItemStack> finlandia$getLastEquipmentItems();

    @Invoker("detectEquipmentUpdates")
    void finlandia$detectEquipmentUpdates();
}
