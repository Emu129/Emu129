package fr.emu129.temporis.common;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.plugin.api.PluginPackets;

/**
 * Ce qu'une saison échange avec le client Retro. Chacune a son épisode, que le client met au début de ses messages
 * ({@code YT2|…}) : deux saisons ne reçoivent jamais ceux de l'autre.
 */
public final class SeasonChannel {

    private static final String SETTINGS = "tC";
    private static final String INFORMATION = "tI";
    private static final String EPISODE = "YT";

    private final PluginPackets packets;
    private final String prefix;
    private final String settings;

    private SeasonChannel(PluginPackets packets, int episode, Map<String, Integer> clientSettings) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.prefix = EPISODE + episode + '|';
        this.settings = SETTINGS + new TreeMap<>(clientSettings).entrySet().stream()
                .map(setting -> setting.getKey() + ';' + setting.getValue()).collect(Collectors.joining("|"));
    }

    /**
     * Ouvre une saison : chaque joueur l'apprend en entrant en jeu.
     *
     * @param episode        numéro de la saison dans le client
     * @param clientSettings réglages que le client lit pour cette saison
     */
    public static SeasonChannel open(PluginContext context, int episode, Map<String, Integer> clientSettings) {
        SeasonChannel channel = new SeasonChannel(context.packets(), episode, clientSettings);
        context.events().subscribe(PlayerEnteredGame.class, event -> channel.welcome(event.character().id()));
        return channel;
    }

    private void welcome(CharacterId player) {
        packets.send(player, settings);
        refresh(player);
    }

    /** Le client relit l'avancée de la saison, dont les Tempotons de son inventaire. */
    public void refresh(CharacterId player) {
        packets.send(player, INFORMATION);
    }

    /** Reçoit toutes les demandes de cette saison, sans leur préfixe. */
    public void receive(PluginPackets.Listener listener) {
        packets.receive(prefix, listener);
    }

    public void send(CharacterId player, String content) {
        packets.send(player, prefix + content);
    }
}
