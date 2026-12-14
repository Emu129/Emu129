package fr.emu129.application.port.in.social;

import java.util.List;

import fr.emu129.domain.character.CharacterId;

/** Les groupes : inviter, accepter ou refuser, quitter, exclure. Les membres apprennent tout par leur connexion. */
public interface PartyUseCase {

    /** Ce que devient une invitation. */
    enum Invitation {
        SENT,
        /** Personne de connecté sous ce nom. */
        NOT_FOUND,
        /** L'invité est déjà dans un groupe ou a déjà une invitation en cours. */
        ALREADY_IN_PARTY,
        /** Le groupe de celui qui invite est complet. */
        FULL
    }

    /** Inviter le joueur connecté sous ce nom dans son groupe ; tout membre peut inviter. */
    Invitation invite(CharacterId inviterId, String invitedName);

    /** L'invité accepte : il entre dans le groupe de celui qui l'a invité (créé s'il n'existait pas). */
    void accept(CharacterId invitedId);

    /** L'invité refuse, ou celui qui invite annule. */
    void refuse(CharacterId characterId);

    /** Quitter son groupe (aussi à la déconnexion). */
    void leave(CharacterId characterId);

    /**
     * Le chef exclut un membre.
     *
     * @return faux s'il n'est pas chef ou si l'autre n'est pas dans son groupe
     */
    boolean kick(CharacterId leaderId, CharacterId memberId);

    /** Les membres du groupe du joueur, lui compris ; vide s'il n'a pas de groupe. */
    List<CharacterId> partyOf(CharacterId characterId);

    /** Le chef du groupe du joueur ; le joueur lui-même s'il n'a pas de groupe. */
    CharacterId leaderOf(CharacterId characterId);
}
