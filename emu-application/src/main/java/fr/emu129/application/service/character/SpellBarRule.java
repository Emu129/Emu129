package fr.emu129.application.service.character;

import fr.emu129.domain.character.Spellbook;

/** Ce qu'un module de gameplay change à la barre de sorts. */
public interface SpellBarRule {

    /** Le jeu : une barre libre, et tous les sorts connus servent en combat. */
    SpellBarRule NONE = new SpellBarRule() {
        @Override
        public Spellbook arrange(Spellbook spellbook) {
            return spellbook;
        }

        @Override
        public Spellbook fighting(Spellbook spellbook) {
            return spellbook;
        }
    };

    /** La barre telle qu'elle doit rester. */
    Spellbook arrange(Spellbook spellbook);

    /** Les sorts, passifs compris, qui servent en combat. */
    Spellbook fighting(Spellbook spellbook);
}
