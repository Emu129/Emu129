package fr.emu129.protocol.outgoing;

/**
 * Astuces que le client affiche dans une bulle, une seule fois chacune, quand le serveur le lui demande. Les autres, il les
 * montre de lui-même : début d'un combat, passage de niveau, première ouverture d'une fenêtre…
 */
public enum Tip {

    FIGHT_LOST(13),
    GHOST(14),
    SPELL_LEARNED(18),
    RESOURCE_GATHERING(20),
    TOMB(25),
    POSITION_SAVED(26),
    TAX_COLLECTOR(33);

    private final int id;

    Tip(int id) {
        this.id = id;
    }

    /** Numéro du texte dans les fichiers de langue du client (« KBT »). */
    int id() {
        return id;
    }
}
