package fr.emu129.application.service.exchange;

import fr.emu129.domain.character.CharacterId;

/** Étal d'un marchand ouvert par un joueur. */
record MerchantVisit(CharacterId merchantId) implements ExchangeService.Activity {
}
