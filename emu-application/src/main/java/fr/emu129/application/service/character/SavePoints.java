package fr.emu129.application.service.character;

import java.util.Objects;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

/** Où un personnage revient après une défaite : le zaap où il s'est sauvegardé, sinon la position de départ. */
public final class SavePoints {

    private final CharacterRepository characters;
    private final MapPosition start;

    public SavePoints(CharacterRepository characters, MapPosition start) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.start = Objects.requireNonNull(start, "start");
    }

    public MapPosition of(CharacterId characterId) {
        return characters.findSavePoint(characterId).orElse(start);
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
