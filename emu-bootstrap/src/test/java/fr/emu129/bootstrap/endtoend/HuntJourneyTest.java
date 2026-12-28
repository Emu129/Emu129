package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Une traque entière : la cible, les parchemins, l'agression, puis l'échange des pévétons chez les Sacre. */
class HuntJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int THOMAS_SACRE = 1121;
    private static final int EMMA_SACRE = 1127;
    private static final int EBRU_OF_EL = 679;
    private static final int BLANK_SCROLL = 7402;
    private static final int BOUND_SCROLL = 7400;
    private static final int ORDER = 10_085;
    private static final int PEVETON = 10_275;
    private static final int SMALL_STRENGTH_SCROLL = 683;
    private static final int GEM_OF_THE_ROYAL_GOBBALL = 10_228;
    /** Aux portes d'Astrub : la cité elle-même interdit les agressions. */
    private static final int FIELD = 7559;

    private static void enlist(TestPlayer player, int side) throws Exception {
        player.level(100).command("ALIGN " + side);
        player.client().send("GP+");
    }

    private int count(TestPlayer player, int templateId) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, player.id(), templateId);
    }

    /** Comme le client les lit : « x|y ». */
    private String coordinatesOf(int mapId) {
        return world.queryForObject("SELECT x || '|' || y FROM maps WHERE id = ?", String.class, mapId);
    }

    private void use(TestPlayer player, int templateId, String target) throws Exception {
        long item = database("test.db").queryForObject("SELECT MIN(id) FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, player.id(), templateId);
        player.client().send("OU" + item + '|' + target);
    }

    @Test
    void anEnemyIsHuntedThenThePevetonsAreSpent() throws Exception {
        try (TestPlayer hunter = newPlayer("Traqueuse", IOP); TestPlayer prey = newPlayer("Gibier", IOP)) {
            enlist(hunter, 1);
            enlist(prey, 2);
            goTo(prey, FIELD, TestPlayer.PLAYER_CELL);
            goTo(hunter, FIELD, TestPlayer.TARGET_CELL);

            hunter.command("ITEM " + BLANK_SCROLL);
            use(hunter, BLANK_SCROLL, prey.id() + "|");
            assertThat(readUntilPrefix(hunter.client(), "OAKO")).as("the scroll carries the name").contains("Gibier");
            assertThat(count(hunter, BLANK_SCROLL)).isZero();
            assertThat(count(hunter, BOUND_SCROLL)).isEqualTo(10);
            use(hunter, BOUND_SCROLL, "");
            assertThat(readUntilPrefix(hunter.client(), "IC")).isEqualTo("IC" + coordinatesOf(FIELD));
            assertThat(count(hunter, BOUND_SCROLL)).isEqualTo(9);

            hunter.client().send("Ghr");
            assertThat(readUntilPrefix(hunter.client(), "GIhSWAITING_FOR_TARGET|"))
                    .isEqualTo("GIhSWAITING_FOR_TARGET|WAITING_FOR_START_CONFIRMATION|0");
            hunter.client().send("GhA");
            assertThat(readUntilPrefix(hunter.client(), "GIhI")).isEqualTo("GIhI" + prey.id());
            readUntilPrefix(hunter.client(), "GIhSWAITING_FOR_START_CONFIRMATION|HUNT_STARTED");
            assertThat(count(hunter, ORDER)).isEqualTo(25);

            hunter.client().send("GA906" + prey.id());
            readUntilPrefix(hunter.client(), "GJK");
            hunter.client().send("BAWIN");
            assertThat(readUntilPrefix(hunter.client(), "GIhI")).isEqualTo("GIhI");
            assertThat(readUntilPrefix(hunter.client(), "GE")).contains(";" + PEVETON + "~2;2000;").contains(";405000;");
            hunter.client().send("GC1");
            assertThat(count(hunter, PEVETON)).isEqualTo(2);
            assertThat(count(hunter, ORDER)).isZero();

            talk(hunter, EMMA_SACRE, 6594);
            answer(hunter, 6594, 6491, 7036);
            answer(hunter, 7036, 6500, 7037);
            answer(hunter, 7037, 6508, 7038);
            leave(hunter, 7038, 6516);
            assertThat(count(hunter, SMALL_STRENGTH_SCROLL)).isEqualTo(1);
            assertThat(count(hunter, PEVETON)).isZero();

            talk(hunter, THOMAS_SACRE, 6728);
            answer(hunter, 6728, 6499, 7036);
            answer(hunter, 7036, 6501, 7049);
            answer(hunter, 7049, 6552, 7055);
            assertThat(count(hunter, GEM_OF_THE_ROYAL_GOBBALL)).as("too few pevetons").isZero();

            talk(hunter, THOMAS_SACRE, 6728);
            hunter.client().send("DR6728|5899");
            assertThat(readUntilPrefix(hunter.client(), "cs")).as("ten minutes between two contracts")
                    .contains("nouvelle traque");
            hunter.command("HUNT RESET");
            talk(hunter, THOMAS_SACRE, 6728);
            hunter.client().send("DR6728|5899");
            readUntilPrefix(hunter.client(), "GIhSWAITING_FOR_TARGET|");
            hunter.client().send("GhA");
            readUntilPrefix(hunter.client(), "GIhSWAITING_FOR_START_CONFIRMATION|HUNT_STARTED");
            assertThat(count(hunter, ORDER)).isEqualTo(25);
        }
    }

    @Test
    void theShopCoversEveryGemAndScroll() {
        assertThat(world.queryForList("SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position",
                Integer.class, EBRU_OF_EL)).containsExactlyElementsOf(List.of(7401, 7402, 7412, 10_002, 10_001, 9996));
        assertThat(world.queryForObject("SELECT COUNT(*) FROM item_templates t WHERE type_id = 85 AND name LIKE 'Gemme%' "
                + "AND EXISTS (SELECT 1 FROM dialog_answer_rewards r WHERE r.item_template_id = t.id) AND NOT EXISTS "
                + "(SELECT 1 FROM item_template_effects e JOIN monsters m ON m.id = e.min_value WHERE e.effect_id = 623 "
                + "AND e.template_id = t.id)", Integer.class)).as("gems without a soul").isZero();
        assertThat(world.queryForObject("SELECT COUNT(*) FROM dialog_answer_rewards r JOIN dialog_answer_cost_items c "
                + "ON c.answer_id = r.answer_id WHERE c.item_template_id = ? AND NOT EXISTS (SELECT 1 FROM "
                + "dialog_question_answers q WHERE q.answer_id = r.answer_id)", Integer.class, PEVETON))
                .as("prizes nobody offers").isZero();
        assertThat(world.queryForObject("SELECT COUNT(*) FROM dialog_answer_cost_items WHERE item_template_id = ?",
                Integer.class, PEVETON)).isEqualTo(69);
    }
}
