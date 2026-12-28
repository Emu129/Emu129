package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.PartyResponse;
import fr.emu129.protocol.outgoing.SocialResponse;

/** Traduit pour le client : le groupe, sa boussole et le mariage. */
final class PartyNotificationTranslator {

    static final String DIVORCED = "047";

    private final MessageSink sink;

    PartyNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(PartyNotification notification) {
        switch (notification) {
            case PartyNotification.PartyInvited invited ->
                    sink.send(new PartyResponse.PartyInvited(invited.inviterName(), invited.invitedName()));
            case PartyNotification.PartyInvitationClosed closed -> sink.send(new PartyResponse.PartyInvitationClosed());
            case PartyNotification.PartyJoined joined -> {
                sink.send(new PartyResponse.PartyCreated(joined.leaderName()));
                sink.send(new PartyResponse.PartyLeader(joined.leaderId()));
                sink.send(new PartyResponse.PartyMembersAdded(
                        joined.members().stream().map(InGameMapper::toPartyMember).toList()));
            }
            case PartyNotification.PartyMemberJoined joined -> sink.send(new PartyResponse.PartyMembersAdded(
                    List.of(InGameMapper.toPartyMember(joined.member()))));
            case PartyNotification.PartyMemberChanged changed -> sink.send(new PartyResponse.PartyMemberChanged(
                    InGameMapper.toPartyMember(changed.member())));
            case PartyNotification.PartyMemberFollowed member -> {
                sink.send(new PartyResponse.PartyMemberFollowed(member.memberId()));
                sink.send(new MapResponse.CompassPointed(member.position().map(InGameMapper::toPoint)));
            }
            case PartyNotification.FollowedMemberMoved moved -> sink.send(new MapResponse.CompassPointed(
                    Optional.of(InGameMapper.toPoint(moved.position()))));
            case PartyNotification.CompassCleared cleared -> sink.send(new MapResponse.CompassPointed(
                    Optional.empty()));
            case PartyNotification.MarriageAsked asked -> sink.send(new SocialResponse.MarriageAsked(asked.askedId(),
                    asked.otherId(), asked.priestActorId()));
            case PartyNotification.MarriageConcluded concluded -> sink.send(new SocialResponse.MarriageConcluded(
                    concluded.firstId(), concluded.secondId(), concluded.priestActorId(), concluded.married()));
            case PartyNotification.Divorced divorced ->
                    sink.send(new ChatResponse.InfoMessage(DIVORCED, divorced.formerSpouse()));
            case PartyNotification.CompassPointed compass -> sink.send(new MapResponse.CompassPointed(
                    Optional.of(InGameMapper.toPoint(compass.position()))));
            case PartyNotification.PartyLocated located -> sink.send(new PartyResponse.PartyLocated(
                    located.members().stream().map(member -> new PartyResponse.MemberLocation(member.id(),
                            member.name(), member.mapId(), InGameMapper.toPoint(member.position()))).toList()));
            case PartyNotification.PartyMemberLeft left -> sink.send(new PartyResponse.PartyMemberRemoved(left.memberId()));
            case PartyNotification.PartyLeaderChanged leader -> sink.send(new PartyResponse.PartyLeader(leader.leaderId()));
            case PartyNotification.PartyLeft left -> sink.send(new PartyResponse.PartyLeft(left.kickerId()));
        }
    }
}
