package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.emu129.infrastructure.lang.script.Expression.BooleanValue;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.ObjectLiteral;
import fr.emu129.infrastructure.lang.script.Expression.Property;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.Statement;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;
import fr.emu129.infrastructure.lang.script.Statement.SetVariable;
import fr.emu129.infrastructure.lang.script.SwfScriptReader;

class LangFilesTest {

    private static final ServerIdentity SERVER = new ServerIdentity(1, "Mon serveur", "Rien que pour moi",
            ServerType.CLASSIC, "https://example.org");
    private static final Pattern ENTRY = Pattern.compile("([A-Za-z]+),fr,(\\d+)");

    @TempDir
    Path directory;

    private Path text;
    private LangFiles lang;

    @BeforeEach
    void setUp() throws IOException {
        text = Files.createDirectories(directory.resolve("lang").resolve("text"));
        Files.writeString(directory.resolve("lang").resolve("versions_fr.txt"),
                "&f=guilds,fr,93|servers,fr,282|shortcuts,fr,226|");
        Files.writeString(text.resolve("servers_fr.txt"), "SR = new Array();\nSR[601] = {n: \"Eratz\"};\n");
        Files.writeString(text.resolve("guilds_fr.txt"), "GU = new Object();\n");
        Files.writeString(text.resolve("extra_fr.txt"), "// ajouté à la main\nEX = 1;\n");
        lang = new LangFiles(directory, SERVER);
    }

    @Test
    void announcesFilesInAnkamaOrderThenAddedOnesAndSkipsMissingOnes() {
        assertThat(names()).containsExactly("guilds", "servers", "extra");
    }

    @Test
    void servesTheFilesTheServerWritesItself() {
        LangFiles written = new LangFiles(directory, "Mon serveur", List.of(SERVER), Map.of("stats", () -> "ST = 1;\n"));

        Matcher entry = ENTRY.matcher(written.versions("fr").orElseThrow());
        int version = 0;
        while (entry.find()) {
            version = entry.group(1).equals("stats") ? Integer.parseInt(entry.group(2)) : version;
        }

        assertThat(LangSource.toText(written.swf("stats", "fr", version).orElseThrow())).isEqualTo("ST = 1;\n");
        assertThat(lang.swf("stats", "fr", version)).isEmpty();
    }

    @Test
    void anotherBankCompletesTheTextsWithoutChangingTheFirstOne() {
        int before = version("extra");
        LangFiles bank = lang.completedWith((file, language) -> file.equals("extra") ? "EY = \"" + language + "\";\n" : "");
        int completed = version(bank, "extra");

        assertThat(LangSource.toText(bank.swf("extra", "fr", completed).orElseThrow()))
                .isEqualTo("EX = 1;\nEY = \"fr\";\n");
        assertThat(version(bank, "guilds")).isEqualTo(version("guilds"));
        assertThat(version("extra")).isEqualTo(before).isNotEqualTo(completed);
    }

    @Test
    void theAdditionsOfABankComeInOneFileWithTheirEmptyTables() throws IOException {
        Files.writeString(text.resolve("guilds_fr.txt"), "GU = new Object();\nGU.x = new Array();\nGU.x[1] = 1;\n");
        LangFiles bank = lang.completedWith((file, language) -> switch (file) {
            case "guilds" -> "GU.x[2] = \"${server.name}\";";
            case "extra" -> "EY = 2;\n";
            default -> "";
        });

        assertThat(LangSource.toText(bank.additionsSwf("fr").orElseThrow()))
                .contains("GU = new Object();\nGU.x = new Array();\nGU.x[2] = \"", "EY = 2;\n")
                .doesNotContain("${", "GU.x[1]", "EX = 1");
        assertThat(LangSource.toText(lang.additionsSwf("fr").orElseThrow())).isEmpty();
        assertThat(lang.additionsSwf("../fr")).isEmpty();
    }

    @Test
    void theAdditionsOfABankAreCompiledAgainOnlyWhenATextChanges() throws IOException {
        Path guilds = text.resolve("guilds_fr.txt");
        Files.writeString(guilds, "GU = new Object();\n");
        AtomicReference<String> added = new AtomicReference<>("GU.a = 1;");
        LangFiles bank = lang.completedWith((file, language) -> file.equals("guilds") ? added.get() : "");

        byte[] first = bank.additionsSwf("fr").orElseThrow();
        assertThat(bank.additionsSwf("fr").orElseThrow()).isSameAs(first);

        added.set("GU.a = 2;");
        assertThat(LangSource.toText(bank.additionsSwf("fr").orElseThrow())).contains("GU.a = 2;");

        Files.writeString(guilds, "GU = new Array();\n");
        Files.setLastModifiedTime(guilds, FileTime.fromMillis(1));
        assertThat(LangSource.toText(bank.additionsSwf("fr").orElseThrow())).contains("GU = new Array();");
    }

