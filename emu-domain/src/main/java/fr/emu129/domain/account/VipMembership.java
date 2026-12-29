package fr.emu129.domain.account;

/**
 * L'abonnement VIP d'un compte à un instant donné.
 *
 * @param remainingMillis temps restant ; {@link #UNLIMITED_MILLIS} sans limite, 0 sans abonnement
 */
public record VipMembership(long remainingMillis) {

    /** La valeur que le client connaît pour un abonnement sans fin. */
    public static final long UNLIMITED_MILLIS = -1;

    public static final VipMembership NONE = new VipMembership(0);
    public static final VipMembership UNLIMITED = new VipMembership(UNLIMITED_MILLIS);

    public VipMembership {
        if (remainingMillis < UNLIMITED_MILLIS) {
            throw new IllegalArgumentException("Invalid remaining time: " + remainingMillis);
        }
    }

    public boolean isActive() {
        return remainingMillis != 0;
    }
}
