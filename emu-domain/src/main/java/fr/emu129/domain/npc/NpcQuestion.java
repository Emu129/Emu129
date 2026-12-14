package fr.emu129.domain.npc;

import java.util.List;
import java.util.Objects;

/**
 * Question posée par un PNJ. Le texte est dans le fichier lang « dialog » du client : le serveur n'envoie
 * que les numéros, et les paramètres à insérer dans le texte.
 *
 * @param parameters valeurs à insérer, par exemple « [name] » pour le nom du joueur
 * @param answers    réponses proposées au joueur
 */
public record NpcQuestion(int id, List<String> parameters, List<Integer> answers) {

    public NpcQuestion {
        parameters = List.copyOf(parameters);
        answers = List.copyOf(answers);
    }

    /** Remplace les paramètres connus ; les autres sont envoyés tels quels. */
    public List<String> parametersFor(String playerName) {
        Objects.requireNonNull(playerName, "playerName");
        return parameters.stream()
                .map(parameter -> switch (parameter) {
                    case "[name]" -> playerName;
                    case "[bankCost]" -> "0";
                    default -> parameter;
                })
                .toList();
    }
}
