package fr.emu129.core.plugin;

/**
 * Un concept de gameplay. Chaque plugin est un bean Spring activé par
 * {@code emu.plugins.<id>.enabled: true} dans application.yml ; au démarrage,
 * le serveur appelle {@link #register(PluginContext)} une seule fois.
 */
public interface EmuPlugin {

    /** Identifiant court, en kebab-case, repris dans la configuration. */
    String id();

    /** Une phrase qui dit ce que le plugin change. */
    String description();

    void register(PluginContext context);
}
