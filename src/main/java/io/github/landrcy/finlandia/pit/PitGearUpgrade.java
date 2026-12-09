package io.github.landrcy.finlandia.pit;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;
import java.util.Optional;

/**
 * Permanent progressive <b>Gear Upgrade</b> tracks for standalone <b>The Pit</b>.
 * <p>
 * Players spend Gold earned from kills &amp; bounties to permanently upgrade their Sword, Axe, Bow,
 * Helmet, Chestplate, Leggings, and Boots all the way up to enchanted <b>Netherite</b> gear — equipped
 * immediately upon purchase and preserved automatically across every Sky-Dome respawn!
 */
public enum PitGearUpgrade {
    SWORD(
            19,
            "Sword Upgrade",
            "Iron Sword",
            Items.IRON_SWORD,
            null,
            List.of(
                    new TierSpec("Iron Sword (Sharp I)", Items.IRON_SWORD, 100, 1, 0, 0, 0, 0),
                    new TierSpec("Diamond Sword", Items.DIAMOND_SWORD, 220, 0, 0, 0, 0, 0),
                    new TierSpec("Diamond Sword (Sharp I)", Items.DIAMOND_SWORD, 380, 1, 0, 0, 0, 0),
                    new TierSpec("Netherite Sword", Items.NETHERITE_SWORD, 580, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Sword (Sharp II)", Items.NETHERITE_SWORD, 850, 2, 0, 0, 0, 0)
            )
    ),
    AXE(
            20,
            "Axe Upgrade",
            "None",
            Items.IRON_AXE,
            null,
            List.of(
                    new TierSpec("Iron Axe", Items.IRON_AXE, 120, 0, 0, 0, 0, 0),
                    new TierSpec("Diamond Axe", Items.DIAMOND_AXE, 260, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Axe", Items.NETHERITE_AXE, 450, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Axe (Sharp II)", Items.NETHERITE_AXE, 700, 2, 0, 0, 0, 0)
            )
    ),
    BOW(
            21,
            "Bow Upgrade",
            "Bow",
            Items.BOW,
            null,
            List.of(
                    new TierSpec("Bow (Power I)", Items.BOW, 120, 0, 0, 1, 0, 0),
                    new TierSpec("Bow (Power II)", Items.BOW, 260, 0, 0, 2, 0, 0),
                    new TierSpec("Bow (Power II, Punch I)", Items.BOW, 440, 0, 0, 2, 1, 0),
                    new TierSpec("Bow (Power III, Punch I, Flame)", Items.BOW, 680, 0, 0, 3, 1, 1)
            )
    ),
    HELMET(
            22,
            "Helmet Upgrade",
            "None (Chainmail w/ Safety First)",
            Items.IRON_HELMET,
            EquipmentSlot.HEAD,
            List.of(
                    new TierSpec("Iron Helmet", Items.IRON_HELMET, 100, 0, 0, 0, 0, 0),
                    new TierSpec("Diamond Helmet", Items.DIAMOND_HELMET, 220, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Helmet", Items.NETHERITE_HELMET, 400, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Helmet (Prot II)", Items.NETHERITE_HELMET, 620, 0, 2, 0, 0, 0)
            )
    ),
    CHESTPLATE(
            23,
            "Chestplate Upgrade",
            "Chainmail Chestplate",
            Items.IRON_CHESTPLATE,
            EquipmentSlot.CHEST,
            List.of(
                    new TierSpec("Iron Chestplate", Items.IRON_CHESTPLATE, 140, 0, 0, 0, 0, 0),
                    new TierSpec("Diamond Chestplate", Items.DIAMOND_CHESTPLATE, 320, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Chestplate", Items.NETHERITE_CHESTPLATE, 560, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Chestplate (Prot II)", Items.NETHERITE_CHESTPLATE, 850, 0, 2, 0, 0, 0)
            )
    ),
    LEGGINGS(
            24,
            "Leggings Upgrade",
            "Chainmail Leggings",
            Items.IRON_LEGGINGS,
            EquipmentSlot.LEGS,
            List.of(
                    new TierSpec("Iron Leggings", Items.IRON_LEGGINGS, 120, 0, 0, 0, 0, 0),
                    new TierSpec("Diamond Leggings", Items.DIAMOND_LEGGINGS, 280, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Leggings", Items.NETHERITE_LEGGINGS, 500, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Leggings (Prot II)", Items.NETHERITE_LEGGINGS, 760, 0, 2, 0, 0, 0)
            )
    ),
    BOOTS(
            25,
            "Boots Upgrade",
            "Iron Boots",
            Items.IRON_BOOTS,
            EquipmentSlot.FEET,
            List.of(
                    new TierSpec("Iron Boots (Prot I)", Items.IRON_BOOTS, 120, 0, 1, 0, 0, 0),
                    new TierSpec("Diamond Boots", Items.DIAMOND_BOOTS, 220, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Boots", Items.NETHERITE_BOOTS, 400, 0, 0, 0, 0, 0),
                    new TierSpec("Netherite Boots (Prot II)", Items.NETHERITE_BOOTS, 620, 0, 2, 0, 0, 0)
            )
    );

    public record TierSpec(
            String name,
            Item item,
            int goldCost,
            int sharpness,
            int protection,
            int power,
            int punch,
            int flame
    ) {
        public boolean isEnchanted() {
            return sharpness > 0 || protection > 0 || power > 0 || punch > 0 || flame > 0;
        }
    }

    private final int menuSlot;
    private final String title;
    private final String starterLabel;
    private final Item fallbackIcon;
    private final EquipmentSlot armorSlot;
    private final List<TierSpec> tiers;

    PitGearUpgrade(
            int menuSlot,
            String title,
            String starterLabel,
            Item fallbackIcon,
            EquipmentSlot armorSlot,
            List<TierSpec> tiers
    ) {
        this.menuSlot = menuSlot;
        this.title = title;
        this.starterLabel = starterLabel;
        this.fallbackIcon = fallbackIcon;
        this.armorSlot = armorSlot;
        this.tiers = tiers;
    }

    public int getMenuSlot() {
        return menuSlot;
    }

    public String getTitle() {
        return title;
    }

    public String getStarterLabel() {
        return starterLabel;
    }

    public Item getFallbackIcon() {
        return fallbackIcon;
    }

    public EquipmentSlot getArmorSlot() {
        return armorSlot;
    }

    public List<TierSpec> getTiers() {
        return tiers;
    }

    public int getMaxTier() {
        return tiers.size();
    }

    public Optional<TierSpec> nextTier(int currentTier) {
        if (currentTier < 0 || currentTier >= tiers.size()) {
            return Optional.empty();
        }
        return Optional.of(tiers.get(currentTier));
    }

    public Optional<TierSpec> currentTierSpec(int currentTier) {
        if (currentTier <= 0 || currentTier > tiers.size()) {
            return Optional.empty();
        }
        return Optional.of(tiers.get(currentTier - 1));
    }

    public String currentGearLabel(int currentTier) {
        return currentTierSpec(currentTier).map(TierSpec::name).orElse(starterLabel);
    }

    public ItemStack buildUpgradedStack(ServerLevel level, int tier) {
        Optional<TierSpec> specOpt = currentTierSpec(tier);
        if (specOpt.isEmpty()) {
            return ItemStack.EMPTY;
        }
        TierSpec spec = specOpt.get();
        ItemStack stack = PitShopMenu.makeUnbreakable(spec.item(), 1);
        if (spec.item() == Items.NETHERITE_SWORD
                || spec.item() == Items.NETHERITE_AXE
                || spec.item() == Items.NETHERITE_HELMET
                || spec.item() == Items.NETHERITE_CHESTPLATE
                || spec.item() == Items.NETHERITE_LEGGINGS
                || spec.item() == Items.NETHERITE_BOOTS) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("✦ " + spec.name())
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        }
        if (level != null) {
            var enchReg = level.registryAccess().lookup(Registries.ENCHANTMENT);
            if (enchReg.isPresent()) {
                var lookup = enchReg.get();
                if (spec.sharpness() > 0) {
                    lookup.get(Enchantments.SHARPNESS).ifPresent(h -> stack.enchant(h, spec.sharpness()));
                }
                if (spec.protection() > 0) {
                    lookup.get(Enchantments.PROTECTION).ifPresent(h -> stack.enchant(h, spec.protection()));
                }
                if (spec.power() > 0) {
                    lookup.get(Enchantments.POWER).ifPresent(h -> stack.enchant(h, spec.power()));
                }
                if (spec.punch() > 0) {
                    lookup.get(Enchantments.PUNCH).ifPresent(h -> stack.enchant(h, spec.punch()));
                }
                if (spec.flame() > 0) {
                    lookup.get(Enchantments.FLAME).ifPresent(h -> stack.enchant(h, spec.flame()));
                }
            }
        }
        return stack;
    }
}
