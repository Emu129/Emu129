package fr.emu129.domain.mount;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Jauges d'une dragodinde. La fatigue baisse d'elle-même, de dix points par heure, où que soit la dragodinde :
 * {@code tiredness} vaut pour l'instant {@code tiredSince}.
 *
 * @param serenity de -10 000 (agressive) à 10 000 (sereine)
 */
public record MountGauges(int energy, int maturity, int stamina, int love, int serenity, int tiredness,
                          Instant tiredSince) {

    public static final int MAX_STAMINA = 10_000;
    public static final int MAX_LOVE = 10_000;
    public static final int MIN_SERENITY = -10_000;
    public static final int MAX_SERENITY = 10_000;
    /** À ce point, la dragodinde ne fait plus rien : ni objet d'élevage, ni cavalier. */
    public static final int MAX_TIREDNESS = 240;

    /** Adulte et pleine d'énergie, quels que soient les maximums de sa race. */
    public static final MountGauges ADULT = new MountGauges(Integer.MAX_VALUE, Integer.MAX_VALUE, 0, 0, 0, 0,
            Instant.EPOCH);

    /** Entre ces bornes, son humeur est assez équilibrée pour qu'elle boive à l'abreuvoir. */
    private static final int BALANCED_SERENITY = 2_000;
    /** Une femelle s'apaise un peu à chaque usage d'un objet ; un mâle s'énerve d'autant. */
    private static final int SERENITY_DRIFT = 2;
    private static final Duration ONE_POINT_OF_REST = Duration.ofMinutes(6);

    public MountGauges {
        Objects.requireNonNull(tiredSince, "tiredSince");
        energy = Math.max(0, energy);
        maturity = Math.max(0, maturity);
        stamina = Math.clamp(stamina, 0, MAX_STAMINA);
        love = Math.clamp(love, 0, MAX_LOVE);
        serenity = Math.clamp(serenity, MIN_SERENITY, MAX_SERENITY);
        tiredness = Math.clamp(tiredness, 0, MAX_TIREDNESS);
        if (tiredness == 0) {
            tiredSince = Instant.EPOCH;
        }
    }

    MountGauges within(int maxEnergy, int maxMaturity) {
        return energy <= maxEnergy && maturity <= maxMaturity ? this
                : new MountGauges(Math.min(energy, maxEnergy), Math.min(maturity, maxMaturity), stamina, love,
                serenity, tiredness, tiredSince);
    }

    public MountGauges withEnergy(int newEnergy) {
        return new MountGauges(newEnergy, maturity, stamina, love, serenity, tiredness, tiredSince);
    }

    public MountGauges withMaturity(int newMaturity) {
        return new MountGauges(energy, newMaturity, stamina, love, serenity, tiredness, tiredSince);
    }

    public MountGauges withStamina(int newStamina) {
        return new MountGauges(energy, maturity, newStamina, love, serenity, tiredness, tiredSince);
    }

    public MountGauges withLove(int newLove) {
        return new MountGauges(energy, maturity, stamina, newLove, serenity, tiredness, tiredSince);
    }

    public MountGauges withSerenity(int newSerenity) {
        return new MountGauges(energy, maturity, stamina, love, newSerenity, tiredness, tiredSince);
    }

    public MountGauges withTiredness(int newTiredness, Instant now) {
        return new MountGauges(energy, maturity, stamina, love, serenity, newTiredness, now);
    }

    /** Les mêmes jauges à cet instant, après le repos pris depuis la dernière fatigue. */
    public MountGauges restedAt(Instant now) {
        if (tiredness == 0 || !now.isAfter(tiredSince)) {
            return this;
        }
        long points = Duration.between(tiredSince, now).dividedBy(ONE_POINT_OF_REST);
        if (points == 0) {
            return this;
        }
        return withTiredness((int) Math.max(0, tiredness - points),
                tiredSince.plus(ONE_POINT_OF_REST.multipliedBy(points)));
    }

    MountGauges afterMating(int cost) {
        return withLove(love - cost).withStamina(stamina - cost);
    }

    /** Un petit qui vient de naître, affamé et d'humeur quelconque. */
    public static MountGauges newborn(int serenity) {
        return new MountGauges(0, 0, 0, 0, serenity, 0, Instant.EPOCH);
    }

    public boolean exhausted() {
        return tiredness >= MAX_TIREDNESS;
    }

    /** Vrai si, dans son humeur du moment, elle tire quelque chose de cet objet. */
    boolean enjoys(BreedingItemKind kind, int maxEnergy, int maxMaturity) {
        if (exhausted()) {
            return false;
        }
        return switch (kind) {
            case SLAPPER -> serenity > MIN_SERENITY;
            case STROKER -> serenity < MAX_SERENITY;
            case LIGHTNING_THROWER -> serenity <= 0 && stamina < MAX_STAMINA;
            case DRAGOBUTT -> serenity >= 0 && love < MAX_LOVE;
            case DRINKING_TROUGH -> Math.abs(serenity) <= BALANCED_SERENITY && maturity < maxMaturity;
            case MANGER -> energy < maxEnergy;
        };
    }

    /**
     * Après un usage de cet objet. Se nourrir ne la fatigue pas.
     *
     * @param itemGain points qu'elle en tire quand elle est reposée
     */
    MountGauges using(BreedingItem item, int itemGain, boolean female, Instant now) {
        int gain = (int) Math.round(itemGain * eagerness());
        MountGauges trained = switch (item.kind()) {
            case SLAPPER -> withSerenity(serenity - gain);
            case STROKER -> withSerenity(serenity + gain);
            case LIGHTNING_THROWER -> withStamina(stamina + gain);
            case DRAGOBUTT -> withLove(love + gain);
            case DRINKING_TROUGH -> withMaturity(maturity + gain);
            case MANGER -> withEnergy(energy + gain);
        };
        MountGauges drifted = trained.withSerenity(trained.serenity + (female ? SERENITY_DRIFT : -SERENITY_DRIFT));
        return item.kind() == BreedingItemKind.MANGER ? drifted
                : drifted.withTiredness(tiredness + 1, tiredness == 0 ? now : tiredSince);
    }

    /** Fatiguée, une dragodinde apprend de plus en plus vite, jusqu'à l'épuisement. */
    private double eagerness() {
        if (tiredness <= 160) {
            return 1;
        } else if (tiredness <= 170) {
            return 1.15;
        } else if (tiredness <= 180) {
            return 1.3;
        } else if (tiredness <= 200) {
            return 1.5;
        } else if (tiredness <= 210) {
            return 1.8;
        } else if (tiredness <= 220) {
            return 2.1;
        } else if (tiredness <= 230) {
            return 2.5;
        }
        return 3;
    }
}
