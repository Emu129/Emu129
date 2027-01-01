package fr.emu129.network.game;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Les combats du personnage : défis, agressions, tours de jeu. */
final class FightHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(FightHandler.class);

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final FightWatchingHandler fightWatching;

    FightHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, FightWatchingHandler fightWatching) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.fightWatching = Objects.requireNonNull(fightWatching, "fightWatching");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.FightPlaceChange place -> useCases.fight().changePlace(player.id(), place.cellId());
            case GameRequest.SpellCastRequest spell -> {
                if (!useCases.fight().castSpell(player.id(), spell.spellId(), spell.cellId())) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.CloseCombatRequest attack -> {
                if (!useCases.fight().attackWithWeapon(player.id(), attack.cellId())) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.FightReady ready -> useCases.fight().setReady(player.id(), ready.ready());
            case GameRequest.TurnPass pass -> useCases.fight().passTurn(player.id());
            case GameRequest.TurnAcknowledged acknowledged -> LOGGER.trace("Turn end shown");
            case GameRequest.FightLeave flee -> useCases.fight().flee(player.id());
            case GameRequest.FightExpulsion expulsion -> useCases.fight().expel(player.id(), expulsion.fighterId());
            case GameRequest.Challenge challenge -> {
                if (!useCases.fight().challenge(player.id(), new CharacterId(challenge.targetId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.ChallengeAnswer answer -> useCases.fight().answerChallenge(player.id(),
                    new CharacterId(answer.otherId()), answer.accept());
            case GameRequest.FightJoin join -> {
                FightUseCase.Joining joining = useCases.fight().joinFight(player.id(), join.fightId(),
                        join.teamId());
                switch (joining) {
                    case TEAM_CLOSED -> sink.send(new FightFlagResponse.TeamClosed());
                    case TEAM_FULL -> sink.send(new FightFlagResponse.TeamFull());
                    case REFUSED -> sink.send(new MapResponse.ActionRefused());
                    default -> LOGGER.trace("{} joined the fight", player.id());
                }
            }
            case GameRequest.TeamOptionToggle toggle -> useCases.fight().toggleTeamOption(player.id(),
                    TeamOption.valueOf(toggle.kind().name()));
            case GameRequest.CellPointing pointing -> useCases.fight().showCell(player.id(), pointing.cellId());
            case GameRequest.ChallengeTargetQuery query -> useCases.fight().showChallengeTarget(player.id(),
                    query.challengeId());
            case GameRequest.FightWatching watching -> fightWatching.watch(watching.fightId());
            case GameRequest.FriendFightWatching watching -> fightWatching.watchPlayer(watching.playerId());
            case GameRequest.FightList list -> fightWatching.list();
            case GameRequest.FightDetails details -> fightWatching.describe(details.fightId());
            case GameRequest.SpectatorsToggle toggle -> useCases.watchFights().toggleSpectators(player.id());
            case GameRequest.Aggression aggression -> {
                if (!useCases.fight().aggress(player.id(), new CharacterId(aggression.targetId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
