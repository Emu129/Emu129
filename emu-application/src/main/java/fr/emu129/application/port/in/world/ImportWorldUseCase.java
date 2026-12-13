package fr.emu129.application.port.in.world;

/** Remplit la base monde à partir de l'archive, uniquement si elle est encore vide. */
public interface ImportWorldUseCase {

    ImportWorldResult importIfEmpty();
}
