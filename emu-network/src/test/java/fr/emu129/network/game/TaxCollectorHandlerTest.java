package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.application.port.in.guild.TaxCollectorCount;
import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.in.guild.TaxCollectorSheet;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Attack;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Defence;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Hiring;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Presentation;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Removal;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Roster;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest.TaxCollectorRequest;

class TaxCollectorHandlerTest {

    private static final CharacterId ID = new CharacterId(7);
    private static final int ACTOR = -200_040;
    private static final TaxCollector COLLECTOR = new TaxCollector(new TaxCollectorId(40), new GuildId(1),
            new TaxCollectorName(60, 193), ID, "Bou-Tal", new MapPosition(7411, 224), Instant.ofEpochMilli(1000), 5, 30);

    private final RecordingSink sink = new RecordingSink();
    private Hiring hiring = new Hiring(Hiring.Outcome.HIRED, 0);
    private Removal removal = Removal.REMOVED;
    private Attack attack = Attack.STARTED;
    private Defence defence = Defence.ENROLLED;
    private Optional<CharacterId> replacedDefender = Optional.empty();

    private final TaxCollectorHandler handler = new TaxCollectorHandler(sink, new NoTaxCollectors() {
        @Override
        public Hiring hire(CharacterId characterId) {
            return hiring;
        }

        @Override
        public Removal remove(CharacterId characterId, long actorId) {
            return removal;
        }

        @Override
        public Attack attack(CharacterId characterId, long actorId) {
            return attack;
        }

        @Override
        public Defence defend(CharacterId characterId, long collectorId, Optional<CharacterId> replaced) {
            replacedDefender = replaced;
            return defence;
        }

        @Override
        public Optional<Roster> watch(CharacterId characterId) {
            return Optional.of(new Roster(new TaxCollectorCount(1, 2, 1110), List.of(new TaxCollectorSheet(COLLECTOR,
                    TaxCollectorSheet.State.COLLECTING, Duration.ZERO, Duration.ZERO, 0, List.of(), List.of()))));
        }

        @Override
        public Optional<Presentation> talkTo(CharacterId characterId, long actorId) {
            return actorId == ACTOR ? Optional.of(new Presentation("Les Bouftous", 1000, 110, 120, 2))
                    : Optional.empty();
        }

        @Override
        public Optional<TaxCollectorGoods> collect(CharacterId characterId, long actorId) {
            return actorId == ACTOR ? Optional.of(new TaxCollectorGoods(List.of(), 30)) : Optional.empty();
        }
    }, ID);

    @ParameterizedTest
    @CsvSource({"NOT_ALLOWED,gHEd", "MAXIMUM_REACHED,gHEm", "MAP_TAKEN,gHEa", "AREA_TAKEN,Im1168;1",
            "RESTING,Im1167;25", "FORBIDDEN_MAP,gHEh", "TOO_EXPENSIVE,gHEk"})
    void hiringSaysItsOutcome(Hiring.Outcome outcome, String message) {
        hiring = new Hiring(outcome, 25);
        handler.handle(new TaxCollectorRequest.Hire());

        assertThat(sink.sent()).containsExactly(message);
    }

    @Test
    void theFirstOneComesWithATip() {
        hiring = new Hiring(Hiring.Outcome.HIRED, 0);
        handler.handle(new TaxCollectorRequest.Hire());

        assertThat(sink.sent()).containsExactly("gHK", "TT33");
    }

    @Test
    void aGuildWithTooFewMembersIsTold() {
        hiring = new Hiring(Hiring.Outcome.GUILD_TOO_SMALL, 0);
        handler.handle(new TaxCollectorRequest.Hire());

        assertThat(sink.sent().getFirst()).contains(TaxCollectorHandler.GUILD_TOO_SMALL_NOTICE);
    }

    @Test
    void aRefusedDismissalSaysWhy() {
        for (Removal outcome : Removal.values()) {
            removal = outcome;
            handler.handle(new TaxCollectorRequest.Dismissal(ACTOR));
        }

        assertThat(sink.sent()).containsExactly("gHEd", "gHEb");
    }

    @Test
    void anAttackThatCannotStartFreesTheClient() {
        handler.handle(new TaxCollectorRequest.Attack(ACTOR));
        assertThat(sink.sent()).isEmpty();
        attack = Attack.BEING_COLLECTED;
        handler.handle(new TaxCollectorRequest.Attack(ACTOR));

        assertThat(sink.sent()).containsExactly("GA;0", "Im1180");
    }

    @Test
    void defendingNamesWhoGivesUpHisPlace() {
        handler.handle(new TaxCollectorRequest.Defence(40, -1));
        assertThat(replacedDefender).isEmpty();
        handler.handle(new TaxCollectorRequest.Defence(40, 12));
        assertThat(replacedDefender).contains(new CharacterId(12));
        assertThat(sink.sent()).isEmpty();

        defence = Defence.BUSY;
        handler.handle(new TaxCollectorRequest.Defence(40, -1));
        assertThat(sink.sent()).containsExactly("Im1217");
    }

    @Test
    void theTabListsTheCollectors() {
        handler.showList();

        assertThat(sink.sent()).containsExactly(
                "gITM+1;2;1110|14;1o,5d,Bou-Tal,1000,,-1,1000,7;5pv;0;0;0;0");
    }

    @Test
    void heIntroducesHimselfAndOpensHisHarvest() {
        assertThat(handler.talkTo(-1)).isFalse();
        assertThat(handler.collect(-1)).isFalse();
        assertThat(sink.sent()).isEmpty();

        assertThat(handler.talkTo(ACTOR)).isTrue();
        assertThat(handler.collect(ACTOR)).isTrue();
        assertThat(sink.sent()).containsExactly("DCK-200040", "DQ1;Les Bouftous,1000,110,120,2", "ECK8|-200040",
                "ELG30");
    }
}
