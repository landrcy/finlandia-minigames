package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>M16A2 5.56mm Rifle</b> — True Hold-Left-Click FULL-AUTO Assault Rifle (600 RPM)!
 */
public final class M16A2RifleItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 30;
    public static final double RANGE = 86.0;
    public static final int FIRE_COOLDOWN_TICKS = 2; // 600 RPM full-auto when holding Left-Click!
    public static final int RELOAD_COOLDOWN_TICKS = 32;
    public static final float BODY_DAMAGE = 5.0f;
    public static final float HEADSHOT_DAMAGE = 8.5f;
    public static final float RECOIL_PITCH_DEG = 1.05f;
    public static final float RECOIL_VISUAL_STRENGTH = 0.85f;

    public M16A2RifleItem(Properties properties) {
        super(
                properties,
                "M16A2 5.56",
                HoldStyle.ASSAULT_RIFLE,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.M16A2_FIRE,
                () -> FinlandiaSounds.M16A2_RELOAD,
                1.25f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.M16A2_RIFLE);
        FinlandiaItems.M16A2_RIFLE.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("M16A2 5.56mm Rifle")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("FULL-AUTO 5.56mm Assault Rifle • 30-Round STANAG Mag")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Hold Left-Click: Full-Auto • Right-Click Hold: ADS • R: Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
