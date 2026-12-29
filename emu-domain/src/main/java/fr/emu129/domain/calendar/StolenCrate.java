package fr.emu129.domain.calendar;

import java.util.Set;

/** Les caisses de jouets volées au Père Nowel, et le cadeau que donne Félix pour chacune. */
public enum StolenCrate {
    SMALL(10917, 10912),
    ORDINARY(10918, 10913),
    LARGE(10919, 10914);

    /** Le chapeau et la cape du Papa Nowel. */
    private static final Set<Integer> COSTUME = Set.of(8334, 8333);

    private final int templateId;
    private final int giftTemplateId;

    StolenCrate(int templateId, int giftTemplateId) {
        this.templateId = templateId;
        this.giftTemplateId = giftTemplateId;
    }

    public int templateId() {
        return templateId;
    }

    public int giftTemplateId() {
        return giftTemplateId;
    }

    /** Les voleurs rendent une caisse d'autant plus grosse que le joueur ressemble au Père Nowel. */
    public static StolenCrate rendered(Set<Integer> wornTemplateIds) {
        return values()[Math.toIntExact(COSTUME.stream().filter(wornTemplateIds::contains).count())];
    }
}
