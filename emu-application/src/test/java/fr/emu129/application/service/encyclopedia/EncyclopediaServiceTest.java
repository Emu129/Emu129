package fr.emu129.application.service.encyclopedia;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Drop;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.DungeonMonster;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.DungeonSheet;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.DungeonSummary;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.ItemSheet;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.ItemSetSheet;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.ItemSummary;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Link;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.MonsterSheet;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.MonsterSummary;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Page;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Place;
import fr.emu129.application.port.out.EncyclopediaSource;
import fr.emu129.application.port.out.EncyclopediaSource.DropRow;
import fr.emu129.application.port.out.EncyclopediaSource.DungeonRow;
import fr.emu129.application.port.out.EncyclopediaSource.EffectRow;
import fr.emu129.application.port.out.EncyclopediaSource.GradeRow;
import fr.emu129.application.port.out.EncyclopediaSource.IngredientRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemTypeRow;
import fr.emu129.application.port.out.EncyclopediaSource.MonsterRow;
import fr.emu129.application.port.out.EncyclopediaSource.PlaceRow;
import fr.emu129.application.port.out.EncyclopediaSource.SetRow;
import fr.emu129.application.port.out.EncyclopediaSource.Snapshot;
import fr.emu129.application.port.out.EncyclopediaSource.SpawnRow;
import fr.emu129.application.port.out.EncyclopediaTexts;

class EncyclopediaServiceTest {

    private static final int GOBBALL = 101;
    private static final int WOOL = 384;
    private static final int HAT = 2411;
    private static final int CAPE = 2414;

    private final AtomicInteger loads = new AtomicInteger();
    private final EncyclopediaService service = new EncyclopediaService(this::snapshot, new Texts());

    private Snapshot snapshot() {
        loads.incrementAndGet();
        return new Snapshot(
                List.of(new MonsterRow(GOBBALL, "Bouftou", 1566, 10, 20, List.of(grade(1, 1), grade(2, 3))),
                        new MonsterRow(102, "Bouftou Royal", 0, 0, 0, List.of(grade(1, 40))),
                        new MonsterRow(31, "Larve Bleue", 0, 0, 0, List.of(grade(1, 2))),
                        new MonsterRow(999, "Sans grade", 0, 0, 0, List.of())),
                List.of(new ItemTypeRow(10, 10, "Chapeau"), new ItemTypeRow(17, 11, "Cape"),
                        new ItemTypeRow(15, 9, "Laine"), new ItemTypeRow(99, 9, "Vide")),
                List.of(new ItemRow(WOOL, "Laine de Bouftou", 15, 1, 1, 10, "", List.of()),
                        new ItemRow(HAT, "Coiffe du Bouftou", 10, 10, 5, 100, "CS>10&PL>9|PG=8&Ps=1",
                                List.of(new EffectRow(118, 5, 10), new EffectRow(777, 1, 1))),
                        new ItemRow(CAPE, "Cape Bouffante", 17, 12, 5, 100, "", List.of())),
                List.of(new SetRow(1, "Panoplie du Bouftou", List.of(HAT, CAPE, 77777),
                        Map.of(2, List.of(new EffectRow(118, 5, 5))))),
                List.of(new DropRow(GOBBALL, WOOL, 70, 0, 0), new DropRow(GOBBALL, HAT, 0.5, 100, 1),
                        new DropRow(GOBBALL, 77777, 1, 0, 0)),
                List.of(new IngredientRow(HAT, WOOL, 10)),
                Map.of(HAT, "Tailleur"),
                List.of(new SpawnRow(GOBBALL, 2, "Prairie"), new SpawnRow(GOBBALL, 1, "Champs d'Astrub")),
                List.of(new DungeonRow(6, "Donjon Bouftou", 30, false, WOOL, new PlaceRow(4, -7, "Le berceau"),
                                List.of(102), List.of(List.of(GOBBALL), List.of(GOBBALL, 102))),
                        new DungeonRow(37, "Donjon des Champs", 20, true, 0, new PlaceRow(0, 0, "Champs"),
                                List.of(31, GOBBALL), List.of(List.of(31)))));
    }

    private static GradeRow grade(int grade, int level) {
        return new GradeRow(grade, level, 10 * level, 4, 3, 5, 20, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5, 6, 7);
    }

