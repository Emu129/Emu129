package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.incoming.GameRequest;

/** Contacts, groupes, échanges, boutiques et listes de combats, tels que les découpe le client 1.29. */
class SocialAndTradeEncodingTest {

    private static final ItemView WHEAT = new ItemView(26, 40, 3, -1, List.of());
    private static final SocialResponse.OnlineContact FRIEND = new SocialResponse.OnlineContact(7, "Alma", 80, 1, 81,
            true, false);

    @Test
    void aContactListEndsWithASeparatorEvenWhenEmpty() {
        assertThat(new SocialResponse.ContactList(GameRequest.ContactListKind.FRIENDS, List.of()).encode())
                .isEqualTo("FL|");
        assertThat(new SocialResponse.ContactList(GameRequest.ContactListKind.ENEMIES, List.of()).encode())
                .isEqualTo("iL|");
    }

    @Test
    void anOfflineContactShowsOnlyItsAccountAndItsNote() {
        assertThat(new SocialResponse.ContactList(GameRequest.ContactListKind.FRIENDS, List.of(
                new SocialResponse.ContactEntry("Rawz", "", Optional.empty()),
                new SocialResponse.ContactEntry("Zwar", "ami", Optional.empty()))).encode())
                .isEqualTo("FL|Rawz|Zwar,ami");
    }

    @Test
    void anOnlineContactShowsItsCharacterAndHidesItsLevelUnlessMutual() {
        SocialResponse.OnlineContact fighting = new SocialResponse.OnlineContact(7, "Alma", 80, 1, 81, true, true);
        SocialResponse.OnlineContact stranger = new SocialResponse.OnlineContact(7, "Alma", 80, 1, 81, false, true);

        assertThat(new SocialResponse.ContactEntry("Rawz", "", Optional.of(FRIEND)).encode())
                .isEqualTo("Rawz;1;Alma;80;-1;;1;81;0;7");
        assertThat(new SocialResponse.ContactEntry("Rawz", "ami", Optional.of(fighting)).encode())
                .isEqualTo("Rawz,ami;2;Alma;80;-1;;1;81;0;7");
        assertThat(new SocialResponse.ContactEntry("Rawz", "", Optional.of(stranger)).encode())
                .isEqualTo("Rawz;?;Alma;?;-1;;1;81;0;7");
    }

    @Test
    void contactsAreRemovedAndFriendAlertsSwitched() {
        assertThat(new SocialResponse.ContactRemoved(GameRequest.ContactListKind.FRIENDS, true).encode())
                .isEqualTo("FDK");
        assertThat(new SocialResponse.ContactRemoved(GameRequest.ContactListKind.ENEMIES, false).encode())
                .isEqualTo("iDEf");
        assertThat(new SocialResponse.FriendConnectionAlerts(true).encode()).isEqualTo("FO+");
        assertThat(new SocialResponse.FriendConnectionAlerts(false).encode()).isEqualTo("FO-");
    }

    @Test
    void theSpouseShowsWhereSheIsOnlyWhenOnline() {
        assertThat(new SocialResponse.Spouse(7, "Alma", 81, List.of(1, -1, 255), 80, OptionalInt.empty(), false,
                false).encode()).isEqualTo("FSAlma|81|1|-1|255|");
        assertThat(new SocialResponse.Spouse(7, "Alma", 81, List.of(1, -1, 255), 80, OptionalInt.of(7411), true,
                false).encode()).isEqualTo("FSAlma|81|1|-1|255|7411|80|1|0|7");
        assertThat(new SocialResponse.Spouse(7, "Alma", 81, List.of(1, -1, 255), 80, OptionalInt.of(7411), false,
                true).encode()).isEqualTo("FSAlma|81|1|-1|255|7411|80|0|1|7");
        assertThat(new SocialResponse.MarriageConcluded(7, 8, -3, true).encode()).isEqualTo("GA;618;7;7,8,-3");
        assertThat(new SocialResponse.MarriageConcluded(7, 8, -3, false).encode()).isEqualTo("GA;619;7;7,8,-3");
    }

    @Test
    void partyMembersAreListedWithTheirLookAndTheirLife() {
        PartyResponse.PartyMemberView alma = new PartyResponse.PartyMemberView(7, "Alma", 81, 0xFF0000, -1, 0xFF,
                ItemView.Accessories.NONE, 40, 55, 12, 100, 110);
        PartyResponse.PartyMemberView bou = new PartyResponse.PartyMemberView(8, "Bou", 80, -1, -1, -1,
                new ItemView.Accessories(44, 2411, -1, -1, -1), 55, 55, 1, 0, 100);

        assertThat(alma.encode()).isEqualTo("7;Alma;81;16711680;-1;255;,,,,;40,55;12;100;110;0");
        assertThat(new PartyResponse.PartyMembersAdded(List.of(alma, bou)).encode())
                .isEqualTo("PM+7;Alma;81;16711680;-1;255;,,,,;40,55;12;100;110;0|8;Bou;80;-1;-1;-1;2c,96b,,,;55,55;1;0;100;0");
        assertThat(new PartyResponse.PartyMembersAdded(List.of()).encode()).isEqualTo("PM+");
    }

