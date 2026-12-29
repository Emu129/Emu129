package fr.emu129.application.service.world;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.MapPosition;

/**
 * Progression dans les donjons : une victoire dans une salle fait passer à la suivante. L'entrée se fait par le
 * dialogue du gardien, contre la clef du donjon.
 */
public final class Dungeons {

    private final DungeonRepository dungeons;
    private final CharacterRepository characters;
    private final RandomGenerator random;

    public Dungeons(DungeonRepository dungeons, CharacterRepository characters, RandomGenerator random) {
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.random = Objects.requireNonNull(random, "random");
    }

    public boolean isRoom(int mapId) {
        return dungeons.findRoom(mapId).isPresent();
    }

    /** La carte est dans un donjon, qu'une victoire y mène ailleurs ou non. */
    public boolean contains(int mapId) {
        return dungeons.isInDungeon(mapId);
    }

    /**
     * Où mène une victoire contre les monstres de cette carte. Tirée une fois par combat : tous les vainqueurs
     * arrivent dans la même salle, même dans un labyrinthe.
     *
     * @return la salle suivante ; vide si la carte n'est pas une salle de donjon
     */
    public Optional<MapPosition> nextRoomAfterVictory(int mapId) {
        return dungeons.findRoom(mapId).map(room -> room.nextRoom(random));
    }

    /** Le vainqueur passe dans la salle suivante, même hors ligne : il s'y retrouvera à sa connexion. */
    public void enter(CharacterId characterId, MapPosition room) {
        characters.updatePosition(characterId, room);
    }

    public List<Dungeon> all() {
        return dungeons.findAll();
    }
}
