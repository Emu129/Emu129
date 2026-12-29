package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.PetFood;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.plugin.api.PluginWorld;

/**
 * Le familier de la saison. Le jeu en a le nom, le dessin et le clic droit, mais aucun effet. Il donne 1 PA, n'a jamais
 * faim, grandit d'un point par pâtée d'Ellie Nyage, et les rend toutes quand on l'utilise.
 */
final class Parchouette {

    static final int ITEM = 13068;
    /** La quête qui offre la première, une seule fois par personnage. */
    static final int QUEST = 20502;
    private static final int STEP = 205011;
    private static final int PET_TYPE = 18;
    private static final int ACTION_POINTS = 111;
    /** Total des bonus, en points de poids : celui des familiers du jeu. Inventé. */
    private static final int POWER = 80;
    /** Effet, pâtée. */
    private static final List<PetFood> FOODS = List.of(eats(118, 20515), eats(126, 20516), eats(123, 20517),
            eats(119, 20518), eats(125, 20519), eats(124, 20520));

    private Parchouette() {
    }

    private static PetFood eats(int effect, int food) {
        return new PetFood(effect, PetFood.Kind.ITEM, food, 1);
    }

    static void install(PluginWorld world) {
        world.addItem(new ItemTemplate(ITEM, "Parchouette", PET_TYPE, ItemSuperType.PET, 1, 1, 0,
                List.of(ItemEffect.fixed(ACTION_POINTS, 1)))
                .raisedWith(new PetDiet(POWER, Optional.empty(), OptionalInt.empty(), FOODS)),
                List.of(new UseAction.GiveBackMeals()));
        world.addQuest(new Quest(QUEST, List.of(new QuestStep(STEP,
                List.of(new QuestObjective(STEP, ObjectiveType.FREE_TEXT, 0, 0, 0, 1)),
                new QuestReward(0, 0, List.of(new QuestReward.Item(ITEM, 1)), List.of())))));
    }

    /** Adopter la première : la quête commence et finit aussitôt. */
    static List<AnswerAction> adopt() {
        return List.of(new AnswerAction.StartQuest(QUEST), new AnswerAction.CompleteObjective(STEP));
    }

    /** Le jeu la range parmi les objets d'apparat (« ce ») ; ici, c'est un familier comme un autre. */
    static String itemText() {
        String description = "Cette créature est extrêmement mignonne, il suffit de croiser son regard pour tomber sous son "
                + "charme. De plus, le parchemin qu'elle emmène partout avec elle comporte des informations "
                + "absolument essentielles pour tout aventurier qui se respecte. En somme, une créature très "
                + "chouette.";
        return "I.u[%d] = {n: \"Parchouette\", t: %d, d: \"%s\", ep: 1, g: 80, l: 1, wd: true, fm: true, w: 1, p: 1, u: true};%n"
                .formatted(ITEM, PET_TYPE, description);
    }

    static String questTexts() {
        return """
                Q.q[%d] = "Une chouette rencontre";
                Q.s[%d] = {r: [null, null, [[%d, 1]], null, null, null], d: "%s", n: "Adopter une Parchouette"};
                Q.o[%d] = {p: ["Parler à Ellie Nyage."], t: %d};
                """.formatted(QUEST, STEP, ITEM, "Ellie Nyage, à la Tour des défis, cherche un maître pour sa Parchouette.",
                STEP, ObjectiveType.FREE_TEXT.code());
    }
}
