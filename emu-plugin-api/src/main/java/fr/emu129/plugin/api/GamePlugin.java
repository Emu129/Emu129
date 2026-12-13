package fr.emu129.plugin.api;

/**
 * Un concept de gameplay. Découvert au démarrage par {@link java.util.ServiceLoader}
 * (fichier META-INF/services/fr.emu129.plugin.api.GamePlugin) et installé seulement
 * s'il figure dans {@code emu.plugins.enabled}.
 */
public interface GamePlugin {

    /** Identifiant court en kebab-case, repris dans la configuration. */
    String id();

    /** Une phrase qui dit ce que le plugin change. */
    String description();

    /** Appelé une seule fois, avant l'ouverture des serveurs. */
    void install(PluginContext context);
}
