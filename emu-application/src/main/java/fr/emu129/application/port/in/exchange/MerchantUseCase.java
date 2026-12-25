package fr.emu129.application.port.in.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.world.MapActor;

/** Mode marchand : garnir son magasin, puis se déconnecter en laissant un étal sur la carte. */
public interface MerchantUseCase {

    // ------------------------------------------------------------------ son magasin

    /** Ouvre le magasin du joueur, qu'il peut garnir ; vide s'il est occupé. */
    Optional<Shop> organize(CharacterId characterId);

    /**
     * Met des objets du sac dans le magasin, ou change le prix d'un objet qui y est déjà.
     *
     * @param itemId   objet du sac ; objet du magasin si la quantité est nulle
     * @param quantity exemplaires à ajouter ; 0 pour ne changer que le prix
     */
    OfferOutcome offer(CharacterId characterId, long itemId, int quantity, long unitPrice);

    /** Reprend des exemplaires dans son sac. */
    WithdrawalOutcome withdraw(CharacterId characterId, long itemId, int quantity);

    // ------------------------------------------------------------------ devenir marchand et revenir

    /** Ce que coûterait le mode marchand ici ; ne change rien. */
    StandOutcome quote(CharacterId characterId);

    /** Paie la taxe et ouvre l'étal. Le joueur doit ensuite être déconnecté, puis l'étal montré. */
    StandOutcome openStand(CharacterId characterId);

    /** Montre l'étal d'un joueur qui vient de partir à ceux qui sont sur la carte. */
    void showStand(CharacterId ownerId);

    /** Le personnage revient en jeu : son étal disparaît de la carte. */
    void closeStand(CharacterId ownerId);

    /** Verse au personnage, une fois en jeu, les kamas de ses ventes. */
    void collectEarnings(CharacterId ownerId);

    // ------------------------------------------------------------------ acheter

    /** Marchands de la carte où se trouve le joueur. */
    List<MapActor> merchantsAround(CharacterId characterId);

    /** Ouvre l'étal d'un marchand de la carte ; vide s'il n'y en a pas ou si le joueur est occupé. */
    Optional<Shop> visit(CharacterId characterId, long merchantId);

    /** Achète à l'étal ouvert ; faux si l'achat n'est pas possible. */
    boolean buy(CharacterId characterId, long itemId, int quantity);

    /** Vrai si le joueur a l'étal d'un marchand ouvert. */
    boolean isVisiting(CharacterId characterId);

    sealed interface OfferOutcome {

        /** L'objet du magasin dans son nouvel état. */
        record Placed(ShopItem item) implements OfferOutcome {
            public Placed {
                Objects.requireNonNull(item, "item");
            }
        }

        record Full() implements OfferOutcome {
        }

        /** Magasin fermé, objet absent, ou prix impossible. */
        record Refused() implements OfferOutcome {
        }
    }

    sealed interface WithdrawalOutcome {

        /** Ce qu'il en reste dans le magasin, s'il en reste. */
        record Withdrawn(Optional<ShopItem> remaining) implements WithdrawalOutcome {
            public Withdrawn {
                Objects.requireNonNull(remaining, "remaining");
            }
        }

        record UnknownItem() implements WithdrawalOutcome {
        }

        /** Le joueur n'a pas son magasin ouvert. */
        record NotOrganizing() implements WithdrawalOutcome {
        }
    }

    sealed interface StandOutcome {

        /** @param value somme des prix du magasin */
        record Accepted(long value, long tax) implements StandOutcome {
        }

        record Refused(StandRefusal reason) implements StandOutcome {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }
    }

    enum StandRefusal { BUSY, NOTHING_TO_SELL, CELL_TAKEN, MAP_FULL, TAX_TOO_HIGH }
}