    @Test
    void searchesMonstersWithoutCaringAboutCaseOrAccentsAndByFamily() {
        Page<MonsterSummary> found = service.monsters("BOUFTÔU", "", 1);
        assertThat(found.results()).extracting(MonsterSummary::name).containsExactly("Bouftou", "Bouftou Royal");
        assertThat(found.results().getFirst()).isEqualTo(new MonsterSummary(GOBBALL, "Bouftou", "Bouftous", 1, 3,
                "artworks/1566"));

        assertThat(service.monsters("", "Larves", 1).results()).extracting(MonsterSummary::id).containsExactly(31);
        assertThat(service.monsters("", "", 1).total()).as("un monstre sans grade est laissé de côté").isEqualTo(3);
        assertThat(service.filters().monsterFamilies()).containsExactly("Bouftous", "Larves");
    }

    @Test
    void showsAMonsterWithItsGradesLootAndZones() {
        MonsterSheet gobball = service.monster(GOBBALL).orElseThrow();
        assertThat(gobball.grades()).hasSize(2);
        assertThat(gobball.grades().getFirst().resistances()).containsExactly(1, 2, 3, 4, 5);
        assertThat(gobball.drops()).extracting(Drop::itemName).containsExactly("Laine de Bouftou", "Coiffe du Bouftou");
        assertThat(gobball.areas()).containsExactly("Champs d'Astrub", "Prairie");
        assertThat(service.monster(12345)).isEmpty();
    }

    @Test
    void showsAnItemWithEffectsConditionsSetRecipeAndLoot() {
        ItemSheet hat = service.item(HAT).orElseThrow();
        assertThat(hat.type()).isEqualTo("Chapeau");
        assertThat(hat.effects()).containsExactly("+5 à 10 en force");
        assertThat(hat.conditions()).containsExactly("Force > 10", "Niveau > 9 ou Classe : Iop",
                "Alignement : Bonta");
        assertThat(hat.set()).isEqualTo(new Link(1, "Panoplie du Bouftou", ""));
        assertThat(hat.recipe().job()).isEqualTo("Tailleur");
        assertThat(hat.recipe().ingredients()).singleElement()
                .satisfies(ingredient -> assertThat(ingredient.quantity()).isEqualTo(10));
        assertThat(hat.droppedBy()).extracting(Drop::monsterName).containsExactly("Bouftou");
        assertThat(hat.description()).isEqualTo("Description 2411");

        ItemSheet wool = service.item(WOOL).orElseThrow();
        assertThat(wool.usedIn()).containsExactly(new Link(HAT, "Coiffe du Bouftou", "items/2411"));
        assertThat(wool.recipe()).isNull();
    }

    @Test
    void filtersItemsByTypeAndLevelSortedByLevel() {
        assertThat(service.items("", null, 0, 0, 1).results()).extracting(ItemSummary::id)
                .containsExactly(WOOL, HAT, CAPE);
        assertThat(service.items("", 10, 0, 0, 1).results()).extracting(ItemSummary::id).containsExactly(HAT);
        assertThat(service.items("", null, 5, 11, 1).results()).extracting(ItemSummary::id).containsExactly(HAT);
        assertThat(service.filters().itemTypes()).extracting(type -> type.name() + "/" + type.category())
                .as("un type sans objet n'est pas proposé")
                .containsExactly("Cape/Équipements", "Chapeau/Équipements", "Laine/Ressources");
    }

    @Test
    void showsASetWithItsKnownItemsAndBonuses() {
        ItemSetSheet set = service.set(1).orElseThrow();
        assertThat(set.items()).extracting(ItemSummary::id).containsExactly(HAT, CAPE);
        assertThat(set.level()).isEqualTo(12);
        assertThat(set.bonuses()).singleElement().satisfies(bonus -> {
            assertThat(bonus.itemCount()).isEqualTo(2);
            assertThat(bonus.effects()).containsExactly("+5 en force");
        });
        assertThat(service.sets("bouftou", 1).results()).singleElement()
                .satisfies(summary -> assertThat(summary.itemCount()).isEqualTo(2));
    }

    @Test
    void givesTheImageOfEveryItemAndMonsterItShows() {
        ItemSheet hat = service.item(HAT).orElseThrow();
        assertThat(hat.image()).isEqualTo("items/2411");
        assertThat(hat.recipe().ingredients().getFirst().image()).isEqualTo("items/" + WOOL);
        assertThat(hat.droppedBy().getFirst().monsterImage()).isEqualTo("artworks/1566");
        assertThat(service.monster(GOBBALL).orElseThrow().image()).isEqualTo("artworks/1566");
        assertThat(service.monster(GOBBALL).orElseThrow().drops().getFirst().itemImage()).isEqualTo("items/" + WOOL);
        assertThat(service.item(CAPE).orElseThrow().image()).as("un objet sans dessin").isEmpty();
        assertThat(service.set(1).orElseThrow().items()).extracting(ItemSummary::image)
                .containsExactly("items/2411", "");
        assertThat(service.sets("", 1).results().getFirst().images()).containsExactly("items/2411");
    }

