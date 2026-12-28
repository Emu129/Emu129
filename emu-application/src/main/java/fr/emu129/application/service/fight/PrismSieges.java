package fr.emu129.application.service.fight;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.FightNotification.HonourResult;
import fr.emu129.application.service.conquest.PrismBattles;
import fr.emu129.application.service.conquest.PrismWatch;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;

/** Attaques de prismes, que défendent les joueurs de leur camp. */
public final class PrismSieges extends Sieges<PrismId, PrismWatch> implements PrismBattles {

    /** Places de réservistes dans la fenêtre du client. */
    private static final int MAX_RESERVISTS = 35;

    private final FighterFactory fighters;
    private final HonourSpoils honour;

    PrismSieges(Tools tools, HonourSpoils honour) {
        super(FightType.PRISM, tools);
        this.fighters = tools.fighters();
        this.honour = honour;
    }

    @Override
    public boolean attack(CharacterId attackerId, Prism prism) {
        Alignment side = honour.alignmentOf(attackerId);
        return fighters.canFight(prism) && launch(attackerId, new Target<>(prism.id(), prism.id().actorId(),
                prism.position(), cellId -> fighters.prismFighter(prism, cellId),
                player -> player.character().allegiance().alignment() != side, MAX_RESERVISTS,
                new AllegianceNotification.PrismAggressed(attackerId, prism)));
    }

    @Override
    public boolean exchange(PrismId id, CharacterId fighterId, CharacterId reservistId) {
        return exchangePlaces(id, fighterId, reservistId);
    }

    /** Fin du combat : chacun gagne ou perd son honneur. Ceux qui ont abandonné ont déjà perdu le leur. */
    Map<Long, HonourResult> share(RunningFight running, FightTeam winner) {
        Fight fight = running.fight();
        List<Fighter> players = fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !fight.isSummon(fighter.id())).toList();
        int stake = targetOf(running).flatMap(id -> watch().map(listener -> listener.honourOf(id, winner)))
                .orElse(0);
        Map<Long, HonourResult> results = new HashMap<>();
        for (Fighter fighter : players) {
            CharacterId id = new CharacterId(fighter.id());
            boolean won = fighter.team() == winner;
            int gain = !won ? 0 : winner == FightTeam.DEFENDERS
                    ? watch().map(listener -> listener.defenceHonourOf(id, stake)).orElse(0) : stake;
            results.put(fighter.id(), running.departed(fighter.id()) ? honour.unchanged(id)
                    : honour.sharePrism(id, won, gain));
        }
        return results;
    }

    /** Il abandonne les siens : il perd comme un vaincu. */
    void concede(RunningFight running, Fighter fighter) {
        if (running.fight().type() == FightType.PRISM) {
            honour.sharePrism(new CharacterId(fighter.id()), false, 0);
        }
    }
}
