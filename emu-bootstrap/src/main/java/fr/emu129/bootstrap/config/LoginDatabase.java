package fr.emu129.bootstrap.config;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.UnitOfWork;

import com.zaxxer.hikari.HikariDataSource;

/**
 * @param unitOfWork regroupe des écritures dans cette base, qui n'est pas toujours celle de la sauvegarde
 * @param ownPool    connexions réservées aux comptes, quand ils ont leur propre base
 */
public record LoginDatabase(JdbcClient jdbc, UnitOfWork unitOfWork, Optional<HikariDataSource> ownPool) {

    void close() {
        ownPool.ifPresent(HikariDataSource::close);
    }
}
