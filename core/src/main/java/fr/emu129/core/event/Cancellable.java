package fr.emu129.core.event;

/**
 * Événement publié AVANT une action : un abonné peut l'annuler, et l'action n'a alors pas lieu.
 */
public interface Cancellable extends GameEvent {

    boolean isCancelled();

    void cancel(String reason);

    String cancelReason();
}
