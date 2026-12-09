package io.github.landrcy.finlandia.bedwars;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Custom 54-slot Hypixel-style Item Shop GUI opened when right-clicking the Item Shop Villager.
 * <p>
 * Features 8 category tabs along row 0, a lime active-tab indicator along row 1, hover prices in
 * Iron/Gold/Emeralds, and click-to-buy without ever opening the vanilla villager trade screen.
 */
public final class BedWarsShopMenu extends ChestMenu {

    private static final int[] ITEM_SLOTS = {
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43,
            46, 47, 48, 49, 50, 51, 52
    };

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final BedWarsSession session;
    private final BedWarsPlayerState playerState;
    private final BedWarsTeamState teamState;

    private BedWarsShopCatalog.ShopTab activeTab = BedWarsShopCatalog.ShopTab.QUICK_BUY;
    private final Map<Integer, BedWarsShopCatalog.ShopOffer> slotOffers = new HashMap<>();

    private BedWarsShopMenu(
            int containerId,
            Inventory playerInventory,
            SimpleContainer container,
            ServerPlayer viewer,
            BedWarsSession session,
            BedWarsPlayerState playerState,
            BedWarsTeamState teamState
    ) {
        super(MenuType.GENERIC_9x6, containerId, playerInventory, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.session = session;
        this.playerState = playerState;
        this.teamState = teamState;
        populate();
    }

    public static void open(
            ServerPlayer player,
            BedWarsSession session,
            BedWarsPlayerState playerState,
            BedWarsTeamState teamState
    ) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new BedWarsShopMenu(syncId, inv, new SimpleContainer(54), player, session, playerState, teamState),
                Component.literal("Item Shop").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        slotOffers.clear();

        // Row 0: Category tabs (slots 0..8, including ★ Special in slot 8!)
        BedWarsShopCatalog.ShopTab[] tabs = BedWarsShopCatalog.ShopTab.values();
        for (int i = 0; i < tabs.length && i < 9; i++) {
            BedWarsShopCatalog.ShopTab tab = tabs[i];
            boolean selected = tab == activeTab;
            boolean isSpecial = tab == BedWarsShopCatalog.ShopTab.SPECIAL;
            ItemStack icon = new ItemStack(tab.getIcon());
            if (isSpecial) {
                icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            ChatFormatting tabColor = selected
                    ? ChatFormatting.GREEN
                    : (isSpecial ? ChatFormatting.GOLD : ChatFormatting.AQUA);
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(isSpecial ? "★ " + tab.getTitle() : tab.getTitle())
                    .withStyle(style -> style.withItalic(false)
                            .withColor(tabColor)
                            .withBold(selected || isSpecial)));
            icon.set(DataComponents.LORE, new ItemLore(isSpecial
                    ? List.of(
                            Component.literal("Custom Finlandia items not in Hypixel!")
                                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)),
                            Component.literal(selected ? "Currently viewing" : "Click to view!")
                                    .withStyle(style -> style.withItalic(false)
                                            .withColor(selected ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
                    )
                    : List.of(
                            Component.literal(selected ? "Currently viewing" : "Click to view!")
                                    .withStyle(style -> style.withItalic(false)
                                            .withColor(selected ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
                    )));
            container.setItem(i, icon);

            // Row 1 divider directly beneath each tab
            ItemStack pane = new ItemStack(selected
                    ? Items.STAINED_GLASS_PANE.lime()
                    : (isSpecial ? Items.STAINED_GLASS_PANE.purple() : Items.STAINED_GLASS_PANE.gray()));
            pane.set(DataComponents.CUSTOM_NAME, Component.literal(selected ? "▼ " + tab.getTitle() : " ")
                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GREEN)));
            container.setItem(9 + i, pane);
        }

        // Populate current tab items (Netherite Armor unlocks after Diamond Armor; Netherite Sword unlocks with Diamond Sword!)
        List<BedWarsShopCatalog.ShopOffer> offers = new ArrayList<>(BedWarsShopCatalog.getOffersForTab(activeTab));
        if (activeTab == BedWarsShopCatalog.ShopTab.ARMOR
                && playerState.getArmorTier() >= BedWarsPlayerState.ARMOR_DIAMOND) {
            offers.add(BedWarsShopCatalog.NETHERITE_ARMOR);
        }
        if (activeTab == BedWarsShopCatalog.ShopTab.MELEE
                && (hasItemInInventory(Items.DIAMOND_SWORD) || hasItemInInventory(Items.NETHERITE_SWORD))) {
            offers.add(BedWarsShopCatalog.NETHERITE_SWORD);
        }
        for (int i = 0; i < offers.size() && i < ITEM_SLOTS.length; i++) {
            int slot = ITEM_SLOTS[i];
            BedWarsShopCatalog.ShopOffer offer = offers.get(i);
            slotOffers.put(slot, offer);
            container.setItem(slot, buildDisplayIcon(offer));
        }

        broadcastChanges();
    }

