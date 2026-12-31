package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMerchantRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.MerchantUseCase.StandOutcome;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Des bots tiennent leur étal parmi les vrais marchands. */
class StandingBotsTest {

    private static final int MARKET = 1;
    private static final TestClock CLOCK = new TestClock();

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final BotRoster roster = new BotRoster(new InMemoryBots());
    private final InMemoryCharacterRepository players = new InMemoryCharacterRepository();
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(players, roster);
    private final BotAwareInventoryRepository items = new BotAwareInventoryRepository(new InMemoryInventoryRepository(),
            roster);
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, CLOCK));
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(),
            new InMemoryMonsterRepository(), new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final ExchangeService exchanges = new ExchangeService(presence, maps, populations,
            new InMemoryItemTemplates(), inventories, new InMemoryBankRepository(), new SplittableRandom(7));
    private final BotAwareMerchantRepository stands = new BotAwareMerchantRepository(new InMemoryMerchantRepository(),
            roster);
    private final MerchantService merchants = new MerchantService(exchanges, presence, stands, characters, inventories,
            maps, populations, new SplittableRandom(3));
    private final StandingBots stalls = new StandingBots(merchants, stands, inventories, (bot, now) ->
            inventories.of(bot).items().stream().collect(Collectors.toMap(Item::id, item -> 10L)));
    private final RecordingConnection connection = new RecordingConnection();

    StandingBotsTest() {
        maps.saveAll(List.of(new GameMap(MARKET, "v", "", 15, 17, new MapCoordinates(0, 0, 0), "HhGaeaaaaa".repeat(479))));
    }

    private static CharacterDraft draft(String name, int cell) {
        return new CharacterDraft(new AccountId(name.length()), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(5), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(1_000), new MapPosition(MARKET, cell));
    }

    private PlayerCharacter player(String name, int cell) {
        PlayerCharacter player = players.add(draft(name, cell));
        presence.place(new OnlinePlayer(player, Orientation.DEFAULT, connection, false));
        return player;
    }

    private CharacterId bot(String name, int cell, int stacks) {
        PlayerCharacter bot = draft(name, cell).withId(roster.newCharacterId());
        roster.add(new BotProfile(bot, Inventory.EMPTY, Spellbook.EMPTY));
        presence.place(new OnlinePlayer(bot, Orientation.DEFAULT, new BotConnection(bot.id(), news -> { }), false));
        for (int i = 1; i <= stacks; i++) {
            give(bot.id(), i, 5);
        }
        return bot.id();
    }

    private void give(CharacterId owner, int template, int quantity) {
        items.add(owner, new ItemDraft(new ItemTemplate(template, "Objet " + template, 15, ItemSuperType.RESOURCE, 1, 1, 1,
                List.of()), quantity, Optional.empty(), List.of()));
    }

    private CharacterId standing(String name, int cell) {
        CharacterId bot = bot(name, cell, 3);
        assertThat(stalls.open(bot, CLOCK.instant())).isTrue();
        presence.remove(bot);
        stalls.show(bot);
        return bot;
    }

    @Test
    void itNeedsGoodsAndLeavesRoomOnTheMap() {
        assertThat(stalls.hasGoods(bot("Pauvre", 10, 2))).isFalse();
        assertThat(stalls.hasGoods(bot("Riche", 11, 3))).isTrue();
        assertThat(stalls.hasRoomOn(MARKET)).isTrue();
        standing("Premier", 100);
        assertThat(stalls.hasRoomOn(MARKET)).isTrue();
        standing("Second", 102);
        assertThat(stalls.hasRoomOn(MARKET)).as("the rest is for the players").isFalse();
    }

    @Test
    void aShowcaseIsLookedAtButNothingIsSold() {
        PlayerCharacter visitor = player("Visiteuse", 130);
        CharacterId bot = standing("Vitrine", 100);
        merchants.showcaseWith(CharacterId::isBot);
        assertThat(connection.received()).last().isInstanceOf(MapNotification.MerchantAppeared.class);
        assertThat(merchants.merchantsAround(visitor.id())).hasSize(1);
        assertThat(merchants.visit(visitor.id(), bot.value()).orElseThrow().items()).hasSize(3)
                .allMatch(item -> item.unitPrice() == 10);
        long item = stands.shopOf(bot).items().getFirst().item().id().value();
        assertThat(merchants.buy(visitor.id(), item, 1)).isFalse();
        assertThat(inventories.of(visitor.id()).items()).isEmpty();
    }

    @Test
    void whatItReallySellsLeavesItsBagAndPaysIt() {
        PlayerCharacter visitor = player("Visiteuse", 130);
        CharacterId bot = standing("Vendeur", 100);
        long before = roster.find(bot).orElseThrow().character().kamas().amount();
        assertThat(before).as("the tax of the merchants").isLessThan(1_000);
        merchants.visit(visitor.id(), bot.value());
        List<Item> goods = items.load(bot).items();
        assertThat(merchants.buy(visitor.id(), goods.getFirst().id().value(), 2)).isTrue();
        assertThat(items.load(bot).items().getFirst().quantity()).isEqualTo(3);
        assertThat(roster.find(bot).orElseThrow().character().kamas().amount()).isEqualTo(before + 20);
        assertThat(inventories.kamasOf(visitor.id())).contains(new Kamas(980));

        assertThat(merchants.buy(visitor.id(), goods.getFirst().id().value(), 3)).isTrue();
        for (Item item : goods.subList(1, 3)) {
            assertThat(merchants.buy(visitor.id(), item.id().value(), 5)).isTrue();
        }
        assertThat(items.load(bot).items()).isEmpty();
        assertThat(stalls.isOpen(bot)).as("everything is sold").isFalse();
        assertThat(merchants.isVisiting(visitor.id())).isFalse();
    }

    private void becomeMerchant(PlayerCharacter player) {
        merchants.organize(player.id());
        give(player.id(), 50, 1);
        merchants.offer(player.id(), items.load(player.id()).items().getFirst().id().value(), 1, 5);
        assertThat(merchants.openStand(player.id())).isInstanceOf(StandOutcome.Accepted.class);
        exchanges.leave(player.id());
        presence.remove(player.id());
    }

    @Test
    void itGivesItsPlaceToARealPlayer() {
        CharacterId sameCell = standing("Assis", 100);
        CharacterId further = standing("Lointain", 102);
        becomeMerchant(player("Alix", 100));
        assertThat(stalls.isOpen(sameCell)).as("this cell is taken").isFalse();
        assertThat(stalls.isOpen(further)).isTrue();

        becomeMerchant(player("Blaise", 110));
        becomeMerchant(player("Camille", 112));
        becomeMerchant(player("Dominique", 114));
        assertThat(stands.standsOn(MARKET)).hasSize(MerchantStand.MAX_PER_MAP);
        assertThat(stalls.isOpen(further)).isTrue();
        assertThat(stalls.open(bot("Tardif", 120, 3), CLOCK.instant())).as("the map is full for a bot").isFalse();
        becomeMerchant(player("Emmanuelle", 116));
        assertThat(stalls.isOpen(further)).as("the last place of the map").isFalse();
        assertThat(stands.standsOn(MARKET)).hasSize(MerchantStand.MAX_PER_MAP).noneMatch(stand -> stand.owner().isBot());

        PlayerCharacter late = player("Francoise", 118);
        give(late.id(), 50, 1);
        merchants.organize(late.id());
        merchants.offer(late.id(), items.load(late.id()).items().getFirst().id().value(), 1, 5);
        assertThat(merchants.openStand(late.id())).as("full of real players").isInstanceOf(StandOutcome.Refused.class);
        assertThat(stands.takeEarnings(sameCell)).isZero();
    }
}
