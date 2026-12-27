package fr.emu129.application.port.in.house;

import java.util.List;

import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;

/**
 * Les maisons des joueurs, leurs portes, leurs coffres et leurs codes. Tout ce qui change est envoyé par la connexion
 * de chacun ({@link HouseEvent}), y compris à celui qui a agi.
 */
public interface HouseUseCase {

    /** Ce que le client doit savoir de la maison du compte dès le choix du personnage ; vide s'il n'en a pas. */
    List<HouseEvent> estateOf(AccountId accountId);

    /** Il entre en jeu : on lui apprend si sa maison a été vendue pendant son absence. */
    void welcome(CharacterId characterId);

    /** Les écriteaux des maisons qui ont une porte sur sa carte. */
    List<HouseEvent.SignShown> signsAround(CharacterId characterId);

    /** Vrai si cette compétence s'exerce sur une porte de maison ou sur un coffre. */
    boolean handles(int skillId);

    /** Se sert d'une porte de maison ou d'un coffre de sa carte. */
    void use(CharacterId characterId, int cellId, int skillId);

    /** Choisit une action dans le menu de la maison où il se trouve. */
    void useIndoors(CharacterId characterId, int skillId);

    /** Achète la maison dont l'écriteau est ouvert, au prix qu'il a lu. */
    void buy(CharacterId characterId, long price);

    /** Met en vente la maison dont l'écriteau est ouvert, ou change son prix ; 0 la retire de la vente. */
    void setPrice(CharacterId characterId, long price);

    void closeSaleWindow(CharacterId characterId);

    /** Donne le code demandé, ou celui qu'il choisit, tel que le client l'écrit. */
    void enterCode(CharacterId characterId, String code);

    void closeCodeWindow(CharacterId characterId);

    /** Met à la porte un joueur qui se trouve dans sa maison. */
    void kickOut(CharacterId characterId, long targetId);

    void leaveGame(CharacterId characterId);
}
