package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ItemResponse;

/** L'inventaire du personnage : porter, utiliser, jeter ou nourrir ses objets. */
final class InventoryHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryHandler.class);

    /** « Tes caractéristiques ne conviennent pas » : conditions d'un objet non remplies. */
    static final String CONDITIONS_NOT_MET_MESSAGE_ID = "119";
    /** ERROR_161 : « Vous ne pouvez pas équiper un objet vivant directement, essayez plutôt de l'associer… » */
    static final String LIVING_ITEM_NEEDS_HOST_MESSAGE_ID = "1161";
    /** ERROR_162 : « Vous ne pouvez pas associer un objet vivant à un objet inanimé non échangeable. » */
    static final String LIVING_ITEM_HOST_NOT_EXCHANGEABLE_MESSAGE_ID = "1162";
    /** ERROR_163 : « Votre objet vivant n'a pas l'air de vouloir ingurgiter quoi que ce soit pour le moment. » */
    static final String LIVING_ITEM_NOT_HUNGRY_MESSAGE_ID = "1163";
    /** « Votre familier prend la ressource, la renifle un peu, ne semble pas convaincu et vous la rend. » */
    static final String PET_DISLIKES_FOOD_MESSAGE_ID = "153";
    /** « Cet objet est marqué comme favori… » (ERROR_900, ajouté à nos textes). */
    static final String FAVORITE_ITEM_MESSAGE_ID = "1900";
    /** Position d'inventaire de la dragodinde équipée : y déposer un objet la nourrit. */
    private static final int MOUNT_POSITION = 16;

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final MountHandler mounts;

    InventoryHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, MountHandler mounts) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.ItemMove move -> {
                if (move.position() == MOUNT_POSITION) {
                    mounts.feed(move);
                } else {
                    refuseIfNeeded(useCases.manageInventory().moveItem(player.id(), move.itemId(), move.position()));
                }
            }
            case GameRequest.LivingItemDissociation dissociation -> refuseIfNeeded(
                    useCases.livingItems().dissociate(player.id(), dissociation.itemId()));
            case GameRequest.LivingItemFeeding feeding -> refuseIfNeeded(
                    useCases.livingItems().feed(player.id(), feeding.itemId(), feeding.foodId()));
            case GameRequest.LivingItemSkinChange change -> refuseIfNeeded(
                    useCases.livingItems().changeSkin(player.id(), change.itemId(), change.skin()));
            case GameRequest.ItemDestruction destruction -> refuseIfNeeded(
                    useCases.manageInventory().destroyItem(player.id(), destruction.itemId(), destruction.quantity()));
            case GameRequest.ItemDrop drop -> refuseIfNeeded(
                    useCases.dropItems().drop(player.id(), drop.itemId(), drop.quantity()));
            case GameRequest.ItemFavorite mark -> refuseIfNeeded(
                    useCases.manageInventory().markFavorite(player.id(), mark.itemId(), mark.favorite()));
            case GameRequest.ItemUse use -> {
                if (player.inGame() && !mounts.useItem(use)) {
                    refuseIfNeeded(useCases.manageInventory().useItems(player.id(), use.itemId(), use.targetId(),
                            use.cellId(), use.quantity()));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    void refuseIfNeeded(InventoryResult result) {
        if (result instanceof InventoryResult.Refused refused) {
            LOGGER.debug("Item action of {} refused: {}", player.name().value(), refused.reason());
            if (refused.reason() == InventoryResult.Reason.EXPLAINED) {
                return;
            }
            Optional<String> errorMessage = switch (refused.reason()) {
                case CONDITIONS_NOT_MET -> Optional.of(CONDITIONS_NOT_MET_MESSAGE_ID);
                case LIVING_ITEM_NEEDS_HOST -> Optional.of(LIVING_ITEM_NEEDS_HOST_MESSAGE_ID);
                case LIVING_ITEM_HOST_NOT_EXCHANGEABLE -> Optional.of(LIVING_ITEM_HOST_NOT_EXCHANGEABLE_MESSAGE_ID);
                case PET_DISLIKES_FOOD -> Optional.of(PET_DISLIKES_FOOD_MESSAGE_ID);
                case LIVING_ITEM_NOT_HUNGRY -> Optional.of(LIVING_ITEM_NOT_HUNGRY_MESSAGE_ID);
                case FAVORITE_ITEM -> Optional.of(FAVORITE_ITEM_MESSAGE_ID);
                default -> Optional.empty();
            };
            if (errorMessage.isPresent()) {
                sink.send(new ChatResponse.InfoMessage(errorMessage.get(), ""));
                return;
            }
            if (refused.reason() == InventoryResult.Reason.NOT_DROPPABLE
                    || refused.reason() == InventoryResult.Reason.NO_ROOM_ON_GROUND) {
                sink.send(new ItemResponse.DropRefused(
                        refused.reason() == InventoryResult.Reason.NO_ROOM_ON_GROUND));
                return;
            }
            sink.send(new ItemResponse.ItemRefused(switch (refused.reason()) {
                case LEVEL_TOO_LOW -> ItemResponse.ItemRefused.Reason.LEVEL_TOO_LOW;
                case ALREADY_EQUIPPED -> ItemResponse.ItemRefused.Reason.ALREADY_EQUIPPED;
                case INVENTORY_FULL -> ItemResponse.ItemRefused.Reason.INVENTORY_FULL;
                case NOT_IN_GAME, UNKNOWN_ITEM, WRONG_SLOT, CONDITIONS_NOT_MET, EXPLAINED, NOT_USABLE, USELESS,
                     FORBIDDEN_ON_MAP, LIVING_ITEM_NEEDS_HOST, LIVING_ITEM_HOST_NOT_EXCHANGEABLE, LIVING_ITEM_NOT_HUNGRY,
                     PET_DISLIKES_FOOD, FAVORITE_ITEM, NOT_DROPPABLE, NO_ROOM_ON_GROUND ->
                        ItemResponse.ItemRefused.Reason.OTHER;
            }));
        }
    }
}
