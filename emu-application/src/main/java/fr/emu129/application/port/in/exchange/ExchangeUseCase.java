package fr.emu129.application.port.in.exchange;

import fr.emu129.domain.character.CharacterId;

/**
 * Commerce : l'étal d'un PNJ marchand, l'échange entre deux joueurs de la même carte, et le coffre en banque.
 * Un joueur ne mène qu'un commerce à la fois. Ce que l'autre joueur doit voir lui est envoyé par sa connexion,
 * comme ce qui change dans le coffre.
 */
public interface ExchangeUseCase {

    /** @param npcActorId identifiant du PNJ sur la carte du joueur */
    ShopOpening openShop(CharacterId characterId, int npcActorId);

    /** Achète des exemplaires neufs d'un objet de l'étal ouvert. */
    boolean buy(CharacterId characterId, int templateId, int quantity);

    /** Revend au PNJ de l'étal ouvert des exemplaires d'un objet du sac, pour le dixième de son prix. */
    boolean sell(CharacterId characterId, long itemId, int quantity);

    /**
     * Ouvre le coffre en banque du compte du joueur, contre un kama par objet différent qu'il contient. Tant
     * qu'il est ouvert, poser un objet le dépose, le reprendre le retire, et les kamas vont et viennent.
     */
    BankOpening openBank(CharacterId characterId);

    /** Propose un échange à un joueur de la même carte ; les deux joueurs sont prévenus. */
    TradeRequest requestTrade(CharacterId characterId, long targetId);

    /** Le joueur invité accepte : la table d'échange s'ouvre chez les deux. */
    void acceptTrade(CharacterId characterId);

    /** Pose des exemplaires d'un objet du sac sur la table, ou les dépose dans le coffre. */
    void offerItem(CharacterId characterId, long itemId, int quantity);

    /** Reprend des exemplaires posés sur la table, ou les retire du coffre. */
    void withdrawItem(CharacterId characterId, long itemId, int quantity);

    /**
     * Kamas posés sur la table (le total, pas un ajout) ; devant le coffre, kamas déposés (positif) ou
     * retirés (négatif).
     */
    void offerKamas(CharacterId characterId, long amount);

    /** Valide ou dévalide ; quand les deux ont validé, l'échange a lieu. */
    void toggleReady(CharacterId characterId);

    /** Ferme l'étal ou le coffre, refuse ou annule l'échange (aussi à la déconnexion). */
    void leave(CharacterId characterId);

    /** Issue d'une demande d'échange. */
    enum TradeRequest {
        /** Les deux joueurs voient la demande. */
        SENT,
        /** Pas de tel joueur sur la carte. */
        UNKNOWN_TARGET,
        /** L'un des deux est déjà en train de commercer. */
        BUSY
    }
}
