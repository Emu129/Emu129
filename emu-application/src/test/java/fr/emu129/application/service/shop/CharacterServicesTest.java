package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.shop.CharacterService;
import fr.emu129.application.port.in.shop.CharacterServicesUseCase.Order;
import fr.emu129.application.port.in.shop.ServiceReceipt;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class CharacterServicesTest {

    private static final AccountId PLAYER = new AccountId(1);
    private static final AccountId OTHER = new AccountId(2);
    private static final Colors OLD = new Colors(Color.of(1), Color.of(2), Color.DEFAULT);
    private static final Colors NEW = new Colors(Color.of(0xFF0000), Color.DEFAULT, Color.of(3));

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final CharacterServices services = new CharacterServices(characters, presence,
            new OgrineTill(ledger, Runnable::run, new TestClock()), Map.of(CharacterService.NAME, 500L,
            CharacterService.COLORS, 300L, CharacterService.NEW_LIFE, 1000L, CharacterService.GENDER, 0L,
            CharacterService.BREED, 1200L), characters::updateBreed);
    private final PlayerCharacter bob = create("Bob", PLAYER);

    CharacterServicesTest() {
        create("Alice", OTHER);
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, 1500, OgrineReason.WHEEL, ""));
    }

    private PlayerCharacter create(String name, AccountId account) {
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(3), new Progress(0, 0, 0), OLD, Kamas.ZERO, new MapPosition(7411, 311)));
    }

    private ServiceReceipt buy(CharacterService service, String character, String newName) {
        return services.buy(PLAYER, new Order(service, character, newName, NEW, Optional.empty()));
    }

    private PlayerCharacter saved() {
        return characters.findById(bob.id()).orElseThrow();
    }

    @Test
    void sellsWhatHasAPrice() {
        assertThat(services.prices()).containsOnlyKeys(CharacterService.NAME, CharacterService.COLORS,
                CharacterService.NEW_LIFE, CharacterService.BREED);
        assertThat(services.charactersOf(PLAYER)).containsExactly(bob);
        assertThat(buy(CharacterService.GENDER, "Bob", null)).isEqualTo(new ServiceReceipt.NotForSale());
    }

    @Test
    void aNewNameChangesNothingElse() {
        assertThat(buy(CharacterService.NAME, "bob", "bOU-tal"))
                .isEqualTo(new ServiceReceipt.Done(new CharacterName("Bou-Tal"), 1000));

        assertThat(saved()).isEqualTo(bob.renamed(new CharacterName("Bou-Tal")));
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).isEqualTo("Changement de nom, Bob devient Bou-Tal");
    }

    @Test
    void newColorsKeepTheNameAndTheGender() {
        assertThat(buy(CharacterService.COLORS, "Bob", "Ignored"))
                .isEqualTo(new ServiceReceipt.Done(bob.name(), 1200));

        assertThat(saved()).isEqualTo(bob.redrawn(Gender.MALE, NEW));
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).isEqualTo("Changement de couleurs, Bob");
    }

    @Test
    void aNewLifeChangesEverything() {
        assertThat(buy(CharacterService.NEW_LIFE, "Bob", "Carole")).isInstanceOf(ServiceReceipt.Done.class);

        assertThat(saved()).isEqualTo(bob.renamed(new CharacterName("Carole")).redrawn(Gender.FEMALE, NEW));
    }

    @Test
    void theGenderAloneKeepsTheColors() {
        CharacterServices all = new CharacterServices(characters, presence,
                new OgrineTill(ledger, Runnable::run, new TestClock()), Map.of(CharacterService.GENDER, 10L),
                characters::updateBreed);
        Order order = new Order(CharacterService.GENDER, "Bob", null, Colors.DEFAULT, Optional.empty());

        all.buy(PLAYER, order);
        assertThat(saved()).isEqualTo(bob.redrawn(Gender.FEMALE, OLD));
        all.buy(PLAYER, order);
        assertThat(saved()).isEqualTo(bob);
    }

    @Test
    void anotherClassIsChosenAmongTheOthers() {
        Order same = new Order(CharacterService.BREED, "Bob", null, Colors.DEFAULT, Optional.of(Breed.IOP));
        assertThat(services.buy(PLAYER, same)).isEqualTo(new ServiceReceipt.InvalidBreed());
        assertThat(buy(CharacterService.BREED, "Bob", null)).isEqualTo(new ServiceReceipt.InvalidBreed());
        assertThat(ledger.balance(PLAYER)).isEqualTo(1500);

        Order other = new Order(CharacterService.BREED, "Bob", null, Colors.DEFAULT, Optional.of(Breed.CRA));
        assertThat(services.buy(PLAYER, other)).isEqualTo(new ServiceReceipt.Done(bob.name(), 300));
        assertThat(saved().breed()).isEqualTo(Breed.CRA);
        assertThat(saved().colors()).isEqualTo(OLD);
    }

    @Test
    void aRefusalCostsNothing() {
        assertThat(buy(CharacterService.NAME, "Alice", "Carole")).as("the character of another account")
                .isEqualTo(new ServiceReceipt.CharacterNotFound());
        assertThat(buy(CharacterService.NAME, "Bob", "ALICE")).isEqualTo(new ServiceReceipt.NameTaken());
        for (String invalid : new String[] {null, "", "x", "Admin-Bob", "Bob 2"}) {
            assertThat(buy(CharacterService.NAME, "Bob", invalid)).isEqualTo(new ServiceReceipt.InvalidName());
        }
        presence.place(new OnlinePlayer(bob, Orientation.SOUTH_EAST, new RecordingConnection()));
        assertThat(buy(CharacterService.NAME, "Bob", "Carole")).isEqualTo(new ServiceReceipt.InGame());

        assertThat(saved()).isEqualTo(bob);
        assertThat(ledger.balance(PLAYER)).isEqualTo(1500);
    }

    @Test
    void withoutEnoughOgrinesNothingChanges() {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, -1001, OgrineReason.VIP, ""));

        assertThat(buy(CharacterService.NAME, "Bob", "Carole")).isEqualTo(new ServiceReceipt.NotEnoughOgrines());
        assertThat(saved()).isEqualTo(bob);
    }
}
