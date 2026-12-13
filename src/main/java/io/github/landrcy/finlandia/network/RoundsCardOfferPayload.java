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
        List<String> opponentPerks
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
        return new RoundsCardOfferPayload(false, "", "", 0, 1, List.of(), List.of(), "", List.of());
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsCardOfferPayload> CODEC = StreamCodec.of(
            RoundsCardOfferPayload::write,
            RoundsCardOfferPayload::read
    );

    private static void write(RegistryFriendlyByteBuf buf, RoundsCardOfferPayload p) {
        buf.writeBoolean(p.open());
        buf.writeUtf(p.headerTitle(), 96);
        buf.writeUtf(p.subtitle(), 128);
        buf.writeVarInt(p.remainingSeconds());
        buf.writeVarInt(p.maxSeconds());
        buf.writeVarInt(p.cards().size());
        for (CardEntry c : p.cards()) {
            buf.writeUtf(c.id(), 48);
            buf.writeUtf(c.name(), 48);
            buf.writeUtf(c.rarityLabel(), 32);
            buf.writeInt(c.rarityArgb());
            buf.writeUtf(c.itemId(), 64);
            buf.writeUtf(c.tagline(), 96);
            buf.writeVarInt(c.buffs().size());
            for (String b : c.buffs()) {
                buf.writeUtf(b, 96);
            }
            buf.writeVarInt(c.tradeoffs().size());
            for (String t : c.tradeoffs()) {
                buf.writeUtf(t, 96);
            }
            buf.writeBoolean(c.superRare());
        }
        buf.writeVarInt(p.yourPerks().size());
        for (String yp : p.yourPerks()) {
            buf.writeUtf(yp, 64);
        }
        buf.writeUtf(p.opponentName(), 48);
        buf.writeVarInt(p.opponentPerks().size());
        for (String op : p.opponentPerks()) {
            buf.writeUtf(op, 64);
        }
    }

    private static RoundsCardOfferPayload read(RegistryFriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        String headerTitle = buf.readUtf(96);
        String subtitle = buf.readUtf(128);
        int remainingSeconds = Math.max(0, buf.readVarInt());
        int maxSeconds = Math.max(0, buf.readVarInt());
        int cardCount = Math.min(buf.readVarInt(), 64);
        List<CardEntry> cards = new ArrayList<>(cardCount);
        for (int i = 0; i < cardCount; i++) {
            String id = buf.readUtf(48);
            String name = buf.readUtf(48);
            String rarityLabel = buf.readUtf(32);
            int rarityArgb = buf.readInt();
            String itemId = buf.readUtf(64);
            String tagline = buf.readUtf(96);
            int buffCount = Math.min(buf.readVarInt(), 8);
            List<String> buffs = new ArrayList<>(buffCount);
            for (int b = 0; b < buffCount; b++) {
                buffs.add(buf.readUtf(96));
            }
            int tradeCount = Math.min(buf.readVarInt(), 8);
            List<String> tradeoffs = new ArrayList<>(tradeCount);
            for (int t = 0; t < tradeCount; t++) {
                tradeoffs.add(buf.readUtf(96));
            }
            boolean superRare = buf.readBoolean();
            cards.add(new CardEntry(id, name, rarityLabel, rarityArgb, itemId, tagline, buffs, tradeoffs, superRare));
        }
        int yourCount = Math.min(buf.readVarInt(), 32);
        List<String> yourPerks = new ArrayList<>(yourCount);
        for (int i = 0; i < yourCount; i++) {
            yourPerks.add(buf.readUtf(64));
        }
        String opponentName = buf.readUtf(48);
        int oppCount = Math.min(buf.readVarInt(), 32);
        List<String> opponentPerks = new ArrayList<>(oppCount);
        for (int i = 0; i < oppCount; i++) {
            opponentPerks.add(buf.readUtf(64));
        }
        return new RoundsCardOfferPayload(
                open, headerTitle, subtitle, remainingSeconds, maxSeconds,
                cards, yourPerks, opponentName, opponentPerks
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
