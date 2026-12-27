package fr.emu129.application.port.in.guild;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.TaxCollector;

/**
 * Un percepteur tel que le montre la fenêtre de guilde.
 *
 * @param remaining   temps qu'il reste pour venir le défendre ; nul s'il n'est pas attaqué
 * @param recruitment temps qu'on a en tout pour venir
 */
public record TaxCollectorSheet(TaxCollector collector, State state, Duration remaining, Duration recruitment,
                                int maxDefenders, List<Defender> defenders, List<PlayerCharacter> attackers) {

    public enum State {
        COLLECTING,
        /** Attaqué : on peut encore s'inscrire pour le défendre. */
        ATTACKED,
        FIGHTING
    }

    /** @param priority il passe avant les autres : ils ne peuvent pas prendre sa place */
    public record Defender(PlayerCharacter character, boolean priority) {
        public Defender {
            Objects.requireNonNull(character, "character");
        }
    }

    public TaxCollectorSheet {
        Objects.requireNonNull(collector, "collector");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(remaining, "remaining");
        Objects.requireNonNull(recruitment, "recruitment");
        defenders = List.copyOf(defenders);
        attackers = List.copyOf(attackers);
    }
}
