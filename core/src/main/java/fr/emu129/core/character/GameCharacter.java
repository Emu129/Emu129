package fr.emu129.core.character;

/**
 * Un personnage. Les couleurs valent -1 quand le joueur n'en a pas choisi.
 */
public record GameCharacter(
        long id,
        long accountId,
        String name,
        Breed breed,
        int sex,
        int level,
        int gfxId,
        int color1,
        int color2,
        int color3,
        long kamas,
        int mapId,
        int cellId) {
}