    @Test
    void thePartyFollowsLocatesAndLeaves() {
        assertThat(new PartyResponse.PartyMemberFollowed(OptionalLong.of(7)).encode()).isEqualTo("PFK7");
        assertThat(new PartyResponse.PartyMemberFollowed(OptionalLong.empty()).encode()).isEqualTo("PFK");
        assertThat(new PartyResponse.PartyLeft(OptionalLong.of(7)).encode()).isEqualTo("PV7");
        assertThat(new PartyResponse.PartyLeft(OptionalLong.empty()).encode()).isEqualTo("PV");
        assertThat(new PartyResponse.PartyLocated(List.of(
                new PartyResponse.MemberLocation(7, "Alma", 7411, new MapResponse.MapPoint(4, -19)),
                new PartyResponse.MemberLocation(8, "Bou", 7412, new MapResponse.MapPoint(5, -18)))).encode())
                .isEqualTo("IH4;-19;7411;2;7;Alma|5;-18;7412;2;8;Bou");
        assertThat(new PartyResponse.PartyLocated(List.of()).encode()).isEqualTo("IH");
        assertThat(new MapResponse.CompassPointed(Optional.of(new MapResponse.MapPoint(4, -19))).encode())
                .isEqualTo("IC4|-19");
        assertThat(new MapResponse.CompassPointed(Optional.empty()).encode()).isEqualTo("IC|");
    }

    @Test
    void anItemPutInATradeShowsItsDetailsOnlyToTheOtherSide() {
        assertThat(new ExchangeResponse.TradeItemChanged(true, WHEAT, 2).encode()).isEqualTo("EMKO+26|2");
        assertThat(new ExchangeResponse.TradeItemChanged(false, WHEAT, 2).encode()).isEqualTo("EmKO+26|2|40|");
        assertThat(new ExchangeResponse.TradeItemChanged(false, WHEAT, 1).encode()).isEqualTo("EmKO+26|1|40|");
        assertThat(new ExchangeResponse.TradeItemChanged(true, WHEAT, 0).encode()).isEqualTo("EMKO-26");
        assertThat(new ExchangeResponse.TradeItemChanged(false, WHEAT, 0).encode()).isEqualTo("EmKO-26");
    }

    @Test
    void aTradeFollowsItsKamasItsReadinessAndItsEnd() {
        assertThat(new ExchangeResponse.TradeKamasChanged(true, 500).encode()).isEqualTo("EMKG500");
        assertThat(new ExchangeResponse.TradeKamasChanged(false, 500).encode()).isEqualTo("EmKG500");
        assertThat(new ExchangeResponse.TradeReadinessChanged(7, true).encode()).isEqualTo("EK17");
        assertThat(new ExchangeResponse.TradeReadinessChanged(7, false).encode()).isEqualTo("EK07");
        assertThat(new ExchangeResponse.ExchangeClosed(true).encode()).isEqualTo("EVa");
        assertThat(new ExchangeResponse.ExchangeClosed(false).encode()).isEqualTo("EV");
    }

    @Test
    void aStorageListsItsItemsThenItsKamasWhenItHasSome() {
        assertThat(new ExchangeResponse.StorageContent(List.of(WHEAT), 0).encode()).isEqualTo("ELO1a~28~3~~;");
        assertThat(new ExchangeResponse.StorageContent(List.of(WHEAT, WHEAT), 1500).encode())
                .isEqualTo("ELO1a~28~3~~;O1a~28~3~~;G1500");
        assertThat(new ExchangeResponse.StorageContent(List.of(), 0).encode()).isEqualTo("EL");
    }

    @Test
    void anNpcShopListsItsTemplatesAndAnswersEachDeal() {
        assertThat(new ExchangeResponse.ShopItems(List.of(
                new ExchangeResponse.ShopItems.ShopItem(289, List.of(), OptionalInt.empty(), 0),
                new ExchangeResponse.ShopItems.ShopItem(311, List.of(), OptionalInt.of(20504), 8))).encode())
                .isEqualTo("EL289;|311;;20504;8");
        assertThat(new ExchangeResponse.ShopItems(List.of()).encode()).isEqualTo("EL");
        assertThat(new ExchangeResponse.ShopBought(true).encode()).isEqualTo("EBK");
        assertThat(new ExchangeResponse.ShopBought(false).encode()).isEqualTo("EBE");
        assertThat(new ExchangeResponse.ShopSold(true).encode()).isEqualTo("ESK");
        assertThat(new ExchangeResponse.ShopSold(false).encode()).isEqualTo("ESE");
    }

