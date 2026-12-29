package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;

/** Les joueurs vus par le site, lus d'un bloc dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcCommunitySource implements CommunitySource {

    private final JdbcClient jdbc;

    public JdbcCommunitySource(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Snapshot load() {
        return new Snapshot(characters(), jobs(), achievements(), guilds(), members());
    }

    private List<CharacterRow> characters() {
        return jdbc.sql("SELECT id, account_id, name, breed, gender, level, experience FROM characters")
                .query((row, index) -> new CharacterRow(new CharacterId(row.getLong("id")),
                        new AccountId(row.getLong("account_id")), row.getString("name"), row.getInt("breed"),
                        row.getInt("gender"), row.getInt("level"), row.getLong("experience")))
                .list();
    }

    private List<JobRow> jobs() {
        return jdbc.sql("SELECT character_id, job_id, level, experience FROM character_jobs")
                .query((row, index) -> new JobRow(new CharacterId(row.getLong("character_id")), row.getInt("job_id"),
                        row.getInt("level"), row.getLong("experience")))
                .list();
    }

    private List<AchievementRow> achievements() {
        return jdbc.sql("SELECT character_id, achievement_id, earned_at FROM character_achievements")
                .query((row, index) -> new AchievementRow(new CharacterId(row.getLong("character_id")),
                        row.getInt("achievement_id"), Instant.ofEpochMilli(row.getLong("earned_at"))))
                .list();
    }

    private List<GuildRow> guilds() {
        return jdbc.sql("SELECT id, name, background, background_color, symbol, symbol_color, experience FROM guilds")
                .query((row, index) -> new GuildRow(new GuildId(row.getLong("id")), row.getString("name"),
                        new GuildEmblem(row.getInt("background"), row.getInt("background_color"),
                                row.getInt("symbol"), row.getInt("symbol_color")), row.getLong("experience")))
                .list();
    }

    private List<MemberRow> members() {
        return jdbc.sql("SELECT character_id, guild_id, rank_id FROM guild_members ORDER BY character_id")
                .query((row, index) -> new MemberRow(new CharacterId(row.getLong("character_id")),
                        new GuildId(row.getLong("guild_id")), row.getInt("rank_id")))
                .list();
    }
}
