package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.protocol.incoming.GameRequest;

/** Les messages d'une seule ligne : chacun avec le texte exact que lit le client 1.29. */
class SimpleMessagesEncodingTest {

    private static final ItemView WHEAT = new ItemView(26, 40, 3, -1, List.of());
    private static final PartyResponse.PartyMemberView ALMA = new PartyResponse.PartyMemberView(7, "Alma", 81,
            0xFF0000, -1, 0xFF, ItemView.Accessories.NONE, 40, 55, 12, 100, 110);

    static Stream<Arguments> messages() {
        return Stream.of(character(), world(), exchanges(), fights(), parties()).flatMap(stream -> stream);
    }

    private static Arguments of(String expected, ServerMessage message) {
        return Arguments.of(expected, message);
    }

    private static Stream<Arguments> character() {
        return Stream.of(
                of("Rx40", new CharacterResponse.MountExperienceShare(40)),
                of("AN12", new CharacterResponse.LevelChanged(12)),
                of("SUK141~3", new CharacterResponse.SpellBoosted(141, 3)),
                of("SUE", new CharacterResponse.SpellBoostRefused()),
                of("SR5", new CharacterResponse.SpellRemoved(5)),
                of("SF+", new CharacterResponse.SpellForgettingOpened()),
                of("AR6bk", new CharacterResponse.Restrictions("6bk")),
                of("ILS2000", new CharacterResponse.LifeRegeneration(2000)),
                of("OM26|3", new ItemResponse.ItemMoved(26, 3)),
                of("OM26|0", new ItemResponse.ItemMoved(26, 0)),
                of("OM26|", new ItemResponse.ItemMoved(26, -1)),
                of("xC2|5|Combat|1a~28~3~~;", new ItemResponse.EquipmentSetContent(2, 5, "Combat", List.of(WHEAT))),
                of("xC2|0", new ItemResponse.EquipmentSetEmpty(2)),
                of("xL2|44,2411", new ItemResponse.EquipmentSetEquipped(2, List.of(44, 2411))),
                of("xL2|", new ItemResponse.EquipmentSetEquipped(2, List.of())),
                of("OrA4;289;0;", new ItemResponse.ItemShortcutContent(4, 289, List.of())),
                of("OrR4", new ItemResponse.ItemShortcutRemoved(4)));
    }

    private static Stream<Arguments> world() {
        return Stream.of(
                of("TB", new MapResponse.Introduction()),
                of("TC3|7001010000", new MapResponse.ScenarioStarted(3)),
                of("GDK", new MapResponse.MapLoaded()),
                of("BN", new MapResponse.Acknowledged()),
                of("BT1700000000000", new MapResponse.ServerTime(1_700_000_000_000L)),
                of("DCK-3", new DialogResponse.DialogOpened(-3)),
                of("DV", new DialogResponse.DialogClosed()),
                of("DCE", new DialogResponse.DialogRefused()),
                of("WV", new DialogResponse.ZaapClosed()),
                of("WS7411", new DialogResponse.ZaapSaved(7411)),
                of("WUE", new DialogResponse.ZaapRefused()),
                of("Wv", new DialogResponse.ZaapiClosed()),
                of("WuE", new DialogResponse.ZaapiRefused()),
                of("FAKRawz", new SocialResponse.ContactAdded(GameRequest.ContactListKind.FRIENDS,
                        new SocialResponse.ContactEntry("Rawz", "", Optional.empty()))),
                of("iAKRawz", new SocialResponse.ContactAdded(GameRequest.ContactListKind.ENEMIES,
                        new SocialResponse.ContactEntry("Rawz", "", Optional.empty()))),
                of("FAEf", new SocialResponse.ContactNotAdded(GameRequest.ContactListKind.FRIENDS, 'f')),
                of("iAEy", new SocialResponse.ContactNotAdded(GameRequest.ContactListKind.ENEMIES, 'y')),
                of("eUE", new SocialResponse.EmoteRefused()),
                of("cS7|4", new SocialResponse.SmileyShown(7, 4)),
                of("eD7|3", new MapResponse.DirectionChanged(7, 3)),
                of("GDO-250", new MapResponse.GroundItemGone(250)),
                of("dCK12_2", new MapResponse.DocumentOpened(12, "2")),
                of("dV", new MapResponse.DocumentClosed()),
                of("GA0;228;7;250,1500,11,8,2", new MapResponse.FireworkLaunched(7, 250, 1500, 2)));
    }

