package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.FightRequested;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.InteractionResult;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Reason;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Refused;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Started;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Teleported;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.SceneryTouchRepository;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.MapPosition;

/** Les objets du décor sans menu : grille à clef, statue qui ramène chez soi, crânes, socles des attitudes… */
public final class TouchableScenery {

    private final SceneryTouchRepository touches;
    private final TeleportUseCase teleport;
    private final SavePoints savePoints;
    private final Inventories inventories;
    private final KnownEmotes emotes;
    private final Gifts gifts;
    private final Shrines shrines;

    public TouchableScenery(SceneryTouchRepository touches, TeleportUseCase teleport, SavePoints savePoints,
                            Inventories inventories, KnownEmotes emotes, Gifts gifts, Shrines shrines) {
        this.touches = Objects.requireNonNull(touches, "touches");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.emotes = Objects.requireNonNull(emotes, "emotes");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.shrines = Objects.requireNonNull(shrines, "shrines");
    }

    InteractionResult touch(OnlinePlayer player, MapPosition position) {
        CharacterId characterId = player.character().id();
        return touches.findAt(position).map(touch -> switch (touch) {
            case SceneryTouch.Travel travel -> travel(player, travel);
            case SceneryTouch.ReturnToSavedPosition home ->
                    send(characterId, savePoints.of(characterId), OptionalInt.empty());
            case SceneryTouch.TeachEmote plinth -> {
                emotes.learn(characterId, plinth.emoteId());
                yield new Started(0);
            }
            case SceneryTouch.RelicCandle candle -> extinguish(characterId, candle);
            case SceneryTouch.Shrine shrine -> {
                shrines.touched(characterId, shrine);
                yield new Started(0);
            }
            case SceneryTouch.Fight fight -> new FightRequested(fight.monster());
        }).orElseGet(() -> new Refused(Reason.NO_SUCH_OBJECT));
    }

    private InteractionResult extinguish(CharacterId characterId, SceneryTouch.RelicCandle candle) {
        if (inventories.of(characterId).carried(candle.relicTemplateId()) == 0) {
            gifts.giveItem(characterId, candle.relicTemplateId(), 1, false);
        }
        return send(characterId, candle.destination(), OptionalInt.empty());
    }

    private InteractionResult travel(OnlinePlayer player, SceneryTouch.Travel travel) {
        CharacterId characterId = player.character().id();
        Teleporter passage = travel.passage();
        if (!passage.opensTo(inventories.of(characterId))) {
            player.connection().notify(new ChatNotification.Information(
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
