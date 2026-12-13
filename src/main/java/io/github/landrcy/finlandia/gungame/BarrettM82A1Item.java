package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>Barrett M82A1 .50 BMG</b> — Piercing anti-materiel sniper with 3.2× Mil-Dot Scope on Right-Click ADS!
 */
public final class BarrettM82A1Item extends FinlandiaGunItem {

    public static final int MAX_AMMO = 5;
    public static final double RANGE = 120.0;
    public static final int FIRE_COOLDOWN_TICKS = 24;
    public static final int RELOAD_COOLDOWN_TICKS = 44;
    public static final float BODY_DAMAGE = 16.0f;
    public static final float HEADSHOT_DAMAGE = 26.0f;
    public static final float RECOIL_PITCH_DEG = 5.4f;
    public static final float RECOIL_VISUAL_STRENGTH = 2.4f;

    public BarrettM82A1Item(Properties properties) {
        super(
                properties,
                "Barrett .50",
                HoldStyle.SNIPER_RIFLE,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.BARRETT_FIRE,
                () -> FinlandiaSounds.BARRETT_RELOAD,
                1.85f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.BARRETT_M82A1);
        FinlandiaItems.BARRETT_M82A1.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Barrett M82A1 .50 BMG")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Piercing .50 BMG Sniper • 1-Tap Headshot • 3.2× Mil-Dot Scope")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Left-Click: Shoot • Right-Click Hold: Scope ADS • R: Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
        )));
        return stack;
    }
}
