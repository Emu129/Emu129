package fr.emu129.application.port.in.shop;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Le don d'un personnage à un autre compte. Le premier le propose, l'autre l'accepte, et le premier paie à ce moment-là.
 */
public interface CharacterTransferUseCase {

    /**
     * @param characters ceux que le compte peut proposer
     * @param sent       ses propositions sans réponse
     * @param received   celles qu'on lui a faites
     */
    record Offer(long price, List<PlayerCharacter> characters, List<Proposal> sent, List<Proposal> received) {
        public Offer {
            characters = List.copyOf(characters);
            sent = List.copyOf(sent);
            received = List.copyOf(received);
        }
    }

    /** @param other pseudo de l'autre compte */
    record Proposal(PlayerCharacter character, String other) {
        public Proposal {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(other, "other");
        }
    }

    /** @return vide si ce serveur ne vend pas ce service */
    Optional<Offer> offerTo(AccountId accountId);

    /** @param nickname pseudo du compte qui recevrait le personnage */
    ShopReceipt propose(AccountId sender, String character, String nickname);

    /** Le personnage change de compte aussitôt. */
    ShopReceipt accept(AccountId receiver, CharacterId id);

    /** L'un des deux comptes renonce. */
    ShopReceipt giveUp(AccountId accountId, CharacterId id);
}
