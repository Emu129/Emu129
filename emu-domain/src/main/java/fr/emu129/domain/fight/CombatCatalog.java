package fr.emu129.domain.fight;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.spell.SpellLevel;

/**
 * Ce que le combat doit aller chercher dans les données du jeu pendant un sort : le sort d'un piège ou d'un glyphe,
 * le monstre d'une invocation.
 */
public interface CombatCatalog {

    /** Rien : ni invocation, ni piège, ni glyphe ne se déclenche. */
    CombatCatalog NONE = new CombatCatalog() {
        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return Optional.empty();
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return Optional.empty();
        }
    };

    Optional<SpellLevel> spellLevel(int spellId, int level);

    /**
     * Un monstre invoqué, prêt à combattre.
     *
     * @param grade grade du monstre (1 à 5…)
     * @param id    identifiant à lui donner dans le combat
     */
    Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId);

    /** Les sorts passifs de ce combattant, au niveau où il les a. */
    default List<SpellLevel> passivesOf(Fighter fighter) {
        return List.of();
    }
}
