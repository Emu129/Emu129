package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.item.EquipmentSlot;

/** Les joueurs vus par le site, lus d'un bloc dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcCommunitySource implements CommunitySource {

    /** Sans les personnages supprimés que la sauvegarde garde encore. */
    private static final String IN_THE_GAME = "character_id IN (SELECT id FROM characters WHERE deleted_at IS NULL)";

    private final JdbcClient jdbc;

    public JdbcCommunitySource(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Snapshot load() {
        return new Snapshot(characters(), jobs(), achievements(), guilds(), members(), equipment());
    }

    @Override
    public void hideProfile(CharacterId character, boolean hidden) {
        String change = hidden
                ? "INSERT INTO hidden_profiles (character_id) SELECT id FROM characters WHERE id = :character "
                        + "AND NOT EXISTS (SELECT 1 FROM hidden_profiles WHERE character_id = :character)"
                : "DELETE FROM hidden_profiles WHERE character_id = :character";
        jdbc.sql(change).param("character", character.value()).update();
    }

    private List<CharacterRow> characters() {
        return jdbc.sql("SELECT id, account_id, name, breed, gender, level, experience, color_1, color_2, color_3, "
                        + "hidden_profiles.character_id AS hidden FROM characters "
                        + "LEFT JOIN hidden_profiles ON hidden_profiles.character_id = characters.id "
                        + "WHERE deleted_at IS NULL")
                .query((row, index) -> new CharacterRow(new CharacterId(row.getLong("id")),
                        new AccountId(row.getLong("account_id")), row.getString("name"), row.getInt("breed"),
                        row.getInt("gender"), row.getInt("level"), row.getLong("experience"),
                        List.of(color(row, "color_1"), color(row, "color_2"), color(row, "color_3")),
                        row.getObject("hidden") != null))
                .list();
    }

    private static int color(ResultSet row, String column) throws SQLException {
        int color = row.getInt(column);
        return row.wasNull() ? CharacterRow.DEFAULT_COLOR : color;
    }

    private List<EquipmentRow> equipment() {
        return jdbc.sql("SELECT character_id, position, template_id FROM character_items "
                        + "WHERE position BETWEEN :first AND :last AND " + IN_THE_GAME)
                .param("first", EquipmentSlot.AMULET.position()).param("last", EquipmentSlot.SHIELD.position())
                .query((row, index) -> new EquipmentRow(new CharacterId(row.getLong("character_id")),
                        row.getInt("position"), row.getInt("template_id")))
                .list();
    }

    private List<JobRow> jobs() {
        return jdbc.sql("SELECT character_id, job_id, level, experience FROM character_jobs WHERE "
                        + IN_THE_GAME)
                .query((row, index) -> new JobRow(new CharacterId(row.getLong("character_id")), row.getInt("job_id"),
                        row.getInt("level"), row.getLong("experience")))
                .list();
    }

    private List<AchievementRow> achievements() {
        return jdbc.sql("SELECT character_id, achievement_id, earned_at FROM character_achievements WHERE "
                        + IN_THE_GAME)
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
