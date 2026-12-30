package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntPredicate;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

/** Où un personnage revient après une défaite : le zaap où il s'est sauvegardé, sinon le départ de sa classe. */
public final class SavePoints {

    private final CharacterRepository characters;
    private final Function<Breed, MapPosition> starts;
    private final IntPredicate closedMaps;

    /** Le même départ pour toutes les classes. */
    public SavePoints(CharacterRepository characters, MapPosition start) {
        this(characters, breed -> start);
    }

    /** @param starts où commence chaque classe */
    public SavePoints(CharacterRepository characters, Function<Breed, MapPosition> starts) {
        this(characters, starts, mapId -> false);
    }

    /**
     * @param starts     où commence chaque classe
     * @param closedMaps les cartes fermées sur ce serveur : s'y être sauvegardé ne compte plus
     */
    public SavePoints(CharacterRepository characters, Function<Breed, MapPosition> starts, IntPredicate closedMaps) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.starts = Objects.requireNonNull(starts, "starts");
        this.closedMaps = Objects.requireNonNull(closedMaps, "closedMaps");
    }

    public MapPosition of(CharacterId characterId) {
        return characters.findSavePoint(characterId)
                .filter(saved -> !closedMaps.test(saved.mapId()))
                .orElseGet(() -> characters.findById(characterId)
                        .map(PlayerCharacter::breed).map(starts)
                        .orElseThrow(() -> new IllegalStateException("Unknown character " + characterId)));
    }

    public void save(CharacterId characterId, MapPosition position) {
        characters.updateSavePoint(characterId, position);
    }

    /** La défaite le renvoie à son point de sauvegarde, même hors ligne : il s'y retrouvera à sa connexion. */
    public MapPosition sendBack(CharacterId characterId) {
        MapPosition position = of(characterId);
        characters.updatePosition(characterId, position);
        return position;
    }
}
