package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;

/**
 * Draws ultra-crisp, hand-crafted <b>4×4 pixel-art currency &amp; ingredient icons</b> paired with
 * currency-colored 3×5 pixel price numbers inside a unified 1px black outline on every Bed Wars shop
 * &amp; team upgrade icon:
 * <ul>
 *     <li><b>Top row</b>: 4×4 pixel currency icon (Iron Ingot, Gold Ingot, Diamond, or Emerald) + cost number.</li>
 *     <li><b>Bottom row</b> (dual-cost items like Frozen Fireball &amp; Ride Pearl): 4×4 pixel ingredient icon
 *         (Fireball, Ender Pearl) + required count.</li>
 * </ul>
 */
public final class ShopCostBadgeRenderer {

    public static final int ICON_SIZE = 4;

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

    // --- Hand-crafted 4x4 pixel-art ARGB bitmaps (0 = transparent, gets 1px black outline if adjacent) ---

    // Diagonal Iron Ingot (bright silver top facet -> steel shadow bevel)
    private static final int[][] ICON_IRON = {
            {0x00000000, 0x00000000, 0xFFFFFFFF, 0xFFDFE4EA},
            {0x00000000, 0xFFFFFFFF, 0xFFD2D8E0, 0xFFA4ACB8},
            {0xFFF0F4F8, 0xFFC4CCD6, 0xFF8B93A0, 0xFF68707D},
            {0xFFB4BCC8, 0xFF8B93A0, 0xFF68707D, 0x00000000}
    };

    // Diagonal Gold Ingot (butter-gold glint -> warm amber shadow bevel)
    private static final int[][] ICON_GOLD = {
            {0x00000000, 0x00000000, 0xFFFFF6A8, 0xFFFFE047},
            {0x00000000, 0xFFFFF6A8, 0xFFFFD000, 0xFFE89B00},
            {0xFFFFF176, 0xFFFFC800, 0xFFDC8B00, 0xFFAA5F00},
            {0xFFF5B800, 0xFFD68000, 0xFFA05600, 0x00000000}
    };

    // Faceted Diamond gem (bright cyan-white sparkle top -> deep aqua base)
    private static final int[][] ICON_DIAMOND = {
            {0x00000000, 0xFFE8FFFF, 0xFF8CFBFF, 0x00000000},
            {0xFFD6FFFF, 0xFF55F2FF, 0xFF3CE3F5, 0xFF1EC4DE},
            {0xFF8CFBFF, 0xFF3CE3F5, 0xFF1EC4DE, 0xFF0E8FA8},
            {0x00000000, 0xFF1EC4DE, 0xFF0E8FA8, 0x00000000}
    };

    // Faceted Emerald gem (mint core glint -> vivid emerald -> forest green shadow)
    private static final int[][] ICON_EMERALD = {
            {0x00000000, 0xFFC8FFD4, 0xFF55FF7F, 0x00000000},
            {0xFF66FF8A, 0xFFD8FFE0, 0xFF1CE052, 0xFF0FA83B},
            {0xFF2CE85E, 0xFF1CE052, 0xFF0FA83B, 0xFF087028},
            {0x00000000, 0xFF0FA83B, 0xFF087028, 0x00000000}
    };

    // Fireball / Fire Charge orb (blazing yellow core -> orange flame -> crimson ember rim)
    private static final int[][] ICON_FIREBALL = {
            {0x00000000, 0xFFFF9922, 0xFFDC2626, 0x00000000},
            {0xFFFF8800, 0xFFFFF3A1, 0xFFFFD000, 0xFFC81E1E},
            {0xFFDC2626, 0xFFFFB000, 0xFFF97316, 0xFF7C1D1D},
            {0x00000000, 0xFF991B1B, 0xFF5C1414, 0x00000000}
    };

    // Ender Pearl orb (glossy mint-aqua specular glint -> glowing teal -> deep abyssal shadow)
    private static final int[][] ICON_ENDER_PEARL = {
            {0x00000000, 0xFF33E8B8, 0xFF0D6E5C, 0x00000000},
            {0xFF33E8B8, 0xFFB8FFF0, 0xFF16A38A, 0xFF084C42},
            {0xFF0D6E5C, 0xFF16A38A, 0xFF084C42, 0xFF042E2B},
            {0x00000000, 0xFF063B35, 0xFF032220, 0x00000000}
    };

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

        // Row 1 (top-left): compact 4x4 pixel-art currency icon + 3x5 price number in a unified 1px outline
        int[][] currencyIcon = pixelIconForCurrency(currencyKey);
        drawBadgeRow(graphics, currencyIcon, cost, color, slotX - 1, slotY - 1);

