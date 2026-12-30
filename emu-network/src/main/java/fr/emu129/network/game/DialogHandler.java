package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.domain.monster.ArrangedFight;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.DialogResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Les dialogues avec les habitants et ce qu'ils déclenchent. */
final class DialogHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(DialogHandler.class);

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final ExchangeHandler exchanges;
    private final TaxCollectorHandler taxCollectors;
    /** Jeu à lancer dès que le client aura chargé la carte où il se joue. */
    private OptionalInt awaitedScenario = OptionalInt.empty();
    /** Combat à lancer dès que le client aura chargé la carte où il se joue. */
    private Optional<ArrangedFight> awaitedFight = Optional.empty();

    DialogHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, ExchangeHandler exchanges,
                  TaxCollectorHandler taxCollectors) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.taxCollectors = Objects.requireNonNull(taxCollectors, "taxCollectors");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.DialogStart start -> startDialog(start.npcActorId());
            case GameRequest.DialogAnswer answer -> showDialogStep(
                    useCases.talkToNpc().answer(player.id(), answer.questionId(), answer.answerId()));
            case GameRequest.DialogLeave leave -> {
                useCases.talkToNpc().leaveDialog(player.id());
                sink.send(new DialogResponse.DialogClosed());
            }
            case GameRequest.DocumentQuest quest -> {
                if (player.inGame() && !useCases.documents().acceptQuest(player.id(), quest.questId())) {
                    LOGGER.debug("Quest {} not started by {}", quest.questId(), player.name().value());
                }
            }
            case GameRequest.DocumentClose close -> sink.send(new MapResponse.DocumentClosed());
            case GameRequest.SpellForgetting forgetting -> {
                if (player.inGame()) {
                    useCases.talkToNpc().forgetSpell(player.id(), forgetting.spellId());
                }
            }
            case GameRequest.ScenarioEnd end -> {
                if (player.inGame()) {
                    useCases.talkToNpc().finishScenario(player.id(), end.outcome())
                            .ifPresent(back -> player.changeMap(back.map()));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** La carte est chargée : le jeu ou le combat qui s'y joue peut commencer. */
    void startAwaited() {
        awaitedScenario.ifPresent(scenarioId -> sink.send(new MapResponse.ScenarioStarted(scenarioId)));
        awaitedScenario = OptionalInt.empty();
        Optional<ArrangedFight> fight = awaitedFight;
        awaitedFight = Optional.empty();
        fight.ifPresent(arranged -> useCases.fight().fightMonsters(player.id(), arranged));
    }

    private void startDialog(int npcActorId) {
        if (taxCollectors.talkTo(npcActorId)) {
            return;
        }
        DialogStep step = useCases.talkToNpc().startDialog(player.id(), npcActorId);
        if (step instanceof DialogStep.Question) {
            sink.send(new DialogResponse.DialogOpened(npcActorId));
        }
        showDialogStep(step);
    }

    private void showDialogStep(DialogStep step) {
        switch (step) {
            case DialogStep.Question question -> sink.send(new DialogResponse.DialogQuestion(
                    question.questionId(), question.parameters(), question.answers()));
            case DialogStep.Ended ended -> sink.send(new DialogResponse.DialogClosed());
            case DialogStep.BankRequested bank -> {
                sink.send(new DialogResponse.DialogClosed());
                exchanges.openBank();
            }
            case DialogStep.FightRequested fight -> {
                sink.send(new DialogResponse.DialogClosed());
                if (fight.arrival().isPresent()) {
                    awaitedFight = Optional.of(fight.fight());
                    player.changeMap(fight.arrival().get().map());
                } else {
                    useCases.fight().fightMonsters(player.id(), fight.fight());
                }
            }
            case DialogStep.Teleported teleported -> {
                sink.send(new DialogResponse.DialogClosed());
                player.changeMap(teleported.destination().map());
            }
            case DialogStep.ScenarioRequested scenario -> {
                sink.send(new DialogResponse.DialogClosed());
                if (scenario.arrival().isPresent()) {
                    awaitedScenario = OptionalInt.of(scenario.scenarioId());
                    player.changeMap(scenario.arrival().get().map());
                } else {
                    sink.send(new MapResponse.ScenarioStarted(scenario.scenarioId()));
                }
            }
            case DialogStep.Refused refused -> {
                LOGGER.debug("Dialog of {} refused: {}", player.name().value(), refused.reason());
                sink.send(new DialogResponse.DialogRefused());
            }
        }
    }
}
