package fr.emu129.domain.bot;

import java.util.List;
import java.util.Objects;

/** De quoi parlent les bots, et ce qu'ils en disent tant que personne n'a réécrit leurs phrases. */
public enum BotTopic {

    /** À voix haute, sur la carte. */
    MAP("Sur la carte", List.of("Salut !", "Bonjour tout le monde", "Yop", "Re", "Il fait bon à {zone} aujourd'hui",
            "Encore un combat et je fais une pause", "Quelqu'un sait où il y a du monde ?", "Vous êtes quel niveau ?",
            "Niveau {level}, ça avance doucement", "Bon courage à tous", "Je vais vider mon sac, à plus",
            "J'adore cette musique", "Je me perds toujours par ici", "Pfiou, quelle journée", "Bon jeu à vous !",
            "Quelqu'un a vu un zaap dans le coin ?")),
    /** Sur le canal commerce : des lots qu'ils ont vraiment en vente. */
    TRADE("Commerce", List.of("{item} en vente à l'hôtel de vente, {price} kamas", "Je vends {item} à l'hdv, {price} k",
            "Mis en vente à l'hdv : {item} à {price} kamas", "Si quelqu'un cherche {item}, j'en ai un lot à l'hdv")),
    /** Sur le canal recrutement. */
    RECRUITMENT("Recrutement", List.of("Je combats du côté de {zone}, niveau {level}, vous pouvez rejoindre mes combats",
            "Des gens qui se battent vers {zone} ?", "Niveau {level} à {zone}, rejoignez si vous voulez",
            "Il y a du monde à {zone} ce soir ?")),
    /** Leur unique réponse à un joueur qui leur écrit. */
    REPLY("Réponse à un message privé", List.of("Désolé, je suis occupé", "Pas trop le temps là, désolé",
            "Salut ! Je file, bon jeu", "Pas maintenant, bon jeu à toi")),
    /** À voix haute, quand ils rejoignent un joueur qui les a appelés. */
    ESCORT("En rejoignant un joueur qui les appelle", List.of("Me voilà !", "J'arrive !", "C'est parti !", "On y va ?",
            "Je te suis", "Niveau {level}, prêt à taper", "Je m'occupe du rôle {role}", "Ok je viens"));

    private final String label;
    private final List<String> usualPhrases;

    BotTopic(String label, List<String> usualPhrases) {
        this.label = Objects.requireNonNull(label, "label");
        this.usualPhrases = List.copyOf(usualPhrases);
    }

    public String label() {
        return label;
    }

    public List<String> usualPhrases() {
        return usualPhrases;
    }
}
