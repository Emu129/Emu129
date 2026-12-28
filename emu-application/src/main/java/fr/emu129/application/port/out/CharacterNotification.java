package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.Spellbook;

/** Ce qui change chez le personnage : vie, énergie, expérience, sorts, monture, maison. */
public sealed interface CharacterNotification extends GameNotification {

    /** La fiche du joueur change (équipement, kamas…). */
    record CharacteristicsChanged(CharacterSheet sheet) implements CharacterNotification {
        public CharacteristicsChanged {
            Objects.requireNonNull(sheet, "sheet");
        }
    }

    /** La vie du joueur remonte désormais d'un point toutes les intervalMillis (debout ou assis). */
    record LifeRegenerationChanged(int intervalMillis) implements CharacterNotification {
    }

    /** Une défaite a coûté de l'énergie au joueur : message dans la discussion. */
    record EnergyLost(int points) implements CharacterNotification {
    }

    /** Le joueur regagne de l'énergie (potion…) : message dans la discussion. */
    record EnergyRestored(int points) implements CharacterNotification {
    }

    /** L'énergie du joueur est dangereusement basse : fenêtre d'avertissement. */
    record EnergyLow(int points) implements CharacterNotification {
    }

    /** Mort dans un donjon, où les tombes sont interdites : la sienne est à son point de sauvegarde. */
    record TombForbidden() implements CharacterNotification {
    }

    /** Le joueur vient de mourir, de libérer son âme ou de revenir à la vie. */
    record LifeStateChanged(LifeState state) implements CharacterNotification {

        public LifeStateChanged {
            Objects.requireNonNull(state, "state");
        }
    }

    /** Le joueur regagne des points de vie (pain, potion…) : message dans la discussion. */
    record LifeRestored(int points) implements CharacterNotification {
    }

    /** Le joueur gagne de l'expérience en utilisant un objet (parchemin…) : message dans la discussion. */
    record ExperienceGained(long points) implements CharacterNotification {
    }

    /** Le joueur gagne des points de base d'une caractéristique (parchemin…) : message dans la discussion. */
    record CharacteristicGained(Characteristic characteristic, int points) implements CharacterNotification {
        public CharacteristicGained {
            Objects.requireNonNull(characteristic, "characteristic");
        }
    }

    /** Le joueur gagne des points de caractéristiques à investir : message dans la discussion. */
    record CharacteristicPointsGained(int points) implements CharacterNotification {
    }

    /** Le joueur gagne des points de sorts : message dans la discussion. */
    record SpellPointsGained(int points) implements CharacterNotification {
    }

    /**
     * Le joueur a oublié un niveau d'un sort (potion d'oubli).
     *
     * @param level  niveau qu'avait le sort
     * @param points points de sorts rendus
     */
    record SpellLevelForgotten(int level, int points) implements CharacterNotification {
    }

    /** Le joueur choisit dans une fenêtre le sort qu'il veut oublier. */
    record SpellForgettingOpened() implements CharacterNotification {
    }

    /** Le joueur passe à un autre niveau. */
    record LevelChanged(int level) implements CharacterNotification {
    }

    /** Il vient de quitter une incarnation : il doit se reposer une minute avant la suivante. */
    record IncarnationTooSoon() implements CharacterNotification {
    }

    /** Les sorts du joueur changent (appris, oubliés, remis au niveau 1, ou ceux d'une incarnation). */
    record SpellsChanged(Spellbook spellbook) implements CharacterNotification {
        public SpellsChanged {
            Objects.requireNonNull(spellbook, "spellbook");
        }
    }

    /** Le joueur apprend un sort (message dans la discussion). */
    record SpellLearned(int spellId) implements CharacterNotification {
    }

    /** Dragodindes : voir {@link MountNotice}. */
    record MountChanged(MountNotice notice) implements CharacterNotification {
        public MountChanged {
            Objects.requireNonNull(notice, "notice");
        }
    }

    /** Maisons, leurs coffres et leurs codes : voir {@link HouseEvent}. */
    record HouseChanged(HouseEvent event) implements CharacterNotification {
        public HouseChanged {
            Objects.requireNonNull(event, "event");
        }
    }
}
