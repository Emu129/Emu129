package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.codec.PathCodec;

/** Le format exact attendu par le client 1.29.1. */
class ServerMessageEncodingTest {

    private static final CharacterSummary BOU_TAL = new CharacterSummary(3, "Bou-Tal", 1, 81, 8, 1, 0xFF0000, -1, 0xFF,
            ItemView.Accessories.NONE);

    @Test
    void encodesJointCrafts() {
        ItemView signed = new ItemView(7, 459, 1, -1, List.of(ItemView.Effect.named(988, "Scieur")));
        String effects = "3dc#0#0#0#Scieur";
        assertThat(new JointCraftResponse.PublicMode(true).encode()).isEqualTo("EW+");
        assertThat(new JointCraftResponse.CrafterBook(List.of(2, 13)).encode()).isEqualTo("ECK14|2;13");
        assertThat(new JointCraftResponse.Referenced(2, true).encode()).isEqualTo("Ej+2");
        assertThat(new JointCraftResponse.CrafterUnlisted(2, 9).encode()).isEqualTo("EJ-2;9");
        assertThat(new JointCraftResponse.CrafterListed(2, 9, "Scieur", 60, 898, true, 3, 1, -1, 255, 0,
                new ItemView.Accessories(40, -1, -1, -1, -1), 5, 3).encode())
                .isEqualTo("EJ+2;9;Scieur;60;898;1;3;1;-1,255,0;28,,,,;5,3");
        assertThat(new JointCraftResponse.CrafterSkills(9, List.of(1, 113)).encode()).isEqualTo("EW+9|1;113");
        assertThat(new JointCraftResponse.CrafterSkills(9, List.of()).encode()).isEqualTo("EW-9");
        assertThat(new JointCraftResponse.Requested(1, 2, JointCraftResponse.Role.CLIENT).encode())
                .isEqualTo("ERK1|2|13");
        assertThat(new JointCraftResponse.Opened(JointCraftResponse.Role.CRAFTER, 9, 101, 60).encode())
                .isEqualTo("ECK12|9;101;60");
        assertThat(new JointCraftResponse.PaymentItem(1, true, signed, 2).encode()).isEqualTo("Ep1;O+7|2");
        assertThat(new JointCraftResponse.PaymentItem(2, false, signed, 2).encode())
                .isEqualTo("Ep2;O+7|2|459|" + effects);
        assertThat(new JointCraftResponse.PaymentItem(2, false, signed, 0).encode()).isEqualTo("Ep2;O-7");
        assertThat(new JointCraftResponse.PaymentKamas(1, 50).encode()).isEqualTo("Ep1;G50");
        assertThat(new JointCraftResponse.Result(signed).encode()).isEqualTo("ErKO+7|1|459|" + effects);
        assertThat(new JointCraftResponse.Succeeded(signed, "Client", JointCraftResponse.Role.CRAFTER).encode())
                .isEqualTo("EcK;459;TClient;" + effects);
        assertThat(new JointCraftResponse.Succeeded(signed, "Scieur", JointCraftResponse.Role.CLIENT).encode())
                .isEqualTo("EcK;459;BScieur;" + effects);
    }

    @Test
    void encodesInteractiveObjects() {
        assertThat(new InGameResponse.InteractiveObjectUsed(0, 9, 268, 1500, 4).encode())
                .isEqualTo("GA0;501;9;268,1500,4");
        assertThat(new InGameResponse.InteractiveObjectUsed(0, 9, 268, 11_900, OptionalInt.empty()).encode())
                .as("harvests play the animation of the tool").isEqualTo("GA0;501;9;268,11900");
        assertThat(new InGameResponse.CurrentJob(OptionalInt.of(2)).encode()).isEqualTo("OT2");
        assertThat(new InGameResponse.CurrentJob(OptionalInt.empty()).encode()).isEqualTo("OT");
        assertThat(new InGameResponse.HarvestedQuantity(9, 3).encode()).isEqualTo("IQ9|3");
        assertThat(new InGameResponse.WorkshopOpened(2, 101).encode()).isEqualTo("ECK3|2;101");
        assertThat(new InGameResponse.CraftResult(InGameResponse.CraftResult.Outcome.CRAFTED, 2000).encode())
                .isEqualTo("EcK;2000");
        assertThat(new InGameResponse.CraftResult(InGameResponse.CraftResult.Outcome.FAILED, 2000).encode())
                .isEqualTo("EcEF");
        assertThat(new InGameResponse.CraftResult(InGameResponse.CraftResult.Outcome.NO_RECIPE, 0).encode())
                .isEqualTo("EcEI");
        assertThat(new InGameResponse.CraftLoopProgress(3, 7).encode()).isEqualTo("EA3;7");
        assertThat(new InGameResponse.CraftQuantity(7).encode()).isEqualTo("EQ7");
        assertThat(new InGameResponse.CraftLoopStart(7).encode()).isEqualTo("Ed7");
        assertThat(new JointCraftResponse.Signature(true).encode()).isEqualTo("Ex1");
        assertThat(new JointCraftResponse.Forge(true, List.of(new ItemView(26, 40, 1, -1, List.of()),
                new ItemView(27, 1519, 3, -1, List.of())), 26, 0, 0).encode())
                .isEqualTo("EF1|1a~28~1~~;1b~5ef~3~~;|26;0;0");
        assertThat(new InGameResponse.CraftLoopEnd(1).encode()).isEqualTo("Ea1");
        assertThat(new InGameResponse.InteractiveObjectFrames(List.of(
                new InGameResponse.InteractiveObjectFrames.Frame(268, 3, false),
                new InGameResponse.InteractiveObjectFrames.Frame(300, 5, true))).encode())
                .isEqualTo("GDF|268;3;0|300;5;1");
        assertThat(new InGameResponse.PassagesChanged(List.of(192, 207), true).encode())
                .isEqualTo("GDC192;aaGaaaaaaa801;1|207;aaGaaaaaaa801;1");
        assertThat(new InGameResponse.PassagesChanged(List.of(192), false).encode())
                .isEqualTo("GDC192;aaaaaaaaaa801;1");
    }

