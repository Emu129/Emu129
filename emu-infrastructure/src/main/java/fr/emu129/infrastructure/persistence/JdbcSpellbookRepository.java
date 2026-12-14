package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;

/** Sorts connus, dans la sauvegarde des joueurs. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcSpellbookRepository implements SpellbookRepository {

    private final JdbcClient jdbc;

    public JdbcSpellbookRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Spellbook load(CharacterId owner) {
        return new Spellbook(jdbc.sql("""
                        SELECT spell_id, level, position FROM character_spells
                        WHERE character_id = ? ORDER BY spell_id""")
                .param(owner.value())
                .query((row, rowNumber) -> new SpellSlot(row.getInt("spell_id"), row.getInt("level"),
                        row.getInt("position")))
                .list());
    }

    @Override
    public void save(CharacterId owner, Spellbook spellbook) {
        jdbc.sql("DELETE FROM character_spells WHERE character_id = ?").param(owner.value()).update();
        for (SpellSlot slot : spellbook.slots()) {
            jdbc.sql("INSERT INTO character_spells (character_id, spell_id, level, position) VALUES (?, ?, ?, ?)")
                    .params(owner.value(), slot.spellId(), slot.level(), slot.position())
                    .update();
        }
    }
}
