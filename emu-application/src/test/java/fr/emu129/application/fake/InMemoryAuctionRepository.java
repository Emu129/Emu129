package fr.emu129.application.fake;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.TreeMap;
import java.util.function.Predicate;

import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.item.ItemTemplate;

public final class InMemoryAuctionRepository implements AuctionRepository {

    private final Map<Long, AuctionListing> listings = new TreeMap<>();
    private final List<Sale> sales = new ArrayList<>();
    private final Map<AccountId, List<AuctionNotice>> notices = new HashMap<>();
    private long nextId = 5_000;

    private List<AuctionListing> find(Predicate<AuctionListing> condition) {
        return listings.values().stream().filter(condition).toList();
    }

    @Override
    public List<AuctionListing> findByTemplate(int houseMapId, int templateId) {
        return find(listing -> listing.houseMapId() == houseMapId && listing.template().id() == templateId).stream()
                .sorted(Comparator.comparingLong(AuctionListing::price)).toList();
    }

    @Override
    public List<AuctionListing> findBySeller(int houseMapId, AccountId seller) {
        return find(listing -> listing.houseMapId() == houseMapId && listing.seller().equals(seller));
    }

    @Override
    public List<AuctionListing> findBySeller(AccountId seller) {
        return find(listing -> listing.seller().equals(seller));
    }

    @Override
    public Optional<AuctionListing> findById(long listingId) {
        return Optional.ofNullable(listings.get(listingId));
    }

    @Override
    public List<ItemTemplate> findTemplatesOnSale(int houseMapId) {
        return find(listing -> listing.houseMapId() == houseMapId).stream().map(AuctionListing::template).distinct()
                .toList();
    }

    @Override
    public List<AuctionListing> findExpired(Instant now) {
        return find(listing -> !listing.expiresAt().isAfter(now));
    }

    @Override
    public AuctionListing add(AuctionListing listing) {
        AuctionListing added = listing.withId(nextId++);
        listings.put(added.id(), added);
        return added;
    }

    @Override
    public void delete(long listingId) {
        listings.remove(listingId);
    }

    @Override
    public void recordSale(AuctionListing listing, Instant soldAt) {
        sales.add(new Sale(listing, soldAt));
    }

    @Override
    public OptionalLong averageUnitPrice(int houseMapId, int templateId, Instant since) {
        List<AuctionListing> sold = sales.stream()
                .filter(sale -> !sale.soldAt().isBefore(since))
                .map(Sale::listing)
                .filter(listing -> listing.houseMapId() == houseMapId && listing.template().id() == templateId)
                .toList();
        long quantity = sold.stream().mapToLong(listing -> listing.lot().quantity()).sum();
        return quantity == 0 ? OptionalLong.empty()
                : OptionalLong.of(Math.round((double) sold.stream().mapToLong(AuctionListing::price).sum() / quantity));
    }

    @Override
    public void addNotice(AccountId seller, AuctionNotice notice) {
        notices.computeIfAbsent(seller, id -> new ArrayList<>()).add(notice);
    }

    @Override
    public List<AuctionNotice> takeNotices(AccountId seller) {
        List<AuctionNotice> taken = notices.remove(seller);
        return taken == null ? List.of() : taken;
    }

    private record Sale(AuctionListing listing, Instant soldAt) {
    }
}
