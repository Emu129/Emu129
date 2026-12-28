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
    private static final InGameResponse.PartyMemberView ALMA = new InGameResponse.PartyMemberView(7, "Alma", 81,
            0xFF0000, -1, 0xFF, ItemView.Accessories.NONE, 40, 55, 12, 100, 110);

    static Stream<Arguments> messages() {
        return Stream.of(character(), world(), exchanges(), fights(), parties()).flatMap(stream -> stream);
    }

    private static Arguments of(String expected, ServerMessage message) {
        return Arguments.of(expected, message);
    }

    private static Stream<Arguments> character() {
        return Stream.of(
                of("Rx40", new InGameResponse.MountExperienceShare(40)),
                of("AN12", new InGameResponse.LevelChanged(12)),
                of("SUK141~3", new InGameResponse.SpellBoosted(141, 3)),
                of("SUE", new InGameResponse.SpellBoostRefused()),
                of("SR5", new InGameResponse.SpellRemoved(5)),
                of("SF+", new InGameResponse.SpellForgettingOpened()),
                of("AR6bk", new InGameResponse.Restrictions("6bk")),
                of("ILS2000", new InGameResponse.LifeRegeneration(2000)),
                of("OM26|3", new InGameResponse.ItemMoved(26, 3)),
                of("OM26|0", new InGameResponse.ItemMoved(26, 0)),
                of("OM26|", new InGameResponse.ItemMoved(26, -1)),
                of("xC2|5|Combat|1a~28~3~~;", new InGameResponse.EquipmentSetContent(2, 5, "Combat", List.of(WHEAT))),
                of("xC2|0", new InGameResponse.EquipmentSetEmpty(2)),
                of("xL2|44,2411", new InGameResponse.EquipmentSetEquipped(2, List.of(44, 2411))),
                of("xL2|", new InGameResponse.EquipmentSetEquipped(2, List.of())),
                of("OrA4;289;0;", new InGameResponse.ItemShortcutContent(4, 289, List.of())),
                of("OrR4", new InGameResponse.ItemShortcutRemoved(4)));
    }

    private static Stream<Arguments> world() {
        return Stream.of(
                of("TB", new InGameResponse.Introduction()),
                of("TC3|7001010000", new InGameResponse.ScenarioStarted(3)),
                of("GDK", new InGameResponse.MapLoaded()),
                of("BN", new InGameResponse.Acknowledged()),
                of("BT1700000000000", new InGameResponse.ServerTime(1_700_000_000_000L)),
                of("DCK-3", new InGameResponse.DialogOpened(-3)),
                of("DV", new InGameResponse.DialogClosed()),
                of("DCE", new InGameResponse.DialogRefused()),
                of("WV", new InGameResponse.ZaapClosed()),
                of("WS7411", new InGameResponse.ZaapSaved(7411)),
                of("WUE", new InGameResponse.ZaapRefused()),
                of("Wv", new InGameResponse.ZaapiClosed()),
                of("WuE", new InGameResponse.ZaapiRefused()),
                of("FAKRawz", new InGameResponse.ContactAdded(GameRequest.ContactListKind.FRIENDS,
                        new InGameResponse.ContactEntry("Rawz", "", Optional.empty()))),
                of("iAKRawz", new InGameResponse.ContactAdded(GameRequest.ContactListKind.ENEMIES,
                        new InGameResponse.ContactEntry("Rawz", "", Optional.empty()))),
                of("FAEf", new InGameResponse.ContactNotAdded(GameRequest.ContactListKind.FRIENDS, 'f')),
                of("iAEy", new InGameResponse.ContactNotAdded(GameRequest.ContactListKind.ENEMIES, 'y')),
                of("eUE", new InGameResponse.EmoteRefused()),
                of("cS7|4", new InGameResponse.SmileyShown(7, 4)),
                of("eD7|3", new InGameResponse.DirectionChanged(7, 3)),
                of("GDO-250", new InGameResponse.GroundItemGone(250)),
                of("dCK12_2", new InGameResponse.DocumentOpened(12, "2")),
                of("dV", new InGameResponse.DocumentClosed()),
                of("GA0;228;7;250,1500,11,8,2", new InGameResponse.FireworkLaunched(7, 250, 1500, 2)));
    }

    private static Stream<Arguments> exchanges() {
        return Stream.of(
                of("ERK7|8|1", new InGameResponse.TradeRequested(7, 8)),
                of("EREO", new InGameResponse.ExchangeRequestRefused('O')),
                of("ECK0|-3", new InGameResponse.ShopOpened(-3)),
                of("ECK1", new InGameResponse.TradeOpened()),
                of("ECK2|-3", new InGameResponse.BarterOpened(-3)),
                of("ECK9|-3", new InGameResponse.PetTableOpened(-3)),
                of("ECK5", new InGameResponse.BankOpened()),
                of("EsKO+26|3|40|", new InGameResponse.StorageItemChanged(WHEAT)),
                of("EsKO-26", new InGameResponse.StorageItemRemoved(26)),
                of("EsKG1500", new InGameResponse.StorageKamas(1500)));
    }

    private static Stream<Arguments> fights() {
        return Stream.of(
                of("fC2", new InGameResponse.FightCount(2)),
                of("GJK2|0|0|1|0|4", new InGameResponse.FightWatched(4)),
                of("GA;903;;f", new InGameResponse.TeamClosed()),
                of("GA;617;7;7,8,-3", new InGameResponse.MarriageAsked(7, 8, -3)),
                of("GAF0|7", new InGameResponse.SpellActionFinished(7)),
                of("GA;300;7;141,250,902,3,11,1,1", new InGameResponse.SpellCastShown(7, 141, 250, 902, 3, "11,1,1")),
                of("GA;301;7;141", new InGameResponse.CriticalHit(7, 141)),
                of("GA;302;7;141", new InGameResponse.CriticalFailure(7, 141)),
                of("GA;303;7;250", new InGameResponse.CloseCombatShown(7, 250)),
                of("GA;304;7;", new InGameResponse.CloseCombatCriticalHit(7)),
                of("GA;305;7;", new InGameResponse.CloseCombatCriticalFailure(7)),
                of("GA;103;7;-1", new InGameResponse.FighterDied(7, -1)),
                of("GA;102;7;7,-3", new InGameResponse.ActionPointsUsed(7, 3)),
                of("GA;104;7;7", new InGameResponse.FighterTackled(7)));
    }

    private static Stream<Arguments> parties() {
        return Stream.of(
                of("PIKAlma|Bou", new InGameResponse.PartyInvited("Alma", "Bou")),
                of("PIEa", new InGameResponse.PartyInvitationFailed(
                        InGameResponse.PartyInvitationFailed.Reason.ALREADY_IN_PARTY, "Bou")),
                of("PIEf", new InGameResponse.PartyInvitationFailed(InGameResponse.PartyInvitationFailed.Reason.FULL,
                        "Bou")),
                of("PIEnBou", new InGameResponse.PartyInvitationFailed(
                        InGameResponse.PartyInvitationFailed.Reason.NOT_FOUND, "Bou")),
                of("PR", new InGameResponse.PartyInvitationClosed()),
                of("PCKAlma", new InGameResponse.PartyCreated("Alma")),
                of("PL7", new InGameResponse.PartyLeader(7)),
                of("PM~7;Alma;81;ff0000;-1;ff;,,,,;40,55;12;100;110;0", new InGameResponse.PartyMemberChanged(ALMA)),
                of("PM-7", new InGameResponse.PartyMemberRemoved(7)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("messages")
    void eachMessageIsWrittenAsTheClientReadsIt(String expected, ServerMessage message) {
        assertThat(message.encode()).isEqualTo(expected);
    }
}
