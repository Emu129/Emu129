package fr.emu129.bootstrap.endtoend;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.random.RandomGenerator;

/**
 * Dés pipés : chaque tirage donne le plus haut résultat possible, sauf ceux annoncés par {@link #next}. Le plus haut
 * veut dire : dégâts maximum, ni coup critique, ni échec critique, ni objet ramassé, et des places de combat dans
 * l'ordre de la base.
 */
final class LoadedDice implements RandomGenerator {

    private final Queue<Integer> planned = new ConcurrentLinkedQueue<>();

    /** Les prochains tirages entiers, dans l'ordre, comptés depuis le plus bas résultat possible (0). */
    void next(int... draws) {
        for (int draw : draws) {
            planned.add(draw);
        }
    }

    void reset() {
        planned.clear();
    }

    @Override
    public int nextInt(int bound) {
        return nextInt(0, bound);
    }

    @Override
    public int nextInt(int origin, int bound) {
        Integer draw = planned.poll();
        return draw == null ? bound - 1 : Math.min(origin + draw, bound - 1);
    }

    @Override
    public long nextLong() {
        return Long.MAX_VALUE;
    }

    @Override
    public long nextLong(long bound) {
        return bound - 1;
    }

    @Override
    public long nextLong(long origin, long bound) {
        return bound - 1;
    }

    @Override
    public double nextDouble() {
        return Math.nextDown(1.0);
    }

    @Override
    public boolean nextBoolean() {
        return true;
    }
}
