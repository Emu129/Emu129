package fr.emu129.application.port.in.event;

import java.time.LocalDate;
import java.util.List;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Link;

/** Le calendrier des événements du serveur, pour le site. */
public interface BrowseEventsUseCase {

    /** Les événements qui auront lieu, ceux en cours d'abord, puis du plus proche au plus lointain. */
    List<EventSheet> events();

    /**
     * @param key   nom stable, dont le site se sert pour choisir un texte
     * @param from  premier jour, null si l'événement est lancé sans suivre sa saison
     * @param until dernier jour compris, null de même
     */
    record EventSheet(String key, String name, boolean running, LocalDate from, LocalDate until, List<Link> monsters,
                      List<Link> items, List<Visitor> visitors) {
        public EventSheet {
            monsters = List.copyOf(monsters);
            items = List.copyOf(items);
            visitors = List.copyOf(visitors);
        }
    }

    record Visitor(String name, String area, int x, int y) {
    }
}
