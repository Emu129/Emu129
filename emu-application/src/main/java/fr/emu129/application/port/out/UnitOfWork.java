package fr.emu129.application.port.out;

/** Regroupe plusieurs écritures dans la sauvegarde : elles sont toutes enregistrées, ou aucune. */
@FunctionalInterface
public interface UnitOfWork {

    /** Lance l'action ; si elle échoue, ses écritures sont annulées et l'erreur est renvoyée. */
    void run(Runnable action);
}
