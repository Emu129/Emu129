package fr.emu129.server.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import fr.emu129.core.account.Account;
import fr.emu129.core.account.AccountRepository;

/** SQL standard uniquement : fonctionne tel quel sur SQLite et PostgreSQL. */
@Repository
public class JdbcAccountRepository implements AccountRepository {

    private static final String COLUMNS =
            "id, username, password_hash, nickname, secret_question, secret_answer, gm_level, banned";

    private final JdbcClient jdbc;

    public JdbcAccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> findByUsername(String username) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE LOWER(username) = LOWER(?)")
                .param(username)
                .query(JdbcAccountRepository::map)
                .optional();
    }

    @Override
    public Optional<Account> findById(long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = ?")
                .param(id)
                .query(JdbcAccountRepository::map)
                .optional();
    }

    @Override
    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM accounts").query(Long.class).single();
    }

    @Override
    public Account create(String username, String passwordHash, String nickname,
                          String secretQuestion, String secretAnswer, int gmLevel) {
        long id = jdbc.sql("""
                        INSERT INTO accounts (username, password_hash, nickname, secret_question, secret_answer, gm_level, banned)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        RETURNING id""")
                .params(username, passwordHash, nickname, secretQuestion, secretAnswer, gmLevel, false)
                .query(Long.class)
                .single();
        return new Account(id, username, passwordHash, nickname, secretQuestion, secretAnswer, gmLevel, false);
    }

    private static Account map(ResultSet rs, int row) throws SQLException {
        return new Account(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("nickname"),
                rs.getString("secret_question"),
                rs.getString("secret_answer"),
                rs.getInt("gm_level"),
                rs.getBoolean("banned"));
    }
}
