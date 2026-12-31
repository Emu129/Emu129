package fr.emu129.infrastructure.persistence;

import java.time.LocalDate;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.OgrineWheelSpins;
import fr.emu129.domain.account.AccountId;

/** Dans la base des comptes, commune à tous les serveurs de jeu. */
public final class JdbcOgrineWheelSpins implements OgrineWheelSpins {

    private final JdbcClient jdbc;

    public JdbcOgrineWheelSpins(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public boolean hasSpun(AccountId accountId, LocalDate day) {
        return jdbc.sql("SELECT COUNT(*) FROM ogrine_wheel_spins WHERE account_id = ? AND spin_day = ?")
                .params(accountId.value(), day.toString()).query(Long.class).single() > 0;
    }

    /** La clé de la table refuse un second tour, même au même instant. */
    @Override
    public boolean claim(AccountId accountId, LocalDate day, long ogrines) {
        return jdbc.sql("""
                        INSERT INTO ogrine_wheel_spins (account_id, spin_day, ogrines) VALUES (?, ?, ?)
                        ON CONFLICT (account_id, spin_day) DO NOTHING""")
                .params(accountId.value(), day.toString(), ogrines).update() == 1;
    }
}
