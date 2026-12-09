package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * 54-slot <b>The Pit Upgrade Shop</b> GUI where players spend Gold earned from kills &amp; bounties
 * on Diamond &amp; Enchanted Gear, Special Weapons, Combat Utilities &amp; Pit Brews!
 */
public final class PitShopMenu extends ChestMenu {

    public static final int CONTAINER_SIZE = 54;
    private static final int SHOP_TAB_SLOT = 3;
    private static final int UPGRADES_TAB_SLOT = 5;
    private static final int SHOP_BOTTOM_SLOT = 48;
    private static final int PERKS_SHORTCUT_SLOT = 49;
    private static final int UPGRADES_BOTTOM_SLOT = 50;

    public enum Tab {
        SHOP,
        UPGRADES
    }

    public record ShopOffer(
            int slot,
            String id,
            String name,
            int goldCost,
            Item icon,
            int count,
            String description,
            EquipmentSlot autoEquipSlot
    ) {}

    public static final List<ShopOffer> OFFERS = List.of(
            // Row 1 (10-16): Diamond & Enchanted Gear
            new ShopOffer(10, "diamond_sword", "Diamond Sword", 150, Items.DIAMOND_SWORD, 1, "Unbreakable Diamond Pit blade.", null),
            new ShopOffer(11, "diamond_helm", "Diamond Helmet", 160, Items.DIAMOND_HELMET, 1, "Unbreakable Diamond Helmet.", EquipmentSlot.HEAD),
            new ShopOffer(12, "diamond_chest", "Diamond Chestplate", 250, Items.DIAMOND_CHESTPLATE, 1, "Unbreakable Diamond Chestplate.", EquipmentSlot.CHEST),
            new ShopOffer(13, "diamond_legs", "Diamond Leggings", 220, Items.DIAMOND_LEGGINGS, 1, "Unbreakable Diamond Leggings.", EquipmentSlot.LEGS),
            new ShopOffer(14, "diamond_boots", "Diamond Boots", 150, Items.DIAMOND_BOOTS, 1, "Unbreakable Diamond Boots.", EquipmentSlot.FEET),
            new ShopOffer(15, "sharp_diamond_sword", "Gladiator's Blade", 320, Items.DIAMOND_SWORD, 1, "Enchanted Diamond Sword forged for streaks.", null),
            new ShopOffer(16, "prot_diamond_chest", "Aegis Chestplate", 400, Items.DIAMOND_CHESTPLATE, 1, "Reinforced Diamond Chestplate.", EquipmentSlot.CHEST),

            // Row 2 (19-25): Kits, Ranged & Special Weapons
            new ShopOffer(19, "iron_set", "Full Iron Armor", 80, Items.IRON_CHESTPLATE, 1, "Complete unbreakable Iron Armor set.", null),
            new ShopOffer(20, "shield", "Gladiator Shield", 65, Items.SHIELD, 1, "Block incoming swings and arrows.", EquipmentSlot.OFFHAND),
            new ShopOffer(21, "power_bow", "Marksman Bow", 140, Items.BOW, 1, "Enchanted bow with heavier arrows.", null),
            new ShopOffer(22, "quick_crossbow", "Rapid Crossbow", 160, Items.CROSSBOW, 1, "Fast-reloading Pit crossbow.", null),
            new ShopOffer(23, "arrows", "Arrows ×32", 30, Items.ARROW, 32, "Restock bow and crossbow ammo.", null),
            new ShopOffer(24, "kb_stick", "Ravine Stick", 120, Items.STICK, 1, "Sends foes flying toward the Lava Ravines.", null),
            new ShopOffer(25, "pit_mace", "1-Use Mace", 200, Items.MACE, 1, "A devastating one-shot aerial smash.", null),

            // Row 3 (28-34): Combat Utilities & Consumables
            new ShopOffer(28, "gapple", "Golden Apple ×2", 40, Items.GOLDEN_APPLE, 2, "Quick combat healing.", null),
            new ShopOffer(29, "golden_head", "Golden Head ×1", 75, Items.PLAYER_HEAD, 1, "Instant heal and burst of speed.", null),
            new ShopOffer(30, "obsidian", "Obsidian ×8", 40, Items.OBSIDIAN, 8, "Temporary Pit defense blocks.", null),
            new ShopOffer(31, "wind_charges", "Wind Charge ×8", 60, Items.WIND_CHARGE, 8, "Launch yourself or foes into the air.", null),
            new ShopOffer(32, "fishing_rod", "Combo Fishing Rod", 50, Items.FISHING_ROD, 1, "Unbreakable PvP combo rod.", null),
            new ShopOffer(33, "ender_pearl", "Ender Pearl ×2", 90, Items.ENDER_PEARL, 2, "Blink across the Colosseum instantly.", null),
            new ShopOffer(34, "pit_fireball", "Pit Fireball ×2", 85, Items.FIRE_CHARGE, 2, "Throwable explosive blast.", null),

            // Row 4 (38-42): Pit Brews (Potions)
            new ShopOffer(38, "speed_pot", "Swiftness Brew", 65, Items.POTION, 1, "Burst of high speed in combat.", null),
            new ShopOffer(39, "jump_pot", "Leaping Brew", 55, Items.POTION, 1, "Leap over lava ravines and rivals.", null),
            new ShopOffer(40, "fireres_pot", "Magma Brew", 50, Items.POTION, 1, "Shrug off the Pit's Lava Ravines.", null),
            new ShopOffer(41, "heal_splash", "Mending Splash", 70, Items.SPLASH_POTION, 1, "Instant splash healing mid-fight.", null),
            new ShopOffer(42, "berserk_pot", "Berserk Brew", 130, Items.POTION, 1, "Temporary surge of raw fighting power.", null)
    );

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final PitGame game;
    private Tab activeTab;

