package fr.emu129.network.login;

import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Les clients admis à la connexion.
 *
 * <p>Jusqu'à la 1.2.0, le client s'annonce comme Dofus (« 1.29.1 »). Depuis, il donne notre version :
 * « Alaxar 1.2.0 », ou « Alaxar dev » quand il n'a pas été publié.
 *
 * @param base     version de Dofus annoncée par un client qui ne donne pas la nôtre
 * @param required plus ancienne version admise ; vide : toutes, y compris les clients d'avant la 1.2.0
 */
public record ClientVersionPolicy(String base, String required) {

    private static final String PREFIX = "Alaxar ";
    private static final Pattern PUBLISHED = Pattern.compile("\\d{1,4}\\.\\d{1,4}\\.\\d{1,4}");

    public ClientVersionPolicy {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(required, "required");
        if (!required.isEmpty() && !PUBLISHED.matcher(required).matches()) {
            throw new IllegalArgumentException("Required client version is not x.y.z: " + required);
        }
    }

    public boolean accepts(String announced) {
        if (!announced.startsWith(PREFIX)) {
            return required.isEmpty() && base.equals(announced);
        }
        String version = announced.substring(PREFIX.length());
        // Un client compilé à la main n'a pas de numéro : c'est à celui qui le lance de le tenir à jour.
        return required.isEmpty() || !PUBLISHED.matcher(version).matches()
                || Arrays.compare(numbers(version), numbers(required)) >= 0;
    }

    /** La version à demander à un client refusé. */
    public String expected() {
        return required.isEmpty() ? base : required;
    }

    private static int[] numbers(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }
}
