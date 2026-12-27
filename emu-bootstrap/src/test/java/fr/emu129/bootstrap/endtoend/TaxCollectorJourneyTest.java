package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Un percepteur, du paquet du client jusqu'à la base : pose, récolte, collecte, attaque et défense. */
class TaxCollectorJourneyTest extends EndToEndTest {

    /** Une carte d'Astrub éloignée de celle où débutent les personnages, et une cellule où l'on y arrive. */
    private static final int OTHER_MAP = 7413;
    private static final int CELLS_PER_ROW = 29;
    private static final int LARVA = 31;
    private static final String ACTOR_TYPE = ";-6;6000^100;";

    /** Une guilde de niveau 11, qui peut poser un percepteur. */
    private static void foundGuild(TestPlayer leader, String creation) throws Exception {
        leader.command("GUILD CREATE");
        leader.client().send(creation);
        readUntilPrefix(leader.client(), "gCK");
        leader.command("GUILD FREE");
        leader.command("GUILD LEVEL 11");
        leader.client().send("gBk");
        readUntilPrefix(leader.client(), "gIB");
        leader.command("KAMAS 5000");
        leader.command("FIGHTPOS CLEAR");
        leader.command("FIGHTPOS ADD 1 " + TestPlayer.PLAYER_CELL);
        leader.command("FIGHTPOS ADD 2 " + TestPlayer.TARGET_CELL);
        leader.command("FIGHTPOS ADD 2 " + (TestPlayer.TARGET_CELL + CELLS_PER_ROW));
    }

    /** L'acteur de carte du percepteur que ce message GM montre. */
    private static String actorIn(String message) {
        return List.of(message.split("\\|")).stream().filter(entry -> entry.contains(ACTOR_TYPE)).findFirst()
                .orElseThrow().split(";")[3];
    }

    private static String hire(TestPlayer leader, TestPlayer witness) throws Exception {
        leader.client().send("gH");
        assertThat(readUntilPrefix(leader.client(), "gTS")).endsWith('|' + leader.name());
        readUntilPrefix(leader.client(), "gHK");
        String shown;
        do {
            shown = readUntilPrefix(witness.client(), "GM|+");
        } while (!shown.contains(ACTOR_TYPE));
        return actorIn(shown);
    }

    private int collectorsOfTheSave() {
        return database("test.db").queryForObject("SELECT COUNT(*) FROM tax_collectors", Integer.class);
    }

    private void letTheMapRest() {
        database("test.db").update("DELETE FROM tax_collector_rests");
    }

    @Test
    void heHarvestsTheFightsOfHisMapUntilTheGuildCollects() throws Exception {
        try (TestPlayer leader = newPlayer("Percepteure", 8); TestPlayer hunter = newPlayer("Chasseuse", 8)) {
            foundGuild(leader, "gC5|1|5|1|Les Compteurs");
            String actor = hire(leader, hunter);
            leader.client().send("gH");
            assertThat(readUntilPrefix(leader.client(), "gHE")).isEqualTo("gHEa");
            hunter.client().send("DC" + actor);
            assertThat(readUntilPrefix(hunter.client(), "DQ")).isEqualTo("DQ1;Les Compteurs,1000,100,100,1");
            hunter.client().send("DV");

            hunter.attack(LARVA, LARVA, LARVA, LARVA);
            hunter.client().send("BAWIN");
            assertThat(readUntilPrefix(hunter.client(), "GE").split("\\|")).as("his line in the results")
                    .anyMatch(line -> line.startsWith("5;" + actor + ';'));
            long experience = database("test.db").queryForObject("SELECT experience FROM tax_collectors", Long.class);
            assertThat(experience).isPositive();
            database("test.db").update("UPDATE tax_collectors SET kamas = 30");

            leader.client().send("ER8|" + actor);
            assertThat(readUntilPrefix(leader.client(), "ECK")).isEqualTo("ECK8|" + actor);
            assertThat(readUntilPrefix(leader.client(), "EL")).endsWith("G30");
            leader.client().send("EMG-30");
            assertThat(readUntilPrefix(leader.client(), "EsK")).isEqualTo("EsKG0");
            leader.client().send("EV");
            assertThat(readUntilPrefix(leader.client(), "gTG")).contains("|Percepteure|" + experience).endsWith("|30");
            assertThat(readUntilPrefix(hunter.client(), "GM|-")).isEqualTo("GM|-" + actor);
            assertThat(collectorsOfTheSave()).isZero();
        } finally {
            letTheMapRest();
        }
    }

    @Test
    void hisGuildComesFromAfarToDefendHim() throws Exception {
        try (TestPlayer leader = newPlayer("Defenseure", 8); TestPlayer attacker = newPlayer("Assaillante", 8)) {
            foundGuild(leader, "gC6|1|6|1|Les Gardiens");
            String actor = hire(leader, attacker);
            leader.command("TELEPORT " + OTHER_MAP);
            leader.client().send("GI", "gIT");
            String[] listed = readUntilPrefix(leader.client(), "gITM+").split("\\|");
            assertThat(listed[1].split(";")).hasSize(7);
            assertThat(listed[1].split(";")[3]).as("collecting").isEqualTo("0");

            timers.next(Duration.ofSeconds(2));
            attacker.client().send("GA909" + actor);
            assertThat(readUntilPrefix(attacker.client(), "GA;909")).isEqualTo("GA;909;" + attacker.id() + ';' + actor);
            assertThat(readUntilPrefix(attacker.client(), "GJK")).startsWith("GJK2|");
            readUntilPrefix(leader.client(), "gAA");
            long collectorId = -Long.parseLong(actor) - 200_000;
            String attacked = readUntilPrefix(leader.client(), "gITM+");
            assertThat(attacked.split("\\|")[1].split(";")[3]).as("%s", attacked).isEqualTo("1");
            leader.client().send("gTJ" + collectorId + "|-1");
            assertThat(readUntilPrefix(leader.client(), "gITP+")).contains(";Defenseure;");

            readUntilPrefix(leader.client(), "GDM|7411|");
            readUntilPrefix(leader.client(), "GJK2|");
            leader.client().send("GI");
            String fighters = readUntilPrefix(leader.client(), "GM|+");
            assertThat(fighters).contains(';' + actor + ';').contains(";Defenseure;").contains(";Assaillante;");
            leader.client().send("GR1");
            attacker.client().send("GR1");
            readUntilPrefix(leader.client(), "GS");
            leader.client().send("BAWIN");
            assertThat(readUntilPrefix(leader.client(), "GE")).contains(";" + actor + ';');
            readUntilPrefix(leader.client(), "gAS");
            leader.client().send("GC1");
            readUntilPrefix(leader.client(), "GDM|" + OTHER_MAP + '|');

            attacker.client().send("GC1");
            attacker.command("TELEPORT 7411 " + TestPlayer.PLAYER_CELL);
            attacker.client().send("GI");
            assertThat(actorIn(readUntilPrefix(attacker.client(), "GM|+"))).isEqualTo(actor);
            attacker.client().send("GA909" + actor);
            readUntilPrefix(attacker.client(), "GJK");
            attacker.client().send("BAWIN");
            readUntilPrefix(leader.client(), "gAD");
            assertThat(collectorsOfTheSave()).isZero();
        } finally {
            letTheMapRest();
        }
    }
}
