package fr.emu129.application.service.guild;

import fr.emu129.application.service.siege.SiegeBattles;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.TaxCollectorId;

/** Les combats livrés contre des percepteurs. */
public interface TaxCollectorBattles extends SiegeBattles<TaxCollectorId> {

    /** @return faux si l'un des deux ne peut pas se battre */
    boolean attack(CharacterId attackerId, TaxCollectorProfile target);
}
