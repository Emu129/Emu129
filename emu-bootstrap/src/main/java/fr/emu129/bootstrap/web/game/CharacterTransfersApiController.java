package fr.emu129.bootstrap.web.game;

import java.util.List;
import java.util.function.BiFunction;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.shop.CharacterTransferUseCase;
import fr.emu129.application.port.in.shop.CharacterTransferUseCase.Offer;
import fr.emu129.application.port.in.shop.CharacterTransferUseCase.Proposal;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.bootstrap.web.AccountGuard;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;

/** Les personnages que le compte connecté donne ou reçoit, sur ce serveur. */
@RestController
@RequestMapping("/api/account/characters/transfers")
class CharacterTransfersApiController {

    private final CharacterTransferUseCase transfers;
    private final AccountGuard guard;

    CharacterTransfersApiController(CharacterTransferUseCase transfers, AccountGuard guard) {
        this.transfers = transfers;
        this.guard = guard;
    }

    /** @param other pseudo de l'autre compte */
    record ProposalRow(long id, String name, int breed, int level, String other) {

        static ProposalRow of(Proposal proposal) {
            return new ProposalRow(proposal.character().id().value(), proposal.character().name().value(),
                    proposal.character().breed().id(), proposal.character().level().value(), proposal.other());
        }
    }

    /** @param characters noms des personnages que le compte peut donner */
    record OfferRow(long price, List<String> characters, List<ProposalRow> sent, List<ProposalRow> received) {

        static OfferRow of(Offer offer) {
            return new OfferRow(offer.price(),
                    offer.characters().stream().map(character -> character.name().value()).toList(),
                    offer.sent().stream().map(ProposalRow::of).toList(),
                    offer.received().stream().map(ProposalRow::of).toList());
        }
    }

    /** @param receiver pseudo du compte qui recevrait le personnage */
    record Order(String character, String receiver) {
    }

    @GetMapping
    ResponseEntity<Object> offer(HttpServletRequest request) {
        return guard.signedIn(request, account -> transfers.offerTo(account.id())
                .map(offer -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body((Object) OfferRow.of(offer)))
                .orElseGet(() -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale")));
    }

    @PostMapping
    ResponseEntity<Object> propose(@RequestBody Order order, HttpServletRequest request) {
        return guard.signedIn(request, account ->
                ShopReceipts.answer(transfers.propose(account.id(), order.character(), order.receiver())));
    }

    @PostMapping("/{id:[1-9]\\d{0,17}}/accept")
    ResponseEntity<Object> accept(@PathVariable long id, HttpServletRequest request) {
        return answer(id, request, transfers::accept);
    }

    /** L'un des deux comptes renonce. */
    @PostMapping("/{id:[1-9]\\d{0,17}}/give-up")
    ResponseEntity<Object> giveUp(@PathVariable long id, HttpServletRequest request) {
        return answer(id, request, transfers::giveUp);
    }

    private ResponseEntity<Object> answer(long id, HttpServletRequest request,
                                          BiFunction<AccountId, CharacterId, ShopReceipt> reply) {
        return guard.signedIn(request, account ->
                ShopReceipts.answer(reply.apply(account.id(), new CharacterId(id))));
    }
}
