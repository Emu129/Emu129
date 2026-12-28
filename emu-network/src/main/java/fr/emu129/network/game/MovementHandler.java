package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.codec.PathCodec;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Les déplacements sur la carte, et ce que le personnage touche en arrivant. */
final class MovementHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MovementHandler.class);

    /** « Vous êtes trop chargé. Jetez quelques objets afin de pouvoir bouger. » */
    static final String OVERLOADED_MESSAGE_ID = "112";
    private static final int NO_CELL = -1;

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final InteractionHandler interactions;
    private final InventoryHandler inventory;
    private final AfterlifeHandler afterlife;
    private final JointCraftHandler jointCrafts;
    private boolean moving;
    private GameRequest.Interaction pendingInteraction;
    /** La cellule cliquée au dernier déplacement : on y lit un panneau ou un avis en arrivant. */
    private int movementTarget = NO_CELL;

    MovementHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, InteractionHandler interactions,
                    InventoryHandler inventory, AfterlifeHandler afterlife, JointCraftHandler jointCrafts) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.interactions = Objects.requireNonNull(interactions, "interactions");
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.afterlife = Objects.requireNonNull(afterlife, "afterlife");
        this.jointCrafts = Objects.requireNonNull(jointCrafts, "jointCrafts");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.MovementRequest movement -> startMovement(movement);
            case GameRequest.Interaction interaction -> interact(interaction);
            case GameRequest.ActionFinished finished -> finishMovement();
            case GameRequest.ActionInterrupted interrupted -> {
                if (player.fighting()) {
                    useCases.fight().finishMove(player.id());
                } else {
                    movementTarget = NO_CELL;
                    MovementResult outcome = useCases.move().interruptMovement(player.id(), interrupted.cellId());
                    if (outcome instanceof MovementResult.Arrived arrived && arrived.cellId() != interrupted.cellId()) {
                        // Le client croit être ailleurs : ses prochains trajets partiront d'une autre cellule.
                        LOGGER.warn("{} stopped on cell {} for the client but cell {} for the server",
                                player.name().value(), interrupted.cellId(), arrived.cellId());
                    }
                    sendMovementOutcome(outcome);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Une téléportation interrompt la marche sans que le client l'annonce. */
    void stop() {
        moving = false;
    }

    /** Le client envoie GA500 dès le clic : si le personnage marche encore, on attend qu'il arrive. */
    private void interact(GameRequest.Interaction interaction) {
        if (moving) {
            pendingInteraction = interaction;
        } else {
            interactions.interact(interaction);
        }
    }

    private void startMovement(GameRequest.MovementRequest request) {
        if (!player.inGame()) {
            return;
        }
        if (player.fighting()) {
            boolean moved = InGameMapper.toSteps(request.path())
                    .map(steps -> useCases.fight().move(player.id(), steps))
                    .orElse(false);
            if (!moved) {
                sink.send(new MapResponse.ActionRefused());
            }
            return;
        }
        MovementResult result = InGameMapper.toSteps(request.path())
                .map(steps -> useCases.move().startMovement(player.id(), steps))
                .orElseGet(() -> new MovementResult.Refused("unknown direction"));
        if (result instanceof MovementResult.Overloaded) {
            LOGGER.debug("Movement of {} refused: overloaded", player.name().value());
            sink.send(new MapResponse.ActionRefused());
            sink.send(new ChatResponse.InfoMessage(OVERLOADED_MESSAGE_ID, ""));
        } else if (result instanceof MovementResult.Refused refused) {
            // Visible sans activer le mode debug : un trajet refusé laisse le personnage sur place.
            LOGGER.info("Movement of {} refused: {} (requested {})", player.name().value(), refused.reason(),
                    PathCodec.encode(request.path()));
            sink.send(new MapResponse.ActionRefused());
            if (!moving) {
                // Déjà devant ce qu'il a cliqué : rien à marcher.
                interactions.examine(targetOf(request));
            }
        } else {
            if (result instanceof MovementResult.Started started) {
                logShortenedPath(request, started.path());
            }
            moving = true;
            pendingInteraction = null;
            movementTarget = targetOf(request);
        }
    }

    /** La cellule cliquée : le trajet s'arrête devant quand elle porte un objet. */
    private static int targetOf(GameRequest.MovementRequest request) {
        return request.path().getLast().cellId();
    }

    /**
     * Trace un trajet que le serveur a raccourci (obstacle, objet interactif) : le personnage s'arrête alors avant
     * la cellule visée par le client. Sert à diagnostiquer les personnages qui « butent ».
     */
    private void logShortenedPath(GameRequest.MovementRequest request, MovementPath accepted) {
        List<PathCodec.Segment> requested = request.path();
        int target = requested.getLast().cellId();
        if (accepted.destination() != target) {
            LOGGER.info("Movement of {} shortened: from cell {} towards {} stops on {} (requested {})",
                    player.name().value(), accepted.start(), target, accepted.destination(),
                    PathCodec.encode(requested));
        }
    }

    private void finishMovement() {
        if (player.inGame() && player.fighting()) {
            useCases.fight().finishMove(player.id());
        } else if (player.inGame()) {
            sendMovementOutcome(useCases.move().finishMovement(player.id()));
        }
    }

    private void sendMovementOutcome(MovementResult result) {
        moving = false;
        GameRequest.Interaction pending = pendingInteraction;
        pendingInteraction = null;
        switch (result) {
            case MovementResult.Arrived arrived -> {
                sink.send(new MapResponse.Acknowledged());
                afterlife.arrived();
                jointCrafts.arrived();
                inventory.refuseIfNeeded(useCases.dropItems().pickUp(player.id()));
                if (useCases.fight().engageMonsters(player.id())) {
                    LOGGER.info("{} attacked a monster group", player.name().value());
                } else if (pending != null) {
                    interact(pending);
                } else if (movementTarget != NO_CELL) {
                    interactions.examine(movementTarget);
                }
            }
            case MovementResult.ChangedMap changed -> {
                LOGGER.info("{} went to map {} cell {}", player.name().value(), changed.map().id(),
                        changed.cellId());
                player.changeMap(changed.map());
            }
            default -> LOGGER.debug("Movement outcome ignored: {}", result);
        }
    }
}
