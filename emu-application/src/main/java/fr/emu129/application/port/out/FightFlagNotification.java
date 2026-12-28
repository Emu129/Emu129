package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.TeamOption;

/** Les combats vus de la carte : défis, agressions, drapeaux et équipes. */
public sealed interface FightFlagNotification extends GameNotification {

    /** Un joueur en défie un autre : le défié peut accepter ou refuser. */
    record ChallengeProposed(long challengerId, long targetId) implements FightFlagNotification {
    }

    /** Le défi est accepté (le combat commence) ou refusé, ou annulé. */
    record ChallengeAnswered(long challengerId, long targetId, boolean accepted) implements FightFlagNotification {
    }

    /** Un joueur en agresse un autre : le combat commence. */
    record PlayerAggressed(long attackerId, long targetId) implements FightFlagNotification {
    }

    /** Sur la carte, les épées de ce meneur montrent si le combat est fermé aux spectateurs. */
    record FlagClosedToSpectators(long leaderId, boolean closed) implements FightFlagNotification {
    }

    /** Sur la carte, les épées de ce meneur montrent, ou non, cette option. */
    record FlagOptionChanged(long leaderId, TeamOption option, boolean enabled) implements FightFlagNotification {
        public FlagOptionChanged {
            Objects.requireNonNull(option, "option");
        }
    }

    /** Nombre de combats en cours sur la carte. */
    record FightCountChanged(int fights) implements FightFlagNotification {
    }

    /** Les épées d'un combat en placement sur la carte, une par équipe, avec qui est dedans. */
    record FightFlagShown(int fightId, FightType type, List<FightFlag> flags) implements FightFlagNotification {
        public FightFlagShown {
            flags = List.copyOf(flags);
        }
    }

    /**
     * Une équipe vue de la carte.
     *
     * @param leaderId identifiant à renvoyer pour rejoindre cette équipe
     * @param cellId   où sont plantées ses épées
     * @param alignment camp de l'équipe dans une agression ; vide dans un autre combat
     */
    record FightFlag(long leaderId, int cellId, boolean monsters, Optional<Alignment> alignment,
                     List<Fighter> members) {
        public FightFlag {
            Objects.requireNonNull(alignment, "alignment");
            members = List.copyOf(members);
        }
    }

    /** Le combat a commencé ou s'est terminé : ses épées disparaissent. */
    record FightFlagRemoved(int fightId) implements FightFlagNotification {
    }

    /** Un joueur arrive dans une équipe d'un combat en placement, ou en repart. */
    record FightTeamChanged(long leaderId, List<Fighter> added, List<Long> removed) implements FightFlagNotification {
        public FightTeamChanged {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
        }
    }
}
