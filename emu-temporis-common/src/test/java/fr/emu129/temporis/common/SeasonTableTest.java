package fr.emu129.temporis.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Map;

import org.junit.jupiter.api.Test;

class SeasonTableTest {

    @Test
    void readsTheRowsByColumnName() {
        assertThat(SeasonTable.read(SeasonTableTest.class, "table.csv")).containsExactly(
                Map.of("id", "1", "name", "Épée", "effects", "damage:1-2"),
                Map.of("id", "2", "name", "Cape", "effects", ""));
    }

    @Test
    void refusesARowWithAMissingValue() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SeasonTable.read(SeasonTableTest.class, "broken_table.csv"))
                .withMessageContaining("broken_table.csv").withMessageContaining("1");
    }

    @Test
    void refusesATableWithoutColumn() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SeasonTable.read(SeasonTableTest.class, "empty_table.csv"))
                .withMessageContaining("empty_table.csv");
    }

    @Test
    void refusesAMissingTable() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SeasonTable.read(SeasonTableTest.class, "nowhere.csv"))
                .withMessageContaining("nowhere.csv");
    }
}
