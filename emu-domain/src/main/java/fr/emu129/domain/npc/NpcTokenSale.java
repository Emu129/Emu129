package fr.emu129.domain.npc;

/**
 * Un objet qu'un PNJ marchand vend contre des jetons, c'est-à-dire des exemplaires d'un autre objet, au lieu de kamas.
 *
 * @param price jetons demandés pour un exemplaire
 */
public record NpcTokenSale(int itemTemplateId, int tokenTemplateId, int price) {

    public NpcTokenSale {
        if (price <= 0) {
            throw new IllegalArgumentException("A sale has a price: " + price);
        }
    }
}
