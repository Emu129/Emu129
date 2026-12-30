package fr.emu129.domain.npc;

import fr.emu129.domain.item.ItemConditions;

/**
 * Un objet qu'un PNJ marchand vend contre des jetons, c'est-à-dire des exemplaires d'un autre objet, au lieu de kamas.
 *
 * @param price     jetons demandés pour un exemplaire
 * @param condition à qui il le vend
 */
public record NpcTokenSale(int itemTemplateId, int tokenTemplateId, int price, ItemConditions condition) {

    /** Vendu à tout le monde. */
    public NpcTokenSale(int itemTemplateId, int tokenTemplateId, int price) {
        this(itemTemplateId, tokenTemplateId, price, ItemConditions.NONE);
    }

    public NpcTokenSale {
        if (price <= 0) {
            throw new IllegalArgumentException("A sale has a price: " + price);
        }
    }
}
