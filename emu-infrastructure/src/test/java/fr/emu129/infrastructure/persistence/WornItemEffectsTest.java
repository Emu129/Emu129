package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.SpellModifierEffect;
import fr.emu129.domain.item.StatEffect;

/**
 * EMU129-114 : aucun objet du jeu ne porte un effet que le combat ignorerait en silence. La liste des objets
 * concernés (objet, effet) s'affiche en cas d'échec.
 */
class WornItemEffectsTest {

    /**
     * Effets d'objets portés qui n'ont rien à faire en combat : 10 émote, 146 et 149 texte et apparence, 148 suiveur,
     * 724 titre, 795 arme de chasse, 800 et 808 vie et repas d'un familier, 811 combats restants d'un bonbon,
     * 812 usure d'une arme éthérée, 2146 progression d'un fragment de Dofus,
     * 2149 cadeau qu'attire un masque d'Halouine.
     * 705 et 706 : pierres d'âme et filets, dont la capture n'est pas encore dans le jeu.
     */
    private static final Set<Integer> OUTSIDE_FIGHTS =
            Set.of(10, 146, 148, 149, 705, 706, 724, 795, 800, 808, 811, 812, 2146, 2149);
    /** Malus de PA et de PM du porteur, quand l'objet n'est pas une arme (voir Item.wornEffects). */
    private static final Set<Integer> WEARER_LOSSES = Set.of(101, 127);
    /** Amulette de Jiva : un vol de PA, qui demande une frappe, sur un objet qui ne frappe pas. */
    private static final Set<Integer> MEANINGLESS_ITEMS = Set.of(2155);
    private static final Set<Integer> WORN_TYPES = IntStream.rangeClosed(0, 30).boxed()
            .filter(id -> ItemSuperType.fromId(id).map(type -> !type.slots().isEmpty()).orElse(false))
            .collect(Collectors.toUnmodifiableSet());

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource(new SQLiteConfig());
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    void everyEffectOfEveryWornItemIsKnown() {
        List<String> ignored = jdbc.query("""
                SELECT item.id, item.name, type.super_type_id, effect.effect_id
                FROM item_template_effects effect
                JOIN item_templates item ON item.id = effect.template_id
                JOIN item_types type ON type.id = item.type_id""", (row, number) -> {
                    int family = row.getInt("super_type_id");
                    int effectId = row.getInt("effect_id");
                    boolean weapon = family == ItemSuperType.WEAPON.id();
                    boolean skipped = !WORN_TYPES.contains(family) || MEANINGLESS_ITEMS.contains(row.getInt("id"));
                    return skipped || known(effectId, weapon) || !weapon && WEARER_LOSSES.contains(effectId) ? ""
                            : row.getInt("id") + " " + row.getString("name") + " : effet " + effectId;
                }).stream().filter(line -> !line.isEmpty()).toList();

        assertThat(ignored).isEmpty();
    }

    @Test
    void everyItemSetBonusIsKnown() {
        assertThat(jdbc.queryForList("SELECT DISTINCT effect_id FROM item_set_bonuses", Integer.class))
                .isNotEmpty().allMatch(effectId -> known(effectId, false));
    }

    /** Un bonus porté, un bonus de sort de classe, ou ce qu'une arme fait quand elle frappe. */
    private static boolean known(int effectId, boolean weapon) {
        return StatEffect.fromEffectId(effectId).isPresent() || SpellModifierEffect.is(effectId)
                || OUTSIDE_FIGHTS.contains(effectId)
                || weapon && EffectKind.of(effectId).isPresent();
    }
}
