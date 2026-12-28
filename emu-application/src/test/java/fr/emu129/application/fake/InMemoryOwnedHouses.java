package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.house.OwnedHouse;

public final class InMemoryOwnedHouses implements OwnedHouseRepository {

    private final Map<Integer, OwnedHouse> houses = new HashMap<>();
    private final Map<AccountId, List<HouseSale>> notices = new HashMap<>();

    @Override
    public Optional<OwnedHouse> find(int houseId) {
        return Optional.ofNullable(houses.get(houseId));
    }

    @Override
    public Optional<OwnedHouse> findByOwner(AccountId owner) {
        return houses.values().stream().filter(house -> house.owner().equals(owner)).findFirst();
    }

    @Override
    public List<OwnedHouse> findSharedWith(GuildId guildId) {
        return houses.values().stream().filter(house -> house.isSharedWith(Optional.of(guildId)))
                .sorted(Comparator.comparingInt(OwnedHouse::houseId)).toList();
    }

    @Override
    public void save(OwnedHouse house) {
        houses.put(house.houseId(), house);
    }

    @Override
    public void addSaleNotice(AccountId seller, HouseSale sale) {
        notices.computeIfAbsent(seller, id -> new ArrayList<>()).add(sale);
    }

    @Override
    public List<HouseSale> takeSaleNotices(AccountId seller) {
        List<HouseSale> taken = notices.remove(seller);
        return taken == null ? List.of() : taken;
    }
}
