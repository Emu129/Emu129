package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

public interface CharacterRepository {

    List<PlayerCharacter> findByAccount(AccountId accountId);

    Optional<PlayerCharacter> findById(CharacterId id);

    boolean existsByName(CharacterName name);

    /** Le personnage qui porte ce nom, sans tenir compte des majuscules. */
    Optional<PlayerCharacter> findByName(String name);

    int countByAccount(AccountId accountId);

    /** Le nombre de personnages de chaque compte qui en a. */
    Map<AccountId, Integer> countByAccounts();

    PlayerCharacter add(CharacterDraft draft);

    void remove(CharacterId id);

    void updatePosition(CharacterId id, MapPosition position);

    /** Change son nom ; l'appelant a vérifié qu'aucun autre personnage ne le porte. */
    void updateName(CharacterId id, CharacterName name);

    void updateAppearance(CharacterId id, Gender gender, Colors colors);

    /** Change sa classe ; ses points et ses sorts s'enregistrent à part. */
    void updateBreed(CharacterId id, Breed breed);

    void updateKamas(CharacterId id, Kamas kamas);

    /**
     * Enregistre le niveau, l'expérience, les points à répartir, les caractéristiques investies et la vie qui
     * manque (redescendre de niveau rend toute la vie).
     */
    void updateProgression(PlayerCharacter character);

    /** Enregistre les points de vie qui manquent au personnage pour être en pleine santé. */
    void updateLifeLost(CharacterId id, int lifeLost);

    void updateEnergy(CharacterId id, Energy energy);

    void updateAllegiance(CharacterId id, Allegiance allegiance);

    /** Quand il a rejoint ou quitté un camp pour la dernière fois ; vide s'il ne l'a jamais fait. */
    Optional<Instant> findAlignmentChange(CharacterId id);

    void updateAlignmentChange(CharacterId id, Instant when);

    /** Combien de personnages, en jeu ou non, sont de ce camp. */
    int countByAlignment(Alignment alignment);

    /**
     * Depuis quand il se repose hors du jeu : sa vie remonte pendant ce temps. Vide s'il est en jeu, s'il a quitté le
     * jeu en plein combat ou s'il ne s'est jamais déconnecté.
     */
    Optional<Instant> findRestStart(CharacterId id);

    /** Enregistre le début de son repos hors du jeu, ou l'efface (vide). */
    void updateRestStart(CharacterId id, Optional<Instant> since);

    /** Le zaap où il s'est sauvegardé ; vide s'il ne l'a jamais fait. */
    Optional<MapPosition> findSavePoint(CharacterId id);

    void updateSavePoint(CharacterId id, MapPosition position);

    /** S'il a verrouillé son expérience : il n'en gagne plus tant que le verrou est mis. */
    boolean isExperienceLocked(CharacterId id);

    void updateExperienceLock(CharacterId id, boolean locked);
}
