package fr.emu129.application.service.account;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryRememberedLoginStore;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.port.in.account.AccountOverview;
import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.CharacterSummary;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.Progress;

class ManageOwnAccountServiceTest {

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryRememberedLoginStore rememberedLogins = new InMemoryRememberedLoginStore();
    private final PlainPasswordHasher hasher = new PlainPasswordHasher();
    private final ManageOwnAccountService service =
            new ManageOwnAccountService(accounts, characters, hasher, rememberedLogins);

    private Account player;

    @BeforeEach
    void createPlayer() {
        player = accounts.add(new AccountDraft(new Username("joueur"), hasher.hash("ancien"), "Joueur",
                new SecretChallenge("Q", "R"), 0));
    }

    @Test
    void overviewListsTheCharacters() {
        characters.add(new CharacterDraft(player.id(), new CharacterName("Bouftou"), Breed.IOP, Gender.MALE,
                new Level(12), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));

        AccountOverview overview = service.overview(player.id()).orElseThrow();

        assertThat(overview.account().nickname()).isEqualTo("Joueur");
        assertThat(overview.characters()).containsExactly(new CharacterSummary("Bouftou", Breed.IOP.id(), 12));
    }

    @Test
    void changingThePasswordNeedsTheCurrentOne() {
        assertThat(service.changePassword(player.id(), "faux", "nouveau"))
                .isInstanceOf(AccountUpdateResult.WrongPassword.class);
        assertThat(service.changePassword(player.id(), "ancien", "abc"))
                .isInstanceOf(AccountUpdateResult.InvalidPassword.class);
        rememberedLogins.add(player.id(), "hash", Instant.MAX);
        assertThat(service.changePassword(player.id(), "ancien", "nouveau"))
                .isInstanceOf(AccountUpdateResult.Updated.class);
        assertThat(rememberedLogins.isEmpty()).isTrue();
        assertThat(hasher.matches("nouveau", accounts.findById(player.id()).orElseThrow().passwordHash())).isTrue();
    }

    @Test
    void changesTheSecretChallenge() {
        assertThat(service.changeSecretChallenge(player.id(), "faux", "Q2", "R2"))
                .isInstanceOf(AccountUpdateResult.WrongPassword.class);
        assertThat(service.changeSecretChallenge(player.id(), "ancien", " Ma question ? ", " Réponse "))
                .isInstanceOf(AccountUpdateResult.Updated.class);
        SecretChallenge challenge = accounts.findById(player.id()).orElseThrow().secretChallenge();
        assertThat(challenge.question()).isEqualTo("Ma question ?");
        assertThat(challenge.isAnsweredBy("réponse")).isTrue();
    }
}
