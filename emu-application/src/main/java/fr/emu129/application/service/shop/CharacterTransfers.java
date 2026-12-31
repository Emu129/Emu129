package fr.emu129.application.service.shop;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.shop.CharacterTransferUseCase;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CharacterTransferStore;
import fr.emu129.application.port.out.CharacterTransferStore.Transfer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Donne un personnage à un autre compte, avec l'accord des deux. Un objet payé en ogrines ne change jamais de compte : le
 * personnage doit d'abord laisser les siens à la banque.
 */
public final class CharacterTransfers implements CharacterTransferUseCase {

    private final CharacterRepository characters;
    private final CharacterTransferStore store;
    private final AccountRepository accounts;
    private final PresenceRegistry presence;
    private final CharacterSlots slots;
    private final CharacterCounts counts;
    private final OgrineTill till;
    private final UnitOfWork unitOfWork;
    private final long price;

    /**
     * @param unitOfWork écritures dans la sauvegarde du serveur de jeu
     * @param price      en ogrines ; 0 : pas en vente
     */
    public CharacterTransfers(CharacterRepository characters, CharacterTransferStore store, AccountRepository accounts,
                              PresenceRegistry presence, CharacterSlots slots, CharacterCounts counts, OgrineTill till,
                              UnitOfWork unitOfWork, long price) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.store = Objects.requireNonNull(store, "store");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.slots = Objects.requireNonNull(slots, "slots");
        this.counts = Objects.requireNonNull(counts, "counts");
        this.till = Objects.requireNonNull(till, "till");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.price = price;
    }

    @Override
    public Optional<Offer> offerTo(AccountId accountId) {
        if (price <= 0) {
            return Optional.empty();
        }
        List<Transfer> transfers = store.findInvolving(accountId);
        return Optional.of(new Offer(price, characters.findByAccount(accountId),
                transfers.stream().filter(transfer -> transfer.sender().equals(accountId))
                        .map(transfer -> new Proposal(transfer.character(), nicknameOf(transfer.receiver()))).toList(),
                transfers.stream().filter(transfer -> transfer.receiver().equals(accountId))
                        .map(transfer -> new Proposal(transfer.character(), nicknameOf(transfer.sender()))).toList()));
    }

    @Override
    public synchronized ShopReceipt propose(AccountId sender, String character, String nickname) {
        return receipt(proposing(sender, character, nickname), sender);
    }

    private Outcome proposing(AccountId sender, String name, String nickname) {
        if (price <= 0) {
            return Outcome.NOT_FOR_SALE;
        }
        Optional<PlayerCharacter> character = characters.findByAccount(sender).stream()
                .filter(owned -> owned.name().value().equalsIgnoreCase(name)).findFirst();
        if (character.isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        Optional<Account> receiver = Optional.ofNullable(nickname).flatMap(accounts::findByNickname)
                .filter(account -> !account.id().equals(sender));
        if (receiver.isEmpty()) {
            return Outcome.RECEIVER_NOT_FOUND;
        }
        CharacterId id = character.get().id();
        Optional<Outcome> obstacle = obstacleTo(id);
        if (obstacle.isPresent()) {
            return obstacle.get();
        }
        if (till.balance(sender) < price) {
            return Outcome.NOT_ENOUGH_OGRINES;
        }
        store.propose(id, receiver.get().id());
        return Outcome.DONE;
    }

    @Override
    public synchronized ShopReceipt accept(AccountId receiver, CharacterId id) {
        return receipt(accepting(receiver, id), receiver);
    }

    private Outcome accepting(AccountId receiver, CharacterId id) {
        if (price <= 0) {
            return Outcome.NOT_FOR_SALE;
        }
        Optional<Transfer> found = store.findInvolving(receiver).stream()
                .filter(transfer -> transfer.receiver().equals(receiver) && transfer.character().id().equals(id))
                .findFirst();
        if (found.isEmpty()) {
            return Outcome.TRANSFER_NOT_FOUND;
        }
        Optional<Outcome> obstacle = obstacleTo(id);
        if (obstacle.isPresent()) {
            return obstacle.get();
        }
        if (characters.countByAccount(receiver) >= slots.of(receiver)) {
            return Outcome.ACCOUNT_FULL;
        }
        Transfer transfer = found.get();
        boolean paid = till.sell(transfer.sender(), price, OgrineReason.CHARACTER_SERVICE,
                "Transfert, " + transfer.character().name().value() + " donné à " + nicknameOf(receiver),
                () -> unitOfWork.run(() -> store.complete(transfer)));
        if (!paid) {
            return Outcome.SENDER_CANNOT_PAY;
        }
        counts.refresh(transfer.sender());
        counts.refresh(receiver);
        return Outcome.DONE;
    }

    @Override
    public synchronized ShopReceipt giveUp(AccountId accountId, CharacterId id) {
        boolean involved = store.findInvolving(accountId).stream()
                .anyMatch(transfer -> transfer.character().id().equals(id));
        if (involved) {
            store.withdraw(id);
        }
        return receipt(involved ? Outcome.DONE : Outcome.TRANSFER_NOT_FOUND, accountId);
    }

    private Optional<Outcome> obstacleTo(CharacterId id) {
        if (presence.find(id).isPresent()) {
            return Optional.of(Outcome.CHARACTER_IN_GAME);
        }
        return store.carriesAccountBoundItem(id) ? Optional.of(Outcome.BOUND_ITEMS) : Optional.empty();
    }

    private String nicknameOf(AccountId accountId) {
        return accounts.findById(accountId).map(Account::nickname).orElse("?");
    }

    private ShopReceipt receipt(Outcome outcome, AccountId accountId) {
        return new ShopReceipt(outcome, till.balance(accountId));
    }
}
