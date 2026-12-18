package fr.emu129.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

class AdminMenuFileTest {

    @TempDir
    Path client;

    @Test
    void writesTheBuiltInMenuNextToTheClient() {
        Path installed = new AdminMenuFile(client).install("");

        assertThat(installed).isEqualTo(client.resolve("menuadmin.xml"));
        assertThat(installed).hasBinaryContent(AdminMenuFile.builtInMenu());
        assertThat(client.resolve("menuadmin.xml.original")).doesNotExist();
    }

    @Test
    void keepsAnExistingMenuOnceAsOriginal() throws IOException {
        Files.writeString(client.resolve("menuadmin.xml"), "<menu>old</menu>");

        new AdminMenuFile(client).install("");
        new AdminMenuFile(client).install("");

        assertThat(client.resolve("menuadmin.xml")).hasBinaryContent(AdminMenuFile.builtInMenu());
        assertThat(client.resolve("menuadmin.xml.original")).hasContent("<menu>old</menu>");
    }

    @Test
    void installsAChosenMenu() throws IOException {
        Path mine = Files.writeString(client.resolve("mine.xml"), "<menu>mine</menu>");

        new AdminMenuFile(client).install(mine.toString());

        assertThat(client.resolve("menuadmin.xml")).hasContent("<menu>mine</menu>");
    }

    @Test
    void refusesAMissingClientFolder() {
        assertThatThrownBy(() -> new AdminMenuFile(client.resolve("nowhere")).install(""))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void builtInMenuIsWellFormedWithItemsUnderTheRoot() throws Exception {
        Document menu = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(AdminMenuFile.builtInMenu()));

        assertThat(menu.getDocumentElement().getTagName()).isEqualTo("menu");
        assertThat(menu.getElementsByTagName("item").getLength()).isGreaterThan(50);
    }
}
