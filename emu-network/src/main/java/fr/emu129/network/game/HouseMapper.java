package fr.emu129.network.game;

import java.util.List;

import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.HouseResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Traduit les maisons du domaine en messages du protocole. */
final class HouseMapper {

    /** ERROR_32 : « Tu ne peux pas avoir plus de %1 maison(s) ». */
    static final String HOUSE_LIMIT_MESSAGE_ID = "132";
    /** ERROR_61 : « Il faut posséder une maison pour utiliser cet objet. » */
    static final String HOUSE_REQUIRED_MESSAGE_ID = "161";
    /** ERROR_82 : « Vous n'avez pas assez de kamas pour effectuer cette action. » */
    static final String NOT_ENOUGH_KAMAS_MESSAGE_ID = "182";
    /** ERROR_126 : « Vous n'avez pas les droits nécessaires. » */
    static final String ACCESS_DENIED_MESSAGE_ID = "1126";
    /** ERROR_135 : « Vous devez appartenir à une guilde pour profiter de cette possibilité. » */
    static final String GUILD_REQUIRED_MESSAGE_ID = "1135";
    /** ERROR_136 : « La téléportation vers cette maison de guilde n'a pas été autorisée par son propriétaire. » */
    static final String TRAVEL_FORBIDDEN_MESSAGE_ID = "1136";
    /** ERROR_137 : « Vous êtes à court de potion de foyer de guilde. » */
    static final String OUT_OF_POTION_MESSAGE_ID = "1137";
    /** ERROR_151 : « Une guilde peut partager une maison après son niveau 10… » */
    static final String GUILD_HOUSE_LIMIT_MESSAGE_ID = "1151";
    /** INFOS_18 : « %1 vous a mis à la porte de sa maison... » */
    static final String KICKED_OUT_MESSAGE_ID = "018";
    /** SRV_MSG_5 : « L'une de vos maisons vient d'être achetée… » */
    static final int HOUSE_SOLD_DIALOG_ID = 5;
    static final String NO_LONGER_FOR_SALE_NOTICE = "Cette maison n'est plus en vente.";
    static final String CHEST_ABANDONED_NOTICE =
            "Ce coffre n'appartient à personne : seule une maison qui a un propriétaire garde des affaires.";

    private HouseMapper() {
    }

    static List<ServerMessage> toMessages(HouseEvent event) {
        return switch (event) {
            case HouseEvent.SignShown sign -> List.of(new HouseResponse.Sign(sign.houseId(),
                    sign.ownerName().orElse(HouseResponse.Sign.ABANDONED), sign.forSale(),
                    sign.guild().map(GuildMapper::toBadge)));
            case HouseEvent.HouseOwned house ->
                    List.of(new HouseResponse.Owned(house.houseId(), house.locked(), house.forSale()));
            case HouseEvent.HouseLost lost -> List.of(new HouseResponse.Lost(lost.houseId()));
            case HouseEvent.DoorLockChanged lock ->
                    List.of(new HouseResponse.DoorLock(lock.houseId(), lock.locked()));
            case HouseEvent.ChestLocksShown shown ->
                    List.of(new HouseResponse.ChestList(shown.chests().stream().map(HouseMapper::toView).toList()));
            case HouseEvent.ChestLockChanged changed ->
                    List.of(new HouseResponse.ChestLock(toView(changed.chest())));
            case HouseEvent.SaleWindowOpened opened ->
                    List.of(new HouseResponse.SaleOpened(opened.houseId(), opened.price()));
            case HouseEvent.SaleWindowClosed closed -> List.of(new HouseResponse.SaleClosed());
            case HouseEvent.PriceSet set -> List.of(new HouseResponse.PriceSet(true, set.houseId(), set.price()));
            case HouseEvent.PriceRefused refused ->
                    List.of(new HouseResponse.PriceSet(false, refused.houseId(), refused.price()));
            case HouseEvent.HouseBought bought ->
                    List.of(new HouseResponse.Bought(bought.houseId(), bought.price()));
            case HouseEvent.PriceChanged changed -> List.of(new HouseResponse.PriceChanged(changed.price()));
            case HouseEvent.NoLongerForSale gone -> List.of(notice(NO_LONGER_FOR_SALE_NOTICE));
            case HouseEvent.HouseLimitReached reached -> List.of(new ChatResponse.InfoMessage(HOUSE_LIMIT_MESSAGE_ID,
                    String.valueOf(reached.limit())));
            case HouseEvent.NotEnoughKamas poor ->
                    List.of(new ChatResponse.InfoMessage(NOT_ENOUGH_KAMAS_MESSAGE_ID, ""));
            case HouseEvent.HouseSold sold -> List.of(new ChatResponse.ServerDialog(HOUSE_SOLD_DIALOG_ID,
                    sold.sale().price() + ";" + sold.sale().buyerName()));
            case HouseEvent.CodeRequested requested ->
                    List.of(new HouseResponse.CodeRequest(requested.changing(), AccessCode.SLOTS));
            case HouseEvent.CodeChanged changed -> List.of(new HouseResponse.CodeResult(true));
            case HouseEvent.WrongCode wrong -> List.of(new HouseResponse.CodeResult(false));
            case HouseEvent.CodeWindowClosed closed -> List.of(new HouseResponse.CodeClosed());
            case HouseEvent.ChestOpened opened -> List.of(new ExchangeResponse.BankOpened(),
                    new ExchangeResponse.StorageContent(opened.content().items().items().stream()
                            .map(InGameMapper::toItem).toList(), opened.content().kamas().amount()));
            case HouseEvent.ChestAbandoned abandoned -> List.of(notice(CHEST_ABANDONED_NOTICE));
            case HouseEvent.KickedOut kicked ->
                    List.of(new ChatResponse.InfoMessage(KICKED_OUT_MESSAGE_ID, kicked.ownerName()));
            case HouseEvent.AccessDenied denied -> List.of(new ChatResponse.InfoMessage(ACCESS_DENIED_MESSAGE_ID, ""));
            case HouseEvent.GuildShareShown shown -> List.of(new HouseResponse.GuildShare(shown.houseId(),
                    shown.guild().map(GuildMapper::toBadge), shown.rights().mask()));
            case HouseEvent.GuildHouseLimitReached reached ->
                    List.of(new ChatResponse.InfoMessage(GUILD_HOUSE_LIMIT_MESSAGE_ID, ""));
            case HouseEvent.GuildRequired required ->
                    List.of(new ChatResponse.InfoMessage(GUILD_REQUIRED_MESSAGE_ID, ""));
            case HouseEvent.TravelForbidden forbidden ->
                    List.of(new ChatResponse.InfoMessage(TRAVEL_FORBIDDEN_MESSAGE_ID, ""));
            case HouseEvent.OutOfHousePotion out ->
                    List.of(new ChatResponse.InfoMessage(OUT_OF_POTION_MESSAGE_ID, ""));
            case HouseEvent.HouseRequired required ->
                    List.of(new ChatResponse.InfoMessage(HOUSE_REQUIRED_MESSAGE_ID, ""));
        };
    }

    private static HouseResponse.ChestView toView(HouseEvent.ChestLock chest) {
        return new HouseResponse.ChestView(chest.position().mapId(), chest.position().cellId(), chest.locked());
    }

    private static ServerMessage notice(String text) {
        return new ChatResponse.ServerNotice(text, InGameHandler.COMMAND_COLOR);
    }
}
