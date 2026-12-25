package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;

import fr.emu129.domain.item.ItemEffect;

/** Les effets des objets possédés, rangés de la même façon dans toutes les tables de la sauvegarde. */
final class EffectRows {

    private EffectRows() {
    }

    static ItemEffect read(ResultSet row) throws SQLException {
        return new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"), row.getInt("max_value"),
                row.getString("text_value"));
    }
}
