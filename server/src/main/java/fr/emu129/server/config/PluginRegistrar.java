package fr.emu129.server.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.core.event.EventBus;
import fr.emu129.core.plugin.EmuPlugin;
import fr.emu129.core.plugin.PluginContext;

/** Inscrit les plugins actifs auprès du cœur, avant l'ouverture des serveurs. */
@Component
public class PluginRegistrar implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(PluginRegistrar.class);

    private final List<EmuPlugin> plugins;
    private final EventBus events;

    public PluginRegistrar(List<EmuPlugin> plugins, EventBus events) {
        this.plugins = plugins;
        this.events = events;
    }

    @Override
    public void afterSingletonsInstantiated() {
        PluginContext context = () -> events;
        if (plugins.isEmpty()) {
            log.info("Aucun plugin actif : jeu fidèle à la 1.29.1");
        }
        for (EmuPlugin plugin : plugins) {
            plugin.register(context);
            log.info("Plugin actif : {} ({})", plugin.id(), plugin.description());
        }
    }
}
