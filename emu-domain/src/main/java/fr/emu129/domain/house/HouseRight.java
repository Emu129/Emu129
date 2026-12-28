package fr.emu129.domain.house;

/** Ce que le propriétaire d'une maison partagée accorde à sa guilde, avec son bit dans le message hG du client. */
public enum HouseRight {
    /** Le blason se voit sur la porte : pour les membres de la guilde, puis pour les autres. */
    EMBLEM_FOR_GUILD(2),
    EMBLEM_FOR_OTHERS(4),
    /** Les membres entrent sans code. */
    ENTER_WITHOUT_CODE(8),
    /** Les autres n'entrent pas, même avec le code. */
    OTHERS_KEPT_OUT(16),
    /** Les membres ouvrent les coffres sans code. */
    OPEN_CHESTS_WITHOUT_CODE(32),
    /** Les autres n'ouvrent pas les coffres, même avec leur code. */
    CHESTS_CLOSED_TO_OTHERS(64),
    TELEPORT(128),
    /** Les membres s'y reposent comme chez eux. */
    REST(256);

    private final int bit;

    HouseRight(int bit) {
        this.bit = bit;
    }

    public int bit() {
        return bit;
    }
}
