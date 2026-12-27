package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.LaidObject;

/**
 * Objets d'élevage posés par les joueurs, dans la sauvegarde ; ce que fait chaque modèle vient de la base monde. SQL
 * standard uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcLaidObjectRepository implements LaidObjectRepository {

    private final JdbcClient jdbc;
    private final MountCatalog catalog;

    public JdbcLaidObjectRepository(JdbcClient jdbc, MountCatalog catalog) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    /** Un objet dont le modèle n'existe plus dans la base monde est ignoré. */
    @Override
    public List<LaidObject> findIn(int parkMapId) {
        return jdbc.sql("""
                        SELECT cell_id, template_id, owner_id, durability FROM mount_park_objects
                        WHERE map_id = ? ORDER BY cell_id""")
                .param(parkMapId)
                .query((row, rowNumber) -> {
                    int cellId = row.getInt("cell_id");
                    CharacterId owner = new CharacterId(row.getLong("owner_id"));
                    int durability = row.getInt("durability");
                    return catalog.findBreedingItem(row.getInt("template_id"))
                            .map(item -> new LaidObject(cellId, item, Optional.of(owner), durability));
                })
                .list().stream()
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public void save(int parkMapId, LaidObject object) {
        jdbc.sql("""
                        INSERT INTO mount_park_objects (map_id, cell_id, template_id, owner_id, durability)
                        VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT (map_id, cell_id) DO UPDATE SET template_id = excluded.template_id,
                            owner_id = excluded.owner_id, durability = excluded.durability""")
                .params(parkMapId, object.cellId(), object.item().templateId(), object.owner().orElseThrow().value(),
                        object.durability())
                .update();
    }

    @Override
    public void delete(int parkMapId, int cellId) {
        jdbc.sql("DELETE FROM mount_park_objects WHERE map_id = ? AND cell_id = ?").params(parkMapId, cellId)
                .update();
    }
}
