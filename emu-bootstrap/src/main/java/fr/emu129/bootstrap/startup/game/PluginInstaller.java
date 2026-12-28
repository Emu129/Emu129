package fr.emu129.bootstrap.startup.game;

import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.plugin.api.EventSubscriptions;
import fr.emu129.plugin.api.GamePlugin;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.plugin.api.PluginSettings;

/** Découvre les plugins présents et installe ceux listés dans {@code emu.plugins.enabled}. */
@Component
class PluginInstaller implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(PluginInstaller.class);

    private final EmuProperties properties;
    private final EventSubscriptions subscriptions;

    PluginInstaller(EmuProperties properties, EventSubscriptions subscriptions) {
        this.properties = properties;
        this.subscriptions = subscriptions;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Set<String> enabled = Set.copyOf(properties.plugins().enabled());
        List<GamePlugin> available = ServiceLoader.load(GamePlugin.class).stream().map(ServiceLoader.Provider::get).toList();
        Set<String> availableIds = available.stream().map(GamePlugin::id).collect(Collectors.toSet());
        enabled.stream().filter(id -> !availableIds.contains(id))
                .forEach(id -> LOGGER.warn("Plugin '{}' is enabled but not found", id));

        available.stream().filter(plugin -> enabled.contains(plugin.id())).forEach(this::install);
        if (enabled.isEmpty()) {
            LOGGER.info("No plugin enabled: vanilla 1.29.1 rules");
        }
    }

    private void install(GamePlugin plugin) {
        Map<String, String> settings = properties.plugins().settings().getOrDefault(plugin.id(), Map.of());
        PluginSettings pluginSettings = new PluginSettings(settings);
        plugin.install(new PluginContext() {
            @Override
            public EventSubscriptions events() {
                return subscriptions;
            }

            @Override
            public PluginSettings settings() {
                return pluginSettings;
            }
        });
        LOGGER.info("Plugin installed: {} ({})", plugin.id(), plugin.description());
    }
}