    private PitShopMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, PitGame game, Tab initialTab) {
        super(MenuType.GENERIC_9x6, syncId, playerInv, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        this.activeTab = initialTab;
        populate();
    }

    public static void open(ServerPlayer player, PitGame game) {
        open(player, game, Tab.SHOP);
    }

    public static void openUpgrades(ServerPlayer player, PitGame game) {
        open(player, game, Tab.UPGRADES);
    }

    private static void open(ServerPlayer player, PitGame game, Tab initialTab) {
        String title = initialTab == Tab.UPGRADES
                ? "⬆ Pit Gear Upgrades • " + game.getGold(player.getUUID()) + "g ⬆"
                : "⚔ The Pit Shop • " + game.getGold(player.getUUID()) + "g ⚔";
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new PitShopMenu(syncId, inv, new SimpleContainer(CONTAINER_SIZE), player, game, initialTab),
                Component.literal(title).withStyle(
                        initialTab == Tab.UPGRADES ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD,
                        ChatFormatting.BOLD)
        ));
    }

    private static boolean hasShopGlint(String offerId) {
        return switch (offerId) {
            case "sharp_diamond_sword", "prot_diamond_chest", "power_bow", "quick_crossbow", "kb_stick", "pit_mace" -> true;
            default -> false;
        };
    }

    public static Holder<Potion> potionForOffer(String offerId) {
        return switch (offerId) {
            case "speed_pot" -> Potions.STRONG_SWIFTNESS;
            case "jump_pot" -> Potions.STRONG_LEAPING;
            case "fireres_pot" -> Potions.LONG_FIRE_RESISTANCE;
            case "heal_splash" -> Potions.STRONG_HEALING;
            case "berserk_pot" -> Potions.STRENGTH;
            default -> null;
        };
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            container.setItem(i, filler.copy());
        }

        int balance = game.getGold(viewer.getUUID());
        boolean inUpgrades = activeTab == Tab.UPGRADES;

        // Top tab bar: Pit Shop (slot 3) | Your Gold (slot 4) | Gear Upgrades (slot 5)
        ItemStack shopTab = new ItemStack(Items.DIAMOND_SWORD);
        if (!inUpgrades) {
            shopTab.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        shopTab.set(DataComponents.CUSTOM_NAME, Component.literal("⚔ Pit Shop")
                .withStyle(s -> s.withItalic(false).withColor(!inUpgrades ? ChatFormatting.GREEN : ChatFormatting.GOLD).withBold(true)));
        shopTab.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Items, weapons, potions & combat utilities.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal(!inUpgrades ? "✔ Currently viewing" : "Click to switch!")
                        .withStyle(s -> s.withItalic(false).withColor(!inUpgrades ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
        )));
        container.setItem(SHOP_TAB_SLOT, shopTab);

        ItemStack goldBadge = new ItemStack(Items.GOLD_INGOT);
        goldBadge.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Your Gold: " + balance + "g")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        goldBadge.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Earn Gold from kills & claiming Bounties!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Use /pit spawn to return safely with your gear!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        container.setItem(4, goldBadge);

        ItemStack upgradesTab = new ItemStack(Items.NETHERITE_CHESTPLATE);
        upgradesTab.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        upgradesTab.set(DataComponents.CUSTOM_NAME, Component.literal("⬆ Gear Upgrades")
                .withStyle(s -> s.withItalic(false).withColor(inUpgrades ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE).withBold(true)));
        upgradesTab.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Permanent Sword, Axe, Bow & Armor upgrades up to Netherite!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Stays with you every time you respawn!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal(inUpgrades ? "✔ Currently viewing" : "Click to switch!")
                        .withStyle(s -> s.withItalic(false).withColor(inUpgrades ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
        )));
        container.setItem(UPGRADES_TAB_SLOT, upgradesTab);

        if (!inUpgrades) {
            populateShopItems(balance);
        } else {
            populateGearUpgrades(balance);
        }

        // Bottom navigation bar
        container.setItem(SHOP_BOTTOM_SLOT, shopTab.copy());

        ItemStack perksBtn = new ItemStack(Items.NETHER_STAR);
        perksBtn.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Open Pit Perks")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        perksBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Unlock & equip up to " + PitPerk.MAX_ACTIVE_PERKS + " combat perks.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(PERKS_SHORTCUT_SLOT, perksBtn);

        container.setItem(UPGRADES_BOTTOM_SLOT, upgradesTab.copy());

        broadcastChanges();
    }

    private void populateShopItems(int balance) {
        for (ShopOffer offer : OFFERS) {
            boolean canAfford = balance >= offer.goldCost();
            Holder<Potion> pot = potionForOffer(offer.id());
            ItemStack icon = pot != null
                    ? PotionContents.createItemStack(offer.icon(), pot)
                    : new ItemStack(offer.icon(), offer.count());
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(offer.name())
                    .withStyle(s -> s.withItalic(false).withColor(canAfford ? ChatFormatting.AQUA : ChatFormatting.RED).withBold(true)));
            if (hasShopGlint(offer.id())) {
                icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            icon.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(offer.description()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                    Component.empty(),
                    Component.literal("Cost: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                            .append(Component.literal(offer.goldCost() + " Gold").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true))),
                    Component.literal(canAfford ? "Click to purchase!" : "Need " + (offer.goldCost() - balance) + "g more!")
                            .withStyle(s -> s.withItalic(false).withColor(canAfford ? ChatFormatting.GREEN : ChatFormatting.RED))
            )));
            container.setItem(offer.slot(), icon);
        }
    }

    private void populateGearUpgrades(int balance) {
        ItemStack accent = new ItemStack(Items.STAINED_GLASS_PANE.purple());
        accent.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 9; i < 18; i++) {
            container.setItem(i, accent.copy());
        }

        for (PitGearUpgrade track : PitGearUpgrade.values()) {
            int currentTier = game.getGearTier(viewer.getUUID(), track);
            int maxTier = track.getMaxTier();
            var nextOpt = track.nextTier(currentTier);
            boolean maxed = nextOpt.isEmpty();
            boolean canAfford = !maxed && balance >= nextOpt.get().goldCost();

            Item iconItem = maxed
                    ? track.currentTierSpec(currentTier).map(PitGearUpgrade.TierSpec::item).orElse(track.getFallbackIcon())
                    : nextOpt.get().item();
            ItemStack icon = new ItemStack(iconItem, 1);
            if (maxed || nextOpt.get().isEnchanted()
                    || iconItem == Items.NETHERITE_SWORD || iconItem == Items.NETHERITE_AXE
                    || iconItem == Items.NETHERITE_HELMET || iconItem == Items.NETHERITE_CHESTPLATE
                    || iconItem == Items.NETHERITE_LEGGINGS || iconItem == Items.NETHERITE_BOOTS) {
                icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            ChatFormatting titleColor = maxed ? ChatFormatting.GREEN : (canAfford ? ChatFormatting.AQUA : ChatFormatting.RED);
            String titleSuffix = maxed ? " (MAX)" : " [" + currentTier + "/" + maxTier + "]";
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(track.getTitle() + titleSuffix)
                    .withStyle(s -> s.withItalic(false).withColor(titleColor).withBold(true)));

            java.util.List<Component> lore = new java.util.ArrayList<>();
            lore.add(Component.literal("Current: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                    .append(Component.literal(track.currentGearLabel(currentTier))
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))));
            lore.add(Component.literal("Permanent — kept on every respawn!")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_AQUA)));
            lore.add(Component.empty());

            List<PitGearUpgrade.TierSpec> tiers = track.getTiers();
            for (int i = 0; i < tiers.size(); i++) {
                PitGearUpgrade.TierSpec ts = tiers.get(i);
                boolean unlocked = i < currentTier;
                boolean isNext = i == currentTier;
                ChatFormatting c = unlocked ? ChatFormatting.GREEN : (isNext ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY);
                String prefix = unlocked ? "✔ " : (isNext ? "▶ " : "• ");
                String costSuffix = unlocked ? "" : " (" + ts.goldCost() + "g)";
                lore.add(Component.literal(prefix + ts.name() + costSuffix)
                        .withStyle(s -> s.withItalic(false).withColor(c).withBold(isNext)));
            }
            lore.add(Component.empty());
            if (maxed) {
                lore.add(Component.literal("★ MAX TIER UNLOCKED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
            } else if (canAfford) {
                lore.add(Component.literal("Click to upgrade for " + nextOpt.get().goldCost() + " Gold!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
            } else {
                int need = nextOpt.get().goldCost() - balance;
                lore.add(Component.literal("Need " + need + "g more! (" + balance + "/" + nextOpt.get().goldCost() + "g)")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
            }
            icon.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(track.getMenuSlot(), icon);

            // Progress indicator pane directly below each upgrade slot (Row 3: slots 28..34)
            Item paneItem = maxed
                    ? Items.STAINED_GLASS_PANE.lime()
                    : (currentTier > 0 ? Items.STAINED_GLASS_PANE.lightBlue() : Items.STAINED_GLASS_PANE.gray());
            ItemStack statusPane = new ItemStack(paneItem, Math.max(1, currentTier));
            statusPane.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Tier " + currentTier + " / " + maxTier)
                            .withStyle(s -> s.withItalic(false).withColor(maxed ? ChatFormatting.GREEN : ChatFormatting.AQUA).withBold(true)));
            container.setItem(track.getMenuSlot() + 9, statusPane);
        }
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) return;
        if (slotId < CONTAINER_SIZE) {
            if (slotId == SHOP_TAB_SLOT || slotId == SHOP_BOTTOM_SLOT) {
                if (activeTab != Tab.SHOP) {
                    activeTab = Tab.SHOP;
                    SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.15f);
                    populate();
                }
                return;
            }
            if (slotId == UPGRADES_TAB_SLOT || slotId == UPGRADES_BOTTOM_SLOT) {
                if (activeTab != Tab.UPGRADES) {
                    activeTab = Tab.UPGRADES;
                    SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.25f);
                    populate();
                }
                return;
            }
            if (slotId == PERKS_SHORTCUT_SLOT) {
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.15f);
                game.openPerks(viewer);
                return;
            }
            if (activeTab == Tab.SHOP) {
                for (ShopOffer offer : OFFERS) {
                    if (offer.slot() == slotId) {
                        purchase(offer);
                        populate();
                        return;
                    }
                }
            } else {
                for (PitGearUpgrade track : PitGearUpgrade.values()) {
                    if (track.getMenuSlot() == slotId || track.getMenuSlot() + 9 == slotId) {
                        boolean ok = game.purchaseGearUpgrade(viewer, track);
                        SoundHelper.play(viewer, ok ? SoundEvents.ANVIL_USE : SoundEvents.VILLAGER_NO, 0.8f, ok ? 1.25f : 1.0f);
                        populate();
                        return;
                    }
                }
            }
            return;
        }
        if (input == ContainerInput.QUICK_MOVE || input == ContainerInput.SWAP) {
            broadcastChanges();
            return;
        }
        super.clicked(slotId, buttonNum, input, player);
    }

    private void purchase(ShopOffer offer) {
        if (!game.purchaseShopOffer(viewer, offer)) {
            SoundHelper.play(viewer, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
        } else {
            SoundHelper.play(viewer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        }
    }

    public static ItemStack makeUnbreakable(Item item, int count) {
        ItemStack st = new ItemStack(item, count);
        if (st.isDamageableItem()) {
            st.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        }
        return st;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
