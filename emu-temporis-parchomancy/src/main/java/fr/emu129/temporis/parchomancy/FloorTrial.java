package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/** L'épreuve d'un étage de la Tour des défis : ce qu'il faut réussir pour qu'il soit vaincu. */
sealed interface FloorTrial permits FloorTrial.Fight, FloorTrial.Offering, FloorTrial.Collection, FloorWalk {

    /** Première des dix places d'objectif de l'étage, que sa quête demande de remplir. */
    List<QuestObjective> objectives(int firstObjective);

    /** Ajoute ce qui suit la réponse {@code accept}, celle du joueur qui relève le défi. */
    void install(PluginWorld world, Steps steps, TowerDoors doors);

    /** Ce que propose le gardien, quand ce n'est pas seulement de relever le défi. */
    default List<Integer> choices(Steps steps, TowerDoors doors) {
        return List.of(steps.accept(), steps.leave());
    }

    /** Ce que le gardien compte devant le joueur, à insérer dans ce qu'il dit. */
    default List<String> counted(int floor, TowerDoors doors) {
        return List.of();
    }

    /** Vrai si le gardien dit ses mots à lui, sans annoncer l'étage. */
    default boolean speaksForItself() {
        return false;
    }

    /** Ce que dit le joueur pour relever le défi. */
    String acceptance();

    /** Ce que le journal de quêtes demande. */
    String task();

    /** Les textes des dialogues que l'épreuve ajoute, au format de ceux du jeu. */
    String dialogTexts(int floor);

    /** Le monstre qui représente l'épreuve, si elle en a un. */
    default OptionalInt champion() {
        return OptionalInt.empty();
    }

    /** Les textes de ses objectifs, au format de ceux du jeu. */
    default String objectiveTexts(int firstObjective) {
        return "Q.o[%d] = {p: [\"%s\"], t: %d};%n".formatted(firstObjective, task(), ObjectiveType.FREE_TEXT.code());
    }

    /**
     * Où s'insère l'épreuve dans les dialogues de l'étage.
     *
     * @param quest     quête de l'étage
     * @param challenge ce que dit d'abord le gardien
     * @param accept    réponse du joueur qui relève le défi
     * @param objective ce qui, une fois rempli, finit l'étage
     * @param defeated  ce que dit le gardien d'un étage fini
     * @param leave     réponse du joueur qui préfère remonter
     */
    record Steps(int floor, int quest, int challenge, int accept, int objective, int defeated, int leave) {

        /** Le défi commence : l'étage entre dans le journal du joueur. */
        AnswerAction begin() {
            return new AnswerAction.StartQuest(quest);
        }

        List<AnswerAction> success() {
            return List.of(new AnswerAction.CompleteObjective(objective), new AnswerAction.AskQuestion(defeated));
        }
    }

    static FloorTrial of(Map<String, String> row) {
        if (row.get("kind").equals("crossing")) {
            return FloorCrossing.of(row.get("floor"));
        }
        if (row.get("kind").equals("spelling")) {
            return FloorSpelling.of(row.get("floor"));
        }
        if (row.get("kind").equals("collection")) {
            int[] wanted = TowerFloor.pairs(row.get("offering")).findFirst().orElseThrow();
            return new Collection(wanted[0], wanted[1]);
        }
        if (!row.get("offering").isEmpty()) {
            List<int[]> offered = TowerFloor.pairs(row.get("offering")).toList();
            return new Offering(offered.stream().filter(pair -> pair[0] == Offering.KAMAS).mapToLong(pair -> pair[1]).sum(),
                    offered.stream().filter(pair -> pair[0] != Offering.KAMAS)
                            .map(pair -> new DialogPassage.RequiredItem(pair[0], pair[1], true)).toList());
        }
        return new Fight(FloorScene.monsters(row.get("monsters")), FloorScene.of(row.get("floor")),
                stand(row.get("floor")));
    }

