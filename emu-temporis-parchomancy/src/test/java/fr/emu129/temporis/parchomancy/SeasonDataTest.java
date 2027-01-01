package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.temporis.common.SeasonTable;
import fr.emu129.temporis.common.SpellEffectTable;

/** Les fichiers de la saison : complets, cohérents, et chaque donnée dit si elle est retrouvée ou inventée. */
class SeasonDataTest {

    private static final Path CLASSIC_SPELLS = Path.of("..", "lang", "text", "spells_fr.txt");
    private static final Path CLASSIC_ITEMS = Path.of("..", "lang", "text", "items_fr.txt");

    @Test
    void everyClassHasOnePassiveAndFourActives() {
        Map<String, List<String>> slots = read("class_spells.csv").stream().collect(Collectors.groupingBy(
                row -> row.get("breed"), Collectors.mapping(row -> row.get("slot"), Collectors.toList())));

        assertThat(slots).hasSize(12)
                .allSatisfy((breed, found) -> assertThat(found).containsExactly("0", "1", "2", "3", "4"));
    }

    @Test
    void activesHaveACostAndARange() {
        assertThat(read("class_spells.csv")).filteredOn(row -> !row.get("slot").equals("0")).allSatisfy(row -> {
            assertThat(row.get("ranks")).isIn("official", "deduced", "");
            for (int rank = 1; rank <= 3; rank++) {
                assertThat(SpellEffectTable.atRank(row.get("ap"), rank)).isBetween(1, 6);
                assertThat(SpellEffectTable.atRank(row.get("min_range"), rank)).isBetween(0,
                        SpellEffectTable.atRank(row.get("max_range"), rank));
            }
        });
    }

    @Test
    void everyClassSpellHasItsEffectsAndItsLooks() {
        List<String> ready = read("spell_effects.csv").stream().map(row -> row.get("spell")).distinct().toList();

        assertThat(read("spell_looks.csv")).extracting(row -> row.get("spell"))
                .containsExactlyInAnyOrderElementsOf(ready);
        assertThat(ready).containsAll(Stream.of("class_spells.csv", "learnable_spells.csv")
                .flatMap(file -> read(file).stream()).map(row -> row.get("id")).toList());
    }

    @Test
    void noSpellTakesTheIdentifierOfAnotherOne() throws IOException {
        List<String> ids = Stream.of("learnable_spells.csv", "class_spells.csv").flatMap(file -> read(file).stream())
                .map(row -> row.get("id")).toList();
        String classicSpells = Files.readString(CLASSIC_SPELLS);

        assertThat(ids).doesNotHaveDuplicates()
                .allSatisfy(id -> assertThat(classicSpells).doesNotContain("\nS[" + id + "] ="));
    }

    @Test
    void everyLearnableSpellHasItsEffectsAndTheirOrigin() throws IOException {
        String classicSpells = Files.readString(CLASSIC_SPELLS);

        assertThat(read("learnable_spells.csv")).hasSize(84).allSatisfy(row -> {
            assertThat(row.get("rarity")).isIn("common", "rare", "epic", "legendary");
            assertThat(row.get("rarity_from")).isIn("official", "capture", "found", "deduced", "invented");
            assertThat(row.get("origin")).isIn("page", "unknown", "event", "animation", "secret");
            assertThat(row.get("effects_from")).isIn("official", "capture", "found", "classic", "deduced", "invented");
            if (row.get("effects_from").equals("classic")) {
                assertThat(row.get("classic_spell")).isNotBlank();
            }
            if (!row.get("classic_spell").isEmpty()) {
                assertThat(classicSpells).contains("\nS[" + row.get("classic_spell") + "] =");
            }
        });
    }

    @Test
    void everyRarityHasItsPage() {
        assertThat(read("spell_pages.csv")).extracting(row -> row.get("rarity"))
                .containsExactly("common", "rare", "epic", "legendary");
        assertThat(read("spell_pages.csv")).extracting(row -> row.get("item") + ' ' + row.get("name"))
                .isEqualTo(read("season_items.csv").stream().filter(row -> row.get("kind").equals("page"))
                        .map(row -> row.get("id") + ' ' + row.get("name")).toList());
        assertThat(read("spell_pages.csv")).allSatisfy(row ->
                assertThat(Double.parseDouble(row.get("drop_percent"))).isBetween(0.01, 100.0));
    }

    @Test
    void aLegendarySpellHasASingleRank() {
        assertThat(read("spell_ranks.csv")).extracting(row -> row.get("copies_legendary"))
                .containsExactly("1", "", "");
        assertThat(read("learnable_spells.csv")).filteredOn(row -> row.get("rarity").equals("legendary"))
                .hasSize(6).allSatisfy(row -> assertThat(row.values()).noneMatch(value -> value.contains("/")));
    }

    @Test
    void everyDemonHasAPassiveAndTwoSpells() {
        assertThat(read("summons.csv")).filteredOn(row -> row.get("name").startsWith("Démon")).hasSize(4)
                .allSatisfy(row -> assertThat(row.get("spells").split(",")).hasSize(3).contains("20430"));
    }

    @Test
    void cendritoLooksLikeTheLittleChacha() {
        assertThat(SeasonSummons.read().monsters().keySet()).filteredOn(monster -> monster.id() == 20507)
                .singleElement().satisfies(monster -> assertThat(monster.gfxId()).isEqualTo(9001));
    }

    @Test
    void theTowerHasItsFortyTwoFloors() {
        assertThat(read("tower_floors.csv")).extracting(row -> row.get("floor"))
                .containsExactlyElementsOf(IntStream.rangeClosed(1, 42).mapToObj(String::valueOf).toList());
    }

    @Test
    void seasonItemsReuseThoseOfTheGameOrTakeAReservedIdentifier() throws IOException {
        String gameItems = Files.readString(CLASSIC_ITEMS);
        List<Map<String, String>> items = read("season_items.csv");

        assertThat(items).extracting(row -> row.get("id")).doesNotHaveDuplicates();
        assertThat(items).allSatisfy(row -> {
            boolean known = gameItems.contains("\nI.u[" + row.get("id") + "] =");
            assertThat(known).as(row.get("name")).isEqualTo(!row.get("game_item").isEmpty());
            if (known) {
                assertThat(row.get("game_item")).isEqualTo(row.get("id"));
            } else if (row.get("kind").equals("living")) {
                assertThat(Integer.parseInt(row.get("id"))).as("the number of the official client").isBetween(12935, 12937);
            } else {
                assertThat(Integer.parseInt(row.get("id"))).isBetween(20500, 20599);
            }
        });
    }

    private static List<Map<String, String>> read(String file) {
        return SeasonTable.read(ParchomancyPlugin.class, file);
    }
}
