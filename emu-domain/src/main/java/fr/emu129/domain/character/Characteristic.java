package fr.emu129.domain.character;

import fr.emu129.domain.item.Stat;

/** Les caractéristiques dans lesquelles un personnage investit ses points. */
public enum Characteristic {
    STRENGTH(Stat.STRENGTH),
    VITALITY(Stat.VITALITY),
    WISDOM(Stat.WISDOM),
    CHANCE(Stat.CHANCE),
    AGILITY(Stat.AGILITY),
    INTELLIGENCE(Stat.INTELLIGENCE);

    private final Stat stat;

    Characteristic(Stat stat) {
        this.stat = stat;
    }

    /** La caractéristique de la fiche qu'elle augmente. */
    public Stat stat() {
        return stat;
    }
}
