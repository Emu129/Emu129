package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.MapPosition;

/** Ce que coûte une défaite, et ceux qu'elle intéresse. */
final class FightLosses {

    private final Defeats defeats;
    private final List<Consumer<CharacterId>> defeatListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CharacterId>> participationListeners = new CopyOnWriteArrayList<>();
    private volatile Captures captures = (fight, loser, sentTo) -> sentTo;

    FightLosses(Defeats defeats) {
        this.defeats = Objects.requireNonNull(defeats, "defeats");
    }

    /** Des vaincus peuvent finir ailleurs qu'à leur point de sauvegarde. */
    void holdLosersWith(Captures captors) {
        captures = Objects.requireNonNull(captors, "captors");
    }

    void onFightLost(Consumer<CharacterId> listener) {
        defeatListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void onFightFought(Consumer<CharacterId> listener) {
        participationListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * De l'énergie perdue, puis le point de sauvegarde ou la tombe.
     *
     * @return où finit le vaincu
     */
    MapPosition suffer(Fight fight, Fighter fighter, int extraEnergyLoss) {
        return captures.hold(fight, fighter, defeats.suffer(new CharacterId(fighter.id()), extraEnergyLoss));
    }

    /** Un abandon : en défi, on n'y perd pas d'énergie. */
    MapPosition giveUp(Fight fight, Fighter fighter) {
        CharacterId id = new CharacterId(fighter.id());
        return captures.hold(fight, fighter, fight.type() == FightType.CHALLENGE
                ? defeats.sendBack(id) : defeats.suffer(id));
    }

    /** Un défi ne compte pas : personne n'y perd rien. */
    void lost(Fight fight, CharacterId id) {
        if (fight.type() != FightType.CHALLENGE) {
            defeatListeners.forEach(listener -> FightSteps.attempt("defeat of fighter " + id.value(),
                    () -> listener.accept(id)));
        }
    }

    void fought(Fight fight, CharacterId id) {
        if (fight.type() != FightType.CHALLENGE) {
            participationListeners.forEach(listener -> FightSteps.attempt("fight of fighter " + id.value(),
                    () -> listener.accept(id)));
        }
    }
}
