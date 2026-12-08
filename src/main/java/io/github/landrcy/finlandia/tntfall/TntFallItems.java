package io.github.landrcy.finlandia.tntfall;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Factory and tag recognizer for all <b>TNT Fall</b> explosive &amp; bridging items:
 * Auto-Lit TNT, Decaying Leaf Bridges, and all 8 Custom TNT / Explosive Items
 * with crisp custom pixel-art textures ({@code DataComponents.ITEM_MODEL})!
 */
public final class TntFallItems {

    public static final String TAG_KEY = "finlandia_tntfall_item";

    public static final String ID_LEAF_BRIDGE = "leaf_bridge";
    public static final String ID_AUTO_TNT = "auto_tnt";
    public static final String ID_THROWABLE_TNT = "throwable_tnt";
    public static final String ID_CLUSTER_TNT = "cluster_tnt";
    public static final String ID_LAUNCH_TNT = "launch_tnt";
    public static final String ID_TNT_BOW = "tnt_bow";
    public static final String ID_NUKE_TNT = "nuke_tnt";
    public static final String ID_BLACKHOLE_TNT = "blackhole_tnt";
    public static final String ID_LANDMINE = "landmine";
    public static final String ID_AIRSTRIKE = "airstrike";
    public static final String ID_TNT_SWORD = "tnt_sword";
    public static final String ID_EXPLOSIVE_MACE = "explosive_mace";

    private TntFallItems() {}

