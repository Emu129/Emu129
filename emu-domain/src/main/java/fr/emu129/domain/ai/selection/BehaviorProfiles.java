package fr.emu129.domain.ai.selection;

import fr.emu129.domain.fight.Fighter;

/** Où trouver le groupe de comportements d'un combattant joué par l'IA. */
@FunctionalInterface
public interface BehaviorProfiles {

    BehaviorProfile profileOf(Fighter fighter);
}
