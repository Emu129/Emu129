package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.GearExpressionRepository;
import fr.emu129.domain.social.GearEmote;

/** Attitudes et titres donnés par des objets portés (tables gear_emotes, gear_emote_items et gear_titles). */
public final class JdbcGearExpressionRepository implements GearExpressionRepository {

    private final JdbcTemplate jdbc;

    public JdbcGearExpressionRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<GearEmote> emotes() {
        Map<Integer, Set<Integer>> items = new HashMap<>();
        jdbc.query("SELECT emote_id, item_template_id FROM gear_emote_items", row -> {
            items.computeIfAbsent(row.getInt("emote_id"), emote -> new HashSet<>())
                    .add(row.getInt("item_template_id"));
        });
        return jdbc.query("SELECT emote_id, pieces FROM gear_emotes ORDER BY emote_id",
                (row, rowNumber) -> new GearEmote(row.getInt("emote_id"),
                        items.getOrDefault(row.getInt("emote_id"), Set.of()), row.getInt("pieces")));
    }

    @Override
    public Map<Integer, Integer> titlesByTemplate() {
        Map<Integer, Integer> titles = new HashMap<>();
        jdbc.query("SELECT item_template_id, title_id FROM gear_titles", row -> {
            titles.put(row.getInt("item_template_id"), row.getInt("title_id"));
        });
        return titles;
    }
}
