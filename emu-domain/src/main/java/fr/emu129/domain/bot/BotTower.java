package fr.emu129.domain.bot;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.world.MapPosition;

/** Une tour dont les bots livrent les combats, étage par étage. Ouvrir ses étages reste l'affaire des joueurs. */
public interface BotTower {

    String name();

    /** Une de ses salles ? */
    boolean holds(int mapId);

    /** Les étages ouverts à tous qui se gagnent au combat, du premier au dernier. */
    List<Floor> openFloors();

    /** Les étages qu'il a déjà vaincus. */
    Set<Integer> beatenBy(CharacterId bot);

    /** Il relève le défi de cet étage : une victoire comptera pour lui. */
    void begin(CharacterId bot, int floor);

    /**
     * @param entrance  où l'on arrive dans sa salle
     * @param champions le combat à gagner ; il se joue seul s'il a une scène
     */
    record Floor(int number, MapPosition entrance, ArrangedFight champions) {

        public Floor {
            Objects.requireNonNull(entrance, "entrance");
            Objects.requireNonNull(champions, "champions");
        }

        public boolean isPlayedAlone() {
            return champions.scene().isPresent();
        }
    }
}
