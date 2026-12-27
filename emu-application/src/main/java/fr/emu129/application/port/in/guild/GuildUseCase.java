package fr.emu129.application.port.in.guild;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildRights;

/** Les guildes : créer, inviter, exclure, rangs et droits, textes, améliorations des percepteurs. */
public interface GuildUseCase {

    enum Creation {
        CREATED,
        ALREADY_IN_GUILD,
        /** Nom déjà pris, ou contraire aux règles. */
        NAME_REFUSED,
        /** Blason déjà pris, ou inconnu du client. */
        EMBLEM_REFUSED,
        ITEM_MISSING,
        /** Il n'a pas ouvert la fenêtre de création. */
        NOT_CREATING
    }

    enum Invitation {
        SENT,
        /** Personne de connecté sous ce nom. */
        NOT_FOUND,
        ALREADY_IN_GUILD,
        /** L'un des deux a déjà une invitation en cours, ou l'invité combat. */
        BUSY,
        NOT_ALLOWED,
        /** Le niveau de la guilde n'accepte pas plus de membres. */
        FULL
    }

    /** Ce que devient l'exclusion ou le départ d'un membre, avec les noms de l'auteur et du membre. */
    record Departure(Outcome outcome, String authorName, String memberName) {

        public enum Outcome {
            DONE,
            NOT_ALLOWED,
            NOT_A_MEMBER,
            /** Le meneur ne part pas tant que d'autres restent : il nomme d'abord son successeur. */
            LEADER_STAYS
        }
    }

    /**
     * Le joueur s'est arrêté devant l'objet de cette cellule : si c'est celui de la salle de création, la fenêtre
     * s'ouvre, ou il apprend ce qui manque.
     *
     * @return faux si ce n'est pas l'objet de création
     */
    boolean openCreation(CharacterId characterId, int cellId);

    /** Fonde la guilde ; la Guildalogemme est consommée. */
    Creation create(CharacterId characterId, GuildRequestedLook look);

    /** Il ferme la fenêtre de création. */
    void cancelCreation(CharacterId characterId);

    /** Sa guilde ; vide s'il n'en a pas. */
    Optional<GuildSheet> guildOf(CharacterId characterId);

    /** Les membres de sa guilde. */
    List<GuildMemberSheet> membersFor(CharacterId characterId);

    Invitation invite(CharacterId inviterId, String invitedName);

    void acceptInvitation(CharacterId invitedId);

    /** L'invité refuse, ou celui qui invite annule. */
    void refuseInvitation(CharacterId characterId);

    /** Exclut ce membre, ou quitte la guilde si c'est son propre nom. */
    Departure dismiss(CharacterId authorId, String memberName);

    /** Change le rang, la part d'expérience et les droits d'un membre, dans la limite des droits de l'auteur. */
    void changeMember(CharacterId authorId, CharacterId memberId, int rank, int experiencePercent,
                      GuildRights rights);

    /** @return faux sans le droit de l'écrire */
    boolean writeNote(CharacterId authorId, String text);

    /** @return faux sans le droit de l'écrire */
    boolean writeInformation(CharacterId authorId, String text);

    /** Le meneur renomme des rangs ; un nom vide rend celui d'origine. */
    void renameRanks(CharacterId authorId, Map<Integer, String> names);

    /** Le meneur rend à tous les rangs leur nom d'origine. */
    void resetRankNames(CharacterId authorId);

    /** @return faux sans le droit, sans points ou au plafond */
    boolean improve(CharacterId authorId, GuildCharacteristic characteristic);

    /** @return faux sans le droit, sans points ou au niveau maximal */
    boolean improveSpell(CharacterId authorId, int spellId);

    /** Il quitte le jeu : ses invitations et sa création en cours tombent. */
    void leaveGame(CharacterId characterId);
}