    /** La cellule où se tiennent les champions de cet étage ; vide s'ils n'attendent pas dans la salle. */
    private static OptionalInt stand(String floor) {
        return SeasonTable.read(FloorTrial.class, "tower_groups.csv").stream().filter(row -> row.get("floor").equals(floor))
                .mapToInt(row -> Integer.parseInt(row.get("cell"))).findFirst();
    }

    /**
     * Vaincre tous ces monstres dans un même combat, qui ne rapporte ni expérience ni kamas, comme dans les vidéos.
     *
     * @param scene le souvenir où il se joue ; vide s'il a lieu dans la salle
     * @param stand où ils attendent qu'on les attaque ; vide si le combat se lance auprès de Kirdor
     */
    record Fight(List<SummonedMonster> monsters, Optional<FloorScene> scene, OptionalInt stand) implements FloorTrial {

        public Fight {
            monsters = List.copyOf(monsters);
            if (monsters.isEmpty()) {
                throw new IllegalArgumentException("A floor needs a trial");
            }
        }

        @Override
        public OptionalInt champion() {
            return OptionalInt.of(monsters.getFirst().monsterId());
        }

        @Override
        public List<QuestObjective> objectives(int firstObjective) {
            List<Map.Entry<Integer, Long>> counted = List.copyOf(monsters.stream().collect(Collectors.groupingBy(
                    SummonedMonster::monsterId, LinkedHashMap::new, Collectors.counting())).entrySet());
            return IntStream.range(0, counted.size()).mapToObj(kind -> QuestObjective.defeat(firstObjective + kind,
                    counted.get(kind).getKey(), counted.get(kind).getValue().intValue())).toList();
        }

        @Override
        public void install(PluginWorld world, Steps steps, TowerDoors doors) {
            if (stand.isEmpty()) {
                world.addAnswer(new NpcAnswer(steps.accept(), List.of(steps.begin(), start(steps.floor()))));
            }
        }

        @Override
        public List<Integer> choices(Steps steps, TowerDoors doors) {
            return stand.isPresent() ? List.of(steps.leave()) : FloorTrial.super.choices(steps, doors);
        }

        AnswerAction start(int floor) {
            return new AnswerAction.StartFight(fight(floor));
        }

        ArrangedFight fight(int floor) {
            return new ArrangedFight(monsters, scene.map(FloorScene::allies).orElse(List.of()),
                    scene.map(found -> found.leadingBackTo(TowerRoom.ofFloor(floor).entrance())), false);
        }

        @Override
        public String acceptance() {
            return stand.isPresent() ? "" : "Je relève le défi !";
        }

        @Override
        public String task() {
            return "Vaincre les champions de l'étage.";
        }

        @Override
        public String dialogTexts(int floor) {
            return "";
        }

        @Override
        public String objectiveTexts(int firstObjective) {
            return objectives(firstObjective).stream().map(objective -> "Q.o[%d] = {p: [%d, %d], t: %d};%n".formatted(
                    objective.id(), objective.monsterId(), objective.quantity(),
                    ObjectiveType.DEFEAT_IN_ONE_FIGHT.code())).collect(Collectors.joining());
        }
    }

    /** Apporter ces kamas et ces objets, que le gardien décrit sans les nommer. */
    record Offering(long kamas, List<DialogPassage.RequiredItem> items) implements FloorTrial {

        /** À la place d'un objet, dans la table : des kamas. */
        private static final int KAMAS = 0;
        private static final int REFUSED = 206100;

        @Override
        public List<QuestObjective> objectives(int firstObjective) {
            return List.of(freeText(firstObjective));
        }

        @Override
        public void install(PluginWorld world, Steps steps, TowerDoors doors) {
            List<AnswerAction> given = new ArrayList<>();
            given.add(steps.begin());
            given.add(new AnswerAction.Pay(kamas, items, OptionalInt.empty(), OptionalInt.of(REFUSED + steps.floor())));
            given.addAll(steps.success());
            world.addAnswer(new NpcAnswer(steps.accept(), given));
            world.addQuestion(new NpcQuestion(REFUSED + steps.floor(), List.of(), List.of(steps.leave())));
        }

