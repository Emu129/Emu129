package fr.emu129.plugin.api;

import java.util.Map;
import java.util.Optional;

/** Réglages d'un plugin, lus depuis la configuration sous forme de texte. */
public record PluginSettings(Map<String, String> values) {

    public static final PluginSettings EMPTY = new PluginSettings(Map.of());

    public PluginSettings {
        values = Map.copyOf(values);
    }

    public Optional<String> text(String key) {
        return Optional.ofNullable(values.get(key));
    }

    public int integer(String key, int defaultValue) {
        return text(key).map(String::trim).map(Integer::parseInt).orElse(defaultValue);
    }

    public double decimal(String key, double defaultValue) {
        return text(key).map(String::trim).map(Double::parseDouble).orElse(defaultValue);
    }

    public long longInteger(String key, long defaultValue) {
        return text(key).map(String::trim).map(Long::parseLong).orElse(defaultValue);
    }
}