        // Row 2 (bottom-left): optional extra ingredient cost (e.g. 1 Fireball for Frozen Fireball, 1 Ender Pearl for Ride Pearl)
        int extraCost = tag.getIntOr(BedWarsShopCatalog.SHOP_EXTRA_COST_TAG, 0);
        String extraItemId = tag.getStringOr(BedWarsShopCatalog.SHOP_EXTRA_ITEM_TAG, "");
        if (extraCost > 0 && !extraItemId.isEmpty()) {
            int[][] extraIcon = pixelIconForExtraItem(extraItemId);
            int extraColor = colorForExtraItem(extraItemId);
            drawBadgeRow(graphics, extraIcon, extraCost, extraColor, slotX - 1, slotY + 10);
        }
    }

    /**
     * Renders an optional 4×4 pixel-art icon + currency-colored 3×5 digits into a single unified
     * ARGB pixel grid with a crisp 1px opaque black outline, emitting disjoint horizontal fill spans
     * so every badge pixel shares one {@code GuiRenderState} stratum with zero blur or Z-fighting.
     */
    private static void drawBadgeRow(
            GuiGraphicsExtractor graphics,
            int[][] icon4x4,
            int value,
            int digitColor,
            int originX,
            int originY
    ) {
        String text = String.valueOf(value);
        int len = text.length();
        boolean hasIcon = icon4x4 != null;
        int digitStartCol = hasIcon ? (1 + ICON_SIZE + 1) : 1; // 1px outline + 4px icon + 1px separator
        int gridW = digitStartCol + len * 4;                   // each digit is 3px + 1px gap/trailing outline
        int gridH = 7;                                         // 1px top outline + 5px digits + 1px bottom outline

        int[][] fg = new int[gridH][gridW];

        // 1. Stamp 4x4 pixel-art icon at (col 1..4, row 1..4)
        if (hasIcon) {
            for (int r = 0; r < ICON_SIZE; r++) {
                int[] row = icon4x4[r];
                for (int c = 0; c < ICON_SIZE; c++) {
                    int px = row[c];
                    if (px != 0) {
                        fg[1 + r][1 + c] = px;
                    }
                }
            }
        }

        // 2. Stamp 3x5 pixel digits right beside the 4x4 icon
        for (int i = 0; i < len; i++) {
            int d = text.charAt(i) - '0';
            if (d < 0 || d > 9) {
                continue;
            }
            int dx = digitStartCol + i * 4;
            int[] rows = DIGITS[d];
            for (int r = 0; r < 5; r++) {
                int bits = rows[r];
                for (int c = 0; c < 3; c++) {
                    if (((bits >> (2 - c)) & 1) != 0) {
                        fg[1 + r][dx + c] = digitColor;
                    }
                }
            }
        }

        // 3. Stamp 1px opaque black silhouette outline (including diagonals) into empty neighbors
        int[][] out = new int[gridH][gridW];
        for (int gy = 0; gy < gridH; gy++) {
            System.arraycopy(fg[gy], 0, out[gy], 0, gridW);
        }
        for (int gy = 0; gy < gridH; gy++) {
            for (int gx = 0; gx < gridW; gx++) {
                if (fg[gy][gx] != 0) {
                    for (int dy = -1; dy <= 1; dy++) {
                        int ny = gy + dy;
                        if (ny < 0 || ny >= gridH) continue;
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = gx + dx;
                            if (nx >= 0 && nx < gridW && out[ny][nx] == 0) {
                                out[ny][nx] = OUTLINE_COLOR;
                            }
                        }
                    }
                }
            }
        }

        // 4. Emit disjoint horizontal spans of identical ARGB colors
        for (int gy = 0; gy < gridH; gy++) {
            int gx = 0;
            while (gx < gridW) {
                int argb = out[gy][gx];
                if (argb == 0) {
                    gx++;
                    continue;
                }
                int start = gx;
                while (gx < gridW && out[gy][gx] == argb) {
                    gx++;
                }
                graphics.fill(originX + start, originY + gy, originX + gx, originY + gy + 1, argb);
            }
        }
    }

    public static int[][] pixelIconForCurrency(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "iron" -> ICON_IRON;
            case "gold" -> ICON_GOLD;
            case "diamond" -> ICON_DIAMOND;
            case "emerald" -> ICON_EMERALD;
            default -> null;
        };
    }

    public static int[][] pixelIconForExtraItem(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        String lower = itemId.toLowerCase(Locale.ROOT);
        if (lower.endsWith("fire_charge")) {
            return ICON_FIREBALL;
        }
        if (lower.endsWith("ender_pearl")) {
            return ICON_ENDER_PEARL;
        }
        return null;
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
