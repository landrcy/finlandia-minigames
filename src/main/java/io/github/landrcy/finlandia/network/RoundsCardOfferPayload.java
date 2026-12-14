package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-to-client payload that opens, refreshes, or closes the custom mouse-unlocked
 * <b>ROUNDS Perk Card Picker</b> screen with rarity-styled cards and public perk histories.
 */
public record RoundsCardOfferPayload(
        boolean open,
        String headerTitle,
        String subtitle,
        int remainingSeconds,
        int maxSeconds,
        List<CardEntry> cards,
        List<String> yourPerks,
        String opponentName,
        List<String> opponentPerks,
        int rerollsRemaining
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("rounds_cards");
    public static final Type<RoundsCardOfferPayload> TYPE = new Type<>(ID);

    public record CardEntry(
            String id,
            String name,
            String rarityLabel,
            int rarityArgb,
            String itemId,
            String tagline,
            List<String> buffs,
            List<String> tradeoffs,
            boolean superRare
    ) {}

    public static RoundsCardOfferPayload closePacket() {
        return new RoundsCardOfferPayload(false, "", "", 0, 1, List.of(), List.of(), "", List.of(), 0);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsCardOfferPayload> CODEC = StreamCodec.of(
            RoundsCardOfferPayload::write,
            RoundsCardOfferPayload::read
    );

    private static final int MAX_CARDS = 64;
    private static final int MAX_LINE_ITEMS = 8;
    private static final int MAX_PERK_LIST = 64;

    private static void writeSafeUtf(RegistryFriendlyByteBuf buf, String value, int maxLen) {
        String safe = value == null ? "" : value;
        if (safe.length() > maxLen) {
            safe = safe.substring(0, Math.max(0, maxLen - 1)) + "…";
        }
        buf.writeUtf(safe, maxLen);
    }

    private static void write(RegistryFriendlyByteBuf buf, RoundsCardOfferPayload p) {
        buf.writeBoolean(p.open());
        writeSafeUtf(buf, p.headerTitle(), 128);
        writeSafeUtf(buf, p.subtitle(), 256);
        buf.writeVarInt(Math.max(0, p.remainingSeconds()));
        buf.writeVarInt(Math.max(0, p.maxSeconds()));
        List<CardEntry> cards = p.cards() == null ? List.of() : p.cards();
        int cardCount = Math.min(cards.size(), MAX_CARDS);
        buf.writeVarInt(cardCount);
        for (int i = 0; i < cardCount; i++) {
            CardEntry c = cards.get(i);
            writeSafeUtf(buf, c.id(), 96);
            writeSafeUtf(buf, c.name(), 96);
            writeSafeUtf(buf, c.rarityLabel(), 64);
            buf.writeInt(c.rarityArgb());
            writeSafeUtf(buf, c.itemId(), 96);
            writeSafeUtf(buf, c.tagline(), 160);
            List<String> buffs = c.buffs() == null ? List.of() : c.buffs();
            int buffCount = Math.min(buffs.size(), MAX_LINE_ITEMS);
            buf.writeVarInt(buffCount);
            for (int b = 0; b < buffCount; b++) {
                writeSafeUtf(buf, buffs.get(b), 160);
            }
            List<String> tradeoffs = c.tradeoffs() == null ? List.of() : c.tradeoffs();
            int tradeCount = Math.min(tradeoffs.size(), MAX_LINE_ITEMS);
            buf.writeVarInt(tradeCount);
            for (int t = 0; t < tradeCount; t++) {
                writeSafeUtf(buf, tradeoffs.get(t), 160);
            }
            buf.writeBoolean(c.superRare());
        }
        List<String> yourPerks = p.yourPerks() == null ? List.of() : p.yourPerks();
        int yourCount = Math.min(yourPerks.size(), MAX_PERK_LIST);
        buf.writeVarInt(yourCount);
        for (int i = 0; i < yourCount; i++) {
            writeSafeUtf(buf, yourPerks.get(i), 256);
        }
        writeSafeUtf(buf, p.opponentName(), 96);
        List<String> oppPerks = p.opponentPerks() == null ? List.of() : p.opponentPerks();
        int oppCount = Math.min(oppPerks.size(), MAX_PERK_LIST);
        buf.writeVarInt(oppCount);
        for (int i = 0; i < oppCount; i++) {
            writeSafeUtf(buf, oppPerks.get(i), 256);
        }
        buf.writeVarInt(Math.max(0, p.rerollsRemaining()));
    }

    private static RoundsCardOfferPayload read(RegistryFriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        String headerTitle = buf.readUtf(128);
        String subtitle = buf.readUtf(256);
        int remainingSeconds = Math.max(0, buf.readVarInt());
        int maxSeconds = Math.max(0, buf.readVarInt());
        int cardCount = Math.max(0, Math.min(buf.readVarInt(), MAX_CARDS));
        List<CardEntry> cards = new ArrayList<>(cardCount);
        for (int i = 0; i < cardCount; i++) {
            String id = buf.readUtf(96);
            String name = buf.readUtf(96);
            String rarityLabel = buf.readUtf(64);
            int rarityArgb = buf.readInt();
            String itemId = buf.readUtf(96);
            String tagline = buf.readUtf(160);
            int buffCount = Math.max(0, Math.min(buf.readVarInt(), MAX_LINE_ITEMS));
            List<String> buffs = new ArrayList<>(buffCount);
            for (int b = 0; b < buffCount; b++) {
                buffs.add(buf.readUtf(160));
            }
            int tradeCount = Math.max(0, Math.min(buf.readVarInt(), MAX_LINE_ITEMS));
            List<String> tradeoffs = new ArrayList<>(tradeCount);
            for (int t = 0; t < tradeCount; t++) {
                tradeoffs.add(buf.readUtf(160));
            }
            boolean superRare = buf.readBoolean();
            cards.add(new CardEntry(id, name, rarityLabel, rarityArgb, itemId, tagline, buffs, tradeoffs, superRare));
        }
        int yourCount = Math.max(0, Math.min(buf.readVarInt(), MAX_PERK_LIST));
        List<String> yourPerks = new ArrayList<>(yourCount);
        for (int i = 0; i < yourCount; i++) {
            yourPerks.add(buf.readUtf(256));
        }
        String opponentName = buf.readUtf(96);
        int oppCount = Math.max(0, Math.min(buf.readVarInt(), MAX_PERK_LIST));
        List<String> opponentPerks = new ArrayList<>(oppCount);
        for (int i = 0; i < oppCount; i++) {
            opponentPerks.add(buf.readUtf(256));
        }
        int rerollsRemaining = Math.max(0, buf.readVarInt());
        return new RoundsCardOfferPayload(
                open, headerTitle, subtitle, remainingSeconds, maxSeconds,
                cards, yourPerks, opponentName, opponentPerks, rerollsRemaining
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
