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
 * Custom mouse-unlocked <b>ROUNDS Perk Card Picker</b> screen.
 * <p>
 * Unlocks the player's mouse cursor, renders 2–5 collectible rarity-styled Perk Cards with
 * hover lift, scaled 2× item icons, green {@code +} buffs, red {@code -} trade-offs, a smooth
 * countdown progress bar, and a bottom <b>Your Perks vs Opponent's Perks</b> public build bar!
 */
public final class RoundsCardScreen extends Screen {

    private RoundsCardOfferPayload payload;
    private int cardWidth = 112;
    private int cardHeight = 158;
    private int cardGap = 12;
    private int cardsStartX = 0;
    private int cardsTopY = 0;
    private boolean pickSent = false;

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
    }

    public static void closeIfOpen(Minecraft mc) {
        if (mc != null && mc.gui != null && mc.gui.screen() instanceof RoundsCardScreen) {
            mc.gui.setScreen(null);
        }
    }

    private void updatePayload(RoundsCardOfferPayload next) {
        // Re-enable picking if the server rolled a new card hand (e.g., multi-perk draft)
        if (!next.cards().equals(this.payload.cards())) {
            this.pickSent = false;
        }
        this.payload = next;
        recomputeLayout();
    }

    @Override
    protected void init() {
        super.init();
        recomputeLayout();
    }

    private void recomputeLayout() {
        int n = Math.max(1, payload.cards().size());
        this.cardGap = (n >= 5) ? 7 : 12;
        int maxAllowedW = Math.max(76, (this.width - 32 - (n - 1) * cardGap) / n);
        this.cardWidth = Math.min(118, maxAllowedW);
        this.cardHeight = Math.min(164, Math.max(132, this.height - 122));
        int totalW = n * cardWidth + (n - 1) * cardGap;
        this.cardsStartX = (this.width - totalW) / 2;
        this.cardsTopY = Math.max(46, (this.height - cardHeight - 44) / 2 + 6);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        recomputeLayout();
        Font font = this.font;

        // 1. Sleek translucent dark backdrop
        graphics.fillGradient(0, 0, this.width, this.height, 0xCC060913, 0xDC0B1120);

        // 2. Header title + subtitle + animated countdown bar
        int centerX = this.width / 2;
        String header = payload.headerTitle();
        int hw = font.width(header);
        graphics.text(font, Component.literal(header), centerX - hw / 2, 12, 0xFFFFD166);

        String sub = payload.subtitle();
        int sw = font.width(sub);
        graphics.text(font, Component.literal(sub), centerX - sw / 2, 24, 0xFF94A3B8);

        int barW = Math.min(260, this.width - 48);
        int barX = centerX - barW / 2;
        int barY = 36;
        float ratio = Math.max(0.0f, Math.min(1.0f, payload.remainingSeconds() / (float) Math.max(1, payload.maxSeconds())));
        int barColor = ratio > 0.5f ? 0xFF34D399 : (ratio > 0.25f ? 0xFFFBBF24 : 0xFFEF4444);
        graphics.fill(barX, barY, barX + barW, barY + 5, 0xFF1E293B);
        graphics.fill(barX, barY, barX + (int) (barW * ratio), barY + 5, barColor);
        graphics.outline(barX, barY, barW, 5, 0x66FFFFFF);

        String timerTxt = payload.remainingSeconds() + "s";
        graphics.text(font, Component.literal(timerTxt), barX + barW + 6, barY - 1, barColor);

        // 3. Render Perk Cards side by side
        List<RoundsCardOfferPayload.CardEntry> cards = payload.cards();
        for (int i = 0; i < cards.size(); i++) {
            RoundsCardOfferPayload.CardEntry card = cards.get(i);
            int cx = cardsStartX + i * (cardWidth + cardGap);
            int cy = cardsTopY;
            boolean hovered = isInside(mouseX, mouseY, cx, cy, cardWidth, cardHeight);
            int drawY = hovered ? cy - 6 : cy;
            renderCard(graphics, font, card, i, cx, drawY, cardWidth, cardHeight, hovered);
        }

        // 4. Bottom Public Builds Strip (Your Perks vs Opponent's Perks)
        int stripH = 38;
        int stripY = this.height - stripH - 8;
        int halfW = Math.min(230, (this.width - 36) / 2);
        int leftX = centerX - halfW - 6;
        int rightX = centerX + 6;

        renderBuildPanel(graphics, font, leftX, stripY, halfW, stripH, "YOUR PERKS", 0xFFFBBF24, payload.yourPerks());
        String oppLabel = (payload.opponentName().isBlank() ? "OPPONENT" : payload.opponentName().toUpperCase()) + "'S PERKS";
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
        int rarity = card.rarityArgb();
        int rarityDim = (rarity & 0x00FFFFFF) | 0x44000000;
        int bgTop = hovered ? 0xF51E293B : 0xEB111827;
        int bgBot = hovered ? 0xF50F172A : 0xEB090D16;

        // Outer glow shadow when hovered
        if (hovered) {
            graphics.fill(x - 3, y - 3, x + w + 3, y + h + 3, rarityDim);
        }

        // Card body + top rarity banner
        graphics.fillGradient(x, y, x + w, y + h, bgTop, bgBot);
        graphics.fill(x, y, x + w, y + 14, (rarity & 0x00FFFFFF) | (hovered ? 0x55000000 : 0x33000000));
        graphics.outline(x, y, w, h, hovered ? 0xFFFFFFFF : rarity);
        if (hovered) {
            graphics.outline(x - 1, y - 1, w + 2, h + 2, rarity);
        }

        // Rarity label centered in top banner
        String rLabel = card.rarityLabel();
        int rlw = font.width(rLabel);
        graphics.text(font, Component.literal(rLabel), x + (w - rlw) / 2, y + 3, rarity);

        // Item icon (scaled 2x cleanly using Matrix3x2fStack!)
        ItemStack iconStack = resolveItemStack(card.itemId());
        int iconBoxY = y + 20;
        graphics.fill(x + w / 2 - 18, iconBoxY - 2, x + w / 2 + 18, iconBoxY + 34, 0x55000000);
        graphics.outline(x + w / 2 - 18, iconBoxY - 2, 36, 36, rarityDim);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x + w / 2.0f - 16.0f, iconBoxY);
        graphics.pose().scale(2.0f, 2.0f);
        graphics.item(iconStack, 0, 0);
        graphics.pose().popMatrix();

        // Card Title
        int textY = iconBoxY + 38;
        String name = card.name();
        int nw = font.width(name);
        graphics.text(font, Component.literal(name), x + (w - nw) / 2, textY, 0xFFFFFFFF);
        textY += 11;

        // Tagline
        int innerW = w - 10;
        if (!card.tagline().isBlank()) {
            graphics.textWithWordWrap(font, Component.literal(card.tagline()), x + 5, textY, innerW, 0xFF94A3B8);
            textY += font.wordWrapHeight(Component.literal(card.tagline()), innerW) + 4;
        }

        // Divider
        graphics.fill(x + 6, textY, x + w - 6, textY + 1, 0x33FFFFFF);
        textY += 4;

        // Green '+' Buff lines
        int maxTextY = y + h - 22;
        for (String b : card.buffs()) {
            if (textY >= maxTextY) break;
            Component c = Component.literal("+ " + b);
            graphics.textWithWordWrap(font, c, x + 5, textY, innerW, 0xFF4ADE80);
            textY += font.wordWrapHeight(c, innerW) + 2;
        }

        // Red '-' Trade-off lines
        for (String t : card.tradeoffs()) {
            if (textY >= maxTextY) break;
            Component c = Component.literal("- " + t);
            graphics.textWithWordWrap(font, c, x + 5, textY, innerW, 0xFFF87171);
            textY += font.wordWrapHeight(c, innerW) + 2;
        }

        // Bottom click button pill
        int btnY = y + h - 18;
        int btnBg = hovered ? rarity : 0xFF1E293B;
        int btnTxtColor = hovered ? 0xFF090D16 : 0xFFE2E8F0;
        graphics.fill(x + 6, btnY, x + w - 6, btnY + 13, btnBg);
        String btnTxt = "[" + (index + 1) + "] PICK";
        int bw = font.width(btnTxt);
        graphics.text(font, Component.literal(btnTxt), x + (w - bw) / 2, btnY + 3, btnTxtColor);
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
        graphics.fill(x, y, x + w, y + h, 0xC80F172A);
        graphics.outline(x, y, w, h, (titleColor & 0x00FFFFFF) | 0x66000000);
        graphics.text(font, Component.literal(title), x + 6, y + 4, titleColor);

        String listStr = perks.isEmpty() ? "None yet" : String.join(" • ", perks);
        int maxW = w - 12;
        if (font.width(listStr) > maxW) {
            listStr = font.plainSubstrByWidth(listStr, maxW - 8) + "…";
        }
        graphics.text(font, Component.literal(listStr), x + 6, y + 17, perks.isEmpty() ? 0xFF64748B : 0xFFE2E8F0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0 && !pickSent) {
            List<RoundsCardOfferPayload.CardEntry> cards = payload.cards();
            for (int i = 0; i < cards.size(); i++) {
                int cx = cardsStartX + i * (cardWidth + cardGap);
                int cy = cardsTopY;
                if (isInside(event.x(), event.y(), cx, cy - 8, cardWidth, cardHeight + 8)) {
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
        // GLFW keys '1' (49) through '5' (53)
        if (!pickSent && key >= 49 && key <= 53) {
            int idx = key - 49;
            if (idx < payload.cards().size()) {
                sendPick(idx);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private void sendPick(int index) {
        pickSent = true;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
        ClientPlayNetworking.send(new RoundsCardPickPayload(index));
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
