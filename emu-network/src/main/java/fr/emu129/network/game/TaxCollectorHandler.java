package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest.TaxCollectorRequest;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.DialogResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.GuildResponse.TaxCollectorRefused.Reason;
import fr.emu129.protocol.outgoing.GuildResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Les messages des percepteurs de guilde, pour le personnage en jeu. */
final class TaxCollectorHandler {

    /** ERROR_167 : « Vous ne pouvez pas poser de percepteur ici avant %1 minutes ». */
    static final String RESTING_MESSAGE_ID = "1167";
    /** ERROR_168 : « Vous ne pouvez pas poser plus de %1 percepteur(s) par zone. » */
    static final String AREA_TAKEN_MESSAGE_ID = "1168";
    /** ERROR_180 : « Ce percepteur est en train d'être récolté, vous ne pouvez pas l'attaquer. » */
    static final String BEING_COLLECTED_MESSAGE_ID = "1180";
    /** ERROR_217 : « Impossible de rejoindre le percepteur, Vous êtes occupé. » */
    static final String BUSY_MESSAGE_ID = "1217";
    static final String GUILD_TOO_SMALL_NOTICE =
            "Ta guilde n'a pas assez de membres pour poser un percepteur.";
    /** « Je suis un des #5 percepteurs de la guilde #1… » */
    private static final int PRESENTATION_QUESTION = 1;
    private static final Logger LOGGER = LoggerFactory.getLogger(TaxCollectorHandler.class);

    private final MessageSink sink;
    private final TaxCollectorUseCase collectors;
    private final CharacterId characterId;

    TaxCollectorHandler(MessageSink sink, TaxCollectorUseCase collectors, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.collectors = Objects.requireNonNull(collectors, "collectors");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void handle(TaxCollectorRequest request) {
        switch (request) {
            case TaxCollectorRequest.ListClosed closed -> collectors.stopWatching(characterId);
            case TaxCollectorRequest.Hire hire -> hire();
            case TaxCollectorRequest.Dismissal dismissal -> dismiss(dismissal.actorId());
            case TaxCollectorRequest.Defence defence -> defend(defence);
            case TaxCollectorRequest.DefenceEnd end -> collectors.stopDefending(characterId);
            case TaxCollectorRequest.Attack attack -> attack(attack.actorId());
        }
    }

    /** gIT : la liste, puis ses changements tant que l'onglet est ouvert. */
    void showList() {
        collectors.watch(characterId).ifPresentOrElse(
                roster -> TaxCollectorMapper.toRoster(roster).forEach(sink::send),
                () -> sink.send(new GuildResponse.TabUnavailable(GuildResponse.TabUnavailable.Tab.TAX_COLLECTORS)));
    }

    private void hire() {
        TaxCollectorUseCase.Hiring hiring = collectors.hire(characterId);
        sink.send(switch (hiring.outcome()) {
            case HIRED -> new GuildResponse.TaxCollectorHired();
            case NOT_ALLOWED -> new GuildResponse.TaxCollectorRefused(Reason.NOT_ALLOWED);
            case GUILD_TOO_SMALL ->
                    new ChatResponse.ServerNotice(GUILD_TOO_SMALL_NOTICE, InGameHandler.COMMAND_COLOR);
            case MAXIMUM_REACHED -> new GuildResponse.TaxCollectorRefused(Reason.MAXIMUM_REACHED);
            case MAP_TAKEN -> new GuildResponse.TaxCollectorRefused(Reason.MAP_TAKEN);
            case AREA_TAKEN -> new ChatResponse.InfoMessage(AREA_TAKEN_MESSAGE_ID, "1");
            case RESTING -> new ChatResponse.InfoMessage(RESTING_MESSAGE_ID, String.valueOf(hiring.minutes()));
            case FORBIDDEN_MAP -> new GuildResponse.TaxCollectorRefused(Reason.FORBIDDEN_MAP);
            case TOO_EXPENSIVE -> new GuildResponse.TaxCollectorRefused(Reason.TOO_EXPENSIVE);
        });
        if (hiring.outcome() == TaxCollectorUseCase.Hiring.Outcome.HIRED) {
            sink.send(new MapResponse.TipShown(Tip.TAX_COLLECTOR));
        }
    }

    private void dismiss(int actorId) {
        switch (collectors.remove(characterId, actorId)) {
            case REMOVED -> LOGGER.debug("{} removed a tax collector", characterId.value());
            case NOT_ALLOWED -> sink.send(new GuildResponse.TaxCollectorRefused(Reason.NOT_ALLOWED));
            case NOT_YOURS -> sink.send(new GuildResponse.TaxCollectorRefused(Reason.NOT_YOURS));
            case BUSY -> LOGGER.debug("{} cannot remove tax collector {} now", characterId.value(), actorId);
            default -> throw new IllegalStateException("Unknown outcome");
        }
    }

    private void defend(TaxCollectorRequest.Defence defence) {
        Optional<CharacterId> replaced = defence.replacedId() > 0
                ? Optional.of(new CharacterId(defence.replacedId())) : Optional.empty();
        if (collectors.defend(characterId, defence.collectorId(), replaced) == TaxCollectorUseCase.Defence.BUSY) {
            sink.send(new ChatResponse.InfoMessage(BUSY_MESSAGE_ID, ""));
        }
    }

    private void attack(int actorId) {
        TaxCollectorUseCase.Attack attack = collectors.attack(characterId, actorId);
        if (attack != TaxCollectorUseCase.Attack.STARTED) {
            sink.send(new MapResponse.ActionRefused());
        }
        if (attack == TaxCollectorUseCase.Attack.BEING_COLLECTED) {
            sink.send(new ChatResponse.InfoMessage(BEING_COLLECTED_MESSAGE_ID, ""));
        }
    }

    /** ER8 : relever sa collecte ; faux si elle ne s'ouvre pas. */
    boolean collect(long actorId) {
        Optional<TaxCollectorGoods> goods = collectors.collect(characterId, actorId);
        goods.ifPresent(content -> {
            sink.send(new ExchangeResponse.TaxCollectorChestOpened(actorId));
            sink.send(new ExchangeResponse.StorageContent(content.items().stream().map(InGameMapper::toItem).toList(),
                    content.kamas()));
        });
        return goods.isPresent();
    }

    /** DC : il se présente ; faux si cet acteur n'est pas un percepteur. */
    boolean talkTo(int actorId) {
        Optional<TaxCollectorUseCase.Presentation> presentation = collectors.talkTo(characterId, actorId);
        presentation.ifPresent(told -> {
            sink.send(new DialogResponse.DialogOpened(actorId));
            sink.send(new DialogResponse.DialogQuestion(PRESENTATION_QUESTION, List.of(told.guildName(),
                    String.valueOf(told.pods()), String.valueOf(told.prospecting()), String.valueOf(told.wisdom()),
                    String.valueOf(told.taxCollectors())), List.of()));
        });
        return presentation.isPresent();
    }

    List<ActorView> collectorsAround() {
        return collectors.collectorsAround(characterId).stream().<ActorView>map(appearance ->
                TaxCollectorMapper.toActor(appearance.collector(), appearance.guild(), appearance.level())).toList();
    }
}
