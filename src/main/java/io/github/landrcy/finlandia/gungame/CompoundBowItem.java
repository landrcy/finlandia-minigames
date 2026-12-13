package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>Tactical Compound Bow</b> — Silent draw-charge carbon cam bow firing physical sticky broadhead arrows!
 */
public final class CompoundBowItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 12;
    public static final double RANGE = 78.0;
    public static final int FIRE_COOLDOWN_TICKS = 11;
    public static final int RELOAD_COOLDOWN_TICKS = 28;
    public static final float BODY_DAMAGE = 10.0f;
    public static final float HEADSHOT_DAMAGE = 17.0f;
    public static final float RECOIL_PITCH_DEG = 1.0f;
    public static final float RECOIL_VISUAL_STRENGTH = 0.75f;

    public CompoundBowItem(Properties properties) {
        super(
                properties,
                "Compound Bow",
                HoldStyle.COMPOUND_BOW,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.COMPOUND_BOW_FIRE,
                () -> FinlandiaSounds.COMPOUND_BOW_RELOAD,
                0.72f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.COMPOUND_BOW);
        FinlandiaItems.COMPOUND_BOW.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Tactical Compound Bow")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Silent Draw-Charge Carbon Bow • Sticky Broadhead Arrows")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Right-Click Hold: Draw Power • Left-Click: Release • R: Restock")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
