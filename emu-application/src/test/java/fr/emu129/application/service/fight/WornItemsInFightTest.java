package fr.emu129.application.service.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Gear;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.StatEffect;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGradeStats.MonsterCharacteristics;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/**
 * EMU129-114 : chaque effet qu'un objet porté peut donner, de l'inventaire au combattant. Un test par effet : porté,
 * il change exactement les valeurs attendues et aucune autre ; retiré, le combattant redevient ce qu'il était.
 */
class WornItemsInFightTest {

    private static final int CELL = 200;

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, new TestClock()));
    private final InMemoryCombatData combatData = new InMemoryCombatData();
    private final FighterFactory fighters = new FighterFactory(combatData,
            new InMemoryMonsterRepository(), inventories, new InMemorySpellbookRepository());
    private final PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1),
            new CharacterName("Porteur"), Breed.IOP, Gender.MALE, new Level(200), new Progress(0, 0, 0),
            Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, CELL)));

    @TestFactory
    Stream<DynamicTest> everyItemEffectCountsInFightWhileTheItemIsWorn() {
        return Stream.of(StatEffect.values()).map(effect -> DynamicTest.dynamicTest(effect.name(), () -> {
            int value = effect.stat().name().endsWith("_POINTS") ? 2 : 40;
            Map<String, Integer> bare = values();

            Item item = wear(template(1, ItemSuperType.HAT), EquipmentSlot.HAT,
                    ItemEffect.fixed(effect.effectId(), value));

            assertThat(changesSince(bare)).as("porté").isEqualTo(expected(effect, value));
            takeOff(item);
            assertThat(changesSince(bare)).as("retiré").isEmpty();
        }));
    }

    /** Cape de Bou, Bottes de Poursuite : le malus est écrit avec l'effet d'une frappe, mais c'est le porteur qui perd. */
    @Test
    void anItemThatIsNotAWeaponTakesPointsFromItsWearer() {
        Map<String, Integer> bare = values();

        Item cape = wear(template(1, ItemSuperType.CAPE), EquipmentSlot.CAPE, ItemEffect.fixed(101, 1),
                ItemEffect.fixed(127, 2));

        assertThat(changesSince(bare)).isEqualTo(Map.of("PA", -1, "PM", -2));
        takeOff(cape);
        assertThat(changesSince(bare)).isEmpty();
    }

    @Test
    void aWeaponTakesPointsFromItsTargetOnly() {
        Map<String, Integer> bare = values();

        wear(template(1, ItemSuperType.WEAPON), EquipmentSlot.WEAPON, ItemEffect.fixed(101, 1),
                ItemEffect.fixed(127, 2));

        assertThat(changesSince(bare)).isEmpty();
    }

    @Test
    void severalWornItemsAddUp() {
        Map<String, Integer> bare = values();

        wear(template(1, ItemSuperType.HAT), EquipmentSlot.HAT, ItemEffect.fixed(112, 5), ItemEffect.fixed(210, 10));
        Item cape = wear(template(2, ItemSuperType.CAPE), EquipmentSlot.CAPE, ItemEffect.fixed(112, 3),
                ItemEffect.fixed(215, 4));

        assertThat(changesSince(bare)).isEqualTo(Map.of("dommages", 8, "% terre", 6));
        takeOff(cape);
        assertThat(changesSince(bare)).isEqualTo(Map.of("dommages", 5, "% terre", 10));
    }

    @Test
    void aGiftOfTheSourceOnlyCountsAgainstMonsters() {
        Map<String, Integer> bare = values();

        wear(template(1, ItemSuperType.SOURCE_GIFT), EquipmentSlot.SOURCE_GIFT, ItemEffect.fixed(112, 5));

        assertThat(changesSince(bare)).isEqualTo(Map.of("dommages", 5));
        assertThat(values(FightType.CHALLENGE)).isEqualTo(bare);
        assertThat(values(FightType.AGGRESSION)).isEqualTo(bare);
    }

    @Test
    void anIncarnatedPlayerFightsWithTheBodyOfItsMonster() {
        combatData.save(3034, List.of(new MonsterGradeStats(3034, 1, 120, 4000, 12, 6, 300, 0,
                new MonsterCharacteristics(10, 20, 30, 40, 50), Resistances.NONE, List.of())));
        fighters.embodyWith(player -> player.equals(character.id())
                ? Optional.of(new SummonedMonster(3034, 1)) : Optional.empty());

        Fighter hyrkul = fighters.playerFighter(new OnlinePlayer(character, Orientation.SOUTH_EAST,
                new RecordingConnection()), CELL);

        assertThat(hyrkul.life()).isEqualTo(4000);
        assertThat(hyrkul.maxLife()).isEqualTo(4000);
        assertThat(hyrkul.actionPoints()).isEqualTo(12);
        assertThat(hyrkul.movementPoints()).isEqualTo(6);
        assertThat(hyrkul.combatant()).as("still the player").isInstanceOf(Combatant.Player.class);
    }

    @Test
    void anItemSetBonusCountsOnceEnoughOfItIsWorn() {
        ItemSet set = new ItemSet(1, "Panoplie", List.of(1, 2), Map.of(2, List.of(ItemEffect.fixed(138, 25))));
        Map<String, Integer> bare = values();

        wear(template(1, ItemSuperType.HAT).inSet(set), EquipmentSlot.HAT);
        assertThat(changesSince(bare)).isEmpty();
        Item cape = wear(template(2, ItemSuperType.CAPE).inSet(set), EquipmentSlot.CAPE);

        assertThat(changesSince(bare)).isEqualTo(Map.of("% dommages", 25));
        takeOff(cape);
        assertThat(changesSince(bare)).isEmpty();
    }

    @Test
    void anItemLeftInTheBagGivesNothing() {
        Map<String, Integer> bare = values();

        items.add(character.id(), new ItemDraft(template(1, ItemSuperType.HAT), 1, Optional.empty(),
                List.of(ItemEffect.fixed(118, 50))));

        assertThat(changesSince(bare)).isEmpty();
    }

    /** Ce que l'effet doit changer sur le combattant, écrit à part du code qui le calcule. */
    private static Map<String, Integer> expected(StatEffect effect, int value) {
        int change = effect.isBonus() ? value : -value;
        return switch (effect.stat()) {
            case ACTION_POINTS -> Map.of("PA", change);
            case MOVEMENT_POINTS -> Map.of("PM", change);
            // la vie compte pour un quart dans l'initiative, les caractéristiques en entier
            case VITALITY, LIFE -> Map.of("vie", change, "vie maximale", change, "initiative", change / 4);
            case STRENGTH -> Map.of("force", change, "initiative", change);
            case INTELLIGENCE -> Map.of("intelligence", change, "initiative", change);
            case CHANCE -> Map.of("chance", change, "initiative", change, "prospection", change / 10);
            case AGILITY -> Map.of("agilité", change, "initiative", change);
            case WISDOM -> Map.of("sagesse", change);
            case INITIATIVE -> Map.of("initiative", change);
            case PROSPECTION -> Map.of("prospection", change);
            case RANGE -> Map.of("portée", change);
            case SUMMONS -> Map.of("invocations", change);
            case DAMAGE -> Map.of("dommages", change);
            case DAMAGE_PERCENT -> Map.of("% dommages", change);
            case FINAL_DAMAGE_PERCENT -> Map.of("% dommages finaux", change);
            case PHYSICAL_DAMAGE -> Map.of("dommages physiques", change);
            case HEALS -> Map.of("soins", change);
            case TRAP_DAMAGE -> Map.of("dommages de pièges", change);
            case TRAP_DAMAGE_PERCENT -> Map.of("% dommages de pièges", change);
            case DAMAGE_REFLECTION -> Map.of("renvoi", change);
            case PHYSICAL_REDUCTION -> Map.of("réduction physique", change);
            case MAGIC_REDUCTION -> Map.of("réduction magique", change);
            case CRITICAL_HITS -> Map.of("coups critiques", change);
            case CRITICAL_FAILURES -> Map.of("échecs critiques", change);
            case ACTION_POINT_DODGE -> Map.of("esquive PA", change);
            case MOVEMENT_POINT_DODGE -> Map.of("esquive PM", change);
            // hors combat
            case PODS -> Map.of();
            case NEUTRAL_RESISTANCE -> Map.of("fixe neutre", change);
            case EARTH_RESISTANCE -> Map.of("fixe terre", change);
            case FIRE_RESISTANCE -> Map.of("fixe feu", change);
            case WATER_RESISTANCE -> Map.of("fixe eau", change);
            case AIR_RESISTANCE -> Map.of("fixe air", change);
            case NEUTRAL_RESISTANCE_PERCENT -> Map.of("% neutre", change);
            case EARTH_RESISTANCE_PERCENT -> Map.of("% terre", change);
            case FIRE_RESISTANCE_PERCENT -> Map.of("% feu", change);
            case WATER_RESISTANCE_PERCENT -> Map.of("% eau", change);
            case AIR_RESISTANCE_PERCENT -> Map.of("% air", change);
            case NEUTRAL_PVP_RESISTANCE -> Map.of("fixe neutre entre joueurs", change);
            case EARTH_PVP_RESISTANCE -> Map.of("fixe terre entre joueurs", change);
            case FIRE_PVP_RESISTANCE -> Map.of("fixe feu entre joueurs", change);
            case WATER_PVP_RESISTANCE -> Map.of("fixe eau entre joueurs", change);
            case AIR_PVP_RESISTANCE -> Map.of("fixe air entre joueurs", change);
            case NEUTRAL_PVP_RESISTANCE_PERCENT -> Map.of("% neutre entre joueurs", change);
            case EARTH_PVP_RESISTANCE_PERCENT -> Map.of("% terre entre joueurs", change);
            case FIRE_PVP_RESISTANCE_PERCENT -> Map.of("% feu entre joueurs", change);
            case WATER_PVP_RESISTANCE_PERCENT -> Map.of("% eau entre joueurs", change);
            case AIR_PVP_RESISTANCE_PERCENT -> Map.of("% air entre joueurs", change);
        };
    }

    /** Toutes les valeurs du combattant qu'un objet peut changer, par nom. */
    private Map<String, Integer> values() {
        return values(FightType.PVM);
    }

    private Map<String, Integer> values(FightType type) {
        Fighter fighter = fighters.playerFighter(new OnlinePlayer(character, Orientation.SOUTH_EAST,
                new RecordingConnection()), CELL, type);
        FighterStats stats = fighter.stats();
        Resistances percent = fighter.resistances();
        Gear gear = ((Combatant.Player) fighter.combatant()).gear();
        Map<String, Integer> values = new HashMap<>();
        values.put("vie", fighter.life());
        values.put("vie maximale", fighter.maxLife());
        values.put("PA", fighter.actionPoints());
        values.put("PM", fighter.movementPoints());
        values.put("initiative", fighter.initiative());
        values.put("force", stats.strength());
        values.put("intelligence", stats.intelligence());
        values.put("chance", stats.chance());
        values.put("agilité", stats.agility());
        values.put("sagesse", stats.wisdom());
        values.put("prospection", stats.prospection());
        values.put("dommages", stats.damage());
        values.put("% dommages", stats.damagePercent());
        values.put("soins", stats.heals());
        values.put("coups critiques", stats.criticalHits());
        values.put("portée", stats.range());
        values.put("fixe neutre", stats.neutralReduction());
        values.put("fixe terre", stats.earthReduction());
        values.put("fixe feu", stats.fireReduction());
        values.put("fixe eau", stats.waterReduction());
        values.put("fixe air", stats.airReduction());
        values.put("% neutre", percent.neutral());
        values.put("% terre", percent.earth());
        values.put("% feu", percent.fire());
        values.put("% eau", percent.water());
        values.put("% air", percent.air());
        values.put("esquive PA", percent.dodgeActionPoints());
        values.put("esquive PM", percent.dodgeMovementPoints());
        values.put("dommages physiques", gear.physicalDamage());
        values.put("% dommages finaux", gear.finalDamagePercent());
        values.put("réduction physique", gear.physicalReduction());
        values.put("réduction magique", gear.magicReduction());
        values.put("échecs critiques", gear.criticalFailures());
        values.put("invocations", gear.summons());
        values.put("renvoi", gear.damageReflection());
        values.put("dommages de pièges", gear.trapDamage());
        values.put("% dommages de pièges", gear.trapDamagePercent());
        elemental(values, "% ", gear.pvpPercent());
        elemental(values, "fixe ", gear.pvpReduction());
        return values;
    }

    private static void elemental(Map<String, Integer> values, String kind, Gear.Elemental elements) {
        values.put(kind + "neutre entre joueurs", elements.neutral());
        values.put(kind + "terre entre joueurs", elements.earth());
        values.put(kind + "feu entre joueurs", elements.fire());
        values.put(kind + "eau entre joueurs", elements.water());
        values.put(kind + "air entre joueurs", elements.air());
    }

    private Map<String, Integer> changesSince(Map<String, Integer> before) {
        Map<String, Integer> changes = new TreeMap<>();
        values().forEach((name, value) -> {
            if (!value.equals(before.get(name))) {
                changes.put(name, value - before.get(name));
            }
        });
        return changes;
    }

    private static ItemTemplate template(int id, ItemSuperType type) {
        return new ItemTemplate(id, "Objet " + id, 1, type, 1, 1, 1, List.of());
    }

    private Item wear(ItemTemplate template, EquipmentSlot slot, ItemEffect... effects) {
        return items.add(character.id(), new ItemDraft(template, 1, Optional.of(slot), List.of(effects)));
    }

    private void takeOff(Item item) {
        items.move(item.id(), Optional.empty());
    }
}
