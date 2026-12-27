package fr.emu129.domain.guild;

import java.util.random.RandomGenerator;

/**
 * Le nom d'un percepteur : deux numéros du fichier lang « names » du client.
 *
 * @param first son prénom (« Ael »)
 * @param last  son nom (« Do'Anister »)
 */
public record TaxCollectorName(int first, int last) {

    /** Les suivants sont encore des ébauches dans le fichier du client. */
    private static final int FIRST_NAMES = 129;
    private static final int LAST_NAMES = 227;
    /** Le seul numéro sans prénom parmi les premiers. */
    private static final int MISSING_FIRST_NAME = 114;

    /** « prénom,nom » en base 36, comme le client l'attend partout où il nomme un percepteur. */
    public String encoded() {
        return Integer.toString(first, Character.MAX_RADIX) + ',' + Integer.toString(last, Character.MAX_RADIX);
    }

    public static TaxCollectorName draw(RandomGenerator random) {
        int first = 1 + random.nextInt(FIRST_NAMES);
        return new TaxCollectorName(first == MISSING_FIRST_NAME ? 1 : first, 1 + random.nextInt(LAST_NAMES));
    }
}
