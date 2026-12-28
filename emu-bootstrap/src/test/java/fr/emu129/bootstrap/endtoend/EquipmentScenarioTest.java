package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** EMU129-114 : les bonus d'un objet porté, vus par le client dans un vrai combat, et leur disparition. */
class EquipmentScenarioTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int LEVEL = 60;
    private static final int HAT_TYPE = 9931;
    private static final int HAT_SLOT = 6;
    /** Pression niveau 5 : 12 dégâts de terre au plus haut jet. */
    private static final int PRESSURE = 141;
    private static final int PRESSURE_GRADE = 5;
    private static final int PRESSURE_DAMAGE = 12;
    /** La cible d'essai a assez de force pour doubler ses dégâts. */
    private static final int MONSTER_DAMAGE = 2 * PRESSURE_DAMAGE;

    private final JdbcTemplate save = database("test.db");
    private final JdbcTemplate world = database("world.db");

    @BeforeEach
    void addHatType() {
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (?, 10, 'Chapeau d''essai') "
                + "ON CONFLICT DO NOTHING", HAT_TYPE);
    }

    @Test
    void characteristicsAndDamageOfAnItemRaiseTheDamage() throws Exception {
        // 118 : force ; 138 : % dommages ; 112 : dommages fixes.
        int hat = hat(990301, 118, 50, 138, 25, 112, 7);
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        try (TestPlayer iop = iop("Costaud").wear(hat, HAT_SLOT)) {
            iop.attack(dummy);

            assertThat(damageDealtBy(iop)).isEqualTo(PRESSURE_DAMAGE * (100 + 50 + 25) / 100 + 7);
        }
    }

    @Test
    void resistancesOfAnItemLowerTheDamageTaken() throws Exception {
        // 210 : % de résistance terre, compté en premier ; 240 : résistance fixe terre.
        int hat = hat(990302, 210, 25, 240, 4);
        try (TestPlayer bare = iop("Fragile"); TestPlayer protectedOne = iop("Blinde").wear(hat, HAT_SLOT)) {
            assertThat(damageTakenBy(bare)).isEqualTo(MONSTER_DAMAGE);
            assertThat(damageTakenBy(protectedOne)).isEqualTo(MONSTER_DAMAGE * 75 / 100 - 4);
        }
    }

    @Test
    void aPlayerNeverResistsMoreThanHalfTheDamage() throws Exception {
        int hat = hat(990305, 210, 80);
        try (TestPlayer iop = iop("Rempart").wear(hat, HAT_SLOT)) {
            assertThat(damageTakenBy(iop)).isEqualTo(MONSTER_DAMAGE / 2);
        }
    }

    @Test
    void pointsAndLifeOfAnItemShowOnTheFighter() throws Exception {
        // 111 : PA ; 128 : PM ; 125 : vitalité.
        int hat = hat(990303, 111, 1, 128, 2, 125, 30);
        try (TestPlayer bare = iop("Lent"); TestPlayer fast = iop("Presse").wear(hat, HAT_SLOT)) {
            int[] before = pointsAndMaxLifeOf(bare);

            assertThat(pointsAndMaxLifeOf(fast)).containsExactly(before[0] + 1, before[1] + 2, before[2] + 30);
        }
    }

    @Test
    void aRemovedItemGivesNothingAnymore() throws Exception {
        int hat = hat(990304, 118, 100, 112, 9);
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        try (TestPlayer iop = iop("Tetenue").wear(hat, HAT_SLOT)) {
            long itemId = save.queryForObject("SELECT id FROM character_items WHERE template_id = ?", Long.class, hat);
            iop.takeOff(itemId);
            iop.attack(dummy);

            assertThat(damageDealtBy(iop)).isEqualTo(PRESSURE_DAMAGE);
        }
    }

    private TestPlayer iop(String name) throws Exception {
        return newPlayer(name, IOP).level(LEVEL).spell(PRESSURE, PRESSURE_GRADE);
    }

    /** Une coiffe d'essai avec ces effets : numéro, valeur, numéro, valeur… */
    private int hat(int templateId, int... effects) {
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) VALUES (?, ?, ?, 1, 5, 100)",
                templateId, HAT_TYPE, "Coiffe " + templateId);
        for (int i = 0; i < effects.length; i += 2) {
            world.update("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) "
                    + "VALUES (?, ?, ?, ?, ?)", templateId, i / 2, effects[i], effects[i + 1], effects[i + 1]);
        }
        return templateId;
    }

    /** Une cible qui sait frapper : 3 PA et le sort Pression. */
    private Dummy fightingDummy() {
        Dummy dummy = Dummy.create(world, LEVEL, 1000, 0);
        world.update("UPDATE monster_grades SET action_points = 3, strength = 100 WHERE monster_id = ?",
                dummy.monsterId());
        world.update("INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level) "
                + "VALUES (?, 1, 0, ?, ?)", dummy.monsterId(), PRESSURE, PRESSURE_GRADE);
        return dummy;
    }

    private static int damageDealtBy(TestPlayer player) throws Exception {
        return damage(player.cast(PRESSURE, TestPlayer.TARGET_CELL), player.id(), "-1");
    }

    private int damageTakenBy(TestPlayer player) throws Exception {
        player.attack(fightingDummy());
        player.passTurn();
        return damage(player.readThrough("GTS" + player.id() + '|'), "-1", player.id());
    }

    /** Dans GA;100;lanceur;cible,-dégâts,élément. */
    private static int damage(List<String> messages, String caster, String target) {
        String prefix = "GA;100;" + caster + ';' + target + ",-";
        String hit = messages.stream().filter(message -> message.startsWith(prefix)).findFirst()
                .orElseThrow(() -> new AssertionError("No damage in " + messages));
        return Integer.parseInt(hit.substring(prefix.length()).split(",")[0]);
    }

    /** PA, PM et vie maximale dans GTM|id;0;vie;PA;PM;cellule;;vie max|…, envoyé à chaque tour. */
    private int[] pointsAndMaxLifeOf(TestPlayer player) throws Exception {
        player.attack(Dummy.create(world, LEVEL, 1000, 0));
        player.passTurn();
        String state = player.readThrough("GTM").getLast();
        for (String fighter : state.split("\\|")) {
            String[] fields = fighter.split(";", -1);
            if (fields[0].equals(player.id())) {
                return new int[] {Integer.parseInt(fields[3]), Integer.parseInt(fields[4]),
                        Integer.parseInt(fields[7])};
            }
        }
        throw new AssertionError(player.name() + " is not in " + state);
    }
}
