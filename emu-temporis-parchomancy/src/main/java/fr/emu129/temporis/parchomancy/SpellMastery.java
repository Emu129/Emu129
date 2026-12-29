package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * « Parchomancie, quand tu nous tiens » : Mord compte les sorts de parchomancie du joueur, palier après palier. Certains paliers
 * ouvrent un coffre de la salle des portails ; le palier suivant ne commence qu'une fois le coffre ouvert.
 */
final class SpellMastery {

    static final int QUEST = 20503;
    /** « Sortir son grimoire… », chez Mord. */
    static final String EVALUATE = "evaluate";
    private static final int STEP = 205021;
    private static final int OPENING = 205121;
    private static final int CHEST = 20512;
    private static final int CLOSED = 215001;
    private static final int UNLOCKED = 215011;
    private static final int EMPTY = 215021;
    private static final int OPEN = 215031;
    private static final int LEAVE = 215041;
    private static final int PARCHOTON = 20504;
    private static final int TEMPOTON = 20505;

    private final List<Tier> tiers;

    private SpellMastery(List<Tier> tiers) {
        this.tiers = tiers;
    }

    static SpellMastery read() {
        List<Map<String, String>> rows = SeasonTable.read(SpellMastery.class, "spell_mastery.csv");
        return new SpellMastery(IntStream.range(0, rows.size()).mapToObj(rank -> new Tier(rank, rows.get(rank))).toList());
    }

    void install(PluginWorld world) {
        world.addQuest(new Quest(QUEST, tiers.stream().map(Tier::step).toList()));
        world.addAnswer(new NpcAnswer(LEAVE, List.of(new AnswerAction.EndDialog())));
        chests().forEach(tier -> tier.placeChest(world));
    }

    /** Compte ses sorts et valide les paliers atteints. */
    AnswerAction evaluate(PluginPlayers players, ToIntFunction<CharacterId> knownSpells) {
        return new AnswerAction.Custom(player -> {
            players.startQuest(player, QUEST);
            int known = knownSpells.applyAsInt(player);
            for (Tier tier : tiers) {
                if (known >= tier.spells()) {
                    players.completeObjective(player, tier.mastery());
                }
            }
            players.tell(player, "Sorts de Parchomancie maîtrisés : %d. %s".formatted(known, tiers.stream()
                    .filter(tier -> known < tier.spells()).findFirst()
                    .map(tier -> "Mord vous attend quand vous en maîtriserez %d.".formatted(tier.spells()))
                    .orElse("Mord n'a plus rien à vous apprendre.")));
        });
    }

    private List<Tier> chests() {
        return tiers.stream().filter(Tier::hasChest).toList();
    }

    String npcTexts() {
        return chests().stream().map(tier -> "N.d[%d] = {n: \"Coffre %s\", a: [3]};%n".formatted(tier.npc(), tier.chest()))
                .collect(Collectors.joining());
    }

    String dialogTexts() {
        return chests().stream().map(tier -> """
                D.q[%d] = "Ce coffre ne s'ouvre qu'une fois, à qui maîtrise %d sorts de Parchomancie. Mord seul peut en juger.";
                D.q[%d] = "Le verrou a sauté. Quelque chose brille à l'intérieur.";
                D.q[%d] = "Le coffre est vide.";
                D.a[%d] = "Ouvrir le coffre.";
                """.formatted(tier.closed(), tier.spells(), tier.unlocked(), tier.empty(), tier.open()))
                .collect(Collectors.joining())
                + "D.a[%d] = \"S'éloigner.\";%n".formatted(LEAVE);
    }

    String questTexts() {
        return "Q.q[%d] = \"Parchomancie, quand tu nous tiens\";%n".formatted(QUEST)
                + tiers.stream().map(Tier::texts).collect(Collectors.joining());
    }

    /** Un palier : tant de sorts maîtrisés, des jetons, et parfois un coffre. */
    private record Tier(int rank, Map<String, String> row) {

        private int spells() {
            return Integer.parseInt(row.get("spells"));
        }

        private String chest() {
            return row.get("chest");
        }

        private boolean hasChest() {
            return !chest().isEmpty();
        }

        private int mastery() {
            return STEP + rank;
        }

        private int npc() {
            return CHEST + rank;
        }

        private int closed() {
            return CLOSED + rank;
        }

        private int unlocked() {
            return UNLOCKED + rank;
        }

        private int empty() {
            return EMPTY + rank;
        }

        private int open() {
            return OPEN + rank;
        }

        private List<QuestReward.Item> gifts() {
            List<QuestReward.Item> gifts = new ArrayList<>();
            int tokens = Integer.parseInt(row.get("tokens"));
            gifts.add(new QuestReward.Item(PARCHOTON, tokens));
            gifts.add(new QuestReward.Item(TEMPOTON, tokens));
            TowerFloor.pairs(row.get("gift")).map(pair -> new QuestReward.Item(pair[0], pair[1])).forEach(gifts::add);
            return gifts;
        }

        private QuestStep step() {
            List<QuestObjective> objectives = new ArrayList<>(List.of(FloorTrial.freeText(mastery())));
            if (hasChest()) {
                objectives.add(FloorTrial.freeText(OPENING + rank));
            }
            return new QuestStep(mastery(), objectives, new QuestReward(0, 0, gifts(), List.of()));
        }

        private void placeChest(PluginWorld world) {
            world.addNpc(TowerInhabitant.of(Map.of("id", String.valueOf(npc()), "name", "Coffre " + chest(),
                    "gfx", row.get("gfx"), "colors", "", "artwork", "",
                    "question", String.valueOf(closed()))));
            world.placeNpc(new NpcSpawn(npc(), new MapPosition(TowerRoom.PORTALS.mapId(), Integer.parseInt(row.get("cell"))),
                    Orientation.SOUTH_EAST));
            ItemConditions ready = ItemConditions.parse("Qo=" + mastery());
            world.addQuestion(new NpcQuestion(closed(), List.of(), List.of(LEAVE), Map.of(), List.of(
                    new NpcQuestion.Redirect(ready, unlocked()))));
            world.addQuestion(new NpcQuestion(unlocked(), List.of(), List.of(open(), LEAVE), Map.of(), List.of()));
            world.addQuestion(new NpcQuestion(empty(), List.of(), List.of(LEAVE), Map.of(), List.of()));
            world.addAnswer(new NpcAnswer(open(), List.of(new AnswerAction.CompleteObjective(OPENING + rank),
                    new AnswerAction.AskQuestion(empty()))));
        }

        private String texts() {
            String gifts = gifts().stream().map(gift -> "[%d, %d]".formatted(gift.templateId(), gift.quantity()))
                    .collect(Collectors.joining(", "));
            String text = """
                    Q.s[%d] = {r: [null, null, [%s], null, null, null], d: "Mord vous a chargé de récupérer ses parchemins de \
                    Parchomancie disséminés un peu partout dans le Monde des Douze.", n: "Parchomancie, quand tu nous tiens"};
                    Q.o[%d] = {p: ["Maitriser %d sorts de Parchomancie et retourner voir Mord"], t: %d};
                    """.formatted(mastery(), gifts, mastery(), spells(), ObjectiveType.FREE_TEXT.code());
            return hasChest() ? text + "Q.o[%d] = {p: [\"Ouvrir le coffre %s de la salle des portails\"], t: %d};%n"
                    .formatted(OPENING + rank, chest(), ObjectiveType.FREE_TEXT.code()) : text;
        }
    }
}
