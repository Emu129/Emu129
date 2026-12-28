package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.FightRequested;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.InteractionResult;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Reason;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Refused;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Teleported;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.SceneryTouchRepository;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.SceneryTouch;
import fr.emu129.domain.world.Teleporter;

/** Les objets du décor sans menu : grille à clef, statue qui ramène chez soi, crânes, pierres gardées par un monstre. */
public final class TouchableScenery {

    private final SceneryTouchRepository touches;
    private final TeleportUseCase teleport;
    private final SavePoints savePoints;
    private final Inventories inventories;

    public TouchableScenery(SceneryTouchRepository touches, TeleportUseCase teleport, SavePoints savePoints,
                            Inventories inventories) {
        this.touches = Objects.requireNonNull(touches, "touches");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    InteractionResult touch(OnlinePlayer player, MapPosition position) {
        CharacterId characterId = player.character().id();
        return touches.findAt(position).map(touch -> switch (touch) {
            case SceneryTouch.Travel travel -> travel(player, travel);
            case SceneryTouch.ReturnToSavedPosition home ->
                    send(characterId, savePoints.of(characterId), OptionalInt.empty());
            case SceneryTouch.Fight fight -> new FightRequested(fight.monster());
        }).orElseGet(() -> new Refused(Reason.NO_SUCH_OBJECT));
    }

    private InteractionResult travel(OnlinePlayer player, SceneryTouch.Travel travel) {
        CharacterId characterId = player.character().id();
        Teleporter passage = travel.passage();
        if (!passage.opensTo(inventories.of(characterId))) {
            player.connection().notify(new GameNotification.Information(
                    "Pour passer par ici, il vous faut : " + passage.describeTolls() + "."));
            return new Refused(Reason.TOLL_REQUIRED);
        }
        passage.tolls().stream().filter(Teleporter.Toll::consumed)
                .forEach(toll -> inventories.take(characterId, toll.itemTemplateId(), toll.quantity()));
        return send(characterId, passage.destination(), travel.cinematicId());
    }

    private InteractionResult send(CharacterId characterId, MapPosition destination, OptionalInt cinematicId) {
        TeleportResult result = teleport.teleport(characterId, destination.mapId(),
                OptionalInt.of(destination.cellId()));
        return result instanceof TeleportResult.Teleported teleported ? new Teleported(teleported, cinematicId)
                : new Refused(Reason.NOT_IN_GAME);
    }
}
