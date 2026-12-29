package fr.emu129.plugin.api;

import java.util.Set;

import fr.emu129.domain.character.CharacterId;

/** Ce qu'un plugin peut savoir d'un personnage. */
public interface PluginPlayers {

    /** Les quêtes qu'il a commencées, terminées ou non. */
    Set<Integer> startedQuests(CharacterId character);

    /** Les quêtes qu'il a terminées. */
    Set<Integer> finishedQuests(CharacterId character);

    /** Combien d'objets de ce modèle il a sur lui. */
    int carried(CharacterId character, int itemTemplateId);

    /** Le nom d'un personnage en jeu. */
    String nameOf(CharacterId character);

    /** Montre ce texte dans le tchat de tous les joueurs en jeu. */
    void announce(String text);
}