    public static String getItemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return "";
        return cd.copyTag().getStringOr(TAG_KEY, "");
    }

    public static boolean isTntBow(ItemStack stack) {
        return ID_TNT_BOW.equals(getItemId(stack));
    }

    public static boolean isTntSword(ItemStack stack) {
        return ID_TNT_SWORD.equals(getItemId(stack));
    }

    public static boolean isExplosiveMace(ItemStack stack) {
        return ID_EXPLOSIVE_MACE.equals(getItemId(stack));
    }

    public static boolean isAnyCustomExplosive(ItemStack stack) {
        String id = getItemId(stack);
        return switch (id) {
            case ID_AUTO_TNT, ID_THROWABLE_TNT, ID_CLUSTER_TNT, ID_LAUNCH_TNT,
                    ID_NUKE_TNT, ID_BLACKHOLE_TNT, ID_LANDMINE, ID_AIRSTRIKE -> true;
            default -> false;
        };
    }

    public static ItemStack createTntSword() {
        ItemStack sword = tagged(
                Items.IRON_SWORD,
                ID_TNT_SWORD,
                "tntfall_tnt_sword",
                Component.literal("TNT Sword").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(
                        Component.literal("Melee hits trigger a blast at the enemy (1.5s CD)!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Shatters island floor under enemies • Zero self-damage!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
                ),
                true
        );
        sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return sword;
    }

    public static ItemStack createExplosiveMace() {
        ItemStack mace = tagged(
                Items.MACE,
                ID_EXPLOSIVE_MACE,
                "tntfall_explosive_mace",
                Component.literal("☄ Explosive Mace").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Smash hits trigger a seismic explosion scaling with fall height!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Right-click ground while falling to Seismic Slam • Zero self-dmg!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
                ),
                true
        );
        mace.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return mace;
    }

    public static ItemStack createLeafBridge(Item leafItem, int count) {
        ItemStack stack = tagged(
                leafItem,
                ID_LEAF_BRIDGE,
                null,
                Component.literal("Decaying Bridge Leaves").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)),
                List.of(
                        Component.literal("The ONLY bridging block in TNT Fall!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Decays into air 8–10 seconds after placement.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                ),
                false
        );
        stack.setCount(Math.max(1, Math.min(64, count)));
        return stack;
    }

    public static ItemStack createAutoTnt(int count) {
        ItemStack stack = tagged(
                Items.TNT,
                ID_AUTO_TNT,
                null,
                Component.literal("Auto-Lit TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(
                        Component.literal("Auto-ignites on placement (2.0s snappy fuse)!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Shatters island supports & flings gravity blocks!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                ),
                false
        );
        stack.setCount(Math.max(1, Math.min(64, count)));
        return stack;
    }

    public static ItemStack createThrowableTnt(int count) {
        ItemStack stack = tagged(
                Items.FIRE_CHARGE,
                ID_THROWABLE_TNT,
                "tntfall_throwable_tnt",
                Component.literal("Throwable TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Right-click to chuck live TNT across the void!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Detonates on impact or after 1.8s fuse.")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                ),
                false
        );
        stack.setCount(Math.max(1, Math.min(64, count)));
        return stack;
    }

    public static ItemStack createClusterTnt(int count) {
        ItemStack stack = tagged(
                Items.TNT,
                ID_CLUSTER_TNT,
                "tntfall_cluster_tnt",
                Component.literal("Cluster TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                List.of(
                        Component.literal("Place or Right-click to throw!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Splits into 5 bouncing mini-TNTs on detonation!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                ),
                true
        );
        stack.setCount(Math.max(1, Math.min(64, count)));
        return stack;
    }

    public static ItemStack createLaunchTnt(int count) {
        ItemStack stack = tagged(
                Items.SLIME_BALL,
                ID_LAUNCH_TNT,
                "tntfall_launch_tnt",
                Component.literal("Launch / Bouncy TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)),
                List.of(
                        Component.literal("Quick 1.2s fuse • Tiny self-damage (max 0.75♥)!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                        Component.literal("Huge knockback — TNT-jump straight across islands!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
                ),
                true
        );
        stack.setCount(Math.max(1, Math.min(64, count)));
        return stack;
    }

    public static ItemStack createTntBow() {
        ItemStack bow = tagged(
                Items.BOW,
                ID_TNT_BOW,
                "tntfall_tnt_bow",
                Component.literal("TNT Bow").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(
                        Component.literal("Fires Explosive Arrows that detonate on impact!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Drops enemy terrain & knocks players off bridges!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
                ),
                true
        );
        bow.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return bow;
    }

    public static ItemStack createNukeTnt(int count) {
        ItemStack stack = tagged(
                Items.TNT,
                ID_NUKE_TNT,
                "tntfall_nuke_tnt",
                Component.literal("☢ Mega Nuke TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)),
                List.of(
                        Component.literal("3.0s warning siren — clears half an island!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)),
                        Component.literal("Massive 7.5-block blast + 9.5-block avalanche shatter!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
                ),
                true
        );
        stack.setCount(Math.max(1, Math.min(16, count)));
        return stack;
    }

    public static ItemStack createBlackHoleTnt(int count) {
        ItemStack stack = tagged(
                Items.ENDER_EYE,
                ID_BLACKHOLE_TNT,
                "tntfall_blackhole_tnt",
                Component.literal("✦ Black-Hole TNT").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_PURPLE).withBold(true)),
                List.of(
                        Component.literal("Right-click to throw or place!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)),
                        Component.literal("Sucks players & falling blocks inward, then blasts sky-high!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
                ),
                true
        );
        stack.setCount(Math.max(1, Math.min(16, count)));
        return stack;
    }

    public static ItemStack createLandmine(int count) {
        ItemStack stack = tagged(
                Items.CRIMSON_PRESSURE_PLATE,
                ID_LANDMINE,
                "tntfall_landmine",
                Component.literal("TNT Landmine").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_RED).withBold(true)),
                List.of(
                        Component.literal("Place on any block — arms in 1.0 second!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Detonates INSTANTLY when an enemy steps near!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED))
                ),
                false
        );
        stack.setCount(Math.max(1, Math.min(16, count)));
        return stack;
    }

    public static ItemStack createAirstrikeBeacon(int count) {
        ItemStack stack = tagged(
                Items.SNOWBALL,
                ID_AIRSTRIKE,
                "tntfall_airstrike",
                Component.literal("☄ TNT Rain Airstrike").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)),
                List.of(
                        Component.literal("Right-click to throw a targeting flare onto an island!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW)),
                        Component.literal("Calls down a volley of 10 lit TNTs from the sky!")
                                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
                ),
                true
        );
        stack.setCount(Math.max(1, Math.min(16, count)));
        return stack;
    }

    public static ItemStack createStarterPickaxe() {
        ItemStack pick = new ItemStack(Items.WOODEN_PICKAXE);
        pick.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        pick.set(DataComponents.CUSTOM_NAME,
                Component.literal("Breaker Pickaxe").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
        return pick;
    }

    /** Gives 1 full sandbox set of ALL 10 custom TNT & weapon items + Auto-Lit TNT + Leaves + Arrows (for Admin Panel). */
    public static void giveAllCustomTnts(ServerPlayer player) {
        player.getInventory().add(createTntSword());
        player.getInventory().add(createExplosiveMace());
        player.getInventory().add(createAutoTnt(8));
        player.getInventory().add(createThrowableTnt(8));
        player.getInventory().add(createClusterTnt(4));
        player.getInventory().add(createLaunchTnt(6));
        player.getInventory().add(createTntBow());
        player.getInventory().add(new ItemStack(Items.ARROW, 24));
        player.getInventory().add(createNukeTnt(2));
        player.getInventory().add(createBlackHoleTnt(3));
        player.getInventory().add(createLandmine(4));
        player.getInventory().add(createAirstrikeBeacon(2));
        player.getInventory().add(createLeafBridge(Items.OAK_LEAVES, 64));
        player.containerMenu.broadcastChanges();
    }

    private static ItemStack tagged(
            Item baseItem,
            String id,
            String customModelPath,
            Component name,
            List<Component> lore,
            boolean glint
    ) {
        ItemStack stack = new ItemStack(baseItem);
        stack.set(DataComponents.CUSTOM_NAME, name);
        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (customModelPath != null) {
            stack.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(customModelPath));
        }
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_KEY, id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }
}
