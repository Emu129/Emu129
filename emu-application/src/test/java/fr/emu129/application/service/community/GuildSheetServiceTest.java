package fr.emu129.application.service.community;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.community.GuildSheetUseCase.GuildSheet;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.CommunitySource.Snapshot;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;

class GuildSheetServiceTest {

    private static final GuildEmblem EMBLEM = new GuildEmblem(1, 0xFF0000, 2, 0x00FF00);

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final List<CharacterRow> characters = new ArrayList<>();
    private final List<MemberRow> members = new ArrayList<>();
    private final List<GuildRow> rows = new ArrayList<>(List.of(
            new GuildRow(new GuildId(1), "Les Petits", EMBLEM, FixedExperience.floorOf(3)),
            new GuildRow(new GuildId(2), "Les Maîtres", EMBLEM, 0)));
    private final Community community = new Community(new FakeCommunitySource(
            () -> new Snapshot(characters, List.of(), List.of(), rows, members, List.of())), accounts, List::of,
            new TestClock(), false);
    private final GuildSheetService guilds = new GuildSheetService(community, new FixedExperience());

    @BeforeEach
    void players() {
        AccountId player = account("player", 0);
        AccountId gameMaster = account("master", 1);
        member(1, player, "Fort", 150, false, 1, 12);
        member(2, player, "Meneur", 20, false, 1, 1);
        member(3, player, "Discret", 90, true, 1, 0);
        member(4, gameMaster, "Regisseur", 200, false, 1, 2);
        member(5, gameMaster, "Patron", 200, false, 2, 1);
    }

    @Test
    void showsTheLeaderThenTheOthersByExperience() {
        GuildSheet sheet = guilds.guild(1).orElseThrow();
        assertThat(sheet.name()).isEqualTo("Les Petits");
        assertThat(sheet.level()).isEqualTo(3);
        assertThat(sheet.emblem()).isEqualTo(EMBLEM);
        assertThat(sheet.members())
                .extracting(member -> member.rank() + " " + member.character().name() + " " + member.character().profile())
                .containsExactly("1 Meneur true", "12 Fort true", "0 Discret false");
    }

    @Test
    void aGuildThatIsGoneOrHasOnlyGameMastersHasNoPage() {
        assertThat(guilds.guild(2)).isEmpty();
        assertThat(guilds.guild(99)).isEmpty();
        rows.clear();
        community.forget();
        assertThat(guilds.guild(1)).isEmpty();
    }

    private void member(long id, AccountId account, String name, int level, boolean hidden, long guild, int rank) {
        characters.add(new CharacterRow(new CharacterId(id), account, name, 8, 0, level, level * 100L,
                List.of(-1, -1, -1), hidden));
        members.add(new MemberRow(new CharacterId(id), new GuildId(guild), rank));
    }

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("hash"), name,
                new SecretChallenge("", ""), gameMasterLevel)).id();
    }
}
