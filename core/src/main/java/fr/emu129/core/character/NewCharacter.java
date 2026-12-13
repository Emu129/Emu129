package fr.emu129.core.character;

/** Personnage prêt à être enregistré (pas encore d'identifiant). */
public record NewCharacter(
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
