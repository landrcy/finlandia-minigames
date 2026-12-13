package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>SA-35 Hi-Power 9mm</b> — Fast, agile tactical sidearm (+8% mobility while held!).
 */
public final class Sa35PistolItem extends FinlandiaGunItem {

    private static final Identifier SIDEARM_SPEED_ID = FinlandiaMod.id("sa35_mobility");

    public static final int MAX_AMMO = 15;
    public static final double RANGE = 64.0;
    public static final int FIRE_COOLDOWN_TICKS = 4;
    public static final int RELOAD_COOLDOWN_TICKS = 22;
    public static final float BODY_DAMAGE = 6.0f;
    public static final float HEADSHOT_DAMAGE = 10.0f;
    public static final float RECOIL_PITCH_DEG = 1.6f;
    public static final float RECOIL_VISUAL_STRENGTH = 1.0f;

    public Sa35PistolItem(Properties properties) {
        super(
                properties.attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.MOVEMENT_SPEED,
                                new AttributeModifier(SIDEARM_SPEED_ID, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                                EquipmentSlotGroup.MAINHAND)
                        .build()),
                "SA-35 9mm",
                HoldStyle.PISTOL,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.SA35_FIRE,
                () -> FinlandiaSounds.SA35_RELOAD,
                1.05f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.SA35_PISTOL);
        FinlandiaItems.SA35_PISTOL.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("SA-35 Hi-Power 9mm")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Agile 9mm Sidearm • +8% Mobility • Fast Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Left-Click: Shoot • Right-Click Hold: ADS • R: Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
