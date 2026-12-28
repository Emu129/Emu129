package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.house.OwnedHouse;

/** Les maisons qui appartiennent à un joueur, dans la sauvegarde. */
public interface OwnedHouseRepository {

    /** Vide pour une maison abandonnée. */
    Optional<OwnedHouse> find(int houseId);

    Optional<OwnedHouse> findByOwner(AccountId owner);

    /** Les maisons partagées avec cette guilde, par numéro. */
    List<OwnedHouse> findSharedWith(GuildId guildId);

    /** Enregistre le propriétaire, le prix, le code et le partage. */
    void save(OwnedHouse house);

    void addSaleNotice(AccountId seller, HouseSale sale);

    /** Les ventes que ce compte n'a pas encore apprises ; ne les rend qu'une fois. */
    List<HouseSale> takeSaleNotices(AccountId seller);
}
