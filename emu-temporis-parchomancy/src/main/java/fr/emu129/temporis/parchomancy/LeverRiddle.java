package fr.emu129.temporis.parchomancy;

import java.time.Clock;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Le sort que personne n'est censé connaître. Un Bouftou vaincu avec les gants de l'apprenti alchimiste laisse un parchemin, qui
 * mène à une tombe ; elle s'ouvre à minuit, 6 h et midi sur un grimoire de dix énigmes. Chacune dit quel levier de la tour
 * actionner, et comment. Le dernier ouvre la trappe du hall, au-dessus de la salle où le sort attend.
 */
final class LeverRiddle {

    static final int PARCHMENT = 20576;
    static final int GRIMOIRE = 20577;
    static final int QUEST = 20710;
    /** La cellule du levier, au mur de chaque étage. */
    static final int LEVER = 176;
    static final TowerRoom SECRET_ROOM = new TowerRoom(20554);
    /** Les cellules de la tombe, au cimetière de Bonta. */
    static final List<MapPosition> TOMB = Stream.of(212, 183, 197, 198).map(cell -> new MapPosition(4853, cell)).toList();
    static final MapPosition PEDESTAL = new MapPosition(SECRET_ROOM.mapId(), 282);
    static final Set<Integer> OPENING_HOURS = Set.of(0, 6, 12);

    private static final int OBJECTIVES = 205190;
    private static final int APPRENTICE_GLOVES = 8542;
    private static final List<Integer> BOUFTOUS = List.of(36, 101);
    /** Le bord de la trappe du hall. */
    private static final Set<Integer> BESIDE_THE_TRAPDOOR = Set.of(107, 108);
    private static final int BELOW_THE_LADDER = 358;
    private static final int LADDER = 344;
    private static final MapPosition BACK_IN_THE_HALL = new MapPosition(TowerRoom.HALL.mapId(), 137);
    private static final int ALWAYS = 100;

    private final List<Lever> levers;

    private LeverRiddle(List<Lever> levers) {
        this.levers = List.copyOf(levers);
    }

    static LeverRiddle read() {
        List<Map<String, String>> rows = SeasonTable.read(LeverRiddle.class, "tower_levers.csv");
        return new LeverRiddle(IntStream.range(0, rows.size()).mapToObj(rank -> new Lever(OBJECTIVES + rank,
                Integer.parseInt(rows.get(rank).get("floor")),
                Rule.of(rows.get(rank).get("rule"), rows.get(rank).get("value")))).toList());
    }

    /** Un Bouftou laisse le parchemin à qui le bat les gants aux mains. */
    void drop(PluginMonsters monsters, PluginPlayers players) {
        DropCondition condition = new DropCondition.Deserved(player -> seeks(player, players)
                && players.equipped(player).containsValue(APPRENTICE_GLOVES));
        BOUFTOUS.forEach(monster -> monsters.addDrop(monster,
                new MonsterLoot.Drop(PARCHMENT, ALWAYS, 0, 0, condition, Set.of())));
    }

    private static boolean seeks(CharacterId player, PluginPlayers players) {
        return players.carried(player, PARCHMENT) == 0 && !players.startedQuests(player).contains(QUEST);
    }

    /** @param knowsTheSpell vrai pour qui a déjà appris le sort caché */
    void install(PluginWorld world, PluginPlayers players, Clock clock, int floors, Predicate<CharacterId> knowsTheSpell) {
        world.addQuest(quest());
        TOMB.forEach(cell -> world.watchTouch(cell, player -> dig(player, players, LocalTime.now(clock))));
        IntStream.rangeClosed(1, floors).forEach(floor -> world.watchTouch(
                new MapPosition(TowerRoom.ofFloor(floor).mapId(), LEVER),
                player -> pull(player, floor, players, LocalTime.now(clock))));
        world.addExit(new Teleporter(new MapPosition(SECRET_ROOM.mapId(), LADDER), BACK_IN_THE_HALL));
        world.watchTouch(PEDESTAL, player -> reveal(player, players, knowsTheSpell));
    }

    /** Dans le hall, la trappe s'ouvre à qui a résolu les dix énigmes ; les autres pas gardent leur sens. */
    static StepWatcher trapdoor(PluginPlayers players, StepWatcher otherSteps) {
        return (player, cells) -> BESIDE_THE_TRAPDOOR.contains(cells.getLast())
                && players.finishedQuests(player).contains(QUEST)
                ? Optional.of(new MapPosition(SECRET_ROOM.mapId(), BELOW_THE_LADDER)) : otherSteps.walked(player, cells);
    }

