package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;

/** Les enclos des guildes dans une vraie sauvegarde SQLite. */
class JdbcOwnedParkRepositoryTest {

    private static final int PARK = 2209;
    private static final int OTHER_PARK = 2210;

    @TempDir
    Path saveDirectory;

    private JdbcOwnedParkRepository parks;
    private JdbcGuildRepository guilds;
    private AccountId seller;

    @BeforeEach
    void migrateSave() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcClient client = JdbcClient.create(dataSource);
        parks = new JdbcOwnedParkRepository(client);
        guilds = new JdbcGuildRepository(client);
        seller = new JdbcAccountRepository(client).add(new AccountDraft(new Username("vendeur"),
                new PasswordHash("hash"), "vendeur", new SecretChallenge("Qui ?", "moi"), 0)).id();
    }

    private GuildId guild(String name, int color) {
        return guilds.add(new GuildName(name), new GuildEmblem(9, color, 36, 0)).id();
    }

    @Test
    void aParkChangesHandsAndPrice() {
        GuildId first = guild("Les Bouftous", 255);
        GuildId second = guild("Les Rivaux", 254);
        assertThat(parks.find(PARK)).isEmpty();

        parks.save(new OwnedPark(OTHER_PARK, first, 0));
        parks.save(new OwnedPark(PARK, first, 0));
        parks.save(new OwnedPark(PARK, first, 1_000_000));
        assertThat(parks.find(PARK)).contains(new OwnedPark(PARK, first, 1_000_000));
        assertThat(parks.findByGuild(first)).extracting(OwnedPark::mapId).containsExactly(PARK, OTHER_PARK);

        parks.save(new OwnedPark(PARK, second, 0));
        assertThat(parks.findByGuild(first)).extracting(OwnedPark::mapId).containsExactly(OTHER_PARK);
        assertThat(parks.findByGuild(second)).containsExactly(new OwnedPark(PARK, second, 0));

        parks.deleteByGuild(first);
        guilds.remove(second);
        assertThat(parks.find(OTHER_PARK)).isEmpty();
        assertThat(parks.find(PARK)).as("it goes with its guild").isEmpty();
    }

    @Test
    void eachSaleIsToldOnce() {
        ParkSale sale = new ParkSale(1_000_000, "Les Rivaux");
        parks.addSaleNotice(seller, sale);

        assertThat(parks.takeSaleNotices(seller)).containsExactly(sale);
        assertThat(parks.takeSaleNotices(seller)).isEmpty();
    }
}
