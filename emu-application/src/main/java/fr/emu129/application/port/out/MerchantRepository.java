package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;

/**
 * Magasins des personnages et étals des marchands, dans la sauvegarde. Les objets d'un magasin ont leurs propres
 * identifiants, distincts de ceux des sacs.
 */
public interface MerchantRepository {

    /** Magasin vide pour un personnage qui n'y a rien mis ; les objets au modèle disparu sont ignorés. */
    Shop shopOf(CharacterId owner);

    ShopItem add(CharacterId owner, ItemDraft draft, long unitPrice);

    void update(ItemId id, int quantity, long unitPrice);

    void remove(ItemId id);

    Optional<MerchantStand> standOf(CharacterId owner);

    /** Étals d'une carte, du plus ancien au plus récent. */
    List<MerchantStand> standsOn(int mapId);

    void openStand(MerchantStand stand);

    void closeStand(CharacterId owner);

    /** Met de côté les kamas d'une vente, que le personnage touchera en revenant. */
    void addEarnings(CharacterId owner, long kamas);

    /** Kamas des ventes pas encore touchés, qui repartent de zéro. */
    long takeEarnings(CharacterId owner);
}
