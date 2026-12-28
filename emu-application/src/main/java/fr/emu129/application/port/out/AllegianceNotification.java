package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntSearchStatus;

/** L'alignement, la conquête, la chasse et la guilde. */
public sealed interface AllegianceNotification extends GameNotification {

    /** Sa place dans son camp a changé ; 0 s'il est redevenu neutre. */
    record SpecializationChanged(int specializationId) implements AllegianceNotification {
    }

    /**
     * Ce qui vient de changer dans son honneur, son déshonneur ou son niveau d'alignement.
     *
     * @param values nombres à dire au joueur, dans l'ordre du message
     */
    record AllegianceChanged(Event event, List<Integer> values) implements AllegianceNotification {

        public AllegianceChanged {
            Objects.requireNonNull(event, "event");
            values = List.copyOf(values);
        }

        public enum Event {
            HONOUR_WON,
            HONOUR_LOST,
            /** Perdu pour avoir rangé ses ailes. */
            HONOUR_GIVEN_UP,
            GRADE_UP,
            GRADE_DOWN,
            DISGRACE_WON,
            DISGRACE_REDEEMED,
            /** Points gagnés, puis niveau atteint. */
            LEVEL_RAISED
        }
    }

    /** Un joueur attaque un percepteur : le combat commence. */
    record TaxCollectorAggressed(CharacterId attackerId, TaxCollectorId targetId) implements AllegianceNotification {
    }

    /** Un joueur attaque un prisme : les joueurs de la carte le lisent. */
    record PrismAggressed(CharacterId attackerId, Prism prism) implements AllegianceNotification {
    }

    /** Un prisme apparaît sur la carte : il vient d'être posé, ou il a résisté. */
    record PrismAppeared(Prism prism) implements AllegianceNotification {
    }

    /** Ce qu'il advient de la conquête de territoire. */
    record ConquestChanged(ConquestEvent event) implements AllegianceNotification {
    }

    /** Le joueur qu'il chasse ; vide s'il ne chasse plus personne. */
    record HuntTargetChanged(Optional<CharacterId> targetId) implements AllegianceNotification {
        public HuntTargetChanged {
            Objects.requireNonNull(targetId, "targetId");
        }
    }

    /**
     * Sa recherche d'une cible avance.
     *
     * @param lastOutcome issue de son contrat le plus récent ; vide s'il n'en a jamais eu
     */
    record HuntSearchChanged(HuntSearchStatus before, HuntSearchStatus after, Optional<Hunt.Outcome> lastOutcome)
            implements AllegianceNotification {
        public HuntSearchChanged {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
            Objects.requireNonNull(lastOutcome, "lastOutcome");
        }
    }

    /** Le joueur que cherche son parchemin n'est pas en jeu. */
    record HuntTargetNotFound() implements AllegianceNotification {
    }

    /** Guilde : voir {@link GuildEvent}. */
    record GuildChanged(GuildEvent event) implements AllegianceNotification {
        public GuildChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** Un percepteur se pose sur la carte, ou y revient après un combat. */
    record TaxCollectorAppeared(TaxCollector collector, GuildIdentity guild, int level) implements AllegianceNotification {
        public TaxCollectorAppeared {
            Objects.requireNonNull(collector, "collector");
            Objects.requireNonNull(guild, "guild");
        }
    }
}
