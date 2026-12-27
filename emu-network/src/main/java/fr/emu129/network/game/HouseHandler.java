package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.in.house.HouseUseCase;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest.HouseRequest;

/** Les messages des maisons, pour le personnage en jeu. Ce qui change lui revient par sa connexion. */
final class HouseHandler {

    private final MessageSink sink;
    private final HouseUseCase houses;
    private final GuildHouseUseCase shares;
    private final PlayerCharacter character;

    HouseHandler(MessageSink sink, HouseUseCase houses, GuildHouseUseCase shares, PlayerCharacter character) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.shares = Objects.requireNonNull(shares, "shares");
        this.character = Objects.requireNonNull(character, "character");
    }

    void handle(HouseRequest request) {
        switch (request) {
            case HouseRequest.IndoorAction action -> houses.useIndoors(character.id(), action.skillId());
            case HouseRequest.Purchase purchase -> houses.buy(character.id(), purchase.price());
            case HouseRequest.PriceChange change -> houses.setPrice(character.id(), change.price());
            case HouseRequest.SaleClose close -> houses.closeSaleWindow(character.id());
            case HouseRequest.KickOut kick -> houses.kickOut(character.id(), kick.characterId());
            case HouseRequest.CodeEntry entry -> houses.enterCode(character.id(), entry.code());
            case HouseRequest.CodeClose close -> houses.closeCodeWindow(character.id());
            case HouseRequest.ShareQuery query -> shares.showShare(character.id());
            case HouseRequest.Sharing sharing -> {
                if (sharing.shared()) {
                    shares.share(character.id());
                } else {
                    shares.unshare(character.id());
                }
            }
            case HouseRequest.ShareRights granted ->
                    shares.grant(character.id(), HouseRights.granted(granted.rights()));
        }
    }

    /** Sa maison et ses coffres, que le client oublie à chaque choix de personnage. */
    void showEstate() {
        houses.estateOf(character.accountId()).stream()
                .flatMap(event -> HouseMapper.toMessages(event).stream()).forEach(sink::send);
    }

    /** Les maisons de la carte : le client en a besoin pour le menu de leurs portes. */
    void showSigns() {
        houses.signsAround(character.id()).stream()
                .flatMap(sign -> HouseMapper.toMessages(sign).stream()).forEach(sink::send);
    }
}
