package fr.emu129.network.game;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.fight.WatchFightUseCase.FightSummary;
import fr.emu129.application.port.in.fight.WatchFightUseCase.Member;
import fr.emu129.application.port.in.fight.WatchFightUseCase.TeamSummary;
import fr.emu129.application.port.in.fight.WatchFightUseCase.WatchResult;
import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Demandes d'un joueur qui veut regarder les combats de sa carte. */
final class FightWatchingHandler {

    /** Im157 : « Impossible de rejoindre ce combat en mode 'Spectateur'. » */
    private static final String CANNOT_WATCH = "157";

    private final WatchFightUseCase fights;
    private final CharacterId characterId;
    private final MessageSink sink;
    private final ZoneId zone;

    FightWatchingHandler(WatchFightUseCase fights, CharacterId characterId, MessageSink sink, ZoneId zone) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    void watch(int fightId) {
        answer(fights.watch(characterId, fightId));
    }

    void watchPlayer(long playerId) {
        answer(fights.watchPlayer(characterId, new CharacterId(playerId)));
    }

    private void answer(WatchResult result) {
        if (result == WatchResult.WATCHING) {
            return;
        }
        sink.send(new MapResponse.ActionRefused());
        sink.send(result == WatchResult.ELSEWHERE
                ? new ChatResponse.ServerNotice("Ce combat se déroule sur une autre carte : rejoins-la pour le regarder.",
                        ChatHandler.COMMAND_COLOR)
                : new ChatResponse.InfoMessage(CANNOT_WATCH, ""));
    }

    void list() {
        sink.send(new FightFlagResponse.FightList(fights.fightsAround(characterId).stream()
                .map(this::toEntry).toList()));
    }

    void describe(int fightId) {
        fights.membersOf(characterId, fightId).ifPresent(members -> sink.send(new FightFlagResponse.FightDetails(fightId,
                toMembers(members.challengers()), toMembers(members.defenders()))));
    }

    private FightFlagResponse.FightList.Entry toEntry(FightSummary fight) {
        return new FightFlagResponse.FightList.Entry(fight.fightId(),
                fight.startedAt().map(this::clientMillis).orElse(-1L), toTeam(fight.challengers()),
                toTeam(fight.defenders()));
    }

    private static FightFlagResponse.FightList.Team toTeam(TeamSummary team) {
        return new FightFlagResponse.FightList.Team(team.monsters(), team.size());
    }

    private static List<FightFlagResponse.FightDetails.Member> toMembers(List<Member> members) {
        return members.stream().map(member -> new FightFlagResponse.FightDetails.Member(
                member.monsterId().isPresent() ? String.valueOf(member.monsterId().getAsInt()) : member.name(),
                member.level())).toList();
    }

    /** L'heure du serveur telle que le client la connaît (BT) : celle du fuseau, comptée comme en temps universel. */
    private long clientMillis(Instant instant) {
        return instant.toEpochMilli() + zone.getRules().getOffset(instant).getTotalSeconds() * 1000L;
    }
}
