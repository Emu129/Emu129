package fr.emu129.application.port.in.shop;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Le changement de nom d'une guilde, vendu en ogrines à son meneur. */
public interface GuildRenamingUseCase {

    /** @param guilds les guildes que mènent les personnages du compte */
    record Offer(long price, List<LedGuild> guilds) {
        public Offer {
            guilds = List.copyOf(guilds);
        }
    }

    /**
     * @param guild  son nom actuel
     * @param leader le personnage du compte qui la mène
     */
    record LedGuild(String guild, String leader) {
    }

    /** @return vide si ce serveur ne vend pas ce service */
    Optional<Offer> offerTo(AccountId accountId);

    /** @param leader le personnage du compte qui mène la guilde à renommer */
    ShopReceipt rename(AccountId accountId, String leader, String newName);
}
