package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.in.social.MarriageUseCase.Joining;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest.SpouseRequest;
import fr.emu129.protocol.outgoing.ChatResponse;

/** Les messages du mariage, pour le personnage en jeu. Ce qui change lui revient par sa connexion. */
final class SpouseHandler {

    static final String OVERLOADED = "170";
    static final String WIFE_AWAY = "139";
    static final String HUSBAND_AWAY = "140";
    static final String HUSBAND_OUT_OF_REACH = "178";
    static final String WIFE_OUT_OF_REACH = "179";

    private final MessageSink sink;
    private final MarriageUseCase marriages;
    private final CharacterId characterId;

    SpouseHandler(MessageSink sink, MarriageUseCase marriages, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.marriages = Objects.requireNonNull(marriages, "marriages");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void handle(SpouseRequest request) {
        switch (request) {
            case SpouseRequest.PriestAnswer answer -> marriages.answerPriest(characterId, answer.accepted());
            case SpouseRequest.Join join -> join();
            case SpouseRequest.Follow follow -> {
                marriages.followSpouse(characterId, follow.following());
                showSpouse();
            }
        }
    }

    /** Son conjoint, que le client montre au-dessus de la liste d'amis. */
    void showSpouse() {
        marriages.spouseOf(characterId).map(InGameMapper::toSpouse).ifPresent(sink::send);
    }

    private void join() {
        switch (marriages.joinSpouse(characterId)) {
            case Joining.Joined joined -> {
                // La carte d'arrivée lui parvient par sa connexion.
            }
            case Joining.NotMarried single -> {
                // Le client n'affiche le bouton qu'aux personnages mariés.
            }
            case Joining.Overloaded overloaded -> tell(OVERLOADED);
            case Joining.SpouseAway away -> {
                tell(away.spouse() == Gender.FEMALE ? WIFE_AWAY : HUSBAND_AWAY);
                showSpouse();
            }
            case Joining.Impossible impossible ->
                    tell(impossible.spouse() == Gender.FEMALE ? WIFE_OUT_OF_REACH : HUSBAND_OUT_OF_REACH);
        }
    }

    private void tell(String message) {
        sink.send(new ChatResponse.InfoMessage(message, ""));
    }
}
