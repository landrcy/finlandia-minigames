package io.github.landrcy.finlandia.pit;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * 45-slot <b>The Pit Perks</b> GUI where players unlock 14 permanent combat perks with Gold
 * and toggle up to {@link PitPerk#MAX_ACTIVE_PERKS} (3) active perks simultaneously!
 */
public final class PitPerksMenu extends ChestMenu {

    public static final int CONTAINER_SIZE = 45;
    private static final int SHOP_SHORTCUT_SLOT = 39;
    private static final int UPGRADES_SHORTCUT_SLOT = 41;
    private static final int[] PERK_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25
    };

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final PitGame game;

    private PitPerksMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, PitGame game) {
        super(MenuType.GENERIC_9x5, syncId, playerInv, container, 5);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, PitGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new PitPerksMenu(syncId, inv, new SimpleContainer(CONTAINER_SIZE), player, game),
                Component.literal("✦ The Pit Perks (Max " + PitPerk.MAX_ACTIVE_PERKS + " Active) ✦")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        ItemStack filler = new ItemStack(Items.STAINED_GLASS_PANE.black());
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(" ").withStyle(s -> s.withItalic(false)));
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            container.setItem(i, filler.copy());
        }

        int balance = game.getGold(viewer.getUUID());
        int activeCount = game.getActivePerks(viewer.getUUID()).size();

        ItemStack info = new ItemStack(Items.NETHER_STAR);
        info.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Active Perks: " + activeCount + "/" + PitPerk.MAX_ACTIVE_PERKS + " • Gold: " + balance + "g")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        info.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Unlock perks permanently with Gold & equip up to 3!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(4, info);

        PitPerk[] perks = PitPerk.values();
        for (int i = 0; i < Math.min(perks.length, PERK_SLOTS.length); i++) {
            PitPerk perk = perks[i];
            boolean unlocked = game.hasUnlockedPerk(viewer.getUUID(), perk);
            boolean active = game.hasActivePerk(viewer.getUUID(), perk);

            ItemStack icon = new ItemStack(perk.getIcon());
            ChatFormatting titleColor = active ? ChatFormatting.GREEN : (unlocked ? ChatFormatting.AQUA : ChatFormatting.YELLOW);
            icon.set(DataComponents.CUSTOM_NAME, Component.literal((active ? "✔ " : "") + perk.getDisplayName())
                    .withStyle(s -> s.withItalic(false).withColor(titleColor).withBold(true)));
            if (active) {
                icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(perk.getDescription()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
            lore.add(Component.empty());
            if (!unlocked) {
                lore.add(Component.literal("Unlock Cost: ").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                        .append(Component.literal(perk.getGoldCost() + " Gold").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true))));
                lore.add(Component.literal(balance >= perk.getGoldCost() ? "Click to UNLOCK & EQUIP!" : "Not enough Gold!")
                        .withStyle(s -> s.withItalic(false).withColor(balance >= perk.getGoldCost() ? ChatFormatting.GREEN : ChatFormatting.RED)));
            } else if (active) {
                lore.add(Component.literal("✔ EQUIPPED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
                lore.add(Component.literal("Click to unequip").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
            } else {
                lore.add(Component.literal("Unlocked — Click to EQUIP!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            }
            icon.set(DataComponents.LORE, new ItemLore(lore));
            container.setItem(PERK_SLOTS[i], icon);
        }

        ItemStack shopBtn = new ItemStack(Items.GOLD_INGOT);
        shopBtn.set(DataComponents.CUSTOM_NAME, Component.literal("⚔ Open Pit Shop")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        shopBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Browse items, weapons, brews & utilities.")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(SHOP_SHORTCUT_SLOT, shopBtn);

        ItemStack upgradesBtn = new ItemStack(Items.NETHERITE_CHESTPLATE);
        upgradesBtn.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        upgradesBtn.set(DataComponents.CUSTOM_NAME, Component.literal("⬆ Gear Upgrades")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)));
        upgradesBtn.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Permanently upgrade Sword, Axe, Bow & Armor to Netherite!")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        container.setItem(UPGRADES_SHORTCUT_SLOT, upgradesBtn);

        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) return;
        if (slotId < CONTAINER_SIZE) {
            if (slotId == SHOP_SHORTCUT_SLOT) {
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.15f);
                game.openShop(viewer);
                return;
            }
            if (slotId == UPGRADES_SHORTCUT_SLOT) {
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.15f);
                game.openUpgrades(viewer);
                return;
            }
            PitPerk[] perks = PitPerk.values();
            for (int i = 0; i < Math.min(perks.length, PERK_SLOTS.length); i++) {
                if (PERK_SLOTS[i] == slotId) {
                    boolean ok = game.toggleOrUnlockPerk(viewer, perks[i]);
                    SoundHelper.play(viewer, ok ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO, 0.9f, ok ? 1.3f : 1.0f);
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

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
