package fr.emu129.application.port.in.character;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristic;

/** Le joueur répartit ses points : caractéristiques et sorts. */
public interface ProgressCharacterUseCase {

    /**
     * Investit des points dans une caractéristique ; le joueur reçoit sa fiche à jour dans tous les cas.
     *
     * @return false s'il n'avait pas assez de points ou n'est pas en jeu
     */
    boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic);

    /**
     * Monte d'un coup une caractéristique jusqu'à ce nombre de crans ; le joueur reçoit une seule fiche à jour.
     *
     * @return false s'il n'avait pas de quoi monter d'un cran ou n'est pas en jeu
     */
    boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic, int times);

    /** S'il a verrouillé son expérience : il n'en gagne plus. */
    boolean isExperienceLocked(CharacterId characterId);

    /** Verrouille ou déverrouille son expérience. */
    void lockExperience(CharacterId characterId, boolean locked);

    SpellBoostResult boostSpell(CharacterId characterId, int spellId);

    /** Range un sort connu dans une case de la barre ; ignoré si c'est impossible. */
    void moveSpell(CharacterId characterId, int spellId, int position);

    /**
     * Retire de la barre le sort rangé dans cette case.
     *
     * @return false si la case est vide ou si le joueur n'est pas en jeu
     */
    boolean removeSpellFromBar(CharacterId characterId, int position);
}
