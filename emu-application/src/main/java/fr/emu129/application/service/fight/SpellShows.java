package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;

/** Montre un sort ou un coup d'arme, et règle les kamas qu'il vole. */
final class SpellShows {

    private final RunningFights fights;
    private final ChallengeReferee referee;
    private final CombatDataRepository combatData;
    private final Inventories inventories;
    private final Gifts gifts;

    SpellShows(RunningFights fights, ChallengeReferee referee, CombatDataRepository combatData,
               Inventories inventories, Gifts gifts) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.referee = Objects.requireNonNull(referee, "referee");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
    }

    /**
     * Les joueurs voient le sort et ses effets.
     *
     * @param cellId cellule visée, telle que le client la montre
     */
    void show(RunningFight running, long casterId, int spellId, int cellId, SpellCasting.Outcome.Cast done) {
        stealKamas(running, done.events());
        fights.notifyPlayers(running, new FightNotification.SpellCast(casterId, spellId, done.level().grade(), cellId,
                done.kind(), done.level().actionPoints(), done.events(), animationOf(spellId)));
        referee.watch(running, challenges -> challenges.spellCast(running.fight(), casterId, done.level(), done.kind(),
                done.events()));
    }

    /**
     * Vol de kamas (Arnaque) : une victime joueur perd au plus ce qu'elle a ; un voleur joueur gagne ce qui a été
     * pris, ou tout le jet sur un monstre, qui n'a pas de bourse.
     */
    private void stealKamas(RunningFight running, List<SpellCasting.Event> events) {
        Fight fight = running.fight();
        for (SpellCasting.Event event : events) {
            if (!(event instanceof SpellCasting.Event.KamasStolen stolen)) {
                continue;
            }
            long taken = stolen.amount();
            if (fight.fighter(stolen.victimId()).map(Fighter::isPlayer).orElse(false)) {
                CharacterId victim = new CharacterId(stolen.victimId());
                Optional<Kamas> purse = inventories.kamasOf(victim);
                taken = Math.min(taken, purse.map(Kamas::amount).orElse(0L));
                if (taken > 0) {
                    inventories.setKamas(victim, purse.orElseThrow().minus(taken));
                }
            }
            if (taken > 0 && fight.fighter(stolen.thiefId()).map(Fighter::isPlayer).orElse(false)
                    && !fight.isSummon(stolen.thiefId())) {
                gifts.giveKamas(new CharacterId(stolen.thiefId()), taken);
            }
        }
    }

    private SpellAnimation animationOf(int spellId) {
        if (spellId == Weapon.SPELL_ID) {
            return SpellAnimation.NONE;
        }
        return combatData.findSpell(spellId).map(Spell::animation).orElse(SpellAnimation.NONE);
    }
}
