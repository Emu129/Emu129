package fr.emu129.infrastructure.combat;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicContainer;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.infrastructure.persistence.JdbcCombatDataRepository;
import fr.emu129.infrastructure.persistence.JdbcMonsterRepository;

/**
 * EMU129-113 : tous les sorts des douze classes, à leurs six niveaux, coups critiques compris, lancés avec les vraies
 * données du jeu. Un test par sort ; quand il échoue, il liste chaque écart avec la classe, le sort, le niveau,
 * l'effet, ce qui était attendu et ce qui a été obtenu.
 *
 * <p>Chaque effet est essayé seul (voir {@link SpellEffectCheck}), au plus petit puis au plus grand jet ; le sort est
 * aussi lancé en entier, avec ses vrais taux de coup et d'échec critiques.
 */
class BreedSpellsTest {

    private static final int GRADES = 6;

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static JdbcCombatDataRepository combatData;
    private static CombatCatalog catalog;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource(new SQLiteConfig());
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        combatData = new JdbcCombatDataRepository(jdbc);
        catalog = new GameCatalog(new JdbcMonsterRepository(jdbc,
                new TransactionTemplate(new DataSourceTransactionManager(dataSource))));
    }

    @TestFactory
    Stream<DynamicContainer> everySpellOfEveryBreedDoesWhatItsDataSays() {
        return Stream.of(Breed.values()).map(breed -> DynamicContainer.dynamicContainer(breed.name(),
                spellsOf(breed).stream().map(spell -> DynamicTest.dynamicTest(spell.name().strip(),
                        () -> {
                            List<String> gaps = gaps(breed, spell);
                            assertThat(gaps).as("Écarts :%n%s%n", String.join(System.lineSeparator(), gaps)).isEmpty();
                        }))));
    }

    private static List<Spell> spellsOf(Breed breed) {
        List<Integer> ids = jdbc.queryForList("SELECT spell_id FROM breed_spells WHERE breed_id = ? ORDER BY position",
                Integer.class, breed.id());
        assertThat(ids).as("spells of %s", breed).hasSizeGreaterThanOrEqualTo(20);
        return ids.stream().map(id -> combatData.findSpell(id).orElseThrow()).toList();
    }

    private static List<String> gaps(Breed breed, Spell spell) {
        List<String> gaps = new ArrayList<>();
        assertThat(spell.levels()).hasSize(GRADES);
        for (SpellLevel level : spell.levels()) {
            String where = breed + " | " + spell.name().strip() + " | niveau " + level.grade();
            effectGaps(breed, level, level.effects(), where, gaps);
            effectGaps(breed, level, level.criticalEffects(), where + " critique", gaps);
            wholeCastGaps(breed, level, where, gaps);
        }
        return gaps;
    }

    private static void effectGaps(Breed breed, SpellLevel level, List<SpellEffect> effects, String where,
                                   List<String> gaps) {
        for (SpellEffect effect : effects) {
            SpellEffect certain = new SpellEffect(effect.effectId(), effect.param1(), effect.param2(), effect.param3(),
                    effect.duration(), 0, effect.dice(), effect.area(), effect.targets());
            for (ScriptedRandom random : ScriptedRandom.values()) {
                SpellScene scene = new SpellScene(breed, with(level, 0, 0, List.of(certain), List.of()), certain,
                        random, catalog);
                SpellEffectCheck.gaps(scene).forEach(gap -> gaps.add(where + " | effet " + effect.effectId() + " | "
                        + gap));
            }
        }
    }

    /** Le sort entier : il part, rate ou réussit un critique quand le hasard le veut. */
    private static void wholeCastGaps(Breed breed, SpellLevel level, String where, List<String> gaps) {
        SpellCasting.Kind lowest = level.criticalFailureRate() > 0 ? SpellCasting.Kind.CRITICAL_FAILURE
                : level.criticalHitRate() > 0 ? SpellCasting.Kind.CRITICAL_HIT : SpellCasting.Kind.NORMAL;
        kindGap(breed, level, ScriptedRandom.LOWEST, lowest, where, gaps);
        kindGap(breed, level, ScriptedRandom.HIGHEST, SpellCasting.Kind.NORMAL, where, gaps);
        SpellLevel withoutFailure = with(level, level.criticalHitRate(), 0, level.effects(), level.criticalEffects());
        kindGap(breed, withoutFailure, ScriptedRandom.LOWEST, level.criticalHitRate() > 0
                ? SpellCasting.Kind.CRITICAL_HIT : SpellCasting.Kind.NORMAL, where, gaps);
    }

    private static void kindGap(Breed breed, SpellLevel level, ScriptedRandom random, SpellCasting.Kind expected,
                                String where, List<String> gaps) {
        SpellCasting.Outcome outcome = new SpellScene(breed, level, level.effects().getFirst(), random, catalog).cast();
        if (!(outcome instanceof SpellCasting.Outcome.Cast cast) || cast.kind() != expected) {
            gaps.add(where + " | sort entier | attendu " + expected + ", obtenu " + outcome);
        }
    }

    private static SpellLevel with(SpellLevel level, int criticalHitRate, int criticalFailureRate,
                                   List<SpellEffect> effects, List<SpellEffect> criticalEffects) {
        return new SpellLevel(level.spellId(), level.grade(), level.requiredLevel(), level.actionPoints(),
                level.range(), criticalHitRate, criticalFailureRate, level.criticalFailureEndsTurn(), level.limits(),
                effects, criticalEffects, level.requiredStates(), level.forbiddenStates());
    }

    /** Les sorts des pièges et des glyphes, et les monstres invoqués au grade demandé, tels que dans la base. */
    private record GameCatalog(JdbcMonsterRepository monsters) implements CombatCatalog {

        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return combatData.findSpell(spellId).flatMap(spell -> spell.level(level));
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            Optional<MonsterTemplate> template = Optional.ofNullable(monsters.findMonsters(Set.of(monsterId))
                    .get(monsterId));
            return combatData.findMonsterGrades(monsterId).stream().filter(stats -> stats.grade() == grade)
                    .findFirst().flatMap(stats -> template.map(found -> new Fighter(id, team,
                            new Combatant.Monster(found, grade), stats.level(), cellId, stats.life(), stats.life(),
                            stats.actionPoints(), stats.movementPoints(), stats.initiative(), stats.resistances(),
                            FighterStats.NONE, Map.of(), true, false)));
        }
    }
}
