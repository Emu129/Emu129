package fr.emu129.application.port.in.fight;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.PathStep;

/**
 * Combats contre les monstres. Tout ce que voient les combattants leur parvient par leur connexion ; les
 * méthodes ne disent que si la demande a été prise en compte.
 */
public interface FightUseCase {

    /**
     * Le joueur vient de s'arrêter : s'il est sur un groupe de monstres ou juste à côté, le combat commence.
     *
     * @return vrai si un combat a commencé
     */
    boolean engageMonsters(CharacterId characterId);

    boolean isFighting(CharacterId characterId);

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

    /** Le client a fini d'animer le déplacement. */
    void finishMove(CharacterId characterId);

    /** Finir son tour avant la fin du temps. */
    void passTurn(CharacterId characterId);

    /** Quitter le combat ; sans effet hors combat. */
    void flee(CharacterId characterId);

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
