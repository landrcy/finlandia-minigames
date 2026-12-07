package io.github.landrcy.finlandia.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Hypixel-style {@code /party} system with a dedicated Party Leader:
 * invite (clickable Accept/Decline), accept, decline, leave (auto-promotes next member),
 * kick, promote, disband, list, warp, party chat, and automatic team grouping in Bed Wars.
 */
public final class PartyManager {

    private static final long INVITE_TTL_MS = 60_000L;
    private static final int MAX_PARTY_SIZE = 16;

    public static final class Party {
        private UUID leader;
        private final LinkedHashSet<UUID> members = new LinkedHashSet<>();

        public Party(UUID leader) {
            this.leader = leader;
            this.members.add(leader);
        }

        public UUID getLeader() {
            return leader;
        }

        public void setLeader(UUID newLeader) {
            if (members.contains(newLeader)) {
                this.leader = newLeader;
            }
        }

        public Set<UUID> getMembers() {
            return Collections.unmodifiableSet(members);
        }

        public int size() {
            return members.size();
        }

        public boolean isLeader(UUID uuid) {
            return leader.equals(uuid);
        }

        private void addMember(UUID uuid) {
            members.add(uuid);
        }

        private boolean removeMember(UUID uuid) {
            return members.remove(uuid);
        }
    }

    private record PendingInvite(UUID leaderUuid, String leaderName, long expiresAtMs) {}

    private final Map<UUID, Party> partyByMember = new HashMap<>();
    private final Map<UUID, PendingInvite> pendingInvites = new HashMap<>();

    public Optional<Party> getPartyOf(UUID uuid) {
        return Optional.ofNullable(partyByMember.get(uuid));
    }

    public Party getParty(UUID uuid) {
        return partyByMember.get(uuid);
    }

    public boolean isInParty(UUID uuid) {
        return partyByMember.containsKey(uuid);
    }

    public boolean isPartyLeader(UUID uuid) {
        Party p = partyByMember.get(uuid);
        return p != null && p.isLeader(uuid);
    }

    public boolean isLeader(UUID uuid) {
        return isPartyLeader(uuid);
    }

    public List<UUID> getPartyMembersOrdered(UUID uuid) {
        Party p = partyByMember.get(uuid);
        if (p == null) {
            return List.of(uuid);
        }
        return new ArrayList<>(p.getMembers());
    }

