package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.RoundsCardOfferPayload;
import io.github.landrcy.finlandia.network.RoundsCardPickPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Custom mouse-unlocked <b>ROUNDS Perk Card Picker</b> screen (v5.7.1 overhaul):
 * <ul>
 *   <li><b>Large, borderless sleek Perk Cards</b> filling ~75% of viewport height with 2.5×–3× scaled item icons</li>
 *   <li>Explicitly unlocks mouse cursor on open &amp; supports left-click, right-click, and keys {@code 1–5}</li>
 *   <li><b>Bulletproof dual-path pick dispatch</b>: sends {@link RoundsCardPickPayload} AND falls back to
 *       {@code /rounds pick <1..N>} if payload transport is unavailable, with auto-retry unlock after 600ms</li>
 *   <li>Displays both <b>Your Perks</b> and <b>Opponent's Perks</b> publicly along the bottom bar</li>
 * </ul>
 */
public final class RoundsCardScreen extends Screen {

    private RoundsCardOfferPayload payload;
    private int cardWidth = 148;
    private int cardHeight = 204;
    private int cardGap = 14;
    private int rowGap = 10;
    private int cols = 3;
    private int rows = 1;
    private int cardsStartX = 0;
    private int cardsTopY = 0;
    private long pickSentAtMs = 0L;
    private String transientNotice = "";
    private long transientNoticeUntilMs = 0L;

    private RoundsCardScreen(RoundsCardOfferPayload payload) {
        super(Component.literal(payload.headerTitle()));
        this.payload = payload;
    }

    public static void handleOffer(Minecraft mc, RoundsCardOfferPayload payload) {
        if (mc == null || mc.gui == null) return;
        if (!payload.open() || payload.cards().isEmpty()) {
            if (mc.gui.screen() instanceof RoundsCardScreen) {
                mc.gui.setScreen(null);
            }
            return;
        }
        if (mc.gui.screen() instanceof RoundsCardScreen existing) {
            existing.updatePayload(payload);
        } else {
            mc.gui.setScreen(new RoundsCardScreen(payload));
        }
        if (mc.mouseHandler != null) {
            mc.mouseHandler.releaseMouse();
        }
    }

    public static void closeIfOpen(Minecraft mc) {
        if (mc != null && mc.gui != null && mc.gui.screen() instanceof RoundsCardScreen) {
            mc.gui.setScreen(null);
        }
    }

    private void updatePayload(RoundsCardOfferPayload next) {
        if (!next.cards().equals(this.payload.cards())) {
            this.pickSentAtMs = 0L;
            this.transientNotice = "";
            this.transientNoticeUntilMs = 0L;
        }
        this.payload = next;
        recomputeLayout();
    }

