package fr.emu129.bootstrap.config;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.core.env.Environment;

import fr.emu129.infrastructure.lang.ServerType;

/**
 * Un serveur de jeu de la liste {@code emu.servers}. Ce qu'il ne dit pas vient des réglages généraux.
 *
 * @param id    identifiant annoncé au client, différent pour chaque serveur
 * @param type  type affiché dans la liste des serveurs ; il ne change aucune règle
 * @param port  port de jeu, différent pour chaque serveur
 * @param save  sa sauvegarde ; vide : la base principale, qu'un seul serveur peut prendre
 * @param rules règles qui lui sont propres, avec les mêmes noms que sous {@code emu} : {@code fights.drop-rate}…
 */
record DeclaredServer(
        Integer id,
        @DefaultValue("") String name,
        @DefaultValue("") String description,
        @DefaultValue("") String image,
        @DefaultValue("classic") ServerType type,
        Integer port,
        @DefaultValue Save save,
        @DefaultValue Map<String, String> rules) {

    /** Ce qu'il n'annonce pas lui-même vient des réglages généraux. */
    DeclaredServer announcedLike(Environment general) {
        return new DeclaredServer(id, firstSet(name, general.getProperty("emu.server.name", "")),
                firstSet(description, general.getProperty("emu.server.description", "")),
                firstSet(image, general.getProperty("emu.server.image", "")), type, port, save, rules);
    }

    /** Les plugins de ses règles : la liste {@code plugins.enabled}. */
    Set<String> plugins() {
        Map<String, String> named = rules.entrySet().stream()
                .collect(Collectors.toMap(rule -> DeclaredServerSettings.indexed(rule.getKey()), Map.Entry::getValue));
        return new Binder(new MapConfigurationPropertySource(named))
                .bind("plugins.enabled", Bindable.setOf(String.class)).orElse(Set.of());
    }

    private static String firstSet(String own, String general) {
        return own.isEmpty() ? general : own;
    }

    /**
     * @param url    adresse JDBC d'une base à part
     * @param schema ou bien un schéma de la base PostgreSQL principale, créé au premier lancement
     */
    record Save(
            @DefaultValue("") String url,
            @DefaultValue("") String username,
            @DefaultValue("") String password,
            @DefaultValue("") String schema) {

        SaveLocation locate(SaveLocation main) {
            if (!schema.isEmpty()) {
                return main.inSchema(schema);
            }
            return url.isEmpty() ? main : main.elsewhere(url, username, password);
        }

        @Override
        public String toString() {
            return "Save[url=" + url + ", schema=" + schema + "]";
        }
    }

    /** Les réglages qu'un serveur peut avoir à lui : un autre nom est une faute de frappe, refusée au démarrage. */
    record Rules(
            EmuProperties.Characters characters,
            EmuProperties.Fights fights,
            EmuProperties.Drops drops,
            EmuProperties.Jobs jobs,
            EmuProperties.Guilds guilds,
            EmuProperties.Archmonsters archmonsters,
            EmuProperties.Zaaps zaaps,
            EmuProperties.Vip vip,
            EmuProperties.DutyFree dutyFree,
            EmuProperties.Events events,
            EmuProperties.Plugins plugins,
            Welcome game) {
    }

    record Welcome(String welcomeMessage, String welcomeColor) {
    }
}
