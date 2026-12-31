package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterCountStore;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.shop.CharacterTransferUseCase.Offer;
import fr.emu129.application.port.in.shop.CharacterTransferUseCase.Proposal;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.application.port.out.CharacterTransferStore;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class CharacterTransfersTest {

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterCountStore counts = new InMemoryCharacterCountStore();
    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final Set<CharacterId> bound = new HashSet<>();
    private final OgrineTill till = new OgrineTill(ledger, Runnable::run, new TestClock());
    private final CharacterTransfers transfers = selling(1500);
    private final AccountId giver = account("Donneur");
    private final AccountId receiver = account("Receveur");
    private final PlayerCharacter bob = create("Bob", giver);

    CharacterTransfersTest() {
        earn(2000);
    }

    /** Deux personnages par compte. */
    private CharacterTransfers selling(long price) {
        CharacterSlotStore noSlotBought = new CharacterSlotStore() {
            @Override
            public int boughtBy(AccountId accountId) {
                return 0;
            }

            @Override
            public void addOne(AccountId accountId) {
                throw new UnsupportedOperationException();
            }
        };
        return new CharacterTransfers(characters, new Store(), accounts, presence,
                new CharacterSlots(noSlotBought, till, 2, 1000, 5), new CharacterCounts(4007, characters, counts), till,
                Runnable::run, price);
    }

    private final class Store implements CharacterTransferStore {

        private final Map<CharacterId, AccountId> proposals = new LinkedHashMap<>();

        @Override
        public void propose(CharacterId id, AccountId to) {
            proposals.put(id, to);
        }

        @Override
        public List<Transfer> findInvolving(AccountId accountId) {
            return proposals.entrySet().stream()
                    .map(entry -> new Transfer(characters.findById(entry.getKey()).orElseThrow(), entry.getValue()))
                    .filter(found -> found.sender().equals(accountId) || found.receiver().equals(accountId)).toList();
        }

        @Override
        public void withdraw(CharacterId id) {
            proposals.remove(id);
        }

        @Override
        public void complete(Transfer transfer) {
            PlayerCharacter given = transfer.character();
            withdraw(given.id());
            characters.remove(given.id());
            characters.putBack(new PlayerCharacter(given.id(), transfer.receiver(), given.name(), given.breed(),
                    given.gender(), given.level(), given.progress(), given.colors(), given.kamas(), given.position()));
        }

        @Override
        public boolean carriesAccountBoundItem(CharacterId id) {
            return bound.contains(id);
        }
    }

    private AccountId account(String nickname) {
        return accounts.add(new AccountDraft(new Username(nickname.toLowerCase(Locale.ROOT)),
                new PasswordHash("x"), nickname, new SecretChallenge("", ""), 0)).id();
    }

    private PlayerCharacter create(String name, AccountId account) {
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(80), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));
    }

    private void earn(long amount) {
        ledger.record(giver, new OgrineMovement(Instant.EPOCH, amount, OgrineReason.WHEEL, ""));
    }

    private Outcome propose(String character, String nickname) {
        return transfers.propose(giver, character, nickname).outcome();
    }

    private Outcome accept() {
        return transfers.accept(receiver, bob.id()).outcome();
    }

    @Test
    void bothAccountsAgreeAndTheGiverPays() {
        assertThat(transfers.propose(giver, "bob", "receveur")).as("paid later")
                .isEqualTo(new ShopReceipt(Outcome.DONE, 2000));
        assertThat(transfers.offerTo(giver)).contains(new Offer(1500, List.of(bob),
                List.of(new Proposal(bob, "Receveur")), List.of()));
        assertThat(transfers.offerTo(receiver)).contains(new Offer(1500, List.of(), List.of(),
                List.of(new Proposal(bob, "Donneur"))));

        assertThat(transfers.accept(receiver, bob.id())).isEqualTo(new ShopReceipt(Outcome.DONE, 0));

        assertThat(characters.findByAccount(giver)).isEmpty();
        assertThat(characters.findByAccount(receiver)).extracting(PlayerCharacter::id).containsExactly(bob.id());
        assertThat(ledger.balance(giver)).isEqualTo(500);
        assertThat(ledger.latest(giver, 1).getFirst().detail()).isEqualTo("Transfert, Bob donné à Receveur");
        assertThat(counts.findByAccount(giver)).isEmpty();
        assertThat(counts.findByAccount(receiver)).isEqualTo(Map.of(4007, 1));
        assertThat(accept()).as("only once").isEqualTo(Outcome.TRANSFER_NOT_FOUND);
    }

    @Test
    void aProposalNeedsACharacterAndAnotherAccount() {
        create("Alice", receiver);
        assertThat(propose("Alice", "Receveur")).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        assertThat(propose("Bob", "Personne")).isEqualTo(Outcome.RECEIVER_NOT_FOUND);
        assertThat(propose("Bob", null)).isEqualTo(Outcome.RECEIVER_NOT_FOUND);
        assertThat(propose("Bob", "Donneur")).as("itself").isEqualTo(Outcome.RECEIVER_NOT_FOUND);
        earn(-501);
        assertThat(propose("Bob", "Receveur")).isEqualTo(Outcome.NOT_ENOUGH_OGRINES);
        assertThat(transfers.offerTo(receiver).orElseThrow().received()).isEmpty();
    }

    @Test
    void whatIsPaidInOgrinesNeverLeavesTheAccount() {
        bound.add(bob.id());
        assertThat(propose("Bob", "Receveur")).isEqualTo(Outcome.BOUND_ITEMS);

        bound.clear();
        assertThat(propose("Bob", "Receveur")).isEqualTo(Outcome.DONE);
        bound.add(bob.id());
        assertThat(accept()).as("bought after the proposal").isEqualTo(Outcome.BOUND_ITEMS);
        assertThat(characters.findByAccount(giver)).containsExactly(bob);
        assertThat(ledger.balance(giver)).isEqualTo(2000);
    }

    @Test
    void theCharacterMustBeOutOfTheGame() {
        propose("Bob", "Receveur");
        presence.place(new OnlinePlayer(bob, Orientation.SOUTH_EAST, new RecordingConnection()));

        assertThat(propose("Bob", "Receveur")).isEqualTo(Outcome.CHARACTER_IN_GAME);
        assertThat(accept()).isEqualTo(Outcome.CHARACTER_IN_GAME);
    }

    @Test
    void theReceiverNeedsAFreeSlotAndTheGiverItsOgrines() {
        propose("Bob", "Receveur");
        create("Un", receiver);
        PlayerCharacter second = create("Deux", receiver);
        assertThat(accept()).isEqualTo(Outcome.ACCOUNT_FULL);

        characters.remove(second.id());
        earn(-1000);
        assertThat(accept()).isEqualTo(Outcome.SENDER_CANNOT_PAY);
        assertThat(characters.findByAccount(giver)).containsExactly(bob);
    }

    @Test
    void eitherAccountMayGiveUpAndNobodyElseMayAnswer() {
        AccountId stranger = account("Curieux");
        propose("Bob", "Receveur");
        assertThat(transfers.accept(stranger, bob.id()).outcome()).isEqualTo(Outcome.TRANSFER_NOT_FOUND);
        assertThat(transfers.accept(giver, bob.id()).outcome()).isEqualTo(Outcome.TRANSFER_NOT_FOUND);
        assertThat(transfers.giveUp(stranger, bob.id()).outcome()).isEqualTo(Outcome.TRANSFER_NOT_FOUND);

        assertThat(transfers.giveUp(receiver, bob.id()).outcome()).isEqualTo(Outcome.DONE);
        assertThat(accept()).isEqualTo(Outcome.TRANSFER_NOT_FOUND);
        propose("Bob", "Receveur");
        assertThat(transfers.giveUp(giver, bob.id()).outcome()).isEqualTo(Outcome.DONE);
    }

    @Test
    void aServerMayNotSellIt() {
        CharacterTransfers closed = selling(0);
        assertThat(closed.offerTo(giver)).isEmpty();
        assertThat(closed.propose(giver, "Bob", "Receveur").outcome()).isEqualTo(Outcome.NOT_FOR_SALE);
        assertThat(closed.accept(receiver, bob.id()).outcome()).isEqualTo(Outcome.NOT_FOR_SALE);
    }
}
