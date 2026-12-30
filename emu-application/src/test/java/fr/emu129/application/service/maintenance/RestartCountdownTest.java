package fr.emu129.application.service.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.SeasonResetStore;
import fr.emu129.application.service.admin.SeasonResets;
import fr.emu129.application.service.admin.ServerCommands;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class RestartCountdownTest {

    private static final String WARNING = "Pour des raisons de maintenance, le serveur redémarrera dans ";

    private final InMemoryPresence presence = new InMemoryPresence();
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final RecordingConnection inbox = new RecordingConnection();
    private final AtomicInteger restarts = new AtomicInteger();
    private final RestartCountdown countdown = new RestartCountdown(presence, scheduler, restarts::incrementAndGet);

    @BeforeEach
    void enterTheGame() {
        presence.place(new OnlinePlayer(new InMemoryCharacterRepository().add(new CharacterDraft(new AccountId(1),
                new CharacterName("Bob"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
                Kamas.ZERO, new MapPosition(7411, 100))), Orientation.SOUTH_EAST, inbox));
    }

    private List<String> announced() {
        return inbox.received().stream().map(ChatNotification.Announcement.class::cast)
                .map(ChatNotification.Announcement::text).toList();
    }

    @Test
    void playersAreWarnedUntilTheRestart() {
        countdown.start(90);
        assertThat(scheduler.delays()).containsExactly(Duration.ofSeconds(30));
        for (int i = 0; i < 8; i++) {
            assertThat(restarts).hasValue(0);
            scheduler.runNext();
        }

        assertThat(restarts).hasValue(0);
        assertThat(announced()).containsExactly(WARNING + "1 minute 30 secondes.", WARNING + "1 minute.",
                WARNING + "30 secondes.", WARNING + "10 secondes.", WARNING + "5 secondes.", WARNING + "4 secondes.",
                WARNING + "3 secondes.", WARNING + "2 secondes.", WARNING + "1 seconde.");
        scheduler.runNext();
        assertThat(restarts).hasValue(1);
        assertThat(scheduler.delays()).isEmpty();
        assertThat(countdown.cancel()).isFalse();
    }

    @Test
    void aCancelledRestartNeverHappens() {
        countdown.start(5);
        assertThat(countdown.cancel()).isTrue();
        scheduler.runNext();

        assertThat(scheduler.delays()).isEmpty();
        assertThat(restarts).hasValue(0);
        assertThat(announced()).containsExactly(WARNING + "5 secondes.", "Le redémarrage du serveur est annulé.");
    }

    @Test
    void aNewCountdownReplacesTheOther() {
        countdown.start(5);
        countdown.start(7200);
        scheduler.runNext();

        assertThat(scheduler.delays()).as("only the second one goes on").containsExactly(Duration.ofHours(1));
        assertThat(announced()).last().isEqualTo(WARNING + "2 heures.");
        assertThatThrownBy(() -> countdown.start(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gameMastersRestartFromTheConsole() {
        assertThat(answer("CANCEL")).isEqualTo("ERROR Aucun redémarrage n'est prévu.");
        for (String wrong : List.of("-1", "86401", "demain")) {
            assertThat(answer(wrong)).startsWith("ERROR Usage : REBOOT");
        }
        assertThat(answer()).startsWith("ERROR Usage : REBOOT");
        assertThat(inbox.received()).isEmpty();

        assertThat(answer("86400")).startsWith("SUCCESS Le serveur redémarrera dans 24 heures.");
        assertThat(answer("cancel")).isEqualTo("SUCCESS Redémarrage annulé.");
        assertThat(answer("0")).isEqualTo("SUCCESS Le serveur redémarre.");
        assertThat(restarts).hasValue(1);
    }

    private String answer(String... arguments) {
        ConsoleReply.ConsoleLine line = new ServerCommands(countdown, new SeasonResets(1, "Lithiniel", false, noSeason()))
                .commands().getFirst().action()
                .run(presence.all().getFirst(), List.of(arguments)).lines().getFirst();
        return line.level() + " " + line.text();
    }

    private static SeasonResetStore noSeason() {
        return new SeasonResetStore() {
            @Override
            public void request(int serverId) {
                throw new AssertionError("REBOOT keeps the characters");
            }

            @Override
            public void cancel(int serverId) {
                throw new AssertionError("REBOOT keeps the season as it is");
            }
        };
    }
}
