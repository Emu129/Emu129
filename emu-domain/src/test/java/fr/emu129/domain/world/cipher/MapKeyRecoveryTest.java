package fr.emu129.domain.world.cipher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MapKeyRecoveryTest {

    private final SyntheticMaps generator = new SyntheticMaps(42);
    private final MapKeyRecovery recovery = new MapKeyRecovery(trainedStatistics());

    private CellStatistics trainedStatistics() {
        CellStatistics.Builder statistics = CellStatistics.builder();
        for (int map = 0; map < 30; map++) {
            statistics.add(generator.cellData());
        }
        return statistics.build();
    }

    @ParameterizedTest
    @ValueSource(ints = {120, 149, 200, 260})
    void findsTheKeyOfAnUnknownMapFromItsFileAlone(int keyLength) {
        String key = generator.key(keyLength);
        String cells = generator.cellData();

        assertThat(recovery.recover(SyntheticMaps.encrypt(cells, key))).contains(key);
    }

    @Test
    void givesUpWhenNothingWasLearnt() {
        MapKeyRecovery untrained = new MapKeyRecovery(CellStatistics.builder().build());

        assertThat(untrained.recover(SyntheticMaps.encrypt(generator.cellData(), generator.key(150)))).isEmpty();
    }

    @Test
    void givesUpOnDataTooShortToHoldACompleteKey() {
        assertThat(recovery.recover(new byte[50])).isEmpty();
    }
}
