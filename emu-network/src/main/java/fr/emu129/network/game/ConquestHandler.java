package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.GameMap;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest.ConquestRequest;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.ConquestResponse;
import fr.emu129.protocol.outgoing.InGameResponse;

/** Les messages de la conquête de territoire, pour le personnage en jeu. */
final class ConquestHandler {

    private final MessageSink sink;
    private final ConquestUseCase conquest;
    private final CharacterId characterId;
    private final Consumer<GameMap> mapChange;

    /** @param mapChange fait charger au client la carte où un prisme l'emmène */
    ConquestHandler(MessageSink sink, ConquestUseCase conquest, CharacterId characterId,
                    Consumer<GameMap> mapChange) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.conquest = Objects.requireNonNull(conquest, "conquest");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
        this.mapChange = Objects.requireNonNull(mapChange, "mapChange");
    }

    /** Le camp des zones, que le client oublie à chaque sélection de personnage. */
    void welcome() {
        sink.send(ConquestMapper.toZones(conquest.enterGame(characterId)));
    }

    void handle(ConquestRequest request) {
        switch (request) {
            case ConquestRequest.BonusQuery query -> {
                ConquestUseCase.Bonuses bonuses = conquest.bonusesOf(characterId);
                sink.send(new ConquestResponse.Bonuses(bonuses.base(), bonuses.multiplier(), bonuses.malus()));
            }
            case ConquestRequest.BalanceQuery query -> {
                ConquestUseCase.Balance balance = conquest.balanceOf(characterId);
                sink.send(new ConquestResponse.Balance(balance.world(), balance.area()));
            }
            case ConquestRequest.WorldWatch watch ->
                    sink.send(ConquestMapper.toWorld(conquest.watchWorld(characterId)));
            case ConquestRequest.WorldWatchEnd end -> conquest.stopWatchingWorld(characterId);
            case ConquestRequest.PrismWatch watch -> conquest.watchPrism(characterId);
            case ConquestRequest.PrismWatchEnd end -> conquest.stopWatchingPrism(characterId);
            case ConquestRequest.Defence defence -> conquest.defend(characterId);
            case ConquestRequest.DefenceEnd end -> conquest.stopDefending(characterId);
            case ConquestRequest.PlaceExchange exchange ->
                    conquest.exchangePlaces(characterId, new CharacterId(exchange.characterId()));
            case ConquestRequest.PrismAttack attack -> {
                if (!conquest.attack(characterId, attack.actorId())) {
                    sink.send(new InGameResponse.ActionRefused());
                }
            }
            case ConquestRequest.PrismUse use -> conquest.openTravel(characterId, use.actorId())
                    .ifPresentOrElse(menu -> sink.send(ConquestMapper.toPrismList(menu)),
                            () -> sink.send(new InGameResponse.ActionRefused()));
            case ConquestRequest.PrismTravel travel -> conquest.travel(characterId, travel.mapId())
                    .ifPresent(teleported -> {
                        sink.send(new ConquestResponse.PrismListClosed());
                        mapChange.accept(teleported.map());
                    });
            case ConquestRequest.PrismListClose close -> sink.send(new ConquestResponse.PrismListClosed());
        }
    }

    List<ActorView> prismsAround() {
        return conquest.prismsAround(characterId).stream().<ActorView>map(ConquestMapper::toActor).toList();
    }
}
