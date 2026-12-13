package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Registers custom Finlandia weapons &amp; standalone items (SA-35 Hi-Power 9mm pistol and future Gun Game weapons).
 */
public final class FinlandiaItems {

    public static final Identifier SA35_PISTOL_ID = FinlandiaMod.id("sa35_pistol");
    public static final ResourceKey<Item> SA35_PISTOL_KEY = ResourceKey.create(Registries.ITEM, SA35_PISTOL_ID);

    public static Sa35PistolItem SA35_PISTOL;

    private static boolean registered = false;

    private FinlandiaItems() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        SA35_PISTOL = Registry.register(
                BuiltInRegistries.ITEM,
                SA35_PISTOL_KEY,
                new Sa35PistolItem(new Item.Properties()
                        .setId(SA35_PISTOL_KEY)
                        .stacksTo(1))
        );
    }
}
