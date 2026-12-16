package fr.emu129.domain.world;

/**
 * Une compétence : ce qu'on peut faire d'un type d'objet interactif (puiser à un puits, couper un frêne…),
 * telle que le client la décrit dans son fichier lang « skills ».
 *
 * @param objectTypeId type d'objet interactif sur lequel elle s'exerce
 * @param jobId        métier qui la donne ; {@link #BASIC_JOB_ID} pour une compétence ouverte à tous
 */
public record Skill(int id, int objectTypeId, int jobId) {

    /** Le « métier de base » du client : tout le monde l'exerce. */
    public static final int BASIC_JOB_ID = 1;

    /** Vrai s'il faut exercer un métier (et en porter l'outil) pour s'en servir. */
    public boolean requiresJob() {
        return jobId != BASIC_JOB_ID;
    }
}
