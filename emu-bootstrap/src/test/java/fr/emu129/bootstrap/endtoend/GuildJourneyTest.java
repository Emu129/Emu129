package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les guildes, du paquet du client jusqu'à la base : fondation au temple, invitation, canal, droits, expérience. */
class GuildJourneyTest extends EndToEndTest {

    /** La salle du temple des guildes, une cellule à deux pas de l'objet, et le chemin du client jusqu'à lui. */
    private static final int TEMPLE = 2196;
    private static final int TEMPLE_CELL = 195;
    private static final String TO_CREATION_OBJECT = "cd9";
    private static final int GUILDALOGEM = 1575;
    private static final String CREATION = "gC9|255|36|0|Les Bouftous";
    private static final int LARVA = 31;

    private static void clickCreationObject(TestPlayer player) throws Exception {
        player.command("TELEPORT " + TEMPLE + ' ' + TEMPLE_CELL);
        player.client().send("GA001" + TO_CREATION_OBJECT);
        readUntilPrefix(player.client(), "GA0;1;" + player.id() + ';');
        player.client().send("GKK0");
    }

    /** Déjà devant l'objet : le cliquer encore suffit. */
    private static void foundGuild(TestPlayer leader) throws Exception {
        leader.command("ITEM " + GUILDALOGEM);
        leader.client().send("GA001" + TO_CREATION_OBJECT);
        readUntilPrefix(leader.client(), "gn");
        leader.client().send(CREATION);
        assertThat(readUntilPrefix(leader.client(), "gS")).isEqualTo("gSLes Bouftous|9|73|10|0|1");
        readUntilPrefix(leader.client(), "gCK");
    }

    /** Fonde « Les Bouftous » depuis n'importe où : son nom ne doit pas être pris sur ce serveur. */
    static void foundGuildFromAnywhere(TestPlayer leader) throws Exception {
        clickCreationObject(leader);
        readUntilPrefix(leader.client(), "Im14");
        foundGuild(leader);
    }

    @Test
    void aGuildIsFoundedAtTheTempleAndWelcomesAFriend() throws Exception {
        try (TestPlayer leader = newPlayer("Fondateur", 8); TestPlayer friend = newPlayer("Recrue", 8)) {
            clickCreationObject(leader);
            assertThat(readUntilPrefix(leader.client(), "Im14")).isEqualTo("Im14");
            foundGuild(leader);

            leader.client().send("gJRRecrue");
            assertThat(readUntilPrefix(friend.client(), "gJr"))
                    .isEqualTo("gJr" + leader.id() + "|Fondateur|Les Bouftous");
            friend.client().send("gJK" + leader.id());
            assertThat(readUntilPrefix(friend.client(), "gS")).isEqualTo("gSLes Bouftous|9|73|10|0|0");
            readUntilPrefix(friend.client(), "gJKj");
            assertThat(readUntilPrefix(leader.client(), "gJKa")).isEqualTo("gJKaRecrue");

            leader.client().send("BM%|Bienvenue !|");
            assertThat(readUntilPrefix(friend.client(), "cMK%")).contains("|Fondateur|Bienvenue !");
            leader.client().send("gP" + friend.id() + "|3|25|" + 0x2000A);
            assertThat(readUntilPrefix(friend.client(), "gS")).endsWith('|' + Integer.toString(0x2000A, 36));
            friend.client().send("gENDonjon ce soir");
            assertThat(readUntilPrefix(friend.client(), "gIG")).startsWith("gIG0|1|0|0|")
                    .endsWith("|Recrue|Donjon ce soir");
            friend.client().send("gIM");
            // La liste entière commence par le meneur ; le changement de rang, lui, n'annonce que la recrue.
            assertThat(readUntilPrefix(friend.client(), "gIM+" + leader.id() + ";Fondateur;42;"))
                    .contains(friend.id() + ";Recrue;42;").contains(";3;0;25;" + 0x2000A + ";1;0;0;;-1,-1,-1;");

            leader.client().send("gKFondateur", "BD");
            assertThat(leader.readThrough("BD")).noneMatch(message -> message.startsWith("gKK"));
            leader.client().send("gKRecrue");
            assertThat(readUntilPrefix(friend.client(), "gKK")).isEqualTo("gKKFondateur");
            assertThat(readUntilPrefix(leader.client(), "gKK")).isEqualTo("gKKFondateur|Recrue");
            leader.client().send("gKFondateur");
            assertThat(readUntilPrefix(leader.client(), "gKK")).isEqualTo("gKKFondateur|Fondateur");
        }
        assertThat(database("test.db").queryForObject("SELECT COUNT(*) FROM guilds WHERE name = 'Les Bouftous'",
                Integer.class)).isZero();
    }

    @Test
    void aFightFeedsTheGuildAndEveryoneSeesTheEmblem() throws Exception {
        try (TestPlayer leader = newPlayer("Genereux", 8); TestPlayer witness = newPlayer("Temoin", 8)) {
            leader.command("GUILD CREATE");
            leader.client().send("gC3|16711680|12|255|Les Larves");
            readUntilPrefix(leader.client(), "gCK");
            witness.client().send("GI");
            assertThat(readUntilPrefix(witness.client(), "GM|")).contains(";Les Larves;3,9y6tc,c,73;");

            leader.client().send("gP" + leader.id() + "|1|90|1");
            leader.attack(LARVA, LARVA, LARVA, LARVA);
            leader.client().send("BAWIN");
            String line = List.of(readUntilPrefix(leader.client(), "GE").split("\\|")).stream()
                    .filter(entry -> entry.contains(";Genereux;")).findFirst().orElseThrow();
            long received = Long.parseLong(line.split(";")[9]);
            assertThat(received).as("%s", line).isPositive();
            leader.client().send("gIG");
            assertThat(readUntilPrefix(leader.client(), "gIG")).startsWith("gIG0|1|0|" + received + '|');

            leader.command("GUILD LEVEL 11");
            leader.command("GUILD FREE");
            leader.client().send("gBk");
            assertThat(readUntilPrefix(leader.client(), "gIB")).startsWith("gIB1100|11|1000|100|100|1|40|451;0|");
        }
    }
}
