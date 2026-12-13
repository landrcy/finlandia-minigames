package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registers bespoke custom {@code .ogg} sound events for all Finlandia Gun Game firearms
 * (each gun has its own tailored gunshot detonation and mechanical reload audio in {@code assets/finlandia/sounds/gun/}).
 */
public final class FinlandiaSounds {

    public static final SoundEvent SA35_FIRE = register("gun.sa35.fire");
    public static final SoundEvent SA35_RELOAD = register("gun.sa35.reload");

    public static final SoundEvent DEAGLE_FIRE = register("gun.deagle.fire");
    public static final SoundEvent DEAGLE_RELOAD = register("gun.deagle.reload");

    public static final SoundEvent M16A2_FIRE = register("gun.m16a2.fire");
    public static final SoundEvent M16A2_RELOAD = register("gun.m16a2.reload");

    public static final SoundEvent BARRETT_FIRE = register("gun.barrett.fire");
    public static final SoundEvent BARRETT_RELOAD = register("gun.barrett.reload");

    private static boolean initialized = false;

    private FinlandiaSounds() {}

    public static void registerAll() {
        // Static initializer registers every SoundEvent cleanly once on mod init
        initialized = true;
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static SoundEvent register(String path) {
        Identifier id = FinlandiaMod.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
