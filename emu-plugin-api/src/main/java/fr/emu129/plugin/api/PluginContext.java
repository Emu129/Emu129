package fr.emu129.plugin.api;

/** Ce que le serveur met à disposition d'un plugin. S'enrichira à chaque étape (commandes, cartes, combat). */
public interface PluginContext {

    EventSubscriptions events();

    /** Réglages du plugin : {@code emu.plugins.settings.<id>.*} dans application.yml. */
    PluginSettings settings();
}
