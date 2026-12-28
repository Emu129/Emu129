package fr.emu129.infrastructure.link;

import java.util.List;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterSummary;

/** Ce que partagent les deux bouts du lien entre le serveur de connexion et un serveur de jeu. */
final class GameLinkProtocol {

    /** Interface locale : le lien ne sort pas de la machine ou du conteneur. */
    static final String HOST = "127.0.0.1";
    static final String SECRET_HEADER = "X-Emu-Link-Secret";
    static final String STATUS = "/status";
    static final String ADMISSION = "admission";
    static final String CHARACTERS = "characters";
    static final String CONNECTION = "connection";

    private static final String ACCOUNTS = "/accounts/";

    private GameLinkProtocol() {
    }

    static String accountPath(long accountId, String resource) {
        return ACCOUNTS + accountId + '/' + resource;
    }

    /** Un personnage par ligne : classe, niveau, nom. */
    static String encode(List<CharacterSummary> characters) {
        return characters.stream()
                .map(character -> character.breedId() + " " + character.level() + ' ' + character.name())
                .collect(Collectors.joining("\n"));
    }

    static List<CharacterSummary> decode(String lines) {
        return lines.lines().map(line -> line.split(" ", 3))
                .map(parts -> new CharacterSummary(parts[2], Integer.parseInt(parts[0]), Integer.parseInt(parts[1])))
                .toList();
    }

    static String requireSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("The link between the login and game servers needs a secret");
        }
        return secret;
    }
}
