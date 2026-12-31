package fr.emu129.application.service.fight;

import java.util.function.Consumer;

/** Étapes d'un combat qui ne doivent pas l'arrêter quand elles échouent. */
final class FightSteps {

    private static final System.Logger LOGGER = System.getLogger(FightSteps.class.getName());

    private FightSteps() {
    }

    /**
     * Joue une étape du combat ; une erreur est notée et n'empêche pas la suite.
     *
     * @return faux si l'étape a échoué
     */
    static boolean attempt(String step, Runnable action) {
        return attempt(step, action, failure -> {
        });
    }

    /** @param watcher prévenu de l'erreur */
    static boolean attempt(String step, Runnable action, Consumer<RuntimeException> watcher) {
        try {
            action.run();
            return true;
        } catch (RuntimeException failure) {
            LOGGER.log(System.Logger.Level.ERROR, "Fight step failed: " + step, failure);
            watcher.accept(failure);
            return false;
        }
    }
}
