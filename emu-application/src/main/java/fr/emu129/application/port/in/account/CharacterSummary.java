package fr.emu129.application.port.in.account;

/** Un personnage tel que le site le montre : nom, classe (numéro du client) et niveau. */
public record CharacterSummary(String name, int breedId, int level) {
}
