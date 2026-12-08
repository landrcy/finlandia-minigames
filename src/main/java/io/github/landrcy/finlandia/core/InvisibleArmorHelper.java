package io.github.landrcy.finlandia.core;

import com.mojang.datafixers.util.Pair;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared logic for hiding worn armor ({@code HEAD, CHEST, LEGS, FEET}) on invisible players
 * across all minigames and worlds while keeping full armor protection, inventory slots, and
 * non-player entities (such as Arbalist custom invisible-mob armor models) 100% untouched.
 */
public final class InvisibleArmorHelper {

    public static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private InvisibleArmorHelper() {}

    public static boolean isArmorSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD
                || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS
                || slot == EquipmentSlot.FEET;
    }

    /**
     * Returns true ONLY for invisible players (never for non-player mobs/armor stands,
     * preserving Arbalist's custom invisible-mob armor silhouettes).
     */
    public static boolean shouldHideArmor(Entity entity) {
        return entity instanceof Player player
                && (player.isInvisible() || player.hasEffect(MobEffects.INVISIBILITY));
    }

    /**
     * Returns a copy of {@code slots} with worn armor slots replaced by {@link ItemStack#EMPTY}
     * when {@code hideArmor} is true, leaving held items ({@code MAINHAND}, {@code OFFHAND}) intact.
     */
    public static List<Pair<EquipmentSlot, ItemStack>> maskEquipmentList(
            List<Pair<EquipmentSlot, ItemStack>> slots,
            boolean hideArmor
    ) {
        if (!hideArmor || slots == null || slots.isEmpty()) {
            return slots;
        }
        List<Pair<EquipmentSlot, ItemStack>> masked = new ArrayList<>(slots.size());
        for (Pair<EquipmentSlot, ItemStack> pair : slots) {
            if (isArmorSlot(pair.getFirst())) {
                masked.add(Pair.of(pair.getFirst(), ItemStack.EMPTY));
            } else {
                masked.add(pair);
            }
        }
        return masked;
    }

    /**
     * Builds the 4-slot armor update list broadcast to tracking players when a player's
     * invisibility turns ON (all empty) or OFF (real worn armor restored).
     */
    public static List<Pair<EquipmentSlot, ItemStack>> buildArmorSyncList(LivingEntity entity, boolean hideArmor) {
        List<Pair<EquipmentSlot, ItemStack>> list = new ArrayList<>(ARMOR_SLOTS.length);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = hideArmor ? ItemStack.EMPTY : entity.getItemBySlot(slot).copy();
            list.add(Pair.of(slot, stack));
        }
        return list;
    }

    /**
     * Masks a {@link ClientboundSetEquipmentPacket} inside {@code ServerEntity#sendPairingData}
     * so players entering tracking range of an already-invisible player never see their armor.
     */
    public static Packet<ClientGamePacketListener> maskPairingPacket(
            Entity entity,
            Packet<ClientGamePacketListener> packet
    ) {
        if (packet instanceof ClientboundSetEquipmentPacket eq && shouldHideArmor(entity)) {
            return new ClientboundSetEquipmentPacket(eq.getEntity(), maskEquipmentList(eq.getSlots(), true));
        }
        return packet;
    }
}
