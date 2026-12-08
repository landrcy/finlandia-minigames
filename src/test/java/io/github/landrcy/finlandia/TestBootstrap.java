package io.github.landrcy.finlandia;

import io.github.landrcy.finlandia.block.FinlandiaBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;

/**
 * Shared MC 26.3 JUnit bootstrap helper that initializes vanilla registries, binds item data
 * components (required by {@code new ItemStack(...)} in 26.3), and registers Finlandia blocks once.
 */
public final class TestBootstrap {

    private static volatile boolean initialized = false;

    private TestBootstrap() {}

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.DIAMOND_SWORD.builtInRegistryHolder().areComponentsBound()) {
            var lookup = VanillaRegistries.createWorldLookup();
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookup)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        initialized = true;
    }
}
