package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.house.HouseSale;

/** Ce que le client d'un joueur apprend des maisons, de leurs coffres et de leurs codes. */
public sealed interface HouseEvent {

    /**
     * L'écriteau d'une maison, lu à sa porte.
     *
     * @param ownerName vide pour une maison abandonnée
     * @param guild     la guilde dont la porte lui montre le blason
     */
    record SignShown(int houseId, Optional<String> ownerName, boolean forSale, Optional<GuildIdentity> guild)
            implements HouseEvent {
        public SignShown {
            Objects.requireNonNull(ownerName, "ownerName");
            Objects.requireNonNull(guild, "guild");
        }
    }

    /** Cette maison est à lui. */
    record HouseOwned(int houseId, boolean locked, boolean forSale) implements HouseEvent {
    }

    /** Cette maison n'est plus à lui. */
    record HouseLost(int houseId) implements HouseEvent {
    }

    /** Un code protège sa porte, ou n'en protège plus. */
    record DoorLockChanged(int houseId, boolean locked) implements HouseEvent {
    }

    /** Lesquels de ses coffres ont un code. */
    record ChestLocksShown(List<ChestLock> chests) implements HouseEvent {
        public ChestLocksShown {
            chests = List.copyOf(chests);
        }
    }

    record ChestLock(MapPosition position, boolean locked) {
        public ChestLock {
            Objects.requireNonNull(position, "position");
        }
    }

    /** Un code protège ce coffre, ou n'en protège plus. */
    record ChestLockChanged(ChestLock chest) implements HouseEvent {
        public ChestLockChanged {
            Objects.requireNonNull(chest, "chest");
        }
    }

    /** La fenêtre de vente s'ouvre : le propriétaire y change le prix, un autre joueur y achète. */
    record SaleWindowOpened(int houseId, long price) implements HouseEvent {
    }

    record SaleWindowClosed() implements HouseEvent {
    }

    /** Il a fixé le prix de sa maison ; 0 : elle n'est plus à vendre. */
    record PriceSet(int houseId, long price) implements HouseEvent {
    }

    /** Ce prix n'est pas possible. */
    record PriceRefused(int houseId, long price) implements HouseEvent {
    }

    record HouseBought(int houseId, long price) implements HouseEvent {
    }

    /** Le prix a changé pendant qu'il regardait l'écriteau. */
    record PriceChanged(long price) implements HouseEvent {
    }

    /** Elle vient d'être vendue, ou retirée de la vente. */
    record NoLongerForSale() implements HouseEvent {
    }

    /** Il possède déjà autant de maisons que permis. */
    record HouseLimitReached(int limit) implements HouseEvent {
    }

    record NotEnoughKamas() implements HouseEvent {
    }

    /** Sa maison a été vendue ; le prix est à la banque. */
    record HouseSold(HouseSale sale) implements HouseEvent {
        public HouseSold {
            Objects.requireNonNull(sale, "sale");
        }
    }

    /**
     * La fenêtre des codes s'ouvre.
     *
     * @param changing vrai pour en choisir un, faux pour donner celui qui ouvre
     */
    record CodeRequested(boolean changing) implements HouseEvent {
    }

    record CodeChanged() implements HouseEvent {
    }

    record WrongCode() implements HouseEvent {
    }

    record CodeWindowClosed() implements HouseEvent {
    }

    record ChestOpened(Bank content) implements HouseEvent {
        public ChestOpened {
            Objects.requireNonNull(content, "content");
        }
    }

    /** Ce coffre est dans une maison abandonnée. */
    record ChestAbandoned() implements HouseEvent {
    }

    /** Le propriétaire l'a mis à la porte. */
    record KickedOut(String ownerName) implements HouseEvent {
        public KickedOut {
            Objects.requireNonNull(ownerName, "ownerName");
        }
    }

    /** Le code n'y change rien : cette porte ou ce coffre est réservé à la guilde du propriétaire. */
    record AccessDenied() implements HouseEvent {
    }

    /** Le partage de sa maison avec sa guilde ; vide si elle n'est pas partagée. */
    record GuildShareShown(int houseId, Optional<GuildIdentity> guild, HouseRights rights) implements HouseEvent {
        public GuildShareShown {
            Objects.requireNonNull(guild, "guild");
            Objects.requireNonNull(rights, "rights");
        }
    }

    /** Sa guilde partage déjà autant de maisons que son niveau le permet. */
    record GuildHouseLimitReached() implements HouseEvent {
    }

    /** Il faut être dans la guilde de cette maison. */
    record GuildRequired() implements HouseEvent {
    }

    /** Le propriétaire ne laisse pas sa guilde se téléporter dans sa maison. */
    record TravelForbidden() implements HouseEvent {
    }

    record OutOfHousePotion() implements HouseEvent {
    }

    /** Il faut posséder une maison pour utiliser cet objet. */
    record HouseRequired() implements HouseEvent {
    }
}