        @Override
        public String acceptance() {
            return "J'ai tout ce qu'il faut, tiens.";
        }

        @Override
        public String task() {
            return "Deviner ce que veut le gardien, et le lui apporter.";
        }

        @Override
        public String dialogTexts(int floor) {
            return ("D.q[%d] = \"Non, non, ce n'est pas ça, ou il n'y a pas le compte. Garde tes affaires, et reviens quand tu "
                    + "auras tout.\";%n").formatted(REFUSED + floor);
        }
    }

    /**
     * Apporter des objets, tous joueurs confondus, jusqu'à ce que le gardien ait son compte. L'étage est alors gagné pour
     * tous.
     */
    record Collection(int item, int usualGoal) implements FloorTrial {

        private static final List<Integer> GIFTS = List.of(10, 100, 1000);
        /** Dix numéros par étage : ses dons, puis le refus de celui qui n'a pas assez. */
        private static final int FIRST = 206400;
        private static final int MISSING = 5;

        @Override
        public List<QuestObjective> objectives(int firstObjective) {
            return List.of(freeText(firstObjective));
        }

        @Override
        public void install(PluginWorld world, Steps steps, TowerDoors doors) {
            for (int rank = 0; rank < GIFTS.size(); rank++) {
                int quantity = GIFTS.get(rank);
                world.addAnswer(new NpcAnswer(first(steps.floor()) + rank, List.of(steps.begin(),
                        new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(item, quantity, true)),
                                OptionalInt.empty(), OptionalInt.of(first(steps.floor()) + MISSING)),
                        new AnswerAction.Custom(giver -> doors.collect(steps.floor(), quantity)),
                        new AnswerAction.AskQuestion(steps.challenge()))));
            }
            world.addQuestion(new NpcQuestion(first(steps.floor()) + MISSING, List.of(), List.of(steps.leave())));
            List<AnswerAction> won = new ArrayList<>(List.of(steps.begin()));
            won.addAll(steps.success());
            world.addAnswer(new NpcAnswer(steps.accept(), won));
        }

        private static int first(int floor) {
            return FIRST + floor * 10;
        }

        @Override
        public List<Integer> choices(Steps steps, TowerDoors doors) {
            if (doors.collectedFor(steps.floor()) >= doors.goalOf(steps.floor(), usualGoal)) {
                return List.of(steps.accept(), steps.leave());
            }
            return Stream.concat(IntStream.range(0, GIFTS.size()).mapToObj(rank -> first(steps.floor()) + rank),
                    Stream.of(steps.leave()))
                    .toList();
        }

        @Override
        public List<String> counted(int floor, TowerDoors doors) {
            return List.of(String.valueOf(doors.goalOf(floor, usualGoal)), String.valueOf(doors.collectedFor(floor)));
        }

        @Override
        public boolean speaksForItself() {
            return true;
        }

        @Override
        public String acceptance() {
            return "Le compte y est !";
        }

        @Override
        public String task() {
            return "Réunir, avec tous les joueurs du serveur, ce que réclame Kirdor.";
        }

        @Override
        public String dialogTexts(int floor) {
            StringBuilder texts = new StringBuilder("D.q[%d] = \"Mais vous n'en avez pas autant sur vous !\";%n"
                    .formatted(first(floor) + MISSING));
            for (int rank = 0; rank < GIFTS.size(); rank++) {
                texts.append("D.a[%d] = \"En donner %d.\";%n".formatted(first(floor) + rank, GIFTS.get(rank)));
            }
            return texts.toString();
        }
    }

    static QuestObjective freeText(int id) {
        return new QuestObjective(id, ObjectiveType.FREE_TEXT, 0, 0, 0, 1);
    }
}
