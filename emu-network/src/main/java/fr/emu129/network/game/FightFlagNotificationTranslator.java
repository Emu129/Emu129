package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.FightFlagResponse;

/** Traduit pour le client : les combats vus de la carte : défis, agressions, drapeaux et équipes. */
final class FightFlagNotificationTranslator {

    private final MessageSink sink;

    FightFlagNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(FightFlagNotification notification) {
        switch (notification) {
            case FightFlagNotification.FlagClosedToSpectators flag ->
                    sink.send(new FightFlagResponse.SpectatorsBlocked(flag.leaderId(), flag.closed()));
            case FightFlagNotification.FlagOptionChanged flag -> sink.send(new FightFlagResponse.FlagOption(flag.leaderId(),
                    FightFlagResponse.FlagOption.Option.valueOf(flag.option().name()), flag.enabled()));
            case FightFlagNotification.FightCountChanged count -> sink.send(new FightFlagResponse.FightCount(count.fights()));
            case FightFlagNotification.FightFlagShown shown -> {
                sink.send(new FightFlagResponse.FightFlagShown(shown.fightId(), shown.type().code(), shown.flags().stream()
                        .map(flag -> new FightFlagResponse.FightFlagShown.Flag(flag.leaderId(), flag.cellId(),
                                InGameMapper.toSide(flag),
                                flag.alignment().map(alignment -> OptionalInt.of(alignment.id()))
                                        .orElse(OptionalInt.empty())))
                        .toList()));
                shown.flags().forEach(flag -> sink.send(new FightFlagResponse.FightTeamChanged(flag.leaderId(),
                        flag.members().stream().map(InGameMapper::toTeamMember).toList(), List.of())));
            }
            case FightFlagNotification.FightFlagRemoved removed -> sink.send(new FightFlagResponse.FightFlagRemoved(
                    removed.fightId()));
            case FightFlagNotification.FightTeamChanged changed -> sink.send(new FightFlagResponse.FightTeamChanged(
                    changed.leaderId(), changed.added().stream().map(InGameMapper::toTeamMember).toList(),
                    changed.removed()));
            case FightFlagNotification.ChallengeProposed proposed ->
                    sink.send(new FightFlagResponse.ChallengeProposed(proposed.challengerId(), proposed.targetId()));
            case FightFlagNotification.ChallengeAnswered answered -> sink.send(new FightFlagResponse.ChallengeAnswered(
                    answered.challengerId(), answered.targetId(), answered.accepted()));
            case FightFlagNotification.PlayerAggressed aggressed ->
                    sink.send(new FightFlagResponse.PlayerAggressed(aggressed.attackerId(), aggressed.targetId()));
        }
    }
}
