package fr.emu129.domain.shared;

/**
 * Événement publié AVANT une action. Un abonné peut y opposer son veto, et l'action n'a pas lieu.
 */
public abstract class VetoableEvent implements DomainEvent {

    private String vetoReason;

    public final void veto(String reason) {
        this.vetoReason = reason == null || reason.isBlank() ? "vetoed" : reason;
    }

    public final boolean isVetoed() {
        return vetoReason != null;
    }

    public final String vetoReason() {
        return vetoReason;
    }
}
