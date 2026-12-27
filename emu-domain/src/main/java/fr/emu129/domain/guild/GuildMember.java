package fr.emu129.domain.guild;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;

/**
 * Un membre d'une guilde.
 *
 * @param rank              son rang : numéro du fichier lang « ranks » du client, 1 pour le meneur
 * @param experiencePercent part de son expérience de combat donnée à la guilde
 * @param experienceGiven   ce que la guilde a reçu de lui
 */
public record GuildMember(CharacterId id, int rank, GuildRights rights, int experiencePercent, long experienceGiven) {

    public static final int LEADER_RANK = 1;
    /** « Bras Droit » : le rang que prend un meneur qui laisse sa place. */
    public static final int SECOND_RANK = 2;
    /** « À l'essai ». */
    public static final int TRIAL_RANK = 0;
    public static final int MAX_RANK = 35;
    public static final int MAX_EXPERIENCE_PERCENT = 90;

    public GuildMember {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rights, "rights");
        if (rank < TRIAL_RANK || rank > MAX_RANK || (rank == LEADER_RANK) != rights.equals(GuildRights.LEADER)) {
            throw new IllegalArgumentException("Invalid guild rank " + rank + " with rights " + rights.mask());
        }
        if (experiencePercent < 0 || experiencePercent > MAX_EXPERIENCE_PERCENT || experienceGiven < 0) {
            throw new IllegalArgumentException("Invalid guild experience share");
        }
    }

    public static GuildMember leader(CharacterId id) {
        return new GuildMember(id, LEADER_RANK, GuildRights.LEADER, 0, 0);
    }

    public static GuildMember newcomer(CharacterId id) {
        return new GuildMember(id, TRIAL_RANK, GuildRights.NONE, 0, 0);
    }

    public boolean isLeader() {
        return rank == LEADER_RANK;
    }

    public boolean can(GuildRight right) {
        return rights.allows(right);
    }

    /** Il prend la tête de la guilde. */
    public GuildMember promoted() {
        return new GuildMember(id, LEADER_RANK, GuildRights.LEADER, experiencePercent, experienceGiven);
    }

    /** Il laisse la tête de la guilde et garde tous les autres droits. */
    public GuildMember steppedDown() {
        return new GuildMember(id, SECOND_RANK, GuildRights.EVERYTHING, experiencePercent, experienceGiven);
    }

    /**
     * Ce membre après la demande d'un autre (ou de lui-même) ; ce que son auteur n'a pas le droit de changer reste
     * tel quel. Personne ne touche au rang ni aux droits du meneur, ni à ses propres droits. Nommer un meneur est
     * une autre affaire : voir {@link #promoted()}.
     */
    public GuildMember changedBy(GuildMember author, int newRank, int newPercent, GuildRights newRights) {
        boolean himself = author.id().equals(id);
        boolean rankKept = isLeader() || newRank == LEADER_RANK || newRank < TRIAL_RANK || newRank > MAX_RANK
                || !author.can(GuildRight.MANAGE_RANKS);
        boolean rightsKept = isLeader() || himself || !author.can(GuildRight.MANAGE_RIGHTS);
        boolean percentKept = newPercent < 0 || newPercent > MAX_EXPERIENCE_PERCENT
                || !author.can(GuildRight.MANAGE_ALL_EXPERIENCE)
                && !(himself && author.can(GuildRight.MANAGE_OWN_EXPERIENCE))
                || isLeader() && !himself;
        return new GuildMember(id, rankKept ? rank : newRank, rightsKept ? rights : newRights,
                percentKept ? experiencePercent : newPercent, experienceGiven);
    }
}
