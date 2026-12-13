package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>Desert Eagle .429 DE</b> — Heavy magnum hand cannon with stagger punch &amp; glass-shattering slugs!
 */
public final class DesertEagleItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 7;
    public static final double RANGE = 74.0;
    public static final int FIRE_COOLDOWN_TICKS = 10;
    public static final int RELOAD_COOLDOWN_TICKS = 30;
    public static final float BODY_DAMAGE = 10.0f;
    public static final float HEADSHOT_DAMAGE = 18.0f;
    public static final float RECOIL_PITCH_DEG = 4.2f;
    public static final float RECOIL_VISUAL_STRENGTH = 1.95f;

    public DesertEagleItem(Properties properties) {
        super(
                properties,
                "Deagle .429",
                HoldStyle.HEAVY_PISTOL,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.DEAGLE_FIRE,
                () -> FinlandiaSounds.DEAGLE_RELOAD,
                1.45f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.DESERT_EAGLE_429);
        FinlandiaItems.DESERT_EAGLE_429.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Desert Eagle .429 DE")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Heavy .429 Magnum • Heavy Knockback + Stagger + Glass Shatter")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Left-Click: Shoot • Right-Click Hold: ADS • R: Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
