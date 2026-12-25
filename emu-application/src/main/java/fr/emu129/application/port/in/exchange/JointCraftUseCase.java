package fr.emu129.application.port.in.exchange;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.exchange.CraftPayment;

/**
 * Fabriquer ou améliorer un objet pour un autre joueur : chacun pose des ingrédients, le client peut payer l'artisan,
 * et l'objet revient au client. L'artisan doit avoir son outil en main, à quelques pas de son atelier. Un joueur ne
 * mène qu'un commerce à la fois, celui-ci compris.
 */
public interface JointCraftUseCase {

    // ------------------------------------------------------------------ se faire connaître

    /** Mode public : les autres joueurs de la carte peuvent demander ses services à l'artisan. */
    void setPublic(CharacterId characterId, boolean enabled);

    /** Le joueur découvre une carte : il voit ses artisans, et ils le voient s'il en est un. */
    void discover(CharacterId characterId);

    /** Le joueur s'est arrêté, ou a changé d'outil : ses ateliers à portée ont pu changer. */
    void refresh(CharacterId characterId);

    // ------------------------------------------------------------------ travailler ensemble

    /**
     * Propose de travailler à deux ; les deux joueurs voient la demande.
     *
     * @param asCrafter vrai si le demandeur est l'artisan ; sinon c'est le joueur demandé, qui doit être en mode public
     */
    Request request(CharacterId characterId, long targetId, int skillId, boolean asCrafter);

    /** Les méthodes suivantes renvoient faux si le joueur ne travaille pas avec un autre. */
    boolean accept(CharacterId characterId);

    boolean offerItem(CharacterId characterId, long itemId, int quantity);

    boolean withdrawItem(CharacterId characterId, long itemId, int quantity);

    /** Le client met un objet dans le paiement de l'artisan, ou l'en retire. */
    boolean payWithItem(CharacterId characterId, CraftPayment payment, long itemId, int quantity, boolean added);

    /** @param amount kamas du paiement en tout, pas un ajout */
    boolean payWithKamas(CharacterId characterId, CraftPayment payment, long amount);

    /** Valide ou dévalide ; quand les deux ont validé, la recette est tentée. */
    boolean toggleReady(CharacterId characterId);

    /** Issue d'une demande. */
    enum Request {
        /** Les deux joueurs voient la demande. */
        SENT,
        /** Pas de tel joueur sur la carte, ou il ne propose pas ses services. */
        UNKNOWN_TARGET,
        /** L'un des deux est déjà en train de commercer. */
        BUSY,
        /** L'artisan est trop loin de l'atelier. */
        TOO_FAR,
        /** L'artisan n'a pas son outil en main. */
        TOOL_REQUIRED
    }
}
