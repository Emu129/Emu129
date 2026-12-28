package fr.emu129.domain.hunt;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.item.ItemEffect;

/** Le nom, le camp, le grade et le niveau du joueur que recherche un parchemin lié ou un ordre d'exécution. */
public final class HuntMark {

    /** « Recherche : … » : le nom du joueur recherché. */
    public static final int NAME_EFFECT = 989;
    public static final int ALIGNMENT_EFFECT = 960;
    public static final int GRADE_EFFECT = 961;
    public static final int LEVEL_EFFECT = 962;

    private HuntMark() {
    }

    public static List<ItemEffect> of(String name, int level, Allegiance allegiance) {
        return List.of(new ItemEffect(NAME_EFFECT, 0, 0, name),
                ItemEffect.fixed(ALIGNMENT_EFFECT, allegiance.alignment().id()),
                ItemEffect.fixed(GRADE_EFFECT, allegiance.grade()),
                ItemEffect.fixed(LEVEL_EFFECT, level));
    }

    /** Le nom qu'écrit cet effet ; vide pour les autres effets, et pour un parchemin sans nom. */
    public static Optional<String> nameIn(ItemEffect effect) {
        return effect.effectId() == NAME_EFFECT && !effect.text().isBlank() ? Optional.of(effect.text())
                : Optional.empty();
    }
}