    private static void dig(CharacterId player, PluginPlayers players, LocalTime now) {
        if (players.startedQuests(player).contains(QUEST)) {
            if (players.carried(player, GRIMOIRE) == 0 && !players.finishedQuests(player).contains(QUEST)) {
                players.give(player, GRIMOIRE, 1);
            }
        } else if (players.carried(player, PARCHMENT) > 0) {
            if (OPENING_HOURS.contains(now.getHour())) {
                players.tell(player, "La dalle pivote. Un grimoire attendait dessous, bien au sec.");
                players.take(player, PARCHMENT, 1);
                players.give(player, GRIMOIRE, 1);
                players.startQuest(player, QUEST);
            } else {
                players.tell(player, "La dalle porte la même écriture que ton parchemin. Mais ce n'est pas l'heure : "
                        + "elle ne bouge pas.");
            }
        }
    }

    private void pull(CharacterId player, int floor, PluginPlayers players, LocalTime now) {
        Optional<Lever> next = levers.stream()
                .filter(lever -> !players.meets(player, ItemConditions.parse("Qo=" + lever.objective()))).findFirst();
        boolean searching = players.startedQuests(player).contains(QUEST) && !players.finishedQuests(player).contains(QUEST);
        if (searching && next.filter(lever -> lever.floor() == floor && lever.rule().isMet(player, players, now))
                .isPresent()) {
            players.tell(player, "*Click* Le levier s'est enclenché...");
            players.completeObjective(player, next.orElseThrow().objective());
            if (next.orElseThrow().equals(levers.getLast())) {
                players.tell(player, "Tout en haut, dans le hall, une trappe grince.");
            }
        } else {
            players.tell(player, "Le levier ne bouge pas.");
        }
    }

    private static void reveal(CharacterId player, PluginPlayers players, Predicate<CharacterId> knowsTheSpell) {
        if (!knowsTheSpell.test(player) && players.carried(player, SpellScrolls.HIDDEN_SCROLL) == 0) {
            players.tell(player, "La lumière du socle prend la forme d'une page.");
            players.give(player, SpellScrolls.HIDDEN_SCROLL, 1);
        }
    }

    private Quest quest() {
        return new Quest(QUEST, List.of(new QuestStep(OBJECTIVES,
                levers.stream().map(lever -> FloorTrial.freeText(lever.objective())).toList(),
                new QuestReward(0, 0, List.of(), List.of()))));
    }

    String questTexts() {
        return """
                Q.q[%d] = "Le sort dont il ne faut pas parler";
                Q.s[%d] = {r: null, d: "Un grimoire, dix énigmes, dix leviers. Ils se suivent, \
                et le grimoire ne se trompe jamais d'ordre.", n: "Les dix leviers"};
                """.formatted(QUEST, OBJECTIVES)
                + IntStream.range(0, levers.size()).mapToObj(rank -> "Q.o[%d] = {p: [\"Résoudre l'énigme %d du grimoire.\"], "
                .formatted(levers.get(rank).objective(), rank + 1) + "t: %d};%n".formatted(ObjectiveType.FREE_TEXT.code()))
                .collect(Collectors.joining());
    }

    /** @param floor l'étage de son levier */
    private record Lever(int objective, int floor, Rule rule) {
    }

    /** Ce qu'il faut pour que le levier s'enclenche. */
    @FunctionalInterface
    private interface Rule {

        boolean isMet(CharacterId player, PluginPlayers players, LocalTime now);

        static Rule of(String name, String value) {
            return switch (name) {
                case "outfit" -> (player, players, now) -> players.equipped(player).values().containsAll(numbers(value));
                case "only" -> (player, players, now) -> Set.copyOf(players.equipped(player).values()).equals(numbers(value));
                case "only_slot" -> (player, players, now) ->
                        players.equipped(player).keySet().equals(Set.of(EquipmentSlot.valueOf(value)));
                case "condition" -> (player, players, now) -> players.meets(player, ItemConditions.parse(value));
                case "minutes" -> (player, players, now) -> numbers(value).contains(now.getMinute());
                default -> throw new IllegalArgumentException("Unknown lever rule: " + name);
            };
        }

        private static Set<Integer> numbers(String written) {
            return Arrays.stream(written.split(",")).map(Integer::valueOf).collect(Collectors.toUnmodifiableSet());
        }
    }
}
