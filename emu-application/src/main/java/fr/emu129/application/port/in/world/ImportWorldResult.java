package fr.emu129.application.port.in.world;

public sealed interface ImportWorldResult {

    record AlreadyImported(int maps) implements ImportWorldResult {
    }

    record Imported(int maps, int experienceLevels, int teleporters, int npcs, int monsters, int zaaps,
                    String source) implements ImportWorldResult {
    }

    /** La base monde est vide et l'archive est introuvable : le jeu ne pourra pas charger de carte. */
    record SourceUnavailable(String source) implements ImportWorldResult {
    }
}
