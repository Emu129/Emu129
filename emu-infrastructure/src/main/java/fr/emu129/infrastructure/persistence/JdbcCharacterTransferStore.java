package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterTransferStore;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemEffect;

/** Dans la sauvegarde du serveur de jeu. */
public final class JdbcCharacterTransferStore implements CharacterTransferStore {

    private final JdbcClient jdbc;

    public JdbcCharacterTransferStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public void propose(CharacterId id, AccountId receiver) {
        jdbc.sql("""
                        INSERT INTO character_transfers (character_id, receiver_account_id) VALUES (?, ?)
                        ON CONFLICT (character_id) DO UPDATE SET receiver_account_id = excluded.receiver_account_id""")
                .params(id.value(), receiver.value()).update();
    }

    @Override
    public List<Transfer> findInvolving(AccountId accountId) {
        return jdbc.sql("SELECT receiver_account_id, " + JdbcCharacterRepository.COLUMNS + " FROM characters "
                        + "JOIN character_transfers ON character_id = id "
                        + "WHERE receiver_account_id = :account OR account_id = :account ORDER BY id")
                .param("account", accountId.value())
                .query((row, index) -> new Transfer(JdbcCharacterRepository.toCharacter(row, index),
                        new AccountId(row.getLong("receiver_account_id"))))
                .list();
    }

    @Override
    public void withdraw(CharacterId id) {
        jdbc.sql("DELETE FROM character_transfers WHERE character_id = ?").param(id.value()).update();
    }

    @Override
    public void complete(Transfer transfer) {
        jdbc.sql("UPDATE characters SET account_id = ? WHERE id = ?")
                .params(transfer.receiver().value(), transfer.character().id().value()).update();
        withdraw(transfer.character().id());
    }

    @Override
    public boolean carriesAccountBoundItem(CharacterId id) {
        return jdbc.sql("""
                        SELECT (SELECT COUNT(*) FROM character_item_effects e JOIN character_items i ON i.id = e.item_id
                                WHERE i.character_id = :id AND e.effect_id = :bound)
                             + (SELECT COUNT(*) FROM shop_item_effects e JOIN shop_items i ON i.id = e.item_id
                                WHERE i.character_id = :id AND e.effect_id = :bound)
                             + (SELECT COUNT(*) FROM mount_item_effects e JOIN mount_items i ON i.id = e.item_id
                                JOIN mounts m ON m.id = i.mount_id
                                WHERE m.character_id = :id AND e.effect_id = :bound)""")
                .param("id", id.value()).param("bound", ItemEffect.ACCOUNT_BOUND).query(Long.class).single() > 0;
    }
}
