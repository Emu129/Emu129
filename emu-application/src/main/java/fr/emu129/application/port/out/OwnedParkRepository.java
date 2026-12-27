package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;

/** Les enclos qui appartiennent à une guilde, dans la sauvegarde. */
public interface OwnedParkRepository {

    /** Vide pour un enclos public ou sans propriétaire. */
    Optional<OwnedPark> find(int mapId);

    /** Ses enclos, par numéro de carte. */
    List<OwnedPark> findByGuild(GuildId guildId);

    /** Enregistre la guilde et le prix. */
    void save(OwnedPark park);

    /** Ses enclos n'ont plus de propriétaire. */
    void deleteByGuild(GuildId guildId);

    void addSaleNotice(AccountId seller, ParkSale sale);

    /** Les ventes que ce compte n'a pas encore apprises ; ne les rend qu'une fois. */
    List<ParkSale> takeSaleNotices(AccountId seller);
}
