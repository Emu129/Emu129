package fr.emu129.domain.npc;

import java.util.List;
import java.util.Objects;

/**
 * Question posée par un PNJ. Le texte est dans le fichier lang « dialog » du client : le serveur n'envoie
 * que les numéros, et les valeurs à insérer dans le texte.
 *
 * @param parameters valeurs à insérer, dans l'ordre
 * @param answers    réponses proposées au joueur
 */
public record NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers) {

    public NpcQuestion {
        parameters = List.copyOf(parameters);
        answers = List.copyOf(answers);
    }

    public List<String> parametersFor(String playerName) {
        Objects.requireNonNull(playerName, "playerName");
        return parameters.stream()
                .map(parameter -> switch (parameter) {
                    case PLAYER_NAME -> playerName;
                    case BANK_COST -> "0";
                })
                .toList();
    }
}
