package fr.emu129.application.port.in.fight;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.PathStep;

/**
 * Combats contre les monstres et entre joueurs (défis, agressions). Tout ce que voient les combattants leur parvient
 * par leur connexion ; les méthodes ne disent que si la demande a été prise en compte.
 */
public interface FightUseCase {

    /**
     * Le joueur vient de s'arrêter : s'il est sur un groupe de monstres, juste à côté, ou dans
     * la zone d'un groupe agressif, le combat commence.
     *
     * @return vrai si un combat a commencé
     */
    boolean engageMonsters(CharacterId characterId);

    /**
     * Un PNJ lance ces monstres contre le joueur, là où il se trouve.
     *
     * @return faux si le joueur ne peut pas se battre ou si l'un des monstres n'existe pas
     */
    boolean fightMonsters(CharacterId characterId, ArrangedFight arranged);

    default boolean fightMonsters(CharacterId characterId, List<SummonedMonster> summoned) {
        return fightMonsters(characterId, new ArrangedFight(summoned));
    }

    boolean isFighting(CharacterId characterId);

    /**
     * Rejoindre un combat contre des monstres pendant son placement, dans l'équipe des joueurs.
     *
     * @param teamId identifiant du meneur de l'équipe, tel que les épées le montrent
     */
    Joining joinFight(CharacterId characterId, int fightId, long teamId);

    enum Joining {
        JOINED,
        /** Son meneur a fermé l'équipe, ou la réserve à son groupe. */
        TEAM_CLOSED,
        /** L'équipe a déjà tous les joueurs que ce serveur admet dans un combat. */
        TEAM_FULL,
        /** Le combat a commencé, est complet, est ailleurs, ou le joueur ne peut pas se battre. */
        REFUSED
    }

    /** Pendant le placement, le meneur d'une équipe active ou désactive une option ; sans effet pour les autres. */
    void toggleTeamOption(CharacterId characterId, TeamOption option);

    /** Montrer une case à son équipe. */
    void showCell(CharacterId characterId, int cellId);

    /**
     * Revoir la cible d'un challenge en cours.
     *
     * @param challengeNumber numéro du challenge dans le client
     */
    void showChallengeTarget(CharacterId characterId, int challengeNumber);

    /** Montre au joueur, hors combat, les épées des combats en placement sur sa carte ; renvoie leur nombre. */
    int showFightsOnMap(CharacterId characterId);

    /**
     * Défier un joueur de la même carte.
     *
     * @return faux si l'un des deux ne peut pas se battre (ailleurs, occupé, déjà en défi…)
     */
    boolean challenge(CharacterId characterId, CharacterId targetId);

    /**
     * Répondre à un défi (le défié), ou l'annuler (celui qui défie) : {@code otherId} est l'autre joueur.
     * Accepté, le combat commence.
     */
    void answerChallenge(CharacterId characterId, CharacterId otherId, boolean accept);

    /**
     * Agresser un joueur de la même carte : le combat commence tout de suite.
     *
     * @return faux si l'un des deux ne peut pas se battre
     */
    boolean aggress(CharacterId characterId, CharacterId targetId);

    /** Pendant le placement, aller sur une autre cellule de son équipe. */
    void changePlace(CharacterId characterId, int cellId);

    /** Pendant le placement : prêt ou non. Quand tous les joueurs sont prêts, le combat commence. */
    void setReady(CharacterId characterId, boolean ready);

    /**
     * Se déplacer pendant son tour, en dépensant ses PM.
     *
     * @return faux si le déplacement est refusé : le client doit rester sur place
     */
    boolean move(CharacterId characterId, List<PathStep> path);

    /**
     * Lancer un sort pendant son tour, en dépensant ses PA.
     *
     * @return faux si le sort ne peut pas partir (portée, ligne de vue, PA…) : le client doit être débloqué
     */
    boolean castSpell(CharacterId characterId, int spellId, int cellId);

    /**
     * Frapper cette case avec l'arme portée, ou à mains nues (GA303).
     *
     * @return false si le coup est refusé
     */
    boolean attackWithWeapon(CharacterId characterId, int cellId);

    /** Le client a fini d'animer le déplacement. */
    void finishMove(CharacterId characterId);

    /** Finir son tour avant la fin du temps. */
    void passTurn(CharacterId characterId);

    /** Quitter le combat ; sans effet hors combat. */
    void flee(CharacterId characterId);

    /**
     * Pendant le placement, le meneur d'une équipe en exclut un autre joueur, qui revient sur la carte sans rien perdre ;
     * sans effet dans tous les autres cas.
     */
    void expel(CharacterId leaderId, long fighterId);

    /**
     * Le joueur quitte le jeu. Pendant le placement, il quitte le combat ; en plein combat, ses tours passent
     * jusqu'à son retour (ou jusqu'à ce qu'il ait manqué trop de tours).
     */
    void disconnect(CharacterId characterId);

    /**
     * Il revient en jeu alors que son combat continue : il le rejoint.
     *
     * @return faux s'il n'avait pas de combat en cours
     */
    boolean rejoin(CharacterId characterId);

    /** Le client recharge la carte du combat : il reçoit de nouveau les combattants. */
    void showFighters(CharacterId characterId);
}
