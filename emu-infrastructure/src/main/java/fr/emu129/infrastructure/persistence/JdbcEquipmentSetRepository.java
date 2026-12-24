package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.EquipmentSetRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

/** Ensembles d'équipement rapide, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcEquipmentSetRepository implements EquipmentSetRepository {

    private final JdbcClient jdbc;

    public JdbcEquipmentSetRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<EquipmentSet> load(CharacterId owner) {
        Map<PieceKey, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT set_number, position, effect_id, min_value, max_value FROM equipment_set_effects
                        WHERE character_id = ? ORDER BY set_number, position, effect_number""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(
                                new PieceKey(row.getInt("set_number"), row.getInt("position")),
                                key -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))));
        Map<Integer, List<EquipmentSet.Piece>> pieces = new HashMap<>();
        jdbc.sql("""
                        SELECT set_number, position, item_id, template_id FROM equipment_set_pieces
                        WHERE character_id = ? ORDER BY set_number, position""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> {
                    PieceKey key = new PieceKey(row.getInt("set_number"), row.getInt("position"));
                    pieces.computeIfAbsent(key.set(), number -> new ArrayList<>()).add(new EquipmentSet.Piece(
                            EquipmentSlot.fromPosition(key.position()).orElseThrow(),
                            new ItemId(row.getLong("item_id")), row.getInt("template_id"),
                            effects.getOrDefault(key, List.of())));
                });
        return jdbc.sql("SELECT number, icon, name FROM equipment_sets WHERE character_id = ? ORDER BY number")
                .param(owner.value())
                .query((row, rowNumber) -> new EquipmentSet(row.getInt("number"), row.getInt("icon"),
                        row.getString("name"), pieces.getOrDefault(row.getInt("number"), List.of())))
                .list();
    }

    @Override
    public void save(CharacterId owner, EquipmentSet set) {
        delete(owner, set.number());
        jdbc.sql("INSERT INTO equipment_sets (character_id, number, icon, name) VALUES (?, ?, ?, ?)")
                .params(owner.value(), set.number(), set.icon(), set.name())
                .update();
        for (EquipmentSet.Piece piece : set.pieces()) {
            int position = piece.slot().position();
            jdbc.sql("""
                            INSERT INTO equipment_set_pieces (character_id, set_number, position, item_id, template_id)
                            VALUES (?, ?, ?, ?, ?)""")
                    .params(owner.value(), set.number(), position, piece.itemId().value(), piece.templateId())
                    .update();
            for (int number = 0; number < piece.effects().size(); number++) {
                ItemEffect effect = piece.effects().get(number);
                jdbc.sql("""
                                INSERT INTO equipment_set_effects (character_id, set_number, position, effect_number,
                                                                   effect_id, min_value, max_value)
                                VALUES (?, ?, ?, ?, ?, ?, ?)""")
                        .params(owner.value(), set.number(), position, number, effect.effectId(), effect.min(),
                                effect.max())
                        .update();
            }
        }
    }

    @Override
    public void delete(CharacterId owner, int number) {
        jdbc.sql("DELETE FROM equipment_sets WHERE character_id = ? AND number = ?")
                .params(owner.value(), number)
                .update();
    }

    private record PieceKey(int set, int position) {
    }
}
