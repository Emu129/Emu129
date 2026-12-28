package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.item.ItemId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.ItemView;
import fr.emu129.protocol.outgoing.JointCraftResponse.Role;
import fr.emu129.protocol.outgoing.JointCraftResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Les messages du travail à deux dans un atelier, pour le personnage en jeu. */
final class JointCraftHandler {

    /** ERE : raisons que le client sait expliquer. */
    private static final char IMPOSSIBLE = 'I';
    private static final char BUSY = 'O';
    private static final char TOO_FAR = 'T';
    private static final char TOOL_REQUIRED = 'J';

    private final MessageSink sink;
    private final JointCraftUseCase crafts;
    private final JointForgeUseCase forges;
    private final CharacterId characterId;

    JointCraftHandler(MessageSink sink, JointCraftUseCase crafts, JointForgeUseCase forges, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.crafts = Objects.requireNonNull(crafts, "crafts");
        this.forges = Objects.requireNonNull(forges, "forges");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void describe() {
        crafts.discover(characterId);
    }

    void arrived() {
        crafts.refresh(characterId);
    }

    void setPublic(boolean enabled) {
        crafts.setPublic(characterId, enabled);
    }

    void changeOptions(GameRequest.JobOptionsChange change) {
        crafts.changeOptions(characterId, change.index(), change.conditions(), change.minSlots());
    }

    void showCrafters(int jobId) {
        crafts.showCrafters(characterId, jobId);
        // Une liste vide n'envoie rien d'autre : sans réponse, le client garde son sablier.
        sink.send(new MapResponse.Acknowledged());
    }

    /** ER12 : l'artisan invite un client ; ER13 : un client sollicite un artisan. */
    void request(GameRequest.ExchangeRequest request) {
        boolean asCrafter = request.type() == GameRequest.ExchangeRequest.CRAFT_FOR_CLIENT;
        switch (crafts.request(characterId, request.targetId(), request.skillId(), asCrafter)) {
            case SENT -> {
                // Les deux joueurs voient déjà la demande.
            }
            case UNKNOWN_TARGET -> refuse(IMPOSSIBLE);
            case BUSY -> refuse(BUSY);
            case TOO_FAR -> refuse(TOO_FAR);
            case TOOL_REQUIRED -> refuse(TOOL_REQUIRED);
            default -> throw new IllegalStateException("Unknown joint craft answer");
        }
    }

    private void refuse(char reason) {
        sink.send(new ExchangeResponse.ExchangeRequestRefused(reason));
    }

    boolean accept() {
        return crafts.accept(characterId);
    }

    /** EK : pour l'artisan d'une forgemagie, passer une rune. */
    boolean toggleReady() {
        forges.forgeOnce(characterId);
        return crafts.toggleReady(characterId);
    }

    boolean setQuantity(int quantity) {
        return crafts.setQuantity(characterId, quantity);
    }

    void sign(boolean signed) {
        crafts.sign(characterId, signed);
    }

    boolean stop() {
        return crafts.stop(characterId);
    }

    void changeBag(GameRequest.ForgeBagChange change) {
        forges.changeBag(characterId, change.itemId(), change.quantity(), change.added());
    }

    void moveOnBench(GameRequest.ForgeBenchMove move) {
        forges.moveOnBench(characterId, move.itemId(), move.quantity(), move.placed());
    }

    void lockBag(boolean locked) {
        forges.lockBag(characterId, locked);
    }

    void forgeAll(boolean started) {
        forges.forgeAll(characterId, started);
    }

    /** EMO : faux si le joueur ne travaille pas avec un autre. */
    boolean move(GameRequest.ExchangeItemMove move) {
        return move.added() ? crafts.offerItem(characterId, move.itemId(), move.quantity())
                : crafts.withdrawItem(characterId, move.itemId(), move.quantity());
    }

    void pay(GameRequest.CraftPaymentItem item) {
        crafts.payWithItem(characterId, paymentOf(item.onSuccess()), item.itemId(), item.quantity(), item.added());
    }

    void pay(GameRequest.CraftPaymentKamas kamas) {
        crafts.payWithKamas(characterId, paymentOf(kamas.onSuccess()), kamas.amount());
    }

    private static CraftPayment paymentOf(boolean onSuccess) {
        return onSuccess ? CraftPayment.ON_SUCCESS : CraftPayment.ALWAYS;
    }

    private static int barOf(CraftPayment payment) {
        return payment == CraftPayment.ALWAYS ? 1 : 2;
    }

    private static Role roleOf(boolean asCrafter) {
        return asCrafter ? Role.CRAFTER : Role.CLIENT;
    }

    /** Sans carte, le client écrit « Pas dans un atelier » et n'offre pas de localiser l'artisan. */
    private static final int NO_POSITION = 0;

    private static JointCraftResponse toListedCrafter(JointCraftEvent.CrafterListed listed) {
        PlayerCharacter crafter = listed.crafter().character();
        return new JointCraftResponse.CrafterListed(listed.job().jobId(), crafter.id().value(),
                crafter.name().value(), listed.job().level(), listed.mapId().orElse(NO_POSITION), listed.inWorkshop(),
                crafter.breed().id(), crafter.gender().id(), InGameMapper.rgb(crafter.colors().primary()),
                InGameMapper.rgb(crafter.colors().secondary()), InGameMapper.rgb(crafter.colors().tertiary()),
                InGameMapper.toAccessories(listed.crafter().accessories()), listed.job().options().conditions(),
                listed.job().options().minSlots());
    }

    private static ItemView toBagItem(JointCraftEvent.BagItem placed) {
        ItemView item = InGameMapper.toItem(placed.item());
        return new ItemView(item.id(), item.templateId(), placed.quantity(), item.position(), item.effects());
    }

    static List<ServerMessage> toMessages(JointCraftEvent event) {
        return switch (event) {
            case JointCraftEvent.PublicModeChanged mode -> List.of(new JointCraftResponse.PublicMode(mode.enabled()));
            case JointCraftEvent.Referenced referenced ->
                    List.of(new JointCraftResponse.Referenced(referenced.jobId(), referenced.listed()));
            case JointCraftEvent.CrafterListed listed -> List.of(toListedCrafter(listed));
            case JointCraftEvent.CrafterUnlisted unlisted ->
                    List.of(new JointCraftResponse.CrafterUnlisted(unlisted.jobId(), unlisted.crafter().value()));
            case JointCraftEvent.CrafterSkillsChanged crafter -> List.of(
                    new JointCraftResponse.CrafterSkills(crafter.crafter().value(), crafter.skillIds()));
            case JointCraftEvent.Requested requested -> List.of(new JointCraftResponse.Requested(
                    requested.initiator().value(), requested.target().value(), roleOf(requested.asCrafter())));
            case JointCraftEvent.Opened opened -> List.of(new JointCraftResponse.Opened(roleOf(opened.asCrafter()),
                    opened.slots(), opened.skillId(), opened.jobLevel()));
            case JointCraftEvent.PaymentItemChanged item -> List.of(new JointCraftResponse.PaymentItem(
                    barOf(item.payment()), item.own(), InGameMapper.toItem(item.item()), item.quantity()));
            case JointCraftEvent.PaymentKamasChanged kamas ->
                    List.of(new JointCraftResponse.PaymentKamas(barOf(kamas.payment()), kamas.kamas()));
            case JointCraftEvent.SignatureChanged signature ->
                    List.of(new JointCraftResponse.Signature(signature.signed()));
            case JointCraftEvent.ForgeChanged forge -> List.of(new JointCraftResponse.Forge(forge.locked(),
                    forge.bag().stream().map(JointCraftHandler::toBagItem).toList(),
                    forge.forged().map(ItemId::value).orElse(0L), forge.rune().map(ItemId::value).orElse(0L),
                    forge.runes()));
            // L'objet d'abord : EcK fait relire son sac au client.
            case JointCraftEvent.Succeeded done -> List.of(
                    new JointCraftResponse.Result(InGameMapper.toItem(done.item())),
                    new JointCraftResponse.Succeeded(InGameMapper.toItem(done.item()), done.partner().value(),
                            roleOf(done.asCrafter())));
        };
    }
}
