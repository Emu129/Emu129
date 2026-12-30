package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.fight.SpellCasting.Event;

/** Behef, au fond de la tour : à son premier tour, trois portails s'ouvrent au bord de la salle, comme dans les vidéos. */
final class Behef implements MonsterScript {

    static final int MONSTER = 20457;
    static final int PORTAL = 20504;
    private static final int GRADE = 1;
    private static final List<Integer> PORTALS = List.of(110, 155, 200);

    @Override
    public List<Event> play(Fight fight, FightGrid grid, long monsterId, RandomGenerator random) {
        List<Event> events = new ArrayList<>();
        if (fight.round() > 1) {
            return events;
        }
        Fighter self = fight.fighter(monsterId).orElseThrow();
        PORTALS.stream().filter(cell -> grid.walkable(cell) && fight.fighterAt(cell).isEmpty()).forEach(cell ->
                fight.catalog().summon(PORTAL, GRADE, fight.nextSummonId(), self.team(), cell).ifPresent(portal -> {
                    fight.addSummon(portal, self.id(), true);
                    events.add(new Event.Summoned(self.id(), portal, fight.order()));
                }));
        return events;
    }

    @Override
    public boolean thenFights() {
        return true;
    }
}
