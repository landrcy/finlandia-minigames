package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * 27-slot <b>The Pit Upgrade Shop</b> GUI where players spend Gold earned from kills &amp; bounties
 * on Diamond Gear, Iron Armor, Golden Apples, Obsidian defense blocks, Wind Charges &amp; Fishing Rods!
 */
public final class PitShopMenu extends ChestMenu {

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
            new ShopOffer(10, "diamond_sword", "Diamond Sword", 150, Items.DIAMOND_SWORD, 1, "Unbreakable sharp Pit blade!", null),
            new ShopOffer(11, "diamond_chest", "Diamond Chestplate", 250, Items.DIAMOND_CHESTPLATE, 1, "Unbreakable Diamond Chestplate!", EquipmentSlot.CHEST),
            new ShopOffer(12, "diamond_legs", "Diamond Leggings", 220, Items.DIAMOND_LEGGINGS, 1, "Unbreakable Diamond Leggings!", EquipmentSlot.LEGS),
            new ShopOffer(13, "diamond_boots", "Diamond Boots", 150, Items.DIAMOND_BOOTS, 1, "Unbreakable Diamond Boots!", EquipmentSlot.FEET),
            new ShopOffer(14, "diamond_helm", "Diamond Helmet", 160, Items.DIAMOND_HELMET, 1, "Unbreakable Diamond Helmet!", EquipmentSlot.HEAD),
            new ShopOffer(15, "gapple", "Golden Apple ×2", 40, Items.GOLDEN_APPLE, 2, "Quick combat healing!", null),
            new ShopOffer(16, "obsidian", "Obsidian ×8", 40, Items.OBSIDIAN, 8, "Temporary Pit defense blocks (60s)!", null),
            new ShopOffer(20, "iron_set", "Full Iron Armor", 80, Items.IRON_CHESTPLATE, 1, "Full Unbreakable Iron Armor set!", null),
            new ShopOffer(21, "arrows", "Arrows ×32", 30, Items.ARROW, 32, "Restock bow ammo!", null),
            new ShopOffer(22, "wind_charges", "Wind Charge ×8", 60, Items.WIND_CHARGE, 8, "Launch foes into Lava Ravines!", null),
            new ShopOffer(23, "fishing_rod", "Combo Fishing Rod", 50, Items.FISHING_ROD, 1, "Unbreakable PvP combo rod!", null),
            new ShopOffer(24, "golden_head", "Golden Head ×1", 75, Items.PLAYER_HEAD, 1, "Instant Regen II + Absorption II + Speed I!", null)
    );

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final PitGame game;

    private PitShopMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, PitGame game) {
        super(MenuType.GENERIC_9x3, syncId, playerInv, container, 3);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, PitGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new PitShopMenu(syncId, inv, new SimpleContainer(27), player, game),
                Component.literal("⚔ The Pit Shop • " + game.getGold(player.getUUID()) + "g ⚔")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < 27; i++) {
            container.setItem(i, filler.copy());
        }

        int balance = game.getGold(viewer.getUUID());
        ItemStack goldBadge = new ItemStack(Items.GOLD_INGOT);
        goldBadge.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Your Gold: " + balance + "g")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        goldBadge.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Earn Gold from kills (+25g) & claiming Bounties!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(4, goldBadge);

        for (ShopOffer offer : OFFERS) {
            boolean canAfford = balance >= offer.goldCost();
            ItemStack icon = new ItemStack(offer.icon(), offer.count());
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(offer.name())
                    .withStyle(s -> s.withItalic(false).withColor(canAfford ? ChatFormatting.AQUA : ChatFormatting.RED).withBold(true)));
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
        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) return;
        if (slotId < 27) {
            for (ShopOffer offer : OFFERS) {
                if (offer.slot() == slotId) {
                    purchase(offer);
                    populate();
                    return;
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