    @Test
    void paginatesAndReadsTheDatabaseOnce() {
        List<ItemRow> many = new ArrayList<>();
        for (int id = 1; id <= 120; id++) {
            many.add(new ItemRow(id, "Objet " + id, 15, 1, 1, 1, "", List.of()));
        }
        EncyclopediaSource source = () -> new Snapshot(List.of(), List.of(new ItemTypeRow(15, 9, "Laine")), many,
                List.of(), List.of(), List.of(), Map.of(), List.of(), List.of());
        EncyclopediaService paged = new EncyclopediaService(source, new Texts());
        Page<ItemSummary> last = paged.items("", null, 0, 0, 3);
        assertThat(last.page()).isEqualTo(3);
        assertThat(last.pageCount()).isEqualTo(3);
        assertThat(last.total()).isEqualTo(120);
        assertThat(last.results()).hasSize(20);
        assertThat(paged.items("", null, 0, 0, 99).page()).isEqualTo(3);

        service.monsters("", "", 1);
        service.items("", null, 0, 0, 1);
        assertThat(loads).hasValue(1);
    }

    @Test
    void searchesDungeonsByNameOrBossFromTheEasiestToTheHardest() {
        assertThat(service.dungeons("", 1).results()).extracting(DungeonSummary::name)
                .containsExactly("Donjon des Champs", "Donjon Bouftou");
        assertThat(service.dungeons("larve", 1).results()).extracting(DungeonSummary::id).containsExactly(37);
        assertThat(service.dungeons("royal", 1).results()).singleElement().satisfies(dungeon ->
                assertThat(dungeon.bosses()).containsExactly(new DungeonMonster(102, "Bouftou Royal", "", 40, 40)));
    }

    @Test
    void aDungeonSheetTellsItsKeyItsRoomsAndWhatTheBossLeaves() {
        DungeonSheet gobballs = service.dungeon(6).orElseThrow();
        assertThat(gobballs.key().name()).isEqualTo("Laine de Bouftou");
        assertThat(gobballs.keyRecipe()).isNull();
        assertThat(gobballs.entrance()).isEqualTo(new Place(4, -7, "Le berceau"));
        assertThat(gobballs.rooms()).hasSize(2);
        assertThat(gobballs.rooms().getLast()).extracting(DungeonMonster::name).as("le plus fort d'abord")
                .containsExactly("Bouftou Royal", "Bouftou");

        DungeonSheet fields = service.dungeon(37).orElseThrow();
        assertThat(fields.key()).isNull();
        assertThat(fields.freeOrder()).isTrue();
        assertThat(fields.drops()).extracting(Drop::itemName).contains("Laine de Bouftou");
        assertThat(service.dungeon(1)).isEmpty();
    }

    @Test
    void theKeyAndTheBossLeadToTheDungeon() {
        assertThat(service.item(WOOL).orElseThrow().opens()).containsExactly(new Link(6, "Donjon Bouftou", ""));
        assertThat(service.item(HAT).orElseThrow().opens()).isEmpty();
        assertThat(service.monster(102).orElseThrow().bossOf()).extracting(Link::id).containsExactly(6);
        assertThat(service.monster(GOBBALL).orElseThrow().bossOf()).extracting(Link::id).containsExactly(37);
    }

    private static final class Texts implements EncyclopediaTexts {

        @Override
        public Optional<String> effect(int effectId, int min, int max) {
            if (effectId != 118) {
                return Optional.empty();
            }
            return Optional.of(max > min ? "+" + min + " à " + max + " en force" : "+" + min + " en force");
        }

        @Override
        public Optional<String> itemDescription(int itemId) {
            return Optional.of("Description " + itemId);
        }

        @Override
        public Optional<String> monsterFamily(int monsterId) {
            return switch (monsterId) {
                case GOBBALL, 102 -> Optional.of("Bouftous");
                case 31 -> Optional.of("Larves");
                default -> Optional.empty();
            };
        }

        @Override
        public Optional<String> itemImage(int itemId) {
            return itemId == CAPE ? Optional.empty() : Optional.of("items/" + itemId);
        }
    }
}
