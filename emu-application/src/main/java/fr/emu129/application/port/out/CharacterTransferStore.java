package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Les personnages qu'un compte propose de donner à un autre. */
public interface CharacterTransferStore {

    /** @param character le personnage, encore sur le compte qui le donne */
    record Transfer(PlayerCharacter character, AccountId receiver) {
        public Transfer {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(receiver, "receiver");
        }

        public AccountId sender() {
            return character.accountId();
        }
    }

    /** Un personnage n'est proposé qu'à un compte : une nouvelle proposition remplace la précédente. */
    void propose(CharacterId id, AccountId receiver);

    /** Ceux que ce compte donne ou reçoit. */
    List<Transfer> findInvolving(AccountId accountId);

    void withdraw(CharacterId id);

    /** Le personnage change de compte, et la proposition disparaît. */
    void complete(Transfer transfer);

    /** S'il a, dans son sac, son magasin ou celui d'une monture, un objet lié au compte. */
    boolean carriesAccountBoundItem(CharacterId id);
}
