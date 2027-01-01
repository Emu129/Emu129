package fr.emu129.protocol.incoming;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.codec.PathCodec;

class GameMessageParserTest {

    private final GameMessageParser parser = new GameMessageParser();

    @Test
    void parsesCharacterMessages() {
        assertThat(parser.parse("ATabc")).isEqualTo(new GameRequest.Ticket("abc"));
        assertThat(parser.parse("ALf")).isEqualTo(new GameRequest.CharacterList());
        assertThat(parser.parse("AAbou-tal|8|1|16711680|-1|255"))
                .isEqualTo(new GameRequest.CharacterCreation("bou-tal", 8, 1, 16711680, -1, 255));
        assertThat(parser.parse("AD12|Blue")).isEqualTo(new GameRequest.CharacterDeletion(12, "Blue"));
        assertThat(parser.parse("AD12")).isEqualTo(new GameRequest.CharacterDeletion(12, ""));
        assertThat(parser.parse("AS7")).isEqualTo(new GameRequest.CharacterSelection(7));
        assertThat(parser.parse("Ai1234")).isEqualTo(new GameRequest.Acknowledged("Ai"));
        assertThat(parser.parse("qping")).isEqualTo(new GameRequest.Ping(true));
    }

    @Test
    void reportsMalformedAndUnknownMessages() {
        assertThat(parser.parse("ASabc")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AAname|8")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AAname|x|1|1|1|1")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AT")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("ER|")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EHS|")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EMO-0|1")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA300ac5")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA300161;x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA300161;241")).isEqualTo(new GameRequest.SpellCastRequest(161, 241));
        assertThat(parser.parse("GA303241")).isEqualTo(new GameRequest.CloseCombatRequest(241));
        assertThat(parser.parse("GA303x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA400ac5")).isEqualTo(new ClientMessage.Unknown("GA400ac5"));
        assertThat(parser.parse("GA500ac5")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("DRx|1")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Z")).isEqualTo(new ClientMessage.Unknown("Z"));
    }

    @Test
    void parsesTheExperienceLock() {
        assertThat(parser.parse("Au1")).isEqualTo(new GameRequest.ExperienceLock(true));
        assertThat(parser.parse("Au0")).isEqualTo(new GameRequest.ExperienceLock(false));
        assertThat(parser.parse("Au")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Au50")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesCharacteristicBoostsOnceOrManyTimes() {
        assertThat(parser.parse("AB15")).isEqualTo(new GameRequest.CharacteristicBoost(15, OptionalInt.empty()));
        assertThat(parser.parse("AB15|995"))
                .isEqualTo(new GameRequest.CharacteristicBoost(15, OptionalInt.of(995)));
        assertThat(parser.parse("ABx")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AB15|")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AB15|0")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AB15|-3")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AB15|99999999999")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("AB15|1|2")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesQuestJournalRequests() {
        assertThat(parser.parse("QL")).isEqualTo(new GameRequest.QuestList());
        assertThat(parser.parse("QS183")).isEqualTo(new GameRequest.QuestSteps(183));
        assertThat(parser.parse("QS183|+1")).isEqualTo(new GameRequest.QuestSteps(183));
        assertThat(parser.parse("QSx")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesFightMessages() {
        assertThat(parser.parse("Gp263")).isEqualTo(new GameRequest.FightPlaceChange(263));
        assertThat(parser.parse("GR1")).isEqualTo(new GameRequest.FightReady(true));
        assertThat(parser.parse("GR0")).isEqualTo(new GameRequest.FightReady(false));
        assertThat(parser.parse("Gt")).isEqualTo(new GameRequest.TurnPass());
        assertThat(parser.parse("GT")).isEqualTo(new GameRequest.TurnAcknowledged());
        assertThat(parser.parse("GQ")).isEqualTo(new GameRequest.FightLeave());
        assertThat(parser.parse("GQ12")).isEqualTo(new GameRequest.FightExpulsion(12));
        assertThat(parser.parse("GQ-3")).as("a monster").isEqualTo(new GameRequest.FightExpulsion(-3));
        assertThat(parser.parse("GQx")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Gpx")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GR2")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesGameEntryAndChat() {
        assertThat(parser.parse("GC1")).isEqualTo(new GameRequest.GameContextCreation(1));
        assertThat(parser.parse("GI")).isEqualTo(new GameRequest.MapInformation());
        assertThat(parser.parse("BM*|Salut|")).isEqualTo(new GameRequest.ChatMessage("*", "Salut", ""));
        assertThat(parser.parse("BM*|a|b|c")).isEqualTo(new GameRequest.ChatMessage("*", "a|b", "c"));
        assertThat(parser.parse("BM*|sans fin")).isEqualTo(new GameRequest.ChatMessage("*", "sans fin", ""));
        assertThat(parser.parse("BM|vide")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GCx")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesHousesAndTheirCodes() {
        assertThat(parser.parse("GA50798")).isEqualTo(new GameRequest.HouseRequest.IndoorAction(98));
        assertThat(parser.parse("GA507x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("hB100000")).isEqualTo(new GameRequest.HouseRequest.Purchase(100_000));
        assertThat(parser.parse("hS0")).isEqualTo(new GameRequest.HouseRequest.PriceChange(0));
        assertThat(parser.parse("hSNaN")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("hV")).isEqualTo(new GameRequest.HouseRequest.SaleClose());
        assertThat(parser.parse("hQ12")).isEqualTo(new GameRequest.HouseRequest.KickOut(12));
        assertThat(parser.parse("hZ")).isEqualTo(new ClientMessage.Unknown("hZ"));
        assertThat(parser.parse("KK0|12______")).isEqualTo(new GameRequest.HouseRequest.CodeEntry("12______"));
        assertThat(parser.parse("KK1|-")).isEqualTo(new GameRequest.HouseRequest.CodeEntry(""));
        assertThat(parser.parse("KK2|1")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("KV")).isEqualTo(new GameRequest.HouseRequest.CodeClose());
        assertThat(new GameRequest.HouseRequest.CodeEntry("12").toString()).doesNotContain("12");
    }

    @Test
    void parsesMovement() {
        assertThat(parser.parse("GA001bfHdgL")).isEqualTo(new GameRequest.MovementRequest(List.of(
                new PathCodec.Segment(1, 5 * 64 + 33), new PathCodec.Segment(3, 6 * 64 + 37))));
        assertThat(parser.parse("GA001bf")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA001zaa")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GKK0")).isEqualTo(new GameRequest.ActionFinished(0));
        assertThat(parser.parse("GKE0|311")).isEqualTo(new GameRequest.ActionInterrupted(0, 311));
        assertThat(parser.parse("GKE0")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA500268;114")).isEqualTo(new GameRequest.Interaction(268, 114));
        assertThat(parser.parse("GA90012")).isEqualTo(new GameRequest.Challenge(12));
        assertThat(parser.parse("GA90112")).isEqualTo(new GameRequest.ChallengeAnswer(12, true));
        assertThat(parser.parse("GA90212")).isEqualTo(new GameRequest.ChallengeAnswer(12, false));
        assertThat(parser.parse("GP*")).isEqualTo(new GameRequest.WingsLossQuery());
        assertThat(parser.parse("GP+")).isEqualTo(new GameRequest.WingsToggle(true));
        assertThat(parser.parse("GP-")).isEqualTo(new GameRequest.WingsToggle(false));
        assertThat(parser.parse("GP?")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA90612")).isEqualTo(new GameRequest.Aggression(12));
        assertThat(parser.parse("GA9035;12")).isEqualTo(new GameRequest.FightJoin(5, 12));
        assertThat(parser.parse("GA9035")).isEqualTo(new GameRequest.FightWatching(5));
        assertThat(parser.parse("GA903x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA9035;")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("fL")).isEqualTo(new GameRequest.FightList());
        assertThat(parser.parse("fD5")).isEqualTo(new GameRequest.FightDetails(5));
        assertThat(parser.parse("fD")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA03429")).isEqualTo(new GameRequest.DocumentQuest(29));
        assertThat(parser.parse("GA034x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("dV")).isEqualTo(new GameRequest.DocumentClose());
        assertThat(parser.parse("fN"))
                .isEqualTo(new GameRequest.TeamOptionToggle(GameRequest.TeamOptionKind.CLOSED));
        assertThat(parser.parse("Gf250")).isEqualTo(new GameRequest.CellPointing(250));
        assertThat(parser.parse("Gf")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Gdi3")).isEqualTo(new GameRequest.ChallengeTargetQuery(3));
        assertThat(parser.parse("Gdi")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Gdx3")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("fS")).isEqualTo(new GameRequest.SpectatorsToggle());
        assertThat(parser.parse("GA9765;12")).isEqualTo(new GameRequest.FriendFightWatching(5, 12));
        assertThat(parser.parse("GA9765")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("PL12")).isEqualTo(new GameRequest.PartyPromotion(12));
        assertThat(parser.parse("PL")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("PF+12")).isEqualTo(new GameRequest.PartyFollow(12, true, false));
        assertThat(parser.parse("PF-12")).isEqualTo(new GameRequest.PartyFollow(12, false, false));
        assertThat(parser.parse("PG+12")).isEqualTo(new GameRequest.PartyFollow(12, true, true));
        for (String raw : List.of("PF", "PF+", "PF12", "PG+x")) {
            assertThat(parser.parse(raw)).as(raw).isInstanceOf(ClientMessage.Malformed.class);
        }
        assertThat(parser.parse("PW")).isEqualTo(new GameRequest.PartyLocation());
        assertThat(parser.parse("PIAmi")).isEqualTo(new GameRequest.PartyInvite("Ami"));
        assertThat(parser.parse("PI")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("PA")).isEqualTo(new GameRequest.PartyAccept());
        assertThat(parser.parse("PR")).isEqualTo(new GameRequest.PartyRefuse());
        assertThat(parser.parse("PV")).isEqualTo(new GameRequest.PartyLeave(OptionalLong.empty()));
        assertThat(parser.parse("PV12")).isEqualTo(new GameRequest.PartyLeave(OptionalLong.of(12)));
        assertThat(parser.parse("PVx")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("GA900x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("DC-3")).isEqualTo(new GameRequest.DialogStart(-3));
        assertThat(parser.parse("DR318|259")).isEqualTo(new GameRequest.DialogAnswer(318, 259));
        assertThat(parser.parse("Wu4263")).isEqualTo(new GameRequest.ZaapiTravel(4263));
        assertThat(parser.parse("Wv")).isEqualTo(new GameRequest.ZaapiClose());
        assertThat(parser.parse("VB")).isEqualTo(new GameRequest.BankAnywhere());
        assertThat(parser.parse("VZ")).isEqualTo(new GameRequest.ZaapAnywhere());
        assertThat(parser.parse("WS")).isEqualTo(new GameRequest.ZaapSave());
        assertThat(parser.parse("WU7411")).isEqualTo(new GameRequest.ZaapTravel(7411));
    }

    @Test
    void parsesItemActions() {
        assertThat(parser.parse("OM12|6")).isEqualTo(new GameRequest.ItemMove(12, 6, 1));
        assertThat(parser.parse("OM12|-1")).isEqualTo(new GameRequest.ItemMove(12, -1, 1));
        assertThat(parser.parse("OM12|35|4")).isEqualTo(new GameRequest.ItemMove(12, 35, 4));
        assertThat(parser.parse("OD12|3")).isEqualTo(new GameRequest.ItemDrop(12, 3));
        assertThat(parser.parse("Od12|3")).isEqualTo(new GameRequest.ItemDestruction(12, 3));
        assertThat(parser.parse("OM12")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Odx|1")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesFavoritesBatchUsesAndGroupedTransfers() {
        assertThat(parser.parse("Ol12,1")).isEqualTo(new GameRequest.ItemFavorite(12, true));
        assertThat(parser.parse("Ol12,0")).isEqualTo(new GameRequest.ItemFavorite(12, false));
        assertThat(parser.parse("Ol12")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Ol12,2")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("OU12|||5")).isEqualTo(
                new GameRequest.ItemUse(12, OptionalLong.empty(), OptionalInt.empty(), 5));
        assertThat(parser.parse("OU12|")).isEqualTo(new GameRequest.ItemUse(12));
        assertThat(parser.parse("ET1|1,2,3")).isEqualTo(new GameRequest.TransferAll(false, Set.of(1L, 2L, 3L)));
        assertThat(parser.parse("ET2|9")).isEqualTo(new GameRequest.TransferAll(true, Set.of(9L)));
        assertThat(parser.parse("ET1|")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("ET3|9")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesSpellBarGestures() {
        assertThat(parser.parse("GA61812")).isEqualTo(new GameRequest.SpouseRequest.PriestAnswer(true));
        assertThat(parser.parse("GA61912")).isEqualTo(new GameRequest.SpouseRequest.PriestAnswer(false));
        assertThat(parser.parse("FJS")).isEqualTo(new GameRequest.SpouseRequest.Join());
        assertThat(parser.parse("FJC+")).isEqualTo(new GameRequest.SpouseRequest.Follow(true));
        assertThat(parser.parse("FJC-")).isEqualTo(new GameRequest.SpouseRequest.Follow(false));
        assertThat(parser.parse("FJ")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("SF169")).isEqualTo(new GameRequest.SpellForgetting(OptionalInt.of(169)));
        assertThat(parser.parse("SF-1")).isEqualTo(new GameRequest.SpellForgetting(OptionalInt.empty()));
        assertThat(parser.parse("TV3|213|7")).isEqualTo(new GameRequest.ScenarioEnd(3));
        assertThat(parser.parse("TV0")).isEqualTo(new GameRequest.ScenarioEnd(0));
        assertThat(parser.parse("TV")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("SM169|5")).isEqualTo(new GameRequest.SpellMove(169, 5));
        assertThat(parser.parse("SR5")).isEqualTo(new GameRequest.SpellRemoval(5));
        for (String malformed : List.of("SM", "SM169", "SM169|x", "SR", "SRx")) {
            assertThat(parser.parse(malformed)).as(malformed).isInstanceOf(ClientMessage.Malformed.class);
        }
    }

    @Test
    void parsesItemBarGestures() {
        assertThat(parser.parse("OrA3;12")).isEqualTo(new GameRequest.ItemShortcutAddition(3, 12));
        assertThat(parser.parse("OrM3;14")).isEqualTo(new GameRequest.ItemShortcutMove(3, 14));
        assertThat(parser.parse("OrR14")).isEqualTo(new GameRequest.ItemShortcutRemoval(14));
        for (String malformed : List.of("Or", "OrA3", "OrA;12", "OrA3;x", "OrM3;", "OrR", "OrQ3;1")) {
            assertThat(parser.parse(malformed)).as(malformed).isInstanceOf(ClientMessage.Malformed.class);
        }
    }

    @Test
    void parsesLivingItemActions() {
        assertThat(parser.parse("Ox12|6")).isEqualTo(new GameRequest.LivingItemDissociation(12));
        assertThat(parser.parse("Of12|6|40")).isEqualTo(new GameRequest.LivingItemFeeding(12, 40));
        assertThat(parser.parse("Os12|-1|3")).isEqualTo(new GameRequest.LivingItemSkinChange(12, 3));
        assertThat(parser.parse("Ox12")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Of12|6")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Os12|6|x")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesAuctionMessages() {
        assertThat(parser.parse("ER4|12|311")).isEqualTo(new GameRequest.ExchangeRequest(4, 12));
        assertThat(parser.parse("ER6|")).isEqualTo(new GameRequest.ExchangeRequest(6, 0));
        assertThat(parser.parse("ER15|")).isEqualTo(new GameRequest.ExchangeRequest(15, 0));
        assertThat(parser.parse("EO")).isEqualTo(new GameRequest.OgrineBalance());
        assertThat(parser.parse("Eq")).isEqualTo(new GameRequest.MerchantQuote());
        assertThat(parser.parse("EQ")).isEqualTo(new GameRequest.MerchantStart());
        assertThat(parser.parse("ER13|12|101")).isEqualTo(new GameRequest.ExchangeRequest(13, 12, 101));
        assertThat(parser.parse("EP1O+12|2")).isEqualTo(new GameRequest.CraftPaymentItem(false, true, 12, 2));
        assertThat(parser.parse("EP2O-12|2")).isEqualTo(new GameRequest.CraftPaymentItem(true, false, 12, 2));
        assertThat(parser.parse("EP2G500")).isEqualTo(new GameRequest.CraftPaymentKamas(true, 500));
        assertThat(parser.parse("EP3G500")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EP1")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EW+")).isEqualTo(new GameRequest.CraftPublicMode(true));
        assertThat(parser.parse("EJF2")).isEqualTo(new GameRequest.CraftersOfJob(2));
        assertThat(parser.parse("EJ2")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("JO1|5|3")).isEqualTo(new GameRequest.JobOptionsChange(1, 5, 3));
        assertThat(parser.parse("JO1|5")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EW")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("ER10|-3")).isEqualTo(new GameRequest.ExchangeRequest(10, -3));
        assertThat(parser.parse("EMO+12|2|1500")).isEqualTo(new GameRequest.PricedItemOffer(12, 2, 1500));
        assertThat(parser.parse("EMO+12|2|x")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EMO-12|1")).isEqualTo(new GameRequest.ExchangeItemMove(false, 12, 1));
        assertThat(parser.parse("EMO-12|1-13|10")).isEqualTo(new GameRequest.ExchangeItemMoves(List.of(
                new GameRequest.ExchangeItemMove(false, 12, 1), new GameRequest.ExchangeItemMove(false, 13, 10))));
        assertThat(parser.parse("EMO-12|1-13")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EHT33")).isEqualTo(new GameRequest.AuctionRequest.BrowseType(33));
        assertThat(parser.parse("EHl468")).isEqualTo(new GameRequest.AuctionRequest.BrowseTemplate(468));
        assertThat(parser.parse("EHP468")).isEqualTo(new GameRequest.AuctionRequest.AveragePrice(468));
        assertThat(parser.parse("EHS33|468")).isEqualTo(new GameRequest.AuctionRequest.Search(33, 468));
        assertThat(parser.parse("EHB4|2|1500")).isEqualTo(new GameRequest.AuctionRequest.Purchase(4, 2, 1500));
        assertThat(parser.parse("EHB4|2")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EHS33")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EHT")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EH")).isInstanceOf(ClientMessage.Unknown.class);
    }

    @Test
    void parsesWorkshopMessages() {
        assertThat(parser.parse("EMO+12|2")).isEqualTo(new GameRequest.ExchangeItemMove(true, 12, 2));
        assertThat(parser.parse("EK")).isEqualTo(new GameRequest.ExchangeReady());
        assertThat(parser.parse("EMR4")).isEqualTo(new GameRequest.CraftRepeat(4));
        assertThat(parser.parse("Ec12")).isEqualTo(new GameRequest.CraftQuantity(12));
        assertThat(parser.parse("Em1")).isEqualTo(new GameRequest.CraftSignature(true));
        assertThat(parser.parse("EFa7;3")).isEqualTo(new GameRequest.ForgeBagChange(7, 3, true));
        assertThat(parser.parse("EFr7;1")).isEqualTo(new GameRequest.ForgeBagChange(7, 1, false));
        assertThat(parser.parse("EFm1;7;2")).isEqualTo(new GameRequest.ForgeBenchMove(7, 2, true));
        assertThat(parser.parse("EFm0;7;2")).isEqualTo(new GameRequest.ForgeBenchMove(7, 2, false));
        assertThat(parser.parse("EFb1")).isEqualTo(new GameRequest.ForgeBagLock(true));
        assertThat(parser.parse("EFl0")).isEqualTo(new GameRequest.ForgeAll(false));
        assertThat(parser.parse("EFa7")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("EFm2;7;1")).isInstanceOf(ClientMessage.Unknown.class);
        assertThat(parser.parse("EF")).isInstanceOf(ClientMessage.Unknown.class);
        assertThat(parser.parse("EMr")).isEqualTo(new GameRequest.CraftRepeatStop());
        assertThat(parser.parse("EL")).isEqualTo(new GameRequest.CraftReplay());
        assertThat(parser.parse("EMRx")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesMountStorageMessages() {
        assertThat(parser.parse("Efm0|1|7")).isEqualTo(new GameRequest.MountRequest.Move(0, 1, 7));
        assertThat(parser.parse("Efr1|7|Foudre")).isEqualTo(new GameRequest.MountRequest.RenameIn(1, 7, "Foudre"));
        assertThat(parser.parse("Eff3|7")).isEqualTo(new GameRequest.MountRequest.FreeIn(3, 7));
        for (String raw : List.of("Ef", "Efm", "Efm0|1", "Efm0|x|7", "Efm0|1|x", "Efr|7|Foudre", "Eff1")) {
            assertThat(parser.parse(raw)).as(raw).isInstanceOf(ClientMessage.Malformed.class);
        }
        assertThat(parser.parse("Efc1|7")).isEqualTo(new GameRequest.MountRequest.CastrateIn(1, 7));
        assertThat(parser.parse("EfF1|7|42|3")).isEqualTo(new GameRequest.MountRequest.FeedIn(1, 7, 42, 3));
        assertThat(parser.parse("EfF1|7|x|3")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Rp-1000007")).isEqualTo(new GameRequest.MountRequest.ParkedDescription(-1_000_007));
        assertThat(parser.parse("Efz1|7")).isInstanceOf(ClientMessage.Unknown.class);
    }

    @Test
    void refusesIdsThatNameNoPlayerAndEmptyActionEnds() {
        for (String raw : List.of("PV0", "PV-1", "GA9000", "GA900-1", "GA901-5", "GA902-5", "GA9060",
                "GK", "GK|", "GK||", "GK|||", "GK1|", "GKK", "GKE", "GKE|", "GKE1|")) {
            assertThat(parser.parse(raw)).as(raw).isInstanceOf(ClientMessage.Malformed.class);
        }
    }

    @Test
    void parsesGuildMessages() {
        assertThat(parser.parse("gC9|255|36|0|Les Bouftous"))
                .isEqualTo(new GameRequest.GuildRequest.Creation(9, 255, 36, 0, "Les Bouftous"));
        assertThat(parser.parse("gV")).isEqualTo(new GameRequest.GuildRequest.CreationCancel());
        assertThat(parser.parse("gIM"))
                .isEqualTo(new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.MEMBERS));
        assertThat(parser.parse("gITV")).isEqualTo(new GameRequest.TaxCollectorRequest.ListClosed());
        assertThat(parser.parse("gJRCompere")).isEqualTo(new GameRequest.GuildRequest.Invite("Compere"));
        assertThat(parser.parse("gJK12")).isEqualTo(new GameRequest.GuildRequest.Accept());
        assertThat(parser.parse("gJE12")).isEqualTo(new GameRequest.GuildRequest.Refuse());
        assertThat(parser.parse("gKCompere")).isEqualTo(new GameRequest.GuildRequest.Dismissal("Compere"));
        assertThat(parser.parse("gP12|2|50|29694"))
                .isEqualTo(new GameRequest.GuildRequest.MemberProfile(12, 2, 50, 29694));
        assertThat(parser.parse("gENCe soir | donjon"))
                .isEqualTo(new GameRequest.GuildRequest.NoteEdition("Ce soir | donjon"));
        assertThat(parser.parse("gEI")).isEqualTo(new GameRequest.GuildRequest.InformationEdition(""));
        assertThat(parser.parse("gER2;Chevalier|3;0"))
                .isEqualTo(new GameRequest.GuildRequest.RankNamesEdition(Map.of(2, "Chevalier", 3, "")));
        assertThat(parser.parse("gER-1;0")).isEqualTo(new GameRequest.GuildRequest.RankNamesReset());
        assertThat(parser.parse("gBk")).isEqualTo(new GameRequest.GuildRequest.Improvement('k'));
        assertThat(parser.parse("gb451")).isEqualTo(new GameRequest.GuildRequest.SpellImprovement(451));
        assertThat(parser.parse("gH")).isEqualTo(new GameRequest.TaxCollectorRequest.Hire());
        assertThat(parser.parse("gF-200003")).isEqualTo(new GameRequest.TaxCollectorRequest.Dismissal(-200003));
        assertThat(parser.parse("gTJ3|-1")).isEqualTo(new GameRequest.TaxCollectorRequest.Defence(3, -1));
        assertThat(parser.parse("gTJ3|12")).isEqualTo(new GameRequest.TaxCollectorRequest.Defence(3, 12));
        assertThat(parser.parse("gTV3")).isEqualTo(new GameRequest.TaxCollectorRequest.DefenceEnd(3));
        assertThat(parser.parse("GA909-200003")).isEqualTo(new GameRequest.TaxCollectorRequest.Attack(-200003));
        for (String malformed : List.of("gC9|x|36|0|Nom", "gC9|1|2|3", "gK", "gJ", "gJR", "gP1|2|3", "gP0|1|2|3",
                "gE", "gER2", "gB", "gbx",
                "gF", "gFx", "gT", "gTJ", "gTJ3", "gTJ3|x", "gTV", "gTVx", "GA909", "GA909x")) {
            assertThat(parser.parse(malformed)).as(malformed).isInstanceOf(ClientMessage.Malformed.class);
        }
        assertThat(parser.parse("gIZ")).isInstanceOf(ClientMessage.Unknown.class);
    }

    @Test
    void parsesHuntMessages() {
        assertThat(parser.parse("Ghr")).isEqualTo(GameRequest.HuntRequest.SEARCH);
        assertThat(parser.parse("Ghu")).isEqualTo(GameRequest.HuntRequest.CANCEL);
        assertThat(parser.parse("GhA")).isEqualTo(GameRequest.HuntRequest.ACCEPT);
        assertThat(parser.parse("Ghx")).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void parsesConquestMessages() {
        assertThat(parser.parse("CB")).isEqualTo(new GameRequest.ConquestRequest.BonusQuery());
        assertThat(parser.parse("Cb")).isEqualTo(new GameRequest.ConquestRequest.BalanceQuery());
        assertThat(parser.parse("CWJ")).isEqualTo(new GameRequest.ConquestRequest.WorldWatch());
        assertThat(parser.parse("CWV")).isEqualTo(new GameRequest.ConquestRequest.WorldWatchEnd());
        assertThat(parser.parse("CIJ")).isEqualTo(new GameRequest.ConquestRequest.PrismWatch());
        assertThat(parser.parse("CIV")).isEqualTo(new GameRequest.ConquestRequest.PrismWatchEnd());
        assertThat(parser.parse("CFJ")).isEqualTo(new GameRequest.ConquestRequest.Defence());
        assertThat(parser.parse("CFV")).isEqualTo(new GameRequest.ConquestRequest.DefenceEnd());
        assertThat(parser.parse("CFS12")).isEqualTo(new GameRequest.ConquestRequest.PlaceExchange(12));
        assertThat(parser.parse("GA912-150003")).isEqualTo(new GameRequest.ConquestRequest.PrismAttack(-150003));
        assertThat(parser.parse("GA512-150003")).isEqualTo(new GameRequest.ConquestRequest.PrismUse(-150003));
        assertThat(parser.parse("Wp5383")).isEqualTo(new GameRequest.ConquestRequest.PrismTravel(5383));
        assertThat(parser.parse("Ww")).isEqualTo(new GameRequest.ConquestRequest.PrismListClose());
        for (String malformed : List.of("CFS", "CFSx", "CFS-1", "GA912", "GA912x", "GA512", "Wp", "Wpx")) {
            assertThat(parser.parse(malformed)).as(malformed).isInstanceOf(ClientMessage.Malformed.class);
        }
        assertThat(parser.parse("C")).isInstanceOf(ClientMessage.Unknown.class);
        assertThat(parser.parse("CZ")).isInstanceOf(ClientMessage.Unknown.class);
    }
}
