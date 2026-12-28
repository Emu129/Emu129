package fr.emu129.domain.npc;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;

/**
 * Jeu de la foire du Trool. Le client en joue lui-même le scénario (« data/tutorials »), puis annonce le résultat.
 *
 * @param scenarioId numéro du scénario du client
 * @param arena      carte où il se joue ; vide pour jouer sur place
 * @param exit       où revient le joueur une fois la partie finie ; vide pour le laisser là où il est
 * @param prizes     lots de chaque résultat ; un résultat absent ne rapporte rien
 */
public record Minigame(int scenarioId, Optional<MapPosition> arena, Optional<MapPosition> exit, List<Prize> prizes) {

    public Minigame {
        Objects.requireNonNull(arena, "arena");
        Objects.requireNonNull(exit, "exit");
        prizes = List.copyOf(prizes);
    }

    /** Ce que rapporte ce résultat. */
    public List<Prize> prizesFor(int outcome) {
        return prizes.stream().filter(prize -> prize.outcome() == outcome).toList();
    }

    /** @param outcome résultat annoncé par le client à la fin du scénario */
    public record Prize(int outcome, int itemTemplateId, int quantity) {

        public Prize {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }
}
