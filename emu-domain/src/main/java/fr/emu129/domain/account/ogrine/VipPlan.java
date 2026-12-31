package fr.emu129.domain.account.ogrine;

import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Les durées d'abonnement VIP que la boutique propose. */
public enum VipPlan {

    WEEK("1 semaine", 7),
    MONTH("1 mois", 30),
    QUARTER("3 mois", 90),
    HALF_YEAR("6 mois", 180),
    YEAR("1 an", 365);

    private final String label;
    private final Duration duration;

    VipPlan(String label, int days) {
        this.label = label;
        this.duration = Duration.ofDays(days);
    }

    public String label() {
        return label;
    }

    public Duration duration() {
        return duration;
    }

    /** Son nom dans l'API du site : {@code half-year}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<VipPlan> of(String id) {
        return Arrays.stream(values()).filter(plan -> plan.id().equals(id)).findFirst();
    }
}