    @Test
    void encodesAuctionHouses() {
        assertThat(new AuctionResponse.Opened(true, List.of(1, 10, 100), List.of(42, 33), 1, 1000, 20, -2, 320).encode())
                .isEqualTo("ECK10|1,10,100;33,42;1;1000;20;-2;320");
        assertThat(new AuctionResponse.Opened(false, List.of(1), List.of(), 1, 50, 5, -2, 72).encode())
                .isEqualTo("ECK11|1;;1;50;5;-2;72");
        ItemView hat = new ItemView(7, 2411, 1, -1, List.of(new ItemView.Effect(125, 7, 7)));
        AuctionResponse.ListingView listing = new AuctionResponse.ListingView(hat, 1500, 71);
        assertThat(new AuctionResponse.Listings(List.of()).encode()).isEqualTo("EL");
        assertThat(new AuctionResponse.Listings(List.of(listing, listing)).encode())
                .isEqualTo("EL7;1;2411;7d#7#0#0#0d0+7;1500;71|7;1;2411;7d#7#0#0#0d0+7;1500;71");
        assertThat(new AuctionResponse.ListingAdded(listing).encode())
                .isEqualTo("EmK+7|1|2411|7d#7#0#0#0d0+7|1500|71");
        assertThat(new AuctionResponse.ListingRemoved(7).encode()).isEqualTo("EmK-7");
        assertThat(new AuctionResponse.TemplateList(33, List.of(468, 469)).encode()).isEqualTo("EHL33|468;469");
        assertThat(new AuctionResponse.TemplateList(33, List.of()).encode()).isEqualTo("EHL33|");
        assertThat(new AuctionResponse.TemplateChanged(true, 468).encode()).isEqualTo("EHM+468");
        assertThat(new AuctionResponse.TemplateChanged(false, 468).encode()).isEqualTo("EHM-468");
        AuctionResponse.LineView line = new AuctionResponse.LineView(4, List.of(new ItemView.Effect(125, 7, 7)),
                List.of(new AuctionResponse.PriceView(OptionalLong.of(9), true), AuctionResponse.PriceView.NONE,
                        new AuctionResponse.PriceView(OptionalLong.of(800), false)));
        assertThat(new AuctionResponse.LineList(2411, List.of()).encode()).isEqualTo("EHl2411");
        assertThat(new AuctionResponse.LineList(2411, List.of(line)).encode())
                .isEqualTo("EHl2411|4;7d#7#0#0#0d0+7;9,1;;800");
        assertThat(new AuctionResponse.LineChanged(2411, line).encode())
                .isEqualTo("EHm+4|2411|7d#7#0#0#0d0+7|9,1||800");
        assertThat(new AuctionResponse.LineRemoved(4).encode()).isEqualTo("EHm-4");
        assertThat(new AuctionResponse.AveragePrice(2411, 95).encode()).isEqualTo("EHP2411|95");
        assertThat(new AuctionResponse.SearchResult(true).encode()).isEqualTo("EHSK");
        assertThat(new AuctionResponse.SearchResult(false).encode()).isEqualTo("EHSE");
    }

    @Test
    void encodesTheQuestJournal() {
        assertThat(new InGameResponse.QuestList(List.of()).encode()).isEqualTo("QL|");
        assertThat(new InGameResponse.QuestList(List.of(new InGameResponse.QuestList.QuestEntry(183, true),
                new InGameResponse.QuestList.QuestEntry(184, false))).encode()).isEqualTo("QL|183;1;0|184;0;1");
        assertThat(new InGameResponse.QuestStep(184, 349, List.of(new InGameResponse.QuestStep.Objective(757, true),
                new InGameResponse.QuestStep.Objective(785, false)), List.of(), List.of()).encode())
                .isEqualTo("QS184|349|757,1;785,0||");
    }

