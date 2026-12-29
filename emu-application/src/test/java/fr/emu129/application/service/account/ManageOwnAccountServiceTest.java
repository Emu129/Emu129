package fr.emu129.application.service.account;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.FakeGameServer;
import fr.emu129.application.fake.InMemoryRememberedLoginStore;
import fr.emu129.application.fake.PlainPasswordHasher;
import fr.emu129.application.port.in.account.AccountOverview;
import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;

class ManageOwnAccountServiceTest {

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final FakeGameServer gameServer = new FakeGameServer();
    private final InMemoryRememberedLoginStore rememberedLogins = new InMemoryRememberedLoginStore();
    private final PlainPasswordHasher hasher = new PlainPasswordHasher();
    private final ManageOwnAccountService service =
            new ManageOwnAccountService(accounts, GameServers.only(1, gameServer), hasher, rememberedLogins);

    private Account player;

    @BeforeEach
    void createPlayer() {
        player = accounts.add(new AccountDraft(new Username("joueur"), hasher.hash("ancien"), "Joueur",
                new SecretChallenge("Q", "R"), 0));
    }

    @Test
    void overviewListsTheCharacters() {
        gameServer.addCharacter(player.id(), new CharacterSummary("Bouftou", Breed.IOP.id(), 12));

        AccountOverview overview = service.overview(player.id()).orElseThrow();

        assertThat(overview.account().nickname()).isEqualTo("Joueur");
        assertThat(overview.characters())
                .containsExactly(Map.entry(1, List.of(new CharacterSummary("Bouftou", Breed.IOP.id(), 12))));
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
