package fr.emu129.application.port.in.character;

import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.world.GameMap;

/** Ce que peut faire un personnage sans énergie : libérer son âme, puis retrouver la vie près d'un phénix. */
public interface AfterlifeUseCase {

    /** Vivant s'il n'est pas en jeu. */
    LifeState stateOf(CharacterId characterId);

    /**
     * L'âme quitte la tombe et arrive, en fantôme, près de la statue de phénix la plus proche.
     *
     * @return la carte où elle arrive ; vide si le personnage n'est pas une tombe, ou s'il reste où il est
     */
    Optional<GameMap> releaseSoul(CharacterId characterId);

    /** Le fantôme qui se tient contre une statue de phénix revient à la vie ; sans effet sinon. */
    void approachPhoenix(CharacterId characterId);
}
