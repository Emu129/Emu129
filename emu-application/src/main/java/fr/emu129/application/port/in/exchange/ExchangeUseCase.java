package fr.emu129.application.port.in.exchange;

import fr.emu129.domain.character.CharacterId;

/**
 * Commerce : l'étal d'un PNJ marchand, et l'échange entre deux joueurs de la même carte. Un joueur ne mène
 * qu'un commerce à la fois. Ce que l'autre joueur doit voir lui est envoyé par sa connexion.
 */
public interface ExchangeUseCase {

    /** @param npcActorId identifiant du PNJ sur la carte du joueur */
    ShopOpening openShop(CharacterId characterId, int npcActorId);

    /** Achète des exemplaires neufs d'un objet de l'étal ouvert. */
    boolean buy(CharacterId characterId, int templateId, int quantity);

    /** Revend au PNJ de l'étal ouvert des exemplaires d'un objet du sac, pour le dixième de son prix. */
    boolean sell(CharacterId characterId, long itemId, int quantity);

    /** Propose un échange à un joueur de la même carte ; les deux joueurs sont prévenus. */
    TradeRequest requestTrade(CharacterId characterId, long targetId);

    /** Le joueur invité accepte : la table d'échange s'ouvre chez les deux. */
    void acceptTrade(CharacterId characterId);

    /** Pose des exemplaires d'un objet du sac sur la table. */
    void offerItem(CharacterId characterId, long itemId, int quantity);

    /** Reprend des exemplaires posés sur la table. */
    void withdrawItem(CharacterId characterId, long itemId, int quantity);

    /** Kamas posés sur la table (le total, pas un ajout). */
    void offerKamas(CharacterId characterId, long amount);

    /** Valide ou dévalide ; quand les deux ont validé, l'échange a lieu. */
    void toggleReady(CharacterId characterId);

    /** Ferme l'étal, refuse ou annule l'échange (aussi à la déconnexion). */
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