    @Test
    void encodesSpellBonusesOfClassItems() {
        assertThat(new InGameResponse.GearSpellBoost(281, 141, 3).encode()).isEqualTo("SB281;141;3");
        assertThat(new ItemView(1, 8619, 1, -1, List.of(ItemView.Effect.raw(287, 145, 0, 25))).encode())
                .endsWith("11f#91#0#19");
    }

    @Test
    void encodesLoginResponses() {
        assertThat(new LoginResponse.ServerList(List.of(new ServerStatus(1, ServerStatus.State.ONLINE, 110, true)))
                .encode()).isEqualTo("AH1;1;110;1");
        assertThat(new LoginResponse.SecretQuestion("Quelle couleur ?").encode()).isEqualTo("AQQuelle+couleur+?");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L,
                List.of(new LoginResponse.CharacterCount(1, 0))).encode()).isEqualTo("AxK31536000000");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L,
                List.of(new LoginResponse.CharacterCount(1, 2))).encode()).isEqualTo("AxK31536000000|1,2");
        assertThat(new LoginResponse.EncryptedGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AXK7?000001bwZtic");
        assertThat(new LoginResponse.PlainGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AYK127.0.0.1:5555;tic");
    }

    @Test
    void encodesFightPlacementAndFighters() {
        assertThat(new InGameResponse.FightJoined(45000).encode()).isEqualTo("GJK2|0|1|0|45000|4");
        assertThat(new InGameResponse.FightJoined(45000, 0).encode()).isEqualTo("GJK2|0|1|0|45000|0");
        assertThat(new InGameResponse.LifeRegenerationStopped(0).encode()).isEqualTo("ILF0");
        assertThat(new InGameResponse.ChallengeProposed(3, 12).encode()).isEqualTo("GA;900;3;12");
        assertThat(new InGameResponse.ChallengeAnswered(3, 12, true).encode()).isEqualTo("GA;901;12;3");
        assertThat(new InGameResponse.ChallengeAnswered(3, 12, false).encode()).isEqualTo("GA;902;12;3");
        assertThat(new InGameResponse.PlayerAggressed(3, 12).encode()).isEqualTo("GA;906;3;12");
        assertThat(new InGameResponse.FightFlagShown(5, 4, List.of(
                new InGameResponse.FightFlagShown.Flag(3, 200, InGameResponse.FightFlagShown.Side.PLAYERS,
                        OptionalInt.of(1)),
                new InGameResponse.FightFlagShown.Flag(-1, 210, InGameResponse.FightFlagShown.Side.MONSTERS,
                        OptionalInt.empty()))).encode())
                .isEqualTo("Gc+5;4|3;200;0;1|-1;210;1;-1");
        assertThat(new InGameResponse.FightFlagRemoved(5).encode()).isEqualTo("Gc-5");
        assertThat(new InGameResponse.FightTeamChanged(3,
                List.of(new InGameResponse.FightTeamChanged.Member(3, "Cra", 12)), List.of(7L)).encode())
                .isEqualTo("Gt3|+3;Cra;12|-7");
        assertThat(new InGameResponse.FightPlaces(List.of(228, 213), List.of(354), 0).encode())
                .isEqualTo("GPdKdv|fI|0");
        assertThat(new InGameResponse.FightersPlaced(List.of(new InGameResponse.FightersPlaced.FighterCell(7, 228),
                new InGameResponse.FightersPlaced.FighterCell(-1, 354))).encode()).isEqualTo("GIC|7;228;1|-1;354;1|");
        assertThat(new InGameResponse.FighterReady(7, true).encode()).isEqualTo("GR17");
        FighterStats stats = new FighterStats(55, 6, 3, 1, 2, 3, 4, 5, 6, 7, 0,
                new FighterStats.FixedResistances(8, 9, 10, 11, 12));
        assertThat(new InGameResponse.ActorsAdded(List.of(new PlayerFighterView(228, 1, 7, "Bou-Tal", 8, 81, 100, 1,
                12, 0, 0xFF0000, -1, 0xFF, ItemView.Accessories.NONE, stats))).encode())
                .isEqualTo("GM|+228;1;0;7;Bou-Tal;8;81^100;1;12;0,0,0,7;ff0000;-1;ff;,,,,;55;6;3;1;2;3;4;5;6;7;0;;8,9,10,11,12");
        assertThat(new InGameResponse.ActorsAdded(List.of(new PlayerFighterView(228, 1, 7, "Bou-Tal", 8, 81, 100, 1,
                12, 0, 0xFF0000, -1, 0xFF, ItemView.Accessories.NONE, stats, 3))).encode())
                .isEqualTo("GM|+228;1;0;7;Bou-Tal;8;81^100;1;12;0,0,0,7;ff0000;-1;ff;,,,,;55;6;3;1;2;3;4;5;6;7;0;3;8,9,10,11,12");
        assertThat(new InGameResponse.ActorsAdded(List.of(new PlayerFighterView(228, 1, 7, "Bou-Tal", 8, 81, 100, 1,
                12, 0, 0xFF0000, -1, 0xFF, ItemView.Accessories.NONE, stats, 3, true))).encode())
                .as("a chameleon mount takes the rider's colours, empty for the default one")
                .isEqualTo("GM|+228;1;0;7;Bou-Tal;8;81^100;1;12;0,0,0,7;ff0000;-1;ff;,,,,;55;6;3;1;2;3;4;5;6;7;0;"
                        + "3,ff0000,,ff;8,9,10,11,12");
        assertThat(new InGameResponse.ActorsAdded(List.of(new MonsterFighterView(354, 1, -1, 31, 1563, 100, 2,
                "-1,-1,-1", new FighterStats(12, 4, 2, 0, 0, 0, 0, 0, 0, 0, 1,
                FighterStats.FixedResistances.NONE)))).encode())
                .isEqualTo("GM|+354;1;0;-1;31;-2;1563^100;2;-1;-1;-1;0,0,0,0;12;4;2;1");
    }

    @Test
    void encodesTurnsAndTheEndOfAFight() {
        assertThat(new InGameResponse.FightStarted().encode()).isEqualTo("GS");
        assertThat(new InGameResponse.TurnOrder(List.of(7L, -1L)).encode()).isEqualTo("GTL|7|-1");
        assertThat(new InGameResponse.FightersState(List.of(
                new InGameResponse.FightersState.FighterState(7, false, 55, 6, 3, 228, 55),
                new InGameResponse.FightersState.FighterState(-1, true, 0, 4, 2, 354, 12))).encode())
                .isEqualTo("GTM|7;0;55;6;3;228;;55|-1;1");
        assertThat(new InGameResponse.TurnStarted(7, 30000, 2).encode()).isEqualTo("GTS7|30000|2");
        assertThat(new InGameResponse.TurnEnded(7).encode()).isEqualTo("GTF7");
        assertThat(new InGameResponse.TurnReady(7).encode()).isEqualTo("GTR7");
        assertThat(new InGameResponse.FightActionStarted(7).encode()).isEqualTo("GAS7");
        assertThat(new InGameResponse.MovementPointsUsed(7, 2).encode()).isEqualTo("GA;129;7;7,-2");
        assertThat(new InGameResponse.FightActionFinished(7).encode()).isEqualTo("GAF2|7");
        assertThat(new InGameResponse.FightLeft().encode()).isEqualTo("GV");
        assertThat(new InGameResponse.FightEnded(5000, 0, 3, 7, List.of(
                new InGameResponse.FightEnded.FightResultLine(true, 7, "Bou-Tal", 12, false, 100, 150, 200, 0, 0, "",
                        0, 80, true),
                new InGameResponse.FightEnded.FightResultLine(false, -1, "31", 2, true, 0, 0, 0, 0, 0, "", 0, 1563,
                        false))).encode())
                .isEqualTo("GE5000;0;3|7|0|2;7;Bou-Tal;12;0;100;150;200;;;;;;80;1;1|0;-1;31;2;1;0;0;0;;;;;;1563;1;0|");
        assertThat(new InGameResponse.FightEnded(5000, 40, 12, 7, List.of(
                new InGameResponse.FightEnded.FightResultLine(true, 7, "Bou-Tal", 12, false, 100, 180, 200, 30,
                        12, "287~2,373~1", 45, 80, false))).encode())
                .as("the stars of the defeated group come after the duration")
                .isEqualTo("GE5000;40;12|7|0|2;7;Bou-Tal;12;0;100;180;200;30;;12;287~2,373~1;45;80;1;0|");
    }

    @Test
    void encodesTheAllegiance() {
        assertThat(new InGameResponse.Alignment(18).encode()).isEqualTo("ZS18");
        assertThat(new InGameResponse.SpecializationChanged(1).encode()).isEqualTo("ZC1");
        assertThat(new InGameResponse.WingsLoss(25).encode()).isEqualTo("GIP25");
        assertThat(new CharacteristicsSheet.AllegianceLine(1, 12, 3, 1600, 2, true).encode())
                .isEqualTo("1~1,12,3,1600,2,1");
        assertThat(new InGameResponse.AggressionEnded(5000, 3, 7, List.of(
                new InGameResponse.AggressionEnded.Line(true, 7, "Bou-Tal", 12, false, 500, 620, 1500, 120, 2, 0, -1,
                        "10275~2", 2000, 100, 150, 200, 50, 80, true, 1))).encode())
                .isEqualTo("GE5000;0;3|7|1|2;7;Bou-Tal;12;0;500;620;1500;120;2;0;-1;10275~2;2000;100;150;200;50;80;1;1;1|");
    }

    @Test
    void encodesFightChallenges() {
        assertThat(new InGameResponse.FightChallengeShown(1, OptionalLong.empty(), 44, 44).encode())
                .isEqualTo("Gd1;0;;44;0;44;0");
        assertThat(new InGameResponse.FightChallengeShown(3, OptionalLong.of(-2), 32, 32).encode())
                .isEqualTo("Gd3;1;-2;32;0;32;0");
        assertThat(new InGameResponse.ChallengeTargetShown(-2, 245).encode()).isEqualTo("Gf-2|245");
        assertThat(new InGameResponse.FightChallengeResolved(3, true).encode()).isEqualTo("GdOK3");
        assertThat(new InGameResponse.FightChallengeResolved(17, false).encode()).isEqualTo("GdKO17");
    }

    @Test
    void encodesCharacterList() {
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of()).encode()).isEqualTo("ALK31536000000|0");
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of(BOU_TAL)).encode())
                .isEqualTo("ALK31536000000|1|3;Bou-Tal;1;81;ff0000;-1;ff;,,,,;0;1;;;");
    }

    @Test
    void encodesCharacterSelection() {
        assertThat(new GameResponse.CharacterSelected(BOU_TAL, List.of()).encode())
                .isEqualTo("ASK|3|Bou-Tal|1|8|1|81|ff0000|-1|ff|");
        ItemView hat = new ItemView(12, 8243, 1, 6, List.of(new ItemView.Effect(125, 20, 20)));
        ItemView sword = new ItemView(13, 40, 2, -1, List.of(new ItemView.Effect(100, 3, 7),
                new ItemView.Effect(111, 1, 1)));
        assertThat(new GameResponse.CharacterSelected(BOU_TAL, List.of(hat, sword)).encode())
                .isEqualTo("ASK|3|Bou-Tal|1|8|1|81|ff0000|-1|ff|c~2033~1~6~7d#14#0#0#0d0+20;"
                        + "d~28~2~~64#3#7#0#1d5+2,6f#1#0#0#0d0+1;");
    }

    @Test
    void encodesInventoryChanges() {
        assertThat(new InGameResponse.ItemAdded(new ItemView(255, 8243, 3, -1, List.of())).encode())
                .isEqualTo("OAKOff~2033~3~~");
        assertThat(new InGameResponse.ItemQuantityChanged(255, 2).encode()).isEqualTo("OQ255|2");
        assertThat(new InGameResponse.ItemMoved(255, 6).encode()).isEqualTo("OM255|6");
        assertThat(new InGameResponse.ItemMoved(255, -1).encode()).isEqualTo("OM255|");
        assertThat(new InGameResponse.ItemSetChanged(1, List.of(2411, 2414),
                List.of(new ItemView.Effect(118, 5, 5), new ItemView.Effect(126, 5, 5))).encode())
                .isEqualTo("OS+1|2411;2414|76#5#0#0#0d0+5,7e#5#0#0#0d0+5");
        assertThat(new InGameResponse.ItemSetChanged(1, List.of(2411), List.of()).encode()).isEqualTo("OS+1|2411|");
        assertThat(new InGameResponse.ItemSetChanged(1, List.of(), List.of()).encode()).isEqualTo("OS-1");
        assertThat(new InGameResponse.ItemRemoved(255).encode()).isEqualTo("OR255");
        assertThat(new InGameResponse.ItemRefused(InGameResponse.ItemRefused.Reason.LEVEL_TOO_LOW).encode())
                .isEqualTo("OAEL");
        assertThat(new InGameResponse.AccessoriesChanged(3, new ItemView.Accessories(40, 8243, -1, -1, -1)).encode())
                .isEqualTo("Oa3|28,2033,,,");
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of(new CharacterSummary(3, "Bou-Tal", 1, 81,
                8, 1, -1, -1, -1, new ItemView.Accessories(40, -1, -1, -1, -1)))).encode())
                .isEqualTo("ALK31536000000|1|3;Bou-Tal;1;81;-1;-1;-1;28,,,,;0;1;;;");
    }

    @Test
    void encodesLivingItems() {
        ItemView hat = new ItemView(12, 8243, 1, 6, List.of(new ItemView.Effect(125, 20, 20),
                ItemView.Effect.raw(970, 0, 0, 9234), ItemView.Effect.raw(971, 0, 0, 1),
                ItemView.Effect.raw(972, 0, 0, 3), ItemView.Effect.raw(973, 0, 0, 16),
                ItemView.Effect.raw(974, 0, 0, 21), ItemView.Effect.raw(808, 2026, 1119, 1030)));

        assertThat(new InGameResponse.ItemChanged(hat).encode()).isEqualTo(
                "OCKc~2033~1~6~7d#14#0#0#0d0+20,3ca#0#0#2412,3cb#0#0#1,3cc#0#0#3,3cd#0#0#10,3ce#0#0#15,"
                        + "328#7ea#45f#406");
        assertThat(new InGameResponse.AccessoriesChanged(3, new ItemView.Accessories(40, 9234, 9233, -1, -1,
                new ItemView.Accessories.LivingLook(16, 3), new ItemView.Accessories.LivingLook(17, 1))).encode())
                .isEqualTo("Oa3|28,2412~16~3,2411~17~1,,");
    }

    @Test
    void encodesCreationFailures() {
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.NAME_REJECTED)
                .encode()).isEqualTo("AAEa");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.ACCOUNT_FULL)
                .encode()).isEqualTo("AAEf");
    }

    @Test
    void encodesGameEntry() {
        assertThat(new InGameResponse.SpellList(List.of(new InGameResponse.SpellList.Spell(161, 1, 1),
                new InGameResponse.SpellList.Spell(169, 1, 2), new InGameResponse.SpellList.Spell(1, 5, 0)))
                .encode()).isEqualTo("SL161~1~b;169~1~c;1~5~_;");
        assertThat(new InGameResponse.EmoteList(7667711, 0).encode()).isEqualTo("eL7667711|0");
        assertThat(new InGameResponse.EmoteLearned(19).encode()).isEqualTo("eA19");
        assertThat(new InGameResponse.Pods(0, 1000).encode()).isEqualTo("Ow0|1000");
        assertThat(new InGameResponse.JobSkills(List.of(new InGameResponse.JobSkills.KnownJob(2, List.of(
                new InGameResponse.JobSkills.Skill(6, 1, 2, 11_900),
                new InGameResponse.JobSkills.Skill(101, 2, 0, 50)))))
                .encode()).isEqualTo("JS|2;6~1~2~0~11900,101~2~0~0~50");
        assertThat(new InGameResponse.JobExperience(List.of(
                new InGameResponse.JobExperience.Progress(2, 3, 140, 150, 271))).encode())
                .isEqualTo("JX|2;3;140;150;271;");
        assertThat(new InGameResponse.JobOptions(1, 0, 2).encode()).isEqualTo("JO1|0|2");
        assertThat(new InGameResponse.JobLevelReached(2, 10).encode()).isEqualTo("JN2|10");
        assertThat(new InGameResponse.JobRemoved(2).encode()).isEqualTo("JR2");
        assertThat(new InGameResponse.GameContextCreated("Bou-Tal").encode()).isEqualTo("GCK|1|Bou-Tal");
        assertThat(new InGameResponse.MapData(7411, "0711291819", "6b6579").encode())
                .isEqualTo("GDM|7411|0711291819|6b6579");
        assertThat(new ChatResponse.ChannelsEnabled("*#%!pi$:?^").encode()).isEqualTo("cC+*#%!pi$:?^");
        assertThat(new ChatResponse.InfoMessage("189", "").encode()).isEqualTo("Im189");
        assertThat(new ChatResponse.ConsoleMessage(0, "ITEMSET <numéro|nom> [MAX] : panoplie & co").encode())
                .as("the client inserts console lines into HTML")
                .isEqualTo("BAT0ITEMSET &lt;numéro|nom&gt; [MAX] : panoplie &amp; co");
        assertThat(new ChatResponse.InfoMessage("0153", "127.0.0.1").encode()).isEqualTo("Im0153;127.0.0.1");
    }

    @Test
    void encodesCharacteristicsInTheClientOrder() {
        String sheet = new InGameResponse.Characteristics(new CharacteristicsSheet(110, 110, 650, 42, 5, 1, 55, 55,
                10000, 10000, 1, 100,
                Map.of(CharacteristicsSheet.Line.ACTION_POINTS, 6, CharacteristicsSheet.Line.MOVEMENT_POINTS, 3,
                        CharacteristicsSheet.Line.SUMMONS, 1),
                Map.of(CharacteristicsSheet.Line.WISDOM, 25),
                Map.of(CharacteristicsSheet.Line.ACTION_POINTS, 1, CharacteristicsSheet.Line.STRENGTH, 20,
                        CharacteristicsSheet.Line.FIRE_PVP_RESISTANCE_PERCENT, 5))).encode();

        assertThat(sheet).startsWith("As110,110,650|42|5|1|0~0,0,0,0,0,0|55,55|10000,10000|1|100|6,1,0,0,7|3,0,0,0,3|"
                + "0,20,0,0|");
        String[] fields = sheet.split("\\|", -1);
        assertThat(fields).hasSize(52);
        assertThat(fields[13]).as("sagesse, avec ses points de parchemin").isEqualTo("0,0,0,0,25");
        assertThat(fields[18]).as("invocations").isEqualTo("1,0,0,0");
        assertThat(fields[21]).as("maîtrise").isEqualTo("0,0,0,0");
        assertThat(fields[50]).as("dernière résistance").isEqualTo("0,5,0,0,5");
        assertThat(fields[51]).isEmpty();
    }

    @Test
    void encodesActorsAndChat() {
        ActorView cra = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF,
                new ItemView.Accessories(-1, 8243, -1, -1, -1));
        assertThat(new InGameResponse.ActorsAdded(List.of(cra)).encode())
                .isEqualTo("GM|+311;1;0;3;Bou-Tal;9;90^100;0;0,0,0,123;ff0000;-1;ff;,2033,,,;1;;;;;0;;;");
        assertThat(new InGameResponse.ActorRemoved(3).encode()).isEqualTo("GM|-3");
        PlayerView titled = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF,
                new ItemView.Accessories(-1, 8243, -1, -1, -1), 0, "1*Ecaflip");
        assertThat(new InGameResponse.ActorReplaced(titled).encode())
                .isEqualTo("GM|-3|+311;1;0;3;Bou-Tal;9,1*Ecaflip;90^100;0;0,0,0,123;ff0000;-1;ff;,2033,,,;1;;;;;0;;;");
        PlayerView riding = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF,
                new ItemView.Accessories(-1, 8243, -1, -1, -1), 3, "");
        assertThat(new InGameResponse.ActorReplaced(riding).encode())
                .isEqualTo("GM|-3|+311;1;0;3;Bou-Tal;9;90^100;0;0,0,0,123;ff0000;-1;ff;,2033,,,;1;;;;;0;3;;");
        PlayerView chameleon = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF,
                new ItemView.Accessories(-1, 8243, -1, -1, -1), 3, "", true);
        assertThat(new InGameResponse.ActorReplaced(chameleon).encode()).isEqualTo(
                "GM|-3|+311;1;0;3;Bou-Tal;9;90^100;0;0,0,0,123;ff0000;-1;ff;,2033,,,;1;;;;;0;3,ff0000,,ff;;");
        PlayerView followed = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF,
                new ItemView.Accessories(-1, 8243, -1, -1, -1), 0, "", false, 0, 1249);
        assertThat(new InGameResponse.ActorReplaced(followed).encode()).isEqualTo(
                "GM|-3|+311;1;0;3;Bou-Tal;9;90^100,1249^100;0;0,0,0,123;ff0000;-1;ff;,2033,,,;1;;;;;0;;;");
        assertThat(new ChatResponse.ChatMessage("", 3, "Bou-Tal", "Salut", "").encode())
                .isEqualTo("cMK|3|Bou-Tal|Salut|");
    }

    @Test
    void encodesNpcsAndMonsterGroups() {
        ActorView npc = new NpcView(262, 1, -1, 772, 9048, 100, 100, 0, 0x1ED8A8, -1, 0xA0A18E, "0,1a6c,2e8,0,0",
                -1, 0);
        ActorView tall = new NpcView(100, 3, -2, 5, 40, 80, 120, 1, -1, -1, -1, "0,0,0,0", 4, 1076);
        ActorView larvae = new MonsterGroupView(200, 5, 0, -3, List.of(
                new MonsterGroupView.Member(31, 1563, 100, 2, "-1,-1,-1"),
                new MonsterGroupView.Member(34, 1568, 100, 6, "ffebcd,-1,ffebcd")));

        assertThat(new InGameResponse.ActorsAdded(List.of(npc, tall, larvae)).encode()).isEqualTo("GM"
                + "|+262;1;0;-1;772;-4;9048^100;0;1ed8a8;-1;a0a18e;0,1a6c,2e8,0,0;;0"
                + "|+100;3;0;-2;5;-4;40^80x120;1;-1;-1;-1;0,0,0,0;4;1076"
                + "|+200;5;0;-3;31,34;-3;1563^100,1568^100;2,6;-1,-1,-1;0,0,0,0;ffebcd,-1,ffebcd;0,0,0,0;");
    }

    @Test
    void encodesMovement() {
        assertThat(new InGameResponse.MovementStarted(0, 3, 311, List.of(new PathCodec.Segment(1, 337))).encode())
                .isEqualTo("GA0;1;3;ae3bfr");
        assertThat(PathCodec.decode("bfr")).contains(List.of(new PathCodec.Segment(1, 337)));
        assertThat(new InGameResponse.ActionRefused().encode()).isEqualTo("GA;0");
        assertThat(new InGameResponse.MapChangeStarted(3).encode()).isEqualTo("GA;2;3;");
        assertThat(new InGameResponse.MapChangeStarted(3, OptionalInt.of(4)).encode()).isEqualTo("GA;2;3;4");
    }

    @Test
    void encodesLastingSpellEffects() {
        assertThat(new InGameResponse.StatChanged(101, 7, -1, -2, 1).encode()).isEqualTo("GA;101;7;-1,-2,1");
        assertThat(new InGameResponse.PointsDodged(true, 7, -1, 2).encode()).isEqualTo("GA;308;7;-1,2");
        assertThat(new InGameResponse.PointsDodged(false, 7, -1, 1).encode()).isEqualTo("GA;309;7;-1,1");
        assertThat(new InGameResponse.StateChanged(7, 7, 42, true).encode()).isEqualTo("GA;950;7;7,42,1");
        assertThat(new InGameResponse.BuffsRemoved(7, -1).encode()).isEqualTo("GA;132;7;-1");
        assertThat(new InGameResponse.TurnSkipped(7, -1).encode()).isEqualTo("GA;140;7;-1");
        assertThat(new InGameResponse.DamageReduced(7, 4).encode()).isEqualTo("GA;105;7;7,4");
        assertThat(new InGameResponse.BuffShown(99, -1, "5", "9", "", 2, 181).encode())
                .isEqualTo("GIE99;-1;5;9;;;2;181");
        assertThat(new InGameResponse.FighterSlid(7, -1, 260).encode()).isEqualTo("GA;5;7;-1,260");
        assertThat(new InGameResponse.FighterTeleported(7, 7, 230).encode()).isEqualTo("GA;4;7;7,230");
        assertThat(new InGameResponse.ZoneMarked(true, 260, 1, 4).encode()).isEqualTo("GDZ|+260;1;4");
        assertThat(new InGameResponse.ZoneMarked(false, 260, 1, 4).encode()).isEqualTo("GDZ|-260;1;4");
        assertThat(new InGameResponse.TrapTriggered(-1, 2007, 230, 3, 7).encode())
                .isEqualTo("GA;306;-1;2007,230,0,3,1,7");
        assertThat(new InGameResponse.Invisibility(7, 7, 3).encode()).isEqualTo("GA;150;7;7,3");
        assertThat(new InGameResponse.FighterCarried(7, -1).encode()).isEqualTo("GA;50;7;-1");
        assertThat(new InGameResponse.FighterThrown(7, 230).encode()).isEqualTo("GA;51;7;230");
        assertThat(new InGameResponse.AppearanceChanged(7, -1, 1563, 8002, 2).encode())
                .isEqualTo("GA;149;7;-1,1563,8002,2");
        assertThat(new InGameResponse.PointsChanged(101, -1, -1, -2).encode()).isEqualTo("GA;101;-1;-1,-2");
    }

    @Test
    void achievements() {
        assertThat(new InGameResponse.AchievementScore(120).encode()).isEqualTo("jS120");
        assertThat(new InGameResponse.AchievementList(List.of(
                new InGameResponse.AchievementList.Earned(543, 1_800_000_000_000L, false),
                new InGameResponse.AchievementList.Earned(544, 5, true)),
                Map.of(8, Map.of(21, 3, 20, 1))).encode())
                .isEqualTo("jI543;1800000000000;0|544;5;1|8;-1;0;20:1,21:3");
        assertThat(new InGameResponse.AchievementProgress(8, 20, 2).encode()).isEqualTo("jO8;20;2");
        assertThat(new InGameResponse.AchievementCompleted(8, 1_800_000_000_000L).encode())
                .isEqualTo("jC8;1800000000000");
        assertThat(new InGameResponse.AchievementReward(8, false).encode()).isEqualTo("jR8;0");
        assertThat(new InGameResponse.AchievementReward(8, true).encode()).isEqualTo("jR8;1");
        assertThat(new InGameResponse.FightTrialShown(112, OptionalLong.of(-2), 7).encode())
                .isEqualTo("Gd112;1;-2;2;0;7");
        assertThat(new InGameResponse.FightTrialShown(113, OptionalLong.empty(), 9).encode())
                .isEqualTo("Gd113;0;;2;0;9");
    }

    @Test
    void aQuestionWithoutAnswerHasNoAnswerField() {
        assertThat(new InGameResponse.DialogQuestion(2449, List.of(), List.of()).encode()).isEqualTo("DQ2449");
        assertThat(new InGameResponse.DialogQuestion(2449, List.of("a", "b"), List.of(3, 4)).encode())
                .isEqualTo("DQ2449;a,b|3;4");
    }

    @Test
    void encodesTheMembersOfAGuild() {
        assertThat(new GuildResponse.Members(List.of(new GuildResponse.MemberView(7, "Bou-Tal", 42, 80, 1, 1500, 50, 1,
                2, 0, 3, 255, -1, 0, ItemView.Accessories.NONE, 20))).encode())
                .isEqualTo("gIM+7;Bou-Tal;42;80;1;1500;50;1;2;0;3;;255,-1,0;,,,,;20");
        assertThat(new GuildResponse.MemberRemoved(7).encode()).isEqualTo("gIM-7");
        assertThat(new GuildResponse.InvitationReceived(7, "Bou-Tal", "Les Bouftous").encode())
                .isEqualTo("gJr7|Bou-Tal|Les Bouftous");
        assertThat(new GuildResponse.RankNames(Map.of(3, "", 2, "Chevalier")).encode())
                .isEqualTo("gRE2;Chevalier|3;0");
    }
}
