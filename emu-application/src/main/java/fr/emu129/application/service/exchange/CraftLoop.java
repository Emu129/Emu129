package fr.emu129.application.service.exchange;

/** Une recette faite plusieurs fois à la suite. */
final class CraftLoop {

    private final int total;
    private int done;

    CraftLoop(int total) {
        this.total = total;
    }

    int total() {
        return total;
    }

    /** Une de plus est faite ; renvoie combien l'ont été. */
    int next() {
        return ++done;
    }

    boolean isOver() {
        return done >= total;
    }
}
