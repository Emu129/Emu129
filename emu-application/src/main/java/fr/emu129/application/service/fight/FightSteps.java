package fr.emu129.application.service.fight;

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
        try {
            action.run();
            return true;
        } catch (RuntimeException failure) {
            LOGGER.log(System.Logger.Level.ERROR, "Fight step failed: " + step, failure);
            return false;
        }
    }
}
