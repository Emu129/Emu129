package fr.emu129.domain.alignment;

/** Dons que les ordres de Bonta et de Brâkmar enseignent, avec leur numéro pour le client. */
public enum Feat {
    /** Oeil Attentif et Oeil Putride : potions de camouflage. */
    CAMOUFLAGE(10),
    /** Coeur Vaillant et Coeur Saignant : garde des prismes et des villages. */
    GUARD(21),
    /** Coeur Vaillant et Coeur Saignant : l'ennemi battu perd plus d'énergie. */
    WEAKENING(22),
    /** Esprit Salvateur et Esprit Malsain : recettes de potions. */
    POTION_LORE(23);

    private final int id;

    Feat(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }
}
