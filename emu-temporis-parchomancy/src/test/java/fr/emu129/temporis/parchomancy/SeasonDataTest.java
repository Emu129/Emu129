package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** Les fichiers de la saison : complets, cohérents, et chaque donnée dit si elle est retrouvée ou inventée. */
class SeasonDataTest {

    private static final Path CLASSIC_SPELLS = Path.of("..", "lang", "text", "spells_fr.txt");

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
            assertThat(Integer.parseInt(row.get("ap"))).isBetween(1, 6);
            assertThat(Integer.parseInt(row.get("min_range"))).isBetween(0,
                    Integer.parseInt(row.get("max_range")));
            assertThat(row.get("effects")).isNotBlank();
        });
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

        assertThat(read("learnable_spells.csv")).hasSize(32).allSatisfy(row -> {
            assertThat(row.get("rarity")).isIn("common", "rare", "epic", "legendary");
            assertThat(row.get("rarity_from")).isIn("found", "invented");
            assertThat(row.get("effects_from")).isIn("found", "classic", "invented");
            if (row.get("classic_spell").isEmpty()) {
                assertThat(row.get("effects")).isNotBlank();
            } else {
                assertThat(classicSpells).contains("\nS[" + row.get("classic_spell") + "] =");
            }
        });
    }

    @Test
    void everyScrollGivesExactlyOneSpell() {
        assertThat(read("spell_scrolls.csv")).hasSize(4).allSatisfy(row -> assertThat(
                Stream.of("common", "rare", "epic", "legendary").mapToDouble(tier -> Double.parseDouble(row.get(tier)))
                        .sum()).isEqualTo(100));
    }

    @Test
    void theTowerHasItsFortyTwoFloors() {
        assertThat(read("tower_floors.csv")).extracting(row -> row.get("floor"))
                .containsExactlyElementsOf(IntStream.rangeClosed(1, 42).mapToObj(String::valueOf).toList());
    }

    private static List<Map<String, String>> read(String file) {
        try (InputStream input = SeasonDataTest.class.getResourceAsStream(file)) {
            assertThat(input).as(file).isNotNull();
            List<String[]> lines = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.startsWith("#")).map(line -> line.split(";", -1)).toList();
            String[] header = lines.getFirst();
            return lines.stream().skip(1).map(line -> {
                assertThat(line).as(String.join(";", line)).hasSameSizeAs(header);
                Map<String, String> row = new HashMap<>();
                for (int column = 0; column < header.length; column++) {
                    row.put(header[column], line[column]);
                }
                return row;
            }).toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
