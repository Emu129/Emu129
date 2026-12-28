package fr.emu129.network.game;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Le personnage de cette connexion, partagé par les gestionnaires de ses demandes. */
final class ActivePlayer {

    private final MessageSink sink;
    private final FightUseCase fights;
    /** Rechargé quand un maître du jeu le renomme. */
    private volatile PlayerCharacter character;
    private boolean inGame;

    ActivePlayer(MessageSink sink, FightUseCase fights, PlayerCharacter character) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.character = Objects.requireNonNull(character, "character");
    }

    PlayerCharacter character() {
        return character;
    }

    CharacterId id() {
        return character.id();
    }

    CharacterName name() {
        return character.name();
    }

    void reload(PlayerCharacter fresh) {
        character = Objects.requireNonNull(fresh, "fresh");
    }

    /** Vrai de son entrée sur la carte à sa déconnexion. */
    boolean inGame() {
        return inGame;
    }

    void enterGame() {
        inGame = true;
    }

    void leaveGame() {
        inGame = false;
    }

    boolean fighting() {
        return fights.isFighting(character.id());
    }

    /** GA;2 puis GDM : le client quitte sa carte et charge la nouvelle, puis demandera son contenu (GI). */
    void changeMap(GameMap map) {
        changeMap(map, OptionalInt.empty());
    }

    void changeMap(GameMap map, OptionalInt cinematicId) {
        sink.send(new MapResponse.MapChangeStarted(character.id().value(), cinematicId));
        sink.send(new MapResponse.MapData(map.id(), map.version(), map.key()));
        sink.send(new FightFlagResponse.FightCount(0));
    }
}
