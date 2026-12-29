package fr.emu129.temporis.common;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.plugin.api.EventSubscriptions;

/**
 * L'avancée d'un joueur dans la saison, que notre client montre derrière son bouton sablier. Le joueur la reçoit en
 * entrant en jeu, puis chaque fois que sa fenêtre la demande.
 */
public final class SeasonProgress {

    /** Le même mot dans les deux sens. Dofus Retro ne le connaît pas et l'ignore. */
    private static final String MESSAGE = "spg";

    private final SeasonChannel channel;
    private final String season;
    private final Function<CharacterId, List<Gauge>> gauges;

    private SeasonProgress(SeasonChannel channel, String season, Function<CharacterId, List<Gauge>> gauges) {
        this.channel = Objects.requireNonNull(channel, "channel");
        this.season = Objects.requireNonNull(season, "season");
        this.gauges = Objects.requireNonNull(gauges, "gauges");
    }

    /** @param season clé du texte qui nomme la saison */
    public static SeasonProgress open(SeasonChannel channel, EventSubscriptions events, String season,
                                      Function<CharacterId, List<Gauge>> gauges) {
        SeasonProgress progress = new SeasonProgress(channel, season, gauges);
        events.subscribe(PlayerEnteredGame.class, event -> progress.show(event.character().id()));
        return progress;
    }

    /** @return faux si ce message ne demande pas l'avancée */
    public boolean received(CharacterId player, String request) {
        boolean asked = request.equals(MESSAGE);
        if (asked) {
            show(player);
        }
        return asked;
    }

    private void show(CharacterId player) {
        channel.send(player, MESSAGE + season + gauges.apply(player).stream()
                .map(gauge -> "~" + gauge.text() + ';' + gauge.reached() + ';' + gauge.goal())
                .collect(Collectors.joining()));
    }

    /**
     * @param text clé du texte qui la nomme
     * @param goal ce qu'il faut pour la remplir
     */
    public record Gauge(String text, int reached, int goal) {
    }
}
