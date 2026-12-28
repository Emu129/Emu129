package fr.emu129.application.service.conquest;

import fr.emu129.application.service.siege.SiegeWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.PrismId;
import fr.emu129.domain.fight.FightTeam;

/** Ce que la conquête apprend des combats. Chaque appel tient le verrou du combat. */
public interface PrismWatch extends SiegeWatch<PrismId> {

    /** Honneur que gagne chaque vainqueur. */
    int honourOf(PrismId id, FightTeam winner);

    /** Honneur de ce défenseur vainqueur : rien s'il vient déjà d'en gagner à défendre. */
    int defenceHonourOf(CharacterId defenderId, int stake);
}
