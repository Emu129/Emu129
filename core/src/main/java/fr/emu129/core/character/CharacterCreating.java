package fr.emu129.core.character;

import fr.emu129.core.event.AbstractCancellable;

/**
 * Publié juste avant la création d'un personnage. Un plugin peut annuler la création,
 * ou changer son niveau, ses kamas et sa position de départ.
 */
public final class CharacterCreating extends AbstractCancellable {

    private final long accountId;
    private final String name;
    private final Breed breed;
    private final int sex;
    private int level;
    private long kamas;
    private int mapId;
    private int cellId;

    public CharacterCreating(long accountId, String name, Breed breed, int sex, StartSettings start) {
        this.accountId = accountId;
        this.name = name;
        this.breed = breed;
        this.sex = sex;
        this.level = start.level();
        this.kamas = start.kamas();
        this.mapId = start.mapId();
        this.cellId = start.cellId();
    }

    public long accountId() { return accountId; }
    public String name() { return name; }
    public Breed breed() { return breed; }
    public int sex() { return sex; }
    public int level() { return level; }
    public long kamas() { return kamas; }
    public int mapId() { return mapId; }
    public int cellId() { return cellId; }

    public void setLevel(int level) { this.level = Math.max(1, Math.min(200, level)); }
    public void setKamas(long kamas) { this.kamas = Math.max(0, kamas); }
    public void setStartPosition(int mapId, int cellId) { this.mapId = mapId; this.cellId = cellId; }
}
