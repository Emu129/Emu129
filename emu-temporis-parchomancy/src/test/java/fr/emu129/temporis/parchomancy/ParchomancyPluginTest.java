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
        assertThat(season.texts("spells", "fr")).contains("n: \"Carquois magique\"");
        assertThat(season.texts("spells", "en")).isEmpty();
        assertThat(season.texts("effects", "fr")).contains("E[3000] = ");
        assertThat(season.texts("maps", "fr")).contains("n: \"Tour des défis\"");
        assertThat(season.texts("npc", "fr")).contains("n: \"Lazarus\"");
        assertThat(season.texts("audio", "fr")).isEmpty();
        assertThat(season.texts("lang", "de")).isEmpty();
    }
}