    @Test
    void versionFollowsTheTextSoThatTheClientReloadsAModifiedFile() throws IOException {
        int before = version("guilds");
        assertThat(before).isGreaterThanOrEqualTo(10_000);

        Files.writeString(text.resolve("guilds_fr.txt"), "GU = new Object();\nGU.x = 1;\n");

        assertThat(version("guilds")).isNotEqualTo(before);
        assertThat(lang.swf("guilds", "fr", before)).isEmpty();
        assertThat(statements("guilds")).contains(new SetVariable("VERSION", new IntegerValue(version("guilds"))));
    }

    @Test
    void serverListVersionChangesWithTheServerName() {
        LangFiles renamed = new LangFiles(directory, new ServerIdentity(1, "Autre nom", "", ServerType.CLASSIC,
                "https://example.org"));

        assertThat(renamed.versions("fr").orElseThrow()).isNotEqualTo(lang.versions("fr").orElseThrow());
    }

    @Test
    void compiledFileHasTheCommonLinesAndTheText() {
        List<Statement> statements = statements("extra");

        assertThat(statements.getFirst()).isEqualTo(new SetVariable("FILE_BEGIN",
                new BooleanValue(true)));
        assertThat(statements).contains(new SetVariable("EX", new IntegerValue(1)));
        assertThat(statements.getLast()).isEqualTo(new SetVariable("FILE_END",
                new BooleanValue(true)));
    }

    @Test
    void serverListGetsOurEntryAfterAnkamaOnes() {
        List<Statement> statements = statements("servers");

        SetMember ours = statements.stream().filter(SetMember.class::isInstance).map(SetMember.class::cast)
                .filter(set -> set.key().equals(new IntegerValue(1))).findFirst().orElseThrow();
        assertThat(ours.target()).isEqualTo(new Variable("SR"));
        assertThat(((ObjectLiteral) ours.value()).properties())
                .contains(new Property(new StringValue("n"), new StringValue("Mon serveur")),
                        new Property(new StringValue("d"), new StringValue("Rien que pour moi")),
                        new Property(new StringValue("l"), new StringValue("fr")));
        assertThat(statements.indexOf(ours)).isEqualTo(statements.size() - 2);
    }

    @Test
    void textsGetTheNameAndTheWebsiteOfTheServer() throws IOException {
        Files.writeString(text.resolve("extra_fr.txt"),
                "LOGIN_ACCOUNT = \"Compte ${server.name}\";\nLINK = \"${server.website}/account/\";\n");
        LangFiles quoted = new LangFiles(directory, new ServerIdentity(1, "Le \"Bouftou\" \\o/", "",
                ServerType.CLASSIC, "https://example.org"));
        int version = version(quoted, "extra");

        assertThat(SwfScriptReader.read(quoted.swf("extra", "fr", version).orElseThrow())).contains(
                new SetVariable("LOGIN_ACCOUNT", new StringValue("Compte Le \"Bouftou\" \\o/")),
                new SetVariable("LINK", new StringValue("https://example.org/account/")));
        assertThat(version(lang, "extra")).isNotEqualTo(version);
    }

    @Test
    void everyServerHasItsEntryAndTheCommonNameIsInTheTexts() throws IOException {
        Files.writeString(text.resolve("extra_fr.txt"), "LOGIN_ACCOUNT = \"Compte ${server.name}\";\n");
        LangFiles both = new LangFiles(directory, "Royaume", List.of(SERVER,
                new ServerIdentity(22, "Rapide", "", ServerType.TEMPORIS, "https://example.org")), Map.of());

        assertThat(SwfScriptReader.read(both.swf("servers", "fr", version(both, "servers")).orElseThrow()))
                .filteredOn(SetMember.class::isInstance).hasSize(3)
                .last().extracting(set -> ((ObjectLiteral) ((SetMember) set).value()).properties()).asInstanceOf(LIST)
                .contains(new Property(new StringValue("t"), new IntegerValue(6)));
        assertThat(SwfScriptReader.read(both.swf("extra", "fr", version(both, "extra")).orElseThrow()))
                .contains(new SetVariable("LOGIN_ACCOUNT", new StringValue("Compte Royaume")));
    }

    @Test
    void ignoresOtherVersionsUnknownFilesAndLanguages() {
        assertThat(lang.swf("guilds", "fr", 93)).isEmpty();
        assertThat(lang.swf("shortcuts", "fr", version("guilds"))).isEmpty();
        assertThat(lang.swf("../guilds", "fr", version("guilds"))).isEmpty();
        assertThat(lang.versions("de")).contains("&f=");
        assertThat(lang.versions("../x")).isEmpty();
    }

    private List<Statement> statements(String name) {
        return SwfScriptReader.read(lang.swf(name, "fr", version(name)).orElseThrow());
    }

    private List<String> names() {
        return ENTRY.matcher(lang.versions("fr").orElseThrow()).results().map(result -> result.group(1)).toList();
    }

    private int version(String name) {
        return version(lang, name);
    }

    private static int version(LangFiles files, String name) {
        Matcher entry = ENTRY.matcher(files.versions("fr").orElseThrow());
        while (entry.find()) {
            if (entry.group(1).equals(name)) {
                return Integer.parseInt(entry.group(2));
            }
        }
        throw new AssertionError(name + " not announced");
    }
}
