package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.infrastructure.lang.script.ScriptReader;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.SwfScriptReader;

/** Chaque source de lang/text, dans le dépôt, se compile et se relit sans rien perdre. */
class LangTextFilesTest {

    private static final Path TEXT = Path.of("..", "lang", "text");

    static Stream<Path> textFiles() throws IOException {
        try (Stream<Path> files = Files.list(TEXT)) {
            List<Path> list = files.filter(path -> path.toString().endsWith(".txt")).sorted().toList();
            assertThat(list).isNotEmpty();
            return list.stream();
        }
    }

    @ParameterizedTest
    @MethodSource("textFiles")
    void compilesWithoutLoss(Path file) throws IOException {
        String text = Files.readString(file);
        List<Statement> statements = ScriptReader.read(text);

        List<Statement> compiled = SwfScriptReader.read(LangSource.compile(text, 12_345));

        assertThat(compiled.subList(3, compiled.size() - 1)).isEqualTo(statements);
    }
}
