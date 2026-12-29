package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.DialogResponse;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.JointCraftResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Les objets du décor : zaaps, zaapis, enclos, maisons, ressources et ateliers. */
final class InteractionHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(InteractionHandler.class);

    /** Compétence « Utiliser » d'un zaap. */
    private static final int USE_ZAAP_SKILL = 114;
    /** Compétence « Se faire transporter » d'un zaapi. */
    private static final int USE_ZAAPI_SKILL = 157;
    /** Compétence « Sauvegarder » d'un zaap, et le message « position sauvegardée ». */
    private static final int SAVE_AT_ZAAP_SKILL = 44;
    /** Compétence « Accéder » de la barrière d'un enclos. */
    private static final int OPEN_MOUNT_PARK_SKILL = 175;
    private static final String POSITION_SAVED_MESSAGE_ID = "06";
    /** « Vous n'exercez pas le métier nécessaire. » */
    static final String JOB_REQUIRED_MESSAGE_ID = "0209";
    /** « Vous devez équiper votre outil pour cette action. » */
    static final String TOOL_REQUIRED_MESSAGE_ID = "0210";

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final ExchangeHandler exchanges;
    private final MountHandler mounts;
    private final AllegianceHandler allegiance;

    InteractionHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, ExchangeHandler exchanges,
                       MountHandler mounts, AllegianceHandler allegiance) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.allegiance = Objects.requireNonNull(allegiance, "allegiance");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.ZaapAnywhere anywhere -> openZaapsAnywhere();
            case GameRequest.ZaapTravel travel -> travelByZaap(travel.mapId());
            case GameRequest.ZaapSave save -> saveAtZaap();
            case GameRequest.ZaapClose close -> sink.send(new DialogResponse.ZaapClosed());
            case GameRequest.ZaapiTravel travel -> travelByZaapi(travel.mapId());
            case GameRequest.ZaapiClose close -> sink.send(new DialogResponse.ZaapiClosed());
            default -> {
                return false;
            }
        }
        return true;
    }

    void interact(GameRequest.Interaction interaction) {
        if (!player.inGame()) {
            return;
        }
        if (sanctionOn(interaction.skillId()).filter(allegiance::refuses).isPresent()) {
            return;
        }
        if (interaction.skillId() == USE_ZAAP_SKILL) {
            showZaaps(useCases.useZaap().open(player.id()));
        } else if (interaction.skillId() == USE_ZAAPI_SKILL) {
            useCases.useZaapi().open(player.id()).ifPresent(menu -> sink.send(new DialogResponse.ZaapiList(
                    menu.currentMapId(), menu.destinationMapIds(), menu.cost())));
        } else if (interaction.skillId() == OPEN_MOUNT_PARK_SKILL) {
            mounts.openPark();
        } else if (useCases.guildParks().handles(interaction.skillId())) {
            useCases.guildParks().use(player.id(), interaction.skillId());
        } else if (interaction.skillId() == SAVE_AT_ZAAP_SKILL) {
            saveAtZaap();
        } else if (useCases.houses().handles(interaction.skillId())) {
            useCases.houses().use(player.id(), interaction.cellId(), interaction.skillId());
        } else {
            useObject(interaction);
        }
    }

    /** La liste des zaaps sans être devant l'un d'eux, pour les VIP. */
    private void openZaapsAnywhere() {
        if (player.inGame() && !allegiance.refuses(Sanction.ZAAP)) {
            showZaaps(useCases.useZaap().openAnywhere(player.id()));
        }
    }

    private void showZaaps(UseZaapUseCase.ZaapMenu menu) {
        switch (menu) {
            case UseZaapUseCase.Opened opened -> sink.send(new DialogResponse.ZaapList(opened.savedMapId(),
                    opened.destinations().stream()
                            .map(destination -> new DialogResponse.ZaapList.ZaapDestination(destination.mapId(),
                                    destination.cost()))
                            .toList()));
            case UseZaapUseCase.NoZaapHere none -> LOGGER.debug("No zaap on the map of {}", player.name().value());
            case UseZaapUseCase.Refused refused ->
                    sink.send(new ChatResponse.ServerNotice(refused.reason(), ChatHandler.COMMAND_COLOR));
        }
    }

    /** Le déshonneur qui ferme ce service. */
    private static Optional<Sanction> sanctionOn(int skillId) {
        return switch (skillId) {
            case USE_ZAAP_SKILL -> Optional.of(Sanction.ZAAP);
            case USE_ZAAPI_SKILL -> Optional.of(Sanction.ZAAPI);
            case OPEN_MOUNT_PARK_SKILL -> Optional.of(Sanction.MOUNT_PARK);
            default -> Optional.empty();
        };
    }

    /** Puits, sources, statues, ressources et ateliers des métiers. */
    private void useObject(GameRequest.Interaction interaction) {
        show(useCases.useInteractiveObject().use(player.id(), interaction.cellId(), interaction.skillId()),
                interaction.cellId());
    }

    private void show(UseInteractiveObjectUseCase.InteractionResult result, int cellId) {
        switch (result) {
            case UseInteractiveObjectUseCase.Started started -> LOGGER.debug("{} uses the object on cell {}",
                    player.name().value(), cellId);
            case UseInteractiveObjectUseCase.WorkshopOpened workshop ->
                    sink.send(new JobResponse.WorkshopOpened(workshop.slots(), workshop.skillId()));
            case UseInteractiveObjectUseCase.CrafterBookOpened book ->
                    sink.send(new JointCraftResponse.CrafterBook(book.jobIds()));
            case UseInteractiveObjectUseCase.Healed healed -> LOGGER.debug("{} regenerated {} life points",
                    player.name().value(), healed.points());
            case UseInteractiveObjectUseCase.Teleported teleported -> {
                LOGGER.info("{} went to map {} through the object on cell {}", player.name().value(),
                        teleported.teleported().map().id(), cellId);
                player.changeMap(teleported.teleported().map(), teleported.cinematicId());
            }
            case UseInteractiveObjectUseCase.ChestOpened chest -> exchanges.showStorage(chest.content());
            case UseInteractiveObjectUseCase.FightRequested fight ->
                    useCases.fight().fightMonsters(player.id(), List.of(fight.monster()));
            case UseInteractiveObjectUseCase.Refused refused -> {
                LOGGER.debug("Object on cell {} refused to {}: {}", cellId, player.name().value(),
                        refused.reason());
                switch (refused.reason()) {
                    case JOB_REQUIRED -> sink.send(new ChatResponse.InfoMessage(JOB_REQUIRED_MESSAGE_ID, ""));
                    case TOOL_REQUIRED -> sink.send(new ChatResponse.InfoMessage(TOOL_REQUIRED_MESSAGE_ID, ""));
                    default -> {
                        // Rien à dire au joueur : le client ne propose pas ces actions.
                    }
                }
            }
        }
    }

    /** Par la compétence du zaap ou par le bouton de la liste, que le client met alors à jour. */
    private void saveAtZaap() {
        useCases.useZaap().save(player.id()).ifPresent(mapId -> {
            sink.send(new DialogResponse.ZaapSaved(mapId));
            sink.send(new ChatResponse.InfoMessage(POSITION_SAVED_MESSAGE_ID, ""));
            sink.send(new MapResponse.TipShown(Tip.POSITION_SAVED));
        });
    }

    private void travelByZaap(int mapId) {
        if (allegiance.refuses(Sanction.ZAAP)) {
            return;
        }
        useCases.useZaap().travel(player.id(), mapId).ifPresentOrElse(teleported -> {
            sink.send(new DialogResponse.ZaapClosed());
            LOGGER.info("{} took the zaap to map {}", player.name().value(), teleported.map().id());
            player.changeMap(teleported.map());
        }, () -> sink.send(new DialogResponse.ZaapRefused()));
    }

    private void travelByZaapi(int mapId) {
        if (allegiance.refuses(Sanction.ZAAPI)) {
            return;
        }
        useCases.useZaapi().travel(player.id(), mapId).ifPresentOrElse(teleported -> {
            sink.send(new DialogResponse.ZaapiClosed());
            LOGGER.info("{} took the zaapi to map {}", player.name().value(), teleported.map().id());
            player.changeMap(teleported.map());
        }, () -> sink.send(new DialogResponse.ZaapiRefused()));
    }

    /** Il est devant l'objet cliqué : celui qui fonde une guilde, un panneau ou un avis à lire, ou un objet à toucher. */
    void examine(int cellId) {
        if (!useCases.guilds().openCreation(player.id(), cellId)
                && !useCases.documents().read(player.id(), cellId)) {
            show(useCases.useInteractiveObject().touch(player.id(), cellId), cellId);
        }
    }
}
