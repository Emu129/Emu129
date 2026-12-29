package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import fr.emu129.plugin.api.GamePlugin;

class ParchomancyPluginTest {

    @Test
    void theServerFindsTheSeasonByItsName() {
        assertThat(ServiceLoader.load(GamePlugin.class).stream().map(ServiceLoader.Provider::get))
                .singleElement()
                .satisfies(plugin -> {
                    assertThat(plugin).isInstanceOf(ParchomancyPlugin.class);
                    assertThat(plugin.id()).isEqualTo("parchomancy");
                });
    }

    @Test
    void bringsItsOwnTextsAndNothingForTheOtherFiles() {
        ParchomancyPlugin season = new ParchomancyPlugin();

        assertThat(season.texts("lang", "fr")).contains("TEMPORIS_2_NAME = \"Parchomancie\";\n").endsWith("\n");
        assertThat(season.texts("maps", "fr")).isEmpty();
        assertThat(season.texts("lang", "de")).isEmpty();
    }
}