    public boolean invite(ServerPlayer sender, ServerPlayer target, MinecraftServer server) {
        if (sender.getUUID().equals(target.getUUID())) {
            sender.sendSystemMessage(prefix().append(Component.literal("You can't invite yourself to a party!").withStyle(ChatFormatting.RED)));
            return false;
        }
        Party party = partyByMember.get(sender.getUUID());
        if (party != null && !party.isLeader(sender.getUUID())) {
            sender.sendSystemMessage(prefix().append(Component.literal("Only the Party Leader can invite players!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (party == null) {
            party = new Party(sender.getUUID());
            partyByMember.put(sender.getUUID(), party);
            sender.sendSystemMessage(prefix()
                    .append(Component.literal("Created a new party! You are the ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("★ Party Leader").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(".").withStyle(ChatFormatting.GREEN)));
        }
        if (party.getMembers().contains(target.getUUID())) {
            sender.sendSystemMessage(prefix().append(Component.literal(target.getName().getString() + " is already in your party!").withStyle(ChatFormatting.YELLOW)));
            return false;
        }
        if (party.size() >= MAX_PARTY_SIZE) {
            sender.sendSystemMessage(prefix().append(Component.literal("Your party is full (" + MAX_PARTY_SIZE + "/" + MAX_PARTY_SIZE + ")!").withStyle(ChatFormatting.RED)));
            return false;
        }

        String leaderName = sender.getName().getString();
        pendingInvites.put(target.getUUID(), new PendingInvite(sender.getUUID(), leaderName, System.currentTimeMillis() + INVITE_TTL_MS));

        broadcast(party, server, Component.literal(leaderName).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(" invited ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(target.getName().getString()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" to the party (expires in 60s).").withStyle(ChatFormatting.YELLOW)));

        Component acceptBtn = Component.literal("[ACCEPT]")
                .withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent.RunCommand("/party accept " + leaderName)));
        Component declineBtn = Component.literal("[DECLINE]")
                .withStyle(s -> s.withColor(ChatFormatting.RED).withBold(true)
                        .withClickEvent(new ClickEvent.RunCommand("/party decline " + leaderName)));

        target.sendSystemMessage(prefix()
                .append(Component.literal(leaderName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" invited you to their party! ").withStyle(ChatFormatting.YELLOW))
                .append(acceptBtn)
                .append(Component.literal(" "))
                .append(declineBtn));
        SoundHelper.play(target, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.35f);
        return true;
    }

    public boolean accept(ServerPlayer player, String optionalLeaderName, MinecraftServer server) {
        PendingInvite inv = pendingInvites.get(player.getUUID());
        if (inv == null || System.currentTimeMillis() > inv.expiresAtMs()) {
            pendingInvites.remove(player.getUUID());
            player.sendSystemMessage(prefix().append(Component.literal("You have no pending party invite!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (optionalLeaderName != null && !optionalLeaderName.isBlank()
                && !inv.leaderName().equalsIgnoreCase(optionalLeaderName.trim())) {
            player.sendSystemMessage(prefix().append(Component.literal("No pending invite from " + optionalLeaderName + ".").withStyle(ChatFormatting.RED)));
            return false;
        }
        Party targetParty = partyByMember.get(inv.leaderUuid());
        if (targetParty == null) {
            pendingInvites.remove(player.getUUID());
            player.sendSystemMessage(prefix().append(Component.literal("That party no longer exists!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (targetParty.size() >= MAX_PARTY_SIZE) {
            pendingInvites.remove(player.getUUID());
            player.sendSystemMessage(prefix().append(Component.literal("That party is full!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (partyByMember.containsKey(player.getUUID())) {
            leave(player, server, true);
        }

        pendingInvites.remove(player.getUUID());
        targetParty.addMember(player.getUUID());
        partyByMember.put(player.getUUID(), targetParty);

        broadcast(targetParty, server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .append(Component.literal(" joined the party! (" + targetParty.size() + " members)").withStyle(ChatFormatting.YELLOW)));
        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
        return true;
    }

    public boolean decline(ServerPlayer player, String optionalLeaderName, MinecraftServer server) {
        PendingInvite inv = pendingInvites.remove(player.getUUID());
        if (inv == null || System.currentTimeMillis() > inv.expiresAtMs()) {
            player.sendSystemMessage(prefix().append(Component.literal("You have no pending party invite to decline.").withStyle(ChatFormatting.GRAY)));
            return false;
        }
        player.sendSystemMessage(prefix().append(Component.literal("Declined " + inv.leaderName() + "'s party invite.").withStyle(ChatFormatting.YELLOW)));
        ServerPlayer leader = server.getPlayerList().getPlayer(inv.leaderUuid());
        if (leader != null) {
            leader.sendSystemMessage(prefix().append(Component.literal(player.getName().getString() + " declined your party invite.").withStyle(ChatFormatting.RED)));
        }
        return true;
    }

    public boolean leave(ServerPlayer player, MinecraftServer server) {
        return leave(player, server, false);
    }

    private boolean leave(ServerPlayer player, MinecraftServer server, boolean silentSelf) {
        Party party = partyByMember.remove(player.getUUID());
        if (party == null) {
            if (!silentSelf) {
                player.sendSystemMessage(prefix().append(Component.literal("You are not in a party!").withStyle(ChatFormatting.RED)));
            }
            return false;
        }
        boolean wasLeader = party.isLeader(player.getUUID());
        party.removeMember(player.getUUID());
        if (!silentSelf) {
            player.sendSystemMessage(prefix().append(Component.literal("You left the party.").withStyle(ChatFormatting.YELLOW)));
        }
        if (party.size() <= 0) {
            return true;
        }
        broadcast(party, server, Component.literal(player.getName().getString()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                .append(Component.literal(" left the party.").withStyle(ChatFormatting.RED)));
        if (wasLeader) {
            UUID nextLeader = party.getMembers().iterator().next();
            party.setLeader(nextLeader);
            String newLeaderName = resolveName(nextLeader, server);
            broadcast(party, server, Component.literal("★ " + newLeaderName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(" is now the Party Leader!").withStyle(ChatFormatting.YELLOW)));
        }
        return true;
    }

    public boolean kick(ServerPlayer leader, ServerPlayer target, MinecraftServer server) {
        Party party = partyByMember.get(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal("Only the Party Leader can kick members!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (leader.getUUID().equals(target.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal("Use /party leave or /party disband instead of kicking yourself.").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (!party.removeMember(target.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal(target.getName().getString() + " is not in your party!").withStyle(ChatFormatting.RED)));
            return false;
        }
        partyByMember.remove(target.getUUID());
        target.sendSystemMessage(prefix().append(Component.literal("You were kicked from the party by " + leader.getName().getString() + ".").withStyle(ChatFormatting.RED)));
        broadcast(party, server, Component.literal(target.getName().getString()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal(" was kicked from the party.").withStyle(ChatFormatting.YELLOW)));
        return true;
    }

    public boolean promote(ServerPlayer leader, ServerPlayer newLeader, MinecraftServer server) {
        Party party = partyByMember.get(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal("Only the Party Leader can promote another player!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (!party.getMembers().contains(newLeader.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal(newLeader.getName().getString() + " is not in your party!").withStyle(ChatFormatting.RED)));
            return false;
        }
        if (party.isLeader(newLeader.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal("You are already the Party Leader!").withStyle(ChatFormatting.YELLOW)));
            return false;
        }
        party.setLeader(newLeader.getUUID());
        broadcast(party, server, Component.literal(leader.getName().getString()).withStyle(ChatFormatting.AQUA)
                .append(Component.literal(" promoted ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("★ " + newLeader.getName().getString()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" to Party Leader!").withStyle(ChatFormatting.YELLOW)));
        return true;
    }

    public boolean disband(ServerPlayer leader, MinecraftServer server) {
        Party party = partyByMember.get(leader.getUUID());
        if (party == null || !party.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(prefix().append(Component.literal("Only the Party Leader can disband the party!").withStyle(ChatFormatting.RED)));
            return false;
        }
        List<UUID> snapshot = new ArrayList<>(party.getMembers());
        for (UUID member : snapshot) {
            partyByMember.remove(member);
            ServerPlayer sp = server.getPlayerList().getPlayer(member);
            if (sp != null) {
                sp.sendSystemMessage(prefix().append(Component.literal(leader.getName().getString() + " disbanded the party.").withStyle(ChatFormatting.RED)));
            }
        }
        return true;
    }

    public void sendList(ServerPlayer viewer, MinecraftServer server) {
        Party party = partyByMember.get(viewer.getUUID());
        if (party == null) {
            viewer.sendSystemMessage(prefix().append(Component.literal("You are not in a party. Use /party invite <player> to start one!").withStyle(ChatFormatting.YELLOW)));
            return;
        }
        viewer.sendSystemMessage(Component.literal("────────── Party (" + party.size() + ") ──────────").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD));
        viewer.sendSystemMessage(Component.literal("★ Leader: ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(resolveName(party.getLeader(), server)).withStyle(ChatFormatting.WHITE)));
        StringBuilder others = new StringBuilder();
        for (UUID member : party.getMembers()) {
            if (member.equals(party.getLeader())) {
                continue;
            }
            if (!others.isEmpty()) {
                others.append(", ");
            }
            others.append(resolveName(member, server));
        }
        viewer.sendSystemMessage(Component.literal("Members: ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(others.isEmpty() ? "(none yet)" : others.toString()).withStyle(ChatFormatting.GRAY)));
    }

    public boolean sendPartyChat(ServerPlayer sender, String message, MinecraftServer server) {
        Party party = partyByMember.get(sender.getUUID());
        if (party == null) {
            sender.sendSystemMessage(prefix().append(Component.literal("You must be in a party to use party chat!").withStyle(ChatFormatting.RED)));
            return false;
        }
        String rolePrefix = party.isLeader(sender.getUUID()) ? "★ " : "";
        broadcast(party, server, Component.literal(rolePrefix + sender.getName().getString())
                .withStyle(party.isLeader(sender.getUUID()) ? ChatFormatting.GOLD : ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(": " + message).withStyle(ChatFormatting.WHITE)));
        return true;
    }

    public void onPlayerDisconnect(ServerPlayer player, MinecraftServer server) {
        pendingInvites.remove(player.getUUID());
        if (partyByMember.containsKey(player.getUUID())) {
            leave(player, server, true);
        }
    }

    public void broadcast(Party party, MinecraftServer server, Component body) {
        Component line = prefix().append(body);
        for (UUID member : party.getMembers()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(member);
            if (sp != null) {
                sp.sendSystemMessage(line);
            }
        }
    }

    private static MutableComponent prefix() {
        return Component.literal("[PARTY] ").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD);
    }

    private static String resolveName(UUID uuid, MinecraftServer server) {
        if (server != null) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                return sp.getName().getString();
            }
        }
        return uuid.toString().substring(0, 8);
    }

    // Pure unit-test helpers (direct UUID operations without requiring full ServerPlayer)
    public Party createPartyDirect(UUID leader) {
        Party p = new Party(leader);
        partyByMember.put(leader, p);
        return p;
    }

    public boolean addMemberDirect(UUID leader, UUID member) {
        Party p = partyByMember.get(leader);
        if (p == null || !p.isLeader(leader) || p.size() >= MAX_PARTY_SIZE) {
            return false;
        }
        p.addMember(member);
        partyByMember.put(member, p);
        return true;
    }

    public boolean promoteDirect(UUID leader, UUID newLeader) {
        Party p = partyByMember.get(leader);
        if (p == null || !p.isLeader(leader) || !p.getMembers().contains(newLeader)) {
            return false;
        }
        p.setLeader(newLeader);
        return true;
    }

    public boolean removeMemberDirect(UUID uuid) {
        Party p = partyByMember.remove(uuid);
        if (p == null) {
            return false;
        }
        boolean wasLeader = p.isLeader(uuid);
        p.removeMember(uuid);
        if (wasLeader && p.size() > 0) {
            p.setLeader(p.getMembers().iterator().next());
        }
        return true;
    }
}
