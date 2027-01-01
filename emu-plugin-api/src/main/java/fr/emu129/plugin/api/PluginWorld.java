package fr.emu129.plugin.api;

import java.util.List;
import java.util.function.Supplier;

import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.scene.ExitGuard;
import fr.emu129.domain.scene.NpcVeil;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.MapPosition;

/**
 * Ce qu'un plugin ajoute au monde de ce serveur : des objets, des PNJ et leurs dialogues, des quêtes, des cartes et des
 * sorties de carte. Le plugin en donne aussi les textes. Un numéro déjà pris par un autre plugin est refusé par une
 * {@link IllegalArgumentException}.
 */
public interface PluginWorld {

    /** @param useActions ce que fait l'objet quand on l'utilise ; vide s'il ne s'utilise pas */
    void addItem(ItemTemplate item, List<UseAction> useActions);

    /** Ce que vaut un de ces objets entre joueurs. Les bots s'y fient ; sans valeur, ils n'en font pas commerce. */
    void addWorth(int itemId, long kamas);

    /** Dit où s'utilise un objet, du plugin ou du jeu, et ce qu'on répond au joueur qui n'en fait rien. */
    void addUseRule(int itemId, UseRule rule);

    void addNpc(NpcTemplate npc);

    /** Place un PNJ, du plugin ou du jeu, sur une carte. */
    void placeNpc(NpcSpawn spawn);

    /** Retire le PNJ que le jeu place ici ; il garde ses autres places. */
    void removeNpc(MapPosition position);

    /** Ce que ce PNJ échange à sa table de troc, en plus de ce que le jeu lui fait proposer. */
    void addBarters(int npcTemplateId, List<NpcBarter> barters);

    /** Ce que ce PNJ vend contre des jetons, à son étal. Le PNJ doit proposer d'acheter (action 1 de ses textes). */
    void addTokenSales(int npcTemplateId, List<NpcTokenSale> sales);

    void addQuestion(NpcQuestion question);

    /**
     * Une question qui dépend de l'état du serveur : refaite chaque fois qu'un PNJ la pose, avec toujours ce numéro.
     */
    void addQuestion(int id, Supplier<NpcQuestion> question);

    void addAnswer(NpcAnswer answer);

    void addQuest(Quest quest);

    /** Ouvre une sortie de carte, à la place de celle que le jeu aurait sur la même cellule. */
    void addExit(Teleporter exit);

    /** N'ouvre la sortie de cette cellule qu'à ceux que {@code guard} laisse passer. */
    void guardExit(MapPosition location, ExitGuard guard);

    /** Suit les pas des joueurs sur cette carte ; un seul par carte. */
    void watchSteps(int mapId, StepWatcher watcher);

    /**
     * Suit ceux qui touchent cet objet du décor : il répond à la place du jeu. Le dessin de l'objet doit être de ceux que le
     * client sait toucher, et sa cellule le permettre.
     */
    void watchTouch(MapPosition object, TouchWatcher watcher);

    /** Cache les PNJ de ce modèle aux joueurs que {@code veil} désigne, dès leur prochaine arrivée ou fin de combat. */
    void veilNpc(int npcTemplateId, NpcVeil veil);

    /** Laisse les bots livrer les combats de cette tour ; une seule par serveur. */
    void openToBots(BotTower tower);

    /** Ajoute une carte, ou redessine celle du jeu qui porte ce numéro. */
    void addMap(AddedMap map);
}
