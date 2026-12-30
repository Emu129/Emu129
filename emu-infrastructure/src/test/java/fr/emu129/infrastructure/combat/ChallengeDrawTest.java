package fr.emu129.infrastructure.combat;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.challenge.ChallengeType;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.infrastructure.persistence.JdbcCombatDataRepository;

/** EMU129-403 : les challenges qu'une classe seule peut tirer, avec ses vrais sorts, à mains nues. */
class ChallengeDrawTest {

    private static final int DRAWS = 400;
    private static final MonsterTemplate MONSTER = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2, 4));

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static JdbcCombatDataRepository combatData;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource(new SQLiteConfig());
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        combatData = new JdbcCombatDataRepository(jdbc);
    }

    @Test
    void cleanHandsIsForWhoseSpellsHurtIndirectly() {
        assertThat(drawable(Breed.SRAM, 1)).as("a trap").contains(ChallengeType.CLEAN_HANDS);
        assertThat(drawable(Breed.OSAMODAS, 1)).as("a creature").contains(ChallengeType.CLEAN_HANDS);
        assertThat(drawable(Breed.SACRIER, 1)).doesNotContain(ChallengeType.CLEAN_HANDS);
        assertThat(drawable(Breed.ENUTROF, 30)).doesNotContain(ChallengeType.CLEAN_HANDS);
    }

    @Test
    void removalsAreForWhoseSpellsRemovePointsOrRange() {
        assertThat(drawable(Breed.XELOR, 1)).contains(ChallengeType.RUNNING_TIME)
                .doesNotContain(ChallengeType.MOVE_ALONG, ChallengeType.OUT_OF_SIGHT);
        assertThat(drawable(Breed.ENUTROF, 30)).contains(ChallengeType.MOVE_ALONG, ChallengeType.OUT_OF_SIGHT)
                .doesNotContain(ChallengeType.RUNNING_TIME);
        assertThat(drawable(Breed.IOP, 1)).doesNotContain(ChallengeType.RUNNING_TIME, ChallengeType.MOVE_ALONG,
                ChallengeType.OUT_OF_SIGHT);
    }

    @Test
    void healsAreForbiddenToHealersOnly() {
        assertThat(drawable(Breed.ENIRIPSA, 1)).contains(ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
        assertThat(drawable(Breed.CRA, 100)).doesNotContain(ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
    }

    private static Set<ChallengeType> drawable(Breed breed, int level) {
        Set<ChallengeType> drawn = EnumSet.noneOf(ChallengeType.class);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(MONSTER, 2))), new FightPlaces(List.of(200), List.of(260, 262)),
                List.of(player(breed, level), monster(-1, 2, 260), monster(-2, 4, 262)));
        fight.useCatalog(new GameCatalog());
        for (int seed = 0; seed < DRAWS; seed++) {
            FightChallenges.draw(fight, 1, new SplittableRandom(seed)).challenges()
                    .forEach(challenge -> drawn.add(challenge.type()));
        }
        return drawn;
    }

    private static Fighter player(Breed breed, int level) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1), new CharacterName("Tireur"),
                breed, Gender.MALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(1, 200));
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (int spellId : jdbc.queryForList("SELECT spell_id FROM breed_spells WHERE breed_id = ?", Integer.class,
                breed.id())) {
            combatData.findSpell(spellId).filter(spell -> !spell.passive()).flatMap(spell -> spell.level(1))
                    .filter(found -> found.requiredLevel() <= level).ifPresent(found -> spells.put(spellId, found));
        }
        return new Fighter(7, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), level, 200, 50,
                50, level < 100 ? 6 : 7, 3, 100, Resistances.NONE, FighterStats.NONE, spells, false, false);
    }

    private static Fighter monster(long id, int level, int cell) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(MONSTER, 1), level, cell, 30, 30, 4, 2, 0,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    /** Les sorts des pièges et des glyphes, et les monstres invoqués avec leurs sorts, tels que dans la base. */
    private static final class GameCatalog implements CombatCatalog {

        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return combatData.findSpell(spellId).flatMap(spell -> spell.level(level));
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return combatData.findMonsterGrades(monsterId).stream().filter(stats -> stats.grade() == grade).findFirst()
                    .map(stats -> new Fighter(id, team, new Combatant.Monster(MONSTER, grade), stats.level(), cellId,
                            stats.life(), stats.life(), stats.actionPoints(), stats.movementPoints(),
                            stats.initiative(), stats.resistances(), FighterStats.NONE, spellsOf(stats), true, false));
        }

        private Map<Integer, SpellLevel> spellsOf(MonsterGradeStats stats) {
            Map<Integer, SpellLevel> spells = new HashMap<>();
            stats.spells().forEach(known -> spellLevel(known.spellId(), known.level())
                    .ifPresent(level -> spells.put(known.spellId(), level)));
            return spells;
        }
    }
}