    private ItemStack buildDisplayIcon(BedWarsShopCatalog.ShopOffer offer) {
        Item displayItem = offer.icon();
        String title = offer.name();
        BedWarsShopCatalog.Currency currency = offer.currency();
        int cost = offer.cost();
        int count = offer.amount();
        boolean alreadyOwned = false;
        boolean maxed = false;
        List<BedWarsShopCatalog.CostEntry> effectiveCosts = offer.costs();

        BedWarsTeamColor team = playerState.getTeam();
        switch (offer.special()) {
            case TEAM_WOOL -> displayItem = team.getWoolBlock().asItem();
            case TEAM_TERRACOTTA -> displayItem = team.getTerracottaBlock().asItem();
            case TEAM_GLASS -> displayItem = team.getGlassBlock().asItem();
            case NETHERITE_SWORD -> alreadyOwned = hasItemInInventory(Items.NETHERITE_SWORD) && !hasItemInInventory(Items.DIAMOND_SWORD);
            case ARMOR_CHAIN -> alreadyOwned = playerState.getArmorTier() >= BedWarsPlayerState.ARMOR_CHAINMAIL;
            case ARMOR_IRON -> alreadyOwned = playerState.getArmorTier() >= BedWarsPlayerState.ARMOR_IRON;
            case ARMOR_DIAMOND -> alreadyOwned = playerState.getArmorTier() >= BedWarsPlayerState.ARMOR_DIAMOND;
            case ARMOR_NETHERITE -> alreadyOwned = playerState.getArmorTier() >= BedWarsPlayerState.ARMOR_NETHERITE;
            case PERMANENT_SHEARS -> alreadyOwned = playerState.hasPermanentShears();
            case MASTER_TOOL -> alreadyOwned = playerState.hasMasterTool();
            case UPGRADE_PICKAXE -> {
                Optional<BedWarsShopCatalog.ToolTierSpec> next = BedWarsShopCatalog.nextPickaxeSpec(playerState.getPickaxeTier());
                if (next.isPresent()) {
                    displayItem = next.get().item();
                    title = next.get().name();
                    currency = next.get().currency();
                    cost = next.get().cost();
                    effectiveCosts = next.get().costs();
                } else {
                    displayItem = Items.NETHERITE_PICKAXE;
                    title = "Netherite Pickaxe (MAX)";
                    maxed = true;
                }
            }
            case UPGRADE_AXE -> {
                Optional<BedWarsShopCatalog.ToolTierSpec> next = BedWarsShopCatalog.nextAxeSpec(playerState.getAxeTier());
                if (next.isPresent()) {
                    displayItem = next.get().item();
                    title = next.get().name();
                    currency = next.get().currency();
                    cost = next.get().cost();
                    effectiveCosts = next.get().costs();
                } else {
                    displayItem = Items.NETHERITE_AXE;
                    title = "Netherite Axe (MAX)";
                    maxed = true;
                }
            }
            default -> {}
        }

        ItemStack stack = switch (offer.special()) {
            case POTION_SPEED, POTION_JUMP, POTION_INVIS, POTION_STRENGTH -> BedWarsShopCatalog.createPotionStack(offer.special());
            case KNOCKBACK_STICK -> BedWarsShopCatalog.createKnockbackStickPreview(1);
            case KNOCKBACK_STICK_2 -> BedWarsShopCatalog.createKnockbackStickPreview(2);
            case LUNGE_SPEAR -> {
                ItemStack preview = new ItemStack(displayItem, 1);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                preview.set(DataComponents.MAX_DAMAGE, 3);
                yield preview;
            }
            case FIRE_BLAZE_ROD -> {
                ItemStack preview = new ItemStack(displayItem, 1);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case MACE -> {
                ItemStack preview = new ItemStack(displayItem, 1);
                preview.set(DataComponents.MAX_DAMAGE, 1);
                yield preview;
            }
            case TRIDENT_LOYALTY -> {
                ItemStack preview = new ItemStack(displayItem, 1);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case LIGHTNING_ARROW -> {
                ItemStack preview = new ItemStack(displayItem, Math.max(1, count));
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case SONIC_BOOM -> BedWarsShopCatalog.createSonicBoomPreview();
            case PLAYER_FINDER -> BedWarsShopCatalog.createPlayerFinderPreview();
            case VOID_TOTEM -> BedWarsShopCatalog.createVoidTotemPreview();
            case FROZEN_FIREBALL -> BedWarsShopCatalog.createFrozenFireballPreview();
            case RIDE_PEARL -> BedWarsShopCatalog.createRidePearlPreview();
            case MASTER_TOOL -> BedWarsShopCatalog.createMasterToolPreview();
            case ELECTRIC_FENCE -> BedWarsShopCatalog.createElectricFences(Math.max(1, count));
            case BRAMBLE_BRICK -> BedWarsShopCatalog.createBrambleBricks(Math.max(1, count));
            case AEGIS_BLOCK -> BedWarsShopCatalog.createAegisBlocks(Math.max(1, count));
            case BOUNCY_BALL -> BedWarsShopCatalog.createBouncyBallPreview(Math.max(1, count));
            case BOUNCY_BRIDGE_EGG -> BedWarsShopCatalog.createBouncyBridgeEggPreview();
            case NETHERITE_SWORD -> {
                ItemStack preview = new ItemStack(Items.NETHERITE_SWORD, 1);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case ARMOR_NETHERITE -> {
                ItemStack preview = new ItemStack(Items.NETHERITE_BOOTS, 1);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case BRIDGE_EGG, POPUP_TOWER, BEDBUG, DREAM_DEFENDER, MAGIC_MILK, TURRET -> {
                ItemStack preview = new ItemStack(displayItem, Math.max(1, count));
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case SLAP_FISH -> {
                ItemStack preview = new ItemStack(displayItem, 1);
                preview.set(DataComponents.MAX_STACK_SIZE, 1);
                preview.set(DataComponents.MAX_DAMAGE, 7);
                preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                yield preview;
            }
            case UPGRADE_PICKAXE -> {
                ItemStack preview = new ItemStack(displayItem, Math.max(1, count));
                if (displayItem == Items.NETHERITE_PICKAXE) {
                    preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                }
                yield preview;
            }
            case UPGRADE_AXE -> {
                ItemStack preview = new ItemStack(displayItem, Math.max(1, count));
                BedWarsShopCatalog.applyAxeDamageReduction(preview);
                if (displayItem == Items.NETHERITE_AXE) {
                    preview.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                }
                yield preview;
            }
            default -> new ItemStack(displayItem, Math.max(1, count));
        };

        Optional<BedWarsShopCatalog.CostEntry> missingCost = Optional.empty();
        for (BedWarsShopCatalog.CostEntry entry : effectiveCosts) {
            if (entry.countIn(viewer) < entry.amount()) {
                missingCost = Optional.of(entry);
                break;
            }
        }
        boolean canAfford = !alreadyOwned && !maxed && missingCost.isEmpty();
        ChatFormatting nameColor = (alreadyOwned || maxed)
                ? ChatFormatting.GREEN
                : (canAfford ? ChatFormatting.GREEN : ChatFormatting.RED);

        stack.set(DataComponents.CUSTOM_NAME, Component.literal(title)
                .withStyle(style -> style.withItalic(false).withColor(nameColor)));

        List<Component> lore = new ArrayList<>();
        if (!maxed) {
            lore.add(BedWarsShopCatalog.formatCostsLine(effectiveCosts)
                    .copy().withStyle(style -> style.withItalic(false)));
        }
        lore.add(Component.empty());
        for (String line : BedWarsShopCatalog.wrapDescription(offer.description(), 34)) {
            lore.add(Component.literal(line)
                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        lore.add(Component.empty());

        if (maxed) {
            lore.add(Component.literal("MAX TIER UNLOCKED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else if (alreadyOwned) {
            lore.add(Component.literal("UNLOCKED").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        } else if (canAfford) {
            lore.add(Component.literal("Click to purchase!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)));
        } else if (missingCost.isPresent()) {
            var m = missingCost.get();
            int have = m.countIn(viewer);
            lore.add(Component.literal("Need " + m.formatDisplay() + " (" + have + "/" + m.amount() + ")!")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
        } else {
            int have = currency.countIn(viewer);
            lore.add(Component.literal("You don't have enough " + currency.getDisplayName() + "! (" + have + "/" + cost + ")")
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
        }

        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (!alreadyOwned && !maxed) {
            BedWarsShopCatalog.tagShopCostBadge(stack, effectiveCosts);
        }
        return stack;
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) {
            return;
        }
        if (slotId < 54) {
            // Top tab bar (0..7)
            if (slotId < BedWarsShopCatalog.ShopTab.values().length) {
                activeTab = BedWarsShopCatalog.ShopTab.values()[slotId];
                SoundHelper.play(viewer, SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                populate();
                return;
            }
            BedWarsShopCatalog.ShopOffer offer = slotOffers.get(slotId);
            if (offer != null) {
                attemptPurchase(offer);
                populate();
            }
            return;
        }
        // Prevent shift-clicking player items into the shop chest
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
        return session.isActive()
                && session.isParticipant(player.getUUID())
                && !session.isGhost(player.getUUID());
    }

    private void attemptPurchase(BedWarsShopCatalog.ShopOffer offer) {
        BedWarsTeamColor team = playerState.getTeam();

        // Handle permanent/tiered special purchases first
        switch (offer.special()) {
            case ARMOR_CHAIN -> {
                purchaseArmorTier(BedWarsPlayerState.ARMOR_CHAINMAIL, offer.name(), offer.currency(), offer.cost());
                return;
            }
            case ARMOR_IRON -> {
                purchaseArmorTier(BedWarsPlayerState.ARMOR_IRON, offer.name(), offer.currency(), offer.cost());
                return;
            }
            case ARMOR_DIAMOND -> {
                purchaseArmorTier(BedWarsPlayerState.ARMOR_DIAMOND, offer);
                return;
            }
            case ARMOR_NETHERITE -> {
                if (playerState.getArmorTier() < BedWarsPlayerState.ARMOR_DIAMOND) {
                    failPurchase("You must unlock Diamond Armor first!");
                    return;
                }
                purchaseArmorTier(BedWarsPlayerState.ARMOR_NETHERITE, offer);
                return;
            }
            case PERMANENT_SHEARS -> {
                if (playerState.hasPermanentShears()) {
                    failPurchase("You already unlocked Permanent Shears!");
                    return;
                }
                if (!offer.currency().consume(viewer, offer.cost())) {
                    failNotEnough(offer.currency(), offer.cost());
                    return;
                }
                playerState.setPermanentShears(true);
                ItemStack shears = new ItemStack(Items.SHEARS);
                shears.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                giveOrDrop(shears);
                succeedPurchase(offer.name());
                return;
            }
            case MASTER_TOOL -> {
                if (playerState.hasMasterTool()) {
                    failPurchase("You already unlocked the Master Tool!");
                    return;
                }
                if (!offer.currency().consume(viewer, offer.cost())) {
                    failNotEnough(offer.currency(), offer.cost());
                    return;
                }
                playerState.setMasterTool(true);
                giveOrDrop(BedWarsShopCatalog.createMasterTool());
                succeedPurchase(offer.name());
                return;
            }
            case NETHERITE_SWORD -> {
                if (!hasItemInInventory(Items.DIAMOND_SWORD)) {
                    if (hasItemInInventory(Items.NETHERITE_SWORD)) {
                        failPurchase("You already upgraded to a Netherite Sword!");
                    } else {
                        failPurchase("You must buy a Diamond Sword first!");
                    }
                    return;
                }
                if (!offer.consumeCost(viewer)) {
                    offer.firstMissingCost(viewer).ifPresentOrElse(missing -> {
                        int needMore = Math.max(1, missing.amount() - missing.countIn(viewer));
                        failPurchase("You need " + needMore + " more " + missing.label() + "!");
                    }, () -> failNotEnough(offer.currency(), offer.cost()));
                    return;
                }
                removeWoodenSword();
                ItemStack sword = new ItemStack(Items.NETHERITE_SWORD, 1);
                sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                if (teamState.getSharpnessLevel() > 0) {
                    BedWarsShopCatalog.tryEnchant(viewer, sword, Enchantments.SHARPNESS, teamState.getSharpnessLevel());
                }
                replaceDiamondSwordOrGive(sword);
                succeedPurchase(offer.name());
                return;
            }
            case UPGRADE_PICKAXE -> {
                Optional<BedWarsShopCatalog.ToolTierSpec> nextOpt = BedWarsShopCatalog.nextPickaxeSpec(playerState.getPickaxeTier());
                if (nextOpt.isEmpty()) {
                    failPurchase("Your pickaxe is already at max tier!");
                    return;
                }
                BedWarsShopCatalog.ToolTierSpec spec = nextOpt.get();
                if (!spec.consumeCost(viewer)) {
                    spec.firstMissingCost(viewer).ifPresentOrElse(missing -> {
                        int needMore = Math.max(1, missing.amount() - missing.countIn(viewer));
                        failPurchase("You need " + needMore + " more " + missing.label() + "!");
                    }, () -> failNotEnough(spec.currency(), spec.cost()));
                    return;
                }
                playerState.setPickaxeTier(playerState.getPickaxeTier() + 1);
                session.syncPlayerTools(viewer, playerState);
                succeedPurchase(spec.name());
                return;
            }
            case UPGRADE_AXE -> {
                Optional<BedWarsShopCatalog.ToolTierSpec> nextOpt = BedWarsShopCatalog.nextAxeSpec(playerState.getAxeTier());
                if (nextOpt.isEmpty()) {
                    failPurchase("Your axe is already at max tier!");
                    return;
                }
                BedWarsShopCatalog.ToolTierSpec spec = nextOpt.get();
                if (!spec.consumeCost(viewer)) {
                    spec.firstMissingCost(viewer).ifPresentOrElse(missing -> {
                        int needMore = Math.max(1, missing.amount() - missing.countIn(viewer));
                        failPurchase("You need " + needMore + " more " + missing.label() + "!");
                    }, () -> failNotEnough(spec.currency(), spec.cost()));
                    return;
                }
                playerState.setAxeTier(playerState.getAxeTier() + 1);
                session.syncPlayerTools(viewer, playerState);
                succeedPurchase(spec.name());
                return;
            }
            default -> {}
        }

        // Standard consumable / weapon / block purchases (supports multi-ingredient recipes!)
        if (!offer.consumeCost(viewer)) {
            offer.firstMissingCost(viewer).ifPresentOrElse(missing -> {
                int needMore = Math.max(1, missing.amount() - missing.countIn(viewer));
                failPurchase("You need " + needMore + " more " + missing.label() + "!");
            }, () -> failNotEnough(offer.currency(), offer.cost()));
            return;
        }

        ItemStack purchased = switch (offer.special()) {
            case TEAM_WOOL -> new ItemStack(team.getWoolBlock().asItem(), offer.amount());
            case TEAM_TERRACOTTA -> new ItemStack(team.getTerracottaBlock().asItem(), offer.amount());
            case TEAM_GLASS -> new ItemStack(team.getGlassBlock().asItem(), offer.amount());
            case SWORD -> {
                removeWoodenSword();
                ItemStack sword = new ItemStack(offer.icon(), 1);
                sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                if (teamState.getSharpnessLevel() > 0) {
                    BedWarsShopCatalog.tryEnchant(viewer, sword, Enchantments.SHARPNESS, teamState.getSharpnessLevel());
                }
                yield sword;
            }
            case KNOCKBACK_STICK -> BedWarsShopCatalog.createKnockbackStick(viewer, 1);
            case KNOCKBACK_STICK_2 -> BedWarsShopCatalog.createKnockbackStick(viewer, 2);
            case BOW_POWER -> {
                ItemStack bow = new ItemStack(Items.BOW, 1);
                bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                BedWarsShopCatalog.tryEnchant(viewer, bow, Enchantments.POWER, 1);
                yield bow;
            }
            case BOW_PUNCH -> {
                ItemStack bow = new ItemStack(Items.BOW, 1);
                bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                BedWarsShopCatalog.tryEnchant(viewer, bow, Enchantments.POWER, 1);
                BedWarsShopCatalog.tryEnchant(viewer, bow, Enchantments.PUNCH, 1);
                yield bow;
            }
            case POTION_SPEED, POTION_JUMP, POTION_INVIS, POTION_STRENGTH -> {
                ItemStack pot = BedWarsShopCatalog.createPotionStack(offer.special());
                boolean berserk = offer.special() == BedWarsShopCatalog.SpecialKind.POTION_STRENGTH;
                pot.set(DataComponents.CUSTOM_NAME, Component.literal(offer.name())
                        .withStyle(s -> s.withItalic(false)
                                .withBold(berserk)
                                .withColor(berserk ? ChatFormatting.RED : ChatFormatting.AQUA)));
                yield pot;
            }
            case FIREBALL -> {
                ItemStack fb = new ItemStack(Items.FIRE_CHARGE, 1);
                fb.set(DataComponents.CUSTOM_NAME, Component.literal("Fireball")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
                yield fb;
            }
            case BRIDGE_EGG -> BedWarsShopCatalog.createBridgeEgg();
            case POPUP_TOWER -> BedWarsShopCatalog.createPopUpTower();
            case BEDBUG -> BedWarsShopCatalog.createBedbug();
            case DREAM_DEFENDER -> BedWarsShopCatalog.createDreamDefender();
            case MAGIC_MILK -> BedWarsShopCatalog.createMagicMilk();
            case SPONGE -> BedWarsShopCatalog.createSponges(offer.amount());
            case LUNGE_SPEAR -> BedWarsShopCatalog.createLungeSpear(viewer);
            case FIRE_BLAZE_ROD -> BedWarsShopCatalog.createFireBlazeRod(viewer);
            case MACE -> BedWarsShopCatalog.createMace();
            case TRIDENT_LOYALTY -> BedWarsShopCatalog.createLoyaltyTrident(viewer);
            case LIGHTNING_ARROW -> BedWarsShopCatalog.createLightningArrows(offer.amount());
            case DECAY_GRATE -> BedWarsShopCatalog.createDecayGrates(offer.amount());
            case SONIC_BOOM -> BedWarsShopCatalog.createSonicBoom();
            case SLAP_FISH -> BedWarsShopCatalog.createSlapFish(viewer);
            case PLAYER_FINDER -> BedWarsShopCatalog.createPlayerFinder();
            case VOID_TOTEM -> BedWarsShopCatalog.createVoidTotem();
            case FROZEN_FIREBALL -> BedWarsShopCatalog.createFrozenFireball();
            case TURRET -> BedWarsShopCatalog.createTurret();
            case RIDE_PEARL -> BedWarsShopCatalog.createRidePearl();
            case ELECTRIC_FENCE -> BedWarsShopCatalog.createElectricFences(offer.amount());
            case BRAMBLE_BRICK -> BedWarsShopCatalog.createBrambleBricks(offer.amount());
            case AEGIS_BLOCK -> BedWarsShopCatalog.createAegisBlocks(offer.amount());
            case BOUNCY_BALL -> BedWarsShopCatalog.createBouncyBall(offer.amount());
            case BOUNCY_BRIDGE_EGG -> BedWarsShopCatalog.createBouncyBridgeEgg(offer.amount());
            default -> {
                ItemStack item = new ItemStack(offer.icon(), offer.amount());
                if (item.is(Items.BOW)) {
                    item.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                }
                yield item;
            }
        };

        giveOrDrop(purchased);
        succeedPurchase(offer.name());
    }

    private void purchaseArmorTier(int targetTier, BedWarsShopCatalog.ShopOffer offer) {
        if (playerState.getArmorTier() >= targetTier) {
            failPurchase("You already have this armor tier or better!");
            return;
        }
        if (!offer.consumeCost(viewer)) {
            offer.firstMissingCost(viewer).ifPresentOrElse(missing -> {
                int needMore = Math.max(1, missing.amount() - missing.countIn(viewer));
                failPurchase("You need " + needMore + " more " + missing.label() + "!");
            }, () -> failNotEnough(offer.currency(), offer.cost()));
            return;
        }
        playerState.setArmorTier(targetTier);
        session.equipTeamArmor(viewer, playerState, teamState);
        succeedPurchase(offer.name());
    }

    private void purchaseArmorTier(int targetTier, String name, BedWarsShopCatalog.Currency currency, int cost) {
        if (playerState.getArmorTier() >= targetTier) {
            failPurchase("You already have this armor tier or better!");
            return;
        }
        if (!currency.consume(viewer, cost)) {
            failNotEnough(currency, cost);
            return;
        }
        playerState.setArmorTier(targetTier);
        session.equipTeamArmor(viewer, playerState, teamState);
        succeedPurchase(name);
    }

    private boolean hasItemInInventory(Item item) {
        Inventory inv = viewer.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private void replaceDiamondSwordOrGive(ItemStack netheriteSword) {
        Inventory inv = viewer.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(Items.DIAMOND_SWORD)) {
                inv.setItem(i, netheriteSword);
                return;
            }
        }
        giveOrDrop(netheriteSword);
    }

    private void removeWoodenSword() {
        Inventory inv = viewer.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(Items.WOODEN_SWORD)) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private void giveOrDrop(ItemStack stack) {
        if (!viewer.getInventory().add(stack)) {
            viewer.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
                    viewer.level(), viewer.getX(), viewer.getY() + 0.5, viewer.getZ(), stack));
        }
    }

    private void succeedPurchase(String itemName) {
        SoundHelper.play(viewer, SoundEvents.NOTE_BLOCK_PLING, 0.9f, 2.0f);
        viewer.sendSystemMessage(Component.literal("You purchased ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(itemName).withStyle(ChatFormatting.GOLD)));
    }

    private void failNotEnough(BedWarsShopCatalog.Currency currency, int cost) {
        int needed = Math.max(1, cost - currency.countIn(viewer));
        failPurchase("You don't have enough " + currency.getDisplayName() + "! Need " + needed + " more!");
    }

    private void failPurchase(String reason) {
        SoundHelper.play(viewer, SoundEvents.VILLAGER_NO, 0.9f, 1.0f);
        viewer.sendSystemMessage(Component.literal(reason).withStyle(ChatFormatting.RED));
    }
}
