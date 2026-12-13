package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registers custom Gun Game ballistic entities (physical high-speed {@link FinlandiaBulletEntity}).
 */
public final class FinlandiaEntities {

    public static final Identifier BULLET_ID = FinlandiaMod.id("bullet");
    public static final ResourceKey<EntityType<?>> BULLET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BULLET_ID);

    public static EntityType<FinlandiaBulletEntity> BULLET;

    private static boolean registered = false;

    private FinlandiaEntities() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        BULLET = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                BULLET_KEY,
                EntityType.Builder.<FinlandiaBulletEntity>of(FinlandiaBulletEntity::new, MobCategory.MISC)
                        .sized(0.22f, 0.22f)
                        .clientTrackingRange(96)
                        .updateInterval(1)
                        .noSave()
                        .build(BULLET_KEY)
        );
    }
}
