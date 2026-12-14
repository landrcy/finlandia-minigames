package io.github.landrcy.finlandia.core;

import com.mojang.datafixers.util.Pair;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvisibleArmorHelperTest {

    @BeforeAll
    static void bootstrapRegistries() {
        io.github.landrcy.finlandia.TestBootstrap.init();
    }

    @Test
    void masksOnlyArmorSlotsAndPreservesHeldItemsWhenHidden() {
        assertTrue(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.HEAD));
        assertTrue(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.CHEST));
        assertTrue(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.LEGS));
        assertTrue(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.FEET));
        assertFalse(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.MAINHAND));
        assertFalse(InvisibleArmorHelper.isArmorSlot(EquipmentSlot.OFFHAND));

        List<Pair<EquipmentSlot, ItemStack>> input = List.of(
                Pair.of(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET)),
                Pair.of(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)),
                Pair.of(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS)),
                Pair.of(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS)),
                Pair.of(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD)),
                Pair.of(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD))
        );

        List<Pair<EquipmentSlot, ItemStack>> hidden = InvisibleArmorHelper.maskEquipmentList(input, true);
        assertEquals(6, hidden.size());
        assertTrue(hidden.get(0).getSecond().isEmpty(), "HEAD must be hidden");
        assertTrue(hidden.get(1).getSecond().isEmpty(), "CHEST must be hidden");
        assertTrue(hidden.get(2).getSecond().isEmpty(), "LEGS must be hidden");
        assertTrue(hidden.get(3).getSecond().isEmpty(), "FEET must be hidden");
        assertTrue(hidden.get(4).getSecond().is(Items.IRON_SWORD), "MAINHAND must remain visible");
        assertTrue(hidden.get(5).getSecond().is(Items.SHIELD), "OFFHAND must remain visible");

        List<Pair<EquipmentSlot, ItemStack>> visible = InvisibleArmorHelper.maskEquipmentList(input, false);
        assertTrue(visible.get(1).getSecond().is(Items.DIAMOND_CHESTPLATE), "Visible players keep real armor");

        ItemStack angelChest = new ItemStack(Items.IRON_CHESTPLATE);
        assertFalse(InvisibleArmorHelper.hasKeepArmorVisible(angelChest));
        InvisibleArmorHelper.markKeepArmorVisible(angelChest);
        assertTrue(InvisibleArmorHelper.hasKeepArmorVisible(angelChest), "Weeping Angel armor tag must mark armor visible while invisible");
    }
}
