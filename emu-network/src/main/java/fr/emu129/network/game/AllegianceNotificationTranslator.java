package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Traduit pour le client : l'alignement, la conquête, la chasse et la guilde. */
final class AllegianceNotificationTranslator {

    private final MessageSink sink;

    AllegianceNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(AllegianceNotification notification) {
        switch (notification) {
            case AllegianceNotification.SpecializationChanged changed ->
                    sink.send(new CharacterResponse.SpecializationChanged(changed.specializationId()));
            case AllegianceNotification.AllegianceChanged changed -> sink.send(new ChatResponse.InfoMessage(
                    allegianceMessage(changed.event()), changed.values().stream().map(String::valueOf)
                            .collect(Collectors.joining("~"))));
            case AllegianceNotification.TaxCollectorAppeared appeared -> sink.send(new MapResponse.ActorsAdded(List.of(
                    TaxCollectorMapper.toActor(appeared.collector(), appeared.guild(), appeared.level()))));
            case AllegianceNotification.PrismAppeared appeared ->
                    sink.send(new MapResponse.ActorsAdded(List.of(ConquestMapper.toActor(appeared.prism()))));
            case AllegianceNotification.PrismAggressed aggressed -> sink.send(new FightFlagResponse.DefendedActorAttacked(
                    aggressed.attackerId().value(), aggressed.prism().id().actorId()));
            case AllegianceNotification.HuntTargetChanged changed -> sink.send(HuntHandler.toTarget(changed));
            case AllegianceNotification.HuntSearchChanged changed -> sink.send(HuntHandler.toStatus(changed));
            case AllegianceNotification.HuntTargetNotFound lost ->
                    sink.send(new ChatResponse.InfoMessage(HuntHandler.TARGET_NOT_FOUND_MESSAGE, ""));
            case AllegianceNotification.ConquestChanged changed ->
                    ConquestMapper.toMessages(changed.event()).forEach(sink::send);
            case AllegianceNotification.TaxCollectorAggressed aggressed -> sink.send(new FightFlagResponse.DefendedActorAttacked(
                    aggressed.attackerId().value(), aggressed.targetId().actorId()));
            case AllegianceNotification.GuildChanged changed -> GuildMapper.toMessages(changed.event()).forEach(sink::send);
        }
    }

    /** Messages du client sur l'honneur, le déshonneur et le niveau d'alignement. */
    private static String allegianceMessage(AllegianceNotification.AllegianceChanged.Event event) {
        return switch (event) {
            case HONOUR_WON -> "080";
            case HONOUR_LOST -> "081";
            case HONOUR_GIVEN_UP -> "076";
            case GRADE_UP -> "082";
            case GRADE_DOWN -> "083";
            case DISGRACE_WON -> "084";
            case DISGRACE_REDEEMED -> "085";
            case LEVEL_RAISED -> "043";
        };
    }
}
