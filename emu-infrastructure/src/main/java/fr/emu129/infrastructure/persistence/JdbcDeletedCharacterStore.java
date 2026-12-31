package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.DeletedCharacterStore;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;

/** Un personnage supprimé reste dans la table des personnages, avec la date de sa suppression. */
public final class JdbcDeletedCharacterStore implements DeletedCharacterStore {

    /** Ce qui lie un personnage aux autres joueurs. */
    private static final List<String> TIES = List.of(
            "DELETE FROM guild_members WHERE character_id = :id",
            "DELETE FROM marriages WHERE first_character_id = :id OR second_character_id = :id",
            "DELETE FROM hunts WHERE hunter_id = :id OR target_id = :id",
            "DELETE FROM prisoners WHERE character_id = :id",
            "DELETE FROM character_transfers WHERE character_id = :id",
            "DELETE FROM merchant_stands WHERE character_id = :id",
            "DELETE FROM mount_park_objects WHERE owner_id = :id",
            "UPDATE mounts SET park_cell_id = NULL WHERE character_id = :id");

    private final JdbcClient jdbc;

    public JdbcDeletedCharacterStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public void setAside(CharacterId id, Instant when) {
        TIES.forEach(tie -> jdbc.sql(tie).param("id", id.value()).update());
        jdbc.sql("UPDATE characters SET deleted_at = ? WHERE id = ?").params(when.toEpochMilli(), id.value()).update();
    }

    @Override
    public List<DeletedCharacter> findByAccount(AccountId accountId) {
        return jdbc.sql("SELECT deleted_at, " + JdbcCharacterRepository.COLUMNS + " FROM characters "
                        + "WHERE account_id = ? AND deleted_at IS NOT NULL ORDER BY deleted_at DESC, id DESC")
                .param(accountId.value())
                .query((row, index) -> new DeletedCharacter(JdbcCharacterRepository.toCharacter(row, index),
                        Instant.ofEpochMilli(row.getLong("deleted_at"))))
                .list();
    }

    @Override
    public void restore(CharacterId id, CharacterName name) {
        jdbc.sql("UPDATE characters SET deleted_at = NULL, name = ? WHERE id = ?").params(name.value(), id.value())
                .update();
    }

    @Override
    public void eraseBefore(Instant limit) {
        jdbc.sql("DELETE FROM characters WHERE deleted_at < ?").param(limit.toEpochMilli()).update();
    }
}
