package fr.emu129.domain.spell;

import java.util.Objects;

/**
 * Un effet d'un niveau de sort. Les trois paramètres sont ceux du client, 0 quand il n'en donne pas ; pour des
 * dégâts ou des soins, ce sont le minimum et le maximum (maximum 0 : valeur fixe).
 *
 * @param duration tours pendant lesquels l'effet dure, 0 pour un effet immédiat
 * @param chance   pourcentage de déclenchement, 0 pour toujours
 * @param dice     jet affiché par le client (« 1d5+1 »), vide s'il n'en donne pas
 * @param targets  qui l'effet touche dans sa zone ; voir {@link EffectTargets}
 */
public record SpellEffect(int effectId, int param1, int param2, int param3, int duration, int chance, String dice,
                          AreaOfEffect area, EffectTargets targets) {

    public SpellEffect {
        Objects.requireNonNull(dice, "dice");
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(targets, "targets");
    }

    /** Un effet qui touche tous les combattants de sa zone. */
    public SpellEffect(int effectId, int param1, int param2, int param3, int duration, int chance, String dice,
                       AreaOfEffect area) {
        this(effectId, param1, param2, param3, duration, chance, dice, area, EffectTargets.ANYONE);
    }

    public int min() {
        return param1;
    }

    public int max() {
        return Math.max(param1, param2);
    }
}
