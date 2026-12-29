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

    /**
     * Textes que le plugin ajoute à ceux du client, sur les seuls serveurs Temporis où il est activé. Le serveur de
     * connexion les demande sans installer le plugin.
     *
     * @param file     nom du fichier lang complété : {@code lang}, {@code spells}…
     * @param language langue du client : {@code fr}
     * @return des lignes à la syntaxe de lang/text, vide s'il n'ajoute rien à ce fichier
     */
    default String texts(String file, String language) {
        return "";
    }

    /** Appelé une seule fois, avant l'ouverture des serveurs. */
    void install(PluginContext context);
}
