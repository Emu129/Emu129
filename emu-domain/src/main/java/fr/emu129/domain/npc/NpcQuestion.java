package fr.emu129.domain.npc;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.Stream;

import fr.emu129.domain.item.ItemConditions;

/**
 * Question posée par un PNJ. Le texte est dans le fichier lang « dialog » du client : le serveur n'envoie
 * que les numéros, et les valeurs à insérer dans le texte.
 *
 * @param parameters valeurs à insérer, dans l'ordre
 * @param answers    réponses proposées au joueur
 * @param conditions ce qu'il faut remplir pour se voir proposer une réponse, par réponse ; absente, elle s'adresse à tous
 * @param redirects  questions posées à la place de celle-ci, la première dont le joueur remplit les conditions
 * @param emotes     attitudes que le PNJ apprend au joueur en disant ce texte
 * @param values     valeurs toujours les mêmes, insérées après les paramètres : un prix que le serveur choisit
 */
public record NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers,
                          Map<Integer, ItemConditions> conditions, List<Redirect> redirects,
                          List<Integer> emotes, List<String> values) {

    public NpcQuestion {
        parameters = List.copyOf(parameters);
        answers = List.copyOf(answers);
        conditions = Map.copyOf(conditions);
        redirects = List.copyOf(redirects);
        emotes = List.copyOf(emotes);
        values = List.copyOf(values);
    }

    /** Question sans valeur propre à ce serveur. */
    public NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers,
                       Map<Integer, ItemConditions> conditions, List<Redirect> redirects, List<Integer> emotes) {
        this(id, parameters, answers, conditions, redirects, emotes, List.of());
    }

    /** Question qui n'apprend aucune attitude. */
    public NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers,
                       Map<Integer, ItemConditions> conditions, List<Redirect> redirects) {
        this(id, parameters, answers, conditions, redirects, List.of());
    }

    /** Question posée telle quelle à tous. */
    public NpcQuestion(int id, List<DialogParameter> parameters, List<Integer> answers) {
        this(id, parameters, answers, Map.of(), List.of());
    }

    /**
     * @param questionId question posée à qui remplit ces conditions
     * @param hour       heure du serveur (0 à 23) pendant laquelle elle est posée ; vide pour toute la journée
     */
    public record Redirect(ItemConditions conditions, int questionId, OptionalInt hour) {
        public Redirect {
            Objects.requireNonNull(conditions, "conditions");
            Objects.requireNonNull(hour, "hour");
        }

        public Redirect(ItemConditions conditions, int questionId) {
            this(conditions, questionId, OptionalInt.empty());
        }

        public boolean isOpenAt(int currentHour) {
            return hour.isEmpty() || hour.getAsInt() == currentHour;
        }
    }

    public ItemConditions conditionsOf(int answerId) {
        return conditions.getOrDefault(answerId, ItemConditions.NONE);
    }

    /**
     * @param playerName nom du personnage qui parle au PNJ
     * @param bankCost   prix d'une consultation de son coffre en banque
     * @param jackpot    kamas de la cagnotte qu'il peut gagner
     * @param minutes    minutes avant le retour du monstre dont parle la question
     */
    public List<String> parametersFor(String playerName, long bankCost, long jackpot, long minutes) {
        Objects.requireNonNull(playerName, "playerName");
        return Stream.concat(parameters.stream()
                .map(parameter -> switch (parameter) {
                    case PLAYER_NAME -> playerName;
                    case BANK_COST -> String.valueOf(bankCost);
                    case JACKPOT -> String.valueOf(jackpot);
                    case DARK_VLAD_RETURN -> String.valueOf(minutes);
                }), values.stream()).toList();
    }

    public boolean mentionsBankCost() {
        return parameters.contains(DialogParameter.BANK_COST);
    }

    public boolean mentionsDarkVlad() {
        return parameters.contains(DialogParameter.DARK_VLAD_RETURN);
    }

    public boolean mentionsJackpot() {
        return parameters.contains(DialogParameter.JACKPOT);
    }
}
