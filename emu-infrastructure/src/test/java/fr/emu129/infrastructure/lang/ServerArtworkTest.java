package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerArtworkTest {

    @TempDir
    Path client;

    private Path artworks;

    @BeforeEach
    void setUp() throws IOException {
        artworks = Files.createDirectories(client.resolve("clips").resolve("artworks").resolve("servers"));
        Files.writeString(artworks.resolve("1.swf"), "jiva");
        Files.writeString(artworks.resolve("22.swf"), "other");
    }

    @Test
    void copiesAClientArtworkKeepingTheOriginal() throws IOException {
        new ServerArtwork(client).install(1, "22");

        assertThat(artworks.resolve("1.swf")).hasContent("other");
        assertThat(artworks.resolve("1.swf.original")).hasContent("jiva");
    }

    @Test
    void choosingTheServerOwnNumberAgainRestoresTheOriginal() throws IOException {
        new ServerArtwork(client).install(1, "22");
        new ServerArtwork(client).install(1, "1");

        assertThat(artworks.resolve("1.swf")).hasContent("jiva");
    }

    @Test
    void acceptsAPathToAnySwf() throws IOException {
        Path mine = Files.writeString(client.resolve("mine.swf"), "mine");

        new ServerArtwork(client).install(1, mine.toString());

        assertThat(artworks.resolve("1.swf")).hasContent("mine");
    }
}
