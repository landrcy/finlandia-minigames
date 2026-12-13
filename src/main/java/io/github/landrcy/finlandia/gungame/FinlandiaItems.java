package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Registers all custom Finlandia Gun Game firearms and exposes the ordered Gun Game progression ladder:
 * <ol>
 *   <li>{@link #SA35_PISTOL} — SA-35 Hi-Power 9mm</li>
 *   <li>{@link #DESERT_EAGLE_429} — Desert Eagle .429 DE</li>
 *   <li>{@link #M16A2_RIFLE} — M16A2 5.56mm Rifle</li>
 *   <li>{@link #BARRETT_M82A1} — Barrett M82A1 .50 BMG</li>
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

    public static Sa35PistolItem SA35_PISTOL;
    public static DesertEagleItem DESERT_EAGLE_429;
    public static M16A2RifleItem M16A2_RIFLE;
    public static BarrettM82A1Item BARRETT_M82A1;

    private static boolean registered = false;

    private FinlandiaItems() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        FinlandiaSounds.registerAll();

        SA35_PISTOL = Registry.register(
                BuiltInRegistries.ITEM,
                SA35_PISTOL_KEY,
                new Sa35PistolItem(new Item.Properties().setId(SA35_PISTOL_KEY).stacksTo(1))
        );

        DESERT_EAGLE_429 = Registry.register(
                BuiltInRegistries.ITEM,
                DESERT_EAGLE_429_KEY,
                new DesertEagleItem(new Item.Properties().setId(DESERT_EAGLE_429_KEY).stacksTo(1))
        );

        M16A2_RIFLE = Registry.register(
                BuiltInRegistries.ITEM,
                M16A2_RIFLE_KEY,
                new M16A2RifleItem(new Item.Properties().setId(M16A2_RIFLE_KEY).stacksTo(1))
        );

        BARRETT_M82A1 = Registry.register(
                BuiltInRegistries.ITEM,
                BARRETT_M82A1_KEY,
                new BarrettM82A1Item(new Item.Properties().setId(BARRETT_M82A1_KEY).stacksTo(1))
        );
    }

    /**
     * Ordered Gun Game progression ladder (ready to grow as more firearms are added!).
     */
    public static List<FinlandiaGunItem> getGunGameLadder() {
        return List.of(SA35_PISTOL, DESERT_EAGLE_429, M16A2_RIFLE, BARRETT_M82A1);
    }
}
