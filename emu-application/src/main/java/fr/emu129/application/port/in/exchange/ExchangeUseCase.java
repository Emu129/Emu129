package fr.emu129.application.port.in.exchange;

import java.util.Set;

import fr.emu129.domain.character.CharacterId;

/**
 * Commerce : l'étal d'un PNJ marchand, l'échange entre deux joueurs de la même carte, le coffre en banque, et
 * la fenêtre de fabrication des ateliers. Un joueur ne mène qu'un commerce à la fois. Ce que l'autre joueur doit
 * voir lui est envoyé par sa connexion, comme ce qui change dans le coffre.
 */
public interface ExchangeUseCase {

    /** @param npcActorId identifiant du PNJ sur la carte du joueur */
    ShopOpening openShop(CharacterId characterId, int npcActorId);

    /** Envoie au joueur les ogrines de son compte, qui ont pu changer sur le site. */
    void showOgrines(CharacterId characterId);

    /** Achète des exemplaires neufs d'un objet de l'étal ouvert. */
    boolean buy(CharacterId characterId, int templateId, int quantity);

    /** Revend au PNJ de l'étal ouvert des exemplaires d'un objet du sac, pour le dixième de son prix. */
    boolean sell(CharacterId characterId, long itemId, int quantity);

    /**
     * Ouvre le coffre en banque du compte du joueur, contre un kama par objet différent qu'il contient. Tant
     * qu'il est ouvert, poser un objet le dépose, le reprendre le retire, et les kamas vont et viennent.
     */
    BankOpening openBank(CharacterId characterId);

    /**
     * Ouvre la table où ce PNJ ressuscite un familier : le joueur y pose le fantôme et une poudre de résurrection, puis
     * valide.
     *
     * @return faux si ce PNJ n'est pas là, ne sait pas le faire, ou si le joueur est occupé
     */
    boolean openPetResurrection(CharacterId characterId, int npcActorId);

    /**
     * Ouvre la table du chanil : le joueur y pose un familier ou un certificat, et la somme que demande le gardien.
     *
     * @return faux si ce PNJ n'est pas là, ne garde pas les familiers, ou si le joueur est occupé
     */
    boolean openKennel(CharacterId characterId, int npcActorId);

    /**
     * Ouvre la table de troc de ce PNJ : dès que le joueur y a posé le compte exact, le PNJ montre ce qu'il donne en
     * échange, et le joueur n'a plus qu'à valider.
     *
     * @return faux si ce PNJ n'est pas là, n'échange rien, ou si le joueur est occupé
     */
    boolean openBarter(CharacterId characterId, int npcActorId);

    /** Propose un échange à un joueur de la même carte ; les deux joueurs sont prévenus. */
    TradeRequest requestTrade(CharacterId characterId, long targetId);

    /** Le joueur invité accepte : la table d'échange s'ouvre chez les deux. */
    void acceptTrade(CharacterId characterId);

    /**
     * Se met au travail à un atelier : tant qu'il est ouvert, poser un objet le met dans les ingrédients et valider
     * tente la recette.
     */
    WorkshopOpening openWorkshop(CharacterId characterId, int skillId);

    /** Ouvre la liste des artisans. @return faux si le joueur est déjà occupé */
    boolean openCrafterBook(CharacterId characterId);

    /** Combien de fois la recette posée sera faite quand il la validera. */
    void setCraftQuantity(CharacterId characterId, int quantity);

    /**
     * Refait la dernière recette de l'atelier autant de fois de plus, une à la fois, tant qu'il en a les ingrédients
     * et qu'il ne l'arrête pas.
     */
    void repeatCraft(CharacterId characterId, int times);

    /** Arrête de refaire la recette. */
    void stopCraft(CharacterId characterId);

    /** Repose dans l'atelier vide les ingrédients de la dernière recette, s'il les a encore. */
    void replayCraft(CharacterId characterId);

    /** Pose des exemplaires d'un objet du sac sur la table, ou les dépose dans le coffre. */
    void offerItem(CharacterId characterId, long itemId, int quantity);

    /**
     * Dépose d'un coup ces objets du sac dans le coffre ouvert, sauf ce qui est porté ou favori. Sans effet si aucun
     * coffre n'est ouvert.
     *
     * @param onlyStored seulement les modèles dont le coffre a déjà des exemplaires
     */
    void transferAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds);

    /** Reprend des exemplaires posés sur la table, ou les retire du coffre. */
    void withdrawItem(CharacterId characterId, long itemId, int quantity);

    /**
     * Kamas posés sur la table (le total, pas un ajout) ; devant le coffre, kamas déposés (positif) ou
     * retirés (négatif).
     */
    void offerKamas(CharacterId characterId, long amount);

    /** Valide ou dévalide ; quand les deux ont validé, l'échange a lieu. À l'atelier, tente la recette. */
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
