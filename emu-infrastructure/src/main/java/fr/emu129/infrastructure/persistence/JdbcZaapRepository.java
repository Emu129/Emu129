package fr.emu129.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Zaap;

/** Zaaps de la base monde. */
public final class JdbcZaapRepository implements ZaapRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public JdbcZaapRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public List<Zaap> findAll() {
        return jdbc.query("SELECT map_id, cell_id FROM zaaps ORDER BY map_id",
                (row, rowNumber) -> new Zaap(new MapPosition(row.getInt("map_id"), row.getInt("cell_id"))));
    }

    @Override
    public Optional<Zaap> findOnMap(int mapId) {
        return jdbc.query("SELECT cell_id FROM zaaps WHERE map_id = ?",
                (row, rowNumber) -> new Zaap(new MapPosition(mapId, row.getInt("cell_id"))), mapId)
                .stream().findFirst();
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM zaaps", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public void saveAll(Collection<Zaap> zaaps) {
        if (zaaps.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM zaaps WHERE map_id = ?",
                    zaaps.stream().map(zaap -> new Object[] {zaap.mapId()}).toList());
            jdbc.batchUpdate("INSERT INTO zaaps (map_id, cell_id) VALUES (?, ?)",
                    zaaps.stream().map(zaap -> new Object[] {zaap.mapId(), zaap.arrival().cellId()}).toList());
        });
    }
}
