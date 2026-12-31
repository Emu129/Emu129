package fr.emu129.domain.bot;

import fr.emu129.domain.character.Breed;

/** Ce qu'un bot apporte à un groupe, d'après sa classe : c'est ainsi qu'il joue ses tours. */
public enum BotRole {
    HEALER("soin", "soins?|soigneu(?:rs?|ses?)|heals?|healers?|enis?|eniripsas?"),
    TANK("tank", "tanks?|fecas?|sacris?|sacrieurs?|pandas?|pandawas?"),
    DAMAGE("dégâts", "dps|degats|tapeurs?|frappeurs?");

    private final String label;
    private final String words;

    BotRole(String label, String words) {
        this.label = label;
        this.words = words;
    }

    public String label() {
        return label;
    }

    /** Comment les joueurs le nomment, sans accent : une expression régulière. */
    String words() {
        return words;
    }

    public static BotRole of(Breed breed) {
        return switch (breed) {
            case ENIRIPSA -> HEALER;
            case FECA, SACRIER, PANDAWA -> TANK;
            default -> DAMAGE;
        };
    }
}
