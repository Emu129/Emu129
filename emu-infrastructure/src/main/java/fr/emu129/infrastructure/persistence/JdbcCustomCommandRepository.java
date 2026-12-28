package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CustomCommandRepository;
import fr.emu129.domain.chat.CommandAction;
import fr.emu129.domain.chat.CustomCommand;
import fr.emu129.domain.item.ItemConditions;

/**
 * Commandes du tchat, dans la sauvegarde. Une ligne mal écrite est ignorée, avec un avertissement dans le journal : elle
 * est tapée à la main et ne doit pas priver les joueurs des autres commandes.
 */
public final class JdbcCustomCommandRepository implements CustomCommandRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcCustomCommandRepository.class);

    private final JdbcClient jdbc;

    public JdbcCustomCommandRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<CustomCommand> findAll() {
        return jdbc.sql("SELECT name, description, actions, conditions, price FROM chat_commands ORDER BY name")
                .query((row, rowNumber) -> toCommand(row))
                .list().stream()
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<CustomCommand> toCommand(ResultSet row) throws SQLException {
        String name = row.getString("name");
        try {
            ItemConditions conditions = ItemConditions.parse(row.getString("conditions"));
            if (!conditions.unknownCriteria().isEmpty()) {
                throw new IllegalArgumentException("Unknown criteria " + conditions.unknownCriteria());
            }
            return Optional.of(new CustomCommand(name, row.getString("description"),
                    CommandAction.parseAll(row.getString("actions")), conditions, row.getInt("price")));
        } catch (IllegalArgumentException malformed) {
            LOGGER.warn("Chat command '{}' ignored: {}", name, malformed.getMessage());
            return Optional.empty();
        }
    }
}
