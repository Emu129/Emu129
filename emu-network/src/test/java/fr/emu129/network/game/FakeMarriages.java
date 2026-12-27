package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;

/** Note ce que les joueurs demandent, et leur montre le conjoint choisi par le test, toujours hors d'atteinte. */
final class FakeMarriages implements MarriageUseCase {

    final List<String> calls = new ArrayList<>();
    Optional<Spouse> spouse = Optional.empty();

    @Override
    public void answerPriest(CharacterId characterId, boolean accepted) {
        calls.add("answer " + accepted);
    }

    @Override
    public Optional<Spouse> spouseOf(CharacterId characterId) {
        return spouse;
    }

    @Override
    public Joining joinSpouse(CharacterId characterId) {
        calls.add("join");
        return new Joining.Impossible(Gender.FEMALE);
    }

    @Override
    public void followSpouse(CharacterId characterId, boolean following) {
        calls.add("follow " + following);
    }

    @Override
    public void arrived(CharacterId characterId) {
        calls.add("arrived");
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        calls.add("leave");
    }
}
