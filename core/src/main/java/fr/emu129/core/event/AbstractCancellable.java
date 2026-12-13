package fr.emu129.core.event;

/** Implémentation de base de {@link Cancellable}. */
public abstract class AbstractCancellable implements Cancellable {

    private String cancelReason;

    @Override
    public boolean isCancelled() {
        return cancelReason != null;
    }

    @Override
    public void cancel(String reason) {
        this.cancelReason = reason == null ? "" : reason;
    }

    @Override
    public String cancelReason() {
        return cancelReason;
    }
}
