package fr.emu129.domain.npc;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.item.ItemConditions;

/**
 * Question posée par un PNJ. Le texte est dans le fichier lang « dialog » du client : le serveur n'envoie
 * que les numéros, et les valeurs à insérer dans le texte.
 *
 * @param parameters valeurs à insérer, dans l'ordre
 * @param answers    réponses proposées au joueur
 * @param conditions ce qu'il faut remplir pour se voir proposer une réponse, par réponse ; absente, elle s'adresse à tous
 * @param redirects  questions posées à la place de celle-ci, la première dont le joueur remplit les conditions
 */
public record NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers,
                          Map<Integer, ItemConditions> conditions, List<Redirect> redirects) {

    public NpcQuestion {
        parameters = List.copyOf(parameters);
        answers = List.copyOf(answers);
        conditions = Map.copyOf(conditions);
        redirects = List.copyOf(redirects);
    }

    /** Question posée telle quelle à tous. */
    public NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers) {
        this(id, parameters, answers, Map.of(), List.of());
    }

    /** @param questionId question posée à qui remplit ces conditions */
    public record Redirect(ItemConditions conditions, int questionId) {
        public Redirect {
            Objects.requireNonNull(conditions, "conditions");
        }
    }

    public ItemConditions conditionsOf(int answerId) {
        return conditions.getOrDefault(answerId, ItemConditions.NONE);
    }

    /**
     * @param playerName nom du personnage qui parle au PNJ
     * @param bankCost   prix d'une consultation de son coffre en banque
     * @param jackpot    kamas de la cagnotte qu'il peut gagner
     */
    public List<String> parametersFor(String playerName, long bankCost, long jackpot) {
        Objects.requireNonNull(playerName, "playerName");
        return parameters.stream()
                .map(parameter -> switch (parameter) {
                    case PLAYER_NAME -> playerName;
                    case BANK_COST -> String.valueOf(bankCost);
                    case JACKPOT -> String.valueOf(jackpot);
                })
                .toList();
    }

    public boolean mentionsBankCost() {
        return parameters.contains(DialogParameter.BANK_COST);
    }

    public boolean mentionsJackpot() {
        return parameters.contains(DialogParameter.JACKPOT);
    }
}
