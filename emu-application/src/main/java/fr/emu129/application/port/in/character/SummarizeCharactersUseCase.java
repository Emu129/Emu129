package fr.emu129.application.port.in.character;

import java.util.List;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.domain.account.AccountId;

/** Les personnages d'un compte, résumés pour le serveur de connexion et le site. */
public interface SummarizeCharactersUseCase {

    List<CharacterSummary> summarizeCharacters(AccountId accountId);
}
