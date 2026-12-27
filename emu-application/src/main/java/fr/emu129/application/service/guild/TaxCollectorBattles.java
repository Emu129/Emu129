package fr.emu129.application.service.guild;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.TaxCollectorId;

/** Les combats livrés contre des percepteurs. */
public interface TaxCollectorBattles {

    enum Enrolment {
        ENROLLED,
        /** Il combat déjà, ou défend un autre percepteur. */
        BUSY,
        /** Plus personne n'est attendu : trop tard, ou plus de place. */
        REFUSED
    }

    /** @param priority son rang de défense passe avant celui des autres */
    record Defender(PlayerCharacter character, boolean priority) {
        public Defender {
            Objects.requireNonNull(character, "character");
        }

        public CharacterId id() {
            return character.id();
        }
    }

    /**
     * @param recruiting  des défenseurs peuvent encore s'inscrire ; sinon, le combat a commencé
     * @param remaining   temps qu'il leur reste
     * @param recruitment temps qu'ils ont en tout
     */
    record SiegeReport(boolean recruiting, Duration remaining, Duration recruitment, int maxDefenders,
                 List<Defender> defenders, List<PlayerCharacter> attackers) {
        public SiegeReport {
            defenders = List.copyOf(defenders);
            attackers = List.copyOf(attackers);
        }
    }

    /** @return faux si l'un des deux ne peut pas se battre */
    boolean attack(CharacterId attackerId, TaxCollectorProfile target);

    /** Vide si personne ne l'attaque. */
    Optional<SiegeReport> siegeOf(TaxCollectorId id);

    /**
     * Inscrit un défenseur ; il rejoindra le combat à la fin des inscriptions.
     *
     * @param replaced celui dont il prend la place, s'il est prioritaire et que l'autre ne l'est pas
     */
    Enrolment enrol(TaxCollectorId id, Defender defender, Optional<CharacterId> replaced);

    /** Il n'ira pas défendre de percepteur. */
    void withdraw(CharacterId defenderId);
}
