package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Registers all 10 custom 3D Finlandia Gun Game weapons and exposes ordered weapon progression ladders:
 * <ol>
 *   <li>{@link #SA35_PISTOL} — SA-35 Hi-Power 9mm</li>
 *   <li>{@link #DESERT_EAGLE_429} — Desert Eagle .429 DE</li>
 *   <li>{@link #M16A2_RIFLE} — M16A2 5.56mm Rifle</li>
 *   <li>{@link #BARRETT_M82A1} — Barrett M82A1 .50 BMG</li>
 *   <li>{@link #RAILGUN} — Electromagnetic Railgun</li>
 *   <li>{@link #COMPOUND_BOW} — Tactical Compound Bow</li>
 *   <li>{@link #KATANA} — Honjo Katana</li>
 *   <li>{@link #PLASMA_SWORD} — Energy Plasma Sword</li>
 *   <li>{@link #GREATSWORD} — Obsidian Greatsword</li>
 *   <li>{@link #GRAVITY_HAMMER} — Gravity Hammer (Final Tier!)</li>
 * </ol>
 */
public final class FinlandiaItems {

    public static final Identifier SA35_PISTOL_ID = FinlandiaMod.id("sa35_pistol");
    public static final ResourceKey<Item> SA35_PISTOL_KEY = ResourceKey.create(Registries.ITEM, SA35_PISTOL_ID);

    public static final Identifier DESERT_EAGLE_429_ID = FinlandiaMod.id("desert_eagle_429");
    public static final ResourceKey<Item> DESERT_EAGLE_429_KEY = ResourceKey.create(Registries.ITEM, DESERT_EAGLE_429_ID);

    public static final Identifier M16A2_RIFLE_ID = FinlandiaMod.id("m16a2_rifle");
    public static final ResourceKey<Item> M16A2_RIFLE_KEY = ResourceKey.create(Registries.ITEM, M16A2_RIFLE_ID);

    public static final Identifier BARRETT_M82A1_ID = FinlandiaMod.id("barrett_m82a1");
    public static final ResourceKey<Item> BARRETT_M82A1_KEY = ResourceKey.create(Registries.ITEM, BARRETT_M82A1_ID);

    public static final Identifier RAILGUN_ID = FinlandiaMod.id("railgun");
    public static final ResourceKey<Item> RAILGUN_KEY = ResourceKey.create(Registries.ITEM, RAILGUN_ID);

    public static final Identifier COMPOUND_BOW_ID = FinlandiaMod.id("compound_bow");
    public static final ResourceKey<Item> COMPOUND_BOW_KEY = ResourceKey.create(Registries.ITEM, COMPOUND_BOW_ID);

    public static final Identifier KATANA_ID = FinlandiaMod.id("katana");
    public static final ResourceKey<Item> KATANA_KEY = ResourceKey.create(Registries.ITEM, KATANA_ID);

    public static final Identifier PLASMA_SWORD_ID = FinlandiaMod.id("plasma_sword");
    public static final ResourceKey<Item> PLASMA_SWORD_KEY = ResourceKey.create(Registries.ITEM, PLASMA_SWORD_ID);

    public static final Identifier GREATSWORD_ID = FinlandiaMod.id("greatsword");
    public static final ResourceKey<Item> GREATSWORD_KEY = ResourceKey.create(Registries.ITEM, GREATSWORD_ID);

    public static final Identifier GRAVITY_HAMMER_ID = FinlandiaMod.id("gravity_hammer");
    public static final ResourceKey<Item> GRAVITY_HAMMER_KEY = ResourceKey.create(Registries.ITEM, GRAVITY_HAMMER_ID);

    public static Sa35PistolItem SA35_PISTOL;
    public static DesertEagleItem DESERT_EAGLE_429;
    public static M16A2RifleItem M16A2_RIFLE;
    public static BarrettM82A1Item BARRETT_M82A1;
    public static RailgunItem RAILGUN;
    public static CompoundBowItem COMPOUND_BOW;
    public static FinlandiaMeleeWeaponItem KATANA;
    public static FinlandiaMeleeWeaponItem PLASMA_SWORD;
    public static FinlandiaMeleeWeaponItem GREATSWORD;
    public static FinlandiaMeleeWeaponItem GRAVITY_HAMMER;

    private static boolean registered = false;

    private FinlandiaItems() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        FinlandiaSounds.registerAll();

        SA35_PISTOL = Registry.register(BuiltInRegistries.ITEM, SA35_PISTOL_KEY,
                new Sa35PistolItem(new Item.Properties().setId(SA35_PISTOL_KEY).stacksTo(1)));
        DESERT_EAGLE_429 = Registry.register(BuiltInRegistries.ITEM, DESERT_EAGLE_429_KEY,
                new DesertEagleItem(new Item.Properties().setId(DESERT_EAGLE_429_KEY).stacksTo(1)));
        M16A2_RIFLE = Registry.register(BuiltInRegistries.ITEM, M16A2_RIFLE_KEY,
                new M16A2RifleItem(new Item.Properties().setId(M16A2_RIFLE_KEY).stacksTo(1)));
        BARRETT_M82A1 = Registry.register(BuiltInRegistries.ITEM, BARRETT_M82A1_KEY,
                new BarrettM82A1Item(new Item.Properties().setId(BARRETT_M82A1_KEY).stacksTo(1)));
        RAILGUN = Registry.register(BuiltInRegistries.ITEM, RAILGUN_KEY,
                new RailgunItem(new Item.Properties().setId(RAILGUN_KEY).stacksTo(1)));
        COMPOUND_BOW = Registry.register(BuiltInRegistries.ITEM, COMPOUND_BOW_KEY,
                new CompoundBowItem(new Item.Properties().setId(COMPOUND_BOW_KEY).stacksTo(1)));

        KATANA = Registry.register(BuiltInRegistries.ITEM, KATANA_KEY,
                new FinlandiaMeleeWeaponItem(new Item.Properties().setId(KATANA_KEY).stacksTo(1),
                        FinlandiaMeleeWeaponItem.Style.KATANA, () -> FinlandiaSounds.KATANA_SLASH));
        PLASMA_SWORD = Registry.register(BuiltInRegistries.ITEM, PLASMA_SWORD_KEY,
                new FinlandiaMeleeWeaponItem(new Item.Properties().setId(PLASMA_SWORD_KEY).stacksTo(1),
                        FinlandiaMeleeWeaponItem.Style.PLASMA_SWORD, () -> FinlandiaSounds.PLASMA_SLASH));
        GREATSWORD = Registry.register(BuiltInRegistries.ITEM, GREATSWORD_KEY,
                new FinlandiaMeleeWeaponItem(new Item.Properties().setId(GREATSWORD_KEY).stacksTo(1),
                        FinlandiaMeleeWeaponItem.Style.GREATSWORD, () -> FinlandiaSounds.GREATSWORD_CLEAVE));
        GRAVITY_HAMMER = Registry.register(BuiltInRegistries.ITEM, GRAVITY_HAMMER_KEY,
                new FinlandiaMeleeWeaponItem(new Item.Properties().setId(GRAVITY_HAMMER_KEY).stacksTo(1),
                        FinlandiaMeleeWeaponItem.Style.GRAVITY_HAMMER, () -> FinlandiaSounds.GRAVITY_HAMMER_SLAM));
    }

    /**
     * Full 10-weapon Gun Game Arsenal Ladder (6 Ranged -> 4 Melee culminating in Gravity Hammer!).
     */
    public static List<Item> getFullArsenalLadder() {
        return List.of(
                SA35_PISTOL, DESERT_EAGLE_429, M16A2_RIFLE, BARRETT_M82A1, RAILGUN, COMPOUND_BOW,
                KATANA, PLASMA_SWORD, GREATSWORD, GRAVITY_HAMMER
        );
    }

    /**
     * Pure 5-Firearms Gun Game Ladder (SA-35 -> Deagle -> M16A2 -> Barrett .50 -> Railgun).
     */
    public static List<Item> getFirearmsLadder() {
        return List.of(SA35_PISTOL, DESERT_EAGLE_429, M16A2_RIFLE, BARRETT_M82A1, RAILGUN);
    }

    /**
     * Pure 4-Weapon Melee Brawl Ladder (Katana -> Plasma Sword -> Greatsword -> Gravity Hammer).
     */
    public static List<Item> getMeleeLadder() {
        return List.of(KATANA, PLASMA_SWORD, GREATSWORD, GRAVITY_HAMMER);
    }

    public static ItemStack createWeaponStack(Item item) {
        if (item instanceof FinlandiaGunItem gun) {
            return gun.createLoadedGunStack();
        }
        if (item instanceof FinlandiaMeleeWeaponItem melee) {
            return melee.createReadyStack();
        }
        return new ItemStack(item);
    }

    public static String getWeaponShortLabel(Item item) {
        if (item instanceof FinlandiaGunItem gun) {
            return gun.getShortLabel();
        }
        if (item instanceof FinlandiaMeleeWeaponItem melee) {
            return melee.getShortLabel();
        }
        return "Weapon";
    }
}
