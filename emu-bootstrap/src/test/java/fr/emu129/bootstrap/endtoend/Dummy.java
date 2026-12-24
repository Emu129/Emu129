package fr.emu129.bootstrap.endtoend;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Cible d'essai : un monstre à elle seule, sans PA, ni PM, ni sort, ni résistance. Chaque cible a son numéro, car le
 * serveur garde en mémoire les monstres déjà lus.
 */
record Dummy(int monsterId, int life, int experience) {

    private static final AtomicInteger NEXT_ID = new AtomicInteger(9_900_000);
    /** Dessin de la Larve Bleue. */
    private static final int GFX = 1563;

    static Dummy create(JdbcTemplate world, int level, int life, int experience) {
        int id = NEXT_ID.getAndIncrement();
        world.update("INSERT INTO monsters (id, name, gfx_id) VALUES (?, ?, ?)", id, "Cible " + id, GFX);
        world.update("INSERT INTO monster_grades (monster_id, grade, level, life, experience) VALUES (?, 1, ?, ?, ?)",
                id, level, life, experience);
        return new Dummy(id, life, experience);
    }
}
