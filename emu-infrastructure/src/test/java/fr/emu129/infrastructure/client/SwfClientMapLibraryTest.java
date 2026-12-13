package fr.emu129.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.Deflater;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SwfClientMapLibraryTest {

    private static final String CELLS_HEX = "0a1b".repeat(150);

    @TempDir
    Path folder;

    @Test
    void listsTheVersionOfEachMapKeepingTheMostRecentFile() throws IOException {
        Files.write(folder.resolve("7395_0706131721X.swf"), uncompressedSwf());
        Files.write(folder.resolve("7395_0908261118X.swf"), uncompressedSwf());
        Files.write(folder.resolve("7411_0706131721X.swf"), uncompressedSwf());
        Files.writeString(folder.resolve("readme.txt"), "not a map");

        assertThat(new SwfClientMapLibrary(folder).versions())
                .isEqualTo(Map.of(7395, "0908261118", 7411, "0706131721"));
    }

    @Test
    void readsTheEncryptedCellsOfACompressedFile() throws IOException {
        Files.write(folder.resolve("7411_0706131721X.swf"), compressedSwf());

        assertThat(new SwfClientMapLibrary(folder).encryptedCells(7411))
                .hasValueSatisfying(cells -> assertThat(cells).hasSize(300).startsWith(0x0a, 0x1b));
    }

    @Test
    void readsTheEncryptedCellsOfAnUncompressedFile() throws IOException {
        Files.write(folder.resolve("7411_0706131721X.swf"), uncompressedSwf());

        assertThat(new SwfClientMapLibrary(folder).encryptedCells(7411)).hasValueSatisfying(
                cells -> assertThat(cells).hasSize(300));
    }

    @Test
    void knowsNothingAboutAMapWithoutFile() {
        assertThat(new SwfClientMapLibrary(folder).encryptedCells(1)).isEmpty();
    }

    @Test
    void isUnavailableWhenNotConfiguredOrMissing() {
        assertThat(SwfClientMapLibrary.configured("").isAvailable()).isFalse();
        assertThat(SwfClientMapLibrary.configured(folder.resolve("missing").toString()).isAvailable()).isFalse();
        assertThat(SwfClientMapLibrary.configured(folder.toString()).isAvailable()).isTrue();
    }

    private static byte[] body() {
        // Autres chaînes hexadécimales plus courtes : seule la plus longue compte.
        return ("\u0000\u0001id=7411\u0000abc123\u0000" + CELLS_HEX + "\u0000ff\u0000")
                .getBytes(StandardCharsets.ISO_8859_1);
    }

    private static byte[] uncompressedSwf() {
        byte[] body = body();
        byte[] swf = new byte[8 + body.length];
        swf[0] = 'F';
        swf[1] = 'W';
        swf[2] = 'S';
        System.arraycopy(body, 0, swf, 8, body.length);
        return swf;
    }

    private static byte[] compressedSwf() {
        Deflater deflater = new Deflater();
        deflater.setInput(body());
        deflater.finish();
        ByteArrayOutputStream swf = new ByteArrayOutputStream();
        swf.writeBytes(new byte[] {'C', 'W', 'S', 6, 0, 0, 0, 0});
        byte[] buffer = new byte[1024];
        while (!deflater.finished()) {
            swf.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();
        return swf.toByteArray();
    }
}
