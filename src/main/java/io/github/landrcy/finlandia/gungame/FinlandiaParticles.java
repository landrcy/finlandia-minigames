package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registers all 6 custom animated firearm &amp; ballistic VFX particle types for Finlandia Gun Game:
 * <ul>
 *   <li>{@link #MUZZLE_FLASH} — 6-frame blazing white-gold starburst muzzle flash</li>
 *   <li>{@link #BULLET_TRACER} — 5-frame luminous video-game yellow bullet tracer spark</li>
 *   <li>{@link #IMPACT_SPARK} — 6-frame bouncing fiery golden ricochet sparks</li>
 *   <li>{@link #SHELL_CASING} — 6-frame tumbling 3D-shaded shiny brass spent shell casing</li>
 *   <li>{@link #RAILGUN_PLASMA} — 6-frame expanding electric cyan-white plasma shockwave ring</li>
 *   <li>{@link #GUN_SMOKE} — 6-frame wispy translucent tactical cordite smoke puff</li>
 * </ul>
 */
public final class FinlandiaParticles {

    public static SimpleParticleType MUZZLE_FLASH;
    public static SimpleParticleType BULLET_TRACER;
    public static SimpleParticleType IMPACT_SPARK;
    public static SimpleParticleType SHELL_CASING;
    public static SimpleParticleType RAILGUN_PLASMA;
    public static SimpleParticleType GUN_SMOKE;

    private static boolean registered = false;

    private FinlandiaParticles() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        MUZZLE_FLASH = registerSimple("muzzle_flash");
        BULLET_TRACER = registerSimple("bullet_tracer");
        IMPACT_SPARK = registerSimple("impact_spark");
        SHELL_CASING = registerSimple("shell_casing");
        RAILGUN_PLASMA = registerSimple("railgun_plasma");
        GUN_SMOKE = registerSimple("gun_smoke");
    }

    private static SimpleParticleType registerSimple(String path) {
        return Registry.register(
                BuiltInRegistries.PARTICLE_TYPE,
                FinlandiaMod.id(path),
                FabricParticleTypes.simple(true)
        );
    }
}
