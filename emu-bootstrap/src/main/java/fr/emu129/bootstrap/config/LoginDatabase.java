package fr.emu129.bootstrap.config;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.zaxxer.hikari.HikariDataSource;

/** @param ownPool connexions réservées aux comptes, quand ils ont leur propre base */
public record LoginDatabase(JdbcClient jdbc, Optional<HikariDataSource> ownPool) {

    void close() {
        ownPool.ifPresent(HikariDataSource::close);
    }
}