    private static Stream<Arguments> exchanges() {
        return Stream.of(
                of("ERK7|8|1", new ExchangeResponse.TradeRequested(7, 8)),
                of("EREO", new ExchangeResponse.ExchangeRequestRefused('O')),
                of("ECK0|-3", new ExchangeResponse.ShopOpened(-3)),
                of("ECK1", new ExchangeResponse.TradeOpened()),
                of("ECK2|-3", new ExchangeResponse.BarterOpened(-3)),
                of("ECK9|-3", new ExchangeResponse.PetTableOpened(-3)),
                of("ECK5", new ExchangeResponse.BankOpened()),
                of("EsKO+26|3|40|", new ExchangeResponse.StorageItemChanged(WHEAT)),
                of("EsKO-26", new ExchangeResponse.StorageItemRemoved(26)),
                of("EsKG1500", new ExchangeResponse.StorageKamas(1500)));
    }

    private static Stream<Arguments> fights() {
        return Stream.of(
                of("fC2", new FightFlagResponse.FightCount(2)),
                of("GJK2|0|0|1|0|4", new FightResponse.FightWatched(4)),
                of("GA;903;;f", new FightFlagResponse.TeamClosed()),
                of("GA;903;;t", new FightFlagResponse.TeamFull()),
                of("GA;617;7;7,8,-3", new SocialResponse.MarriageAsked(7, 8, -3)),
                of("GAF0|7", new FightResponse.SpellActionFinished(7)),
                of("GA;300;7;141,250,902,3,11,1,1", new FightResponse.SpellCastShown(7, 141, 250, 902, 3, "11,1,1")),
                of("GA;301;7;141", new FightResponse.CriticalHit(7, 141)),
                of("GA;302;7;141", new FightResponse.CriticalFailure(7, 141)),
                of("GA;303;7;250", new FightResponse.CloseCombatShown(7, 250)),
                of("GA;304;7;", new FightResponse.CloseCombatCriticalHit(7)),
                of("GA;305;7;", new FightResponse.CloseCombatCriticalFailure(7)),
                of("GA;103;7;-1", new FightResponse.FighterDied(7, -1)),
                of("GA;102;7;7,-3", new FightResponse.ActionPointsUsed(7, 3)),
                of("GA;104;7;7", new FightResponse.FighterTackled(7)));
    }

    private static Stream<Arguments> parties() {
        return Stream.of(
                of("PIKAlma|Bou", new PartyResponse.PartyInvited("Alma", "Bou")),
                of("PIEa", new PartyResponse.PartyInvitationFailed(
                        PartyResponse.PartyInvitationFailed.Reason.ALREADY_IN_PARTY, "Bou")),
                of("PIEf", new PartyResponse.PartyInvitationFailed(PartyResponse.PartyInvitationFailed.Reason.FULL,
                        "Bou")),
                of("PIEnBou", new PartyResponse.PartyInvitationFailed(
                        PartyResponse.PartyInvitationFailed.Reason.NOT_FOUND, "Bou")),
                of("PR", new PartyResponse.PartyInvitationClosed()),
                of("PCKAlma", new PartyResponse.PartyCreated("Alma")),
                of("PL7", new PartyResponse.PartyLeader(7)),
                of("PM~7;Alma;81;16711680;-1;255;,,,,;40,55;12;100;110;0", new PartyResponse.PartyMemberChanged(ALMA)),
                of("PM-7", new PartyResponse.PartyMemberRemoved(7)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("messages")
    void eachMessageIsWrittenAsTheClientReadsIt(String expected, ServerMessage message) {
        assertThat(message.encode()).isEqualTo(expected);
    }
}
