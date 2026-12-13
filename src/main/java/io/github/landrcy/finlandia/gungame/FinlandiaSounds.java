package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registers all 16 bespoke custom {@code .ogg} sound events for Finlandia Gun Game's
 * 10-weapon arsenal (firearms, railgun, compound bow, and melee weapons).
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

    public static final SoundEvent RAILGUN_FIRE = register("gun.railgun.fire");
    public static final SoundEvent RAILGUN_RELOAD = register("gun.railgun.reload");

    public static final SoundEvent COMPOUND_BOW_FIRE = register("gun.compound_bow.fire");
    public static final SoundEvent COMPOUND_BOW_RELOAD = register("gun.compound_bow.reload");

    public static final SoundEvent KATANA_SLASH = register("weapon.katana.slash");
    public static final SoundEvent PLASMA_SLASH = register("weapon.plasma.slash");
    public static final SoundEvent GREATSWORD_CLEAVE = register("weapon.greatsword.cleave");
    public static final SoundEvent GRAVITY_HAMMER_SLAM = register("weapon.gravity_hammer.slam");

    public static final SoundEvent BULLET_RICOCHET = register("gun.bullet.ricochet");
    public static final SoundEvent BULLET_HIT_FLESH = register("gun.bullet.hit_flesh");
    public static final SoundEvent BULLET_IMPACT_STONE = register("gun.bullet.impact_stone");
    public static final SoundEvent BULLET_IMPACT_WOOD = register("gun.bullet.impact_wood");

    private static boolean initialized = false;

    private FinlandiaSounds() {}

    public static void registerAll() {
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
