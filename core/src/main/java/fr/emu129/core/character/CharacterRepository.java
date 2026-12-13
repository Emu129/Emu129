package fr.emu129.core.character;

import java.util.List;
import java.util.Optional;

public interface CharacterRepository {

    List<GameCharacter> findByAccount(long accountId);

    Optional<GameCharacter> findById(long id);

    boolean existsByName(String name);

    int countByAccount(long accountId);

    GameCharacter insert(NewCharacter character);

    void delete(long id);
}
