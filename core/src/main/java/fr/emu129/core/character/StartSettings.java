package fr.emu129.core.character;

/** Réglages appliqués à la création d'un personnage. */
public record StartSettings(int mapId, int cellId, int level, long kamas, int maxCharactersPerAccount) {
}
