package fr.emu129.application.service.conquest;

import java.util.Objects;
import java.util.function.Predicate;

import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.npc.Vision;

/** Ce que voient les voyantes : le retour des monstres vaincus, et l'état des villages de conquête. */
public final class FortuneTelling {

    private final MapPopulations populations;
    private final Dominion dominion;
    private final VillageGates gates;

    public FortuneTelling(MapPopulations populations, Dominion dominion, VillageGates gates) {
        this.populations = Objects.requireNonNull(populations, "populations");
        this.dominion = Objects.requireNonNull(dominion, "dominion");
        this.gates = Objects.requireNonNull(gates, "gates");
    }

    public boolean sees(Vision vision) {
        return switch (vision.sight()) {
            case MONSTER_PRESENT -> !awaited(vision.subjectId());
            case MONSTER_ABSENT -> awaited(vision.subjectId());
            case VILLAGE_OF_BONTA -> dominion.ownerOf(vision.subjectId()) == Alignment.BONTA;
            case VILLAGE_OF_BRAKMAR -> dominion.ownerOf(vision.subjectId()) == Alignment.BRAKMAR;
            case PRISM_WITHIN_REACH -> village(vision, gates::isHeartOpen);
            case PRISM_OUT_OF_REACH -> village(vision, found -> !gates.isHeartOpen(found));
        };
    }

    private boolean awaited(int monsterId) {
        return populations.timeBeforeReturnOf(monsterId).isPresent();
    }

    private boolean village(Vision vision, Predicate<Village> state) {
        return dominion.territories().village(vision.subjectId()).filter(state).isPresent();
    }
}
