package fr.emu129.bootstrap.web.game;

import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.bootstrap.web.ApiErrors;

/** La réponse du site à un achat : le solde qui reste, ou le code court du refus. */
final class ShopReceipts {

    private ShopReceipts() {
    }

    static ResponseEntity<Object> answer(ShopReceipt receipt) {
        return switch (receipt.outcome()) {
            case DONE -> ResponseEntity.ok(Map.of("balance", receipt.balance()));
            case NOT_FOR_SALE, CHARACTER_NOT_FOUND, RECEIVER_NOT_FOUND, TRANSFER_NOT_FOUND ->
                    refusal(HttpStatus.NOT_FOUND, receipt);
            case INVALID_NAME -> refusal(HttpStatus.BAD_REQUEST, receipt);
            default -> refusal(HttpStatus.CONFLICT, receipt);
        };
    }

    private static ResponseEntity<Object> refusal(HttpStatus status, ShopReceipt receipt) {
        return ApiErrors.error(status, receipt.outcome().name().toLowerCase(Locale.ROOT));
    }
}
