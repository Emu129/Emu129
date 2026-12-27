package fr.emu129.application.service.fight;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.emu129.application.port.out.GameNotification.HonourResult;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.Feat;
import fr.emu129.domain.alignment.HonourStakes;
import fr.emu129.domain.alignment.Specialization;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;

/**
 * Honneur et déshonneur des agressions. Attaquer un neutre ou un ennemi aux ailes rangées coûte un point de déshonneur
 * et ne rapporte rien ; battre un ennemi aux ailes déployées rapporte de l'honneur et rachète un point de déshonneur.
 */
final class HonourSpoils {

    private static final int DISGRACE_PER_COWARDLY_ATTACK = 1;
    private static final int DISGRACE_REDEEMED_PER_VICTORY = 1;
    /** Énergie que perd en plus l'ennemi battu, par niveau du don d'affaiblissement. */
    private static final int ENERGY_PER_WEAKENING_LEVEL = 200;

    private final Allegiances allegiances;

    HonourSpoils(Allegiances allegiances) {
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    boolean canAttack(CharacterId attacker, CharacterId target) {
        return alignmentOf(attacker).canAttack(alignmentOf(target));
    }

    boolean canHelp(CharacterId helper, CharacterId leader) {
        return alignmentOf(helper).canHelp(alignmentOf(leader));
    }

    Alignment alignmentOf(CharacterId id) {
        return allegiances.of(id).alignment();
    }

    /**
     * Il agresse : ses ailes se déploient, et il est sanctionné si sa victime n'a pas les siennes.
     *
     * @return vrai si de l'honneur est en jeu
     */
    boolean provoke(CharacterId attacker, CharacterId target) {
        showWings(attacker);
        boolean honourAtStake = allegiances.of(target).wingsShown();
        if (!honourAtStake) {
            allegiances.fought(attacker, 0, DISGRACE_PER_COWARDLY_ATTACK);
        }
        return honourAtStake;
    }

    /** Qui prend part à une agression déploie ses ailes. */
    void showWings(CharacterId id) {
        allegiances.change(id, Allegiance::showingWings);
    }

    /** Fin de l'agression : chacun gagne ou perd son honneur. Ceux qui ont abandonné ont déjà perdu le leur. */
    Map<Long, HonourResult> share(RunningFight running, FightTeam winner) {
        HonourStakes stakes = stakes(running.fight(), winner);
        Map<Long, HonourResult> results = new HashMap<>();
        for (Fighter fighter : players(running.fight())) {
            CharacterId id = new CharacterId(fighter.id());
            boolean counts = running.honourAtStake() && !running.departed(fighter.id());
            results.put(fighter.id(), counts ? share(id, stakes, fighter.team() == winner)
                    : new HonourResult(allegiances.of(id), 0, 0));
        }
        return results;
    }

    /** Il abandonne ses coéquipiers : il perd comme un vaincu. */
    void concede(RunningFight running, Fighter fighter) {
        if (running.honourAtStake()) {
            share(new CharacterId(fighter.id()), stakes(running.fight(), fighter.team().opponent()), false);
        }
    }

    /** Énergie que les vaincus perdent en plus, face à des vainqueurs qui ont le don d'affaiblissement. */
    int extraEnergyLoss(RunningFight running, FightTeam winner) {
        if (!running.honourAtStake()) {
            return 0;
        }
        return ENERGY_PER_WEAKENING_LEVEL * players(running.fight()).stream()
                .filter(fighter -> fighter.team() == winner)
                .map(fighter -> allegiances.of(new CharacterId(fighter.id())))
                .mapToInt(allegiance -> Specialization.of(allegiance.specialization()).featLevel(Feat.WEAKENING))
                .max().orElse(0);
    }

    private HonourResult share(CharacterId id, HonourStakes stakes, boolean won) {
        Allegiance before = allegiances.of(id);
        int honour = won ? stakes.gain() : -stakes.loss(before.honour());
        int disgrace = won && before.isDisgraced() ? -DISGRACE_REDEEMED_PER_VICTORY : 0;
        Allegiance after = allegiances.fought(id, honour, disgrace);
        return new HonourResult(after, after.honour() - before.honour(), after.disgrace() - before.disgrace());
    }

    private HonourStakes stakes(Fight fight, FightTeam winner) {
        return new HonourStakes(contenders(fight, winner), contenders(fight, winner.opponent()));
    }

    private List<HonourStakes.Contender> contenders(Fight fight, FightTeam team) {
        return players(fight).stream().filter(fighter -> fighter.team() == team)
                .map(fighter -> new HonourStakes.Contender(fighter.level(),
                        allegiances.of(new CharacterId(fighter.id())).grade()))
                .toList();
    }

    private static List<Fighter> players(Fight fight) {
        return fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !fight.isSummon(fighter.id())).toList();
    }
}
