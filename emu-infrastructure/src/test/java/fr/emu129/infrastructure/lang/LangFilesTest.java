package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LangFilesTest {

    private static final ServerIdentity SERVER = new ServerIdentity(1, "Mon serveur", "Rien que pour moi");

    @TempDir
    Path directory;

    private LangFiles lang;
    private int version;

    @BeforeEach
    void setUp() throws IOException {
        Path swf = Files.createDirectories(directory.resolve("lang").resolve("swf"));
        Files.writeString(directory.resolve("lang").resolve("versions_fr.txt"),
                "&f=guilds,fr,93|servers,fr,282|shortcuts,fr,226|npc,fr,494|");
        Files.write(swf.resolve("servers_fr_282.swf"), minimalSwf());
        Files.write(swf.resolve("guilds_fr_91.swf"), minimalSwf());
        Files.write(swf.resolve("guilds_fr_109.swf"), minimalSwf());
        Files.write(swf.resolve("shortcuts_fr_226.swf"), minimalSwf());
        lang = new LangFiles(directory, SERVER);
        version = new ServerListPatcher(SERVER).version();
    }

    @Test
    void announcesItsOwnServerListAndOnlyFilesThatExist() {
        // guilds 93 n'existe pas : la version 109 présente est annoncée, sinon le client s'arrête dessus.
        assertThat(lang.versions("fr"))
                .contains("&f=guilds,fr,109|servers,fr," + version + "|shortcuts,fr,226|npc,fr,494|");
    }

    @Test
    void versionChangesWithTheNameSoThatTheClientReloadsIt() {
        assertThat(new ServerListPatcher(new ServerIdentity(1, "Autre nom", "")).version()).isNotEqualTo(version);
    }

    @Test
    void serverListGetsOurEntryBeforeTheFirstFrame() {
        byte[] patched = lang.serverList("fr", version).orElseThrow();

        assertThat(new String(patched, 0, 3, StandardCharsets.US_ASCII)).isEqualTo("FWS");
        assertThat(ByteBuffer.wrap(patched, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt()).isEqualTo(patched.length);
        String content = new String(patched, StandardCharsets.UTF_8);
        assertThat(content).contains("Mon serveur", "Rien que pour moi", "rlng");
        assertThat(content.indexOf("Mon serveur")).isLessThan(patched.length - 4);
        assertThat(content).contains("VERSION");
    }

    @Test
    void ignoresOtherVersionsAndUnknownLanguages() {
        assertThat(lang.serverList("fr", 282)).isEmpty();
        assertThat(lang.versions("de")).isEmpty();
        assertThat(lang.versions("../x")).isEmpty();
    }

    /** En-tête FWS, cadre vide, un ShowFrame puis End. */
    private static byte[] minimalSwf() {
        ByteBuffer swf = ByteBuffer.allocate(8 + 1 + 4 + 2 + 2).order(ByteOrder.LITTLE_ENDIAN);
        swf.put((byte) 'F').put((byte) 'W').put((byte) 'S').put((byte) 6);
        swf.putInt(swf.capacity());
        swf.put((byte) 0);
        swf.putShort((short) 0x0C00).putShort((short) 1);
        swf.putShort((short) (1 << 6));
        swf.putShort((short) 0);
        return swf.array();
    }
}
