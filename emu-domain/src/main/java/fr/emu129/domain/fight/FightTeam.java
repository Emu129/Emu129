package fr.emu129.domain.fight;

/** Les deux camps d'un combat contre des monstres : les joueurs qui attaquent, les monstres qui se défendent. */
public enum FightTeam {
    CHALLENGERS,
    DEFENDERS;

    /** Numéro d'équipe vu par le client (0 ou 1). */
    public int id() {
        return ordinal();
    }

    public FightTeam opponent() {
        return this == CHALLENGERS ? DEFENDERS : CHALLENGERS;
    }
}
