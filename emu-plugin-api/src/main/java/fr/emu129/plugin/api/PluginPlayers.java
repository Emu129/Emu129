package fr.emu129.plugin.api;

import java.util.Map;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemConditions;

/** Ce qu'un plugin peut savoir d'un personnage. */
public interface PluginPlayers {

    /** Les quêtes qu'il a commencées, terminées ou non. */
    Set<Integer> startedQuests(CharacterId character);

    /** Les quêtes qu'il a terminées. */
    Set<Integer> finishedQuests(CharacterId character);

    /** Combien d'objets de ce modèle il a sur lui. */
    int carried(CharacterId character, int itemTemplateId);

    /** Ce qu'il porte : le modèle de l'objet de chaque emplacement occupé. */
    Map<EquipmentSlot, Integer> equipped(CharacterId character);

    /** Son niveau. */
    int level(CharacterId character);

    /** La somme des niveaux de ses métiers. */
    int jobLevels(CharacterId character);

    /** Vrai s'il remplit ces conditions, écrites comme celles d'un dialogue. */
    boolean meets(CharacterId character, ItemConditions conditions);

    /** Lui donne ces objets. */
    void give(CharacterId character, int itemTemplateId, int quantity);

    /** Lui prend ces objets, autant qu'il en a sur lui. */
    void take(CharacterId character, int itemTemplateId, int quantity);

    /** Le nom d'un personnage en jeu. */
    String nameOf(CharacterId character);

    /** Lui apprend ce sort, s'il ne le connaît pas déjà ; son jeu le lui dit. */
    void teach(CharacterId character, int spellId);

    /** Commence cette quête, s'il ne l'a pas déjà commencée. */
    void startQuest(CharacterId character, int questId);

    /** Remplit cet objectif d'une quête en cours. */
    void completeObjective(CharacterId character, int objectiveId);

    /**
     * Lui prend cette part de sa vie maximale, en pour cent, hors combat. Il lui reste toujours un point de vie.
     *
     * @return faux s'il n'avait pas assez de vie
     */
    boolean hurt(CharacterId character, int percent);

    /** Lui dit ce texte dans son tchat, à lui seul. */
    void tell(CharacterId character, String text);

    /** Montre ce texte dans le tchat de tous les joueurs en jeu. */
    void announce(String text);
}
