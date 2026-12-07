package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;

/**
 * Draws a crisp, black-outlined mini pixel-art price number in the top-left corner of every
 * Bed Wars shop icon colored by the currency it costs (Iron = white, Gold = gold,
 * Diamond = aqua, Emerald = green).
 */
public final class ShopCostBadgeRenderer {

    private static final int OUTLINE_COLOR = 0xFF000000;
    private static final int COLOR_IRON = 0xFFFFFFFF;
    private static final int COLOR_GOLD = 0xFFFFD000;
    private static final int COLOR_DIAMOND = 0xFF55FFFF;
    private static final int COLOR_EMERALD = 0xFF22EE55;

    // 3x5 pixel bitmap font for digits '0'..'9' (each row is 3 bits MSB..LSB)
    private static final int[][] DIGITS = {
            {0b111, 0b101, 0b101, 0b101, 0b111}, // 0
            {0b010, 0b110, 0b010, 0b010, 0b111}, // 1
            {0b111, 0b001, 0b111, 0b100, 0b111}, // 2
            {0b111, 0b001, 0b111, 0b001, 0b111}, // 3
            {0b101, 0b101, 0b111, 0b001, 0b001}, // 4
            {0b111, 0b100, 0b111, 0b001, 0b111}, // 5
            {0b111, 0b100, 0b111, 0b101, 0b111}, // 6
            {0b111, 0b001, 0b001, 0b010, 0b010}, // 7
            {0b111, 0b101, 0b111, 0b101, 0b111}, // 8
            {0b111, 0b101, 0b111, 0b001, 0b111}  // 9
    };

    private ShopCostBadgeRenderer() {}

    public static void renderCostBadgeIfPresent(GuiGraphicsExtractor graphics, ItemStack stack, int slotX, int slotY) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null || customData.isEmpty()) {
            return;
        }
        CompoundTag tag = customData.copyTag();
        int cost = tag.getIntOr(BedWarsShopCatalog.SHOP_COST_TAG, 0);
        if (cost <= 0) {
            return;
        }
        String currencyKey = tag.getStringOr(BedWarsShopCatalog.SHOP_CURRENCY_TAG, "");
        int color = colorForCurrency(currencyKey);
        if (color == 0) {
            return;
        }

        String text = String.valueOf(cost);
        int len = text.length();
        int gridW = len * 4 + 1;
        int gridH = 7;
        // 0 = empty, 1 = black outline, 2 = currency-colored digit
        byte[][] mask = new byte[gridH][gridW];

        for (int i = 0; i < len; i++) {
            int d = text.charAt(i) - '0';
            if (d < 0 || d > 9) {
                continue;
            }
            int dx = i * 4 + 1;
            int[] rows = DIGITS[d];
            for (int r = 0; r < 5; r++) {
                int bits = rows[r];
                for (int c = 0; c < 3; c++) {
                    if (((bits >> (2 - c)) & 1) != 0) {
                        mask[r + 1][dx + c] = 2;
                    }
                }
            }
        }

        // Stamp 1px black outline (including diagonals) around every digit pixel without overwriting digits
        for (int gy = 0; gy < gridH; gy++) {
            for (int gx = 0; gx < gridW; gx++) {
                if (mask[gy][gx] == 2) {
                    for (int dy = -1; dy <= 1; dy++) {
                        int ny = gy + dy;
                        if (ny < 0 || ny >= gridH) {
                            continue;
                        }
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = gx + dx;
                            if (nx >= 0 && nx < gridW && mask[ny][nx] == 0) {
                                mask[ny][nx] = 1;
                            }
                        }
                    }
                }
            }
        }

        // Emit disjoint horizontal spans so all badge pixels share one GuiRenderState stratum above the item
        for (int gy = 0; gy < gridH; gy++) {
            int gx = 0;
            while (gx < gridW) {
                byte val = mask[gy][gx];
                if (val == 0) {
                    gx++;
                    continue;
                }
                int start = gx;
                while (gx < gridW && mask[gy][gx] == val) {
                    gx++;
                }
                int fillColor = (val == 2) ? color : OUTLINE_COLOR;
                graphics.fill(slotX + start, slotY + gy, slotX + gx, slotY + gy + 1, fillColor);
            }
        }
    }

    private static int colorForCurrency(String key) {
        if (key == null || key.isEmpty()) {
            return 0;
        }
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "iron" -> COLOR_IRON;
            case "gold" -> COLOR_GOLD;
            case "diamond" -> COLOR_DIAMOND;
            case "emerald" -> COLOR_EMERALD;
            default -> 0;
        };
    }
}
