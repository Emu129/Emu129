package fr.emu129.application.service.exchange;

/**
 * Liste des artisans ouverte par un joueur.
 *
 * @param jobId métier dont il regarde les artisans ; 0 tant qu'il n'en a pas choisi
 */
record CrafterBook(int jobId) implements ExchangeService.Activity {
}
