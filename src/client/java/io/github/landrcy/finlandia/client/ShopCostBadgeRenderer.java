package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;

/**
 * Draws crisp, black-outlined miniature item icons + currency-colored price numbers on every
 * Bed Wars shop &amp; upgrade icon:
 * <ul>
 *     <li><b>Top row</b>: primary currency icon (Iron Ingot, Gold Ingot, Diamond, or Emerald) + cost number.</li>
 *     <li><b>Bottom row</b> (dual-cost items like Frozen Fireball &amp; Ride Pearl): extra ingredient icon
 *         (Fireball, Ender Pearl, etc.) + required count!</li>
 * </ul>
 */
public final class ShopCostBadgeRenderer {

    private static final int OUTLINE_COLOR = 0xFF000000;
    private static final int COLOR_IRON = 0xFFFFFFFF;
    private static final int COLOR_GOLD = 0xFFFFD000;
    private static final int COLOR_DIAMOND = 0xFF55FFFF;
    private static final int COLOR_EMERALD = 0xFF22EE55;
    private static final int COLOR_FIREBALL = 0xFFFF9922;
    private static final int COLOR_ENDER_PEARL = 0xFF33E8B8;

    private static final Identifier TEX_IRON = Identifier.withDefaultNamespace("textures/item/iron_ingot.png");
    private static final Identifier TEX_GOLD = Identifier.withDefaultNamespace("textures/item/gold_ingot.png");
    private static final Identifier TEX_DIAMOND = Identifier.withDefaultNamespace("textures/item/diamond.png");
    private static final Identifier TEX_EMERALD = Identifier.withDefaultNamespace("textures/item/emerald.png");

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

        // Row 1 (top-left): primary currency mini icon (Iron/Gold/Diamond/Emerald) + outlined price number
        Identifier currencyTex = textureForCurrency(currencyKey);
        if (currencyTex != null) {
            if (cost >= 100) {
                // 3-digit price (e.g. 120 Iron): compact 6x6 icon + tight offset so everything fits inside the slot frame
                drawOutlinedMiniIcon(graphics, currencyTex, slotX - 1, slotY, 6);
                drawOutlinedNumber(graphics, cost, color, slotX + 4, slotY);
            } else {
                // 1- or 2-digit price: crisp 8x8 (2:1 exact downscale) icon + outlined number right beside it
                drawOutlinedMiniIcon(graphics, currencyTex, slotX - 1, slotY - 1, 8);
                drawOutlinedNumber(graphics, cost, color, slotX + 7, slotY);
            }
        } else {
            drawOutlinedNumber(graphics, cost, color, slotX, slotY);
        }

        // Row 2 (bottom-left): optional extra ingredient cost (e.g. 1 Fireball for Frozen Fireball, 1 Ender Pearl for Ride Pearl!)
        int extraCost = tag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0);
        String extraItemId = tag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, "");
        if (extraCost > 0 && !extraItemId.isEmpty()) {
            Identifier extraTex = textureForItemId(extraItemId);
            int extraColor = colorForExtraItem(extraItemId);
            if (extraTex != null) {
                drawOutlinedMiniIcon(graphics, extraTex, slotX - 1, slotY + 8, 8);
                drawOutlinedNumber(graphics, extraCost, extraColor, slotX + 7, slotY + 9);
            } else {
                drawOutlinedNumber(graphics, extraCost, extraColor, slotX, slotY + 9);
            }
        }
    }

    /**
     * Draws a crisp miniature item texture with a 1-pixel opaque black silhouette outline so bright
     * icons (Iron Ingots, Fireballs, Pearls, etc.) stay super legible against any shop item behind them.
     */
    private static void drawOutlinedMiniIcon(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x - 1, y, 0.0f, 0.0f, size, size, 16, 16, 16, 16, OUTLINE_COLOR);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + 1, y, 0.0f, 0.0f, size, size, 16, 16, 16, 16, OUTLINE_COLOR);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y - 1, 0.0f, 0.0f, size, size, 16, 16, 16, 16, OUTLINE_COLOR);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y + 1, 0.0f, 0.0f, size, size, 16, 16, 16, 16, OUTLINE_COLOR);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0f, 0.0f, size, size, 16, 16, 16, 16, 0xFFFFFFFF);
    }

    private static void drawOutlinedNumber(GuiGraphicsExtractor graphics, int value, int color, int originX, int originY) {
        String text = String.valueOf(value);
        int len = text.length();
        int gridW = len * 4 + 1;
        int gridH = 7;
        // 0 = empty, 1 = black outline, 2 = colored digit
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

        // Emit disjoint horizontal spans so all badge pixels share one GuiRenderState stratum cleanly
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
                graphics.fill(originX + start, originY + gy, originX + gx, originY + gy + 1, fillColor);
            }
        }
    }

    public static Identifier textureForCurrency(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "iron" -> TEX_IRON;
            case "gold" -> TEX_GOLD;
            case "diamond" -> TEX_DIAMOND;
            case "emerald" -> TEX_EMERALD;
            default -> null;
        };
    }

    public static Identifier textureForItemId(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        Identifier parsed = Identifier.tryParse(itemId);
        if (parsed == null) {
            return null;
        }
        return Identifier.fromNamespaceAndPath(parsed.getNamespace(), "textures/item/" + parsed.getPath() + ".png");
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

    private static int colorForExtraItem(String itemId) {
        if (itemId == null) {
            return COLOR_GOLD;
        }
        String lower = itemId.toLowerCase(Locale.ROOT);
        if (lower.endsWith("fire_charge")) {
            return COLOR_FIREBALL;
        }
        if (lower.endsWith("ender_pearl")) {
            return COLOR_ENDER_PEARL;
        }
        return COLOR_GOLD;
    }
}
