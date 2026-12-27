package fr.emu129.application.port.in.character;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;

/** Camp du personnage : ses ailes, qu'il déploie ou range, et son honneur. */
public interface ShowWingsUseCase {

    /** Le camp du personnage, à jour ; neutre s'il est inconnu. */
    Allegiance of(CharacterId characterId);

    /**
     * Déploie ou range ses ailes ; les ranger coûte une part de son honneur.
     *
     * @return faux s'il est neutre ou en combat, ou si ses ailes sont déjà ainsi
     */
    boolean showWings(CharacterId characterId, boolean shown);
}
