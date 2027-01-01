package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

class BotCommandsTest {

    private Boolean switched;
    private Set<BotSettings.Problem> problems = Set.of();

    private final BotCommands commands = new BotCommands(new ManageBotsUseCase() {
        @Override
        public BotSettings settings() {
            return BotSettings.DEFAULT;
        }

        @Override
        public Set<BotSettings.Problem> change(BotSettings settings) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Set<BotSettings.Problem> switchTo(boolean enabled) {
            switched = enabled;
            return problems;
        }

        @Override
        public void renew() {
            throw new UnsupportedOperationException();
        }

        @Override
        public BotStatus status() {
            return new BotStatus(true, 5, 2, 10, new TreeMap<>(), new BotStatus.Economy(0, 0),
                    List.of(bot(BotZone.ASTRUB), bot(BotZone.ASTRUB), bot(BotZone.BONTA)), Optional.empty());
        }
    });

    private static BotStatus.OnlineBot bot(BotZone zone) {
        long id = CharacterId.FIRST_BOT;
        return new BotStatus.OnlineBot(new CharacterDraft(new AccountId(id), new CharacterName("Automate"), Breed.IOP,
                Gender.MALE, new Level(3), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 1))
                .withId(new CharacterId(id)), zone, BotActivity.STROLL, MapCoordinates.UNKNOWN, false, false);
    }

    private List<String> run(String... arguments) {
        return commands.bots(null, Arrays.asList(arguments)).lines().stream().map(ConsoleLine::text).toList();
    }

    @Test
    void switchesThemOnAndOff() {
        assertThat(run("on")).containsExactly("Les bots sont allumés : ils arrivent peu à peu.");
        assertThat(switched).isTrue();
        assertThat(run("OFF")).containsExactly("Les bots sont coupés : tous sont partis.");
        assertThat(switched).isFalse();
        problems = Set.of(BotSettings.Problem.NO_ZONE);
        assertThat(run("ON").getFirst()).contains("incomplets");
        assertThat(run()).containsExactly("Usage : BOTS ON|OFF|STATUS");
    }

    @Test
    void tellsWhereTheyAre() {
        assertThat(run("status")).containsExactly("Bots allumés : 3 en jeu sur 5 demandés, 2 vrais joueurs.",
                "Zones : Astrub 2, Bonta 1", "Activités : Flâner 3");
    }
}
