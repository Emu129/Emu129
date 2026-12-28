package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.character.ShowWingsUseCase;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Ailes d'alignement du joueur, et services que son déshonneur lui ferme. */
final class AllegianceHandler {

    /** « Votre déshonneur ne vous permet pas de faire cette action. » */
    private static final String DISGRACED_MESSAGE_ID = "183";
    /** « Pour utiliser le canal d'alignement vous devez développer vos ailes à 3 ou plus… » */
    private static final String CHANNEL_LOCKED_MESSAGE_ID = "0106";

    private final MessageSink sink;
    private final ShowWingsUseCase wings;
    private final CharacterId characterId;

    AllegianceHandler(MessageSink sink, ShowWingsUseCase wings, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.wings = Objects.requireNonNull(wings, "wings");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /** Sa place dans son camp, que le client oublie à chaque sélection du personnage. */
    void sendSpecialization() {
        sink.send(new CharacterResponse.Alignment(wings.of(characterId).specialization()));
    }

    /** Le client demande ce que ranger ses ailes coûterait, et pose la question au joueur. */
    void tellWingsLoss() {
        Allegiance allegiance = wings.of(characterId);
        if (allegiance.wingsShown()) {
            sink.send(new CharacterResponse.WingsLoss(allegiance.wingsLoss()));
        }
    }

    void showWings(boolean shown) {
        if (!wings.showWings(characterId, shown)) {
            sink.send(new MapResponse.ActionRefused());
        }
    }

    /** @return vrai si son déshonneur lui ferme ce service : il en est prévenu */
    boolean refuses(Sanction sanction) {
        boolean refused = sanction.appliesTo(wings.of(characterId));
        if (refused) {
            sink.send(new ChatResponse.InfoMessage(DISGRACED_MESSAGE_ID, ""));
        }
        return refused;
    }

    /** Pourquoi le canal d'alignement lui est fermé. */
    void explainChannel() {
        if (!refuses(Sanction.ALIGNMENT_CHANNEL)) {
            sink.send(new ChatResponse.InfoMessage(CHANNEL_LOCKED_MESSAGE_ID, ""));
        }
    }
}
