package fr.emu129.application.service.conquest;

import fr.emu129.application.service.siege.SiegeBattles;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;

/** Les combats livrés contre des prismes. */
public interface PrismBattles extends SiegeBattles<PrismId> {

    /** @return faux si l'un des deux ne peut pas se battre */
    boolean attack(CharacterId attackerId, Prism prism);

    /**
     * Un défenseur et un réserviste échangent leurs places.
     *
     * @return faux si l'un d'eux n'a pas la place attendue, ou si les inscriptions sont closes
     */
    boolean exchange(PrismId id, CharacterId fighterId, CharacterId reservistId);
}
