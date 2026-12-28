package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildBoosts;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildText;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest.GuildRequest;

class GuildHandlerTest {

    private static final CharacterId ID = new CharacterId(7);

    private final RecordingSink sink = new RecordingSink();
    private boolean valid = true;
    private NoGuilds.Creation creation = NoGuilds.Creation.CREATED;
    private NoGuilds.Invitation invitation = NoGuilds.Invitation.SENT;
    private NoGuilds.Departure.Outcome outcome = NoGuilds.Departure.Outcome.DONE;

    private final GuildHandler handler = new GuildHandler(sink, new NoGuilds() {
        @Override
        public Optional<GuildSheet> guildOf(CharacterId characterId) {
            Guild guild = Guild.founded(new GuildId(1), new GuildName("Les Bouftous"), new GuildEmblem(9, 255, 36, 0))
                    .withNote(new GuildText("Ce soir | donjon", "Bou-Tal", Instant.ofEpochMilli(5)))
                    .withRankNames(Map.of(2, "Bouclier"))
                    .withBoosts(GuildBoosts.NONE.improve(GuildCharacteristic.PODS, 5).orElseThrow());
            return Optional.of(new GuildSheet(guild, GuildMember.leader(ID), valid, 11, 100, 200));
        }

        @Override
        public Creation create(CharacterId characterId, GuildRequestedLook look) {
            return creation;
        }

        @Override
        public Invitation invite(CharacterId inviterId, String invitedName) {
            return invitation;
        }

        @Override
        public Departure dismiss(CharacterId authorId, String memberName) {
            return new Departure(outcome, "Bou-Tal", memberName);
        }
    }, new TaxCollectorHandler(sink, new NoTaxCollectors(), ID), new FakeGuildParks(),
            new FakeGuildHouses(), ID);

    @Test
    void aSelectedCharacterLearnsHisGuildAndItsRanks() {
        handler.welcome();

        assertThat(sink.sent()).containsExactly("gSLes Bouftous|9|73|10|0|1", "gRE2;Bouclier",
                "gIG1|11|100|0|200|5|Bou-Tal|Ce soir | donjon");
    }

    @Test
    void theTabsShowTheGuild() {
        for (GuildRequest.Tab tab : GuildRequest.Tab.values()) {
            handler.handle(new GuildRequest.Consultation(tab));
        }

        assertThat(sink.sent()).containsExactly("gIG1|11|100|0|200|5|Bou-Tal|Ce soir | donjon", "gIM+", "gII0||",
                "gIB1100|11|1020|100|100|0|49|451;0|452;0|453;0|454;0|455;0|456;0|457;0|458;0|459;0|460;0|461;0|462;0",
                "gITM", "gIF1|1000;5;2,5;3,SansSelle,1,Bou-Tal,1", "gIH+68;Bou-Tal;4,-7;24,110;10");
    }

    @Test
    void aGuildWithTooFewMembersKeepsItsTaxCollectorTabsClosed() {
        valid = false;
        handler.handle(new GuildRequest.Consultation(GuildRequest.Tab.BOOSTS));
        handler.handle(new GuildRequest.Consultation(GuildRequest.Tab.TAX_COLLECTORS));

        assertThat(sink.sent()).containsExactly("gIB", "gITM");
    }

    @ParameterizedTest
    @CsvSource({"CREATED,gCK gV", "ALREADY_IN_GUILD,gCEa", "NAME_REFUSED,gCEan", "EMBLEM_REFUSED,gCEae",
            "ITEM_MISSING,Im14 gV", "NOT_CREATING,gV"})
    void theCreationWindowLearnsTheOutcome(NoGuilds.Creation result, String messages) {
        creation = result;
        handler.handle(new GuildRequest.Creation(9, 255, 36, 0, "Les Bouftous"));

        assertThat(sink.sent()).containsExactly(messages.split(" "));
    }

    @ParameterizedTest
    @CsvSource({"NOT_FOUND,gJEu", "ALREADY_IN_GUILD,gJEa", "BUSY,gJEo", "NOT_ALLOWED,gJEd", "FULL,Im155;51"})
    void aRefusedInvitationSaysWhy(NoGuilds.Invitation result, String message) {
        invitation = result;
        handler.handle(new GuildRequest.Invite("Compere"));

        assertThat(sink.sent()).containsExactly(message);
    }

    @ParameterizedTest
    @CsvSource({"DONE,gKKBou-Tal|Compere", "NOT_ALLOWED,gKEd", "NOT_A_MEMBER,gKEa"})
    void aDismissalSaysItsOutcome(NoGuilds.Departure.Outcome result, String message) {
        outcome = result;
        handler.handle(new GuildRequest.Dismissal("Compere"));

        assertThat(sink.sent()).containsExactly(message);
    }

    @Test
    void theLeaderIsToldToNameAnotherOneFirst() {
        outcome = NoGuilds.Departure.Outcome.LEADER_STAYS;
        handler.handle(new GuildRequest.Dismissal("Bou-Tal"));

        assertThat(sink.sent().getFirst()).contains(GuildHandler.LEADER_STAYS_NOTICE);
    }
}
