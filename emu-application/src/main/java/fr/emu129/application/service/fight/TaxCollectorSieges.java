package fr.emu129.application.service.fight;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.service.guild.TaxCollectorBattles;
import fr.emu129.application.service.guild.TaxCollectorProfile;
import fr.emu129.application.service.guild.TaxCollectorWatch;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;

/** Attaques de percepteurs, que les membres de leur guilde défendent. */
public final class TaxCollectorSieges extends Sieges<TaxCollectorId, TaxCollectorWatch>
        implements TaxCollectorBattles {

    private final FighterFactory fighters;

    TaxCollectorSieges(Tools tools) {
        super(FightType.TAX_COLLECTOR, tools);
        this.fighters = tools.fighters();
    }

    @Override
    public boolean attack(CharacterId attackerId, TaxCollectorProfile target) {
        TaxCollector collector = target.collector();
        return launch(attackerId, new Target<>(collector.id(), collector.id().actorId(), collector.position(),
                cellId -> fighters.collectorFighter(target, cellId),
                player -> player.guild().filter(guild -> guild.id().equals(target.guild().id())).isPresent(), 0,
                new AllegianceNotification.TaxCollectorAggressed(attackerId, collector.id())));
    }

    /** Les attaquants ont gagné : ils prennent ce que le percepteur avait récolté. */
    Map<Long, FightRewards.Reward> plunder(RunningFight running) {
        List<CharacterId> attackers = attackersOf(running).stream().map(PlayerCharacter::id).toList();
        Map<Long, FightRewards.Reward> rewards = new HashMap<>();
        targetOf(running).ifPresent(id -> report(listener -> listener.plunder(id, attackers)
                .forEach((attacker, reward) -> rewards.put(attacker.value(), reward))));
        return rewards;
    }
}
