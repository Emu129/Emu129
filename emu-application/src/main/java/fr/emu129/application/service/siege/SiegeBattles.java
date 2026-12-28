package fr.emu129.application.service.siege;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Les combats livrés contre ce que des joueurs viennent défendre : percepteurs, prismes.
 *
 * @param <K> numéro de ce que l'on attaque
 */
public interface SiegeBattles<K> {

    enum Enrolment {
        ENROLLED,
        /** Il combat déjà, ou défend autre chose. */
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
     * @param reservists  ceux qui prendront la place des défenseurs absents
     */
    record SiegeReport(boolean recruiting, Duration remaining, Duration recruitment, int maxDefenders,
                       List<Defender> defenders, List<Defender> reservists, List<PlayerCharacter> attackers) {
        public SiegeReport {
            defenders = List.copyOf(defenders);
            reservists = List.copyOf(reservists);
            attackers = List.copyOf(attackers);
        }
    }

    /** Vide si personne ne l'attaque. */
    Optional<SiegeReport> siegeOf(K id);

    /**
     * Inscrit un défenseur ; il rejoindra le combat à la fin des inscriptions.
     *
     * @param replaced celui dont il prend la place, s'il est prioritaire et que l'autre ne l'est pas
     */
    Enrolment enrol(K id, Defender defender, Optional<CharacterId> replaced);

    /** Il n'ira plus rien défendre. */
    void withdraw(CharacterId defenderId);
}
