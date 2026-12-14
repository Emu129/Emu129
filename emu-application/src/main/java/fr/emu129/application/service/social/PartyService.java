package fr.emu129.application.service.social;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.application.port.in.social.PartyUseCase;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.party.Party;

/**
 * Les groupes, gardés en mémoire : un groupe ne survit ni au redémarrage du serveur, ni au départ de ses membres. Une
 * invitation à la fois par joueur, qu'il invite ou qu'il soit invité.
 */
public final class PartyService implements PartyUseCase {

    private final PresenceRegistry presence;
    private final Inventories inventories;
    /** Le groupe de chaque membre. */
    private final Map<CharacterId, Party> parties = new HashMap<>();
    /** Invité → celui qui l'invite. */
    private final Map<CharacterId, CharacterId> invitations = new HashMap<>();

    public PartyService(PresenceRegistry presence, Inventories inventories) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    @Override
    public synchronized Invitation invite(CharacterId inviterId, String invitedName) {
        Optional<OnlinePlayer> inviter = presence.find(inviterId);
        Optional<OnlinePlayer> invited = presence.findByName(invitedName);
        if (inviter.isEmpty() || invited.isEmpty() || invited.get().character().id().equals(inviterId)) {
            return Invitation.NOT_FOUND;
        }
        CharacterId invitedId = invited.get().character().id();
        if (parties.containsKey(invitedId) || busy(invitedId) || busy(inviterId)) {
            return Invitation.ALREADY_IN_PARTY;
        }
        Party party = parties.get(inviterId);
        if (party != null && party.isFull()) {
            return Invitation.FULL;
        }
        invitations.put(invitedId, inviterId);
        GameNotification invitation = new GameNotification.PartyInvited(inviter.get().character().name().value(),
                invited.get().character().name().value());
        inviter.get().connection().notify(invitation);
        invited.get().connection().notify(invitation);
        return Invitation.SENT;
    }

    /** Déjà pris dans une invitation, d'un côté ou de l'autre. */
    private boolean busy(CharacterId id) {
        return invitations.containsKey(id) || invitations.containsValue(id);
    }

    @Override
    public synchronized void accept(CharacterId invitedId) {
        CharacterId inviterId = invitations.remove(invitedId);
        if (inviterId == null) {
            return;
        }
        notify(inviterId, new GameNotification.PartyInvitationClosed());
        Optional<OnlinePlayer> inviter = presence.find(inviterId);
        Optional<OnlinePlayer> invited = presence.find(invitedId);
        if (inviter.isEmpty() || invited.isEmpty() || parties.containsKey(invitedId)) {
            notify(invitedId, new GameNotification.PartyInvitationClosed());
            return;
        }
        Party current = parties.get(inviterId);
        if (current != null && current.isFull()) {
            notify(invitedId, new GameNotification.PartyInvitationClosed());
            return;
        }
        Party party = current == null ? Party.formedBy(inviterId, invitedId) : current.with(invitedId);
        party.members().forEach(member -> parties.put(member, party));
        if (current == null) {
            // Celui qui invite n'avait pas de groupe : il le découvre en même temps que l'invité.
            join(inviterId, party);
        } else {
            GameNotification joined = new GameNotification.PartyMemberJoined(member(invited.get()));
            current.members().forEach(member -> notify(member, joined));
        }
        join(invitedId, party);
    }

    private void join(CharacterId id, Party party) {
        String leaderName = presence.find(party.leader()).map(leader -> leader.character().name().value())
                .orElse("");
        List<GameNotification.PartyMember> members = party.members().stream()
                .flatMap(member -> presence.find(member).stream())
                .map(this::member)
                .toList();
        notify(id, new GameNotification.PartyJoined(leaderName, party.leader().value(), members));
    }

    private GameNotification.PartyMember member(OnlinePlayer player) {
        Characteristics stats = inventories.sheetOf(player.character(), inventories.of(player.character().id()))
                .characteristics();
        return new GameNotification.PartyMember(player.character(), player.accessories(), stats.life(),
                stats.maxLife(), stats.initiative(), stats.prospection());
    }

    @Override
    public synchronized void refuse(CharacterId characterId) {
        CharacterId inviterId = invitations.remove(characterId);
        CharacterId invitedId = characterId;
        if (inviterId == null) {
            Optional<CharacterId> cancelled = invitations.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(characterId))
                    .map(Map.Entry::getKey)
                    .findFirst();
            if (cancelled.isEmpty()) {
                return;
            }
            invitations.remove(cancelled.get());
            inviterId = characterId;
            invitedId = cancelled.get();
        }
        notify(inviterId, new GameNotification.PartyInvitationClosed());
        notify(invitedId, new GameNotification.PartyInvitationClosed());
    }

    @Override
    public synchronized void leave(CharacterId characterId) {
        if (invitations.containsKey(characterId) || invitations.containsValue(characterId)) {
            refuse(characterId);
        }
        remove(characterId, OptionalLong.empty());
    }

    @Override
    public synchronized boolean kick(CharacterId leaderId, CharacterId memberId) {
        Party party = parties.get(leaderId);
        if (party == null || !party.leader().equals(leaderId) || leaderId.equals(memberId)
                || !party.contains(memberId)) {
            return false;
        }
        remove(memberId, OptionalLong.of(leaderId.value()));
        return true;
    }

    private void remove(CharacterId leaving, OptionalLong kickerId) {
        Party party = parties.remove(leaving);
        if (party == null) {
            return;
        }
        notify(leaving, new GameNotification.PartyLeft(kickerId));
        Optional<Party> remaining = party.without(leaving);
        if (remaining.isEmpty()) {
            // Plus qu'un joueur : le groupe est dissous.
            party.members().stream().filter(member -> !member.equals(leaving)).forEach(last -> {
                parties.remove(last);
                notify(last, new GameNotification.PartyLeft(OptionalLong.empty()));
            });
            return;
        }
        Party next = remaining.get();
        next.members().forEach(member -> parties.put(member, next));
        GameNotification left = new GameNotification.PartyMemberLeft(leaving.value());
        next.members().forEach(member -> notify(member, left));
        if (!next.leader().equals(party.leader())) {
            GameNotification leader = new GameNotification.PartyLeaderChanged(next.leader().value());
            next.members().forEach(member -> notify(member, leader));
        }
    }

    @Override
    public synchronized List<CharacterId> partyOf(CharacterId characterId) {
        Party party = parties.get(characterId);
        return party == null ? List.of() : party.members();
    }

    @Override
    public synchronized CharacterId leaderOf(CharacterId characterId) {
        Party party = parties.get(characterId);
        return party == null ? characterId : party.leader();
    }

    private void notify(CharacterId id, GameNotification notification) {
        presence.find(id).ifPresent(player -> player.connection().notify(notification));
    }
}
