package fr.emu129.application.port.in.shop;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.PlayerCharacter;

/** Les services de la boutique sur les personnages d'un compte, payés en ogrines. */
public interface CharacterServicesUseCase {

    /** @return les services en vente, et leur prix */
    Map<CharacterService, Long> prices();

    List<PlayerCharacter> charactersOf(AccountId accountId);

    ServiceReceipt buy(AccountId accountId, Order order);

    /**
     * @param character nom actuel du personnage
     * @param newName   lu seulement si le service change le nom
     * @param newColors lues seulement si le service change les couleurs
     */
    record Order(CharacterService service, String character, String newName, Colors newColors) {
    }
}
