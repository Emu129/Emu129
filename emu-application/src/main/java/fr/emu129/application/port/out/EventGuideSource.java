package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.calendar.WorldEvent;

/** Ce qu'on trouve pendant un événement, pour le site. */
public interface EventGuideSource {

    Guide load(WorldEvent event);

    /**
     * @param monsters espèces qui ne paraissent que pendant l'événement
     * @param items    objets qu'il apporte
     * @param visitors personnages de passage
     */
    record Guide(List<Integer> monsters, List<Integer> items, List<VisitorRow> visitors) {
        public Guide {
            monsters = List.copyOf(monsters);
            items = List.copyOf(items);
            visitors = List.copyOf(visitors);
        }
    }

    record VisitorRow(String name, String area, int x, int y) {
    }
}
