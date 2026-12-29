package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** Les textes de l'encyclopédie, tirés des sources lang du dépôt. */
class LangEncyclopediaTextsTest {

    private final LangEncyclopediaTexts texts = new LangEncyclopediaTexts(Path.of("..", "lang", "text"));

    @Test
    void composesEffectsLikeTheClient() {
        assertThat(LangEncyclopediaTexts.describe("+#1{~1~2 à }#2 en force", 5, 10)).hasValue("+5 à 10 en force");
        assertThat(LangEncyclopediaTexts.describe("+#1{~1~2 à }#2 en force", 7, 7)).hasValue("+7 en force");
        assertThat(LangEncyclopediaTexts.describe("+#1{~1~2 à }#2 en force", 7, 0)).hasValue("+7 en force");
        assertThat(LangEncyclopediaTexts.describe("#1{~1~2 à -}#2 PA", 1, 3)).hasValue("1 à -3 PA");
        assertThat(LangEncyclopediaTexts.describe("Consulter #3", 0, 0)).isEmpty();
        assertThat(LangEncyclopediaTexts.describe("null", 0, 0)).isEmpty();
    }

    @Test
    void readsTheRepositoryLangSources() {
        assertThat(texts.effect(118, 5, 10)).hasValue("+5 à 10 en force");
        assertThat(texts.effect(100, 1, 5)).hasValue("Dommages : 1 à 5 (neutre)");
        assertThat(texts.itemDescription(39)).hasValueSatisfying(text -> assertThat(text).contains("intelligence"));
        assertThat(texts.monsterFamily(31)).hasValue("Larves");
        assertThat(texts.effect(999_999, 1, 1)).isEmpty();
        assertThat(texts.itemImage(2411)).hasValue("items/16/41");
        assertThat(texts.itemImage(999_999)).isEmpty();
    }

    @Test
    void missingFilesGiveNothing() {
        LangEncyclopediaTexts empty = new LangEncyclopediaTexts(Path.of("does-not-exist"));
        assertThat(empty.effect(118, 1, 1)).isEmpty();
        assertThat(empty.monsterFamily(31)).isEmpty();
    }
}
