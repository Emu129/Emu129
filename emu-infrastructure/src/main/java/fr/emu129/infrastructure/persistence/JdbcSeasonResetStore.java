package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.SeasonResetStore;

/** Remises à zéro demandées, dans les tables communes à tous les serveurs de jeu. */
public final class JdbcSeasonResetStore implements SeasonResetStore {

    private final JdbcClient jdbc;

    public JdbcSeasonResetStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public void request(int serverId) {
        jdbc.sql("INSERT INTO season_resets (server_id) VALUES (?) ON CONFLICT (server_id) DO NOTHING")
                .param(serverId).update();
    }

    @Override
    public void cancel(int serverId) {
        jdbc.sql("DELETE FROM season_resets WHERE server_id = ?").param(serverId).update();
    }
}
