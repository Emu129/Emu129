package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ItemShortcutRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemShortcut;

/** Barre d'objets des personnages, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcItemShortcutRepository implements ItemShortcutRepository {

    private final JdbcClient jdbc;

    public JdbcItemShortcutRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<ItemShortcut> load(CharacterId owner) {
        Map<Integer, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT position, effect_id, min_value, max_value FROM item_shortcut_effects
                        WHERE character_id = ? ORDER BY position, effect_number""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> effects
                        .computeIfAbsent(row.getInt("position"), key -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))));
        return jdbc.sql("SELECT position, template_id FROM item_shortcuts WHERE character_id = ? ORDER BY position")
                .param(owner.value())
                .query((row, rowNumber) -> new ItemShortcut(row.getInt("position"), row.getInt("template_id"),
                        effects.getOrDefault(row.getInt("position"), List.of())))
                .list();
    }

    @Override
    public void save(CharacterId owner, ItemShortcut shortcut) {
        delete(owner, shortcut.position());
        jdbc.sql("INSERT INTO item_shortcuts (character_id, position, template_id) VALUES (?, ?, ?)")
                .params(owner.value(), shortcut.position(), shortcut.templateId())
                .update();
        for (int number = 0; number < shortcut.effects().size(); number++) {
            ItemEffect effect = shortcut.effects().get(number);
            jdbc.sql("""
                            INSERT INTO item_shortcut_effects (character_id, position, effect_number, effect_id,
                                                               min_value, max_value)
                            VALUES (?, ?, ?, ?, ?, ?)""")
                    .params(owner.value(), shortcut.position(), number, effect.effectId(), effect.min(), effect.max())
                    .update();
        }
    }

    @Override
    public void delete(CharacterId owner, int position) {
        jdbc.sql("DELETE FROM item_shortcuts WHERE character_id = ? AND position = ?")
                .params(owner.value(), position)
                .update();
    }
}
