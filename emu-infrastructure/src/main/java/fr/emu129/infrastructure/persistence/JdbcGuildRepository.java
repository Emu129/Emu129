package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildBoosts;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.guild.GuildText;

/** Guildes et membres, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcGuildRepository implements GuildRepository {

    private final JdbcClient jdbc;

    public JdbcGuildRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Guild> find(GuildId id) {
        Map<Integer, Integer> spells = spells(id);
        Map<Integer, String> rankNames = rankNames(id);
        return jdbc.sql("SELECT * FROM guilds WHERE id = ?").param(id.value())
                .query((row, rowNumber) -> toGuild(row, spells, rankNames)).optional();
    }

    @Override
    public List<Guild> findAll() {
        return jdbc.sql("SELECT id FROM guilds ORDER BY id").query(Long.class).list().stream()
                .flatMap(id -> find(new GuildId(id)).stream()).toList();
    }

    @Override
    public Optional<Guild> findByName(String name) {
        return jdbc.sql("SELECT id FROM guilds WHERE name_key = ?").param(name.toLowerCase(Locale.ROOT))
                .query(Long.class).optional().map(GuildId::new).flatMap(this::find);
    }

    private static Guild toGuild(ResultSet row, Map<Integer, Integer> spells, Map<Integer, String> rankNames)
            throws SQLException {
        return new Guild(new GuildId(row.getLong("id")), new GuildName(row.getString("name")),
                new GuildEmblem(row.getInt("background"), row.getInt("background_color"), row.getInt("symbol"),
                        row.getInt("symbol_color")),
                row.getLong("experience"),
                new GuildBoosts(Map.of(GuildCharacteristic.PROSPECTING, row.getInt("prospecting"),
                        GuildCharacteristic.WISDOM, row.getInt("wisdom"),
                        GuildCharacteristic.PODS, row.getInt("pods"),
                        GuildCharacteristic.TAX_COLLECTORS, row.getInt("tax_collectors")), spells),
                new GuildText(row.getString("note"), row.getString("note_author"),
                        Instant.ofEpochMilli(row.getLong("note_at"))),
                new GuildText(row.getString("information"), row.getString("information_author"),
                        Instant.ofEpochMilli(row.getLong("information_at"))),
                rankNames, row.getBoolean("size_waived"));
    }

    private Map<Integer, Integer> spells(GuildId id) {
        Map<Integer, Integer> spells = new HashMap<>();
        jdbc.sql("SELECT spell_id, level FROM guild_spells WHERE guild_id = ?").param(id.value()).query(row -> {
            spells.put(row.getInt("spell_id"), row.getInt("level"));
        });
        return spells;
    }

    private Map<Integer, String> rankNames(GuildId id) {
        Map<Integer, String> names = new HashMap<>();
        jdbc.sql("SELECT rank_id, name FROM guild_rank_names WHERE guild_id = ?").param(id.value()).query(row -> {
            names.put(row.getInt("rank_id"), row.getString("name"));
        });
        return names;
    }

    @Override
    public Optional<GuildId> guildOf(CharacterId characterId) {
        return jdbc.sql("SELECT guild_id FROM guild_members WHERE character_id = ?").param(characterId.value())
                .query(Long.class).optional().map(GuildId::new);
    }

    @Override
    public List<GuildMember> members(GuildId id) {
        return jdbc.sql("""
                        SELECT character_id, rank_id, rights, experience_percent, experience_given
                        FROM guild_members WHERE guild_id = ? ORDER BY character_id""")
                .param(id.value())
                .query((row, rowNumber) -> new GuildMember(new CharacterId(row.getLong("character_id")),
                        row.getInt("rank_id"), new GuildRights(row.getInt("rights")),
                        row.getInt("experience_percent"), row.getLong("experience_given")))
                .list();
    }

    @Override
    public boolean isEmblemUsed(GuildEmblem emblem) {
        return jdbc.sql("""
                        SELECT COUNT(*) FROM guilds
                        WHERE background = ? AND background_color = ? AND symbol = ? AND symbol_color = ?""")
                .params(emblem.background(), emblem.backgroundColor(), emblem.symbol(), emblem.symbolColor())
                .query(Integer.class).single() > 0;
    }

    @Override
    public Guild add(GuildName name, GuildEmblem emblem) {
        jdbc.sql("""
                        INSERT INTO guilds (name, name_key, background, background_color, symbol, symbol_color,
                                            prospecting, wisdom, pods, tax_collectors)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(name.value(), name.key(), emblem.background(), emblem.backgroundColor(), emblem.symbol(),
                        emblem.symbolColor(), GuildCharacteristic.PROSPECTING.initial(),
                        GuildCharacteristic.WISDOM.initial(), GuildCharacteristic.PODS.initial(),
                        GuildCharacteristic.TAX_COLLECTORS.initial())
                .update();
        return findByName(name.value()).orElseThrow();
    }

    @Override
    public void update(Guild guild) {
        GuildBoosts boosts = guild.boosts();
        long id = guild.id().value();
        jdbc.sql("""
                        UPDATE guilds SET name = ?, name_key = ?, experience = ?,
                            prospecting = ?, wisdom = ?, pods = ?, tax_collectors = ?,
                            note = ?, note_author = ?, note_at = ?,
                            information = ?, information_author = ?, information_at = ?, size_waived = ?
                        WHERE id = ?""")
                .params(guild.name().value(), guild.name().key(), guild.experience(),
                        boosts.valueOf(GuildCharacteristic.PROSPECTING),
                        boosts.valueOf(GuildCharacteristic.WISDOM), boosts.valueOf(GuildCharacteristic.PODS),
                        boosts.valueOf(GuildCharacteristic.TAX_COLLECTORS),
                        guild.note().text(), guild.note().author(), guild.note().writtenAt().toEpochMilli(),
                        guild.information().text(), guild.information().author(),
                        guild.information().writtenAt().toEpochMilli(), guild.sizeWaived(), id)
                .update();
        boosts.spells().forEach((spellId, level) -> jdbc.sql("""
                        INSERT INTO guild_spells (guild_id, spell_id, level) VALUES (?, ?, ?)
                        ON CONFLICT (guild_id, spell_id) DO UPDATE SET level = excluded.level""")
                .params(id, spellId, level).update());
        rankNames(guild.id()).keySet().stream().filter(rank -> !guild.rankNames().containsKey(rank))
                .forEach(rank -> jdbc.sql("DELETE FROM guild_rank_names WHERE guild_id = ? AND rank_id = ?")
                        .params(id, rank).update());
        guild.rankNames().forEach((rank, name) -> jdbc.sql("""
                        INSERT INTO guild_rank_names (guild_id, rank_id, name) VALUES (?, ?, ?)
                        ON CONFLICT (guild_id, rank_id) DO UPDATE SET name = excluded.name""")
                .params(id, rank, name).update());
    }

    @Override
    public void remove(GuildId id) {
        jdbc.sql("DELETE FROM guilds WHERE id = ?").param(id.value()).update();
    }

    @Override
    public void removeEmpty() {
        jdbc.sql("DELETE FROM guilds WHERE id NOT IN (SELECT guild_id FROM guild_members)").update();
    }

    @Override
    public void addMember(GuildId id, GuildMember member) {
        jdbc.sql("""
                        INSERT INTO guild_members (character_id, guild_id, rank_id, rights, experience_percent,
                                                   experience_given)
                        VALUES (?, ?, ?, ?, ?, ?)""")
                .params(member.id().value(), id.value(), member.rank(), member.rights().mask(),
                        member.experiencePercent(), member.experienceGiven())
                .update();
    }

    @Override
    public void updateMember(GuildMember member) {
        jdbc.sql("""
                        UPDATE guild_members SET rank_id = ?, rights = ?, experience_percent = ?, experience_given = ?
                        WHERE character_id = ?""")
                .params(member.rank(), member.rights().mask(), member.experiencePercent(), member.experienceGiven(),
                        member.id().value())
                .update();
    }

    @Override
    public void removeMember(CharacterId characterId) {
        jdbc.sql("DELETE FROM guild_members WHERE character_id = ?").param(characterId.value()).update();
    }
}
