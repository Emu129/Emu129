package fr.emu129.application.service.exchange;

import java.util.Map;

import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.ItemId;

/**
 * L'établi d'une forgemagie à deux : le client confie un sac, le valide, et l'artisan pose sur l'établi un objet et des
 * runes de ce sac. Le sac lui-même est ce que le client a posé dans {@link JointCraft}.
 */
final class ForgeBench {

    private boolean locked;
    private ItemId item;
    private ItemId rune;
    private int runes;

    /** Vrai quand le client a validé son sac : il ne change plus, et l'artisan peut travailler. */
    boolean isLocked() {
        return locked;
    }

    /** Rouvrir le sac vide l'établi. */
    void setLocked(boolean locked) {
        this.locked = locked;
        if (!locked) {
            item = null;
            placeRunes(null, 0);
        }
    }

    /** L'objet à améliorer, ou nul. */
    ItemId item() {
        return item;
    }

    void placeItem(ItemId placed) {
        item = placed;
    }

    /** Les runes ou les potions posées, ou nul. */
    ItemId rune() {
        return rune;
    }

    int runes() {
        return runes;
    }

    void placeRunes(ItemId placed, int count) {
        rune = count > 0 ? placed : null;
        runes = Math.max(0, count);
    }

    boolean isReady() {
        return item != null && rune != null;
    }

    /** Une tentative n'use qu'un objet et une rune. */
    Map<ItemId, Integer> ingredients() {
        return Map.of(item, 1, rune, 1);
    }

    /** L'objet amélioré prend la place de l'ancien, sur l'établi et dans le sac ; renvoie le nouveau sac. */
    TradeOffer replaceItem(TradeOffer bag, ItemId forged, int owned) {
        TradeOffer updated = bag.removing(item, 1).removing(rune, 1).adding(forged, 1, owned);
        item = forged;
        placeRunes(rune, runes - 1);
        return updated;
    }
}
