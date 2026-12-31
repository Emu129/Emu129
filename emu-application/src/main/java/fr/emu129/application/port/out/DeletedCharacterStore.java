package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.PlayerCharacter;

/** Les personnages supprimés que la sauvegarde garde encore. Les autres dépôts font comme s'ils n'existaient plus. */
public interface DeletedCharacterStore {

    record DeletedCharacter(PlayerCharacter character, Instant deletedAt) {
        public DeletedCharacter {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(deletedAt, "deletedAt");
        }
    }

    /**
     * Retire ce personnage du jeu. Il garde ce qui n'est qu'à lui (objets, montures, métiers, quêtes) et perd ce qui le
     * lie aux autres : guilde, mariage, traques, prison, étal, objets posés dans un enclos. Son nom redevient libre.
     */
    void setAside(CharacterId id, Instant when);

    /** Les plus récents d'abord. */
    List<DeletedCharacter> findByAccount(AccountId accountId);

    /** Le remet dans le jeu sous ce nom, que l'appelant sait libre. */
    void restore(CharacterId id, CharacterName name);

    /** Efface pour de bon ceux qui ont été supprimés avant cette date. */
    void eraseBefore(Instant limit);
}
