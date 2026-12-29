package fr.emu129.plugin.api;

/** Ce que le serveur met à disposition d'un plugin. S'enrichira à chaque étape (cartes, combat). */
public interface PluginContext {

    EventSubscriptions events();

    /** Réglages du plugin : {@code emu.plugins.settings.<id>.*} dans application.yml. */
    PluginSettings settings();

    /** Messages échangés avec le client. */
    PluginPackets packets();

    /** Sorts ajoutés à ceux du jeu. */
    PluginSpells spells();

    /** Monstres ajoutés à ceux du jeu. */
    PluginMonsters monsters();

    /** Objets, PNJ, quêtes et sorties de carte ajoutés à ceux du jeu. */
    PluginWorld world();

    /** Où en est chaque personnage. */
    PluginPlayers players();

    /** Les règles du jeu que le plugin change. */
    PluginRules rules();

    /** Ce que le plugin retient de chaque personnage. */
    PluginStorage storage();

    /**
     * Ajoute une commande à la console des maîtres du jeu.
     *
     * @throws IllegalArgumentException si son nom est déjà pris
     */
    void addConsoleCommand(PluginCommand command);
}
