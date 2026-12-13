package fr.emu129.core.plugin;

import fr.emu129.core.event.EventBus;

/** Ce que le serveur met à disposition des plugins. S'enrichira à chaque étape (commandes, carte, combat). */
public interface PluginContext {

    EventBus events();
}
