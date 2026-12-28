package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.domain.account.AccountId;

/** Dans la base des comptes, commune à tous les serveurs de jeu. */
public final class JdbcCharacterCountStore implements CharacterCountStore {

    private final JdbcClient jdbc;

    public JdbcCharacterCountStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Map<Integer, Integer> findByAccount(AccountId accountId) {
        Map<Integer, Integer> counts = new HashMap<>();
        jdbc.sql("SELECT server_id, characters FROM character_counts WHERE account_id = ?")
                .param(accountId.value())
                .query(row -> {
                    counts.put(row.getInt("server_id"), row.getInt("characters"));
                });
        return counts;
    }

    @Override
    public void update(int serverId, AccountId accountId, int characters) {
        if (characters == 0) {
            jdbc.sql("DELETE FROM character_counts WHERE server_id = ? AND account_id = ?")
                    .params(serverId, accountId.value())
                    .update();
            return;
        }
        jdbc.sql("""
                        INSERT INTO character_counts (server_id, account_id, characters) VALUES (?, ?, ?)
                        ON CONFLICT (server_id, account_id) DO UPDATE SET characters = excluded.characters""")
                .params(serverId, accountId.value(), characters)
                .update();
    }

    /** N'écrit que les différences : la connexion ne lit jamais une liste vidée. */
    @Override
    public void replaceAll(int serverId, Map<AccountId, Integer> characters) {
        Map<AccountId, Integer> stored = findByServer(serverId);
        characters.forEach((accountId, count) -> {
            if (!count.equals(stored.get(accountId))) {
                update(serverId, accountId, count);
            }
        });
        stored.keySet().stream().filter(accountId -> !characters.containsKey(accountId))
                .forEach(accountId -> update(serverId, accountId, 0));
    }

    private Map<AccountId, Integer> findByServer(int serverId) {
        Map<AccountId, Integer> counts = new HashMap<>();
        jdbc.sql("SELECT account_id, characters FROM character_counts WHERE server_id = ?")
                .param(serverId)
                .query(row -> {
                    counts.put(new AccountId(row.getLong("account_id")), row.getInt("characters"));
                });
        return counts;
    }
}
