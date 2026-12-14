package io.github.landrcy.finlandia.testing;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.gungame.FinlandiaItems;
import io.github.landrcy.finlandia.swing.SwingEngine;
import io.github.landrcy.finlandia.tntfall.TntFallItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 54-slot <b>All-Games Testing Armory</b> GUI inside {@link TestingGroundsGame}:
 * lets players grab ANY custom firearm, blade, elastic Swing tool, Bed Wars defense/special,
 * TNT Fall explosive, or ROUNDS/Pit item with one click — plus warp between wings, spawn dummies,
 * and reset shattered glass / exploded walls instantly!
 */
public final class TestingGroundsMenu extends ChestMenu {

    private final SimpleContainer container;
    private final ServerPlayer viewer;
    private final TestingGroundsGame game;
    private final Map<Integer, Consumer<ServerPlayer>> actions = new HashMap<>();

    private TestingGroundsMenu(int syncId, Inventory playerInv, SimpleContainer container, ServerPlayer viewer, TestingGroundsGame game) {
        super(MenuType.GENERIC_9x6, syncId, playerInv, container, 6);
        this.container = container;
        this.viewer = viewer;
        this.game = game;
        populate();
    }

    public static void open(ServerPlayer player, TestingGroundsGame game) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new TestingGroundsMenu(syncId, inv, new SimpleContainer(54), player, game),
                Component.literal("★ All-Games Testing Armory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
        ));
    }

    private void populate() {
        container.clearContent();
        actions.clear();

        // --- ROW 0 (0..8): Gun Game Firearms & Blades (9 items; 10th Greatsword in slot 9!) ---
        List<Item> ladder = FinlandiaItems.getFullArsenalLadder();
        for (int i = 0; i < ladder.size() && i < 10; i++) {
            Item weaponItem = ladder.get(i);
            ItemStack preview = FinlandiaItems.createWeaponStack(weaponItem);
            addGive(i, preview, p -> giveItem(p, FinlandiaItems.createWeaponStack(weaponItem)));
        }

        // --- ROW 1 (10..17): Swing Elastic Kit & Quick Loadouts ---
        addButton(10, Items.SLIME_BALL, "Load Full Swing Elastic Kit (Slots 1-7)", ChatFormatting.AQUA,
                List.of("Equips Elastic Swing Hands, Stretch Punch, Giant Fists,", "Balloon Torso, Giraffe Neck, Tiny Mode & Reset!"),
                p -> {
                    SwingEngine.giveSwingHotbar(p);
                    TestingGroundsGame.ensureUtilitySlots(p);
                    SoundHelper.play(p, SoundEvents.SLIME_JUMP, 0.9f, 1.3f);
                    p.sendSystemMessage(Component.literal("[Testing] Loaded full 7-slot Swing Elastic Kit! Hold V/C for Stilt Legs!").withStyle(ChatFormatting.AQUA));
                });
        addButton(11, Items.WIND_CHARGE, "Wind Charges (x32)", ChatFormatting.WHITE,
                List.of("ROUNDS / Bed Wars / Pit aerial launches!"),
                p -> giveItem(p, new ItemStack(Items.WIND_CHARGE, 32)));
        addButton(12, Items.MACE, "Mace (Heavy Smash)", ChatFormatting.GOLD,
                List.of("Test aerial Mace slams on Combat Ring dummies!"),
                p -> giveItem(p, BedWarsShopCatalog.createMace()));
        addButton(13, Items.GOLDEN_APPLE, "Golden Apples (x16)", ChatFormatting.YELLOW,
                List.of("Classic PvP healing apples"),
                p -> giveItem(p, new ItemStack(Items.GOLDEN_APPLE, 16)));
        addButton(14, Items.NETHERITE_CHESTPLATE, "Equip Full Netherite Armor", ChatFormatting.DARK_PURPLE,
                List.of("Instant Netherite Helmet, Chestplate, Leggings & Boots!"),
                p -> {
                    p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                    p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                    p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                    p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
                    SoundHelper.play(p, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0.9f, 1.0f);
                });
        addButton(15, Items.ELYTRA, "Elytra + Fireworks (x32)", ChatFormatting.AQUA,
                List.of("Soar over the entire Testing Grounds!"),
                p -> {
                    p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                    giveItem(p, new ItemStack(Items.FIREWORK_ROCKET, 32));
                });
        addButton(16, Items.BOW, "Bow + Arrows (x64) + Bouncy Balls", ChatFormatting.GREEN,
                List.of("Test Bouncy Ball bow-shots in the range!"),
                p -> {
                    giveItem(p, new ItemStack(Items.BOW));
                    giveItem(p, new ItemStack(Items.ARROW, 64));
                    giveItem(p, BedWarsShopCatalog.createBouncyBall(32));
                });
        addButton(17, Items.SHEARS, "Master Tool (All-In-One)", ChatFormatting.LIGHT_PURPLE,
                List.of("Bed Wars Rainbow Pickaxe/Axe/Shovel/Shears!"),
                p -> giveItem(p, BedWarsShopCatalog.createMasterTool()));

        // --- ROW 2 (18..26): Bed Wars Defense Blocks & Projectiles ---
        addGive(18, BedWarsShopCatalog.createElectricFences(16), p -> giveItem(p, BedWarsShopCatalog.createElectricFences(16)));
        addGive(19, BedWarsShopCatalog.createBrambleBricks(16), p -> giveItem(p, BedWarsShopCatalog.createBrambleBricks(16)));
        addGive(20, BedWarsShopCatalog.createAegisBlocks(16), p -> giveItem(p, BedWarsShopCatalog.createAegisBlocks(16)));
        addButton(21, Items.END_STONE, "End Stone (x64)", ChatFormatting.YELLOW,
                List.of("Test blast resistance against Fireballs & TNT"),
                p -> giveItem(p, new ItemStack(Items.END_STONE, 64)));
        addButton(22, Items.WOOL.red(), "Wool (x64) + Oak Planks (x64)", ChatFormatting.WHITE,
                List.of("Build custom defenses in the West Blast Pit"),
                p -> {
                    giveItem(p, new ItemStack(Items.WOOL.red(), 64));
                    giveItem(p, new ItemStack(Items.OAK_PLANKS, 64));
                });
        addButton(23, Items.FIRE_CHARGE, "Bed Wars Fireballs (x16)", ChatFormatting.RED,
                List.of("Right-click to hurl explosive Fireballs!"),
                p -> giveItem(p, TestingGroundsGame.createTestFireball(16)));
        addGive(24, BedWarsShopCatalog.createFrozenFireball(), p -> {
            ItemStack ff = BedWarsShopCatalog.createFrozenFireball();
            ff.setCount(8);
            giveItem(p, ff);
        });
        addGive(25, BedWarsShopCatalog.createBouncyBall(32), p -> giveItem(p, BedWarsShopCatalog.createBouncyBall(32)));
        addGive(26, BedWarsShopCatalog.createBouncyBridgeEgg(8), p -> giveItem(p, BedWarsShopCatalog.createBouncyBridgeEgg(8)));

        // --- ROW 3 (27..35): Bed Wars Specials ---
        addGive(27, BedWarsShopCatalog.createBridgeEgg(), p -> {
            ItemStack be = BedWarsShopCatalog.createBridgeEgg();
            be.setCount(8);
            giveItem(p, be);
        });
        addGive(28, BedWarsShopCatalog.createSonicBoom(), p -> {
            ItemStack sb = BedWarsShopCatalog.createSonicBoom();
            sb.setCount(8);
            giveItem(p, sb);
        });
        addGive(29, BedWarsShopCatalog.createVoidTotem(), p -> giveItem(p, BedWarsShopCatalog.createVoidTotem()));
        addGive(30, BedWarsShopCatalog.createRidePearl(), p -> {
            ItemStack rp = BedWarsShopCatalog.createRidePearl();
            rp.setCount(8);
            giveItem(p, rp);
        });
        addGive(31, BedWarsShopCatalog.createSlapFish(viewer), p -> giveItem(p, BedWarsShopCatalog.createSlapFish(p)));
        addGive(32, BedWarsShopCatalog.createKnockbackStick(viewer, 2), p -> giveItem(p, BedWarsShopCatalog.createKnockbackStick(p, 2)));
        addGive(33, BedWarsShopCatalog.createLungeSpear(viewer), p -> giveItem(p, BedWarsShopCatalog.createLungeSpear(p)));
        addGive(34, BedWarsShopCatalog.createFireBlazeRod(viewer), p -> giveItem(p, BedWarsShopCatalog.createFireBlazeRod(p)));
        addGive(35, BedWarsShopCatalog.createLoyaltyTrident(viewer), p -> giveItem(p, BedWarsShopCatalog.createLoyaltyTrident(p)));

        // --- ROW 4 (36..44): TNT Fall Explosives & Weapons ---
        addGive(36, TntFallItems.createTntSword(), p -> giveItem(p, TntFallItems.createTntSword()));
        addGive(37, TntFallItems.createExplosiveMace(), p -> giveItem(p, TntFallItems.createExplosiveMace()));
        addGive(38, TntFallItems.createAutoTnt(16), p -> giveItem(p, TntFallItems.createAutoTnt(16)));
        addGive(39, TntFallItems.createThrowableTnt(16), p -> giveItem(p, TntFallItems.createThrowableTnt(16)));
        addGive(40, TntFallItems.createClusterTnt(8), p -> giveItem(p, TntFallItems.createClusterTnt(8)));
        addGive(41, TntFallItems.createLaunchTnt(12), p -> giveItem(p, TntFallItems.createLaunchTnt(12)));
        addGive(42, TntFallItems.createTntBow(), p -> {
            giveItem(p, TntFallItems.createTntBow());
            giveItem(p, new ItemStack(Items.ARROW, 32));
        });
        addGive(43, TntFallItems.createBlackHoleTnt(4), p -> giveItem(p, TntFallItems.createBlackHoleTnt(4)));
        addGive(44, TntFallItems.createAirstrikeBeacon(4), p -> giveItem(p, TntFallItems.createAirstrikeBeacon(4)));

        // --- ROW 5 (45..53): Zone Teleports, Dummy Spawner & Arena Reset ---
        addButton(45, Items.COMPASS, "Warp: Center Plaza", ChatFormatting.WHITE,
                List.of("Return to the Testing Grounds hub"),
                p -> warpPlayer(p, TestingGroundsArenaBuilder.getCenterSpawn(), 180f));
        addButton(46, Items.TARGET, "Warp: Gun Shooting Range (North)", ChatFormatting.RED,
                List.of("10m–100m lanes, glass panes & EMP targets"),
                p -> warpPlayer(p, TestingGroundsArenaBuilder.getGunRangeSpawn(), 180f));
        addButton(47, Items.SLIME_BLOCK, "Warp: Swing Parkour Towers (East)", ChatFormatting.AQUA,
                List.of("Skyscrapers, swing beams, stilt hurdles & crawl vents"),
                p -> warpPlayer(p, TestingGroundsArenaBuilder.getSwingZoneSpawn(), -90f));
        addButton(48, Items.TNT, "Warp: Bed Wars Blast Pit (West)", ChatFormatting.GOLD,
                List.of("Test Fireballs, TNT, Electric Fence, Bramble & Aegis"),
                p -> warpPlayer(p, TestingGroundsArenaBuilder.getBlastPitSpawn(), 90f));
        addButton(49, Items.RECOVERY_COMPASS, "Reset Arena, Glass & Dummies", ChatFormatting.GREEN,
                List.of("Instantly repairs all exploded walls, glass & targets!"),
                p -> {
                    if (p.level() instanceof ServerLevel sl) {
                        game.resetArenaAndDummies(sl);
                        SoundHelper.play(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.3f);
                        p.sendSystemMessage(Component.literal("[Testing] Arena blocks, glass panes & target dummies reset!").withStyle(ChatFormatting.GREEN));
                    }
                });
        addButton(50, Items.DIAMOND_SWORD, "Warp: Combat Ring (South)", ChatFormatting.LIGHT_PURPLE,
                List.of("Open ROUNDS / Pit / Melee sparring ring"),
                p -> warpPlayer(p, TestingGroundsArenaBuilder.getCombatRingSpawn(), 0f));
        addButton(51, Items.ZOMBIE_HEAD, "Spawn Armored Dummy Here", ChatFormatting.YELLOW,
                List.of("Drops a stationary armored dummy 4 blocks ahead!"),
                p -> {
                    if (p.level() instanceof ServerLevel sl) {
                        game.spawnDummyAhead(sl, p);
                        SoundHelper.play(p, SoundEvents.ZOMBIE_AMBIENT, 0.8f, 1.2f);
                    }
                });
        addButton(52, Items.BARRIER, "Clear Inventory", ChatFormatting.RED,
                List.of("Clears items (keeps ★ Armory Star & Return Bed)"),
                p -> {
                    p.getInventory().clearContent();
                    TestingGroundsGame.ensureUtilitySlots(p);
                    SoundHelper.play(p, SoundEvents.UI_BUTTON_CLICK, 0.8f, 0.9f);
                });
        int totalPerks = io.github.landrcy.finlandia.rounds.RoundsPerk.getActivePerks(true).size();
        int equippedCount = game.getActiveTestPerks(viewer.getUUID()).size();
        addButton(53, Items.ENCHANTED_BOOK, "✦ ROUNDS Perks Tester (" + totalPerks + " Perks)", ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "Test EVERY ROUNDS perk, Super Rare & TITAN Boss!",
                        "Active right now: " + equippedCount + " perk" + (equippedCount == 1 ? "" : "s"),
                        "Click to open the full ROUNDS Perk Picker!"
                ),
                p -> {
                    SoundHelper.play(p, SoundEvents.BOOK_PAGE_TURN, 0.9f, 1.15f);
                    TestingPerksMenu.open(p, game, 0);
                });
        ItemStack perksBtn = container.getItem(53);
        if (!perksBtn.isEmpty()) {
            perksBtn.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        broadcastChanges();
    }

    private void addGive(int slot, ItemStack preview, Consumer<ServerPlayer> action) {
        container.setItem(slot, preview.copy());
        actions.put(slot, action);
    }

    private void addButton(int slot, Item icon, String name, ChatFormatting color, List<String> loreLines, Consumer<ServerPlayer> action) {
        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(loreLines.stream()
                .map(l -> (Component) Component.literal(l).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
                .toList()));
        container.setItem(slot, stack);
        actions.put(slot, action);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        player.getInventory().add(stack);
        player.containerMenu.broadcastChanges();
        SoundHelper.play(player, SoundEvents.ITEM_PICKUP, 0.7f, 1.25f);
    }

    private static void warpPlayer(ServerPlayer player, Vec3 pos, float yaw) {
        player.closeContainer();
        if (player.level() instanceof ServerLevel sl) {
            player.teleportTo(sl, pos.x, pos.y, pos.z, Set.of(), yaw, 0.0f, true);
            SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.2f);
        }
    }

    @Override
    public void clicked(int slotId, int buttonNum, ContainerInput input, Player player) {
        if (slotId < 0) return;
        if (slotId < 54) {
            Consumer<ServerPlayer> action = actions.get(slotId);
            if (action != null) {
                action.accept(viewer);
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
