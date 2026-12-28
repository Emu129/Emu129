package fr.emu129.domain.fight;

/** Sorte de combat, avec son numéro pour le client. */
public enum FightType {
    /** Défi entre joueurs : rien ne se gagne ni ne se perd, chacun garde sa vie d'avant. */
    CHALLENGE(0),
    /** Agression d'un joueur par un autre : le perdant revient à son point de sauvegarde. */
    AGGRESSION(1),
    /** Attaque d'un prisme : les joueurs de son camp viennent le défendre. */
    PRISM(2),
    /** Contre un groupe de monstres. */
    PVM(4),
    /** Attaque du percepteur d'une guilde : ses membres viennent le défendre. */
    TAX_COLLECTOR(5);

    private final int code;

    FightType(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }
}
