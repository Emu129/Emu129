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

    /**
     * Le chef laisse sa place à un autre membre.
     *
     * @return faux s'il n'est pas chef ou si l'autre n'est pas dans son groupe
     */
    boolean promote(CharacterId leaderId, CharacterId memberId);

    /** Le joueur suit un autre membre du groupe à la boussole, ou arrête de le suivre. */
    void follow(CharacterId characterId, CharacterId followedId, boolean following);

    /** Le chef fait suivre un membre (lui compris) par tout le groupe, ou arrête tout le monde. */
    void followAll(CharacterId leaderId, CharacterId followedId, boolean following);

    /** Montre au joueur où sont les membres de son groupe. */
    void locate(CharacterId characterId);

    /** Le joueur vient d'arriver sur une carte : la boussole de ceux qui le suivent change. */
    void arrived(CharacterId characterId);

    /** Les membres du groupe du joueur, lui compris ; vide s'il n'a pas de groupe. */
    List<CharacterId> partyOf(CharacterId characterId);

    /** Le chef du groupe du joueur ; le joueur lui-même s'il n'a pas de groupe. */
    CharacterId leaderOf(CharacterId characterId);
}
