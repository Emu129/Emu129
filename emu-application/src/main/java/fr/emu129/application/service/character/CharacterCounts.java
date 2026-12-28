package fr.emu129.application.service.character;

import java.util.Objects;

import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;

/** Tient à jour, pour le serveur de connexion, le nombre de personnages de chaque compte sur ce serveur de jeu. */
public final class CharacterCounts {

    private final int serverId;
    private final CharacterRepository characters;
    private final CharacterCountStore counts;

    public CharacterCounts(int serverId, CharacterRepository characters, CharacterCountStore counts) {
        this.serverId = serverId;
        this.characters = Objects.requireNonNull(characters, "characters");
        this.counts = Objects.requireNonNull(counts, "counts");
    }

    /** Un personnage de ce compte vient d'être créé ou supprimé. */
    public void refresh(AccountId accountId) {
        counts.update(serverId, accountId, characters.countByAccount(accountId));
    }

    /** Au démarrage : la sauvegarde a pu changer pendant que le serveur était éteint. */
    public void refreshAll() {
        counts.replaceAll(serverId, characters.countByAccounts());
    }
}