    @Override
    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        if (mc.mouseHandler != null) {
            mc.mouseHandler.releaseMouse();
        }
        recomputeLayout();
    }

    private void recomputeLayout() {
        if (payload == null || payload.cards() == null || this.width <= 0 || this.height <= 0) {
            return;
        }
        int n = Math.max(1, payload.cards().size());
        if (n <= 5) {
            this.cols = n;
            this.rows = 1;
            this.cardGap = (n >= 5) ? 8 : (n == 4 ? 11 : 16);
            this.rowGap = 10;
            int maxAllowedW = Math.max(88, (this.width - 28 - (cols - 1) * cardGap) / cols);
            this.cardWidth = Math.min(164, maxAllowedW);
            int availableH = Math.max(150, this.height - 122);
            this.cardHeight = Math.min(218, availableH);
            int totalW = cols * cardWidth + (cols - 1) * cardGap;
            this.cardsStartX = (this.width - totalW) / 2;
            this.cardsTopY = Math.max(40, (this.height - cardHeight - 66) / 2 + 6);
        } else {
            // Multi-row sleek grid for Remove Upgrade picker (or 6+ cards)
            this.cols = (n <= 8) ? 4 : (n <= 15 ? 5 : 6);
            this.rows = (n + cols - 1) / cols;
            this.cardGap = 8;
            this.rowGap = 8;
            int maxAllowedW = Math.max(76, (this.width - 28 - (cols - 1) * cardGap) / cols);
            this.cardWidth = Math.min(138, maxAllowedW);
            int usableH = Math.max(120, this.height - 92);
            int maxRowH = Math.max(58, (usableH - (rows - 1) * rowGap) / rows);
            this.cardHeight = Math.min(146, maxRowH);
            int totalH = rows * cardHeight + (rows - 1) * rowGap;
            this.cardsTopY = Math.max(40, 42 + (usableH - totalH) / 2);
            int totalW = cols * cardWidth + (cols - 1) * cardGap;
            this.cardsStartX = (this.width - totalW) / 2;
        }
    }

    private boolean isRemovalSubScreen() {
        if (payload == null || payload.cards() == null || payload.cards().isEmpty()) {
            return false;
        }
        String lastId = payload.cards().get(payload.cards().size() - 1).id();
        return "__back_to_draft__".equals(lastId);
    }

    private int rerollBtnWidth() {
        return 192;
    }

    private int rerollBtnHeight() {
        return 20;
    }

    private int rerollBtnX() {
        return (this.width - rerollBtnWidth()) / 2;
    }

    private int rerollBtnY() {
        int stripY = this.height - 34 - 6;
        return stripY - rerollBtnHeight() - 6;
    }

    private int cardX(int index, int total) {
        if (rows <= 1) {
            return cardsStartX + index * (cardWidth + cardGap);
        }
        int row = index / cols;
        int col = index % cols;
        int itemsInRow = (row == rows - 1) ? (total - row * cols) : cols;
        int rowW = itemsInRow * cardWidth + (itemsInRow - 1) * cardGap;
        int rowStartX = (this.width - rowW) / 2;
        return rowStartX + col * (cardWidth + cardGap);
    }

    private int cardY(int index) {
        if (rows <= 1) {
            return cardsTopY;
        }
        int row = index / cols;
        return cardsTopY + row * (cardHeight + rowGap);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private boolean canClickNow() {
        return pickSentAtMs == 0L || (System.currentTimeMillis() - pickSentAtMs) > 600L;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (payload == null || this.width <= 0 || this.height <= 0) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            return;
        }
        recomputeLayout();
        Font font = this.font;

        // 1. Deep translucent dark backdrop
        graphics.fillGradient(0, 0, this.width, this.height, 0xCC050812, 0xE00A101E);

        // 2. Top header + subtitle + optional countdown bar (hidden when Unlimited)
        int centerX = this.width / 2;
        String header = payload.headerTitle() != null ? payload.headerTitle() : "CHOOSE AN UPGRADE";
        graphics.text(font, Component.literal(header), centerX - font.width(header) / 2, 10, 0xFFFFD166);

        boolean showNotice = !transientNotice.isBlank() && System.currentTimeMillis() < transientNoticeUntilMs;
        String sub = showNotice ? transientNotice : (payload.subtitle() != null ? payload.subtitle() : "");
        int subColor = showNotice ? 0xFFF87171 : 0xFF94A3B8;
        graphics.text(font, Component.literal(sub), centerX - font.width(sub) / 2, 22, subColor);

        if (payload.maxSeconds() > 0 && payload.remainingSeconds() > 0) {
            int barW = Math.max(40, Math.min(300, this.width - 60));
            int barX = centerX - barW / 2;
            int barY = 34;
            float ratio = Math.max(0.0f, Math.min(1.0f, payload.remainingSeconds() / (float) Math.max(1, payload.maxSeconds())));
            int barColor = ratio > 0.5f ? 0xFF34D399 : (ratio > 0.25f ? 0xFFFBBF24 : 0xFFEF4444);
            graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF1E293B);
            graphics.fill(barX, barY, barX + (int) (barW * ratio), barY + 4, barColor);
            String timerTxt = payload.remainingSeconds() + "s";
            graphics.text(font, Component.literal(timerTxt), barX + barW + 6, barY - 2, barColor);
        }

        // 3. Render LARGE sleek borderless Perk Cards (or compact grid for 6+ cards)
        List<RoundsCardOfferPayload.CardEntry> cards = payload.cards();
        int totalCards = cards != null ? cards.size() : 0;
        for (int i = 0; i < totalCards; i++) {
            RoundsCardOfferPayload.CardEntry card = cards.get(i);
            if (card == null) continue;
            int cx = cardX(i, totalCards);
            int cy = cardY(i);
            int hoverLift = (rows > 1) ? 4 : 8;
            boolean hovered = isInside(mouseX, mouseY, cx, cy - hoverLift, cardWidth, cardHeight + hoverLift);
            int drawY = hovered ? cy - hoverLift : cy;
            renderCard(graphics, font, card, i, cx, drawY, cardWidth, cardHeight, hovered);
        }

        // 3b. Once-per-match Reroll All Cards pill button (normal draft only)
        if (!isRemovalSubScreen()) {
            int rx = rerollBtnX();
            int ry = rerollBtnY();
            int rw = rerollBtnWidth();
            int rh = rerollBtnHeight();
            boolean hasReroll = payload.rerollsRemaining() > 0;
            boolean hovered = hasReroll && isInside(mouseX, mouseY, rx, ry, rw, rh);
            int fillTop = hasReroll ? (hovered ? 0xF51E3A5F : 0xEB0F243D) : 0xB0111827;
            int fillBot = hasReroll ? (hovered ? 0xF5132842 : 0xEB091526) : 0xB00B111C;
            int accent = hasReroll ? (hovered ? 0xFFFBBF24 : 0xFF38BDF8) : 0xFF334155;
            graphics.fillGradient(rx, ry, rx + rw, ry + rh, fillTop, fillBot);
            graphics.fill(rx, ry, rx + rw, ry + 1, accent);
            graphics.fill(rx, ry + rh - 1, rx + rw, ry + rh, accent);
            graphics.fill(rx, ry, rx + 1, ry + rh, accent);
            graphics.fill(rx + rw - 1, ry, rx + rw, ry + rh, accent);
            String label = hasReroll
                    ? "🎲 REROLL ALL CARDS (" + payload.rerollsRemaining() + " LEFT) [R]"
                    : "🎲 Match Reroll Used (0/1)";
            int labelColor = hasReroll ? (hovered ? 0xFFFFE066 : 0xFF7DD3FC) : 0xFF64748B;
            graphics.text(font, Component.literal(label), rx + (rw - font.width(label)) / 2, ry + (rh - 8) / 2, labelColor);
        }

        // 4. Bottom Public Builds Strip (Your Perks vs Opponent's Perks)
        int stripH = 34;
        int stripY = this.height - stripH - 6;
        int halfW = Math.max(60, Math.min(260, (this.width - 36) / 2));
        int leftX = centerX - halfW - 6;
        int rightX = centerX + 6;

        renderBuildPanel(graphics, font, leftX, stripY, halfW, stripH, "YOUR PERKS", 0xFFFBBF24, payload.yourPerks());
        String rawOpp = payload.opponentName() != null ? payload.opponentName() : "";
        String oppLabel = (rawOpp.isBlank() ? "OPPONENT" : rawOpp.toUpperCase()) + "'S PERKS";
        renderBuildPanel(graphics, font, rightX, stripY, halfW, stripH, oppLabel, 0xFF38BDF8, payload.opponentPerks());

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderCard(
            GuiGraphicsExtractor graphics,
            Font font,
            RoundsCardOfferPayload.CardEntry card,
            int index,
            int x,
            int y,
            int w,
            int h,
            boolean hovered
    ) {
        boolean superRare = card.superRare();
        String cid = card.id() == null ? "" : card.id();
        boolean isRemoveMenuCard = "__remove_upgrade__".equals(cid);
        boolean isRemoveTarget = cid.startsWith("__remove_target__:");
        boolean isBackCard = "__back_to_draft__".equals(cid);
        boolean compact = h < 155;

        double nowSec = System.currentTimeMillis() / 1000.0;
        double pulse = 0.5 + 0.5 * Math.sin(nowSec * 4.2 + index * 1.3);

        int rarity = superRare
                ? lerpArgb(0xFFFFB703, 0xFFFF2E63, (float) (0.5 + 0.5 * Math.sin(nowSec * 3.1 + index)))
                : card.rarityArgb();
        int rarityGlow = (rarity & 0x00FFFFFF) | 0x3A000000;
        int bgTop = superRare
                ? (hovered ? 0xFA3B1226 : 0xF5260B19)
                : ((isRemoveMenuCard || isRemoveTarget)
                        ? (hovered ? 0xFA331420 : 0xF0200D15)
                        : (hovered ? 0xFA1F2D45 : 0xF011192B));
        int bgBot = superRare
                ? (hovered ? 0xFA1B0714 : 0xF512050D)
                : ((isRemoveMenuCard || isRemoveTarget)
                        ? (hovered ? 0xFA1D0A12 : 0xF012070C)
                        : (hovered ? 0xFA111A2E : 0xF0090E1A));

        // 1. Special Animated Outer Halo for SUPER RARE cards (pulsing multi-layer aura!)
        if (superRare) {
            int outerAlpha = (int) ((hovered ? 0x36 : 0x22) + pulse * 0x1E);
            int midAlpha = (int) ((hovered ? 0x52 : 0x34) + pulse * 0x24);
            int innerAlpha = (int) ((hovered ? 0x7A : 0x54) + pulse * 0x28);
            int goldRgb = 0xFFB703;
            int crimRgb = 0xFF2E63;
            graphics.fill(x - 8, y - 8, x + w + 8, y + h + 8, (outerAlpha << 24) | crimRgb);
            graphics.fill(x - 5, y - 5, x + w + 5, y + h + 5, (midAlpha << 24) | goldRgb);
            graphics.fill(x - 2, y - 2, x + w + 2, y + h + 2, (innerAlpha << 24) | (rarity & 0x00FFFFFF));
        } else if (hovered) {
            // Soft hover aura for standard cards
            graphics.fill(x - 4, y - 4, x + w + 4, y + h + 4, rarityGlow);
        }

        // 2. Card body + animated holographic sheen sweep for SUPER RARE
        graphics.fillGradient(x, y, x + w, y + h, bgTop, bgBot);
        if (superRare) {
            // Animated molten diagonal shimmer band sweeping across the card face every ~2.2s
            double cycle = ((nowSec * 0.48 + index * 0.27) % 1.35) - 0.18;
            int bands = 14;
            int bandH = Math.max(1, h / bands);
            for (int b = 0; b < bands; b++) {
                int by0 = y + b * bandH;
                int by1 = Math.min(y + h, by0 + bandH);
                double diagOffset = (b / (double) bands) * 0.35;
                int sx = x + (int) ((cycle - diagOffset) * (w + 64)) - 20;
                int sw = 24;
                int rx0 = Math.max(x, sx);
                int rx1 = Math.min(x + w, sx + sw);
                if (rx1 > rx0) {
                    graphics.fill(rx0, by0, rx1, by1, 0x24FFE082);
                    int core0 = Math.max(x, sx + 8);
                    int core1 = Math.min(x + w, sx + 16);
                    if (core1 > core0) {
                        graphics.fill(core0, by0, core1, by1, 0x22FFFFFF);
                    }
                }
            }
            // Animated dual-tone frame border + pulsing corner gems
            int frameColor = rarity;
            graphics.fill(x, y, x + w, y + 2, frameColor);
            graphics.fill(x, y + h - 2, x + w, y + h, frameColor);
            graphics.fill(x, y, x + 2, y + h, frameColor);
            graphics.fill(x + w - 2, y, x + w, y + h, frameColor);
            int gem = 0xFFFFF3B0;
            graphics.fill(x - 1, y - 1, x + 4, y + 4, gem);
            graphics.fill(x + w - 4, y - 1, x + w + 1, y + 4, gem);
            graphics.fill(x - 1, y + h - 4, x + 4, y + h + 1, gem);
            graphics.fill(x + w - 4, y + h - 4, x + w + 1, y + h + 1, gem);
        }

        // Top rarity accent ribbon
        int ribbonH = compact ? 14 : 19;
        graphics.fill(x, y, x + w, y + 3, rarity);
        graphics.fill(x, y + 3, x + w, y + ribbonH, (rarity & 0x00FFFFFF) | (superRare ? 0x52000000 : (hovered ? 0x48000000 : 0x28000000)));

        // Rarity label centered in top ribbon
        String rLabel = card.rarityLabel() == null ? "" : card.rarityLabel();
        if (font.width(rLabel) > Math.max(12, w - 6)) {
            rLabel = font.plainSubstrByWidth(rLabel, Math.max(8, w - 10)) + "…";
        }
        int labelColor = superRare ? lerpArgb(0xFFFFF3B0, 0xFFFFB703, (float) pulse) : rarity;
        graphics.text(font, Component.literal(rLabel), x + (w - font.width(rLabel)) / 2, y + (compact ? 5 : 8), labelColor);

        // Large scaled Item Icon (scales gracefully down in multi-row grids!)
        ItemStack iconStack = resolveItemStack(card.itemId());
        float iconScale = compact ? (h < 100 ? 1.25f : 1.75f) : ((w >= 132) ? 3.0f : 2.5f);
        int iconPx = Math.round(16.0f * iconScale);
        int iconBoxY = y + ribbonH + (compact ? 4 : 7);
        int pad = compact ? 2 : 4;
        if (superRare) {
            int pedGlow = ((int) (0x44 + pulse * 0x38) << 24) | 0xFFB703;
            graphics.fill(
                    x + (w - iconPx) / 2 - pad - 2,
                    iconBoxY - pad - 2,
                    x + (w + iconPx) / 2 + pad + 2,
                    iconBoxY + iconPx + pad + 2,
                    pedGlow
            );
        }
        graphics.fill(
                x + (w - iconPx) / 2 - pad,
                iconBoxY - pad,
                x + (w + iconPx) / 2 + pad,
                iconBoxY + iconPx + pad,
                superRare ? 0x881A0610 : 0x44000000
        );

        graphics.pose().pushMatrix();
        graphics.pose().translate(x + (w - iconPx) / 2.0f, (float) iconBoxY);
        graphics.pose().scale(iconScale, iconScale);
        graphics.item(iconStack, 0, 0);
        graphics.pose().popMatrix();

        // Bold Card Title
        int textY = iconBoxY + iconPx + (compact ? 5 : 10);
        String name = card.name() == null ? "" : card.name();
        if (font.width(name) > Math.max(12, w - 8)) {
            name = font.plainSubstrByWidth(name, Math.max(8, w - 12)) + "…";
        }
        int titleColor = superRare ? 0xFFFFE599 : ((isRemoveMenuCard || isRemoveTarget) ? 0xFFFDA4AF : 0xFFFFFFFF);
        graphics.text(font, Component.literal(name), x + (w - font.width(name)) / 2, textY, titleColor);
        textY += compact ? 11 : 13;

        // Tagline + Buffs/Tradeoffs (fit cleanly above action pill)
        int btnH = compact ? 14 : 18;
        int btnY = y + h - btnH - (compact ? 4 : 7);
        int maxTextY = btnY - 4;
        int innerW = Math.max(20, w - 12);
        String tagline = card.tagline() == null ? "" : card.tagline();
        if (!tagline.isBlank() && textY + 9 <= maxTextY) {
            Component tagComp = Component.literal(tagline);
            graphics.textWithWordWrap(font, tagComp, x + 6, textY, innerW, superRare ? 0xFFFCA5A5 : 0xFF94A3B8);
            textY += font.wordWrapHeight(tagComp, innerW) + (compact ? 3 : 6);
        }

        if (!compact && textY + 4 < maxTextY) {
            graphics.fill(x + 10, textY, x + w - 10, textY + 1, superRare ? 0x66FFB703 : 0x2EFFFFFF);
            textY += 6;
        }

        // Green '+' Buff lines
        for (String b : card.buffs()) {
            if (textY + 9 > maxTextY) break;
            Component c = Component.literal("+ " + b);
            int cH = font.wordWrapHeight(c, innerW);
            if (textY + cH > maxTextY) break;
            graphics.textWithWordWrap(font, c, x + 6, textY, innerW, 0xFF4ADE80);
            textY += cH + 3;
        }

        // Red '-' Trade-off lines
        for (String t : card.tradeoffs()) {
            if (textY + 9 > maxTextY) break;
            Component c = Component.literal("- " + t);
            int cH = font.wordWrapHeight(c, innerW);
            if (textY + cH > maxTextY) break;
            graphics.textWithWordWrap(font, c, x + 6, textY, innerW, 0xFFF87171);
            textY += cH + 3;
        }

        // Bottom Action Button Pill
        int btnBg = hovered ? rarity : (superRare ? 0xFF4A1328 : ((isRemoveMenuCard || isRemoveTarget) ? 0xFF4C1422 : 0xFF1E293B));
        int btnTxtColor = hovered ? 0xFF070B14 : (superRare ? 0xFFFFF3B0 : 0xFFF1F5F9);
        graphics.fill(x + 6, btnY, x + w - 6, btnY + btnH, btnBg);
        String keyPrefix = (index < 9) ? ("[" + (index + 1) + "] ") : "";
        String btnTxt;
        if (isBackCard) {
            btnTxt = "[ESC] BACK";
        } else if (isRemoveMenuCard) {
            btnTxt = keyPrefix + (payload.yourPerks().isEmpty() ? "NONE YET" : "REMOVE");
        } else if (isRemoveTarget) {
            btnTxt = keyPrefix + "REMOVE";
        } else if (superRare) {
            btnTxt = keyPrefix + "CLAIM CURSE";
        } else {
            btnTxt = keyPrefix + (compact ? "SELECT" : "SELECT CARD");
        }
        if (font.width(btnTxt) > Math.max(12, w - 16)) {
            btnTxt = font.plainSubstrByWidth(btnTxt, Math.max(8, w - 20)) + "…";
        }
        graphics.text(font, Component.literal(btnTxt), x + (w - font.width(btnTxt)) / 2, btnY + (compact ? 3 : 5), btnTxtColor);

        // Orbiting glowing ember/star sparks around the perimeter of SUPER RARE cards!
        if (superRare) {
            int sparkCount = 10;
            double perim = 2.0 * (w + h + 16);
            for (int s = 0; s < sparkCount; s++) {
                double dist = ((nowSec * 52.0 + s * (perim / sparkCount) + index * 37.0) % perim);
                double sx;
                double sy;
                double topLen = w + 8;
                double sideLen = h + 8;
                if (dist < topLen) {
                    sx = x - 4 + dist;
                    sy = y - 4;
                } else if (dist < topLen + sideLen) {
                    sx = x + w + 4;
                    sy = y - 4 + (dist - topLen);
                } else if (dist < 2 * topLen + sideLen) {
                    sx = x + w + 4 - (dist - topLen - sideLen);
                    sy = y + h + 4;
                } else {
                    sx = x - 4;
                    sy = y + h + 4 - (dist - 2 * topLen - sideLen);
                }
                double twinkle = 0.5 + 0.5 * Math.sin(nowSec * 9.0 + s * 2.1);
                int alpha = (int) (0x80 + twinkle * 0x7F);
                int sparkColor = (alpha << 24) | ((s % 2 == 0) ? 0xFFF3B0 : 0xFF4D6D);
                int px = (int) Math.round(sx);
                int py = (int) Math.round(sy);
                int sz = twinkle > 0.65 ? 2 : 1;
                graphics.fill(px - sz, py - sz, px + sz, py + sz, sparkColor);
            }
        }
    }

    private static int lerpArgb(int c1, int c2, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int a = Math.round(((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = Math.round(((c1 >>> 16) & 0xFF) + (((c2 >>> 16) & 0xFF) - ((c1 >>> 16) & 0xFF)) * t);
        int g = Math.round(((c1 >>> 8) & 0xFF) + (((c2 >>> 8) & 0xFF) - ((c1 >>> 8) & 0xFF)) * t);
        int b = Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void renderBuildPanel(
            GuiGraphicsExtractor graphics,
            Font font,
            int x,
            int y,
            int w,
            int h,
            String title,
            int titleColor,
            List<String> perks
    ) {
        graphics.fill(x, y, x + w, y + h, 0xCC0F172A);
        graphics.fill(x, y, x + 3, y + h, titleColor);
        graphics.text(font, Component.literal(title), x + 8, y + 4, titleColor);

        String listStr = (perks == null || perks.isEmpty()) ? "None yet" : String.join(" • ", perks);
        int maxW = Math.max(16, w - 14);
        if (font.width(listStr) > maxW) {
            listStr = font.plainSubstrByWidth(listStr, Math.max(8, maxW - 8)) + "…";
        }
        graphics.text(font, Component.literal(listStr), x + 8, y + 17, (perks == null || perks.isEmpty()) ? 0xFF64748B : 0xFFE2E8F0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if ((event.button() == 0 || event.button() == 1) && canClickNow()) {
            if (!isRemovalSubScreen() && isInside(event.x(), event.y(), rerollBtnX(), rerollBtnY(), rerollBtnWidth(), rerollBtnHeight())) {
                sendReroll();
                return true;
            }
            List<RoundsCardOfferPayload.CardEntry> cards = payload.cards();
            int total = cards.size();
            for (int i = 0; i < total; i++) {
                int cx = cardX(i, total);
                int cy = cardY(i);
                if (isInside(event.x(), event.y(), cx - 2, cy - 8, cardWidth + 4, cardHeight + 10)) {
                    sendPick(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        // ESC (256) returns to normal draft if currently in Remove Upgrade picker!
        if (canClickNow() && key == 256) {
            List<RoundsCardOfferPayload.CardEntry> cards = payload.cards();
            if (!cards.isEmpty() && "__back_to_draft__".equals(cards.get(cards.size() - 1).id())) {
                sendPick(cards.size() - 1);
                return true;
            }
        }
        // 'R' (GLFW 82) triggers once-per-match Reroll All Cards!
        if (canClickNow() && key == 82 && !isRemovalSubScreen()) {
            sendReroll();
            return true;
        }
        // GLFW keys '1' (49) through '9' (57)
        if (canClickNow() && key >= 49 && key <= 57) {
            int idx = key - 49;
            if (idx < payload.cards().size()) {
                sendPick(idx);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private void sendReroll() {
        Minecraft mc = Minecraft.getInstance();
        if (payload.rerollsRemaining() <= 0) {
            transientNotice = "You already used your 1 free Reroll for this match!";
            transientNoticeUntilMs = System.currentTimeMillis() + 2000L;
            try {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.65f));
            } catch (Exception ignored) {}
            return;
        }
        pickSentAtMs = System.currentTimeMillis();
        try {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.45f));
        } catch (Exception ignored) {}

        boolean sentPacket = false;
        try {
            if (ClientPlayNetworking.canSend(RoundsCardPickPayload.TYPE)) {
                ClientPlayNetworking.send(new RoundsCardPickPayload(RoundsCardPickPayload.ACTION_REROLL));
                sentPacket = true;
            }
        } catch (Exception ignored) {}

        if (!sentPacket && mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("rounds reroll");
        }
    }

    private void sendPick(int index) {
        Minecraft mc = Minecraft.getInstance();
        if (index >= 0 && index < payload.cards().size()) {
            RoundsCardOfferPayload.CardEntry chosen = payload.cards().get(index);
            if ("__remove_upgrade__".equals(chosen.id()) && payload.yourPerks().isEmpty()) {
                transientNotice = "You don't have any upgrades to remove yet — pick an upgrade first!";
                transientNoticeUntilMs = System.currentTimeMillis() + 2200L;
                try {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.65f));
                } catch (Exception ignored) {}
                return;
            }
        }

        pickSentAtMs = System.currentTimeMillis();
        try {
            boolean pickedSuperRare = index >= 0 && index < payload.cards().size() && payload.cards().get(index).superRare();
            if (pickedSuperRare) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.15f));
            } else {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
            }
        } catch (Exception ignored) {}

        // Dual-path bulletproof dispatch: C2S custom packet OR direct /rounds pick command fallback!
        boolean sentPacket = false;
        try {
            if (ClientPlayNetworking.canSend(RoundsCardPickPayload.TYPE)) {
                ClientPlayNetworking.send(new RoundsCardPickPayload(index));
                sentPacket = true;
            }
        } catch (Exception ignored) {}

        if (!sentPacket && mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("rounds pick " + (index + 1));
        }
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static ItemStack resolveItemStack(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return new ItemStack(Items.ENCHANTED_BOOK);
        }
        Identifier parsed = Identifier.tryParse(itemId);
        if (parsed == null) {
            return new ItemStack(Items.ENCHANTED_BOOK);
        }
        Item item = BuiltInRegistries.ITEM.getValue(parsed);
        return item == Items.AIR ? new ItemStack(Items.ENCHANTED_BOOK) : new ItemStack(item);
    }
}
