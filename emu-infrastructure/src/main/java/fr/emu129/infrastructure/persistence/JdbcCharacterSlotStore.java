package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.domain.account.AccountId;

/** Dans la sauvegarde du serveur de jeu. */
public final class JdbcCharacterSlotStore implements CharacterSlotStore {

    private final JdbcClient jdbc;

    public JdbcCharacterSlotStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public int boughtBy(AccountId accountId) {
        return jdbc.sql("SELECT bought FROM character_slots WHERE account_id = ?")
                .param(accountId.value()).query(Integer.class).optional().orElse(0);
    }

    @Override
    public void addOne(AccountId accountId) {
        jdbc.sql("""
                        INSERT INTO character_slots (account_id, bought) VALUES (?, 1)
                        ON CONFLICT (account_id) DO UPDATE SET bought = character_slots.bought + 1""")
                .param(accountId.value()).update();
    }
}
