package fr.emu129.network.game;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.MapNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Traduit pour le client : ce qui change sur la carte du joueur : personnages, habitants, objets, passages. */
final class MapNotificationTranslator {

    private static final String ZAAP_DISCOVERED_MESSAGE_ID = "024";
    /** « Cette action n'est pas autorisée sur cette carte. » */
    static final String FORBIDDEN_ON_MAP = "113";

    private final MessageSink sink;
    /** Renvoie au client tout ce qu'il reçoit à la sélection du personnage. */
    private final Runnable reload;
    private final Clock clock;

    MapNotificationTranslator(MessageSink sink, Runnable reload, Clock clock) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.reload = Objects.requireNonNull(reload, "reload");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    void translate(MapNotification notification) {
        switch (notification) {
            case MapNotification.PlayerAppeared appeared ->
                    sink.send(new MapResponse.ActorsAdded(List.of(InGameMapper.toActor(appeared.actor()))));
            case MapNotification.PlayerMoving moving -> sink.send(new MapResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, moving.characterId().value(), moving.path().start(),
                    InGameMapper.toSegments(moving.path())));
            case MapNotification.MonsterGroupMoving moving -> sink.send(new MapResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, moving.actorId(), moving.path().start(),
                    InGameMapper.toSegments(moving.path())));
            case MapNotification.InhabitantsAppeared appeared -> {
                List<ActorView> actors = new ArrayList<>();
                appeared.npcs().forEach(npc -> actors.add(InGameMapper.toNpc(npc)));
                appeared.monsterGroups().forEach(group -> actors.add(InGameMapper.toMonsterGroup(group, clock.instant())));
                sink.send(new MapResponse.ActorsAdded(actors));
            }
            case MapNotification.InhabitantRemoved removed ->
                    sink.send(new MapResponse.ActorRemoved(removed.actorId()));
            case MapNotification.PlayerDisappeared disappeared ->
                    sink.send(new MapResponse.ActorRemoved(disappeared.characterId().value()));
            case MapNotification.InteractiveObjectUsed used -> sink.send(new MapResponse.InteractiveObjectUsed(
                    InGameHandler.MOVEMENT_ACTION_ID, used.characterId().value(), used.cellId(),
                    used.durationMillis(), used.animation()));
            case MapNotification.InteractiveObjectChanged changed ->
                    sink.send(new MapResponse.InteractiveObjectFrames(List.of(new MapResponse
                            .InteractiveObjectFrames.Frame(changed.cellId(), changed.frame().frame(),
                            changed.usable()))));
            case MapNotification.PassagesChanged changed ->
                    sink.send(new MapResponse.PassagesChanged(changed.cellIds(), changed.open()));
            case MapNotification.DirectionChanged turn ->
                    sink.send(new MapResponse.DirectionChanged(turn.characterId().value(), turn.orientation().id()));
            case MapNotification.GroundItemsShown shown -> sink.send(InGameMapper.toGroundItems(shown.items()));
            case MapNotification.GroundItemGone gone -> sink.send(new MapResponse.GroundItemGone(gone.cellId()));
            case MapNotification.ForbiddenOnMap forbidden ->
                    sink.send(new ChatResponse.InfoMessage(FORBIDDEN_ON_MAP, ""));
            case MapNotification.FireworkLaunched launched -> sink.send(new MapResponse.FireworkLaunched(
                    launched.characterId().value(), launched.cellId(), launched.gfx(), launched.size()));
            case MapNotification.AccessoriesChanged changed -> sink.send(new MapResponse.AccessoriesChanged(
                    changed.characterId().value(), InGameMapper.toAccessories(changed.accessories())));
            case MapNotification.AppearanceChanged changed ->
                    sink.send(new MapResponse.ActorRefreshed(InGameMapper.toActor(changed.actor())));
            case MapNotification.CharacterReloaded reloaded -> reload.run();
            case MapNotification.PlayerRedrawn redrawn ->
                    sink.send(new MapResponse.ActorReplaced(InGameMapper.toActor(redrawn.actor())));
            case MapNotification.TeleportedAway away -> {
                sink.send(new MapResponse.MapChangeStarted(away.characterId().value()));
                sink.send(new MapResponse.MapData(away.map().id(), away.map().version(), away.map().key()));
                sink.send(new FightFlagResponse.FightCount(0));
            }
            case MapNotification.ZaapDiscovered discovered ->
                    sink.send(new ChatResponse.InfoMessage(ZAAP_DISCOVERED_MESSAGE_ID, ""));
            case MapNotification.MerchantAppeared appeared ->
                    sink.send(new MapResponse.ActorsAdded(List.of(InGameMapper.toMerchant(appeared.merchant()))));
            case MapNotification.DocumentOpened opened -> sink.send(new MapResponse.DocumentOpened(
                    opened.document().id(), opened.document().version()));
        }
    }
}
