package fr.emu129.bootstrap.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Un seul serveur de jeu à la fois sur un schéma PostgreSQL : le conteneur d'une nouvelle version attend que l'ancien ait
 * enregistré ses personnages. Le verrou tient tant que la connexion est ouverte.
 */
final class SaveLock implements AutoCloseable {

    private Connection connection;

    void acquire(SaveLocation save) {
        if (!save.isPostgreSql()) {
            return;
        }
        try {
            connection = DriverManager.getConnection(save.url(), save.username(), save.password());
        } catch (SQLException failure) {
            throw new IllegalStateException("Cannot reach the save " + save, failure);
        }
        SchemaUpdate.await("the previous game server to leave " + save, this::tryLock);
    }

    private boolean tryLock() {
        try (PreparedStatement query = connection.prepareStatement(
                // Le schéma n'existe pas toujours : le nom demandé, pas celui de current_schema().
                "SELECT pg_try_advisory_lock(hashtextextended('emu129 save ' || current_setting('search_path'), 0))");
             ResultSet result = query.executeQuery()) {
            return result.next() && result.getBoolean(1);
        } catch (SQLException failure) {
            throw new IllegalStateException("Cannot lock the save", failure);
        }
    }

    @Override
    public void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }
}
