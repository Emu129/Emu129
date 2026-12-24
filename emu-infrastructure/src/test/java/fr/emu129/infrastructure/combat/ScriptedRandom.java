package fr.emu129.infrastructure.combat;

import java.util.random.RandomGenerator;

/** Un hasard sans surprise : toujours le plus petit jet, ou toujours le plus grand ; les retraits portent toujours. */
enum ScriptedRandom implements RandomGenerator {
    LOWEST,
    HIGHEST;

    @Override
    public int nextInt(int bound) {
        return this == LOWEST ? 0 : bound - 1;
    }

    /** Sous n'importe quelle chance : un retrait de PA ou de PM n'est jamais esquivé. */
    @Override
    public double nextDouble() {
        return 0;
    }

    @Override
    public long nextLong() {
        return 0;
    }

    /** Le jet de l'effet que donne ce hasard. */
    int roll(int min, int max) {
        return this == LOWEST ? min : Math.max(min, max);
    }
}
