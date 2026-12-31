package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.account.ogrine.OgrineAdministration;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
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

class OgrineCommandsTest {

    private static final MapPosition HOME = new MapPosition(7411, 311);

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, Clock.systemUTC()));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final ConsoleCommandRegistry commands = new ConsoleCommandRegistry(List.of(new OgrineCommands(
            new OgrineAdministration(ledger, accounts, Runnable::run, Clock.systemUTC()), progressions)));
    private final CharacterId master;
    private final AccountId player;

    OgrineCommandsTest() {
        PlayerCharacter guardian = characters.add(character("Gardien", account("gardien")));
        presence.place(new OnlinePlayer(guardian, Orientation.SOUTH_EAST, new RecordingConnection()));
        master = guardian.id();
        player = account("bob");
        characters.add(character("Bob", player));
        characters.add(character("Automate", new AccountId(CharacterId.FIRST_BOT)));
    }

    private AccountId account(String name) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("x"), name,
                new SecretChallenge("q", "r"), 0)).id();
    }

    private static CharacterDraft character(String name, AccountId account) {
        return new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE, new Level(3),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, HOME);
    }

    private String run(String line) {
        List<String> words = List.of(line.split(" "));
        ConsoleLine reply = commands.find(words.getFirst()).orElseThrow().action()
                .run(presence.find(master).orElseThrow(), words.subList(1, words.size())).lines().getFirst();
        return reply.level() + " " + reply.text();
    }

    @Test
    void givesThenWithdrawsWithoutGoingBelowZero() {
        assertThat(run("OGRINES 500 Bob Gagnant du concours"))
                .isEqualTo("SUCCESS 500 ogrines données au compte de Bob : 500 en tout.");
        assertThat(run("OGRINES -200 bob")).isEqualTo("SUCCESS 200 ogrines retirées du compte de bob : 300 en tout.");
        assertThat(run("OGRINES -301 Bob"))
                .isEqualTo("ERROR Le compte de Bob n'a que 300 ogrines : rien n'est retiré.");
        assertThat(run("OGRINES Bob")).isEqualTo("SUCCESS Le compte de Bob a 300 ogrines.");

        assertThat(ledger.latest(player, 10)).extracting(OgrineMovement::detail)
                .containsExactly(OgrineCommands.DEFAULT_MOTIVE, "Gagnant du concours");
        assertThat(ledger.latest(player, 10)).extracting(OgrineMovement::author).containsOnly("gardien");
    }

    @Test
    void explainsWhatIsWrong() {
        String usage = "ERROR Usage : OGRINES [montant] <personnage> [motif]";
        assertThat(run("OGRINES")).isEqualTo(usage);
        assertThat(run("OGRINES beaucoup Bob")).isEqualTo(usage);
        assertThat(run("OGRINES 5 Personne")).isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(run("OGRINES 0 Bob"))
                .isEqualTo("ERROR Le montant va de 1 à 1000000, ou négatif pour retirer.");
        assertThat(run("OGRINES 5 Bob " + "x".repeat(101))).isEqualTo("ERROR Le motif est trop long.");
        assertThat(ledger.latest(player, 10)).isEmpty();
    }

    @Test
    void aBotHasNoAccount() {
        assertThat(run("OGRINES 5 Automate")).isEqualTo("ERROR Automate n'a pas de compte.");
        assertThat(run("OGRINES Automate")).isEqualTo("ERROR Automate n'a pas de compte.");
    }
}