    @Test
    void theFightsOfAMapAreListedWithTheirTeams() {
        FightFlagResponse.FightList.Entry fight = new FightFlagResponse.FightList.Entry(3, 60_000,
                new FightFlagResponse.FightList.Team(false, 2), new FightFlagResponse.FightList.Team(true, 4));

        assertThat(new FightFlagResponse.FightList(List.of(fight, fight)).encode())
                .isEqualTo("fL3;60000;0,0,2;1,0,4|3;60000;0,0,2;1,0,4");
        assertThat(new FightFlagResponse.FightList(List.of()).encode()).isEqualTo("fL");
        assertThat(new FightFlagResponse.FightDetails(3, List.of(new FightFlagResponse.FightDetails.Member("Alma", 80),
                new FightFlagResponse.FightDetails.Member("Bou", 12)),
                List.of(new FightFlagResponse.FightDetails.Member("Larve", 2))).encode())
                .isEqualTo("fD3|Alma~80;Bou~12|Larve~2");
    }

    @Test
    void theOptionsOfAFightAreShownOnItsFlag() {
        assertThat(new FightFlagResponse.SpectatorsBlocked(7, true).encode()).isEqualTo("Go+S7");
        assertThat(new FightFlagResponse.SpectatorsBlocked(7, false).encode()).isEqualTo("Go-S7");
        assertThat(new FightFlagResponse.FlagOption(7, FightFlagResponse.FlagOption.Option.CLOSED, true).encode())
                .isEqualTo("Go+A7");
        assertThat(new FightFlagResponse.FlagOption(7, FightFlagResponse.FlagOption.Option.PARTY_ONLY, false).encode())
                .isEqualTo("Go-P7");
        assertThat(new FightFlagResponse.FlagOption(7, FightFlagResponse.FlagOption.Option.HELP_WANTED, true).encode())
                .isEqualTo("Go+H7");
    }

    @Test
    void lifeChangesAreSignedAndCarryTheirElementWhenTheyHaveOne() {
        assertThat(new FightResponse.LifeChanged(7, -1, -12, Optional.empty()).encode()).isEqualTo("GA;100;7;-1,-12");
        assertThat(new FightResponse.LifeChanged(7, -1, 0, Optional.empty()).encode()).isEqualTo("GA;100;7;-1,+0");
        assertThat(new FightResponse.LifeChanged(7, 8, 20, Optional.of(3)).encode()).isEqualTo("GA;100;7;8,+20,3");
    }

    @Test
    void zaapsAndZaapisListTheirDestinationsWithTheFare() {
        assertThat(new DialogResponse.ZaapList(7411, List.of(new DialogResponse.ZaapList.ZaapDestination(7411, 0),
                new DialogResponse.ZaapList.ZaapDestination(4263, 120))).encode()).isEqualTo("WC7411|7411;0|4263;120");
        assertThat(new DialogResponse.ZaapiList(4263, List.of(4264, 4265), 20).encode())
                .isEqualTo("Wc4263|4264;20|4265;20");
    }

    @Test
    void smallStatesOfTheGameHaveTheirOwnMessage() {
        assertThat(new CharacterResponse.ExperienceLock(true).encode()).isEqualTo("Au1");
        assertThat(new CharacterResponse.ExperienceLock(false).encode()).isEqualTo("Au0");
        assertThat(new CharacterResponse.AllItemDrops(true).encode()).isEqualTo("Ai1");
        assertThat(new CharacterResponse.AllItemDrops(false).encode()).isEqualTo("Ai0");
        assertThat(new ItemResponse.DropRefused(true).encode()).isEqualTo("ODEF");
        assertThat(new ItemResponse.DropRefused(false).encode()).isEqualTo("ODEE");
        assertThat(new SocialResponse.EmotePlayed(7, OptionalInt.of(3)).encode()).isEqualTo("eUK7|3");
        assertThat(new SocialResponse.EmotePlayed(7, OptionalInt.empty()).encode()).isEqualTo("eUK7|");
        assertThat(new MapResponse.ServerDate(LocalDate.of(2026, 12, 28)).encode()).isEqualTo("BD656|11|28");
        assertThat(new MapResponse.GroundItemsShown(List.of(new MapResponse.GroundItemsShown.GroundItemView(250,
                289), new MapResponse.GroundItemsShown.GroundItemView(251, 311))).encode())
                .isEqualTo("GDO+250;289;0|251;311;0");
        assertThat(new CharacterResponse.TitleList(OptionalInt.of(5), List.of(new CharacterResponse.TitleList.TitleEntry(5,
                ""), new CharacterResponse.TitleList.TitleEntry(9, "Alma"))).encode()).isEqualTo("nT5|5:5*,9:9*Alma");
        assertThat(new CharacterResponse.TitleList(OptionalInt.empty(), List.of()).encode()).isEqualTo("nT0|");
    }
}
