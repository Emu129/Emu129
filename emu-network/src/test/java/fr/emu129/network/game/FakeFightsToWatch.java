package fr.emu129.network.game;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.domain.character.CharacterId;

/** Un combat à regarder, le numéro 5, contre deux monstres ; le test choisit s'il accepte des spectateurs. */
final class FakeFightsToWatch implements WatchFightUseCase {

    final List<String> calls = new ArrayList<>();
    WatchResult result = WatchResult.WATCHING;

    @Override
    public WatchResult watch(CharacterId characterId, int fightId) {
        calls.add("watch " + fightId);
        return result;
    }

    @Override
    public WatchResult watchPlayer(CharacterId characterId, CharacterId fighterId) {
        calls.add("watch player " + fighterId.value());
        return result;
    }

    @Override
    public void toggleSpectators(CharacterId characterId) {
        calls.add("toggle");
    }

    @Override
    public List<FightSummary> fightsAround(CharacterId characterId) {
        return List.of(new FightSummary(5, Optional.empty(), new TeamSummary(false, 1), new TeamSummary(true, 2)),
                new FightSummary(6, Optional.of(Instant.EPOCH), new TeamSummary(false, 1),
                        new TeamSummary(false, 1)));
    }

    @Override
    public Optional<FightMembers> membersOf(CharacterId characterId, int fightId) {
        return fightId != 5 ? Optional.empty() : Optional.of(new FightMembers(5,
                List.of(new Member("Cra", OptionalInt.empty(), 12)),
                List.of(new Member("", OptionalInt.of(31), 2), new Member("", OptionalInt.of(31), 4))));
    }
}
