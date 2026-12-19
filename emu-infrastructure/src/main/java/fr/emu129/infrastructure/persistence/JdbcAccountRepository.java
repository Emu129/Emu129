package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;

/** SQL standard uniquement : identique sur SQLite et PostgreSQL. */
public final class JdbcAccountRepository implements AccountRepository {

    private static final String COLUMNS =
            "id, username, password_hash, nickname, secret_question, secret_answer, game_master_level, banned";

    private final JdbcClient jdbc;

    public JdbcAccountRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Account> findByUsername(Username username) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE username = ?")
                .param(username.value())
                .query(JdbcAccountRepository::toAccount)
                .optional();
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = ?")
                .param(id.value())
                .query(JdbcAccountRepository::toAccount)
                .optional();
    }

    @Override
    public Optional<Account> findByNickname(String nickname) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE LOWER(nickname) = LOWER(?) ORDER BY id")
                .param(nickname)
                .query(JdbcAccountRepository::toAccount)
                .list().stream().findFirst();
    }

    @Override
    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM accounts").query(Long.class).single();
    }

    @Override
    public Account add(AccountDraft draft) {
        long id = jdbc.sql("""
                        INSERT INTO accounts (username, password_hash, nickname, secret_question, secret_answer,
                                              game_master_level, banned)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        RETURNING id""")
                .params(draft.username().value(), draft.passwordHash().value(), draft.nickname(),
                        draft.secretChallenge().question(), draft.secretChallenge().answer(),
                        draft.gameMasterLevel(), false)
                .query(Long.class)
                .single();
        return draft.withId(new AccountId(id));
    }

    @Override
    public void updateGameMasterLevel(AccountId id, int gameMasterLevel) {
        jdbc.sql("UPDATE accounts SET game_master_level = ? WHERE id = ?")
                .params(gameMasterLevel, id.value())
                .update();
    }

    @Override
    public List<Account> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts ORDER BY id")
                .query(JdbcAccountRepository::toAccount)
                .list();
    }

    @Override
    public void updatePasswordHash(AccountId id, PasswordHash passwordHash) {
        jdbc.sql("UPDATE accounts SET password_hash = ? WHERE id = ?")
                .params(passwordHash.value(), id.value())
                .update();
    }

    @Override
    public void updateSecretChallenge(AccountId id, SecretChallenge secretChallenge) {
        jdbc.sql("UPDATE accounts SET secret_question = ?, secret_answer = ? WHERE id = ?")
                .params(secretChallenge.question(), secretChallenge.answer(), id.value())
                .update();
    }

    @Override
    public void updateBanned(AccountId id, boolean banned) {
        jdbc.sql("UPDATE accounts SET banned = ? WHERE id = ?")
                .params(banned, id.value())
                .update();
    }

    private static Account toAccount(ResultSet row, int rowNumber) throws SQLException {
        return new Account(
                new AccountId(row.getLong("id")),
                new Username(row.getString("username")),
                new PasswordHash(row.getString("password_hash")),
                row.getString("nickname"),
                new SecretChallenge(row.getString("secret_question"), row.getString("secret_answer")),
                row.getInt("game_master_level"),
                row.getBoolean("banned"));
    }
}
