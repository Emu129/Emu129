package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** EMU129-26 : un enclos acheté par une guilde et une maison partagée avec elle, du paquet du client à la base. */
class GuildEstateJourneyTest extends EndToEndTest {

    private static final int PARK = 2209;
    private static final int BARRIER = 674;
    private static final int PARK_PRICE = 590_000;
    private static final int ELSEWHERE = 7411;
    private static final int PARK_POTION = 9035;
    private static final int STREET = 184;
    private static final int DOOR = 137;
    private static final int HOUSE = 135;
    private static final int HALL = 1616;
    private static final int HOUSE_PRICE = 100_000;
    private static final int HOUSE_POTION = 8883;
    /** Blason pour la guilde, entrée sans code pour elle, interdite aux autres, téléportation. */
    private static final int RIGHTS = 2 + 8 + 16 + 128;

    private final JdbcTemplate save = database("test.db");

    private static void found(TestPlayer leader, String name, int color) throws Exception {
        leader.command("GUILD CREATE");
        leader.client().send("gC9|" + color + "|36|0|" + name);
        readUntilPrefix(leader.client(), "gCK");
        leader.command("GUILD FREE");
    }

    @Test
    void aGuildBuysAParkAndKeepsItsStable() throws Exception {
        try (TestPlayer leader = newPlayer("Acheteuse", 8); TestPlayer stranger = newPlayer("Passante", 8)) {
            found(leader, "Les Eleveurs", 254);
            leader.command("KAMAS 600000").command("TELEPORT " + PARK);
            stranger.command("TELEPORT " + PARK);
            leader.client().send("GI");
            assertThat(readUntilPrefix(leader.client(), "Rp")).isEqualTo("Rp0;" + PARK_PRICE + ";2;2;;");

            leader.client().send("GA500" + BARRIER + ";176");
            assertThat(readUntilPrefix(leader.client(), "Im")).as("no park before level 10").isEqualTo("Im1103");
            leader.command("GUILD LEVEL 10");
            leader.client().send("GA500" + BARRIER + ";176");
            assertThat(readUntilPrefix(leader.client(), "RD")).isEqualTo("RD" + PARK + '|' + PARK_PRICE);
            leader.client().send("Rb" + PARK_PRICE);
            assertThat(readUntilPrefix(leader.client(), "Rv")).isEqualTo("Rv");
            readUntilPrefix(leader.client(), "Rp");
            long guild = save.queryForObject("SELECT guild_id FROM owned_mount_parks WHERE map_id = ?", Long.class,
                    PARK);
            assertThat(readUntilPrefix(stranger.client(), "Rp" + guild))
                    .isEqualTo("Rp" + guild + ";0;2;2;Les Eleveurs;9,72,10,0");

            stranger.client().send("GA500" + BARRIER + ";175");
            assertThat(readUntilPrefix(stranger.client(), "Im")).isEqualTo("Im1100");
            leader.client().send("GA500" + BARRIER + ";175");
            assertThat(readUntilPrefix(leader.client(), "ECK")).startsWith("ECK16|");
            leader.client().send("EV", "gIF");
            assertThat(readUntilPrefix(leader.client(), "gIF")).isEqualTo("gIF1|" + PARK + ";2;0,2;");

            leader.command("ITEM " + PARK_POTION).command("TELEPORT " + ELSEWHERE);
            leader.client().send("OU" + itemOf(leader, PARK_POTION) + '|');
            assertThat(readUntilPrefix(leader.client(), "gU")).isEqualTo("gUF");
            leader.client().send("gf" + PARK);
            assertThat(readUntilPrefix(leader.client(), "GDM|" + PARK)).startsWith("GDM|" + PARK + '|');
            assertThat(save.queryForObject(
                    "SELECT COUNT(*) FROM character_items WHERE character_id = ? AND template_id = ?", Integer.class,
                    leader.id(), PARK_POTION)).isZero();
        }
    }

    @Test
    void anOwnerSharesHisHouseWithHisGuild() throws Exception {
        try (TestPlayer owner = newPlayer("Hote", 8); TestPlayer guildmate = newPlayer("Compagne", 8);
                TestPlayer stranger = newPlayer("Rodeur", 8)) {
            found(owner, "Les Voisins", 253);
            owner.command("GUILD LEVEL 10").command("GUILD ADD Compagne").command("KAMAS " + HOUSE_PRICE)
                    .command("TELEPORT " + STREET);
            guildmate.command("TELEPORT " + STREET);
            stranger.command("TELEPORT " + STREET);
            owner.client().send("GA500" + DOOR + ";97");
            readUntilPrefix(owner.client(), "hCK");
            owner.client().send("hB" + HOUSE_PRICE);
            readUntilPrefix(owner.client(), "hBK");
            owner.client().send("GA500" + DOOR + ";84");
            readUntilPrefix(owner.client(), "GDM|" + HALL);

            owner.client().send("hG");
            assertThat(readUntilPrefix(owner.client(), "hG")).isEqualTo("hG" + HOUSE);
            owner.client().send("hG+");
            assertThat(readUntilPrefix(owner.client(), "hG")).isEqualTo("hG" + HOUSE + ";Les Voisins;9,71,10,0;0");
            owner.client().send("hG" + RIGHTS);
            assertThat(readUntilPrefix(owner.client(), "hG")).endsWith(";" + RIGHTS);
            assertThat(readUntilPrefix(guildmate.client(), "hP" + HOUSE + "|Hote;0;"))
                    .isEqualTo("hP" + HOUSE + "|Hote;0;Les Voisins;9,71,10,0");

            stranger.client().send("GA500" + DOOR + ";84");
            assertThat(readUntilPrefix(stranger.client(), "Im")).isEqualTo("Im1126");
            guildmate.client().send("gIH");
            assertThat(readUntilPrefix(guildmate.client(), "gIH")).startsWith("gIH+" + HOUSE + ";Hote;")
                    .endsWith(";" + RIGHTS);
            guildmate.command("ITEM " + HOUSE_POTION);
            guildmate.client().send("OU" + itemOf(guildmate, HOUSE_POTION) + '|');
            assertThat(readUntilPrefix(guildmate.client(), "gU")).isEqualTo("gUT");
            guildmate.client().send("gh" + HOUSE);
            assertThat(readUntilPrefix(guildmate.client(), "GDM|")).startsWith("GDM|" + HALL + '|');

            owner.command("GUILD DISBAND");
            assertThat(save.queryForObject("SELECT guild_id FROM owned_houses WHERE house_id = ?", Long.class, HOUSE))
                    .as("no guild, no share").isNull();
        }
    }

    private long itemOf(TestPlayer player, int templateId) {
        return save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, player.id(), templateId);
    }
}
