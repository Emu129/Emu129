package fr.emu129.network.game;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.account.VipPerksUseCase;
import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.domain.bank.Bank;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;

/** Les échanges : boutiques, banque, coffres, ateliers, et l'aiguillage vers les fenêtres qui ont leur propre gestionnaire. */
final class ExchangeHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExchangeHandler.class);

    /** ERE : commerce impossible (cible absente…) ou joueur déjà occupé. */
    private static final char EXCHANGE_IMPOSSIBLE = 'E';
    private static final char EXCHANGE_BUSY = 'O';
    /** « Tu as dû donner %1 kamas pour pouvoir accéder à ce coffre. » */
    static final String BANK_PAID_MESSAGE_ID = "020";
    /** « Le montant de la transaction s'élève à %1 kamas… vous n'avez pas cette somme. » */
    static final String BANK_TOO_EXPENSIVE_MESSAGE_ID = "1128";

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final MountHandler mounts;
    private final AuctionHandler auctions;
    private final MerchantHandler merchants;
    private final TaxCollectorHandler taxCollectors;
    private final JointCraftHandler jointCrafts;
    private final AllegianceHandler allegiance;

    ExchangeHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, MountHandler mounts,
                    AuctionHandler auctions, MerchantHandler merchants, TaxCollectorHandler taxCollectors,
                    JointCraftHandler jointCrafts, AllegianceHandler allegiance) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.merchants = Objects.requireNonNull(merchants, "merchants");
        this.taxCollectors = Objects.requireNonNull(taxCollectors, "taxCollectors");
        this.jointCrafts = Objects.requireNonNull(jointCrafts, "jointCrafts");
        this.allegiance = Objects.requireNonNull(allegiance, "allegiance");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.ExchangeRequest exchange -> requestExchange(exchange);
            case GameRequest.ExchangeAccept accept -> {
                if (!jointCrafts.accept()) {
                    useCases.exchange().acceptTrade(player.id());
                }
            }
            case GameRequest.ExchangeReady ready -> {
                if (!jointCrafts.toggleReady()) {
                    useCases.exchange().toggleReady(player.id());
                }
            }
            case GameRequest.CraftPaymentItem item -> jointCrafts.pay(item);
            case GameRequest.CraftPaymentKamas kamas -> jointCrafts.pay(kamas);
            case GameRequest.CraftPublicMode mode -> {
                if (player.inGame()) {
                    jointCrafts.setPublic(mode.enabled());
                }
            }
            case GameRequest.JobOptionsChange change -> jointCrafts.changeOptions(change);
            case GameRequest.CraftersOfJob crafters -> jointCrafts.showCrafters(crafters.jobId());
            case GameRequest.ExchangeLeave leaveExchange -> {
                mounts.leavePark();
                if (!useCases.taxCollectors().closeCollection(player.id())) {
                    useCases.exchange().leave(player.id());
                }
            }
            case GameRequest.OgrineBalance balance -> {
                if (player.inGame()) {
                    useCases.exchange().showOgrines(player.id());
                }
            }
            case GameRequest.ShopBuy buy -> sink.send(new ExchangeResponse.ShopBought(
                    useCases.merchants().isVisiting(player.id())
                            ? useCases.merchants().buy(player.id(), buy.itemId(), buy.quantity())
                            : useCases.exchange().buy(player.id(), buy.itemId(), buy.quantity())));
            case GameRequest.ShopSell sell -> sink.send(new ExchangeResponse.ShopSold(
                    useCases.exchange().sell(player.id(), sell.itemId(), sell.quantity())));
            case GameRequest.ExchangeItemMove move -> moveExchangeItem(move);
            case GameRequest.ExchangeItemMoves batch -> batch.moves().forEach(this::moveExchangeItem);
            case GameRequest.TransferAll transfer -> {
                if (!mounts.loadAll(transfer)) {
                    useCases.exchange().transferAll(player.id(), transfer.onlyStored(), transfer.itemIds());
                }
            }
            case GameRequest.PricedItemOffer offer -> {
                // Une seule des deux fenêtres peut être ouverte ; l'autre ignore la demande.
                auctions.sell(offer);
                merchants.offer(offer);
            }
            case GameRequest.MerchantQuote quote -> merchants.quote(mounts.inPark());
            case GameRequest.AuctionRequest auction -> auctions.handle(auction);
            case GameRequest.ExchangeKamas kamas -> {
                // Prendre des kamas à un percepteur s'écrit comme en prendre au coffre : un montant négatif.
                if (!useCases.taxCollectors().withdrawKamas(player.id(), -kamas.amount())) {
                    useCases.exchange().offerKamas(player.id(), kamas.amount());
                }
            }
            case GameRequest.BankAnywhere anywhere -> openBankAnywhere();
            case GameRequest.CraftRepeat repeat -> useCases.exchange().repeatCraft(player.id(), repeat.times());
            case GameRequest.CraftRepeatStop stop -> {
                if (!jointCrafts.stop()) {
                    useCases.exchange().stopCraft(player.id());
                }
            }
            case GameRequest.CraftQuantity quantity -> {
                if (!jointCrafts.setQuantity(quantity.quantity())) {
                    useCases.exchange().setCraftQuantity(player.id(), quantity.quantity());
                }
            }
            case GameRequest.CraftSignature signature -> jointCrafts.sign(signature.signed());
            case GameRequest.ForgeBagChange change -> jointCrafts.changeBag(change);
            case GameRequest.ForgeBenchMove move -> jointCrafts.moveOnBench(move);
            case GameRequest.ForgeBagLock lock -> jointCrafts.lockBag(lock.locked());
            case GameRequest.ForgeAll all -> jointCrafts.forgeAll(all.started());
            case GameRequest.CraftReplay replay -> useCases.exchange().replayCraft(player.id());
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * ER0 ouvre l'étal d'un PNJ, ER1 propose un échange à un joueur, ER4 ouvre l'étal d'un marchand, ER6 son
     * propre magasin, ER15 l'inventaire de sa dragodinde, ER10 et ER11 un hôtel de vente, ER12 et ER13 un atelier à
     * deux ; les autres commerces viendront plus tard.
     */
    private void requestExchange(GameRequest.ExchangeRequest request) {
        if (!player.inGame()) {
            return;
        }
        switch (request.type()) {
            case GameRequest.ExchangeRequest.NPC_SHOP -> {
                ShopOpening opening = request.targetId() < Integer.MIN_VALUE || request.targetId() > Integer.MAX_VALUE
                        ? new ShopOpening.Refused("NPC id out of range")
                        : useCases.exchange().openShop(player.id(), (int) request.targetId());
                switch (opening) {
                    case ShopOpening.Opened opened -> {
                        sink.send(new ExchangeResponse.ShopOpened(opened.npcActorId()));
                        sink.send(new ExchangeResponse.ShopItems(opened.offered().stream()
                                .map(InGameMapper::toShopItem).toList()));
                    }
                    case ShopOpening.Refused refused -> {
                        LOGGER.debug("Shop of {} refused: {}", player.name().value(), refused.reason());
                        sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                    }
                }
            }
            case GameRequest.ExchangeRequest.PLAYER_TRADE -> {
                // Un identifiant nul ou négatif ne désigne aucun joueur (les PNJ ont des identifiants négatifs).
                ExchangeUseCase.TradeRequest outcome = request.targetId() <= 0
                        ? ExchangeUseCase.TradeRequest.UNKNOWN_TARGET
                        : useCases.exchange().requestTrade(player.id(), request.targetId());
                if (outcome != ExchangeUseCase.TradeRequest.SENT) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(
                            outcome == ExchangeUseCase.TradeRequest.BUSY ? EXCHANGE_BUSY : EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.AUCTION_SELL, GameRequest.ExchangeRequest.AUCTION_BUY -> {
                if (allegiance.refuses(Sanction.AUCTION_HOUSE)) {
                    return;
                }
                boolean selling = request.type() == GameRequest.ExchangeRequest.AUCTION_SELL;
                if (!auctions.open((int) request.targetId(), selling)) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.MERCHANT -> {
                if (!merchants.visit(request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.TAX_COLLECTOR -> {
                if (!taxCollectors.collect(request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.OWN_SHOP -> {
                if (!merchants.organize()) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_BUSY));
                }
            }
            case GameRequest.ExchangeRequest.CRAFT_FOR_CLIENT, GameRequest.ExchangeRequest.ASK_CRAFTER ->
                    jointCrafts.request(request);
            case GameRequest.ExchangeRequest.MOUNT_BAG -> {
                if (!mounts.openBag()) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.NPC_BARTER, GameRequest.ExchangeRequest.MOUNT_BARTER -> {
                if (!useCases.exchange().openBarter(player.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.KENNEL -> {
                if (!useCases.exchange().openKennel(player.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.PET_RESURRECTION -> {
                if (!useCases.exchange().openPetResurrection(player.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            default -> {
                LOGGER.debug("Exchange type {} not supported yet", request.type());
                sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
            }
        }
    }

    /** Sa banque sans banquier, pour les VIP, au même prix. */
    private void openBankAnywhere() {
        if (player.inGame()) {
            useCases.vipPerks().refusal(player.id(), VipPerksUseCase.Perk.BANK).ifPresentOrElse(
                    reason -> sink.send(new ChatResponse.ServerNotice(reason, ChatHandler.COMMAND_COLOR)),
                    this::openBank);
        }
    }

    /** Coffre en banque : la consultation est payée avant que le coffre s'affiche. */
    void openBank() {
        if (allegiance.refuses(Sanction.BANK)) {
            return;
        }
        switch (useCases.exchange().openBank(player.id())) {
            case BankOpening.Opened opened -> {
                if (opened.paid() > 0) {
                    sink.send(new ChatResponse.InfoMessage(BANK_PAID_MESSAGE_ID, String.valueOf(opened.paid())));
                }
                showStorage(opened.bank());
            }
            case BankOpening.TooExpensive expensive -> sink.send(new ChatResponse.InfoMessage(
                    BANK_TOO_EXPENSIVE_MESSAGE_ID, String.valueOf(expensive.cost())));
            case BankOpening.Refused refused ->
                    LOGGER.debug("Bank of {} refused: {}", player.name().value(), refused.reason());
        }
    }

    /** Un coffre dans la fenêtre de la banque. */
    void showStorage(Bank content) {
        sink.send(new ExchangeResponse.BankOpened());
        sink.send(new ExchangeResponse.StorageContent(content.items().items().stream()
                .map(InGameMapper::toItem).toList(), content.kamas().amount()));
    }

    private void moveExchangeItem(GameRequest.ExchangeItemMove move) {
        if (jointCrafts.move(move)) {
            LOGGER.trace("Joint craft changed");
        } else if (mounts.moveItem(move)) {
            LOGGER.trace("Mount bag changed");
        } else if (move.added()) {
            useCases.exchange().offerItem(player.id(), move.itemId(), move.quantity());
        } else if (useCases.taxCollectors().withdrawItem(player.id(), move.itemId(), move.quantity())) {
            LOGGER.trace("Tax collector changed");
        } else if (!auctions.withdraw(move.itemId()) && !merchants.withdraw(move.itemId(), move.quantity())) {
            useCases.exchange().withdrawItem(player.id(), move.itemId(), move.quantity());
        }
    }
}
