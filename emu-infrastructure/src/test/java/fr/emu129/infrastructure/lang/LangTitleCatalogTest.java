package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.emu129.domain.character.TitleTemplate;

class LangTitleCatalogTest {

    @TempDir
    Path directory;

    @Test
    void readsTheTitlesOfTheClient() {
        LangTitleCatalog catalog = LangTitleCatalog.french(Path.of("..", "lang"));

        assertThat(catalog.all()).hasSizeGreaterThanOrEqualTo(54);
        assertThat(catalog.find(1)).contains(new TitleTemplate(1, "Goule de %1", 16_777_215, 0));
        assertThat(catalog.find(8).orElseThrow().text()).isEqualTo("Pourfendeur de Bworker");
        assertThat(catalog.find(1).orElseThrow().needsParameter()).isTrue();
        assertThat(catalog.find(9999)).isEmpty();
    }

    @Test
    void readsTheFileAgainWhenItChanges() throws IOException {
        Path file = directory.resolve("titles_fr.txt");
        Files.writeString(file, "PT = new Object();\nPT[2] = {t: \"Vampyre\", c: 16777215, pt: 0};\n",
                StandardCharsets.UTF_8);
        LangTitleCatalog catalog = new LangTitleCatalog(file);
        assertThat(catalog.all()).extracting(TitleTemplate::id).containsExactly(2);

        Files.writeString(file, "PT = new Object();\nPT[2] = {t: \"Vampyre\", c: 16777215, pt: 0};\n"
                + "PT[100] = {t: \"Maître du jeu\", c: 16711680, pt: 0};\n", StandardCharsets.UTF_8);
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().plusSeconds(10)));

        assertThat(catalog.find(100)).contains(new TitleTemplate(100, "Maître du jeu", 0xFF0000, 0));
    }

    @Test
    void hasNoTitleWithoutTheFile() {
        assertThat(new LangTitleCatalog(directory.resolve("absent.txt")).all()).isEmpty();
    }
}
