package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;

public final class InMemoryOwnedParks implements OwnedParkRepository {

    private final Map<Integer, OwnedPark> parks = new TreeMap<>();
    private final Map<AccountId, List<ParkSale>> notices = new HashMap<>();

    @Override
    public Optional<OwnedPark> find(int mapId) {
        return Optional.ofNullable(parks.get(mapId));
    }

    @Override
    public List<OwnedPark> findByGuild(GuildId guildId) {
        return parks.values().stream().filter(park -> park.guildId().equals(guildId)).toList();
    }

    @Override
    public void save(OwnedPark park) {
        parks.put(park.mapId(), park);
    }

    @Override
    public void deleteByGuild(GuildId guildId) {
        parks.values().removeIf(park -> park.guildId().equals(guildId));
    }

    @Override
    public void addSaleNotice(AccountId seller, ParkSale sale) {
        notices.computeIfAbsent(seller, id -> new ArrayList<>()).add(sale);
    }

    @Override
    public List<ParkSale> takeSaleNotices(AccountId seller) {
        List<ParkSale> taken = notices.remove(seller);
        return taken == null ? List.of() : taken;
    }
}
