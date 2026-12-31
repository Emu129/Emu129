package fr.emu129.application.port.in.shop;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Le retour d'un personnage supprimé, vendu en ogrines. */
public interface CharacterRestorationUseCase {

    /** @param characters ceux qui peuvent revenir, les derniers supprimés d'abord */
    record Offer(long price, List<Restorable> characters) {
        public Offer {
            characters = List.copyOf(characters);
        }
    }

    /**
     * @param until     le dernier instant où il peut revenir
     * @param nameTaken un autre personnage a pris son nom : il lui en faut un nouveau
     */
    record Restorable(PlayerCharacter character, Instant until, boolean nameTaken) {
        public Restorable {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(until, "until");
        }
    }

    /** @return vide si ce serveur ne vend pas ce service */
    Optional<Offer> offerTo(AccountId accountId);

    /** @param newName vide s'il revient avec son nom */
    ShopReceipt restore(AccountId accountId, CharacterId id, Optional<String> newName);
}
