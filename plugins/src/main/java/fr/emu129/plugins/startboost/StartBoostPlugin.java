package fr.emu129.plugins.startboost;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import fr.emu129.core.character.CharacterCreating;
import fr.emu129.core.plugin.EmuPlugin;
import fr.emu129.core.plugin.PluginContext;

/**
 * Exemple de plugin, désactivé par défaut pour rester fidèle au jeu :
 * les nouveaux personnages démarrent au niveau et avec les kamas choisis.
 *
 * <pre>
 * emu:
 *   plugins:
 *     start-boost:
 *       enabled: true
 *       level: 200
 *       kamas: 1000000
 * </pre>
 */
@Component
@ConditionalOnProperty(prefix = "emu.plugins.start-boost", name = "enabled", havingValue = "true")
public class StartBoostPlugin implements EmuPlugin {

    private static final Logger log = LoggerFactory.getLogger(StartBoostPlugin.class);

    private final int level;
    private final long kamas;

    public StartBoostPlugin(@Value("${emu.plugins.start-boost.level:200}") int level,
                            @Value("${emu.plugins.start-boost.kamas:1000000}") long kamas) {
        this.level = level;
        this.kamas = kamas;
    }

    @Override
    public String id() {
        return "start-boost";
    }

    @Override
    public String description() {
        return "Les nouveaux personnages démarrent niveau " + level + " avec " + kamas + " kamas.";
    }

    @Override
    public void register(PluginContext context) {
        context.events().subscribe(CharacterCreating.class, event -> {
            event.setLevel(level);
            event.setKamas(kamas);
            log.info("start-boost : {} démarre niveau {}", event.name(), level);
        });
    }
}
