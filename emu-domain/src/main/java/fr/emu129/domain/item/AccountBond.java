package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;

/**
 * Le lien au compte d'un objet (effet {@link ItemEffect#ACCOUNT_BOUND}). Un objet d'apparat ou un Obvijevan lié prête
 * son lien à l'objet auquel il est associé, qui le lui rend quand ils se séparent mais garde le sien.
 */
final class AccountBond {

    private static final int OWN = 0;
    private static final int LENT = 1;
    private static final int OWN_AND_LENT = 2;

    private AccountBond() {
    }

    static boolean isIn(List<ItemEffect> effects) {
        return effects.stream().anyMatch(AccountBond::isBond);
    }

    /** Le lien d'un objet qui n'est associé à rien, à ajouter à ses effets. */
    static List<ItemEffect> ownOf(List<ItemEffect> effects) {
        return isIn(effects) ? List.of(ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, OWN)) : List.of();
    }

    /** Le lien que rend l'objet qui portait ces effets. */
    static List<ItemEffect> lentTo(List<ItemEffect> hostEffects) {
        return ownOf(hostEffects.stream().filter(effect -> effect.min() != OWN).toList());
    }

    /** Les effets de l'objet auquel s'associe cet objet, qui lui prête son lien s'il en a un. */
    static List<ItemEffect> lend(Item associated, List<ItemEffect> hostEffects) {
        if (!isIn(associated.effects())) {
            return hostEffects;
        }
        List<ItemEffect> result = new ArrayList<>(hostEffects.stream().filter(effect -> !isBond(effect)).toList());
        result.add(ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, isIn(hostEffects) ? OWN_AND_LENT : LENT));
        return result;
    }

    /** Les effets de l'objet une fois seul : il ne garde que son propre lien. */
    static List<ItemEffect> withoutLoan(List<ItemEffect> hostEffects) {
        return hostEffects.stream().filter(effect -> !isBond(effect) || effect.min() != LENT)
                .map(effect -> isBond(effect) ? ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, OWN) : effect).toList();
    }

    private static boolean isBond(ItemEffect effect) {
        return effect.effectId() == ItemEffect.ACCOUNT_BOUND;
    }
}
