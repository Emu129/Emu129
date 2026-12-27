package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Combats joués par un faux client contre une cible d'essai, avec des tirages prévisibles. */
class FightScenarioTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int LEVEL = 60;
    private static final int STRENGTH = 100;
    /** Pression niveau 5 : 8 à 12 dégâts de terre, 10 à 14 en coup critique, 3 PA. */
    private static final int PRESSURE = 141;
    private static final int PRESSURE_GRADE = 5;
    private static final int PRESSURE_DAMAGE = 12 * (100 + STRENGTH) / 100;
    private static final int PRESSURE_CRITICAL_DAMAGE = 14 * (100 + STRENGTH) / 100;

    private final JdbcTemplate save = database("test.db");
    private final JdbcTemplate world = database("world.db");

    @Test
    void aSpellHurtsAsMuchAsItsFormulaSays() throws Exception {
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        try (TestPlayer iop = iop("Frappeur")) {
            iop.attack(dummy);

            assertThat(iop.cast(PRESSURE, TestPlayer.TARGET_CELL))
                    .anyMatch(message -> message.startsWith("GA;300;" + iop.id() + ';' + PRESSURE + ','))
                    .contains("GA;100;" + iop.id() + ";-1,-" + PRESSURE_DAMAGE + ",1")
                    .contains("GA;102;" + iop.id() + ';' + iop.id() + ",-3");

            // Premier tirage : pas d'échec critique ; second : coup critique ; les dégâts restent au maximum.
            dice.next(1, 0);
            assertThat(iop.cast(PRESSURE, TestPlayer.TARGET_CELL))
                    .contains("GA;301;" + iop.id() + ';' + PRESSURE)
                    .contains("GA;100;" + iop.id() + ";-1,-" + PRESSURE_CRITICAL_DAMAGE + ",1");

            // La cible passe son tour, puis la main revient au joueur, qui rate son sort.
            iop.passTurn();
            iop.awaitTurn();
            dice.next(0);
            assertThat(iop.cast(PRESSURE, TestPlayer.TARGET_CELL))
                    .contains("GA;302;" + iop.id() + ';' + PRESSURE)
                    .noneMatch(message -> message.startsWith("GA;100;"));
        }
    }

    @Test
    void theExperienceOfAWonFightIsSaved() throws Exception {
        Dummy dummy = Dummy.create(world, LEVEL, PRESSURE_DAMAGE, 500);
        try (TestPlayer iop = iop("Gagnant")) {
            long before = experienceOf(iop);
            iop.attack(dummy);

            iop.client().send("GA300" + PRESSURE + ';' + TestPlayer.TARGET_CELL);
            List<String> messages = iop.readThrough("GE");

            assertThat(messages).contains("GA;103;" + iop.id() + ";-1");
            long won = experienceWonBy(iop, messages.getLast());
            assertThat(won).isPositive();
            assertThat(experienceOf(iop)).isEqualTo(before + won);
        }
    }

    @Test
    void aLockedPlayerWinsTheFightWithoutGainingExperience() throws Exception {
        Dummy dummy = Dummy.create(world, LEVEL, PRESSURE_DAMAGE, 500);
        try (TestPlayer iop = iop("Verrouille")) {
            long before = experienceOf(iop);
            iop.client().send("Au1");
            assertThat(iop.readThrough("Au")).last().isEqualTo("Au1");
            iop.attack(dummy);

            iop.client().send("GA300" + PRESSURE + ';' + TestPlayer.TARGET_CELL);
            String fightEnd = iop.readThrough("GE").getLast();

            // Le gain est vide dans le tableau de fin, comme pour qui ne gagne rien.
            assertThat(fightEnd).containsPattern("2;" + iop.id() + ";[^|]*;;;;");
            assertThat(fightEnd).as("the results show the lock").containsPattern("2;" + iop.id() + ";[^|]*;1;1\\|");
            assertThat(experienceOf(iop)).isEqualTo(before);
        }
    }

    @Test
    void aWornItemRaisesTheDamage() throws Exception {
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (9921, 10, 'Chapeau de force')");
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) "
                + "VALUES (990201, 9921, 'Coiffe de force', 1, 5, 100)");
        // Effet 118 : force.
        world.update("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) "
                + "VALUES (990201, 0, 118, 10, 50)");
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        try (TestPlayer iop = iop("Coiffeur").wear(990201, 6)) {
            iop.attack(dummy);

            assertThat(iop.cast(PRESSURE, TestPlayer.TARGET_CELL))
                    .contains("GA;100;" + iop.id() + ";-1,-" + 12 * (100 + STRENGTH + 50) / 100 + ",1");
        }
    }

    /** Bonbon du Sage : 100 de sagesse pendant 30 combats, montré à part par le client (emplacement 25). */
    @Test
    void aCandyLastsOneFightLessAfterAFight() throws Exception {
        Dummy dummy = Dummy.create(world, LEVEL, PRESSURE_DAMAGE, 0);
        try (TestPlayer iop = iop("Gourmand")) {
            iop.client().send("BAITEM 7802 MAX");
            String added = EndToEndTest.readUntilPrefix(iop.client(), "OAKO");
            long itemId = Long.parseLong(added.substring("OAKO".length()).split("~")[0], 16);
            iop.client().send("OU" + itemId + '|');
            assertThat(EndToEndTest.readUntilPrefix(iop.client(), "OAKO")).contains("~1e7a~1~19~", "32b#0#0#1e");
            iop.attack(dummy);

            iop.client().send("GA300" + PRESSURE + ';' + TestPlayer.TARGET_CELL);

            assertThat(EndToEndTest.readUntilPrefix(iop.client(), "OCK")).contains("~1e7a~1~19~", "32b#0#0#1d");
        }
    }

    @Test
    void aTeamKeptForAPartyRefusesTheOthersAndTakesItsMembers() throws Exception {
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        try (TestPlayer leader = iop("Chef"); TestPlayer friend = iop("Renfort")) {
            leader.meet(List.of(TestPlayer.PLAYER_CELL, TestPlayer.PLAYER_CELL - 1), dummy.monsterId());
            String swords = EndToEndTest.readUntilPrefix(friend.client(), "Gc+");
            String join = "GA903" + swords.substring("Gc+".length()).split(";")[0] + ';' + leader.id();

            leader.client().send("fP");
            assertThat(EndToEndTest.readUntilPrefix(leader.client(), "Im093")).isEqualTo("Im093");
            assertThat(EndToEndTest.readUntilPrefix(friend.client(), "Go+P")).isEqualTo("Go+P" + leader.id());
            friend.client().send(join);
            assertThat(EndToEndTest.readUntilPrefix(friend.client(), "GA;903")).isEqualTo("GA;903;;f");

            leader.client().send("PIRenfort");
            EndToEndTest.readUntilPrefix(friend.client(), "PIK");
            friend.client().send("PA");
            EndToEndTest.readUntilPrefix(friend.client(), "PL");
            friend.client().send(join);
            assertThat(EndToEndTest.readUntilPrefix(friend.client(), "GJK")).startsWith("GJK");
            leader.client().send("Gf250");
            assertThat(EndToEndTest.readUntilPrefix(friend.client(), "Gf")).isEqualTo("Gf" + leader.id() + "|250");
        }
    }

    private TestPlayer iop(String name) throws Exception {
        return newPlayer(name, IOP).level(LEVEL).strength(STRENGTH).spell(PRESSURE, PRESSURE_GRADE);
    }

    private long experienceOf(TestPlayer player) {
        return save.queryForObject("SELECT experience FROM characters WHERE id = ?", Long.class, player.id());
    }

    /** Dans une entrée du tableau de fin : 2;id;nom;niveau;hors de combat;palier;expérience;palier suivant;gain;… */
    private static long experienceWonBy(TestPlayer player, String fightEnd) {
        for (String line : fightEnd.split("\\|")) {
            String[] fields = line.split(";", -1);
            if (fields.length > 8 && fields[0].equals("2") && fields[1].equals(player.id())) {
                return Long.parseLong(fields[8]);
            }
        }
        throw new AssertionError(player.name() + " did not win: " + fightEnd);
    }
}
